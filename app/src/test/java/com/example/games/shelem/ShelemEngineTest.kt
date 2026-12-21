package com.example.games.shelem

import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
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

    private fun playingState(
        playerCount: ShelemPlayerCount = ShelemPlayerCount.FOUR,
        deckVariant: ShelemDeckVariant = ShelemDeckVariant.JOKERS,
        hands: Map<Int, List<ShelemCard>> = emptyMap(),
        currentSeat: Int = 1,
        trick: ShelemTrick? = null,
        trumpSuit: ShelemSuit? = ShelemSuit.SPADES,
        declarerSeat: Int? = 0,
        firstLeadPending: Boolean = false,
    ): ShelemMatchState {
        val rules = ShelemRules(playerCount = playerCount, deckVariant = deckVariant)
        val players = (0 until playerCount.seats).map { seat ->
            ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                teamId = when {
                    playerCount == ShelemPlayerCount.FOUR -> seat % 2
                    seat == declarerSeat -> 0
                    else -> 1
                },
                hand = hands[seat].orEmpty(),
            )
        }
        return ShelemMatchState(
            sessionId = "follow-suit-test",
            rules = rules,
            mode = ShelemPlayMode.PASS_AND_PLAY,
            phase = ShelemPhase.PLAYING,
            players = players,
            bidding = ShelemBiddingState(
                currentSeat = currentSeat,
                highestBid = 100,
                highestBidderSeat = declarerSeat,
            ),
            declarerSeat = declarerSeat,
            currentSeat = currentSeat,
            currentTrick = trick,
            trumpSuit = trumpSuit,
            trumpEstablished = trumpSuit != null,
            firstLeadPending = firstLeadPending,
        )
    }

    private fun ledTrick(
        playerCount: Int,
        leadCard: ShelemCard,
        leaderSeat: Int = 0,
    ): ShelemTrick = ShelemTrick(
        index = 0,
        leaderSeat = leaderSeat,
        participantSeats = (0 until playerCount).toList(),
        plays = listOf(ShelemPlay(leaderSeat, leadCard)),
        leadSuit = leadCard.suit,
        specialLead = leadCard.isSpecial,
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
    fun threePlayerJokerTableHas220PointsAnd16Cards() {
        val rules = config(3, true).rules
        assertEquals(220, rules.totalPoints)
        assertEquals(54, rules.deckSize)
        assertEquals(16, rules.cardsPerPlayer)
        assertEquals(6, rules.widowSize)
        assertEquals(135, ShelemDeck.totalCardPoints(rules))
        assertEquals(17, rules.totalTrickCount)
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
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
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
        // Bidding opens the widow first: bury it, then call the partner.
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        assertEquals(ShelemPhase.PARTNER_SELECTION, state.phase)
        val candidate = (declarer + 1) % 5
        state = ShelemEngine.proposePartner(state, declarer, candidate).state
        assertEquals(ShelemPhase.PARTNER_RESPONSE, state.phase)
        state = ShelemEngine.respondPartner(state, candidate, true).state
        assertEquals("partner accepted, play starts immediately", ShelemPhase.PLAYING, state.phase)
        assertEquals(candidate, state.partnerSeat)
        assertEquals(0, state.playerAt(declarer)!!.teamId)
        assertEquals(0, state.playerAt(candidate)!!.teamId)
        assertEquals(1, state.playerAt((declarer + 2) % 5)!!.teamId)
    }

    @Test
    fun fivePlayerSoloUsesTrumpAnnouncementAndNoDoublePenalty() {
        var state = ShelemEngine.createMatch(config(5, true), "solo", random = Random(21))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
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
        // Opening lead must be a card of the declared Hokm suit (Jokers/off-suit rejected on trick 1).
        val special = state.playerAt(declarer)!!.hand.firstOrNull { it.isSpecial }
        if (special != null) {
            val rejected = ShelemEngine.playCard(state, declarer, special.id)
            assertFalse(rejected.accepted)
        }
        val hokmCard = state.playerAt(declarer)!!.hand.first { it.suit == trump && !it.isSpecial }
        val played = ShelemEngine.playCard(state, declarer, hokmCard.id)
        assertTrue(played.accepted)
        assertFalse(played.state.firstLeadPending)
    }

    private fun fivePlayerSoloState(seed: Long): Pair<ShelemMatchState, Int> {
        var state = ShelemEngine.createMatch(config(5, true), "solo-${'$'}seed", random = Random(seed))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        state = ShelemEngine.goSolo(state, declarer).state
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        assertEquals(ShelemPhase.SOLO_TRUMP, state.phase)
        return state to declarer
    }

    @Test
    fun fivePlayerSoloRevealKeepsHandsEqualAndDoesNotTakeTheCard() {
        val (base, declarer) = fivePlayerSoloState(31L)
        val opponent = base.players.first { it.seat != declarer }
        val spade = ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TWO)
        val filler = opponent.hand.filter { it.suit != ShelemSuit.SPADES }
            .take((opponent.hand.size - 1).coerceAtLeast(0))
        val prepared = base.copy(
            players = base.players.map {
                if (it.seat == opponent.seat) it.copy(hand = filler + spade) else it
            },
        )
        val sizesBefore = prepared.players.associate { it.seat to it.hand.size }
        val capturedBefore = prepared.playerAt(declarer)!!.captured.size

        val after = ShelemEngine.declareSoloTrump(prepared, declarer, ShelemSuit.SPADES).state

        assertEquals(
            "Revealing a lone trump must not change any hand size",
            sizesBefore,
            after.players.associate { it.seat to it.hand.size },
        )
        assertEquals(
            "The revealed card stays with its owner, not the declarer's pile",
            capturedBefore,
            after.playerAt(declarer)!!.captured.size,
        )
        assertEquals(spade.id, after.playerAt(opponent.seat)!!.revealedSingletonCardId)
        assertTrue(after.forcedPlays.isEmpty())
    }

    @Test
    fun fivePlayerSoloPlaysEveryTrickWithEverySeat() {
        repeat(3) { index ->
            val (base, declarer) = fivePlayerSoloState(41L + index)
            val trump = ShelemBotEngine.chooseSoloTrump(base, declarer)
            var state = ShelemEngine.declareSoloTrump(base, declarer, trump).state

            var guard = 0
            while (state.phase == ShelemPhase.PLAYING && guard++ < 120) {
                val seat = state.currentSeat ?: break
                val card = ShelemBotEngine.chooseCard(state, seat, Random(700L + guard)) ?: break
                state = ShelemEngine.playCard(state, seat, card).state
            }

            assertTrue(state.completedTricks.isNotEmpty())
            assertTrue(
                "every 5P trick must seat all five players: " +
                    state.completedTricks.joinToString { it.participantSeats.size.toString() },
                state.completedTricks.all { it.participantSeats.size == 5 },
            )
            assertTrue(state.players.all { it.hand.isEmpty() })
        }
    }

    @Test
    fun burialStartsPlayDirectlyExceptInFivePlayerSolo() {
        listOf(config(3, true), config(4, true), config(4, false)).forEach { cfg ->
            var state = ShelemEngine.createMatch(cfg, "hokm-${cfg.rules.seats}", random = Random(55))
            val declarer = state.bidding!!.currentSeat
            state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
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

            // No explicit Hokm phase: play starts with an undeclared trump.
            assertEquals("mode ${cfg.rules.playerCount}", ShelemPhase.PLAYING, state.phase)
            assertEquals(null, state.trumpSuit)
            assertFalse(state.trumpEstablished)
            assertTrue(state.firstLeadPending)
            assertEquals(declarer, state.currentSeat)

            val legal = ShelemEngine.legalCards(state, declarer)
            assertTrue(legal.isNotEmpty())
            assertTrue("opening lead must be a suit card", legal.none { it.isSpecial })
            val hand = state.playerAt(declarer)!!.hand
            val special = hand.firstOrNull { it.isSpecial }
            if (special != null) {
                assertFalse(ShelemEngine.playCard(state, declarer, special.id).accepted)
            }

            val lead = legal.first()
            val leadResult = ShelemEngine.playCard(state, declarer, lead.id)
            assertTrue(leadResult.accepted)
            assertEquals(lead.suit, leadResult.state.trumpSuit)
            assertTrue(leadResult.state.trumpEstablished)
            assertFalse(leadResult.state.firstLeadPending)
        }
    }

    @Test
    fun fivePlayerPartnerBuriesThenFirstSuitLeadNamesHokm() {
        var state = ShelemEngine.createMatch(config(5, true), "partner-hokm", random = Random(56))
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val cur = state.bidding!!.currentSeat
            if (cur == declarer) break
            state = ShelemEngine.passBid(state, cur).state
        }
        // Widow first, partner call second.
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        assertEquals(ShelemPhase.PARTNER_SELECTION, state.phase)
        val candidate = (declarer + 1) % 5
        state = ShelemEngine.proposePartner(state, declarer, candidate).state
        state = ShelemEngine.respondPartner(state, candidate, true).state
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertEquals(null, state.trumpSuit)
        assertTrue(state.firstLeadPending)
        val lead = ShelemEngine.legalCards(state, declarer).firstOrNull { !it.isSpecial }
        assertNotNull(lead)
        val played = ShelemEngine.playCard(state, declarer, lead!!.id)
        assertTrue(played.accepted)
        assertEquals(lead.suit, played.state.trumpSuit)
    }

    @Test
    fun specialsNeverSatisfyFollowSuitAndLedSuitIsMandatory() {
        val ledFive = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.FIVE)
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val clubTwo = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)
        val trick = ledTrick(4, ledFive)

        listOf(ShelemCard.JOKER_BLACK, ShelemCard.JOKER_RED).forEach { special ->
            val state = playingState(
                hands = mapOf(
                    0 to listOf(ledFive),
                    1 to listOf(special, heartAce, clubTwo),
                ),
                currentSeat = 1,
                trick = trick,
                trumpSuit = ShelemSuit.SPADES,
            )
            assertEquals(
                "only the led suit is legal for seat 1",
                listOf(heartAce.id),
                ShelemEngine.legalCards(state, 1).map { it.id },
            )
            assertFalse(
                "a ${special.kind} must not satisfy follow-suit",
                ShelemEngine.playCard(state, 1, special.id).accepted,
            )
            assertTrue(ShelemEngine.playCard(state, 1, heartAce.id).accepted)
        }
    }

    @Test
    fun voidPlayerMayPlaySpecialButSpecialLedTrickAllowsAnything() {
        val ledFive = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.FIVE)
        val clubTwo = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val trick = ledTrick(4, ledFive)

        val voidState = playingState(
            hands = mapOf(
                0 to listOf(ledFive),
                1 to listOf(ShelemCard.JOKER_BLACK, clubTwo),
            ),
            currentSeat = 1,
            trick = trick,
        )
        assertEquals(2, ShelemEngine.legalCards(voidState, 1).size)
        assertTrue(ShelemEngine.playCard(voidState, 1, ShelemCard.JOKER_BLACK.id).accepted)

        // A special-led trick has no led suit: any card may follow.
        val specialTrick = ledTrick(4, ShelemCard.JOKER_RED)
        val freeState = playingState(
            hands = mapOf(
                0 to listOf(ShelemCard.JOKER_RED),
                1 to listOf(heartAce, ShelemCard.JOKER_BLACK, clubTwo),
            ),
            currentSeat = 1,
            trick = specialTrick,
        )
        assertEquals(3, ShelemEngine.legalCards(freeState, 1).size)
        assertTrue(ShelemEngine.playCard(freeState, 1, heartAce.id).accepted)
        assertTrue(ShelemEngine.playCard(freeState, 1, ShelemCard.JOKER_BLACK.id).accepted)
    }

    @Test
    fun fivePlayerBarcodeCannotFollowSuitWhenHolderHasTheLedSuit() {
        val ledFive = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.FIVE)
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val trick = ledTrick(5, ledFive)
        val state = playingState(
            playerCount = ShelemPlayerCount.FIVE,
            hands = mapOf(
                0 to listOf(ledFive),
                1 to listOf(ShelemCard.BARCODE, heartAce),
            ),
            currentSeat = 1,
            trick = trick,
        )
        assertEquals(listOf(heartAce.id), ShelemEngine.legalCards(state, 1).map { it.id })
        assertFalse(ShelemEngine.playCard(state, 1, ShelemCard.BARCODE.id).accepted)
        assertTrue(ShelemEngine.playCard(state, 1, heartAce.id).accepted)
    }

    @Test
    fun legacyNonSoloTrumpPhaseMigratesToFirstLeadPlay() {
        val base = ShelemEngine.createMatch(config(4, false), "legacy-hokm", random = Random(58))
        val legacy = base.copy(
            phase = ShelemPhase.SOLO_TRUMP,
            declarerSeat = 0,
            solo = false,
            firstLeadPending = true,
            trumpSuit = null,
            currentSeat = 0,
        )
        val migrated = ShelemEngine.migrateLegacyTrumpPhase(legacy)
        assertEquals(ShelemPhase.PLAYING, migrated.phase)
        assertEquals(0, migrated.currentSeat)
        assertTrue(migrated.firstLeadPending)
        assertEquals(null, migrated.trumpSuit)
        assertFalse(migrated.trumpEstablished)

        // Five-player solo keeps its explicit pre-play declaration.
        val soloFive = legacy.copy(
            rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
            solo = true,
        )
        assertEquals(ShelemPhase.SOLO_TRUMP, ShelemEngine.migrateLegacyTrumpPhase(soloFive).phase)
    }

    @Test
    fun dealtWidowIsPreservedAndRedactedUntilTheHandSummary() {
        var state = ShelemEngine.createMatch(config(4, true), "dealt-widow", random = Random(57))
        val dealt = state.dealtWidow
        assertEquals(state.widow, dealt)
        assertTrue(dealt.isNotEmpty())

        // During bidding the face-down widow is placeholders only in the redacted snapshot.
        val biddingDefender = ShelemStateCodec.decodeJson(
            ShelemStateCodec.encodeRedactedJson(state, viewerSeat = 1),
        )!!
        assertTrue(biddingDefender.dealtWidow.isEmpty())
        assertEquals(dealt.size, biddingDefender.widow.size)
        assertTrue(biddingDefender.widow.none { it.id in dealt.map { card -> card.id } })

        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val cur = state.bidding!!.currentSeat
            if (cur == declarer) break
            state = ShelemEngine.passBid(state, cur).state
        }
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        assertEquals(dealt, state.dealtWidow)
        assertTrue(state.widowPickedCardIds.containsAll(dealt.map { it.id }))

        val declarerView = ShelemStateCodec.decodeJson(
            ShelemStateCodec.encodeRedactedJson(state, viewerSeat = declarer),
        )!!
        assertTrue("dealt widow is summary-only", declarerView.dealtWidow.isEmpty())
        assertEquals(state.widowPickedCardIds, declarerView.widowPickedCardIds)

        val defender = (declarer + 1) % 4
        val defenderView = ShelemStateCodec.decodeJson(
            ShelemStateCodec.encodeRedactedJson(state, viewerSeat = defender),
        )!!
        assertTrue(defenderView.dealtWidow.isEmpty())
        assertTrue(defenderView.widowPickedCardIds.isEmpty())

        val discard = ShelemBotEngine.chooseDiscard(state, declarer)
        state = ShelemEngine.discardWidow(state, declarer, discard).state
        assertEquals(dealt - state.discard, state.dealtWidow.filter { it.id in state.widowPickedCardIds })
        val buriedDealtCards = state.discard.count { it.id in dealt.map { card -> card.id } }
        assertEquals(dealt.size - buriedDealtCards, state.widowPickedCardIds.size)

        // Only the scored hand may expose the original dealt widow.
        val summaryState = state.copy(phase = ShelemPhase.HAND_SCORING)
        val summaryView = ShelemStateCodec.decodeJson(
            ShelemStateCodec.encodeRedactedJson(summaryState, viewerSeat = defender),
        )!!
        assertEquals(dealt, summaryView.dealtWidow)
        assertEquals(state.discard, summaryView.discard)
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
            // Burial now flows straight to play; the first lead names Hokm.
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

        // 5-Player Solo on a Super Shelem is NOT exempt: below half it doubles.
        val solo5SuperShelem = solo5.copy(
            bidding = solo5.bidding!!.copy(highestBid = 215),
        )
        assertTrue(solo5SuperShelem.isDoublePenaltyEligible())
        assertTrue(solo5SuperShelem.isDoublePenaltyLive())

        // 3P bidders of 110+ can double; bids below 110 stay exempt. Partnered 5P can double.
        val three = base.copy(
            rules = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS, doubleNegativeEnabled = true),
            solo = false,
            partnerSeat = null,
        )
        assertTrue(three.isDoublePenaltyEligible())
        assertTrue(
            three.copy(completedTricks = listOf(
                com.example.games.shelem.model.ShelemTrick(index = 0, leaderSeat = 1, participantSeats = listOf(0, 1, 2), winnerSeat = 1, points = 115),
            )).isDoublePenaltyLive(),
        )
        val threeLowBid = three.copy(
            bidding = three.bidding!!.copy(highestBid = 105),
        )
        assertFalse(threeLowBid.isDoublePenaltyEligible())
        assertFalse(threeLowBid.isDoublePenaltyLive())
        val partnered5 = base.copy(
            rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS, doubleNegativeEnabled = true),
            solo = false,
            partnerSeat = 1,
        )
        assertTrue(partnered5.isDoublePenaltyEligible())
    }

    @Test
    fun stateAndActionCodecsRoundTrip() {
        val state = ShelemEngine.createMatch(config(4, false), "codec", random = Random(31))
        val fullDecoded = ShelemStateCodec.decodeJson(ShelemStateCodec.encodeJson(state))
        assertNotNull(fullDecoded)
        assertEquals(state.sessionId, fullDecoded!!.sessionId)
        assertEquals(state.players.map { it.hand.map { c -> c.id } }, fullDecoded.players.map { it.hand.map { c -> c.id } })
        assertEquals(state.rules, fullDecoded.rules)
        val encodedPublic = ShelemStateCodec.encodeBoardMap(state)
        assertEquals(true, encodedPublic["publicRedacted"])
        val decodedPublic = ShelemStateCodec.decodeBoardMap(encodedPublic)
        assertNotNull(decodedPublic)
        assertTrue(decodedPublic!!.players.all { p -> p.hand.all { it.id.startsWith("HIDDEN_") } })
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
        state = ShelemEngine.placeBid(state, declarer, state.rules.minimumBid).state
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
        assertTrue(decoded.dealtWidow.isEmpty())
        assertTrue(decoded.widowPickedCardIds.isEmpty())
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
    fun theLastCompletedTrickSurvivesUntilTheNextDeal() {
        val base = ShelemEngine.createMatch(config(4, true), "last-trick", random = Random(19))
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(
                ShelemPlay(0, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)),
                ShelemPlay(1, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)),
                ShelemPlay(2, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FOUR)),
                ShelemPlay(3, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.ACE)),
            ),
            leadSuit = ShelemSuit.CLUBS,
            winnerSeat = 3,
            points = 15,
        )
        // During play the last completed trick is retained for the recap.
        val playing = base.copy(phase = ShelemPhase.PLAYING, lastTrick = trick)
        assertEquals(trick, playing.lastTrick)
        // Dealing the next hand clears it; the table then waits for the new hand's first trick.
        val scored = playing.copy(phase = ShelemPhase.HAND_SCORING)
        val next = ShelemEngine.nextHand(scored, random = Random(23)).state
        assertEquals(null, next.lastTrick)
    }

    @Test
    fun passingRemovesASeatFromTheRestOfTheAuction() {
        var state = ShelemEngine.createMatch(config(4, true), "pass-lock", random = Random(11))
        val opener = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, opener, state.rules.minimumBid).state
        val passer = state.bidding!!.currentSeat
        state = ShelemEngine.passBid(state, passer).state
        assertTrue(state.bidding!!.hasPassed(passer))

        // A passed seat cannot re-enter this auction.
        val retry = ShelemEngine.placeBid(state, passer, state.rules.minimumBid + 5)
        assertFalse(retry.accepted)

        // The turn cursor never lands on a passed seat again this round.
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val bidding = requireNotNull(state.bidding)
            val current = bidding.currentSeat
            assertFalse("passed seat ${'$'}current must not be asked to bid", bidding.hasPassed(current))
            state = ShelemEngine.passBid(state, current).state
        }
    }

    @Test
    fun barcodeLeadAfterTrumpForcesFollowersToPlayTrump() {
        // Exact reported scenario: trump is diamonds, declarer is out of trumps and leads
        // the Barcode. A follower holding a diamond must play it, not discard another suit.
        var state = ShelemEngine.createMatch(config(5, true), "barcode-lead", random = Random(77))
        val leader = 0
        val follower = 1
        val diamondTwo = ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TWO)
        val clubThree = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)
        val clubFour = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FOUR)
        val leaderHand = listOf(ShelemCard.BARCODE) +
            listOf(ShelemRank.TWO, ShelemRank.THREE, ShelemRank.FOUR, ShelemRank.SIX, ShelemRank.SEVEN)
                .map { ShelemCard.standard(ShelemSuit.CLUBS, it) }
        val followerHand = listOf(diamondTwo, clubThree, clubFour) +
            listOf(ShelemRank.FIVE, ShelemRank.SIX)
                .map { ShelemCard.standard(ShelemSuit.HEARTS, it) }
        state = state.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = leader,
            trumpSuit = ShelemSuit.DIAMONDS,
            trumpEstablished = true,
            firstLeadPending = false,
            currentSeat = leader,
            currentTrick = null,
            players = state.players.map { player ->
                when (player.seat) {
                    leader -> player.copy(hand = leaderHand)
                    follower -> player.copy(hand = followerHand)
                    else -> player
                }
            },
        )

        val led = ShelemEngine.playCard(state, leader, ShelemCard.BARCODE.id)
        assertTrue("A special lead must be accepted once trump exists", led.accepted)
        assertEquals(ShelemSuit.DIAMONDS, led.state.currentTrick?.leadSuit)

        val offSuit = ShelemEngine.playCard(led.state, follower, clubThree.id)
        assertFalse("Holding a trump, the follower may not discard another suit", offSuit.accepted)
        val trump = ShelemEngine.playCard(led.state, follower, diamondTwo.id)
        assertTrue("Playing the trump follows the special lead", trump.accepted)
    }

    @Test
    fun individualSeatScoresAlwaysMoveInFives() {
        listOf(3, 5).forEach { count ->
            repeat(6) { index ->
                val cfg = ShelemLobbyConfig(
                    rules = ShelemRules(
                        playerCount = ShelemPlayerCount.fromSeats(count),
                        deckVariant = ShelemDeckVariant.JOKERS,
                    ),
                    seats = seats(count),
                    mode = ShelemPlayMode.PASS_AND_PLAY,
                )
                val state = playBotHand(cfg, Random(900 + index + count * 10))
                val summary = state.lastRoundSummary ?: return@repeat
                summary.seatScoreDeltas.forEach { delta ->
                    assertEquals("${count}P seat delta $delta", 0, delta % 5)
                }
                summary.cumulativeSeatScores.forEach { total ->
                    assertEquals("${count}P cumulative $total", 0, total % 5)
                }
            }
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
                    val declaringEarned = summary.teamCardPoints[summary.declaringTeam] +
                        summary.teamTrickCounts[summary.declaringTeam] * 5
                    val expectedDeclaring = ShelemEngine.declaringSideDelta(
                        bid = summary.bid,
                        earned = declaringEarned,
                        totalPoints = cfg.rules.totalPoints,
                        bidSlam = summary.slam,
                        sweptAllPoints = summary.sweptAllPoints,
                        contractOnlyScoringEnabled = cfg.rules.contractOnlyScoringEnabled,
                        contractMade = summary.contractMade,
                        doubleNegative = summary.doubleNegative,
                    )
                    state.players.filter { it.teamId == summary.declaringTeam }.forEach { declarer ->
                        assertEquals(
                            "declaring seat ${declarer.seat} must receive the contract result",
                            expectedDeclaring,
                            summary.seatScoreDeltas[declarer.seat],
                        )
                    }
                    // Each defender scores exactly the cards and tricks that defender
                    // captured; the defending total must never be split equally.
                    state.players.filter { it.teamId != summary.declaringTeam }.forEach { defender ->
                        val captured = defender.capturedCardPoints +
                            state.completedTricks.count { it.winnerSeat == defender.seat } * 5
                        assertEquals(
                            "defender ${defender.seat} must keep only its own captured points",
                            captured,
                            summary.seatScoreDeltas[defender.seat],
                        )
                    }
                }
            }
        }
    }

    private fun playBotHand(config: ShelemLobbyConfig, random: Random): ShelemMatchState {
        var state = ShelemEngine.createMatch(config, "bot-${random.nextInt()}", random = random)
        val declarerSeat = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarerSeat, config.rules.minimumBid).state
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
        // Five-player: the declarer buries the widow before calling a partner.
        if (state.phase == ShelemPhase.WIDOW_DISCARD) {
            val declarer = state.declarerSeat!!
            state = ShelemEngine.discardWidow(
                state,
                declarer,
                ShelemBotEngine.chooseDiscard(state, declarer),
            ).state
        }
        if (state.phase == ShelemPhase.PARTNER_SELECTION) {
            val declarer = requireNotNull(state.declarerSeat)
            val candidate = ShelemBotEngine.choosePartnerCandidate(state, declarer)
            state = if (candidate != null) {
                ShelemEngine.proposePartner(state, declarer, candidate).state
            } else {
                ShelemEngine.goSolo(state, declarer).state
            }
        }
        if (state.phase == ShelemPhase.PARTNER_RESPONSE) {
            val candidate = state.partnerState!!.pendingCandidateSeat!!
            val accept = ShelemBotEngine.respondToPartnerRequest(state, candidate, random)
            state = ShelemEngine.respondPartner(state, candidate, accept).state
            if (state.phase == ShelemPhase.PARTNER_SELECTION) {
                val declarer = requireNotNull(state.declarerSeat)
                val again = ShelemBotEngine.choosePartnerCandidate(state, declarer)
                state = if (again != null) {
                    ShelemEngine.proposePartner(state, declarer, again).state
                } else {
                    ShelemEngine.goSolo(state, declarer).state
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
        state = ShelemEngine.placeBid(state, declarerSeat, state.rules.minimumBid).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 30) {
            val current = state.bidding!!.currentSeat
            if (current == declarerSeat) break
            state = ShelemEngine.reduce(state, ShelemAction.Pass(current), random = random).state
        }
        if (state.phase == ShelemPhase.PARTNER_SELECTION) {
            val declarer = requireNotNull(state.declarerSeat)
            val candidate = ShelemBotEngine.choosePartnerCandidate(state, declarer)
            state = if (candidate != null) {
                ShelemEngine.proposePartner(state, declarer, candidate).state
            } else {
                ShelemEngine.goSolo(state, declarer).state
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
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertTrue(state.firstLeadPending)
        assertEquals(keptWidow.toSet(), state.widowCardIds.toSet())

        // This table names Hokm from the first suit card led, so the declarer can lead a
        // kept widow card straight away.
        val firstKeptWidowCard = state.playerAt(declarer)!!.hand.first { it.id == keptWidow.first() }
        val playedRes = ShelemEngine.playCard(state, declarer, firstKeptWidowCard.id)
        assertTrue(playedRes.accepted)
        assertEquals(firstKeptWidowCard.suit, playedRes.state.trumpSuit)
        assertEquals(setOf(keptWidow[1]), playedRes.state.widowCardIds.toSet())
    }
}
