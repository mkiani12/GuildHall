package com.example.games.risk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskWorldMapCanvas
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskWorldMapCanvasTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createSampleState() = RiskEngine.createNewMatch(
        seats = listOf(
            LobbySeat(id = "p1", name = "Commander A", colorIndex = 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat(id = "p2", name = "Commander B", colorIndex = 1, ready = true, host = false, avatarId = 1, isBot = true),
            LobbySeat(id = "p3", name = "Commander C", colorIndex = 2, ready = true, host = false, avatarId = 2, isBot = true),
        ),
        mode = GameMode.PASS_AND_PLAY,
        victoryMode = RiskVictoryMode.WORLD_DOMINATION,
        setupStyle = RiskSetupStyle.AUTO_DEAL,
        random = Random(77),
    )

    @Test
    fun worldMapRendersControlsZoomsInRevealsMiniMapAndResetsCleanly() {
        val state = createSampleState()
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "alaska",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Canvas, continent ribbon, visual data layer toggle, faction legend, and zoom controls render cleanly
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_continent_jump_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_in").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_out").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_jump_${RiskContinent.NORTH_AMERICA.id}").assertIsDisplayed()

        // Toggle visual data layer between Flags and Clean modes without crashing
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()

        // Zooming in reveals the interactive mini-map radar and reset button
        composeTestRule.onNodeWithTag("risk_map_zoom_in").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").assertIsDisplayed()

        // Resetting zoom returns cleanly to full globe view and restores the faction legend
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()

        // Quick Continent Jump focuses Europe and brings up the mini-map radar
        composeTestRule.onNodeWithTag("risk_jump_${RiskContinent.EUROPE.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
    }
}

