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
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.ui.screens.HokmMatchWorkspaceScreen
import com.example.games.hokm.ui.screens.HokmNearbyLobbyScreen
import com.example.games.hokm.ui.screens.HokmPassAndPlayLobbyScreen
import com.example.games.hokm.ui.screens.HokmTutorialScreen
import com.example.games.hokm.viewmodel.HokmSessionViewModel
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.ui.screens.ShelemMatchWorkspaceScreen
import com.example.games.shelem.ui.screens.ShelemNearbyLobbyScreen
import com.example.games.shelem.ui.screens.ShelemPassAndPlayLobbyScreen
import com.example.games.shelem.ui.screens.ShelemTutorialScreen
import com.example.games.shelem.viewmodel.ShelemSessionViewModel

/**
 * Registers navigation destinations for Shelem and Hokm Royal.
 */
fun NavGraphBuilder.persianCardNavGraph(
    ctx: GuildHallNavContext,
    shelemViewModel: ShelemSessionViewModel,
    hokmViewModel: HokmSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.SHELEM_TUTORIAL) {
        ShelemTutorialScreen(
            onBack = ctx::popBack,
            onStartPracticeMatch = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.SHELEM_ID))
                shelemViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.SHELEM_MATCH)
            },
        )
    }

    composable(GuildHallRoutes.SHELEM_PASS_AND_PLAY) {
        val shelemUiState by shelemViewModel.uiState.collectAsStateWithLifecycle()
        ShelemPassAndPlayLobbyScreen(
            uiState = shelemUiState,
            onSelectPlayerCount = shelemViewModel::setSelectedPlayerCount,
            onSelectDeckVariant = shelemViewModel::setSelectedDeckVariant,
            onSelectTargetScore = shelemViewModel::setSelectedTargetScore,
            onSetDoubleNegative = shelemViewModel::setDoubleNegativeEnabled,
            onSetFivePlayerPartner = shelemViewModel::setFivePlayerPartnerEnabled,
            onSetFreezeRule = shelemViewModel::setFreezeRuleEnabled,
            onSetScoreSpreadWin = shelemViewModel::setScoreSpreadWinEnabled,
            onSetContractOnlyScoring = shelemViewModel::setContractOnlyScoringEnabled,
            onSetStartingBid = shelemViewModel::setStartingBid,
            onSelectTableTheme = shelemViewModel::setTableTheme,
            onSelectDeckSkin = shelemViewModel::setDeckSkin,
            onUpdateSeatName = shelemViewModel::updatePassAndPlaySeatName,
            onToggleSeatBot = shelemViewModel::togglePassAndPlaySeatBot,
            onSelectSeatDifficulty = shelemViewModel::setPassAndPlaySeatDifficulty,
            onStartMatch = {
                shelemViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.SHELEM_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.SHELEM_NEARBY) {
        val shelemUiState by shelemViewModel.uiState.collectAsStateWithLifecycle()
        val shelemNearbyState by shelemViewModel.nearbyState.collectAsStateWithLifecycle()
        ShelemNearbyLobbyScreen(
            uiState = shelemUiState,
            nearbyState = shelemNearbyState,
            onHostTable = shelemViewModel::hostNearbyTable,
            onScanTables = shelemViewModel::scanNearbyTables,
            onConnectToTable = shelemViewModel::connectToNearbyTable,
            onStopNearby = shelemViewModel::stopNearbySession,
            onAddBot = shelemViewModel::addNearbyBotSeat,
            onRemoveBot = shelemViewModel::removeNearbyBotSeat,
            onSelectDeckVariant = shelemViewModel::setSelectedDeckVariant,
            onSelectTargetScore = shelemViewModel::setSelectedTargetScore,
            onSetDoubleNegative = shelemViewModel::setDoubleNegativeEnabled,
            onSetFivePlayerPartner = shelemViewModel::setFivePlayerPartnerEnabled,
            onSetFreezeRule = shelemViewModel::setFreezeRuleEnabled,
            onSetScoreSpreadWin = shelemViewModel::setScoreSpreadWinEnabled,
            onSetContractOnlyScoring = shelemViewModel::setContractOnlyScoringEnabled,
            onSetStartingBid = shelemViewModel::setStartingBid,
            onSelectTableTheme = shelemViewModel::setTableTheme,
            onSelectDeckSkin = shelemViewModel::setDeckSkin,
            onToggleNearbyVoice = shelemViewModel::setNearbyVoiceChatEnabled,
            onStartMatchAsHost = {
                shelemViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.SHELEM_MATCH)
            },
            onBack = {
                shelemViewModel.stopNearbySession()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.SHELEM_MATCH) {
        val uiState by ctx.uiState
        val shelemUiState by shelemViewModel.uiState.collectAsStateWithLifecycle()
        val shelemNearbyState by shelemViewModel.nearbyState.collectAsStateWithLifecycle()
        val shelemRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.SHELEM_ID }
        val currentUid = ctx.currentFirebaseUid()
        val isHostOfShelem = when (shelemUiState.matchState?.mode) {
            ShelemPlayMode.PASS_AND_PLAY -> true
            ShelemPlayMode.NEARBY -> shelemNearbyState.role == NearbyRole.HOST
            ShelemPlayMode.ONLINE -> currentUid.isNotBlank() && shelemRoom?.hostUid == currentUid
            null -> false
        }

        ShelemMatchWorkspaceScreen(
            uiState = shelemUiState,
            soundEnabled = uiState.soundEnabled,
            isCurrentUserHost = isHostOfShelem,
            roomChatState = uiState.roomChatState,
            currentUid = currentUid,
            onToggleSound = viewModel::toggleSoundEnabled,
            onDispatchAction = shelemViewModel::dispatchAction,
            onDismissPrivacyCurtain = shelemViewModel::dismissPrivacyCurtain,
            onSelectTableTheme = shelemViewModel::setTableTheme,
            onSelectDeckSkin = shelemViewModel::setDeckSkin,
            onClearError = shelemViewModel::clearError,
            onClearBanner = shelemViewModel::clearBanner,
            onClearDramaticCue = shelemViewModel::clearDramaticCue,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onClearRoomChatError = viewModel::clearRoomChatError,
            onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
            onRestartLocalMatch = shelemViewModel::restartLocalMatch,
            onLeaveTable = { ctx.exitGameToHub(GameCatalog.SHELEM_ID, shelemViewModel::exitMatch) },
            onTerminateHostMatch = { ctx.terminateHostGameToHub(shelemViewModel::exitMatch) },
            onLeaveKeepOpen = if (shelemUiState.matchState?.mode == ShelemPlayMode.ONLINE) {
                { ctx.leaveGameKeepOpenToHub(shelemViewModel::exitMatch) }
            } else {
                null
            },
        )
        if (shelemUiState.matchState?.phase == ShelemPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }

    composable(GuildHallRoutes.HOKM_TUTORIAL) {
        HokmTutorialScreen(
            onStartPractice = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HOKM_ID))
                hokmViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HOKM_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HOKM_PASS_AND_PLAY) {
        val hokmUiState by hokmViewModel.uiState.collectAsStateWithLifecycle()
        HokmPassAndPlayLobbyScreen(
            uiState = hokmUiState,
            onSelectTargetScore = hokmViewModel::setTargetScore,
            onSetAllowNoTrumpModes = hokmViewModel::setAllowNoTrumpModes,
            onSetAllowBaamPush = hokmViewModel::setAllowBaamPush,
            onSelectBotDifficulty = hokmViewModel::setBotDifficulty,
            onSelectDeckSkin = hokmViewModel::setDeckSkin,
            onUpdateSeatName = { idx, name -> hokmViewModel.updatePassSeat(index = idx, name = name) },
            onToggleSeatBot = { idx ->
                val currentIsBot = hokmUiState.passAndPlaySeats.getOrNull(idx)?.isBot ?: true
                hokmViewModel.updatePassSeat(index = idx, isBot = !currentIsBot)
            },
            onSelectSeatDifficulty = { idx, diff -> hokmViewModel.updatePassSeat(index = idx, difficulty = diff) },
            onResumeSavedMatch = {
                if (hokmViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.HOKM_MATCH)
                }
            },
            onDiscardSavedMatch = hokmViewModel::discardSavedLocalMatch,
            onStartMatch = {
                hokmViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.HOKM_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.HOKM_NEARBY) {
        val hokmUiState by hokmViewModel.uiState.collectAsStateWithLifecycle()
        val hokmNearbyState by hokmViewModel.nearbyState.collectAsStateWithLifecycle()
        HokmNearbyLobbyScreen(
            uiState = hokmUiState,
            nearbyState = hokmNearbyState,
            onHostTable = hokmViewModel::hostNearbyTable,
            onScanTables = hokmViewModel::scanNearbyTables,
            onConnectToTable = hokmViewModel::connectToNearbyTable,
            onStopNearby = hokmViewModel::stopNearbySession,
            onSelectTargetScore = hokmViewModel::setTargetScore,
            onSetAllowNoTrumpModes = hokmViewModel::setAllowNoTrumpModes,
            onSetAllowBaamPush = hokmViewModel::setAllowBaamPush,
            onSelectBotDifficulty = hokmViewModel::setBotDifficulty,
            onSelectDeckSkin = hokmViewModel::setDeckSkin,
            onToggleNearbyVoice = hokmViewModel::setNearbyVoiceChatEnabled,
            onStartMatchAsHost = {
                hokmViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.HOKM_MATCH)
            },
            onBack = {
                hokmViewModel.stopNearbySession()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.HOKM_MATCH) {
        val uiState by ctx.uiState
        val hokmUiState by hokmViewModel.uiState.collectAsStateWithLifecycle()
        val hokmNearbyState by hokmViewModel.nearbyState.collectAsStateWithLifecycle()
        val hokmRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HOKM_ID }
        val currentUid = ctx.currentFirebaseUid()
        val isHostOfHokm = when (hokmUiState.matchState?.mode) {
            HokmPlayMode.PASS_AND_PLAY -> true
            HokmPlayMode.NEARBY -> hokmNearbyState.role == NearbyRole.HOST
            HokmPlayMode.ONLINE -> currentUid.isNotBlank() && hokmRoom?.hostUid == currentUid
            null -> false
        }

        HokmMatchWorkspaceScreen(
            uiState = hokmUiState,
            soundEnabled = uiState.soundEnabled,
            isCurrentUserHost = isHostOfHokm,
            roomChatState = uiState.roomChatState,
            currentUid = currentUid,
            onToggleSound = viewModel::toggleSoundEnabled,
            onDispatchAction = hokmViewModel::dispatchAction,
            onDismissPrivacyCurtain = hokmViewModel::dismissPrivacyCurtain,
            onSelectDeckSkin = hokmViewModel::setDeckSkin,
            onClearError = hokmViewModel::clearError,
            onClearBanner = hokmViewModel::clearBanner,
            onClearDramaticCue = hokmViewModel::clearDramaticCue,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onClearRoomChatError = viewModel::clearRoomChatError,
            onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
            onRestartLocalMatch = hokmViewModel::restartLocalMatch,
            onLeaveTable = { ctx.exitGameToHub(GameCatalog.HOKM_ID, hokmViewModel::exitMatch) },
            onTerminateHostMatch = { ctx.terminateHostGameToHub(hokmViewModel::exitMatch) },
            onLeaveKeepOpen = if (hokmUiState.matchState?.mode == HokmPlayMode.ONLINE) {
                { ctx.leaveGameKeepOpenToHub(hokmViewModel::exitMatch) }
            } else {
                null
            },
        )
        if (hokmUiState.matchState?.phase == HokmPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }
}
