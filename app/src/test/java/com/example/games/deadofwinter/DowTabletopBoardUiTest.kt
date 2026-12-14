package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fullscreen board mode: the whole table (every outskirts dossier + the colony board) is on
 * one zoomable camera, with no location rail, and exits back to the normal match chrome.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowTabletopBoardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun mountWorkspace() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 77L),
            sessionId = "dow_board_ui",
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
        composeTestRule.onNodeWithTag("dow_mode_board_tab").performClick()
        composeTestRule.onNodeWithTag("dow_board_mode_screen").assertIsDisplayed()
    }

    @Test
    fun boardModeShowsEveryLocationAndTheColonyBoardAtOnce() {
        mountWorkspace()
        listOf(
            "grocery_store", "school", "gas_station",
            "police_station", "hospital", "library",
        ).forEach { id ->
            composeTestRule.onNodeWithTag("dow_dossier_card_$id").assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("dow_colony_board_card").assertIsDisplayed()
        // Fullscreen: the old match chrome and the location rail are gone...
        assertTrue(
            composeTestRule.onAllNodesWithTag("dow_mode_board_tab").fetchSemanticsNodes().isEmpty(),
        )
        // ...but the standalone board carries its own status bar and embedded command deck.
        composeTestRule.onNodeWithTag("dow_board_status_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_command_deck").assertIsDisplayed()
    }

    @Test
    fun boardExitReturnsToTheMatchChrome() {
        mountWorkspace()
        composeTestRule.onNodeWithTag("dow_board_exit").performClick()
        composeTestRule.onNodeWithTag("dow_colony_hub_screen").assertIsDisplayed()
    }

    @Test
    fun tappingTheSearchWellOpensTheLocationInspector() {
        mountWorkspace()
        composeTestRule.onNodeWithTag("dow_dossier_search_grocery_store", useUnmergedTree = true).performClick()
        // Zone taps are dispatched after the double-tap timeout so zoom never fires them early.
        composeTestRule.waitUntil(4000) {
            composeTestRule.onAllNodesWithTag("dow_location_inspector_grocery_store")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun doubleTapZoomsTheCameraAndReadoutUpdates() {
        mountWorkspace()
        composeTestRule.onNodeWithTag("dow_board_camera").performTouchInput { doubleClick(center) }
        composeTestRule.waitUntil(4000) {
            composeTestRule.onAllNodesWithText("3.2×").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tappingAColonyDoorOpensTheDoorSheet() {
        mountWorkspace()
        composeTestRule.onNodeWithTag("dow_colony_board_door_0", useUnmergedTree = true).performClick()
        composeTestRule.waitUntil(4000) {
            composeTestRule.onAllNodesWithTag("dow_board_door_sheet").fetchSemanticsNodes().isNotEmpty()
        }
    }
}