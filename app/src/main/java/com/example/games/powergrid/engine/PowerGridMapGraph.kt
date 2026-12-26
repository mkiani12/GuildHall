package com.example.games.powergrid.engine

import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.model.PowerGridCity
import com.example.games.powergrid.model.PowerGridEdge
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapSpec
import com.example.games.powergrid.model.PowerGridRegion
import java.util.PriorityQueue
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Precomputed, deterministic map topology used by the engine, bot and canvas. */
data class PowerGridMapGraph(
    val spec: PowerGridMapSpec,
    val cities: List<PowerGridCity>,
    val edges: List<PowerGridEdge>,
    val adjacency: Map<String, List<PowerGridEdge>>,
) {
    val cityById: Map<String, PowerGridCity> = cities.associateBy { it.id }
    val regionByIndex: Map<Int, PowerGridRegion> = spec.regions.associateBy { it.index }
    val networks: Set<Int> = cities.map { it.networkId }.toSet()

    data class PathResult(
        val cityIds: List<String>,
        val cost: Int,
    )

    fun edgeCost(edge: PowerGridEdge, costDelta: Int = 0): Int =
        (edge.baseCost + costDelta).coerceAtLeast(1)

    fun neighbors(cityId: String): List<PowerGridEdge> = adjacency[cityId].orEmpty()

    /**
     * Dijkstra shortest path from any owned city to [targetCityId]. Paths never cross a
     * network group boundary; maps with multiple networks start a second grid instead.
     */
    fun shortestPath(
        ownedCityIds: Set<String>,
        targetCityId: String,
        costDelta: Int = 0,
        activeRegionIndices: Set<Int> = emptySet(),
    ): PathResult? {
        val target = cityById[targetCityId] ?: return null
        if (activeRegionIndices.isNotEmpty() && target.regionIndex !in activeRegionIndices) return null
        if (ownedCityIds.isEmpty()) return PathResult(listOf(targetCityId), 0)
        if (targetCityId in ownedCityIds) return null
        val sources = ownedCityIds.filter { id ->
            val city = cityById[id] ?: return@filter false
            city.networkId == target.networkId &&
                (activeRegionIndices.isEmpty() || city.regionIndex in activeRegionIndices)
        }
        if (sources.isEmpty()) return null

        val distances = mutableMapOf<String, Int>()
        val previous = mutableMapOf<String, String>()
        val queue = PriorityQueue<Pair<String, Int>>(compareBy { it.second })
        sources.forEach {
            distances[it] = 0
            queue.add(it to 0)
        }
        while (queue.isNotEmpty()) {
            val (cityId, distance) = queue.poll()!!
            if (distance != distances[cityId]) continue
            if (cityId == targetCityId) break
            for (edge in neighbors(cityId)) {
                val next = if (edge.a == cityId) edge.b else edge.a
                if (activeRegionIndices.isNotEmpty()) {
                    val nextRegion = cityById[next]?.regionIndex ?: continue
                    if (nextRegion !in activeRegionIndices) continue
                }
                val candidate = distance + edgeCost(edge, costDelta)
                if (candidate < (distances[next] ?: Int.MAX_VALUE)) {
                    distances[next] = candidate
                    previous[next] = cityId
                    queue.add(next to candidate)
                }
            }
        }
        val rawTotal = distances[targetCityId] ?: return null
        val pathCap = spec.rules.maxPathConnectionCost
        val adjustedTotal = if (pathCap != null) rawTotal.coerceIn(0, pathCap) else rawTotal.coerceAtLeast(0)
        val path = mutableListOf(targetCityId)
        var cursor = targetCityId
        while (previous[cursor] != null) {
            cursor = previous[cursor]!!
            path.add(cursor)
        }
        path.reverse()
        return PathResult(path, adjustedTotal)
    }

    fun networkGroupsOwned(ownedCityIds: Set<String>): Set<Int> =
        ownedCityIds.mapNotNull { cityById[it]?.networkId }.toSet()

    companion object {
        private val cache = mutableMapOf<PowerGridMap, PowerGridMapGraph>()

        fun forMap(map: PowerGridMap): PowerGridMapGraph =
            synchronized(cache) {
                cache.getOrPut(map) { build(PowerGridMapCatalog.specFor(map)) }
            }

        private fun build(spec: PowerGridMapSpec): PowerGridMapGraph {
            val rules = spec.rules
            val cities = spec.cities
            val cityById = cities.associateBy { it.id }
            val edges = mutableListOf<PowerGridEdge>()
            val seen = mutableSetOf<String>()

            fun costFor(a: PowerGridCity, b: PowerGridCity): Int {
                val distance = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())
                val raw = (distance * 17.0).roundToInt().coerceAtLeast(1)
                val scaled = (raw * rules.connectionCostScalePercent) / 100
                val cross = if (a.regionIndex != b.regionIndex) rules.crossRegionSurcharge else 0
                return (scaled + cross + rules.connectionCostDelta)
                    .coerceIn(1, rules.maxConnectionCost)
            }

            fun addEdge(a: PowerGridCity, b: PowerGridCity): Boolean {
                val key = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
                if (!seen.add(key)) return false
                edges += PowerGridEdge(
                    a = a.id,
                    b = b.id,
                    baseCost = costFor(a, b),
                    crossesRegion = a.regionIndex != b.regionIndex,
                )
                return true
            }

            // Maps with an authored board topology (e.g. Germany) use exact printed connections/costs.
            if (spec.edges.isNotEmpty()) {
                spec.edges.forEach { authored ->
                    val a = cityById[authored.a] ?: return@forEach
                    val b = cityById[authored.b] ?: return@forEach
                    if (a.id == b.id) return@forEach
                    val key = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
                    if (!seen.add(key)) return@forEach
                    val scaled = (authored.baseCost * rules.connectionCostScalePercent) / 100
                    val cross = if (a.regionIndex != b.regionIndex) rules.crossRegionSurcharge else 0
                    val cost = (scaled + cross + rules.connectionCostDelta)
                        .coerceIn(1, rules.maxConnectionCost)
                    edges += PowerGridEdge(
                        a = a.id,
                        b = b.id,
                        baseCost = cost,
                        crossesRegion = a.regionIndex != b.regionIndex,
                    )
                }
                val sortedAuthored = edges.sortedWith(compareBy<PowerGridEdge> { it.a }.thenBy { it.b })
                val adjacency = mutableMapOf<String, MutableList<PowerGridEdge>>()
                for (edge in sortedAuthored) {
                    adjacency.getOrPut(edge.a) { mutableListOf() } += edge
                    adjacency.getOrPut(edge.b) { mutableListOf() } += edge
                }
                return PowerGridMapGraph(
                    spec = spec,
                    cities = cities,
                    edges = sortedAuthored,
                    adjacency = adjacency,
                )
            }

            val byNetwork = cities.groupBy { it.networkId }
            for ((_, group) in byNetwork) {
                if (group.size <= 1) continue
                val pairs = mutableListOf<Triple<PowerGridCity, PowerGridCity, Double>>()
                for (i in group.indices) {
                    for (j in i + 1 until group.size) {
                        val a = group[i]
                        val b = group[j]
                        pairs += Triple(a, b, hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()))
                    }
                }
                pairs.sortWith(compareBy<Triple<PowerGridCity, PowerGridCity, Double>> { it.third }
                    .thenBy { it.first.id }.thenBy { it.second.id })

                // Kruskal minimum spanning tree guarantees every network is connected.
                val parent = mutableMapOf<String, String>()
                fun find(x: String): String {
                    var cursor = x
                    while (parent.getOrPut(cursor) { cursor } != cursor) {
                        val next = parent.getValue(cursor)
                        parent[cursor] = parent.getOrPut(next) { next }
                        cursor = parent.getValue(cursor)
                    }
                    return cursor
                }
                var connected = 0
                for ((a, b, _) in pairs) {
                    val ra = find(a.id)
                    val rb = find(b.id)
                    if (ra != rb) {
                        parent[ra] = rb
                        addEdge(a, b)
                        connected++
                        if (connected == group.size - 1) break
                    }
                }
                // Add two nearest-neighbour edges per city so routes have meaningful choices.
                for (city in group) {
                    group.asSequence()
                        .filter { it.id != city.id }
                        .sortedBy { other -> hypot((city.x - other.x).toDouble(), (city.y - other.y).toDouble()) }
                        .take(1)
                        .forEach { addEdge(city, it) }
                }
            }

            val sortedEdges = edges.sortedWith(compareBy<PowerGridEdge> { it.a }.thenBy { it.b })
            val adjacency = mutableMapOf<String, MutableList<PowerGridEdge>>()
            for (edge in sortedEdges) {
                adjacency.getOrPut(edge.a) { mutableListOf() } += edge
                adjacency.getOrPut(edge.b) { mutableListOf() } += edge
            }
            return PowerGridMapGraph(
                spec = spec,
                cities = cities,
                edges = sortedEdges,
                adjacency = adjacency,
            )
        }
    }
}
