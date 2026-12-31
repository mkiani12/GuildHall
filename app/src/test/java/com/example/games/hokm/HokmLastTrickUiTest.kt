package com.example.games.hokm

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import com.example.core.theme.GuildHallTheme
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.ui.HokmStringBundle
import com.example.games.hokm.ui.components.HokmLastTrickDialog
import com.example.games.hokm.ui.components.HokmScoreboardDialog
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HokmLastTrickUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSeats(): List<HokmSeatDraft> = listOf(
        HokmSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
        HokmSeatDraft(id = "b1", name = "Arash", avatarId = 1, isBot = true, difficulty = HokmDifficulty.MEDIUM),
        HokmSeatDraft(id = "b2", name = "Neda", avatarId = 2, isBot = true, difficulty = HokmDifficulty.MEDIUM),
        HokmSeatDraft(id = "b3", name = "Sina", avatarId = 3, isBot = true, difficulty = HokmDifficulty.MEDIUM),
    )

    private fun stateWithTrick(): Pair<HokmMatchState, HokmTrick> {
        val base = HokmEngine.createMatch(
            config = HokmLobbyConfig(
                rules = HokmRules(),
                seats = sampleSeats(),
            ),
            sessionId = "hokm_last_trick_ui",
            random = Random(19),
        )
        val trick = HokmTrick(
            index = 0,
            leaderSeat = 0,
            plays = listOf(
                HokmPlay(0, HokmCard.of(HokmSuit.CLUBS, HokmRank.TWO)),
                HokmPlay(1, HokmCard.of(HokmSuit.CLUBS, HokmRank.THREE)),
                HokmPlay(2, HokmCard.of(HokmSuit.CLUBS, HokmRank.FOUR)),
                HokmPlay(3, HokmCard.of(HokmSuit.CLUBS, HokmRank.ACE)),
            ),
            winnerSeat = 3,
        )
        val state = base.copy(
            phase = HokmPhase.PLAYING,
            trumpMode = HokmTrumpMode.DIAMONDS,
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
                HokmScoreboardDialog(
                    state = fresh,
                    strings = HokmStringBundle(false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_scoreboard_tab_last").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hokm_last_trick_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("No trick played yet", substring = true).assertExists()
    }

    @Test
    fun scoreboardLastTrickTabShowsCardsAtTheSeatsTheyWerePlayedFrom() {
        val (state, _) = stateWithTrick()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                HokmScoreboardDialog(
                    state = state,
                    strings = HokmStringBundle(false),
                    onDismiss = {},
                    viewerSeat = 0,
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_scoreboard_tab_last").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hokm_last_trick_content", useUnmergedTree = true).assertExists()
        (0..3).forEach { index ->
            composeTestRule.onNodeWithTag("hokm_last_trick_card_$index", useUnmergedTree = true).assertExists()
        }
        composeTestRule.onNodeWithText("Trick 1", substring = true).assertExists()
        composeTestRule.onNodeWithText("won by Sina", substring = true).assertExists()

        fun cardBounds(index: Int): DpRect =
            composeTestRule.onNodeWithTag("hokm_last_trick_card_$index", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

        val viewerCard = cardBounds(0)
        val eastCard = cardBounds(1)
        val northCard = cardBounds(2)
        val westCard = cardBounds(3)
        assertTrue("East must sit to the viewer's right", eastCard.left > viewerCard.left)
        assertTrue("West must sit to the viewer's left", westCard.right < viewerCard.right)
        assertTrue("North must sit above the viewer", northCard.top < viewerCard.top)

        (0..3).forEach { index ->
            composeTestRule.onNodeWithTag("hokm_last_trick_order_$index", useUnmergedTree = true).assertExists()
            val badge = composeTestRule.onNodeWithTag("hokm_last_trick_order_$index", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            val card = cardBounds(index)
            if (index == 0) {
                assertTrue("order badge must clear the card face", badge.top >= card.bottom)
            } else {
                assertTrue("order badge must clear the card face", badge.bottom <= card.top)
            }
        }
    }

    @Test
    fun lastTrickDialogUsesSpatialTableWithPlayOrderAndWinner() {
        val (state, trick) = stateWithTrick()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                HokmLastTrickDialog(
                    state = state,
                    lastTrick = trick,
                    deckSkin = com.example.games.shelem.ui.theme.ShelemCosmetics.defaultDeckSkin,
                    strings = HokmStringBundle(false),
                    onDismiss = {},
                    viewerSeat = 0,
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_last_trick_dialog", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_last_trick_dialog_spatial_table", useUnmergedTree = true).assertExists()
        (0..3).forEach { index ->
            composeTestRule.onNodeWithTag("hokm_last_trick_dialog_card_$index", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("hokm_last_trick_dialog_order_$index", useUnmergedTree = true).assertExists()
        }
        composeTestRule.onNodeWithText("Last Trick (#1)", substring = true).assertExists()
        composeTestRule.onNodeWithText("Won by Sina", substring = true).assertExists()
    }
}
