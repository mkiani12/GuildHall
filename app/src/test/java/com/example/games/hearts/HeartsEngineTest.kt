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
import com.example.games.hearts.model.HeartsVariant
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
        assertEquals(HeartsPassDirection.RIGHT, HeartsPassDirection.forRound(1, seatCount = 4))
        assertEquals(HeartsPassDirection.LEFT, HeartsPassDirection.forRound(2, seatCount = 4))
        assertEquals(HeartsPassDirection.ACROSS, HeartsPassDirection.forRound(3, seatCount = 4))
        assertEquals(HeartsPassDirection.HOLD, HeartsPassDirection.forRound(4, seatCount = 4))
        assertEquals(HeartsPassDirection.RIGHT, HeartsPassDirection.forRound(5, seatCount = 4))

        // Verify recipient seats around 0=South, 1=Right(East), 2=Across(North), 3=Left(West)
        assertEquals(1, HeartsPassDirection.RIGHT.recipientSeat(0, seatCount = 4))
        assertEquals(3, HeartsPassDirection.LEFT.recipientSeat(0, seatCount = 4))
        assertEquals(2, HeartsPassDirection.ACROSS.recipientSeat(0, seatCount = 4))
        assertEquals(0, HeartsPassDirection.HOLD.recipientSeat(0, seatCount = 4))

        var state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules.DEFAULT, seats = sampleSeats()),
            sessionId = "hearts_pass_swap",
            random = Random(101L),
        )
        assertEquals(HeartsPhase.PASSING, state.phase)
        assertEquals(HeartsPassDirection.RIGHT, state.passDirection)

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

        // Seat 0 passed RIGHT to Seat 1 -> Seat 1 must now hold all 3 cards passed by Seat 0
        val seat1Ids = state.playerAt(1)!!.hand.map { it.id }.toSet()
        assertTrue(chosenBySeat.getValue(0).all { it in seat1Ids })
        assertEquals(chosenBySeat.getValue(0).toSet(), state.playerAt(1)!!.receivedPassCardIds.toSet())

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
        assertEquals(13, redactedForSeat1.playerAt(0)!!.hand.size)
        assertTrue(redactedForSeat1.playerAt(0)!!.hand.all { it.id.startsWith("HIDDEN_") })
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
        // 3P: 51 cards (2♦ removed), 17 cards each -> 23% pass = 4 cards, 2♣ opens Trick 1, R-L-Hold cycle
        assertEquals(HeartsPassDirection.RIGHT, HeartsPassDirection.forRound(1, seatCount = 3))
        assertEquals(HeartsPassDirection.LEFT, HeartsPassDirection.forRound(2, seatCount = 3))
        assertEquals(HeartsPassDirection.HOLD, HeartsPassDirection.forRound(3, seatCount = 3))

        val seats3 = (0 until 3).map { HeartsSeatDraft("p$it", "P$it", isBot = true) }
        val state3 = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules(targetScore = 50, playerCount = 3), seats = seats3),
            sessionId = "hearts_3p",
            random = Random(303L),
        )
        assertEquals(3, state3.seatCount)
        assertEquals(4, state3.passCardCount)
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

    @Test
    fun cancellingHeartsDealsExactDoubleDeckCompositionsAndStartersFor4To10Players() {
        data class DeckSpec(
            val players: Int,
            val expectedDeckSize: Int,
            val expectedHandSize: Int,
            val expectedClubsTwo: Int,
            val expectedDiamondsTwo: Int,
            val expectedBlackJokers: Int,
            val expectedRedJokers: Int,
            val expectedStarterKey: String,
        )

        val specs = listOf(
            DeckSpec(4, 104, 26, 2, 2, 0, 0, HeartsCard.TWO_OF_CLUBS_ID),
            DeckSpec(5, 100, 20, 0, 0, 0, 0, HeartsCard.THREE_OF_CLUBS_ID),
            DeckSpec(6, 102, 17, 1, 1, 0, 0, HeartsCard.TWO_OF_CLUBS_ID),
            DeckSpec(7, 105, 15, 2, 2, 1, 0, HeartsCard.BLACK_JOKER_CLUB_ZERO_ID),
            DeckSpec(8, 104, 13, 2, 2, 0, 0, HeartsCard.TWO_OF_CLUBS_ID),
            DeckSpec(9, 108, 12, 2, 2, 2, 2, HeartsCard.BLACK_JOKER_CLUB_ZERO_ID),
            DeckSpec(10, 100, 10, 0, 0, 0, 0, HeartsCard.THREE_OF_CLUBS_ID),
        )

        for (spec in specs) {
            val deck = HeartsCard.cancellingDeck(spec.players)
            assertEquals("Deck size for ${spec.players}P", spec.expectedDeckSize, deck.size)
            assertEquals("Unique card IDs for ${spec.players}P", spec.expectedDeckSize, deck.map { it.id }.toSet().size)
            assertEquals("2♣ count for ${spec.players}P", spec.expectedClubsTwo, deck.count { it.suit == HeartsSuit.CLUBS && it.rank == HeartsRank.TWO })
            assertEquals("2♦ count for ${spec.players}P", spec.expectedDiamondsTwo, deck.count { it.suit == HeartsSuit.DIAMONDS && it.rank == HeartsRank.TWO })
            assertEquals("Black Joker 0♣ count for ${spec.players}P", spec.expectedBlackJokers, deck.count { it.isBlackJokerClubZero })
            assertEquals("Red Joker 0♦ count for ${spec.players}P", spec.expectedRedJokers, deck.count { it.isRedJokerDiamondZero })
            assertEquals("Starter key for ${spec.players}P", spec.expectedStarterKey, HeartsCard.openingMatchKeyFor(HeartsVariant.CANCELLING, spec.players))

            val seats = (0 until spec.players).map { HeartsSeatDraft("p$it", "P$it", isBot = true) }
            val state = HeartsEngine.createMatch(
                config = HeartsLobbyConfig(
                    rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = spec.players, targetScore = 150),
                    seats = seats,
                ),
                sessionId = "cancelling_deck_${spec.players}p",
                random = Random(spec.players * 100L),
            )
            assertEquals(spec.players, state.seatCount)
            assertTrue("All hands size ${spec.expectedHandSize} for ${spec.players}P", state.players.all { it.hand.size == spec.expectedHandSize })
            assertEquals(spec.expectedHandSize, state.totalTricksPerHand)
        }
    }

    @Test
    fun cancellingHeartsDualStartersAndUserPairCancellationScenarioWorkExactly() {
        // 5P exact user scenario: A♣, 2♦ (void), 3♣, A♣, 4♣ -> both A♣ cancel out and 4♣ wins!
        val cAce1 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.ACE, copyIndex = 1)
        val cAce2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.ACE, copyIndex = 2)
        val d2 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.TWO, copyIndex = 1)
        val c3 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE, copyIndex = 1)
        val c4 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FOUR, copyIndex = 1)

        val userScenarioTrick = HeartsTrick(
            index = 2,
            leaderSeat = 0,
            plays = listOf(
                HeartsPlay(0, cAce1),
                HeartsPlay(1, d2),
                HeartsPlay(2, c3),
                HeartsPlay(3, cAce2),
                HeartsPlay(4, c4),
            ),
        )
        val dummyCancellingState = HeartsMatchState(
            sessionId = "user_scenario",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = 5),
            players = emptyList(),
        )
        assertEquals(setOf(0, 3), userScenarioTrick.cancelledIndices(isCancelling = true))
        assertEquals("4♣ (seat 4) must win after both A♣ cancel!", 4, dummyCancellingState.trickWinner(userScenarioTrick.plays)?.seat)

        // Dual starting card rule (5P -> 3♣): Seat 0 holds 3♣#1 and Seat 2 holds 3♣#2.
        // Seat 0 MUST lead 3♣#1, and Seat 2 MUST play 3♣#2 on their turn in Trick 1!
        val c3a = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE, copyIndex = 1)
        val c3b = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE, copyIndex = 2)
        val c5 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE, copyIndex = 1)
        val c6 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SIX, copyIndex = 1)
        val c7 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SEVEN, copyIndex = 1)
        val c8 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.EIGHT, copyIndex = 1)
        val d4 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FOUR, copyIndex = 1)
        val d5 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FIVE, copyIndex = 1)

        val dualStarterState = HeartsMatchState(
            sessionId = "dual_starter",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = 5, targetScore = 150),
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.HOLD,
            players = listOf(
                HeartsPlayer(0, "p0", "P0", hand = listOf(c3a, c5)),
                HeartsPlayer(1, "p1", "P1", hand = listOf(c6, d4)),
                HeartsPlayer(2, "p2", "P2", hand = listOf(c3b, c7)),
                HeartsPlayer(3, "p3", "P3", hand = listOf(c8, d5)),
                HeartsPlayer(4, "p4", "P4", hand = listOf(c4, d2)),
            ),
            currentSeat = 0,
            currentTrick = HeartsTrick(index = 0, leaderSeat = 0),
            openingLeadCardId = HeartsCard.THREE_OF_CLUBS_ID,
        )

        assertEquals(listOf(c3a), HeartsEngine.legalCards(dualStarterState, 0))
        val afterS0 = HeartsEngine.playCard(dualStarterState, 0, c3a.id).state
        val afterS1 = HeartsEngine.playCard(afterS0, 1, c6.id).state
        // Seat 2 holds twin 3♣#2 alongside 7♣ -> MUST play 3♣#2 on Trick 1!
        assertEquals(listOf(c3b), HeartsEngine.legalCards(afterS1, 2))
        assertFalse(HeartsEngine.playCard(afterS1, 2, c7.id).accepted)
        assertTrue(HeartsEngine.playCard(afterS1, 2, c3b.id).accepted)

        // Single holder with BOTH copies of 3♣ plays only one copy to lead (both copies are legal)
        val sameHolderState = dualStarterState.copy(
            players = dualStarterState.players.mapIndexed { idx, p ->
                when (idx) {
                    0 -> p.copy(hand = listOf(c3a, c3b, c5))
                    2 -> p.copy(hand = listOf(c7, d4))
                    else -> p
                }
            },
        )
        assertEquals(setOf(c3a.id, c3b.id), HeartsEngine.legalCards(sameHolderState, 0).map { it.id }.toSet())
    }

    @Test
    fun cancellingHeartsAllCancelledWithheldKittyReLeadAndFinalTrickFallbackWork() {
        val cAce1 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.ACE, copyIndex = 1)
        val cAce2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.ACE, copyIndex = 2)
        val h10 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.TEN, copyIndex = 1)
        val dJack = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.JACK, copyIndex = 1)
        val d3 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.THREE, copyIndex = 1)
        val d9 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.NINE, copyIndex = 1)
        val s2 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.TWO, copyIndex = 1)
        val s3 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.THREE, copyIndex = 1)
        val sAce1 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.ACE, copyIndex = 1)
        val sAce2 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.ACE, copyIndex = 2)
        val h2 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.TWO, copyIndex = 1)
        val h3 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.THREE, copyIndex = 1)

        // Trick 2 (not Trick 1): Seat 0 leads A♣, Seat 1 follows A♣ (cancels!), Seats 2 & 3 are void and dump 10♥ & J♦.
        // No led-suit Clubs survive -> ALL-CANCELLED! Cards enter withheld kitty; Seat 0 leads again!
        val state = HeartsMatchState(
            sessionId = "withheld_kitty_test",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = 4, targetScore = 150, jackOfDiamondsBonus = true),
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.HOLD,
            players = listOf(
                HeartsPlayer(0, "p0", "P0", hand = listOf(cAce1, d3, sAce1)),
                HeartsPlayer(1, "p1", "P1", hand = listOf(cAce2, d9, sAce2)),
                HeartsPlayer(2, "p2", "P2", hand = listOf(h10, s2, h2)),
                HeartsPlayer(3, "p3", "P3", hand = listOf(dJack, s3, h3)),
            ),
            currentSeat = 0,
            heartsBroken = false,
            currentTrick = HeartsTrick(index = 1, leaderSeat = 0),
            completedTricks = listOf(HeartsTrick(index = 0, leaderSeat = 0, winnerSeat = 0)),
            lastTrickWinnerSeat = 0,
        )

        var s = HeartsEngine.playCard(state, 0, cAce1.id).state
        s = HeartsEngine.playCard(s, 1, cAce2.id).state
        s = HeartsEngine.playCard(s, 2, h10.id).state
        assertTrue("Dumping 10♥ off-suit breaks Hearts", s.heartsBroken)
        s = HeartsEngine.playCard(s, 3, dJack.id).state

        assertEquals("4 cards held in withheld kitty", 4, s.withheldCards.size)
        assertEquals(1, s.withheldTrickCount)
        assertEquals("Same leader (seat 0) must lead again!", 0, s.currentSeat)
        val heldLastTrick = s.lastTrick!!
        assertTrue("Last completed trick recorded as all-cancelled", heldLastTrick.wasAllCancelled)
        assertNull("Withheld trick has no winner yet", heldLastTrick.winnerSeat)
        assertEquals("No player has been scored withheld cards yet", 0, s.players.sumOf { it.capturedHeartsCount })

        // Next trick: Seat 0 leads 3♦, Seat 1 wins with 9♦, Seats 2 & 3 off-suit -> Seat 1 sweeps BOTH tricks (10♥ + J♦)!
        s = HeartsEngine.playCard(s, 0, d3.id).state
        s = HeartsEngine.playCard(s, 1, d9.id).state
        s = HeartsEngine.playCard(s, 2, s2.id).state
        s = HeartsEngine.playCard(s, 3, s3.id).state

        assertTrue("Withheld kitty cleared after winner sweeps it", s.withheldCards.isEmpty())
        assertEquals(0, s.withheldTrickCount)
        assertEquals("Seat 1 became lastTrickWinnerSeat", 1, s.lastTrickWinnerSeat)
        assertEquals("Seat 1 swept 10♥ from withheld kitty", 1, s.playerAt(1)!!.capturedHeartsCount)
        assertEquals("Seat 1 swept J♦ from withheld kitty", 1, s.playerAt(1)!!.effectiveJackCount)
        assertEquals(4, s.lastTrick!!.sweptKittyCount)

        // Final trick (1 card each left): Seat 1 leads A♠, Seat 2 dumps 2♥, Seat 3 dumps 3♥, Seat 0 plays A♠ (cancels!)
        // Final trick all-cancels -> awarded to lastTrickWinnerSeat (Seat 1)!
        s = HeartsEngine.playCard(s, 1, sAce2.id).state
        s = HeartsEngine.playCard(s, 2, h2.id).state
        s = HeartsEngine.playCard(s, 3, h3.id).state
        s = HeartsEngine.playCard(s, 0, sAce1.id).state

        assertEquals(HeartsPhase.HAND_SUMMARY, s.phase)
        assertTrue("Withheld kitty empty at hand end", s.withheldCards.isEmpty())
        assertEquals("Final cancelled trick's 2♥ & 3♥ go to lastTrickWinnerSeat (Seat 1)", 3, s.playerAt(1)!!.capturedHeartsCount)
        // Seat 1 scored 3 Hearts (+3) and 1 J♦ (-10) = -7!
        assertEquals(-7, s.lastRoundSummary!!.roundDeltas[1])
    }

    @Test
    fun cancellingHeartsEnforcesQueenBreaksHeartsToggleAndUnbrokenReLead() {
        val c5 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE, copyIndex = 1)
        val c6 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SIX, copyIndex = 1)
        val sQueen = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.QUEEN, copyIndex = 1)
        val d4 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FOUR, copyIndex = 1)
        val h5 = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.FIVE, copyIndex = 1)

        fun buildState(queenBreaks: Boolean) = HeartsMatchState(
            sessionId = "q_break_$queenBreaks",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(
                variant = HeartsVariant.CANCELLING,
                playerCount = 4,
                queenBreaksHearts = queenBreaks,
            ),
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.HOLD,
            players = listOf(
                HeartsPlayer(0, "p0", "P0", hand = listOf(c5, h5)),
                HeartsPlayer(1, "p1", "P1", hand = listOf(sQueen, d4)),
                HeartsPlayer(2, "p2", "P2", hand = listOf(c6, d4.copy(id = "D4_2"))),
                HeartsPlayer(3, "p3", "P3", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SEVEN, 1), d4.copy(id = "D4_3"))),
            ),
            currentSeat = 0,
            heartsBroken = false,
            currentTrick = HeartsTrick(index = 1, leaderSeat = 0),
            completedTricks = listOf(HeartsTrick(index = 0, leaderSeat = 0, winnerSeat = 0)),
        )

        // Default OFF: playing Q♠ off-suit does NOT break Hearts
        val offAfterLead = HeartsEngine.playCard(buildState(false), 0, c5.id).state
        val offAfterQueen = HeartsEngine.playCard(offAfterLead, 1, sQueen.id).state
        assertFalse("Q♠ must NOT break Hearts when queenBreaksHearts is OFF", offAfterQueen.heartsBroken)

        // Toggle ON: playing Q♠ off-suit DOES break Hearts
        val onAfterLead = HeartsEngine.playCard(buildState(true), 0, c5.id).state
        val onAfterQueen = HeartsEngine.playCard(onAfterLead, 1, sQueen.id).state
        assertTrue("Q♠ MUST break Hearts when queenBreaksHearts is ON", onAfterQueen.heartsBroken)
    }

    @Test
    fun cancellingHearts52PointMoonDoesNotRequireJackOfDiamondsAndScoresBothJacksIndependently() {
        val hAce = HeartsCard.of(HeartsSuit.HEARTS, HeartsRank.ACE, copyIndex = 2)
        val dJack2 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.JACK, copyIndex = 2)
        val c3 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.THREE, copyIndex = 1)
        val s2 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.TWO, copyIndex = 1)

        // Seat 0 already captured 25 Hearts + 2×Q♠ (and ZERO J♦!). Seat 1 captured 1×J♦, Seat 2 will NOT win this trick.
        // Seat 0 wins final trick with A♥ (26th Heart) + J♦#2 -> Seat 0 has 26♥ + 2×Q♠ = 52 penalty points -> SHOOT THE MOON!
        // Seat 1 STILL gets -10 for their J♦#1, and Seat 0 STILL gets -10 for J♦#2!
        val preFinal = HeartsMatchState(
            sessionId = "cancelling_moon_52",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules(
                variant = HeartsVariant.CANCELLING,
                playerCount = 4,
                targetScore = 150,
                jackOfDiamondsBonus = true,
            ),
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.HOLD,
            players = listOf(
                HeartsPlayer(
                    seat = 0, id = "p0", name = "Saba",
                    hand = emptyList(),
                    capturedHeartsCount = 25,
                    capturedQueenOfSpades = true,
                    capturedQueenOfSpadesCount = 2,
                    totalScore = 40,
                ),
                HeartsPlayer(
                    seat = 1, id = "p1", name = "Kian",
                    hand = emptyList(),
                    capturedJackOfDiamonds = true,
                    capturedJackOfDiamondsCount = 1,
                    totalScore = 30,
                ),
                HeartsPlayer(seat = 2, id = "p2", name = "Nima", hand = emptyList(), totalScore = 20),
                HeartsPlayer(seat = 3, id = "p3", name = "Dorsa", hand = listOf(s2), totalScore = 10),
            ),
            currentSeat = 3,
            heartsBroken = true,
            currentTrick = HeartsTrick(
                index = 25,
                leaderSeat = 0,
                plays = listOf(
                    HeartsPlay(0, hAce),
                    HeartsPlay(1, dJack2),
                    HeartsPlay(2, c3),
                ),
            ),
            completedTricks = List(25) { HeartsTrick(index = it, leaderSeat = 0, winnerSeat = 0) },
        )

        val moonTriggered = HeartsEngine.playCard(preFinal, 3, s2.id)
        assertTrue(moonTriggered.accepted)
        assertEquals(HeartsPhase.MOON_DECISION, moonTriggered.state.phase)
        assertEquals(0, moonTriggered.state.moonShooterSeat)

        // Option A: +52 to all rivals, PLUS independent -10 for Seat 0's J♦ AND -10 for Seat 1's J♦!
        val addRivals = HeartsEngine.resolveMoon(moonTriggered.state, seat = 0, subtractFromSelf = false).state
        val addSummary = addRivals.lastRoundSummary!!
        assertEquals(52, addSummary.moonPoints)
        assertEquals(listOf(-10, 42, 52, 52), addSummary.roundDeltas)
        assertEquals(listOf(30, 72, 72, 62), addRivals.players.map { it.totalScore })

        // Option B: -52 to self, PLUS independent -10 for Seat 0's J♦ (-62) AND -10 for Seat 1's J♦!
        val subSelf = HeartsEngine.resolveMoon(moonTriggered.state, seat = 0, subtractFromSelf = true).state
        assertEquals(listOf(-62, -10, 0, 0), subSelf.lastRoundSummary!!.roundDeltas)
        assertEquals(listOf(-22, 20, 20, 10), subSelf.players.map { it.totalScore })
    }

    @Test
    fun cancellingHeartsFullBotSimulationsCompleteCleanlyFor4_5_7_9_And10Players() {
        val playerCounts = listOf(4, 5, 7, 9, 10)
        for (n in playerCounts) {
            val seats = (0 until n).map { i ->
                val diff = when (i % 3) {
                    0 -> HeartsDifficulty.HARD
                    1 -> HeartsDifficulty.MEDIUM
                    else -> HeartsDifficulty.EASY
                }
                HeartsSeatDraft("p$i", "Bot$i", avatarId = i % 10, isBot = true, difficulty = diff)
            }
            var state = HeartsEngine.createMatch(
                config = HeartsLobbyConfig(
                    rules = HeartsRules(
                        variant = HeartsVariant.CANCELLING,
                        playerCount = n,
                        targetScore = 100,
                        jackOfDiamondsBonus = true,
                        queenBreaksHearts = false,
                    ),
                    seats = seats,
                ),
                sessionId = "cancelling_bot_sim_${n}p",
                random = Random(n * 999L),
            )

            // Play a full hand (passing + all tricks + Moon decision if any) cleanly to HAND_SUMMARY / MATCH_OVER
            var guard = 0
            while (state.phase != HeartsPhase.HAND_SUMMARY && state.phase != HeartsPhase.MATCH_OVER && guard < 400) {
                guard++
                state = when (state.phase) {
                    HeartsPhase.PASSING -> {
                        val seat = state.players.first { !it.hasSubmittedPass }.seat
                        val chosen = HeartsBotEngine.choosePassCards(state, seat, Random(guard))
                        val res = HeartsEngine.reduce(state, HeartsAction.SubmitPass(seat, chosen), Random(guard))
                        assertTrue("Pass failed for ${n}P seat $seat: ${res.errorEn}", res.accepted)
                        res.state
                    }
                    HeartsPhase.PLAYING -> {
                        val card = HeartsBotEngine.chooseCard(state, state.currentSeat, Random(guard))
                        assertNotNull("Bot found no legal card in ${n}P", card)
                        val res = HeartsEngine.reduce(state, HeartsAction.PlayCard(state.currentSeat, card!!.id), Random(guard))
                        assertTrue("Play failed for ${n}P seat ${state.currentSeat}: ${res.errorEn}", res.accepted)
                        res.state
                    }
                    HeartsPhase.MOON_DECISION -> {
                        val shooter = state.moonShooterSeat!!
                        val sub = HeartsBotEngine.shouldSubtractMoonFromSelf(state, shooter)
                        HeartsEngine.reduce(state, HeartsAction.ResolveMoon(shooter, sub), Random(guard)).state
                    }
                    HeartsPhase.HAND_SUMMARY, HeartsPhase.MATCH_OVER -> state
                }
            }

            assertTrue("Expected hand to finish cleanly for ${n}P (phase=${state.phase})", state.phase == HeartsPhase.HAND_SUMMARY || state.phase == HeartsPhase.MATCH_OVER)
            assertTrue("All hands empty at end of ${n}P hand", state.players.all { it.hand.isEmpty() })
            assertTrue("Withheld kitty empty at end of ${n}P hand", state.withheldCards.isEmpty())
            val totalHearts = state.players.sumOf { it.capturedHeartsCount }
            val totalQueens = state.players.sumOf { it.effectiveQueenCount }
            val totalJacks = state.players.sumOf { it.effectiveJackCount }
            assertEquals("All 26 Hearts conserved in ${n}P", 26, totalHearts)
            assertEquals("Both Q♠ conserved in ${n}P", 2, totalQueens)
            assertEquals("Both J♦ conserved in ${n}P", 2, totalJacks)

            // Verify JSON codec round-trip preserves Cancelling Hearts fields
            val encoded = HeartsStateCodec.encodeState(state)
            val decoded = HeartsStateCodec.decodeState(encoded)
            assertNotNull(decoded)
            assertEquals(HeartsVariant.CANCELLING, decoded!!.rules.variant)
            assertEquals(n, decoded.seatCount)
        }
    }

    @Test
    fun cancellingHeartsBalancedPassCountsValidationAndRedactionWork() {
        // Universal 23% half-up formula for Classic Hearts (2–5P)
        val expectedClassicCounts = mapOf(
            2 to 3, // 13 * 0.23 = 2.99 -> 3
            3 to 4, // 17 * 0.23 = 3.91 -> 4
            4 to 3, // 13 * 0.23 = 2.99 -> 3
            5 to 2, // 10 * 0.23 = 2.30 -> 2
        )
        expectedClassicCounts.forEach { (players, expectedPass) ->
            assertEquals(
                "23% pass count mismatch for ${players}P Classic Hearts",
                expectedPass,
                HeartsMatchState.passCardCountFor(HeartsVariant.CLASSIC, players),
            )
        }

        // Universal 23% half-up formula for Cancelling Hearts (4–10P)
        val expectedCancellingCounts = mapOf(
            4 to 6,  // 26 * 0.23 = 5.98 -> 6
            5 to 5,  // 20 * 0.23 = 4.60 -> 5
            6 to 4,  // 17 * 0.23 = 3.91 -> 4
            7 to 3,  // 15 * 0.23 = 3.45 -> 3
            8 to 3,  // 13 * 0.23 = 2.99 -> 3
            9 to 3,  // 12 * 0.23 = 2.76 -> 3
            10 to 2, // 10 * 0.23 = 2.30 -> 2
        )
        expectedCancellingCounts.forEach { (players, expectedPass) ->
            assertEquals(
                "23% pass count mismatch for ${players}P Cancelling Hearts",
                expectedPass,
                HeartsMatchState.passCardCountFor(HeartsVariant.CANCELLING, players),
            )
        }

        // 4P Cancelling Hearts (26 cards each -> Pass 6): reject 3 cards, accept 6 cards, redact 6 placeholders, swap atomically
        val seats = (0 until 4).map { HeartsSeatDraft("p$it", "Player$it", isBot = false) }
        var state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = 4, targetScore = 150),
                seats = seats,
            ),
            sessionId = "balanced_pass_4p",
            random = Random(42),
        )
        assertEquals(HeartsPhase.PASSING, state.phase)
        assertEquals(HeartsPassDirection.RIGHT, state.passDirection)
        assertEquals(6, state.passCardCount)

        // Passing 3 cards must be rejected in 4P Cancelling Hearts
        val wrongThree = state.playerAt(0)!!.hand.take(3).map { it.id }
        val rejected = HeartsEngine.submitPass(state, 0, wrongThree)
        assertFalse("3 cards must be rejected when 6 cards are required", rejected.accepted)

        // Submit 6 cards for Seat 0 and verify redaction preserves exact 6 "?" placeholders
        val seat0Pass = state.playerAt(0)!!.hand.take(6).map { it.id }
        val afterSeat0 = HeartsEngine.submitPass(state, 0, seat0Pass)
        assertTrue(afterSeat0.accepted)
        state = afterSeat0.state
        assertTrue(state.playerAt(0)!!.hasSubmittedPassFor(6))
        assertFalse(state.playerAt(1)!!.hasSubmittedPassFor(6))

        val redactedForSeat1 = HeartsStateCodec.decodeState(HeartsStateCodec.encodeRedactedState(state, recipientSeat = 1))!!
        assertEquals(6, redactedForSeat1.playerAt(0)!!.pendingPassCardIds.size)
        assertTrue(redactedForSeat1.playerAt(0)!!.pendingPassCardIds.all { it == "?" })

        // Submit 6 cards for remaining seats -> transitions atomically to PLAYING and passes Right (seat 0 -> seat 1)
        val passedBySeat = mutableMapOf(0 to seat0Pass.toSet())
        for (seat in 1 until 4) {
            val pick = state.playerAt(seat)!!.hand.take(6).map { it.id }
            passedBySeat[seat] = pick.toSet()
            val res = HeartsEngine.submitPass(state, seat, pick)
            assertTrue("Seat $seat 6-card pass failed: ${res.errorEn}", res.accepted)
            state = res.state
        }

        assertEquals(HeartsPhase.PLAYING, state.phase)
        for (seat in 0 until 4) {
            val recipient = HeartsPassDirection.RIGHT.recipientSeat(seat, 4)
            val recipientHandIds = state.playerAt(recipient)!!.hand.map { it.id }.toSet()
            assertTrue(
                "Seat $recipient should receive all 6 cards passed from Seat $seat",
                recipientHandIds.containsAll(passedBySeat[seat]!!),
            )
            assertEquals(26, state.playerAt(seat)!!.hand.size)
        }
    }

    @Test
    fun generalizedNPlayerPassRotationVisitsEveryOtherSeatOnceBeforeHoldFor2To10Players() {
        assertEquals(
            listOf(HeartsPassDirection.ACROSS, HeartsPassDirection.HOLD),
            HeartsPassDirection.cycleFor(2),
        )
        assertEquals(
            listOf(HeartsPassDirection.RIGHT, HeartsPassDirection.LEFT, HeartsPassDirection.HOLD),
            HeartsPassDirection.cycleFor(3),
        )
        assertEquals(
            listOf(HeartsPassDirection.RIGHT, HeartsPassDirection.LEFT, HeartsPassDirection.ACROSS, HeartsPassDirection.HOLD),
            HeartsPassDirection.cycleFor(4),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(5),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.ACROSS,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(6),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.RIGHT_3,
                HeartsPassDirection.LEFT_3,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(7),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.RIGHT_3,
                HeartsPassDirection.LEFT_3,
                HeartsPassDirection.ACROSS,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(8),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.RIGHT_3,
                HeartsPassDirection.LEFT_3,
                HeartsPassDirection.RIGHT_4,
                HeartsPassDirection.LEFT_4,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(9),
        )
        assertEquals(
            listOf(
                HeartsPassDirection.RIGHT,
                HeartsPassDirection.LEFT,
                HeartsPassDirection.RIGHT_2,
                HeartsPassDirection.LEFT_2,
                HeartsPassDirection.RIGHT_3,
                HeartsPassDirection.LEFT_3,
                HeartsPassDirection.RIGHT_4,
                HeartsPassDirection.LEFT_4,
                HeartsPassDirection.ACROSS,
                HeartsPassDirection.HOLD,
            ),
            HeartsPassDirection.cycleFor(10),
        )

        // Bijection verification for EVERY table size 2..10:
        // Across rounds 1..(N-1), seat 0 must pass to every seat 1..(N-1) exactly once, then HOLD on round N, then repeat!
        for (n in 2..10) {
            val cycle = HeartsPassDirection.cycleFor(n)
            assertEquals("Cycle length must equal seat count for ${n}P", n, cycle.size)
            assertEquals("Final round of cycle must be HOLD for ${n}P", HeartsPassDirection.HOLD, cycle.last())
            val recipientsFromSeat0 = cycle.dropLast(1).map { it.recipientSeat(0, n) }
            assertEquals(
                "Seat 0 must pass to every other player 1..${n - 1} once in ${n}P",
                (1 until n).toSet(),
                recipientsFromSeat0.toSet(),
            )
            assertEquals(n - 1, recipientsFromSeat0.size)
            // Verify wrap-around on round N+1
            assertEquals(cycle.first(), HeartsPassDirection.forRound(n + 1, n))
        }
    }

    @Test
    fun receivedPassCardIdsPersistUntilEachIndividualPassedCardIsPlayed() {
        val c2 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.TWO)
        val c5 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.FIVE)
        val c8 = HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.EIGHT)
        val d4 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.FOUR)
        val d9 = HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.NINE)
        val s3 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.THREE)
        val s6 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.SIX)
        val s9 = HeartsCard.of(HeartsSuit.SPADES, HeartsRank.NINE)

        // Seat 0 holds 2♣ (original), 5♣ (passed), 4♦ (passed).
        var state = HeartsMatchState(
            sessionId = "hearts_passed_persist",
            mode = HeartsPlayMode.PASS_AND_PLAY,
            rules = HeartsRules.DEFAULT,
            roundNumber = 1,
            phase = HeartsPhase.PLAYING,
            passDirection = HeartsPassDirection.RIGHT,
            players = listOf(
                HeartsPlayer(0, "p0", "Saba", hand = listOf(c2, c5, d4), receivedPassCardIds = listOf(c5.id, d4.id)),
                HeartsPlayer(1, "p1", "Kian", hand = listOf(c8, d9, s3)),
                HeartsPlayer(2, "p2", "Nima", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SIX), s6, HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.TEN))),
                HeartsPlayer(3, "p3", "Dorsa", hand = listOf(HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SEVEN), s9, HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.KING))),
            ),
            currentSeat = 0,
            currentTrick = HeartsTrick(index = 0, leaderSeat = 0),
        )

        // Playing non-passed card 2♣ must leave BOTH receivedPassCardIds (5♣, 4♦) highlighted!
        state = HeartsEngine.playCard(state, 0, c2.id).state
        assertEquals(listOf(c5.id, d4.id), state.playerAt(0)!!.receivedPassCardIds)

        // Finish Trick 1 (Seat 1 wins with 8♣)
        state = HeartsEngine.playCard(state, 1, c8.id).state
        state = HeartsEngine.playCard(state, 2, HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SIX).id).state
        state = HeartsEngine.playCard(state, 3, HeartsCard.of(HeartsSuit.CLUBS, HeartsRank.SEVEN).id).state

        // Trick 2: Seat 1 leads 9♦ -> Seat 0 plays passed 4♦ -> ONLY 4♦ is removed; 5♣ remains highlighted!
        state = HeartsEngine.playCard(state, 1, d9.id).state
        state = HeartsEngine.playCard(state, 2, HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.TEN).id).state
        state = HeartsEngine.playCard(state, 3, HeartsCard.of(HeartsSuit.DIAMONDS, HeartsRank.KING).id).state
        state = HeartsEngine.playCard(state, 0, d4.id).state
        assertEquals(listOf(c5.id), state.playerAt(0)!!.receivedPassCardIds)

        // Trick 3: Seat 3 leads 9♠ -> Seat 0 plays passed 5♣ -> now receivedPassCardIds becomes empty!
        state = HeartsEngine.playCard(state, 3, s9.id).state
        state = HeartsEngine.playCard(state, 0, c5.id).state
        assertTrue(state.playerAt(0)!!.receivedPassCardIds.isEmpty())
    }
}



