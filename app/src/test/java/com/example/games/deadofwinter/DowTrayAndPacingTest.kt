package com.example.games.deadofwinter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowCommandDeckPanel
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Free command-deck swipe plus the readable bot pacing contract.
 *
 * The deck tests drive the real composable: the drag handle is the grab surface, the deck rests at
 * collapsed / half / full, and the chevron must always be able to bring it back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowTrayAndPacingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun match(seed: Long = 911L): DowGameState = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = false),
        sessionId = "dow_tray_pacing_$seed",
    ).copy(activeCrossroads = null)

    private fun showDeck(state: DowGameState) {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DowCommandDeckPanel(
                        state = state,
                        viewer = state.players.first(),
                        isMyTurn = true,
                        selectedSurvivorId = state.players.first().livingSurvivors().firstOrNull()?.instanceId,
                        selectedDieIndex = 0,
                        selectedCardIds = emptyList(),
                        canHostKick = false,
                        strings = DowStrings(isPersian = false),
                        onSelectDie = {},
                        onSelectSurvivor = {},
                        onToggleCard = {},
                        onAttackZombie = {},
                        onSearch = {},
                        onBarricade = {},
                        onCleanWaste = {},
                        onUseAbility = {},
                        onPlayItem = { _, _ -> },
                        onAddSelectedToCrisis = {},
                        onSpendFood = { _, _ -> },
                        onBuildImprovement = {},
                        onContainRaxxon = {},
                        onVoteToExile = {},
                        onKickPlayer = {},
                        onEndTurn = {},
                        onResolveColonyPhase = {},
                        modifier = Modifier.fillMaxSize(),
                        swipeResizable = true,
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertRest(rest: String) {
        composeTestRule.onNodeWithTag("dow_command_deck")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, rest))
    }

    @Test
    fun `drag handle grows the deck and release snaps to full while the chevron still cycles rests`() {
        showDeck(match())

        // The old three-step Full/Half chip is gone; the handle and chevron are always present.
        composeTestRule.onNodeWithTag("dow_tray_fullscreen_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_tray_drag_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_command_deck_toggle_btn").assertIsDisplayed()
        assertRest("HALF")

        val beforeTop = composeTestRule.onNodeWithTag("dow_tray_drag_handle")
            .fetchSemanticsNode().boundsInRoot.top

        // Finger-follow upward, then release: the nearest rest is FULL.
        composeTestRule.onNodeWithTag("dow_tray_drag_handle").performTouchInput {
            swipe(
                start = center,
                end = Offset(center.x, center.y - 1_200f),
                durationMillis = 300L,
            )
        }
        composeTestRule.waitForIdle()

        assertRest("FULL")
        val fullTop = composeTestRule.onNodeWithTag("dow_tray_drag_handle")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Dragging up should move the deck toward the top of the screen (before=$beforeTop, after=$fullTop)",
            fullTop < beforeTop - 100f,
        )

        // The chevron steps full -> half -> collapsed, and collapsed -> half so the player can
        // always bring the deck back without hunting for a drag.
        composeTestRule.onNodeWithTag("dow_command_deck_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        assertRest("HALF")

        composeTestRule.onNodeWithTag("dow_command_deck_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        assertRest("COLLAPSED")

        composeTestRule.onNodeWithTag("dow_command_deck_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        assertRest("HALF")
    }

    @Test
    fun `bot pacing helper documents plain damaging crossroads and focus-off beats`() {
        // Every beat now carries the extra animation-read second.
        assertEquals(DowBotPacing.ANIMATION_DELAY_MS + 1_500L, DowBotPacing.beatMs())

        // A damaging action (wounds changed) adds the board-change bonus.
        assertEquals(2_900L, DowBotPacing.beatMs(woundsChanged = true))

        // A Crossroads card fired adds its own bonus.
        assertEquals(2_800L, DowBotPacing.beatMs(crossroadsFired = true))

        // Multiple board categories stack, and the 3600ms cap holds.
        assertEquals(
            3_600L,
            DowBotPacing.beatMs(
                zombiesChanged = true,
                moraleChanged = true,
                woundsChanged = true,
                crossroadsFired = true,
            ),
        )

        // Focus camera off: the documented 1200ms fast base, still earning the same bonuses.
        assertEquals(2_200L, DowBotPacing.beatMs(actionFocusEnabled = false))
        assertEquals(
            2_600L,
            DowBotPacing.beatMs(zombiesChanged = true, actionFocusEnabled = false),
        )
    }
}
