package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSearchRequests
import com.example.games.deadofwinter.model.DowSurvivorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Repeat location searches: the first search spends one action die; after it resolves the same
 * player may draw again at that outskirt location without a die, up to four total draws, and every
 * draw after the first adds one noise token.
 *
 * DIE INDEX CONTRACT (proved below): `dieIndex` is an index into the player's *unspent* dice — the
 * same list the UI renders as `unusedDice` — not an index into the canonical `dice` list. Therefore
 * dieIndex N selects `dice.filter { !it.spent }[N]` even when spent dice precede it in `dice`.
 * [DowEngine.takeDie] implements this through `unspentIndices.getOrNull(requestedIndex)`.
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

    private data class Fixture(
        val state: DowGameState,
        val player: DowPlayerState,
        val survivor: DowSurvivorState,
    )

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
        sessionId = "dow_repeat_search_$seed",
    )

    private fun fixture(
        diceRanks: List<Int> = listOf(6, 5, 4, 3),
        diceSpent: List<Boolean> = List(diceRanks.size) { false },
        locationNoise: Int = 0,
        locationZombies: Int = 0,
    ): Fixture {
        val base = baseState()
        val active = base.players.first { it.id == "p0" }
        // Use a known non-specialist so SEARCH_EXTRA bonus cards cannot break the one-card asserts.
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
                spent = diceSpent.getOrElse(index) { false },
            )
        }
        val deck = DowContent.items.map { it.id }.take(12)
        require(deck.size >= 6) { "Repeat-search tests need a location deck of at least six cards." }
        val grocery = (base.locations[DowBoard.GROCERY] ?: DowLocationState(DowBoard.GROCERY)).copy(
            zombies = locationZombies,
            specialZombies = 0,
            barricades = 0,
            bandits = 0,
            noise = locationNoise,
            itemDeck = deck,
        )
        val preparedPlayer = active.copy(
            survivors = listOf(survivor) + active.survivors.drop(1),
            dice = dice,
            unusedDice = dice.filter { !it.spent }.map { it.rank },
            usedDice = dice.filter { it.spent }.map { it.rank },
        )
        val quietLocations = base.locations.mapValues { (id, location) ->
            if (id == DowBoard.GROCERY) grocery else location.copy(noise = 0, bandits = 0)
        }
        val state = base.copy(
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
            players = listOf(preparedPlayer) + base.players.filter { it.id != "p0" },
            locations = quietLocations,
            colony = base.colony.copy(noise = 0),
        )
        return Fixture(state, state.playerById("p0")!!, survivor)
    }

    private fun search(fixture: Fixture, noise: Int = 0, dieIndex: Int = 0): Pair<DowGameState, List<String>> {
        val outcome = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = fixture.survivor.instanceId,
                dieIndex = dieIndex,
                noise = noise,
                autoPick = false,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state to outcome.searchCards
    }

    private fun repeatDraw(fixture: Fixture, state: DowGameState): Pair<DowGameState, List<String>> {
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = fixture.survivor.instanceId,
                autoPick = false,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state to outcome.searchCards
    }

    /** Keeps the first card; a noise die of 6 is always quiet (no walker). */
    private fun resolve(fixture: Fixture, state: DowGameState): DowGameState {
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = 0,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        return outcome.state
    }

    private fun assertSpentSelectedDie(
        before: DowPlayerState,
        after: DowPlayerState,
        dieIndex: Int,
    ) {
        val rank = before.unusedDice[dieIndex]
        assertEquals(before.unusedDice.size - 1, after.unusedDice.size)
        assertEquals(before.usedDice.size + 1, after.usedDice.size)
        assertEquals(
            "The spent die rank must be unusedDice[$dieIndex]",
            before.usedDice.count { it == rank } + 1,
            after.usedDice.count { it == rank },
        )
        assertEquals(
            "Spending by index must remove exactly that entry and preserve order",
            before.unusedDice.filterIndexed { index, _ -> index != dieIndex },
            after.unusedDice,
        )
    }

    // -----------------------------------------------------------------------
    // Repeat search rules
    // -----------------------------------------------------------------------

    @Test
    fun firstDrawUsesTheExistingNoiseBehaviourAndSpendsExactlyOneDie() {
        val fixture = fixture()
        val before = requireNotNull(fixture.state.playerById(fixture.player.id))
        val (searched, cards) = search(fixture, noise = 0, dieIndex = 0)
        val pending = requireNotNull(searched.pendingSearch)

        assertEquals(1, cards.size)
        assertEquals(1, pending.drawnItemIds.size)
        assertEquals("The first draw must not add repeat noise", 0, pending.noiseAdded)
        assertEquals(
            "The first search counts as draw 1",
            1,
            DowEngine.searchDrawsUsedThisTurn(searched, fixture.player.id, DowBoard.GROCERY),
        )
        assertSpentSelectedDie(before, requireNotNull(searched.playerById(fixture.player.id)), dieIndex = 0)

        val resolved = resolve(fixture, searched)
        val noiseRoll = requireNotNull(resolved.lastNoiseDieRoll)
        assertEquals(0, resolved.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(0, noiseRoll.noiseTokensUsed)
        assertFalse(noiseRoll.zombieLured)
    }

    @Test
    fun firstDrawKeepsTheExistingNoiseBoostBehaviour() {
        val fixture = fixture()
        val (searched, cards) = search(fixture, noise = 1, dieIndex = 0)
        val pending = requireNotNull(searched.pendingSearch)
        assertEquals("The chosen +1 noise boost still draws a second card", 2, cards.size)
        assertEquals(1, pending.noiseAdded)
        assertEquals(2, pending.drawnItemIds.size)
    }

    @Test
    fun secondDrawAddsNoiseAndStillGivesACard() {
        val fixture = fixture()
        val (searched, _) = search(fixture, noise = 0, dieIndex = 0)
        var state = resolve(fixture, searched)
        val unusedBefore = requireNotNull(state.playerById(fixture.player.id)).unusedDice

        val (repeated, cards) = repeatDraw(fixture, state)
        val repeatedPending = requireNotNull(repeated.pendingSearch)
        assertEquals(1, cards.size)
        assertEquals(1, repeatedPending.drawnItemIds.size)
        assertEquals("A repeat draw adds 1 noise token", 1, repeatedPending.noiseAdded)
        assertEquals(
            "A repeat draw must not spend another action die",
            unusedBefore,
            requireNotNull(repeated.playerById(fixture.player.id)).unusedDice,
        )
        assertEquals(
            2,
            DowEngine.searchDrawsUsedThisTurn(repeated, fixture.player.id, DowBoard.GROCERY),
        )

        val drawnId = repeatedPending.drawnItemIds.single()
        state = resolve(fixture, repeated)
        assertEquals(1, state.locations.getValue(DowBoard.GROCERY).noise)
        assertEquals(1, requireNotNull(state.lastNoiseDieRoll).noiseTokensUsed)
        assertTrue(requireNotNull(state.playerById(fixture.player.id)).hand.contains(drawnId))
    }

    @Test
    fun fourthDrawIsAllowedAndFifthDrawIsRejected() {
        val fixture = fixture()
        val (searched, _) = search(fixture, noise = 0, dieIndex = 0)
        var state = resolve(fixture, searched)

        repeat(3) { attempt ->
            val (next, _) = repeatDraw(fixture, state)
            assertEquals(
                "Repeat ${attempt + 1} must add one noise token",
                1,
                next.pendingSearch!!.noiseAdded,
            )
            state = resolve(fixture, next)
        }
        assertEquals(
            DowSearchRequests.MAX_DRAWS_PER_LOCATION,
            DowEngine.searchDrawsUsedThisTurn(state, fixture.player.id, DowBoard.GROCERY),
        )
        assertEquals(3, state.locations.getValue(DowBoard.GROCERY).noise)

        val deckBefore = state.locations.getValue(DowBoard.GROCERY).itemDeck
        val unusedBefore = state.playerById(fixture.player.id)!!.unusedDice
        val fifth = DowEngine.applyAction(
            state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = fixture.survivor.instanceId,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertFalse("A fifth repeat draw must be rejected", fifth.accepted)
        assertTrue(fifth.errorMessage.orEmpty().contains("already drawn"))
        assertNull(fifth.state.pendingSearch)
        assertEquals(deckBefore, fifth.state.locations.getValue(DowBoard.GROCERY).itemDeck)
        assertEquals(unusedBefore, fifth.state.playerById(fixture.player.id)!!.unusedDice)

        // A legacy SEARCH request at the cap is also rejected instead of eating another die.
        val legacy = DowEngine.applyAction(
            state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 0,
                noise = 0,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertFalse(legacy.accepted)
        assertEquals(unusedBefore, legacy.state.playerById(fixture.player.id)!!.unusedDice)
    }

    @Test
    fun repeatRejectsBeforeAnySearchPendingSearchAndNonActor() {
        val fixture = fixture()

        val early = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = fixture.survivor.instanceId,
            ),
        )
        assertFalse("A repeat before the first search must be rejected", early.accepted)
        assertTrue(early.errorMessage.orEmpty().contains("action die first"))

        val (searched, _) = search(fixture)
        val pending = DowEngine.applyAction(
            searched,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = fixture.survivor.instanceId,
            ),
        )
        assertFalse("A repeat while a search is pending must be rejected", pending.accepted)
        assertTrue(pending.errorMessage.orEmpty().contains("Resolve the search"))

        val resolved = resolve(fixture, searched)
        val other = resolved.players.first { it.id != fixture.player.id }
        val nonActor = DowEngine.applyAction(
            resolved,
            DowAction(
                senderId = other.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = fixture.survivor.instanceId,
            ),
        )
        assertFalse("A non-active player cannot draw a repeat", nonActor.accepted)
        assertTrue(nonActor.errorMessage.orEmpty().contains("turn"))
    }

    @Test
    fun repeatCounterResetsOnRoundChange() {
        val fixture = fixture()
        val (searched, _) = search(fixture)
        var state = resolve(fixture, searched)
        assertEquals(1, DowEngine.searchDrawsUsedThisTurn(state, fixture.player.id, DowBoard.GROCERY))

        // Feed the colony so the colony phase can advance cleanly to round 2.
        state = state.copy(colony = state.colony.copy(food = 10, waste = emptyList()))

        val endP0 = DowEngine.applyAction(
            state,
            DowAction(senderId = fixture.player.id, actionType = DowActionTypes.END_TURN),
            Random(15),
        )
        assertTrue(endP0.accepted)
        state = endP0.state
        assertNull(
            "Ending the turn must clear the acting player's repeat allowance",
            DowEngine.searchDrawsUsedThisTurn(state, fixture.player.id, DowBoard.GROCERY),
        )

        val endP1 = DowEngine.applyAction(
            state,
            DowAction(senderId = state.activePlayer()!!.id, actionType = DowActionTypes.END_TURN),
            Random(16),
        )
        assertTrue(endP1.accepted)
        state = endP1.state
        assertEquals(DowPhase.COLONY_PHASE, state.phaseEnum())
        // Seed another player's ledger so the round-transition clear is actually exercised.
        state = state.copy(repeatSearchDraws = mapOf("p1|${DowBoard.GROCERY}" to 2))

        val colony = DowEngine.applyAction(
            state,
            DowAction(senderId = state.firstPlayer()!!.id, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            Random(17),
        )
        assertTrue(colony.errorMessage.orEmpty(), colony.accepted)
        state = colony.state
        assertEquals(2, state.round)
        assertTrue("Round change must clear every repeat allowance", state.repeatSearchDraws.isEmpty())
        assertNull(DowEngine.searchDrawsUsedThisTurn(state, fixture.player.id, DowBoard.GROCERY))
    }

    @Test
    fun repeatLedgerSurvivesJsonCodecWithoutCodecChanges() {
        val fixture = fixture()
        val (searched, _) = search(fixture)
        val json = DowStateCodec.stateToJson(searched)
        val decoded = DowStateCodec.stateFromJson(json)
        assertNotNull(decoded)
        assertEquals(searched.repeatSearchDraws, decoded!!.repeatSearchDraws)
        assertEquals(
            1,
            DowEngine.searchDrawsUsedThisTurn(decoded, fixture.player.id, DowBoard.GROCERY),
        )
    }

    // -----------------------------------------------------------------------
    // Die consumption contract
    // -----------------------------------------------------------------------

    @Test
    fun attackZombieSpendsExactlyTheSelectedUnspentDie() {
        val fixture = fixture(diceRanks = listOf(6, 5), locationZombies = 1)
        val before = fixture.state.playerById(fixture.player.id)!!
        val outcome = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 0,
                autoPick = false,
            ),
            Random(21),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        assertSpentSelectedDie(before, outcome.state.playerById(fixture.player.id)!!, dieIndex = 0)
    }

    @Test
    fun barricadeSpendsExactlyTheSelectedUnspentDie() {
        val fixture = fixture(diceRanks = listOf(6, 5, 4))
        val before = fixture.state.playerById(fixture.player.id)!!
        val outcome = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.BARRICADE,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 1,
                autoPick = false,
            ),
            Random(22),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        assertSpentSelectedDie(before, outcome.state.playerById(fixture.player.id)!!, dieIndex = 1)
    }

    @Test
    fun spendFoodRaisesTheSelectedDieAndDoesNotSpendIt() {
        // SPEND_FOOD is an upgrade action in this engine: it spends food and raises the chosen
        // unused die instead of consuming the die itself. The same index contract applies.
        val fixture = fixture(diceRanks = listOf(2, 3))
        val state = fixture.state.copy(colony = fixture.state.colony.copy(food = 5))
        val before = state.playerById(fixture.player.id)!!
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.SPEND_FOOD,
                dieIndex = 1,
                amount = 1,
                autoPick = false,
            ),
            Random(23),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        val after = outcome.state.playerById(fixture.player.id)!!
        assertEquals("SPEND_FOOD must not consume the die", before.unusedDice.size, after.unusedDice.size)
        assertEquals(before.usedDice, after.usedDice)
        assertEquals(listOf(2, 4), after.unusedDice)
        assertEquals(4, after.dice.first { it.id == "die_test_1" }.rank)
        assertEquals(4, outcome.state.colony.food)
    }

    @Test
    fun dieIndexMapsToNthUnspentDieWhenDiceListHasSpentEntries() {
        val fixture = fixture(
            diceRanks = listOf(6, 5, 4, 3),
            diceSpent = listOf(true, false, true, false),
        )
        val before = fixture.state.playerById(fixture.player.id)!!
        assertEquals(listOf(5, 3), before.unusedDice)
        assertEquals(listOf(6, 4), before.usedDice)

        val outcome = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.BARRICADE,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 1,
                autoPick = false,
            ),
            Random(24),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        val after = outcome.state.playerById(fixture.player.id)!!
        assertEquals(listOf(5), after.unusedDice)
        assertEquals(listOf(6, 4, 3), after.usedDice)
        assertTrue("dieIndex 1 must spend the second unspent die (rank 3)", after.dice.first { it.id == "die_test_3" }.spent)
        assertFalse(after.dice.first { it.id == "die_test_1" }.spent)
    }

    @Test
    fun crossroadsDieLossSpendsTheFirstUnspentDieAndKeepsDiceInSync() {
        val fixture = fixture(diceRanks = listOf(6, 5, 4))
        val crossroadsState = fixture.state.copy(
            activeCrossroads = DowActiveCrossroads(
                cardId = "thin_ice",
                playerId = fixture.player.id,
                triggeredByAction = "MOVE",
            ),
        )
        val outcome = DowEngine.applyAction(
            crossroadsState,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.RESOLVE_CROSSROADS,
                optionIndex = 1, // "Take the bridge": lose 1 action die.
                survivorId = fixture.survivor.instanceId,
            ),
            Random(25),
        )
        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        val after = outcome.state.playerById(fixture.player.id)!!
        assertEquals(listOf(5, 4), after.unusedDice)
        assertEquals(listOf(6), after.usedDice)
        assertTrue(
            "The lost die must be marked spent in the canonical dice list",
            after.dice.first { it.id == "die_test_0" }.spent,
        )

        // The index contract still holds after the crossroads loss: index 0 is now rank 5.
        val barricade = DowEngine.applyAction(
            outcome.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.BARRICADE,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 0,
                autoPick = false,
            ),
            Random(26),
        )
        assertTrue(barricade.errorMessage.orEmpty(), barricade.accepted)
        assertEquals(5, barricade.state.playerById(fixture.player.id)!!.usedDice.last())
    }

    @Test
    fun rejectedActionBelowRequirementSpendsNothing() {
        val fixture = fixture(diceRanks = listOf(1, 2))
        val required = DowEngine.effectiveSearch(fixture.state, fixture.player, fixture.survivor)
        assertTrue("Fixture expects a search requirement above 1", required > 1)
        val before = fixture.state.playerById(fixture.player.id)!!

        val outcome = DowEngine.applyAction(
            fixture.state,
            DowAction(
                senderId = fixture.player.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = fixture.survivor.instanceId,
                dieIndex = 0,
                noise = 0,
                autoPick = false,
            ),
            FixedRandom(intArrayOf(6)),
        )
        assertFalse(outcome.accepted)
        val after = outcome.state.playerById(fixture.player.id)!!
        assertEquals(before.unusedDice, after.unusedDice)
        assertEquals(before.usedDice, after.usedDice)
        assertEquals(before.dice.map { it.spent }, after.dice.map { it.spent })
        assertNull(DowEngine.searchDrawsUsedThisTurn(outcome.state, fixture.player.id, DowBoard.GROCERY))
    }
}
