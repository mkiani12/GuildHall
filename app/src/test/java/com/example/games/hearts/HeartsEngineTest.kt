package com.example.games.hearts

import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.games.hearts.engine.HeartsAction
import com.example.games.hearts.engine.HeartsBotEngine
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.engine.HeartsStateCodec
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.model.HeartsPlayer
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HeartsEngineTest {

    private fun sampleSeats(allBots: Boolean = false): List<HeartsSeatDraft> = listOf(
        HeartsSeatDraft("p0", "Saba", avatarId = 0, isBot = allBots, difficulty = HeartsDifficulty.HARD),
        HeartsSeatDraft("p1", "Kian", avatarId = 1, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        HeartsSeatDraft("p2", "Nima", avatarId = 2, isBot = true, difficulty = HeartsDifficulty.HARD),
        HeartsSeatDraft("p3", "Dorsa", avatarId = 3, isBot = true, difficulty = HeartsDifficulty.EASY),
    )

    @Test
    fun fourRoundPassRotationAndAtomicCardSwapWorksAcrossAllDirections() {
        assertEquals(HeartsPassDirection.LEFT, HeartsPassDirection.forRound(1))
        assertEquals(HeartsPassDirection.RIGHT, HeartsPassDirection.forRound(2))
        assertEquals(HeartsPassDirection.ACROSS, HeartsPassDirection.forRound(3))
        assertEquals(HeartsPassDirection.HOLD, HeartsPassDirection.forRound(4))
        assertEquals(HeartsPassDirection.LEFT, HeartsPassDirection.forRound(5))

        // Verify recipient seats around 0=South, 1=East, 2=North, 3=West
        assertEquals(3, HeartsPassDirection.LEFT.recipientSeat(0))
        assertEquals(1, HeartsPassDirection.RIGHT.recipientSeat(0))
        assertEquals(2, HeartsPassDirection.ACROSS.recipientSeat(0))
        assertEquals(0, HeartsPassDirection.HOLD.recipientSeat(0))

        var state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules.DEFAULT, seats = sampleSeats()),
            sessionId = "hearts_pass_swap",
            random = Random(101L),
        )
        assertEquals(HeartsPhase.PASSING, state.phase)
        assertEquals(HeartsPassDirection.LEFT, state.passDirection)

        val chosenBySeat = state.players.associate { p ->
            p.seat to p.hand.take(3).map { it.id }
        }

        // First 3 seats keep phase in PASSING
        for (seat in 0..2) {
            val res = HeartsEngine.reduce(state, HeartsAction.SubmitPass(seat, chosenBySeat.getValue(seat)))
            assertTrue(res.accepted)
            state = res.state
            assertEquals(HeartsPhase.PASSING, state.phase)
        }

        // 4th seat triggers atomic 4-seat swap and opens PLAYING at the 2♣ holder
        val finalRes = HeartsEngine.reduce(state, HeartsAction.SubmitPass(3, chosenBySeat.getValue(3)))
        assertTrue(finalRes.accepted)
        state = finalRes.state
        assertEquals(HeartsPhase.PLAYING, state.phase)

        // Seat 0 passed LEFT to Seat 3 -> Seat 3 must now hold all 3 cards passed by Seat 0
        val seat3Ids = state.playerAt(3)!!.hand.map { it.id }.toSet()
        assertTrue(chosenBySeat.getValue(0).all { it in seat3Ids })
        assertEquals(chosenBySeat.getValue(0).toSet(), state.playerAt(3)!!.receivedPassCardIds.toSet())

        // Every seat still holds 13 unique cards totaling 52 distinct cards
        assertEquals(52, state.players.flatMap { it.hand }.map { it.id }.toSet().size)
        assertTrue(state.players.all { it.hand.size == 13 })

        // Current leader MUST hold 2♣
        val starter = state.playerAt(state.currentSeat)!!
        assertTrue(starter.hand.any { it.isTwoOfClubs })

        // Round 4 (HOLD) skips PASSING immediately into PLAYING
        val summaryBeforeRound4 = state.copy(
            roundNumber = 3,
            phase = HeartsPhase.HAND_SUMMARY,
        )
        val round4 = HeartsEngine.reduce(summaryBeforeRound4, HeartsAction.NextHand, Random(202L))
        assertTrue(round4.accepted)
        assertEquals(4, round4.state.roundNumber)
        assertEquals(HeartsPassDirection.HOLD, round4.state.passDirection)
        assertEquals(HeartsPhase.PLAYING, round4.state.phase)
        assertTrue(round4.state.playerAt(round4.state.currentSeat)!!.hand.any { it.isTwoOfClubs })
    }

    @Test
    fun enforcesTwoOfClubsLeadFirstTrickPenaltyGuardAndHeartsBrokenLeadRule() {
        val c2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.TWO)
        val c5 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE)
        val d4 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FOUR)
        val d9 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.NINE)
        val h2 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.TWO)
        val hAce = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.ACE)
        val sQueen = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.QUEEN)

        val state = HeartsMatchState(
            sessionId = "hearts_guards",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules.DEFAULT,
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.LEFT,
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = listOf(c2, c5, h2)),
                HeartsPlayer(1, "p1", "Kian", hand = listOf(d4, hAce, sQueen)),
                HeartsPlayer(2, "p2", "Nima", hand = listOf(d9, HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.KING))),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.TEN))),
            ),
            currentSeat = 0,
            heartsBroken = false,
            currentTrick = HeartsTrick(index = 0, leaderSeat = 0),
        )

        // Trick 1 lead MUST be 2♣
        assertEquals(listOf(c2), HeartsEngine.legalCards(state, 0))
        assertFalse(HeartsEngine.playCard(state, 0, c5.id).accepted)

        val afterLead = HeartsEngine.playCard(state, 0, c2.id).state
        // Seat 1 is void in Clubs on Trick 1: cannot dump Hearts or Queen of Spades while holding 4♦!
        val seat1Legal = HeartsEngine.legalCards(afterLead, 1)
        assertEquals(listOf(d4), seat1Legal)
        assertFalse(HeartsEngine.playCard(afterLead, 1, sQueen.id).accepted)
        assertFalse(HeartsEngine.playCard(afterLead, 1, hAce.id).accepted)

        // On Trick 2 before Hearts are broken, leader cannot lead Hearts if non-Hearts exist
        val trick2BeforeBreak = state.copy(
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = listOf(c5, h2)),
                HeartsPlayer(1, "p1", "Kian", hand = listOf(d4, hAce)),
                HeartsPlayer(2, "p2", "Nima", hand = listOf(d9)),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.TWO))),
            ),
            currentSeat = 0,
            heartsBroken = false,
            currentTrick = HeartsTrick(index = 1, leaderSeat = 0),
            completedTricks = listOf(HeartsTrick(index = 0, leaderSeat = 0, winnerSeat = 0)),
        )
        assertEquals(listOf(c5), HeartsEngine.legalCards(trick2BeforeBreak, 0))
        assertFalse(HeartsEngine.playCard(trick2BeforeBreak, 0, h2.id).accepted)

        // When Seat 1 is void in Clubs on Trick 2 and dumps A♥, Hearts become broken!
        val afterC5 = HeartsEngine.playCard(trick2BeforeBreak, 0, c5.id).state
        val afterBreak = HeartsEngine.playCard(afterC5, 1, hAce.id)
        assertTrue(afterBreak.accepted)
        assertTrue(afterBreak.state.heartsBroken)

        // Once Hearts are broken (or if player holds only Hearts), Hearts may be led
        val trick3Broken = trick2BeforeBreak.copy(heartsBroken = true)
        assertTrue(HeartsEngine.legalCards(trick3Broken, 0).any { it.isHeart })
    }

    @Test
    fun shootTheMoonSupportsBothAddToRivalsAndSubtractFromSelfPlusOmnibusJackOfDiamonds() {
        // Set up final Trick 13 where Seat 0 already captured 12 Hearts + Q♠, and wins the 13th Heart + J♦!
        val hAce = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.ACE)
        val dJack = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.JACK)
        val c3 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE)
        val s2 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.TWO)

        val preFinalPlay = HeartsMatchState(
            sessionId = "hearts_moon_test",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(targetScore = 100, jackOfDiamondsBonus = true),
            roundNumber = 2,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.RIGHT,
            players = listOf(
                HeartsPlayer(
                    seat = 0, id = "p0", name = "Saba",
                    hand = emptyList(),
                    capturedHeartsCount = 12,
                    capturedQueenOfSpades = true,
                    totalScore = 30,
                ),
                HeartsPlayer(seat = 1, id = "p1", name = "Kian", hand = emptyList(), totalScore = 20),
                HeartsPlayer(seat = 2, id = "p2", name = "Nima", hand = emptyList(), totalScore = 10),
                HeartsPlayer(seat = 3, id = "p3", name = "Dorsa", hand = listOf(s2), totalScore = 15),
            ),
            currentSeat = 3,
            heartsBroken = true,
            currentTrick = HeartsTrick(
                index = 12,
                leaderSeat = 0,
                plays = listOf(
                    HeartsPlay(0, hAce),
                    HeartsPlay(1, dJack),
                    HeartsPlay(2, c3),
                ),
            ),
            completedTricks = List(12) { HeartsTrick(index = it, leaderSeat = 0, winnerSeat = 0) },
        )

        val moonTriggered = HeartsEngine.playCard(preFinalPlay, 3, s2.id)
        assertTrue(moonTriggered.accepted)
        assertEquals(HeartsPhase.MOON_DECISION, moonTriggered.state.phase)
        assertEquals(0, moonTriggered.state.moonShooterSeat)

        // Non-shooter cannot resolve the Moon decision
        assertFalse(HeartsEngine.resolveMoon(moonTriggered.state, seat = 1, subtractFromSelf = false).accepted)

        // Option A: +26 to all three rivals (plus Seat 0 gets Omnibus J♦ -10 bonus!)
        val addRivals = HeartsEngine.resolveMoon(moonTriggered.state, seat = 0, subtractFromSelf = false)
        assertTrue(addRivals.accepted)
        assertEquals(HeartsPhase.HAND_SUMMARY, addRivals.state.phase)
        assertEquals(HeartsMoonResolution.ADD_TO_RIVALS, addRivals.state.lastRoundSummary?.moonResolution)
        assertEquals(listOf(-10, 26, 26, 26), addRivals.state.lastRoundSummary?.roundDeltas)
        assertEquals(listOf(20, 46, 36, 41), addRivals.state.players.map { it.totalScore })

        // Option B: -26 to self (plus Seat 0 gets Omnibus J♦ -10 bonus -> -36 total delta!)
        val subSelf = HeartsEngine.resolveMoon(moonTriggered.state, seat = 0, subtractFromSelf = true)
        assertTrue(subSelf.accepted)
        assertEquals(HeartsPhase.HAND_SUMMARY, subSelf.state.phase)
        assertEquals(HeartsMoonResolution.SUBTRACT_FROM_SELF, subSelf.state.lastRoundSummary?.moonResolution)
        assertEquals(listOf(-36, 0, 0, 0), subSelf.state.lastRoundSummary?.roundDeltas)
        assertEquals(listOf(-6, 20, 10, 15), subSelf.state.players.map { it.totalScore })
    }

    @Test
    fun targetScoreVictoryAndAutomaticTieBreakerWorkCorrectly() {
        val c2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.TWO)
        val c3 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE)
        val c4 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FOUR)
        val c5 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE)

        // Case 1: Tie for lowest score at target 50 -> tieBreakerTriggered = true, phase stays HAND_SUMMARY!
        val tiedState = HeartsMatchState(
            sessionId = "hearts_tie",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(targetScore = 50, jackOfDiamondsBonus = false),
            roundNumber = 3,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.ACROSS,
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = emptyList(), totalScore = 18),
                HeartsPlayer(1, "p1", "Kian", hand = emptyList(), totalScore = 18),
                HeartsPlayer(2, "p2", "Nima", hand = emptyList(), totalScore = 44, capturedHeartsCount = 6),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(c5), totalScore = 30),
            ),
            currentSeat = 3,
            currentTrick = HeartsTrick(
                index = 12,
                leaderSeat = 0,
                plays = listOf(HeartsPlay(0, c2), HeartsPlay(1, c3), HeartsPlay(2, c4)),
            ),
            completedTricks = List(12) { HeartsTrick(index = it, leaderSeat = 0, winnerSeat = 2) },
        )

        val tieRes = HeartsEngine.playCard(tiedState, 3, c5.id).state
        assertEquals(HeartsPhase.HAND_SUMMARY, tieRes.phase)
        assertNull(tieRes.winnerSeat)
        assertTrue(tieRes.lastRoundSummary!!.tieBreakerTriggered)

        // Case 2: Clear lowest score (Seat 1 with 14 vs Seat 0 with 18) -> MATCH_OVER crowning Seat 1
        val winState = tiedState.copy(
            players = tiedState.players.mapIndexed { idx, p -> if (idx == 1) p.copy(totalScore = 14) else p },
        )
        val winRes = HeartsEngine.playCard(winState, 3, c5.id).state
        assertEquals(HeartsPhase.MATCH_OVER, winRes.phase)
        assertEquals(1, winRes.winnerSeat)
        assertFalse(winRes.lastRoundSummary!!.tieBreakerTriggered)
    }

    @Test
    fun fullBotMatchCompletesCleanlyAndCodecRedactsPrivateHandsAndPassSelections() {
        var state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(targetScore = 50, jackOfDiamondsBonus = true),
                seats = sampleSeats(allBots = true),
                mode = HeartsPlayMode.NEARBY,
            ),
            sessionId = "hearts_bot_sim",
            random = Random(777L),
        )

        // Verify Nearby codec redacts other players' hands and pass cards
        val firstPass = HeartsBotEngine.choosePassCards(state, 0, Random(777L))
        state = HeartsEngine.reduce(state, HeartsAction.SubmitPass(0, firstPass), Random(777L)).state
        val redactedForSeat1 = HeartsStateCodec.decodeState(HeartsStateCodec.encodeRedactedState(state, recipientSeat = 1))!!
        assertEquals(13, redactedForSeat1.playerAt(1)!!.hand.size)
        assertTrue(redactedForSeat1.playerAt(0)!!.hand.isEmpty())
        assertTrue(redactedForSeat1.playerAt(0)!!.hasSubmittedPass)
        assertEquals(listOf("?", "?", "?"), redactedForSeat1.playerAt(0)!!.pendingPassCardIds)

        // Verify action payload round-trip
        val encodedAction = HeartsStateCodec.encodeActionJson(HeartsAction.ResolveMoon(seat = 2, subtractFromSelf = true))
        assertEquals(
            HeartsAction.ResolveMoon(seat = 2, subtractFromSelf = true),
            HeartsStateCodec.decodeActionJson(encodedAction),
        )

        // Simulate full match to MATCH_OVER with Smart Bots
        var guard = 0
        while (state.phase != HeartsPhase.MATCH_OVER && guard < 800) {
            guard++
            state = when (state.phase) {
                HeartsPhase.PASSING -> {
                    val pendingSeat = state.players.first { !it.hasSubmittedPass }.seat
                    val cards = HeartsBotEngine.choosePassCards(state, pendingSeat, Random(guard))
                    HeartsEngine.reduce(state, HeartsAction.SubmitPass(pendingSeat, cards), Random(guard)).state
                }
                HeartsPhase.PLAYING -> {
                    val card = HeartsBotEngine.chooseCard(state, state.currentSeat, Random(guard))
                    assertNotNull("Bot must always find a legal card", card)
                    HeartsEngine.reduce(state, HeartsAction.PlayCard(state.currentSeat, card!!.id), Random(guard)).state
                }
                HeartsPhase.MOON_DECISION -> {
                    val shooter = state.moonShooterSeat!!
                    val sub = HeartsBotEngine.shouldSubtractMoonFromSelf(state, shooter)
                    HeartsEngine.reduce(state, HeartsAction.ResolveMoon(shooter, sub), Random(guard)).state
                }
                HeartsPhase.HAND_SUMMARY -> {
                    HeartsEngine.reduce(state, HeartsAction.NextHand, Random(guard)).state
                }
                HeartsPhase.MATCH_OVER -> state
            }
        }

        assertEquals(HeartsPhase.MATCH_OVER, state.phase)
        assertNotNull(state.winnerSeat)
        assertTrue("Expected at least 2 completed hands", state.roundHistory.size >= 2)

        // Verify all 5 Hearts achievements evaluate cleanly
        val ach = AchievementEvaluator.evaluateHeartsMatchEnd(
            playerName = "Saba",
            avatarId = 0,
            won = true,
            cleanZeroHand = true,
            dodgedQueenEntireMatch = true,
            shotTheMoon = true,
            capturedJackOfDiamonds = true,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.HEARTS_FIRST_VICTORY,
                AchievementId.HEARTS_CLEAN_SLATE,
                AchievementId.HEARTS_QUEEN_DODGER,
                AchievementId.HEARTS_SHOOT_THE_MOON,
                AchievementId.HEARTS_DIAMOND_OMNIBUS,
            ),
            ach.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun twoPlayerHeartsDeals13CardsEachWith26CardDrawStockAndCompletes26Tricks() {
        val seats2 = listOf(
            HeartsSeatDraft("p0", "Saba", avatarId = 0, isBot = true, difficulty = HeartsDifficulty.HARD),
            HeartsSeatDraft("p1", "Kian", avatarId = 1, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        )
        assertEquals(HeartsPassDirection.ACROSS, HeartsPassDirection.forRound(1, seatCount = 2))
        assertEquals(HeartsPassDirection.HOLD, HeartsPassDirection.forRound(2, seatCount = 2))

        var state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(targetScore = 50, playerCount = 2),
                seats = seats2,
                mode = HeartsPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "hearts_2p_stock",
            random = Random(2026L),
        )
        assertEquals(2, state.seatCount)
        assertEquals(13, state.playerAt(0)!!.hand.size)
        assertEquals(13, state.playerAt(1)!!.hand.size)
        assertEquals(26, state.drawStock.size)
        assertEquals(26, state.totalTricksPerHand)
        assertEquals(HeartsPhase.PASSING, state.phase)

        // Complete pass swap
        for (seat in 0..1) {
            val cards = HeartsBotEngine.choosePassCards(state, seat, Random(seat + 10))
            state = HeartsEngine.reduce(state, HeartsAction.SubmitPass(seat, cards), Random(seat + 10)).state
        }
        assertEquals(HeartsPhase.PLAYING, state.phase)
        assertEquals(26, state.drawStock.size)

        // Trick 1 lead cannot be a Heart while Hearts are unbroken and non-Hearts exist
        val leaderHand = state.playerAt(state.currentSeat)!!.hand
        if (leaderHand.any { !it.isHeart }) {
            assertTrue(HeartsEngine.legalCards(state, state.currentSeat).none { it.isHeart })
        }

        // Play first trick -> winner draws 1st, loser draws 2nd, stock shrinks 26 -> 24, hands stay 13
        repeat(2) { step ->
            val card = HeartsBotEngine.chooseCard(state, state.currentSeat, Random(step + 50))!!
            state = HeartsEngine.reduce(state, HeartsAction.PlayCard(state.currentSeat, card.id), Random(step + 50)).state
        }
        assertEquals(1, state.completedTricks.size)
        assertEquals(24, state.drawStock.size)
        assertEquals(13, state.playerAt(0)!!.hand.size)
        assertEquals(13, state.playerAt(1)!!.hand.size)

        // Finish the entire 26-trick hand
        var guard = 0
        while (state.phase == HeartsPhase.PLAYING && guard < 100) {
            guard++
            val card = HeartsBotEngine.chooseCard(state, state.currentSeat, Random(guard))!!
            state = HeartsEngine.reduce(state, HeartsAction.PlayCard(state.currentSeat, card.id), Random(guard)).state
        }
        assertTrue(state.phase == HeartsPhase.HAND_SUMMARY || state.phase == HeartsPhase.MOON_DECISION || state.phase == HeartsPhase.MATCH_OVER)
        assertEquals(0, state.drawStock.size)
        assertEquals(26, state.completedTricks.size)
    }

    @Test
    fun threeAndFivePlayerHeartsRemoveCorrectCardsAndEnforceStrictUnbrokenHeartLock() {
        // 3P: 51 cards (2♦ removed), 17 cards each, 2♣ opens Trick 1, L-R-Hold cycle
        assertEquals(HeartsPassDirection.LEFT, HeartsPassDirection.forRound(1, seatCount = 3))
        assertEquals(HeartsPassDirection.RIGHT, HeartsPassDirection.forRound(2, seatCount = 3))
        assertEquals(HeartsPassDirection.HOLD, HeartsPassDirection.forRound(3, seatCount = 3))

        val seats3 = (0 until 3).map { HeartsSeatDraft("p$it", "P$it", isBot = true) }
        val state3 = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules(targetScore = 50, playerCount = 3), seats = seats3),
            sessionId = "hearts_3p",
            random = Random(303L),
        )
        assertEquals(3, state3.seatCount)
        assertTrue(state3.players.all { it.hand.size == 17 })
        assertEquals(51, state3.players.flatMap { it.hand }.map { it.id }.toSet().size)
        assertFalse(state3.players.flatMap { it.hand }.any { it.suit == HeartsSuit.DIAMONDS && it.rank == HeartsRank.TWO })

        // 5P: 50 cards (2♣ and 2♦ removed), 10 cards each, 3♣ opens Trick 1!
        val seats5 = (0 until 5).map { HeartsSeatDraft("p$it", "P$it", isBot = true) }
        var state5 = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules(targetScore = 50, playerCount = 5), seats = seats5),
            sessionId = "hearts_5p",
            random = Random(505L),
        )
        assertEquals(5, state5.seatCount)
        assertTrue(state5.players.all { it.hand.size == 10 })
        assertEquals(50, state5.players.flatMap { it.hand }.map { it.id }.toSet().size)
        assertFalse(state5.players.flatMap { it.hand }.any { it.suit == HeartsSuit.CLUBS && it.rank == HeartsRank.TWO })
        assertFalse(state5.players.flatMap { it.hand }.any { it.suit == HeartsSuit.DIAMONDS && it.rank == HeartsRank.TWO })

        // Complete 5P pass -> leader MUST hold 3♣ and legalCards MUST be ONLY 3♣
        for (seat in 0 until 5) {
            val cards = HeartsBotEngine.choosePassCards(state5, seat, Random(seat + 99))
            state5 = HeartsEngine.reduce(state5, HeartsAction.SubmitPass(seat, cards), Random(seat + 99)).state
        }
        assertEquals(HeartsPhase.PLAYING, state5.phase)
        val legalLead5 = HeartsEngine.legalCards(state5, state5.currentSeat)
        assertEquals(1, legalLead5.size)
        assertEquals(HeartsSuit.CLUBS, legalLead5.first().suit)
        assertEquals(HeartsRank.THREE, legalLead5.first().rank)

        // Simulate full 5P match verifying unbroken-Heart lead lock on EVERY single trick lead!
        var guard = 0
        while (state5.phase != HeartsPhase.MATCH_OVER && guard < 900) {
            guard++
            state5 = when (state5.phase) {
                HeartsPhase.PASSING -> {
                    val s = state5.players.first { !it.hasSubmittedPass }.seat
                    val cards = HeartsBotEngine.choosePassCards(state5, s, Random(guard))
                    HeartsEngine.reduce(state5, HeartsAction.SubmitPass(s, cards), Random(guard)).state
                }
                HeartsPhase.PLAYING -> {
                    if (state5.currentTrick?.plays.isNullOrEmpty() && !state5.heartsBroken) {
                        val hand = state5.playerAt(state5.currentSeat)!!.hand
                        if (hand.any { !it.isHeart }) {
                            assertTrue(
                                "Players MUST NOT lead Hearts before Hearts are broken!",
                                HeartsEngine.legalCards(state5, state5.currentSeat).none { it.isHeart },
                            )
                        }
                    }
                    val card = HeartsBotEngine.chooseCard(state5, state5.currentSeat, Random(guard))!!
                    HeartsEngine.reduce(state5, HeartsAction.PlayCard(state5.currentSeat, card.id), Random(guard)).state
                }
                HeartsPhase.MOON_DECISION -> {
                    val shooter = state5.moonShooterSeat!!
                    HeartsEngine.reduce(
                        state5,
                        HeartsAction.ResolveMoon(shooter, HeartsBotEngine.shouldSubtractMoonFromSelf(state5, shooter)),
                        Random(guard),
                    ).state
                }
                HeartsPhase.HAND_SUMMARY -> HeartsEngine.reduce(state5, HeartsAction.NextHand, Random(guard)).state
                HeartsPhase.MATCH_OVER -> state5
            }
        }
        assertEquals(HeartsPhase.MATCH_OVER, state5.phase)
        assertNotNull(state5.winnerSeat)
    }

    @Test
    fun smartHeartsBotsSloughHighClubOnTrick1RespectGoneQueenAndBlockMoonThreat() {
        val c2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.TWO)
        val c4 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FOUR)
        val cAce = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.ACE)
        val sAce = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.ACE)
        val sQueen = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.QUEEN)
        val hAce = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.ACE)
        val h7 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.SEVEN)
        val h9 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.NINE)
        val d5 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FIVE)

        // 1) Trick 1 safe slough: Seat 1 holds A♣ and 4♣ on Trick 1 (no penalties allowed!) -> must slough A♣!
        val trick1State = HeartsMatchState(
            sessionId = "hearts_t1_slough",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules.DEFAULT,
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.HOLD,
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = listOf(d5)),
                HeartsPlayer(1, "p1", "Kian", isBot = true, difficulty = HeartsDifficulty.MEDIUM, hand = listOf(c4, cAce, d5)),
                HeartsPlayer(2, "p2", "Nima", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE))),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SIX))),
            ),
            currentSeat = 1,
            heartsBroken = false,
            currentTrick = HeartsTrick(index = 0, leaderSeat = 0, plays = listOf(HeartsPlay(0, c2))),
        )
        assertEquals(
            "Medium/Hard bot should safely slough A♣ on Trick 1 when penalties are forbidden!",
            cAce,
            HeartsBotEngine.chooseCard(trick1State, 1, Random(1)),
        )

        // 2) Post-Q♠ awareness: Q♠ was ALREADY played on Trick 2; Seat 1 is void in Clubs holding A♠ and A♥ -> must dump A♥, NOT A♠!
        val postQueenState = trick1State.copy(
            heartsBroken = true,
            completedTricks = listOf(
                HeartsTrick(
                    index = 1,
                    leaderSeat = 0,
                    plays = listOf(
                        HeartsPlay(0, HeartsCard.of(HeartsSuit.SPADES, HeartsRank.TWO)),
                        HeartsPlay(1, sQueen),
                        HeartsPlay(2, HeartsCard.of(HeartsSuit.SPADES, HeartsRank.THREE)),
                        HeartsPlay(3, HeartsCard.of(HeartsSuit.SPADES, HeartsRank.FOUR)),
                    ),
                    winnerSeat = 1,
                ),
            ),
            players = trick1State.players.mapIndexed { idx, p ->
                if (idx == 1) p.copy(difficulty = HeartsDifficulty.HARD, hand = listOf(sAce, hAce, d5)) else p
            },
            currentTrick = HeartsTrick(index = 2, leaderSeat = 0, plays = listOf(HeartsPlay(0, c4))),
        )
        assertEquals(
            "Once Q♠ is already played, void bot must dump A♥ instead of harmless A♠!",
            hAce,
            HeartsBotEngine.chooseCard(postQueenState, 1, Random(2)),
        )

        // 3) Hard Moon defense: Seat 0 already has 12 points alone and leads 7♥ -> Seat 1 (Hard) overtakes with 9♥ to shatter the Moon!
        val moonDefenseState = postQueenState.copy(
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = listOf(d5), capturedHeartsCount = 12),
                HeartsPlayer(1, "p1", "Kian", isBot = true, difficulty = HeartsDifficulty.HARD, hand = listOf(HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.TWO), h9)),
                HeartsPlayer(2, "p2", "Nima", hand = listOf(HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.THREE))),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.FOUR))),
            ),
            currentSeat = 1,
            currentTrick = HeartsTrick(index = 6, leaderSeat = 0, plays = listOf(HeartsPlay(0, h7))),
        )
        assertEquals(
            "Hard bot must overtake a Moon shooter's Heart trick to break the Moon!",
            h9,
            HeartsBotEngine.chooseCard(moonDefenseState, 1, Random(3)),
        )
    }
}

