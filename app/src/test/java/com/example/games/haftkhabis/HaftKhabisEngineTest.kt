package com.example.games.haftkhabis

import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.games.haftkhabis.engine.HaftKhabisAction
import com.example.games.haftkhabis.engine.HaftKhabisBotEngine
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.engine.HaftKhabisMoveResult
import com.example.games.haftkhabis.engine.HaftKhabisStateCodec
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisPlayer
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.haftkhabis.model.HaftKhabisSuit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HaftKhabisEngineTest {

    private fun seats(count: Int, allBots: Boolean = true): List<HaftKhabisSeatDraft> =
        (0 until count).map { idx ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = "p$idx",
                name = "Player ${idx + 1}",
                avatarId = idx,
                isBot = allBots || idx > 0,
                difficulty = when (idx % 3) {
                    0 -> HaftKhabisDifficulty.HARD
                    1 -> HaftKhabisDifficulty.MEDIUM
                    else -> HaftKhabisDifficulty.EASY
                },
            )
        }

    private fun requireAccepted(result: HaftKhabisMoveResult): HaftKhabisMatchState =
        when (result) {
            is HaftKhabisMoveResult.Accepted -> result.state
            is HaftKhabisMoveResult.Rejected -> error("Unexpected rejection: ${result.reasonEn}")
        }

    @Test
    fun initialDealGivesSevenCardsEachAndNonSpecialStarterAcross2To5Players() {
        for (playerCount in 2..5) {
            val state = HaftKhabisEngine.createMatch(
                config = HaftKhabisLobbyConfig(
                    mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                    rules = HaftKhabisRules(playerCount = playerCount, matchMode = HaftKhabisMatchMode.SINGLE_ROUND),
                    seats = seats(playerCount),
                ),
                seed = 100L + playerCount,
                sessionId = "hk_deal_$playerCount",
            )
            assertEquals(playerCount, state.seatCount)
            assertTrue(state.players.all { it.hand.size == 7 })
            assertEquals(1, state.discardPile.size)
            assertFalse("Starter discard card must not be a special card", state.topDiscard!!.isSpecial)
            assertEquals(state.topDiscard!!.suit, state.activeSuit)
            assertEquals(52 - playerCount * 7 - 1, state.drawStock.size)
        }
    }

    @Test
    fun evilSevenStacksPenaltyAndCannotBeDeflectedByWildJack() {
        val c7 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.SEVEN)
        val h7 = HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.SEVEN)
        val sJack = HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.JACK)
        val c4 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.FOUR)
        val c5 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.FIVE)
        val d9 = HaftKhabisCard(HaftKhabisSuit.DIAMONDS, HaftKhabisRank.NINE)

        val base = HaftKhabisMatchState(
            sessionId = "hk_seven_stack",
            mode = HaftKhabisPlayMode.PASS_AND_PLAY,
            rules = HaftKhabisRules(playerCount = 3),
            players = listOf(
                HaftKhabisPlayer(0, "p0", "Saba", hand = listOf(c7, d9)),
                HaftKhabisPlayer(1, "p1", "Kian", hand = listOf(h7, sJack, c4)),
                HaftKhabisPlayer(2, "p2", "Nima", hand = listOf(c5, d9)),
            ),
            currentSeat = 0,
            discardPile = listOf(HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.THREE)),
            activeSuit = HaftKhabisSuit.CLUBS,
            drawStock = listOf(
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.THREE),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FOUR),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FIVE),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.SIX),
                HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.THREE),
            ),
        )

        // Seat 0 plays 7♣ -> pendingDrawPenalty = 2, turn moves to Seat 1
        val afterFirst7 = requireAccepted(HaftKhabisEngine.reduce(base, HaftKhabisAction.PlayCard(0, c7.id)))
        assertEquals(2, afterFirst7.pendingDrawPenalty)
        assertEquals(1, afterFirst7.currentSeat)
        assertEquals(HaftKhabisEventKind.SEVEN_STACKED, afterFirst7.lastEvent.kind)

        // Seat 1 cannot play Wild Jack or 4♣ against active Evil 7; ONLY 7♥ is legal!
        assertEquals(listOf(h7), HaftKhabisEngine.legalCards(afterFirst7, 1))
        assertTrue(HaftKhabisEngine.reduce(afterFirst7, HaftKhabisAction.PlayCard(1, sJack.id)) is HaftKhabisMoveResult.Rejected)

        // Seat 1 stacks 7♥ -> pendingDrawPenalty = 4, turn moves to Seat 2
        val afterSecond7 = requireAccepted(HaftKhabisEngine.reduce(afterFirst7, HaftKhabisAction.PlayCard(1, h7.id)))
        assertEquals(4, afterSecond7.pendingDrawPenalty)
        assertEquals(4, afterSecond7.maxSevenStackThisMatch)
        assertEquals(2, afterSecond7.currentSeat)

        // Seat 2 has no 7 -> draws 4 penalty cards, penalty resets to 0, turn advances to Seat 0
        val afterDraw = requireAccepted(HaftKhabisEngine.reduce(afterSecond7, HaftKhabisAction.DrawFromStock(2)))
        assertEquals(0, afterDraw.pendingDrawPenalty)
        assertEquals(6, afterDraw.playerAt(2)!!.hand.size)
        assertEquals(0, afterDraw.currentSeat)
        assertEquals(HaftKhabisEventKind.SEVEN_PENALTY_DRAWN, afterDraw.lastEvent.kind)
    }

    @Test
    fun specialCardsTwoEightTenAceAndJackBehaveAccordingToClassicIranRules() {
        val c2 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.TWO)
        val c8 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.EIGHT)
        val c6 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.SIX)
        val c10 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.TEN)
        val cAce = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.ACE)
        val dJack = HaftKhabisCard(HaftKhabisSuit.DIAMONDS, HaftKhabisRank.JACK)
        val h9 = HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.NINE)

        val base3P = HaftKhabisMatchState(
            sessionId = "hk_powers_3p",
            mode = HaftKhabisPlayMode.PASS_AND_PLAY,
            rules = HaftKhabisRules(playerCount = 3),
            players = listOf(
                HaftKhabisPlayer(0, "p0", "Saba", hand = listOf(c2, c8, c6, c10, cAce, dJack, h9)),
                HaftKhabisPlayer(1, "p1", "Kian", hand = listOf(h9, c6)),
                HaftKhabisPlayer(2, "p2", "Nima", hand = listOf(h9, c6)),
            ),
            currentSeat = 0,
            discardPile = listOf(HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.THREE)),
            activeSuit = HaftKhabisSuit.CLUBS,
            drawStock = listOf(
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FOUR),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FIVE),
            ),
        )

        // 1) Card 2 in 3P enters CHOOSE_TARGET -> target draws 1 card
        val after2 = requireAccepted(HaftKhabisEngine.reduce(base3P, HaftKhabisAction.PlayCard(0, c2.id)))
        assertEquals(HaftKhabisPhase.CHOOSE_TARGET, after2.phase)
        assertEquals(0, after2.pendingActorSeat)
        val afterTarget = requireAccepted(HaftKhabisEngine.reduce(after2, HaftKhabisAction.ChooseTarget(0, targetSeat = 2)))
        assertEquals(HaftKhabisPhase.PLAYING, afterTarget.phase)
        assertEquals(3, afterTarget.playerAt(2)!!.hand.size)
        assertEquals(1, afterTarget.currentSeat)

        // 2) Card 2 in 2P auto-targets the sole rival immediately without CHOOSE_TARGET prompt!
        val base2P = base3P.copy(
            rules = HaftKhabisRules(playerCount = 2),
            players = base3P.players.take(2),
        )
        val after2In2P = requireAccepted(HaftKhabisEngine.reduce(base2P, HaftKhabisAction.PlayCard(0, c2.id)))
        assertEquals(HaftKhabisPhase.PLAYING, after2In2P.phase)
        assertEquals(3, after2In2P.playerAt(1)!!.hand.size)
        assertEquals(1, after2In2P.currentSeat)

        // 3) Card 8 activates bonusPlayActive -> same player plays again OR taps EndBonusPlay
        val after8 = requireAccepted(HaftKhabisEngine.reduce(base3P, HaftKhabisAction.PlayCard(0, c8.id)))
        assertTrue(after8.bonusPlayActive)
        assertEquals(0, after8.currentSeat)
        val afterEndBonus = requireAccepted(HaftKhabisEngine.reduce(after8, HaftKhabisAction.EndBonusPlay(0)))
        assertFalse(afterEndBonus.bonusPlayActive)
        assertEquals(1, afterEndBonus.currentSeat)

        // 4) Card 10 reverses direction in 3P (seat 0 -> seat 2), and acts as Skip in 2P (seat 0 goes again!)
        val after10In3P = requireAccepted(HaftKhabisEngine.reduce(base3P, HaftKhabisAction.PlayCard(0, c10.id)))
        assertEquals(-1, after10In3P.direction)
        assertEquals(2, after10In3P.currentSeat)
        val after10In2P = requireAccepted(HaftKhabisEngine.reduce(base2P, HaftKhabisAction.PlayCard(0, c10.id)))
        assertEquals(0, after10In2P.currentSeat)

        // 5) Ace skips next player (seat 0 -> seat 2 in 3P)
        val afterAce = requireAccepted(HaftKhabisEngine.reduce(base3P, HaftKhabisAction.PlayCard(0, cAce.id)))
        assertEquals(2, afterAce.currentSeat)
        assertEquals(HaftKhabisEventKind.ACE_SKIPPED, afterAce.lastEvent.kind)

        // 6) Wild Jack playable on any non-penalty suit -> opens CHOOSE_SUIT -> updates activeSuit
        val afterJack = requireAccepted(HaftKhabisEngine.reduce(base3P, HaftKhabisAction.PlayCard(0, dJack.id)))
        assertEquals(HaftKhabisPhase.CHOOSE_SUIT, afterJack.phase)
        val afterSuit = requireAccepted(HaftKhabisEngine.reduce(afterJack, HaftKhabisAction.ChooseSuit(0, HaftKhabisSuit.HEARTS)))
        assertEquals(HaftKhabisPhase.PLAYING, afterSuit.phase)
        assertEquals(HaftKhabisSuit.HEARTS, afterSuit.activeSuit)
        assertEquals(1, afterSuit.currentSeat)
    }

    @Test
    fun takKartDeclarationAndOpponentCatchPenaltyAndStockReshuffleWork() {
        val c4 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.FOUR)
        val d9 = HaftKhabisCard(HaftKhabisSuit.DIAMONDS, HaftKhabisRank.NINE)
        val h5 = HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.FIVE)

        val state = HaftKhabisMatchState(
            sessionId = "hk_tak_kart",
            mode = HaftKhabisPlayMode.PASS_AND_PLAY,
            rules = HaftKhabisRules(playerCount = 2),
            players = listOf(
                HaftKhabisPlayer(0, "p0", "Saba", hand = listOf(c4, d9)),
                HaftKhabisPlayer(1, "p1", "Kian", hand = listOf(h5, d9)),
            ),
            currentSeat = 0,
            discardPile = listOf(
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.THREE),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FOUR),
                HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FIVE),
                HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.THREE),
            ),
            activeSuit = HaftKhabisSuit.CLUBS,
            drawStock = emptyList(), // forces automatic discard-to-stock reshuffle!
        )

        // Seat 0 drops from 2 cards -> 1 card WITHOUT calling Tak-Kart -> becomes vulnerable!
        val forgotten = requireAccepted(HaftKhabisEngine.reduce(state, HaftKhabisAction.PlayCard(0, c4.id)))
        assertTrue(forgotten.playerAt(0)!!.takKartVulnerable)
        assertEquals(1, HaftKhabisEngine.catchableTargets(forgotten, catcherSeat = 1).size)

        // Seat 1 catches Seat 0 -> automatic stock reshuffle + Seat 0 draws 2 penalty cards!
        val caught = requireAccepted(HaftKhabisEngine.reduce(forgotten, HaftKhabisAction.CatchTakKart(1, targetSeat = 0), Random(55L)))
        assertFalse(caught.playerAt(0)!!.takKartVulnerable)
        assertEquals(3, caught.playerAt(0)!!.hand.size)
        assertEquals(1, caught.playerAt(1)!!.catchesMade)
        assertEquals(HaftKhabisEventKind.TAK_KART_CAUGHT, caught.lastEvent.kind)

        // Contrast: Pre-arming Tak-Kart at 2 cards prevents vulnerability!
        val armed = requireAccepted(HaftKhabisEngine.reduce(state, HaftKhabisAction.DeclareTakKart(0)))
        assertTrue(armed.playerAt(0)!!.takKartArmed)
        val safeDrop = requireAccepted(HaftKhabisEngine.reduce(armed, HaftKhabisAction.PlayCard(0, c4.id)))
        assertTrue(safeDrop.playerAt(0)!!.takKartDeclared)
        assertFalse(safeDrop.playerAt(0)!!.takKartVulnerable)
        assertTrue(HaftKhabisEngine.catchableTargets(safeDrop, catcherSeat = 1).isEmpty())
    }

    @Test
    fun smartBotsFinishMatchesAcross2To5PlayersAndCodecRedactsHandsAndStock() {
        for (playerCount in listOf(2, 3, 4, 5)) {
            val mode = if (playerCount == 4) HaftKhabisMatchMode.POINTS_100 else HaftKhabisMatchMode.SINGLE_ROUND
            var state = HaftKhabisEngine.createMatch(
                config = HaftKhabisLobbyConfig(
                    mode = HaftKhabisPlayMode.NEARBY,
                    rules = HaftKhabisRules(playerCount = playerCount, matchMode = mode),
                    seats = seats(playerCount, allBots = true),
                ),
                seed = 700L + playerCount,
                sessionId = "hk_sim_$playerCount",
            )

            // Verify Nearby codec redaction keeps hand sizes & stock size without leaking rival identities
            val redactedJson = HaftKhabisStateCodec.encodeRedactedState(state, viewerSeat = 0)
            val decoded = HaftKhabisStateCodec.decodeState(redactedJson)!!
            assertEquals(state.playerAt(0)!!.hand, decoded.playerAt(0)!!.hand)
            assertEquals(state.playerAt(1)!!.hand.size, decoded.playerAt(1)!!.hand.size)
            assertEquals(state.drawStock.size, decoded.drawStock.size)
            assertTrue(decoded.playerAt(1)!!.hand.all { it.suit == HaftKhabisSuit.SPADES && it.rank == HaftKhabisRank.TWO })

            // Verify online payload round-trip
            val action = HaftKhabisAction.ChooseSuit(seat = 0, suit = HaftKhabisSuit.DIAMONDS)
            val payloadJson = HaftKhabisStateCodec.encodeOnlineActionPayload(action)
            assertEquals(action, HaftKhabisStateCodec.decodeOnlineActionPayload(payloadJson))

            var guard = 0
            while (state.phase != HaftKhabisPhase.MATCH_OVER && guard < 1500) {
                guard++
                val nextAction = when (state.phase) {
                    HaftKhabisPhase.ROUND_SUMMARY -> HaftKhabisAction.NextRound
                    HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET ->
                        HaftKhabisBotEngine.chooseAction(state, state.pendingActorSeat!!, rng = Random(guard))
                    HaftKhabisPhase.PLAYING ->
                        HaftKhabisBotEngine.chooseAction(state, state.currentSeat, rng = Random(guard))
                    HaftKhabisPhase.MATCH_OVER -> null
                }
                assertNotNull("Bot stalled in ${playerCount}P phase=${state.phase}", nextAction)
                state = requireAccepted(HaftKhabisEngine.reduce(state, nextAction!!, Random(guard)))
            }
            assertEquals("Match did not finish for ${playerCount}P", HaftKhabisPhase.MATCH_OVER, state.phase)
            assertNotNull(state.winnerSeat)
            assertTrue(state.roundHistory.isNotEmpty())
        }

        // Verify all 5 Haft Khabis achievements evaluate cleanly
        val ach = AchievementEvaluator.evaluateHaftKhabisMatchEnd(
            playerName = "Saba",
            avatarId = 0,
            won = true,
            chainedEvilSeven = true,
            caughtTakKartOpponent = true,
            neverDrewSevenPenalty = true,
            wonWithSpecialCard = true,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.HAFT_KHABIS_FIRST_VICTORY,
                AchievementId.HAFT_KHABIS_EVIL_SEVEN_CHAIN,
                AchievementId.HAFT_KHABIS_TAK_KART_HUNTER,
                AchievementId.HAFT_KHABIS_SURVIVOR,
                AchievementId.HAFT_KHABIS_ROYAL_FINISHER,
            ),
            ach.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun hardHaftKhabisBotLocksWildJackEndgameChainsEightWinAndAvoidsFeedingOneCardRival() {
        val c4 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.FOUR)
        val c8 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.EIGHT)
        val c10 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.TEN)
        val cAce = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.ACE)
        val c9 = HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.NINE)
        val dJack = HaftKhabisCard(HaftKhabisSuit.DIAMONDS, HaftKhabisRank.JACK)
        val h5 = HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.FIVE)
        val s6 = HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.SIX)
        val filler = listOf(
            HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.THREE),
            HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FOUR),
            HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.FIVE),
            HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.THREE),
            HaftKhabisCard(HaftKhabisSuit.HEARTS, HaftKhabisRank.FOUR),
        )

        // 1) Endgame Wild Jack lock: holding [4♣, J♦] with takKartArmed=true on 3♣ -> MUST play 4♣ and save J♦ as unblockable winning last card!
        val jackLockState = HaftKhabisMatchState(
            sessionId = "hk_jack_lock",
            mode = HaftKhabisPlayMode.PASS_AND_PLAY,
            rules = HaftKhabisRules(playerCount = 3),
            players = listOf(
                HaftKhabisPlayer(0, "p0", "HardBot", isBot = true, difficulty = HaftKhabisDifficulty.HARD, hand = listOf(c4, dJack), takKartArmed = true),
                HaftKhabisPlayer(1, "p1", "P1", hand = filler),
                HaftKhabisPlayer(2, "p2", "P2", hand = filler),
            ),
            currentSeat = 0,
            discardPile = listOf(HaftKhabisCard(HaftKhabisSuit.CLUBS, HaftKhabisRank.THREE)),
            activeSuit = HaftKhabisSuit.CLUBS,
            drawStock = listOf(s6),
        )
        assertEquals(
            "Hard bot must play 4♣ and keep Wild Jack as an unblockable final winning card!",
            HaftKhabisAction.PlayCard(0, c4.id),
            HaftKhabisBotEngine.chooseAction(jackLockState, 0, HaftKhabisDifficulty.HARD, Random(1)),
        )

        // 2) Same-turn 8-chain win: holding [8♣, 4♣] with takKartArmed=true on 3♣ -> MUST lead 8♣ to chain 8♣ -> 4♣ and win immediately!
        val chainWinState = jackLockState.copy(
            players = jackLockState.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hand = listOf(c8, c4), takKartArmed = true) else p
            },
        )
        assertEquals(
            "Hard bot must start with 8♣ to chain 8♣ -> 4♣ for an instant same-turn victory!",
            HaftKhabisAction.PlayCard(0, c8.id),
            HaftKhabisBotEngine.chooseAction(chainWinState, 0, HaftKhabisDifficulty.HARD, Random(2)),
        )

        // 3) Direction & Skip danger avoidance in 3P: Seat 1 (next) has 5 cards, Seat 2 (prev & skipTarget!) has ONLY 1 card!
        //    Bot holds [10♣, A♣, 9♣, 5♥] -> MUST play 9♣, NOT 10♣ (Reverse into 1-card Seat 2) and NOT A♣ (Skip into 1-card Seat 2)!
        val dangerDirectionState = jackLockState.copy(
            players = listOf(
                HaftKhabisPlayer(0, "p0", "HardBot", isBot = true, difficulty = HaftKhabisDifficulty.HARD, hand = listOf(c10, cAce, c9, h5)),
                HaftKhabisPlayer(1, "p1", "SafeNext", hand = filler),
                HaftKhabisPlayer(2, "p2", "OneCardThreat", hand = listOf(s6), takKartDeclared = true),
            ),
        )
        assertEquals(
            "Hard bot must play 9♣ instead of reversing/skipping directly into a 1-card rival!",
            HaftKhabisAction.PlayCard(0, c9.id),
            HaftKhabisBotEngine.chooseAction(dangerDirectionState, 0, HaftKhabisDifficulty.HARD, Random(3)),
        )
    }
}

