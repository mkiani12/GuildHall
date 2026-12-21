package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.GuildHallRoutes
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationMapDock
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.ui.screens.InteractiveTutorialScreen
import com.example.games.chinatown.ui.screens.MatchWorkspaceScreen
import com.example.games.chinatown.ui.screens.NearbyLocalLobbyScreen
import com.example.games.chinatown.ui.screens.PassAndPlayLobbyScreen
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.screens.RiskInteractiveTutorialScreen
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.ui.screens.RiskNearbyLobbyScreen
import com.example.games.risk.ui.screens.RiskPassAndPlayLobbyScreen
import com.example.games.risk.viewmodel.RiskSessionViewModel

/**
 * Registers navigation destinations for Chinatown 1965 and Risk: Global Conquest.
 */
fun NavGraphBuilder.strategyBoardNavGraph(
    ctx: GuildHallNavContext,
    riskViewModel: RiskSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.CHINATOWN_TUTORIAL) {
        InteractiveTutorialScreen(
            onFinishTutorial = {
                viewModel.markTutorialCompleted()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY) {
        val uiState by ctx.uiState
        PassAndPlayLobbyScreen(
            seats = uiState.passAndPlaySeats,
            savedLocalMatch = uiState.savedLocalMatch,
            onResumeSavedMatch = { ctx.resumeSavedLocalMatchAndOpen(GameCatalog.CHINATOWN_ID) },
            onUpdateSeatName = { idx, name ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.updatePassAndPlaySeatName(seat.id, name)
                }
            },
            onCycleSeatColor = { idx ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.cyclePassAndPlaySeatColor(seat.id)
                }
            },
            onUpdateSeatAvatar = { idx, avatarId ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.updatePassAndPlaySeatAvatar(seat.id, avatarId)
                }
            },
            onToggleSeatBot = { idx ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.togglePassAndPlaySeatBot(seat.id)
                }
            },
            onAddSeat = viewModel::addPassAndPlaySeat,
            onRemoveSeat = { idx ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.removePassAndPlaySeat(seat.id)
                }
            },
            onStartMatch = {
                viewModel.restartLocalMatch()
                if (viewModel.uiState.value.gameState != null) {
                    ctx.navigateSingleTop(GuildHallRoutes.CHINATOWN_MATCH)
                }
            },
            onBack = ctx::popBack,
            preparationStageEnabled = uiState.preparationStageEnabled,
            activePreparation = uiState.activePreparation,
            onTogglePreparationStage = viewModel::setPreparationStageEnabled,
            onRollPrepDie = viewModel::rollPreparationDie,
            onRollAllPrepDice = viewModel::rollAllPendingPreparationDice,
            onPickPrepColor = viewModel::pickPreparationColor,
            onLaunchPreparedMatch = viewModel::launchPreparedMatch,
            onCancelPreparation = viewModel::cancelPreparation,
            botDifficulty = uiState.chinatownBotDifficulty,
            onSelectBotDifficulty = viewModel::setChinatownBotDifficulty,
            onCycleSeatBotDifficulty = { idx ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id)
                }
            },
        )
    }

    composable(GuildHallRoutes.CHINATOWN_NEARBY) {
        val uiState by ctx.uiState
        val nearbyState by viewModel.nearbyState.collectAsStateWithLifecycle()
        NearbyLocalLobbyScreen(
            displayName = uiState.localDisplayName,
            nearbyState = nearbyState,
            roster = uiState.nearbyRoster,
            voiceChatEnabled = uiState.nearbyVoiceChatEnabled,
            onToggleVoiceChat = viewModel::setNearbyVoiceChatEnabled,
            onStartHosting = viewModel::startNearbyHost,
            onStartScanning = viewModel::startNearbyScan,
            onConnectToTable = viewModel::connectToNearbyTable,
            onStartMatchAsHost = { viewModel.startNearbyMatchAsHost() },
            onStopAndBack = {
                viewModel.stopNearbySession()
                ctx.popBack()
            },
            localPlayerId = uiState.localPlayerId,
            preparationStageEnabled = uiState.preparationStageEnabled,
            activePreparation = uiState.activePreparation,
            onTogglePreparationStage = viewModel::setPreparationStageEnabled,
            onRollPrepDie = viewModel::rollPreparationDie,
            onPickPrepColor = viewModel::pickPreparationColor,
            onLaunchPreparedMatch = viewModel::launchPreparedMatch,
            onCancelPreparation = viewModel::cancelPreparation,
            botDifficulty = uiState.chinatownBotDifficulty,
            onSelectBotDifficulty = viewModel::setChinatownBotDifficulty,
            onCycleSeatBotDifficulty = { idx ->
                uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                    viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id)
                }
            },
        )
    }

    composable(GuildHallRoutes.CHINATOWN_MATCH) {
        val uiState by ctx.uiState
        val nearbyState by viewModel.nearbyState.collectAsStateWithLifecycle()
        val isPersian by ctx.isPersian
        val friendUids by ctx.friendUids
        val pendingFriendUids by ctx.pendingFriendUids
        val canReplaceWithBot = when (uiState.gameState?.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
            GameMode.ONLINE -> {
                val uid = uiState.signedInUid
                uid != null && uiState.activeOnlineRoom?.hostUid == uid
            }
            null -> false
        }

        MatchWorkspaceScreen(
            uiState = uiState,
            soundEnabled = uiState.soundEnabled,
            canReplaceWithBot = canReplaceWithBot,
            onToggleSound = viewModel::toggleSoundEnabled,
            onFocusBlock = viewModel::focusBlock,
            onLotTapped = viewModel::onLotTappedOnBoard,
            onToggleKeepLot = viewModel::toggleKeepLotSelection,
            onConfirmKeepLots = viewModel::confirmKeepLots,
            onDrawShops = viewModel::drawShopsForActivePlayer,
            onSelectShopToBuild = viewModel::selectShopToBuild,
            onUpdateTradeDraft = viewModel::updateTradeDraft,
            onSendTradeOffer = viewModel::sendTradeOffer,
            onRespondTradeOffer = viewModel::respondToTradeOffer,
            onCounterTradeOffer = viewModel::prepareCounterOffer,
            onToggleDoneTrading = viewModel::toggleDoneTrading,
            onToggleDoneBuilding = viewModel::toggleDoneBuilding,
            onUndoLastBuild = viewModel::undoLastBuild,
            onUndoAllBuilds = viewModel::undoAllBuilds,
            onAdvanceIncome = viewModel::advanceFromIncome,
            onRevealPrivacyCurtain = viewModel::revealPrivacyCurtain,
            onSwitchPassAndPlayPlayer = { pid -> viewModel.switchPassAndPlayViewingPlayer(pid) },
            onReplacePlayerWithBot = viewModel::replacePlayerWithBot,
            onDismissEndGameAwards = viewModel::dismissEndGameAwards,
            onReplayEndGameAwards = viewModel::replayEndGameAwards,
            onClearBanner = viewModel::clearBanner,
            onRematchPassAndPlay = { viewModel.startPassAndPlayMatch() },
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onSetRoomChatOpen = viewModel::setRoomChatOpen,
            onClearRoomChatError = viewModel::clearRoomChatError,
            nearbyState = nearbyState,
            onReconnectNearby = viewModel::reconnectToNearbyMatch,
            onReclaimOnlineSeat = viewModel::reclaimOnlineChinatownSeat,
            friendUids = friendUids,
            pendingFriendUids = pendingFriendUids,
            blockedUids = uiState.blockedUids,
            onSendFriendRequest = viewModel::sendFriendRequestToPlayer,
            onViewPlayerProfile = { uid -> ctx.navigateSingleTop(GuildHallRoutes.playerProfile(uid)) },
            savedLocalMatch = uiState.savedLocalMatch,
            isReconnectingOnline = uiState.isReconnectingOnlineMatch,
            onResumeSavedMatch = { viewModel.resumeSavedLocalMatch() },
            onRestartLocalMatch = { viewModel.restartLocalMatch() },
            onExitToHub = {
                viewModel.exitMatchToHub(terminateOnlineIfHost = false)
                ctx.popToHub()
            },
            onTerminateMatchAsHost = {
                viewModel.exitMatchToHub(terminateOnlineIfHost = true)
                ctx.popToHub()
            },
        )
        uiState.activePreparation?.let { prep ->
            val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
            GamePreparationOverlay(
                state = prep,
                localSeatId = if (isPassPlay) null else uiState.localPlayerId,
                isPassAndPlay = isPassPlay,
                isHostOrLocal = isPassPlay || nearbyState.role == NearbyRole.HOST,
                isPersian = isPersian,
                onRollDie = viewModel::rollPreparationDie,
                onRollAllRemaining = if (isPassPlay) viewModel::rollAllPendingPreparationDice else null,
                onPickColor = viewModel::pickPreparationColor,
                onLaunchMatch = viewModel::launchPreparedMatch,
                onCancel = viewModel::cancelPreparation,
            )
        }
    }

    composable(GuildHallRoutes.RISK_TUTORIAL) {
        RiskInteractiveTutorialScreen(
            onFinishTutorial = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.RISK_ID))
                ctx.popBack()
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.RISK_PASS_AND_PLAY) {
        val riskUiState by riskViewModel.uiState.collectAsStateWithLifecycle()
        RiskPassAndPlayLobbyScreen(
            seats = riskUiState.passAndPlaySeats,
            victoryMode = riskUiState.selectedVictoryMode,
            setupStyle = riskUiState.selectedSetupStyle,
            revisedStaticSetup = riskUiState.revisedStaticSetup,
            troopLimitMode = riskUiState.troopLimitMode,
            botDifficulty = riskUiState.selectedBotDifficulty,
            bannerMessage = riskUiState.bannerMessage,
            savedLocalMatch = riskUiState.savedLocalMatch,
            onResumeSavedMatch = { ctx.resumeSavedLocalMatchAndOpen(GameCatalog.RISK_ID) },
            onSelectVictoryMode = riskViewModel::setVictoryMode,
            onSelectSetupStyle = riskViewModel::setSetupStyle,
            onSelectRevisedStaticSetup = riskViewModel::setRevisedStaticSetup,
            onSelectTroopLimitMode = riskViewModel::setTroopLimitMode,
            onSelectBotDifficulty = riskViewModel::setGlobalBotDifficulty,
            onUpdateSeatName = riskViewModel::updatePassAndPlaySeatName,
            onCycleSeatColor = riskViewModel::cyclePassAndPlaySeatColor,
            onUpdateSeatAvatar = riskViewModel::updatePassAndPlaySeatAvatar,
            onToggleSeatBot = riskViewModel::togglePassAndPlaySeatBot,
            onCycleSeatBotDifficulty = riskViewModel::cyclePassAndPlaySeatBotDifficulty,
            onAddSeat = riskViewModel::addPassAndPlaySeat,
            onRemoveSeat = riskViewModel::removePassAndPlaySeat,
            onStartMatch = {
                riskViewModel.restartLocalMatch()
                if (riskViewModel.uiState.value.gameState != null) {
                    ctx.navigateSingleTop(GuildHallRoutes.RISK_MATCH)
                }
            },
            onBack = ctx::popBack,
            preparationStageEnabled = riskUiState.preparationStageEnabled,
            activePreparation = riskUiState.activePreparation,
            onTogglePreparationStage = riskViewModel::setPreparationStageEnabled,
            onRollPrepDie = riskViewModel::rollPreparationDie,
            onRollAllPrepDice = riskViewModel::rollAllPendingPreparationDice,
            onPickPrepColor = riskViewModel::pickPreparationColor,
            onLaunchPreparedMatch = riskViewModel::launchPreparedMatch,
            onCancelPreparation = riskViewModel::cancelPreparation,
        )
    }

    composable(GuildHallRoutes.RISK_NEARBY) {
        val uiState by ctx.uiState
        val riskUiState by riskViewModel.uiState.collectAsStateWithLifecycle()
        val riskNearbyState by riskViewModel.nearbyState.collectAsStateWithLifecycle()
        RiskNearbyLobbyScreen(
            displayName = uiState.localDisplayName,
            nearbyState = riskNearbyState,
            roster = riskUiState.nearbyRoster,
            victoryMode = riskUiState.selectedVictoryMode,
            setupStyle = riskUiState.selectedSetupStyle,
            revisedStaticSetup = riskUiState.revisedStaticSetup,
            troopLimitMode = riskUiState.troopLimitMode,
            botDifficulty = riskUiState.selectedBotDifficulty,
            voiceChatEnabled = riskUiState.nearbyVoiceChatEnabled,
            onToggleVoiceChat = riskViewModel::setNearbyVoiceChatEnabled,
            onSelectVictoryMode = riskViewModel::setVictoryMode,
            onSelectSetupStyle = riskViewModel::setSetupStyle,
            onSelectRevisedStaticSetup = riskViewModel::setRevisedStaticSetup,
            onSelectTroopLimitMode = riskViewModel::setTroopLimitMode,
            onSelectBotDifficulty = riskViewModel::setGlobalBotDifficulty,
            onStartHosting = riskViewModel::startNearbyHost,
            onStartScanning = riskViewModel::startNearbyScan,
            onConnectToTable = riskViewModel::connectToNearbyTable,
            onStartMatchAsHost = { riskViewModel.startNearbyMatchAsHost() },
            onStopAndBack = {
                riskViewModel.stopNearbySession()
                ctx.popBack()
            },
            localPlayerId = riskUiState.localPlayerId,
            preparationStageEnabled = riskUiState.preparationStageEnabled,
            activePreparation = riskUiState.activePreparation,
            onTogglePreparationStage = riskViewModel::setPreparationStageEnabled,
            onRollPrepDie = riskViewModel::rollPreparationDie,
            onPickPrepColor = riskViewModel::pickPreparationColor,
            onLaunchPreparedMatch = riskViewModel::launchPreparedMatch,
            onCancelPreparation = riskViewModel::cancelPreparation,
        )
    }

    composable(GuildHallRoutes.RISK_MATCH) {
        val uiState by ctx.uiState
        val riskUiState by riskViewModel.uiState.collectAsStateWithLifecycle()
        val riskNearbyState by riskViewModel.nearbyState.collectAsStateWithLifecycle()
        val isPersian by ctx.isPersian
        val friendUids by ctx.friendUids
        val pendingFriendUids by ctx.pendingFriendUids
        val canHostKickRiskPlayers = when (riskUiState.gameState?.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> riskNearbyState.role == NearbyRole.HOST
            GameMode.ONLINE -> {
                val uid = uiState.signedInUid
                uid != null && riskUiState.activeOnlineHostUid == uid
            }
            null -> false
        }

        Box(modifier = Modifier.fillMaxSize()) {
            RiskMatchWorkspaceScreen(
                uiState = riskUiState,
                soundEnabled = uiState.soundEnabled,
                canHostKickPlayers = canHostKickRiskPlayers,
                roomChatState = uiState.roomChatState,
                onToggleSound = viewModel::toggleSoundEnabled,
                onTerritoryTapped = riskViewModel::onTerritoryTapped,
                onSetDeployBatch = riskViewModel::setDeployBatchSize,
                onUndoLastReinforce = riskViewModel::undoLastReinforcement,
                onUndoAllReinforce = riskViewModel::undoAllReinforcements,
                onConfirmReinforce = riskViewModel::confirmReinforcements,
                onDismissBattleAnimation = riskViewModel::dismissBattleAnimation,
                onSelectAttackDice = riskViewModel::setSelectedAttackDice,
                onRollAttack = riskViewModel::executeManualAttack,
                onAutoBlitz = { keep -> riskViewModel.executeAutoBlitz(stopAtArmies = keep) },
                onAutoBlitzWithRounds = riskViewModel::executeAutoBlitz,
                onConfirmOccupy = riskViewModel::confirmOccupyArmies,
                onEndAttack = riskViewModel::endAttackPhase,
                onConfirmFortify = riskViewModel::confirmFortify,
                onSkipFortify = riskViewModel::skipFortifyAndEndTurn,
                onSkipStartingManeuver = riskViewModel::skipStartingManeuver,
                onToggleCardSelection = riskViewModel::toggleCardSelection,
                onAutoPickCardSet = riskViewModel::autoSelectBestCardSet,
                onConfirmTradeCards = riskViewModel::confirmTradeSelectedCards,
                onSetCardsSheetOpen = riskViewModel::setCardsSheetOpen,
                onSetObjectivesSheetOpen = riskViewModel::setObjectivesSheetOpen,
                onClaimObjective = riskViewModel::claimObjective,
                onDismissRevealedObjective = riskViewModel::dismissRevealedObjective,
                onSetMissionDialogOpen = riskViewModel::setMissionDialogOpen,
                onSetRulesDialogOpen = riskViewModel::setRulesDialogOpen,
                onToggleBattleLog = riskViewModel::toggleBattleLogExpanded,
                onToggleMapAutoZoom = riskViewModel::toggleMapAutoZoom,
                onToggleOtherPlayersDiceRolls = riskViewModel::toggleShowOtherPlayersDiceRolls,
                onToggleMapFlagsLayer = riskViewModel::toggleShowOwnerFlagsLayer,
                onSetCommandersSheetOpen = riskViewModel::setCommandersSheetOpen,
                onKickPlayerToBot = riskViewModel::kickPlayerAndReplaceWithBot,
                onReclaimLocalSeat = riskViewModel::reclaimLocalSeat,
                onRevealPrivacyCurtain = riskViewModel::revealPrivacyCurtain,
                onClearSelection = riskViewModel::clearSelection,
                onSendRoomChat = viewModel::sendRoomChatMessage,
                onSetRoomChatOpen = viewModel::setRoomChatOpen,
                onClearRoomChatError = viewModel::clearRoomChatError,
                onRematchPassAndPlay = { riskViewModel.startPassAndPlayMatch() },
                nearbyState = riskNearbyState,
                onReconnectNearby = riskViewModel::reconnectToNearbyMatch,
                friendUids = friendUids,
                pendingFriendUids = pendingFriendUids,
                blockedUids = uiState.blockedUids,
                onSendFriendRequest = viewModel::sendFriendRequestToPlayer,
                onViewPlayerProfile = { uid -> ctx.navigateSingleTop(GuildHallRoutes.playerProfile(uid)) },
                savedLocalMatch = riskUiState.savedLocalMatch,
                isReconnectingOnline = uiState.isReconnectingOnlineMatch,
                onResumeSavedMatch = { riskViewModel.resumeSavedLocalMatch() },
                onRestartLocalMatch = { riskViewModel.restartLocalMatch() },
                onExitToHub = { ctx.exitGameToHub(GameCatalog.RISK_ID, riskViewModel::exitMatchToHub) },
                onTerminateMatchAsHost = { ctx.terminateHostGameToHub(riskViewModel::exitMatchToHub) },
            )
            riskUiState.activePreparation?.let { prep ->
                val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
                val prepSelfSeatId = if (isPassPlay) {
                    prep.passAndPlaySelfSeatId()
                        ?: riskUiState.viewingPlayerId
                } else {
                    riskUiState.localPlayerId
                }
                GamePreparationMapDock(
                    state = prep,
                    localSeatId = prepSelfSeatId,
                    isPassAndPlay = isPassPlay,
                    isHostOrLocal = isPassPlay || riskNearbyState.role == NearbyRole.HOST,
                    isPersian = isPersian,
                    allowCancel = false,
                    onRollDie = riskViewModel::rollPreparationDie,
                    onRollAllRemaining = if (isPassPlay) riskViewModel::rollAllPendingPreparationDice else null,
                    onPickColor = riskViewModel::pickPreparationColor,
                    onLaunchMatch = riskViewModel::launchPreparedMatch,
                    onCancel = riskViewModel::cancelPreparation,
                )
            }
        }
        if (riskUiState.gameState?.phaseEnum() == RiskPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }
}
