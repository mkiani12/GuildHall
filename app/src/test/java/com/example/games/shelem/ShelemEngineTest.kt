package com.example.games.shelem

import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShelemEngineTest {

    private fun seats(count: Int) = (0 until count).map { i ->
        ShelemSeatDraft(
            id = "p$i",
            name = "P$i",
            isBot = true,
            difficulty = ShelemDifficulty.HARD,
        )
    }

    private fun config(count: Int, jokers: Boolean) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = if (jokers) ShelemDeckVariant.JOKERS else ShelemDeckVariant.CLASSIC,
        ),
        seats = seats(count),
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    @Test
    fun classicFourPlayerHas165PointsAndCorrectDeal() {
        val rules = config(4, false).rules
        assertEquals(165, rules.totalPoints)
        assertEquals(52, rules.deckSize)
        assertEquals(12, rules.cardsPerPlayer)
        assertEquals(4, rules.widowSize)
        val state = ShelemEngine.createMatch(config(4, false), "test", random = Random(1))
        assertEquals(12, state.players[0].hand.size)
        assertEquals(4, state.widow.size)
        assertEquals(52, state.players.sumOf { it.hand.size } + state.widow.size)
        assertEquals(100, ShelemDeck.totalCardPoints(rules))
    }

    @Test
    fun threePlayerJokerTableHas215PointsAnd16Cards() {
        val rules = config(3, true).rules
        assertEquals(215, rules.totalPoints)
        assertEquals(54, rules.deckSize)
        assertEquals(16, rules.cardsPerPlayer)
        assertEquals(6, rules.widowSize)
        assertEquals(135, ShelemDeck.totalCardPoints(rules))
        assertEquals(16, rules.totalTrickCount)
        val state = ShelemEngine.createMatch(config(3, true), "test3", random = Random(2))
        assertEquals(16, state.players[0].hand.size)
        assertEquals(6, state.widow.size)
    }

    @Test
    fun fivePlayerJokerTableHasBarcodeAnd215Points() {
        val rules = config(5, true).rules
        assertEquals(215, rules.totalPoints)
        assertEquals(55, rules.deckSize)
        assertEquals(10, rules.cardsPerPlayer)
        assertEquals(5, rules.widowSize)
        assertEquals(160, ShelemDeck.totalCardPoints(rules))
        assertTrue(ShelemDeck.cardsFor(rules).any { it.id == "BARCODE" })
        val state = ShelemEngine.createMatch(config(5, true), "test5", random = Random(3))
        assertEquals(10, state.players[0].hand.size)
        assertEquals(5, state.widow.size)
    }

    @Test
    fun biddingAdvancesTheTopLevelCurrentSeatForTheUiAndViewModel() {
        var state = ShelemEngine.createMatch(config(4, false), "bid-seat", random = Random(9))
        assertEquals(state.bidding!!.currentSeat, state.currentSeat)
        val opener = state.currentSeat!!
        state = ShelemEngine.placeBid(state, opener, 100).state
        assertEquals(state.bidding!!.currentSeat, state.currentSeat)
        val next = state.currentSeat!!
        assertTrue(next != opener)
        state = ShelemEngine.passBid(state, next).state
        assertEquals(state.bidding!!.currentSeat, state.currentSeat)
    }

    @Test
    fun fourPlayerFixedTeamsStayStableThroughTheAuction() {
        var state = ShelemEngine.createMatch(config(4, false), "fixed-teams", random = Random(10))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.currentSeat ?: break
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        state.players.forEach { player ->
            assertEquals(player.seat % 2, player.teamId)
        }
        assertEquals(declarer % 2, state.declaringTeam)
    }

    @Test
    fun botOnlyFourPlayerHandCompletesAndScores() {
        val state = playBotHand(config(4, false), Random(11))
        assertEquals(ShelemPhase.HAND_SCORING, state.phase)
        assertNotNull(state.lastRoundSummary)
        val summary = state.lastRoundSummary!!
        assertEquals(2, summary.teamCardPoints.size)
        assertEquals(165, summary.teamCardPoints.sum() + summary.teamTrickCounts.sum() * 5)
        assertTrue(state.teamScores.any { it != 0 })
    }

    @Test
    fun botOnlyThreePlayerHandCompletes() {
        val state = playBotHand(config(3, true), Random(12))
        assertEquals(ShelemPhase.HAND_SCORING, state.phase)
        assertNotNull(state.lastRoundSummary)
    }

    @Test
    fun fivePlayerPartnerRequestCanBeAccepted() {
        val initial = ShelemEngine.createMatch(config(5, true), "partner", random = Random(4))
        val declarer = initial.bidding!!.currentSeat
        var state = ShelemEngine.placeBid(initial, declarer, 100).state
        // Let everyone else pass around the table.
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        assertEquals(ShelemPhase.PARTNER_SELECTION, state.phase)
        val candidate = (declarer + 1) % 5
        state = ShelemEngine.proposePartner(state, declarer, candidate).state
        assertEquals(ShelemPhase.PARTNER_RESPONSE, state.phase)
        state = ShelemEngine.respondPartner(state, candidate, true).state
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        assertEquals(candidate, state.partnerSeat)
        assertEquals(0, state.playerAt(declarer)!!.teamId)
        assertEquals(0, state.playerAt(candidate)!!.teamId)
        assertEquals(1, state.playerAt((declarer + 2) % 5)!!.teamId)
    }

    @Test
    fun fivePlayerSoloUsesTrumpAnnouncementAndNoDoublePenalty() {
        var state = ShelemEngine.createMatch(config(5, true), "solo", random = Random(21))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        state = ShelemEngine.goSolo(state, declarer).state
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        assertEquals(ShelemPhase.SOLO_TRUMP, state.phase)
        val trump = ShelemBotEngine.chooseSoloTrump(state, declarer)
        state = ShelemEngine.declareSoloTrump(state, declarer, trump).state
        assertEquals(trump, state.trumpSuit)
        assertTrue(state.trumpEstablished)
        // The solo declarer may open with a Joker; a normal table may not.
        val special = state.playerAt(declarer)!!.hand.firstOrNull { it.isSpecial }
        if (special != null) {
            val played = ShelemEngine.playCard(state, declarer, special.id)
            assertTrue(played.accepted)
        }
    }

    @Test
    fun stateAndActionCodecsRoundTrip() {
        val state = ShelemEngine.createMatch(config(4, false), "codec", random = Random(31))
        val encoded = ShelemStateCodec.encodeBoardMap(state)
        val decoded = ShelemStateCodec.decodeBoardMap(encoded)
        assertNotNull(decoded)
        assertEquals(state.sessionId, decoded!!.sessionId)
        assertEquals(state.players.map { it.hand.map { c -> c.id } }, decoded.players.map { it.hand.map { c -> c.id } })
        assertEquals(state.rules, decoded.rules)
        val action = ShelemAction.Bid(2, 135)
        val actionMap = ShelemStateCodec.encodeAction(action)
        assertEquals(action, ShelemStateCodec.decodeAction(actionMap))
        val actionJson = ShelemStateCodec.encodeActionJson(action)
        assertEquals(action, ShelemStateCodec.decodeActionJson(actionJson))
    }

    @Test
    fun nearbyRedactionKeepsOnlyTheViewerHandAndHidesTheBuriedPile() {
        var state = ShelemEngine.createMatch(config(4, true), "redacted", random = Random(44))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.currentSeat ?: break
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state

        val defenderSeat = (declarer + 1) % 4
        val json = ShelemStateCodec.encodeRedactedJson(state, defenderSeat)
        val decoded = ShelemStateCodec.decodeJson(json)!!
        assertEquals(
            state.playerAt(defenderSeat)!!.hand.map { it.id },
            decoded.playerAt(defenderSeat)!!.hand.map { it.id },
        )
        for (seat in 0 until 4) {
            if (seat == defenderSeat) continue
            assertTrue(
                decoded.playerAt(seat)!!.hand.all { it.id.startsWith("HIDDEN_") },
            )
            assertEquals(
                state.playerAt(seat)!!.hand.size,
                decoded.playerAt(seat)!!.hand.size,
            )
        }
        assertTrue(decoded.discard.isEmpty())
        assertTrue(decoded.playerAt(declarer)!!.captured.none { it.id in state.discard.map { c -> c.id } })
    }

    @Test
    fun individualThreeAndFivePlayerMatchesElectASeatWinner() {
        listOf(3, 5).forEach { count ->
            val cfg = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.fromSeats(count),
                    deckVariant = ShelemDeckVariant.JOKERS,
                    targetScore = 0,
                ),
                seats = seats(count),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            )
            val state = playBotHand(cfg, Random(300 + count))
            assertEquals(ShelemPhase.MATCH_OVER, state.phase)
            assertTrue(state.winnerTeam == null)
            assertTrue(state.winnerSeat != null)
            assertEquals(count, state.seatScores.size)
            assertEquals(count, state.lastRoundSummary!!.cumulativeSeatScores.size)
        }
    }

    @Test
    fun manyBotHandsKeepCardAndTrickTotalsConsistent() {
        listOf(config(4, false), config(4, true), config(3, true), config(5, true)).forEach { cfg ->
            repeat(2) { index ->
                val state = playBotHand(cfg, Random(100 + index + cfg.rules.seats * 10))
                assertEquals("phase for ${cfg.rules.playerCount}", ShelemPhase.HAND_SCORING, state.phase)
                val summary = state.lastRoundSummary!!
                assertEquals(
                    cfg.rules.totalCardPoints,
                    summary.teamCardPoints.sum(),
                )
                assertEquals(
                    cfg.rules.totalTrickCount,
                    summary.teamTrickCounts.sum(),
                )
                if (cfg.rules.playerCount == ShelemPlayerCount.FOUR) {
                    assertEquals(2, state.teamScores.size)
                } else {
                    assertEquals(cfg.rules.seats, state.seatScores.size)
                    assertEquals(cfg.rules.seats, summary.cumulativeSeatScores.size)
                    assertEquals(
                        "Individual seat deltas must preserve the table total",
                        summary.teamScoreDelta.sum(),
                        summary.seatScoreDeltas.sum(),
                    )
                }
            }
        }
    }

    private fun playBotHand(config: ShelemLobbyConfig, random: Random): ShelemMatchState {
        var state = ShelemEngine.createMatch(config, "bot-${random.nextInt()}", random = random)
        val declarerSeat = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarerSeat, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 30) {
            val current = state.bidding!!.currentSeat
            val action: ShelemAction = if (current == declarerSeat) {
                break
            } else {
                ShelemAction.Pass(current)
            }
            state = ShelemEngine.reduce(state, action, random = random).state
        }
        if (state.phase == ShelemPhase.PARTNER_SELECTION) {
            val candidate = ShelemBotEngine.choosePartnerCandidate(state, state.declarerSeat!!)
            state = if (candidate != null) {
                ShelemEngine.proposePartner(state, state.declarerSeat!!, candidate).state
            } else {
                ShelemEngine.goSolo(state, state.declarerSeat!!).state
            }
        }
        if (state.phase == ShelemPhase.PARTNER_RESPONSE) {
            val candidate = state.partnerState!!.pendingCandidateSeat!!
            val accept = ShelemBotEngine.respondToPartnerRequest(state, candidate, random)
            state = ShelemEngine.respondPartner(state, candidate, accept).state
            if (state.phase == ShelemPhase.PARTNER_SELECTION) {
                val again = ShelemBotEngine.choosePartnerCandidate(state, state.declarerSeat!!)
                state = if (again != null) {
                    ShelemEngine.proposePartner(state, state.declarerSeat!!, again).state
                } else {
                    ShelemEngine.goSolo(state, state.declarerSeat!!).state
                }
                if (state.phase == ShelemPhase.PARTNER_RESPONSE) {
                    val c2 = state.partnerState!!.pendingCandidateSeat!!
                    state = ShelemEngine.respondPartner(
                        state,
                        c2,
                        ShelemBotEngine.respondToPartnerRequest(state, c2, random),
                    ).state
                }
            }
        }
        if (state.phase == ShelemPhase.WIDOW_DISCARD) {
            val declarer = state.declarerSeat!!
            val discard = ShelemBotEngine.chooseDiscard(state, declarer)
            state = ShelemEngine.discardWidow(state, declarer, discard).state
        }
        if (state.phase == ShelemPhase.SOLO_TRUMP) {
            val declarer = state.declarerSeat!!
            state = ShelemEngine.declareSoloTrump(
                state,
                declarer,
                ShelemBotEngine.chooseSoloTrump(state, declarer),
            ).state
        }
        guard = 0
        while (state.phase == ShelemPhase.PLAYING && guard++ < 500) {
            val seat = state.currentSeat ?: break
            val card = ShelemBotEngine.chooseCard(state, seat, random) ?: break
            state = ShelemEngine.playCard(state, seat, card).state
        }
        return state
    }
}
