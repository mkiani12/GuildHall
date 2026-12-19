package com.example.navigation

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
import com.example.core.registry.GuildPlayMode
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.ui.screens.CatanMatchWorkspaceScreen
import com.example.games.catan.ui.screens.CatanNearbyLobbyScreen
import com.example.games.catan.ui.screens.CatanPassAndPlayLobbyScreen
import com.example.games.catan.ui.screens.CatanTutorialScreen
import com.example.games.catan.viewmodel.CatanSessionViewModel
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.screens.MonopolyMatchWorkspaceScreen
import com.example.games.monopoly.ui.screens.MonopolyNearbyLobbyScreen
import com.example.games.monopoly.ui.screens.MonopolyPassAndPlayLobbyScreen
import com.example.games.monopoly.ui.screens.MonopolyTutorialScreen
import com.example.games.monopoly.viewmodel.MonopolySessionViewModel
import com.example.hub.RoomChatModalSheet

/**
 * Registers navigation destinations for Monopoly Classic and Catan Classic.
 */
fun NavGraphBuilder.tabletopBoardNavGraph(
    ctx: GuildHallNavContext,
    monopolyViewModel: MonopolySessionViewModel,
    catanViewModel: CatanSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.MONOPOLY_TUTORIAL) {
        MonopolyTutorialScreen(
            onFinish = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.MONOPOLY_ID))
                monopolyViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.MONOPOLY_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.MONOPOLY_PASS_AND_PLAY) {
        val monopolyUiState by monopolyViewModel.uiState.collectAsStateWithLifecycle()
        MonopolyPassAndPlayLobbyScreen(
            uiState = monopolyUiState,
            onSelectPlayerCount = monopolyViewModel::setPlayerCount,
            onUpdateSeatName = monopolyViewModel::updateSeatName,
            onToggleSeatBot = monopolyViewModel::toggleSeatBot,
            onCycleSeatToken = monopolyViewModel::cycleSeatToken,
            onSetAuctionsEnabled = monopolyViewModel::setAuctionsEnabled,
            onSetFreeParkingJackpotEnabled = monopolyViewModel::setFreeParkingJackpotEnabled,
            onSetDoubleGoBonusEnabled = monopolyViewModel::setDoubleGoBonusEnabled,
            onSetBotDifficulty = monopolyViewModel::setBotDifficulty,
            onResumeSavedMatch = {
                if (monopolyViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.MONOPOLY_MATCH)
                }
            },
            onDiscardSavedMatch = monopolyViewModel::discardSavedLocalMatch,
            onStartMatch = {
                monopolyViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.MONOPOLY_MATCH)
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.MONOPOLY_NEARBY) {
        val monopolyUiState by monopolyViewModel.uiState.collectAsStateWithLifecycle()
        val monopolyNearbyState by monopolyViewModel.nearbyState.collectAsStateWithLifecycle()
        MonopolyNearbyLobbyScreen(
            uiState = monopolyUiState,
            nearbyState = monopolyNearbyState,
            onHostTable = monopolyViewModel::hostNearbyTable,
            onScanTables = monopolyViewModel::scanNearbyTables,
            onConnectTable = monopolyViewModel::connectToNearbyTable,
            onStopNearby = monopolyViewModel::stopNearbySession,
            onStartNearbyMatch = {
                monopolyViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.MONOPOLY_MATCH)
            },
            onSetAuctionsEnabled = monopolyViewModel::setAuctionsEnabled,
            onSetFreeParkingJackpotEnabled = monopolyViewModel::setFreeParkingJackpotEnabled,
            onSetDoubleGoBonusEnabled = monopolyViewModel::setDoubleGoBonusEnabled,
            onSetBotDifficulty = monopolyViewModel::setBotDifficulty,
            onBack = {
                monopolyViewModel.stopNearbySession()
                ctx.popBack()
            },
        )
    }

    composable(GuildHallRoutes.MONOPOLY_MATCH) {
        val uiState by ctx.uiState
        val monopolyUiState by monopolyViewModel.uiState.collectAsStateWithLifecycle()
        val monopolyNearbyState by monopolyViewModel.nearbyState.collectAsStateWithLifecycle()
        val monopolyRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.MONOPOLY_ID }
        val currentUid = ctx.currentFirebaseUid()
        val matchState = monopolyUiState.matchState
        var showMonopolyChat by remember { mutableStateOf(false) }
        val isHostOfMonopoly = when (monopolyUiState.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> true
            GuildPlayMode.NEARBY_LOCAL -> monopolyNearbyState.role == NearbyRole.HOST
            GuildPlayMode.ONLINE -> currentUid.isNotBlank() && monopolyRoom?.hostUid == currentUid
        }

        MonopolyMatchWorkspaceScreen(
            uiState = monopolyUiState,
            canLocalControlTurn = matchState != null && monopolyViewModel.canLocalUserControlActiveTurn(monopolyUiState, matchState),
            canLocalBidAuction = matchState != null && monopolyViewModel.canLocalUserBidInAuction(monopolyUiState, matchState),
            soundEnabled = uiState.soundEnabled,
            showChatButton = monopolyRoom != null && monopolyUiState.isOnline,
            unreadChatCount = uiState.roomChatState.unreadCount,
            onToggleSound = viewModel::toggleSoundEnabled,
            onOpenChat = {
                showMonopolyChat = true
                viewModel.setRoomChatOpen(true)
            },
            onBoardSpaceTapped = monopolyViewModel::onBoardSpaceTapped,
            onDismissInspectedSpace = monopolyViewModel::dismissInspectedSpace,
            onDismissHandoff = monopolyViewModel::dismissHandoff,
            onRollDice = monopolyViewModel::onRollDice,
            onPayJailBail = monopolyViewModel::onPayJailBail,
            onUseJailCard = monopolyViewModel::onUseJailCard,
            onBuyProperty = monopolyViewModel::onBuyProperty,
            onDeclineProperty = monopolyViewModel::onDeclineProperty,
            onPlaceAuctionBid = monopolyViewModel::onPlaceAuctionBid,
            onPassAuction = monopolyViewModel::onPassAuction,
            onBuildHouse = monopolyViewModel::onBuildHouse,
            onSellHouse = monopolyViewModel::onSellHouse,
            onMortgage = monopolyViewModel::onMortgageProperty,
            onUnmortgage = monopolyViewModel::onUnmortgageProperty,
            onOpenTradeDrawer = { monopolyViewModel.openTradeDrawer() },
            onCloseTradeDrawer = monopolyViewModel::closeTradeDrawer,
            onSelectTradePartner = monopolyViewModel::selectTradePartner,
            onTradeOfferCashChange = monopolyViewModel::setTradeOfferCash,
            onTradeRequestCashChange = monopolyViewModel::setTradeRequestCash,
            onTradeOfferJailChange = monopolyViewModel::setTradeOfferJailCards,
            onTradeRequestJailChange = monopolyViewModel::setTradeRequestJailCards,
            onSubmitTradeOffer = monopolyViewModel::submitTradeDraft,
            onRespondTrade = monopolyViewModel::onRespondToTrade,
            onSettleDebt = monopolyViewModel::onSettleDebt,
            onDeclareBankruptcy = monopolyViewModel::onDeclareBankruptcy,
            onEndTurn = monopolyViewModel::onEndTurn,
            onToggleLogs = monopolyViewModel::toggleLogsDialog,
            onToggleRules = monopolyViewModel::toggleRulesDialog,
            onConcludeByNetWorth = monopolyViewModel::onConcludeByNetWorth,
            onPlayAgain = { monopolyViewModel.startPassAndPlayMatch() },
            onDismissDrawnCard = monopolyViewModel::dismissDrawnCard,
            onReopenLastDrawnCard = monopolyViewModel::reopenLastDrawnCard,
            onToggleTradeEquityCalculator = { monopolyViewModel.toggleTradeEquityCalculator() },
            onApplyTradeCashBalance = monopolyViewModel::applyTradeCashBalance,
            onLeaveMatch = { ctx.exitGameToHub(GameCatalog.MONOPOLY_ID, monopolyViewModel::leaveActiveMatch) },
            isCurrentUserHost = isHostOfMonopoly,
            onTerminateHostMatch = { ctx.terminateHostGameToHub(monopolyViewModel::leaveActiveMatch) },
            onLeaveKeepOpen = if (monopolyUiState.isOnline) {
                { ctx.leaveGameKeepOpenToHub(monopolyViewModel::leaveActiveMatch) }
            } else {
                null
            },
        )
        if (showMonopolyChat && monopolyRoom != null) {
            RoomChatModalSheet(
                roomCode = monopolyRoom.roomCode,
                currentUid = currentUid,
                chatState = uiState.roomChatState,
                onSendMessage = viewModel::sendRoomChatMessage,
                onClearError = viewModel::clearRoomChatError,
                onDismiss = {
                    showMonopolyChat = false
                    viewModel.setRoomChatOpen(false)
                },
            )
        }
        if (matchState?.phaseEnum() == MonopolyPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }

    composable(GuildHallRoutes.CATAN_TUTORIAL) {
        CatanTutorialScreen(
            onBack = ctx::popBack,
            onCompleted = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.CATAN_ID))
                catanViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.CATAN_MATCH)
            },
        )
    }

    composable(GuildHallRoutes.CATAN_PASS_AND_PLAY) {
        val catanUiState by catanViewModel.uiState.collectAsStateWithLifecycle()
        CatanPassAndPlayLobbyScreen(
            uiState = catanUiState,
            onBack = ctx::popBack,
            onSetPlayerCount = catanViewModel::setPlayerCount,
            onUpdateSeatName = catanViewModel::updateSeatName,
            onToggleSeatBot = catanViewModel::toggleSeatBot,
            onSetBoardPreset = catanViewModel::setBoardPreset,
            onSetFriendlyRobber = catanViewModel::setFriendlyRobber,
            onSetHarborMasterEnabled = catanViewModel::setHarborMasterEnabled,
            onSetGoldHexesEnabled = catanViewModel::setGoldHexesEnabled,
            onSetTargetVp = catanViewModel::setTargetVictoryPoints,
            onSetBotDifficulty = catanViewModel::setBotDifficulty,
            onResumeSavedMatch = {
                if (catanViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.CATAN_MATCH)
                }
            },
            onDiscardSavedMatch = catanViewModel::discardSavedLocalMatch,
            onStartMatch = {
                catanViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.CATAN_MATCH)
            },
        )
    }

    composable(GuildHallRoutes.CATAN_NEARBY) {
        val catanUiState by catanViewModel.uiState.collectAsStateWithLifecycle()
        val catanNearbyState by catanViewModel.nearbyState.collectAsStateWithLifecycle()
        CatanNearbyLobbyScreen(
            uiState = catanUiState,
            nearbyState = catanNearbyState,
            onBack = {
                catanViewModel.stopNearbySession()
                ctx.popBack()
            },
            onHostTable = catanViewModel::hostNearbyTable,
            onScanTables = catanViewModel::scanNearbyTables,
            onConnectTable = catanViewModel::connectToNearbyTable,
            onStopNearby = catanViewModel::stopNearbySession,
            onSetPlayerCount = catanViewModel::setPlayerCount,
            onSetBoardPreset = catanViewModel::setBoardPreset,
            onSetFriendlyRobber = catanViewModel::setFriendlyRobber,
            onSetHarborMasterEnabled = catanViewModel::setHarborMasterEnabled,
            onSetGoldHexesEnabled = catanViewModel::setGoldHexesEnabled,
            onSetTargetVp = catanViewModel::setTargetVictoryPoints,
            onSetBotDifficulty = catanViewModel::setBotDifficulty,
            onSetVoiceEnabled = catanViewModel::setNearbyVoiceChatEnabled,
            onStartNearbyMatch = {
                catanViewModel.startNearbyMatchAsHost()
                ctx.navigateSingleTop(GuildHallRoutes.CATAN_MATCH)
            },
        )
    }

    composable(GuildHallRoutes.CATAN_MATCH) {
        val uiState by ctx.uiState
        val catanUiState by catanViewModel.uiState.collectAsStateWithLifecycle()
        val catanNearbyState by catanViewModel.nearbyState.collectAsStateWithLifecycle()
        val catanRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.CATAN_ID }
        val currentUid = ctx.currentFirebaseUid()
        val matchState = catanUiState.matchState
        var showCatanChat by remember { mutableStateOf(false) }
        val isHostOfCatan = when {
            catanUiState.isOnline -> currentUid.isNotBlank() && catanRoom?.hostUid == currentUid
            catanUiState.isNearby -> catanNearbyState.role == NearbyRole.HOST
            else -> true
        }

        CatanMatchWorkspaceScreen(
            uiState = catanUiState,
            soundEnabled = uiState.soundEnabled,
            unreadChatCount = uiState.roomChatState.unreadCount,
            onToggleSound = viewModel::toggleSoundEnabled,
            onOpenOnlineChat = {
                if (catanRoom != null && catanUiState.isOnline) {
                    showCatanChat = true
                    viewModel.setRoomChatOpen(true)
                }
            },
            onVertexTapped = catanViewModel::onBoardVertexTapped,
            onEdgeTapped = catanViewModel::onBoardEdgeTapped,
            onHexTapped = catanViewModel::onBoardHexTapped,
            onRollDice = catanViewModel::rollDice,
            onEndTurn = catanViewModel::endTurn,
            onSelectBuildTool = catanViewModel::selectBuildTool,
            onBuyDevCard = catanViewModel::buyDevCard,
            onOpenTradeDrawer = { catanViewModel.openTradeDrawer() },
            onHarborTapped = catanViewModel::openMaritimeTradeForHarbor,
            onConfirmBoardPin = catanViewModel::confirmPendingBoardPin,
            onCancelBoardPin = catanViewModel::cancelPendingBoardPin,
            onUndoSetup = catanViewModel::undoSetupSettlement,
            onClaimGoldResources = catanViewModel::claimGoldResources,
            onOpenCounterTrade = catanViewModel::openCounterTrade,
            onTogglePipHeatmap = catanViewModel::togglePipHeatmap,
            onSetShowTacticalStats = catanViewModel::setShowTacticalStatsSheet,
            onCloseTradeDrawer = catanViewModel::closeTradeDrawer,
            onSelectTradeTab = catanViewModel::setTradeTab,
            onSelectTradeTarget = catanViewModel::setTradeTarget,
            onAdjustOffering = catanViewModel::adjustTradeOffering,
            onAdjustRequesting = catanViewModel::adjustTradeRequesting,
            onSubmitPlayerTrade = catanViewModel::submitPlayerTradeOffer,
            onSelectMaritimeGive = catanViewModel::setMaritimeGive,
            onSelectMaritimeReceive = catanViewModel::setMaritimeReceive,
            onExecuteMaritimeTrade = catanViewModel::executeMaritimeTrade,
            onRespondTrade = catanViewModel::respondToTrade,
            onFinalizeTrade = catanViewModel::finalizeTradeWith,
            onCancelTrade = catanViewModel::cancelActiveTrade,
            onSetShowDevCards = catanViewModel::setShowDevCardsSheet,
            onPlayKnight = catanViewModel::playKnight,
            onPlayRoadBuilding = catanViewModel::playRoadBuilding,
            onOpenDevPrompt = catanViewModel::openDevCardPrompt,
            onPlayYearOfPlenty = catanViewModel::playYearOfPlenty,
            onPlayMonopoly = catanViewModel::playMonopoly,
            onDismissDevReveal = catanViewModel::dismissDevRevealDialog,
            onConfirmDiscard = catanViewModel::submitDiscard,
            onStealVictim = catanViewModel::stealFromPlayer,
            onDismissHandoff = catanViewModel::dismissHandoff,
            onSetShowLogs = catanViewModel::setShowLogsDialog,
            onSetShowRules = catanViewModel::setShowRulesDialog,
            onSetShowBuildCosts = catanViewModel::setShowBuildCostsDialog,
            onClearError = catanViewModel::clearError,
            onPlayAgain = { catanViewModel.startPassAndPlayMatch() },
            onLeaveTable = { ctx.exitGameToHub(GameCatalog.CATAN_ID, catanViewModel::leaveMatch) },
            isCurrentUserHost = isHostOfCatan,
            onTerminateHostMatch = { ctx.terminateHostGameToHub(catanViewModel::leaveMatch) },
            onLeaveKeepOpen = if (catanUiState.isOnline) {
                { ctx.leaveGameKeepOpenToHub(catanViewModel::leaveMatch) }
            } else {
                null
            },
        )
        if (showCatanChat && catanRoom != null) {
            RoomChatModalSheet(
                roomCode = catanRoom.roomCode,
                currentUid = currentUid,
                chatState = uiState.roomChatState,
                onSendMessage = viewModel::sendRoomChatMessage,
                onClearError = viewModel::clearRoomChatError,
                onDismiss = {
                    showCatanChat = false
                    viewModel.setRoomChatOpen(false)
                },
            )
        }
        if (matchState?.phase == CatanPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }
}
