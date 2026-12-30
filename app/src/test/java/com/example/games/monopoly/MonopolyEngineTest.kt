package com.example.games.monopoly

import com.example.games.monopoly.engine.MonopolyDisconnectSupport
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.engine.MonopolySmartBotEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyDebtState
import com.example.games.monopoly.model.MonopolyMatchConfig
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyStateCodec
import com.example.games.monopoly.model.MonopolyTransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic unit test suite for Monopoly Classic (Atlantic City) engine,
 * rules toggles, auctions, even building, trading, debt/bankruptcy, Smart Bot, and codec.
 */
class MonopolyEngineTest {

    private fun twoPlayerSeats() = listOf(
        MonopolySeatSpec("p1", "Aria"),
        MonopolySeatSpec("p2", "Bram"),
    )

    private fun threePlayerSeats() = listOf(
        MonopolySeatSpec("p1", "Aria"),
        MonopolySeatSpec("p2", "Bram"),
        MonopolySeatSpec("p3", "Cyrus"),
    )

    @Test
    fun `Classic Atlantic City board has 40 spaces, 28 buyable deeds, 16 Chance and 16 Community Chest cards`() {
        assertEquals(40, MonopolyBoardData.spaces.size)
        assertEquals((0..39).toList(), MonopolyBoardData.spaces.map { it.index })
        assertEquals(28, MonopolyBoardData.spaces.count { it.isBuyable })
        assertEquals(16, MonopolyBoardData.chanceCards.size)
        assertEquals(16, MonopolyBoardData.communityChestCards.size)
        assertEquals("GO", MonopolyBoardData.space(0).nameEn)
        assertEquals("Mediterranean Ave", MonopolyBoardData.space(1).nameEn)
        assertEquals("Park Place", MonopolyBoardData.space(37).nameEn)
        assertEquals("Boardwalk", MonopolyBoardData.space(39).nameEn)
        assertEquals(400, MonopolyBoardData.space(39).price)
    }

    @Test
    fun `Passing GO pays 200 and Double GO toggle pays 400 on exact landing`() {
        // Default OFF: exact landing on GO pays $200
        var offState = MonopolyEngine.createMatch(
            seats = twoPlayerSeats(),
            config = MonopolyMatchConfig(doubleGoBonusEnabled = false),
            seed = 1L,
        )
        offState = offState.copy(
            players = offState.players.mapIndexed { idx, p -> if (idx == 0) p.copy(position = 35) else p },
        )
        val landedOff = MonopolyEngine.rollDice(offState, "p1", forcedDie1 = 2, forcedDie2 = 3)
        assertEquals(0, landedOff.playerById("p1")!!.position)
        assertEquals(1700, landedOff.playerById("p1")!!.cash)

        // Toggle ON: exact landing on GO pays $400
        var onState = MonopolyEngine.createMatch(
            seats = twoPlayerSeats(),
            config = MonopolyMatchConfig(doubleGoBonusEnabled = true),
            seed = 1L,
        )
        onState = onState.copy(
            players = onState.players.mapIndexed { idx, p -> if (idx == 0) p.copy(position = 35) else p },
        )
        val landedOn = MonopolyEngine.rollDice(onState, "p1", forcedDie1 = 2, forcedDie2 = 3)
        assertEquals(0, landedOn.playerById("p1")!!.position)
        assertEquals(1900, landedOn.playerById("p1")!!.cash)
    }

    @Test
    fun `Three consecutive doubles sends active player directly to Jail`() {
        var state = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 2L)
        // Double 1 -> land on 6 (Oriental Ave, buy or decline - turn off auctions for clean roll test)
        state = state.copy(config = state.config.copy(auctionsEnabled = false))
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 3, forcedDie2 = 3)
        state = MonopolyEngine.declineCurrentProperty(state, "p1")
        assertEquals(MonopolyPhase.ROLL_DICE, state.phaseEnum())
        assertEquals(1, state.consecutiveDoubles)

        // Double 2 -> land on 12 (Electric Company)
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 3, forcedDie2 = 3)
        state = MonopolyEngine.declineCurrentProperty(state, "p1")
        assertEquals(MonopolyPhase.ROLL_DICE, state.phaseEnum())
        assertEquals(2, state.consecutiveDoubles)

        // Double 3 -> straight to Jail (space 10)
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 2, forcedDie2 = 2)
        val p1 = state.playerById("p1")!!
        assertTrue(p1.inJail)
        assertEquals(10, p1.position)
        assertEquals(MonopolyPhase.MANAGE_TURN, state.phaseEnum())
    }

    @Test
    fun `Jail bail, card escape, and third failed roll release work deterministically`() {
        var state = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 3L)
        state = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(inJail = true, position = 10, jailTurns = 0, getOutOfJailCards = 1) else p
            },
        )
        val afterCard = MonopolyEngine.useJailCard(state, "p1")
        assertFalse(afterCard.playerById("p1")!!.inJail)
        assertEquals(0, afterCard.playerById("p1")!!.getOutOfJailCards)

        val afterBail = MonopolyEngine.payJailBail(state, "p1")
        assertFalse(afterBail.playerById("p1")!!.inJail)
        assertEquals(1450, afterBail.playerById("p1")!!.cash)

        // Third failed roll forces $50 bail and moves player
        val thirdTurnJail = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(inJail = true, position = 10, jailTurns = 2, getOutOfJailCards = 0) else p
            },
        )
        val released = MonopolyEngine.rollDice(thirdTurnJail, "p1", forcedDie1 = 1, forcedDie2 = 3)
        assertFalse(released.playerById("p1")!!.inJail)
        assertEquals(14, released.playerById("p1")!!.position)
        assertEquals(1450, released.playerById("p1")!!.cash)
    }

    @Test
    fun `Free Parking tax jackpot toggle collects taxes and awards pot on landing`() {
        var state = MonopolyEngine.createMatch(
            seats = twoPlayerSeats(),
            config = MonopolyMatchConfig(freeParkingJackpotEnabled = true),
            seed = 4L,
        )
        // Land on Income Tax (space 4) -> pays $200 into Free Parking pot
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 1, forcedDie2 = 3)
        assertEquals(1300, state.playerById("p1")!!.cash)
        assertEquals(200, state.freeParkingPot)

        // Move p1 to 15 and roll 5 -> lands on Free Parking (20) and collects $200 pot
        state = state.copy(
            phase = MonopolyPhase.ROLL_DICE.name,
            players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(position = 15) else p },
        )
        val collected = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 2, forcedDie2 = 3)
        assertEquals(20, collected.playerById("p1")!!.position)
        assertEquals(1500, collected.playerById("p1")!!.cash)
        assertEquals(0, collected.freeParkingPot)
    }

    @Test
    fun `Declining unowned deed triggers official live auction and awards highest bidder`() {
        var state = MonopolyEngine.createMatch(
            seats = threePlayerSeats(),
            config = MonopolyMatchConfig(auctionsEnabled = true),
            seed = 5L,
        )
        // p1 rolls 3 -> Baltic Ave (index 3, price $60)
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 1, forcedDie2 = 2)
        assertEquals(MonopolyPhase.RESOLVE_SPACE, state.phaseEnum())

        state = MonopolyEngine.declineCurrentProperty(state, "p1")
        assertEquals(MonopolyPhase.AUCTION, state.phaseEnum())
        val auction = state.activeAuction
        assertNotNull(auction)
        assertEquals(3, auction!!.spaceIndex)

        // First bidder bids $40, second bids $55, third passes, first passes -> second wins for $55
        val b1 = auction.currentTurnBidderId!!
        state = MonopolyEngine.placeAuctionBid(state, b1, 40)
        val b2 = state.activeAuction!!.currentTurnBidderId!!
        state = MonopolyEngine.placeAuctionBid(state, b2, 55)
        val b3 = state.activeAuction!!.currentTurnBidderId!!
        state = MonopolyEngine.passAuction(state, b3)
        state = MonopolyEngine.passAuction(state, b1)

        assertNull(state.activeAuction)
        assertEquals(b2, state.properties[3]?.ownerId)
        assertEquals(1445, state.playerById(b2)!!.cash)
        assertEquals(1, state.playerById(b2)!!.auctionsWon)
    }

    @Test
    fun `Rent scales for full color sets, railroads, utilities, and even house-hotel construction respects bank supply`() {
        var state = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 6L)
        // Give p1 Dark Blue monopoly (37 Park Place & 39 Boardwalk)
        val props = state.properties.toMutableMap()
        props[37] = props[37]!!.copy(ownerId = "p1")
        props[39] = props[39]!!.copy(ownerId = "p1")
        // Give p1 3 railroads (5, 15, 25) and 2 utilities (12, 28)
        props[5] = props[5]!!.copy(ownerId = "p1")
        props[15] = props[15]!!.copy(ownerId = "p1")
        props[25] = props[25]!!.copy(ownerId = "p1")
        props[12] = props[12]!!.copy(ownerId = "p1")
        props[28] = props[28]!!.copy(ownerId = "p1")
        state = state.copy(
            properties = props,
            players = state.players.map { if (it.id == "p1") it.copy(cash = 3000) else it },
        )

        // Unimproved full set doubles base rent: Boardwalk base $50 -> $100
        assertEquals(100, MonopolyEngine.calculateRent(state, 39, diceTotal = 7))
        // 3 railroads -> $100
        assertEquals(100, MonopolyEngine.calculateRent(state, 5, diceTotal = 7))
        // 2 utilities -> 10x dice
        assertEquals(80, MonopolyEngine.calculateRent(state, 12, diceTotal = 8))

        // Even building: build 1 on Boardwalk (39), then cannot build 2nd on 39 until 37 also has 1
        state = MonopolyEngine.buildHouse(state, "p1", 39)
        assertEquals(1, state.properties[39]!!.buildingLevel)
        assertFalse(MonopolyEngine.canBuildHouse(state, "p1", 39))
        assertTrue(MonopolyEngine.canBuildHouse(state, "p1", 37))

        // Build evenly up to Hotel (level 5) on both
        state = MonopolyEngine.buildHouse(state, "p1", 37) // 1,1
        state = MonopolyEngine.buildHouse(state, "p1", 39) // 1,2
        state = MonopolyEngine.buildHouse(state, "p1", 37) // 2,2
        state = MonopolyEngine.buildHouse(state, "p1", 39) // 2,3
        state = MonopolyEngine.buildHouse(state, "p1", 37) // 3,3
        state = MonopolyEngine.buildHouse(state, "p1", 39) // 3,4
        state = MonopolyEngine.buildHouse(state, "p1", 37) // 4,4 -> 8 houses taken from bank (24 left)
        assertEquals(24, state.bankHousesRemaining)

        // Upgrade 39 to Hotel -> returns 4 houses to bank (28 left), consumes 1 hotel (11 left)
        state = MonopolyEngine.buildHouse(state, "p1", 39)
        assertEquals(5, state.properties[39]!!.buildingLevel)
        assertEquals(28, state.bankHousesRemaining)
        assertEquals(11, state.bankHotelsRemaining)
        assertEquals(2000, MonopolyEngine.calculateRent(state, 39, diceTotal = 6))
    }

    @Test
    fun `Mortgage, 10 percent unmortgage, and tap-on-board trade swap properties and cash atomically`() {
        var state = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 7L)
        val props = state.properties.toMutableMap()
        props[1] = props[1]!!.copy(ownerId = "p1") // Mediterranean ($60, mortgage $30)
        props[3] = props[3]!!.copy(ownerId = "p2") // Baltic ($60, mortgage $30)
        state = state.copy(properties = props, phase = MonopolyPhase.MANAGE_TURN.name)

        // Mortgage Mediterranean -> +$30
        state = MonopolyEngine.mortgageProperty(state, "p1", 1)
        assertTrue(state.properties[1]!!.mortgaged)
        assertEquals(1530, state.playerById("p1")!!.cash)
        assertEquals(0, MonopolyEngine.calculateRent(state, 1, diceTotal = 6))

        // Unmortgage -> pays $33 (30 + 10%)
        state = MonopolyEngine.unmortgageProperty(state, "p1", 1)
        assertFalse(state.properties[1]!!.mortgaged)
        assertEquals(1497, state.playerById("p1")!!.cash)

        // Trade: p1 gives $100 to p2 for Baltic Ave (3)
        state = MonopolyEngine.proposeTrade(
            state = state,
            fromPlayerId = "p1",
            toPlayerId = "p2",
            offerSpaces = emptyList(),
            requestSpaces = listOf(3),
            offerCash = 100,
            requestCash = 0,
            offerJailCards = 0,
            requestJailCards = 0,
        )
        assertNotNull(state.pendingTrade)
        state = MonopolyEngine.respondToTrade(state, "p2", accept = true)
        assertNull(state.pendingTrade)
        assertEquals("p1", state.properties[3]!!.ownerId)
        assertEquals(1397, state.playerById("p1")!!.cash)
        assertEquals(1600, state.playerById("p2")!!.cash)
        assertTrue(MonopolyEngine.ownsFullColorGroup(state, "p1", MonopolyColorGroup.BROWN))
    }

    @Test
    fun `Debt recovery and bankruptcy transfer assets to creditor and end 2-player match`() {
        var state = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 8L)
        val props = state.properties.toMutableMap()
        props[37] = props[37]!!.copy(ownerId = "p2")
        props[39] = props[39]!!.copy(ownerId = "p2", buildingLevel = 5) // Boardwalk Hotel ($2000 rent)
        props[1] = props[1]!!.copy(ownerId = "p1")
        state = state.copy(
            properties = props,
            players = state.players.map {
                if (it.id == "p1") it.copy(position = 35, cash = 100) else it
            },
        )
        // p1 rolls 4 -> lands on Boardwalk Hotel, owes $2000
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 1, forcedDie2 = 3)
        assertEquals(MonopolyPhase.DEBT_RECOVERY, state.phaseEnum())
        assertEquals(2000, state.pendingDebt?.amount)

        // p1 declares bankruptcy -> p2 receives p1's cash & Mediterranean Ave and wins
        state = MonopolyEngine.declareBankruptcy(state, "p1")
        assertEquals(MonopolyPhase.GAME_OVER, state.phaseEnum())
        assertEquals("p2", state.winnerId)
        assertTrue(state.playerById("p1")!!.bankrupt)
        assertEquals("p2", state.properties[1]!!.ownerId)
    }

    @Test
    fun `Smart Bot loop progresses cleanly across 30 turns and Moshi + Firestore codec roundtrips`() {
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("b1", "Bot 1", isBot = true),
                MonopolySeatSpec("b2", "Bot 2", isBot = true),
                MonopolySeatSpec("b3", "Bot 3", isBot = true),
            ),
            seed = 2026L,
        )
        var steps = 0
        while (state.phaseEnum() != MonopolyPhase.GAME_OVER && steps < 180) {
            val action = MonopolySmartBotEngine.nextAction(state)
                ?: error("Smart Bot stalled in phase=${state.phase} round=${state.roundNumber}")
            state = MonopolySmartBotEngine.applyAction(state, action)
            steps++
        }
        assertTrue("Expected bot match to advance rounds", state.roundNumber >= 3 || state.phaseEnum() == MonopolyPhase.GAME_OVER)

        // Moshi JSON + Firestore map roundtrip
        val json = MonopolyStateCodec.toJson(state)
        val decoded = MonopolyStateCodec.fromJson(json)
        assertNotNull(decoded)
        assertEquals(state.matchId, decoded!!.matchId)
        assertEquals(state.revision, decoded.revision)
        assertEquals(state.players.size, decoded.players.size)

        val fsMap = MonopolyStateCodec.toFirestoreBoardState(state)
        val fromFs = MonopolyStateCodec.fromFirestoreBoardState(fsMap)
        assertNotNull(fromFs)
        assertEquals(state.roundNumber, fromFs!!.roundNumber)
    }

    @Test
    fun `Disconnect support enforces 90 second grace window before bot takeover and seamless reclaim`() {
        val state = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 9L)
        val map = MonopolyDisconnectSupport.markDisconnected(emptyMap(), "p2", nowMs = 1_000L)
        assertEquals(90, MonopolyDisconnectSupport.remainingGraceSeconds(map["p2"]!!, nowMs = 1_000L))

        val (stillHuman, _) = MonopolyDisconnectSupport.evaluateTimeouts(state, map, nowMs = 89_000L)
        assertFalse(stillHuman.playerById("p2")!!.disconnectedBotTakeover)

        val (takenOver, mapAfter) = MonopolyDisconnectSupport.evaluateTimeouts(state, map, nowMs = 91_000L)
        assertTrue(takenOver.playerById("p2")!!.disconnectedBotTakeover)

        val (reclaimed, mapCleared) = MonopolyDisconnectSupport.markReconnected(takenOver, mapAfter, "p2")
        assertFalse(reclaimed.playerById("p2")!!.disconnectedBotTakeover)
        assertTrue(mapCleared.isEmpty())
    }

    @Test
    fun `PayEach bankruptcy returns jail cards, liquidates estate across remaining creditors, and emits FEE_SETTLEMENT`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 42L)
        val prop1 = base.properties.getValue(1).copy(ownerId = "p1", buildingLevel = 1, mortgaged = false)
        val state = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            chanceDeck = base.chanceDeck.filterNot { it == "ch_jail_free" },
            communityChestDeck = base.communityChestDeck.filterNot { it == "cc_jail_free" },
            properties = base.properties + (1 to prop1),
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(
                        cash = 35,
                        getOutOfJailCards = 1,
                        jailCardDecks = listOf(MonopolyCardDeck.CHANCE.name),
                    )
                    "p2" -> p.copy(cash = 100)
                    else -> p.copy(cash = 100)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = null,
                amount = 100,
                reasonEn = "Chairman of the Board ($50 each)",
                reasonFa = "رئیس هیئت مدیره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                payEachOtherAmount = 50,
                isRentDebt = false,
            ),
        )

        val afterBankrupt = MonopolyEngine.declareBankruptcy(state, "p1")
        // Jail card returns to its origin deck (Chance) instead of being lost.
        assertTrue("ch_jail_free" in afterBankrupt.chanceDeck)
        assertEquals(0, afterBankrupt.playerById("p1")!!.getOutOfJailCards)

        // Cash ($35) + half-value of 1 house ($25) = $60 proceeds split pro-rata across owed creditors: p2 gets $30 ($20 still owed), p3 gets $30 ($20 still owed).
        // Remaining estate property (space 1) goes to bank auction for surviving players (p2, p3).
        assertEquals(130, afterBankrupt.playerById("p2")!!.cash)
        assertEquals(130, afterBankrupt.playerById("p3")!!.cash)
        assertEquals(MonopolyPhase.AUCTION, afterBankrupt.phaseEnum())
        assertEquals(1, afterBankrupt.activeAuction?.spaceIndex)

        // Complete auction in bidder turn order (p2 -> p3 -> p2 pass) so proceeds (bid $40 by p3) settle
        // the remaining PayEach balances ($20 to p2 -> $150; $20 back to p3 -> $130 - $40 + $20 = $110).
        val firstBidder = afterBankrupt.activeAuction!!.currentTurnBidderId!!
        assertEquals("p2", firstBidder)
        val bid1 = MonopolyEngine.placeAuctionBid(afterBankrupt, "p2", 20)
        val bid2 = MonopolyEngine.placeAuctionBid(bid1, "p3", 40)
        val settled = MonopolyEngine.passAuction(bid2, "p2")
        assertEquals(150, settled.playerById("p2")!!.cash)
        assertEquals(110, settled.playerById("p3")!!.cash)
        assertEquals("p3", settled.properties.getValue(1).ownerId)
        assertEquals(0, settled.playerById("p2")!!.rentCollected)
        assertEquals(0, settled.playerById("p3")!!.rentCollected)
        assertTrue(
            "Expected FEE_SETTLEMENT ledger entries for PayEach distribution",
            settled.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT },
        )
    }

    @Test
    fun `Non-rent CollectFromEach settlement uses FEE_SETTLEMENT and does not inflate rentCollected`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 99L)
        val state = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 100, rentCollected = 0)
                    "p2" -> p.copy(cash = 80, rentCollected = 0)
                    else -> p.copy(cash = 80, rentCollected = 0)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p2",
                creditorId = "p1",
                amount = 50,
                reasonEn = "Grand Opera Opening ($50)",
                reasonFa = "افتتاحیه اپرا",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                isRentDebt = false,
            ),
        )
        val settled = MonopolyEngine.settlePendingDebt(state, "p2")
        assertEquals(150, settled.playerById("p1")!!.cash)
        assertEquals(30, settled.playerById("p2")!!.cash)
        assertEquals("Non-rent debt must not inflate rentCollected", 0, settled.playerById("p1")!!.rentCollected)
        assertTrue(
            "Non-rent debt must emit FEE_SETTLEMENT transaction",
            settled.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT },
        )
        assertFalse(
            "Non-rent debt must not emit TRADE transaction",
            settled.transactions.any { it.kindEnum() == MonopolyTransactionKind.TRADE },
        )
    }
}
