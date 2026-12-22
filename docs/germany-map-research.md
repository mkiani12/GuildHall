# Power Grid Germany Map — Research Notes

Companion notes for `app/src/main/java/com/example/games/powergrid/data/PowerGridGermanyMap.kt`
(`object PowerGridGermanyMap`, `PowerGridMap.GERMANY`).

## 1. Summary

| Item | Value |
| :--- | :--- |
| Cities | 42 (7 per region) |
| Regions | 6 (`North`, `West`, `Northeast`, `Central`, `Southwest`, `South`) |
| Connections | 82 (69 from the source XML + 13 added) |
| Cost range | 2–21 (exact XML costs kept; mean 11.21) |
| Cross-region connections | 27 |
| Graph | Single connected component; minimum degree 2 (max 7, Erfurt and Stuttgart) |
| Rules | `PowerGridMapRules(maxConnectionCost = 21)`; all other defaults (50 Elektro start, 100 % scale, no surcharges, single network, no external cities) |
| Coordinate space | Normalized 0.06–0.94, north at top, east at right |

## 2. Source and method

- **Primary source:** the open-source Power Grid Germany map XML (`Germanymap.xml`, 41 cities,
  69 connections, 6 region colour groups, pixel coordinates and printed connection costs). Every
  one of its 69 connections is transcribed with its exact cost.
- **Web verification:** live lookups of the Power Grid wiki/BoardGameGeek were blocked from this
  environment (HTTP 402/403), so the XML is treated as the authoritative board transcription.
- **Name corrections:** the XML contains typos for real German cities. They were corrected to the
  real names (IDs stay ASCII):

  | XML spelling | Corrected name | City ID |
  | :--- | :--- | :--- |
  | Augsbug | Augsburg | `germany_augsburg` |
  | Flensberg | Flensburg | `germany_flensburg` |
  | Freibrurg | Freiburg | `germany_freiburg` |
  | Hamberg | Hamburg | `germany_hamburg` |
  | Magdeberg | Magdeburg | `germany_magdeburg` |
  | Muchen | München | `germany_muenchen` |
  | Nurnburg | Nürnberg | `germany_nuernberg` |
  | Regensberg | Regensburg | `germany_regensburg` |
  | Shwerin | Schwerin | `germany_schwerin` |
  | Fluida | Fulda | `germany_fulda` |
  | Dusseldorf | Düsseldorf | `germany_duesseldorf` |
  | Koln | Köln | `germany_koeln` |
  | Munster | Münster | `germany_muenster` |
  | Lubeck | Lübeck | `germany_luebeck` |
  | Saarbrucken | Saarbrücken | `germany_saarbruecken` |
  | Osnabruck | Osnabrück | `germany_osnabrueck` |

  Display names: `Frankfurt-M` is shown as **Frankfurt** (Frankfurt am Main), `Frankfurt-O` as
  **Frankfurt/Oder** (14 characters, so the canvas does not truncate it), `Halle` stays **Halle**.
- **Coordinates:** the XML layout (raw `x` 125–1239, `y` −11–786) is linearly normalized on each
  axis into 0.06–0.94, preserving the XML's relative positions and its schematic spacing of the
  dense Ruhr/Rhine-Main clusters. Small nudges were then applied to remove disc/label collisions
  and to keep connection lines clear of non-endpoint cities:
  - `Frankfurt` (0.298, 0.625) and `Duisburg` (0.065, 0.452) — pulled apart from Wiesbaden / Essen.
  - `Würzburg` (0.415, 0.680), `Regensburg` (0.420, 0.780), `Leipzig` (0.539, 0.492) — clear the
    Fulda–Augsburg, Würzburg–Augsburg and Erfurt–Dresden lines.
  - `Mannheim` (0.295, 0.730) — placed in the empty Rhine-Neckar gap between Frankfurt/Wiesbaden,
    Saarbrücken and Stuttgart.
- **Region colours:** the XML only carries six colour hex values. They map to the six board
  regions as follows (English + Persian names in `PowerGridRegion.nameEn` / `nameFa`):

  | Index | XML colour | Region (EN) | Region (FA) | Cities |
  | :--- | :--- | :--- | :--- | :--- |
  | 0 | `#0055ff` | North | شمال | Bremen, Cuxhaven, Flensburg, Hamburg, Hannover, Kiel, Wilhelmshaven |
  | 1 | `#ff55ff` | West | غرب | Dortmund, Duisburg, Düsseldorf, Essen, Kassel, Münster, Osnabrück |
  | 2 | `#000000` | Northeast | شمال شرق | Berlin, Frankfurt/Oder, Lübeck, Magdeburg, Rostock, Schwerin, Torgelow |
  | 3 | `#ffff00` | Central | مرکز | Dresden, Erfurt, Fulda, Halle, Leipzig, Nürnberg, Würzburg |
  | 4 | `#55aa00` | Southwest | جنوب غرب | Aachen, Frankfurt, Köln, Mannheim, Saarbrücken, Trier, Wiesbaden |
  | 5 | `#55aaff` | South | جنوب | Augsburg, Freiburg, Konstanz, München, Passau, Regensburg, Stuttgart |

  Region anchors are the centroids of each region's seven cities:
  North (0.377, 0.215), West (0.172, 0.455), Northeast (0.783, 0.212), Central (0.524, 0.537),
  Southwest (0.195, 0.685), South (0.333, 0.859).

## 3. City roster (42)

The XML has 41 cities. Five regions have 7 cities and the green `#55aa00` (Southwest) region has
6; the base Germany board has 7 cities per region (42 total), so **Mannheim** was added as the
seventh Southwest city (a major Rhine-Neckar city sitting in the open gap between
Frankfurt/Wiesbaden, Saarbrücken and Stuttgart). Order in the source list is grouped by region and
ordered so the canvas' alternating above/below name-plate rows (`index % 4 < 2` above) do not
collide.

| City ID | Name | Region | x | y | XML name | Degree |
| :--- | :--- | :---: | :---: | :---: | :--- | :---: |
| `germany_bremen` | Bremen | 0 | 0.325 | 0.286 | Bremen | 5 |
| `germany_cuxhaven` | Cuxhaven | 0 | 0.353 | 0.153 | Cuxhaven | 2 |
| `germany_flensburg` | Flensburg | 0 | 0.479 | 0.079 | Flensberg | 2 |
| `germany_hamburg` | Hamburg | 0 | 0.441 | 0.289 | Hamberg | 6 |
| `germany_hannover` | Hannover | 0 | 0.339 | 0.354 | Hannover | 4 |
| `germany_kiel` | Kiel | 0 | 0.464 | 0.181 | Kiel | 3 |
| `germany_wilhelmshaven` | Wilhelmshaven | 0 | 0.239 | 0.163 | Wilhelmshaven | 2 |
| `germany_dortmund` | Dortmund | 1 | 0.230 | 0.496 | Dortmund | 5 |
| `germany_duisburg` | Duisburg | 1 | 0.065 | 0.452 | Duisburg | 3 |
| `germany_duesseldorf` | Düsseldorf | 1 | 0.107 | 0.563 | Dusseldorf | 4 |
| `germany_essen` | Essen | 1 | 0.129 | 0.491 | Essen | 4 |
| `germany_kassel` | Kassel | 1 | 0.299 | 0.455 | Kassel | 6 |
| `germany_muenster` | Münster | 1 | 0.166 | 0.420 | Munster | 4 |
| `germany_osnabrueck` | Osnabrück | 1 | 0.205 | 0.310 | Osnabruck | 5 |
| `germany_berlin` | Berlin | 2 | 0.886 | 0.282 | Berlin | 3 |
| `germany_frankfurt_oder` | Frankfurt/Oder | 2 | 0.940 | 0.407 | Frankfurt-O | 2 |
| `germany_luebeck` | Lübeck | 2 | 0.600 | 0.132 | Lubeck | 5 |
| `germany_magdeburg` | Magdeburg | 2 | 0.767 | 0.282 | Magdeberg | 2 |
| `germany_rostock` | Rostock | 2 | 0.711 | 0.060 | Rostock | 3 |
| `germany_schwerin` | Schwerin | 2 | 0.689 | 0.190 | Shwerin | 5 |
| `germany_torgelow` | Torgelow | 2 | 0.888 | 0.131 | Torgelow | 3 |
| `germany_dresden` | Dresden | 3 | 0.904 | 0.545 | Dresden | 3 |
| `germany_erfurt` | Erfurt | 3 | 0.434 | 0.423 | Erfurt | 7 |
| `germany_fulda` | Fulda | 3 | 0.383 | 0.584 | Fluida | 5 |
| `germany_halle` | Halle | 3 | 0.519 | 0.408 | Halle | 3 |
| `germany_leipzig` | Leipzig | 3 | 0.539 | 0.492 | Leipzig | 3 |
| `germany_nuernberg` | Nürnberg | 3 | 0.476 | 0.628 | Nurnburg | 3 |
| `germany_wuerzburg` | Würzburg | 3 | 0.415 | 0.680 | Wurzburg | 5 |
| `germany_aachen` | Aachen | 4 | 0.060 | 0.646 | Aachen | 3 |
| `germany_frankfurt` | Frankfurt | 4 | 0.298 | 0.625 | Frankfurt-M | 5 |
| `germany_koeln` | Köln | 4 | 0.152 | 0.646 | Koln | 5 |
| `germany_mannheim` | Mannheim | 4 | 0.295 | 0.730 | *(added)* | 4 |
| `germany_saarbruecken` | Saarbrücken | 4 | 0.208 | 0.759 | Saarbrucken | 4 |
| `germany_trier` | Trier | 4 | 0.115 | 0.741 | Trier | 4 |
| `germany_wiesbaden` | Wiesbaden | 4 | 0.235 | 0.649 | Wiesbaden | 5 |
| `germany_augsburg` | Augsburg | 5 | 0.342 | 0.889 | Augsbug | 6 |
| `germany_freiburg` | Freiburg | 5 | 0.158 | 0.880 | Freibrurg | 2 |
| `germany_konstanz` | Konstanz | 5 | 0.228 | 0.940 | Konstanz | 3 |
| `germany_muenchen` | München | 5 | 0.436 | 0.898 | Muchen | 3 |
| `germany_passau` | Passau | 5 | 0.493 | 0.782 | Passau | 2 |
| `germany_regensburg` | Regensburg | 5 | 0.420 | 0.780 | Regensberg | 4 |
| `germany_stuttgart` | Stuttgart | 5 | 0.252 | 0.841 | Stuttgart | 7 |

All cities have `networkId = 0` and `external = false`.

## 4. Connections (82)

### 4.1 XML transcription issues and added edges (13)

The XML graph is **not playable as-is**:

- `Duisburg` and `Leipzig` have **zero** connections (isolated vertices).
- `Rostock` and `Flensburg` have only one connection each.
- Adding `Mannheim` requires its own connections.
- The XML's 69 edges alone split the 41 cities into three components ({Duisburg}, {Leipzig}, and
  the other 39 cities).

All 69 XML connections are kept unchanged. The following 13 edges were added (costs are estimates
consistent with nearby XML costs, since no printed cost was available for them):

| Added connection | Cost | Rationale |
| :--- | :---: | :--- |
| Duisburg – Essen | 3 | Duisburg was isolated; adjacent Ruhr city (Essen–Düsseldorf is 2, Essen–Dortmund 4) |
| Duisburg – Düsseldorf | 3 | Duisburg was isolated; neighbouring Rhine city (Düsseldorf–Köln is 4) |
| Duisburg – Münster | 7 | Duisburg was isolated; third link north-west (Essen–Münster is 6) |
| Leipzig – Halle | 3 | Leipzig was isolated; Halle is ~35 km away (Erfurt–Halle is 6) |
| Leipzig – Erfurt | 10 | Leipzig was isolated; central German corridor |
| Leipzig – Dresden | 10 | Leipzig was isolated; Saxon corridor |
| Mannheim – Wiesbaden | 6 | Added city connection (~70 km) |
| Mannheim – Frankfurt | 6 | Added city connection (~70 km) |
| Mannheim – Saarbrücken | 10 | Added city connection (~120 km) |
| Mannheim – Stuttgart | 11 | Added city connection (~130 km) |
| Rostock – Lübeck | 8 | Rostock had degree 1; Baltic coastal link |
| Rostock – Torgelow | 12 | Rostock had degree 1; coastal link east |
| Flensburg – Lübeck | 9 | Flensburg had degree 1 (only Flensburg–Kiel in the XML) |

A Duisburg–Dortmund link was deliberately not added: in the XML layout Essen lies directly between
Duisburg and Dortmund, so a straight edge would pass through Essen's city disc.

### 4.2 Full edge list (canonical order, as exposed by `PowerGridGermanyMap.edges()`)

`X` marks connections whose endpoints are in different regions (`crossesRegion = true`).
`xml` rows are exact XML costs; `added` rows are the estimates listed above.

| Connection | Cost | Cross-region | Source |
| :--- | :---: | :---: | :--- |
| Aachen – Düsseldorf | 9 | X | xml |
| Aachen – Köln | 7 |  | xml |
| Aachen – Trier | 19 |  | xml |
| Augsburg – München | 6 |  | xml |
| Augsburg – Regensburg | 13 |  | xml |
| Berlin – Frankfurt/Oder | 6 |  | xml |
| Berlin – Magdeburg | 10 |  | xml |
| Bremen – Hamburg | 11 |  | xml |
| Cuxhaven – Bremen | 8 |  | xml |
| Cuxhaven – Hamburg | 11 |  | xml |
| Dortmund – Frankfurt | 20 | X | xml |
| Dortmund – Kassel | 18 |  | xml |
| Dortmund – Köln | 10 | X | xml |
| Duisburg – Düsseldorf | 3 |  | added |
| Duisburg – Essen | 3 |  | added |
| Duisburg – Münster | 7 |  | added |
| Düsseldorf – Köln | 4 | X | xml |
| Erfurt – Dresden | 19 |  | xml |
| Erfurt – Halle | 6 |  | xml |
| Erfurt – Nürnberg | 21 |  | xml |
| Essen – Dortmund | 4 |  | xml |
| Essen – Düsseldorf | 2 |  | xml |
| Essen – Münster | 6 |  | xml |
| Flensburg – Kiel | 4 |  | xml |
| Flensburg – Lübeck | 9 | X | added |
| Frankfurt – Fulda | 8 | X | xml |
| Frankfurt – Würzburg | 13 | X | xml |
| Frankfurt/Oder – Dresden | 16 | X | xml |
| Freiburg – Konstanz | 14 |  | xml |
| Freiburg – Stuttgart | 16 |  | xml |
| Fulda – Augsburg | 19 | X | xml |
| Fulda – Erfurt | 13 |  | xml |
| Halle – Hamburg | 11 | X | xml |
| Hamburg – Lübeck | 6 | X | xml |
| Hamburg – Schwerin | 8 | X | xml |
| Hannover – Bremen | 10 |  | xml |
| Hannover – Erfurt | 19 | X | xml |
| Hannover – Kassel | 15 | X | xml |
| Hannover – Osnabrück | 16 | X | xml |
| Kassel – Erfurt | 15 | X | xml |
| Kassel – Frankfurt | 13 | X | xml |
| Kassel – Fulda | 8 | X | xml |
| Kiel – Hamburg | 8 |  | xml |
| Kiel – Lübeck | 4 | X | xml |
| Konstanz – Augsburg | 17 |  | xml |
| Köln – Wiesbaden | 21 |  | xml |
| Leipzig – Dresden | 10 |  | added |
| Leipzig – Erfurt | 10 |  | added |
| Leipzig – Halle | 3 |  | added |
| Lübeck – Schwerin | 6 |  | xml |
| Magdeburg – Schwerin | 16 |  | xml |
| Mannheim – Frankfurt | 6 |  | added |
| Mannheim – Saarbrücken | 10 |  | added |
| Mannheim – Stuttgart | 11 | X | added |
| Mannheim – Wiesbaden | 6 |  | added |
| München – Passau | 14 |  | xml |
| Münster – Dortmund | 2 |  | xml |
| Münster – Osnabrück | 7 |  | xml |
| Osnabrück – Bremen | 11 | X | xml |
| Osnabrück – Kassel | 20 |  | xml |
| Regensburg – München | 10 |  | xml |
| Regensburg – Nürnberg | 12 | X | xml |
| Regensburg – Passau | 12 |  | xml |
| Rostock – Lübeck | 8 |  | added |
| Rostock – Schwerin | 6 |  | xml |
| Rostock – Torgelow | 12 |  | added |
| Saarbrücken – Stuttgart | 17 | X | xml |
| Saarbrücken – Wiesbaden | 10 |  | xml |
| Schwerin – Torgelow | 19 |  | xml |
| Stuttgart – Augsburg | 15 |  | xml |
| Stuttgart – Konstanz | 16 |  | xml |
| Torgelow – Berlin | 15 |  | xml |
| Trier – Köln | 20 |  | xml |
| Trier – Saarbrücken | 11 |  | xml |
| Trier – Wiesbaden | 18 |  | xml |
| Wiesbaden – Stuttgart | 6 | X | xml |
| Wilhelmshaven – Bremen | 11 |  | xml |
| Wilhelmshaven – Osnabrück | 14 | X | xml |
| Würzburg – Augsburg | 18 | X | xml |
| Würzburg – Fulda | 11 |  | xml |
| Würzburg – Nürnberg | 8 |  | xml |
| Würzburg – Stuttgart | 12 | X | xml |

### 4.3 Cost summary

- 82 edges total (69 XML + 13 added); 27 cross-region edges.
- Cost range 2–21, mean 11.21.
- Histogram: 2×2, 3×3, 4×4, 6×10, 7×3, 8×7, 9×2, 10×8, 11×8, 12×4, 13×4, 14×3, 15×4, 16×5,
  17×2, 18×3, 19×5, 20×3, 21×2.
- Degree distribution: min 2, max 7; degree-2 cities are Cuxhaven, Flensburg, Frankfurt/Oder,
  Freiburg, Magdeburg, Passau and Wilhelmshaven.
- Region adjacency: North ↔ West, Northeast, Central; West ↔ North, Central, Southwest;
  Northeast ↔ North, Central; Central ↔ all other regions; Southwest ↔ West, Central, South;
  South ↔ Central, Southwest.

## 5. Uncertainty and caveats

1. **XML completeness.** The source XML has 41 cities (not 42), isolated Duisburg and Leipzig,
   single-connection Rostock and Flensburg, and only six cities in the green region. It appears to
   be an incomplete or lightly edited fan transcription (generated with "PG MapDesigner"). The
   69 listed connections are kept verbatim with exact costs, but the 13 added edges (and their
   costs) are plausible reconstructions, not confirmed printed values.
2. **Added city.** Mannheim was chosen as the seventh `#55aa00` (Southwest) city. Mainz or Bonn
   would also fit the region geographically, but Mainz sits immediately next to Wiesbaden and Bonn
   next to Köln in the XML layout, leaving no clean space; Mannheim fills the empty
   Frankfurt/Wiesbaden–Saarbrücken–Stuttgart gap and has plausible links to all three.
3. **Two 21-cost connections.** The XML prints `Köln – Wiesbaden = 21` and
   `Erfurt – Nürnberg = 21`. The default `PowerGridMapRules.maxConnectionCost` of 20 would clamp
   them to 20 inside `PowerGridMapGraph`, so this map sets `maxConnectionCost = 21` and keeps the
   exact costs.
4. **Unusual XML costs kept as printed.** Several XML costs look low or high for their real-world
   distance (for example `Wiesbaden – Stuttgart = 6`, `Halle – Hamburg = 11`, `Trier – Saarbrücken
   = 11`, `Münster – Dortmund = 2`). They are kept unchanged because the XML is the authoritative
   cost source; the map's cost distribution is therefore bimodal (many 2–6 local hops and many
   11–21 long corridors) rather than strictly proportional to distance.
5. **Region names.** The XML only supplies colour hex values, not region names. The English names
   `North`, `West`, `Northeast`, `Central`, `Southwest`, `South` (with Persian `شمال`, `غرب`,
   `شمال شرق`, `مرکز`, `جنوب غرب`, `جنوب`) are descriptive labels derived from each colour group's
   geography, not verified official board names.
6. **Coordinates.** The XML layout is schematic (wider than real Germany: the XML spans ~1114 ×
   797 px). Normalizing both axes to 0.06–0.94 makes the map square on the canvas, which keeps the
   dense Ruhr/Rhine clusters legible. Five coordinates were nudged from their pure normalized
   values (Frankfurt, Duisburg, Würzburg, Regensburg, Leipzig) and Mannheim was placed by hand.
7. **Canvas label ordering.** `PowerGridBoardCanvas` chooses above/below name-plate rows from a
   city's index within its region (`index % 4 < 2` → above). The `citySeeds` order in
   `PowerGridGermanyMap.kt` is deliberately arranged for that rule; a collision check at a 600 dp
   canvas shows zero label-label overlaps (and one sub-pixel overlap at 480 dp), while tiny
   label-over-disc and cost-pill/label overlaps remain on a few dense edges (for example
   Mannheim–Wiesbaden, Duisburg–Münster, Leipzig–Halle).
8. **Integration.** `PowerGridMapSpec.edges` carries the authored edges (sorted by start then end
   city id); `PowerGridMapGraph.forMap(PowerGridMap.GERMANY)` consumes them directly once the
   catalog returns `PowerGridGermanyMap.spec()`.
