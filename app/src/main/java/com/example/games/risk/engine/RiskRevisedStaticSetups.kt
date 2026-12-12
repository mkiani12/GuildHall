package com.example.games.risk.engine

import com.example.games.risk.model.RiskObjectiveType

/**
 * Official Hasbro 2008 Risk Revised Edition ("Basic Training" / Static Setup) charts
 * for 3, 4, and 5 players, mapping each printed color slot to territory deployments,
 * capitals, turn order, starting Territory Cards, fixed 15 Cities, and 8 Objectives.
 */
object RiskRevisedStaticSetups {

    enum class RevisedChartColor(val guildHallColorIndex: Int) {
        YELLOW(3), // Amber
        GREEN(1),  // Jade
        BLUE(2),   // Cobalt
        RED(0),    // Crimson
        BLACK(4),  // Plum (dark slate/obsidian slot)
    }

    data class StaticSetupChart(
        val playerCount: Int,
        val turnOrder: List<RevisedChartColor>,
        val capitals: Map<RevisedChartColor, String>,
        val startingCards: Map<RevisedChartColor, Int>,
        val deployments: Map<RevisedChartColor, Map<String, Int>>,
    ) {
        fun slotForTerritory(territoryId: String): RevisedChartColor? =
            deployments.entries.firstOrNull { territoryId in it.value }?.key
    }

    val OFFICIAL_CITIES: List<String> = listOf(
        "western_us",
        "ontario",
        "eastern_us",
        "brazil",
        "great_britain",
        "northern_europe",
        "western_europe",
        "southern_europe",
        "ukraine",
        "egypt",
        "south_africa",
        "india",
        "china",
        "japan",
        "eastern_australia",
    )

    val OFFICIAL_MINOR_OBJECTIVES: List<RiskObjectiveType> = listOf(
        RiskObjectiveType.CONTROL_8_CITIES,
        RiskObjectiveType.CONTROL_NORTH_AMERICA,
        RiskObjectiveType.CONTROL_EUROPE,
        RiskObjectiveType.CONTROL_ASIA,
    )

    val OFFICIAL_MAJOR_OBJECTIVES: List<RiskObjectiveType> = listOf(
        RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN,
        RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS,
        RiskObjectiveType.CONTROL_18_TERRITORIES,
        RiskObjectiveType.CONTROL_2_CONTINENTS,
    )

    fun supportsPlayerCount(playerCount: Int): Boolean = playerCount in 3..5

    fun chartForPlayerCount(playerCount: Int): StaticSetupChart? = when (playerCount) {
        3 -> CHART_3_PLAYERS
        4 -> CHART_4_PLAYERS
        5 -> CHART_5_PLAYERS
        else -> null
    }

    /**
     * Maps seats/players to official chart color slots.
     * Matches each player's chosen GuildHall faction color to its corresponding box color first,
     * then fills any remaining slots deterministically in turn order.
     */
    fun <T> assignPlayersToChartSlots(
        players: List<T>,
        slotOrder: List<RevisedChartColor>,
        colorIndexOf: (T) -> Int,
    ): Map<RevisedChartColor, T> {
        val assigned = LinkedHashMap<RevisedChartColor, T>()
        val usedPlayers = HashSet<Int>()

        for (slot in slotOrder) {
            val matchIndex = players.indices.firstOrNull { idx ->
                idx !in usedPlayers && colorIndexOf(players[idx]) == slot.guildHallColorIndex
            }
            if (matchIndex != null) {
                assigned[slot] = players[matchIndex]
                usedPlayers += matchIndex
            }
        }

        val remainingPlayers = players.indices.filter { it !in usedPlayers }.iterator()
        for (slot in slotOrder) {
            if (slot !in assigned && remainingPlayers.hasNext()) {
                assigned[slot] = players[remainingPlayers.next()]
            }
        }
        return assigned
    }

    private val CHART_3_PLAYERS = StaticSetupChart(
        playerCount = 3,
        turnOrder = listOf(
            RevisedChartColor.YELLOW,
            RevisedChartColor.GREEN,
            RevisedChartColor.BLUE,
        ),
        capitals = mapOf(
            RevisedChartColor.YELLOW to "new_guinea",
            RevisedChartColor.GREEN to "argentina",
            RevisedChartColor.BLUE to "greenland",
        ),
        startingCards = mapOf(
            RevisedChartColor.BLUE to 1,
        ),
        deployments = mapOf(
            RevisedChartColor.YELLOW to mapOf(
                "alaska" to 1,
                "western_us" to 1,
                "eastern_us" to 1,
                "central_america" to 1,
                "venezuela" to 1,
                "scandinavia" to 2,
                "ukraine" to 2,
                "congo" to 2,
                "madagascar" to 1,
                "yakutsk" to 2,
                "china" to 3,
                "india" to 3,
                "siam" to 4,
                "new_guinea" to 4,
                "western_australia" to 2,
            ),
            RevisedChartColor.GREEN to mapOf(
                "alberta" to 2,
                "ontario" to 1,
                "peru" to 2,
                "brazil" to 4,
                "argentina" to 3,
                "great_britain" to 2,
                "north_africa" to 2,
                "egypt" to 1,
                "ural" to 1,
                "siberia" to 1,
                "irkutsk" to 2,
                "mongolia" to 2,
                "japan" to 4,
                "indonesia" to 3,
            ),
            RevisedChartColor.BLUE to mapOf(
                "northwest_territory" to 2,
                "greenland" to 4,
                "quebec" to 2,
                "iceland" to 1,
                "northern_europe" to 3,
                "western_europe" to 3,
                "southern_europe" to 3,
                "east_africa" to 4,
                "south_africa" to 4,
                "kamchatka" to 1,
                "afghanistan" to 1,
                "middle_east" to 1,
                "eastern_australia" to 1,
            ),
        ),
    )

    private val CHART_4_PLAYERS = StaticSetupChart(
        playerCount = 4,
        turnOrder = listOf(
            RevisedChartColor.YELLOW,
            RevisedChartColor.GREEN,
            RevisedChartColor.BLUE,
            RevisedChartColor.RED,
        ),
        capitals = mapOf(
            RevisedChartColor.YELLOW to "south_africa",
            RevisedChartColor.GREEN to "argentina",
            RevisedChartColor.BLUE to "northwest_territory",
            RevisedChartColor.RED to "indonesia",
        ),
        startingCards = mapOf(
            RevisedChartColor.BLUE to 1,
            RevisedChartColor.RED to 1,
        ),
        deployments = mapOf(
            RevisedChartColor.YELLOW to mapOf(
                "alaska" to 1,
                "central_america" to 2,
                "northern_europe" to 3,
                "western_europe" to 3,
                "southern_europe" to 3,
                "east_africa" to 3,
                "congo" to 5,
                "south_africa" to 2,
                "madagascar" to 1,
                "eastern_australia" to 2,
            ),
            RevisedChartColor.GREEN to mapOf(
                "greenland" to 2,
                "quebec" to 2,
                "brazil" to 4,
                "argentina" to 4,
                "great_britain" to 3,
                "ukraine" to 3,
                "north_africa" to 2,
                "ural" to 1,
                "china" to 2,
                "siam" to 2,
            ),
            RevisedChartColor.BLUE to mapOf(
                "northwest_territory" to 3,
                "alberta" to 3,
                "ontario" to 2,
                "western_us" to 2,
                "eastern_us" to 3,
                "venezuela" to 2,
                "iceland" to 2,
                "scandinavia" to 2,
                "yakutsk" to 2,
                "kamchatka" to 2,
                "irkutsk" to 2,
            ),
            RevisedChartColor.RED to mapOf(
                "peru" to 2,
                "egypt" to 3,
                "siberia" to 5,
                "mongolia" to 1,
                "japan" to 1,
                "afghanistan" to 1,
                "middle_east" to 1,
                "india" to 2,
                "indonesia" to 4,
                "new_guinea" to 1,
                "western_australia" to 4,
            ),
        ),
    )

    private val CHART_5_PLAYERS = StaticSetupChart(
        playerCount = 5,
        turnOrder = listOf(
            RevisedChartColor.YELLOW,
            RevisedChartColor.GREEN,
            RevisedChartColor.BLUE,
            RevisedChartColor.RED,
            RevisedChartColor.BLACK,
        ),
        capitals = mapOf(
            RevisedChartColor.YELLOW to "ukraine",
            RevisedChartColor.GREEN to "quebec",
            RevisedChartColor.BLUE to "south_africa",
            RevisedChartColor.RED to "argentina",
            RevisedChartColor.BLACK to "eastern_australia",
        ),
        startingCards = mapOf(
            RevisedChartColor.BLUE to 1,
            RevisedChartColor.RED to 1,
            RevisedChartColor.BLACK to 2,
        ),
        deployments = mapOf(
            RevisedChartColor.YELLOW to mapOf(
                "northwest_territory" to 2,
                "northern_europe" to 2,
                "southern_europe" to 2,
                "ukraine" to 4,
                "east_africa" to 2,
                "ural" to 3,
                "afghanistan" to 3,
                "new_guinea" to 2,
            ),
            RevisedChartColor.GREEN to mapOf(
                "greenland" to 2,
                "ontario" to 2,
                "quebec" to 4,
                "western_us" to 2,
                "eastern_us" to 2,
                "venezuela" to 3,
                "madagascar" to 2,
                "middle_east" to 3,
            ),
            RevisedChartColor.BLUE to mapOf(
                "alaska" to 1,
                "scandinavia" to 1,
                "western_europe" to 3,
                "north_africa" to 3,
                "egypt" to 2,
                "congo" to 3,
                "south_africa" to 5,
                "mongolia" to 2,
            ),
            RevisedChartColor.RED to mapOf(
                "alberta" to 2,
                "central_america" to 1,
                "peru" to 2,
                "brazil" to 5,
                "argentina" to 3,
                "iceland" to 1,
                "great_britain" to 3,
                "siberia" to 1,
                "japan" to 2,
            ),
            RevisedChartColor.BLACK to mapOf(
                "yakutsk" to 1,
                "kamchatka" to 2,
                "irkutsk" to 1,
                "china" to 3,
                "india" to 2,
                "siam" to 3,
                "indonesia" to 2,
                "western_australia" to 2,
                "eastern_australia" to 4,
            ),
        ),
    )
}
