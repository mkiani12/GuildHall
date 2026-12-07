package com.example.games.risk

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.viewmodel.RiskUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class RiskPreparationCommandDockTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val seats = listOf(
        LobbySeat(
            id = "p1",
            name = "Commander A",
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = 0,
            isBot = false,
        ),
        LobbySeat(
            id = "p2",
            name = "Commander B",
            colorIndex = 1,
            ready = true,
            host = false,
            avatarId = 1,
            isBot = true,
        ),
    )

    private fun revisedMatch() = RiskEngine.createNewMatch(
        seats = seats,
        mode = GameMode.PASS_AND_PLAY,
        victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
        random = Random(9),
    )

    private fun preparation(): GamePreparationState = GamePreparationEngine.createPreparation(
        gameId = GameCatalog.RISK_ID,
        mode = GameMode.PASS_AND_PLAY.name,
        seats = seats,
    )

    @Config(sdk = [36], qualifiers = "w1280dp-h720dp-land")
    @Test
    fun revisedCapitalDockIsVisibleNormally() {
        renderScreen(activePreparation = null)
        composeTestRule
            .onNodeWithText("establish your Home Capital", substring = true)
            .assertExists()
    }

    @Config(sdk = [36], qualifiers = "w1280dp-h720dp-land")
    @Test
    fun revisedCapitalDockIsHiddenWhileThePreparationSidebarOwnsTheEdge() {
        renderScreen(activePreparation = preparation())
        composeTestRule
            .onNodeWithText("establish your Home Capital", substring = true)
            .assertDoesNotExist()
    }

    private fun renderScreen(activePreparation: GamePreparationState?) {
        composeTestRule.setContent {
            GuildHallTheme {
                RiskMatchWorkspaceScreen(
                    uiState = RiskUiState(
                        gameState = revisedMatch(),
                        activePreparation = activePreparation,
                        viewingPlayerId = "p1",
                    ),
                    soundEnabled = true,
                    roomChatState = RoomChatUiState(),
                    onToggleSound = {},
                    onTerritoryTapped = {},
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onDismissBattleAnimation = {},
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onToggleCardSelection = {},
                    onAutoPickCardSet = {},
                    onConfirmTradeCards = {},
                    onSetCardsSheetOpen = {},
                    onSetMissionDialogOpen = {},
                    onSetRulesDialogOpen = {},
                    onToggleBattleLog = {},
                    onRevealPrivacyCurtain = {},
                    onClearSelection = {},
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onRematchPassAndPlay = {},
                    onExitToHub = {},
                )
            }
        }
    }
}
