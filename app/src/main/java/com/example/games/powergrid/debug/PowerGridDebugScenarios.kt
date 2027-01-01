package com.example.games.powergrid.debug

import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridSeatConfig

data class PowerGridDebugScenarioSpec(
    val id: String,
    val title: String,
    val description: String,
    val map: PowerGridMap,
)

/**
 * Deterministic debug scenarios for both Germany (42 cities, Step-3 Nuclear Phase-Out) and USA
 * (42 cities, Abundant American Coal) boards.
 * Launch via intent extra: `--es powergrid_debug_scenario germany_showcase` or `usa_showcase`.
 */
object PowerGridDebugScenarios {
    const val SHOWCASE = "germany_showcase"
    const val AUCTION = "germany_auction"
    const val FUEL = "germany_fuel"
    const val BUILD = "germany_build"
    const val GERMANY_STEP3 = "germany_step3_nuclear"
    const val BUREAUCRACY = "germany_bureaucracy"
    const val GAME_OVER = "germany_game_over"

    const val USA_SHOWCASE = "usa_showcase"
    const val USA_AUCTION = "usa_auction"
    const val USA_FUEL = "usa_fuel"
    const val USA_BUILD = "usa_build"
    const val USA_BUREAUCRACY = "usa_bureaucracy"
    const val USA_GAME_OVER = "usa_game_over"

    val catalog: List<PowerGridDebugScenarioSpec> = listOf(
        PowerGridDebugScenarioSpec(SHOWCASE, "Germany · Showcase", "Mid-game Build Network on 42-city Germany", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(AUCTION, "Germany · Auction", "Round 2 plant auction with all modules", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(FUEL, "Germany · Buy Fuel", "On-board Resource Market tap-to-buy", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(BUILD, "Germany · Build Grid", "Connected routes & cash top-up", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(GERMANY_STEP3, "Germany · Step 3 Nuclear", "Step 3 Nuclear Phase-Out (0 uranium refill)", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(BUREAUCRACY, "Germany · Bureaucracy", "Power cities & collect payouts", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(GAME_OVER, "Germany · Game Over", "Completed Germany match final standings", PowerGridMap.GERMANY),
        PowerGridDebugScenarioSpec(USA_SHOWCASE, "USA · Showcase", "Mid-game Build Network on 42-city USA", PowerGridMap.USA),
        PowerGridDebugScenarioSpec(USA_AUCTION, "USA · Opening Auction", "Round 1 opening auction on USA (28 Coal)", PowerGridMap.USA),
        PowerGridDebugScenarioSpec(USA_FUEL, "USA · Abundant Coal Fuel", "Round 1 Fuel Market with 4-slot Coal (1–4 E)", PowerGridMap.USA),
        PowerGridDebugScenarioSpec(USA_BUILD, "USA · Build Grid", "Interstate US expansion with cash top-up", PowerGridMap.USA),
        PowerGridDebugScenarioSpec(USA_BUREAUCRACY, "USA · Bureaucracy", "Round 2 Bureaucracy (+2 Coal refill bonus)", PowerGridMap.USA),
        PowerGridDebugScenarioSpec(USA_GAME_OVER, "USA · Game Over", "Completed USA match final standings", PowerGridMap.USA),
    )

    fun freshDebugMatch(map: PowerGridMap, seed: Long = 20261231L): PowerGridMatchState {
        val seats = listOf(
            PowerGridSeatConfig("debug_ada", "Ada", 0, PowerGridPalette.SEAT_COLOR_HEX[0], isBot = false),
            PowerGridSeatConfig("debug_bram", "Bram", 1, PowerGridPalette.SEAT_COLOR_HEX[1], isBot = true, botLevel = 3),
            PowerGridSeatConfig("debug_cora", "Cora", 2, PowerGridPalette.SEAT_COLOR_HEX[2], isBot = true, botLevel = 3),
        )
        return PowerGridEngine.createMatch(
            matchId = "debug_fresh_${map.id}",
            seed = seed,
            map = map,
            modules = emptySet(),
            seats = seats,
        )
    }

    fun build(id: String): PowerGridMatchState? {
        data class Target(
            val map: PowerGridMap,
            val phase: PowerGridPhase,
            val minRound: Int,
            val minStep: Int = 1,
            val modules: Set<PowerGridModule> = PowerGridModule.entries.toSet(),
            val buildDemoCash: Boolean = false,
        )
        val target = when (id) {
            SHOWCASE -> Target(PowerGridMap.GERMANY, PowerGridPhase.BUILD_NETWORK, 3, buildDemoCash = true)
            AUCTION -> Target(PowerGridMap.GERMANY, PowerGridPhase.AUCTION, 2)
            FUEL -> Target(PowerGridMap.GERMANY, PowerGridPhase.BUY_RESOURCES, 2)
            BUILD -> Target(PowerGridMap.GERMANY, PowerGridPhase.BUILD_NETWORK, 2, buildDemoCash = true)
            GERMANY_STEP3 -> Target(PowerGridMap.GERMANY, PowerGridPhase.BUY_RESOURCES, 2, minStep = 3, modules = emptySet())
            BUREAUCRACY -> Target(PowerGridMap.GERMANY, PowerGridPhase.BUREAUCRACY, 2)
            GAME_OVER -> Target(PowerGridMap.GERMANY, PowerGridPhase.GAME_OVER, 1)
            USA_SHOWCASE -> Target(PowerGridMap.USA, PowerGridPhase.BUILD_NETWORK, 3, modules = emptySet(), buildDemoCash = true)
            USA_AUCTION -> Target(PowerGridMap.USA, PowerGridPhase.AUCTION, 1, modules = emptySet())
            USA_FUEL -> Target(PowerGridMap.USA, PowerGridPhase.BUY_RESOURCES, 1, modules = emptySet())
            USA_BUILD -> Target(PowerGridMap.USA, PowerGridPhase.BUILD_NETWORK, 2, modules = emptySet(), buildDemoCash = true)
            USA_BUREAUCRACY -> Target(PowerGridMap.USA, PowerGridPhase.BUREAUCRACY, 2, modules = emptySet())
            USA_GAME_OVER -> Target(PowerGridMap.USA, PowerGridPhase.GAME_OVER, 1, modules = emptySet())
            else -> return null
        }
        val seats = listOf(
            PowerGridSeatConfig("debug_ada", "Ada", 0, PowerGridPalette.SEAT_COLOR_HEX[0], isBot = true, botLevel = 3),
            PowerGridSeatConfig("debug_bram", "Bram", 1, PowerGridPalette.SEAT_COLOR_HEX[1], isBot = true, botLevel = 3),
            PowerGridSeatConfig("debug_cora", "Cora", 2, PowerGridPalette.SEAT_COLOR_HEX[2], isBot = true, botLevel = 3),
        )
        var state = PowerGridEngine.createMatch(
            matchId = "debug_$id",
            seed = 20261222L + id.hashCode(),
            map = target.map,
            modules = target.modules,
            seats = seats,
            fabledCardId = if (PowerGridModule.FABLED in target.modules) "copper_boom" else null,
        )
        var steps = 0
        while (steps < 6_000 && state.phase != PowerGridPhase.GAME_OVER) {
            if (state.phase == target.phase && state.round >= target.minRound && state.step >= target.minStep) break
            val action = PowerGridSmartBotEngine.chooseAction(state) ?: break
            val result = PowerGridEngine.applyAction(state, action)
            if (!result.ok) break
            state = result.state
            steps++
        }
        return state.copy(
            matchId = "debug_$id",
            players = state.players.mapIndexed { index, player ->
                player.copy(
                    isBot = false,
                    name = listOf("Ada", "Bram", "Cora").getOrElse(index) { player.name },
                    money = if (target.buildDemoCash) player.money + 120 else player.money,
                )
            },
        )
    }
}
