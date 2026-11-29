package com.example.games.chinatown.engine

import com.example.games.chinatown.model.LotSpec

data class BlockMeta(
    val blockId: Int,
    val letter: String,
    val defaultName: String,
    val minCol: Int,
    val maxCol: Int,
    val minRow: Int,
    val maxRow: Int,
    val lotIds: List<Int>,
)

/**
 * Authentic 85-lot, 6-section physical Chinatown Manhattan layout (3 districts wide × 2 tiers tall)
 * with realistic stepped corners around Columbus Park (NW) and Chatham Square (SE).
 * Businesses expand ONLY orthogonally within the same city block (never across avenues).
 */
object ChinatownBoardLayout {

    const val TOTAL_COLS = 12
    const val TOTAL_ROWS = 8

    val lots: List<LotSpec> = buildList {
        var id = 1

        // Block 1 (A): Mulberry North — 14 lots (1..14), L-shaped around Columbus Park at (0,0)-(0,1)
        val b1Coords = listOf(
            1 to 0, 2 to 0, 3 to 0,
            1 to 1, 2 to 1, 3 to 1,
            0 to 2, 1 to 2, 2 to 2, 3 to 2,
            0 to 3, 1 to 3, 2 to 3, 3 to 3,
        )
        b1Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 1, blockName = "Mulberry North", gridCol = c, gridRow = r))
        }

        // Block 2 (B): Canal & Mott — 15 lots (15..29), stepped SE corner at Mott/Bayard
        val b2Coords = listOf(
            4 to 0, 5 to 0, 6 to 0, 7 to 0,
            4 to 1, 5 to 1, 6 to 1, 7 to 1,
            4 to 2, 5 to 2, 6 to 2, 7 to 2,
            4 to 3, 5 to 3, 6 to 3,
        )
        b2Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 2, blockName = "Canal & Mott", gridCol = c, gridRow = r))
        }

        // Block 3 (C): Bowery North — 14 lots (30..43), chamfered Bowery NE & SW corners
        val b3Coords = listOf(
            8 to 0, 9 to 0, 10 to 0,
            8 to 1, 9 to 1, 10 to 1, 11 to 1,
            8 to 2, 9 to 2, 10 to 2, 11 to 2,
            9 to 3, 10 to 3, 11 to 3,
        )
        b3Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 3, blockName = "Bowery North", gridCol = c, gridRow = r))
        }

        // Block 4 (D): Bayard Row — 15 lots (44..58), stepped SW Mulberry corner
        val b4Coords = listOf(
            0 to 4, 1 to 4, 2 to 4, 3 to 4,
            0 to 5, 1 to 5, 2 to 5, 3 to 5,
            0 to 6, 1 to 6, 2 to 6, 3 to 6,
            1 to 7, 2 to 7, 3 to 7,
        )
        b4Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 4, blockName = "Bayard Row", gridCol = c, gridRow = r))
        }

        // Block 5 (E): Pell & Doyers — 14 lots (59..72), iconic Doyers St curved bend at bottom
        val b5Coords = listOf(
            4 to 4, 5 to 4, 6 to 4, 7 to 4,
            4 to 5, 5 to 5, 6 to 5, 7 to 5,
            4 to 6, 5 to 6, 6 to 6, 7 to 6,
            5 to 7, 6 to 7,
        )
        b5Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 5, blockName = "Pell & Doyers", gridCol = c, gridRow = r))
        }

        // Block 6 (F): Chatham Square — 13 lots (73..85), angled Chinatown triangle facing Chatham Sq
        val b6Coords = listOf(
            8 to 4, 9 to 4, 10 to 4, 11 to 4,
            8 to 5, 9 to 5, 10 to 5, 11 to 5,
            8 to 6, 9 to 6, 10 to 6,
            8 to 7, 9 to 7,
        )
        b6Coords.forEach { (c, r) ->
            add(LotSpec(lotId = id++, blockId = 6, blockName = "Chatham Square", gridCol = c, gridRow = r))
        }
    }

    val lotById: Map<Int, LotSpec> = lots.associateBy { it.lotId }

    val blocks: List<BlockMeta> = (1..6).map { bId ->
        val memberLots = lots.filter { it.blockId == bId }
        val letters = listOf("A", "B", "C", "D", "E", "F")
        BlockMeta(
            blockId = bId,
            letter = letters[bId - 1],
            defaultName = memberLots.first().blockName,
            minCol = memberLots.minOf { it.gridCol },
            maxCol = memberLots.maxOf { it.gridCol },
            minRow = memberLots.minOf { it.gridRow },
            maxRow = memberLots.maxOf { it.gridRow },
            lotIds = memberLots.map { it.lotId },
        )
    }

    val blockById: Map<Int, BlockMeta> = blocks.associateBy { it.blockId }

    val adjacency: Map<Int, List<Int>> = lots.associate { lot ->
        val neighbors = lots.filter { other ->
            other.blockId == lot.blockId &&
                kotlin.math.abs(other.gridCol - lot.gridCol) +
                kotlin.math.abs(other.gridRow - lot.gridRow) == 1
        }.map { it.lotId }
        lot.lotId to neighbors
    }

    fun neighborsOf(lotId: Int): List<Int> = adjacency[lotId].orEmpty()
}
