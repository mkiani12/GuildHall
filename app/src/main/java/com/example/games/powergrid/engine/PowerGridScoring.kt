package com.example.games.powergrid.engine

import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.model.PowerGridScore

/** Final scoring and tie-breakers: powerable cities, then cash (plus share value), then cities. */
object PowerGridScoring {
    fun effectiveMoney(state: PowerGridMatchState, playerId: String): Int {
        val player = state.playerById(playerId) ?: return 0
        val shareValue = if (PowerGridModule.STOCK_COMPANIES in state.modules) {
            player.shares * PowerGridRules.SHARE_FINAL_VALUE
        } else {
            0
        }
        return player.money + shareValue
    }

    fun finalScores(state: PowerGridMatchState): List<PowerGridScore> {
        val orderIndex = state.turnOrder.withIndex().associate { it.value to it.index }
        val scored = state.players.map { player ->
            val plan = PowerGridNetwork.powerPlan(state, player)
            PowerGridScore(
                playerId = player.id,
                playerName = player.name,
                powerableCities = plan.poweredCities,
                money = effectiveMoney(state, player.id),
                cityCount = player.cityCount,
                shares = player.shares,
            )
        }.sortedWith(
            compareByDescending<PowerGridScore> { it.powerableCities }
                .thenByDescending { it.money }
                .thenByDescending { it.cityCount }
                .thenBy { orderIndex[it.playerId] ?: Int.MAX_VALUE },
        )
        var currentRank = 1
        return scored.mapIndexed { index, score ->
            if (index > 0) {
                val prev = scored[index - 1]
                val isExactTie = prev.powerableCities == score.powerableCities &&
                    prev.money == score.money &&
                    prev.cityCount == score.cityCount
                if (!isExactTie) {
                    currentRank = index + 1
                }
            }
            score.copy(rank = currentRank)
        }
    }

    fun winner(state: PowerGridMatchState): PowerGridScore? = finalScores(state).firstOrNull()
}
