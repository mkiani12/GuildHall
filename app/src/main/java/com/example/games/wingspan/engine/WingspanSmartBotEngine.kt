package com.example.games.wingspan.engine

import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanMatchState

/**
 * Canonical deterministic Smart Bot engine facade for Wingspan.
 * Delegates to [WingspanBotAi] so Pass-and-Play bots, Nearby/Online disconnect takeover,
 * and automated full-match tests share one pure, deterministic decision path.
 */
object WingspanSmartBotEngine {
    fun nextAction(state: WingspanMatchState): WingspanAction? = WingspanBotAi.chooseAction(state)
}
