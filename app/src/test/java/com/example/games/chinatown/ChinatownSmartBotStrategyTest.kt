package com.example.games.chinatown

import com.example.games.chinatown.engine.ChinatownBotDiplomacy
import com.example.games.chinatown.engine.ChinatownBotValuation
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.engine.ChinatownStateCodec
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.ChinatownBotPersona
import com.example.games.chinatown.model.DiplomacyStance
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeOfferIntent
import com.example.games.chinatown.model.TradeStatus
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChinatownSmartBotStrategyTest {

    private fun baseThreePlayerSeats(
        p2Bot: Boolean = true,
        p2Diff: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
        p3Bot: Boolean = false,
        p3Diff: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
    ) = listOf(
        LobbySeat("p1", "Human", 0, ready = true, host = true, isBot = false),
        LobbySeat("p2", "BotTwo", 1, ready = true, isBot = p2Bot, botDifficulty = p2Diff.name),
        LobbySeat("p3", "BotThree", 2, ready = true, isBot = p3Bot, botDifficulty = p3Diff.name),
    )

    private fun withCustomBoard(
        state: GameState,
        vararg updates: Pair<Int, LotState>,
    ): GameState {
        val board = state.boardLots.toMutableMap()
        updates.forEach { (lotId, lotState) -> board[lotId.toString()] = lotState }
        return state.copy(boardLots = board)
    }

    @Test
    fun botProposesTwoWayWinWinSwapInsteadOfNaiveCashOffer() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "winwin_swap",
            mode = GameMode.PASS_AND_PLAY,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.MEDIUM),
            seed = 101L,
        )
        // Clear hands & place asymmetric mutual need in Year 2 TRADE
        // Bot p2 has Tea House x2 on #1,#2 (needs #3 to complete size 3!)
        // Human p1 has Seafood x2 on #15,#16 (needs #17 to complete size 3!)
        state = state.copy(
            year = 2,
            phase = GamePhase.TRADE.name,
            players = state.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = false)
                    "p2" -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = false)
                    else -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = true)
                }
            },
        )
        state = withCustomBoard(
            state,
            1 to LotState(1, "p2", BusinessType.TEA_HOUSE.name),
            2 to LotState(2, "p2", BusinessType.TEA_HOUSE.name),
            3 to LotState(3, "p1", null),
            15 to LotState(15, "p1", BusinessType.SEAFOOD.name),
            16 to LotState(16, "p1", BusinessType.SEAFOOD.name),
            17 to LotState(17, "p2", null),
        )

        val action = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertNotNull(action)
        assertEquals(ActionTypes.PROPOSE_TRADE, action!!.actionType)
        val offer = action.tradeOffer!!
        assertEquals("p1", offer.toPlayerId)
        assertTrue("Expected bot to offer #17 in swap, got ${offer.offeredLots}", 17 in offer.offeredLots)
        assertTrue("Expected bot to request #3 in swap, got ${offer.requestedLots}", 3 in offer.requestedLots)

        val p1 = state.playerById("p1")!!
        val p2 = state.playerById("p2")!!
        val botGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state, p2, offer.requestedCash, offer.requestedLots, offer.requestedShops,
            offer.offeredCash, offer.offeredLots, offer.offeredShops, ChinatownBotDifficulty.MEDIUM,
        )
        val partnerGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state, p1, offer.offeredCash, offer.offeredLots, offer.offeredShops,
            offer.requestedCash, offer.requestedLots, offer.requestedShops, ChinatownBotDifficulty.MEDIUM,
        )
        assertTrue("Bot gain should be positive, was $botGain", botGain > 0)
        assertTrue("Partner gain should be positive, was $partnerGain", partnerGain > 0)
    }

    @Test
    fun hardBotProposesComplexMultiAssetBundleForChainSynergy() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "complex_bundle",
            mode = GameMode.PASS_AND_PLAY,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.HARD),
            seed = 202L,
        )
        // Bot p2 has Florist x2 on #15,#16 (size-4 business), plus 1 FLORIST in hand;
        // needs BOTH vacant #17 (owned by p1) AND 1 FLORIST tile (held by p1) to complete size-4!
        // Meanwhile p1 has Tea House x1 on #1 (size-3) and needs vacant #2 (owned by p2) + TEA_HOUSE tile (held by p2)!
        state = state.copy(
            year = 2,
            phase = GamePhase.TRADE.name,
            players = state.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 40_000, shopHand = listOf(BusinessType.FLORIST.name), doneTrading = false)
                    "p2" -> p.copy(cash = 40_000, shopHand = listOf(BusinessType.FLORIST.name, BusinessType.TEA_HOUSE.name), doneTrading = false)
                    else -> p.copy(cash = 40_000, shopHand = emptyList(), doneTrading = true)
                }
            },
        )
        state = withCustomBoard(
            state,
            1 to LotState(1, "p1", BusinessType.TEA_HOUSE.name),
            2 to LotState(2, "p2", null),
            15 to LotState(15, "p2", BusinessType.FLORIST.name),
            16 to LotState(16, "p2", BusinessType.FLORIST.name),
            17 to LotState(17, "p1", null),
        )

        val action = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.PROPOSE_TRADE, action?.actionType)
        val offer = action!!.tradeOffer!!
        assertEquals(TradeOfferIntent.COMPLEX_BUNDLE.name, offer.offerIntent)
        assertTrue(offer.offeredLots.isNotEmpty() && offer.offeredShops.isNotEmpty())
        assertTrue(offer.requestedLots.isNotEmpty() && offer.requestedShops.isNotEmpty())
    }

    @Test
    fun botProactivelyOffersStrategicSaleOfPartnersKeyPiece() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "strategic_sale",
            mode = GameMode.PASS_AND_PLAY,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.HARD),
            seed = 303L,
        )
        // Human p1 has Tea House x2 on #1,#2 and $90k cash; Bot p2 only holds blocking vacant #3 and wants nothing of p1's assets
        state = state.copy(
            year = 3,
            phase = GamePhase.TRADE.name,
            players = state.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 90_000, shopHand = emptyList(), doneTrading = false)
                    "p2" -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = false)
                    else -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = true)
                }
            },
        )
        state = withCustomBoard(
            state,
            1 to LotState(1, "p1", BusinessType.TEA_HOUSE.name),
            2 to LotState(2, "p1", BusinessType.TEA_HOUSE.name),
            3 to LotState(3, "p2", null),
        )

        val action = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.PROPOSE_TRADE, action?.actionType)
        val offer = action!!.tradeOffer!!
        assertEquals(listOf(3), offer.offeredLots)
        assertTrue("Expected asymmetric strategic sale cash >= 40000, got ${offer.requestedCash}", offer.requestedCash >= 40_000)
        assertTrue(
            offer.offerIntent == TradeOfferIntent.STRATEGIC_SALE.name ||
                offer.offerIntent == TradeOfferIntent.LEADER_TAX.name
        )
    }

    @Test
    fun hardBotKnowsAsymmetricValueAndCountersLowballWhileEasyAccepts() {
        fun setupScenario(diff: ChinatownBotDifficulty): GameState {
            var s = ChinatownEngine.createNewGame(
                sessionId = "asym_${diff.name}",
                mode = GameMode.PASS_AND_PLAY,
                seats = baseThreePlayerSeats(p2Bot = true, p2Diff = diff),
                seed = 404L,
            )
            // Year 5: remaining years = 2; Human p1 already has Tea House x2 on #1,#2 (needs #3 for +$30k/yr -> +$60k over Y5..Y6).
            // Human lowballs with $20,000 cash for Bot p2's vacant #3.
            s = s.copy(
                year = 5,
                phase = GamePhase.TRADE.name,
                players = s.players.map { p ->
                    when (p.id) {
                        "p1" -> p.copy(cash = 80_000, shopHand = listOf(BusinessType.TEA_HOUSE.name), doneTrading = false)
                        "p2" -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = false)
                        else -> p.copy(cash = 20_000, shopHand = emptyList(), doneTrading = true)
                    }
                },
            )
            s = withCustomBoard(
                s,
                1 to LotState(1, "p1", BusinessType.TEA_HOUSE.name),
                2 to LotState(2, "p1", BusinessType.TEA_HOUSE.name),
                3 to LotState(3, "p2", null),
            )
            val lowball = TradeOffer(
                offerId = "lowball_1",
                fromPlayerId = "p1",
                toPlayerId = "p2",
                offeredCash = 20_000,
                requestedLots = listOf(3),
                createdYear = s.year,
            )
            return ChinatownEngine.applyAction(
                s,
                PlayerAction("prop_low", "p1", ActionTypes.PROPOSE_TRADE, tradeOffer = lowball),
            ).getOrThrow()
        }

        val easyState = setupScenario(ChinatownBotDifficulty.EASY)
        val easyResponse = ChinatownSmartBotEngine.nextActionForBot(easyState, "p2")
        assertEquals(ActionTypes.RESPOND_TRADE, easyResponse?.actionType)
        assertEquals(true, easyResponse?.acceptTrade)

        val hardState = setupScenario(ChinatownBotDifficulty.HARD)
        val hardResponse = ChinatownSmartBotEngine.nextActionForBot(hardState, "p2")
        assertEquals(ActionTypes.PROPOSE_TRADE, hardResponse?.actionType)
        val counter = hardResponse!!.tradeOffer!!
        assertEquals("lowball_1", counter.counteringOfferId)
        assertTrue("Expected Hard bot counter > $20k, got ${counter.requestedCash}", counter.requestedCash > 20_000)

        val afterCounter = ChinatownEngine.applyAction(hardState, hardResponse).getOrThrow()
        val origStatus = afterCounter.tradeOffers.first { it.offerId == "lowball_1" }.status
        assertEquals(TradeStatus.COUNTERED.name, origStatus)
    }

    @Test
    fun diplomacyTrustUpdatesAndLeaderTaxAppliesOnHard() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "diplomacy_test",
            mode = GameMode.PASS_AND_PLAY,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.HARD),
            seed = 505L,
        )
        state = state.copy(
            year = 3,
            phase = GamePhase.TRADE.name,
            players = state.players.map { p ->
                when (p.id) {
                    "p1" -> p.copy(cash = 180_000, diplomacyTrust = mapOf("p2" to 0))
                    "p2" -> p.copy(cash = 40_000, diplomacyTrust = mapOf("p1" to 0, "p3" to 0))
                    else -> p.copy(cash = 40_000, diplomacyTrust = mapOf("p2" to 0))
                }
            },
        )
        // Runaway leader p1 check
        val leaderFloor = ChinatownBotDiplomacy.acceptanceFloorForIncomingOffer(
            difficulty = ChinatownBotDifficulty.HARD,
            persona = ChinatownBotPersona.TYCOON,
            stance = ChinatownBotDiplomacy.resolveStance(state, state.playerById("p2")!!, "p1"),
            isPartnerLeader = true,
            partnerGain = 60_000,
            totalSurplus = 80_000,
        )
        val nonLeaderFloor = ChinatownBotDiplomacy.acceptanceFloorForIncomingOffer(
            difficulty = ChinatownBotDifficulty.HARD,
            persona = ChinatownBotPersona.TYCOON,
            stance = ChinatownBotDiplomacy.resolveStance(state, state.playerById("p2")!!, "p3"),
            isPartnerLeader = false,
            partnerGain = 60_000,
            totalSurplus = 80_000,
        )
        assertTrue("Expected stricter leader floor ($leaderFloor vs $nonLeaderFloor)", leaderFloor > nonLeaderFloor)

        // Repeatedly accepting a fair deal elevates trust -> ALLY
        var playersAfterDeals = state.players
        repeat(3) {
            playersAfterDeals = ChinatownBotDiplomacy.applyTradeAcceptedTrust(playersAfterDeals, "p1", "p2")
        }
        val boostedState = state.copy(players = playersAfterDeals)
        assertEquals(DiplomacyStance.ALLY, ChinatownBotDiplomacy.resolveStance(boostedState, boostedState.playerById("p2")!!, "p1"))

        // Predatory lowballs drop trust -> WARY / RIVAL
        var punishedPlayers = state.players
        val badOffer = TradeOffer("pred_1", "p3", "p2", offeredCash = 0, requestedLots = listOf(1, 2))
        repeat(2) {
            punishedPlayers = ChinatownBotDiplomacy.applyTradeDeclinedTrust(punishedPlayers, badOffer)
        }
        val punishedState = state.copy(players = punishedPlayers)
        val p3Stance = ChinatownBotDiplomacy.resolveStance(punishedState, punishedState.playerById("p2")!!, "p3")
        assertTrue("Expected WARY or RIVAL after predatory offers, got $p3Stance", p3Stance == DiplomacyStance.WARY || p3Stance == DiplomacyStance.RIVAL)
    }

    @Test
    fun hardBotPreservesPrimeClusterLotDuringEarlyBuildAndBuildsOutInYear6() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "build_disc",
            mode = GameMode.PASS_AND_PLAY,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.HARD),
            seed = 606L,
        )
        // Year 1: p2 has 3-lot cluster #1,#2,#3 and ONLY 1 Antiques (size 6) tile.
        state = state.copy(
            year = 1,
            phase = GamePhase.BUILD.name,
            players = state.players.map { p ->
                if (p.id == "p2") p.copy(shopHand = listOf(BusinessType.ANTIQUES.name), doneBuilding = false)
                else p.copy(shopHand = emptyList(), doneBuilding = true)
            },
        )
        state = withCustomBoard(
            state,
            1 to LotState(1, "p2", null),
            2 to LotState(2, "p2", null),
            3 to LotState(3, "p2", null),
        )
        val y1Build = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.TOGGLE_DONE_BUILDING, y1Build?.actionType)

        // Year 6: build out every valid slot
        val y6State = state.copy(year = 6)
        val y6Build = ChinatownSmartBotEngine.nextActionForBot(y6State, "p2")
        assertEquals(ActionTypes.PLACE_SHOP, y6Build?.actionType)
    }

    @Test
    fun fullSixYearMultiBotBenchmarkHardOutperformsEasyWithWinWinDeals() {
        val difficulties = listOf(
            ChinatownBotDifficulty.EASY,
            ChinatownBotDifficulty.MEDIUM,
            ChinatownBotDifficulty.HARD,
        )
        val wealthSums = mutableMapOf(
            ChinatownBotDifficulty.EASY to 0L,
            ChinatownBotDifficulty.MEDIUM to 0L,
            ChinatownBotDifficulty.HARD to 0L,
        )
        var twoWayOrComplexCount = 0

        for (matchIdx in 0 until 6) {
            val rotated = listOf(
                difficulties[matchIdx % 3],
                difficulties[(matchIdx + 1) % 3],
                difficulties[(matchIdx + 2) % 3],
            )
            val seats = listOf(
                LobbySeat("b0", "Bot0", 0, ready = true, host = true, isBot = true, botDifficulty = rotated[0].name),
                LobbySeat("b1", "Bot1", 1, ready = true, isBot = true, botDifficulty = rotated[1].name),
                LobbySeat("b2", "Bot2", 2, ready = true, isBot = true, botDifficulty = rotated[2].name),
            )
            val matchSeed = 7_000L + matchIdx * 131L
            var state = ChinatownEngine.createNewGame(
                sessionId = "bench_$matchIdx",
                mode = GameMode.PASS_AND_PLAY,
                seats = seats,
                seed = matchSeed,
            )
            val botRng = Random(matchSeed)

            var steps = 0
            while (state.phaseEnum() != GamePhase.GAME_OVER && steps < 400) {
                var progressed = false
                for (player in state.players) {
                    val act = ChinatownSmartBotEngine.nextActionForBot(state, player.id)
                    if (act != null) {
                        state = ChinatownEngine.applyAction(state, act, botRng).getOrThrow()
                        progressed = true
                        break
                    }
                }
                assertTrue("Simulation stalled at phase ${state.phase} year ${state.year} step $steps", progressed)
                steps++
            }
            assertEquals("Benchmark $matchIdx did not finish", GamePhase.GAME_OVER, state.phaseEnum())

            twoWayOrComplexCount += state.tradeOffers.count { offer ->
                offer.status == TradeStatus.ACCEPTED.name &&
                    ((offer.offeredLots.isNotEmpty() || offer.offeredShops.isNotEmpty()) &&
                        (offer.requestedLots.isNotEmpty() || offer.requestedShops.isNotEmpty()))
            }

            state.players.forEach { p ->
                val diff = p.botDifficultyEnum()
                wealthSums[diff] = (wealthSums[diff] ?: 0L) + p.cash
            }
        }

        val hardAvg = wealthSums[ChinatownBotDifficulty.HARD]!! / 6
        val easyAvg = wealthSums[ChinatownBotDifficulty.EASY]!! / 6
        assertTrue(
            "Expected Hard avg ($hardAvg) > Easy avg ($easyAvg)",
            hardAvg > easyAvg,
        )
        assertTrue(
            "Expected multi-bot games to complete genuine two-way asset swaps, got $twoWayOrComplexCount",
            twoWayOrComplexCount >= 1,
        )
    }

    @Test
    fun stateCodecRoundTripsBotDifficultyPersonaDiplomacyAndOfferIntent() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "codec_bot",
            mode = GameMode.ONLINE,
            seats = baseThreePlayerSeats(p2Bot = true, p2Diff = ChinatownBotDifficulty.HARD),
            seed = 808L,
        )
        val offer = TradeOffer(
            offerId = "codec_offer",
            fromPlayerId = "p2",
            toPlayerId = "p1",
            offeredCash = 10_000,
            requestedLots = state.playerById("p1")!!.dealtLotIds.take(1),
            offerIntent = TradeOfferIntent.WIN_WIN_SWAP.name,
            counteringOfferId = "orig_1",
        )
        state = state.copy(
            players = state.players.map {
                if (it.id == "p2") it.copy(diplomacyTrust = mapOf("p1" to 22, "p3" to -18)) else it
            },
            tradeOffers = listOf(offer),
        )
        val decoded = ChinatownStateCodec.decodeState(ChinatownStateCodec.encodeState(state))!!
        val bot = decoded.playerById("p2")!!
        assertEquals(ChinatownBotDifficulty.HARD, bot.botDifficultyEnum())
        assertEquals(22, bot.diplomacyTrust["p1"])
        assertEquals(-18, bot.diplomacyTrust["p3"])
        val decodedOffer = decoded.tradeOffers.first()
        assertEquals(TradeOfferIntent.WIN_WIN_SWAP, decodedOffer.offerIntentEnum())
        assertEquals("orig_1", decodedOffer.counteringOfferId)
    }
}
