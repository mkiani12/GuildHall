package com.example.games.powergrid.data

import com.example.games.powergrid.model.PowerGridCity
import com.example.games.powergrid.model.PowerGridEdge
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridMapSpec
import com.example.games.powergrid.model.PowerGridRegion

/**
 * Full 42-city, 6-region USA tabletop board (Power Grid base game America side).
 *
 * Six contiguous regions of seven real cities each mirror the painted territories of
 * `img_powergrid_usa_map.webp`, linked by 84 authored interstate transmission lines with
 * balanced printed costs (2..28 Elektro) reflecting dense Northeast corridors and longer
 * Mountain West / Great Plains crossings.
 *
 * Signature USA rule — **Abundant American Coal**:
 * - Price brackets 1..4 each hold 4 coal units (instead of 3), starting the market with 28 coal.
 * - During Steps 1 and 2, Bureaucracy replenishes +2 additional coal units each round.
 */
object PowerGridUsaMap {
    const val MAP_ID: String = "usa"
    const val MAX_CONNECTION_COST: Int = 28
    const val COAL_EXTRA_LOW_SLOT_CAPACITY: Int = 1
    const val COAL_EARLY_REPLENISH_BONUS: Int = 2

    private const val ID_PREFIX: String = "usa_"

    private data class CitySeed(
        val key: String,
        val name: String,
        val regionIndex: Int,
        val x: Float,
        val y: Float,
    )

    private val regions: List<PowerGridRegion> = listOf(
        PowerGridRegion(index = 0, nameEn = "Northwest", nameFa = "شمال غرب", networkId = 0, x = 0.235f, y = 0.260f),
        PowerGridRegion(index = 1, nameEn = "Southwest", nameFa = "جنوب غرب", networkId = 0, x = 0.205f, y = 0.545f),
        PowerGridRegion(index = 2, nameEn = "North Central", nameFa = "شمال مرکزی", networkId = 0, x = 0.545f, y = 0.345f),
        PowerGridRegion(index = 3, nameEn = "South Central", nameFa = "جنوب مرکزی", networkId = 0, x = 0.535f, y = 0.680f),
        PowerGridRegion(index = 4, nameEn = "Northeast", nameFa = "شمال شرق", networkId = 0, x = 0.815f, y = 0.370f),
        PowerGridRegion(index = 5, nameEn = "Southeast", nameFa = "جنوب شرق", networkId = 0, x = 0.755f, y = 0.640f),
    )

    private val citySeeds: List<CitySeed> = listOf(
        // Region 0 — Northwest (Plum-Slate)
        CitySeed("seattle", "Seattle", 0, 0.135f, 0.115f),
        CitySeed("spokane", "Spokane", 0, 0.215f, 0.155f),
        CitySeed("portland", "Portland", 0, 0.112f, 0.215f),
        CitySeed("boise", "Boise", 0, 0.215f, 0.285f),
        CitySeed("billings", "Billings", 0, 0.320f, 0.215f),
        CitySeed("cheyenne", "Cheyenne", 0, 0.355f, 0.365f),
        CitySeed("denver", "Denver", 0, 0.365f, 0.455f),
        // Region 1 — Southwest (Sandstone-Teal)
        CitySeed("san_francisco", "San Francisco", 1, 0.095f, 0.425f),
        CitySeed("salt_lake_city", "Salt Lake City", 1, 0.262f, 0.390f),
        CitySeed("las_vegas", "Las Vegas", 1, 0.205f, 0.505f),
        CitySeed("los_angeles", "Los Angeles", 1, 0.132f, 0.555f),
        CitySeed("san_diego", "San Diego", 1, 0.168f, 0.635f),
        CitySeed("phoenix", "Phoenix", 1, 0.262f, 0.625f),
        CitySeed("santa_fe", "Santa Fe", 1, 0.362f, 0.590f),
        // Region 2 — North Central (Golden Wheat)
        CitySeed("fargo", "Fargo", 2, 0.482f, 0.195f),
        CitySeed("duluth", "Duluth", 2, 0.555f, 0.205f),
        CitySeed("minneapolis", "Minneapolis", 2, 0.545f, 0.285f),
        CitySeed("omaha", "Omaha", 2, 0.488f, 0.395f),
        CitySeed("chicago", "Chicago", 2, 0.635f, 0.355f),
        CitySeed("kansas_city", "Kansas City", 2, 0.515f, 0.485f),
        CitySeed("st_louis", "St. Louis", 2, 0.598f, 0.490f),
        // Region 3 — South Central (Terracotta)
        CitySeed("oklahoma_city", "Oklahoma City", 3, 0.478f, 0.590f),
        CitySeed("little_rock", "Little Rock", 3, 0.575f, 0.615f),
        CitySeed("memphis", "Memphis", 3, 0.628f, 0.585f),
        CitySeed("dallas", "Dallas", 3, 0.492f, 0.680f),
        CitySeed("san_antonio", "San Antonio", 3, 0.452f, 0.785f),
        CitySeed("houston", "Houston", 3, 0.520f, 0.780f),
        CitySeed("new_orleans", "New Orleans", 3, 0.608f, 0.760f),
        // Region 4 — Northeast (Bronze-Brown)
        CitySeed("detroit", "Detroit", 4, 0.698f, 0.335f),
        CitySeed("buffalo", "Buffalo", 4, 0.790f, 0.295f),
        CitySeed("boston", "Boston", 4, 0.915f, 0.255f),
        CitySeed("pittsburgh", "Pittsburgh", 4, 0.755f, 0.405f),
        CitySeed("new_york", "New York", 4, 0.875f, 0.345f),
        CitySeed("philadelphia", "Philadelphia", 4, 0.840f, 0.420f),
        CitySeed("washington_dc", "Washington D.C.", 4, 0.805f, 0.488f),
        // Region 5 — Southeast (Sage Emerald)
        CitySeed("cincinnati", "Cincinnati", 5, 0.692f, 0.458f),
        CitySeed("knoxville", "Knoxville", 5, 0.722f, 0.555f),
        CitySeed("raleigh", "Raleigh", 5, 0.808f, 0.555f),
        CitySeed("atlanta", "Atlanta", 5, 0.720f, 0.645f),
        CitySeed("savannah", "Savannah", 5, 0.785f, 0.675f),
        CitySeed("tampa", "Tampa", 5, 0.765f, 0.805f),
        CitySeed("miami", "Miami", 5, 0.808f, 0.875f),
    )

    private val cityByKey: Map<String, PowerGridCity> = citySeeds.associate { seed ->
        seed.key to PowerGridCity(
            id = ID_PREFIX + seed.key,
            name = seed.name,
            regionIndex = seed.regionIndex,
            networkId = 0,
            x = seed.x,
            y = seed.y,
            external = false,
        )
    }

    private val cityList: List<PowerGridCity> = citySeeds.map { cityByKey.getValue(it.key) }

    private fun edge(a: String, b: String, cost: Int): PowerGridEdge {
        val first = cityByKey.getValue(a)
        val second = cityByKey.getValue(b)
        return PowerGridEdge(
            a = first.id,
            b = second.id,
            baseCost = cost,
            crossesRegion = first.regionIndex != second.regionIndex,
        )
    }

    private val rawEdges: List<PowerGridEdge> = listOf(
        // Northwest internal
        edge("seattle", "portland", 3),
        edge("seattle", "spokane", 7),
        edge("seattle", "billings", 15),
        edge("portland", "boise", 13),
        edge("spokane", "boise", 10),
        edge("spokane", "billings", 12),
        edge("boise", "billings", 12),
        edge("boise", "cheyenne", 24),
        edge("billings", "cheyenne", 9),
        edge("cheyenne", "denver", 2),
        // Northwest <-> Southwest
        edge("portland", "san_francisco", 24),
        edge("boise", "san_francisco", 23),
        edge("boise", "salt_lake_city", 8),
        edge("cheyenne", "salt_lake_city", 14),
        edge("denver", "salt_lake_city", 21),
        edge("denver", "santa_fe", 13),
        // Southwest internal
        edge("san_francisco", "los_angeles", 9),
        edge("san_francisco", "las_vegas", 14),
        edge("san_francisco", "salt_lake_city", 27),
        edge("los_angeles", "las_vegas", 9),
        edge("los_angeles", "san_diego", 3),
        edge("san_diego", "las_vegas", 9),
        edge("san_diego", "phoenix", 14),
        edge("las_vegas", "salt_lake_city", 18),
        edge("las_vegas", "phoenix", 15),
        edge("las_vegas", "santa_fe", 27),
        edge("salt_lake_city", "santa_fe", 28),
        edge("phoenix", "santa_fe", 18),
        // Northwest & Southwest <-> North Central & South Central
        edge("billings", "fargo", 17),
        edge("billings", "minneapolis", 18),
        edge("cheyenne", "omaha", 14),
        edge("denver", "omaha", 15),
        edge("denver", "kansas_city", 16),
        edge("santa_fe", "kansas_city", 16),
        edge("santa_fe", "oklahoma_city", 15),
        edge("santa_fe", "dallas", 16),
        edge("santa_fe", "san_antonio", 20),
        // North Central internal
        edge("fargo", "duluth", 6),
        edge("fargo", "minneapolis", 6),
        edge("fargo", "omaha", 14),
        edge("duluth", "minneapolis", 5),
        edge("duluth", "chicago", 12),
        edge("minneapolis", "omaha", 8),
        edge("minneapolis", "chicago", 8),
        edge("omaha", "kansas_city", 5),
        edge("omaha", "chicago", 13),
        edge("kansas_city", "st_louis", 6),
        edge("chicago", "st_louis", 10),
        // North Central <-> South Central
        edge("kansas_city", "oklahoma_city", 8),
        edge("kansas_city", "memphis", 12),
        edge("st_louis", "memphis", 7),
        edge("st_louis", "little_rock", 11),
        // South Central internal
        edge("oklahoma_city", "dallas", 3),
        edge("oklahoma_city", "little_rock", 9),
        edge("dallas", "san_antonio", 7),
        edge("dallas", "houston", 5),
        edge("dallas", "little_rock", 8),
        edge("dallas", "new_orleans", 12),
        edge("san_antonio", "houston", 5),
        edge("houston", "new_orleans", 8),
        edge("little_rock", "memphis", 4),
        edge("little_rock", "new_orleans", 11),
        edge("memphis", "new_orleans", 7),
        // North Central & South Central <-> Northeast & Southeast
        edge("duluth", "detroit", 15),
        edge("chicago", "detroit", 7),
        edge("chicago", "cincinnati", 7),
        edge("st_louis", "cincinnati", 12),
        edge("st_louis", "atlanta", 12),
        edge("memphis", "knoxville", 10),
        edge("memphis", "atlanta", 9),
        edge("new_orleans", "atlanta", 12),
        // Northeast internal
        edge("detroit", "buffalo", 7),
        edge("detroit", "pittsburgh", 6),
        edge("buffalo", "pittsburgh", 7),
        edge("buffalo", "new_york", 8),
        edge("buffalo", "boston", 12),
        edge("boston", "new_york", 3),
        edge("new_york", "philadelphia", 2),
        edge("pittsburgh", "philadelphia", 7),
        edge("pittsburgh", "washington_dc", 6),
        edge("philadelphia", "washington_dc", 3),
        // Northeast <-> Southeast
        edge("detroit", "cincinnati", 4),
        edge("pittsburgh", "cincinnati", 7),
        edge("pittsburgh", "raleigh", 7),
        edge("washington_dc", "raleigh", 6),
        // Southeast internal
        edge("cincinnati", "knoxville", 6),
        edge("cincinnati", "raleigh", 15),
        edge("knoxville", "raleigh", 9),
        edge("knoxville", "atlanta", 5),
        edge("raleigh", "atlanta", 7),
        edge("raleigh", "savannah", 7),
        edge("atlanta", "savannah", 7),
        edge("atlanta", "tampa", 12),
        edge("savannah", "tampa", 9),
        edge("tampa", "miami", 4),
    )

    private val edgeList: List<PowerGridEdge> =
        rawEdges.sortedWith(compareBy<PowerGridEdge> { it.a }.thenBy { it.b })

    private val specInstance: PowerGridMapSpec = PowerGridMapSpec(
        map = PowerGridMap.USA,
        regions = regions,
        cities = cityList,
        rules = PowerGridMapRules(
            maxConnectionCost = MAX_CONNECTION_COST,
            coalStartDelta = 4,
            coalExtraLowSlotCapacity = COAL_EXTRA_LOW_SLOT_CAPACITY,
            coalEarlyReplenishBonus = COAL_EARLY_REPLENISH_BONUS,
        ),
        edges = edgeList,
    )

    /** Full 42-city, 6-region USA board spec including authored interstate connections and coal rules. */
    fun spec(): PowerGridMapSpec = specInstance

    /** All USA board connections in canonical (a, b) order. */
    fun edges(): List<PowerGridEdge> = edgeList
}
