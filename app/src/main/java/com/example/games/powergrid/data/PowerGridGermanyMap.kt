package com.example.games.powergrid.data

import com.example.games.powergrid.model.PowerGridCity
import com.example.games.powergrid.model.PowerGridEdge
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridMapSpec
import com.example.games.powergrid.model.PowerGridRegion

/**
 * Official 42-city, 6-region Germany board (Funkenschlag / Power Grid base game).
 *
 * Data provenance:
 * - 41 cities and 69 connections with printed costs and pixel coordinates come from the open-source
 *   Power Grid Germany map XML (`Germanymap.xml`, six region colour groups). Typos in that file were
 *   corrected to the real German city names (Augsburg, Flensburg, Freiburg, Hamburg, Magdeburg,
 *   München, Nürnberg, Regensburg, Schwerin, Fulda, Düsseldorf, Köln, Münster, Lübeck,
 *   Saarbrücken, Osnabrück).
 * - The green `#55aa00` region carried only six cities; Mannheim is added as its seventh city so
 *   every region holds seven cities (42 total).
 * - Duisburg and Leipzig were isolated in the XML, Rostock and Flensburg had a single connection,
 *   and Mannheim needed connections; those 13 added edges keep all 69 XML edges and leave every
 *   city at degree >= 2 with one connected graph (82 edges in total).
 * - Coordinates are the XML layout linearly normalised into 0.06..0.94 (north at top, east at
 *   right) with small nudges so discs and name plates do not collide.
 * - The XML lists two 21-cost connections (Köln–Wiesbaden, Erfurt–Nürnberg); they are preserved
 *   exactly, so the map raises [PowerGridMapRules.maxConnectionCost] to 21. All other rules use
 *   the standard [PowerGridMapRules] defaults (50 Elektro start, 100% connection scale, no
 *   surcharges, single network, no external cities).
 *
 * Cities are listed region by region. Within each region they are ordered so the board canvas'
 * alternating above/below label rows (`index % 4 < 2` above) place each name plate in free space.
 */
object PowerGridGermanyMap {
    const val MAP_ID: String = "germany"
    const val MAX_CONNECTION_COST: Int = 21

    private const val ID_PREFIX: String = "germany_"

    private data class CitySeed(
        val key: String,
        val name: String,
        val regionIndex: Int,
        val x: Float,
        val y: Float,
    )

    // XML region colour groups mapped to the six board regions:
    // #0055ff -> North, #ff55ff -> West, #000000 -> Northeast,
    // #ffff00 -> Central, #55aa00 -> Southwest, #55aaff -> South.
    // Region anchors are the centroids of each region's seven cities.
    private val regions: List<PowerGridRegion> = listOf(
        PowerGridRegion(index = 0, nameEn = "North", nameFa = "شمال", networkId = 0, x = 0.377f, y = 0.215f),
        PowerGridRegion(index = 1, nameEn = "West", nameFa = "غرب", networkId = 0, x = 0.172f, y = 0.455f),
        PowerGridRegion(index = 2, nameEn = "Northeast", nameFa = "شمال شرق", networkId = 0, x = 0.783f, y = 0.212f),
        PowerGridRegion(index = 3, nameEn = "Central", nameFa = "مرکز", networkId = 0, x = 0.524f, y = 0.537f),
        PowerGridRegion(index = 4, nameEn = "Southwest", nameFa = "جنوب غرب", networkId = 0, x = 0.195f, y = 0.685f),
        PowerGridRegion(index = 5, nameEn = "South", nameFa = "جنوب", networkId = 0, x = 0.333f, y = 0.859f),
    )

    private val citySeeds: List<CitySeed> = listOf(
        // Region 0 — North (XML #0055ff)
        CitySeed("flensburg", "Flensburg", 0, 0.479f, 0.079f),
        CitySeed("cuxhaven", "Cuxhaven", 0, 0.353f, 0.153f),
        CitySeed("wilhelmshaven", "Wilhelmshaven", 0, 0.239f, 0.163f),
        CitySeed("kiel", "Kiel", 0, 0.464f, 0.181f),
        CitySeed("bremen", "Bremen", 0, 0.325f, 0.286f),
        CitySeed("hamburg", "Hamburg", 0, 0.441f, 0.289f),
        CitySeed("hannover", "Hannover", 0, 0.339f, 0.354f),
        // Region 1 — West (XML #ff55ff)
        CitySeed("muenster", "Münster", 1, 0.166f, 0.420f),
        CitySeed("duisburg", "Duisburg", 1, 0.065f, 0.452f),
        CitySeed("osnabrueck", "Osnabrück", 1, 0.205f, 0.310f),
        CitySeed("kassel", "Kassel", 1, 0.299f, 0.455f),
        CitySeed("essen", "Essen", 1, 0.129f, 0.491f),
        CitySeed("duesseldorf", "Düsseldorf", 1, 0.107f, 0.563f),
        CitySeed("dortmund", "Dortmund", 1, 0.230f, 0.496f),
        // Region 2 — Northeast (XML #000000)
        CitySeed("rostock", "Rostock", 2, 0.711f, 0.060f),
        CitySeed("luebeck", "Lübeck", 2, 0.600f, 0.132f),
        CitySeed("torgelow", "Torgelow", 2, 0.888f, 0.131f),
        CitySeed("schwerin", "Schwerin", 2, 0.689f, 0.190f),
        CitySeed("berlin", "Berlin", 2, 0.886f, 0.282f),
        CitySeed("frankfurt_oder", "Frankfurt/Oder", 2, 0.940f, 0.407f),
        CitySeed("magdeburg", "Magdeburg", 2, 0.767f, 0.282f),
        // Region 3 — Central (XML #ffff00)
        CitySeed("dresden", "Dresden", 3, 0.904f, 0.545f),
        CitySeed("fulda", "Fulda", 3, 0.383f, 0.584f),
        CitySeed("halle", "Halle", 3, 0.519f, 0.408f),
        CitySeed("erfurt", "Erfurt", 3, 0.434f, 0.423f),
        CitySeed("nuernberg", "Nürnberg", 3, 0.476f, 0.628f),
        CitySeed("wuerzburg", "Würzburg", 3, 0.415f, 0.680f),
        CitySeed("leipzig", "Leipzig", 3, 0.539f, 0.492f),
        // Region 4 — Southwest (XML #55aa00; Mannheim completes the seventh city)
        CitySeed("frankfurt", "Frankfurt", 4, 0.298f, 0.625f),
        CitySeed("aachen", "Aachen", 4, 0.060f, 0.646f),
        CitySeed("wiesbaden", "Wiesbaden", 4, 0.235f, 0.649f),
        CitySeed("mannheim", "Mannheim", 4, 0.295f, 0.730f),
        CitySeed("koeln", "Köln", 4, 0.152f, 0.646f),
        CitySeed("saarbruecken", "Saarbrücken", 4, 0.208f, 0.759f),
        CitySeed("trier", "Trier", 4, 0.115f, 0.741f),
        // Region 5 — South (XML #55aaff)
        CitySeed("regensburg", "Regensburg", 5, 0.420f, 0.780f),
        CitySeed("freiburg", "Freiburg", 5, 0.158f, 0.880f),
        CitySeed("passau", "Passau", 5, 0.493f, 0.782f),
        CitySeed("stuttgart", "Stuttgart", 5, 0.252f, 0.841f),
        CitySeed("augsburg", "Augsburg", 5, 0.342f, 0.889f),
        CitySeed("muenchen", "München", 5, 0.436f, 0.898f),
        CitySeed("konstanz", "Konstanz", 5, 0.228f, 0.940f),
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

    // 69 connections transcribed from Germanymap.xml with their exact printed costs (XML order),
    // followed by 13 added connections needed for connectivity, degree >= 2 and the added city.
    private val rawEdges: List<PowerGridEdge> = listOf(
        // --- Germany map XML: 69 connections ---
        edge("torgelow", "berlin", 15),
        edge("berlin", "frankfurt_oder", 6),
        edge("frankfurt_oder", "dresden", 16),
        edge("berlin", "magdeburg", 10),
        edge("magdeburg", "schwerin", 16),
        edge("schwerin", "torgelow", 19),
        edge("rostock", "schwerin", 6),
        edge("luebeck", "schwerin", 6),
        edge("flensburg", "kiel", 4),
        edge("kiel", "luebeck", 4),
        edge("kiel", "hamburg", 8),
        edge("hamburg", "luebeck", 6),
        edge("hamburg", "schwerin", 8),
        edge("cuxhaven", "hamburg", 11),
        edge("cuxhaven", "bremen", 8),
        edge("wilhelmshaven", "bremen", 11),
        edge("wilhelmshaven", "osnabrueck", 14),
        edge("osnabrueck", "bremen", 11),
        edge("bremen", "hamburg", 11),
        edge("muenster", "osnabrueck", 7),
        edge("essen", "muenster", 6),
        edge("essen", "duesseldorf", 2),
        edge("aachen", "duesseldorf", 9),
        edge("duesseldorf", "koeln", 4),
        edge("aachen", "koeln", 7),
        edge("muenster", "dortmund", 2),
        edge("essen", "dortmund", 4),
        edge("aachen", "trier", 19),
        edge("trier", "koeln", 20),
        edge("trier", "saarbruecken", 11),
        edge("trier", "wiesbaden", 18),
        edge("koeln", "wiesbaden", 21),
        edge("dortmund", "koeln", 10),
        edge("dortmund", "frankfurt", 20),
        edge("osnabrueck", "kassel", 20),
        edge("dortmund", "kassel", 18),
        edge("kassel", "fulda", 8),
        edge("frankfurt", "fulda", 8),
        edge("kassel", "frankfurt", 13),
        edge("kassel", "erfurt", 15),
        edge("fulda", "erfurt", 13),
        edge("erfurt", "halle", 6),
        edge("halle", "hamburg", 11),
        edge("hannover", "bremen", 10),
        edge("hannover", "osnabrueck", 16),
        edge("hannover", "kassel", 15),
        edge("hannover", "erfurt", 19),
        edge("wuerzburg", "fulda", 11),
        edge("frankfurt", "wuerzburg", 13),
        edge("saarbruecken", "wiesbaden", 10),
        edge("saarbruecken", "stuttgart", 17),
        edge("wiesbaden", "stuttgart", 6),
        edge("freiburg", "stuttgart", 16),
        edge("freiburg", "konstanz", 14),
        edge("stuttgart", "konstanz", 16),
        edge("stuttgart", "augsburg", 15),
        edge("konstanz", "augsburg", 17),
        edge("augsburg", "regensburg", 13),
        edge("wuerzburg", "augsburg", 18),
        edge("fulda", "augsburg", 19),
        edge("augsburg", "muenchen", 6),
        edge("regensburg", "muenchen", 10),
        edge("regensburg", "passau", 12),
        edge("muenchen", "passau", 14),
        edge("erfurt", "dresden", 19),
        edge("wuerzburg", "nuernberg", 8),
        edge("wuerzburg", "stuttgart", 12),
        edge("regensburg", "nuernberg", 12),
        edge("erfurt", "nuernberg", 21),
        // --- Added: Duisburg was isolated in the XML (3 edges) ---
        edge("duisburg", "essen", 3),
        edge("duisburg", "duesseldorf", 3),
        edge("duisburg", "muenster", 7),
        // --- Added: Leipzig was isolated in the XML (3 edges) ---
        edge("leipzig", "halle", 3),
        edge("leipzig", "erfurt", 10),
        edge("leipzig", "dresden", 10),
        // --- Added: seventh city of the Southwest region (4 edges) ---
        edge("mannheim", "wiesbaden", 6),
        edge("mannheim", "frankfurt", 6),
        edge("mannheim", "saarbruecken", 10),
        edge("mannheim", "stuttgart", 11),
        // --- Added: second connections for degree-1 Rostock and Flensburg (3 edges) ---
        edge("rostock", "luebeck", 8),
        edge("rostock", "torgelow", 12),
        edge("flensburg", "luebeck", 9),
    )

    /** Canonical edge order (start city id, then end city id), matching `PowerGridMapGraph`. */
    private val edgeList: List<PowerGridEdge> =
        rawEdges.sortedWith(compareBy<PowerGridEdge> { it.a }.thenBy { it.b })

    private val specInstance: PowerGridMapSpec = PowerGridMapSpec(
        map = PowerGridMap.GERMANY,
        regions = regions,
        cities = cityList,
        rules = PowerGridMapRules(maxConnectionCost = MAX_CONNECTION_COST),
        edges = edgeList,
    )

    /** Full 42-city, 6-region Germany board spec including its 82 authored connections. */
    fun spec(): PowerGridMapSpec = specInstance

    /** The 82 Germany board connections in canonical (a, b) order. */
    fun edges(): List<PowerGridEdge> = edgeList
}
