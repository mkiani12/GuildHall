package com.example.games.powergrid.engine

import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMatchState

/** Canonical deterministic Smart Bot facade shared by local bots, disconnect takeover and tests. */
object PowerGridSmartBotEngine {
    fun chooseAction(state: PowerGridMatchState): PowerGridAction? = PowerGridBotAi.chooseAction(state)

    fun nextActionForBot(state: PowerGridMatchState, playerId: String): PowerGridAction? {
        if (PowerGridBotAi.currentActorId(state) != playerId) return null
        return PowerGridBotAi.chooseAction(state)
    }
}
