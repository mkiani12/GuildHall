package com.example.games.catan.engine

import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanHexTile
import com.example.games.catan.model.CatanTerrain
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class CatanHexSpec(
    val hexId: Int,
    val q: Int,
    val r: Int,
    val centerX: Float,
    val centerY: Float,
    val vertexIds: List<Int>, // 6 corners in clockwise pointy-top order
    val edgeIds: List<Int>,   // 6 border edges
)

data class CatanVertexSpec(
    val vertexId: Int,
    val x: Float,
    val y: Float,
    val adjacentHexIds: List<Int>,
    val adjacentVertexIds: List<Int>,
    val incidentEdgeIds: List<Int>,
)

data class CatanEdgeSpec(
    val edgeId: Int,
    val vertexA: Int,
    val vertexB: Int,
    val midX: Float,
    val midY: Float,
    val adjacentHexIds: List<Int>,
)

data class CatanHarborAnchor(
    val harborId: Int,
    val vertexA: Int,
    val vertexB: Int,
    val anchorX: Float,
    val anchorY: Float,
)

/**
 * Self-contained planar topology graph supporting both the Classic 19-hex (3-4P)
 * archipelago and the Extended 30-hex (5-6P) archipelago.
 */
class CatanTopologyGraph(
    val axialCoords: List<Pair<Int, Int>>,
    val targetHarborCount: Int,
) {
    val isExtended5To6: Boolean get() = axialCoords.size > 19
    val hexSpecs: List<CatanHexSpec>
    val vertexSpecs: List<CatanVertexSpec>
    val edgeSpecs: List<CatanEdgeSpec>
    val harborAnchors: List<CatanHarborAnchor>
    val hexNeighbors: Map<Int, List<Int>>

    val minX: Float
    val maxX: Float
    val minY: Float
    val maxY: Float

    init {
        val sqrt3 = sqrt(3.0).toFloat()
        val hexCenters = axialCoords.map { (q, r) ->
            val cx = sqrt3 * (q + r / 2f)
            val cy = 1.5f * r
            cx to cy
        }

        val vertexCoords = mutableListOf<Pair<Float, Float>>()
        val vertexKeyToId = mutableMapOf<Pair<Int, Int>, Int>()
        val hexCornerVertexIds = mutableListOf<List<Int>>()

        fun getOrCreateVertex(x: Float, y: Float): Int {
            val key = (x * 1000f).roundToInt() to (y * 1000f).roundToInt()
            vertexKeyToId[key]?.let { return it }
            for (existingId in vertexCoords.indices) {
                val (ex, ey) = vertexCoords[existingId]
                if (hypot((ex - x).toDouble(), (ey - y).toDouble()) < 0.02) {
                    vertexKeyToId[key] = existingId
                    return existingId
                }
            }
            val id = vertexCoords.size
            vertexCoords.add(x to y)
            vertexKeyToId[key] = id
            return id
        }

        // Pointy-top hex corners starting at -30 deg (upper-right) going clockwise
        for ((cx, cy) in hexCenters) {
            val corners = (0 until 6).map { i ->
                val angleRad = (60.0 * i - 30.0) * PI / 180.0
                val vx = cx + cos(angleRad).toFloat()
                val vy = cy + sin(angleRad).toFloat()
                getOrCreateVertex(vx, vy)
            }
            hexCornerVertexIds.add(corners)
        }

        val edgePairToId = mutableMapOf<Pair<Int, Int>, Int>()
        val edgePairs = mutableListOf<Pair<Int, Int>>()
        val edgeAdjHexes = mutableMapOf<Int, MutableList<Int>>()
        val hexEdgeIdsList = mutableListOf<List<Int>>()

        fun getOrCreateEdge(vA: Int, vB: Int, hexId: Int): Int {
            val key = if (vA < vB) vA to vB else vB to vA
            val id = edgePairToId.getOrPut(key) {
                val newId = edgePairs.size
                edgePairs.add(key)
                newId
            }
            edgeAdjHexes.getOrPut(id) { mutableListOf() }.add(hexId)
            return id
        }

        for (hid in axialCoords.indices) {
            val corners = hexCornerVertexIds[hid]
            val edges = (0 until 6).map { i ->
                getOrCreateEdge(corners[i], corners[(i + 1) % 6], hid)
            }
            hexEdgeIdsList.add(edges)
        }

        hexSpecs = axialCoords.indices.map { hid ->
            val (q, r) = axialCoords[hid]
            val (cx, cy) = hexCenters[hid]
            CatanHexSpec(
                hexId = hid,
                q = q,
                r = r,
                centerX = cx,
                centerY = cy,
                vertexIds = hexCornerVertexIds[hid],
                edgeIds = hexEdgeIdsList[hid],
            )
        }

        edgeSpecs = edgePairs.indices.map { eid ->
            val (vA, vB) = edgePairs[eid]
            val (xA, yA) = vertexCoords[vA]
            val (xB, yB) = vertexCoords[vB]
            CatanEdgeSpec(
                edgeId = eid,
                vertexA = vA,
                vertexB = vB,
                midX = (xA + xB) / 2f,
                midY = (yA + yB) / 2f,
                adjacentHexIds = edgeAdjHexes[eid]?.distinct() ?: emptyList(),
            )
        }

        val vAdjHexes = Array(vertexCoords.size) { mutableListOf<Int>() }
        hexSpecs.forEach { h ->
            h.vertexIds.forEach { vid -> vAdjHexes[vid].add(h.hexId) }
        }
        val vAdjEdges = Array(vertexCoords.size) { mutableListOf<Int>() }
        val vAdjVerts = Array(vertexCoords.size) { mutableListOf<Int>() }
        edgeSpecs.forEach { e ->
            vAdjEdges[e.vertexA].add(e.edgeId)
            vAdjEdges[e.vertexB].add(e.edgeId)
            vAdjVerts[e.vertexA].add(e.vertexB)
            vAdjVerts[e.vertexB].add(e.vertexA)
        }

        vertexSpecs = vertexCoords.indices.map { vid ->
            val (vx, vy) = vertexCoords[vid]
            CatanVertexSpec(
                vertexId = vid,
                x = vx,
                y = vy,
                adjacentHexIds = vAdjHexes[vid].distinct(),
                adjacentVertexIds = vAdjVerts[vid].distinct(),
                incidentEdgeIds = vAdjEdges[vid].distinct(),
            )
        }

        // Hex-to-hex neighbor graph (axial distance == 1)
        val coordToId = axialCoords.withIndex().associate { (idx, pair) -> pair to idx }
        val dirs = listOf(1 to 0, 1 to -1, 0 to -1, -1 to 0, -1 to 1, 0 to 1)
        hexNeighbors = axialCoords.indices.associateWith { hid ->
            val (q, r) = axialCoords[hid]
            dirs.mapNotNull { (dq, dr) -> coordToId[(q + dq) to (r + dr)] }
        }

        // Coastal perimeter edges ordered clockwise around centroid for evenly spaced harbors
        val centroidX = hexCenters.map { it.first }.average().toFloat()
        val centroidY = hexCenters.map { it.second }.average().toFloat()
        val coastalEdges = edgeSpecs
            .filter { it.adjacentHexIds.size == 1 }
            .sortedBy { e -> atan2((e.midY - centroidY).toDouble(), (e.midX - centroidX).toDouble()) }

        // Select well-spaced coastal edges around the perimeter
        val harborEdgeIndices: List<Int> = if (targetHarborCount == 9 && coastalEdges.size == 30) {
            listOf(0, 3, 7, 10, 13, 17, 20, 23, 27)
        } else {
            val n = coastalEdges.size.coerceAtLeast(1)
            (0 until targetHarborCount).map { slot ->
                ((slot.toDouble() * n) / targetHarborCount.toDouble()).roundToInt() % n
            }.distinct()
        }

        harborAnchors = harborEdgeIndices.mapIndexed { hId, edgeIdx ->
            val edge = coastalEdges[edgeIdx % coastalEdges.size]
            val adjHex = hexSpecs[edge.adjacentHexIds.first()]
            val dx = edge.midX - adjHex.centerX
            val dy = edge.midY - adjHex.centerY
            val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.001f)
            val anchorX = edge.midX + (dx / len) * 0.80f
            val anchorY = edge.midY + (dy / len) * 0.80f
            CatanHarborAnchor(
                harborId = hId,
                vertexA = edge.vertexA,
                vertexB = edge.vertexB,
                anchorX = anchorX,
                anchorY = anchorY,
            )
        }

        val allX = vertexSpecs.map { it.x } + harborAnchors.map { it.anchorX }
        val allY = vertexSpecs.map { it.y } + harborAnchors.map { it.anchorY }
        minX = (allX.minOrNull() ?: -5f) - 0.65f
        maxX = (allX.maxOrNull() ?: 5f) + 0.65f
        minY = (allY.minOrNull() ?: -5f) - 0.65f
        maxY = (allY.maxOrNull() ?: 5f) + 0.65f
    }

    fun edgeBetween(vA: Int, vB: Int): Int? {
        return vertexSpecs[vA].incidentEdgeIds.firstOrNull { eid ->
            val e = edgeSpecs[eid]
            (e.vertexA == vA && e.vertexB == vB) || (e.vertexA == vB && e.vertexB == vA)
        }
    }

    fun otherVertex(edgeId: Int, vertexId: Int): Int {
        val e = edgeSpecs[edgeId]
        return if (e.vertexA == vertexId) e.vertexB else e.vertexA
    }
}

/**
 * Deterministic planar hex/vertex/edge topology for Catan Classic:
 * - Standard 19-hex island (3-4-5-4-3): 54 vertices, 72 edges, 9 harbors (3-4 players)
 * - Extended 30-hex island (3-4-5-6-5-4-3): 80 vertices, 109 edges, 11 harbors (5-6 players)
 *
 * Top-level properties delegate to [standardGraph] for full backward compatibility.
 */
object CatanBoardTopology {

    private val standardCoords: List<Pair<Int, Int>> = buildList {
        for (r in -2..2) {
            val qMin = maxOf(-2, -2 - r)
            val qMax = minOf(2, 2 - r)
            for (q in qMin..qMax) {
                add(q to r)
            }
        }
    }

    // Official 5-6 player 30-hex island (rows: 3, 4, 5, 6, 5, 4, 3)
    private val extendedCoords: List<Pair<Int, Int>> = buildList {
        val rows = listOf(
            -3 to (0..2),
            -2 to (-1..2),
            -1 to (-2..2),
            0 to (-3..2),
            1 to (-3..1),
            2 to (-3..0),
            3 to (-3..-1),
        )
        for ((r, qRange) in rows) {
            for (q in qRange) {
                add(q to r)
            }
        }
    }

    val standardGraph: CatanTopologyGraph = CatanTopologyGraph(standardCoords, targetHarborCount = 9)
    val extendedGraph: CatanTopologyGraph = CatanTopologyGraph(extendedCoords, targetHarborCount = 11)

    fun forHexCount(hexCount: Int): CatanTopologyGraph =
        if (hexCount > 19) extendedGraph else standardGraph

    fun forState(state: CatanGameState): CatanTopologyGraph = forHexCount(state.hexes.size)

    // Backward-compatible 19-hex standard delegates
    val hexSpecs: List<CatanHexSpec> get() = standardGraph.hexSpecs
    val vertexSpecs: List<CatanVertexSpec> get() = standardGraph.vertexSpecs
    val edgeSpecs: List<CatanEdgeSpec> get() = standardGraph.edgeSpecs
    val harborAnchors: List<CatanHarborAnchor> get() = standardGraph.harborAnchors
    val hexNeighbors: Map<Int, List<Int>> get() = standardGraph.hexNeighbors
    val minX: Float get() = standardGraph.minX
    val maxX: Float get() = standardGraph.maxX
    val minY: Float get() = standardGraph.minY
    val maxY: Float get() = standardGraph.maxY

    fun edgeBetween(vA: Int, vB: Int): Int? = standardGraph.edgeBetween(vA, vB)
    fun otherVertex(edgeId: Int, vertexId: Int): Int = standardGraph.otherVertex(edgeId, vertexId)

    /** Number of probability pips (dots) for a dice roll number 2..12. */
    fun pipWeight(numberToken: Int?): Int = when (numberToken) {
        2, 12 -> 1
        3, 11 -> 2
        4, 10 -> 3
        5, 9 -> 4
        6, 8 -> 5
        else -> 0
    }

    /**
     * Generates a Catan board (either classic 19-hex or extended 30-hex for 5-6 players)
     * with optional Gold River Hexes and balanced non-adjacent 6/8 placement.
     */
    fun generateBoard(
        preset: CatanBoardPreset,
        random: Random,
        extended5To6: Boolean = false,
        goldHexesEnabled: Boolean = false,
    ): Pair<List<CatanHexTile>, List<CatanHarbor>> {
        val graph = if (extended5To6) extendedGraph else standardGraph

        if (!extended5To6 && preset == CatanBoardPreset.BEGINNER_FIXED) {
            val baseTerrains = listOf(
                CatanTerrain.MOUNTAINS, CatanTerrain.PASTURE, CatanTerrain.FOREST,
                CatanTerrain.FIELDS, CatanTerrain.HILLS, CatanTerrain.PASTURE, CatanTerrain.HILLS,
                CatanTerrain.FIELDS, CatanTerrain.FOREST, CatanTerrain.DESERT, CatanTerrain.FOREST, CatanTerrain.MOUNTAINS,
                CatanTerrain.FOREST, CatanTerrain.MOUNTAINS, CatanTerrain.FIELDS, CatanTerrain.PASTURE,
                CatanTerrain.HILLS, CatanTerrain.FIELDS, CatanTerrain.PASTURE,
            ).toMutableList()
            val beginnerNumbers = listOf(
                10, 2, 9,
                12, 6, 4, 10,
                9, 11, null, 3, 8,
                8, 3, 4, 5,
                5, 6, 11,
            )
            if (goldHexesEnabled) {
                // Convert one balanced interior tile (index 5 = Pasture with 4) into a Gold River hex
                baseTerrains[5] = CatanTerrain.GOLD_RIVER
            }
            val beginnerHarbors = listOf(
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GRAIN_2_1,
                CatanHarborType.ORE_2_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.WOOL_2_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.BRICK_2_1,
                CatanHarborType.LUMBER_2_1,
            )
            val hexes = graph.hexSpecs.mapIndexed { idx, spec ->
                CatanHexTile(
                    hexId = spec.hexId,
                    q = spec.q,
                    r = spec.r,
                    terrain = baseTerrains[idx],
                    numberToken = beginnerNumbers[idx],
                )
            }
            val harbors = graph.harborAnchors.mapIndexed { idx, anchor ->
                CatanHarbor(
                    harborId = anchor.harborId,
                    type = beginnerHarbors[idx % beginnerHarbors.size],
                    vertexA = anchor.vertexA,
                    vertexB = anchor.vertexB,
                    anchorX = anchor.anchorX,
                    anchorY = anchor.anchorY,
                )
            }
            return hexes to harbors
        }

        // Standard 19-hex or Extended 30-hex terrain & token pools
        val terrains = if (extended5To6) {
            mutableListOf(
                CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST,
                CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS,
                CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE,
                CatanTerrain.HILLS, CatanTerrain.HILLS, CatanTerrain.HILLS, CatanTerrain.HILLS, CatanTerrain.HILLS,
                CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS,
                CatanTerrain.DESERT, CatanTerrain.DESERT,
            )
        } else {
            mutableListOf(
                CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST,
                CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS,
                CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE,
                CatanTerrain.HILLS, CatanTerrain.HILLS, CatanTerrain.HILLS,
                CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS,
                CatanTerrain.DESERT,
            )
        }
        terrains.shuffle(random)

        val numberPool = if (extended5To6) {
            listOf(
                2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5,
                6, 6, 6, 8, 8, 8,
                9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12,
            )
        } else {
            listOf(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12)
        }
        val nonDesertIndices = terrains.indices.filter { terrains[it] != CatanTerrain.DESERT }

        var chosenNumbers: Map<Int, Int>? = null
        val redCountTarget = numberPool.count { it == 6 || it == 8 }
        repeat(800) {
            val shuffled = numberPool.shuffled(random)
            val map = nonDesertIndices.zip(shuffled).toMap()
            val redHexes = map.filterValues { it == 6 || it == 8 }.keys
            var valid = true
            for (h in redHexes) {
                if (graph.hexNeighbors[h].orEmpty().any { it in redHexes }) {
                    valid = false
                    break
                }
            }
            if (valid) {
                chosenNumbers = map
                return@repeat
            }
        }
        // Fallback deterministic non-adjacent assignment using greedy independent set for 6/8
        val finalNumbers = chosenNumbers ?: run {
            val redTokens = numberPool.filter { it == 6 || it == 8 }.toMutableList()
            val otherTokens = numberPool.filterNot { it == 6 || it == 8 }.shuffled(random).toMutableList()
            val map = mutableMapOf<Int, Int>()
            val pickedRed = mutableSetOf<Int>()
            for (hid in nonDesertIndices.shuffled(random)) {
                if (pickedRed.size >= redCountTarget) break
                if (graph.hexNeighbors[hid].orEmpty().none { it in pickedRed }) {
                    pickedRed.add(hid)
                    map[hid] = redTokens.removeAt(0)
                }
            }
            val remainingTokens = (redTokens + otherTokens).shuffled(random).iterator()
            for (hid in nonDesertIndices) {
                if (hid !in map && remainingTokens.hasNext()) {
                    map[hid] = remainingTokens.next()
                }
            }
            map
        }

        if (goldHexesEnabled) {
            val goldCount = if (extended5To6) 2 else 1
            // Prefer mid-yield non-desert hexes (4, 5, 9, 10) so Gold River is thrilling without breaking balance
            val goldCandidates = nonDesertIndices
                .sortedByDescending { hid ->
                    val token = finalNumbers[hid] ?: 0
                    when (token) {
                        5, 9 -> 3
                        4, 10 -> 2
                        3, 11 -> 1
                        else -> 0
                    }
                }
            val chosenGold = mutableListOf<Int>()
            for (hid in goldCandidates) {
                if (chosenGold.size >= goldCount) break
                if (chosenGold.none { prev -> prev in graph.hexNeighbors[hid].orEmpty() }) {
                    chosenGold.add(hid)
                }
            }
            chosenGold.forEach { terrains[it] = CatanTerrain.GOLD_RIVER }
        }

        val harborTypes = (if (extended5To6) {
            listOf(
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.LUMBER_2_1,
                CatanHarborType.BRICK_2_1,
                CatanHarborType.WOOL_2_1,
                CatanHarborType.WOOL_2_1,
                CatanHarborType.GRAIN_2_1,
                CatanHarborType.ORE_2_1,
            )
        } else {
            listOf(
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.GENERIC_3_1,
                CatanHarborType.LUMBER_2_1,
                CatanHarborType.BRICK_2_1,
                CatanHarborType.WOOL_2_1,
                CatanHarborType.GRAIN_2_1,
                CatanHarborType.ORE_2_1,
            )
        }).shuffled(random)

        val hexes = graph.hexSpecs.mapIndexed { idx, spec ->
            CatanHexTile(
                hexId = spec.hexId,
                q = spec.q,
                r = spec.r,
                terrain = terrains[idx],
                numberToken = finalNumbers[idx],
            )
        }
        val harbors = graph.harborAnchors.mapIndexed { idx, anchor ->
            CatanHarbor(
                harborId = anchor.harborId,
                type = harborTypes[idx % harborTypes.size],
                vertexA = anchor.vertexA,
                vertexB = anchor.vertexB,
                anchorX = anchor.anchorX,
                anchorY = anchor.anchorY,
            )
        }
        return hexes to harbors
    }

    /** Axial distance between two hexes. */
    fun axialDistance(q1: Int, r1: Int, q2: Int, r2: Int): Int {
        return (abs(q1 - q2) + abs(r1 - r2) + abs((q1 + r1) - (q2 + r2))) / 2
    }
}
