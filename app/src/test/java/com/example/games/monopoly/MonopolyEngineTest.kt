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

    @Test
    fun `Immediate PayEach and CollectFromEach cards emit FEE_SETTLEMENT without inflating rentCollected`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 101L)
        // Put p1 at position 4 (rolling 3 lands on space 7 = Chance) with ch_chairman on top of chanceDeck.
        val payEachState = base.copy(
            phase = MonopolyPhase.ROLL_DICE.name,
            activePlayerIndex = 0,
            chanceDeck = listOf("ch_chairman") + base.chanceDeck.filterNot { it == "ch_chairman" },
            players = base.players.map { p -> p.copy(position = 4, cash = 200, rentCollected = 0) },
        )
        val afterPayEach = MonopolyEngine.rollDice(payEachState, "p1", forcedDie1 = 1, forcedDie2 = 2)
        assertEquals(100, afterPayEach.playerById("p1")!!.cash)
        assertEquals(250, afterPayEach.playerById("p2")!!.cash)
        assertEquals(250, afterPayEach.playerById("p3")!!.cash)
        assertTrue(afterPayEach.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 100 })
        assertTrue(afterPayEach.players.all { it.rentCollected == 0 })

        // Put p1 at position 0 (rolling 2 lands on space 2 = Community Chest) with cc_birthday ($10 each) on top.
        val collectState = base.copy(
            phase = MonopolyPhase.ROLL_DICE.name,
            activePlayerIndex = 0,
            communityChestDeck = listOf("cc_birthday") + base.communityChestDeck.filterNot { it == "cc_birthday" },
            players = base.players.map { p -> p.copy(position = 0, cash = 100, rentCollected = 0) },
        )
        val afterCollect = MonopolyEngine.rollDice(collectState, "p1", forcedDie1 = 1, forcedDie2 = 1)
        assertEquals(120, afterCollect.playerById("p1")!!.cash)
        assertEquals(90, afterCollect.playerById("p2")!!.cash)
        assertEquals(90, afterCollect.playerById("p3")!!.cash)
        assertTrue(afterCollect.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 20 })
        assertTrue(afterCollect.players.all { it.rentCollected == 0 })
    }

    @Test
    fun `PayEach settlePendingDebt cash branch and queued CollectFromEach auto-pay emit FEE_SETTLEMENT`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 102L)
        val payEachDebtState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 120, rentCollected = 0)
                    else -> p.copy(cash = 100, rentCollected = 0)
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
        val settledPayEach = MonopolyEngine.settlePendingDebt(payEachDebtState, "p1")
        assertEquals(20, settledPayEach.playerById("p1")!!.cash)
        assertEquals(150, settledPayEach.playerById("p2")!!.cash)
        assertEquals(150, settledPayEach.playerById("p3")!!.cash)
        assertTrue(settledPayEach.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 100 })
        assertTrue(settledPayEach.players.all { it.rentCollected == 0 })

        // Queued CollectFromEach: p2 settles $50 to p1, triggering advanceCollectFromEachQueue auto-payment by p3 ($50 to p1).
        val queuedCollectState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 100, rentCollected = 0)
                    "p2" -> p.copy(cash = 60, rentCollected = 0)
                    else -> p.copy(cash = 70, rentCollected = 0)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p2",
                creditorId = "p1",
                amount = 50,
                reasonEn = "Birthday Gala",
                reasonFa = "جشن تولد",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                remainingCollectDebtorIds = listOf("p3"),
                isRentDebt = false,
            ),
        )
        val afterQueue = MonopolyEngine.settlePendingDebt(queuedCollectState, "p2")
        assertEquals(200, afterQueue.playerById("p1")!!.cash)
        assertEquals(10, afterQueue.playerById("p2")!!.cash)
        assertEquals(20, afterQueue.playerById("p3")!!.cash)
        assertEquals(0, afterQueue.playerById("p1")!!.rentCollected)
        assertEquals(
            "Both settled debt and auto-collected queued debtor must emit FEE_SETTLEMENT",
            2,
            afterQueue.transactions.count { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 50 },
        )
    }

    @Test
    fun `Multi-property PayEach bankruptcy chains auctions and settles remaining creditor balances`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 103L)
        val prop1 = base.properties.getValue(1).copy(ownerId = "p1", buildingLevel = 0, mortgaged = false)
        val prop3 = base.properties.getValue(3).copy(ownerId = "p1", buildingLevel = 0, mortgaged = false)
        val state = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            properties = base.properties + (1 to prop1) + (3 to prop3),
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 20)
                    else -> p.copy(cash = 200)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = null,
                amount = 100,
                reasonEn = "Chairman ($50 each)",
                reasonFa = "رئیس هیئت مدیره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                payEachOtherAmount = 50,
                isRentDebt = false,
            ),
        )
        val auction1 = MonopolyEngine.declareBankruptcy(state, "p1")
        // Initial $20 cash splits $10/$10 -> p2=$210 (owed $40), p3=$210 (owed $40). Auction 1 starts for space 1.
        assertEquals(MonopolyPhase.AUCTION, auction1.phaseEnum())
        assertEquals(1, auction1.activeAuction?.spaceIndex)
        val a1Bid = MonopolyEngine.placeAuctionBid(auction1, "p2", 40)
        val auction2 = MonopolyEngine.passAuction(a1Bid, "p3")
        // Auction 1 ($40) splits $20/$20 -> p2=$210-40+20=$190 (owed $20), p3=$210+20=$230 (owed $20). Auction 2 starts for space 3!
        assertEquals(MonopolyPhase.AUCTION, auction2.phaseEnum())
        assertEquals(3, auction2.activeAuction?.spaceIndex)
        val a2WinnerId = auction2.activeAuction!!.currentTurnBidderId!!
        val a2Bid1 = MonopolyEngine.placeAuctionBid(auction2, a2WinnerId, 40)
        val otherBidder = a2Bid1.activeAuction!!.currentTurnBidderId!!
        val finished = MonopolyEngine.passAuction(a2Bid1, otherBidder)
        assertNull(finished.activeAuction)
        assertTrue(finished.playerById("p1")!!.bankrupt)
        assertEquals("p2", finished.properties.getValue(1).ownerId)
        assertEquals(a2WinnerId, finished.properties.getValue(3).ownerId)
        // Auction 2 ($40) splits remaining $20/$20: winner pays $40 and receives $20 (net -20), other receives +20.
        val expectedP2Cash = if (a2WinnerId == "p2") 170 else 210
        val expectedP3Cash = if (a2WinnerId == "p3") 210 else 250
        assertEquals(expectedP2Cash, finished.playerById("p2")!!.cash)
        assertEquals(expectedP3Cash, finished.playerById("p3")!!.cash)
        assertEquals(0, finished.playerById("p2")!!.rentCollected)
        assertEquals(0, finished.playerById("p3")!!.rentCollected)
        val feeAmounts = finished.transactions
            .filter { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT }
            .map { it.amount }
        assertEquals(listOf(20, 40, 40), feeAmounts)
    }

    @Test
    fun `Real rent debt preserves rentCollected while non-rent creditor bankruptcy emits FEE_SETTLEMENT and transfers jail cards`() {
        val base = MonopolyEngine.createMatch(seats = threePlayerSeats(), seed = 104L)
        // 1. Real rent debt (isRentDebt = true) increments creditor rentCollected and emits RENT transaction.
        val rentDebtState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 100, rentCollected = 0)
                    "p2" -> p.copy(cash = 100, rentCollected = 0)
                    else -> p.copy(cash = 100, rentCollected = 0)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = "p2",
                amount = 60,
                reasonEn = "Rent on Park Place",
                reasonFa = "اجاره پارک پلیس",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                isRentDebt = true,
            ),
        )
        val settledRent = MonopolyEngine.settlePendingDebt(rentDebtState, "p1")
        assertEquals(60, settledRent.playerById("p2")!!.rentCollected)
        assertEquals(160, settledRent.playerById("p2")!!.cash)
        assertFalse(settledRent.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT })

        // 2. Non-rent bankruptcy to creditor (isRentDebt = false): emits FEE_SETTLEMENT, transfers jail card to creditor, does not inflate rentCollected.
        val nonRentCreditorBankrupt = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            communityChestDeck = base.communityChestDeck.filterNot { it == "cc_jail_free" },
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 30, getOutOfJailCards = 1, jailCardDecks = listOf(MonopolyCardDeck.COMMUNITY_CHEST.name))
                    "p2" -> p.copy(cash = 100, rentCollected = 0, getOutOfJailCards = 0)
                    else -> p.copy(cash = 100)
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = "p2",
                amount = 80,
                reasonEn = "Birthday Gala",
                reasonFa = "جشن تولد",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                isRentDebt = false,
            ),
        )
        val afterCreditorBankrupt = MonopolyEngine.declareBankruptcy(nonRentCreditorBankrupt, "p1")
        assertEquals(130, afterCreditorBankrupt.playerById("p2")!!.cash)
        assertEquals(0, afterCreditorBankrupt.playerById("p2")!!.rentCollected)
        assertEquals(1, afterCreditorBankrupt.playerById("p2")!!.getOutOfJailCards)
        assertEquals(listOf(MonopolyCardDeck.COMMUNITY_CHEST.name), afterCreditorBankrupt.playerById("p2")!!.jailCardDecks)
        assertTrue(afterCreditorBankrupt.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 30 })

        // 3. Bank bankruptcy returns Community Chest jail card back to communityChestDeck and logs FEE_SETTLEMENT.
        val bankBankruptState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            communityChestDeck = base.communityChestDeck.filterNot { it == "cc_jail_free" },
            players = base.players.map { p ->
                if (p.id == "p1") {
                    p.copy(cash = 10, getOutOfJailCards = 1, jailCardDecks = listOf(MonopolyCardDeck.COMMUNITY_CHEST.name))
                } else {
                    p
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = null,
                amount = 200,
                reasonEn = "Income Tax",
                reasonFa = "مالیات بر درآمد",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                isRentDebt = false,
            ),
        )
        val afterBankBankrupt = MonopolyEngine.declareBankruptcy(bankBankruptState, "p1")
        assertTrue("Community Chest jail card must return to communityChestDeck on bank bankruptcy", "cc_jail_free" in afterBankBankrupt.communityChestDeck)
        assertEquals(0, afterBankBankrupt.playerById("p1")!!.getOutOfJailCards)
        assertTrue(afterBankBankrupt.playerById("p1")!!.jailCardDecks.isEmpty())
        assertTrue(afterBankBankrupt.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.amount == 10 })
    }

    @Test
    fun `Two-player PayEach bankruptcy transfers all assets and jail cards to sole surviving creditor`() {
        val base = MonopolyEngine.createMatch(seats = twoPlayerSeats(), seed = 105L)
        val prop1 = base.properties.getValue(1).copy(ownerId = "p1", buildingLevel = 1, mortgaged = false)
        val prop3 = base.properties.getValue(3).copy(ownerId = "p1", buildingLevel = 0, mortgaged = true)
        val state = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            communityChestDeck = base.communityChestDeck.filterNot { it == "cc_jail_free" },
            properties = base.properties + (1 to prop1) + (3 to prop3),
            players = base.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(
                        cash = 15,
                        getOutOfJailCards = 1,
                        jailCardDecks = listOf(MonopolyCardDeck.COMMUNITY_CHEST.name),
                    )
                    else -> p.copy(cash = 500, rentCollected = 0, getOutOfJailCards = 0, jailCardDecks = emptyList())
                }
            },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = null,
                amount = 400,
                reasonEn = "Chairman of the Board ($400 each)",
                reasonFa = "رئیس هیئت مدیره",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                payEachOtherAmount = 400,
                isRentDebt = false,
            ),
        )
        val finished = MonopolyEngine.declareBankruptcy(state, "p1")
        // p1 cash ($15) + 1 house on Mediterranean Ave ($50/2 = $25) = $40 liquidatedCash; Baltic Ave mortgage ($30) -> 10% transfer fee = $3.
        assertEquals(MonopolyPhase.GAME_OVER, finished.phaseEnum())
        assertEquals("p2", finished.winnerId)
        assertTrue(finished.playerById("p1")!!.bankrupt)
        assertEquals("p2", finished.properties.getValue(1).ownerId)
        assertEquals(0, finished.properties.getValue(1).buildingLevel)
        assertFalse(finished.properties.getValue(1).mortgaged)
        assertEquals("p2", finished.properties.getValue(3).ownerId)
        assertTrue(finished.properties.getValue(3).mortgaged)
        assertEquals(537, finished.playerById("p2")!!.cash)
        assertEquals(0, finished.playerById("p2")!!.rentCollected)
        assertEquals(1, finished.playerById("p2")!!.getOutOfJailCards)
        assertEquals(listOf(MonopolyCardDeck.COMMUNITY_CHEST.name), finished.playerById("p2")!!.jailCardDecks)
        assertFalse("cc_jail_free" in finished.communityChestDeck)
        val feeEntries = finished.transactions.filter { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT }
        assertTrue("Expected $40 creditor settlement FEE_SETTLEMENT", feeEntries.any { it.actorId == "p1" && it.counterpartyId == "p2" && it.amount == 40 })
        assertTrue("Expected $3 mortgage transfer FEE_SETTLEMENT", feeEntries.any { it.actorId == "p2" && it.amount == 3 })
    }

    @Test
    fun `Immediate bank tax and bank pending-debt settlement emit FEE_SETTLEMENT`() {
        val base = MonopolyEngine.createMatch(
            seats = twoPlayerSeats(),
            config = MonopolyMatchConfig(freeParkingJackpotEnabled = true),
            seed = 106L,
        )
        // 1. Immediate Income Tax (space 4, $200) via chargePlayer emits FEE_SETTLEMENT
        val landedTax = MonopolyEngine.rollDice(base, "p1", forcedDie1 = 1, forcedDie2 = 3)
        assertEquals(4, landedTax.playerById("p1")!!.position)
        assertEquals(1300, landedTax.playerById("p1")!!.cash)
        assertEquals(200, landedTax.freeParkingPot)
        assertTrue(
            "GAME-03: Immediate Income Tax must emit FEE_SETTLEMENT",
            landedTax.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.actorId == "p1" && it.counterpartyId == null && it.amount == 200 },
        )

        // 2. Bank debt settled via settlePendingDebt updates Free Parking pot and emits FEE_SETTLEMENT
        val bankDebtState = base.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            activePlayerIndex = 0,
            players = base.players.map { if (it.id == "p1") it.copy(cash = 150) else it },
            pendingDebt = MonopolyDebtState(
                debtorId = "p1",
                creditorId = null,
                amount = 100,
                reasonEn = "Luxury Tax",
                reasonFa = "مالیات تجمل",
                returnPhase = MonopolyPhase.MANAGE_TURN.name,
                isRentDebt = false,
            ),
        )
        val settledBank = MonopolyEngine.settlePendingDebt(bankDebtState, "p1")
        assertEquals(50, settledBank.playerById("p1")!!.cash)
        assertEquals(100, settledBank.freeParkingPot)
        assertTrue(
            "GAME-03: Bank debt settlePendingDebt must emit FEE_SETTLEMENT",
            settledBank.transactions.any { it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT && it.actorId == "p1" && it.counterpartyId == null && it.amount == 100 },
        )
    }

    @Test
    fun `Voluntary payJailBail and mandatory 3rd-turn jail bail emit FEE_SETTLEMENT`() {
        val base = MonopolyEngine.createMatch(
            seats = twoPlayerSeats(),
            config = MonopolyMatchConfig(freeParkingJackpotEnabled = true),
            seed = 107L,
        )
        // 1. Voluntary payJailBail emits FEE_SETTLEMENT and credits Free Parking pot
        val jailedState = base.copy(
            phase = MonopolyPhase.ROLL_DICE.name,
            activePlayerIndex = 0,
            players = base.players.map {
                if (it.id == "p1") it.copy(position = 10, inJail = true, jailTurns = 0, cash = 500) else it
            },
        )
        val afterVoluntaryBail = MonopolyEngine.payJailBail(jailedState, "p1")
        assertFalse(afterVoluntaryBail.playerById("p1")!!.inJail)
        assertEquals(450, afterVoluntaryBail.playerById("p1")!!.cash)
        assertEquals(MonopolyBoardData.JAIL_BAIL, afterVoluntaryBail.freeParkingPot)
        assertTrue(
            "GAME-01: Voluntary payJailBail must emit FEE_SETTLEMENT",
            afterVoluntaryBail.transactions.any {
                it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT &&
                    it.actorId == "p1" &&
                    it.counterpartyId == null &&
                    it.amount == MonopolyBoardData.JAIL_BAIL
            },
        )

        // 2. Mandatory 3rd-turn jail bail in rollDice emits FEE_SETTLEMENT and credits Free Parking pot
        val thirdTurnJailed = jailedState.copy(
            players = jailedState.players.map {
                if (it.id == "p1") it.copy(jailTurns = 2) else it
            },
        )
        val afterMandatoryBail = MonopolyEngine.rollDice(thirdTurnJailed, "p1", forcedDie1 = 1, forcedDie2 = 2)
        assertFalse(afterMandatoryBail.playerById("p1")!!.inJail)
        assertEquals(MonopolyBoardData.JAIL_BAIL, afterMandatoryBail.freeParkingPot)
        assertTrue(
            "GAME-01: Mandatory 3rd-turn jail bail must emit FEE_SETTLEMENT",
            afterMandatoryBail.transactions.any {
                it.kindEnum() == MonopolyTransactionKind.FEE_SETTLEMENT &&
                    it.actorId == "p1" &&
                    it.counterpartyId == null &&
                    it.amount == MonopolyBoardData.JAIL_BAIL
            },
        )
    }
}

