package com.example.games.hearts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.hearts.ui.components.HeartsScoreboardDialog
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HeartsLastTrickUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun stateWithTrick(): Pair<HeartsMatchState, HeartsTrick> {
        val seats = listOf(
            HeartsSeatDraft("p0", "Saba", avatarId = 0, isBot = false),
            HeartsSeatDraft("b1", "Kian", avatarId = 1, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
            HeartsSeatDraft("b2", "Nima", avatarId = 2, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
            HeartsSeatDraft("b3", "Dorsa", avatarId = 3, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        )
        val base = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(playerCount = 4),
                seats = seats,
            ),
            sessionId = "hearts_last_trick_ui",
            random = Random(23L),
        )
        val trick = HeartsTrick(
            index = 0,
            leaderSeat = 0,
            plays = listOf(
                HeartsPlay(0, HeartsCard("c_2_c", HeartsSuit.CLUBS, HeartsRank.TWO)),
                HeartsPlay(1, HeartsCard("c_3_c", HeartsSuit.CLUBS, HeartsRank.THREE)),
                HeartsPlay(2, HeartsCard("c_4_c", HeartsSuit.CLUBS, HeartsRank.FOUR)),
                HeartsPlay(3, HeartsCard("c_a_c", HeartsSuit.CLUBS, HeartsRank.ACE)),
            ),
            winnerSeat = 3,
        )
        val state = base.copy(
            phase = HeartsPhase.PLAYING,
            lastTrick = trick,
        )
        return state to trick
    }

    @Test
    fun scoreboardLastTrickTabExplainsWhenNoTrickHasFinished() {
        val (base, _) = stateWithTrick()
        val fresh = base.copy(lastTrick = null)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                HeartsScoreboardDialog(
                    state = fresh,
                    strings = HeartsStringBundle(false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("hearts_tab_last_trick").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hearts_last_trick_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("No trick played yet", substring = true).assertExists()
    }

    @Test
    fun scoreboardLastTrickTabShowsTheCompletedTrickAtItsSeats() {
        val (state, _) = stateWithTrick()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                HeartsScoreboardDialog(
                    state = state,
                    strings = HeartsStringBundle(false),
                    onDismiss = {},
                    viewerSeat = 0,
                )
            }
        }

        composeTestRule.onNodeWithTag("hearts_tab_last_trick").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hearts_last_trick_content", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("hearts_last_trick_table_arena", useUnmergedTree = true).assertExists()
        (0..3).forEach { seat ->
            composeTestRule.onNodeWithTag("hearts_last_trick_card_$seat", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("hearts_last_trick_seat_$seat", useUnmergedTree = true).assertExists()
        }
        (0..3).forEach { order ->
            composeTestRule.onNodeWithTag("hearts_last_trick_order_$order", useUnmergedTree = true).assertExists()
        }
        composeTestRule.onNodeWithText("Trick 1", substring = true).assertExists()
        composeTestRule.onNodeWithText("won by Dorsa", substring = true).assertExists()

        val bounds = (0..3).associateWith { seat ->
            composeTestRule.onNodeWithTag("hearts_last_trick_card_$seat", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
        }
        val arena = composeTestRule.onNodeWithTag("hearts_last_trick_table_arena", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val centerX = (arena.left.value + arena.right.value) / 2f
        assertTrue(
            "Viewer card should sit on the viewer's south side",
            bounds.getValue(0).top.value > arena.top.value + (arena.bottom.value - arena.top.value) * 0.4f,
        )
        assertTrue(
            "East seat card should sit on the right half of the arena",
            (bounds.getValue(1).left.value + bounds.getValue(1).right.value) / 2f > centerX,
        )
    }
}
