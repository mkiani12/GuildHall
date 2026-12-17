package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowHelplessState
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DowFoodPhaseAndSearchNoiseTest {

    private class DeterministicDieRandom(private val nextIntValues: IntArray) : Random() {
        private var idx = 0
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(from: Int, until: Int): Int {
            val raw = nextIntValues[idx.coerceAtMost(nextIntValues.lastIndex)]
            idx++
            return raw.coerceIn(from, until - 1)
        }
    }

    @Test
    fun foodPhaseConsumesOneFoodPerTwoSurvivorsAndTriggersStarvationWhenShort() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 2026L, crossroadsEnabled = false),
            sessionId = "dow_food_phase_unit",
        )
        // Put 2 survivors per player in the Colony (4 total) + 1 helpless survivor = 5 mouths -> ceil(5 / 2) = 3 food required.
        val allInColonyPlayers = base.players.map { p ->
            p.copy(survivors = p.survivors.take(2).map { it.copy(locationId = DowBoard.COLONY_ID) })
        }
        val fiveMouthsState = base.copy(
            phase = DowPhase.COLONY_PHASE.name,
            currentCrisisId = null,
            players = allInColonyPlayers,
            colony = base.colony.copy(
                food = 4,
                morale = 6,
                starvation = 0,
                helplessPeople = listOf(
                    DowHelplessState(instanceId = "h1", nameEn = "Child", nameFa = "کودک", portraitSeed = 1, status = "IN_CARE"),
                ),
                improvements = emptyList(),
            ),
        )
        assertEquals(3, DowEngine.requiredFood(fiveMouthsState))

        // 1) Sufficient food (4 >= 3): consumes 3 food, leaves 1 food, no starvation
        val fedOutcome = DowEngine.applyAction(
            fiveMouthsState,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            Random(42L),
        )
        assertTrue(fedOutcome.accepted)
        val fedReport = fedOutcome.colonyReport
        assertNotNull(fedReport)
        assertFalse(fedReport!!.starved)
        assertEquals(5, fedReport.mouthsToFeed)
        assertEquals(3, fedReport.foodRequired)
        assertEquals(4, fedReport.foodAvailableBefore)
        assertEquals(3, fedReport.foodPaid)
        assertEquals(0, fedReport.starvationMoraleLost)
        assertEquals(1, fedOutcome.state.colony.food)
        assertEquals(0, fedOutcome.state.colony.starvation)
        // Presentation checkpoints preserve the food step before the next round starts.
        assertEquals(fedReport.completedSteps, fedReport.frames.size)
        assertEquals(1, fedReport.frames.first().colony.food)
        assertEquals(DowPhase.COLONY_PHASE, fedReport.frames.first().phaseEnum())
        assertEquals(fedOutcome.state, fedReport.frames.last())

        // 2) Insufficient food (1 < 3): triggers starvation token #1 and -1 morale penalty
        val starvingState = fiveMouthsState.copy(
            colony = fiveMouthsState.colony.copy(food = 1, morale = 6, starvation = 0),
        )
        val starveOutcome = DowEngine.applyAction(
            starvingState,
            DowAction(senderId = "p1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            Random(42L),
        )
        assertTrue(starveOutcome.accepted)
        val starveReport = starveOutcome.colonyReport
        assertNotNull(starveReport)
        assertTrue(starveReport!!.starved)
        assertEquals(5, starveReport.mouthsToFeed)
        assertEquals(3, starveReport.foodRequired)
        assertEquals(1, starveReport.foodAvailableBefore)
        assertEquals(0, starveReport.foodPaid)
        assertEquals(1, starveReport.starvationTokensAfter)
        assertEquals(1, starveReport.starvationMoraleLost)
        assertEquals(1, starveOutcome.state.colony.starvation)
        assertEquals(5, starveOutcome.state.colony.morale)
        assertTrue(starveOutcome.state.log.any { it.category == "STARVATION" })
    }

    @Test
    fun locationSearchDrawsFromLocationDeckAndRollsNoiseDieWithZombieLureOutcome() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 3033L, crossroadsEnabled = false),
            sessionId = "dow_search_noise_die_unit",
        )
        val p1 = base.players.first()
        val searcher = p1.survivors.first().copy(locationId = DowBoard.HOSPITAL)
        val die6 = DowDieInstance(id = "die_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val hospitalBefore = (base.locations[DowBoard.HOSPITAL] ?: DowLocationState(DowBoard.HOSPITAL))
            .copy(zombies = 0, noise = 0)
        val topTwoCards = hospitalBefore.itemDeck.take(2)
        assertEquals(2, topTwoCards.size)

        val prepared = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(searcher) + p1.survivors.drop(1),
                    dice = listOf(die6),
                    unusedDice = listOf(6),
                ),
            ) + base.players.drop(1),
            locations = base.locations + (DowBoard.HOSPITAL to hospitalBefore),
        )

        // Search at Hospital reveals the first card; making noise then reveals the second.
        val searchOutcome = DowEngine.applyAction(
            prepared,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = searcher.instanceId,
                dieId = die6.id,
                noise = 0,
            ),
        )
        assertTrue(searchOutcome.accepted)
        assertTrue(searchOutcome.rolls.isEmpty())
        assertEquals(listOf(topTwoCards[0]), searchOutcome.state.pendingSearch?.drawnItemIds)
        val makeNoise = DowEngine.applyAction(
            searchOutcome.state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = searcher.instanceId,
            ),
        )
        assertTrue(makeNoise.errorMessage, makeNoise.accepted)
        assertEquals(topTwoCards, makeNoise.state.pendingSearch?.drawnItemIds)
        assertEquals(1, makeNoise.state.pendingSearch?.noiseAdded)
        assertEquals(1, makeNoise.state.locations.getValue(DowBoard.HOSPITAL).noise)

        // Resolve search with Noise Die rolling 2 (<= 3 with noise -> lures +1 zombie to Hospital)
        val luredOutcome = DowEngine.applyAction(
            makeNoise.state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = 0,
            ),
            DeterministicDieRandom(intArrayOf(2)),
        )
        assertTrue(luredOutcome.accepted)
        val luredRoll = luredOutcome.state.lastNoiseDieRoll
        assertNotNull(luredRoll)
        assertEquals(DowBoard.HOSPITAL, luredRoll!!.locationId)
        assertEquals(topTwoCards[0], luredRoll.keptItemId)
        assertEquals(2, luredRoll.dieValue)
        assertEquals(1, luredRoll.noiseTokensUsed)
        assertTrue(luredRoll.zombieLured)
        assertEquals(1, luredOutcome.state.locations.getValue(DowBoard.HOSPITAL).zombies)
        assertTrue(topTwoCards[0] in luredOutcome.state.players.first().hand)
        assertEquals(topTwoCards[1], luredOutcome.state.locations.getValue(DowBoard.HOSPITAL).itemDeck.last())
        assertTrue(luredOutcome.rolls.any { it.label == "Noise Die" && it.face == "ZOMBIE_LURED" })

        // Resolve same pending search with Noise Die rolling 6 (> 3 -> quiet rummage, 0 zombies lured)
        val quietOutcome = DowEngine.applyAction(
            makeNoise.state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = 0,
            ),
            DeterministicDieRandom(intArrayOf(6)),
        )
        assertTrue(quietOutcome.accepted)
        val quietRoll = quietOutcome.state.lastNoiseDieRoll
        assertNotNull(quietRoll)
        assertEquals(6, quietRoll!!.dieValue)
        assertFalse(quietRoll.zombieLured)
        assertEquals(0, quietOutcome.state.locations.getValue(DowBoard.HOSPITAL).zombies)
        assertTrue(quietOutcome.rolls.any { it.label == "Noise Die" && it.face == "QUIET" })
    }
}
