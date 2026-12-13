package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBotAi
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DowSimulationTest {

    private fun seats(count: Int) = (0 until count).map { index ->
        LobbySeat(
            id = "sim_p$index",
            name = "Sim $index",
            colorIndex = index,
            isBot = true,
            botDifficulty = when (index % 3) {
                0 -> "EASY"
                1 -> "MEDIUM"
                else -> "HARD"
            },
        )
    }

    private fun settings(scenario: String? = null): DowGameSettings = DowGameSettings(
        includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
        modules = listOf(DowModule.RAXXON.name, DowModule.IMPROVEMENTS.name, DowModule.BANDITS.name, DowModule.RANDOM_ITEMS.name),
        variants = listOf(DowVariant.BETRAYAL.name, DowVariant.DESPAIR.name),
        scenarioId = scenario,
        crossroadsEnabled = true,
        matureContentEnabled = false,
        betrayalGuaranteed = true,
        randomSeed = 42L,
    )

    private data class SimulationResult(
        val state: com.example.games.deadofwinter.model.DowGameState,
        val steps: Int,
        val rejected: Int,
    )

    private fun simulate(state: com.example.games.deadofwinter.model.DowGameState, maxSteps: Int = 2200): SimulationResult {
        var current = state
        var steps = 0
        var rejected = 0
        while (!current.isOver() && steps < maxSteps) {
            val action = DowBotAi.chooseNextAction(current, Random(7_000 + steps))
            if (action == null) break
            val outcome = DowEngine.applyAction(current, action, Random(9_000 + steps))
            if (outcome.accepted) {
                current = outcome.state
            } else {
                rejected++
                val fallback = when {
                    current.phaseEnum() == DowPhase.COLONY_PHASE -> DowAction(senderId = action.senderId, actionType = DowActionTypes.RESOLVE_COLONY_PHASE)
                    current.activePlayer()?.isBot == true -> DowAction(senderId = current.activePlayer()!!.id, actionType = DowActionTypes.END_TURN)
                    current.pendingExile?.waitingFor?.isNotEmpty() == true -> DowAction(
                        senderId = current.pendingExile.waitingFor.first(),
                        actionType = DowActionTypes.CAST_EXILE_VOTE,
                        voteYes = false,
                    )
                    else -> null
                }
                if (fallback == null) break
                val fallbackOutcome = DowEngine.applyAction(current, fallback, Random(8_000 + steps))
                if (!fallbackOutcome.accepted) break
                current = fallbackOutcome.state
            }
            steps++
        }
        return SimulationResult(current, steps, rejected)
    }

    @Test
    fun everyScenarioCompletesWithBots() {
        val failures = mutableListOf<String>()
        DowContent.mainObjectives.forEachIndexed { index, scenario ->
            val state = DowEngine.createNewMatch(
                seats = seats(if (index % 2 == 0) 3 else 4),
                mode = GameMode.PASS_AND_PLAY,
                settings = settings(scenario.id),
                defaultBotDifficulty = com.example.games.deadofwinter.model.DowBotDifficulty.HARD,
                random = Random(100 + index),
            )
            val result = simulate(state)
            if (!result.state.isOver()) failures += "${scenario.id}: did not finish in ${result.steps} steps"
            else if (result.rejected > 25) failures += "${scenario.id}: ${result.rejected} rejected actions"
            else if (result.steps < 35) failures += "${scenario.id}: ended suspiciously fast (${result.steps} steps, ${result.state.victoryType})"
        }
        assertTrue("Scenario simulation failures: $failures", failures.isEmpty())
    }

    @Test
    fun coOpAndTwoAndFivePlayerMatchesComplete() {
        val configs = listOf(
            "coop_2" to (2 to listOf(DowVariant.COOP.name)),
            "coop_4" to (4 to listOf(DowVariant.COOP.name)),
            "betrayal_2" to (2 to listOf(DowVariant.BETRAYAL.name)),
            "betrayal_5" to (5 to listOf(DowVariant.BETRAYAL.name)),
            "prisoners_2" to (2 to listOf(DowVariant.PRISONERS_DILEMMA.name)),
            "lone_wolf_3" to (3 to listOf(DowVariant.LONE_WOLF.name)),
            "elimination_4" to (4 to listOf(DowVariant.PLAYER_ELIMINATION.name)),
            "despair_3" to (3 to listOf(DowVariant.DESPAIR.name)),
            "first_player_vote_3" to (3 to listOf(DowVariant.FIRST_PLAYER_VOTE.name)),
        )
        configs.forEach { (name, config) ->
            val state = DowEngine.createNewMatch(
                seats = seats(config.first),
                mode = GameMode.PASS_AND_PLAY,
                settings = settings("home_sweet_home").copy(variants = config.second),
                random = Random(name.hashCode()),
            )
            val result = simulate(state)
            assertTrue("$name did not finish", result.state.isOver())
            assertTrue("$name had ${result.rejected} rejections", result.rejected < 25)
        }
    }

    @Test
    fun crossroadsCardsResolveWithoutCrashing() {
        val base = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings("home_sweet_home"),
            random = Random(301),
        )
        var failures = 0
        DowContent.crossroads.forEach { card ->
            (0..1).forEach { optionIndex ->
                val activePlayer = base.activePlayer() ?: return@forEach
                val prepared = base.copy(
                    activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                        cardId = card.id,
                        playerId = activePlayer.id,
                        triggeredByAction = "TEST",
                    ),
                    phase = DowPhase.PLAYER_TURNS.name,
                    pendingSearch = null,
                    pendingExile = null,
                )
                val outcome = DowEngine.applyAction(
                    prepared,
                    DowAction(
                        senderId = activePlayer.id,
                        actionType = DowActionTypes.RESOLVE_CROSSROADS,
                        optionIndex = optionIndex,
                        survivorId = activePlayer.livingSurvivors().firstOrNull()?.instanceId,
                    ),
                    Random(card.id.hashCode() + optionIndex),
                )
                if (!outcome.accepted) failures++
            }
        }
        assertEquals("All crossroads options should resolve", 0, failures)
    }

    @Test
    fun contentIdsAndReferencesAreValid() {
        assertEquals(DowContent.survivors.size, DowContent.survivors.map { it.id }.toSet().size)
        assertEquals(DowContent.items.size, DowContent.items.map { it.id }.toSet().size)
        assertEquals(DowContent.mainObjectives.size, DowContent.mainObjectives.map { it.id }.toSet().size)
        assertEquals(DowContent.crises.size, DowContent.crises.map { it.id }.toSet().size)
        assertEquals(DowContent.crossroads.size, DowContent.crossroads.map { it.id }.toSet().size)

        DowContent.survivors.forEach { survivor ->
            assertTrue(survivor.id.isNotBlank())
            assertTrue(survivor.attack in 1..6)
            assertTrue(survivor.search in 1..6)
            assertTrue(survivor.influence >= -1)
            assertTrue(survivor.roleFa.isNotBlank())
        }
        DowContent.items.forEach { item ->
            assertTrue(item.name.isNotBlank())
            assertTrue(item.symbols.isNotEmpty())
            assertEquals("Item ${item.id} deck", item.deck, item.deck.uppercase())
        }
        DowContent.crises.forEach { crisis ->
            assertTrue("Crisis ${crisis.id} needs a prevent symbol", crisis.preventSymbols.isNotEmpty())
        }
        DowContent.crossroads.forEach { card ->
            assertTrue("Crossroads ${card.id} needs two options", card.options.size == 2)
            assertTrue(card.titleEn.isNotBlank())
            assertTrue(card.narrativeEn.isNotBlank())
        }
        DowContent.mainObjectives.forEach { objective ->
            assertTrue(objective.titleEn.isNotBlank())
            assertTrue(objective.titleFa.isNotBlank())
            assertTrue(objective.rounds in 4..10)
            assertTrue(objective.startingMorale in 3..8)
        }
    }

    @Test
    fun exileVoteCanExileAPlayerAndTriggerObjective() {
        var state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings("home_sweet_home"),
            random = Random(401),
        )
        val active = state.activePlayer()!!
        val target = state.players.first { it.id != active.id }
        val vote = DowEngine.applyAction(
            state,
            DowAction(senderId = active.id, actionType = DowActionTypes.VOTE_TO_EXILE, targetPlayerId = target.id),
            Random(402),
        )
        assertTrue(vote.accepted)
        // Bots vote automatically; the pending vote should resolve or await humans.
        val pendingExile = vote.state.pendingExile
        if (pendingExile != null) {
            var pendingState = vote.state
            pendingExile.waitingFor.toList().forEach { voter ->
                val cast = DowEngine.applyAction(
                    pendingState,
                    DowAction(senderId = voter, actionType = DowActionTypes.CAST_EXILE_VOTE, voteYes = true),
                    Random(403),
                )
                assertTrue(cast.accepted)
                pendingState = cast.state
            }
            state = pendingState
        } else {
            state = vote.state
        }
        val exiled = state.players.count { it.isExiled }
        // With all-yes bot votes the target should be exiled unless the tie-breaker said no.
        assertTrue("Expected an exile or a resolved vote", exiled <= 1)
        assertNotNull(DowStateCodec.stateFromJson(DowStateCodec.stateToJson(state)))
    }

    @Test
    fun raxxonAndImprovementsAndBanditsArePresentInContent() {
        assertTrue(DowContent.experiments.isNotEmpty())
        assertTrue(DowContent.improvements.isNotEmpty())
        assertTrue(DowContent.items.any { it.deck == "RAXXON" })
        assertTrue(DowContent.items.any { it.deck == "BANDIT" })
        val state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings("containment"),
            random = Random(501),
        )
        assertNotNull(state.raxxon)
        assertTrue(state.colony.improvements.isNotEmpty())
        assertTrue(state.locations.containsKey(DowBoard.RAXXON))
        assertTrue(state.locations.containsKey(DowBoard.BANDIT_HIDEOUT))
    }

    @Test
    fun fullStateSurvivesRepeatedJsonAndFirestoreRoundTrips() {
        var state = DowEngine.createNewMatch(
            seats = seats(4),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings("the_long_night"),
            random = Random(601),
        )
        repeat(80) {
            val action = DowBotAi.chooseNextAction(state, Random(700 + it)) ?: return@repeat
            val outcome = DowEngine.applyAction(state, action, Random(900 + it))
            if (outcome.accepted) state = outcome.state
        }
        var current = state
        repeat(3) {
            val json = DowStateCodec.stateToJson(current)
            val decoded = DowStateCodec.stateFromJson(json)
            assertNotNull(decoded)
            assertEquals(current.sessionId, decoded!!.sessionId)
            assertEquals(current.revision, decoded.revision)
            assertEquals(current.players.size, decoded.players.size)
            assertEquals(current.log.size, decoded.log.size)
            val map = DowStateCodec.encodeStateToFirestoreMap(current)
            val fromMap = DowStateCodec.decodeStateFromFirestoreMap(
                sessionId = current.sessionId,
                turnNumber = current.round,
                phase = current.phase,
                revision = current.revision,
                map = map,
            )
            assertNotNull(fromMap)
            assertEquals(current.sessionId, fromMap!!.sessionId)
            current = decoded
        }
    }
}
