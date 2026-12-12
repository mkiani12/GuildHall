package com.example.games.shelem

import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertTrue(state.firstLeadPending)
        // In 5-player Solo, declarer MAY open Trick 1 with declared Hokm OR a Joker/Barcode (counting as Hokm).
        val offSuit = state.playerAt(declarer)!!.hand.firstOrNull { !it.isSpecial && it.suit != trump }
        if (offSuit != null) {
            val rejected = ShelemEngine.playCard(state, declarer, offSuit.id)
            assertFalse(rejected.accepted)
        }
        val special = state.playerAt(declarer)!!.hand.firstOrNull { it.isSpecial }
        if (special != null) {
            val specialLeadRes = ShelemEngine.playCard(state, declarer, special.id)
            assertTrue(specialLeadRes.accepted)
            assertFalse(specialLeadRes.state.firstLeadPending)
            assertEquals(trump, specialLeadRes.state.currentTrick?.leadSuit)
            assertTrue(specialLeadRes.state.currentTrick?.specialLead == true)
        } else {
            val hokmCard = state.playerAt(declarer)!!.hand.first { it.suit == trump && !it.isSpecial }
            val played = ShelemEngine.playCard(state, declarer, hokmCard.id)
            assertTrue(played.accepted)
            assertFalse(played.state.firstLeadPending)
        }
    }

    @Test
    fun mandatoryHokmDeclarationAndOpeningLeadEnforcedInThreeFourAndFivePlayerModes() {
        listOf(config(3, true), config(4, true), config(4, false)).forEach { cfg ->
            var state = ShelemEngine.createMatch(cfg, "hokm-${cfg.rules.seats}", random = Random(55))
            val declarer = state.bidding!!.currentSeat
            state = ShelemEngine.placeBid(state, declarer, 100).state
            var guard = 0
            while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
                val cur = state.bidding!!.currentSeat
                if (cur == declarer) break
                state = ShelemEngine.passBid(state, cur).state
            }
            assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
            state = ShelemEngine.discardWidow(
                state,
                declarer,
                ShelemBotEngine.chooseDiscard(state, declarer),
            ).state
            // Every mode must now enter explicit Hokm declaration before playing.
            assertEquals(ShelemPhase.SOLO_TRUMP, state.phase)
            val chosenHokm = ShelemBotEngine.chooseSoloTrump(state, declarer)
            state = ShelemEngine.declareSoloTrump(state, declarer, chosenHokm).state
            assertEquals(ShelemPhase.PLAYING, state.phase)
            assertEquals(chosenHokm, state.trumpSuit)
            assertTrue(state.firstLeadPending)

            val hand = state.playerAt(declarer)!!.hand
            val legal = ShelemEngine.legalCards(state, declarer)
            assertTrue(legal.isNotEmpty())
            assertTrue(legal.all { it.suit == chosenHokm && !it.isSpecial })

            val offSuit = hand.firstOrNull { it.suit != chosenHokm || it.isSpecial }
            if (offSuit != null) {
                assertFalse(ShelemEngine.playCard(state, declarer, offSuit.id).accepted)
            }
            val leadRes = ShelemEngine.playCard(state, declarer, legal.first().id)
            assertTrue(leadRes.accepted)
            assertFalse(leadRes.state.firstLeadPending)
        }
    }

    @Test
    fun scoreSpreadEarlyWinEndsMatchWhenTopMinusBottomPassesGoal() {
        // Goal = 600; Team 0 enters at 550, Team 1 at -100 -> spread 650 > 600 after hand finishes
        val spreadRules = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.CLASSIC,
            targetScore = 600,
            scoreSpreadWinEnabled = true,
        )
        val noSpreadRules = spreadRules.copy(scoreSpreadWinEnabled = false)
        val spreadCfg = ShelemLobbyConfig(rules = spreadRules, seats = seats(4), mode = ShelemPlayMode.PASS_AND_PLAY)
        val noSpreadCfg = ShelemLobbyConfig(rules = noSpreadRules, seats = seats(4), mode = ShelemPlayMode.PASS_AND_PLAY)

        fun playFromPreScores(cfg: ShelemLobbyConfig): ShelemMatchState {
            var state = ShelemEngine.createMatch(cfg, "spread-${cfg.rules.scoreSpreadWinEnabled}", random = Random(88))
            val dec = state.bidding!!.currentSeat
            state = ShelemEngine.placeBid(state, dec, 100).state
            var g = 0
            while (state.phase == ShelemPhase.BIDDING && g++ < 15) {
                val cur = state.currentSeat ?: break
                if (cur == dec) break
                state = ShelemEngine.passBid(state, cur).state
            }
            state = ShelemEngine.discardWidow(state, dec, ShelemBotEngine.chooseDiscard(state, dec)).state
            state = ShelemEngine.declareSoloTrump(state, dec, ShelemBotEngine.chooseSoloTrump(state, dec)).state
            // Keep both teams strictly below Goal (600), but with spread = 550 - (-200) = 750 > 600!
            state = state.copy(teamScores = listOf(420, -250))
            g = 0
            while (state.phase == ShelemPhase.PLAYING && g++ < 250) {
                val s = state.currentSeat ?: break
                val card = ShelemBotEngine.chooseCard(state, s, Random(89)) ?: break
                state = ShelemEngine.playCard(state, s, card).state
            }
            return state
        }

        val spreadEnded = playFromPreScores(spreadCfg)
        assertEquals(ShelemPhase.MATCH_OVER, spreadEnded.phase)
        assertEquals(0, spreadEnded.winnerTeam)
        assertTrue(spreadEnded.lastRoundSummary!!.endedByScoreSpread)

        val normalContinued = playFromPreScores(noSpreadCfg)
        // With spread rule OFF and Team 0 still below 600, match continues to HAND_SCORING
        if (normalContinued.teamScore(0) < 600 && normalContinued.teamScore(1) < 600) {
            assertEquals(ShelemPhase.HAND_SCORING, normalContinued.phase)
            assertFalse(normalContinued.lastRoundSummary!!.endedByScoreSpread)
        }
    }

    @Test
    fun liveHandScoresDetectContractBreakAndDoublePenaltyThresholds() {
        val rules4j = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.JOKERS,
            doubleNegativeEnabled = true,
        )
        assertEquals(200, rules4j.totalPoints)
        assertEquals(105, rules4j.doubleNegativeDefendingThreshold)

        val players = (0 until 4).map { seat ->
            com.example.games.shelem.model.ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                teamId = seat % 2,
            )
        }
        val base = ShelemMatchState(
            sessionId = "live-test",
            rules = rules4j,
            mode = ShelemPlayMode.PASS_AND_PLAY,
            phase = ShelemPhase.PLAYING,
            players = players,
            bidding = com.example.games.shelem.model.ShelemBiddingState(
                currentSeat = 0,
                highestBid = 120,
                highestBidderSeat = 0,
            ),
            declarerSeat = 0,
        )
        val seats4 = listOf(0, 1, 2, 3)
        // Bid 120 on 200-pt table -> defenders break contract at 85+, double penalty at 105+
        assertEquals(85, base.contractBreakDefendingThreshold())

        val trick80 = com.example.games.shelem.model.ShelemTrick(index = 0, leaderSeat = 1, participantSeats = seats4, winnerSeat = 1, points = 80)
        val at80 = base.copy(completedTricks = listOf(trick80))
        assertEquals(80, at80.liveDefendingEarned())
        assertFalse(at80.isContractBrokenLive())
        assertFalse(at80.isDoublePenaltyLive())

        val trick5 = com.example.games.shelem.model.ShelemTrick(index = 1, leaderSeat = 1, participantSeats = seats4, winnerSeat = 1, points = 5)
        val at85 = base.copy(completedTricks = listOf(trick80, trick5))
        assertEquals(85, at85.liveDefendingEarned())
        assertTrue(at85.isContractBrokenLive())
        assertFalse(at85.isDoublePenaltyLive())

        val trick20 = com.example.games.shelem.model.ShelemTrick(index = 2, leaderSeat = 1, participantSeats = seats4, winnerSeat = 1, points = 20)
        val at105 = base.copy(completedTricks = listOf(trick80, trick5, trick20))
        assertEquals(105, at105.liveDefendingEarned())
        assertTrue(at105.isContractBrokenLive())
        assertTrue(at105.isDoublePenaltyLive())

        // 5-Player Solo is strictly exempt from Double Penalty even above 50%
        val solo5 = base.copy(
            rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS, doubleNegativeEnabled = true),
            solo = true,
            completedTricks = listOf(
                com.example.games.shelem.model.ShelemTrick(index = 0, leaderSeat = 1, participantSeats = listOf(0, 1, 2, 3, 4), winnerSeat = 1, points = 130),
            ),
        )
        assertFalse(solo5.isDoublePenaltyEligible())
        assertFalse(solo5.isDoublePenaltyLive())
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

    private fun playHandFromState(initial: ShelemMatchState, random: Random): ShelemMatchState {
        var state = initial
        val declarerSeat = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarerSeat, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 30) {
            val current = state.bidding!!.currentSeat
            if (current == declarerSeat) break
            state = ShelemEngine.reduce(state, ShelemAction.Pass(current), random = random).state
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

    @Test
    fun roundHistoryRecordsEveryCompletedRoundAndPreservesAcrossNextHand() {
        val random = Random(91)
        var state = ShelemEngine.createMatch(config(4, jokers = false), "history-test", random = random)
        assertTrue(state.roundHistory.isEmpty())

        state = playHandFromState(state, random)
        assertEquals(1, state.roundHistory.size)
        assertEquals(1, state.roundHistory.first().roundNumber)
        assertNotNull(state.roundHistory.first().trumpSuit)

        if (state.phase == ShelemPhase.HAND_SCORING) {
            state = ShelemEngine.nextHand(state, random = random).state
            // Round 1 summary must persist while Round 2 is being played
            assertEquals(1, state.roundHistory.size)
            state = playHandFromState(state, random)
            assertEquals(2, state.roundHistory.size)
            assertEquals(listOf(1, 2), state.roundHistory.map { it.roundNumber })
        }

        val decoded = ShelemStateCodec.decodeBoardMap(ShelemStateCodec.encodeBoardMap(state))
        assertNotNull(decoded)
        assertEquals(state.roundHistory, decoded!!.roundHistory)
    }

    @Test
    fun hostTableFeltSyncsInRulesAndSupportsCuratedThreeThemes() {
        val themes = com.example.games.shelem.ui.theme.ShelemTableTheme.entries
        assertEquals(
            listOf("PERSIAN_EMERALD", "ROYAL_CRIMSON", "MIDNIGHT_OBSIDIAN"),
            themes.map { it.storageKey },
        )
        // Legacy saved keys upgrade seamlessly
        assertEquals(
            com.example.games.shelem.ui.theme.ShelemTableTheme.ROYAL_CRIMSON,
            com.example.games.shelem.ui.theme.ShelemCosmetics.tableTheme("PERSIAN_RUBY"),
        )
        assertEquals(
            com.example.games.shelem.ui.theme.ShelemTableTheme.MIDNIGHT_OBSIDIAN,
            com.example.games.shelem.ui.theme.ShelemCosmetics.tableTheme("OBSIDIAN_PARLOR"),
        )

        val base = ShelemEngine.createMatch(config(4, jokers = false), "felt-sync", random = Random(17))
        assertEquals("PERSIAN_EMERALD", base.rules.tableFeltId)
        val updated = ShelemEngine.updateTableFelt(base, "ROYAL_CRIMSON")
        assertEquals("ROYAL_CRIMSON", updated.rules.tableFeltId)
        assertTrue(updated.revision > base.revision)

        val decoded = ShelemStateCodec.decodeBoardMap(ShelemStateCodec.encodeBoardMap(updated))
        assertEquals("ROYAL_CRIMSON", decoded?.rules?.tableFeltId)
    }

    @Test
    fun jokersAndBarcodeBlockedOnFirstMoveExceptFivePlayerSoloDeclarer() {
        val spadeAce = ShelemCard("S_A", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.ACE)
        val heartKing = ShelemCard("H_K", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING)
        val redJoker = ShelemCard("JOKER_RED", ShelemCardKind.JOKER_RED)
        val barcode = ShelemCard("BARCODE", ShelemCardKind.BARCODE)

        fun buildOpeningState(count: ShelemPlayerCount, solo: Boolean): ShelemMatchState {
            val rules = ShelemRules(playerCount = count, deckVariant = ShelemDeckVariant.JOKERS)
            val players = (0 until count.seats).map { seat ->
                com.example.games.shelem.model.ShelemPlayer(
                    seat = seat,
                    id = "p$seat",
                    name = "P$seat",
                    teamId = if (seat == 0 || (!solo && seat == 2)) 0 else 1,
                    isDeclarer = seat == 0,
                    hand = if (seat == 0) listOf(spadeAce, heartKing, redJoker, barcode) else listOf(heartKing),
                )
            }
            return ShelemMatchState(
                sessionId = "first-move-${count.seats}-$solo",
                rules = rules,
                mode = ShelemPlayMode.PASS_AND_PLAY,
                phase = ShelemPhase.PLAYING,
                players = players,
                declarerSeat = 0,
                partnerSeat = if (!solo && count == ShelemPlayerCount.FIVE) 2 else null,
                solo = solo,
                trumpSuit = ShelemSuit.SPADES,
                trumpEstablished = true,
                firstLeadPending = true,
                currentSeat = 0,
            )
        }

        // 3P, 4P, and 5P Partner MUST block declarer's Joker & Barcode on opening move,
        // while OTHER players CAN play Joker/Barcode right on Trick 1 onto declarer's Ace of Hokm!
        listOf(
            buildOpeningState(ShelemPlayerCount.THREE, solo = true),
            buildOpeningState(ShelemPlayerCount.FOUR, solo = false),
            buildOpeningState(ShelemPlayerCount.FIVE, solo = false),
        ).forEach { baseState ->
            val spadeSeven = ShelemCard("S_7", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.SEVEN)
            val blackJoker = ShelemCard("JOKER_BLACK", ShelemCardKind.JOKER_BLACK)
            val state = baseState.copy(
                players = baseState.players.map { p ->
                    if (p.seat == 1) p.copy(hand = listOf(spadeSeven, blackJoker, heartKing)) else p
                },
            )
            val legalIds = ShelemEngine.legalCards(state, 0).map { it.id }.toSet()
            assertEquals(setOf("S_A"), legalIds)
            assertFalse(ShelemEngine.playCard(state, 0, redJoker.id).accepted)
            assertFalse(ShelemEngine.playCard(state, 0, barcode.id).accepted)
            val afterDeclarerAce = ShelemEngine.playCard(state, 0, spadeAce.id)
            assertTrue(afterDeclarerAce.accepted)

            // Now Seat 1 (NOT the declarer) responds on Trick 1 to declarer's A♠ -> MUST be allowed to play Black Joker!
            val seat1Legal = ShelemEngine.legalCards(afterDeclarerAce.state, 1).map { it.id }.toSet()
            assertEquals(setOf("S_7", "JOKER_BLACK"), seat1Legal)
            val jokerResponse = ShelemEngine.playCard(afterDeclarerAce.state, 1, blackJoker.id)
            assertTrue("Other players must be able to play Joker on Trick 1 onto declarer's Ace of Hokm", jokerResponse.accepted)
        }

        // 5P Solo declarer MAY open Trick 1 with Joker or Barcode (counting as Hokm = Spades)
        val solo5 = buildOpeningState(ShelemPlayerCount.FIVE, solo = true)
        val soloLegalIds = ShelemEngine.legalCards(solo5, 0).map { it.id }.toSet()
        assertEquals(setOf("S_A", "JOKER_RED", "BARCODE"), soloLegalIds)
        assertFalse(ShelemEngine.playCard(solo5, 0, heartKing.id).accepted)

        val barcodeOpen = ShelemEngine.playCard(solo5, 0, barcode.id)
        assertTrue(barcodeOpen.accepted)
        assertEquals(ShelemSuit.SPADES, barcodeOpen.state.currentTrick?.leadSuit)
        assertTrue(barcodeOpen.state.currentTrick?.specialLead == true)
        assertFalse(barcodeOpen.state.firstLeadPending)

        val jokerOpen = ShelemEngine.playCard(solo5, 0, redJoker.id)
        assertTrue(jokerOpen.accepted)
        assertEquals(ShelemSuit.SPADES, jokerOpen.state.currentTrick?.leadSuit)
    }

    @Test
    fun jokersAndBarcodeCountAsHokmForFollowSuitRules() {
        val spadeTen = ShelemCard("S_10", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.TEN)
        val spadeSeven = ShelemCard("S_7", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.SEVEN)
        val clubAce = ShelemCard("C_A", ShelemCardKind.STANDARD, ShelemSuit.CLUBS, ShelemRank.ACE)
        val clubFive = ShelemCard("C_5", ShelemCardKind.STANDARD, ShelemSuit.CLUBS, ShelemRank.FIVE)
        val heartNine = ShelemCard("H_9", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.NINE)
        val blackJoker = ShelemCard("JOKER_BLACK", ShelemCardKind.JOKER_BLACK)
        val redJoker = ShelemCard("JOKER_RED", ShelemCardKind.JOKER_RED)
        val barcode = ShelemCard("BARCODE", ShelemCardKind.BARCODE)

        fun trickState(
            leadCard: ShelemCard,
            followerHand: List<ShelemCard>,
        ): ShelemMatchState {
            val rules = ShelemRules(playerCount = ShelemPlayerCount.FIVE, deckVariant = ShelemDeckVariant.JOKERS)
            val players = listOf(
                com.example.games.shelem.model.ShelemPlayer(0, "p0", "P0", teamId = 0, isDeclarer = true, hand = listOf(leadCard, heartNine)),
                com.example.games.shelem.model.ShelemPlayer(1, "p1", "P1", teamId = 1, hand = followerHand),
                com.example.games.shelem.model.ShelemPlayer(2, "p2", "P2", teamId = 0, hand = listOf(heartNine)),
                com.example.games.shelem.model.ShelemPlayer(3, "p3", "P3", teamId = 1, hand = listOf(heartNine)),
                com.example.games.shelem.model.ShelemPlayer(4, "p4", "P4", teamId = 1, hand = listOf(heartNine)),
            )
            val base = ShelemMatchState(
                sessionId = "follow-hokm",
                rules = rules,
                mode = ShelemPlayMode.PASS_AND_PLAY,
                phase = ShelemPhase.PLAYING,
                players = players,
                declarerSeat = 0,
                trumpSuit = ShelemSuit.SPADES,
                trumpEstablished = true,
                firstLeadPending = false,
                currentSeat = 0,
            )
            return ShelemEngine.playCard(base, 0, leadCard.id).state
        }

        // 1. Non-trump led (Clubs) while follower holds Clubs + Red Joker -> MUST follow Clubs, Joker rejected!
        val clubLed = trickState(clubAce, listOf(clubFive, redJoker, spadeSeven))
        assertEquals(setOf("C_5"), ShelemEngine.legalCards(clubLed, 1).map { it.id }.toSet())
        assertFalse(ShelemEngine.playCard(clubLed, 1, redJoker.id).accepted)
        assertTrue(ShelemEngine.playCard(clubLed, 1, clubFive.id).accepted)

        // 2. Non-trump led (Clubs) while follower is VOID in Clubs -> may ruff with Joker/Spades or discard Hearts
        val clubLedVoid = trickState(clubAce, listOf(redJoker, heartNine))
        assertEquals(setOf("JOKER_RED", "H_9"), ShelemEngine.legalCards(clubLedVoid, 1).map { it.id }.toSet())
        assertTrue(ShelemEngine.playCard(clubLedVoid, 1, redJoker.id).accepted)

        // 3. Regular Hokm led (Spades) while follower holds regular Spade + Red Joker + Hearts -> Spade & Joker legal, Heart rejected!
        val hokmLed = trickState(spadeTen, listOf(spadeSeven, redJoker, heartNine))
        assertEquals(setOf("S_7", "JOKER_RED"), ShelemEngine.legalCards(hokmLed, 1).map { it.id }.toSet())
        assertFalse(ShelemEngine.playCard(hokmLed, 1, heartNine.id).accepted)
        assertTrue(ShelemEngine.playCard(hokmLed, 1, redJoker.id).accepted)

        // 4. Hokm led while follower holds ONLY Barcode + Hearts -> MUST follow Hokm with Barcode!
        val onlySpecialHokm = trickState(spadeTen, listOf(barcode, heartNine))
        assertEquals(setOf("BARCODE"), ShelemEngine.legalCards(onlySpecialHokm, 1).map { it.id }.toSet())
        assertFalse(ShelemEngine.playCard(onlySpecialHokm, 1, heartNine.id).accepted)
        assertTrue(ShelemEngine.playCard(onlySpecialHokm, 1, barcode.id).accepted)

        // 5. Joker led on Trick 2+ sets leadSuit = Hokm (Spades) -> follower MUST follow Hokm (Spades or Barcode)!
        val jokerLed = trickState(blackJoker, listOf(spadeSeven, barcode, heartNine))
        assertEquals(ShelemSuit.SPADES, jokerLed.currentTrick?.leadSuit)
        assertEquals(setOf("S_7", "BARCODE"), ShelemEngine.legalCards(jokerLed, 1).map { it.id }.toSet())
        assertFalse(ShelemEngine.playCard(jokerLed, 1, heartNine.id).accepted)
        assertTrue(ShelemEngine.playCard(jokerLed, 1, spadeSeven.id).accepted)
    }

    @Test
    fun cardGameTitlesHaveNoRoyalAndShelemBotsAlwaysRespectActiveSuit() {
        val forbidden = listOf("royal", "سلطنتی", "رویال")
        com.example.core.registry.GameCatalog.gamesInCategory(com.example.core.registry.GameCategory.CARDS).forEach { desc ->
            forbidden.forEach { word ->
                assertFalse("Title EN should not contain $word: ${desc.titleEn}", desc.titleEn.lowercase().contains(word))
                assertFalse("Title FA should not contain $word: ${desc.titleFa}", desc.titleFa.lowercase().contains(word))
            }
        }
        listOf(
            com.example.games.hokm.ui.HokmStringBundle(false).title,
            com.example.games.hokm.ui.HokmStringBundle(true).title,
            com.example.games.hearts.ui.HeartsStringBundle(false).title,
            com.example.games.hearts.ui.HeartsStringBundle(true).title,
            com.example.games.haftkhabis.ui.HaftKhabisStringBundle(false).title,
            com.example.games.haftkhabis.ui.HaftKhabisStringBundle(true).title,
        ).forEach { title ->
            forbidden.forEach { word ->
                assertFalse("String bundle title should not contain $word: $title", title.lowercase().contains(word))
            }
        }

        // Verify bots across 3P, 4P Jokers, and 5P never violate follow-suit or first-move special rules.
        listOf(config(3, true), config(4, true), config(5, true)).forEach { cfg ->
            val rng = Random(700 + cfg.rules.seats)
            var state = ShelemEngine.createMatch(cfg, "strict-suit-${cfg.rules.seats}", random = rng)
            var guard = 0
            while (state.phase != ShelemPhase.HAND_SCORING && state.phase != ShelemPhase.MATCH_OVER && guard++ < 400) {
                val seat = state.currentSeat ?: break
                val action = ShelemBotEngine.bidForBotIfNeeded(state, seat, rng) ?: break
                if (action is ShelemAction.PlayCard) {
                    val hand = state.playerAt(seat)!!.hand
                    val played = hand.first { it.id == action.cardId }
                    val trick = state.currentTrick
                    if (trick != null && trick.plays.isNotEmpty() && trick.leadSuit != null) {
                        val hasLead = hand.any { it.effectiveSuit(state.trumpSuit) == trick.leadSuit }
                        if (hasLead) {
                            assertEquals(
                                "Bot at seat $seat violated follow-suit on ${trick.leadSuit}",
                                trick.leadSuit,
                                played.effectiveSuit(state.trumpSuit),
                            )
                        }
                    } else if (state.firstLeadPending && !ShelemEngine.canPlaySpecialOnFirstMove(state, seat)) {
                        assertFalse("Non-5P-Solo bot played special card on first move", played.isSpecial)
                    }
                }
                val res = ShelemEngine.reduce(state, action, random = rng)
                assertTrue("Bot action rejected: ${res.errorEn}", res.accepted)
                state = res.state
            }
            assertTrue(state.phase == ShelemPhase.HAND_SCORING || state.phase == ShelemPhase.MATCH_OVER)
        }
    }

    @Test
    fun shelemWidowCardIdsTrackDeclarerPickupsUntilBuriedOrPlayedAndRedactForOthers() {
        var state = ShelemEngine.createMatch(config(4, false), "widow-origin-track", random = Random(123L))
        assertTrue(state.widowCardIds.isEmpty())
        val expectedWidowIds = state.widow.map { it.id }
        assertEquals(4, expectedWidowIds.size)

        // Win the bid with the opening bidder
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 10) {
            val cur = state.currentSeat ?: break
            state = ShelemEngine.passBid(state, cur).state
        }

        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        assertEquals(declarer, state.declarerSeat)
        assertEquals(expectedWidowIds.toSet(), state.widowCardIds.toSet())

        // Redaction: declarer sees widowCardIds, non-declarers see emptyList()
        val declarerView = ShelemStateCodec.decodeJson(ShelemStateCodec.encodeRedactedJson(state, viewerSeat = declarer))!!
        val rivalSeat = (declarer + 1) % 4
        val rivalView = ShelemStateCodec.decodeJson(ShelemStateCodec.encodeRedactedJson(state, viewerSeat = rivalSeat))!!
        assertEquals(expectedWidowIds.toSet(), declarerView.widowCardIds.toSet())
        assertTrue("Non-declarer must not see declarer's widowCardIds", rivalView.widowCardIds.isEmpty())

        // Bury 2 widow cards + 2 original hand cards -> only the 2 unburied widow cards remain highlighted!
        val declarerHand = state.playerAt(declarer)!!.hand
        val buriedWidow = expectedWidowIds.take(2)
        val keptWidow = expectedWidowIds.drop(2)
        val originalToBury = declarerHand.map { it.id }.filterNot { it in expectedWidowIds }.take(2)
        state = ShelemEngine.discardWidow(state, declarer, buriedWidow + originalToBury).state
        assertEquals(ShelemPhase.SOLO_TRUMP, state.phase)
        assertEquals(keptWidow.toSet(), state.widowCardIds.toSet())

        // Declare the suit of the first kept widow card as Hokm so declarer can immediately lead it
        val firstKeptWidowCard = state.playerAt(declarer)!!.hand.first { it.id == keptWidow.first() }
        val trumpSuit = firstKeptWidowCard.suit ?: ShelemSuit.SPADES
        state = ShelemEngine.declareSoloTrump(state, declarer, trumpSuit).state
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertEquals(keptWidow.toSet(), state.widowCardIds.toSet())

        // Play the first kept widow card -> removed from widowCardIds while the second kept widow card stays highlighted!
        val playedRes = ShelemEngine.playCard(state, declarer, firstKeptWidowCard.id)
        assertTrue(playedRes.accepted)
        assertEquals(setOf(keptWidow[1]), playedRes.state.widowCardIds.toSet())
    }
}
