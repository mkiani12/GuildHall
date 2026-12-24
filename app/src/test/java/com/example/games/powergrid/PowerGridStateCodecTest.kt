package com.example.games.powergrid

import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerGridStateCodecTest {
    private fun sampleState() = PowerGridEngine.createMatch(
        matchId = "codec_match",
        seed = 77L,
        map = PowerGridMap.GERMANY,
        modules = setOf(PowerGridModule.FABLED, PowerGridModule.POWER_PLANT_DECK_2, PowerGridModule.FLUX_GENERATOR),
        seats = listOf(
            PowerGridSeatConfig("p1", "Ada", 0, isBot = true),
            PowerGridSeatConfig("p2", "Bram", 1, isBot = true),
            PowerGridSeatConfig("p3", "Cora", 2, isBot = true),
        ),
        fabledCardId = "copper_boom",
    )

    @Test
    fun stateAndActionRoundTripThroughMoshiCodec() {
        var state = PowerGridEngine.createMatch(
            matchId = "codec_match",
            seed = 77L,
            map = PowerGridMap.GERMANY,
            modules = setOf(PowerGridModule.FABLED, PowerGridModule.POWER_PLANT_DECK_2, PowerGridModule.FLUX_GENERATOR),
            seats = listOf(
                PowerGridSeatConfig("p1", "Ada", 0, isBot = true),
                PowerGridSeatConfig("p2", "Bram", 1, isBot = true),
                PowerGridSeatConfig("p3", "Cora", 2, isBot = true),
            ),
            fabledCardId = "copper_boom",
        )
        var steps = 0
        while (state.phase != com.example.games.powergrid.model.PowerGridPhase.BUY_RESOURCES && steps < 120) {
            val action = PowerGridSmartBotEngine.chooseAction(state) ?: break
            val result = PowerGridEngine.applyAction(state, action)
            assertTrue(result.error ?: "failed", result.ok)
            state = result.state
            steps++
        }
        val json = PowerGridStateCodec.encodeState(state, revision = 4)
        val decoded = PowerGridStateCodec.decodeEnvelope(json)
        assertNotNull(decoded)
        assertEquals(4, decoded!!.revision)
        assertEquals(state.matchId, decoded.state.matchId)
        assertEquals(state.map, decoded.state.map)
        assertEquals(state.modules, decoded.state.modules)
        assertEquals(state.phase, decoded.state.phase)
        assertEquals(state.round, decoded.state.round)
        assertEquals(state.step, decoded.state.step)
        assertEquals(state.players.map { it.id }, decoded.state.players.map { it.id })
        assertEquals(state.players.map { it.money }, decoded.state.players.map { it.money })
        assertEquals(state.players.map { it.plants.map { p -> p.plantId } }, decoded.state.players.map { it.plants.map { p -> p.plantId } })
        assertEquals(state.marketCurrent, decoded.state.marketCurrent)
        assertEquals(state.marketFuture, decoded.state.marketFuture)
        assertEquals(state.plantDeck, decoded.state.plantDeck)
        assertEquals(state.resourceSlots, decoded.state.resourceSlots)
        assertEquals(state.turnOrder, decoded.state.turnOrder)
    }

    @Test
    fun p2pCodecPreservesBuildAnimationEventAndRedactionFlag() {
        val base = sampleState()
        val withBuild = base.copy(
            lastBuildEvent = com.example.games.powergrid.model.PowerGridBuildEvent(
                playerId = "p1",
                cityId = "berlin",
                pathCityIds = listOf("hamburg", "berlin"),
                cost = 19,
                newNetwork = false,
            ),
        )
        val decoded = PowerGridStateCodec.decodeEnvelope(PowerGridStateCodec.encodeState(withBuild, revision = 2))!!
        assertEquals(withBuild.lastBuildEvent, decoded.state.lastBuildEvent)
        val redacted = PowerGridStateCodec.redactState(withBuild, viewerPlayerId = "p2")
        assertTrue(PowerGridStateCodec.isRedactedState(redacted))
        assertFalse(PowerGridStateCodec.isRedactedState(withBuild))
    }

    @Test
    fun redactionHidesDrawStackSeedAndStep3WhileKeepingFutureMarketPublic() {
        val state = sampleState().copy(pendingStep3 = true)
        val redacted = PowerGridStateCodec.redactState(state, viewerPlayerId = "p1")
        assertEquals(0L, redacted.seed)
        assertFalse(redacted.pendingStep3)
        assertTrue(redacted.plantDeck.all { it.startsWith("hidden_") })
        assertEquals(state.marketFuture, redacted.marketFuture)
        assertEquals(state.marketCurrent, redacted.marketCurrent)
        assertEquals(state.players.map { it.name }, redacted.players.map { it.name })
    }

    @Test
    fun allActionsRoundTripAndFirestoreBoardStateCarriesRevision() {
        val actions = listOf(
            PowerGridAction.StartAuction("p1", "P03"),
            PowerGridAction.RaiseBid("p2", 5),
            PowerGridAction.PassBid("p2"),
            PowerGridAction.PassAuction("p1"),
            PowerGridAction.BuyResources("p1", mapOf(PowerGridResource.COAL to 2, PowerGridResource.OIL to 1), 1),
            PowerGridAction.SkipBuy("p2"),
            PowerGridAction.BuildCity("p1", "germany_0", true),
            PowerGridAction.EndBuildTurn("p1"),
            PowerGridAction.ResolveBureaucracy("p1"),
            PowerGridAction.UseEspionage("p1"),
            PowerGridAction.BuySubstation("p1", "P03"),
            PowerGridAction.BuyStorageToken("p1", "P03"),
            PowerGridAction.BuyShare("p1"),
        )
        actions.forEach { action ->
            val encoded = PowerGridStateCodec.encodeAction(action)
            val decoded = PowerGridStateCodec.decodeAction(encoded)
            assertEquals("Round-trip failed for $action", action, decoded)
        }
        val state = sampleState()
        val board = PowerGridStateCodec.toFirestoreBoardState(state, revision = 7)
        assertEquals("POWERGRID_V1", board["engine"])
        assertEquals(7, board["revision"])
        val decoded = PowerGridStateCodec.fromFirestoreBoardState(board)
        assertNotNull(decoded)
        assertEquals(7, decoded!!.revision)
        assertEquals(PowerGridMap.GERMANY, decoded.state.map)
        assertTrue(decoded.state.plantDeck.all { it.startsWith("hidden_") })
        val privatePayloads = PowerGridStateCodec.encodePrivateSeatPayloads(
            state = state,
            revision = 3,
            memberUids = listOf("uid_host", "uid_guest"),
            hostUid = "uid_host",
        )
        assertTrue(privatePayloads.containsKey("uid_host"))
        assertTrue(privatePayloads.containsKey("uid_guest"))
    }
}
