package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBetrayalEngine
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DowBetrayalAndCrisisTest {

    private fun seats3(): List<LobbySeat> = listOf(
        LobbySeat("p0", "Aria", 0, host = true),
        LobbySeat("p1", "Kian", 1, isBot = true),
        LobbySeat("p2", "Nora", 2, isBot = true),
    )

    @Test
    fun betrayerPanelAccessIsStrictlyLimitedToActiveBetrayer() {
        val state = DowEngine.createNewMatch(
            seats = seats3(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                variants = listOf(DowVariant.BETRAYAL.name),
                betrayalGuaranteed = true,
                randomSeed = 101L,
            ),
            random = Random(101),
        )
        val betrayer = state.players.first { it.isBetrayer }
        val loyal = state.players.first { !it.isBetrayer }

        assertTrue(DowBetrayalEngine.canAccessBetrayerPanel(state, betrayer.id))
        assertNotNull(DowBetrayalEngine.buildDossier(state, betrayer.id))

        assertFalse(DowBetrayalEngine.canAccessBetrayerPanel(state, loyal.id))
        assertNull(DowBetrayalEngine.buildDossier(state, loyal.id))

        val coopState = state.copy(settings = state.settings.copy(variants = listOf(DowVariant.COOP.name)))
        assertFalse(DowBetrayalEngine.canAccessBetrayerPanel(coopState, betrayer.id))
    }

    @Test
    fun betrayerPoisoningCrisisIncrementsSabotageStatsAndCreatesPrivateLog() {
        var state = DowEngine.createNewMatch(
            seats = seats3(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                variants = listOf(DowVariant.BETRAYAL.name),
                betrayalGuaranteed = true,
                randomSeed = 202L,
            ),
            random = Random(202),
        ).copy(activeCrossroads = null)

        val betrayerIndex = state.players.indexOfFirst { it.isBetrayer }
        val betrayer = state.players[betrayerIndex]
        val crisis = state.currentCrisis()!!
        val poisonItem = DowContent.items.first { item ->
            item.symbols.none { it in crisis.preventSymbols }
        }
        state = state.copy(
            activePlayerIndex = betrayerIndex,
            players = state.players.map {
                if (it.id == betrayer.id) it.copy(hand = listOf(poisonItem.id)) else it
            },
        )

        val dossierBefore = DowBetrayalEngine.buildDossier(state, betrayer.id)!!
        assertEquals(1, dossierBefore.sabotageHandCards.count { it.isCrisisSabotage })

        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = betrayer.id,
                actionType = DowActionTypes.ADD_TO_CRISIS,
                cardIds = listOf(poisonItem.id),
            ),
            Random(203),
        )
        assertTrue(outcome.accepted)
        assertEquals(-1, DowEngine.crisisScore(outcome.state))

        val updatedBetrayer = outcome.state.playerById(betrayer.id)!!
        assertEquals(1, updatedBetrayer.stats.crisisBadCards)
        assertEquals(1, updatedBetrayer.stats.betrayalActions)

        val sabotageLogs = outcome.state.log.filter { it.category == "SABOTAGE" }
        assertEquals(1, sabotageLogs.size)
        assertEquals(betrayer.id, sabotageLogs.first().privateToPlayerId)
    }

    @Test
    fun hiddenBetrayalObjectivesEvaluateFoodHeldAndOtherExilesAccurately() {
        val base = DowEngine.createNewMatch(
            seats = seats3(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                variants = listOf(DowVariant.BETRAYAL.name),
                betrayalGuaranteed = true,
                randomSeed = 303L,
            ),
            random = Random(303),
        )
        val foodItems = DowContent.items.filter { DowSymbol.FOOD in it.symbols }.take(3).map { it.id }
        assertEquals(3, foodItems.size)

        val betrayerId = base.players.first().id
        val rivalId = base.players[1].id

        // 1. betray_food: must hold 3 Food cards in hand (not colony supply) + colony collapsed
        val foodState = base.copy(
            colony = base.colony.copy(morale = 0, food = 0),
            players = base.players.map {
                if (it.id == betrayerId) {
                    it.copy(isBetrayer = true, secretObjectiveId = "betray_food", hand = foodItems)
                } else {
                    it.copy(isBetrayer = false)
                }
            },
        )
        val foodEval = DowEngine.evaluateSecretObjective(foodState, betrayerId)!!
        assertEquals(3, foodEval.progress)
        assertTrue(foodEval.complete)

        // 2. betray_exile: only counts ANOTHER player being exiled, never self-exile
        val selfExiled = base.copy(
            colony = base.colony.copy(morale = 0),
            players = base.players.map {
                if (it.id == betrayerId) {
                    it.copy(isBetrayer = true, isExiled = true, exileObjectiveId = "betray_exile", secretObjectiveId = "betray_exile")
                } else {
                    it.copy(isBetrayer = false, isExiled = false)
                }
            },
        )
        assertEquals(0, DowEngine.evaluateSecretObjective(selfExiled, betrayerId)!!.progress)

        val rivalExiled = base.copy(
            colony = base.colony.copy(morale = 0),
            players = base.players.map {
                when (it.id) {
                    betrayerId -> it.copy(isBetrayer = true, isExiled = false, secretObjectiveId = "betray_exile")
                    rivalId -> it.copy(isBetrayer = false, isExiled = true)
                    else -> it.copy(isBetrayer = false, isExiled = false)
                }
            },
        )
        val exileEval = DowEngine.evaluateSecretObjective(rivalExiled, betrayerId)!!
        assertEquals(1, exileEval.progress)
        assertTrue(exileEval.complete)
    }
}
