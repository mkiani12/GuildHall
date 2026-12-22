package com.example.games.powergrid.debug

import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridSeatConfig

/**
 * Deterministic debug scenarios for emulator screenshots, zoom/pan checks and animation review.
 * Launch with:
 * `adb shell am start -n com.aistudio.applet.augdtl.debug/com.example.MainActivity --es powergrid_debug_scenario germany_showcase`
 */
object PowerGridDebugScenarios {
    const val SHOWCASE = "germany_showcase"
    const val AUCTION = "germany_auction"
    const val FUEL = "germany_fuel"
    const val BUILD = "germany_build"
    const val BUREAUCRACY = "germany_bureaucracy"
    const val GAME_OVER = "germany_game_over"

    fun build(id: String): PowerGridMatchState? {
        val (phase, minRound, modules) = when (id) {
            SHOWCASE -> Triple(PowerGridPhase.BUILD_NETWORK, 3, PowerGridModule.entries.toSet())
            AUCTION -> Triple(PowerGridPhase.AUCTION, 2, PowerGridModule.entries.toSet())
            FUEL -> Triple(PowerGridPhase.BUY_RESOURCES, 2, PowerGridModule.entries.toSet())
            BUILD -> Triple(PowerGridPhase.BUILD_NETWORK, 2, PowerGridModule.entries.toSet())
            BUREAUCRACY -> Triple(PowerGridPhase.BUREAUCRACY, 2, PowerGridModule.entries.toSet())
            GAME_OVER -> Triple(PowerGridPhase.GAME_OVER, 1, PowerGridModule.entries.toSet())
            else -> return null
        }
        val seats = listOf(
            PowerGridSeatConfig("debug_ada", "Ada", 0, PowerGridPalette.SEAT_COLOR_HEX[0], isBot = true),
            PowerGridSeatConfig("debug_bram", "Bram", 1, PowerGridPalette.SEAT_COLOR_HEX[1], isBot = true),
            PowerGridSeatConfig("debug_cora", "Cora", 2, PowerGridPalette.SEAT_COLOR_HEX[2], isBot = true),
        )
        var state = PowerGridEngine.createMatch(
            matchId = "debug_$id",
            seed = 20261222L + id.hashCode(),
            map = PowerGridMap.GERMANY,
            modules = modules,
            seats = seats,
            fabledCardId = "copper_boom",
        )
        var steps = 0
        while (steps < 5000 && state.phase != PowerGridPhase.GAME_OVER) {
            if (state.phase == phase && state.round >= minRound) break
            val action = PowerGridSmartBotEngine.chooseAction(state) ?: break
            val result = PowerGridEngine.applyAction(state, action)
            if (!result.ok) break
            state = result.state
            steps++
        }
        // Keep seats human-controlled for the debug workspace so zoom/pan and phase controls are testable.
        // Build scenarios also get a cash top-up so every city preview and build-trace animation is reachable.
        val buildDemo = id == BUILD || id == SHOWCASE
        return state.copy(
            matchId = "debug_$id",
            players = state.players.mapIndexed { index, player ->
                player.copy(
                    isBot = false,
                    name = listOf("Ada", "Bram", "Cora").getOrElse(index) { player.name },
                    money = if (buildDemo) player.money + 120 else player.money,
                )
            },
        )
    }
}
