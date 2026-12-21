package com.example.games.hokm

import com.example.games.hokm.engine.HokmAction
import com.example.games.hokm.engine.HokmBotEngine
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.engine.HokmStateCodec
import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmPlayer
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HokmEngineTest {

    private fun fourSeats(names: List<String> = listOf("Kiana", "Arash", "Neda", "Sina")): List<HokmSeatDraft> =
        names.mapIndexed { idx, name ->
            HokmSeatDraft(
                id = "p$idx",
                name = name,
                avatarId = idx,
                isBot = idx > 0,
                difficulty = HokmDifficulty.MEDIUM,
            )
        }

    @Test
    fun aceDrawSelectsHakemAndFivePlusEightDealCompletesTo13Cards() {
        val state = HokmEngine.createMatch(
            config = HokmLobbyConfig(rules = HokmRules.DEFAULT, seats = fourSeats()),
            sessionId = "hokm_test_1",
            random = Random(42),
        )
        assertEquals(HokmPhase.HAKEM_SELECTION, state.phase)
        assertTrue(state.hakemDrawCards.isNotEmpty())
        assertEquals(HokmRank.ACE, state.hakemDrawCards.last().card.rank)
        assertEquals(state.hakemDrawCards.last().seat, state.hakemSeat)

        // Confirm Hakem draw -> 5 cards dealt to every seat, 8 cards pending
        val afterDraw = HokmEngine.reduce(state, HokmAction.ConfirmHakemDraw, Random(42))
        assertTrue(afterDraw.accepted)
        val trumpState = afterDraw.state
        assertEquals(HokmPhase.TRUMP_SELECTION, trumpState.phase)
        assertEquals(trumpState.hakemSeat, trumpState.currentSeat)
        trumpState.players.forEach { p -> assertEquals(5, p.hand.size) }
        assertEquals(4, trumpState.pendingDealHands.size)
        trumpState.pendingDealHands.forEach { pending -> assertEquals(8, pending.size) }

        // Declare Trump -> 13 unique cards per player (52 total), Hakem leads trick 1
        val afterTrump = HokmEngine.reduce(
            trumpState,
            HokmAction.DeclareTrump(trumpState.hakemSeat, HokmTrumpMode.SPADES),
            Random(42),
        )
        assertTrue(afterTrump.accepted)
        val playState = afterTrump.state
        assertEquals(HokmPhase.PLAYING, playState.phase)
        assertEquals(HokmTrumpMode.SPADES, playState.trumpMode)
        assertEquals(playState.hakemSeat, playState.currentSeat)
        playState.players.forEach { p -> assertEquals(13, p.hand.size) }
        val allCardIds = playState.players.flatMap { it.hand.map { c -> c.id } }.toSet()
        assertEquals(52, allCardIds.size)
    }

    @Test
    fun followSuitRuleIsStrictlyEnforcedAndTrumpCutsWin() {
        val players = listOf(
            HokmPlayer(0, "p0", "P0", teamId = 0, hand = listOf(HokmCard.of(HokmSuit.HEARTS, HokmRank.ACE), HokmCard.of(HokmSuit.CLUBS, HokmRank.TWO))),
            HokmPlayer(1, "p1", "P1", teamId = 1, hand = listOf(HokmCard.of(HokmSuit.HEARTS, HokmRank.KING), HokmCard.of(HokmSuit.SPADES, HokmRank.TWO))),
            HokmPlayer(2, "p2", "P2", teamId = 0, hand = listOf(HokmCard.of(HokmSuit.CLUBS, HokmRank.QUEEN), HokmCard.of(HokmSuit.SPADES, HokmRank.FIVE))),
            HokmPlayer(3, "p3", "P3", teamId = 1, hand = listOf(HokmCard.of(HokmSuit.HEARTS, HokmRank.TEN), HokmCard.of(HokmSuit.DIAMONDS, HokmRank.NINE))),
        )
        var state = HokmMatchState(
            sessionId = "s_follow",
            mode = HokmPlayMode.PASS_AND_PLAY,
            rules = HokmRules.DEFAULT,
            phase = HokmPhase.PLAYING,
            players = players,
            hakemSeat = 0,
            currentSeat = 0,
            trumpMode = HokmTrumpMode.SPADES,
            currentTrick = HokmTrick(index = 0, leaderSeat = 0),
        )

        // Seat 0 leads Ace of Hearts
        state = HokmEngine.reduce(state, HokmAction.PlayCard(0, "H_A")).state

        // Seat 1 holds Heart K and Spade 2; playing Spade 2 MUST be rejected (must follow Hearts)
        val illegal = HokmEngine.reduce(state, HokmAction.PlayCard(1, "S_2"))
        assertFalse(illegal.accepted)

        // Seat 1 plays King of Hearts
        state = HokmEngine.reduce(state, HokmAction.PlayCard(1, "H_K")).state

        // Seat 2 is void in Hearts -> cuts with 5 of Spades (trump)
        state = HokmEngine.reduce(state, HokmAction.PlayCard(2, "S_5")).state

        // Seat 3 follows with 10 of Hearts
        state = HokmEngine.reduce(state, HokmAction.PlayCard(3, "H_10")).state

        // Seat 2's trump cut wins the trick for Team A (team 0)
        assertEquals(2, state.lastTrick?.winnerSeat)
        assertEquals(1, state.teamTrickCount(0))
        assertEquals(0, state.teamTrickCount(1))
        assertEquals(2, state.currentSeat)
    }

    @Test
    fun sarasAndNarasNoTrumpRankOrderingAndSortingWorkProperly() {
        val twoClubs = HokmCard.of(HokmSuit.CLUBS, HokmRank.TWO)
        val aceClubs = HokmCard.of(HokmSuit.CLUBS, HokmRank.ACE)
        val sevenSpades = HokmCard.of(HokmSuit.SPADES, HokmRank.SEVEN)

        val narasState = HokmMatchState(
            sessionId = "s_naras",
            mode = HokmPlayMode.PASS_AND_PLAY,
            rules = HokmRules(allowNoTrumpModes = true),
            phase = HokmPhase.PLAYING,
            players = listOf(
                HokmPlayer(0, "p0", "P0", teamId = 0, hand = listOf(aceClubs, twoClubs)),
                HokmPlayer(1, "p1", "P1", teamId = 1, hand = listOf(sevenSpades)),
                HokmPlayer(2, "p2", "P2", teamId = 0, hand = emptyList()),
                HokmPlayer(3, "p3", "P3", teamId = 1, hand = emptyList()),
            ),
            trumpMode = HokmTrumpMode.NARAS,
        )
        // In Naras, 2 beats Ace and Spades does NOT trump Clubs
        val plays = listOf(
            HokmPlay(0, aceClubs),
            HokmPlay(1, twoClubs),
            HokmPlay(2, sevenSpades),
        )
        assertEquals(1, narasState.trickWinner(plays)?.seat)
        // Sorted hand in Naras places 2 before Ace
        val sortedNaras = narasState.players[0].sortedHand(HokmTrumpMode.NARAS)
        assertEquals(HokmRank.TWO, sortedNaras.first().rank)

        // In Saras, Ace beats 2 and Spades does NOT trump Clubs
        val sarasState = narasState.copy(trumpMode = HokmTrumpMode.SARAS)
        assertEquals(0, sarasState.trickWinner(plays)?.seat)
        val sortedSaras = sarasState.players[0].sortedHand(HokmTrumpMode.SARAS)
        assertEquals(HokmRank.ACE, sortedSaras.first().rank)
    }

    @Test
    fun sevenZeroTriggersBaamDecisionAndTakeKotAwardsPlusTwoOrPlusThreeForHakemKoti() {
        // Case A: Hakem team (Team 0) hits 7-0 -> Take Kot => +2 points, Hakem stays on Seat 0
        val pre70Hakem = buildTrick60State(hakemSeat = 0, winningTeam = 0, allowBaamPush = true)
        val at70 = playOneWinningTrick(pre70Hakem, winnerTeam = 0)
        assertEquals(HokmPhase.BAAM_DECISION, at70.phase)
        assertEquals(7, at70.teamTrickCount(0))
        assertEquals(0, at70.teamTrickCount(1))

        val tookKot = HokmEngine.reduce(at70, HokmAction.DecideBaam(seat = at70.baamDecisionSeat!!, pushForBaam = false))
        assertTrue(tookKot.accepted)
        assertEquals(HokmPhase.HAND_SUMMARY, tookKot.state.phase)
        assertEquals(HokmHandOutcome.KOT, tookKot.state.lastRoundSummary?.outcome)
        assertEquals(2, tookKot.state.lastRoundSummary?.pointsAwarded)
        assertEquals(2, tookKot.state.teamScore(0))
        assertEquals(0, tookKot.state.lastRoundSummary?.nextHakemSeat)

        // Case B: Defenders (Team 1) shut out Hakem (Seat 0) 7-0 -> Take Kot => Hakem Koti (+3 points), Hakem rotates to Seat 1
        val pre70Def = buildTrick60State(hakemSeat = 0, winningTeam = 1, allowBaamPush = true)
        val at70Def = playOneWinningTrick(pre70Def, winnerTeam = 1)
        assertEquals(HokmPhase.BAAM_DECISION, at70Def.phase)
        val tookHakemKoti = HokmEngine.reduce(at70Def, HokmAction.DecideBaam(seat = at70Def.baamDecisionSeat!!, pushForBaam = false))
        assertTrue(tookHakemKoti.accepted)
        assertEquals(HokmHandOutcome.HAKEM_KOTI, tookHakemKoti.state.lastRoundSummary?.outcome)
        assertEquals(3, tookHakemKoti.state.lastRoundSummary?.pointsAwarded)
        assertEquals(3, tookHakemKoti.state.teamScore(1))
        assertEquals(1, tookHakemKoti.state.lastRoundSummary?.nextHakemSeat)
    }

    @Test
    fun pushForBaamThirteenZeroWinsEntireMatchInstantlyAndFailedBaamAwardsPlusOne() {
        // 1. Push for Baam and sweep remaining 6 tricks -> 13-0 BAAM instant match win!
        val at70 = playOneWinningTrick(
            buildTrick60State(hakemSeat = 0, winningTeam = 0, allowBaamPush = true, remainingTricksPerSeat = 7),
            winnerTeam = 0,
        )
        assertEquals(HokmPhase.BAAM_DECISION, at70.phase)
        var pushing = HokmEngine.reduce(at70, HokmAction.DecideBaam(at70.baamDecisionSeat!!, pushForBaam = true)).state
        assertEquals(HokmPhase.PLAYING, pushing.phase)
        assertTrue(pushing.baamPursuitActive)

        repeat(6) {
            pushing = playOneWinningTrick(pushing, winnerTeam = 0)
        }
        assertEquals(HokmPhase.MATCH_OVER, pushing.phase)
        assertEquals(0, pushing.winnerTeam)
        assertEquals(HokmHandOutcome.BAAM, pushing.lastRoundSummary?.outcome)
        assertEquals(13, pushing.lastRoundSummary?.teamATricks)
        assertEquals(0, pushing.lastRoundSummary?.teamBTricks)

        // 2. Failed Baam: opponents steal trick 8 -> forfeits Kot, awards +1 normal point
        val at70Fail = playOneWinningTrick(
            buildTrick60State(hakemSeat = 0, winningTeam = 0, allowBaamPush = true, remainingTricksPerSeat = 7),
            winnerTeam = 0,
        )
        var pushingFail = HokmEngine.reduce(at70Fail, HokmAction.DecideBaam(at70Fail.baamDecisionSeat!!, pushForBaam = true)).state
        pushingFail = playOneWinningTrick(pushingFail, winnerTeam = 1)
        assertEquals(HokmPhase.HAND_SUMMARY, pushingFail.phase)
        assertEquals(HokmHandOutcome.FAILED_BAAM, pushingFail.lastRoundSummary?.outcome)
        assertEquals(1, pushingFail.lastRoundSummary?.pointsAwarded)
        assertEquals(1, pushingFail.teamScore(0))
    }

    @Test
    fun smartBotsCompleteFullHandAndCodecRoundTripsWithRedaction() {
        val initial = HokmEngine.createMatch(
            config = HokmLobbyConfig(
                rules = HokmRules(targetScore = 3, allowNoTrumpModes = true, allowBaamPush = true),
                seats = fourSeats(listOf("Kiana", "Kiana", "Arash", "Arash")),
            ),
            sessionId = "hokm_bots",
            random = Random(99),
        )
        // Duplicate names must be automatically deduplicated
        assertEquals(4, initial.players.map { it.name }.toSet().size)

        var state = HokmEngine.reduce(initial, HokmAction.ConfirmHakemDraw, Random(99)).state
        val chosenTrump = HokmBotEngine.chooseTrump(state, state.hakemSeat, Random(99))
        state = HokmEngine.reduce(state, HokmAction.DeclareTrump(state.hakemSeat, chosenTrump), Random(99)).state

        // Codec full & redacted round-trip
        val encodedJson = HokmStateCodec.encodeState(state)
        val decoded = HokmStateCodec.decodeState(encodedJson)
        assertNotNull(decoded)
        assertEquals(state.sessionId, decoded?.sessionId)
        assertEquals(state.trumpMode, decoded?.trumpMode)

        val redactedJson = HokmStateCodec.encodeRedactedState(state, recipientSeat = 0)
        val redacted = HokmStateCodec.decodeState(redactedJson)!!
        assertEquals(13, redacted.playerAt(0)?.hand?.size)
        assertEquals(13, redacted.playerAt(1)?.hand?.size)
        assertTrue(redacted.playerAt(1)?.hand?.all { it.id.startsWith("HIDDEN_") } == true)

        // Drive bots through an entire hand
        var safety = 0
        while (state.phase == HokmPhase.PLAYING || state.phase == HokmPhase.BAAM_DECISION) {
            assertTrue("Infinite loop guard", safety++ < 60)
            state = when (state.phase) {
                HokmPhase.BAAM_DECISION -> {
                    val s = state.baamDecisionSeat!!
                    HokmEngine.reduce(state, HokmAction.DecideBaam(s, HokmBotEngine.decideBaam(state, s, Random(safety)))).state
                }
                else -> {
                    val card = HokmBotEngine.chooseCard(state, state.currentSeat, Random(safety))!!
                    HokmEngine.reduce(state, HokmAction.PlayCard(state.currentSeat, card.id)).state
                }
            }
        }
        assertTrue(state.phase == HokmPhase.HAND_SUMMARY || state.phase == HokmPhase.MATCH_OVER)
        assertEquals(1, state.roundHistory.size)

        // Disconnect takeover & reclaim
        val disc = HokmEngine.reduce(state, HokmAction.SetSeatDisconnected("p0", true)).state
        assertTrue(disc.playerAt(0)?.disconnectedBotTakeover == true)
        val reclaimed = HokmEngine.reduce(disc, HokmAction.ReclaimSeat("p0")).state
        assertFalse(reclaimed.playerAt(0)?.disconnectedBotTakeover == true)
    }

    private fun buildTrick60State(
        hakemSeat: Int,
        winningTeam: Int,
        allowBaamPush: Boolean,
        remainingTricksPerSeat: Int = 7,
    ): HokmMatchState {
        // Assign clean non-overlapping cards where spades (trump) or high hearts allow controlled trick outcomes
        val spades = HokmRank.entries.reversed().map { HokmCard.of(HokmSuit.SPADES, it) }
        val hearts = HokmRank.entries.reversed().map { HokmCard.of(HokmSuit.HEARTS, it) }
        val clubs = HokmRank.entries.reversed().map { HokmCard.of(HokmSuit.CLUBS, it) }
        val diamonds = HokmRank.entries.reversed().map { HokmCard.of(HokmSuit.DIAMONDS, it) }

        val leaderSeat = if (winningTeam == 0) 0 else 1
        val players = listOf(
            HokmPlayer(0, "p0", "P0", teamId = 0, hand = spades.take(remainingTricksPerSeat)),
            HokmPlayer(1, "p1", "P1", teamId = 1, hand = hearts.take(remainingTricksPerSeat)),
            HokmPlayer(2, "p2", "P2", teamId = 0, hand = clubs.take(remainingTricksPerSeat)),
            HokmPlayer(3, "p3", "P3", teamId = 1, hand = diamonds.take(remainingTricksPerSeat)),
        )
        return HokmMatchState(
            sessionId = "s_baam",
            mode = HokmPlayMode.PASS_AND_PLAY,
            rules = HokmRules(targetScore = 7, allowBaamPush = allowBaamPush),
            roundNumber = 1,
            phase = HokmPhase.PLAYING,
            players = players,
            hakemSeat = hakemSeat,
            currentSeat = leaderSeat,
            trumpMode = if (winningTeam == 0) HokmTrumpMode.SPADES else HokmTrumpMode.HEARTS,
            currentTrick = HokmTrick(index = 6, leaderSeat = leaderSeat),
            teamTricks = if (winningTeam == 0) listOf(6, 0) else listOf(0, 6),
        )
    }

    private fun playOneWinningTrick(state: HokmMatchState, winnerTeam: Int): HokmMatchState {
        var s = state
        // Force deterministic winning trick: if winnerTeam == 1 while trump is SPADES, adjust card choice
        // Note: in our helper, seat 0 has SPADES (trump for team 0), seat 1 has HEARTS (trump for team 1).
        // If we want winnerTeam == 1 while trump is SPADES (failed Baam test), give seat 1 a high Spade and seat 0 a low Spade.
        if (winnerTeam == 1 && s.trumpMode == HokmTrumpMode.SPADES) {
            val trickCards = listOf(
                HokmCard.of(HokmSuit.CLUBS, HokmRank.TWO),
                HokmCard.of(HokmSuit.CLUBS, HokmRank.ACE),
                HokmCard.of(HokmSuit.CLUBS, HokmRank.THREE),
                HokmCard.of(HokmSuit.CLUBS, HokmRank.FOUR),
            )
            s = s.copy(
                players = s.players.mapIndexed { idx, p ->
                    p.copy(hand = listOf(trickCards[idx]) + p.hand.drop(1))
                },
            )
            repeat(4) {
                val seat = s.currentSeat
                s = HokmEngine.reduce(s, HokmAction.PlayCard(seat, trickCards[seat].id)).state
            }
            return s
        }
        repeat(4) {
            val seat = s.currentSeat
            val legal = HokmEngine.legalCards(s, seat)
            s = HokmEngine.reduce(s, HokmAction.PlayCard(seat, legal.first().id)).state
        }
        return s
    }

    @Test
    fun smartHokmBotsTrackPartnerVoidsPlaySecondHandLowAndNeverCheat() {
        // 1) Partner-void ruff feeding: Seat 2 showed out on Hearts earlier; Seat 0 leads low Heart for partner to ruff!
        val prevTrick = HokmTrick(
            index = 0,
            leaderSeat = 0,
            plays = listOf(
                HokmPlay(0, HokmCard.of(HokmSuit.HEARTS, HokmRank.ACE)),
                HokmPlay(1, HokmCard.of(HokmSuit.HEARTS, HokmRank.THREE)),
                HokmPlay(2, HokmCard.of(HokmSuit.CLUBS, HokmRank.TWO)), // Seat 2 proven VOID in Hearts!
                HokmPlay(3, HokmCard.of(HokmSuit.HEARTS, HokmRank.FIVE)),
            ),
            winnerSeat = 0,
        )
        val leadState = HokmMatchState(
            sessionId = "hokm_partner_void",
            mode = HokmPlayMode.PASS_AND_PLAY,
            rules = HokmRules.DEFAULT,
            phase = HokmPhase.PLAYING,
            players = listOf(
                HokmPlayer(
                    0, "p0", "P0", teamId = 0, isBot = true, difficulty = HokmDifficulty.MEDIUM,
                    hand = listOf(
                        HokmCard.of(HokmSuit.HEARTS, HokmRank.FOUR),
                        HokmCard.of(HokmSuit.DIAMONDS, HokmRank.KING),
                        HokmCard.of(HokmSuit.DIAMONDS, HokmRank.SEVEN),
                        HokmCard.of(HokmSuit.SPADES, HokmRank.SIX),
                    ),
                ),
                HokmPlayer(1, "p1", "P1", teamId = 1, isBot = true, hand = listOf(HokmCard.of(HokmSuit.HEARTS, HokmRank.KING), HokmCard.of(HokmSuit.CLUBS, HokmRank.FIVE), HokmCard.of(HokmSuit.DIAMONDS, HokmRank.ACE), HokmCard.of(HokmSuit.SPADES, HokmRank.TEN))),
                HokmPlayer(2, "p2", "P2", teamId = 0, isBot = true, hand = listOf(HokmCard.of(HokmSuit.SPADES, HokmRank.SEVEN), HokmCard.of(HokmSuit.CLUBS, HokmRank.SIX), HokmCard.of(HokmSuit.DIAMONDS, HokmRank.THREE), HokmCard.of(HokmSuit.CLUBS, HokmRank.SEVEN))),
                HokmPlayer(3, "p3", "P3", teamId = 1, isBot = true, hand = listOf(HokmCard.of(HokmSuit.HEARTS, HokmRank.TEN), HokmCard.of(HokmSuit.CLUBS, HokmRank.EIGHT), HokmCard.of(HokmSuit.DIAMONDS, HokmRank.FOUR), HokmCard.of(HokmSuit.SPADES, HokmRank.EIGHT))),
            ),
            hakemSeat = 1,
            currentSeat = 0,
            trumpMode = HokmTrumpMode.SPADES,
            completedTricks = listOf(prevTrick),
            currentTrick = HokmTrick(index = 1, leaderSeat = 0),
        )
        assertEquals(
            "Medium Hokm bot should feed partner's proven void suit (Hearts) for a ruff!",
            HokmCard.of(HokmSuit.HEARTS, HokmRank.FOUR),
            HokmBotEngine.chooseCard(leadState, 0, Random(1)),
        )

        // 2) Second-hand-low: Seat 1 led 6♣, Seat 2 holds K♣ and 4♣ (A♣ unseen) -> must play 4♣, NOT waste K♣!
        val secondHandState = leadState.copy(
            players = leadState.players.mapIndexed { idx, p ->
                if (idx == 2) p.copy(
                    difficulty = HokmDifficulty.MEDIUM,
                    hand = listOf(HokmCard.of(HokmSuit.CLUBS, HokmRank.KING), HokmCard.of(HokmSuit.CLUBS, HokmRank.FOUR)),
                ) else p
            },
            currentSeat = 2,
            currentTrick = HokmTrick(
                index = 2,
                leaderSeat = 1,
                plays = listOf(HokmPlay(1, HokmCard.of(HokmSuit.CLUBS, HokmRank.SIX))),
            ),
        )
        assertEquals(
            "Second seat should play low (4♣) instead of wasting K♣ into unseen A♣!",
            HokmCard.of(HokmSuit.CLUBS, HokmRank.FOUR),
            HokmBotEngine.chooseCard(secondHandState, 2, Random(2)),
        )

        // 3) Hard Hokm bot NEVER peeks at hidden hands (swapping hidden cards between rivals changes nothing!)
        val hardState = leadState.copy(
            players = leadState.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(difficulty = HokmDifficulty.HARD) else p
            },
        )
        val p1 = hardState.players[1]
        val p3 = hardState.players[3]
        val swapped = hardState.copy(
            players = hardState.players.map { p ->
                when (p.seat) {
                    1 -> p.copy(hand = p1.hand.drop(1) + p3.hand.first())
                    3 -> p.copy(hand = p3.hand.drop(1) + p1.hand.first())
                    else -> p
                }
            },
        )
        assertEquals(
            "Hard Hokm bot must never read hidden opponent hands",
            HokmBotEngine.chooseCard(hardState, 0, Random(77)),
            HokmBotEngine.chooseCard(swapped, 0, Random(77)),
        )

        // 4) Hard Hokm bot NEVER risks Baam when taking Kot (+2) already wins the match!
        val kotWinsMatchState = hardState.copy(
            rules = HokmRules(targetScore = 7, allowBaamPush = true),
            hakemSeat = 0,
            teamScores = listOf(5, 0),
            teamTricks = listOf(7, 0),
            phase = HokmPhase.BAAM_DECISION,
            baamDecisionSeat = 0,
            players = hardState.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(
                    difficulty = HokmDifficulty.HARD,
                    hand = listOf(
                        HokmCard.of(HokmSuit.SPADES, HokmRank.ACE),
                        HokmCard.of(HokmSuit.SPADES, HokmRank.KING),
                        HokmCard.of(HokmSuit.SPADES, HokmRank.QUEEN),
                        HokmCard.of(HokmSuit.DIAMONDS, HokmRank.ACE),
                        HokmCard.of(HokmSuit.CLUBS, HokmRank.ACE),
                        HokmCard.of(HokmSuit.HEARTS, HokmRank.ACE),
                    ),
                ) else p
            },
        )
        assertFalse(
            "Hard bot must lock in Kot (+2) to win the match at 5/7 instead of risking Baam!",
            HokmBotEngine.decideBaam(kotWinsMatchState, 0, Random(1)),
        )
    }
}

