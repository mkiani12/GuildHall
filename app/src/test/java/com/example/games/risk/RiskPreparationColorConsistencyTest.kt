package com.example.games.risk

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.PreparationPhase
import com.example.core.registry.GameCatalog
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskVictoryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskPreparationColorConsistencyTest {

    private fun seats(count: Int = 3): List<LobbySeat> = (0 until count).map { idx ->
        LobbySeat(
            id = "p${idx + 1}",
            name = "Commander ${idx + 1}",
            colorIndex = idx,
            ready = true,
            host = idx == 0,
            avatarId = idx,
            isBot = false,
        )
    }

    @Test
    fun staticRevisedPreviewProjectsChartSlotsAndMatchesLaunch() {
        val seatList = seats(3)
        val match = RiskEngine.createNewMatch(
            seats = seatList,
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            troopLimitPerPlayer = 50,
            random = Random(41),
        )
        // Initial deal: p1 owns YELLOW (new_guinea), p2 owns GREEN (argentina), p3 owns BLUE (greenland).
        assertEquals("new_guinea", match.capitals["p1"])
        assertEquals("argentina", match.capitals["p2"])
        assertEquals("greenland", match.capitals["p3"])
        assertEquals(1, match.playerById("p3")!!.cards.size)

        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seatList,
        )
        // Pick order: p1 #1, p2 #2, p3 #3 -> final turn order is reversed: p3, p2, p1.
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 2).getOrThrow()
        assertEquals(PreparationPhase.COLOR_DRAFT, prep.phaseEnum())

        // p1 drafts Cobalt (BLUE slot). The preview must already move p1 onto BLUE
        // (greenland) and p3 onto YELLOW (new_guinea) instead of waiting for Start.
        prep = GamePreparationEngine.pickColor(prep, "p1", 2).getOrThrow()
        val midDraftBoard = RiskEngine.applyPreparationUpdate(match, prep)
        assertEquals(2, midDraftBoard.playerById("p1")!!.colorIndex)
        assertEquals("greenland", midDraftBoard.capitals["p1"])
        assertEquals("new_guinea", midDraftBoard.capitals["p3"])
        assertEquals("argentina", midDraftBoard.capitals["p2"])
        assertNotEquals(match.capitals, midDraftBoard.capitals)

        // Complete the draft: p2 keeps Jade (GREEN), p3 is displaced to Crimson (unmatched -> YELLOW).
        prep = GamePreparationEngine.pickColor(prep, "p2", 1).getOrThrow()
        prep = GamePreparationEngine.pickColor(prep, "p3", 0).getOrThrow()
        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())

        val revealPreview = RiskEngine.applyPreparationUpdate(midDraftBoard, prep)
        assertEquals(listOf("p3", "p2", "p1"), revealPreview.players.map { it.id })
        assertEquals(listOf(0, 1, 2), revealPreview.players.map { it.colorIndex })
        assertEquals("new_guinea", revealPreview.capitals["p3"])
        assertEquals("argentina", revealPreview.capitals["p2"])
        assertEquals("greenland", revealPreview.capitals["p1"])

        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        val launched = RiskEngine.applyPreparedTurnOrder(revealPreview, finalSeats)

        // What the turn-order preview showed must be exactly what launches.
        assertEquals(RiskPhase.REINFORCE.name, launched.phase)
        assertEquals(revealPreview.players.map { it.id }, launched.players.map { it.id })
        assertEquals(revealPreview.players.map { it.colorIndex }, launched.players.map { it.colorIndex })
        assertEquals(revealPreview.capitals, launched.capitals)
        assertEquals(
            revealPreview.territories.mapValues { it.value.ownerId to it.value.armies },
            launched.territories.mapValues { it.value.ownerId to it.value.armies },
        )
        assertEquals(
            revealPreview.players.map { it.reinforcementsRemaining },
            launched.players.map { it.reinforcementsRemaining },
        )

        // Static starting cards follow chart slots, not the pre-draft seat that held the slot.
        assertEquals(1, launched.playerById("p1")!!.cards.size)
        assertEquals(0, launched.playerById("p2")!!.cards.size)
        assertEquals(0, launched.playerById("p3")!!.cards.size)
        assertTrue(launched.battleLog.any { it.id.startsWith("log_prep_") })
    }

    @Test
    fun standardOrderRevealPreviewAlreadyShowsFinalTurnOrderAndColors() {
        val seatList = seats(4)
        val match = RiskEngine.createNewMatch(
            seats = seatList,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(11),
        )
        val ownershipBefore = match.territories.mapValues { it.value.ownerId }
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seatList,
        )
        // Reverse dice results -> final order equals lobby order easiest to compare.
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 2).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 3).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p4", forcedRoll = 5).getOrThrow()
        // Pick order #1..#4 = p4, p3, p2, p1 -> final turn order = p1, p2, p3, p4.
        val picks = listOf("p4" to 3, "p3" to 2, "p2" to 1, "p1" to 0)
        for ((seatId, color) in picks) {
            prep = GamePreparationEngine.pickColor(prep, seatId, color).getOrThrow()
        }
        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())

        val preview = RiskEngine.applyPreparationUpdate(match, prep)
        assertEquals(listOf("p1", "p2", "p3", "p4"), preview.players.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), preview.players.map { it.colorIndex })
        assertEquals(ownershipBefore, preview.territories.mapValues { it.value.ownerId })
        assertTrue(preview.players.first().reinforcementsRemaining > 0)
        assertTrue(preview.players.drop(1).all { it.reinforcementsRemaining == 0 })

        val launched = RiskEngine.applyPreparedTurnOrder(
            preview,
            GamePreparationEngine.buildFinalOrderedSeats(prep),
        )
        assertEquals(preview.players.map { it.id }, launched.players.map { it.id })
        assertEquals(preview.players.map { it.colorIndex }, launched.players.map { it.colorIndex })
        assertEquals(
            preview.players.map { it.reinforcementsRemaining },
            launched.players.map { it.reinforcementsRemaining },
        )
        assertEquals(ownershipBefore, launched.territories.mapValues { it.value.ownerId })
    }
}
