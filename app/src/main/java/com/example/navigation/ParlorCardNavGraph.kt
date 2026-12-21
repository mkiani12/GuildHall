package com.example.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.GuildHallRoutes
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GameCatalog
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.ui.screens.HaftKhabisMatchWorkspaceScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisNearbyLobbyScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisPassAndPlayLobbyScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisTutorialScreen
import com.example.games.haftkhabis.viewmodel.HaftKhabisSessionViewModel
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.ui.screens.HeartsMatchWorkspaceScreen
import com.example.games.hearts.ui.screens.HeartsNearbyLobbyScreen
import com.example.games.hearts.ui.screens.HeartsPassAndPlayLobbyScreen
import com.example.games.hearts.ui.screens.HeartsTutorialScreen
import com.example.games.hearts.viewmodel.HeartsSessionViewModel

/**
 * Registers navigation destinations for Hearts and Haft Khabis.
 */
fun NavGraphBuilder.parlorCardNavGraph(
    ctx: GuildHallNavContext,
    heartsViewModel: HeartsSessionViewModel,
    haftKhabisViewModel: HaftKhabisSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.HEARTS_TUTORIAL) {
        HeartsTutorialScreen(
            onPlayNow = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HEARTS_ID))
                heartsViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HEARTS_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HEARTS_PASS_AND_PLAY) {
        val heartsUiState by heartsViewModel.uiState.collectAsStateWithLifecycle()
        HeartsPassAndPlayLobbyScreen(
            uiState = heartsUiState,
            onSelectVariant = heartsViewModel::setVariant,
            onSelectPlayerCount = heartsViewModel::setPlayerCount,
            onSelectTargetScore = heartsViewModel::setTargetScore,
            onSetJackOfDiamondsBonus = heartsViewModel::setJackOfDiamondsBonus,
            onSetQueenBreaksHearts = heartsViewModel::setQueenBreaksHearts,
            onSelectBotDifficulty = heartsViewModel::setBotDifficulty,
            onSelectDeckSkin = heartsViewModel::setDeckSkin,
            onUpdateSeatName = { idx, name -> heartsViewModel.updatePassSeat(index = idx, name = name) },
            onToggleSeatBot = { idx ->
                val currentIsBot = heartsUiState.passAndPlaySeats.getOrNull(idx)?.isBot ?: true
                heartsViewModel.updatePassSeat(index = idx, isBot = !currentIsBot)
            },
            onSelectSeatDifficulty = { idx, diff -> heartsViewModel.updatePassSeat(index = idx, difficulty = diff) },
            onResumeSavedMatch = {
                if (heartsViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.HEARTS_MATCH)
                }
            },
            onDiscardSavedMatch = heartsViewModel::discardSavedLocalMatch,
            onStartMatch = {
                heartsViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HEARTS_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HEARTS_NEARBY) {
        val heartsUiState by heartsViewModel.uiState.collectAsStateWithLifecycle()
        val heartsNearbyState by heartsViewModel.nearbyState.collectAsStateWithLifecycle()
        HeartsNearbyLobbyScreen(
            uiState = heartsUiState,
            nearbyState = heartsNearbyState,
            onHostTable = heartsViewModel::hostNearbyTable,
            onScanTables = heartsViewModel::scanNearbyTables,
            onConnectTable = heartsViewModel::connectToNearbyTable,
            onStopNearby = heartsViewModel::stopNearbySession,
            onSelectVariant = heartsViewModel::setVariant,
            onSelectPlayerCount = heartsViewModel::setPlayerCount,
            onSelectTargetScore = heartsViewModel::setTargetScore,
            onSetJackOfDiamondsBonus = heartsViewModel::setJackOfDiamondsBonus,
            onSetQueenBreaksHearts = heartsViewModel::setQueenBreaksHearts,
            onSelectBotDifficulty = heartsViewModel::setBotDifficulty,
            onSelectDeckSkin = heartsViewModel::setDeckSkin,
            onToggleVoiceChat = heartsViewModel::setNearbyVoiceChatEnabled,
            onStartNearbyMatch = {
                heartsViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.HEARTS_MATCH)
            },
            onBack = {
                heartsViewModel.stopNearbySession()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.HEARTS_MATCH) {
        val uiState by ctx.uiState
        val heartsUiState by heartsViewModel.uiState.collectAsStateWithLifecycle()
        val heartsNearbyState by heartsViewModel.nearbyState.collectAsStateWithLifecycle()
        val heartsRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HEARTS_ID }
        val currentUid = ctx.currentFirebaseUid()
        val isHostOfHearts = when (heartsUiState.matchState?.mode) {
            HeartsPlayMode.PASS_AND_PLAY -> true
            HeartsPlayMode.NEARBY -> heartsNearbyState.role == NearbyRole.HOST
            HeartsPlayMode.ONLINE -> currentUid.isNotBlank() && heartsRoom?.hostUid == currentUid
            null -> false
        }

        HeartsMatchWorkspaceScreen(
            uiState = heartsUiState,
            soundEnabled = uiState.soundEnabled,
            isCurrentUserHost = isHostOfHearts,
            roomChatState = uiState.roomChatState,
            currentUid = currentUid,
            onToggleSound = viewModel::toggleSoundEnabled,
            onTogglePassCard = heartsViewModel::togglePassCard,
            onClearPassSelection = heartsViewModel::clearPassSelection,
            onConfirmPass = heartsViewModel::confirmPassSelection,
            onDispatchAction = heartsViewModel::dispatchAction,
            onDismissPrivacyCurtain = heartsViewModel::dismissPrivacyCurtain,
            onSelectDeckSkin = heartsViewModel::setDeckSkin,
            onClearError = heartsViewModel::clearError,
            onClearBanner = heartsViewModel::clearBanner,
            onClearDramaticCue = heartsViewModel::clearDramaticCue,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onClearRoomChatError = viewModel::clearRoomChatError,
            onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
            onRestartLocalMatch = heartsViewModel::restartLocalMatch,
            onLeaveTable = { ctx.exitGameToHub(GameCatalog.HEARTS_ID, heartsViewModel::exitMatch) },
            onTerminateHostMatch = { ctx.terminateHostGameToHub(heartsViewModel::exitMatch) },
            onLeaveKeepOpen = if (heartsUiState.matchState?.mode == HeartsPlayMode.ONLINE) {
                { ctx.leaveGameKeepOpenToHub(heartsViewModel::exitMatch) }
            } else {
                null
            },
        )
        if (heartsUiState.matchState?.phase == HeartsPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }

    composable(GuildHallRoutes.HAFT_KHABIS_TUTORIAL) {
        HaftKhabisTutorialScreen(
            onPlayNow = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HAFT_KHABIS_ID))
                haftKhabisViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HAFT_KHABIS_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HAFT_KHABIS_PASS_AND_PLAY) {
        val haftKhabisUiState by haftKhabisViewModel.uiState.collectAsStateWithLifecycle()
        HaftKhabisPassAndPlayLobbyScreen(
            uiState = haftKhabisUiState,
            onSelectPlayerCount = haftKhabisViewModel::setPlayerCount,
            onSelectMatchMode = haftKhabisViewModel::setMatchMode,
            onSelectBotDifficulty = haftKhabisViewModel::setBotDifficulty,
            onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
            onUpdateSeatName = haftKhabisViewModel::updateSeatName,
            onToggleSeatBot = haftKhabisViewModel::toggleSeatBot,
            onSelectSeatDifficulty = haftKhabisViewModel::setSeatDifficulty,
            onResumeSavedMatch = {
                if (haftKhabisViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.HAFT_KHABIS_MATCH)
                }
            },
            onDiscardSavedMatch = haftKhabisViewModel::discardSavedLocalMatch,
            onStartMatch = {
                haftKhabisViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HAFT_KHABIS_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HAFT_KHABIS_NEARBY) {
        val haftKhabisUiState by haftKhabisViewModel.uiState.collectAsStateWithLifecycle()
        val haftKhabisNearbyState by haftKhabisViewModel.nearbyState.collectAsStateWithLifecycle()
        HaftKhabisNearbyLobbyScreen(
            uiState = haftKhabisUiState,
            nearbyState = haftKhabisNearbyState,
            onHostTable = haftKhabisViewModel::hostNearbyTable,
            onScanTables = haftKhabisViewModel::scanNearbyTables,
            onConnectTable = haftKhabisViewModel::connectToNearbyTable,
            onStopNearby = haftKhabisViewModel::stopNearbySession,
            onSelectPlayerCount = haftKhabisViewModel::setPlayerCount,
            onSelectMatchMode = haftKhabisViewModel::setMatchMode,
            onSelectBotDifficulty = haftKhabisViewModel::setBotDifficulty,
            onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
            onToggleVoiceChat = haftKhabisViewModel::setNearbyVoiceChatEnabled,
            onStartNearbyMatch = {
                haftKhabisViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.HAFT_KHABIS_MATCH)
            },
            onBack = {
                haftKhabisViewModel.stopNearbySession()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.HAFT_KHABIS_MATCH) {
        val uiState by ctx.uiState
        val haftKhabisUiState by haftKhabisViewModel.uiState.collectAsStateWithLifecycle()
        val haftKhabisNearbyState by haftKhabisViewModel.nearbyState.collectAsStateWithLifecycle()
        val haftKhabisRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HAFT_KHABIS_ID }
        val currentUid = ctx.currentFirebaseUid()
        val isHostOfHaftKhabis = when (haftKhabisUiState.matchState?.mode) {
            HaftKhabisPlayMode.PASS_AND_PLAY -> true
            HaftKhabisPlayMode.NEARBY -> haftKhabisNearbyState.role == NearbyRole.HOST
            HaftKhabisPlayMode.ONLINE -> currentUid.isNotBlank() && haftKhabisRoom?.hostUid == currentUid
            null -> false
        }

        HaftKhabisMatchWorkspaceScreen(
            uiState = haftKhabisUiState,
            soundEnabled = uiState.soundEnabled,
            isCurrentUserHost = isHostOfHaftKhabis,
            roomChatState = uiState.roomChatState,
            currentUid = currentUid,
            onToggleSound = viewModel::toggleSoundEnabled,
            onDispatchAction = haftKhabisViewModel::dispatchAction,
            onDismissPrivacyCurtain = haftKhabisViewModel::dismissPrivacyCurtain,
            onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
            onClearError = haftKhabisViewModel::clearError,
            onClearBanner = haftKhabisViewModel::clearBanner,
            onClearDramaticCue = haftKhabisViewModel::clearDramaticCue,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onClearRoomChatError = viewModel::clearRoomChatError,
            onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
            onRestartLocalMatch = haftKhabisViewModel::restartLocalMatch,
            onLeaveTable = { ctx.exitGameToHub(GameCatalog.HAFT_KHABIS_ID, haftKhabisViewModel::leaveActiveMatch) },
            onTerminateHostMatch = { ctx.terminateHostGameToHub(haftKhabisViewModel::leaveActiveMatch) },
            onLeaveKeepOpen = if (haftKhabisUiState.matchState?.mode == HaftKhabisPlayMode.ONLINE) {
                { ctx.leaveGameKeepOpenToHub(haftKhabisViewModel::leaveActiveMatch) }
            } else {
                null
            },
        )
        if (haftKhabisUiState.matchState?.phase == HaftKhabisPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }
}
