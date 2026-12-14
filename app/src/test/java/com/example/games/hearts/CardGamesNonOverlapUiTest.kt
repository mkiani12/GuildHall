package com.example.games.hearts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.example.core.theme.GuildHallTheme
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.games.haftkhabis.ui.components.HaftKhabisRoundTableStage
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.model.HeartsVariant
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.hearts.ui.components.HeartsRoundTableStage
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.ui.HokmStringBundle
import com.example.games.hokm.ui.components.HokmRoundTableStage
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemRoundTableStage
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * Robolectric Compose UI verification across ALL 4 card games (Hearts / Cancelling Hearts up to
 * 10 players, Hokm 4P, Shelem 5P, and Haft Khabis 5P) confirming that rendered played cards
 * never overlap each other or table status pills.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class CardGamesNonOverlapUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun DpRect.overlapsRect(other: DpRect, toleranceDp: Float = 0.5f): Boolean {
        return left.value < other.right.value - toleranceDp &&
            right.value > other.left.value + toleranceDp &&
            top.value < other.bottom.value - toleranceDp &&
            bottom.value > other.top.value + toleranceDp
    }

    private fun assertNoPairwiseOverlap(label: String, taggedBounds: List<Pair<String, DpRect>>) {
        for (i in taggedBounds.indices) {
            val (tagA, rectA) = taggedBounds[i]
            for (j in i + 1 until taggedBounds.size) {
                val (tagB, rectB) = taggedBounds[j]
                assertFalse(
                    "$label: $tagA ($rectA) MUST NOT overlap $tagB ($rectB)",
                    rectA.overlapsRect(rectB),
                )
            }
        }
    }

    @Test
    fun cancellingHearts10PlayerPlayedCardsIncludingVoidCardsNeverOverlap() {
        val names = listOf("You", "Soraya", "Cyrus", "Leila", "Arman", "Tara", "Darius", "Nazanin", "Kaveh", "Shirin")
        val seats = names.mapIndexed { idx, name ->
            HeartsSeatDraft("p$idx", name, avatarId = idx, isBot = idx > 0, difficulty = HeartsDifficulty.MEDIUM)
        }
        val base = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(
                    playerCount = 10,
                    variant = HeartsVariant.CANCELLING,
                    jackOfDiamondsBonus = true,
                ),
                seats = seats,
            ),
            sessionId = "hearts_10p_overlap_test",
            random = Random(42L),
        )
        // Include duplicate cards (6♦/6♦ and 5♦/5♦) so Cancelling Hearts VOID badges render too
        val trickPlays = listOf(
            HeartsPlay(0, HeartsCard("d1_a_d", HeartsSuit.DIAMONDS, HeartsRank.ACE)),
            HeartsPlay(1, HeartsCard("d1_k_d", HeartsSuit.DIAMONDS, HeartsRank.KING)),
            HeartsPlay(2, HeartsCard("d1_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
            HeartsPlay(3, HeartsCard("d2_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
            HeartsPlay(4, HeartsCard("d1_3_d", HeartsSuit.DIAMONDS, HeartsRank.THREE)),
            HeartsPlay(5, HeartsCard("d1_7_d", HeartsSuit.DIAMONDS, HeartsRank.SEVEN)),
            HeartsPlay(6, HeartsCard("d1_9_s", HeartsSuit.SPADES, HeartsRank.NINE)),
            HeartsPlay(7, HeartsCard("d1_4_d", HeartsSuit.DIAMONDS, HeartsRank.FOUR)),
            HeartsPlay(8, HeartsCard("d1_6_d", HeartsSuit.DIAMONDS, HeartsRank.SIX)),
            HeartsPlay(9, HeartsCard("d2_6_d", HeartsSuit.DIAMONDS, HeartsRank.SIX)),
        )
        val fullTrick = HeartsTrick(
            index = 1,
            leaderSeat = 2,
            plays = trickPlays,
            winnerSeat = 0,
        )
        val state = base.copy(phase = HeartsPhase.PLAYING, currentTrick = fullTrick)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 520.dp)) {
                    HeartsRoundTableStage(
                        state = state,
                        viewerSeat = 0,
                        deckSkin = ShelemDeckSkin.GILDED_PARLOR,
                        strings = HeartsStringBundle(isPersian = false),
                        heldCompletedTrick = fullTrick,
                        trickSweepActive = false,
                        dramaticCue = null,
                        onDismissDramaticCue = {},
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        val cardBounds = (0 until 10).map { seat ->
            val tag = "hearts_trick_card_$seat"
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            tag to composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        }
        assertNoPairwiseOverlap("Cancelling Hearts 10P", cardBounds)

        // Verify VOID badges rendered for duplicate cards
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d1_5_d").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d1_6_d").assertIsDisplayed()
    }

    @Test
    fun hokm4PlayerPlayedCardsAndWinnerPillNeverOverlap() {
        val seats = listOf(
            HokmSeatDraft("p0", "You", 0, false),
            HokmSeatDraft("b1", "Arash", 1, true, HokmDifficulty.MEDIUM),
            HokmSeatDraft("b2", "Neda", 2, true, HokmDifficulty.MEDIUM),
            HokmSeatDraft("b3", "Sina", 3, true, HokmDifficulty.MEDIUM),
        )
        val base = HokmEngine.createMatch(
            config = HokmLobbyConfig(rules = HokmRules(), seats = seats),
            sessionId = "hokm_4p_overlap_test",
            random = Random(7L),
        )
        val fullTrick = HokmTrick(
            index = 1,
            leaderSeat = 0,
            plays = listOf(
                HokmPlay(0, HokmCard("as", HokmSuit.SPADES, HokmRank.ACE)),
                HokmPlay(1, HokmCard("ks", HokmSuit.SPADES, HokmRank.KING)),
                HokmPlay(2, HokmCard("qs", HokmSuit.SPADES, HokmRank.QUEEN)),
                HokmPlay(3, HokmCard("js", HokmSuit.SPADES, HokmRank.JACK)),
            ),
            winnerSeat = 0,
        )
        val state = base.copy(
            phase = HokmPhase.PLAYING,
            trumpMode = HokmTrumpMode.SPADES,
            currentTrick = fullTrick,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 380.dp, height = 380.dp)) {
                    HokmRoundTableStage(
                        state = state,
                        viewerSeat = 0,
                        deckSkin = ShelemDeckSkin.GILDED_PARLOR,
                        strings = HokmStringBundle(isPersian = false),
                        heldCompletedTrick = fullTrick,
                        trickSweepActive = false,
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        val cardBounds = (0 until 4).map { seat ->
            val tag = "hokm_trick_card_seat_$seat"
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            tag to composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        }
        val winnerPill = "hokm_trick_winner_pill" to composeTestRule.onNodeWithTag("hokm_trick_winner_pill").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertNoPairwiseOverlap("Hokm 4P", cardBounds + winnerPill)
    }

    @Test
    fun shelem5PlayerPlayedCardsAndPotPillNeverOverlap() {
        val seats = (0 until 5).map { idx ->
            ShelemSeatDraft("p$idx", "Player $idx", avatarId = idx, isBot = idx > 0, difficulty = ShelemDifficulty.MEDIUM)
        }
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(playerCount = ShelemPlayerCount.FIVE, deckVariant = ShelemDeckVariant.JOKERS),
                seats = seats,
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_5p_overlap_test",
            random = Random(11L),
        )
        val fullTrick = ShelemTrick(
            index = 1,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3, 4),
            plays = listOf(
                ShelemPlay(0, ShelemCard("ah", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.ACE)),
                ShelemPlay(1, ShelemCard("kh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING)),
                ShelemPlay(2, ShelemCard("qh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.QUEEN)),
                ShelemPlay(3, ShelemCard("jh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.JACK)),
                ShelemPlay(4, ShelemCard("jr", ShelemCardKind.JOKER_RED)),
            ),
            leadSuit = ShelemSuit.HEARTS,
            winnerSeat = 4,
            points = 35,
        )
        val state = base.copy(
            phase = ShelemPhase.PLAYING,
            trumpSuit = ShelemSuit.HEARTS,
            currentTrick = fullTrick,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 390.dp, height = 420.dp)) {
                    ShelemRoundTableStage(
                        state = state,
                        viewerSeat = 0,
                        deckSkin = ShelemDeckSkin.GILDED_PARLOR,
                        tableTheme = ShelemTableTheme.PERSIAN_EMERALD,
                        strings = ShelemStringBundle(isPersian = false),
                        heldCompletedTrick = fullTrick,
                        trickSweepActive = false,
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(800L)
        composeTestRule.waitForIdle()

        val cardBounds = (0 until 5).map { seat ->
            val tag = "shelem_trick_card_seat_$seat"
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            tag to composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        }
        val potPill = "shelem_trick_pot_pill" to composeTestRule.onNodeWithTag("shelem_trick_pot_pill").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertNoPairwiseOverlap("Shelem 5P", cardBounds + potPill)
    }

    @Test
    fun haftKhabis5PlayerTopDiscardNeverOverlapsStockOrSeatPlaques() {
        val seats = (0 until 5).map { idx ->
            HaftKhabisSeatDraft(idx, "p$idx", "Player $idx", avatarId = idx, isBot = idx > 0, difficulty = HaftKhabisDifficulty.MEDIUM)
        }
        val base = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = HaftKhabisRules(playerCount = 5),
                seats = seats,
            ),
            sessionId = "hk_5p_overlap_test",
        ).copy(
            discardPile = listOf(
                HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.FIVE),
                HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.QUEEN),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.KING),
            ),
            lastPlayedBySeat = 2,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 380.dp, height = 400.dp)) {
                    HaftKhabisRoundTableStage(
                        state = base,
                        viewerSeat = 0,
                        canDrawFromStock = true,
                        deckSkin = ShelemDeckSkin.GILDED_PARLOR,
                        strings = HaftKhabisStringBundle(isPersian = false),
                        dramaticCue = null,
                        onTapDrawStock = {},
                        onDismissDramaticCue = {},
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        val stockBounds = composeTestRule.onNodeWithTag("haft_khabis_draw_stock_pile").assertIsDisplayed().getUnclippedBoundsInRoot()
        val topCardBounds = composeTestRule.onNodeWithTag("haft_khabis_top_discard_card").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertFalse(
            "Haft Khabis draw stock ($stockBounds) MUST NOT overlap top played discard card ($topCardBounds)",
            stockBounds.overlapsRect(topCardBounds),
        )

        for (oppSeat in 1 until 5) {
            val plaqueBounds = composeTestRule.onNodeWithTag("haft_khabis_seat_plaque_$oppSeat").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertFalse(
                "Haft Khabis top card ($topCardBounds) MUST NOT overlap opponent plaque $oppSeat ($plaqueBounds)",
                topCardBounds.overlapsRect(plaqueBounds),
            )
        }
    }
}
