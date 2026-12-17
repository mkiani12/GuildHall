package com.example.games.wingspan

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.ui.screens.WingspanMatchScreen
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class WingspanDebugUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        WingspanDebug.resetForTests()
        WingspanDebugScenarios.resetCacheForTests()
    }

    @Test
    fun fullDebugGameRunsThroughLiveMatchUiToFinalCeremony() {
        val viewModel = WingspanSessionViewModel(ApplicationProvider.getApplicationContext())
        assertTrue(viewModel.loadDebugScenario("full_game_base_2p"))
        val start = viewModel.uiState.value.matchState!!
        assertEquals(GamePhase.PLAYING, start.phase)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_match_screen").assertExists()

        var steps = 0
        while (viewModel.uiState.value.matchState?.phase == GamePhase.PLAYING && steps < 100) {
            val res = viewModel.debugStepOnce()
            assertNotNull("step $steps returned null", res)
            assertTrue("step $steps rejected: ${res!!.error}", res.ok)
            steps += 1
            composeTestRule.waitForIdle()
        }
        // Base 2-player = 2 players × 26 turns.
        assertEquals(52, steps)
        val finalState = viewModel.uiState.value.matchState!!
        assertEquals(GamePhase.GAME_OVER, finalState.phase)
        assertEquals(4, finalState.roundGoalResults.size)
        assertEquals(52, finalState.actionCounter)
        assertTrue("invariant issues: ${WingspanDebug.issues.value}", WingspanDebug.issues.value.isEmpty())

        // End-game ceremony must appear automatically on the live UI.
        composeTestRule.waitForIdle()
        val endNodes = composeTestRule.onAllNodesWithTag("wingspan_end_dialog").fetchSemanticsNodes()
        assertTrue("End game dialog was not shown", endNodes.isNotEmpty())
        val logText = WingspanDebug.exportText()
        assertTrue("final standings not logged", logText.contains("Final standings"))
        assertTrue("round transitions not logged", logText.contains("Round 1 → 2"))
        assertTrue("round transitions not logged", logText.contains("Round 3 → 4"))
    }

    @Test
    fun debugPanelOpensStepsScenarioAndShowsLogs() {
        val viewModel = WingspanSessionViewModel(ApplicationProvider.getApplicationContext())
        assertTrue(viewModel.loadDebugScenario("round1_last_turn"))
        val before = viewModel.uiState.value.matchState!!
        assertEquals(1, before.round)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_debug_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_debug_panel").assertExists()
        composeTestRule.onNodeWithTag("wingspan_debug_tab_autoplay").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_debug_step_btn").performClick()
        composeTestRule.waitForIdle()
        val afterStep = viewModel.uiState.value.matchState!!
        assertEquals(before.actionCounter + 1, afterStep.actionCounter)
        assertEquals(2, afterStep.round)
        assertEquals(1, viewModel.uiState.value.debugStepsPlayed)

        // Scenario loader from the panel.
        composeTestRule.onNodeWithTag("wingspan_debug_tab_scenarios").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_debug_group_ENDINGS").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_debug_scenario_game_over_base").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GamePhase.GAME_OVER, viewModel.uiState.value.matchState!!.phase)
        assertEquals("game_over_base", viewModel.uiState.value.debugScenarioId)
        assertTrue(WingspanDebug.snapshot().isNotEmpty())
    }
}
