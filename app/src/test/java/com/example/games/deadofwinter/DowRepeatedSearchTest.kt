package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPhase
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rulebook search flow:
 * 1. Spend one action die to search and reveal the first card.
 * 2. While the search is pending, either keep a revealed card or make noise (1 noise token in an
 *    empty space at the location, max 3 at a location) to reveal another card.
 * 3. Each new search at the same location spends another action die.
 */
class DowRepeatedSearchTest {

    private class FixedRandom(private val values: IntArray) : Random() {
        private var index = 0
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(from: Int, until: Int): Int {
            val raw = values[index.coerceAtMost(values.lastIndex)]
            index++
            return raw.coerceIn(from, until - 1)
        }
    }

    private fun baseState(seed: Long = 9100L): DowGameState = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p0", "Aria", 0, host = true),
            LobbySeat("p1", "Bram", 1),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(
            randomSeed = seed,
            scenarioId = "home_sweet_home",
            crossroadsEnabled = false,
        ),
        sessionId = "dow_search_noise_$seed",
    )

    private fun prepared(noise: Int = 0, diceRanks: List<Int> = listOf(6, 6, 5, 4)): DowGameState {
        val base = baseState()
        val active = base.players.first { it.id == "p0" }
        val nonSpecialist = DowContent.survivors.first { it.abilityKind != DowAbilityKind.SEARCH_EXTRA }
        val survivor = active.livingSurvivors().first().copy(
            cardId = nonSpecialist.id,
            locationId = DowBoard.GROCERY,
        )
        val dice = diceRanks.mapIndexed { index, rank ->
            DowDieInstance(
                id = "die_test_$index",
                kindId = DowDiceSystem.ACTION_STANDARD,
                faceId = "${DowDiceSystem.ACTION_STANDARD}_f$rank",
                rank = rank,
                spent = false,
            )
        }
        val deck = DowContent.items.map { it.id }.take(12)
        val grocery = (base.locations[DowBoard.GROCERY] ?: DowLocationState(DowBoard.GROCERY)).copy(
            zombies = 0,
            specialZombies = 0,
            barricades = 0,
            bandits = 0,
            noise = noise,
            itemDeck = deck,
        )
        val player = active.copy(
            survivors = listOf(survivor) + active.survivors.drop(1),
            dice = dice,
            unusedDice = dice.map { it.rank },
            usedDice = emptyList(),
        )
        val quietLocations = base.locations.mapValues { (id, location) ->
            if (id == DowBoard.GROCERY) grocery else location.copy(noise = 0, bandits = 0)
        }
        return base.copy(
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            drawnCrossroadsId = null,
            pendingSearch = null,
            pendingScavenge = null,
            pendingExile = null,
            pendingBite = null,
            activePanic = null,
            players = listOf(player) + base.players.filter { it.id != "p0" },
            locations = quietLocations,
            colony = base.colony.copy(noise = 0),
        )
    }

    private fun search(state: DowGameState, dieIndex: Int = 0): DowGameState {
        val survivorId = state.players.first().survivors.first().instanceId
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieIndex = dieIndex,
                autoPick = false,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state
    }

    private fun makeNoise(state: DowGameState): DowGameState {
        val survivorId = state.players.first().survivors.first().instanceId
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = survivorId,
                autoPick = false,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state
    }

    private fun resolve(state: DowGameState, keepIndex: Int = 0): DowGameState {
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = keepIndex,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state
    }

    @Test
    fun firstSearchSpendsOneDieAndRevealsOnlyOneCard() {
        val start = prepared()
        val before = start.playerById("p0")!!
        val searched = search(start)
        val pending = requireNotNull(searched.pendingSearch)
        assertEquals(1, pending.drawnItemIds.size)
        assertEquals(0, pending.noiseAdded)
        val after = requireNotNull(searched.playerById("p0"))
        assertEquals(before.unusedDice.size - 1, after.unusedDice.size)
        assertEquals(before.usedDice.size + 1, after.usedDice.size)
        assertEquals(0, searched.locations.getValue(DowBoard.GROCERY).noise)
    }

    @Test
    fun makingNoiseAddsOneTokenAndRevealsAnotherCardUpToLocationCap() {
        val start = prepared()
        var state = search(start)
        val firstRevealed = state.pendingSearch!!.drawnItemIds.single()
        state = makeNoise(state)
        assertEquals(1, state.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(1, state.pendingSearch!!.noiseAdded)
        assertEquals(2, state.pendingSearch!!.drawnItemIds.size)
        assertEquals(firstRevealed, state.pendingSearch!!.drawnItemIds.first())

        state = makeNoise(state)
        state = makeNoise(state)
        assertEquals(3, state.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(4, state.pendingSearch!!.drawnItemIds.size)

        val survivorId = state.players.first().survivors.first().instanceId
        val fourth = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = survivorId,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertFalse("A location cannot hold more than 3 noise tokens", fourth.accepted)
        assertEquals(4, fourth.state.pendingSearch!!.drawnItemIds.size)
        assertEquals(3, fourth.state.locations.getValue(DowBoard.GROCERY).noise)
    }

    @Test
    fun makingNoiseCannotExceedRemainingEmptyNoiseSpaces() {
        val start = prepared(noise = 2)
        var state = search(start)
        state = makeNoise(state)
        assertEquals(3, state.locations.getValue(DowBoard.GROCERY).noise)
        val survivorId = state.players.first().survivors.first().instanceId
        val extra = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = survivorId,
            ),
        )
        assertFalse(extra.accepted)
        assertEquals(2, extra.state.pendingSearch!!.drawnItemIds.size)
    }

    @Test
    fun resolvingKeepsOneCardReturnsTheRestAndKeepsNoiseTokens() {
        val start = prepared()
        var state = search(start)
        state = makeNoise(state)
        val pending = requireNotNull(state.pendingSearch)
        val keptId = pending.drawnItemIds[1]
        val returnedId = pending.drawnItemIds[0]
        val handBefore = requireNotNull(state.playerById("p0")).hand
        state = resolve(state, keepIndex = 1)
        assertNull(state.pendingSearch)
        val player = requireNotNull(state.playerById("p0"))
        assertEquals(handBefore.count { it == keptId } + 1, player.hand.count { it == keptId })
        assertEquals(handBefore.count { it == returnedId }, player.hand.count { it == returnedId })
        assertEquals(returnedId, state.locations.getValue(DowBoard.GROCERY).itemDeck.last())
        assertEquals(1, state.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(1, state.lastNoiseDieRoll?.noiseTokensUsed)
    }

    @Test
    fun secondSearchAtSameLocationRequiresAndSpendsANewActionDie() {
        val start = prepared(diceRanks = listOf(6, 6, 6))
        var state = resolve(search(start))
        assertEquals(1, state.playerById("p0")!!.usedDice.size)

        // Search again with the second die.
        state = search(state, dieIndex = 0)
        assertEquals(2, state.playerById("p0")!!.usedDice.size)
        assertEquals(1, state.pendingSearch!!.drawnItemIds.size)
        state = resolve(state)

        // With only one die total, a second search must fail rather than reuse the spent die.
        val oneDieStart = prepared(diceRanks = listOf(6))
        val afterFirst = resolve(search(oneDieStart))
        val survivorId = afterFirst.players.first().survivors.first().instanceId
        val second = DowEngine.applyAction(
            afterFirst,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieIndex = 0,
                autoPick = false,
            ),
        )
        assertFalse("A spent action die cannot search again", second.accepted)
        assertNull(second.state.pendingSearch)
        assertEquals(1, afterFirst.playerById("p0")!!.usedDice.size)
    }

    @Test
    fun makeNoiseRequiresAnActivePendingSearch() {
        val start = prepared()
        val survivorId = start.players.first().survivors.first().instanceId
        val outcome = DowEngine.applyAction(
            start,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = survivorId,
            ),
        )
        assertFalse(outcome.accepted)
        assertEquals(0, start.locations.getValue(DowBoard.GROCERY).noise)
    }

    @Test
    fun pendingSearchBlocksOtherActionsUntilKeepOrMoreNoiseResolves() {
        val state = search(prepared())
        val survivorId = state.players.first().survivors.first().instanceId
        val barricade = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p0",
                actionType = DowActionTypes.BARRICADE,
                survivorId = survivorId,
                dieIndex = 0,
            ),
        )
        assertFalse(barricade.accepted)
        assertNotNull(state.pendingSearch)
    }
}
