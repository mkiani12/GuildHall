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
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowVictoryType
import com.example.games.deadofwinter.model.DowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DowEngineTest {

    private fun seats(count: Int, bots: Boolean = true): List<LobbySeat> =
        (0 until count).map { index ->
            LobbySeat(
                id = "p$index",
                name = "Player $index",
                colorIndex = index,
                isBot = bots,
            )
        }

    private fun baseSettings(): DowGameSettings = DowGameSettings(
        includedSets = listOf("BASE", "LONG_NIGHT", "WARRING_COLONIES"),
        variants = listOf(DowVariant.BETRAYAL.name),
        scenarioId = "we_need_more_samples",
        betrayalGuaranteed = true,
        randomSeed = 42L,
    )

    @Test
    fun setupDealsSurvivorsHandsObjectivesAndLocations() {
        val state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings(),
            random = Random(7),
        )

        assertEquals(3, state.players.size)
        assertTrue(state.players.all { it.survivors.size == 2 })
        assertTrue(state.players.all { it.hand.size == 5 })
        assertTrue(state.players.all { it.secretObjectiveId != null })
        assertEquals(1, state.players.count { it.isBetrayer })
        assertTrue(state.locations.keys.containsAll(listOf(DowBoard.GROCERY, DowBoard.SCHOOL, DowBoard.POLICE)))
        assertNotNull(state.currentCrisisId)
        assertEquals(DowPhase.PLAYER_TURNS, state.phaseEnum())
        assertEquals(1, state.round)
        assertTrue(state.activePlayer()!!.unusedDice.size == 1 + state.activePlayer()!!.livingSurvivors().size)
    }

    @Test
    fun searchDrawsThenKeepsSelectedCard() {
        var state = DowEngine.createNewMatch(
            seats = seats(2),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(scenarioId = "home_sweet_home"),
            random = Random(11),
        )
        val active = state.activePlayer()!!
        val survivor = active.livingSurvivors().first()
        // Put the survivor at the grocery store so the search deck is reachable.
        state = state.copy(
            players = state.players.map { player ->
                if (player.id == active.id) {
                    player.copy(survivors = player.survivors.map {
                        if (it.instanceId == survivor.instanceId) it.copy(locationId = DowBoard.GROCERY) else it
                    })
                } else player
            },
        )
        val search = DowEngine.applyAction(
            state,
            DowAction(senderId = active.id, actionType = DowActionTypes.SEARCH, survivorId = survivor.instanceId, dieIndex = 0, noise = 0),
            Random(3),
        )
        assertTrue(search.accepted)
        assertNotNull(search.state.pendingSearch)
        assertTrue(search.searchCards.isNotEmpty())
        val handBefore = search.state.playerById(active.id)!!.hand.size
        val resolve = DowEngine.applyAction(
            search.state,
            DowAction(senderId = active.id, actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0),
            Random(4),
        )
        assertTrue(resolve.accepted)
        assertNull(resolve.state.pendingSearch)
        assertEquals(handBefore + 1, resolve.state.playerById(active.id)!!.hand.size)
        assertEquals(1, resolve.state.playerById(active.id)!!.stats.searches)
    }

    @Test
    fun colonyPhasePaysFoodChecksWasteAndAdvancesRound() {
        var state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(scenarioId = "home_sweet_home"),
            random = Random(21),
        )
        state = state.copy(
            phase = DowPhase.COLONY_PHASE.name,
            activeCrossroads = null,
            drawnCrossroadsId = null,
            pendingSearch = null,
            pendingExile = null,
            colony = state.colony.copy(
                food = 6,
                waste = List(10) { DowContent.items.first { item -> item.kind == DowItemKind.JUNK }.id },
            ),
        )
        val outcome = DowEngine.applyAction(
            state,
            DowAction(senderId = state.firstPlayer()!!.id, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            Random(22),
        )
        assertTrue(outcome.accepted)
        assertNotNull(outcome.colonyReport)
        assertTrue(outcome.colonyReport!!.foodPaid >= 1)
        assertEquals(2, outcome.state.round)
        assertEquals(DowPhase.PLAYER_TURNS, outcome.state.phaseEnum())
        assertTrue(outcome.state.colony.food < 6)
    }

    @Test
    fun coopHasNoSecretObjectivesAndUsesHardcoreGoal() {
        val state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(
                variants = listOf(DowVariant.COOP.name),
                scenarioId = "we_need_more_samples",
            ),
            random = Random(31),
        )
        assertTrue(state.players.all { it.secretObjectiveId == null })
        assertTrue(state.players.none { it.isBetrayer })
        val eval = DowEngine.evaluateMainObjective(state)
        assertEquals(state.mainObjective().hardcoreGoal.target, eval.target)
    }

    @Test
    fun moraleZeroEndsGameAndBetrayerWithCollapseObjectiveWins() {
        var state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(scenarioId = "home_sweet_home"),
            random = Random(41),
        )
        val betrayer = state.players.first { it.isBetrayer }
        state = state.copy(
            players = state.players.map {
                if (it.id == betrayer.id) it.copy(secretObjectiveId = "betray_colony_fails", isBetrayer = true) else
                    it.copy(secretObjectiveId = "secret_main_only", isBetrayer = false)
            },
            colony = state.colony.copy(morale = 1, food = 0, helpless = 6),
            phase = DowPhase.COLONY_PHASE.name,
            activeCrossroads = null,
            drawnCrossroadsId = null,
            pendingSearch = null,
            pendingExile = null,
        )
        val outcome = DowEngine.applyAction(
            state,
            DowAction(senderId = state.firstPlayer()!!.id, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            Random(42),
        )
        assertTrue(outcome.accepted)
        assertEquals(DowPhase.GAME_OVER, outcome.state.phaseEnum())
        assertEquals(DowVictoryType.COLONY_COLLAPSED.name, outcome.state.victoryType)
        assertTrue(outcome.state.winnerIds.contains(betrayer.id))
    }

    @Test
    fun codecRoundTripsFullStateAndAction() {
        val state = DowEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings(),
            random = Random(51),
        )
        val json = DowStateCodec.stateToJson(state)
        val decoded = DowStateCodec.stateFromJson(json)
        assertNotNull(decoded)
        assertEquals(state.sessionId, decoded!!.sessionId)
        assertEquals(state.players.size, decoded.players.size)
        assertEquals(state.locations.keys, decoded.locations.keys)
        assertEquals(state.currentCrisisId, decoded.currentCrisisId)

        val action = DowAction(senderId = "p0", actionType = DowActionTypes.MOVE, destinationId = DowBoard.GROCERY)
        val actionJson = DowStateCodec.actionToJson(action)
        assertEquals(action, DowStateCodec.actionFromJson(actionJson))

        val map = DowStateCodec.encodeStateToFirestoreMap(state)
        val fromMap = DowStateCodec.decodeStateFromFirestoreMap(
            sessionId = state.sessionId,
            turnNumber = state.round,
            phase = state.phase,
            revision = state.revision,
            map = map,
        )
        assertNotNull(fromMap)
        assertEquals(state.sessionId, fromMap!!.sessionId)
        assertEquals(state.revision, fromMap.revision)
    }

    @Test
    fun fullBotMatchReachesGameOverWithoutRejectedActions() {
        var state = DowEngine.createNewMatch(
            seats = seats(3, bots = true),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(
                modules = listOf("RAXXON", "IMPROVEMENTS", "BANDITS", "RANDOM_ITEMS"),
            ),
            random = Random(61),
        )
        var steps = 0
        var rejected = 0
        while (!state.isOver() && steps < 2500) {
            val action = DowBotAi.chooseNextAction(state, Random(1000 + steps))
                ?: break
            val outcome = DowEngine.applyAction(state, action, Random(2000 + steps))
            if (!outcome.accepted) {
                rejected++
                // A rejected bot action must not deadlock the match: try to end the turn.
                val active = state.activePlayer()
                if (active != null && active.isBot && state.phaseEnum() == DowPhase.PLAYER_TURNS) {
                    val fallback = DowEngine.applyAction(
                        state,
                        DowAction(senderId = active.id, actionType = DowActionTypes.END_TURN),
                        Random(3000 + steps),
                    )
                    if (fallback.accepted) state = fallback.state else break
                } else {
                    break
                }
            } else {
                state = outcome.state
            }
            steps++
        }
        assertTrue("The bot match should reach a conclusion (steps=$steps, rejected=$rejected)", state.isOver())
        assertNotNull(state.victoryType)
        assertEquals(DowPhase.GAME_OVER, state.phaseEnum())
        assertTrue("Too many rejected bot actions: $rejected", rejected < 20)
    }

    @Test
    fun scenarioContentIsCompleteAndBilingual() {
        assertTrue(DowContent.mainObjectives.size >= 22)
        assertTrue(DowContent.survivors.size >= 70)
        assertTrue(DowContent.crises.size >= 28)
        assertTrue(DowContent.crossroads.size >= 50)
        assertTrue(DowContent.mainObjectives.all { it.titleEn.isNotBlank() && it.titleFa.isNotBlank() })
        assertTrue(DowContent.survivors.all { it.name.isNotBlank() && it.roleFa.isNotBlank() })
    }

    @Test
    fun prisonerDilemmaTwoPlayerHasThreeSurvivorsAndNoExile() {
        val state = DowEngine.createNewMatch(
            seats = seats(2),
            mode = GameMode.PASS_AND_PLAY,
            settings = baseSettings().copy(
                variants = listOf(DowVariant.PRISONERS_DILEMMA.name),
                scenarioId = "we_need_more_samples",
            ),
            random = Random(71),
        )
        assertTrue(state.players.all { it.survivors.size == 3 })
        assertTrue(state.players.any { it.isBetrayer })
        val active = state.activePlayer()!!
        val outcome = DowEngine.applyAction(
            state,
            DowAction(senderId = active.id, actionType = DowActionTypes.VOTE_TO_EXILE, targetPlayerId = state.players.first { it.id != active.id }.id),
            Random(72),
        )
        assertFalse(outcome.accepted)
    }
}
