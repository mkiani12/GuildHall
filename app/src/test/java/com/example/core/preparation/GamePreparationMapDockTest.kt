package com.example.core.preparation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GamePreparationMapDockTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun samplePreparation(): GamePreparationState {
        val seats = listOf(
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
        return GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
    }

    @Test
    fun dockCollapsesToPullTabAndExpandsAgain() {
        val prep = samplePreparation()
        composeTestRule.setContent {
            GuildHallTheme {
                GamePreparationMapDock(
                    state = prep,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = false,
                    onRollDie = {},
                    onPickColor = { _, _ -> },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("prep_map_dock_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_map_dock_collapsed").assertDoesNotExist()

        composeTestRule.onNodeWithTag("prep_map_dock_collapse_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prep_map_dock_collapsed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_map_dock_panel").assertDoesNotExist()

        composeTestRule.onNodeWithTag("prep_map_dock_collapsed").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prep_map_dock_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_map_dock_collapsed").assertDoesNotExist()
    }

    @Test
    fun preparationRollUsesTheAttackStyle3DTumblingDie() {
        val prepState = mutableStateOf(samplePreparation())
        composeTestRule.setContent {
            GuildHallTheme {
                GamePreparationMapDock(
                    state = prepState.value,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = false,
                    onRollDie = {},
                    onPickColor = { _, _ -> },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Attacker 3D die 4").assertDoesNotExist()

        prepState.value = GamePreparationEngine.rollDie(
            state = prepState.value,
            seatId = "p1",
            forcedRoll = 4,
        ).getOrThrow()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Attacker 3D die 4").assertExists()
    }
}
