package com.example.games.powergrid

import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridDisconnectSupport
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridAuction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapPack
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.model.PowerGridSeatConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerGridEngineTest {
    private fun seats(count: Int = 3, bots: Boolean = true): List<PowerGridSeatConfig> =
        List(count) { index ->
            PowerGridSeatConfig(
                id = "pg_$index",
                name = if (index == 0) "Host" else "Bot $index",
                avatarId = index,
                isBot = bots || index > 0,
                botLevel = 2,
            )
        }

    private fun create(
        map: PowerGridMap = PowerGridMap.USA,
        modules: Set<PowerGridModule> = emptySet(),
        count: Int = 3,
        seed: Long = 2026L,
        bots: Boolean = true,
    ) = PowerGridEngine.createMatch(
        matchId = "pg_test_${map.id}_$seed",
        seed = seed,
        map = map,
        modules = modules,
        seats = seats(count, bots),
    )

    @Test
    fun catalogContainsAllOfficialMapsPacksModulesAndPlants() {
        assertEquals(20, PowerGridMap.entries.size)
        assertEquals(10, PowerGridMapPack.entries.size)
        assertEquals(10, PowerGridModule.entries.size)
        PowerGridMapPack.entries.forEach { pack ->
            assertEquals(2, PowerGridMapCatalog.mapsInPack(pack).size)
        }
        assertEquals(20, PowerGridMapCatalog.specs.size)
        assertTrue(PowerGridPlantCatalog.allPlants.size >= 70)
        assertNotNull(PowerGridPlantCatalog.plantById("P13"))
        assertNotNull(PowerGridPlantCatalog.plantById("P51"))
        assertNotNull(PowerGridPlantCatalog.plantById("P77"))
        assertEquals(6, PowerGridPlantCatalog.fabledCards.size)
    }

    @Test
    fun everyMapHasConnectedCitiesAndDataDrivenRules() {
        PowerGridMap.entries.forEach { map ->
            val graph = PowerGridMapGraph.forMap(map)
            val spec = graph.spec
            val expectedCities = if (map == PowerGridMap.GERMANY || map == PowerGridMap.USA) 42 else 20
            val expectedRegions = if (map == PowerGridMap.GERMANY || map == PowerGridMap.USA) 6 else 5
            assertEquals("${map.id} city count", expectedCities, graph.cities.size)
            assertEquals("${map.id} region count", expectedRegions, spec.regions.size)
            assertEquals("${map.id} unique city ids", expectedCities, graph.cityById.size)
            val minimumEdges = graph.cities.size - graph.networks.size
            assertTrue("${map.id} must have edges", graph.edges.size >= minimumEdges)
            graph.networks.forEach { network ->
                val nodes = graph.cities.filter { it.networkId == network }
                val first = nodes.first().id
                val reachable = mutableSetOf(first)
                val queue = ArrayDeque(listOf(first))
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    graph.neighbors(current).forEach { edge ->
                        val next = if (edge.a == current) edge.b else edge.a
                        if (reachable.add(next)) queue.add(next)
                    }
                }
                assertTrue("${map.id} network $network must be connected", reachable.containsAll(nodes.map { it.id }))
            }
        }
        val baden = PowerGridMapCatalog.specFor(PowerGridMap.BADEN_WURTTEMBERG)
        assertTrue(baden.cities.any { it.external })
        assertEquals(2, baden.rules.externalCitiesFromStep)
        assertTrue(PowerGridMapCatalog.specFor(PowerGridMap.AUSTRALIA).rules.noUranium)
        assertTrue(PowerGridMapCatalog.specFor(PowerGridMap.JAPAN).rules.maxNetworks == 2)
        assertTrue(PowerGridMapCatalog.specFor(PowerGridMap.BRAZIL).rules.biogas)
        assertTrue(PowerGridMapCatalog.specFor(PowerGridMap.QUEBEC).rules.extraRenewablePlants)
        assertTrue(PowerGridMapCatalog.specFor(PowerGridMap.NORTHERN_EUROPE).rules.extraNorthernPlants)
    }

    @Test
    fun setupCreatesOfficialMarketResourcesAndTurnOrder() {
        val state = create(PowerGridMap.USA, emptySet(), count = 4)
        assertEquals(4, state.players.size)
        assertEquals(50, state.players.first().money)
        assertEquals(4, state.marketCurrent.size)
        assertEquals(4, state.marketFuture.size)
        assertEquals(8, state.marketCurrent.size + state.marketFuture.size)
        assertEquals(1, state.round)
        assertEquals(1, state.step)
        assertEquals(PowerGridPhase.AUCTION, state.phase)
        assertEquals(4, state.turnOrder.distinct().size)
        assertEquals(4, state.resourceSlots[PowerGridResource.COAL]?.get(1))
        assertEquals(3, state.resourceSlots[PowerGridResource.OIL]?.get(3))
        assertEquals(3, state.resourceSlots[PowerGridResource.GARBAGE]?.get(7))
        val germanyState = create(PowerGridMap.GERMANY, emptySet(), count = 4)
        assertEquals(3, germanyState.resourceSlots[PowerGridResource.COAL]?.get(1))
        assertEquals(1, state.resourceSlots[PowerGridResource.URANIUM]?.get(14))
        assertTrue(state.plantDeck.contains(PowerGridPlant.STEP3_CARD_ID))
    }

    @Test
    fun auctionRefillsMarketAndRoundOneRequiresPurchase() {
        var state = create(PowerGridMap.USA, count = 3)
        val firstStarter = state.turnOrder.first()
        val plant = state.marketCurrent.first()
        val result = PowerGridEngine.applyAction(state, PowerGridAction.PassAuction(firstStarter))
        assertFalse(result.ok)
        assertTrue(result.error!!.contains("Round 1"))

        val start = PowerGridEngine.applyAction(state, PowerGridAction.StartAuction(firstStarter, plant))
        assertTrue(start.error, start.ok)
        state = start.state
        assertNotNull(state.auction)
        val auction = state.auction!!
        val nextBidder = auction.currentBidderId
        val raised = PowerGridEngine.applyAction(state, PowerGridAction.RaiseBid(nextBidder, auction.highBid + 1))
        assertTrue(raised.error, raised.ok)
        state = raised.state
        val passed = PowerGridEngine.applyAction(state, PowerGridAction.PassBid(state.auction!!.currentBidderId))
        assertTrue(passed.error, passed.ok)
        state = passed.state
        // If the third player passed, the auction resolved and the market was refilled.
        if (state.auction == null) {
            assertNotNull(state.lastAuctionEvent)
            assertEquals(4, state.marketCurrent.size)
            assertEquals(4, state.marketFuture.size)
        }
    }

    @Test
    fun firstCityCostsTenAndSecondCityPaysConnectionPlusSlot() {
        var state = create(PowerGridMap.USA, count = 2, bots = false)
        // Fast-forward to build phase by resolving auction and skipping purchases.
        while (state.phase == PowerGridPhase.AUCTION) {
            val actor = state.auction?.currentBidderId ?: state.currentPhasePlayerId()!!
            val action = if (state.auction != null) {
                PowerGridAction.PassBid(actor)
            } else {
                val plant = state.marketCurrent.minByOrNull { PowerGridEngine.minBidFor(state, PowerGridPlantCatalog.plantById(it)!!) }!!
                PowerGridAction.StartAuction(actor, plant)
            }
            state = PowerGridEngine.applyAction(state, action).state
        }
        while (state.phase == PowerGridPhase.BUY_RESOURCES) {
            val actor = state.currentPhasePlayerId()!!
            state = PowerGridEngine.applyAction(state, PowerGridAction.SkipBuy(actor)).state
        }
        assertEquals(PowerGridPhase.BUILD_NETWORK, state.phase)
        val builderId = state.currentPhasePlayerId()!!
        val builder = state.playerById(builderId)!!
        val firstCityId = PowerGridNetwork.legalBuildOptions(state, builder).first().cityId
        val firstOption = PowerGridNetwork.buildOption(state, builder, firstCityId, false)
        assertTrue(firstOption.legal)
        assertEquals(10, firstOption.cost)
        val moneyBeforeBuild = builder.money
        val built = PowerGridEngine.applyAction(state, PowerGridAction.BuildCity(builderId, firstCityId))
        assertTrue(built.error, built.ok)
        state = built.state
        val updatedBuilder = state.playerById(builderId)!!
        assertEquals(setOf(firstCityId), updatedBuilder.cities)
        assertEquals(moneyBeforeBuild - 10, updatedBuilder.money)
        val secondOptions = PowerGridNetwork.legalBuildOptions(state, updatedBuilder)
        assertTrue(secondOptions.isNotEmpty())
        assertTrue(secondOptions.all { it.cost >= 10 })
    }

    @Test
    fun fullBotSimulationFinishesOnEveryMapWithAllModules() {
        PowerGridMap.entries.forEachIndexed { index, map ->
            var state = create(
                map = map,
                modules = PowerGridModule.entries.toSet(),
                count = 3,
                seed = 1000L + index,
            )
            var steps = 0
            while (state.phase != PowerGridPhase.GAME_OVER && steps < 5000) {
                val action = PowerGridSmartBotEngine.chooseAction(state)
                    ?: error("Bot stalled on ${map.id} phase=${state.phase} round=${state.round} step=${state.step} auction=${state.auction}")
                val result = PowerGridEngine.applyAction(state, action)
                assertTrue("${map.id} action $action failed: ${result.error}", result.ok)
                state = result.state
                steps++
            }
            assertEquals("${map.id} did not finish", PowerGridPhase.GAME_OVER, state.phase)
            assertTrue("${map.id} steps=$steps", steps < 5000)
            assertTrue("${map.id} final scores", state.finalScores.isNotEmpty())
            assertTrue("${map.id} players have cities", state.players.any { it.cityCount > 0 })
            assertTrue("${map.id} players have plants", state.players.any { it.plants.isNotEmpty() })
        }
    }

    @Test
    fun disconnectGraceWindowTakesOverAndRestoresHuman() {
        var state = create(PowerGridMap.GERMANY, count = 3, bots = false)
        val humanId = state.players.first { !it.isBot }.id
        val records = PowerGridDisconnectSupport.markDisconnected(emptyMap(), humanId, nowMs = 1_000L)
        val before = PowerGridDisconnectSupport.evaluateTimeouts(
            state,
            records,
            nowMs = 1_000L + PowerGridDisconnectSupport.RECONNECT_GRACE_MS - 1L,
        )
        assertFalse(before.first.playerById(humanId)!!.isBot)
        val expired = PowerGridDisconnectSupport.evaluateTimeouts(
            before.first,
            before.second,
            nowMs = 1_000L + PowerGridDisconnectSupport.RECONNECT_GRACE_MS,
        )
        assertTrue(expired.first.playerById(humanId)!!.isBot)
        val (restored, cleaned) = PowerGridDisconnectSupport.markReconnected(
            expired.first,
            expired.second,
            humanId,
        )
        assertFalse(restored.playerById(humanId)!!.isBot)
        assertTrue(cleaned.isEmpty())
    }

    @Test
    fun payoutTableAndStepThresholdsMatchRules() {
        assertEquals(10, PowerGridRules.payoutForCities(0))
        assertEquals(22, PowerGridRules.payoutForCities(1))
        assertEquals(105, PowerGridRules.payoutForCities(10))
        assertEquals(142, PowerGridRules.payoutForCities(17))
        assertEquals(10, PowerGridRules.step2Threshold(2))
        assertEquals(7, PowerGridRules.step2Threshold(3))
        assertEquals(7, PowerGridRules.step2Threshold(4))
        assertEquals(6, PowerGridRules.step2Threshold(5))
        assertEquals(5, PowerGridRules.step2Threshold(6))
    }

    @Test
    fun botDifficultyLevelsChangeAuctionCeiling() {
        val base = create(map = PowerGridMap.GERMANY, count = 2)
        val plantId = base.marketCurrent.first()
        val plant = PowerGridPlantCatalog.plantById(plantId)!!
        val cautiousCeiling = plant.number + plant.production + 1
        val auction = PowerGridAuction(
            plantId = plantId,
            starterId = "pg_0",
            highBidderId = "pg_0",
            highBid = cautiousCeiling + 1,
            currentBidderId = "pg_1",
        )
        val withAuction = base.copy(
            auction = auction,
            players = base.players.map { player ->
                if (player.id == "pg_1") player.copy(money = 200, isBot = true, botLevel = 1) else player
            },
        )
        assertEquals(PowerGridAction.PassBid("pg_1"), PowerGridBotAi.chooseAction(withAuction))
        val aggressive = withAuction.copy(
            players = withAuction.players.map { player ->
                if (player.id == "pg_1") player.copy(botLevel = 3) else player
            },
        )
        assertEquals(
            PowerGridAction.RaiseBid("pg_1", cautiousCeiling + 2),
            PowerGridBotAi.chooseAction(aggressive),
        )
    }
}
