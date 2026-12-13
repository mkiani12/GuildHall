package com.example.games.risk

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RiskPreparationMapFirstTest {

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
    fun liveColorDraftRecolorsBoardWithoutTouchingTerritoryOwnership() {
        val match = RiskEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(7),
        )
        val ownershipBefore = match.territories.mapValues { it.value.ownerId }

        val recolored = RiskEngine.applyPreparationColors(
            state = match,
            colorsBySeatId = mapOf("p1" to 4, "p2" to 0, "p3" to 5),
        )

        assertEquals(4, recolored.playerById("p1")!!.colorIndex)
        assertEquals(0, recolored.playerById("p2")!!.colorIndex)
        assertEquals(5, recolored.playerById("p3")!!.colorIndex)
        assertEquals(ownershipBefore, recolored.territories.mapValues { it.value.ownerId })
        assertEquals(match.revision + 1, recolored.revision)

        // Nothing new picked -> no state churn and no needless broadcast.
        val unchanged = RiskEngine.applyPreparationColors(
            state = recolored,
            colorsBySeatId = mapOf("p1" to 4, "p2" to 0, "p3" to 5),
        )
        assertSame(recolored, unchanged)
    }

    @Test
    fun preparedOrderReordersTheLiveAutoDealMapAndSeatsFirstPlayer() {
        val match = RiskEngine.createNewMatch(
            seats = seats(4),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(11),
        )
        val ownershipBefore = match.territories.mapValues { it.value.ownerId }
        val preparedOrder = listOf(
            match.players[3].id to 5,
            match.players[1].id to 1,
            match.players[2].id to 2,
            match.players[0].id to 0,
        ).map { (id, color) ->
            LobbySeat(
                id = id,
                name = match.playerById(id)!!.name,
                colorIndex = color,
                ready = true,
            )
        }

        val finalized = RiskEngine.applyPreparedTurnOrder(match, preparedOrder)

        assertEquals(preparedOrder.map { it.id }, finalized.players.map { it.id })
        assertEquals(0, finalized.activePlayerIndex)
        assertEquals(preparedOrder.first().id, finalized.activePlayer()!!.id)
        assertEquals(5, finalized.activePlayer()!!.colorIndex)
        assertEquals(RiskPhase.REINFORCE.name, finalized.phase)
        assertTrue(finalized.activePlayer()!!.reinforcementsRemaining > 0)
        assertTrue(finalized.players.drop(1).all { it.reinforcementsRemaining == 0 })
        assertEquals(ownershipBefore, finalized.territories.mapValues { it.value.ownerId })
        assertTrue(finalized.battleLog.any { it.id.startsWith("log_prep_") })
    }

    @Test
    fun preparedOrderKeepsClassicDraftMapUnclaimedAndSetsClaimOrder() {
        val match = RiskEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            setupStyle = RiskSetupStyle.MANUAL_DRAFT,
            random = Random(13),
        )
        assertTrue(match.territories.values.all { it.ownerId == null })

        val preparedOrder = listOf(match.players[2], match.players[0], match.players[1]).mapIndexed { idx, player ->
            LobbySeat(
                id = player.id,
                name = player.name,
                colorIndex = idx + 1,
                ready = true,
            )
        }

        val finalized = RiskEngine.applyPreparedTurnOrder(match, preparedOrder)

        assertEquals(RiskPhase.SETUP_CLAIM.name, finalized.phase)
        assertEquals(preparedOrder.map { it.id }, finalized.players.map { it.id })
        assertTrue(finalized.territories.values.all { it.ownerId == null })
        assertEquals(1, finalized.playerById(preparedOrder.first().id)!!.colorIndex)
        assertEquals(
            RiskEngine.startingArmiesPerPlayer(3),
            finalized.activePlayer()!!.reinforcementsRemaining,
        )

        // The drafted first player must be the one claiming on the live map.
        val firstTerritoryId = finalized.territories.keys.first()
        val claim = RiskEngine.applyAction(
            finalized,
            RiskAction(
                senderId = preparedOrder.first().id,
                actionType = RiskActionTypes.CLAIM_TERRITORY,
                territoryId = firstTerritoryId,
            ),
        )
        assertTrue(claim.accepted)
        assertEquals(preparedOrder.first().id, claim.state.territories.getValue(firstTerritoryId).ownerId)
    }

    @Test
    fun preparedOrderKeepsTheDiceBattlePipelineIntact() {
        val match = RiskEngine.createNewMatch(
            seats = seats(3),
            mode = GameMode.PASS_AND_PLAY,
            random = Random(23),
        )
        val preparedOrder = match.players.reversed().mapIndexed { idx, player ->
            LobbySeat(
                id = player.id,
                name = player.name,
                colorIndex = idx,
                ready = true,
            )
        }
        val finalized = RiskEngine.applyPreparedTurnOrder(match, preparedOrder)
        val firstId = finalized.activePlayer()!!.id
        val enemyId = finalized.players.first { it.id != firstId }.id

        val attackReady = finalized.copy(
            phase = RiskPhase.ATTACK.name,
            territories = finalized.territories.mapValues { (territoryId, territory) ->
                when (territoryId) {
                    "alaska" -> territory.copy(ownerId = firstId, armies = 6)
                    "kamchatka" -> territory.copy(ownerId = enemyId, armies = 2)
                    else -> territory.copy(ownerId = enemyId, armies = 1)
                }
            },
        )

        val clash = RiskEngine.applyAction(
            attackReady,
            RiskAction(
                senderId = firstId,
                actionType = RiskActionTypes.ATTACK,
                fromId = "alaska",
                toId = "kamchatka",
                manualAttackerDice = listOf(6, 5),
                manualDefenderDice = listOf(1, 1),
            ),
        )

        assertTrue(clash.accepted)
        assertEquals(listOf(6, 5), clash.battleReport?.attackerDice)
        assertEquals(listOf(1, 1), clash.battleReport?.defenderDice)
        assertTrue(clash.state.battleLog.last().category in setOf("BATTLE", "CONQUEST"))
    }

    @Test
    fun preparedOrderKeepsRevisedCapitalSetupForTheNewFirstPlayer() {
        val match = RiskEngine.createNewMatch(
            seats = seats(4),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            random = Random(17),
        )
        assertEquals(RiskPhase.SETUP_CAPITALS.name, match.phase)
        assertNotEquals(0, match.cityTerritoryIds.size)

        val preparedOrder = match.players.reversed().mapIndexed { idx, player ->
            LobbySeat(
                id = player.id,
                name = player.name,
                colorIndex = idx,
                ready = true,
            )
        }

        val finalized = RiskEngine.applyPreparedTurnOrder(match, preparedOrder)

        assertEquals(RiskPhase.SETUP_CAPITALS.name, finalized.phase)
        assertEquals(preparedOrder.map { it.id }, finalized.players.map { it.id })
        assertEquals(preparedOrder.first().id, finalized.activePlayer()!!.id)
        assertEquals(match.cityTerritoryIds, finalized.cityTerritoryIds)
        assertTrue(finalized.players.all { it.reinforcementsRemaining == 0 })
    }
}
