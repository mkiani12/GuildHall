package com.example.games.catan.engine

import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanHexTile
import com.example.games.catan.model.CatanTerrain
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Canonical deterministic geometry & adjacency graph for the standard 19-hex Catan island.
 *
 * Uses pointy-top hexes of unit radius (R = 1f) in axial coordinates (q, r) with |q|<=2, |r|<=2, |q+r|<=2:
 *  - 19 hexes (IDs 0..18, sorted top-to-bottom then left-to-right)
 *  - 54 deduplicated vertices (IDs 0..53)
 *  - 72 deduplicated edges (IDs 0..71)
 *  - 9 spaced coastal harbors (4 Generic 3:1 + 5 Resource 2:1) anchored cleanly in the sea ring.
 */
object CatanBoardTopology {

    data class HexSpec(
        val hexId: Int,
        val q: Int,
        val r: Int,
        val centerX: Float,
        val centerY: Float,
        val vertexIds: List<Int>, // 6 vertices in clockwise order starting top (-90 deg)
    )

    data class VertexSpec(
        val vertexId: Int,
        val x: Float,
        val y: Float,
        val adjacentHexIds: List<Int>,
        val adjacentVertexIds: List<Int>,
        val incidentEdgeIds: List<Int>,
        val isCoastal: Boolean,
    )

    data class EdgeSpec(
        val edgeId: Int,
        val vertexA: Int,
        val vertexB: Int,
        val midX: Float,
        val midY: Float,
        val adjacentHexIds: List<Int>,
        val isCoastal: Boolean,
    )

    data class HarborAnchorSpec(
        val harborId: Int,
        val vertexA: Int,
        val vertexB: Int,
        val anchorX: Float,
        val anchorY: Float,
    )

    private val SQRT3 = sqrt(3.0).toFloat()

    val hexSpecs: List<HexSpec>
    val vertexSpecs: List<VertexSpec>
    val edgeSpecs: List<EdgeSpec>
    val harborAnchors: List<HarborAnchorSpec>
    val hexNeighbors: Map<Int, List<Int>>

    /** Bounding box of the island including sea harbor ring, in normalized hex units */
    val minX: Float
    val maxX: Float
    val minY: Float
    val maxY: Float

    init {
        // 1. Enumerate the 19 axial coordinates in canonical row-major order (r = -2..2, q ascending)
        val axialCoords = mutableListOf<Pair<Int, Int>>()
        for (r in -2..2) {
            for (q in -2..2) {
                val s = -q - r
                if (abs(s) <= 2) {
                    axialCoords.add(q to r)
                }
            }
        }

        // 2. Deduplicate vertices using integer-quantized coordinates (scale = 1000)
        val vertexKeyToId = LinkedHashMap<Pair<Int, Int>, Int>()
        val vertexCoords = mutableListOf<Pair<Float, Float>>()
        val hexVertexLists = mutableListOf<List<Int>>()
        val vertexToHexes = mutableMapOf<Int, MutableSet<Int>>()

        fun getOrCreateVertex(x: Float, y: Float): Int {
            val key = (x * 1000f).roundToInt() to (y * 1000f).roundToInt()
            return vertexKeyToId.getOrPut(key) {
                val id = vertexCoords.size
                vertexCoords.add(x to y)
                id
            }
        }

        val tempHexCenters = axialCoords.map { (q, r) ->
            val cx = SQRT3 * (q + r / 2f)
            val cy = 1.5f * r
            cx to cy
        }

        axialCoords.forEachIndexed { hexId, _ ->
            val (cx, cy) = tempHexCenters[hexId]
            val vIds = (0 until 6).map { corner ->
                // Pointy-top: corner 0 is top (-90 deg), proceeding clockwise every 60 deg
                val angleRad = (-90.0 + 60.0 * corner) * PI / 180.0
                val vx = cx + cos(angleRad).toFloat()
                val vy = cy + sin(angleRad).toFloat()
                val vid = getOrCreateVertex(vx, vy)
                vertexToHexes.getOrPut(vid) { linkedSetOf() }.add(hexId)
                vid
            }
            hexVertexLists.add(vIds)
        }

        // 3. Deduplicate edges from consecutive hex corners
        val edgeKeyToId = LinkedHashMap<Pair<Int, Int>, Int>()
        val edgePairs = mutableListOf<Pair<Int, Int>>()
        val edgeToHexes = mutableMapOf<Int, MutableSet<Int>>()
        val vertexToEdges = mutableMapOf<Int, MutableSet<Int>>()
        val vertexToNeighbors = mutableMapOf<Int, MutableSet<Int>>()

        hexVertexLists.forEachIndexed { hexId, vIds ->
            for (i in 0 until 6) {
                val a = vIds[i]
                val b = vIds[(i + 1) % 6]
                val pair = if (a < b) a to b else b to a
                val edgeId = edgeKeyToId.getOrPut(pair) {
                    val id = edgePairs.size
                    edgePairs.add(pair)
                    id
                }
                edgeToHexes.getOrPut(edgeId) { linkedSetOf() }.add(hexId)
                vertexToEdges.getOrPut(a) { linkedSetOf() }.add(edgeId)
                vertexToEdges.getOrPut(b) { linkedSetOf() }.add(edgeId)
                vertexToNeighbors.getOrPut(a) { linkedSetOf() }.add(b)
                vertexToNeighbors.getOrPut(b) { linkedSetOf() }.add(a)
            }
        }

        hexSpecs = axialCoords.mapIndexed { idx, (q, r) ->
            val (cx, cy) = tempHexCenters[idx]
            HexSpec(
                hexId = idx,
                q = q,
                r = r,
                centerX = cx,
                centerY = cy,
                vertexIds = hexVertexLists[idx],
            )
        }

        edgeSpecs = edgePairs.mapIndexed { edgeId, (a, b) ->
            val (ax, ay) = vertexCoords[a]
            val (bx, by) = vertexCoords[b]
            val adjHexes = edgeToHexes[edgeId].orEmpty().sorted()
            EdgeSpec(
                edgeId = edgeId,
                vertexA = a,
                vertexB = b,
                midX = (ax + bx) / 2f,
                midY = (ay + by) / 2f,
                adjacentHexIds = adjHexes,
                isCoastal = adjHexes.size == 1,
            )
        }

        vertexSpecs = vertexCoords.mapIndexed { vid, (vx, vy) ->
            val adjHexes = vertexToHexes[vid].orEmpty().sorted()
            VertexSpec(
                vertexId = vid,
                x = vx,
                y = vy,
                adjacentHexIds = adjHexes,
                adjacentVertexIds = vertexToNeighbors[vid].orEmpty().sorted(),
                incidentEdgeIds = vertexToEdges[vid].orEmpty().sorted(),
                isCoastal = adjHexes.size < 3,
            )
        }

        // 4. Hex neighbor map (two hexes sharing 2 vertices)
        val coordToHexId = hexSpecs.associate { (it.q to it.r) to it.hexId }
        val dirs = listOf(1 to 0, 1 to -1, 0 to -1, -1 to 0, -1 to 1, 0 to 1)
        hexNeighbors = hexSpecs.associate { h ->
            h.hexId to dirs.mapNotNull { (dq, dr) -> coordToHexId[(h.q + dq) to (h.r + dr)] }
        }

        // 5. Walk the 30 coastal edges in clockwise order and pick 9 evenly spaced harbor docks
        // Classic Catan perimeter has 30 coastal edges; spacing pattern [3,3,4,3,3,4,3,3,4] sums to 30!
        val coastalEdges = edgeSpecs.filter { it.isCoastal }
        val coastalOrdered = coastalEdges.sortedBy { edge ->
            // Angle around island center (0,0) starting from top-left (-120 deg) clockwise
            var deg = Math.toDegrees(atan2(edge.midY.toDouble(), edge.midX.toDouble())) + 120.0
            if (deg < 0) deg += 360.0
            deg % 360.0
        }
        val harborEdgeIndices = listOf(0, 3, 6, 10, 13, 16, 20, 23, 26)
        harborAnchors = harborEdgeIndices.mapIndexed { harborId, coastalIdx ->
            val edge = coastalOrdered[coastalIdx % coastalOrdered.size]
            val adjHex = hexSpecs[edge.adjacentHexIds.first()]
            // Outward normal pointing from adjacent hex center through edge midpoint into the sea
            val dx = edge.midX - adjHex.centerX
            val dy = edge.midY - adjHex.centerY
            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
            val ux = dx / dist
            val uy = dy / dist
            HarborAnchorSpec(
                harborId = harborId,
                vertexA = edge.vertexA,
                vertexB = edge.vertexB,
                anchorX = edge.midX + ux * 0.72f,
                anchorY = edge.midY + uy * 0.72f,
            )
        }

        val allXs = vertexSpecs.map { it.x } + harborAnchors.map { it.anchorX }
        val allYs = vertexSpecs.map { it.y } + harborAnchors.map { it.anchorY }
        minX = (allXs.minOrNull() ?: -5f) - 0.65f
        maxX = (allXs.maxOrNull() ?: 5f) + 0.65f
        minY = (allYs.minOrNull() ?: -5f) - 0.65f
        maxY = (allYs.maxOrNull() ?: 5f) + 0.65f
    }

    fun edgeBetween(vA: Int, vB: Int): Int? =
        edgeSpecs.firstOrNull { (it.vertexA == vA && it.vertexB == vB) || (it.vertexA == vB && it.vertexB == vA) }?.edgeId

    fun otherVertex(edgeId: Int, vertexId: Int): Int {
        val e = edgeSpecs[edgeId]
        return if (e.vertexA == vertexId) e.vertexB else e.vertexA
    }

    fun pipWeight(numberToken: Int?): Int = when (numberToken) {
        2, 12 -> 1
        3, 11 -> 2
        4, 10 -> 3
        5, 9 -> 4
        6, 8 -> 5
        else -> 0
    }

    /**
     * Generates the 19 hex tiles and 9 coastal harbors according to [preset] and deterministic [random].
     */
    fun generateBoard(
        preset: CatanBoardPreset,
        random: Random,
    ): Pair<List<CatanHexTile>, List<CatanHarbor>> {
        val harbors = buildHarbors(preset, random)
        val hexes = when (preset) {
            CatanBoardPreset.BEGINNER_FIXED -> buildBeginnerHexes()
            CatanBoardPreset.RANDOM_BALANCED -> buildRandomFairHexes(random)
        }
        return hexes to harbors
    }

    private fun buildHarbors(preset: CatanBoardPreset, random: Random): List<CatanHarbor> {
        val baseTypes = listOf(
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
        val types = if (preset == CatanBoardPreset.BEGINNER_FIXED) {
            baseTypes
        } else {
            baseTypes.shuffled(random)
        }
        return harborAnchors.mapIndexed { idx, anchor ->
            CatanHarbor(
                harborId = anchor.harborId,
                type = types[idx],
                vertexA = anchor.vertexA,
                vertexB = anchor.vertexB,
                anchorX = anchor.anchorX,
                anchorY = anchor.anchorY,
            )
        }
    }

    /**
     * Official balanced 19-hex beginner island layout (row-major matching hexSpecs 0..18).
     */
    private fun buildBeginnerHexes(): List<CatanHexTile> {
        val layout = listOf(
            // Row r = -2 (3 hexes)
            CatanTerrain.MOUNTAINS to 10,
            CatanTerrain.PASTURE to 2,
            CatanTerrain.FOREST to 9,
            // Row r = -1 (4 hexes)
            CatanTerrain.FIELDS to 12,
            CatanTerrain.HILLS to 6,
            CatanTerrain.PASTURE to 4,
            CatanTerrain.HILLS to 10,
            // Row r = 0 (5 hexes)
            CatanTerrain.FIELDS to 9,
            CatanTerrain.FOREST to 11,
            CatanTerrain.DESERT to null,
            CatanTerrain.FOREST to 3,
            CatanTerrain.MOUNTAINS to 8,
            // Row r = 1 (4 hexes)
            CatanTerrain.FOREST to 8,
            CatanTerrain.MOUNTAINS to 3,
            CatanTerrain.FIELDS to 4,
            CatanTerrain.PASTURE to 5,
            // Row r = 2 (3 hexes)
            CatanTerrain.HILLS to 5,
            CatanTerrain.FIELDS to 6,
            CatanTerrain.PASTURE to 11,
        )
        return hexSpecs.mapIndexed { idx, spec ->
            val (terrain, token) = layout[idx]
            CatanHexTile(
                hexId = spec.hexId,
                q = spec.q,
                r = spec.r,
                terrain = terrain,
                numberToken = token,
            )
        }
    }

    /**
     * Generates a randomized island guaranteeing that red high-probability tokens (6 and 8)
     * are never placed on adjacent hexes.
     */
    private fun buildRandomFairHexes(random: Random): List<CatanHexTile> {
        val terrains = listOf(
            CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST, CatanTerrain.FOREST,
            CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS, CatanTerrain.FIELDS,
            CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE, CatanTerrain.PASTURE,
            CatanTerrain.HILLS, CatanTerrain.HILLS, CatanTerrain.HILLS,
            CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS, CatanTerrain.MOUNTAINS,
            CatanTerrain.DESERT,
        ).shuffled(random)

        val numberPool = listOf(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12)
        val landHexIds = terrains.indices.filter { terrains[it] != CatanTerrain.DESERT }

        var chosenTokens: Map<Int, Int>? = null
        repeat(200) {
            val shuffled = numberPool.shuffled(random)
            val mapping = landHexIds.zip(shuffled).toMap()
            val redHexes = mapping.filterValues { it == 6 || it == 8 }.keys
            val hasAdjacentReds = redHexes.any { hexId ->
                hexNeighbors[hexId].orEmpty().any { it in redHexes }
            }
            if (!hasAdjacentReds) {
                chosenTokens = mapping
                return@repeat
            }
        }

        // Fallback to spiral alphabetical distribution (official Catan rulebook order) if random rejects
        val finalTokens = chosenTokens ?: run {
            val spiralOrder = listOf(0, 1, 2, 6, 11, 15, 18, 17, 16, 12, 7, 3, 4, 5, 10, 14, 13, 8, 9)
            val officialNumbers = listOf(5, 2, 6, 3, 8, 10, 9, 12, 11, 4, 8, 10, 9, 4, 5, 6, 3, 11)
            val map = mutableMapOf<Int, Int>()
            var numIdx = 0
            for (hexId in spiralOrder) {
                if (terrains[hexId] != CatanTerrain.DESERT && numIdx < officialNumbers.size) {
                    map[hexId] = officialNumbers[numIdx++]
                }
            }
            map
        }

        return hexSpecs.mapIndexed { idx, spec ->
            val terrain = terrains[idx]
            CatanHexTile(
                hexId = spec.hexId,
                q = spec.q,
                r = spec.r,
                terrain = terrain,
                numberToken = if (terrain == CatanTerrain.DESERT) null else finalTokens[idx],
            )
        }
    }
}
