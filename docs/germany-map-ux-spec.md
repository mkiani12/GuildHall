# Power Grid — Germany Map Redesign: Visual Target & UX Spec

**Companion mockup:** [`germany-map-mockup.svg`](./germany-map-mockup.svg) · [`germany-map-mockup.png`](./germany-map-mockup.png)
**Scope:** Visual/UX target for the 42-city, 6-region Germany board (`PowerGridMap.GERMANY`) and its map viewport in the Compose workspace. No source files are changed by this document.
**Design authority:** `docs/power-grid-design.md` §1–2 (art direction, palette, motion, accessibility). All colours named below are existing tokens in `core/theme/PowerGridPalette.kt` / `games/powergrid/ui/theme/PowerGridTokens.kt`.

---

## 1. Mockup at a glance

| Item | Value |
| :--- | :--- |
| Frame | 1920 × 1200 px = **1280 × 800 dp @ 1.5 px/dp** (expanded tablet landscape, 16:10) |
| Top HUD | 54 dp tall, full width |
| Left rail (hints) | 158 dp wide — Resource Market, Your Terminal, Operating Note |
| Map viewport / sheet | 924 × 730 dp; enamel sheet 920 × 726 dp with 1.5 dp edge + brass corner brackets |
| Map field | 893 × 703 dp (1.271 : 1), inset 13 dp inside the sheet; survey grid + A–H / 1–6 ticks |
| Right rail (hints) | 158 dp wide — Plant Market (Actual / Future / deck), Players |
| Sheet overlays | Title plate (top-start), Legend (bottom-start), City Inspector (bottom-end), Zoom bar + gesture hint (top-end) |
| Live example state | Round 3 · Step 2 · Build Network · Ali (copper, seat 0) to build; **Regensburg** selected; cheapest path **Würzburg → Nuremberg → Regensburg** (8 + 12 = 20) + slot 15 = **35 Elektro** |
| Players shown | Ali (copper `#E08A3C`), Sara (teal `#3C9AA3`), Reza (red `#D94F45`), Mina (violet `#8E6CC7`); Osnabrück shared by Sara + Mina |

The board is the hero: the paper sheet is the brightest, largest object; the dispatch-table surround, HUD, and rails are darker steel hints that never compete with the map. Rails in the mockup are **hints for context only** — the shipped market/terminal components remain those specified in `power-grid-design.md` §1.4–1.6.

---

## 2. Board data contract (42 cities · 6 regions · 79 connections)

### 2.1 Regions (`regionIndex` → wash + hatch + plate)

Wash is assigned by manifest `regionIndex` via `PowerGridTokens.regionWash(index)`; identity is always **wash + 45° hatch + enamel plate** (never wash alone).

| Index | EN | DE | FA | Wash token | Hatch | Cities |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 0 | North | NORD | شمال | `RegionBlueWash` | `01` single 45° / 16 dp | 7 |
| 1 | East | OST | شرق | `RegionRustWash` | `02` dense 45° / 9 dp | 7 |
| 2 | Rhine | RHEINLAND | راین | `RegionJadeWash` | `03` bold 45° / 20 dp | 7 |
| 3 | Central | MITTE | مرکز | `RegionAmberWash` | `04` dashed 45° / 12 dp | 7 |
| 4 | West | WEST | غرب | `RegionPlumWash` | `05` cross-hatch 45° / 24 dp | 7 |
| 5 | South | SÜD | جنوب | `RegionSlateWash` | `06` double 45° / 18 dp | 7 |

Region territories in the mockup are the **Voronoi cells of the 42 city sites** (clipped to the Germany silhouette), so every city sits inside its own region and boundaries are deterministic. The app may render the same way (precompute cell polygons once per map, or ship the boundary polygons as manifest art data); boundaries draw as a 3 dp paper casing + 1 dp `MapInkMuted` line, never a thick border.

### 2.2 Cities

Coordinates follow the reference board data (`/tmp/Germanymap.xml`: 41 cities, 69 connections) in a 1280 × ~800 board space. Two reference cities had no connections (Leipzig, Duisburg) and are wired to their neighbours; **Bonn** is added as the 42nd city so every region has 7 cities. Display names use English exonyms (Cologne, Munich, Nuremberg) and are localized in the manifest (EN/FA).

Normalized `(x, y)` = position on the map canvas `0..1` (`x` → start, `y` → top; do **not** mirror in RTL). They derive from board coords by `nx = 0.0657 + 0.0007239·bx`, `ny = 0.1228 + 0.0009203·by` (the board is tilted/stretched like the printed board).

| id | Name | Region | Board x, y | Norm x, y |
| :--- | :--- | :---: | :--- | :--- |
| `flensburg` | Flensburg | 0 | 656, 6 | 0.541, 0.128 |
| `kiel` | Kiel | 0 | 637, 99 | 0.527, 0.214 |
| `cuxhaven` | Cuxhaven | 0 | 496, 73 | 0.425, 0.190 |
| `wilhelmshaven` | Wilhelmshaven | 0 | 351, 82 | 0.320, 0.198 |
| `hamburg` | Hamburg | 0 | 607, 196 | 0.505, 0.303 |
| `bremen` | Bremen | 0 | 460, 194 | 0.399, 0.301 |
| `hannover` | Hannover | 0 | 478, 255 | 0.412, 0.357 |
| `luebeck` | Lübeck | 1 | 809, 54 | 0.651, 0.172 |
| `schwerin` | Schwerin | 1 | 921, 107 | 0.732, 0.221 |
| `rostock` | Rostock | 1 | 949, −11 | 0.753, 0.113 |
| `torgelow` | Torgelow | 1 | 1173, 53 | 0.915, 0.172 |
| `berlin` | Berlin | 1 | 1171, 190 | 0.913, 0.298 |
| `frankfurt_oder` | Frankfurt (Oder) | 1 | 1239, 303 | 0.963, 0.402 |
| `magdeburg` | Magdeburg | 1 | 1020, 190 | 0.804, 0.298 |
| `aachen` | Aachen | 2 | 125, 520 | 0.156, 0.601 |
| `cologne` | Cologne | 2 | 241, 520 | 0.240, 0.601 |
| `bonn` | Bonn *(added)* | 2 | 283, 568 | 0.271, 0.646 |
| `trier` | Trier | 2 | 195, 606 | 0.207, 0.680 |
| `saarbruecken` | Saarbrücken | 2 | 312, 622 | 0.292, 0.695 |
| `wiesbaden` | Wiesbaden | 2 | 346, 522 | 0.316, 0.603 |
| `frankfurt` | Frankfurt | 2 | 409, 510 | 0.362, 0.592 |
| `erfurt` | Erfurt | 3 | 599, 318 | 0.499, 0.415 |
| `halle` | Halle | 3 | 706, 304 | 0.577, 0.403 |
| `leipzig` | Leipzig | 3 | 732, 368 | 0.596, 0.461 |
| `dresden` | Dresden | 3 | 1194, 428 | 0.930, 0.517 |
| `fulda` | Fulda | 3 | 534, 464 | 0.452, 0.550 |
| `wuerzburg` | Würzburg | 3 | 547, 545 | 0.462, 0.624 |
| `nuremberg` | Nuremberg | 3 | 651, 503 | 0.537, 0.586 |
| `muenster` | Münster | 4 | 259, 315 | 0.253, 0.413 |
| `osnabrueck` | Osnabrück | 4 | 309, 215 | 0.289, 0.321 |
| `duisburg` | Duisburg | 4 | 142, 358 | 0.168, 0.452 |
| `essen` | Essen | 4 | 212, 379 | 0.219, 0.472 |
| `duesseldorf` | Düsseldorf | 4 | 185, 445 | 0.200, 0.532 |
| `dortmund` | Dortmund | 4 | 340, 384 | 0.312, 0.476 |
| `kassel` | Kassel | 4 | 428, 347 | 0.375, 0.442 |
| `freiburg` | Freiburg | 5 | 249, 732 | 0.246, 0.796 |
| `konstanz` | Konstanz | 5 | 338, 786 | 0.310, 0.846 |
| `stuttgart` | Stuttgart | 5 | 368, 696 | 0.332, 0.763 |
| `augsburg` | Augsburg | 5 | 482, 740 | 0.415, 0.804 |
| `munich` | Munich | 5 | 601, 748 | 0.501, 0.811 |
| `regensburg` | Regensburg | 5 | 549, 631 | 0.463, 0.703 |
| `passau` | Passau | 5 | 673, 643 | 0.553, 0.715 |

### 2.3 Connections and costs (79 edges)

Reference board edges (69), in the order given by `/tmp/Germanymap.xml` (costs 2–21):

`torgelow`–`berlin` 15 · `berlin`–`frankfurt_oder` 6 · `frankfurt_oder`–`dresden` 16 · `berlin`–`magdeburg` 10 · `magdeburg`–`schwerin` 16 · `schwerin`–`torgelow` 19 · `rostock`–`schwerin` 6 · `luebeck`–`schwerin` 6 · `flensburg`–`kiel` 4 · `kiel`–`luebeck` 4 · `kiel`–`hamburg` 8 · `hamburg`–`luebeck` 6 · `hamburg`–`schwerin` 8 · `cuxhaven`–`hamburg` 11 · `cuxhaven`–`bremen` 8 · `wilhelmshaven`–`bremen` 11 · `wilhelmshaven`–`osnabrueck` 14 · `osnabrueck`–`bremen` 11 · `bremen`–`hamburg` 11 · `muenster`–`osnabrueck` 7 · `essen`–`muenster` 6 · `essen`–`duesseldorf` 2 · `aachen`–`duesseldorf` 9 · `duesseldorf`–`cologne` 4 · `aachen`–`cologne` 7 · `muenster`–`dortmund` 2 · `essen`–`dortmund` 4 · `aachen`–`trier` 19 · `trier`–`cologne` 20 · `trier`–`saarbruecken` 11 · `trier`–`wiesbaden` 18 · `cologne`–`wiesbaden` 21 · `dortmund`–`cologne` 10 · `dortmund`–`frankfurt` 20 · `osnabrueck`–`kassel` 20 · `dortmund`–`kassel` 18 · `kassel`–`fulda` 8 · `frankfurt`–`fulda` 8 · `kassel`–`frankfurt` 13 · `kassel`–`erfurt` 15 · `fulda`–`erfurt` 13 · `erfurt`–`halle` 6 · `halle`–`hamburg` 11 · `hannover`–`bremen` 10 · `hannover`–`osnabrueck` 16 · `hannover`–`kassel` 15 · `hannover`–`erfurt` 19 · `wuerzburg`–`fulda` 11 · `frankfurt`–`wuerzburg` 13 · `saarbruecken`–`wiesbaden` 10 · `saarbruecken`–`stuttgart` 17 · `wiesbaden`–`stuttgart` 6 · `freiburg`–`stuttgart` 16 · `freiburg`–`konstanz` 14 · `stuttgart`–`konstanz` 16 · `stuttgart`–`augsburg` 15 · `konstanz`–`augsburg` 17 · `augsburg`–`regensburg` 13 · `wuerzburg`–`augsburg` 18 · `fulda`–`augsburg` 19 · `augsburg`–`munich` 6 · `regensburg`–`munich` 10 · `regensburg`–`passau` 12 · `munich`–`passau` 14 · `erfurt`–`dresden` 19 · `wuerzburg`–`nuremberg` 8 · `wuerzburg`–`stuttgart` 12 · `regensburg`–`nuremberg` 12 · `erfurt`–`nuremberg` 21

Completion edges added for this redesign (marked **†** = Leipzig, **‡** = Duisburg, **★** = Bonn): `halle`–`leipzig` 4† · `leipzig`–`dresden` 9† · `leipzig`–`berlin` 12† · `leipzig`–`nuremberg` 12† · `duisburg`–`essen` 3‡ · `duisburg`–`duesseldorf` 5‡ · `duisburg`–`muenster` 8‡ · `bonn`–`cologne` 3★ · `bonn`–`wiesbaden` 6★ · `bonn`–`saarbruecken` 5★

Rules: all six regions are active at 4+ players (base rule); no special map rules. Graph must stay connected for every active-region subset (verify with a unit test).

---

## 3. Visual anatomy (what Compose should draw)

**Materials** (from `power-grid-design.md` §1.1): `BAKELITE_TABLE` surround (`DispatchTable` + one radial vignette), `ENAMEL_MAP_SHEET` (`MapPaper` + cached grain + `MapPaperEdge` hairline + brass corner brackets), `STEEL_PANEL` rails/HUD/zoom (`PanelSteel` gradients, 1 dp `BezelBrass` rim, top bevel highlight), `PORCELAIN_LUG` cities, `COPPER_BUS` edges, `PAPER_PLATE` title/legend/inspector.

| Element | Spec in mockup (dp) | Notes |
| :--- | :--- | :--- |
| Survey grid | 24 dp minor / 120 dp major, `MapGrid` @ 0.24 / 0.42 | Clipped to map field; field ticks A–H / 1–6 in `MapGrid` 8 sp mono (decorative) |
| Region wash + hatch | Wash @ 0.90 over paper, 45° hatch per §2.1 in `mix(wash, MapInk, 0.62)` @ ~0.30 | Clipped to Germany silhouette; Voronoi boundaries 3 dp `MapPaper` casing + 1 dp `MapInkMuted` |
| Country border | 1.4 dp `#33474E` + 3.4 dp paper halo; islands filled with `RegionBlueWash` | Neighbour labels 9.5 sp bold tracked `MapInkMuted` @ 0.52 outside border |
| Rivers | 4.4 dp `#8FB3BC` @ 0.22 halo + 1.8 dp `#5E909E` core; labels 9 sp italic `Playfair` `#3F7280` with paper stroke | Keep ≥ 18 dp clear of lugs; labels are collision-placed or omitted |
| Upland marks | Hand-drawn carets/ridges `#8A7457` @ 0.55–0.62, 8–11 dp wide | Alps, Black Forest, Harz, Erzgebirge, Thuringian Forest, Bavarian Forest, Eifel, Spessart |
| Sea | Soft `#6FA3B4` @ 0.10 wash + wave ticks @ 0.42; `NORTH SEA` / `BALTIC SEA` 13.5 sp italic tracked | Outside silhouette only |
| Copper bus | Casing 5 dp `MapPaper` @ 0.86 → `BusbarCopperDeep` 3.2 dp → `BusbarCopper` 1.7 dp, round caps | Trim 1 dp inside the brass bezel (`LUG_R + 1.5 px`) |
| Owned network edge | Seat `hex` halo 8.7 dp @ 0.20 → seat `dark` 3.9 dp → seat `hex` 2.3 dp → `WarmIvory` 1 dp dash (3.3 / 6.7) @ 0.62 | Only when **both** endpoints are in the same player's `cities`; drawn above base bus |
| Preview path | `SignalCyanBright` glow 12.7 dp @ 0.34 → `#1F6F86` 4.3 dp → `SignalCyan` 2.8 dp → `WarmIvory` 1.1 dp dash (4.7 / 6) @ 0.92; start ring `LUG_R + 5 dp`; head dot 3.5 dp `SignalCyanBright` + ivory ring | Drawn above owned edges, below plaques |
| Cost plaque | Pill h 16 dp, radius 4.3 dp, min w 16.7 dp, `#F8F2E3` @ ~1, 1.25 px `MapInkMuted` @ 0.62; number 11 sp bold mono `MapInk` | Lit on preview path: `#FBF5E6`, 2.4 px `SignalCyan` rim, `SignalCyanBright` halo, ink `#134B5C`. Displaced plaques (> 9 dp from edge) get a 1.1 dp `BusbarCopperDeep` tick + 1.7 dp anchor dot |
| City lug | Visual Ø 28 dp: drop shadow, optional owner ring Ø 32.5 dp (3.4 px seat `hex`), brass bezel Ø 28 dp (`BezelBrass`→`#8C672F`), porcelain Ø 23.7 dp (`Porcelain` radial, `PorcelainShadow` rim) | Invisible hit box **48 dp** (see §8) |
| Sockets | 3 wells at radius 5.6 dp (top, bottom-start, bottom-end), Ø 7.5 dp active wells; Step 1: 1 open, Step 2: 2 open, Step 3: 3 open | Empty = `PorcelainShadow` + `MapInkMuted` ring; locked = 5.7 dp dashed ring @ 0.42; next preview socket = 11.2 dp `SignalCyan` ring |
| Player plug | Ø 8.7 dp seat `dark` rim + Ø 7.6 dp seat `hex` fill + 4.4 dp ivory seat glyph (circle, square, diamond, triangle, hexagon, star) | Slot order = plug order; up to 3 plugs per city |
| City label | Pill h 18 dp, radius 4.3 dp, pad-x 5.3 dp, `#F8F2E4` @ 0.96, 1.15 px `MapInk` @ 0.26; 11 sp bold `Plus Jakarta Sans` `MapInk` | Far labels (ring ≥ 1) get a 1 dp ink leader from lug rim (`LUG_R + 2.4 dp`) to label edge with 1.5 dp dot |
| Selected label | Dark `MapInk` pill, `BezelBrassBright` 1.6 px rim, ivory text + attached `CopperBright` chip `"35 Elektro"` (10.3 sp bold mono, `#1B1408`) | Chip shows preview total (links + slot) |
| Selected city | `SignalCyanBright` halo Ø 48 dp @ 0.20, dashed Ø 40.7 dp ring @ 0.85, solid Ø 35.3 dp `SignalCyan` ring 3.2 px | Plus socket ring and head dot |
| Region plate | Paper tab h 18.7 dp, radius 4.5 dp, 18 dp wash+hatch chip + 10.3 sp bold tracked region name (`NORTH`, `EAST`, `RHINE`, `CENTRAL`, `WEST`, `SOUTH`) | Placed inside the region territory, clear of lugs/edges/labels |
| Title plate | 249 × 100 dp paper plate: overline `GUILDHALL DISPATCH SERIES · SHEET DE-01` (7 sp tracked), `GERMANY` 36.7 sp `Playfair` bold, double rule + copper bolt, `THE FEDERAL GRID · 42 CITIES · 6 REGIONS` 8.1 sp tracked, `BASE GAME` stamp, `REV. B`, 4-segment scale bar | `PAPER_PLATE` with 1.5 dp `MapInk` border + inner rule |
| Legend | 187 × 173 dp paper plate, 7 rows (lug, plug, connection+plaque, preview path, region swatch, river/ridge, selected city) | 8.3 sp bold row text; icon column 24 dp |
| Inspector | 239 × 232 dp paper card, `BezelBrass` 1.6 dp rim, header strip `MapPaperShade` + 48 dp close target | See §5 for content |
| Zoom controls | 149 × 37 dp steel pill: `−`, `1.0×` + `FIT` readout, `+`, `Fit` (frame icon + `FIT`) | `−` disabled at 1×; hint pill below: `Drag to pan · Pinch to zoom 1×–2.5× · Double-tap to fit` (7.9 sp bold `MapInk`) |
| HUD | 54 dp steel bar: Back 48 dp, `POWER GRID` 20.7 sp `Playfair` + `GERMANY · BASE GAME`, 5-lamp phase strip (active lamp `SignalAmber` + glow + amber inset cell), `STEP 2 / SLOT 15 · ROUND 3` plate, active-player chip (seat dot + `Ali / YOUR TURN`), counters `128 ELEKTRO`, `7 / 17 CITIES` + 17-segment bar, `11 CAPACITY`, 48 dp menu button | Functional labels ≥ 11 sp (15.5–16.5 px); all existing HUD contracts/test tags unchanged |

**Colour rules:** body text on paper = `MapInk` / `MapInkMuted`; saturated paper text only `BusbarCopperDeep`, `SignalAmberInk`, `SignalRedDeep`; `SignalCyan`, `SignalAmber`, `BusbarCopper`, `SignalJade` are fills/lines only. Dark surfaces use `PaperText` / `MutedSteelText`. Never rely on colour alone: seats = colour + glyph + name; fuel = colour + icon + label; regions = wash + hatch + plate.

---

## 4. Camera: zoom & pan gesture rules

| Rule | Value |
| :--- | :--- |
| Scale range | `MIN_ZOOM = 1.0f` (fit), `MAX_ZOOM = 2.5f`. Default = 1.0× centered. |
| Fit transform | `fit = min(vpW / mapW, vpH / mapH)`; at 1× the whole sheet + all 42 labels + all plaques are visible. Zoom never hides information required to play. |
| Pinch | `detectTransformGestures`; zoom about the **centroid** (keep map point under fingers fixed), combine pan from the same gesture. Scale is clamped **during** the gesture (no rubber-band overshoot; if clamped, ignore excess translation that would push content out of bounds). |
| Drag pan | Single-finger drag when `zoom > 1.0` pans; at `zoom == 1.0` pan is clamped to zero (no dead drag). One-finger drags that start on a city are taps if movement < touch slop (8 dp) and duration < 300 ms. |
| Pan clamp | Keep the map rect covering the viewport: `tx ∈ [vpW − mapW·zoom, 0]`, `ty ∈ [vpH − mapH·zoom, 0]` (0 when content smaller than viewport). Allow no more than 0 dp of empty table inside the viewport. |
| Double-tap | If `zoom < 1.6`, animate to `1.5×` (or 1.8× if `zoom ≥ 1.6`) centered on the tap point (clamped); if already `≥ 1.6`, animate back to `1.0×` fit. Duration 220 ms `FastOutSlowInEasing`; reduced motion snaps. |
| Fit button | `Fit` in zoom pill and `Fit Map` in the in-game menu animate back to `zoom = 1.0`, `tx = ty = 0` (220 ms; snap when reduced motion). Also called on map resize / rotation / locale change. |
| Zoom buttons | `+` / `−` step by ×1.25 around viewport center (160 ms), disabled at bounds; readout shows `String.format("%.1f×", zoom)` (localized digits). Haptic `blockZoomIn/Out` only for user-initiated zoom/fit; throttle ≥ 120 ms. |
| Momentum | Optional light fling (`decay`), max 600 dp/s, same clamp. Disabled in reduced motion. |
| Hit testing | Apply inverse camera matrix to the tap point, then nearest-city search with 24 dp radius (48 dp target; pick nearest within radius, tie → higher priority: selected city, own city, unowned). Plaques and labels are never tappable separately; tapping a label selects its city. |
| Text & labels | Geometry, paths, and tokens use the camera matrix. **Labels, plaques and region plates are projected to screen space and drawn at constant size** (never scaled up with zoom) so text stays ≥ 11 sp. At zoom > 1.35× the declutter budget relaxes (see §6.4). |
| Caching | Static sheet layer (paper, grid, regions, rivers, terrain, base copper bus, base plaques, base lugs) cached per `(sizePx, zoomBucket, locale, step)`; zoom buckets 1.0 / 1.25 / 1.5 / 1.75 / 2.0 / 2.25 / 2.5. Dynamic overlays (owned edges, preview path, selected halo, plugs) on separate layers. |
| Auto-pan | On selection/confirm, pan only if the target city or preview path is clipped by the viewport (260 ms, skipped if user panned in the last 2 s or reduced motion is on). Never auto-zoom above 1×. |
| Gesture arbitration | Map viewport owns pinch/double-tap; parent console/rail scrolling must not steal vertical drags inside the map (use `pointerInput` on the canvas). In portrait, dragging the console handle is separate from map pan. |

---

## 5. City selection → preview → confirm flow

**States:** `Idle → Selected(cityId) → Previewing(option) → Confirming → Built` (or `Blocked(reason)`).

1. **Tap a city (Idle → Selected).** Opens the City Inspector; selected lug gets halo + cyan ring + dark label with total chip; camera auto-pans only if clipped. Haptic `cardTap`; announce city name, region, owners, slots.
2. **Preview (automatic on select in Build phase).** Engine supplies the cheapest path from each of the viewer's networks (compiled all-pairs shortest path — never per-frame Dijkstra). The map draws the preview path (teal, §3), lights every edge plaque along it in order, rings the start city (`LUG_R + 5 dp`), rings the next open socket, and the inspector shows:
   - `CITY INSPECTOR · BUILD NETWORK` header + 48 dp close (`×`);
   - city name (`Playfair` 23 sp bold) + region chip (wash + hatch + localized region name);
   - `From Würzburg · your network` + path chips `Würzburg —8→ Nuremberg —12→ Regensburg` (last chip dark) + `Cheapest` label (tap the path chips to cycle equal-cost alternate paths; display only — engine commits canonical path);
   - cost rows `Connection · 2 links (8 + 12) = 20`, `City slot 2 of 3 · Step 2 = 15`;
   - socket strip `Slot 1 · 10` (empty) / `Slot 2 · 15` (next, cyan) / `Slot 3 · 20` (locked until Step 3);
   - `TOTAL 35 Elektro` + primary `CONFIRM BUILD · 35 Elektro` (48 dp, copper) + caption `Tap Regensburg again to confirm · Esc cancels`.
   - If the city is in the viewer's network or has no free socket, show the reason instead of Confirm (`Already in your network`, `No free socket`).
3. **Blocked preview.** If no legal build exists, draw the attempted path in `SignalRedDeep` dashed (when a graph route exists) and show the reason with icon + text: `No free socket`, `Not enough Elektro`, `No route`, `Wrong grid zone`, `Start a new network first`. Never shake the map; `tradeRejected` haptic only on an attempted confirm.
4. **Confirm (two ways, both commit once):**
   - tap **Confirm Build**, or
   - **tap the already-selected city again** (second tap = confirm; prevents accidental spending because the first tap only previews).
   On confirm: submit `BuildCity(playerId, cityId)`; engine returns `CityConnected`; overlay animates path laying (24 ms × hops, clamped 320–520 ms), plug drop (180 ms spring), network rim sweep (240 ms); cash and `cities / 17` counters tick; inspector closes; selection clears; haptic `tilePlace` + announce total cost and new city count. Reduced motion: instant state + 100 ms crossfade.
5. **Change selection.** Tapping a different city while one is selected moves selection to it (new preview). Tapping the selected city's `×`, pressing Back/Esc, or tapping empty map background cancels selection (no state change, haptic none).
6. **Outside Build phase.** Tapping a city opens a read-only inspector (owners, socket costs, slot availability, connection cost from each viewer network) without preview path or Confirm. Resources/Auction phases keep map taps inspect-only.
7. **After building.** If the player still has legal builds and the turn continues, keep the inspector closed and map idle; the next tap starts a new selection. `End Build Turn` lives in the action dock, never in the inspector.

---

## 6. Collision-free label strategy

The Germany board is dense (Ruhr/Rhine cluster: 12 cities within ~150 × 170 dp). Labels, plaques and region plates are laid out **once per `(mapId, locale, fontScaleBucket, viewportSizeBucket)`** by a deterministic solver and cached; they never jitter between frames.

### 6.1 Layers of furniture
- **Hard obstacles:** map field bounds (4 px inset), title plate, legend, inspector card, zoom bar + hint pill, region plates, all city lug discs (radius `LUG_R + 6.5 px`), other labels, cost plaques.
- **Soft obstacles (penalty only):** edges (crossing an incident edge costs less than crossing a foreign edge), rivers, leader lines crossing lugs/labels/plaques.

### 6.2 City labels
- 16 directions (E, W, N, S, diagonals, and the 8 half-diagonals) × 5 rings: adjacent (`LUG_R + 7 px`) plus 4 far rings at +20 / +40 / +60 / +82 px. 80 candidates per city.
- Ring 0 = adjacent pill (no leader). Rings 1–4 = pill + **leader line** from the lug rim (`LUG_R + 3.6 px`) to the nearest pill edge with a 1.5 dp dot; ring cost rises with distance so leaders are used only when needed (in the mockup: Cologne, Bonn, Trier, Saarbrücken, Wiesbaden, Frankfurt, Düsseldorf, Kassel, Freiburg, Konstanz, Würzburg).
- The **selected city label** is placed first and locked; it is the only two-part pill (name + copper total chip) and must not move when other labels settle.
- Solver: best-response sweeps over cities (dense cities first) followed by joint pair repair of any remaining hard conflict; deterministic seed. Acceptance gate: **zero hard overlaps** (label–label, label–plaque, label–lug, label–plate, label–chrome).

### 6.3 Cost plaques
- Candidates along each edge: `t ∈ {0.5, 0.44, 0.56, 0.38, 0.62, 0.33, 0.67, 0.28, 0.72}` × perpendicular offset `{0, ±17, ±26, ±35, ±44, ±53 px}`; keep the best 44 per edge by static cost (offset, distance from midpoint, crossings with other edges/rivers).
- A plaque displaced > 13 px from its edge gets a 1.1 dp `BusbarCopperDeep` **tick line** from the edge anchor point to the plaque border + a 1.7 dp anchor dot, so the association stays unambiguous (visible in the Ruhr/Rhine cluster for 20, 21, 10, 3, 5, 11, etc.).
- Lit plaques (preview path) keep their position but switch to the cyan rim + halo style.

### 6.4 Region plates, river and terrain labels
- Region plates (paper tab + hatch chip + name) are placed first, inside the region's Voronoi territory, preferring the point farthest from region cities, boundaries and edges (min clearance scoring); they are compact enough (≈ 60–85 × 19 dp) to fit the Rhine and West regions.
- River labels and terrain labels are optional decoration: each tries positions along the river / around the range centre and is **omitted** when no clear spot exists at 1× fit. They never block city labels, plaques or lugs.

### 6.5 Declutter & scaling rules
- **Never hide:** city names, the selected city, costs on the preview path, costs on edges incident to the selected city, socket state of owned/selected cities.
- **At 1× fit:** all 42 names and all 79 plaques are shown (as in the mockup) because the tablet landscape field is large enough. On narrower viewports (< 600 dp map width) or font scale > 130 %, non-path plaque numbers below a legibility check may collapse to dots until zoom ≥ 1.35×; they reappear on zoom or selection.
- **Zoom > 1.35×:** fewer far-ring labels are needed — re-run placement with relaxed budgets so leaders collapse back to adjacent pills where possible (single crossfade, 100 ms).
- **Font scale:** labels are measured with `TextMeasurer` at `fontScale.coerceIn(1f, 1.4f)`; beyond that keep 1.4× and surface the Accessible City List. Labels never overlap lugs or each other at 100 / 150 / 200 %.
- **RTL (Persian):** geography is **not** mirrored; only text direction, digits (`۰–۹`), and pill/leader anchoring use `LayoutDirection`. Plaques use localized digits.

---

## 7. Responsive layout — board-first hierarchy

The map is always the largest and brightest surface. Order of precedence when space shrinks: **map > inspector/preview > action dock > HUD counters > rails/markets > legend/title furniture**.

| Class | Map viewport | Sheet overlays | Surround |
| :--- | :--- | :--- | :--- |
| **Expanded ≥ 840 dp** (mockup: 1280 × 800 dp) | Center, 924 × 730 dp, sheet fills viewport with 13 dp field inset | Title plate top-start, legend bottom-start, inspector bottom-end, zoom bar + hint top-end; all inside sheet | HUD 54 dp; start rail 158 dp (Resource Market, Your Terminal, Operating Note); end rail 158 dp (Plant Market, Players); action dock in console |
| **Medium 600–839 dp** | Start 58–60 % width, full height under HUD | Title plate + zoom bar + hint stay; **legend collapses** into the in-game menu (`Rules & Map Notes`); inspector docks at bottom-end as overlay card (max 280 dp wide) or replaces rail content when open | End rail 300–340 dp hosts market/terminal + action dock; start rail hidden |
| **Compact landscape** (height < 500 dp) | Start 62 % width, full height with `displayCutoutPadding()` | Title plate shrinks to a single-line cartouche or hides at height < 380 dp; legend hidden (menu); inspector opens as end-rail sheet or floating card max 300 dp wide; zoom pill compacts to `− 1.0× + Fit` (no hint pill; hint shown once on first launch) | HUD one compact row ≤ 52 dp; end rail 320–360 dp with tabs + scroll + bottom action dock; console collapsible to give map full width |
| **Compact portrait** (width < 600 dp) | Top of workspace, ~44–48 % height (min 220 dp), full width, 16 dp sheet inset | Title plate hidden (board name lives in HUD subtitle); legend in menu; **inspector is not an overlay** — selecting a city opens the city inspector inside the Dispatch Console at half height with the map kept visible above; zoom pill vertical at end edge (48 dp buttons) + `Fit`; gesture hint shown once | HUD 56 dp; Dispatch Console bottom sheet (peek 112 dp / half / expanded) with tabs Plants / Resources / Table; sticky 72 dp action dock; board-first: console peek keeps ≥ 44 % height for map |

**Portrait inspector placement:** inspector replaces tab content in the console (half height) and the map highlights the selected city/path; a `View path` chip focuses the camera on the path. The Confirm button stays in the inspector and mirrors in the action dock when the console is collapsed.

**Board-first rules:**
- Nothing may cover the selected city, its preview path, or the inspector's target for longer than a transient banner (≤ 650 ms).
- Rails/markets never push the map below its minimum height; they scroll instead.
- Safe insets: `statusBarsPadding()` on HUD, `navigationBarsPadding()` on console/action dock, `displayCutoutPadding()` in landscape.
- Orientation/fullscreen only through `GameImmersiveFullscreenEffect` / `GameLandscapeImmersiveEffect`.

---

## 8. Accessible fallback & semantics

1. **Map semantics overlay (TalkBack):** one virtual node per city (`Role.Button`, 48 dp bounds centred on the lug, sorted by region then name), `contentDescription` = `"<City>, <Region>. <n> of 3 sockets used. Owners: <names>. Connection <cost> from <network city>; total <total> Elektro."`, `stateDescription` = `Selected / Owned by you / Reachable / Blocked: <reason>`, `onClickLabel` = `Preview build` / `Confirm build`. Live region polite for phase/turn/preview announcements; assertive for 17-city trigger and game end. Do not announce per-token updates.
2. **Accessible City List (primary non-visual path):** reachable from the HUD/menu (`Accessible Table View`, tag `power_grid_accessible_table_btn`) and offered automatically when font scale ≥ 200 % or the user enables it. Full-screen edge-to-edge dialog:
   - filter chips `All`, `Reachable`, `My cities`, region filter;
   - sorted 48 dp rows grouped by region: city name, socket pips (10/15/20 with locked state), owner glyphs, connection cost from each own network, total cost;
   - row tap = select → expands inline **inspector summary** with the same cost breakdown, path chips, slot selector, `Confirm Build` (48 dp) and `Cancel`; identical VM actions to the map;
   - header shows current cash and `cities / 17`.
3. **Targets:** every interactive element ≥ 48 × 48 dp — map cities (invisible 48 dp hit box), zoom buttons, inspector close (48 dp), Confirm (48 dp), list rows, filter chips. Visual chrome may be smaller than the target.
4. **Contrast:** body text ≥ 4.5:1, large text/icons ≥ 3:1 (e.g., `MapInk` on `MapPaper` ≈ 13:1, `MutedSteelText` on `PanelSteel` ≈ 7:1, ivory text on seat plugs ≥ 3:1 via glyph + dark rim). Disabled states use opacity + icon/label change, not colour alone.
5. **Non-colour cues:** seats = colour + glyph + name; regions = wash + hatch + plate; sockets = fill + cost label + outline; preview validity = colour + icon + text reason; path = cyan + dashes + lit plaques.
6. **Keyboard/switch:** tab order HUD → phase ribbon → action dock → console tabs → map → inspector; visible 2 dp `BezelBrassBright` focus ring; Enter/Space activate, Esc closes inspector/sheet then follows platform Back.
7. **RTL:** chrome mirrors (HUD row, rails, console, inspector text alignment, path chip order); the map itself and its city coordinates do not mirror.
8. **Content:** every visible string, region/city name, announcement and contentDescription is bilingual EN/FA via `PowerGridStrings` (`digits()`, `bidiIsolate()` around numbers in Persian).

---

## 9. Reduced motion

`motionEnabled = systemAnimatorScale != 0f && !localReduceMotion` (Reduce Motion toggle in Table Controls / menu, persisted; defaults to system behaviour).

When motion is off:
- Camera: pinch/pan remain direct manipulation; double-tap, zoom buttons and Fit **snap** (no tween, no fling, no auto-pan).
- Selection/preview: path and rings appear as a complete static drawing (no `PathMeasure` trace, no head pulse); plaques swap state instantly.
- Confirm build: no path-laying, plug drop, ripple or network sweep — state updates, 100 ms crossfade on the city label/plug only.
- Phase/step banners become static 100 ms crossfades; no lamp sweeps, no shake, no spring.
- All information still conveyed: text, icons, lit plaques, inspector values, announcements.
- Rotate/resize/backgrounding cancels animations and renders the latest authoritative state.

---

## 10. Visual QA checklist (screenshot review)

Capture at least: **1280 × 800 dp landscape** (mockup frame, 1× fit, Build preview open), **portrait 393 × 852 dp** (map + half console inspector), **compact landscape 720 × 360 dp**, **RTL Persian 1280 × 800 dp**, **font scale 200 %**, **reduced motion** (static preview). For each screenshot verify:

**Board & data**
- [ ] Exactly 42 city lugs, 6 region plates, 79 cost plaques; every cost matches §2.3 and every city sits in its own region territory.
- [ ] Six washes + six distinct 45° hatches + plates (`NORTH`, `EAST`, `RHINE`, `CENTRAL`, `WEST`, `SOUTH`); no region relies on colour alone.
- [ ] Germany silhouette, rivers (Rhine, Elbe, Danube, Weser, Main, Neckar, Moselle, Oder, Isar, Ems), sea labels and upland marks are visible and do not sit under lugs.
- [ ] Title plate shows `GERMANY`, `42 CITIES · 6 REGIONS`, `BASE GAME`; legend has all 7 rows and matches actual symbol styling.
- [ ] No clipped text anywhere: title plate footer, legend rows, inspector caption, plant-market deck row, HUD phase labels (`BUREAUCRACY` fully visible).

**Legibility & collisions (1× fit)**
- [ ] Zero label–label, label–lug, label–plaque, plaque–plaque, plaque–lug overlaps; any label further than the adjacent ring has a leader line that crosses no lug, label or plaque.
- [ ] Any plaque displaced from its edge has a visible tick + anchor dot; no plaque is ambiguous between two edges.
- [ ] City names and cost numbers render at ≥ 11 sp (16.5 px @ 1.5×) and stay readable over hatches/rivers; selected label (name + total chip) is unobstructed.
- [ ] Region plates are clear of edges and labels (Rhine and West regions especially).

**State & hierarchy**
- [ ] Selected city: cyan halo + ring, dark label + copper total chip, next socket ringed; preview path (teal glow + dashed core) starts at an owned city, lights exactly its plaques, and shows a head dot at the target.
- [ ] Owned networks use seat colours + white dash; shared city (Osnabrück) shows two plugs in socket order; locked Step-3 socket is visibly dashed.
- [ ] Inspector shows name, region chip, `From …`, path chips with edge costs, connection + slot rows, 3-slot strip, `TOTAL`, `CONFIRM BUILD` (48 dp) and caption; no overlap with the target city or board edge.
- [ ] Zoom pill shows `1.0×` with `−` disabled; hint pill legible over the sheet; HUD shows active phase lamp (`BUILD`), step, round, active player, cash, `cities / 17`, capacity, menu button.
- [ ] Map sheet is the brightest, largest object; rails/HUD are clearly secondary; no panel overflows into another (plant market vs players, console vs action dock).

**Responsive / a11y / motion**
- [ ] Portrait: map occupies ≥ 44 % height above the console; inspector lives in the console (not covering the map); action dock reachable; no horizontal clipping at 320 dp width.
- [ ] Compact landscape: map ≥ 62 % width, HUD ≤ 52 dp, rail scrolls, no bottom sheet over the map.
- [ ] RTL: chrome mirrored, Persian digits in plaques/inspector, geography not mirrored, no letter-spacing on Persian text.
- [ ] Font scale 200 %: no clipped primary copy; Accessible City List entry visible; list rows and Confirm ≥ 48 dp.
- [ ] Touch targets ≥ 48 dp (zoom buttons, city hit boxes, close, Confirm, tabs).
- [ ] Reduced motion screenshot: identical information with no in-flight animation; Fit/double-tap snap.
- [ ] No glow loops, confetti, blur effects, or idle animations on the workspace.

---

## 11. Implementation notes (Compose)

- **Single source of geometry:** city/edge/region tables above → `PowerGridMapSpec` (manifest). Precompute once: Voronoi region cells or boundary polygons, all-pairs shortest paths, label/plaque layout solution (§6) cached by `(mapId, locale, fontScaleBucket, sizePx)`.
- **Canvas layers:** `drawWithCache` static sheet (paper grain, grid, washes, hatches, rivers, terrain, base edges/plaques/lugs/labels) + dynamic overlay canvas (owned edges, preview path, selection, plugs, FX). Camera is one matrix for geometry; labels/plaques/plates are projected and drawn with cached `TextMeasurer` results at constant size.
- **Type:** `Playfair Display` (title plate, inspector city name), `Plus Jakarta Sans` bold (labels, HUD, rails), `JetBrains Mono` bold (costs, counters, step/round). All three are bundled in `res/font/` and embedded (subset) in the SVG mockup, so screenshots and mockup share the same faces.
- **Tokens only:** every colour in the mockup maps to `PowerGridPalette` / `PowerGridTokens` names in §3; `games/powergrid/**` must contain zero `Color(0x...)` literals.
- **Do not regress:** existing HUD/menu tags (`guild_match_menu_btn`, `power_grid_*`), 3 play modes, 90 s `DisconnectGraceCore`, and the other 19 maps' data paths remain untouched; this spec only reshapes the Germany map data and map viewport presentation.
