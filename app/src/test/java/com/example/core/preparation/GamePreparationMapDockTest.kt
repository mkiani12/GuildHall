package com.example.core.preparation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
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

    @Test
    @Config(sdk = [36], qualifiers = "w850dp-h392dp-land")
    fun colorDraftDockShowsActivePickerTakenOwnerAndPickOrderRail() {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, avatarId = 1, isBot = true),
            LobbySeat("p3", "Marshal Aria", 2, avatarId = 2, isBot = true),
            LobbySeat("p4", "General Nova", 3, avatarId = 3, isBot = true),
            LobbySeat("p5", "Colonel Raine", 4, avatarId = 4, isBot = true),
            LobbySeat("p6", "Field Marshal", 5, avatarId = 5, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        // Pick order: Raine #1, Commander #2, Nova #3, Field Marshal #4, Vance #5, Aria #6.
        prep = GamePreparationEngine.rollDie(prep, "p5", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 5).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p4", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p6", forcedRoll = 3).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 1).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p5", 4).getOrThrow()

        var picked: Pair<String, Int>? = null
        composeTestRule.setContent {
            GuildHallTheme {
                GamePreparationMapDock(
                    state = prep,
                    localSeatId = "p1",
                    isPassAndPlay = true,
                    isHostOrLocal = true,
                    isPersian = false,
                    onRollDie = {},
                    onPickColor = { seatId, colorIndex -> picked = seatId to colorIndex },
                    onLaunchMatch = {},
                    onCancel = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("prep_color_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_pick_order_rail").assertIsDisplayed()
        // The live map stays behind the dock; collapsing it still reveals the full map in one tap.
        composeTestRule.onNodeWithTag("prep_map_dock_collapse_btn").assertIsDisplayed()
        for (colorIndex in 0..5) {
            composeTestRule.onNodeWithTag("prep_color_option_$colorIndex").assertIsDisplayed()
        }
        // Taken colors stay disabled; any unchosen color remains selectable and swaps colors
        // immediately if another waiting commander currently holds it.
        composeTestRule.onNodeWithTag("prep_color_option_4").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("prep_color_option_1").assertIsEnabled().performClick()
        assertEquals("p1" to 1, picked)
        composeTestRule.onNodeWithContentDescription("Jade — tap to pick").assertExists()

        composeTestRule.onNodeWithText("Commander picks a color").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick #2 of 6 → plays Turn #5").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Plum — taken by Colonel Raine").assertExists()
        composeTestRule.onNodeWithText("Pick a color above to lock it in").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 of 6 colors drafted · last picker starts Turn #1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_order_rail_p5").assertExists()
        composeTestRule.onNodeWithContentDescription("Colonel Raine picked Plum").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w850dp-h392dp-land")
    fun multiHumanDraftKeepsJustPickedGreenAsYourColorDuringHandoff() {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, avatarId = 1, isBot = false),
            LobbySeat("p3", "Marshal Aria", 2, avatarId = 2, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        // Pick order: General Vance #1, Commander #2, Marshal Aria #3.
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p2", 1).getOrThrow()
        assertEquals("p1", prep.activePickerSeatId)
        assertEquals("p2", prep.passAndPlaySelfSeatId())

        composeTestRule.setContent {
            GuildHallTheme {
                GamePreparationMapDock(
                    state = prep,
                    localSeatId = prep.passAndPlaySelfSeatId(),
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
        composeTestRule.waitForIdle()

        // Next human picker is named, while the self color chip stays on the locked green.
        composeTestRule.onNodeWithText("Commander picks a color").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pass to Commander — pick a color above").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Your color: Jade").assertExists()
        composeTestRule.onNodeWithContentDescription("Jade — taken by General Vance").assertExists()
        // Crimson belongs to the next picker now; it must not be presented as the just-picked
        // commander's own color or as a "Keep your color" tile.
        composeTestRule.onNodeWithText("Keep your color").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Crimson — your current color").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Crimson — tap to pick").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w850dp-h392dp-land")
    fun orderRevealShowsSelfColorSummaryAndYouMarkers() {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, avatarId = 1, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p1", 0).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p2", 1).getOrThrow()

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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prep_self_color_row").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Your color: Commander, Crimson · Turn #2")
            .assertExists()
        composeTestRule.onNodeWithTag("prep_turn_order_row_2_p1").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w850dp-h392dp-land")
    fun diceRollDockCanScrollToRevealAllSixCommanders() {
        val seats = listOf(
            LobbySeat("p1", "Guild Player", 0, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, avatarId = 1, isBot = true),
            LobbySeat("p3", "Marshal Aria", 2, avatarId = 2, isBot = true),
            LobbySeat("p4", "General Nova", 3, avatarId = 3, isBot = true),
            LobbySeat("p5", "Colonel Raine", 4, avatarId = 4, isBot = true),
            LobbySeat("p6", "Field Marshal", 5, avatarId = 5, isBot = true),
        )
        val prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Field Marshal").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prep_overlay_list").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Field Marshal").assertExists()
    }
}
