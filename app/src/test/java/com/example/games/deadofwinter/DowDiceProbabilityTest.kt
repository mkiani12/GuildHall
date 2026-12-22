package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowBotAi
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowDieClass
import com.example.games.deadofwinter.engine.DowDieResult
import com.example.games.deadofwinter.engine.DowDieSymbol
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowExposureCause
import com.example.games.deadofwinter.engine.DowExposurePolicy
import com.example.games.deadofwinter.engine.DowRng
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowEffectType
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPendingBite
import com.example.games.deadofwinter.model.DowPendingSearch
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowRngState
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowStoryPhase
import com.example.games.deadofwinter.model.DowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Exact probability and rules checks for the redesign dice system (design bible §6.10).
 *
 * Comparisons against the published table use a 1e-9 tolerance. Engine behavior is forced through
 * an injected [FixedRandom] so no test depends on the ambient RNG.
 */
class DowDiceProbabilityTest {

    private val epsilon = 1e-9

    // -----------------------------------------------------------------------
    // Fixtures
    // -----------------------------------------------------------------------

    private fun seats(count: Int, bots: Boolean = false): List<LobbySeat> = (0 until count).map { index ->
        LobbySeat(id = "p$index", name = "Player $index", colorIndex = index, isBot = bots)
    }

    private fun settings(
        modules: List<String> = emptyList(),
        crossroads: Boolean = false,
        randomSeed: Long = 0L,
    ): DowGameSettings = DowGameSettings(
        includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
        modules = modules,
        variants = listOf(DowVariant.BETRAYAL.name),
        scenarioId = "home_sweet_home",
        crossroadsEnabled = crossroads,
        matureContentEnabled = false,
        betrayalGuaranteed = true,
        defaultBotDifficulty = DowBotDifficulty.MEDIUM.name,
        randomSeed = randomSeed,
    )

    private fun state(
        seed: Int = 7,
        players: Int = 2,
        modules: List<String> = emptyList(),
        crossroads: Boolean = false,
        randomSeed: Long = 0L,
        bots: Boolean = false,
    ): DowGameState {
        val created = DowEngine.createNewMatch(
            seats = seats(players, bots),
            mode = GameMode.PASS_AND_PLAY,
            settings = settings(modules, crossroads, randomSeed),
            random = Random(seed),
        )
        return created.copy(
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            phase = DowPhase.PLAYER_TURNS.name,
            activeCrossroads = null,
            drawnCrossroadsId = null,
            pendingSearch = null,
            pendingExile = null,
            pendingBite = null,
        )
    }

    private fun DowGameState.withSurvivor(
        playerIndex: Int,
        slot: Int,
        cardId: String,
        locationId: String? = null,
        wounds: Int = 0,
        frostbite: Int = 0,
        despair: Int = 0,
    ): DowGameState {
        val player = players[playerIndex]
        val original = player.survivors[slot]
        val definition = DowContent.survivorById(cardId) ?: error("Unknown survivor $cardId")
        val updated = original.copy(
            cardId = cardId,
            locationId = locationId ?: original.locationId,
            wounds = wounds,
            frostbite = frostbite,
            despair = despair,
            isDead = false,
            influence = definition.influence,
            woundLimit = definition.woundLimit,
        )
        return copy(
            players = players.map {
                if (it.id == player.id) {
                    it.copy(survivors = it.survivors.map { s -> if (s.instanceId == original.instanceId) updated else s })
                } else {
                    it
                }
            },
        )
    }

    private fun DowGameState.withDice(
        playerIndex: Int,
        ranks: List<Int>,
        kindId: String = DowDiceSystem.ACTION_STANDARD,
    ): DowGameState {
        val player = players[playerIndex]
        val kind = DowDiceSystem.kind(kindId)
        val dice = ranks.mapIndexed { index, rank ->
            DowDieInstance(
                id = "die_test_${player.id}_$index",
                kindId = kind.id,
                faceId = DowDiceSystem.faceForRank(kind.id, rank)?.id ?: kind.faces.first().id,
                rank = rank,
            )
        }
        return copy(
            players = players.map {
                if (it.id == player.id) {
                    it.copy(dice = dice, unusedDice = ranks, usedDice = emptyList())
                } else {
                    it
                }
            },
            nextDieSeq = maxOf(nextDieSeq, 1000),
        )
    }

    private fun DowGameState.withLocation(
        locationId: String,
        zombies: Int = 0,
        barricades: Int = 0,
        bandits: Int = 0,
    ): DowGameState {
        val location = locations[locationId] ?: error("Missing location $locationId")
        return copy(
            locations = locations + (locationId to location.copy(
                zombies = zombies,
                barricades = barricades,
                bandits = bandits,
            )),
        )
    }

    /** Returns values from a fixed list; used to force an exact die face index. */
    private class FixedRandom(private val values: IntArray) : Random() {
        private var index = 0
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(from: Int, until: Int): Int {
            require(until > from) { "empty range" }
            val value = values[index % values.size]
            index++
            return from + Math.floorMod(value, until - from)
        }
    }

    private fun faceIndex(kindId: String, symbol: DowDieSymbol, occurrence: Int = 0): Int {
        var seen = 0
        DowDiceSystem.kind(kindId).faces.forEachIndexed { index, face ->
            if (face.symbol == symbol) {
                if (seen == occurrence) return index
                seen++
            }
        }
        error("No $symbol occurrence $occurrence in $kindId")
    }

    private fun result(kindId: String, symbol: DowDieSymbol): DowDieResult {
        val kind = DowDiceSystem.kind(kindId)
        val face = kind.faces.first { it.symbol == symbol }
        return DowDieResult("test_${face.id}", kind.id, face.id, face.rank, face.symbol, kind.sides)
    }

    private fun chain(q: Double, m: Int): Double =
        if (m <= 0) 0.0 else if (q >= 1.0) m.toDouble() else q * (1.0 - q.pow(m.toDouble())) / (1.0 - q)

    // -----------------------------------------------------------------------
    // 1. Catalog integrity
    // -----------------------------------------------------------------------

    @Test
    fun everyKindHasConsistentSidesFacesAndUniqueIds() {
        assertTrue(DowDiceSystem.kinds.size >= 13)
        DowDiceSystem.kinds.values.forEach { kind ->
            assertEquals("${kind.id} sides", kind.faces.size, kind.sides)
            assertTrue("${kind.id} needs faces", kind.faces.isNotEmpty())
            assertEquals("${kind.id} unique face ids", kind.sides, kind.faces.map { it.id }.distinct().size)
            assertTrue("${kind.id} ranks", kind.faces.all { it.rank >= 1 })
        }
        assertEquals(DowDiceSystem.kinds.size, DowDiceSystem.kinds.values.map { it.id }.toSet().size)
        assertEquals(4, DowDiceSystem.kinds.values.count { it.dieClass == DowDieClass.ACTION })
        assertEquals(6, DowDiceSystem.kinds.values.count { it.dieClass == DowDieClass.EXPOSURE })
        assertEquals(3, DowDiceSystem.kinds.values.count { it.dieClass == DowDieClass.BITE_SPREAD })
        val spreadCounts = mapOf(
            DowDiceSystem.BITE_SPREAD_STANDARD to intArrayOf(6, 6),
            DowDiceSystem.BITE_SPREAD_SLOW to intArrayOf(8, 4),
            DowDiceSystem.BITE_SPREAD_FAST to intArrayOf(3, 5),
        )
        spreadCounts.forEach { (kindId, counts) ->
            val kind = DowDiceSystem.kind(kindId)
            assertEquals("$kindId blanks", counts[0], kind.faces.count { it.symbol == DowDieSymbol.BLANK })
            assertEquals("$kindId bites", counts[1], kind.faces.count { it.symbol == DowDieSymbol.BITTEN })
            assertEquals("$kindId only blank/bite", kind.sides, counts[0] + counts[1])
        }
    }

    // -----------------------------------------------------------------------
    // 2. Exposure counts and distinct vectors
    // -----------------------------------------------------------------------

    @Test
    fun exposureKindsHaveExactSymbolCountsAndDistinctRiskVectors() {
        val expected = mapOf(
            DowDiceSystem.EXPOSURE_STANDARD to intArrayOf(6, 3, 2, 1),
            DowDiceSystem.EXPOSURE_MILD to intArrayOf(10, 3, 2, 1),
            DowDiceSystem.EXPOSURE_COLD_SNAP to intArrayOf(5, 5, 5, 1),
            DowDiceSystem.EXPOSURE_BLOODBATH to intArrayOf(4, 5, 1, 2),
            DowDiceSystem.EXPOSURE_WHITEOUT to intArrayOf(4, 4, 5, 3),
            DowDiceSystem.EXPOSURE_PLAGUE to intArrayOf(6, 3, 2, 5),
        )
        assertEquals(6, expected.size)
        val vectors = mutableSetOf<Triple<Double, Double, Double>>()
        expected.forEach { (kindId, counts) ->
            val kind = DowDiceSystem.kind(kindId)
            assertEquals(kind.sides, counts.sum())
            fun count(symbol: DowDieSymbol) = kind.faces.count { it.symbol == symbol }
            assertEquals("$kindId blank", counts[0], count(DowDieSymbol.BLANK))
            assertEquals("$kindId wound", counts[1], count(DowDieSymbol.WOUND))
            assertEquals("$kindId frost", counts[2], count(DowDieSymbol.FROSTBITE))
            assertEquals("$kindId bite", counts[3], count(DowDieSymbol.BITTEN))
            val odds = DowDiceSystem.odds(kindId)
            vectors += Triple(odds.pWound, odds.pFrostbite, odds.pBitten)
        }
        assertEquals("Each exposure kind changes the shape of risk", 6, vectors.size)
    }

    // -----------------------------------------------------------------------
    // 3. Action dice exact thresholds
    // -----------------------------------------------------------------------

    @Test
    fun actionDiceExactAtLeastProbabilities() {
        val expectations = mapOf(
            DowDiceSystem.ACTION_STANDARD to listOf(6.0 / 6, 5.0 / 6, 4.0 / 6, 3.0 / 6, 2.0 / 6, 1.0 / 6),
            DowDiceSystem.ACTION_REINFORCED to (1..6).map { (9 - it) / 8.0 },
            DowDiceSystem.ACTION_BLESSED to listOf(10.0 / 10, 9.0 / 10, 8.0 / 10, 7.0 / 10, 6.0 / 10, 5.0 / 10),
            DowDiceSystem.ACTION_CURSED to listOf(8.0 / 8, 6.0 / 8, 4.0 / 8, 2.0 / 8, 1.0 / 8, 1.0 / 8),
        )
        expectations.forEach { (kindId, values) ->
            values.forEachIndexed { index, expected ->
                assertEquals("$kindId P(>=${index + 1})", expected, DowDiceSystem.pAtLeast(kindId, index + 1), epsilon)
            }
        }
        assertEquals(0.5, DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_STANDARD, 4), epsilon)
        assertEquals(0.625, DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_REINFORCED, 4), epsilon)
        assertEquals(0.7, DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_BLESSED, 4), epsilon)
        assertEquals(0.25, DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_CURSED, 4), epsilon)
        assertEquals("CURSED keeps cost-6 reachable with four dice", 0.4138, 1.0 - (7.0 / 8.0).pow(4.0), 1e-4)
        assertEquals(3.5, DowDiceSystem.kind(DowDiceSystem.ACTION_STANDARD).faces.map { it.rank }.average(), epsilon)
        assertEquals(4.5, DowDiceSystem.kind(DowDiceSystem.ACTION_REINFORCED).faces.map { it.rank }.average(), epsilon)
        assertEquals(4.9, DowDiceSystem.kind(DowDiceSystem.ACTION_BLESSED).faces.map { it.rank }.average(), epsilon)
        assertEquals(2.75, DowDiceSystem.kind(DowDiceSystem.ACTION_CURSED).faces.map { it.rank }.average(), epsilon)
    }

    // -----------------------------------------------------------------------
    // 4. Expected values from the bible table
    // -----------------------------------------------------------------------

    @Test
    fun woundChainAndDeathExpectationsMatchTheBibleTable() {
        data class Row(
            val kind: String,
            val pBlank: Double,
            val pWound: Double,
            val pFrost: Double,
            val pBite: Double,
            val deaths0: Double,
            val deaths2: Double,
        )
        val rows = listOf(
            Row(DowDiceSystem.EXPOSURE_STANDARD, 6.0 / 12, 3.0 / 12, 2.0 / 12, 1.0 / 12, 0.14583333333333334, 0.5625),
            Row(DowDiceSystem.EXPOSURE_MILD, 10.0 / 16, 3.0 / 16, 2.0 / 16, 1.0 / 16, 0.0947265625, 0.4072265625),
            Row(DowDiceSystem.EXPOSURE_COLD_SNAP, 5.0 / 16, 5.0 / 16, 5.0 / 16, 1.0 / 16, 0.135009765625, 0.760009765625),
            Row(DowDiceSystem.EXPOSURE_BLOODBATH, 4.0 / 12, 5.0 / 12, 1.0 / 12, 2.0 / 12, 0.3518518518518518, 0.8518518518518519),
            Row(DowDiceSystem.EXPOSURE_WHITEOUT, 4.0 / 16, 4.0 / 16, 5.0 / 16, 3.0 / 16, 0.43359375, 0.99609375),
            Row(DowDiceSystem.EXPOSURE_PLAGUE, 6.0 / 16, 3.0 / 16, 2.0 / 16, 5.0 / 16, 0.6298828125, 0.9423828125),
        )
        rows.forEach { row ->
            val odds = DowDiceSystem.odds(row.kind)
            assertEquals("${row.kind} pBlank", row.pBlank, odds.pBlank, epsilon)
            assertEquals("${row.kind} pWound", row.pWound, odds.pWound, epsilon)
            assertEquals("${row.kind} pFrost", row.pFrost, odds.pFrostbite, epsilon)
            assertEquals("${row.kind} pBite", row.pBite, odds.pBitten, epsilon)
            assertEquals("${row.kind} E[wound tokens]", row.pWound + row.pFrost, odds.expectedWoundTokens, epsilon)

            val q = 1.0 - row.pBlank
            for (m in 0..5) {
                assertEquals(
                    "${row.kind} E[chain m=$m]",
                    chain(q, m),
                    DowDiceSystem.expectedChainDeaths(row.kind, m),
                    epsilon,
                )
            }
            assertEquals("${row.kind} E[deaths @0w]", row.deaths0, DowDiceSystem.expectedDeaths(row.kind, 0, 2), epsilon)
            assertEquals("${row.kind} E[deaths @1w]", row.deaths0, DowDiceSystem.expectedDeaths(row.kind, 1, 2), epsilon)
            assertEquals("${row.kind} E[deaths @2w]", row.deaths2, DowDiceSystem.expectedDeaths(row.kind, 2, 2), epsilon)
        }
        assertEquals(0.75, DowDiceSystem.expectedChainDeaths(DowDiceSystem.EXPOSURE_STANDARD, 2), epsilon)
        assertEquals(1.16015625, DowDiceSystem.expectedChainDeaths(DowDiceSystem.EXPOSURE_COLD_SNAP, 2), epsilon)
        assertEquals(1.3125, DowDiceSystem.expectedChainDeaths(DowDiceSystem.EXPOSURE_WHITEOUT, 2), epsilon)
    }

    @Test
    fun policyAdjustmentsChangeTheFormulaNotTheDice() {
        // Sparky: a bite becomes a wound and never starts a chain.
        assertEquals(
            1.0 / 12.0,
            DowDiceSystem.expectedDeaths(
                DowDiceSystem.EXPOSURE_STANDARD,
                0,
                2,
                DowExposurePolicy(biteToWound = true),
            ),
            epsilon,
        )
        // The victim's own spread immunity does not reduce the chain their bite would start;
        // callers pass an already-filtered othersAtLocation.
        assertEquals(
            1.0 / 12.0 * 1.75,
            DowDiceSystem.expectedDeaths(
                DowDiceSystem.EXPOSURE_STANDARD,
                0,
                2,
                DowExposurePolicy(biteSpreadIgnored = true),
            ),
            epsilon,
        )
        // Buddy's fourth slot prevents the wound-token death at two wounds.
        assertEquals(
            1.0 / 12.0 * 1.75,
            DowDiceSystem.expectedDeaths(
                DowDiceSystem.EXPOSURE_STANDARD,
                2,
                2,
                DowExposurePolicy(woundLimit = 4),
            ),
            epsilon,
        )
        // Hugo: WOUND and FROSTBITE count as blanks before the formula.
        val hugo = DowDiceSystem.expectedDeaths(
            DowDiceSystem.EXPOSURE_STANDARD,
            2,
            2,
            DowExposurePolicy(
                faceOverride = mapOf(
                    DowDieSymbol.WOUND to DowDieSymbol.BLANK,
                    DowDieSymbol.FROSTBITE to DowDieSymbol.BLANK,
                ),
            ),
        )
        assertEquals(1.0 / 12.0 * 1.75, hugo, epsilon)
        assertTrue("Hugo is safer than the baseline", hugo < 0.5625)
    }

    // -----------------------------------------------------------------------
    // 5. Bite spread
    // -----------------------------------------------------------------------

    @Test
    fun blankStopsTheChainAndAnyOtherFaceKillsAndContinues() {
        val base = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(0, 1, "arthur_thurston", DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
        assertEquals(3, base.survivorsAt(DowBoard.LIBRARY).size)

        val stopped = DowEngine.resolveBiteSpread(
            base,
            DowBoard.LIBRARY,
            DowDiceSystem.EXPOSURE_STANDARD,
            listOf(
                result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN),
                result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK),
            ),
        )
        assertEquals("One death before the blank", 1, stopped.allSurvivors().count { it.second.isDead })
        assertEquals("Two survivors remain", 2, stopped.survivorsAt(DowBoard.LIBRARY).size)

        val continued = DowEngine.resolveBiteSpread(
            base,
            DowBoard.LIBRARY,
            DowDiceSystem.EXPOSURE_STANDARD,
            listOf(
                result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.WOUND),
                result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN),
                result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.FROSTBITE),
            ),
        )
        assertEquals("Wound and frost also kill and continue", 3, continued.allSurvivors().count { it.second.isDead })
    }

    @Test
    fun beginBiteSpreadNeverTargetsTheLiveSource() {
        val base = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
        val source = base.players[0].survivors[0]
        val pending = DowEngine.beginBiteSpread(base, base.players[0].id, source.instanceId).pendingBite
        assertNotNull("A live source should start a chain with another survivor", pending)
        assertNotEquals("The source cannot bite itself", source.instanceId, pending!!.targetSurvivorId)
    }

    @Test
    fun killChoiceStopsWithoutRollingAndIgnoredSurvivorsAreSkipped() {
        val base = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
        val source = base.players[0].survivors[0]
        val deadSource = base.copy(
            players = base.players.map { player ->
                player.copy(
                    survivors = player.survivors.map {
                        if (it.instanceId == source.instanceId) it.copy(isDead = true) else it
                    },
                )
            },
        )
        val pending = DowEngine.beginBiteSpread(deadSource, base.players[0].id, source.instanceId)
        assertNotNull("A bite choice should be pending", pending.pendingBite)
        val rolledBefore = pending.rollFeed.size
        val killed = DowEngine.chooseBiteSpread(pending, DowBiteChoice.KILL)
        assertNull(killed.pendingBite)
        assertTrue(killed.allSurvivors().any { it.second.isDead && it.second.cardId != "alexis_grey" })
        assertEquals("KILL does not roll", rolledBefore, killed.rollFeed.size)

        val sparky = state()
            .withSurvivor(0, 0, "sparky", DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
        val afterSparky = DowEngine.resolveBiteSpread(
            sparky,
            DowBoard.LIBRARY,
            DowDiceSystem.EXPOSURE_STANDARD,
            listOf(result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)),
        )
        val sparkySurvivor = afterSparky.allSurvivors().first { it.second.cardId == "sparky" }.second
        assertFalse("Sparky is ignored by the spread", sparkySurvivor.isDead)
        assertEquals(1, afterSparky.allSurvivors().count { it.second.isDead && it.second.cardId != "sparky" })

        val twoEligible = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(0, 1, "arthur_thurston", DowBoard.LIBRARY)
        val capped = DowEngine.resolveBiteSpread(
            twoEligible,
            DowBoard.LIBRARY,
            DowDiceSystem.EXPOSURE_STANDARD,
            List(6) { result(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN) },
        )
        assertEquals("Cap is the candidate count, not 12", 2, capped.allSurvivors().count { it.second.isDead })
    }

    @Test
    fun travelBiteCreatesPendingSpreadAtDestinationForLowestInfluenceSurvivor() {
        // Rulebook p.11 note: if a moved survivor is bitten, the bite spreads at the location
        // they just moved to. The controller of the lowest-influence survivor there must choose.
        val bite = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)
        val base = state(players = 3)
            .withSurvivor(0, 0, "alexis_grey", DowBoard.COLONY_ID)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.HOSPITAL)
            .withSurvivor(2, 0, "arthur_thurston", DowBoard.HOSPITAL)
        val mover = base.players[0].survivors[0]
        val moveAction = DowAction(
            senderId = base.players[0].id,
            actionType = DowActionTypes.MOVE,
            survivorId = mover.instanceId,
            destinationId = DowBoard.HOSPITAL,
        )
        val outcome = DowEngine.applyAction(base, moveAction, FixedRandom(intArrayOf(bite)))
        assertTrue(outcome.accepted)
        assertTrue(
            "Moved survivor dies from the bite",
            outcome.state.playerById(base.players[0].id)!!.survivorById(mover.instanceId)!!.isDead,
        )
        val pending = outcome.state.pendingBite
        assertNotNull("Bite must pause for a Kill/Roll choice instead of auto-resolving", pending)
        assertEquals("Spread happens at the destination location", DowBoard.HOSPITAL, pending!!.locationId)
        val survivorsAtHospital = outcome.state.survivorsAt(DowBoard.HOSPITAL)
        assertEquals("No automatic chain kills while waiting for the choice", 2, survivorsAtHospital.size)
        val lowest = survivorsAtHospital.minByOrNull { (player, survivor) ->
            DowEngine.survivorInfluence(outcome.state, player, survivor)
        }!!
        assertEquals(lowest.second.instanceId, pending.targetSurvivorId)
        assertEquals(lowest.first.id, pending.waitingForPlayerId)

        val moveStory = com.example.games.deadofwinter.viewmodel.DowActionFeedback.storyFor(
            sequence = 1L,
            previous = base,
            next = outcome.state,
            action = moveAction,
            outcome = outcome,
            localPlayerId = base.players[0].id,
        )
        assertNotNull(moveStory)
        assertEquals(DowStoryPhase.PRE_ROLL, moveStory!!.phase)
        assertTrue(moveStory.introHeadlineEn.contains("travelling", ignoreCase = true))
        assertTrue(
            "Result story must clearly announce the spread and who must choose",
            moveStory.biteAlertEn.contains("must choose", ignoreCase = true) &&
                moveStory.biteAlertEn.contains("Hospital", ignoreCase = true),
        )
    }

    @Test
    fun biteSpreadChoiceRollKillsOnNonBlankAndPassesToNextLowestInfluence() {
        val base = state(players = 3)
            .withSurvivor(0, 0, "alexis_grey", DowBoard.HOSPITAL)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.HOSPITAL)
            .withSurvivor(2, 0, "arthur_thurston", DowBoard.HOSPITAL)
        val source = base.players[0].survivors[0]
        val deadSource = base.copy(
            players = base.players.map { player ->
                player.copy(
                    survivors = player.survivors.map {
                        if (it.instanceId == source.instanceId) it.copy(isDead = true) else it
                    },
                )
            },
        )
        val pendingState = DowEngine.beginBiteSpread(deadSource, base.players[0].id, source.instanceId)
        val pending = requireNotNull(pendingState.pendingBite)
        val rollAction = DowAction(
            senderId = pending.waitingForPlayerId ?: pending.targetPlayerId,
            actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
            biteChoice = DowBiteChoice.ROLL.name,
        )
        val nonBlank = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.WOUND)
        val outcome = DowEngine.applyAction(pendingState, rollAction, FixedRandom(intArrayOf(nonBlank)))
        assertTrue(outcome.accepted)
        assertEquals(1, outcome.rolls.count { it.label == "Bite spread" })
        assertTrue(
            "Any non-blank spread roll kills the threatened survivor",
            outcome.state.allSurvivors().any { it.second.instanceId == pending.targetSurvivorId && it.second.isDead },
        )
        val nextPending = outcome.state.pendingBite
        assertNotNull("Bite passes to the next lowest-influence survivor at the same location", nextPending)
        assertEquals(DowBoard.HOSPITAL, nextPending!!.locationId)
        val remaining = outcome.state.survivorsAt(DowBoard.HOSPITAL)
        assertEquals(1, remaining.size)
        assertEquals(remaining.single().second.instanceId, nextPending.targetSurvivorId)

        val story = com.example.games.deadofwinter.viewmodel.DowActionFeedback.storyFor(
            sequence = 2L,
            previous = pendingState,
            next = outcome.state,
            action = rollAction,
            outcome = outcome,
            localPlayerId = pending.waitingForPlayerId,
        )
        assertNotNull(story)
        assertEquals(DowStoryPhase.PRE_ROLL, story!!.phase)
        assertEquals(listOf("Bite spread"), story.exposureRolls.map { it.label })
        assertTrue(story.rollSummaryEn.startsWith("Bite spread:"))
        assertTrue(story.biteAlertEn.contains("must choose", ignoreCase = true))
    }

    @Test
    fun biteSpreadKillAndBlankRollStopTheChain() {
        val base = state(players = 2)
            .withSurvivor(0, 0, "alexis_grey", DowBoard.HOSPITAL)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.HOSPITAL)
        val source = base.players[0].survivors[0]
        val pendingState = DowEngine.beginBiteSpread(base, base.players[0].id, source.instanceId)
        val pending = requireNotNull(pendingState.pendingBite)

        val killAction = DowAction(
            senderId = pending.waitingForPlayerId ?: pending.targetPlayerId,
            actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
            biteChoice = DowBiteChoice.KILL.name,
        )
        val killed = DowEngine.applyAction(pendingState, killAction, FixedRandom(intArrayOf(0)))
        assertTrue(killed.accepted)
        assertNull(killed.state.pendingBite)
        assertTrue(killed.rolls.isEmpty())
        assertTrue(killed.state.allSurvivors().any { it.second.instanceId == pending.targetSurvivorId && it.second.isDead })
        val killStory = com.example.games.deadofwinter.viewmodel.DowActionFeedback.storyFor(
            sequence = 3L,
            previous = pendingState,
            next = killed.state,
            action = killAction,
            outcome = killed,
            localPlayerId = pending.waitingForPlayerId,
        )
        assertNotNull(killStory)
        assertEquals(DowStoryPhase.RESULT, killStory!!.phase)
        assertTrue(killStory.headlineEn.contains("sacrifices", ignoreCase = true))

        val rollAction = DowAction(
            senderId = pending.waitingForPlayerId ?: pending.targetPlayerId,
            actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
            biteChoice = DowBiteChoice.ROLL.name,
        )
        val blank = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK)
        val saved = DowEngine.applyAction(pendingState, rollAction, FixedRandom(intArrayOf(blank)))
        assertTrue(saved.accepted)
        assertNull("Blank stops the bite chain", saved.state.pendingBite)
        assertTrue(
            "Blank saves the threatened survivor",
            saved.state.allSurvivors().any { it.second.instanceId == pending.targetSurvivorId && !it.second.isDead },
        )
        assertEquals(1, saved.rolls.count { it.label == "Bite spread" })
        assertTrue(saved.rolls.single().face.equals(DowExposureFace.BLANK.name, ignoreCase = true))
    }

    // -----------------------------------------------------------------------
    // 6. Frostbite upkeep and per-survivor wound limit
    // -----------------------------------------------------------------------

    @Test
    fun frostbiteUpkeepIsOneWoundAndBuddyHasAFourWoundLimit() {
        var base = state()
        base = base.withSurvivor(1, 0, "alexis_grey", frostbite = 1)
        val turned = DowEngine.applyAction(
            base,
            DowAction(senderId = base.players[0].id, actionType = DowActionTypes.END_TURN),
            Random(3),
        )
        assertTrue(turned.accepted)
        val nextActive = turned.state.activePlayer()!!
        assertEquals("Turn passes to player 1", base.players[1].id, nextActive.id)
        val frostbitten = nextActive.survivors[0]
        assertEquals("One wound for one frost token", 1, frostbitten.wounds)
        assertTrue(frostbitten.isAlive())

        var twoTokens = state()
        twoTokens = twoTokens.withSurvivor(1, 0, "alexis_grey", frostbite = 2)
        val twoTurned = DowEngine.applyAction(
            twoTokens,
            DowAction(senderId = twoTokens.players[0].id, actionType = DowActionTypes.END_TURN),
            Random(3),
        )
        val victim = twoTurned.state.activePlayer()!!.survivors[0]
        assertEquals("Never one wound per token", 1, victim.wounds)
        assertTrue("Two frost plus one wound reaches the limit", victim.isDead)

        var buddyState = state().withSurvivor(0, 0, "buddy_davis", wounds = 2)
        val buddy = buddyState.players[0].survivors[0]
        val woundIndex = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.WOUND)
        val atThree = DowEngine.resolveExposure(
            buddyState,
            buddyState.players[0].id,
            buddy.instanceId,
            DowExposureCause.TEST,
            FixedRandom(intArrayOf(woundIndex)),
        )
        val buddyAt3 = atThree.state.players[0].survivors[0]
        assertEquals(3, buddyAt3.totalWounds())
        assertTrue("Buddy survives 3", buddyAt3.isAlive())

        val atFour = DowEngine.resolveExposure(
            atThree.state,
            atThree.state.players[0].id,
            buddyAt3.instanceId,
            DowExposureCause.TEST,
            FixedRandom(intArrayOf(woundIndex)),
        )
        val buddyAt4 = atFour.state.players[0].survivors[0]
        assertEquals(4, buddyAt4.totalWounds())
        assertTrue("Buddy dies at 4", buddyAt4.isDead)
    }

    // -----------------------------------------------------------------------
    // 7. Survivor policies
    // -----------------------------------------------------------------------

    @Test
    fun harmanTurnsFrostIntoAWound() {
        val base = state().withSurvivor(0, 0, "harman_brooks")
        val survivor = base.players[0].survivors[0]
        val frost = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.FROSTBITE)
        val result = DowEngine.resolveExposure(
            base,
            base.players[0].id,
            survivor.instanceId,
            DowExposureCause.TEST,
            FixedRandom(intArrayOf(frost)),
        )
        val after = result.state.players[0].survivors[0]
        assertEquals(0, after.frostbite)
        assertEquals(1, after.wounds)
    }

    @Test
    fun sparkyTurnsABiteIntoAWound() {
        val base = state().withSurvivor(0, 0, "sparky")
        val survivor = base.players[0].survivors[0]
        val bite = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)
        val result = DowEngine.resolveExposure(
            base,
            base.players[0].id,
            survivor.instanceId,
            DowExposureCause.TEST,
            FixedRandom(intArrayOf(bite)),
        )
        val after = result.state.players[0].survivors[0]
        assertFalse(after.isDead)
        assertEquals(1, after.wounds)
    }

    @Test
    fun hugoBlanksWoundsAndFrostOnlyWhileMoving() {
        val base = state().withSurvivor(0, 0, "hugo_valentine", DowBoard.COLONY_ID)
        val survivor = base.players[0].survivors[0]
        val woundIndex = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.WOUND)
        val move = DowEngine.applyAction(
            base,
            DowAction(
                senderId = base.players[0].id,
                actionType = DowActionTypes.MOVE,
                survivorId = survivor.instanceId,
                destinationId = DowBoard.GROCERY,
            ),
            FixedRandom(intArrayOf(woundIndex)),
        )
        assertTrue(move.accepted)
        assertEquals("Hugo still rolls", 1, move.rolls.size)
        val moved = move.state.players[0].survivors[0]
        assertEquals(0, moved.wounds)
        assertFalse(moved.isDead)

        val bite = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)
        val bitten = DowEngine.applyAction(
            base,
            DowAction(
                senderId = base.players[0].id,
                actionType = DowActionTypes.MOVE,
                survivorId = survivor.instanceId,
                destinationId = DowBoard.GROCERY,
            ),
            FixedRandom(intArrayOf(bite)),
        )
        assertTrue(bitten.state.players[0].survivors[0].isDead)
    }

    @Test
    fun attackKillsZombieFirstThenBiteStillKillsTheAttacker() {
        // Rulebook p.8/10/13: the targeted zombie is killed first, then the attacker rolls exposure.
        // A bitten result kills the attacker, but it does not undo the zombie kill.
        val bite = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)
        var base = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.POLICE)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.COLONY_ID)
            .withDice(0, listOf(6))
            .withLocation(DowBoard.POLICE, zombies = 1)
        val attacker = base.players[0].survivors[0]
        val outcome = DowEngine.applyAction(
            base,
            DowAction(
                senderId = base.players[0].id,
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = attacker.instanceId,
                dieIndex = 0,
            ),
            FixedRandom(intArrayOf(bite)),
        )
        assertTrue(outcome.accepted)
        assertEquals(
            "Zombie must still be killed even when the attack exposure roll is a bite",
            0,
            outcome.state.locations[DowBoard.POLICE]!!.zombies,
        )
        assertTrue(
            "A bite exposure roll kills the attacking survivor",
            outcome.state.playerById(base.players[0].id)!!.survivorById(attacker.instanceId)!!.isDead,
        )
        assertEquals(1, outcome.rolls.count { it.label == "Exposure" })
    }

    @Test
    fun mikeAndDanicaAttackWithoutExposureAndRodMovesWithoutExposure() {
        val bite = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)
        listOf("mike_cho", "danica_walker").forEach { cardId ->
            var base = state().withSurvivor(0, 0, cardId, DowBoard.COLONY_ID)
            base = base.withDice(0, listOf(6))
            val survivor = base.players[0].survivors[0]
            val outcome = DowEngine.applyAction(
                base,
                DowAction(
                    senderId = base.players[0].id,
                    actionType = DowActionTypes.ATTACK_ZOMBIE,
                    survivorId = survivor.instanceId,
                    dieIndex = 0,
                ),
                FixedRandom(intArrayOf(bite)),
            )
            assertTrue(outcome.accepted)
            assertTrue("$cardId must not roll exposure", outcome.rolls.isEmpty())
            assertFalse(outcome.state.players[0].survivors[0].isDead)
        }

        val rod = state().withSurvivor(0, 0, "rod_miller", DowBoard.COLONY_ID)
        val rodSurvivor = rod.players[0].survivors[0]
        val moved = DowEngine.applyAction(
            rod,
            DowAction(
                senderId = rod.players[0].id,
                actionType = DowActionTypes.MOVE,
                survivorId = rodSurvivor.instanceId,
                destinationId = DowBoard.GROCERY,
            ),
            FixedRandom(intArrayOf(bite)),
        )
        assertTrue(moved.accepted)
        assertTrue("Rod must not roll exposure", moved.rolls.isEmpty())
        assertFalse(moved.state.players[0].survivors[0].isDead)
    }

    // -----------------------------------------------------------------------
    // 8. Action dice wiring, takeDie, and the food cap
    // -----------------------------------------------------------------------

    @Test
    fun profilesRollTheirOwnActionKindAndCount() {
        val standard = state().copy(diceProfile = DowDiceSystem.PROFILE_STANDARD)
        val rolled = DowEngine.rollActionDice(standard, Random(11))
        val active = rolled.activePlayer()!!
        assertEquals(1 + active.livingSurvivors().size, active.dice.size)
        assertTrue(active.dice.all { DowDiceSystem.kind(it.kindId).dieClass == DowDieClass.ACTION })
        assertEquals(DowDiceSystem.ACTION_STANDARD, active.dice.first().kindId)

        val bloodbath = state().copy(diceProfile = DowDiceSystem.PROFILE_BLOODBATH)
        val reinforced = DowEngine.rollActionDice(bloodbath, Random(12))
        assertTrue(reinforced.activePlayer()!!.dice.all { it.kindId == DowDiceSystem.ACTION_REINFORCED })
        assertEquals(1 + reinforced.activePlayer()!!.livingSurvivors().size, reinforced.activePlayer()!!.dice.size)

        val expected = mapOf(
            DowDiceSystem.PROFILE_STANDARD to (DowDiceSystem.ACTION_STANDARD to DowDiceSystem.EXPOSURE_STANDARD),
            DowDiceSystem.PROFILE_FIRST_NIGHT to (DowDiceSystem.ACTION_STANDARD to DowDiceSystem.EXPOSURE_MILD),
            DowDiceSystem.PROFILE_COLD_SNAP to (DowDiceSystem.ACTION_STANDARD to DowDiceSystem.EXPOSURE_COLD_SNAP),
            DowDiceSystem.PROFILE_BLOODBATH to (DowDiceSystem.ACTION_REINFORCED to DowDiceSystem.EXPOSURE_BLOODBATH),
            DowDiceSystem.PROFILE_WHITEOUT to (DowDiceSystem.ACTION_BLESSED to DowDiceSystem.EXPOSURE_WHITEOUT),
            DowDiceSystem.PROFILE_PLAGUE to (DowDiceSystem.ACTION_STANDARD to DowDiceSystem.EXPOSURE_PLAGUE),
        )
        expected.forEach { (profileId, kinds) ->
            val profile = DowDiceSystem.profile(profileId)
            assertEquals(profileId, kinds.first, profile.actionKindId)
            assertEquals(profileId, kinds.second, profile.exposureKindId)
        }
    }

    @Test
    fun takeDieRejectsAnExplicitInsufficientDieButAutoPicksTheLowest() {
        val base = state().withDice(0, listOf(2, 5))
        val playerId = base.players[0].id
        assertNull("An explicitly selected insufficient die must not be substituted", DowEngine.takeDie(base, playerId, 0, 4))
        val auto = DowEngine.takeDie(base, playerId, -1, 4)
        assertNotNull(auto)
        assertEquals(5, auto!!.second)
        assertNull("autoPick=false rejects rather than substituting", DowEngine.takeDie(base, playerId, -1, 4, autoPick = false))
        val byId = DowEngine.takeDie(base, playerId, -1, 4, dieId = "die_test_${playerId}_1")
        assertEquals(5, byId!!.second)
        assertTrue(DowEngine.canSpendDie(base, playerId, "die_test_${playerId}_1", 4))
        assertFalse(DowEngine.canSpendDie(base, playerId, "die_test_${playerId}_0", 4))
    }

    @Test
    fun spendFoodCapsAtTheActionDieMaximum() {
        var base = state().withDice(0, listOf(7), DowDiceSystem.ACTION_REINFORCED)
        base = base.copy(colony = base.colony.copy(food = 5))
        val playerId = base.players[0].id
        val dieId = base.players[0].dice[0].id
        val raised = DowEngine.spendFood(base, playerId, dieId, 2)
        assertEquals(8, raised.players[0].dice[0].rank)
        assertEquals(
            "A raised die must point at the catalog face for its new rank",
            DowDiceSystem.faceForRank(DowDiceSystem.ACTION_REINFORCED, 8)!!.id,
            raised.players[0].dice[0].faceId,
        )
        assertEquals(3, raised.colony.food)
        val wasted = DowEngine.spendFood(raised, playerId, dieId, 2)
        assertEquals("No gain at max rank", raised.colony.food, wasted.colony.food)
        assertEquals(8, wasted.players[0].dice[0].rank)
    }

    // -----------------------------------------------------------------------
    // 9. Exposure cause matrix
    // -----------------------------------------------------------------------

    @Test
    fun exposureRollsOnlyForThePrintedCauses() {
        val standard = "alexis_grey"
        val blank = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK)

        val moveState = state().withSurvivor(0, 0, standard, DowBoard.COLONY_ID)
        val mover = moveState.players[0].survivors[0]
        val moveOutcome = DowEngine.applyAction(
            moveState,
            DowAction(senderId = moveState.players[0].id, actionType = DowActionTypes.MOVE, survivorId = mover.instanceId, destinationId = DowBoard.GROCERY),
            FixedRandom(intArrayOf(blank)),
        )
        assertEquals(1, moveOutcome.rolls.count { it.label == "Exposure" })

        val attackState = state().withSurvivor(0, 0, standard, DowBoard.COLONY_ID).withDice(0, listOf(6))
        val attacker = attackState.players[0].survivors[0]
        val attackOutcome = DowEngine.applyAction(
            attackState,
            DowAction(senderId = attackState.players[0].id, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = attacker.instanceId, dieIndex = 0),
            FixedRandom(intArrayOf(blank)),
        )
        assertEquals(1, attackOutcome.rolls.count { it.label == "Exposure" })

        var raxxon = state(modules = listOf(DowModule.RAXXON.name)).withSurvivor(0, 0, standard, DowBoard.RAXXON)
        val searcher = raxxon.players[0].survivors[0]
        val drawn = raxxon.locations.getValue(DowBoard.RAXXON).itemDeck.take(1)
        raxxon = raxxon.copy(
            pendingSearch = DowPendingSearch(raxxon.players[0].id, searcher.instanceId, DowBoard.RAXXON, drawn, 0),
        )
        val raxxonOutcome = DowEngine.applyAction(
            raxxon,
            DowAction(senderId = raxxon.players[0].id, actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0),
            FixedRandom(intArrayOf(blank)),
        )
        assertEquals(1, raxxonOutcome.rolls.count { it.label == "Exposure" })

        val barricade = state().withSurvivor(0, 0, standard, DowBoard.COLONY_ID).withDice(0, listOf(1))
        val builder = barricade.players[0].survivors[0]
        val barricadeOutcome = DowEngine.applyAction(
            barricade,
            DowAction(senderId = barricade.players[0].id, actionType = DowActionTypes.BARRICADE, survivorId = builder.instanceId, dieIndex = 0),
            FixedRandom(intArrayOf(blank)),
        )
        assertTrue(barricadeOutcome.rolls.isEmpty())

        val search = state().withSurvivor(0, 0, standard, DowBoard.GROCERY).withDice(0, listOf(6))
        val searcher2 = search.players[0].survivors[0]
        val searchOutcome = DowEngine.applyAction(
            search,
            DowAction(senderId = search.players[0].id, actionType = DowActionTypes.SEARCH, survivorId = searcher2.instanceId, dieIndex = 0),
            FixedRandom(intArrayOf(blank)),
        )
        assertTrue(searchOutcome.accepted)
        assertTrue(searchOutcome.rolls.isEmpty())

        val pvp = state().withSurvivor(0, 0, standard, DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
            .withDice(0, listOf(6))
        val pvpAttacker = pvp.players[0].survivors[0]
        val pvpTarget = pvp.players[1].survivors[0]
        val pvpOutcome = DowEngine.applyAction(
            pvp,
            DowAction(senderId = pvp.players[0].id, actionType = DowActionTypes.ATTACK_SURVIVOR,
                survivorId = pvpAttacker.instanceId,
                targetPlayerId = pvp.players[1].id,
                targetSurvivorId = pvpTarget.instanceId,
                dieIndex = 0,
            ),
            FixedRandom(intArrayOf(blank)),
        )
        assertTrue(pvpOutcome.accepted)
        assertTrue(pvpOutcome.rolls.isEmpty())

        val bandit = state().withSurvivor(0, 0, standard, DowBoard.LIBRARY)
            .withLocation(DowBoard.LIBRARY, zombies = 0, bandits = 1)
            .withDice(0, listOf(6))
        val hunter = bandit.players[0].survivors[0]
        val banditOutcome = DowEngine.applyAction(
            bandit,
            DowAction(senderId = bandit.players[0].id, actionType = DowActionTypes.ATTACK_BANDIT, survivorId = hunter.instanceId, dieIndex = 0),
            FixedRandom(intArrayOf(1)),
        )
        assertTrue(banditOutcome.accepted)
        assertTrue(banditOutcome.rolls.none { it.label == "Exposure" })
    }

    @Test
    fun crossroadsExposureRollsThreeTypedDiceAndFeedsStoryPresentation() {
        var base = state(crossroads = true).withSurvivor(0, 0, "alexis_grey", DowBoard.GROCERY)
        val player = base.players[0]
        val survivor = player.survivors[0]
        base = base.copy(
            activeCrossroads = DowActiveCrossroads("horde", player.id, "MOVE"),
            drawnCrossroadsId = "horde",
            crossroadsDeck = emptyList(),
        )
        val blank = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK)
        val action = DowAction(
            senderId = player.id,
            actionType = DowActionTypes.RESOLVE_CROSSROADS,
            optionIndex = 0,
            survivorId = survivor.instanceId,
        )
        val outcome = DowEngine.applyAction(
            base,
            action,
            FixedRandom(intArrayOf(blank)),
        )
        assertTrue(outcome.accepted)
        assertEquals(3, outcome.rolls.count { it.label == "Exposure" })
        assertEquals(3, outcome.rolls.count { it.dieKind == DowDiceSystem.EXPOSURE_STANDARD })
        assertTrue(outcome.rolls.all { it.sides == 12 && it.faceId != null && it.rank != null })
        val story = com.example.games.deadofwinter.viewmodel.DowActionFeedback.storyFor(
            sequence = 1L,
            previous = base,
            next = outcome.state,
            action = action,
            outcome = outcome,
            localPlayerId = player.id,
        )
        assertNotNull(story)
        assertEquals(
            "Every crossroads exposure roll must reach the d12 presentation queue",
            3,
            story!!.exposureRolls.size,
        )
        assertTrue(story.rollSummaryEn.contains("Exposure ×3"))
    }

    @Test
    fun everyCrossroadsOptionWithExposureEffectRollsTheExposureDie() {
        val blank = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK)
        var checked = 0
        DowContent.crossroads.forEach { card ->
            card.options.forEachIndexed { optionIndex, option ->
                val expectedRolls = option.effects
                    .filter { it.type == DowEffectType.EXPOSURE || it.type == DowEffectType.EXPOSURE_ALL }
                    .sumOf { it.value.coerceAtLeast(1) }
                if (expectedRolls == 0) return@forEachIndexed
                var base = state(crossroads = true)
                    .withSurvivor(0, 0, "alexis_grey", DowBoard.GROCERY)
                    .withSurvivor(1, 0, "carla_thompson", DowBoard.GROCERY)
                val player = base.players[0]
                val survivor = player.survivors[0]
                base = base.copy(
                    activeCrossroads = DowActiveCrossroads(card.id, player.id, "MOVE"),
                    drawnCrossroadsId = card.id,
                    crossroadsDeck = emptyList(),
                )
                val action = DowAction(
                    senderId = player.id,
                    actionType = DowActionTypes.RESOLVE_CROSSROADS,
                    optionIndex = optionIndex,
                    survivorId = survivor.instanceId,
                )
                val outcome = DowEngine.applyAction(
                    base,
                    action,
                    FixedRandom(IntArray(64) { blank }),
                )
                assertTrue("${card.id} option $optionIndex must resolve", outcome.accepted)
                val exposureRolls = outcome.rolls.filter { it.label == "Exposure" && !it.face.isNullOrBlank() }
                assertEquals(
                    "${card.id} option $optionIndex must roll exposure ${expectedRolls}x",
                    expectedRolls,
                    exposureRolls.size,
                )
                val story = com.example.games.deadofwinter.viewmodel.DowActionFeedback.storyFor(
                    sequence = 1L,
                    previous = base,
                    next = outcome.state,
                    action = action,
                    outcome = outcome,
                    localPlayerId = player.id,
                )
                assertEquals(
                    "${card.id} option $optionIndex must queue every roll for the d12 presentation",
                    expectedRolls,
                    story!!.exposureRolls.size,
                )
                checked++
            }
        }
        assertTrue("Crossroads deck must contain exposure options", checked > 0)
    }

    // -----------------------------------------------------------------------
    // 10. Seeded golden sequence
    // -----------------------------------------------------------------------

    @Test
    fun deterministicRngResumesFromSeedAndDraws() {
        val state = DowRng(seed = 42L, draws = 0L)
        repeat(17) { state.nextInt(0, 16) }
        val snapshot = state.snapshot()
        val next = state.nextInt(0, 16)
        val resumed = DowRng(snapshot.seed, snapshot.draws)
        assertEquals(next, resumed.nextInt(0, 16))
        assertEquals(snapshot.draws + 1, resumed.drawsConsumed)
    }

    @Test
    fun seededRollSequenceIsStableAndGolden() {
        val expected = listOf(
            "EXPOSURE_STANDARD_f5",
            "EXPOSURE_STANDARD_f10",
            "EXPOSURE_STANDARD_f5",
            "EXPOSURE_STANDARD_f5",
            "EXPOSURE_STANDARD_f3",
            "EXPOSURE_STANDARD_f11",
            "EXPOSURE_STANDARD_f2",
            "EXPOSURE_STANDARD_f4",
            "EXPOSURE_STANDARD_f8",
            "EXPOSURE_STANDARD_f12",
            "EXPOSURE_STANDARD_f8",
            "EXPOSURE_STANDARD_f9",
            "EXPOSURE_STANDARD_f2",
            "EXPOSURE_STANDARD_f2",
            "EXPOSURE_STANDARD_f3",
            "EXPOSURE_STANDARD_f9",
        )
        fun sequence(): List<String> {
            val random = Random(12345)
            return (0 until 16).map { DowDiceSystem.roll(DowDiceSystem.EXPOSURE_STANDARD, random).faceId }
        }
        assertEquals(expected, sequence())
        assertEquals(sequence(), sequence())
    }

    // -----------------------------------------------------------------------
    // 11. 120,000-roll distribution (4σ)
    // -----------------------------------------------------------------------

    @Test
    fun monteCarloDistributionsStayWithinFourSigma() {
        val rolls = 120_000
        val random = Random(424242)
        val kindIds = DowDiceSystem.kinds.values
            .filter { it.dieClass != DowDieClass.TEST }
            .map { it.id }
        kindIds.forEach { kindId ->
            val kind = DowDiceSystem.kind(kindId)
            val counts = mutableMapOf<DowDieSymbol, Int>()
            repeat(rolls) {
                val rolled = DowDiceSystem.roll(kindId, random)
                assertTrue("${rolled.faceId} belongs to $kindId", kind.faces.any { it.id == rolled.faceId })
                counts[rolled.symbol] = (counts[rolled.symbol] ?: 0) + 1
            }
            kind.faces.map { it.symbol }.distinct().forEach { symbol ->
                val p = kind.faces.count { it.symbol == symbol }.toDouble() / kind.sides
                val expectedCount = rolls * p
                val sigma = sqrt(rolls * p * (1.0 - p))
                val actual = (counts[symbol] ?: 0).toDouble()
                assertTrue(
                    "$kindId $symbol count $actual outside 4σ of $expectedCount (σ=$sigma)",
                    abs(actual - expectedCount) <= 4.0 * sigma + 1e-9,
                )
            }
        }
    }

    // -----------------------------------------------------------------------
    // 12. Migration, round-trip, deterministic replay
    // -----------------------------------------------------------------------

    @Test
    fun legacyJsonMigratesToSchemaTwoIdempotently() {
        val oldJson = """
            {"sessionId":"old_session","mode":"PASS_AND_PLAY","round":1,"maxRounds":6,
             "phase":"PLAYER_TURNS","activePlayerIndex":0,"firstPlayerIndex":0,
             "players":[{"id":"p0","name":"A","colorIndex":0,"unusedDice":[1,4,6],"usedDice":[2],
               "survivors":[{"instanceId":"sv_0","cardId":"alexis_grey","locationId":"colony"}]}],
             "colony":{"morale":6,"food":0,"helpless":2},
             "mainObjectiveId":"we_need_more_samples"}
        """.trimIndent()
        val decoded = DowStateCodec.stateFromJson(oldJson)
        assertNotNull(decoded)
        val migrated = decoded!!
        assertEquals(2, migrated.schemaVersion)
        assertEquals(4, migrated.players[0].dice.size)
        assertEquals(3, migrated.players[0].dice.count { !it.spent })
        assertEquals(1, migrated.players[0].dice.count { it.spent })
        assertEquals(listOf(1, 4, 6), migrated.players[0].unusedDice)
        assertEquals(listOf(2), migrated.players[0].usedDice)
        assertNotEquals(0L, migrated.rng.seed)
        assertEquals(2, migrated.colony.helplessPeople.size)
        assertEquals(migrated.colony.helpless, migrated.colony.inCareCount())
        assertEquals(4, migrated.players[0].survivors[0].influence)
        assertEquals(3, migrated.players[0].survivors[0].woundLimit)

        val roundTrip = DowStateCodec.stateFromJson(DowStateCodec.stateToJson(migrated))
        assertEquals(DowStateCodec.stateToJson(migrated), DowStateCodec.stateToJson(roundTrip!!))
        assertEquals(2, roundTrip.schemaVersion)
    }

    @Test
    fun newSaveRoundTripsSpecialDiceRngPendingBiteAndRollFeed() {
        var base = state()
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.LIBRARY)
        val player = base.players[0]
        val survivor = player.survivors[0]
        base = base.copy(
            diceProfile = DowDiceSystem.PROFILE_PLAGUE,
            rng = DowRngState(seed = 99L, draws = 7L),
            schemaVersion = 2,
            pendingBite = DowPendingBite(
                locationId = DowBoard.LIBRARY,
                sourceSurvivorId = survivor.instanceId,
                sourceKindId = DowDiceSystem.EXPOSURE_PLAGUE,
                targetPlayerId = base.players[1].id,
                targetSurvivorId = base.players[1].survivors[0].instanceId,
                depth = 2,
                waitingForPlayerId = base.players[1].id,
            ),
            rollFeed = listOf(
                DowDiceRoll(
                    label = "Exposure",
                    values = listOf(14),
                    face = "BITTEN",
                    survivorId = survivor.instanceId,
                    playerId = player.id,
                    dieKind = DowDiceSystem.EXPOSURE_PLAGUE,
                    sides = 16,
                    faceId = "EXPOSURE_PLAGUE_f16",
                    rank = 16,
                ),
            ),
        )
        val decoded = DowStateCodec.stateFromJson(DowStateCodec.stateToJson(base))
        assertNotNull(decoded)
        assertEquals(base.diceProfile, decoded!!.diceProfile)
        assertEquals(base.rng, decoded.rng)
        assertEquals(base.pendingBite, decoded.pendingBite)
        assertEquals(base.rollFeed, decoded.rollFeed)
        assertEquals(2, decoded.schemaVersion)
    }

    @Test
    fun replayFromTheSameJsonIsIdenticalWithNoExternalRandom() {
        val base = state(crossroads = false, randomSeed = 777L)
        val json = DowStateCodec.stateToJson(base)
        val first = DowStateCodec.stateFromJson(json)!!
        val second = DowStateCodec.stateFromJson(json)!!
        var a = first
        var b = second
        repeat(3) {
            val action = if (a.phaseEnum() == DowPhase.COLONY_PHASE) {
                DowAction(senderId = a.firstPlayer()?.id ?: "", actionType = DowActionTypes.RESOLVE_COLONY_PHASE)
            } else {
                DowAction(senderId = a.activePlayer()?.id ?: "", actionType = DowActionTypes.END_TURN)
            }
            val outcomeA = DowEngine.applyAction(a, action)
            val outcomeB = DowEngine.applyAction(b, action)
            assertTrue(outcomeA.accepted)
            assertTrue(outcomeB.accepted)
            a = outcomeA.state
            b = outcomeB.state
        }
        assertEquals(DowStateCodec.stateToJson(a), DowStateCodec.stateToJson(b))
        assertTrue("The saved RNG must advance", a.rng.draws > first.rng.draws)
    }

    @Test
    fun settingsSeedSeedsTheSameSequenceFromAMigratedState() {
        val original = state()
        val base = original.copy(
            schemaVersion = 1,
            rng = DowRngState(0L, 0L),
            settings = original.settings.copy(randomSeed = 777L),
        )
        val migratedA = DowEngine.migrateState(base)
        val migratedB = DowEngine.migrateState(base)
        assertEquals(777L, migratedA.rng.seed)
        assertEquals(migratedA.rng, migratedB.rng)
        val action = DowAction(senderId = migratedA.activePlayer()!!.id, actionType = DowActionTypes.END_TURN)
        val a = DowEngine.applyAction(migratedA, action)
        val b = DowEngine.applyAction(migratedB, action)
        assertEquals(DowStateCodec.stateToJson(a.state), DowStateCodec.stateToJson(b.state))
    }

    // -----------------------------------------------------------------------
    // 13. Bot policy
    // -----------------------------------------------------------------------

    @Test
    fun botsChooseKillWhenMoraleIsLowAndRollOtherwise() {
        var base = state(bots = true)
            .withSurvivor(0, 0, "alexis_grey", DowBoard.LIBRARY)
            .withSurvivor(1, 1, "carla_thompson", DowBoard.LIBRARY)
        val target = base.players[1].survivors[1]
        base = base.copy(
            pendingBite = DowPendingBite(
                locationId = DowBoard.LIBRARY,
                sourceSurvivorId = base.players[0].survivors[0].instanceId,
                sourceKindId = DowDiceSystem.EXPOSURE_STANDARD,
                targetPlayerId = base.players[1].id,
                targetSurvivorId = target.instanceId,
                depth = 1,
                waitingForPlayerId = base.players[1].id,
            ),
            colony = base.colony.copy(morale = 1),
        )
        val action = DowBotAi.chooseNextAction(base, Random(1))
        assertNotNull(action)
        assertEquals(DowActionTypes.CHOOSE_BITE_SPREAD, action!!.actionType)
        assertEquals(DowBiteChoice.KILL.name, action.biteChoice)

        val calm = base.copy(colony = base.colony.copy(morale = 6))
        val rollAction = DowBotAi.chooseNextAction(calm, Random(1))
        assertEquals(DowBiteChoice.ROLL.name, rollAction!!.biteChoice)
    }

    @Test
    fun botRiskTiersUseTheSameOddsWithDifferentLookahead() {
        var base = state(bots = true)
            .withSurvivor(0, 0, "alexis_grey", DowBoard.COLONY_ID, wounds = 2)
            .withSurvivor(1, 0, "carla_thompson", DowBoard.GROCERY)
        base = base.copy(diceProfile = DowDiceSystem.PROFILE_PLAGUE)
        val survivor = base.players[0].survivors[0]
        val playerId = base.players[0].id

        val easy = DowBotAi.exposureRisk(
            base, playerId, survivor.instanceId, DowExposureCause.MOVE, DowBotDifficulty.EASY, DowBoard.GROCERY,
        )
        val medium = DowBotAi.exposureRisk(
            base, playerId, survivor.instanceId, DowExposureCause.MOVE, DowBotDifficulty.MEDIUM, DowBoard.GROCERY,
        )
        val hard = DowBotAi.exposureRisk(
            base, playerId, survivor.instanceId, DowExposureCause.MOVE, DowBotDifficulty.HARD, DowBoard.GROCERY,
        )
        assertEquals("EASY is a flat 1/12 bite", 1.0 / 12.0, easy, epsilon)
        assertEquals("MEDIUM uses the exact bite rate", 5.0 / 16.0, medium, epsilon)
        assertTrue("HARD adds the chain and the wound threshold", hard > medium)
        assertTrue("PLAGUE at two wounds is a chain-driven risk", hard > 0.8)

        val mild = base.copy(diceProfile = DowDiceSystem.PROFILE_FIRST_NIGHT)
        val mildHard = DowBotAi.exposureRisk(
            mild, playerId, survivor.instanceId, DowExposureCause.MOVE, DowBotDifficulty.HARD, DowBoard.GROCERY,
        )
        assertTrue("FIRST_NIGHT is gentler than PLAGUE", mildHard < hard)
    }

    @Test
    fun rerollMarginalValueUsesTheDieFaceTable() {
        val threshold = 4
        val oldRank = 2
        val blessed = DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_BLESSED, threshold) - 0.0
        val cursed = DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_CURSED, threshold) - 0.0
        assertTrue("Blessed rerolls are worth more than cursed", blessed > cursed)
        assertEquals(0.7, blessed, epsilon)
        assertEquals(0.25, cursed, epsilon)
        val alreadyGood = DowDiceSystem.pAtLeast(DowDiceSystem.ACTION_STANDARD, threshold) -
            (if (oldRank >= threshold) 1.0 else 0.0)
        assertEquals(0.5, alreadyGood, epsilon)
    }
}
