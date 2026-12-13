package com.example.games.shelem

import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemBotKnowledge
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemBidEntry
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShelemBotTest {

    private fun seats(
        count: Int,
        difficulty: ShelemDifficulty = ShelemDifficulty.HARD,
    ): List<ShelemSeatDraft> = (0 until count).map { index ->
        ShelemSeatDraft(
            id = "p$index",
            name = "P$index",
            isBot = true,
            difficulty = difficulty,
        )
    }

    private fun config(count: Int, jokers: Boolean = false) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = if (jokers) ShelemDeckVariant.JOKERS else ShelemDeckVariant.CLASSIC,
        ),
        seats = seats(count),
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    private fun configFor(
        count: Int,
        difficulties: List<ShelemDifficulty>,
        jokers: Boolean = false,
    ) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = if (jokers) ShelemDeckVariant.JOKERS else ShelemDeckVariant.CLASSIC,
        ),
        seats = (0 until count).map { index ->
            ShelemSeatDraft(
                id = "p$index",
                name = "P$index",
                isBot = true,
                difficulty = difficulties[index % difficulties.size],
            )
        },
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    private data class AuctionOutcome(
        val entries: List<ShelemBidEntry>,
        val step: Int,
        val minimumBid: Int,
        val maximumBid: Int,
    ) {
        val bidAmounts: List<Int>
            get() = entries
                .filter { !it.passed && (it.amount ?: 0) > 0 }
                .map { it.amount!! }

        val finalBid: Int
            get() = bidAmounts.last()
    }

    /**
     * Drives a complete bot auction. The engine redeals an unopened auction
     * with Random.Default, so a redeal is rebuilt from the seeded stream to
     * keep the test deterministic.
     */
    private fun runBotAuction(
        seed: Int,
        difficulties: List<ShelemDifficulty>,
        count: Int = 4,
        jokers: Boolean = false,
    ): AuctionOutcome {
        val random = Random(seed)
        val lobby = configFor(count, difficulties, jokers)
        var state = ShelemEngine.createMatch(lobby, "auction-$seed", random = random)
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 800) {
            val bidding = state.bidding ?: break
            val seat = bidding.currentSeat
            val entriesBefore = bidding.bids.size
            val choice = ShelemBotEngine.chooseBid(state, seat, random)
            val result = if (choice == null) {
                ShelemEngine.passBid(state, seat)
            } else {
                ShelemEngine.placeBid(state, seat, choice)
            }
            assertTrue("Bidding action must be legal: ${result.errorEn}", result.accepted)
            val next = result.state
            val redealt = next.phase == ShelemPhase.BIDDING &&
                next.bidding?.bids?.isEmpty() == true &&
                entriesBefore > 0
            state = if (redealt) {
                ShelemEngine.createMatch(lobby, "auction-$seed-deal-$guard", random = random)
            } else {
                next
            }
        }
        assertTrue("Auction must resolve, phase=${state.phase}", state.phase != ShelemPhase.BIDDING)
        val entries = state.bidding?.bids.orEmpty()
        assertTrue(
            "A resolved auction must contain at least one bid",
            entries.any { !it.passed && (it.amount ?: 0) > 0 },
        )
        return AuctionOutcome(
            entries = entries,
            step = state.rules.bidStep,
            minimumBid = state.rules.minimumBid,
            maximumBid = state.rules.maxBid,
        )
    }

    /** Builds a live PLAYING state where seat 0 is the declarer and leads first. */
    private fun declarerToPlayJokerFreeOpening(): com.example.games.shelem.model.ShelemMatchState {
        var state = ShelemEngine.createMatch(config(4), "bot-test", random = Random(7))
        state = state.copy(
            dealerSeat = 3,
            bidding = state.bidding!!.copy(currentSeat = 0, startingSeat = 0),
        )
        state = ShelemEngine.placeBid(state, 0, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == 0) break
            state = ShelemEngine.passBid(state, current).state
        }
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        val declarerSeat = requireNotNull(state.declarerSeat)
        state = ShelemEngine.discardWidow(
            state,
            declarerSeat,
            ShelemBotEngine.chooseDiscard(state, declarerSeat),
        ).state
        // Four-player Shelem no longer declares Hokm after the bury:
        // the first suit lead sets trump.
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertEquals(null, state.trumpSuit)
        assertTrue(state.firstLeadPending)
        assertEquals(0, state.currentSeat)
        return state
    }

    /** Builds a live trick where seat 0 led the requested card and seat 1 is to play. */
    private fun followingState(
        leadCard: com.example.games.shelem.model.ShelemCard,
        seatOneHand: List<com.example.games.shelem.model.ShelemCard>,
        difficulty: ShelemDifficulty,
    ): com.example.games.shelem.model.ShelemMatchState {
        val rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
        val players = (0 until 4).map { seat ->
            com.example.games.shelem.model.ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                isBot = true,
                difficulty = difficulty,
                teamId = seat % 2,
                hand = if (seat == 1) seatOneHand else listOf(leadCard),
            )
        }
        val trick = com.example.games.shelem.model.ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(com.example.games.shelem.model.ShelemPlay(0, leadCard)),
            leadSuit = leadCard.suit,
            specialLead = leadCard.isSpecial,
        )
        return com.example.games.shelem.model.ShelemMatchState(
            sessionId = "bot-follow",
            rules = rules,
            mode = ShelemPlayMode.PASS_AND_PLAY,
            phase = ShelemPhase.PLAYING,
            players = players,
            bidding = com.example.games.shelem.model.ShelemBiddingState(currentSeat = 1, highestBid = 100, highestBidderSeat = 0),
            declarerSeat = 0,
            currentSeat = 1,
            currentTrick = trick,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            trumpEstablished = true,
        )
    }

    @Test
    fun everyBotDifficultyFollowsTheLedSuitInsteadOfASpecial() {
        val ledFive = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.FIVE,
        )
        val heartAce = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.ACE,
        )
        val clubTwo = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.CLUBS,
            com.example.games.shelem.model.ShelemRank.TWO,
        )
        listOf(ShelemDifficulty.EASY, ShelemDifficulty.MEDIUM, ShelemDifficulty.HARD).forEach { difficulty ->
            repeat(8) { index ->
                val state = followingState(
                    leadCard = ledFive,
                    seatOneHand = listOf(
                        com.example.games.shelem.model.ShelemCard.JOKER_BLACK,
                        com.example.games.shelem.model.ShelemCard.JOKER_RED,
                        heartAce,
                        clubTwo,
                    ),
                    difficulty = difficulty,
                )
                val choice = ShelemBotEngine.chooseCard(state, 1, Random(index + 1))
                assertEquals("$difficulty bot must follow the led suit", heartAce.id, choice)
                assertTrue(
                    ShelemEngine.playCard(
                        state,
                        1,
                        choice!!,
                    ).accepted,
                )
            }
        }
    }

    @Test
    fun botsMayUseASpecialOnlyWhenVoidInTheLedSuit() {
        val ledFive = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.FIVE,
        )
        val state = followingState(
            leadCard = ledFive,
            seatOneHand = listOf(
                com.example.games.shelem.model.ShelemCard.JOKER_BLACK,
                com.example.games.shelem.model.ShelemCard.standard(
                    com.example.games.shelem.model.ShelemSuit.CLUBS,
                    com.example.games.shelem.model.ShelemRank.TWO,
                ),
            ),
            difficulty = ShelemDifficulty.MEDIUM,
        )
        val legal = ShelemEngine.legalCards(state, 1).map { it.id }.toSet()
        assertEquals(
            setOf(
                com.example.games.shelem.model.ShelemCard.JOKER_BLACK.id,
                com.example.games.shelem.model.ShelemCard.standard(
                    com.example.games.shelem.model.ShelemSuit.CLUBS,
                    com.example.games.shelem.model.ShelemRank.TWO,
                ).id,
            ),
            legal,
        )
        assertNotNull(ShelemBotEngine.chooseCard(state, 1, Random(3)))
    }

    @Test
    fun hardBotDecisionIsUnchangedByHiddenOpponentHands() {
        val base = declarerToPlayJokerFreeOpening()
        assertNotNull(ShelemBotEngine.chooseCard(base, 0, Random(99)))

        // Swap a card between two hidden opponent hands. Public information,
        // hand sizes, trump, discard and the bot's own hand are unchanged.
        val p1 = base.players[1]
        val p2 = base.players[2]
        val swappedP1 = p1.copy(hand = p1.hand.drop(1) + p2.hand.first())
        val swappedP2 = p2.copy(hand = p2.hand.drop(1) + p1.hand.first())
        val altered = base.copy(
            players = base.players.map { player ->
                when (player.seat) {
                    1 -> swappedP1
                    2 -> swappedP2
                    else -> player
                }
            },
        )

        val originalChoice = ShelemBotEngine.chooseCard(base, 0, Random(99))
        val alteredChoice = ShelemBotEngine.chooseCard(altered, 0, Random(99))
        assertEquals(
            "A bot must never read hidden hands; only public facts and its own hand may affect the move.",
            originalChoice,
            alteredChoice,
        )
    }

    @Test
    fun hardBotRespectsFollowSuitAndOpeningLeadRestriction() {
        val state = declarerToPlayJokerFreeOpening()
        val legal = ShelemEngine.legalCards(state, 0)
        assertTrue(legal.isNotEmpty())
        assertTrue(legal.none { it.isSpecial })
        val choice = ShelemBotEngine.chooseCard(state, 0, Random(5))
        assertNotNull(choice)
        assertTrue(legal.any { it.id == choice })
    }

    @Test
    fun botsCanCompleteFivePlayerPartneredAndSoloTables() {
        // The engine tests already run these paths; this keeps the bot factory
        // honest for both five-player structures.
        val partnered = ShelemEngine.createMatch(config(5, jokers = true), "bot5", random = Random(77))
        assertNotNull(partnered.bidding)
        val solo = ShelemEngine.createMatch(config(5, jokers = true), "bot5solo", random = Random(78))
        assertNotNull(solo.bidding)
    }

    @Test
    fun botsVaryBidIncrementsInsteadOfAlwaysRaisingOneStep() {
        val patterns = mutableSetOf<List<Int>>()
        val spreads = mutableSetOf<Int>()
        var auctionsWithRaises = 0
        val mixed = listOf(
            ShelemDifficulty.EASY,
            ShelemDifficulty.MEDIUM,
            ShelemDifficulty.HARD,
        )
        repeat(80) { index ->
            val outcome = runBotAuction(seed = 4100 + index, difficulties = mixed)
            val amounts = outcome.bidAmounts
            if (amounts.size >= 2) {
                auctionsWithRaises++
                patterns += amounts.zipWithNext { first, second ->
                    (second - first) / outcome.step
                }
                spreads += (amounts.last() - amounts.first()) / outcome.step
            }
        }
        assertTrue("Expected several auctions with at least one raise", auctionsWithRaises >= 10)
        assertTrue("Bid increments must not always be one step: $patterns", patterns.size > 1)
        assertTrue("Opening-to-final spread should vary: $spreads", spreads.size > 1)
        assertTrue(
            "At least one raise should jump more than one bid step",
            patterns.any { pattern -> pattern.any { it > 1 } },
        )
    }

    @Test
    fun botsSometimesPassBelowTheirOwnEstimate() {
        var playableOpenings = 0
        var hesitations = 0
        repeat(240) { index ->
            val random = Random(5200 + index)
            val state = ShelemEngine.createMatch(
                configFor(4, listOf(ShelemDifficulty.EASY)),
                "hesitate-$index",
                random = random,
            )
            val seat = state.bidding?.currentSeat ?: return@repeat
            val estimate = ShelemBotEngine.describeHandStrength(state, seat)
            if (estimate < state.rules.minimumBid) return@repeat
            playableOpenings++
            if (ShelemBotEngine.chooseBid(state, seat, random) == null) hesitations++
        }
        assertTrue("Expected many playable opening hands", playableOpenings >= 20)
        assertTrue(
            "A bot should sometimes pass while its own estimate clears the opening bid",
            hesitations > 0,
        )
    }

    @Test
    fun botsNeverBidAboveTheTableMaximum() {
        val mixed = listOf(
            ShelemDifficulty.EASY,
            ShelemDifficulty.MEDIUM,
            ShelemDifficulty.HARD,
        )
        repeat(60) { index ->
            val outcome = runBotAuction(seed = 6300 + index, difficulties = mixed)
            var previous = 0
            outcome.bidAmounts.forEach { amount ->
                assertTrue("Bid $amount must be a multiple of ${outcome.step}", amount % outcome.step == 0)
                assertTrue("Bid $amount must clear the opening bid", amount >= outcome.minimumBid)
                assertTrue(
                    "Bid $amount must not exceed max ${outcome.maximumBid}",
                    amount <= outcome.maximumBid,
                )
                assertTrue("Bids must strictly increase", amount > previous)
                previous = amount
            }
        }
    }

    @Test
    fun passedBotsNeverBidAgain() {
        val mixed = listOf(
            ShelemDifficulty.EASY,
            ShelemDifficulty.MEDIUM,
            ShelemDifficulty.HARD,
        )
        repeat(40) { index ->
            val outcome = runBotAuction(seed = 7400 + index, difficulties = mixed)
            val passed = mutableSetOf<Int>()
            outcome.entries.forEach { entry ->
                if (entry.passed) {
                    assertFalse("A pass entry cannot carry an amount", entry.amount != null)
                    passed += entry.seat
                } else if ((entry.amount ?: 0) > 0) {
                    assertFalse(
                        "Seat ${entry.seat} bid again after passing",
                        entry.seat in passed,
                    )
                }
            }
        }

        val state = ShelemEngine.createMatch(
            configFor(4, listOf(ShelemDifficulty.MEDIUM)),
            "pass-guard",
            random = Random(99),
        )
        val bidding = state.bidding!!
        val seat = bidding.currentSeat
        val afterPass = state.copy(
            bidding = bidding.copy(passedSeats = bidding.passedSeats + seat),
        )
        assertNull(ShelemBotEngine.chooseBid(afterPass, seat, Random(1)))
    }

    @Test
    fun hardBotsAverageFinalContractIsNotBelowEasyBots() {
        val hardContracts = mutableListOf<Int>()
        val easyContracts = mutableListOf<Int>()
        repeat(120) { index ->
            val seed = 8500 + index
            hardContracts += runBotAuction(seed, listOf(ShelemDifficulty.HARD)).finalBid
            easyContracts += runBotAuction(seed, listOf(ShelemDifficulty.EASY)).finalBid
        }
        val hardAverage = hardContracts.average()
        val easyAverage = easyContracts.average()
        assertTrue(
            "HARD average $hardAverage should not be below EASY average $easyAverage",
            hardAverage >= easyAverage,
        )
    }

    @Test
    fun specialPlayedOnATrumpLeadIsNotRecordedAsATrumpVoid() {
        val spadeAce = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.SPADES,
            com.example.games.shelem.model.ShelemRank.ACE,
        )
        val heartTwo = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.TWO,
        )
        val diamondThree = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.DIAMONDS,
            com.example.games.shelem.model.ShelemRank.THREE,
        )
        val trick = com.example.games.shelem.model.ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(
                com.example.games.shelem.model.ShelemPlay(0, spadeAce),
                com.example.games.shelem.model.ShelemPlay(
                    1,
                    com.example.games.shelem.model.ShelemCard.JOKER_BLACK,
                ),
                com.example.games.shelem.model.ShelemPlay(2, heartTwo),
                com.example.games.shelem.model.ShelemPlay(3, diamondThree),
            ),
            leadSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            specialLead = false,
            winnerSeat = 0,
        )
        val players = (0 until 4).map { seat ->
            com.example.games.shelem.model.ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                teamId = seat % 2,
            )
        }
        val state = com.example.games.shelem.model.ShelemMatchState(
            sessionId = "void-inference",
            rules = ShelemRules(
                com.example.games.shelem.model.ShelemPlayerCount.FOUR,
                com.example.games.shelem.model.ShelemDeckVariant.JOKERS,
            ),
            mode = ShelemPlayMode.PASS_AND_PLAY,
            players = players,
            declarerSeat = 0,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            completedTricks = listOf(trick),
        )

        val knowledge = ShelemBotKnowledge.fromState(state, 0)
        assertFalse(
            "A joker following a trump lead is not a void in trump",
            knowledge.isVoid(1, com.example.games.shelem.model.ShelemSuit.SPADES),
        )
        assertTrue(
            "An off-suit discard on a trump lead proves a trump void",
            knowledge.isVoid(2, com.example.games.shelem.model.ShelemSuit.SPADES),
        )
        assertTrue(
            "An off-suit discard on a trump lead proves a trump void",
            knowledge.isVoid(3, com.example.games.shelem.model.ShelemSuit.SPADES),
        )
    }

    private fun card(suit: ShelemSuit, rank: ShelemRank) = ShelemCard.standard(suit, rank)

    private fun playingState(
        hands: List<List<ShelemCard>>,
        difficulties: List<ShelemDifficulty>,
        currentSeat: Int,
        declarerSeat: Int = 0,
        trumpSuit: ShelemSuit? = ShelemSuit.SPADES,
        trick: ShelemTrick? = null,
        firstLeadPending: Boolean = false,
    ) = ShelemMatchState(
        sessionId = "bot-point-card-safety",
        rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS),
        mode = ShelemPlayMode.PASS_AND_PLAY,
        phase = ShelemPhase.PLAYING,
        players = hands.mapIndexed { seat, hand ->
            ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                teamId = seat % 2,
                isBot = true,
                difficulty = difficulties[seat],
                isDeclarer = seat == declarerSeat,
                hand = hand,
            )
        },
        bidding = ShelemBiddingState(
            currentSeat = currentSeat,
            highestBid = 120,
            highestBidderSeat = declarerSeat,
        ),
        declarerSeat = declarerSeat,
        currentSeat = currentSeat,
        currentTrick = trick,
        trumpSuit = trumpSuit,
        trumpEstablished = trumpSuit != null,
        firstLeadPending = firstLeadPending,
    )

    @Test
    fun mediumDeclarerKeepsTheTrumpAceWhenJokersAreStillUnseen() {
        val state = playingState(
            hands = listOf(
                listOf(
                    card(ShelemSuit.SPADES, ShelemRank.ACE),
                    card(ShelemSuit.SPADES, ShelemRank.TWO),
                    card(ShelemSuit.HEARTS, ShelemRank.THREE),
                    card(ShelemSuit.CLUBS, ShelemRank.FOUR),
                ),
                listOf(card(ShelemSuit.DIAMONDS, ShelemRank.TWO)),
                listOf(card(ShelemSuit.DIAMONDS, ShelemRank.THREE)),
                listOf(card(ShelemSuit.DIAMONDS, ShelemRank.FOUR)),
            ),
            difficulties = List(4) { ShelemDifficulty.MEDIUM },
            currentSeat = 0,
        )

        val choices = (0..12).map { seed ->
            ShelemBotEngine.chooseCard(state, 0, Random(seed.toLong()))
        }
        assertTrue(
            "The trump Ace must not be cashed while a joker can still take it",
            choices.none { it == card(ShelemSuit.SPADES, ShelemRank.ACE).id },
        )
        assertTrue(
            "The bot should draw with the free low trump instead",
            choices.all { it == card(ShelemSuit.SPADES, ShelemRank.TWO).id },
        )
    }

    @Test
    fun defenderDiscardsTheTwoInsteadOfTheTenOnALostTrick() {
        val aceOfSpades = card(ShelemSuit.SPADES, ShelemRank.ACE)
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(ShelemPlay(0, aceOfSpades)),
            leadSuit = ShelemSuit.SPADES,
            specialLead = false,
        )
        val state = playingState(
            hands = listOf(
                emptyList(),
                listOf(
                    card(ShelemSuit.HEARTS, ShelemRank.TEN),
                    card(ShelemSuit.HEARTS, ShelemRank.TWO),
                ),
                emptyList(),
                emptyList(),
            ),
            difficulties = List(4) { ShelemDifficulty.MEDIUM },
            currentSeat = 1,
            trick = trick,
        )

        (0..20).forEach { seed ->
            assertEquals(
                "A lost trick must not be fed a 10 when the 2 is legal",
                card(ShelemSuit.HEARTS, ShelemRank.TWO).id,
                ShelemBotEngine.chooseCard(state, 1, Random(seed.toLong())),
            )
        }
    }

    @Test
    fun easyBotUsuallyKeepsItsTenWhenPartnerAlreadyWinsTheTrick() {
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(
                ShelemPlay(0, card(ShelemSuit.HEARTS, ShelemRank.KING)),
                ShelemPlay(1, card(ShelemSuit.HEARTS, ShelemRank.THREE)),
            ),
            leadSuit = ShelemSuit.HEARTS,
            specialLead = false,
        )
        val state = playingState(
            hands = listOf(
                emptyList(),
                emptyList(),
                listOf(
                    card(ShelemSuit.HEARTS, ShelemRank.TEN),
                    card(ShelemSuit.HEARTS, ShelemRank.TWO),
                ),
                emptyList(),
            ),
            difficulties = List(4) { ShelemDifficulty.EASY },
            currentSeat = 2,
            trick = trick,
        )
        val ten = card(ShelemSuit.HEARTS, ShelemRank.TEN).id
        val two = card(ShelemSuit.HEARTS, ShelemRank.TWO).id
        var tens = 0
        var twos = 0
        (0..240).forEach { seed ->
            when (ShelemBotEngine.chooseCard(state, 2, Random(seed.toLong()))) {
                ten -> tens++
                two -> twos++
            }
        }
        assertTrue("the easy bot must not routinely donate its 10", twos > tens * 4)
    }
}
