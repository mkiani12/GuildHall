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
import com.example.games.risk.model.RiskBotDifficulty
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

        val rawMap = RiskStateCodec.encodeStateToFirestoreMap(original, redactSecrets = false)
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
        // DailyMissionManager enforces DAILY_MISSION_COUNT == 3 missions per daily slate
        val seedA = DailyMissionsState(
            dayKey = DailyMissionManager.todayKey(),
            missions = listOf(
                DailyMissionProgress("risk_conquer_5_territories", 0, false),
                DailyMissionProgress("risk_win_3_battles", 0, false),
                DailyMissionProgress("risk_trade_1_card_set", 0, false),
            ),
        )
        val a1 = DailyMissionManager.applyEvent(seedA, MissionEvent.TerritoriesConquered(count = 5)).updatedState
        val a2 = DailyMissionManager.applyEvent(a1, MissionEvent.BattleWon(count = 3)).updatedState
        val a3 = DailyMissionManager.applyEvent(a2, MissionEvent.WarCardsTraded(count = 1)).updatedState

        assertEquals(5, a3.missions.first { it.templateId == "risk_conquer_5_territories" }.progress)
        assertEquals(3, a3.missions.first { it.templateId == "risk_win_3_battles" }.progress)
        assertEquals(1, a3.missions.first { it.templateId == "risk_trade_1_card_set" }.progress)

        val seedB = DailyMissionsState(
            dayKey = DailyMissionManager.todayKey(),
            missions = listOf(
                DailyMissionProgress("risk_claim_1_continent", 0, false),
                DailyMissionProgress("risk_win_1_match", 0, false),
                DailyMissionProgress("risk_conquer_5_territories", 0, false),
            ),
        )
        val b1 = DailyMissionManager.applyEvent(seedB, MissionEvent.ContinentClaimed(count = 1)).updatedState
        val b2 = DailyMissionManager.applyEvent(
            b1,
            MissionEvent.MatchFinished(gameId = GameCatalog.RISK_ID, won = true, completedMonopolies = 0),
        ).updatedState

        assertEquals(1, b2.missions.first { it.templateId == "risk_claim_1_continent" }.progress)
        assertEquals(1, b2.missions.first { it.templateId == "risk_win_1_match" }.progress)
    }

    @Test
    fun mapViewportMathProjectsZoomsPansAndHitTestsAll42Territories() {
        val w = 1080f
        val h = 720f

        // 1. Every one of the 42 territory centroids resolves accurately to itself
        for (def in RiskWorldAtlas.territories) {
            val screen = com.example.games.risk.ui.components.RiskMapViewportMath.mapToScreen(
                pt = def.center,
                scale = 1.8f,
                panOffset = androidx.compose.ui.geometry.Offset(45f, -30f),
                viewportWidth = w,
                viewportHeight = h,
            )
            val roundTrip = com.example.games.risk.ui.components.RiskMapViewportMath.screenToMap(
                screenPt = screen,
                scale = 1.8f,
                panOffset = androidx.compose.ui.geometry.Offset(45f, -30f),
                viewportWidth = w,
                viewportHeight = h,
            )
            assertNotNull(roundTrip)
            assertEquals(def.center.x, roundTrip!!.x, 0.5f)
            assertEquals(def.center.y, roundTrip.y, 0.5f)
            assertEquals(
                "Hit-test failed for ${def.id}",
                def.id,
                com.example.games.risk.ui.components.RiskMapViewportMath.hitTestTerritory(roundTrip),
            )
        }

        // 2. Focal-point pinch zoom clamps cleanly within [1.0x, 3.5x]
        val (zoomedScale, zoomedPan) = com.example.games.risk.ui.components.RiskMapViewportMath.applyFocalZoomAndPan(
            currentScale = 1.0f,
            currentPan = androidx.compose.ui.geometry.Offset.Zero,
            zoomFactor = 2.0f,
            panDelta = androidx.compose.ui.geometry.Offset(25f, -15f),
            centroid = androidx.compose.ui.geometry.Offset(700f, 300f),
            viewportWidth = w,
            viewportHeight = h,
        )
        assertEquals(2.0f, zoomedScale, 0.01f)
        assertTrue(zoomedPan.x.isFinite() && zoomedPan.y.isFinite())

        val (clampedMax, _) = com.example.games.risk.ui.components.RiskMapViewportMath.applyFocalZoomAndPan(
            currentScale = 3.0f,
            currentPan = zoomedPan,
            zoomFactor = 5.0f,
            panDelta = androidx.compose.ui.geometry.Offset.Zero,
            centroid = androidx.compose.ui.geometry.Offset(540f, 360f),
            viewportWidth = w,
            viewportHeight = h,
        )
        assertEquals(com.example.games.risk.ui.components.RiskMapViewportMath.MAX_SCALE, clampedMax, 0.001f)
    }

    @Test
    fun manualDiceInputValidatesBoundsAndResolvesPairwiseCasualtiesAndConquest() {
        val base = RiskEngine.createNewMatch(
            seats = sampleSeats(2),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(31),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        val customTerritories = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 6)
                "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 3)
                else -> def.id to RiskTerritoryState(def.id, p2.id, 2)
            }
        }
        val attackState = base.copy(
            phase = RiskPhase.ATTACK.name,
            territories = customTerritories,
            players = base.players.map { it.copy(reinforcementsRemaining = 0) },
        )

        // Invalid die value (7) must be rejected cleanly
        val badRange = RiskEngine.applyAction(
            attackState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(7, 4, 2),
                manualDefenderDice = listOf(5, 4),
            ),
        )
        assertFalse(badRange.accepted)

        // Wrong defender dice count (1 instead of 2 when defender has 3 armies) must be rejected
        val badCount = RiskEngine.applyAction(
            attackState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(6, 4),
                manualDefenderDice = listOf(5),
            ),
        )
        assertFalse(badCount.accepted)

        // Valid manual dice [2, 6, 4] (unsorted input) vs [4, 5]:
        // Sorted -> [6, 4, 2] vs [5, 4] => 6 > 5 (def -1), 4 == 4 (tie goes to def -> atk -1)
        val clash = RiskEngine.applyAction(
            attackState,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(2, 6, 4),
                manualDefenderDice = listOf(4, 5),
            ),
        )
        assertTrue(clash.accepted)
        assertEquals(listOf(6, 4, 2), clash.battleReport?.attackerDice)
        assertEquals(listOf(5, 4), clash.battleReport?.defenderDice)
        assertEquals(1, clash.battleReport?.attackerLosses)
        assertEquals(1, clash.battleReport?.defenderLosses)
        assertEquals(5, clash.state.territories["alaska"]?.armies)
        assertEquals(2, clash.state.territories["kamchatka"]?.armies)
        assertTrue(clash.state.battleLog.last().category == "BATTLE")
        assertTrue(clash.state.battleLog.last().summary.contains("Manual"))

        // Second manual volley [6, 6, 5] vs [3, 2] conquers Kamchatka (-2 def) and opens OCCUPY
        val conquest = RiskEngine.applyAction(
            clash.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(6, 6, 5),
                manualDefenderDice = listOf(3, 2),
            ),
        )
        assertTrue(conquest.accepted)
        assertEquals("kamchatka", conquest.territoryConqueredId)
        assertEquals(RiskPhase.OCCUPY, conquest.state.phaseEnum())
        assertEquals("CONQUEST", conquest.state.battleLog.last().category)
    }

    @Test
    fun historyLogRecordsReinforcementsBattlesConquestsOccupationsAndFortifications() {
        val base = RiskEngine.createNewMatch(
            seats = sampleSeats(2),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(55),
        )
        val p1 = base.players[0]
        val p2 = base.players[1]

        val customTerritories = RiskWorldAtlas.territories.associate { def ->
            when (def.id) {
                "alaska" -> def.id to RiskTerritoryState(def.id, p1.id, 5)
                "northwest_territory" -> def.id to RiskTerritoryState(def.id, p1.id, 2)
                "kamchatka" -> def.id to RiskTerritoryState(def.id, p2.id, 1)
                else -> def.id to RiskTerritoryState(def.id, p2.id, 2)
            }
        }
        val reinforceState = base.copy(
            phase = RiskPhase.REINFORCE.name,
            territories = customTerritories,
            players = base.players.map {
                if (it.id == p1.id) it.copy(reinforcementsRemaining = 3) else it.copy(reinforcementsRemaining = 0)
            },
        )

        // 1. Troop reinforcement
        val s1 = RiskEngine.applyAction(
            reinforceState,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.PLACE_TROOPS, territoryId = "alaska", count = 3),
        ).state
        assertTrue(s1.battleLog.any { it.category == "REINFORCE" && it.summary.contains("Alaska") })

        // 2. Conquest battle
        val s2 = RiskEngine.applyAction(
            s1,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(6, 5, 4),
                manualDefenderDice = listOf(1),
            ),
        ).state
        assertTrue(s2.battleLog.any { it.category == "CONQUEST" && it.summary.contains("Kamchatka") })

        // 3. Occupy advance
        val s3 = RiskEngine.applyAction(
            s2,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.OCCUPY, count = 4),
        ).state
        assertTrue(s3.battleLog.any { it.category == "MOVE" && it.summary.contains("advanced 4 armies") })

        // 4. End attack -> Fortify move
        val s4 = RiskEngine.applyAction(
            s3,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.END_ATTACK),
        ).state
        val s5 = RiskEngine.applyAction(
            s4,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = "alaska",
                toId = "northwest_territory",
                count = 2,
            ),
        ).state
        assertTrue(s5.battleLog.any { it.category == "MOVE" && it.summary.contains("fortified NW Territory") })
    }

    @Test
    fun reinforcementUndoSingleResetAllAndConfirmPhaseWorkCleanly() {
        val base = RiskEngine.createNewMatch(
            seats = sampleSeats(2),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(64),
        )
        val p1 = base.players[0]
        val ownedTerritories = base.territories.values.filter { it.ownerId == p1.id }.take(2)
        val t1 = ownedTerritories[0].territoryId
        val t2 = ownedTerritories[1].territoryId
        val startArmiesT1 = base.territories[t1]!!.armies
        val startArmiesT2 = base.territories[t2]!!.armies

        val stateWithFive = base.copy(
            phase = RiskPhase.REINFORCE.name,
            players = base.players.map {
                if (it.id == p1.id) it.copy(reinforcementsRemaining = 5) else it
            },
            turnReinforcements = emptyList(),
        )

        // 1. Place 2 armies on t1 and 3 armies on t2 with autoFinalize = false
        val afterFirst = RiskEngine.applyAction(
            stateWithFive,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = t1,
                count = 2,
                autoFinalize = false,
            ),
        )
        assertTrue(afterFirst.accepted)
        assertEquals(3, afterFirst.state.activePlayer()!!.reinforcementsRemaining)
        assertEquals(1, afterFirst.state.turnReinforcements.size)

        val afterSecond = RiskEngine.applyAction(
            afterFirst.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = t2,
                count = 3,
                autoFinalize = false,
            ),
        )
        assertTrue(afterSecond.accepted)
        // Stays in REINFORCE so player can review or undo before confirming
        assertEquals(RiskPhase.REINFORCE, afterSecond.state.phaseEnum())
        assertEquals(0, afterSecond.state.activePlayer()!!.reinforcementsRemaining)
        assertEquals(2, afterSecond.state.turnReinforcements.size)
        assertEquals(startArmiesT1 + 2, afterSecond.state.territories[t1]!!.armies)
        assertEquals(startArmiesT2 + 3, afterSecond.state.territories[t2]!!.armies)

        // Verify Firestore codec round-trips staged turnReinforcements accurately
        val encoded = RiskStateCodec.encodeStateToFirestoreMap(afterSecond.state)
        val decoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = afterSecond.state.sessionId,
            turnNumber = afterSecond.state.turnNumber,
            phase = afterSecond.state.phase,
            revision = afterSecond.state.revision,
            map = encoded,
        )
        assertNotNull(decoded)
        assertEquals(2, decoded!!.turnReinforcements.size)
        assertEquals(t2, decoded.turnReinforcements.last().territoryId)
        assertEquals(3, decoded.turnReinforcements.last().count)

        // 2. Single Undo reverts only the last placement (+3 on t2)
        val afterSingleUndo = RiskEngine.applyAction(
            afterSecond.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.UNDO_REINFORCE,
                count = 1,
            ),
        )
        assertTrue(afterSingleUndo.accepted)
        assertEquals(3, afterSingleUndo.state.activePlayer()!!.reinforcementsRemaining)
        assertEquals(startArmiesT2, afterSingleUndo.state.territories[t2]!!.armies)
        assertEquals(startArmiesT1 + 2, afterSingleUndo.state.territories[t1]!!.armies)
        assertEquals(1, afterSingleUndo.state.turnReinforcements.size)

        // Confirming while reinforcements remain must be rejected
        val prematureConfirm = RiskEngine.applyAction(
            afterSingleUndo.state,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.CONFIRM_REINFORCE),
        )
        assertFalse(prematureConfirm.accepted)

        // 3. Reset All (count = -1) reverts remaining staged placement (+2 on t1)
        val afterResetAll = RiskEngine.applyAction(
            afterSingleUndo.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.UNDO_REINFORCE,
                count = -1,
            ),
        )
        assertTrue(afterResetAll.accepted)
        assertEquals(5, afterResetAll.state.activePlayer()!!.reinforcementsRemaining)
        assertEquals(startArmiesT1, afterResetAll.state.territories[t1]!!.armies)
        assertTrue(afterResetAll.state.turnReinforcements.isEmpty())

        // 4. Re-deploy all 5 on t1 (autoFinalize = false) and confirm phase -> ATTACK
        val redeployed = RiskEngine.applyAction(
            afterResetAll.state,
            RiskAction(
                senderId = p1.id,
                actionType = RiskActionTypes.PLACE_TROOPS,
                territoryId = t1,
                count = 5,
                autoFinalize = false,
            ),
        )
        assertTrue(redeployed.accepted)
        assertEquals(RiskPhase.REINFORCE, redeployed.state.phaseEnum())

        val confirmed = RiskEngine.applyAction(
            redeployed.state,
            RiskAction(senderId = p1.id, actionType = RiskActionTypes.CONFIRM_REINFORCE),
        )
        assertTrue(confirmed.accepted)
        assertEquals(RiskPhase.ATTACK, confirmed.state.phaseEnum())
        assertTrue(confirmed.state.turnReinforcements.isEmpty())
    }

    @Test
    fun disconnectGraceTimerAutoBotTakeoverHostKickAndSeatReclaimWorkCorrectly() {
        val seats = listOf(
            LobbySeat("host", "Host", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("guest1", "Guest One", 1, ready = true, host = false, avatarId = 1, isBot = false),
            LobbySeat("guest2", "Guest Two", 2, ready = true, host = false, avatarId = 2, isBot = false),
        )
        val initial = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.ONLINE,
            defaultBotDifficulty = RiskBotDifficulty.HARD,
            sessionId = "RECONN1",
            random = Random(101),
        )
        assertEquals(RiskBotDifficulty.HARD, initial.defaultBotDifficultyEnum())
        assertTrue(initial.playerById("guest1")!!.originalHumanSeat)
        assertFalse(initial.playerById("guest1")!!.isBot)

        val t0 = 1_000_000L
        // 1. Guest1 disconnects -> starts 1:30 grace period, remains human until 90s passes
        val disc = RiskEngine.markPlayerDisconnected(initial, "guest1", nowEpochMs = t0)
        assertEquals(t0, disc.playerById("guest1")!!.disconnectedAtEpochMs)
        assertFalse(disc.playerById("guest1")!!.isBot)

        // 2. At +89s, grace timer has not expired yet
        val beforeExpiry = RiskEngine.processExpiredDisconnects(disc, nowEpochMs = t0 + 89_000L)
        assertEquals(disc.revision, beforeExpiry.revision)
        assertFalse(beforeExpiry.playerById("guest1")!!.isBot)

        // 3. Reconnecting within 1:30 clears disconnectedAtEpochMs
        val reconnected = RiskEngine.markPlayerReconnected(beforeExpiry, "guest1")
        assertEquals(null, reconnected.playerById("guest1")!!.disconnectedAtEpochMs)
        assertFalse(reconnected.playerById("guest1")!!.isBot)

        // 4. Disconnect again and advance past 90s -> auto-replaced by HARD bot
        val disc2 = RiskEngine.markPlayerDisconnected(reconnected, "guest1", nowEpochMs = t0 + 100_000L)
        val afterExpiry = RiskEngine.processExpiredDisconnects(disc2, nowEpochMs = t0 + 190_000L)
        val g1After = afterExpiry.playerById("guest1")!!
        assertTrue(g1After.isBot)
        assertEquals(null, g1After.disconnectedAtEpochMs)
        assertEquals(RiskEngine.BOT_REASON_DISCONNECT_TIMEOUT, g1After.replacedByBotReason)
        assertEquals(RiskBotDifficulty.HARD, g1After.botDifficultyEnum())

        // 5. Host kicks guest2 and replaces with bot
        val afterKick = RiskEngine.replacePlayerWithBot(
            afterExpiry,
            playerId = "guest2",
            reason = RiskEngine.BOT_REASON_HOST_KICKED,
        )
        val g2After = afterKick.playerById("guest2")!!
        assertTrue(g2After.isBot)
        assertEquals(RiskEngine.BOT_REASON_HOST_KICKED, g2After.replacedByBotReason)

        // 6. Firestore codec round-trips all new seat-lifecycle & bot difficulty fields
        val encoded = RiskStateCodec.encodeStateToFirestoreMap(afterKick)
        val decoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = afterKick.sessionId,
            turnNumber = afterKick.turnNumber,
            phase = afterKick.phase,
            revision = afterKick.revision,
            map = encoded,
        )
        assertNotNull(decoded)
        assertEquals(RiskBotDifficulty.HARD, decoded!!.defaultBotDifficultyEnum())
        assertEquals(RiskEngine.BOT_REASON_DISCONNECT_TIMEOUT, decoded.playerById("guest1")!!.replacedByBotReason)
        assertEquals(RiskEngine.BOT_REASON_HOST_KICKED, decoded.playerById("guest2")!!.replacedByBotReason)
        assertTrue(decoded.playerById("guest1")!!.originalHumanSeat)

        // 7. Returning player reclaims their seat from the replacement bot
        val reclaimed = RiskEngine.reclaimSeatFromBot(afterKick, "guest1")
        val g1Reclaimed = reclaimed.playerById("guest1")!!
        assertFalse(g1Reclaimed.isBot)
        assertEquals(null, g1Reclaimed.replacedByBotReason)
        assertEquals(null, g1Reclaimed.disconnectedAtEpochMs)
    }

    @Test
    fun botDifficultyTiersEasyMediumHardAdvanceMatchesWithoutStalling() {
        val seats = listOf(
            LobbySeat("b_easy", "Easy Bot", 0, ready = true, host = true, avatarId = 0, isBot = true, botDifficulty = RiskBotDifficulty.EASY.name),
            LobbySeat("b_med", "Medium Bot", 1, ready = true, host = false, avatarId = 1, isBot = true, botDifficulty = null),
            LobbySeat("b_hard", "Hard Bot", 2, ready = true, host = false, avatarId = 2, isBot = true, botDifficulty = RiskBotDifficulty.HARD.name),
        )
        var state = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.SECRET_MISSIONS,
            defaultBotDifficulty = RiskBotDifficulty.MEDIUM,
            random = Random(303),
        )
        assertEquals(RiskBotDifficulty.EASY, state.playerById("b_easy")!!.botDifficultyEnum())
        assertEquals(RiskBotDifficulty.MEDIUM, state.playerById("b_med")!!.botDifficultyEnum())
        assertEquals(RiskBotDifficulty.HARD, state.playerById("b_hard")!!.botDifficultyEnum())

        val rng = Random(303)
        var steps = 0
        while (steps < 60 && state.phaseEnum() != RiskPhase.GAME_OVER) {
            val action = RiskBotAi.chooseNextAction(state, rng)
            assertNotNull("Bot returned null at step $steps (${state.phase})", action)
            val outcome = RiskEngine.applyAction(state, action!!, rng)
            assertTrue("Bot action rejected at step $steps: ${outcome.errorMessage}", outcome.accepted)
            state = outcome.state
            steps++
        }
        assertTrue("Expected mixed-difficulty bots to advance turns smoothly", state.revision >= 30)
    }
}

