package com.example.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.GuildHallRoutes
import com.example.core.missions.MissionEvent
import com.example.core.registry.GameCatalog
import com.example.games.wingspan.ui.screens.WingspanMatchScreen
import com.example.games.wingspan.ui.screens.WingspanSetupScreen
import com.example.games.wingspan.ui.screens.WingspanTutorialScreen
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel

/** Registers navigation destinations for Wingspan (local Pass-and-Play with Smart Bots). */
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
                ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY)
            },
        )
    }

    composable(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY) {
        val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
        WingspanSetupScreen(
            uiState = wingspanUiState,
            onToggleExpansion = wingspanViewModel::toggleExpansion,
            onSelectAllExpansions = wingspanViewModel::selectAllExpansions,
            onClearExpansions = { wingspanViewModel.setExpansions(emptySet()) },
            onSetPlayerCount = wingspanViewModel::setPlayerCount,
            onUpdateSeatName = wingspanViewModel::updateSeatName,
            onToggleSeatBot = wingspanViewModel::toggleSeatBot,
            onCycleBotDifficulty = wingspanViewModel::cycleSeatBotDifficulty,
            onStartMatch = {
                wingspanViewModel.startMatch()
                ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_MATCH)
            },
            onOpenTutorial = { ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_TUTORIAL) },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.WINGSPAN_MATCH) {
        val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
        WingspanMatchScreen(
            uiState = wingspanUiState,
            viewModel = wingspanViewModel,
            onBack = ctx::popBack,
            onExitToHub = { ctx.exitGameToHub(GameCatalog.WINGSPAN_ID, wingspanViewModel::leaveMatch) },
        )
    }
}
