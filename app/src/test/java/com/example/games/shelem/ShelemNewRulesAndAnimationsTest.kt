package com.example.games.shelem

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
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.core.cards.computeCurvedSweepPose
import com.example.core.cards.computeCurvedTossPose
import com.example.core.cards.computeDeckDrawPose
import com.example.games.shelem.ui.components.ShelemRoundTableStage
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class ShelemNewRulesAndAnimationsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun DpRect.overlapsRect(other: DpRect, toleranceDp: Float = 0.5f): Boolean {
        return left.value < other.right.value - toleranceDp &&
            right.value > other.left.value + toleranceDp &&
            top.value < other.bottom.value - toleranceDp &&
            bottom.value > other.top.value + toleranceDp
    }

    private fun evalDelta(
        rules: ShelemRules,
        bid: Int,
        earned: Int,
        bidSlam: Boolean,
        contractMade: Boolean,
        doubleNegative: Boolean,
    ): Int = ShelemEngine.declaringSideDelta(
        bid = bid,
        earned = earned,
        totalPoints = rules.totalPoints,
        bidSlam = bidSlam,
        sweptAllPoints = earned >= rules.totalPoints,
        contractOnlyScoringEnabled = rules.contractOnlyScoringEnabled,
        contractMade = contractMade,
        doubleNegative = doubleNegative,
    )

    // ------------------------------------------------------------------
    // 1. Contract-Only Scoring & Shelem Multipliers (3P, 4P, 5P)
    // ------------------------------------------------------------------

    @Test
    fun contractOnlyToggleDefaultsOffAndAppliesToNormalAndUnbidSweepAcrossTableSizes() {
        val defaultRules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
        assertFalse("Contract-only scoring must default OFF", defaultRules.contractOnlyScoringEnabled)

        // 4P Jokers (total = 200), bid 145
        val jokersOff = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = false)
        val jokersOn = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = true)

        // Normal made bid (non-sweep: earned 175)
        assertEquals(175, evalDelta(jokersOff, bid = 145, earned = 175, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(145, evalDelta(jokersOn, bid = 145, earned = 175, bidSlam = false, contractMade = true, doubleNegative = false))

        // Unbid Shelem sweep (any normal bid, all tricks won) always pays 2 × bid,
        // regardless of the contract-only toggle: 120 -> 240, 140 -> 280, 145 -> 290.
        assertEquals(290, evalDelta(jokersOn, bid = 145, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(290, evalDelta(jokersOff, bid = 145, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(240, evalDelta(jokersOn, bid = 120, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(240, evalDelta(jokersOff, bid = 120, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(280, evalDelta(jokersOn, bid = 140, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(280, evalDelta(jokersOff, bid = 140, earned = 200, bidSlam = false, contractMade = true, doubleNegative = false))

        // 3P Jokers (total = 220) and 5P Jokers (total = 215) pay 2 × bid on a sweep
        val threeOn = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = true)
        val threeOff = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = false)
        assertEquals(140, evalDelta(threeOn, bid = 140, earned = 180, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(180, evalDelta(threeOff, bid = 140, earned = 180, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(280, evalDelta(threeOn, bid = 140, earned = 220, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(280, evalDelta(threeOff, bid = 140, earned = 220, bidSlam = false, contractMade = true, doubleNegative = false))

        val fiveOn = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = true)
        val fiveOff = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = false)
        assertEquals(150, evalDelta(fiveOn, bid = 150, earned = 190, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(190, evalDelta(fiveOff, bid = 150, earned = 190, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(300, evalDelta(fiveOn, bid = 150, earned = 215, bidSlam = false, contractMade = true, doubleNegative = false))
        assertEquals(300, evalDelta(fiveOff, bid = 150, earned = 215, bidSlam = false, contractMade = true, doubleNegative = false))
    }

    @Test
    fun bidShelemWinsTripleTotalAndFailsMinusOneOrTwoTotal() {
        val jokers4P = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = false)
        val jokers4PCapped = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS, contractOnlyScoringEnabled = true)
        val classic4P = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC, contractOnlyScoringEnabled = false)

        // Super Shelem wins -> +3 × max score (600 in Jokers 4P, 495 in Classic 4P) regardless of contract-only toggle
        assertEquals(600, evalDelta(jokers4P, bid = 200, earned = 200, bidSlam = true, contractMade = true, doubleNegative = false))
        assertEquals(600, evalDelta(jokers4PCapped, bid = 200, earned = 200, bidSlam = true, contractMade = true, doubleNegative = false))
        assertEquals(495, evalDelta(classic4P, bid = 165, earned = 165, bidSlam = true, contractMade = true, doubleNegative = false))

        // Super Shelem fails -> -1 × max score (-200), or -2 × max score (-400) on Double Negative
        assertEquals(-200, evalDelta(jokers4P, bid = 200, earned = 150, bidSlam = true, contractMade = false, doubleNegative = false))
        assertEquals(-400, evalDelta(jokers4P, bid = 200, earned = 80, bidSlam = true, contractMade = false, doubleNegative = true))
    }

    // ------------------------------------------------------------------
    // 2. Strict One-Pass-Out Bidding
    // ------------------------------------------------------------------

    @Test
    fun passedBidderCannotBidAgainAndLastSeatGetsToOpenWhenOthersPass() {
        val cfg = ShelemLobbyConfig(
            rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS),
            seats = (0 until 4).map { ShelemSeatDraft("p$it", "P$it", isBot = false) },
            mode = ShelemPlayMode.PASS_AND_PLAY,
        )
        var state = ShelemEngine.createMatch(cfg, "pass-once-test", random = Random(77L))
        assertEquals(ShelemPhase.BIDDING, state.phase)

        val seat0 = state.bidding!!.currentSeat
        // Seat 0 passes
        state = ShelemEngine.passBid(state, seat0).state
        assertTrue(state.bidding!!.hasPassed(seat0))
        assertTrue(state.playerAt(seat0)!!.hasPassed)

        // Seat 0 cannot place a bid or pass again even if forced into reduce()
        val rejected = ShelemEngine.reduce(state, ShelemAction.Bid(seat0, state.rules.minimumBid))
        assertEquals(state, rejected.state)
        assertFalse(ShelemEngine.canAct(state, seat0))

        // Seats 1 and 2 also pass while highestBid == 0: must NOT auto-redeal before seat 3 acts!
        val seat1 = state.bidding!!.currentSeat
        state = ShelemEngine.passBid(state, seat1).state
        val seat2 = state.bidding!!.currentSeat
        state = ShelemEngine.passBid(state, seat2).state
        assertEquals(ShelemPhase.BIDDING, state.phase)
        val seat3 = state.bidding!!.currentSeat
        assertTrue(seat3 !in setOf(seat0, seat1, seat2))

        // Seat 3 opens with minimum bid -> immediately wins auction since everyone else passed!
        val opened = ShelemEngine.placeBid(state, seat3, state.rules.minimumBid).state
        assertEquals(ShelemPhase.WIDOW_DISCARD, opened.phase)
        assertEquals(seat3, opened.declarerSeat)
    }

    // ------------------------------------------------------------------
    // 3. Auto-Resort Hand After Hokm Declaration
    // ------------------------------------------------------------------

    @Test
    fun sortedHandForTrumpKeepsNaturalSuitOrderAndMovesJokersBesideHokm() {
        val sampleCards = listOf(
            ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.KING),
            ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.ACE),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TEN),
            ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.QUEEN),
            ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE),
            ShelemCard("joker_black", ShelemCardKind.JOKER_BLACK),
            ShelemCard("joker_red", ShelemCardKind.JOKER_RED),
            ShelemCard("barcode", ShelemCardKind.BARCODE),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.ACE),
        )
        val player = ShelemPlayer(seat = 0, id = "p0", name = "You", teamId = 0, hand = sampleCards)

        // Check each Hokm suit: natural suit order ♠ ♥ ♣ ♦ preserved, and Barcode/Red/Black sit right ahead of Hokm Ace
        for (trump in listOf(ShelemSuit.SPADES, ShelemSuit.HEARTS, ShelemSuit.CLUBS, ShelemSuit.DIAMONDS)) {
            val sorted = player.sortedHandForTrump(trump)
            val standardSuitsOrder = sorted.mapNotNull { it.suit }.distinct()
            assertEquals(
                "Natural suit order ♠ ♥ ♣ ♦ must be preserved for trump=$trump",
                listOf(ShelemSuit.SPADES, ShelemSuit.HEARTS, ShelemSuit.CLUBS, ShelemSuit.DIAMONDS),
                standardSuitsOrder,
            )

            val barcodeIdx = sorted.indexOfFirst { it.kind == ShelemCardKind.BARCODE }
            val redIdx = sorted.indexOfFirst { it.kind == ShelemCardKind.JOKER_RED }
            val blackIdx = sorted.indexOfFirst { it.kind == ShelemCardKind.JOKER_BLACK }
            val firstTrumpCardIdx = sorted.indexOfFirst { it.suit == trump }

            assertEquals("Barcode -> Red -> Black order for trump=$trump", barcodeIdx + 1, redIdx)
            assertEquals("Red -> Black order for trump=$trump", redIdx + 1, blackIdx)
            assertEquals(
                "Jokers must sit immediately ahead of Hokm suit ($trump)",
                blackIdx + 1,
                firstTrumpCardIdx,
            )
        }
    }

    // ------------------------------------------------------------------
    // 4. GPU Card-Motion Pose Continuity (Throw, Sweep, Deck Draw)
    // ------------------------------------------------------------------

    @Test
    fun motionPoseCurvesAreContinuousAndSettleCleanly() {
        val throwEnd = computeCurvedTossPose(100f, 320f, 200f, 180f, progress = 1f, finalAngleDeg = 4f)
        assertTrue(abs(throwEnd.x - 200f) < 0.01f)
        assertTrue(abs(throwEnd.y - 180f) < 0.01f)
        assertTrue(abs(throwEnd.rotationDeg - 4f) < 0.01f)
        assertTrue("3D pitch must flatten to 0° upon landing", abs(throwEnd.rotationXDeg) < 0.01f)

        val sweepMid = computeCurvedSweepPose(180f, 190f, 200f, 40f, 200f, 200f, sweepProgress = 0.35f, baseAngleDeg = 6f, baseScale = 1f)
        val sweepEnd = computeCurvedSweepPose(180f, 190f, 200f, 40f, 200f, 200f, sweepProgress = 1f, baseAngleDeg = 6f, baseScale = 1f)
        assertTrue(sweepMid.x.isFinite() && sweepMid.y.isFinite())
        assertTrue(abs(sweepEnd.x - 200f) < 0.01f)
        assertTrue(abs(sweepEnd.y - 40f) < 0.01f)
        assertTrue(sweepEnd.alpha <= 0.01f)

        val drawMid = computeDeckDrawPose(140f, 200f, 260f, 340f, progress = 0.5f, fanIndex = 1)
        val drawEnd = computeDeckDrawPose(140f, 200f, 260f, 340f, progress = 1f, fanIndex = 1)
        assertTrue(drawMid.x.isFinite() && drawMid.y.isFinite() && drawMid.alpha > 0.9f)
        assertTrue(abs(drawEnd.x - 260f) < 0.01f)
        assertTrue(abs(drawEnd.y - 340f) < 0.01f)
    }

    // ------------------------------------------------------------------
    // 5. Robolectric UI: Shelem Points Never Overlap Frozen Status Tag
    // ------------------------------------------------------------------

    @Test
    fun shelemTrickPotPillNeverOverlapsFrozenTagOrPlayedCards() {
        val seats = (0 until 4).map { idx ->
            ShelemSeatDraft("p$idx", "Player $idx", avatarId = idx, isBot = idx > 0, difficulty = ShelemDifficulty.MEDIUM)
        }
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.FOUR,
                    deckVariant = ShelemDeckVariant.JOKERS,
                    targetScore = 1165,
                    freezeRuleEnabled = true,
                ),
                seats = seats,
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_frozen_pot_overlap_test",
            random = Random(19L),
        )
        val fullTrick = ShelemTrick(
            index = 1,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(
                ShelemPlay(0, ShelemCard("ah", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.ACE)),
                ShelemPlay(1, ShelemCard("kh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING)),
                ShelemPlay(2, ShelemCard("qh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.QUEEN)),
                ShelemPlay(3, ShelemCard("jh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.JACK)),
            ),
            leadSuit = ShelemSuit.HEARTS,
            winnerSeat = 0,
            points = 25,
        )
        // Put viewer's team (team 0) into the freeze zone so "Frozen (Must Bid)" renders alongside trick pot!
        val state = base.copy(
            phase = ShelemPhase.PLAYING,
            trumpSuit = ShelemSuit.HEARTS,
            declarerSeat = 0,
            currentTrick = fullTrick,
            teamScores = listOf(1050, 400),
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

        val potRect = composeTestRule.onNodeWithTag("shelem_trick_pot_pill")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val frozenRect = composeTestRule.onNodeWithTag("shelem_viewer_frozen_pill")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertFalse(
            "Trick pot pill ($potRect) must NOT overlap Frozen (Must Bid) pill ($frozenRect)",
            potRect.overlapsRect(frozenRect),
        )

        for (seat in 0 until 4) {
            val cardRect = composeTestRule.onNodeWithTag("shelem_trick_card_seat_$seat")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertFalse(
                "Trick pot pill ($potRect) must NOT overlap played card seat $seat ($cardRect)",
                potRect.overlapsRect(cardRect),
            )
            assertFalse(
                "Frozen pill ($frozenRect) must NOT overlap played card seat $seat ($cardRect)",
                frozenRect.overlapsRect(cardRect),
            )
        }
    }
}
