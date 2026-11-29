package com.example.games.risk

import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.MissionEvent
import com.example.core.missions.DailyMissionProgress
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskBotAi
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskEngineTest {

    private fun sampleSeats(count: Int = 3): List<LobbySeat> = (0 until count).map { idx ->
        LobbySeat(
            id = "p${idx + 1}",
            name = "Commander ${idx + 1}",
            colorIndex = idx,
            ready = true,
            host = idx == 0,
            avatarId = idx,
            isBot = idx > 0,
        )
    }

    @Test
    fun worldAtlasHas42TerritoriesSymmetricAdjacencyAndFullConnectivity() {
        assertEquals(42, RiskWorldAtlas.territories.size)
        assertEquals(42, RiskWorldAtlas.byId.size)

        // Exact classic continent counts
        assertEquals(9, RiskWorldAtlas.territoriesByContinent[RiskContinent.NORTH_AMERICA]?.size)
        assertEquals(4, RiskWorldAtlas.territoriesByContinent[RiskContinent.SOUTH_AMERICA]?.size)
        assertEquals(7, RiskWorldAtlas.territoriesByContinent[RiskContinent.EUROPE]?.size)
        assertEquals(6, RiskWorldAtlas.territoriesByContinent[RiskContinent.AFRICA]?.size)
        assertEquals(12, RiskWorldAtlas.territoriesByContinent[RiskContinent.ASIA]?.size)
        assertEquals(4, RiskWorldAtlas.territoriesByContinent[RiskContinent.AUSTRALIA]?.size)

        // Symmetric adjacency check
        for (def in RiskWorldAtlas.territories) {
            for (neighborId in def.neighbors) {
                val neighbor = RiskWorldAtlas.byId[neighborId]
                assertNotNull("Unknown neighbor $neighborId of ${def.id}", neighbor)
                assertTrue(
                    "Asymmetric edge: ${def.id} -> $neighborId",
                    neighbor!!.neighbors.contains(def.id),
                )
            }
        }

        // Alaska <-> Kamchatka wrap-around check
        assertTrue(RiskWorldAtlas.areNeighbors("alaska", "kamchatka"))

        // Full connectivity BFS from Alaska
        val visited = mutableSetOf("alaska")
        val queue = ArrayDeque<String>()
        queue.add("alaska")
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (n in RiskWorldAtlas.byId[cur]!!.neighbors) {
                if (visited.add(n)) queue.add(n)
            }
        }
        assertEquals(42, visited.size)
    }

    @Test
    fun autoDealDistributesAll42TerritoriesAndStartingArmiesCorrectly() {
        val state = RiskEngine.createNewMatch(
            seats = sampleSeats(4),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.SECRET_MISSIONS,
            setupStyle = RiskSetupStyle.AUTO_DEAL,
            random = Random(42),
        )

        assertEquals(RiskPhase.REINFORCE, state.phaseEnum())
        assertEquals(42, state.territories.size)
        assertTrue(state.territories.values.all { it.ownerId != null && it.armies >= 1 })
        // Each player in a 4-player match starts with 30 armies on board
        for (p in state.players) {
            assertEquals(30, RiskEngine.totalArmiesFor(state, p.id))
            assertNotNull(p.secretMissionId)
        }
        // Active player has Turn 1 reinforcements ready
        assertTrue(state.activePlayer()!!.reinforcementsRemaining >= 3)
    }

    @Test
    fun escalatingCardLadderAndMatchingBonusWorkWithMandatoryFiveCardRule() {
        val expected = listOf(4, 6, 8, 10, 12, 15, 20, 25)
        expected.forEachIndexed { idx, bonus ->
            assertEquals(bonus, RiskEngine.nextCardSetBonus(idx))
        }

        val base = RiskEngine.createNewMatch(
            seats = sampleSeats(2),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(7),
        )
        val p1 = base.activePlayer()!!
        val ownedId = base.territories.values.first { it.ownerId == p1.id }.territoryId
        val fiveCards = listOf(
            RiskCard("c1", ownedId, RiskCardType.INFANTRY.name),
            RiskCard("c2", "brazil", RiskCardType.CAVALRY.name),
            RiskCard("c3", "egypt", RiskCardType.ARTILLERY.name),
            RiskCard("c4", "japan", RiskCardType.INFANTRY.name),
            RiskCard("c5", null, RiskCardType.WILD.name),
        )
        val holdingFive = base.copy(
            players = base.players.map { if (it.id == p1.id) it.copy(cards = fiveCards) else it }
        )

        // Placing troops while holding 5 cards must be rejected
        val blocked = RiskEngine.applyAction(
            holdingFive,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.PLACE_TROOPS, territoryId = ownedId, count = 1),
        )
        assertFalse(blocked.accepted)

        // Trading a valid set grants +4 reinforcements AND +2 armies directly on ownedId!
        val beforeArmies = holdingFive.territories[ownedId]!!.armies
        val beforePool = holdingFive.activePlayer()!!.reinforcementsRemaining
        val traded = RiskEngine.applyAction(
            holdingFive,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.TRADE_CARDS,
                cardIds = listOf("c1", "c2", "c3"),
            ),
        )
        assertTrue(traded.accepted)
        assertTrue(traded.cardSetTraded)
        assertEquals(1, traded.state.setsTradedCount)
        assertEquals(beforePool + 4, traded.state.activePlayer()!!.reinforcementsRemaining)
        assertEquals(beforeArmies + 2, traded.state.territories[ownedId]!!.armies)
        assertEquals(2, traded.state.activePlayer()!!.cards.size)
    }

    @Test
    fun blitzCombatAndContiguousFortifyAndWorldDominationVictory() {
        val base = RiskEngine.createNewMatch(
            seats = sampleSeats(2),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            random = Random(99),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        // Give p1 41 territories (including Alaska with 12 armies) and p2 only Kamchatka with 1 army!
        val customTerritories = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 1)
                "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 12)
                else -> def.id to RiskTerritoryState(def.id, p1.id, 2)
            }
        }
        val endgameState = base.copy(
            phase = RiskPhase.ATTACK.name,
            territories = customTerritories,
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )

        // Verify continent bonus calculation (p1 controls 5 of 6 continents -> NA 5 + SA 2 + EU 5 + AF 3 + AU 2 = 17)
        val breakdown = RiskEngine.calculateTurnReinforcements(customTerritories, p1.id)
        assertEquals(17, breakdown.continentTotal)
        assertEquals(13, breakdown.baseFromTerritories) // 41 / 3 = 13

        // Blitz Kamchatka from Alaska across the wrap-around sea-lane -> p1 wins the match!
        val outcome = RiskEngine.applyAction(
            endgameState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = "alaska",
                toId = "kamchatka",
                stopAtArmies = 1,
            ),
            random = Random(123),
        )
        assertTrue(outcome.accepted)
        assertTrue(outcome.newlyFinished)
        assertEquals(RiskPhase.GAME_OVER, outcome.state.phaseEnum())
        assertEquals(p1.id, outcome.state.winnerId)
    }

    @Test
    fun codecRoundTripsFirestoreMapAndNearbyJson() {
        val original = RiskEngine.createNewMatch(
            seats = sampleSeats(3),
            mode = GameMode.ONLINE,
            victoryMode = RiskVictoryMode.SECRET_MISSIONS,
            setupStyle = RiskSetupStyle.AUTO_DEAL,
            sessionId = "ROOM42",
            random = Random(15),
        )

        val rawMap = RiskStateCodec.encodeStateToFirestoreMap(original)
        val fromFirestore = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = original.sessionId,
            turnNumber = original.turnNumber,
            phase = original.phase,
            revision = original.revision,
            map = rawMap,
        )
        assertNotNull(fromFirestore)
        assertEquals(original.territories, fromFirestore!!.territories)
        assertEquals(original.players, fromFirestore.players)
        assertEquals(original.victoryMode, fromFirestore.victoryMode)

        val json = RiskStateCodec.stateToJson(original)
        val fromJson = RiskStateCodec.stateFromJson(json)
        assertNotNull(fromJson)
        assertEquals(original.territories.size, fromJson!!.territories.size)
        assertEquals(original.sessionId, fromJson.sessionId)
    }

    @Test
    fun tacticalBotAdvancesMatchAndRiskDailyMissionsTrackProgress() {
        var state = RiskEngine.createNewMatch(
            seats = sampleSeats(3).map { it.copy(isBot = true) },
            mode = GameMode.PASS_AND_PLAY,
            random = Random(2026),
        )
        val rng = Random(2026)
        var steps = 0
        while (steps < 40 && state.phaseEnum() != RiskPhase.GAME_OVER) {
            val action = RiskBotAi.chooseNextAction(state, rng)
            assertNotNull("Bot returned null at phase ${state.phase}", action)
            val outcome = RiskEngine.applyAction(state, action!!, rng)
            assertTrue("Bot action rejected: ${outcome.errorMessage}", outcome.accepted)
            state = outcome.state
            steps++
        }
        assertTrue("Expected bot match to advance revision", state.revision > 20)

        // Verify Risk Daily Mission events increment Risk mission targets accurately
        val seed = DailyMissionsState(
            dayKey = DailyMissionManager.todayKey(),
            missions = listOf(
                DailyMissionProgress("risk_conquer_5_territories", 0, false),
                DailyMissionProgress("risk_win_3_battles", 0, false),
                DailyMissionProgress("risk_trade_1_card_set", 0, false),
                DailyMissionProgress("risk_claim_1_continent", 0, false),
                DailyMissionProgress("risk_win_1_match", 0, false),
            ),
        )
        val s1 = DailyMissionManager.applyEvent(seed, MissionEvent.TerritoriesConquered(count = 5)).updatedState
        val s2 = DailyMissionManager.applyEvent(s1, MissionEvent.BattleWon(count = 3)).updatedState
        val s3 = DailyMissionManager.applyEvent(s2, MissionEvent.WarCardsTraded(count = 1)).updatedState
        val s4 = DailyMissionManager.applyEvent(s3, MissionEvent.ContinentClaimed(count = 1)).updatedState
        val s5 = DailyMissionManager.applyEvent(
            s4,
            MissionEvent.MatchFinished(gameId = GameCatalog.RISK_ID, won = true, completedMonopolies = 0),
        ).updatedState

        assertEquals(5, s5.missions.first { it.templateId == "risk_conquer_5_territories" }.progress)
        assertEquals(3, s5.missions.first { it.templateId == "risk_win_3_battles" }.progress)
        assertEquals(1, s5.missions.first { it.templateId == "risk_trade_1_card_set" }.progress)
        assertEquals(1, s5.missions.first { it.templateId == "risk_claim_1_continent" }.progress)
        assertEquals(1, s5.missions.first { it.templateId == "risk_win_1_match" }.progress)
    }
}
