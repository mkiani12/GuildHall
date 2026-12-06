package com.example.games.mars.engine

import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsTileType

/**
 * Exact 61-hex official Tharsis map (5-6-7-8-9-8-7-6-5 rows) plus 2 off-board orbital city spaces
 * (Phobos Space Haven and Ganymede Colony).
 *
 * Uses standard pointy-top axial coordinates (q, r) where neighbors are:
 * (+1, 0), (-1, 0), (0, +1), (0, -1), (+1, -1), (-1, +1).
 *
 * Exact official Tharsis specifications verified:
 * - 61 on-planet hex spaces (5+6+7+8+9+8+7+6+5)
 * - 12 ocean-reserved spaces (players fill 9 during a match)
 * - 1 Noctis City reserved space (Row 4, Col 2)
 * - 4 Volcanic landmark spaces (Tharsis Tholus, Ascraeus Mons, Pavonis Mons, Arsia Mons)
 * - Exact printed Steel, Titanium, Plant, and Card Draw placement bonuses
 */
object TharsisAtlas {

    const val NOCTIS_HEX_ID = "hex_4_2"
    const val PHOBOS_HEX_ID = "offboard_phobos"
    const val GANYMEDE_HEX_ID = "offboard_ganymede"
    const val STANFORD_HEX_ID = "offboard_stanford"

    private val AXIAL_DIRECTIONS = listOf(
        1 to 0,
        -1 to 0,
        0 to 1,
        0 to -1,
        1 to -1,
        -1 to 1,
    )

    private data class RawSpec(
        val col: Int,
        val ocean: Boolean = false,
        val noctis: Boolean = false,
        val volcanic: Boolean = false,
        val name: String = "",
        val bonuses: List<HexBonus> = emptyList(),
    )

    private fun s(
        col: Int,
        vararg b: HexBonus,
        ocean: Boolean = false,
        noctis: Boolean = false,
        volcanic: Boolean = false,
        name: String = "",
    ) = RawSpec(col, ocean, noctis, volcanic, name, b.toList())

    private val STEEL = HexBonus.STEEL
    private val TI = HexBonus.TITANIUM
    private val PL = HexBonus.PLANT
    private val CD = HexBonus.CARD

    /**
     * Exact row-by-row definition of the 61-hex Tharsis map.
     * For row r in 0..8, q offset starts at max(0, 4 - r) - 4 so the hexagon is centered on (0, 4).
     */
    fun createInitialHexes(): List<MarsHexSpace> {
        val rowSpecs: List<Pair<Int, List<RawSpec>>> = listOf(
            // Row 0 (5 hexes): q = 0..4
            0 to listOf(
                s(0, STEEL, STEEL, name = "Arcadia Planitia"),
                s(1, STEEL, STEEL, ocean = true, name = "Mare Boreum West"),
                s(2, name = "Vastitas Borealis"),
                s(3, CD, ocean = true, name = "Mare Boreum Central"),
                s(4, ocean = true, name = "Mare Boreum East"),
            ),
            // Row 1 (6 hexes): q = -1..4
            1 to listOf(
                s(0, name = "Alba Mons"),
                s(1, STEEL, volcanic = true, name = "Tharsis Tholus"),
                s(2, name = "Tempe Terra"),
                s(3, name = "Acidalia Planitia"),
                s(4, name = "Chryse Planitia"),
                s(5, CD, CD, ocean = true, name = "Chryse Basin"),
            ),
            // Row 2 (7 hexes): q = -2..4
            2 to listOf(
                s(0, CD, volcanic = true, name = "Ascraeus Mons"),
                s(1, name = "Tharsis Rise"),
                s(2, name = "Lunae Planum"),
                s(3, name = "Kasei Valles"),
                s(4, name = "Xanthe Terra"),
                s(5, name = "Oxia Palus"),
                s(6, STEEL, name = "Arabia Terra"),
            ),
            // Row 3 (8 hexes): q = -3..4
            3 to listOf(
                s(0, PL, TI, volcanic = true, name = "Pavonis Mons"),
                s(1, PL, name = "Syria Planum"),
                s(2, PL, name = "Ophir Chasma"),
                s(3, PL, name = "Candor Chasma"),
                s(4, PL, PL, name = "Melas Chasma"),
                s(5, PL, name = "Coprates Chasma"),
                s(6, PL, name = "Eos Chasma"),
                s(7, PL, PL, ocean = true, name = "Margaritifer Sinus"),
            ),
            // Row 4 (9 hexes — Equator): q = -4..4
            4 to listOf(
                s(0, PL, PL, volcanic = true, name = "Arsia Mons"),
                s(1, PL, PL, name = "Claritas Fossae"),
                s(2, PL, PL, noctis = true, name = "Noctis City"),
                s(3, PL, PL, ocean = true, name = "Noctis Labyrinthus"),
                s(4, PL, PL, ocean = true, name = "Valles Marineris"),
                s(5, PL, PL, ocean = true, name = "Ganges Chasma"),
                s(6, PL, PL, name = "Aurorae Planum"),
                s(7, PL, PL, name = "Sinus Meridiani"),
                s(8, PL, PL, name = "Schiaparelli Basin"),
            ),
            // Row 5 (8 hexes): q = -4..3
            5 to listOf(
                s(0, PL, name = "Daedalia Planum"),
                s(1, PL, PL, name = "Solis Planum"),
                s(2, PL, name = "Thaumasia Planum"),
                s(3, PL, name = "Bosporos Planum"),
                s(4, PL, name = "Argyre Rim"),
                s(5, PL, ocean = true, name = "Erythraeum West"),
                s(6, PL, ocean = true, name = "Mare Erythraeum"),
                s(7, PL, ocean = true, name = "Noachis Basin"),
            ),
            // Row 6 (7 hexes): q = -4..2
            6 to listOf(
                s(0, name = "Icaria Planum"),
                s(1, name = "Aonia Terra"),
                s(2, name = "Thaumasia Highlands"),
                s(3, name = "Argyre Planitia"),
                s(4, name = "Nereidum Montes"),
                s(5, PL, name = "Noachis Terra"),
                s(6, name = "Hellas Rim"),
            ),
            // Row 7 (6 hexes): q = -4..1
            7 to listOf(
                s(0, STEEL, STEEL, name = "Sirenum Fossae"),
                s(1, name = "Cimmeria Highlands"),
                s(2, CD, name = "Charitum Montes"),
                s(3, CD, name = "Argyre South"),
                s(4, name = "Sisyphi Planum"),
                s(5, TI, name = "Promethei Terra"),
            ),
            // Row 8 (5 hexes): q = -4..0
            8 to listOf(
                s(0, STEEL, name = "Ultimi Scopuli"),
                s(1, STEEL, STEEL, name = "Australe Ridge"),
                s(2, name = "Planum Australe"),
                s(3, name = "Dorsa Argentea"),
                s(4, TI, TI, ocean = true, name = "Hellas Sea"),
            ),
        )

        val result = mutableListOf<MarsHexSpace>()
        for ((row, specs) in rowSpecs) {
            val qStart = -minOf(row, 4)
            specs.forEachIndexed { idx, spec ->
                val q = qStart + idx
                result += MarsHexSpace(
                    id = "hex_${row}_${spec.col}",
                    q = q,
                    r = row,
                    row = row,
                    col = spec.col,
                    name = spec.name,
                    isOceanReserved = spec.ocean,
                    isNoctisReserved = spec.noctis,
                    isVolcanic = spec.volcanic,
                    isOffBoard = false,
                    bonuses = spec.bonuses,
                )
            }
        }

        // Two off-board orbital city slots
        result += MarsHexSpace(
            id = PHOBOS_HEX_ID,
            q = 99,
            r = -1,
            row = -1,
            col = 0,
            name = "Phobos Space Haven",
            isOffBoard = true,
        )
        result += MarsHexSpace(
            id = GANYMEDE_HEX_ID,
            q = 99,
            r = -2,
            row = -2,
            col = 1,
            name = "Ganymede Colony",
            isOffBoard = true,
        )

        return result
    }

    fun neighborsOf(hex: MarsHexSpace, allHexes: List<MarsHexSpace>): List<MarsHexSpace> {
        if (hex.isOffBoard) return emptyList()
        val byCoord = allHexes.filterNot { it.isOffBoard }.associateBy { it.q to it.r }
        return AXIAL_DIRECTIONS.mapNotNull { (dq, dr) -> byCoord[(hex.q + dq) to (hex.r + dr)] }
    }

    fun countAdjacentOceans(hex: MarsHexSpace, allHexes: List<MarsHexSpace>): Int =
        neighborsOf(hex, allHexes).count { it.isOceanTile }

    fun countAdjacentCities(hex: MarsHexSpace, allHexes: List<MarsHexSpace>): Int =
        neighborsOf(hex, allHexes).count { it.isCityTile }

    fun countAdjacentGreeneries(hex: MarsHexSpace, allHexes: List<MarsHexSpace>): Int =
        neighborsOf(hex, allHexes).count { it.isGreeneryTile }

    /**
     * Returns all legal hex IDs for placing a tile on the Tharsis map under official rules.
     */
    fun validHexIdsForTile(
        tileType: MarsTileType,
        playerId: String,
        allHexes: List<MarsHexSpace>,
        sourceCardId: String = "",
    ): List<String> {
        val onMars = allHexes.filterNot { it.isOffBoard }

        fun availableLand(): List<MarsHexSpace> = onMars.filter {
            it.isEmpty && !it.isOceanReserved && !it.isNoctisReserved &&
                (it.landClaimedBy == null || it.landClaimedBy == playerId)
        }

        return when (tileType) {
            MarsTileType.OCEAN -> {
                onMars.filter { it.isEmpty && it.isOceanReserved }.map { it.id }
            }

            MarsTileType.MOHOLE_AREA -> {
                onMars.filter { it.isEmpty && it.isOceanReserved }.map { it.id }
            }

            MarsTileType.GREENERY -> {
                val land = availableLand()
                val playerOwnedTiles = onMars.filter { it.ownerId == playerId }
                if (playerOwnedTiles.isEmpty()) {
                    land.map { it.id }
                } else {
                    val adjacent = land.filter { candidate ->
                        neighborsOf(candidate, allHexes).any { it.ownerId == playerId }
                    }
                    // Official rule: if no available space is adjacent to your tiles, place on any available land space.
                    (if (adjacent.isNotEmpty()) adjacent else land).map { it.id }
                }
            }

            MarsTileType.CITY, MarsTileType.CAPITAL -> {
                when (sourceCardId) {
                    "c017_noctis_city" -> {
                        val noctis = allHexes.firstOrNull { it.id == NOCTIS_HEX_ID && it.isEmpty }
                        if (noctis != null) listOf(noctis.id) else emptyList()
                    }
                    "c021_phobos_space_haven" -> listOf(PHOBOS_HEX_ID)
                    "c081_ganymede_colony" -> listOf(GANYMEDE_HEX_ID)
                    "c032_underground_city", "c016_domed_crater", "c020_research_outpost",
                    "c019_imported_hydrogen", "c108_open_city", "c006_inventors_guild" -> {
                        if (sourceCardId == "c020_research_outpost") {
                            // Research Outpost: city next to NO OTHER TILE at all!
                            availableLand().filter { h ->
                                neighborsOf(h, allHexes).all { it.isEmpty }
                            }.map { it.id }
                        } else {
                            // Standard city: not adjacent to any other city
                            availableLand().filter { h ->
                                neighborsOf(h, allHexes).none { it.isCityTile }
                            }.map { it.id }
                        }
                    }
                    "c014_urbanized_area" -> {
                        // Urbanized Area: must be adjacent to AT LEAST 2 other cities!
                        availableLand().filter { h ->
                            neighborsOf(h, allHexes).count { it.isCityTile } >= 2
                        }.map { it.id }
                    }
                    "p37_lava_tube_settlement" -> {
                        // Lava Tube Settlement (Prelude): volcanic area, ignoring adjacent city restrictions!
                        availableLand().filter { it.isVolcanic }.map { it.id }
                    }
                    else -> {
                        // Standard city rule: cannot be placed adjacent to another city
                        availableLand().filter { h ->
                            neighborsOf(h, allHexes).none { it.isCityTile }
                        }.map { it.id }
                    }
                }
            }

            MarsTileType.LAVA_FLOWS -> {
                availableLand().filter { it.isVolcanic }.map { it.id }
            }

            MarsTileType.MINING_AREA -> {
                availableLand().filter { h ->
                    (HexBonus.STEEL in h.bonuses || HexBonus.TITANIUM in h.bonuses) &&
                        neighborsOf(h, allHexes).any { it.ownerId == playerId }
                }.map { it.id }
            }

            MarsTileType.MINING_RIGHTS -> {
                availableLand().filter { h ->
                    HexBonus.STEEL in h.bonuses || HexBonus.TITANIUM in h.bonuses
                }.map { it.id }
            }

            MarsTileType.NATURAL_PRESERVE -> {
                availableLand().filter { h ->
                    neighborsOf(h, allHexes).all { it.isEmpty }
                }.map { it.id }
            }

            MarsTileType.INDUSTRIAL_CENTER -> {
                availableLand().filter { h ->
                    neighborsOf(h, allHexes).any { it.isCityTile }
                }.map { it.id }
            }

            MarsTileType.ECOLOGICAL_ZONE -> {
                availableLand().filter { h ->
                    neighborsOf(h, allHexes).any { it.isGreeneryTile }
                }.map { it.id }
            }

            MarsTileType.COMMERCIAL_DISTRICT,
            MarsTileType.NUCLEAR_ZONE,
            MarsTileType.RESTRICTED_AREA -> {
                availableLand().map { it.id }
            }
        }
    }

    /**
     * Official Solo setup deterministic neutral city + greenery placement.
     * Places 2 neutral cities on non-adjacent land spaces (using card-cost stepping along the board)
     * and 1 neutral greenery adjacent to each neutral city (without raising oxygen or TR).
     */
    fun placeSoloNeutralTiles(
        hexes: List<MarsHexSpace>,
        seed: Long,
    ): List<MarsHexSpace> {
        val mutable = hexes.toMutableList()
        val landIndices = mutable.indices.filter {
            val h = mutable[it]
            !h.isOffBoard && !h.isOceanReserved && !h.isNoctisReserved && h.isEmpty
        }
        if (landIndices.size < 4) return hexes

        val rng = java.util.Random(seed xor 0x5010_C17BL)
        // Neutral City 1 (from northern/upper half)
        val c1Pick = landIndices[rng.nextInt(landIndices.size / 2)]
        mutable[c1Pick] = mutable[c1Pick].copy(tileType = MarsTileType.CITY, ownerId = "neutral")

        // Neutral Greenery 1 adjacent to City 1
        val g1Candidates = neighborsOf(mutable[c1Pick], mutable).filter {
            !it.isOffBoard && !it.isOceanReserved && !it.isNoctisReserved && it.isEmpty
        }
        if (g1Candidates.isNotEmpty()) {
            val g1 = g1Candidates[rng.nextInt(g1Candidates.size)]
            val g1Idx = mutable.indexOfFirst { it.id == g1.id }
            if (g1Idx >= 0) {
                mutable[g1Idx] = mutable[g1Idx].copy(tileType = MarsTileType.GREENERY, ownerId = "neutral")
            }
        }

        // Neutral City 2 (from southern/lower half, non-adjacent to City 1)
        val c2Candidates = mutable.indices.filter { idx ->
            val h = mutable[idx]
            !h.isOffBoard && !h.isOceanReserved && !h.isNoctisReserved && h.isEmpty &&
                neighborsOf(h, mutable).none { it.isCityTile }
        }
        if (c2Candidates.isNotEmpty()) {
            val lowerHalf = c2Candidates.filter { mutable[it].row >= 4 }
            val pool = if (lowerHalf.isNotEmpty()) lowerHalf else c2Candidates
            val c2Pick = pool[rng.nextInt(pool.size)]
            mutable[c2Pick] = mutable[c2Pick].copy(tileType = MarsTileType.CITY, ownerId = "neutral")

            val g2Candidates = neighborsOf(mutable[c2Pick], mutable).filter {
                !it.isOffBoard && !it.isOceanReserved && !it.isNoctisReserved && it.isEmpty
            }
            if (g2Candidates.isNotEmpty()) {
                val g2 = g2Candidates[rng.nextInt(g2Candidates.size)]
                val g2Idx = mutable.indexOfFirst { it.id == g2.id }
                if (g2Idx >= 0) {
                    mutable[g2Idx] = mutable[g2Idx].copy(tileType = MarsTileType.GREENERY, ownerId = "neutral")
                }
            }
        }

        return mutable
    }

    fun createStanfordTorusHex(ownerId: String): MarsHexSpace = MarsHexSpace(
        id = STANFORD_HEX_ID,
        q = 99,
        r = -3,
        row = -3,
        col = 2,
        name = "Stanford Torus",
        isOffBoard = true,
        tileType = MarsTileType.CITY,
        ownerId = ownerId,
    )

    fun hasCityAdjacentToOcean(allHexes: List<MarsHexSpace>): Boolean =
        allHexes.any { !it.isOffBoard && it.isCityTile && countAdjacentOceans(it, allHexes) > 0 }
}
