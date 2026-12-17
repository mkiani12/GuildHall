package com.example.games.wingspan

import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PlacedBird
import com.example.games.wingspan.model.RoundGoal
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WingspanEngineTest {

    private fun seat(id: String, name: String = id, bot: Boolean = true) = SeatConfig(
        id = id,
        name = name,
        avatarId = 0,
        colorHex = 0xFF2F7D5BL,
        isBot = bot,
    )

    private fun baseState(
        seed: Long = 7L,
        expansions: Set<WingspanExpansion> = emptySet(),
        seats: List<SeatConfig> = listOf(seat("p1")),
    ): WingspanMatchState = WingspanEngine.createMatch(
        matchId = "test_$seed",
        seed = seed,
        expansions = expansions,
        seats = seats,
    )

    private fun WingspanMatchState.withPlayer(
        index: Int,
        transform: (WingspanPlayer) -> WingspanPlayer,
    ): WingspanMatchState = copy(
        players = players.mapIndexed { i, p -> if (i == index) transform(p) else p }
    )

    private fun placed(id: String, cardId: String, eggs: Int = 0, cached: Int = 0, tucked: Int = 0) =
        PlacedBird(id = id, cardId = cardId, eggs = eggs, cachedFood = cached, tuckedCards = tucked)

    // -----------------------------------------------------------------
    // Catalog & setup
    // -----------------------------------------------------------------

    @Test
    fun catalogHasAllSeventyTwoRealBirdsAcrossBaseAndFourExpansions() {
        assertEquals(72, WingspanCatalog.ALL_BIRDS.size)
        assertEquals(72, WingspanCatalog.ALL_BIRDS.map { it.id }.distinct().size)
        assertEquals(24, WingspanCatalog.BASE_BIRDS.size)
        assertEquals(12, WingspanCatalog.EUROPEAN_BIRDS.size)
        assertEquals(13, WingspanCatalog.OCEANIA_BIRDS.size)
        assertEquals(12, WingspanCatalog.ASIA_BIRDS.size)
        assertEquals(11, WingspanCatalog.AMERICAS_BIRDS.size)
        WingspanCatalog.ALL_BIRDS.forEach { bird ->
            assertTrue("${bird.id} needs habitat", bird.habitats.isNotEmpty())
            assertTrue("${bird.id} needs food cost", bird.foodCostTotal >= 1)
            assertTrue("${bird.id} egg limit", bird.eggLimit in 1..5)
            assertTrue("${bird.id} points", bird.points in 0..12)
            assertTrue("${bird.id} wingspan", bird.wingspanCm > 0)
        }
        // Base, European and Asian birds never cost Nectar (nectar is only enabled by Oceania/Americas).
        (WingspanCatalog.BASE_BIRDS + WingspanCatalog.EUROPEAN_BIRDS + WingspanCatalog.ASIA_BIRDS).forEach { bird ->
            assertFalse("${bird.id} should not require nectar", bird.foodCost.containsKey(FoodType.NECTAR))
        }
        assertEquals(24, WingspanCatalog.allBirdIdsFor(emptySet()).size)
        assertEquals(72, WingspanCatalog.allBirdIdsFor(WingspanExpansion.entries.toSet()).size)
        assertEquals(36, WingspanCatalog.allBirdIdsFor(setOf(WingspanExpansion.EUROPEAN)).size)
        assertTrue(WingspanCatalog.goalPoolFor(emptySet()).none { it == RoundGoalType.NEST_STAR })
        assertTrue(WingspanCatalog.goalPoolFor(setOf(WingspanExpansion.OCEANIA)).contains(RoundGoalType.NEST_STAR))
        assertTrue(WingspanCatalog.bonusPoolFor(setOf(WingspanExpansion.OCEANIA)).any { it.category.name == "STAR_NESTS" })
    }

    @Test
    fun setupFollowsRulesForBaseAndAllExpansions() {
        val base = WingspanEngine.createMatch(
            "m1", 42L, emptySet(),
            listOf(seat("a", bot = false), seat("b")),
        )
        assertEquals(2, base.players.size)
        base.players.forEach { p ->
            assertEquals(5, p.hand.size)
            assertEquals(5, p.totalFood())
            WingspanRules.baseFoodSet().forEach { f -> assertEquals(1, p.foodCount(f)) }
            assertEquals(0, p.foodCount(FoodType.NECTAR))
            assertNotNull(p.bonusCard)
            assertEquals(0, p.totalBirds())
        }
        assertEquals(3, base.tray.size)
        assertEquals(5, base.feeder.size)
        assertEquals(4, base.roundGoals.size)
        assertEquals(1, base.round)
        assertEquals(GamePhase.PLAYING, base.phase)
        assertFalse(base.nectarEnabled)
        assertEquals(8, base.turnsPerPlayerThisRound)

        val all = WingspanEngine.createMatch(
            "m2", 99L, WingspanExpansion.entries.toSet(),
            List(4) { seat("s$it") },
        )
        assertEquals(5, all.tray.size) // 3 + Asia + Americas
        assertTrue(all.nectarEnabled)
        assertTrue(all.nectarMajorityScoringEnabled)
        all.players.forEach { p ->
            assertEquals(1, p.foodCount(FoodType.NECTAR)) // Americas starting nectar
            assertEquals(6, p.totalFood())
        }
        assertEquals(72, all.deck.size + all.tray.size + all.players.sumOf { it.hand.size } + all.roundGoals.size * 0 /* goals are not cards */)
        assertTrue(all.feeder.any { it == FoodType.NECTAR } || all.feeder.size == 5)
    }

    @Test
    fun actionStrengthAndEggCostsMatchPlayerMat() {
        assertEquals(listOf(1, 2, 2, 3, 3, 4), (0..5).map { WingspanRules.actionStrength(it) })
        assertEquals(listOf(0, 0, 1, 0, 1, 0), (0..5).map { if (WingspanRules.optionalExtraAvailable(it)) 1 else 0 })
        assertEquals(listOf(0, 1, 2, 3, 4), (0..4).map { WingspanRules.eggCostForSlot(it) })
        assertEquals(listOf(8, 7, 6, 5), (1..4).map { WingspanRules.requiredTurnsForRound(it) })
        assertEquals(5, WingspanRules.requiredTurnsForRound(99))
        assertEquals(8, WingspanRules.requiredTurnsForRound(0))
    }

    // -----------------------------------------------------------------
    // Food payment
    // -----------------------------------------------------------------

    @Test
    fun foodPaymentUsesExactThenSubstitutesAndNeverOverspends() {
        val exact = WingspanEngine.computeFoodPayment(
            mapOf(FoodType.SEED to 2, FoodType.FISH to 1),
            mapOf(FoodType.SEED to 1, FoodType.FISH to 1),
            nectarEnabled = false,
        )
        assertEquals(mapOf(FoodType.SEED to 1, FoodType.FISH to 1), exact)

        // Missing 1 invertebrate; two spare fruit substitute for it.
        val substitute = WingspanEngine.computeFoodPayment(
            mapOf(FoodType.FRUIT to 3, FoodType.SEED to 1),
            mapOf(FoodType.SEED to 1, FoodType.INVERTEBRATE to 1),
            nectarEnabled = false,
        )
        assertNotNull(substitute)
        assertEquals(1, substitute!![FoodType.SEED])
        assertEquals(2, substitute[FoodType.FRUIT])
        assertEquals(3, substitute.values.sum())

        // One spare fruit is not enough to substitute.
        assertNull(
            WingspanEngine.computeFoodPayment(
                mapOf(FoodType.FRUIT to 1),
                mapOf(FoodType.FISH to 1),
                nectarEnabled = false,
            )
        )
        // Nectar is wild (Oceania/Americas).
        val nectar = WingspanEngine.computeFoodPayment(
            mapOf(FoodType.NECTAR to 1, FoodType.SEED to 1),
            mapOf(FoodType.SEED to 1, FoodType.FISH to 1),
            nectarEnabled = true,
        )
        assertEquals(mapOf(FoodType.SEED to 1, FoodType.NECTAR to 1), nectar)
        // Nectar is not wild when the expansions are off.
        assertNull(
            WingspanEngine.computeFoodPayment(
                mapOf(FoodType.NECTAR to 1),
                mapOf(FoodType.FISH to 1),
                nectarEnabled = false,
            )
        )
        // Two-food substitute also covers a nectar cost if no nectar is held.
        val nectarSub = WingspanEngine.computeFoodPayment(
            mapOf(FoodType.SEED to 2),
            mapOf(FoodType.NECTAR to 1),
            nectarEnabled = true,
        )
        assertEquals(2, nectarSub?.get(FoodType.SEED))
    }

    // -----------------------------------------------------------------
    // Play Bird
    // -----------------------------------------------------------------

    @Test
    fun playBirdPaysFoodAndEggsTriggersWhenPlayedPower() {
        var state = baseState(seed = 3L)
        state = state.withPlayer(0) { p ->
            p.copy(
                hand = listOf("mallard", "blue_jay"),
                food = mapOf(FoodType.SEED to 1, FoodType.INVERTEBRATE to 1, FoodType.FRUIT to 1),
                birds = mapOf(
                    Habitat.FOREST to listOf(placed("pb_existing", "american_robin", eggs = 2)),
                    Habitat.GRASSLAND to emptyList(),
                    Habitat.WETLAND to emptyList(),
                ),
            )
        }
        // Mallard costs 1 seed and sits in wetland (0 existing birds -> 0 eggs).
        // When played it gains 1 seed, so net seed stays 1.
        val result = WingspanEngine.applyAction(state, WingspanAction.PlayBird("mallard", Habitat.WETLAND))
        assertTrue(result.error, result.ok)
        val p = result.state.players[0]
        assertEquals(1, p.foodCount(FoodType.SEED))
        assertEquals(1, p.foodCount(FoodType.INVERTEBRATE))
        assertEquals("mallard" in p.hand, false)
        assertEquals(1, p.rowCount(Habitat.WETLAND))
        assertEquals("mallard", p.row(Habitat.WETLAND).first().cardId)
        assertEquals(2, p.totalEggs()) // no eggs paid for slot 1
        assertEquals(1, result.state.actionCounter)

        // Blue jay in forest as the 2nd bird costs 1 egg, 1 seed + 1 invertebrate.
        val eggsBefore = 2
        val result2 = WingspanEngine.applyAction(
            result.state,
            WingspanAction.PlayBird("blue_jay", Habitat.FOREST),
        )
        assertTrue(result2.error, result2.ok)
        val p2 = result2.state.players[0]
        assertEquals(eggsBefore - 1, p2.totalEggs())
        assertEquals(2, p2.rowCount(Habitat.FOREST))
        assertEquals(0, p2.foodCount(FoodType.SEED))
        assertEquals(0, p2.foodCount(FoodType.INVERTEBRATE))
    }

    @Test
    fun invalidBirdPlaysAreRejectedWithoutMutatingState() {
        var state = baseState(seed = 5L)
        state = state.withPlayer(0) { p ->
            p.copy(
                hand = listOf("mallard"),
                food = mapOf(FoodType.SEED to 1),
                birds = mapOf(
                    Habitat.FOREST to List(5) { placed("f$it", "american_robin", eggs = 0) },
                    Habitat.GRASSLAND to emptyList(),
                    Habitat.WETLAND to List(5) { placed("w$it", "mallard") },
                ),
            )
        }
        // Wrong habitat
        assertFalse(
            WingspanEngine.applyAction(state, WingspanAction.PlayBird("mallard", Habitat.FOREST)).ok
        )
        // Row full
        assertFalse(
            WingspanEngine.applyAction(state, WingspanAction.PlayBird("mallard", Habitat.WETLAND)).ok
        )
        // Not in hand
        assertFalse(
            WingspanEngine.applyAction(state, WingspanAction.PlayBird("bald_eagle", Habitat.WETLAND)).ok
        )
        // Wrong turn
        val twoSeats = baseState(seed = 6L, seats = listOf(seat("a"), seat("b")))
        assertFalse(
            WingspanEngine.applyAction(
                twoSeats.withPlayer(0) { it.copy(hand = listOf("mallard"), food = mapOf(FoodType.SEED to 1)) },
                WingspanAction.PlayBird("mallard", Habitat.WETLAND),
                playerIndex = 1,
            ).ok
        )
        // Not enough eggs for column 4
        val noEggs = baseState(seed = 8L).withPlayer(0) { p ->
            p.copy(
                hand = listOf("mallard"),
                food = mapOf(FoodType.SEED to 1),
                birds = mapOf(
                    Habitat.FOREST to emptyList(),
                    Habitat.GRASSLAND to emptyList(),
                    Habitat.WETLAND to List(3) { placed("w$it", "canada_goose") }, // next slot costs 3 eggs
                ),
            )
        }
        assertFalse(WingspanEngine.applyAction(noEggs, WingspanAction.PlayBird("mallard", Habitat.WETLAND)).ok)
        // Not enough food
        val noFood = baseState(seed = 9L).withPlayer(0) { p ->
            p.copy(hand = listOf("bald_eagle"), food = mapOf(FoodType.FRUIT to 1))
        }
        val fail = WingspanEngine.applyAction(noFood, WingspanAction.PlayBird("bald_eagle", Habitat.WETLAND))
        assertFalse(fail.ok)
        assertEquals(noFood, fail.state)
    }

    // -----------------------------------------------------------------
    // Habitat actions
    // -----------------------------------------------------------------

    @Test
    fun gainFoodTakesDiceDiscardsForExtraAndActivatesBrownPowers() {
        var state = baseState(seed = 11L)
        state = state.withPlayer(0) { p ->
            p.copy(
                hand = listOf("mourning_dove", "song_sparrow", "mallard"),
                food = emptyMap(),
                birds = mapOf(
                    // 2 forest birds -> 2 dice + optional extra; belted kingfisher is wetland, not activated here.
                    Habitat.FOREST to listOf(
                        placed("f0", "black_capped_chickadee", eggs = 0), // ACTIVATED gain 1 seed
                        placed("f1", "ruby_crowned_kinglet", eggs = 0),    // ACTIVATED gain 1 invertebrate
                    ),
                    Habitat.GRASSLAND to emptyList(),
                    Habitat.WETLAND to emptyList(),
                ),
            )
        }
        state = state.copy(
            feeder = listOf(FoodType.FISH, FoodType.FRUIT, FoodType.SEED, FoodType.RODENT, FoodType.INVERTEBRATE),
        )
        val result = WingspanEngine.applyAction(
            state,
            WingspanAction.GainFood(dieIndices = listOf(0, 1), discardCardId = "mallard"),
        )
        assertTrue(result.error, result.ok)
        val p = result.state.players[0]
        // 2 strength + 1 extra = 3 dice; explicit fish+fruit plus one auto-picked; powers add seed+invertebrate.
        assertEquals(5, p.food.values.sum())
        assertEquals(1, p.foodCount(FoodType.FISH))
        assertEquals(1, p.foodCount(FoodType.FRUIT))
        assertTrue("seed from auto-pick + chickadee power", p.foodCount(FoodType.SEED) >= 1)
        assertEquals(1, p.foodCount(FoodType.INVERTEBRATE))
        assertFalse("mallard" in p.hand)
        assertTrue("mallard" in result.state.discard)
        assertEquals(2, result.state.feeder.size) // 5 - 3 dice taken, not empty so no refill
        assertEquals(2, p.rowCount(Habitat.FOREST))
    }

    @Test
    fun gainFoodRefillsEmptyFeederAndRejectsBadDice() {
        var state = baseState(seed = 12L)
        state = state.withPlayer(0) { it.copy(food = emptyMap()) }
        state = state.copy(feeder = listOf(FoodType.SEED))
        val result = WingspanEngine.applyAction(state, WingspanAction.GainFood())
        assertTrue(result.error, result.ok)
        assertEquals(1, result.state.players[0].food.values.sum())
        assertEquals(5, result.state.feeder.size)

        // Duplicate or out-of-range dice rejected.
        var state2 = baseState(seed = 13L)
        state2 = state2.copy(
            feeder = listOf(FoodType.SEED, FoodType.FISH, FoodType.FRUIT, FoodType.RODENT, FoodType.INVERTEBRATE),
        )
        assertFalse(WingspanEngine.applyAction(state2, WingspanAction.GainFood(dieIndices = listOf(0, 0))).ok)
        assertFalse(WingspanEngine.applyAction(state2, WingspanAction.GainFood(dieIndices = listOf(9))).ok)
        // Discard extra not allowed at 0 forest birds.
        val withHand = state2.withPlayer(0) { it.copy(hand = listOf("mallard", "blue_jay")) }
        assertFalse(
            WingspanEngine.applyAction(withHand, WingspanAction.GainFood(discardCardId = "mallard")).ok
        )
    }

    @Test
    fun layEggsRespectsLimitsOptionalExtraAndActivatesGrasslandPowers() {
        var state = baseState(seed = 14L)
        state = state.withPlayer(0) { p ->
            p.copy(
                food = mapOf(FoodType.SEED to 2),
                birds = mapOf(
                    Habitat.FOREST to emptyList(),
                    // 2 grassland birds -> strength 2, optional +1 for 1 food; northern cardinal ACTIVATED lay 1 egg.
                    Habitat.GRASSLAND to listOf(
                        placed("g0", "northern_cardinal", eggs = 0), // limit 3
                        placed("g1", "american_goldfinch", eggs = 0), // limit 4
                    ),
                    Habitat.WETLAND to emptyList(),
                ),
            )
        }
        val result = WingspanEngine.applyAction(
            state,
            WingspanAction.LayEggs(
                allocations = mapOf("g0" to 1, "g1" to 2),
                payFoodForExtra = true,
            ),
        )
        assertTrue(result.error, result.ok)
        val p = result.state.players[0]
        // 2 explicit + extra paid = 3 placed by player; cardinal power lays 1 more on itself (prefer g0).
        assertEquals(2, p.row(Habitat.GRASSLAND)[0].eggs)
        assertEquals(2, p.row(Habitat.GRASSLAND)[1].eggs)
        assertEquals(4, p.totalEggs())
        assertEquals(1, p.totalFood())
        // Over-limit rejected.
        val overLimit = WingspanEngine.applyAction(
            state,
            WingspanAction.LayEggs(allocations = mapOf("g0" to 4)),
        )
        assertFalse(overLimit.ok)
        // Too many eggs rejected.
        assertFalse(
            WingspanEngine.applyAction(
                state,
                WingspanAction.LayEggs(allocations = mapOf("g1" to 4)),
            ).ok
        )
        // Paying extra without food rejected.
        val broke = state.withPlayer(0) { p0 -> p0.copy(food = emptyMap()) }
        assertFalse(
            WingspanEngine.applyAction(broke, WingspanAction.LayEggs(payFoodForExtra = true)).ok
        )
        // Auto allocation fills up to egg limits.
        val auto = WingspanEngine.applyAction(
            state.copy(players = state.players.map { it.copy(birds = mapOf(Habitat.FOREST to emptyList(), Habitat.GRASSLAND to listOf(placed("g0", "northern_cardinal")) , Habitat.WETLAND to emptyList())) }),
            WingspanAction.LayEggs(),
        )
        assertTrue(auto.error, auto.ok)
        assertEquals(1 + 2, auto.state.players[0].totalEggs()) // 2 laid + 1 from cardinal (its own room)
    }

    @Test
    fun drawCardsTakesTrayAndDeckAndHandlesExtraEgg() {
        var state = baseState(seed = 15L)
        state = state.withPlayer(0) { p ->
            p.copy(
                hand = emptyList(),
                birds = mapOf(
                    Habitat.FOREST to emptyList(),
                    Habitat.GRASSLAND to emptyList(),
                    // 2 wetland birds -> 2 cards, optional +1 by discarding an egg.
                    Habitat.WETLAND to listOf(
                        placed("w0", "mallard", eggs = 2),
                        placed("w1", "osprey", eggs = 0), // WHEN_PLAYED only, no wetland activation
                    ),
                ),
            )
        }
        val trayBefore = state.tray
        assertEquals(3, trayBefore.size)
        val result = WingspanEngine.applyAction(
            state,
            WingspanAction.DrawCards(trayCardIds = listOf(trayBefore[0]), discardEggForExtra = true),
        )
        assertTrue(result.error, result.ok)
        val p = result.state.players[0]
        assertEquals(3, p.hand.size)
        assertTrue(trayBefore[0] in p.hand)
        assertFalse(trayBefore[0] in result.state.tray)
        assertEquals(2, result.state.tray.size)
        assertEquals(1, p.totalEggs()) // paid 1 egg for extra card
        // Invalid tray id rejected.
        assertFalse(
            WingspanEngine.applyAction(state, WingspanAction.DrawCards(trayCardIds = listOf("not_a_card"))).ok
        )
        // Optional extra not allowed at 0 wetland birds.
        assertFalse(
            WingspanEngine.applyAction(
                baseState(seed = 16L).withPlayer(0) { it.copy(birds = Habitat.entries.associateWith { emptyList<PlacedBird>() }) },
                WingspanAction.DrawCards(discardEggForExtra = true),
            ).ok
        )
    }

    // -----------------------------------------------------------------
    // Round goals, scoring & expansions
    // -----------------------------------------------------------------

    @Test
    fun majorityRankingSplitsTiesRoundsDownAndSkipsPlaces() {
        assertEquals(
            mapOf("a" to 5, "b" to 2, "c" to 1),
            WingspanEngine.rankPoints(mapOf("a" to 3, "b" to 2, "c" to 1), WingspanRules.MAJORITY_POINTS),
        )
        // Tie for 1st: (5+2)/2 = 3 each; next place is 3rd -> 1 point.
        assertEquals(
            mapOf("a" to 3, "b" to 3, "c" to 1),
            WingspanEngine.rankPoints(mapOf("a" to 3, "b" to 3, "c" to 1), WingspanRules.MAJORITY_POINTS),
        )
        // 3-way tie for 1st: (5+2+1)/3 = 2 (floor).
        assertEquals(
            mapOf("a" to 2, "b" to 2, "c" to 2),
            WingspanEngine.rankPoints(mapOf("a" to 2, "b" to 2, "c" to 2), WingspanRules.MAJORITY_POINTS),
        )
        // Zero counts never score; ties for 2nd split (2+1)/2 = 1.
        assertEquals(
            mapOf("a" to 5, "b" to 1, "c" to 1, "d" to 0),
            WingspanEngine.rankPoints(mapOf("a" to 4, "b" to 2, "c" to 2, "d" to 0), WingspanRules.MAJORITY_POINTS),
        )
        assertEquals(
            mapOf("a" to 0, "b" to 0),
            WingspanEngine.rankPoints(mapOf("a" to 0, "b" to 0), WingspanRules.MAJORITY_POINTS),
        )
        assertEquals(
            mapOf("a" to 3, "b" to 3),
            WingspanEngine.rankPoints(mapOf("a" to 2, "b" to 2), WingspanRules.NECTAR_MAJORITY_POINTS),
        )
    }

    @Test
    fun blueRoundGoalScoresOnePerTargetCappedAtFive() {
        var state = baseState(seed = 21L, seats = listOf(seat("a"), seat("b")))
        state = state.copy(
            round = 1,
            roundGoals = List(4) { RoundGoal(if (it == 0) RoundGoalType.TOTAL_BIRDS else RoundGoalType.BIRDS_IN_FOREST, if (it == 0) GoalScoringMode.BLUE_PER_TARGET else GoalScoringMode.GREEN_MAJORITY) },
        )
        state = state.withPlayer(0) { p ->
            p.copy(
                turnsTakenThisRound = 7,
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() } + mapOf(
                    Habitat.FOREST to List(5) { placed("a$it", "american_robin") } + listOf(placed("a6", "american_robin")),
                ),
            )
        }
        state = state.withPlayer(1) { p ->
            p.copy(
                turnsTakenThisRound = 7,
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() } + mapOf(
                    Habitat.FOREST to List(6) { placed("b$it", "american_robin") },
                ),
            )
        }
        // Both players act; round 1 ends on the second action; both have 6 total birds -> capped at 5.
        val mid = WingspanEngine.applyAction(state, WingspanAction.GainFood())
        assertTrue(mid.error, mid.ok)
        assertEquals(1, mid.state.round)
        val res = WingspanEngine.applyAction(mid.state, WingspanAction.GainFood())
        assertTrue(res.error, res.ok)
        assertEquals(2, res.state.round)
        val roundResult = res.state.roundGoalResults.last()
        assertEquals(5, roundResult.pointsByPlayer["a"])
        assertEquals(5, roundResult.pointsByPlayer["b"])
        assertEquals(5, res.state.players[0].roundGoalPoints)
    }

    @Test
    fun roundEndRefreshesTrayDiscardsNectarAndScoresMajority() {
        var state = baseState(
            seed = 22L,
            expansions = setOf(WingspanExpansion.OCEANIA),
            seats = listOf(seat("a"), seat("b")),
        )
        state = state.copy(
            round = 4,
            roundGoals = List(4) { RoundGoal(RoundGoalType.BIRDS_IN_FOREST, GoalScoringMode.GREEN_MAJORITY) },
        )
        state = state.withPlayer(0) { p ->
            p.copy(
                turnsTakenThisRound = 4,
                food = p.food + (FoodType.NECTAR to 2),
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() } + mapOf(
                    Habitat.FOREST to listOf(placed("a0", "american_robin", eggs = 2)),
                ),
                nectarSpent = mapOf(Habitat.FOREST to 2, Habitat.GRASSLAND to 0, Habitat.WETLAND to 1),
            )
        }
        state = state.withPlayer(1) { p ->
            p.copy(
                turnsTakenThisRound = 4,
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() } + mapOf(
                    Habitat.FOREST to listOf(placed("b0", "blue_jay"), placed("b1", "blue_jay")),
                ),
                nectarSpent = mapOf(Habitat.FOREST to 1, Habitat.GRASSLAND to 2, Habitat.WETLAND to 0),
            )
        }
        val trayBefore = state.tray
        val mid = WingspanEngine.applyAction(state, WingspanAction.GainFood())
        assertTrue(mid.error, mid.ok)
        assertEquals(GamePhase.PLAYING, mid.state.phase)
        val res = WingspanEngine.applyAction(mid.state, WingspanAction.GainFood())
        assertTrue(res.error, res.ok)
        assertEquals(GamePhase.GAME_OVER, res.state.phase)
        assertEquals(1, res.state.roundGoalResults.size)
        assertEquals(4, res.state.roundGoalResults.last().round)
        // Round 4 majority forest: b has 2 birds vs a 1 -> b gets 5, a gets 2.
        val rr = res.state.roundGoalResults.last()
        assertEquals(2, rr.pointsByPlayer["a"])
        assertEquals(5, rr.pointsByPlayer["b"])
        // Unused nectar discarded at round end under Oceania.
        assertEquals(0, res.state.players[0].foodCount(FoodType.NECTAR))
        // Tray refreshed and old tray sent to discard.
        assertTrue(res.state.tray.none { it in trayBefore })
        assertTrue(res.state.discard.containsAll(trayBefore))
        // Nectar majorities: forest a=2 vs b=1 -> a 5, b 2; grassland a=0 vs b=2 -> b 5; wetland a=1 vs b=0 -> a 5.
        val scores = WingspanEngine.scoreMatch(res.state)
        val aScore = scores.first { it.playerId == "a" }
        val bScore = scores.first { it.playerId == "b" }
        assertEquals(10, aScore.nectarPoints)
        assertEquals(7, bScore.nectarPoints)
        // Check total equals breakdown sum.
        listOf(aScore, bScore).forEach { sc ->
            assertEquals(
                sc.total,
                sc.birdPoints + sc.eggPoints + sc.cachedFoodPoints + sc.tuckedPoints + sc.bonusPoints +
                    sc.roundGoalPoints + sc.nectarPoints + sc.duetBonus + sc.extraPoints,
            )
        }
    }

    @Test
    fun expansionBonusesAndTieBreakersWork() {
        // Duet charter: Asia + 2 players, both with birds in all 3 habitats -> +3 each.
        var state = baseState(
            seed = 31L,
            expansions = setOf(WingspanExpansion.ASIA),
            seats = listOf(seat("a"), seat("b")),
        )
        assertEquals(4, state.traySize)
        val allHabitats = mapOf(
            Habitat.FOREST to listOf(placed("f", "american_robin")),
            Habitat.GRASSLAND to listOf(placed("g", "american_goldfinch")),
            Habitat.WETLAND to listOf(placed("w", "mallard")),
        )
        val duetState = state.copy(players = state.players.map { it.copy(birds = allHabitats) })
        assertEquals(3, WingspanEngine.scoreMatch(duetState).first { it.playerId == "a" }.duetBonus)
        // Duet does not trigger with 3 players or missing a habitat.
        val notAll = duetState.withPlayer(1) { it.copy(birds = mapOf(Habitat.FOREST to emptyList(), Habitat.GRASSLAND to emptyList(), Habitat.WETLAND to emptyList())) }
        assertEquals(0, WingspanEngine.scoreMatch(notAll).first { it.playerId == "a" }.duetBonus)
        val three = state.copy(players = state.players + state.players[0].copy(id = "c", name = "c"))
        assertEquals(0, WingspanEngine.scoreMatch(three.copy(players = three.players.map { it.copy(birds = allHabitats) })).first { it.playerId == "a" }.duetBonus)

        // Star nests count as any nest for round goals when Oceania is enabled.
        val oceaniaState = baseState(
            seed = 32L,
            expansions = setOf(WingspanExpansion.OCEANIA),
            seats = listOf(seat("a")),
        ).withPlayer(0) { p ->
            p.copy(
                birds = mapOf(
                    Habitat.FOREST to listOf(placed("s0", "superb_lyrebird")), // star nest
                    Habitat.GRASSLAND to emptyList(),
                    Habitat.WETLAND to emptyList(),
                ),
            )
        }
        val starPlayer = oceaniaState.players[0]
        assertEquals(1, WingspanEngine.countGoal(oceaniaState, starPlayer, RoundGoalType.NEST_BOWL))
        assertEquals(1, WingspanEngine.countGoal(oceaniaState, starPlayer, RoundGoalType.NEST_STAR))
        // Without Oceania, the star-nest goal is not in the pool and star nest doesn't match bowl.
        val baseNoOceania = oceaniaState.copy(expansions = emptySet())
        assertEquals(0, WingspanEngine.countGoal(baseNoOceania, starPlayer, RoundGoalType.NEST_BOWL))

        // Tie-breaker: equal points, more unused food wins; exact tie shares rank.
        var tie = baseState(seed = 33L, seats = listOf(seat("a"), seat("b")))
        tie = tie.copy(
            phase = GamePhase.GAME_OVER,
            players = listOf(
                tie.players[0].copy(food = mapOf(FoodType.SEED to 3), birds = Habitat.entries.associateWith { emptyList<PlacedBird>() }, roundGoalPoints = 0, tuckedExtraPoints = 0, bonusCard = null),
                tie.players[1].copy(food = mapOf(FoodType.SEED to 1), birds = Habitat.entries.associateWith { emptyList<PlacedBird>() }, roundGoalPoints = 0, tuckedExtraPoints = 0, bonusCard = null),
            ),
        )
        val ranked = WingspanEngine.scoreMatch(tie)
        assertEquals("a", ranked[0].playerId)
        assertEquals(1, ranked[0].rank)
        assertEquals(2, ranked[1].rank)
        val exactTie = tie.copy(players = tie.players.map { it.copy(food = mapOf(FoodType.SEED to 1)) })
        val rankedTie = WingspanEngine.scoreMatch(exactTie)
        assertTrue(rankedTie.all { it.rank == 1 })
    }

    // -----------------------------------------------------------------
    // Full smart-bot expeditions (3 sample runs from start to finish)
    // -----------------------------------------------------------------

    private fun runBotExpedition(
        label: String,
        seed: Long,
        expansions: Set<WingspanExpansion>,
        seatCount: Int,
    ): WingspanMatchState {
        var state = WingspanEngine.createMatch(
            matchId = "bot_$label",
            seed = seed,
            expansions = expansions,
            seats = List(seatCount) { idx -> seat("bot$idx", "Bot $idx") },
        )
        val expectedActions = seatCount * WingspanRules.ROUND_TURNS.sum()
        var actions = 0
        val actionKinds = mutableMapOf<String, Int>()
        val cardsById = WingspanCatalog.birdsById
        while (state.phase == GamePhase.PLAYING) {
            val actor = state.currentPlayer
            val action = WingspanBotAi.chooseAction(state)
            assertNotNull("$label: bot returned null in round ${state.round}", action)
            val kind = action!!.javaClass.simpleName
            actionKinds[kind] = (actionKinds[kind] ?: 0) + 1
            val result = WingspanEngine.applyAction(state, action)
            assertTrue("$label action#$actions ($action) failed: ${result.error}", result.ok)
            state = result.state
            actions++

            // Invariants after every single action.
            assertTrue("$label: too many actions", actions <= expectedActions + 2)
            state.players.forEach { p ->
                assertTrue("$label: negative food", p.food.values.all { it >= 0 })
                assertTrue("$label: hand cap", p.hand.size <= 40)
                Habitat.entries.forEach { h ->
                    val row = p.row(h)
                    assertTrue("$label: row overflow ${row.size}", row.size <= 5)
                    row.forEach { pb ->
                        val card = cardsById[pb.cardId]
                        assertNotNull("$label: unknown card ${pb.cardId}", card)
                        assertTrue("$label: eggs over limit", pb.eggs <= card!!.eggLimit)
                        assertTrue("$label: negative eggs", pb.eggs >= 0)
                        assertTrue("$label: negative cached", pb.cachedFood >= 0)
                        assertTrue("$label: negative tucked", pb.tuckedCards >= 0)
                        assertTrue("$label: stored cards over deck", pb.tuckedCards <= 30)
                    }
                }
                assertTrue("$label: nectar over cap", p.foodCount(FoodType.NECTAR) <= 30)
                if (state.nectarMajorityScoringEnabled) {
                    // Unused nectar only persists during a round.
                    assertTrue("$label: nectar negative", p.foodCount(FoodType.NECTAR) >= 0)
                }
            }
            assertTrue("$label: tray overflow", state.tray.size <= state.traySize)
            assertTrue("$label: feeder empty", state.feeder.isNotEmpty() && state.feeder.size <= 5)
            assertTrue("$label: deck size sane", state.deck.size >= 0 && state.discard.size >= 0)
            assertTrue("$label: round bounds", state.round in 1..4)
            assertEquals("$label: actor must be a bot", true, actor.isBot)
        }
        assertEquals("$label: exact action count", expectedActions, actions)
        assertEquals("$label: game over", GamePhase.GAME_OVER, state.phase)
        assertEquals("$label: 4 round results", 4, state.roundGoalResults.size)
        assertTrue("$label: log present", state.log.size >= 4)

        // Every player used all 26 turns and participated in every round goal.
        val scores = WingspanEngine.scoreMatch(state)
        assertEquals(seatCount, scores.size)
        assertEquals(seatCount, scores.map { it.playerId }.distinct().size)
        assertEquals(1, scores.minOf { it.rank })
        val maxTotalPlayers = seatCount * 26 * 2 // actionCounter counts only actions; round-end doesn't add actions
        assertEquals(expectedActions, state.actionCounter)
        assertTrue("$label: actionCounter sanity", state.actionCounter < maxTotalPlayers * 4)
        scores.forEach { sc ->
            assertEquals(
                "$label breakdown mismatch for ${sc.playerName}",
                sc.total,
                sc.birdPoints + sc.eggPoints + sc.cachedFoodPoints + sc.tuckedPoints + sc.bonusPoints +
                    sc.roundGoalPoints + sc.nectarPoints + sc.duetBonus + sc.extraPoints,
            )
            assertTrue("$label: ${sc.playerName} has non-negative total", sc.total >= 0)
        }
        println(
            "[$label] seed=$seed expansions=${expansions.map { it.name }.ifEmpty { listOf("BASE") }} " +
                "players=$seatCount actions=$actions goals=${state.roundGoalResults.map { "${it.goal.type}/${it.goal.mode}" }} " +
                "actions=${actionKinds} standings=" + scores.joinToString {
                    "#${it.rank} ${it.playerName}=${it.total} (birds ${it.birdPoints}, eggs ${it.eggPoints}, goal ${it.roundGoalPoints}, bonus ${it.bonusPoints}, nectar ${it.nectarPoints}, power ${it.extraPoints})"
                }
        )
        return state
    }

    @Test
    fun whiteCacheTuckBrownPowersRoundEndAndGameEndScoreCorrectly() {
        // Toco Toucan (WHEN_PLAYED cache 1 food) + American Goldfinch (ROUND_END lay 1 egg)
        var state = baseState(
            seed = 51L,
            expansions = setOf(WingspanExpansion.OCEANIA, WingspanExpansion.AMERICAS),
        ).withPlayer(0) { p ->
            p.copy(
                hand = listOf("toco_toucan", "american_goldfinch"),
                food = mapOf(FoodType.FRUIT to 2, FoodType.INVERTEBRATE to 1, FoodType.SEED to 1),
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() },
            )
        }
        val afterToucan = WingspanEngine.applyAction(state, WingspanAction.PlayBird("toco_toucan", Habitat.FOREST))
        assertTrue(afterToucan.error, afterToucan.ok)
        assertEquals(1, afterToucan.state.players[0].row(Habitat.FOREST).first().cachedFood)
        val afterGoldfinch = WingspanEngine.applyAction(
            afterToucan.state,
            WingspanAction.PlayBird("american_goldfinch", Habitat.GRASSLAND),
        )
        assertTrue(afterGoldfinch.error, afterGoldfinch.ok)
        // Force the final turn of round 1 so the goldfinch's round-end power resolves.
        val lastTurn = afterGoldfinch.state.withPlayer(0) { it.copy(turnsTakenThisRound = 7) }
        val roundEnd = WingspanEngine.applyAction(lastTurn, WingspanAction.GainFood())
        assertTrue(roundEnd.error, roundEnd.ok)
        assertEquals(2, roundEnd.state.round)
        assertEquals(1, roundEnd.state.players[0].row(Habitat.GRASSLAND).first().eggs)
        val midScore = WingspanEngine.scoreMatch(roundEnd.state).first { it.playerId == "p1" }
        assertEquals(1, midScore.cachedFoodPoints)
        assertEquals(1, midScore.eggPoints)

        // Downy Woodpecker (WHEN_PLAYED tuck 1 card from deck -> +1 VP)
        val tuckState = baseState(seed = 52L).withPlayer(0) { p ->
            p.copy(
                hand = listOf("downy_woodpecker"),
                food = mapOf(FoodType.INVERTEBRATE to 1),
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() },
            )
        }
        val deckBefore = tuckState.deck.size
        val tucked = WingspanEngine.applyAction(tuckState, WingspanAction.PlayBird("downy_woodpecker", Habitat.FOREST))
        assertTrue(tucked.error, tucked.ok)
        assertEquals(1, tucked.state.players[0].row(Habitat.FOREST).first().tuckedCards)
        assertEquals(deckBefore - 1, tucked.state.deck.size)
        assertEquals(1, WingspanEngine.scoreMatch(tucked.state).first { it.playerId == "p1" }.tuckedPoints)

        // Game-end power: Southern Cassowary scores +2 VP at game end.
        val gameEndState = baseState(
            seed = 53L,
            expansions = setOf(WingspanExpansion.OCEANIA),
        ).withPlayer(0) { p ->
            p.copy(
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() } + mapOf(
                    Habitat.FOREST to listOf(placed("cassowary", "southern_cassowary")),
                ),
            )
        }
        val endScore = WingspanEngine.scoreMatch(gameEndState).first { it.playerId == "p1" }
        assertEquals(2, endScore.extraPoints)
        assertEquals(8 + 2, endScore.total) // 8 printed VP + 2 game-end VP
    }

    @Test
    fun nectarPaymentTracksHabitatMajorityAndTwoForOneSubstitution() {
        // Rainbow Lorikeet costs 1 Nectar and gains 1 Nectar when played.
        val state = baseState(
            seed = 54L,
            expansions = setOf(WingspanExpansion.OCEANIA),
        ).withPlayer(0) { p ->
            p.copy(
                hand = listOf("rainbow_lorikeet"),
                food = mapOf(FoodType.NECTAR to 1),
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() },
            )
        }
        val res = WingspanEngine.applyAction(state, WingspanAction.PlayBird("rainbow_lorikeet", Habitat.FOREST))
        assertTrue(res.error, res.ok)
        val p = res.state.players[0]
        assertEquals(1, p.nectarFor(Habitat.FOREST))
        assertEquals(1, p.foodCount(FoodType.NECTAR)) // spent 1, gained 1 from power
        assertEquals(0, p.nectarFor(Habitat.WETLAND))

        // Two-for-one food substitution: Bald Eagle needs fish + rodent; 4 fruit is exactly enough.
        val subOk = baseState(seed = 55L).withPlayer(0) { pl ->
            pl.copy(
                hand = listOf("bald_eagle"),
                food = mapOf(FoodType.FRUIT to 4),
                birds = Habitat.entries.associateWith { emptyList<PlacedBird>() },
            )
        }
        val played = WingspanEngine.applyAction(subOk, WingspanAction.PlayBird("bald_eagle", Habitat.WETLAND))
        assertTrue(played.error, played.ok)
        assertEquals(0, played.state.players[0].foodCount(FoodType.FRUIT))
        assertEquals(1, played.state.players[0].rowCount(Habitat.WETLAND))

        val subFail = subOk.withPlayer(0) { it.copy(food = mapOf(FoodType.FRUIT to 3)) }
        assertFalse(WingspanEngine.applyAction(subFail, WingspanAction.PlayBird("bald_eagle", Habitat.WETLAND)).ok)
    }

    @Test
    fun sampleExpeditionOne_baseGameTwoSmartBots() {
        runBotExpedition(
            label = "base-2p",
            seed = 101L,
            expansions = emptySet(),
            seatCount = 2,
        )
    }

    @Test
    fun sampleExpeditionTwo_allExpansionsFourSmartBots() {
        runBotExpedition(
            label = "all-expansions-4p",
            seed = 202L,
            expansions = WingspanExpansion.entries.toSet(),
            seatCount = 4,
        )
    }

    @Test
    fun sampleExpeditionThree_oceaniaAsiaThreeSmartBots() {
        runBotExpedition(
            label = "oceania-asia-3p",
            seed = 303L,
            expansions = setOf(WingspanExpansion.EUROPEAN, WingspanExpansion.OCEANIA, WingspanExpansion.ASIA),
            seatCount = 3,
        )
    }

    @Test
    fun botHandlesSoloAndFiveSeatTables() {
        runBotExpedition("solo-1p", 404L, emptySet(), 1)
        runBotExpedition("all-5p", 505L, WingspanExpansion.entries.toSet(), 5)
    }
}
