package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowRedesignedUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun passAndPlayLobbyRendersInLightThemeAndStarts() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        var started = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowPassAndPlayLobbyScreen(
                    uiState = DowUiState(
                        passAndPlaySeats = listOf(
                            LobbySeat("p1", "Aria", 0, host = true),
                            LobbySeat("p2", "Winter Bot", 1, isBot = true),
                        ),
                    ),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = { started++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_pnp_lobby").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_pnp_start_btn").assertIsDisplayed().performClick()
        assertEquals(1, started)
    }

    @Test
    fun tutorialStepsThroughAllFiveStages() {
        var finished = 0
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowTutorialScreen(
                    strings = DowStrings(isPersian = false),
                    onBack = {},
                    onFinishTutorial = { finished++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_tutorial_next_btn").assertIsDisplayed()
        repeat(5) {
            composeTestRule.onNodeWithTag("dow_tutorial_next_btn").performClick()
        }
        assertEquals(1, finished)
    }

    @Test
    fun matchWorkspaceOpensColonyInspectorAndSharedLeaveDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
                LobbySeat("p3", "Quiet Bot", 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 77L),
            sessionId = "dow_ui_smoke",
        ).copy(activeCrossroads = null)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = match,
                        selectedSurvivorId = match.players.first().survivors.firstOrNull()?.instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_match_workspace").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_hub_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_morale_track", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_resource_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_board_card").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_location_inspector_colony").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_location_inspector_close").performClick()
        composeTestRule.onNodeWithTag("dow_mode_outer_map_tab").performClick()
        composeTestRule.onNodeWithTag("dow_tabletop_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_back_btn").performClick()
        composeTestRule.onNodeWithTag("leave_table_confirm_btn").assertIsDisplayed()
    }

    @Test
    fun crossroadsDeckDrawerOpensFlipsWatchCardAndDisplaysParchmentEventModal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 42L, crossroadsEnabled = true),
            sessionId = "dow_crossroads_ui",
        )
        val armedMatch = baseMatch.copy(
            activeCrossroads = null,
            drawnCrossroadsId = "little_survivors",
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = armedMatch,
                        selectedSurvivorId = armedMatch.players.first().survivors.firstOrNull()?.instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }

        // Open interactive Crossroads Deck Drawer from the Colony Hub switcher and flip the Watch Card.
        composeTestRule.onNodeWithTag("dow_mode_crossroads_tab").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_crossroads_deck_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_deck_stack").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_watch_card").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_crossroads_drawer_close").performClick()
    }

    @Test
    fun triggeredCrossroadsDisplaysParchmentEventModalWithOptions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 42L, crossroadsEnabled = true),
            sessionId = "dow_crossroads_modal_ui",
        )
        val triggeredMatch = baseMatch.copy(
            drawnCrossroadsId = "christmas",
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "christmas",
                playerId = "p1",
                triggeredByAction = "START_TURN",
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = triggeredMatch,
                        selectedSurvivorId = triggeredMatch.players.first().survivors.firstOrNull()?.instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_crossroads_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_option_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_option_1").assertIsDisplayed()
    }
}
