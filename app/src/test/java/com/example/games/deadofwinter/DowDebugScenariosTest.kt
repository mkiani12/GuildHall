package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.debug.DowDebugRunner
import com.example.games.deadofwinter.debug.DowDebugScenarios
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.engine.DowDieSymbol
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSymbol
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DowDebugScenariosTest {

    @Test
    fun catalogCoversEveryAbilityItemCrisisCrossroadsAndSecret() {
        val ids = DowDebugScenarios.catalog.map { it.id }
        assertEquals("Scenario ids must be unique", ids.size, ids.toSet().size)
        DowContent.survivors.forEach { def ->
            assertTrue("Missing ability scenario ${def.id}", "ability:${def.id}" in ids)
        }
        assertEquals(DowDebugScenarios.uniqueItems.size, DowContent.items.distinctBy { "${it.name}|${it.kind}|${it.playEffect}|${it.symbols}" }.size)
        DowDebugScenarios.uniqueItems.forEach { item ->
            assertTrue("Missing item scenario ${item.id}", "item:${item.id}" in ids)
        }
        DowContent.crises.forEach { crisis ->
            assertTrue("Missing crisis fail ${crisis.id}", "crisis_fail:${crisis.id}" in ids)
            assertTrue("Missing crisis prevent ${crisis.id}", "crisis_prevent:${crisis.id}" in ids)
        }
        DowContent.crossroads.forEach { card ->
            card.options.indices.forEach { idx ->
                assertTrue("Missing crossroads ${card.id}:$idx", "crossroads:${card.id}:$idx" in ids)
            }
        }
        DowDebugScenarios.uniqueSecretObjectives.forEach { objective ->
            assertTrue("Missing secret ok ${objective.id}", "secret_ok:${objective.id}" in ids)
            assertTrue("Missing secret fail ${objective.id}", "secret_fail:${objective.id}" in ids)
        }
        DowDebugScenarios.groups.forEach { group ->
            assertTrue("Group $group empty", DowDebugScenarios.infosForGroup(group).isNotEmpty())
        }
    }

    @Test
    fun everyManualAbilityScenarioResolvesAndAutomaticAbilitiesRejectUse() {
        val failures = mutableListOf<String>()
        var manualCount = 0
        var automaticCount = 0
        DowContent.survivors.forEach { def ->
            val scenario = DowDebugScenarios.build("ability:${def.id}")
            if (scenario == null) {
                failures += "${def.id}: scenario missing"
                return@forEach
            }
            val state = scenario.state
            val actor = state.players[0].survivorById(DowDebugScenarios.ACTOR)
            if (actor == null || actor.cardId != def.id) {
                failures += "${def.id}: actor not placed"
                return@forEach
            }
            if (def.isManualAbility) {
                manualCount++
                val action = scenario.scriptedAction
                if (action == null) {
                    failures += "${def.id}: manual ability has no scripted action"
                    return@forEach
                }
                val outcome = DowEngine.applyAction(state, action, Random(9001 + def.id.hashCode()))
                if (!outcome.accepted) failures += "${def.id}: manual ability rejected: ${outcome.errorMessage}"
                if (outcome.accepted && def.abilityCost > 0) {
                    val spentBefore = state.players[0].dice.count { !it.spent }
                    val spentAfter = outcome.state.players[0].dice.count { !it.spent }
                    val expectedSpent = if (def.id == "fernanda_suarez") 2 else 1
                    if (spentAfter != spentBefore - expectedSpent) failures += "${def.id}: cost ${def.abilityCost} did not spend exactly $expectedSpent die/dice"
                }
                // Already-used edge: once-per-round abilities must reject a second use.
                if (def.abilityOncePerRound) {
                    val usedState = DowDebugScenarios.withPlayer(state, DowDebugScenarios.P1) { p ->
                        p.copy(survivors = p.survivors.map { if (it.instanceId == DowDebugScenarios.ACTOR) it.copy(abilityUsedThisRound = true) else it })
                    }
                    val usedOutcome = DowEngine.applyAction(usedState, action, Random(17))
                    if (usedOutcome.accepted) failures += "${def.id}: second use in same round was accepted"
                }
                // Insufficient die cost edge.
                if (def.abilityCost > 1 && def.id != "fernanda_suarez") {
                    val poorState = DowDebugScenarios.withDice(state, DowDebugScenarios.P1, listOf(1, 1, 1))
                    val poorOutcome = DowEngine.applyAction(poorState, action, Random(19))
                    if (poorOutcome.accepted) failures += "${def.id}: ability succeeded with rank-1 dice despite cost ${def.abilityCost}"
                }
            } else {
                automaticCount++
                val use = DowAction(
                    senderId = DowDebugScenarios.P1,
                    actionType = DowActionTypes.USE_ABILITY,
                    survivorId = DowDebugScenarios.ACTOR,
                )
                val outcome = DowEngine.applyAction(state, use, Random(23))
                if (outcome.accepted) failures += "${def.id}: automatic/passive ability accepted as manual USE_ABILITY and would waste a use"
                if (outcome.state.players[0].stats.abilitiesUsed != state.players[0].stats.abilitiesUsed) {
                    failures += "${def.id}: rejected automatic ability changed stats"
                }
            }
        }
        assertTrue("Manual abilities checked: $manualCount, automatic: $automaticCount", manualCount >= 20 && automaticCount >= 20)
        assertTrue("Ability scenario failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun everyItemScenarioResolvesAndAppliesItsRulebookEffect() {
        val failures = mutableListOf<String>()
        DowDebugScenarios.uniqueItems.forEach { item ->
            val scenario = DowDebugScenarios.build("item:${item.id}")
            if (scenario == null || scenario.scriptedAction == null) {
                failures += "${item.id}: scenario/action missing"
                return@forEach
            }
            val state = scenario.state
            val action = scenario.scriptedAction
            val outcome = DowEngine.applyAction(state, action, Random(7001 + item.id.hashCode()))
            if (!outcome.accepted) {
                failures += "${item.name} (${item.id}, ${item.playEffect}): rejected: ${outcome.errorMessage}"
                return@forEach
            }
            val after = outcome.state
            val beforePlayer = state.players[0]
            val afterPlayer = after.players[0]
            if (item.id in afterPlayer.hand) failures += "${item.id}: card remained in hand after play"
            if (afterPlayer.stats.itemsPlayed != beforePlayer.stats.itemsPlayed + 1) {
                failures += "${item.id}: itemsPlayed stat not incremented"
            }
            if (item.equippable && action.targetSurvivorId != null && item.playEffect == DowPlayEffect.NONE) {
                val actorAfter = afterPlayer.survivorById(DowDebugScenarios.ACTOR)
                if (actorAfter == null || item.id !in actorAfter.equippedItemIds) {
                    failures += "${item.id}: equipping failed"
                }
            }
            when (item.playEffect) {
                DowPlayEffect.ADD_FOOD ->
                    if (after.colony.food <= state.colony.food && item.effectValue > 0) failures += "${item.id}: food did not increase"
                DowPlayEffect.REMOVE_WASTE ->
                    if (after.colony.waste.size >= state.colony.waste.size) failures += "${item.id}: waste did not decrease"
                DowPlayEffect.GAIN_MORALE ->
                    if (after.colony.morale <= state.colony.morale) failures += "${item.id}: morale did not increase"
                DowPlayEffect.ADD_BARRICADE -> {
                    val before = state.colony.entranceBarricades.sum() + state.locations.values.sumOf { it.barricades }
                    val now = after.colony.entranceBarricades.sum() + after.locations.values.sumOf { it.barricades }
                    if (now <= before) failures += "${item.id}: barricade was not added"
                }
                DowPlayEffect.KILL_ZOMBIE -> {
                    val before = state.locations.values.sumOf { it.zombies + it.specialZombies } + state.colony.entranceZombies.sum()
                    val now = after.locations.values.sumOf { it.zombies + it.specialZombies } + after.colony.entranceZombies.sum()
                    if (now >= before) failures += "${item.id}: zombie was not killed"
                }
                DowPlayEffect.HEAL_WOUND -> {
                    val beforeWounds = state.players[0].survivors.sumOf { it.wounds + it.frostbite }
                    val afterWounds = after.players[0].survivors.sumOf { it.wounds + it.frostbite }
                    if (afterWounds >= beforeWounds) failures += "${item.id}: wound/frostbite was not healed"
                }
                DowPlayEffect.REMOVE_DESPAIR -> {
                    val before = state.players[0].survivors.sumOf { it.despair }
                    val now = after.players[0].survivors.sumOf { it.despair }
                    if (now >= before) failures += "${item.id}: despair was not removed"
                }
                DowPlayEffect.ADD_SURVIVOR ->
                    if (afterPlayer.survivors.size <= beforePlayer.survivors.size) failures += "${item.id}: survivor was not added"
                DowPlayEffect.ADD_HELPLESS ->
                    if (after.colony.inCareCount() <= state.colony.inCareCount() && after.colony.helpless <= state.colony.helpless) failures += "${item.id}: helpless not added"
                DowPlayEffect.GAIN_ACTION_DIE ->
                    if (afterPlayer.dice.size <= beforePlayer.dice.size) failures += "${item.id}: action die not added"
                DowPlayEffect.FUEL_MOVE -> {
                    val moved = afterPlayer.survivorById(DowDebugScenarios.ACTOR)
                    if (moved?.locationId != com.example.games.deadofwinter.data.DowBoard.HOSPITAL) failures += "${item.id}: fuel move did not move survivor"
                    if (outcome.rolls.isNotEmpty()) failures += "${item.id}: fuel move rolled exposure"
                }
                else -> Unit
            }
        }
        assertTrue("Item scenario failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun everyCrisisFailureAndPreventionResolvesWithCorrectOutcome() {
        val failures = mutableListOf<String>()
        DowContent.crises.forEach { crisis ->
            val failScenario = DowDebugScenarios.build("crisis_fail:${crisis.id}")
            if (failScenario?.scriptedAction == null) {
                failures += "${crisis.id}: fail scenario missing"
                return@forEach
            }
            val failOutcome = DowEngine.applyAction(failScenario.state, failScenario.scriptedAction!!, Random(6001 + crisis.id.hashCode()))
            if (!failOutcome.accepted) {
                failures += "${crisis.id} fail rejected: ${failOutcome.errorMessage}"
            } else {
                val record = failOutcome.state.crisisHistory.lastOrNull { it.crisisId == crisis.id }
                if (record == null) failures += "${crisis.id}: no fail crisis record"
                else if (record.outcome != "FAILED") failures += "${crisis.id}: expected FAILED but got ${record.outcome}"
                if (failOutcome.state.crisisFailures <= failScenario.state.crisisFailures) failures += "${crisis.id}: crisisFailures not incremented"
                if (failOutcome.state.colony.morale >= failScenario.state.colony.morale) failures += "${crisis.id}: failure morale penalty not applied"
            }
            val preventScenario = DowDebugScenarios.build("crisis_prevent:${crisis.id}")
            if (preventScenario?.scriptedAction == null) {
                failures += "${crisis.id}: prevent scenario missing"
                return@forEach
            }
            val preventOutcome = DowEngine.applyAction(preventScenario.state, preventScenario.scriptedAction!!, Random(6101 + crisis.id.hashCode()))
            if (!preventOutcome.accepted) {
                failures += "${crisis.id} prevent rejected: ${preventOutcome.errorMessage}"
            } else {
                val record = preventOutcome.state.crisisHistory.lastOrNull { it.crisisId == crisis.id }
                if (record == null) failures += "${crisis.id}: no prevent crisis record"
                else if (record.outcome == "FAILED") failures += "${crisis.id}: expected prevention but got FAILED (${record.score}/${record.needed})"
                if (preventOutcome.state.crisisFailures != preventScenario.state.crisisFailures) failures += "${crisis.id}: prevention incremented crisisFailures"
                if (preventOutcome.state.colony.morale < preventScenario.state.colony.morale) failures += "${crisis.id}: prevention lost morale"
            }
        }
        assertTrue("Crisis scenario failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun everyCrossroadsOptionResolvesFromScenarioFixture() {
        val failures = mutableListOf<String>()
        var count = 0
        DowContent.crossroads.forEach { card ->
            card.options.indices.forEach { optionIndex ->
                val id = "crossroads:${card.id}:$optionIndex"
                val scenario = DowDebugScenarios.build(id)
                if (scenario?.scriptedAction == null) {
                    failures += "$id: missing"
                    return@forEach
                }
                count++
                val outcome = DowEngine.applyAction(scenario.state, scenario.scriptedAction!!, Random(5001 + id.hashCode()))
                if (!outcome.accepted) failures += "$id: rejected ${outcome.errorMessage}"
            }
        }
        assertTrue("Resolved $count crossroads options", count >= 100)
        assertTrue("Crossroads scenario failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun everySecretObjectiveSuccessAndFailureFixtureEvaluatesAsExpected() {
        val failures = mutableListOf<String>()
        DowDebugScenarios.uniqueSecretObjectives.forEach { objective ->
            val okScenario = DowDebugScenarios.build("secret_ok:${objective.id}")
            if (okScenario == null) {
                failures += "${objective.id}: ok scenario missing"
            } else {
                val eval = DowEngine.evaluateSecretObjective(okScenario.state, DowDebugScenarios.P1)
                if (eval == null || !eval.complete) {
                    failures += "${objective.id}: expected SUCCESS but got progress=${eval?.progress}/${eval?.target} main=${eval?.mainObjectiveComplete} complete=${eval?.complete}"
                }
            }
            val failScenario = DowDebugScenarios.build("secret_fail:${objective.id}")
            if (failScenario == null) {
                failures += "${objective.id}: fail scenario missing"
            } else {
                val eval = DowEngine.evaluateSecretObjective(failScenario.state, DowDebugScenarios.P1)
                if (eval == null || eval.complete) {
                    failures += "${objective.id}: expected FAILURE but got progress=${eval?.progress}/${eval?.target} complete=${eval?.complete}"
                }
            }
        }
        val missingState = DowSourceStateMissingSecret()
        assertNotNull(DowStateCodec.stateFromJson(DowStateCodec.stateToJson(missingState)))
        assertTrue(
            "Missing secret objective must evaluate to null",
            DowEngine.evaluateSecretObjective(missingState, DowDebugScenarios.P1) == null,
        )
        assertTrue("Secret objective failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    private fun DowSourceStateMissingSecret() = DowDebugScenarios.baseState(seed = 77L).let { s ->
        DowDebugScenarios.withPlayer(s, DowDebugScenarios.P1) { it.copy(secretObjectiveId = null, isBetrayer = false) }
    }

    @Test
    fun exposureSeedsProduceEveryFace() {
        DowExposureFaceValues().forEach { face ->
            val kind = DowDiceSystem.kind(DowDiceSystem.EXPOSURE_STANDARD)
            val seed = DowDebugScenarios.seedForExposureFace(face)
            val rng = com.example.games.deadofwinter.engine.DowRng(seed)
            val rolled = kind.faces[rng.nextInt(kind.faces.size)]
            val expected = when (face) {
                com.example.games.deadofwinter.model.DowExposureFace.BLANK -> DowDieSymbol.BLANK
                com.example.games.deadofwinter.model.DowExposureFace.WOUND -> DowDieSymbol.WOUND
                com.example.games.deadofwinter.model.DowExposureFace.FROSTBITE -> DowDieSymbol.FROSTBITE
                com.example.games.deadofwinter.model.DowExposureFace.BITTEN -> DowDieSymbol.BITTEN
            }
            assertEquals(expected, rolled.symbol)
        }
    }

    private fun DowExposureFaceValues() = com.example.games.deadofwinter.model.DowExposureFace.entries

    @Test
    fun combatAndEdgeScenariosRunTheirScriptedActions() {
        val shouldAccept = listOf(
            "combat_attack_zombie_kill",
            "combat_attack_zombie_exposure_bite",
            "combat_attack_zombie_exposure_frostbite",
            "combat_attack_zombie_exposure_wound",
            "combat_attack_zombie_exposure_blank",
            "combat_attack_survivor",
            "combat_attack_bandit",
            "combat_bite_spread_kill",
            "combat_bite_spread_roll",
            "move_exposure_frostbite",
            "search_noise_pending",
            "barricade_colony_gate",
            "clean_waste_colony",
            "spend_food_boost_die",
            "add_to_crisis",
            "move_fuel_safe",
            "scavenger_gear_draw",
            "contain_raxxon",
            "build_improvement",
            "edge_pending_exile_vote",
            "edge_pending_panic_draw",
        )
        val shouldReject = listOf(
            "edge_wrong_turn_rejected",
            "edge_ability_already_used",
            "edge_attack_no_zombie",
            "edge_move_already_moved",
        )
        val failures = mutableListOf<String>()
        shouldAccept.forEach { id ->
            val scenario = DowDebugScenarios.build(id)
            if (scenario?.scriptedAction == null) {
                failures += "$id: missing scripted action"
                return@forEach
            }
            val outcome = DowEngine.applyAction(scenario.state, scenario.scriptedAction!!, Random(333 + id.hashCode()))
            if (!outcome.accepted) failures += "$id: expected accept but rejected: ${outcome.errorMessage}"
        }
        shouldReject.forEach { id ->
            val scenario = DowDebugScenarios.build(id)
            if (scenario?.scriptedAction == null) {
                failures += "$id: missing scripted action"
                return@forEach
            }
            val outcome = DowEngine.applyAction(scenario.state, scenario.scriptedAction!!, Random(444 + id.hashCode()))
            if (outcome.accepted) failures += "$id: expected rejection but was accepted"
        }
        assertTrue("Combat/edge failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun endingsFixturesCarryExpectedEvaluationMarks() {
        val win = DowDebugScenarios.build("ending_colony_win")!!
        assertTrue(DowEngine.evaluateMainObjective(win.state).complete)
        assertTrue(win.state.phaseEnum() == com.example.games.deadofwinter.model.DowPhase.GAME_OVER)
        assertEquals("MAIN_OBJECTIVE", win.state.victoryType)
        assertTrue(DowDebugScenarios.P1 in win.state.winnerIds)
        assertTrue(DowDebugScenarios.BOT1 in win.state.winnerIds)

        val collapsed = DowDebugScenarios.build("ending_colony_collapsed")!!
        assertEquals(0, collapsed.state.colony.morale)

        val mixed = DowDebugScenarios.build("ending_secret_success_fail_missing")!!
        val p1Eval = DowEngine.evaluateSecretObjective(mixed.state, DowDebugScenarios.P1)
        val p2Eval = DowEngine.evaluateSecretObjective(mixed.state, DowDebugScenarios.BOT1)
        val p3Eval = DowEngine.evaluateSecretObjective(mixed.state, DowDebugScenarios.BOT2)
        assertTrue(p1Eval?.complete == true)
        assertTrue(p2Eval?.complete == false)
        assertEquals(null, p3Eval)

        val missing = DowDebugScenarios.build("ending_secret_missing_all")!!
        missing.state.players.forEach { player ->
            assertEquals(null, DowEngine.evaluateSecretObjective(missing.state, player.id))
        }
        val allDead = DowDebugScenarios.build("ending_all_survivors_dead")!!
        assertTrue(allDead.state.players.all { p -> p.survivors.all { it.isDead } })
    }

    @Test
    fun fullGamesPlayFromStartToEndThroughDebugRunner() {
        val failures = mutableListOf<String>()
        val configs = listOf(
            Triple(DowSet.BASE, listOf(com.example.games.deadofwinter.model.DowVariant.COOP), "base_coop"),
            Triple(DowSet.BASE, listOf(com.example.games.deadofwinter.model.DowVariant.BETRAYAL), "base_betrayal"),
            Triple(DowSet.LONG_NIGHT, listOf(com.example.games.deadofwinter.model.DowVariant.BETRAYAL, com.example.games.deadofwinter.model.DowVariant.DESPAIR), "long_night"),
            Triple(DowSet.WARRING_COLONIES, listOf(com.example.games.deadofwinter.model.DowVariant.BETRAYAL, com.example.games.deadofwinter.model.DowVariant.LONE_WOLF), "warring"),
        )
        DowContent.mainObjectives.take(5).forEachIndexed { idx, objective ->
            val (set, variants, tag) = configs[idx % configs.size]
            val seats = listOf(
                LobbySeat("p0", "P0", 0, host = true, isBot = true),
                LobbySeat("p1", "P1", 1, isBot = true),
                LobbySeat("p2", "P2", 2, isBot = true),
            )
            val settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, set.name),
                modules = listOf(
                    com.example.games.deadofwinter.model.DowModule.RAXXON.name,
                    com.example.games.deadofwinter.model.DowModule.BANDITS.name,
                    com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS.name,
                    com.example.games.deadofwinter.model.DowModule.RANDOM_ITEMS.name,
                ),
                variants = variants.map { it.name },
                scenarioId = objective.id,
                crossroadsEnabled = true,
                randomSeed = 1000L + idx,
            )
            val state = DowEngine.createNewMatch(
                seats = seats,
                mode = GameMode.PASS_AND_PLAY,
                settings = settings,
                defaultBotDifficulty = com.example.games.deadofwinter.model.DowBotDifficulty.HARD,
                sessionId = "debug_full_${tag}_${objective.id}",
                random = Random(2000L + idx),
            )
            val result = DowDebugRunner.simulateToEnd(state, seed = 3000L + idx)
            if (!result.ended) failures += "${objective.id}/$tag did not end (steps=${result.steps})"
            if (result.rejected > 30) failures += "${objective.id}/$tag rejected ${result.rejected}: ${result.rejections.take(4)}"
            if (result.steps < 20) failures += "${objective.id}/$tag ended suspiciously fast (${result.steps} steps)"
            val roundTrip = DowStateCodec.stateFromJson(DowStateCodec.stateToJson(result.state))
            if (roundTrip == null) failures += "${objective.id}/$tag final state failed codec round-trip"
        }
        assertTrue("Full game failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }
}
