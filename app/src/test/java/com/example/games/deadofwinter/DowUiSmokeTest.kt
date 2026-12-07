package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowBoardCanvas
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w915dp-h412dp-xxhdpi")
class DowUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val application: Application = ApplicationProvider.getApplicationContext()

    private fun matchState() = DowEngine.createNewMatch(
        seats = (0 until 3).map { index ->
            LobbySeat(
                id = "ui_p$index",
                name = "Survivor $index",
                colorIndex = index,
                isBot = index > 0,
            )
        },
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(
            includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
            modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name, DowModule.IMPROVEMENTS.name),
            variants = listOf(DowVariant.BETRAYAL.name),
            scenarioId = "home_sweet_home",
            crossroadsEnabled = true,
        ),
        random = Random(11),
    )

    @Test
    fun boardRendersAndZoomControlsWork() {
        val state = matchState()
        composeRule.setContent {
            GuildHallTheme {
                DowBoardCanvas(
                    state = state,
                    strings = DowStrings(false),
                    selectedSurvivorId = null,
                    selectedLocationId = null,
                    onLocationTap = {},
                    onSurvivorTap = {},
                )
            }
        }
        composeRule.onNodeWithTag("dead_of_winter_board").assertIsDisplayed()
        composeRule.onNodeWithText("+").performClick()
        composeRule.onNodeWithText("FIT").performClick()
    }

    @Test
    fun lobbyRendersSeatsSettingsAndStart() {
        val vm = DowSessionViewModel(application)
        val strings = DowStrings(false)
        val uiState = vm.uiState.value.copy(
            passAndPlaySeats = listOf(
                LobbySeat("me", "Reza", 0, host = true),
                LobbySeat("bot", "Winter Bot", 1, isBot = true),
            ),
            settings = DowGameSettings(scenarioId = "home_sweet_home"),
        )
        composeRule.setContent {
            GuildHallTheme {
                DowPassAndPlayLobbyScreen(
                    uiState = uiState,
                    strings = strings,
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = {},
                    onOpenArchive = {},
                )
            }
        }
        composeRule.onNodeWithText("Start the Story").assertIsDisplayed()
        composeRule.onNodeWithText("Reza").assertIsDisplayed()
        composeRule.onAllNodesWithText("Home Sweet Home")[0].assertIsDisplayed()
    }

    @Test
    fun matchWorkspaceRendersBoardHudAndActions() {
        val vm = DowSessionViewModel(application)
        val state = matchState()
        val uiState = DowUiState(
            localPlayerId = state.players.first().id,
            localDisplayName = state.players.first().name,
            gameState = state,
            viewingPlayerId = state.players.first().id,
        )
        composeRule.setContent {
            GuildHallTheme {
                DowMatchWorkspaceScreen(
                    uiState = uiState,
                    nearbyState = com.example.core.multiplayer.nearby.NearbyConnectionUiState(),
                    strings = DowStrings(false),
                    viewModel = vm,
                    soundEnabled = true,
                    onToggleSound = {},
                    onExitToHub = {},
                )
            }
        }
        composeRule.onNodeWithTag("dead_of_winter_board").assertIsDisplayed()
        composeRule.onNodeWithText("DEAD OF WINTER").assertIsDisplayed()
        composeRule.onNodeWithText("Move").assertIsDisplayed()
        composeRule.onNodeWithText("End Turn").assertIsDisplayed()
    }

    @Test
    fun tutorialAdvancesAfterAnswering() {
        val strings = DowStrings(false)
        composeRule.setContent {
            GuildHallTheme {
                DowTutorialScreen(
                    strings = strings,
                    onFinishTutorial = {},
                    onBack = {},
                )
            }
        }
        composeRule.onAllNodesWithText("The Colony")[0].assertIsDisplayed()
        composeRule.onNodeWithText("Protect morale above all.").performClick()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onAllNodesWithText("Action Dice")[0].assertIsDisplayed()
    }

    @Test
    fun archiveShowsStoriesCharactersAndCrossroads() {
        val strings = DowStrings(false)
        composeRule.setContent {
            GuildHallTheme {
                DowArchiveDialog(
                    strings = strings,
                    initialTab = DowArchiveTab.STORIES,
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("A New Beginning").assertIsDisplayed()
        composeRule.onNodeWithText("Characters").performClick()
        composeRule.onNodeWithText("Alexis Grey").assertIsDisplayed()
        composeRule.onNodeWithText("Crossroads").performClick()
        composeRule.onNodeWithText("Abandoned").assertIsDisplayed()
    }
}
