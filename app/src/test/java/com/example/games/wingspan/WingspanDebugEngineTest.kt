package com.example.games.wingspan

import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugRunner
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.PlacedBird
import com.example.games.wingspan.model.RoundGoal
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.SeatConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WingspanDebugEngineTest {

    @Before
    fun setUp() {
        WingspanDebug.resetForTests()
        WingspanDebugScenarios.resetCacheForTests()
    }

    @Test
    fun everyScenarioBuildsWithValidStateAndInvariants() {
        val infos = WingspanDebugScenarios.allInfos
        assertTrue("expected a rich scenario catalog", infos.size >= 10)
        assertTrue(infos.map { it.id }.distinct().size == infos.size)
        infos.forEach { info ->
            val scenario = WingspanDebugScenarios.build(info.id)
            assertNotNull("scenario ${info.id} failed to build", scenario)
            val violations = WingspanDebug.checkInvariants(scenario!!.state, origin = "test:${info.id}")
            assertTrue("scenario ${info.id} invariant violations: $violations", violations.isEmpty())
            if (info.id.startsWith("game_over")) {
                assertEquals("${info.id} should be finished", GamePhase.GAME_OVER, scenario.state.phase)
            } else {
                assertEquals("${info.id} should be playable", GamePhase.PLAYING, scenario.state.phase)
            }
            assertEquals("${info.id} title", info.titleEn, scenario.info.titleEn)
        }
        // Group filtering covers every scenario.
        val grouped = WingspanDebugScenarios.groups.sumOf { WingspanDebugScenarios.infosForGroup(it).size }
        assertEquals(infos.size, grouped)
        assertEquals(infos.size, WingspanDebugScenarios.infosForGroup("ALL").size)
        assertEquals(null, WingspanDebugScenarios.build("does_not_exist"))
    }

    @Test
    fun scenarioHandsTrayAndDeckNeverDuplicatePlacedOrOtherCards() {
        WingspanDebugScenarios.allInfos.forEach { info ->
            // Completed real games can exhaust the 24-card base pool; the engine's documented
            // fallback then reuses pool cards so draws never stall (content-size limitation).
            if (info.id.startsWith("game_over")) return@forEach
            val state = WingspanDebugScenarios.build(info.id)!!.state
            val placed = state.players.flatMap { p -> p.allPlaced().map { it.cardId } }.toSet()
            val seen = mutableSetOf<String>()
            state.players.forEach { p ->
                p.hand.forEach { id ->
                    assertTrue("${info.id}: hand card $id duplicates a placed bird", id !in placed)
                    assertTrue("${info.id}: hand card $id appears twice across hands", seen.add(id))
                }
            }
            state.tray.forEach { id ->
                assertTrue("${info.id}: tray card $id duplicates a placed bird", id !in placed)
                assertTrue("${info.id}: tray card $id appears in hand/tray", seen.add(id))
            }
            state.deck.forEach { id ->
                assertTrue("${info.id}: deck card $id duplicates a placed bird", id !in placed)
                assertTrue("${info.id}: deck card $id appears in hand/tray/deck", seen.add(id))
            }
        }
    }

    @Test
    fun runnerFinishesEveryPlayableScenarioWithoutIssues() {
        WingspanDebugScenarios.allInfos.forEach { info ->
            WingspanDebug.clear()
            val scenario = WingspanDebugScenarios.build(info.id)!!
            val result = WingspanDebugRunner.simulateToEnd(scenario.state, maxSteps = 500)
            assertTrue("${info.id}: did not reach game over (phase=${result.state.phase}, steps=${result.steps})", result.ended)
            assertEquals("${info.id}: rejected actions", 0, result.rejected)
            assertTrue("${info.id}: issues=${result.issues}", result.issues.isEmpty())
            assertEquals("${info.id}: game over phase", GamePhase.GAME_OVER, result.state.phase)
            val expectedResults = if (scenario.state.phase == GamePhase.GAME_OVER) 4 else (5 - scenario.state.round)
            assertEquals("${info.id}: remaining round results", expectedResults, result.state.roundGoalResults.size)
            val scores = WingspanEngine.scoreMatch(result.state)
            assertEquals("${info.id}: score count", result.state.players.size, scores.size)
            assertTrue("${info.id}: log captured", WingspanDebug.snapshot().isNotEmpty())
            scores.forEach { s ->
                assertEquals(
                    "${info.id}: ${s.playerName} breakdown mismatch",
                    s.total,
                    s.birdPoints + s.eggPoints + s.cachedFoodPoints + s.tuckedPoints + s.bonusPoints +
                        s.roundGoalPoints + s.nectarPoints + s.duetBonus + s.extraPoints,
                )
            }
        }
    }

    @Test
    fun botEggAllocationsFollowRoundGoal() {
        val base = WingspanEngine.createMatch(
            matchId = "egg_goal_test",
            seed = 5L,
            expansions = emptySet(),
            seats = listOf(SeatConfig("p", "P", 0, 0xFF2F7D5BL, isBot = true)),
        )
        val placed = { id: String, card: String, eggs: Int -> PlacedBird(id, card, eggs) }
        val player = base.players[0].copy(
            birds = mapOf(
                Habitat.FOREST to listOf(placed("f0", "american_robin", 0)),
                Habitat.GRASSLAND to listOf(placed("g0", "american_goldfinch", 0)),
                Habitat.WETLAND to emptyList(),
            ),
        )
        val eggGrassGoal = base.copy(
            players = listOf(player),
            roundGoals = listOf(
                RoundGoal(RoundGoalType.EGGS_IN_GRASSLAND, GoalScoringMode.BLUE_PER_TARGET),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
            ),
        )
        assertEquals(
            mapOf("g0" to 2),
            WingspanBotAi.chooseEggAllocations(eggGrassGoal, player, 2),
        )

        val spreadPlayer = base.players[0].copy(
            birds = mapOf(
                Habitat.FOREST to listOf(
                    placed("f0", "american_robin", 2),
                    placed("f1", "blue_jay", 0),
                ),
                Habitat.GRASSLAND to listOf(placed("g0", "american_goldfinch", 0)),
                Habitat.WETLAND to emptyList(),
            ),
        )
        val birdsWithEggsGoal = base.copy(
            players = listOf(spreadPlayer),
            roundGoals = listOf(
                RoundGoal(RoundGoalType.BIRDS_WITH_EGGS, GoalScoringMode.GREEN_MAJORITY),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
                RoundGoal(RoundGoalType.TOTAL_BIRDS, GoalScoringMode.BLUE_PER_TARGET),
            ),
        )
        val spread = WingspanBotAi.chooseEggAllocations(birdsWithEggsGoal, spreadPlayer, 2)
        assertEquals(mapOf("f1" to 1, "g0" to 1), spread)
    }

    @Test
    fun debugLoggerCapturesActionsRoundEndsScoringAndInvariantFailures() {
        val base = WingspanDebugScenarios.build("round1_last_turn")!!
        val first = WingspanDebugRunner.stepOnce(base.state, source = "test")
        assertNotNull(first)
        assertTrue(first!!.ok)
        // Round 1's last action should end the round and start round 2.
        assertEquals(2, first.state.round)
        val messages = WingspanDebug.snapshot().map { it.message }
        assertTrue("action log present", messages.any { it.contains("ACCEPTED") || it.contains("Round 1") })
        assertTrue("round transition logged", messages.any { it.contains("Round 1 → 2") })

        // Inject a deliberate invariant failure and make sure it is reported and exported.
        val broken = base.state.copy(
            players = base.state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(food = mapOf(com.example.games.wingspan.model.FoodType.SEED to -2)) else p
            },
        )
        val issues = WingspanDebug.checkInvariants(broken, origin = "test_broken")
        assertTrue(issues.any { it.contains("NEGATIVE_FOOD") })
        assertTrue(WingspanDebug.issues.value.any { it.code == "NEGATIVE_FOOD" })
        assertTrue(WingspanDebug.exportText().contains("NEGATIVE_FOOD"))
    }
}
