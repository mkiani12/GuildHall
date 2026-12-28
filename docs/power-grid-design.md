# Power Grid — Target Architecture & Design Spec (Aspirational Blueprint)

> **As-Built vs. Target Design Status (updated 2026-12-24):** This document is the **target architectural design specification** (including future JSON manifests under `app/src/main/resources/power_grid/manifests/`, 20 playable maps, and a 16-file test matrix). The **shipped implementation** in `com.example.games.powergrid` currently exposes the authored **Germany** map (42 cities, 6 regions, 82 links) plus 10 optional variant toggles backed by Kotlin data catalogs (`PowerGridMaps.kt`, `PowerGridGermanyMap.kt`, `PowerGridPlants.kt`) and is verified by 4 core `PowerGrid*Test.kt` suites plus `ReviewAuditRegressionTest.kt`. Unchecked items in §7 represent remaining roadmap work toward full manifest parity.

**Status:** Target design brief for GuildHall's twelfth game.
**Scope:** Target Power Grid multi-map/module roadmap across all three GuildHall play modes and platform integration.
**Engine/package:** `com.example.games.powergrid` · **Registry id:** `power_grid` · **Routes prefix:** `POWER_GRID_`
**Visual theme name:** **THE LOAD DISPATCHER'S TABLE**

### Reading and rule authority

- Read: `AGENTS.md`, `CONTRIBUTING.md`, `.claude/skills/guildhall-new-game/SKILL.md`, `.claude/skills/guildhall-ui-theme-kit/SKILL.md`.
- Inspected for platform conventions: `core/ui/GuildMenuComponents.kt`, `core/theme/*`, `core/multiplayer/DisconnectGraceCore.kt`, `core/audio/BoardHaptics.kt`, `core/audio/GuildSoundManager.kt`, `core/registry/GameCatalog.kt`, `navigation/WingspanNavGraph.kt`, `games/wingspan/*` and `games/mars/*`.
- External research was timeboxed to three rule-reference page fetches (Wikipedia and UltraBoardGames) to confirm base setup, phase order, step triggers, end trigger, and expansion themes. Official Power Grid products, maps, and logos remain the property of their publishers; this design copies no board art, card text, iconography, or logo. All map geometry is authored as original data and rendered with original Compose Canvas art.
- **Rule-data authority:** Exact numeric tables (resource refill by player count/step, expansion setup/refill deltas, slot and connection costs, map edges, module fees, card stats, Stock Companies tables, Fabled effects, etc.) are **content manifest data**, authored from the official map/module sheets, not hardcoded branches. Base values that are confirmed (50 Elektro, 0–20 payout ladder, 10/15/20 city slots, step-2 thresholds 10/7/7/6/5 for 2–6 players, step-3 market size 6, 17-city end trigger, 3/3/4/5/5 active region rule) are seeded in `BaseRulesManifest` and remain overridable only by manifest data. Tests validate manifest completeness and rule-hook coverage.

---

## 0. Decisions at a glance

1. **One deterministic engine, many manifests.** The engine knows finite `RuleKind` hooks (`MapRule` / `ModuleRule`). It never switches on `mapId == FRANCE` or `moduleId == ROBOTS`. Every map, module, and plant deck is a validated manifest compiled into a `CompiledRuleSet` at match setup.
2. **Perfect-information tabletop, hidden deck.** Cash, plants, fuel, networks, and cities are public. Only draw/retired deck order is hidden; online sync broadcasts a redacted public snapshot while the host is authoritative.
3. **Two market rails, one board.** The map is the hero; the resource market, plant rack, and player terminal are physical instruments around it. Phone portrait uses a draggable Dispatch Console; phone landscape uses a side rail; tablets use a three-pane dispatch desk.
4. **Event-driven feedback.** Every accepted engine action returns immutable `PowerGridEvent`s. UI animation, sound, haptics, and screen-reader announcements consume events; timing never lives in the engine.
5. **All animation is interruptible and skippable.** System duration scale 0 or the in-game Reduce Motion toggle collapses sequences to instant state updates, with 100 ms crossfades where useful.
6. **Platform compliance is structural.** `GuildLobbyScaffold`/`GuildMatchSettingsSheet` for lobbies; `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`)/`GuildInGameMenuSheet` for the workspace; `GuildEdgeToEdgeDialog` only; `GameImmersiveFullscreenEffect`/`GameLandscapeImmersiveEffect` only; `rememberBoardHaptics()` + `LocalSoundManager` only; `DisconnectGraceCore` only; `PlayerNameUtils.deduplicateNames` in every lobby; bilingual EN/FA with RTL at every surface.
7. **Theme centralization.** Every hex literal lives in `core/theme/PowerGridPalette.kt`. `games/powergrid/**` contains zero `Color(0x...)` values and zero game-local color literals.
8. **Scope completeness is executable.** A content test enumerates all 20 maps, all 10 modules, and the base plant decks; any missing manifest, unsupported rule kind, or blank bilingual field fails CI.
9. **Tutorial and accessibility are first-class.** A map-only drag/tap interface is never the sole way to play; an accessible table view exposes every map action as sorted, labeled 48 dp rows.

---

## 1. Art Direction, Layout, HUD, Accessibility & EN/FA RTL

### 1.1 Visual thesis — **THE LOAD DISPATCHER'S TABLE**

> A mid-century municipal grid control room laid on a dark bakelite dispatch table: an engineer's cream drafting-sheet map with six color-washed service regions and hand-inked copper busbars; anodized steel instrument panels; porcelain insulators; brass bezels; analog capacity dials; color-coded fuel stock; and warm signal lamps that light only when the grid actually does something. Not steampunk, not neon cyberpunk, not a dark dashboard — a working dispatcher's desk where paper, copper, and enamel remain readable under any light.

**Five pillars**

1. **The board is a circuit diagram you can operate.** Cities are terminal lugs with three numbered sockets; connections are copper bus traces with cost plaques; regions are service territories, not abstract colored blobs.
2. **Power plants are physical machines.** Each plant card is an equipment plate with a stamped number (also minimum bid), a capacity dial, a fuel requirement bar, storage pips, and a special-rule seal. It should read like an object you can pick up, not a generic list tile.
3. **Fuel and money are stock, not text.** Resource tokens are visible inventory in a 16-step price column; Elektro is a meter; stored fuel is pips on the player terminal. Numbers update like instruments, not confetti.
4. **Only the grid lights up.** Signal lamps, bus traces, and meter needles carry state and feedback. Decorative glow, glassmorphism, and idle animations are absent. When the victory sweep energizes a network, it is earned.
5. **Readable is the aesthetic.** 48 dp targets, 11 sp functional-text floor, 4.5:1 body contrast, non-color cues, RTL-safe layouts, and a map that yields to a city/route inspector and accessible table view instead of forcing microscopic labels.

**Materials and surface behavior**

| Material | Construction in Compose/Canvas | Used for |
| :--- | :--- | :--- |
| `BAKELITE_TABLE` | `DispatchTable` base, one soft radial vignette, no continuous animation | Workspace background, HUD shadow bed |
| `ENAMEL_MAP_SHEET` | `MapPaper` fill + low-frequency paper grain cached once per viewport bucket + 1 dp `MapPaperEdge` inset hairline | Central map sheet |
| `STEEL_PANEL` | `PanelSteel`/`PanelSteelRaised`, 1 dp bevel highlight top-start, 1 dp `PanelSteelInset` bottom shadow, `BezelBrass` 1 dp border | Instrument rails, console, market, dialogs |
| `PORCELAIN_LUG` | `Porcelain` disc, `PorcelainShadow` rim, three socket wells; filled sockets show seat plug + glyph | City nodes and slots |
| `COPPER_BUS` | `BusbarCopperDeep` base line 3 dp + `BusbarCopper` 2 dp core; energized path adds `BusbarCopperGlow` head pulse only during animation | Map edges and connection previews |
| `BRASS_BEZEL` | Flat `BezelBrass`/`BezelBrassBright`, no specular gradients | Card borders, dial rims, section rules |
| `SIGNAL_LAMP` | Faceted ring + inner lamp color + off-state `SignalOff`; always paired with an icon/text state label | Active player, step, auction high bid, warnings |
| `PAPER_PLATE` | `MapPaper` strip with ink rules and stamped number; no glossy card shine | Map title plate, plant card face, rules note |

### 1.2 Palette tokens (`core/theme/PowerGridPalette.kt`)

All tokens below are defined **only** in `com.example.core.theme.PowerGridPalette`. UI code imports named tokens; it must not call `Color(0x...)` or embed numeric ARGB values. Chrome/panels use `MaterialTheme.colorScheme` where Material semantics suffice; the physical map sheet keeps its enamel palette in both light and dark themes (dark mode dims the surrounding table and lowers the background luminance, not the paper's ink contrast).

| Token | Hex | Role |
| :--- | :--- | :--- |
| `DispatchTable` | `#101517` | Dark table field; darkest background |
| `PanelSteel` | `#1D282D` | Instrument panel body |
| `PanelSteelRaised` | `#29373E` | Raised tabs, selected market header |
| `PanelSteelInset` | `#141D21` | Inset meter wells, input troughs |
| `BezelBrass` | `#B58A47` | 1 dp instrument rim, divider hairline |
| `BezelBrassBright` | `#D9B36C` | Focus rim, active tab edge, emphasis on dark |
| `Porcelain` | `#EEF1E8` | City lugs, empty socket wells, light labels on dark |
| `PorcelainShadow` | `#CBD4CC` | Lug bevel and unoccupied socket depth |
| `MapPaper` | `#F2E8D5` | Enamel map sheet and plant card face |
| `MapPaperShade` | `#E4D7BF` | Map fold, strip headers, inset rows |
| `MapPaperEdge` | `#C9B899` | Sheet edge, hairline grid |
| `MapInk` | `#17262D` | Primary ink on paper (≈13:1 on `MapPaper`) |
| `MapInkMuted` | `#4B5B61` | Secondary copy on paper (≈6.1:1) |
| `MapGrid` | `#B9AC94` | Region boundaries, unbuilt connection underlay |
| `BusbarCopper` | `#B46A3A` | Built connection line, copper accent (decor only on paper) |
| `BusbarCopperDeep` | `#7A4527` | Copper line shadow, text-safe copper ink on paper |
| `BusbarCopperGlow` | `#E9A066` | Moving path head, energized route highlight |
| `SignalRed` | `#B63426` | Lamp/alert fill on dark; never small body text on paper |
| `SignalRedDeep` | `#7C1F18` | Error/blocked text on paper |
| `SignalAmber` | `#DE9B2E` | Caution lamp, step-change lamp |
| `SignalAmberInk` | `#855812` | Amber text on paper |
| `SignalJade` | `#1E7A5C` | Confirmed/good state on paper |
| `SignalJadeBright` | `#57C79D` | Confirmed lamp on dark |
| `SignalCyan` | `#2F879D` | Information/selected route on paper |
| `SignalCyanBright` | `#6FC3D6` | Information lamp on dark |
| `SignalOff` | `#506066` | Unlit lamp, disabled indicator |
| `PaperText` | `#F3ECDD` | Primary text on steel/dark (≈14:1 on `DispatchTable`) |
| `MutedSteelText` | `#B7C5C5` | Secondary text on steel/dark |
| `FuelCoal` | `#393530` | Coal token body |
| `FuelCoalLight` | `#6A6258` | Coal token facet/icon |
| `FuelOil` | `#223D49` | Oil token body |
| `FuelOilLight` | `#4E8090` | Oil droplet/facet |
| `FuelGarbage` | `#5E6D34` | Garbage/biogas token body |
| `FuelGarbageLight` | `#9BAA58` | Garbage/biogas facet |
| `FuelUranium` | `#9B3A2E` | Uranium token body |
| `FuelUraniumGlow` | `#F39B7C` | Uranium trefoil/facet |
| `FuelFlex` | `#8C5A2B` | Flux/flexible-fuel stamp background |
| `RegionBlueWash` | `#D8E5EC` | Region 0 wash |
| `RegionRustWash` | `#F0DFD3` | Region 1 wash |
| `RegionJadeWash` | `#D9E8DE` | Region 2 wash |
| `RegionAmberWash` | `#F2E6C8` | Region 3 wash |
| `RegionPlumWash` | `#E7DFEE` | Region 4 wash |
| `RegionSlateWash` | `#E0E5E6` | Region 5 wash |
| `SeatCobalt` | `#2E6FA3` | Seat 0 accent |
| `SeatRust` | `#B4532A` | Seat 1 accent |
| `SeatJade` | `#267A5E` | Seat 2 accent |
| `SeatOchre` | `#B9851F` | Seat 3 accent |
| `SeatPlum` | `#75458A` | Seat 4 accent |
| `SeatGraphite` | `#4D5F66` | Seat 5 accent |
| `Scrim` | `#CC0A0F11` | Modal/sheet scrim on dark workspace |

**Palette rules**

- Body copy on paper uses `MapInk` or `MapInkMuted`; `SignalRedDeep`, `SignalAmberInk`, and `BusbarCopperDeep` are the only saturated text colors on paper. `SignalRed`, `SignalAmber`, `SignalJade`, `SignalCyan`, and `BusbarCopper` are fills/lamps/lines, not small paper text.
- Fuel types always carry **color + icon + text label**: coal = lump glyph, oil = droplet, garbage = bin/leaf (or biogas leaf on Brazil), uranium = trefoil/atom, flex = two-way arrow. Seat identity always carries **color + glyph** (Cobalt circle, Rust square, Jade diamond, Ochre triangle, Plum hexagon, Graphite star) and the player name.
- Region identity always carries **wash + 45° hatch pattern + localized region plate**, not wash alone. A region's wash is assigned by manifest `regionIndex` (0–5, wrapping deterministically) rather than by name, so new maps need no code change.
- `PowerGridPalette.seatColor(index)` and `seatGlyph(index)` are the only seat mapping; lobby seats, map plugs, auction tags, and score rows use the same index.
- Chrome follows `MaterialTheme.colorScheme` in light/dark (`GuildHallTheme`). Dark mode uses `DispatchTable`/`PanelSteel`; light mode uses parchment/surface chrome from `MaterialTheme` while the map sheet remains `MapPaper`. Never apply an alpha wash to text without rechecking contrast.

### 1.3 Typography and iconography

Use the **existing bundled families** from `core/theme/Type.kt`; do not add new font binaries unless a future content task explicitly approves them.

| Role | English | Persian (RTL) | Notes |
| :--- | :--- | :--- | :--- |
| Lobby title, board plate, major headings | Playfair Display (`displayMedium`/`headlineMedium`) | Changa | `letterSpacing = 0.sp` in Persian |
| Panel titles, buttons, body, city/region names | Plus Jakarta Sans (`titleMedium`/`bodyMedium`/`labelLarge`) | Baloo Bhaijaan 2 | Minimum functional 11 sp; never scale map text below this |
| Plant number/min bid, bid amount, price, stock, meter digits, city counts | JetBrains Mono (`labelMedium`/`labelSmall`, tabular feel) | Baloo Bhaijaan 2 + localized Persian digits | Use `digits()`/`number()` helper; fixed-width containers for live counters |
| Map Canvas labels | `rememberGuildCanvasTypefaces(isPersian)` | Same | Measured with `TextMeasurer`; drawn in screen space; min 11 sp for functional labels |

- **Text floor:** no functional label below 11 sp; 10 sp is allowed only for non-essential card microcode/serial numbers. Edge-cost plaques, city names, fuel costs, city slots, and button labels stay ≥11 sp.
- **No canvas text scaling:** the map camera transforms geometry, paths, and token anchors; labels are counter-scaled/projected and drawn in screen space so zoom never creates illegible text. At low zoom, declutter labels for non-incident edges but always show costs for the selected route, reachable city previews, and in the city inspector.
- **Casing/tracking:** uppercase tracking is permitted only for short English equipment labels; never apply `uppercase()` or letter spacing to Persian text. Persian line height comes from the global typography (no clipping at 200% font scale).
- **Iconography:** original line-plus-fill glyphs in `PowerGridVisuals.kt` (Generator, Coal, Oil, Garbage/Biogas, Uranium, CitySocket, Busbar, Meter, PlantSlot, Transformer, Warehouse, Spy, Tax, Share, Fable). Material icons are used only for platform chrome (Back, Menu, Settings, Close, Chat, Sound) as in existing games. Every meaningful standalone icon gets a non-null localized `contentDescription`; decorative icons use `contentDescription = null`.

### 1.4 Board composition and tabletop anatomy

**Map sheet (center, largest object)**

- Regions: wash + hatch + a small enamel plate with localized region name and hatch key; boundaries are 1 dp `MapGrid`, never thick borders.
- Cities: porcelain lug disc (visual diameter ~26–30 dp, invisible 48 dp hit box) with:
  - localized city name plate (11 sp+, screen-space);
  - three socket wells labeled by slot index/cost (`10`, `15`, `20` Elektro; localized digits), shown filled/empty; capacity visible by step;
  - current owners' colored plugs with seat glyphs (a player may occupy at most one socket per city).
- Edges: shortest-path graph edges drawn as copper bus traces; edge cost plaque sits at edge midpoint (localized number; declared readable at 11 sp). Edges are not owned; passing through a city is allowed, so occupied cities never block a path visually or mechanically.
- Network overlay: owned cities and selected network are emphasized by a seat-colored rim; multi-network maps show a small network badge on the start city of each network.
- Build preview: selecting a reachable city draws the cheapest path from the chosen network, shows `slot + connection = total` on a stamped cost strip, and highlights socket cost; blocked reasons (no cash, no slot, no route, wrong zone) use `SignalRedDeep` text plus an icon.
- Multi-network maps: zones get a dashed boundary/zone tag (e.g., GB/IE, East/West grid); edges across zones do not exist in manifest data. New-network starts show a distinct "NEW NETWORK" stamp in the preview.
- Region power constraints (Central Europe): constrained region plates show allowed plant-type glyphs and a small "type-limited" stamp; inspector explains the rule in plain EN/FA.
- Special map rule notes: manifest `ruleBadges` render as a paper "OPERATING NOTE" strip pinned to the sheet margin (e.g., "Two resource markets", "Uranium unlocked in Step 2", "Connection cost cap 20"). Tapping opens the rule detail dialog.

**Instrument rails (outside the sheet)**

- **Resource market:** four vertical columns (Coal/Oil/Garbage/Uranium; Biogas replaces Garbage label on Brazil via alias). Coal/Oil/Garbage occupy the 1–8 price spaces (max 3 tokens per space); uranium occupies the 1–16 price scale (max 1 token per space). Each token stack is drawn as one to three physical tokens, and the cheapest occupied space in each column is marked "BUY"; its price is the number on that space. Multi-market maps (Korea) show market tabs North/South with separate columns and lock the chosen market for the player's purchase turn.
- **Plant market/rack:** equipment plates in two rows (`Actual` 4 cards, `Future` 4 cards) in steps 1–2; in step 3 a single six-card market marked "ALL AVAILABLE". Actual/as-available cards have brass rim + "AUCTION" affordance; future cards are dimmed behind a "FUTURE" sash and cannot be bid. A draw stack peeks from the rack side with count; a `Step 3` card back appears if revealed. Market sorting animates by keyed position.
- **Player terminal:** seat plate with name/avatar/seat color, cash meter (localized Elektro), `cities / 17` load bar, current power capacity gauge, plant slots (up to 4 in 2-player), aggregate fuel inventory pips (with per-plant storage capacity summary), module tokens (transformer, warehouse, spy, storage charge, fable). Networks list and end-turn affordances live here in landscape/tablet; in portrait the terminal lives in the Dispatch Console "Table" tab.
- **Auction console:** appears when auctioning; shows active plant plate, minimum bid, current high bid, bidder tag, bid history strip, quick increments (`+1`, `+5`, custom), Confirm Bid, Pass/Bid buttons ≥48 dp. On phone it appears in the Dispatch Console and as a sticky action dock.
- **Phase/step annunciator:** five-lamp phase strip (Order, Auction, Resources, Build, Bureaucracy) + step badge (`STEP 1/2/3`) + round counter; non-modal transition banner for phase/step changes.

**Plant card anatomy**

- Top-start stamp: plant number (mono) = minimum bid; module/special seal if any.
- Center: original vector power-machine silhouette (stack, turbine, hydro, solar, wind, nuclear, flux, storage, etc.) inside a blueprint frame; special module glyph.
- Capacity meter: dial/segmented arc labeled "powers N cities" with city icons; numeric localized.
- Fuel requirement bar: pictograms + count for each fuel type; hybrid shows coal/oil split; eco/fusion shows "NO FUEL"; flex/flux shows flexible glyph; storage plant shows charge gauge.
- Storage strip: capacity pips (`2 × fuel requirement`) so players can see storage at a glance.
- Owner tab in rack/terminal: seat color + player name; auctionable state ring; disabled/dim for future or unaffordable.
- Tap opens plant detail dialog (fuel/storage/special rules, EN/FA) accessible from rack even when not auctioning.

**Interaction model**

- Pinch-to-zoom and drag-to-pan within bounded scale (1× fit to 2.5×), double-tap to fit. All actions remain available at 1× fit; zoom is optional inspection, never required to read costs.
- Tap city = inspect/preview; explicit Confirm Build (or second tap on already-selected city) commits, preventing accidental spending. Tap path/route chips to cycle alternate equal-cost paths (display only; engine picks deterministic canonical shortest path).
- Map camera animates only for preview/confirm when motion enabled; reduced motion snaps. A "Fit Map" button exists in HUD/table controls.
- Every city is also available in the sorted Accessible Table View list with the same preview/confirm actions.

### 1.5 HUD hierarchy and screen anatomy

| Level | Content | Placement |
| :--- | :--- | :--- |
| L0 Navigation | Back (48 dp), phase/step/round compact telemetry, `GuildTopHudMenuButton` with canonical `testTag = "guild_match_menu_btn"` | Top HUD bar, `statusBarsPadding()` |
| L1 State ribbon | Active phase lamp strip, Step badge, Round number, active player/seat name + seat glyph, disconnection countdown/Smart Bot badge from `DisconnectGraceCore` | Directly under/within top HUD; on compact landscape compressed to one row |
| L2 Live counters | Local player's cash (Elektro), `cities / 17`, power capacity, stored-fuel summary; rivals compact strip (cities, plant count, powered last round) | Top strip on tablet/landscape; inside player terminal + "Players" tab in portrait |
| L3 Contextual action dock | Exactly the current phase's primary controls + primary CTA(s): start auction / bid; resource buy stepper + lock market + Done; build preview cost + Confirm Build + End Build Turn; production checkboxes + Confirm Production; end-game Results | Sticky bottom of console/rail; 48–56 dp controls; never covers map permanently |
| Sheets/dialogs | Market detail (mobile), plant inspector, city inspector, rivals, rules/legend, game log, module panels, settings/leave via `GuildInGameMenuSheet` | `GuildEdgeToEdgeDialog` / M3 `Dialog(usePlatformDefaultWidth = false)` / `ModalBottomSheet` from menu kit |

**Top HUD restraint:** Back + phase/step/round + one compact active-player chip + essential own cash/cities/capacity + menu button. Everything else (market detail, full rival cash/plants, full fuel inventory, log, rules) lives in the console tabs or in-game menu. Never place a language toggle in the HUD.

**Unified menu mapping**

- `GuildTopHudMenuButton(onClick = { showMenu = true })` — never override the canonical testTag.
- `GuildInGameMenuSheet`:
  - **Match Status Header:** game title "Power Grid", status label (`Round r · Step s · Phase`), mode label (`Pass & Play` / `Nearby` / `Online`), room/chat badge when online.
  - **Table Controls:** Sound toggle (global), Haptics toggle if exposed by host shell, `Fit Map`, `Accessible Table View`, `Reduce Motion` (local preference only if not already a global setting; default follows system), optional `Room Chat` with unread badge, online room code/copy where provided by shell.
  - **Game Tools:** `Rules & Map Notes`, `Plant Reference & Deck Info`, `Game Log`, `Player Networks`, `Module Controls` (when a module adds a panel), `How to Play / Tutorial`, plus module actions as `GuildMenuActionItem`.
  - **Leave Table:** uses `LeaveTableConfirmDialog` and/or `HostLeaveOrTerminateDialog` through `GuildHallNavContext` callbacks exactly like Wingspan/Mars. No dead-end rows.
- **Lobby kit (`GuildLobbyScaffold`):**
  - Header via scaffold (`GuildLobbyHeader`): title "Power Grid", subtitle, rules button, settings gear opening the same settings sheet.
  - Body max width 620 dp: primary mode/table controls (Pass & Play start/resume saved match, or Nearby host/scan/join list), one compact `GuildLobbySettingsSummaryCard` with gilded pills (`Map: USA`, `Modules: 2`, `4 Players`, `Smart Bot II`), and seat/roster card.
  - Sticky `GuildLobbyBottomBar` with `BeveledLacquerCtaButton` (Start Game / Host Table / Join Table depending on screen).
  - `GuildMatchSettingsSheet` holds **every** option (zero option removal): map pair side selector, module toggles grouped with rule notes and incompatibility explanations, module parameters, player count 2–6, seat editor (name/avatar/color, Human/Smart Bot, bot level, Robot seat when module on), Pass & Play vs Nearby voice toggle on Nearby, saved-match options, tutorial link.
  - All roster names pass through `PlayerNameUtils.deduplicateNames(...)` before match creation.

**Test-tag conventions (snake_case, primary controls)**

`power_grid_lobby_start_btn`, `power_grid_lobby_map_<id>`, `power_grid_lobby_module_<id>`, `power_grid_lobby_player_count`, `power_grid_match_workspace`, `guild_match_menu_btn` (canonical), `power_grid_phase_bar`, `power_grid_city_<cityId>`, `power_grid_city_confirm_btn`, `power_grid_slot_<n>`, `power_grid_plant_<plantId>`, `power_grid_auction_start_<plantId>`, `power_grid_bid_field`, `power_grid_bid_confirm_btn`, `power_grid_pass_btn`, `power_grid_resource_<fuel>_buy`, `power_grid_end_resources_btn`, `power_grid_end_build_btn`, `power_grid_production_confirm_btn`, `power_grid_victory_dialog`, `power_grid_reduce_motion_toggle`, `power_grid_accessible_table_btn`. Additional tags follow `power_grid_<surface>_<action>`.

### 1.6 Responsive layout: phone portrait, phone landscape, medium, expanded

Use `BoxWithConstraints`/WindowSizeClass in a single `PowerGridWorkspaceLayout`; measure with `LocalConfiguration` + `LocalDensity`; never mutate orientation outside `core/ui` helpers.

| Class | Definition | Layout |
| :--- | :--- | :--- |
| Compact portrait | width < 600 dp, height ≥ width | L0 HUD (56 dp incl. status inset) → Map viewport (~44–48% height, min 220 dp) → draggable **Dispatch Console** bottom sheet (peek 112 dp / half ~48% / expanded ~78%): tabs `Plants`, `Resources`, `Table`; phase auto-focuses relevant tab; sticky 72 dp action dock; inspector replaces tab content when a city/plant is selected. Plant cards 136–148 dp wide horizontal scroll; resource columns fit 4 across at ≥320 dp with 48 dp steppers. |
| Compact landscape | height < 500 dp and width ≥ height | `GameLandscapeImmersiveEffect`; HUD one compact row spans width; map occupies start 62% width and full remaining height with `displayCutoutPadding()`; end rail 320–360 dp contains tabs/scroll market/terminal and bottom action dock; no bottom sheet over map. Console can collapse to give map full width. |
| Medium | width 600–839 dp | Map start 58–60% width, end rail 300–340 dp; HUD full width; action dock bottom of rail; dialogs max 560 dp wide. |
| Expanded / tablet | width ≥ 840 dp | Three-pane desk: start resource rail 220–248 dp, center map weight 1, end plant/terminal rail 280–320 dp; HUD full width; action dock anchored bottom of center/end; max content width capped for windowed mode; sheets remain edge-to-edge dialogs. |

**Portrait details**

- The Dispatch Console is a custom bottom panel (not ModalBottomSheet) anchored above `navigationBarsPadding()` so the map remains visible and tappable; drag handle 48 dp target toggles peek/half/expanded. Selecting a tab or a map node expands to half/expanded; minimizing returns to map.
- In Build phase, tapping a city opens the city inspector at half height with `Connect cost from each network`, `Slot cost`, `Total`, Confirm button, and a "View path" focus that keeps the map visible above.
- In Auction phase, the Plants tab shows the market; starting/bidding shows the auction console as a pinned dock; bidding controls remain reachable while the console peeks.
- In Resources, the Resources tab shows market columns and buy steppers; choosing a column opens plant-storage capacity hints and the batch stepper; confirm ends the player's turn when done.
- Market/market tabs remain reachable even during opponent turns (read-only state / disabled actions clearly marked).
- Font scale 200%: tabs become horizontally scrollable chips; action dock scrolls vertically within max 40% height; panels never clip labels.

**Landscape details**

- Use `GameLandscapeImmersiveEffect`; HUD height ≤ 52 dp; keep all 48 dp touch targets even if visual chrome is 36 dp via `minimumInteractiveComponentSize`.
- Map viewport must remain ≥ 300 dp wide on small landscape devices; rail scrolls vertically; bottom action dock always visible for the active player's phase.
- No vertical phone-stack layout in landscape; test 640×360 dp, 720×360 dp, 800×400 dp, 915×412 dp.

**Window insets:** top HUD uses `statusBarsPadding()`; console/rail/action dock uses `navigationBarsPadding()`; landscape uses `displayCutoutPadding()`; `Scaffold` contentWindowInsets zero only when children explicitly apply insets. Sheets/dialogs use `GuildEdgeToEdgeDialog` or M3 dialog with `usePlatformDefaultWidth = false` and nav-bar-safe padding. Test across insets/notches and cutouts.

### 1.7 Accessibility contract

- **Targets:** every clickable/focusable control has a hit area ≥ 48×48 dp, including map cities, slots, chips, steppers, card affordances, tabs, close buttons. Visual city disc may be smaller; hit target and semantics bounds are 48 dp. Do not shrink `IconButton` below 48 dp; use `minimumInteractiveComponentSize()` as the menu kit does.
- **Contrast:** body text ≥ 4.5:1; large text/icons ≥ 3:1; lamp state always has text/icon. Use palette rules in §1.2. Disabled controls must still be distinguishable without relying on contrast alone.
- **Not color-only:** fuel = color + icon + label; seats = color + glyph + name; regions = wash + hatch + plate; socket state = fill + numeral/cost + outline; path validity = color + icon + text reason; turn state = lamp + "Your turn"/name.
- **Text scaling / reflow:** use `sp` from `MaterialTheme.typography`; test 100%, 150%, 200% font scale; no clipped primary copy; console/rail/action dock scroll; Canvas labels projected at current density and drawn at ≥ 11 sp scaled by font scale (clamped so labels do not overlap tokens; at extreme scales the Accessible Table View is offered by the HUD/menu).
- **Screen reader / TalkBack:** custom semantics on map overlay for each city (`Role.Button`, contentDescription = "City, Region, slots, owner, connection cost from selected network", `stateDescription`, onClickLabel), selected/unselected, `liveRegion = Polite` for phase/auction updates, assertive for game end; do not spam announcements per token. Plant cards have combined semantics with number/capacity/fuel/ownership. Dialog focus is trapped and restored. Provide `Accessible Table View`: sorted city list, filter by reachable/owned; player/plant/resource lists with same actions and 48 dp buttons; auction/resource/build/bureaucracy controls mirrored. This is the primary non-visual interaction path.
- **Focus/keyboard:** hardware keyboard/switch access tab order = HUD → phase ribbon → action dock → console tabs → map/list; visible 2 dp `BezelBrassBright`/focus ring; Enter/Space activate; Escape/Back closes topmost sheet/dialog then opens leave flow only per platform BackHandler.
- **Haptics/audio:** all cues through `rememberBoardHaptics()` and `LocalSoundManager`/`GuildSoundManager`; respect global Sound/Haptics toggles. Never vibrate directly. Audio never carries sole meaning; captions/text state mirror cues.
- **Motion:** honor system animation scale and Reduce Motion toggle (§2.4); respect touch exploration without gesture-only actions.
- **Localization/a11y copy:** all `contentDescription`, state labels, errors, rules notes, and tutorial steps are bilingual through `PowerGridStrings`; no hardcoded visible English in composables.

### 1.8 Bilingual EN/FA (RTL) contract

**Strings architecture**

- `PowerGridStrings(isPersian)` follows the Wingspan pattern: `t(en, fa)`, `digits(value)` (Persian digits ۰–۹), `number()`, `currency()` ("Elektro" / "الکترو"), `cities()`, `vp()`-style helpers, `phase()`, `step()`, `fuel()`, `plantName()`, `cityName()`, `regionName()`, `mapName()`, `moduleName()`, `ruleSummary()`, `error()`.
- Engine state stores structured log events: `LogEntry(id, round, actorId, templateKey, args, tone)`. UI localizes via `PowerGridStrings`; engine never emits only-English or only-Persian strings. Args use ids/numbers, localized at render; names resolve from the active content registry.
- Every manifest field has required `titleEn` and `titleFa` on maps, regions, cities, modules, rule notes, plants, seats/robots, and tutorial content. A missing/blank bilingual field fails `PowerGridContentManifestTest`. Map city names are manifest data (localized transliteration or Persian name), not invented in composables.
- Mixed-direction strings use bidi isolation around Latin/code tokens: e.g., `\u2066electro\u2069`/plant codes inside Persian sentences via helper `bidiIsolate()`. Currency amounts use localized digits with isolate; e.g., `+۱۲ الکترو`.
- All visible strings, accessibility labels, dialogs, errors, and tutorial copy exist in both languages; no string resource duplicates outside `PowerGridStrings`/`PowerGridRuleStrings` unless a platform component requires it. No language switch inside Power Grid flows (global 1-tap switcher remains on Home/Settings only).

**RTL layout**

- `GuildHallTheme(isPersian)` sets `LocalLayoutDirection = Rtl`; chrome mirrors automatically: back arrow uses `AutoMirrored`, HUD row reverses, console rail moves to the logical end (left in RTL), start/end paddings use `start`/`end`, tabs/cards row order mirrors, drawer drag semantics follow direction, currency/amount text stays isolated.
- **Do not mirror geography.** Map geometry, city coordinates, edge paths, and the map sheet's physical origin remain as authored; only UI callouts/labels anchor using start/end and collision avoidance. The compass is not shown; no aspect of game rules depends on left/right. Region plate placement may flip around its anchor to avoid overlap.
- Plant card layout mirrors (number stamp at top-start, owner tab at bottom-end) while number/capacity readouts keep LTR digits via `digits()`. Bid slider/stepper semantics respect RTL direction; typing/selecting a numeric bid uses localized display with a normalized integer stored in state/action.
- Resource columns mirror their group order (Coal → Oil → Garbage → Uranium in LTR; reversed logical order in RTL) while column internals (price 1→16 vertical) remain vertical. Price scale numbers stay in their numeric order.
- Canvas labels: pass `textDirection`/`LayoutDirection` from `LocalLayoutDirection` to `TextMeasurer`; keep city labels centered; edge plaques centered. Edge-cost plaque and inspector copy use Persian digits. Test RTL with long city names (e.g., "Baden-Württemberg", Persian equivalents) and 200% font.
- Robolectric/Compose tests set RTL locale and assert mirrored bounds/nav order, Persian digits, non-blank FA strings, and zero letter spacing in Persian typography.

### 1.9 GuildHall platform compliance mapping

| Contract | Power Grid implementation |
| :--- | :--- |
| All 3 play modes | `GuildPlayMode.PASS_AND_PLAY`, `NEARBY_LOCAL` (Wi-Fi/Bluetooth via `NearbyConnectionsManager`, scoped `power_grid`), `ONLINE` (Firestore via `FirestoreOnlineRepository`, Google Sign-In only). Lobby offers all three. |
| Lobby kit | `GuildLobbyScaffold`, `GuildLobbyHeader` via scaffold, `GuildLobbySettingsSummaryCard`, `GuildLobbyBottomBar`/`BeveledLacquerCtaButton`, `GuildMatchSettingsSheet` for all rules/modules/seats/bots/voice. Zero option removal. |
| In-game menu | `GuildTopHudMenuButton` with canonical `testTag = "guild_match_menu_btn"`, `GuildInGameMenuSheet`, `LeaveTableConfirmDialog`, `HostLeaveOrTerminateDialog`, `GuildHallNavContext` route callbacks. |
| Dialogs | Only `GuildEdgeToEdgeDialog` or themed M3 `Dialog(usePlatformDefaultWidth = false)`; zero raw `AlertDialog(` in `games/`. |
| Orientation/fullscreen | `GameImmersiveFullscreenEffect()` for portrait/default workspace and `GameLandscapeImmersiveEffect()` for landscape mode; never assign `requestedOrientation` or duplicate `findActivity()`. |
| Theme | All hex colors in `core/theme/PowerGridPalette.kt`; zero `Color(0x...)` outside `core/theme`; chrome via `MaterialTheme.colorScheme`; no separate app theme. |
| Disconnect grace | `PowerGridDisconnectSupport` delegates timing/expiry to `DisconnectGraceCore`; 90 s grace, Smart Bot takeover, human reclaim; details §4.15. |
| Roster naming | `PlayerNameUtils.deduplicateNames` applied to Pass & Play, Nearby, and Online rosters before match creation. |
| Achievements | Five game-tagged IDs added to `core/achievements/AchievementTracker.kt` (e.g., `POWER_GRID_FIRST_GRID`, `POWER_GRID_SEVENTEEN`, `POWER_GRID_BLACKOUT_FREE`, `POWER_GRID_MODULE_MASTER`, `POWER_GRID_FULL_TABLE`) with evaluators receiving match completion stats. |
| Firestore/auth | Add `power_grid` to `isValidGameId(gameId)` in `firestore.rules`, `firebase-blueprint.json`, and `firestore.test.js`; no anonymous auth. |
| No cross-game imports | `games/powergrid/**` imports only `com.example.core.*` and JDK/Kotlin/Android/Compose/Moshi. |
| Audio/haptics | `LocalSoundManager`/`GuildSoundManager` and `rememberBoardHaptics()` only; existing `BoardSfx` cues mapped in §2. |
| No dead ends / no hardcoded mock AI | Every menu row and button has an action; bot AI is deterministic and state-driven. |

---

## 2. Motion, Feedback & Sensory Plan

### 2.1 Architecture: engine events → presentation cues

- `PowerGridEngine.applyAction(state, action)` returns:
  ```kotlin
  data class EngineResult(
      val ok: Boolean,
      val state: PowerGridMatchState,
      val events: List<PowerGridEvent> = emptyList(),
      val error: PowerGridError? = null,
  )
  ```
  An invalid action returns `ok = false`, the identical `state`, no events, and a typed `error`; it never increments `actionCounter`, changes `revision`, or consumes randomness. An accepted action increments `actionCounter`/`revision` once and emits ordered events with monotonic `seq`.
- `PowerGridEvent` is immutable and data-only, e.g. `AuctionOpened`, `BidPlaced(bidderId, amount, previousBid)`, `BidPassed(playerId)`, `AuctionWon(winnerId, plantId, price)`, `PlantDiscarded`, `MarketRefilled`, `MarketPurged`, `ResourceBought(playerId, fuel, qty, unitPrices, totalCost)`, `ResourceMarketRefilled`, `CityConnected(playerId, cityId, networkId, pathCityIds, pathEdgeCosts, slotCost, sourceCityId, isNewNetwork)`, `HousePlaced`, `TransformerPlaced`, `StepChanged(from, to, source)`, `BureaucracyProduction(playerId, plantActivations, poweredCities, payout, fuelConsumed)`, `PlayerOrderChanged`, `EndTriggered`, `GameOver(results)`, `TaxCollected`, `EspionageUsed`, `FableTriggered`, `StockSharesTraded`, etc.
- `PowerGridFxController` (UI-only) consumes `EngineResult.events` plus the authoritative state and produces `PowerGridFxFrame` cues. Engine code has no timers, `delay`, Compose types, sound players, or animation state.
- **Authoritative state first:** input is applied immediately in the engine; controls enable/disable only from engine legality (not from cosmetic animation). A non-blocking FX overlay animates cues over the latest state. If a new event frame arrives before a cosmetic cue finishes, stale purely-visual cues are dropped and the overlay rebases to the latest snapshot; rules-critical dialogs (discard plant, production confirmation, final result) are owned by the engine state and cannot be skipped by animation.
- **Fast-forward/skip:** tapping the workspace during a cosmetic sequence, pressing the `Skip` chip, rotating/recreating the screen, or entering reduced-motion mode jumps presentation to the current state. A partially played online frame is never required for legality. FX queue is cleared on `ON_STOP` and reconstructed from current state.
- **Announcements:** `PowerGridAnnouncements` exposes a single `liveAnnouncement` state (polite for bids/phases/connections/payouts; assertive for "17 cities — final round" and game result). Announcements are synthesized from events, deduplicated/aggregated (e.g., "Ali bought 3 coal for 6 Elektro"), and localized in EN/FA. Visual text/state mirrors every cue.
- **Sound/haptics:** only through `rememberBoardHaptics()` and `LocalSoundManager`/`GuildSoundManager`. Use existing `BoardHaptics` methods and their bundled `BoardSfx`; do not create game-local `MediaPlayer`/`ToneGenerator`/`Vibrator` calls. Cue mapping below reuses the global toggles and existing assets; no new audio assets are required for v1.

| BoardHaptics method | Bundled sound | Power Grid semantic use |
| :--- | :--- | :--- |
| `cardTap()` | button click | Select plant/city/tab, confirm menu action, pass, minor lamp |
| `sliderTick()` | slider tick | Bid increment, quantity stepper, path preview selection |
| `tilePlace()` | mahjong/tile placement | Place house plug, plant settles, resource batch arrives, transformer/warehouse token |
| `tradeAccepted()` | cash register win | Win auction/pay, resource purchase, player powered payout |
| `tradeRejected()` | woodblock decline | Invalid action/bid/build, blocked connection, insufficient fuel |
| `milestoneConfirm()` | fanfare | Step 2/3 transition, 17-city trigger, victory reveal |
| `blockZoomIn()` / `blockZoomOut()` | zoom chimes | Pinch/double-tap map zoom/reset only (user-initiated) |

Guardrails: one haptic per accepted user action or per player production, never per individual token in a large batch; auction bid ticks are throttled to ≥60 ms; sound/haptic toggles are respected independently of animation.

### 2.2 Sequence choreography

Durations are motion-enabled defaults (`T = 1.0`); token values live in `PowerGridMotionSpec`. Easing defaults: `FastOutSlowInEasing` for positional moves, `LinearOutSlowInEasing` for reveal/draw, spring `dampingRatio = 0.80f`, `stiffness = 480f` for physical settle. Nothing overshoots more than 2%; no confetti, screen shake, glow loops, or idle animations.

#### A. Auction: start, bid, outbid, pass, win

1. **Open auction (starter selects plant):** selected plant plate lifts (`translationY −2.dp`, `scale 1.02`) with a brass focus rim in **140 ms**; auction console slides up in the dock/rail in **180 ms**; optional gentle camera nudge skipped if the plant rack is already visible. Haptic: `cardTap`. Announce: "Ali auctions plant 14 at minimum bid 14."
2. **Bid placed:** new bid stamp (seat color + glyph + name + localized amount) drops onto the high-bid plaque with `scale 0.92→1`, `alpha 0→1` in **160 ms**; previous high-bid tag slides into the bid history strip in **140 ms** and dims to 65%; amount digits change with a 1-frame crossfade. Haptic: `sliderTick` for quick-step adjustment, `cardTap` for committed bid. Announce: "Sara bids 17."
3. **Outbid:** the previous bidder's chip moves to the "OUTBID / still active" secondary row; no negative shake. **120 ms** slide/fade.
4. **Pass in current auction:** bidder's tag slides to the pass rail with `alpha 0.55`; paddle/lamp turns off in **140 ms**; `cardTap`. Passing to start an auction marks the player "PASSED — NO PLANT THIS ROUND" with a persistent muted stamp.
5. **Winning bid:** final bid stamp clamps with a 1-frame brass outline pulse (**140 ms**); cash meter ticks down over **220 ms**; then the plant purchase sequence (B) runs. Haptic: `tradeAccepted` on award (combined with tile settle, not doubled).
6. **Invalid bid / illegal start:** inline error strip slides in **140 ms** (`SignalRedDeep` + icon + text); the bid field shakes horizontally ±2 dp twice (**120 ms total**) only when motion enabled. Haptic: `tradeRejected`. Reduced motion: no shake, 2-frame outline highlight + text.
7. **No plant sold this round:** lowest actual plant slides to the discard tray, gets a "RETIRED" stamp (**200 ms**); replacement slides from deck and market re-sorts (**220 ms**). In step 3, this is handled inside the Step 3 entry sequence.
8. **Last eligible player:** console shows a "MINIMUM BID WINS" stamped chip; winning plant can be taken at minimum bid with the normal award sequence. No fake bidding animation.

#### B. Plant purchase, market re-sort, discard, step-card draw

1. **Award flight:** a ghost plant plate flies from the rack to the buyer's plant slot using a full-screen overlay and `graphicsLayer` translation/scale/alpha (`320 ms`, `FastOutSlowInEasing`, slight rotation −2°→0); destination slot gets a 1-frame `BezelBrassBright` rim. Underlying state already shows ownership; the ghost is purely presentational and removed on skip/rebase.
2. **Settle:** ghost lands, slot plug seats with spring (**120 ms**); capacity dial briefly lights to its output segments (**160 ms**); haptic `tilePlace`. Cash meter decrement rolls over **220 ms**.
3. **Market re-sort:** remaining cards move to new sorted positions using keyed `animateItem`/`Animatable` translation (**220 ms**, `FastOutSlowInEasing`); actual/future row boundary line shifts in **160 ms**.
4. **Refill:** a face-down card back slides from the draw stack into the highest future slot (**140 ms**), flips via horizontal scaleX `1→0→1` plus face crossfade (**180 ms**; no 3D rotation), edge-cost/plant content fades in **80 ms**. If the card is the Step 3 card, skip the flip and run the Step 3 entry sequence immediately after the card back lands.
5. **Fourth-plant discard:** if the buyer exceeds the plant limit (3 normally, 4 for 2 players), dim scrim prepares **100 ms**; `Choose plant to discard` edge-to-edge dialog lists owned plants with capacity/fuel/storage; choosing one slides the card to the supply tray **220 ms**, returns overflow fuel tokens to supply with a 160 ms fade/rise, then resumes market re-sort. Player cannot take other actions until resolved.
6. **Market purge (city count threshold):** eligible plant gets a "RETIRED" stamp and slides off the rack (**200 ms**); replacement/refill animates as above. Cascade purges play in **120 ms** steps capped at three visual iterations; remainder resolves instantly.

#### C. Resource purchases and refills

1. **Stepper/preview:** `- / + / Max safe` steppers (48 dp) update a local preview of marginal cost by walking the price ladder (no state mutation). Every step: `sliderTick` throttled; cost preview digits update with no layout shift; if storage/cash would be exceeded, the button is disabled and inline reason text appears.
2. **Confirm purchase (atomic engine batch):** state applies `BuyResource` in one action; overlay animates up to 6 token discs flying from the cheapest price cell(s) to the buyer's fuel/warehouse pips (**220–260 ms**, arc path via quadratic Bezier, staggered 30 ms, `graphicsLayer`); batches >6 tokens use a single stack pulse with `×N` counter instead of N discs. Haptic: `tilePlace` once per batch, `tradeAccepted` tone only for purchases ≥10 Elektro? Keep simple: `tilePlace` per confirmed batch; no sound stacking.
3. **Price column update:** removed tokens reveal the next occupied price cell; the "BUY" marker and price label slide down one step (**160 ms**, `FastOutSlowInEasing`). Cash meter decrement ticks **180–240 ms** (proportional to digit changes, capped 240 ms). Column headers stay fixed.
4. **Korea two-market choice:** choosing a market crossfades the other market out and selected in (**160 ms**) and shows a lock chip "Market locked for this turn"; no swap after first purchase. Reduced motion: 80 ms opacity swap.
5. **Bureaucracy resupply:** a supply hopper at the top of the market drops tokens into the highest-numbered spaces first. Each drop is a small vertical fall + settle (**160–220 ms**), with at most 8 token drops animated per fuel per pulse and the rest aggregated. Price marker shifts to the new highest occupied cell; shortage is stamped "SUPPLY SHORT". Haptic: soft `tilePlace` once per refill phase, not per token. Announce: "Resource market replenished for 4 players, Step 2."
6. **Move/transfer to warehouse (if enabled):** token slides between plant storage pips and warehouse box **200 ms**; no price change.

#### D. City connection path drawing, houses, networks

1. **Path preview (no state change):** selecting a reachable city traces the cheapest path from the selected/nearest own network city to the target in **140 ms** (LinearOutSlowInEasing) using `PathMeasure` segment drawing; base copper line is faint; a bright head dot follows the path. Edge cost plaques light in path order; city inspector cost strip stamps in **140 ms**. Cost = `connectionPathCost (capped if rule) + nextSlotCost`. Haptic: `sliderTick` once; no cash change.
2. **Blocked preview (no legal build):** draw the path attempt in `SignalRedDeep` dashed line (if a graph route exists) and show a short reason stamp ("No free socket", "Not enough Elektro", "Wrong grid zone", "City already in your network"). Slide-in **140 ms**; no map shake. Haptic: `tradeRejected` only on attempted confirm, not on hover/selection.
3. **Confirm build:** engine returns a `CityConnected` event with canonical `pathCityIds` and `pathEdgeCosts`. Overlay animates the committed path as a copper trace being laid:
   - `durationMs = (24 * hopCount).coerceIn(320, 520)` ms with `LinearOutSlowInEasing`;
   - edge segments draw in sequence with a glow head (`graphicsLayer`/Canvas path measure); edge plaques flash `BezelBrassBright` as traversed;
   - camera pans only if target is outside viewport or selected route is clipped (**260 ms** ease; skipped if user recently panned or reduced motion).
4. **House placement:** at path end, the porcelain socket rings (`scale 0.9→1`, **120 ms**); seat-colored plug drops from 12 dp above into the socket with spring settle (**180 ms**, damping 0.8, stiffness 500); a short ring ripple expands **160 ms**; scoring rail `cities/17` ticks and pulses (**180 ms**). Haptic: `tilePlace` at plug seat; do not also fire `cardTap`.
5. **Network reinforcement:** after seat, a network rim sweep runs from source city to new city (**240 ms**, `SignalCyan`/seat color mix); old network rim persists; total city count updates. Announce: "Sara connects Lyon; connection 4 plus slot 10 = 14 Elektro; 8 cities."
6. **New network / multi-zone start:** zone boundary highlight pulses **220 ms**; "NEW NETWORK" brass stamp lands **160 ms**; start city socket fills; no path tracing because there is no existing city in that network. If a second-network surcharge applies, cost strip shows `Start slot + surcharge`.
7. **Transformer station / module token:** token drops onto city relay ring **200 ms**; a persistent relay glyph appears; it does not count as a house/city and the city inspector labels it "Transformer relay". Network eligibility path preview uses relay nodes through the engine's graph; UI shows "relay" badge.
8. **Rejected confirm:** inline error strip slides **140 ms**; no state change; haptic `tradeRejected`.

#### E. Bureaucracy payout pulses

1. **Player production sequence:** in `turnOrder`, for each player's confirmed `ProduceElectricity` event:
   - plant machines "spin up": each activated plant's capacity segments light sequentially (**55 ms** per segment, capped at 9 segments then remaining fade together); fuel pips consumed shrink/fade and a small exhaust/ash puff moves toward the supply hopper (**160 ms**);
   - city nodes in the player's network ripple in deterministic city order (manifest city order, then path order) with a small lamp pulse; up to 12 nodes animated at **55 ms** stagger, then aggregate; no camera motion;
   - payout stamp `+N Elektro` rises above the cash meter **320 ms** with alpha fade; cash meter rolls up over **320 ms**; powered-last-round lamp lights; if region constraint was active, inspector/terminal shows a small "type-constrained" breakdown chip;
   - haptic: `tradeAccepted` once per player (lower volume via existing call only if platform method supports it; otherwise standard); sound follows `rememberBoardHaptics`; reduced motion shows all values immediately with 100 ms crossfade.
   - Announce: "Ali powered 11 cities and earned 112 Elektro."
2. **Pacing:** 2–4 players: 180 ms entry stagger; 5–6 players: 100 ms stagger; tapping the overlay skips to totals. Total sequence is capped at 1.6 s before showing the refill regardless of player count.
3. **Market refresh:** after resupply animation, the market-update event animates: steps 1–2 retire highest future card face down to the retired stack (**200 ms**) and draw/refill (**220 ms**); step 3 retires the lowest available plant (**200 ms**) and refills; if deck empty, rack shrinks with a "DECK EMPTY" plate.
4. **Step 3 card drawn during bureaucracy:** do not show a generic refill; run the Step 3 entry sequence (F) after the market update, with the note that current-round resupply used Step 2 and Step 3 begins next round.

#### F. Phase and step transitions

1. **Phase transition (every phase):** HUD phase strip advances its lit lamp with a **180 ms** slide/glow; a compact non-blocking ribbon (`Round r · Phase`) slides in **160 ms**, holds **650 ms**, fades **120 ms**; active-player chip updates. It never blocks the action dock. Haptic: `cardTap` on phase boundary (only for local player's next actionable phase). Announce phase and next actor.
2. **Round transition:** round counter ticks with the same ribbon; "ROUND r" plate; resource refill table label and step badge update. Background music is not restarted.
3. **Step 2 entry (end of Build):** non-blocking banner for **650 ms**: "STEP 2 — Second city socket opens (15 Elektro) · Lowest plant retired." Second socket wells on all city lugs gain their ring in **200 ms**; slot-cost labels update; the lowest actual plant retires/replacement refills with sequence B; refill table label switches to Step 2. Haptic: `milestoneConfirm` (short) or `tilePlace` + `cardTap` if `milestoneConfirm` is reserved for victory in practice; use `tilePlace` + `cardTap` during play to avoid fanfare fatigue, `milestoneConfirm` only for Step 3 and victory.
4. **Step 3 entry:** **720 ms** lamp sweep across HUD phase strip, map bezel, and rack; `SignalAmber`/`BezelBrass` sweep is a single pass (no loop); future row folds away and the six remaining plants spread into the "ALL AVAILABLE — STEP 3" rack (**320 ms** keyed reflow); Step 3 card flies off the rack to supply; deck-shuffle indicator appears (**180 ms**); third socket wells gain rings; slot label 20; refill table label switches (or notes next-round Step 3 for phase-5 draw). Haptic: `milestoneConfirm`. Announce: "Step 3 begins. All six plants are available; third city sockets cost 20 Elektro." Reduced motion: instant state + 100 ms banner, no sweep.
5. **17-city final-round trigger:** progress bar fills; "17 CITIES — FINAL POWER" brass stamp lands on HUD (**220 ms**, `SignalAmber` lamp + `SignalRedDeep` ink); persistent final-round badge remains while remaining Build turns finish; no modal yet. Haptic: `milestoneConfirm`. Announce: "Sara reached 17 cities. Finish the Build phase, then final scoring decides the winner."

#### G. Victory reveal

1. Triggered when engine transitions to `GAME_OVER` at end of Build phase after all players finish. Present as an edge-to-edge `GuildEdgeToEdgeDialog` (`power_grid_victory_dialog`) with a scrim fade **160 ms**.
2. **Final-score sequence** (default total ≤ 1.6 s, skippable):
   - Title plate "FINAL DISPATCH" stamps in **180 ms**;
   - each player row appears in deterministic seat order with their plant machines lighting powered-city counts via the same 55 ms/city lamp cadence (capped 600 ms per row), `poweredCities` count rolls, `cash` shown, `totalCities` shown; non-tiebreak components stay static;
   - rows sort into final rank order with **120 ms** staggered keyed moves; a tiebreak chip appears beside any player whose rank was decided by cash (`Most cash`) or connected cities (`Most cities`); exact ties show `Shared victory`; if Stock Companies is active, net-worth components (cash + share value) replace the standard primary row labels while keeping the same leaderboard composable;
   - winner's network bus traces sweep from their start city across all owned cities in **600 ms**; city lugs pulse once and settle lit; winner crest/plate lands **180 ms**.
3. **Sensory:** `milestoneConfirm` once on reveal; no continuous celebration loop. If the local player won, add a localized "You kept the lights on" line; otherwise show winner and local rank neutrally. Announce the complete ranked order and tiebreak reasons via assertive live region; dialog content is scrollable and readable at 200% font scale.
4. **Buttons (48 dp):** `Rematch` (host/local modes) or `Return to Lobby`, `Exit to Hub` wired through shell; `View Final Grid` closes dialog into read-only workspace (End Game state) with menu; no dead ends.
5. **Reduced motion:** skip lamp cadence, sorted row moves, and network sweep; show final table instantly after 120 ms scrim fade, with the same tiebreak chips and accessibility announcement.

### 2.3 Reduced-motion and performance contract

**Reduced-motion policy (`PowerGridMotionPolicy`)**

- `motionEnabled = systemAnimatorScale != 0f && !localReduceMotion`. Read the system animation scale through Compose's `MotionDurationScale`/coroutine context where available, falling back to `Settings.Global.ANIMATOR_DURATION_SCALE`; never rely on deprecated animator APIs. `Reduce Motion` is a persisted local preference exposed in Table Controls/Menu, defaulting to system behavior (off; if system scale is 0, motion is already disabled).
- When disabled: every duration becomes `0 ms`; token flights/drops are not drawn (state updates directly); path trace is drawn as a complete static path; house pops in place; bid stamps swap; market reorders instantly; step ribbons/banners become static 100 ms crossfades or instant HUD/label changes; no map auto-pan, no lamp sweeps, no shake, no spring. Essential meaning remains via text, icons, updated counts, and live announcements.
- Input is never gated on cosmetic animations. Rules-critical dialogs appear immediately. Rotating/resizing/jumping to background cancels all animations and presents the latest state.

**Performance budget and implementation rules**

1. **Static/dynamic layer split:** map base (paper grain, regions, hatches, edges, plaques, city lugs) is drawn in a cached layer keyed by `(sizePx, zoomBucket, theme, mapId, locale)` via `drawWithCache`/cached `ImageBitmap`. Dynamic overlays (selection, path trace, flying tokens, plugs, lamps) live on separate Canvas layers. A payout pulse or bid stamp must not invalidate/redraw the full paper base.
2. **Geometry transform only:** pan/zoom is a single transform matrix for geometry/hit-testing; labels are projected and drawn screen-space via cached `TextMeasurer` results. Cache `Path` objects per map edge/path and rebuild only when map size/locale changes. No per-frame Path allocation in `onDraw`, no `remember` recomputation on each animation frame.
3. **Zero-recomposition motion:** token flights, path head, stamps, and cash rolls use `Animatable`/`animate*AsState` with `graphicsLayer` translation/scale/alpha or draw-phase lambdas (`Canvas` reading state in draw scope), never changing Composable tree structure per frame. Use `derivedStateOf` for cost previews; keep event logs out of recomposition hot paths.
4. **Precompute rules:** `PowerGridContentRegistry` computes each map's all-pairs shortest path distances and next-hop reconstruction once at load (≤42 nodes, Floyd–Warshall/Johnson trivial) and stores them in the non-serialized `CompiledMap`. Building, bot simulation, and route preview never run raw Dijkstra per frame; resource purchase simulation is a 16-cell walk. `CompiledRuleSet` is immutable and cached per `(mapId, moduleIds, playerCount)`.
5. **Bounded work:** at most 12 concurrent token discs, 9 pulse segments per plant, 8 refill drops per fuel per pulse, 12 city pulses per production; excess aggregated. FX queue length bounded (drop stale cosmetic cues); engine log retains only the most recent 200 entries in serialized state (full logs may be reconstructed in tests via optional debug sink) to keep Moshi payloads bounded.
6. **No expensive effects:** no blur, RenderEffect, large shadows, nested scroll masks, or infinite animations on the workspace. Scrims are flat alpha. Paper grain is a small cached texture/gradient, not per-frame noise.
7. **Lifecycle:** FX `Animatable`s are children of composition/`LaunchedEffect` and cancel automatically; a `LifecycleEventObserver` pauses all effects on `ON_STOP` and snaps presentation to authoritative state. VM bot loops/online listeners use `viewModelScope` and cancel cleanly.
8. **Budgets/tests:** target 60 fps at 16.6 ms and 120 Hz at 8.3 ms on supported devices; keep main-thread draw/layout work under ~8 ms. Robolectric/unit `PowerGridFxPolicyTest` asserts reduced-motion durations are zero, cue counts are bounded per event batch, and no engine file imports Compose/audio/UI. Manual profiling uses Android Studio/Compose layout inspector on target phone portrait/landscape; no `androidTest/` or ADB scripts are added.

---

## 3. Complete Content Scope and Data-Driven `MapRule` / `ModuleRule` Manifests

### 3.1 Manifest architecture and rule compiler

**Location and format**

- Runtime content lives under `app/src/main/resources/power_grid/manifests/` as UTF-8 JSON, loaded from the classpath so pure JVM tests and Android share one loader without `Context`:
  - `base_rules.json` — default tables and setup constants;
  - `plants/base_deck.json`, `plants/deck2.json`, `plants/supplemental.json` — all power-plant plates;
  - `maps/<map_id>.json` — 20 map graphs + rules;
  - `modules/<module_id>.json` — 10 module definitions + embedded or referenced plants.
- `PowerGridManifestLoader` parses through Moshi into immutable manifest models; `PowerGridContentRegistry` exposes lookups and precomputes `CompiledMap` (`MapGraph` all-pairs shortest paths, path reconstruction, zones, region adjacency). JSON resources are small text assets; no database/network fetch.

**Manifest models**

```kotlin
@Serializable data class MapManifest(
    val id: String, val titleEn: String, val titleFa: String,
    val sheetKey: String, // ties to PowerGridPalette region washes/board chrome, not to colors
    val regions: List<RegionDef>, val cities: List<CityDef>, val edges: List<MapEdgeDef>,
    val regionAdjacency: List<String>, // "regionA|regionB"
    val defaultActiveRegionsByPlayers: Map<Int, Int>,
    val ruleBadges: List<BilingualNote>,
    val rules: List<RuleManifest>,
)

@Serializable data class RegionDef(val id: String, val nameEn: String, val nameFa: String, val washIndex: Int, val labelHint: String)
@Serializable data class CityDef(
    val id: String, val nameEn: String, val nameFa: String, val regionId: String,
    val zoneId: String = "MAIN", val x: Float, val y: Float, // normalized 0..1 map coordinates
)
@Serializable data class MapEdgeDef(val cityA: String, val cityB: String, val cost: Int)
@Serializable data class BilingualNote(val titleEn: String, val titleFa: String, val bodyEn: String, val bodyFa: String)

@Serializable data class ModuleManifest(
    val id: String, val titleEn: String, val titleFa: String,
    val summaryEn: String, val summaryFa: String,
    val playersMin: Int = 2, val playersMax: Int = 6,
    val incompatibleModules: List<String> = emptyList(),
    val requiredMaps: List<String> = emptyList(),
    val excludesDecks: List<String> = emptyList(),
    val addedPlants: List<PlantCardDef> = emptyList(),
    val ruleBadges: List<BilingualNote>,
    val rules: List<RuleManifest>,
)

@Serializable data class RuleManifest(
    val kind: RuleKind, // string enum in JSON, validated at load
    val params: RuleParams, // typed immutable map of ints/bools/strings/lists/maps
    val summaryEn: String, val summaryFa: String,
)

@Serializable data class PlantCardDef(
    val id: String, val number: Int, val deckId: String,
    val capacityCities: Int, val fuel: FuelRequirementDef,
    val storageMultiplier: Int = 2,
    val typeTags: List<PlantTypeTag> = emptyList(), // COAL, OIL, GARBAGE, URANIUM, HYBRID, ECO, FUSION, FLEX
    val specialRuleKinds: List<RuleKind> = emptyList(),
    val nameEn: String = "", val nameFa: String = "",
    val flavorEn: String = "", val flavorFa: String = "",
)
```

`FuelRequirementDef` is a small serializable discriminated shape: `NONE`, `SPECIFIC(fuel, count)`, `HYBRID(fuelA, fuelB, count)`, `WILD(allowedFuels, count)`. `RuleParams` is a typed immutable map (`int`, `bool`, `string`, `stringList`, `intList`, `intMap`, `stringMap`, `bilingualList`) with schema validation per `RuleKind`; a wrong/missing parameter fails fast at manifest load with a clear error.

**Rule compilation**

- `PowerGridRuleCompiler.compile(map, modules, playerCount)`:
  1. resolves active plant deck(s), applies plant additions/exclusions/bindings;
  2. merges map rules + enabled module rules into `CompiledRuleSet` (each rule is a typed accessor over defaults + overrides);
  3. validates conflicts: incompatible modules, duplicate singleton rules, deck overlap, unsupported player counts, map-required modules, rule params within `RuleSchema`;
  4. builds immutable `CompiledMap` (graph/APSP/zones/regions) and `CompiledContent` (plant definitions, Fable/handlers, Stock config);
  5. returns either `CompiledContent` or a bilingual, user-readable `ContentCompileError`. The lobby disables invalid combos and shows the reason; the crate/setup call rejects them.
- Engine hook points read `CompiledRuleSet`/`PowerGridRuleHooks` at fixed lifecycle points. **Zero `mapId` or `moduleId` comparisons exist in engine/UI logic.** Adding a map/module that uses an existing `RuleKind` is pure JSON data + tests; a new mechanic requires a new `RuleKind`, a hook implementation, and rule tests.

**Rule hook lifecycle (fixed order)**

`onSetup` → `onInitialMarket` → `onDeckOrder` → `onPlayerOrder` → `onAuctionEligibility` → `onPlantWon/Discarded` → `onResourceTurnStart` → `onBeforeBuyFuel/onAfterBuyFuel` → `onStorageChanged` → `onBuildTurnStart` → `onValidateCityBuild/onAfterCityConnected` → `onAfterBuildAction` → `onBuildPhaseEnd` → `onBureaucracyStart` → `onProductionValidated/onProductionApplied` → `onBureaucracyPayout` → `onResourceRefill` → `onMarketRefresh` → `onRoundEnd` → `onFinalScore/onTiebreak`.

Each hook is a pure function `(state, compiledRules, params, event) -> RuleOutcome` (state + events + optional localized-rule-error); hooks never mutate inputs, use randomness, or perform IO.

**Illustrative fragments (parameter values are authoring data from the official sheets, not constants in code)**

```jsonc
// maps/france.json excerpt (comments are authoring notes only; production manifests are strict JSON)
{
  "id": "france", "titleEn": "France", "titleFa": "فرانسه",
  "regions": [], "cities": [], "edges": [],
  "rules": [
    {"kind": "MARKET_SEED_OVERRIDE", "params": {"extraPlantIds": ["base_11"], "placement": "ACTUAL_OR_FUTURE_SORTED", "replace": "REMOVE_LOWEST_ACTUAL"}, "summaryEn": "Nuclear plant available early", "summaryFa": "نیروگاه هسته‌ای از ابتدا در دسترس است"},
    {"kind": "INITIAL_FUEL_OVERRIDE", "params": {"fuel": "URANIUM", "mode": "ADD", "placements": [{"space": 12, "count": 1}]}, "summaryEn": "Extra uranium at setup", "summaryFa": "اورانیوم بیشتر در آغاز"},
    {"kind": "REFILL_TABLE_OVERRIDE", "params": {"mode": "DELTA", "fuel": "URANIUM", "deltas": "2:1,3:1,4:1,5:1,6:1", "steps": "ALL"}, "summaryEn": "More uranium replenished", "summaryFa": "بازپرشدن اورانیوم بیشتر است"}
  ]
}
```

```jsonc
// modules/umspannwerk.json excerpt (authoring note; production manifests are strict JSON)
{
  "id": "umspannwerk", "titleEn": "Transformer Station (Umspannwerk)", "titleFa": "ایستگاه ترانسفورماتور (اوم‌اشپان‌ورک)",
  "rules": [
    {"kind": "TRANSFORMER_STATION", "params": {"usesPerGame": 1, "timing": "BUILD", "occupiesCitySlot": false, "countsAsCity": false, "relayForConnectivity": true, "costMode": "CONNECTION_PATH_ONLY"}, "summaryEn": "Once per game, place a relay station", "summaryFa": "یک بار در بازی، ایستگاه رله بگذارید"}
  ]
}
```

### 3.2 `RuleKind` catalog (the finite data-driven vocabulary)

**Map rule kinds**

| `RuleKind` | Semantics | Primary parameters (schema-validated) | Used by |
| :--- | :--- | :--- | :--- |
| `ACTIVE_REGIONS` | Number of adjacent regions in play by player count; unused regions closed | `byPlayers: Map<Int,Int>`, `requireAdjacent=true`, `defaultSelection` | All maps (defaults 2–3p→3, 4p→4, 5–6p→5; map overrides) |
| `INITIAL_FUEL_OVERRIDE` | Add/remove/replace starting fuel tokens in one market | `marketId?`, `fuel`, `mode=ADD/REMOVE/REPLACE`, `placements/spaceRules`, `supplyPoolDelta` | France, Italy, Benelux, China, Brazil, Iberia, South Africa, Middle East; module overrides |
| `REFILL_TABLE_OVERRIDE` | Replace or delta the per-step/per-player refill table | `mode=REPLACE/DELTA`, `fuel?`, `deltas/table`, `steps`, `playerCounts` | France, Italy, Benelux, Central Europe, China, Brazil, Iberia, Northern Europe, South Africa, Middle East |
| `FUEL_ALIAS` | Display/rename a canonical fuel (e.g., garbage → biogas); engine keeps canonical fuel accounting | `fuel`, `displayKey=GARBAGE→BIOGAS`, `labelsEn/Fa` | Brazil |
| `FUEL_UNLOCK_BY_STEP` | Fuel absent until a step; optional seed tokens and refill on unlock | `fuel`, `enabledFromStep`, `seedPlacements`, `refillMode` | Iberia (uranium becomes important in Step 2) |
| `MULTI_RESOURCE_MARKETS` | Two or more independent resource markets; a player picks one market per purchase turn and may buy only there | `markets=[{id,titleEn/Fa,fuelConfig}], choosePerTurn=1, lockAfterFirstPurchase=true` | Korea (North/South) |
| `MARKET_SEED_OVERRIDE` | Seed, remove, or relocate power plants at setup; optional replacement of low actual plant | `extraPlantIds`, `removePlantIds`, `placement=ACTUAL/FUTURE/TOP/BOTTOM`, `replace` | France (nuclear), Benelux (ecological), Quebec, map deck variants |
| `AUCTION_ORDER_RULE` | Changes eligible plant selection/order; e.g., planned ascending queue | `mode=PLANNED_ASCENDING`, `onlyLowestEligible`, `throughStep`, `resetOnStep` | China |
| `RESTRICTED_PLANT_MARKET` | Restricts market capacity/eligibility windows/available rows as printed on map sheet | `marketSlotsByStep`, `eligiblePredicate`, `rowVisibility` | Russia |
| `PLANT_TRADE_IN` | Allows exchanging an outdated owned plant for value/draw under printed timing | `timing`, `eligiblePlantMaxNumberDelta`, `paymentOrCreditTable`, `maxPerTurn`, `replacementPolicy` | Russia |
| `DECK_EXCLUSIONS` | Removes specific plant IDs from the active deck | `plantIds` | Baden-Württemberg (`base_29` omitted; 41-card deck) |
| `DECK_AUGMENT` | Adds ecological/hydro/printed supplement cards to the deck or initial market | `plantIds`, `mode=SHUFFLE/TOP/INITIAL_MARKET`, `replace` | Quebec (renewables), Benelux, supplemental plants |
| `REGION_PLANT_BINDINGS` | Active regions contribute region-specific plants to the deck (e.g., 12 Northern Europe cards; choice of regions determines set) | `bindings: Map<regionId,List<plantId>>`, `activeOnly=true`, `insertion=SHUFFLE` | Northern Europe |
| `REGION_POWER_CONSTRAINT` | Powered cities in each region can only be served by allowed plant types; engine allocates plant output to regions via max flow | `allowedTypeTagsByRegion: Map<String,List<PlantTypeTag>>`, `allocationMode=MAX_FLOW` | Central Europe; optional other maps |
| `CONNECTION_COST_CAP` | Caps shortest-path connection cost (before slot cost) | `cap`, `appliesTo=SHORTEST_PATH` | Australia, Indian Subcontinent (20) |
| `MULTI_NETWORK` | Allows more than one network, zones, new-network starts, optional surcharge and no cross-zone merge | `maxNetworks`, `maxNetworksPerZone`, `zones` (via city `zoneId`), `forbidCrossZoneEdges=true`, `newNetworkStartCostMode`, `surcharge` | Japan (2 grids), UK/Ireland (2 islands), Australia & Indian Subcontinent (3 networks) |
| `PLAYER_ORDER_AFTER_AUCTION` | Determines player order after the auction rather than before | `applies=ALL_ROUNDS/FIRST_ONLY`, `tieBreak=HIGHEST_PLANT` | Baden-Württemberg |
| `STEP2_OVERRIDE` | Overrides default step-2 threshold/checkpoint/retire behavior | `thresholdCities=10/7/7/6/5 (by player count)`, `checkpoint=END_OF_BUILD`, `retireLowestPlant=true`, `slotCostChecks` | Central Europe and any printed variant |
| `STEP3_OVERRIDE` | Overrides step-3 trigger/market size/refresh behavior | `marketSize=6`, `retireLowest=true`, `drawRules` | Central Europe and any printed variant |
| `SLOT_COST_OVERRIDE` | Changes slot costs/capacity by step if a map prints different values | `costsByStep`, `capacityByStep` | Reserved for printed variants |
| `END_TRIGGER` | Connected-city count that ends the game after Build | `connectedCities=17` | All maps (default 17) |

**Module rule kinds**

| `RuleKind` | Semantics | Primary parameters | Module |
| :--- | :--- | :--- | :--- |
| `PLANT_DECK_VARIANT` | Replaces base deck with a named deck manifest (optionally compatible deck list) | `deckId`, `mode=REPLACE_BASE`, `incompatibleDecks` | Power Plant Deck 2 |
| `FLEX_FUEL_PLANTS` | Adds flexible-fuel power plants; activation accepts any configured mix from allowed fuels; storage allocator treats their capacity as flexible | `plantIds`, `allowedFuels`, `wildCount`, `canMix`, `fuelPerActivation` | Flux Generator |
| `TRANSFORMER_STATION` | Per-player one-use relay token during Build; does not occupy a city slot or count as a city, but becomes a connectivity anchor for that player's network | `usesPerGame`, `timing`, `occupiesCitySlot=false`, `countsAsCity=false`, `relayForConnectivity`, `costMode`, `requiresReachable` | Umspannwerk |
| `RESOURCE_WAREHOUSE` | Per-player extra storage outside plants; resources in warehouse cannot produce power directly; can transfer on own action | `capacity`, `allowedFuels`, `usableForProduction=false`, `moveTiming`, `canHoldDuringBureaucracy` | Rohstofflager |
| `STORAGE_POWER_PLANT` | Adds chargeable storage plant(s); charge during Resources with configured fuel/Elektro cost; discharge stored capacity during Bureaucracy | `plantIds`, `chargeTiming`, `dischargeTiming`, `maxStoredUnits`, `chargeCostPerUnit`, `carryOver`, `dischargeAsFuel` | Speicherkraftwerk |
| `ROBOT_SEATS` | Enables robot-controlled seats beyond human/bot seats; robots use `PowerGridBotAi` profiles and never enter disconnect grace | `maxRobotSeats`, `profiles=[1,2,3]`, `namesEn/Fa`, `eligibleForGrace=false` | Robots |
| `ESPIONAGE` | Per-player one-use spy permission during Bureaucracy; default permission borrows an opponent plant for this round | `usesPerGame`, `timing`, `permission=BORROW_PLANT_FOR_ROUND`, `fee`, `targetPlantAlsoUsableByOwner`, `fuelPaidBySpy`, `maxBorrowedCapacity` | Industriespionage |
| `TAX_COLLECTOR` | Scheduled levy after Bureaucracy payouts using printed target/rate table; never drives cash below zero | `timing`, `targetMode=HIGHEST_CASH/ALL`, `rateTable`, `cap`, `tieBreak`, `recipient=BANK` | Steuereintreiber |
| `STOCK_COMPANIES_MODE` | Replaces player-operator economy with companies + shareholder portfolios; players buy/sell shares, majority controls company actions, score by net worth | `companies`, `sharesPerCompany`, `sharePriceTrack`, `dividendTable`, `playerStartingCash`, `companyStartingCash`, `controlMode=MAJORITY`, `scoreMode=NET_WORTH` | Stock Companies |
| `FABLED_POWERS` | Deals/assigns Fabled powers and applies passive/active effects via data-driven effect handlers | `fables=[{id,titleEn/Fa,effectKind,params,uses}]`, `dealMode=SEEDED_ONE_EACH`, `activeTiming` | Fabled |

**Handling an unsupported mechanic:** if a printed rule or module needs semantics outside this table (for example a new permission value), add a `RuleKind`/permission enum + hook + tests. Do **not** add a `when (mapId)` or module-id branch. This is the contract that keeps 20 maps and 10 modules maintainable.

### 3.3 Map boards (20 boards)

IDs are stable registry keys. Every map manifest carries its own original city names (EN/FA), region names, coordinates, edge costs, adjacency, and rule badges. Base maps are USA and Germany (42 cities/6 regions each in the base manifest; engines must not assume 42, 6, or 7—counts come from the manifest). Expansions are bilingual pairs on two-sided boards; each side is a separate `MapManifest` with the same board graphics keys.

| Board ID | Display pair | Manifest special rules (all as `MapRule` rows) | Engine behavior / authoring notes |
| :--- | :--- | :--- | :--- |
| `usa` | USA (base) | Base defaults: `ACTIVE_REGIONS(2–3p→3,4p→4,5–6p→5)`, standard 03–10 market, standard steps (`10/7/7/6/5`), `END_TRIGGER(17)` | Original graph/coords/city EN/FA; current actual/future/future sorting; base resource market; region adjacency for active-region choice. |
| `germany` | Germany (base) | Same base defaults | Original graph/coords; no rule rows beyond base defaults. |
| `france` | France / Italy | `MARKET_SEED_OVERRIDE` (early nuclear plant), `INITIAL_FUEL_OVERRIDE` + `REFILL_TABLE_OVERRIDE` (more plentiful/cheaper uranium), optional `DECK_AUGMENT` if printed | Initial market and uranium refill columns seeded from manifest; no code checks for France. |
| `italy` | France / Italy | `INITIAL_FUEL_OVERRIDE` + `REFILL_TABLE_OVERRIDE` (less coal/oil, more garbage) | Resource market columns/refill use override rows; fuel prices remain market-space numbers. |
| `benelux` | Benelux / Central Europe | `INITIAL_FUEL_OVERRIDE` + `REFILL_TABLE_OVERRIDE` (more oil), `MARKET_SEED_OVERRIDE`/`DECK_AUGMENT` (ecological plants earlier/more available) | Oil boost and ecological card seeding are data rows; eco cards have `FuelRequirement.NONE`. |
| `central_europe` | Benelux / Central Europe | `REGION_POWER_CONSTRAINT` (per-country allowed plant-type tags), `STEP2_OVERRIDE`/`STEP3_OVERRIDE`/`SLOT_COST_OVERRIDE`/`REFILL_TABLE_OVERRIDE` for printed step-2/3 changes | Production validation and final maximum powering use region allocation max-flow with `PlantTypeTag`s; step/refill tables come from manifest. |
| `china` | China / Korea | `AUCTION_ORDER_RULE(mode=PLANNED_ASCENDING, throughStep=2, onlyLowestEligible=true/queue per sheet)`, `INITIAL_FUEL_OVERRIDE`/`REFILL_TABLE_OVERRIDE` (scarce resources) | Plant eligibility filter rejects higher actual plants in planned steps; market refills still sort per manifest; resource scarcity via tables. |
| `korea` | China / Korea | `MULTI_RESOURCE_MARKETS` (South full; North fewer resources, no uranium), `choosePerTurn=1`, `lockAfterFirstPurchase=true`; map edge costs reflect high connection costs | Two `ResourceMarketState`s; each player's purchase turn selects a market once; North's fuel config excludes uranium and uses its reduced refill table; UI tabs. |
| `brazil` | Brazil / Iberia | `FUEL_ALIAS(GARBAGE→BIOGAS)` + scarcity `INITIAL_FUEL_OVERRIDE`/`REFILL_TABLE_OVERRIDE` | Canonical fuel remains `GARBAGE` for accounting/compatibility; labels/art show Biogas/leaf; all power plants requiring garbage use biogas. |
| `iberia` | Brazil / Iberia | `FUEL_UNLOCK_BY_STEP(URANIUM, enabledFromStep=STEP_2, seedPlacementsStep2, refillMode)` | Step-1 setup/replenishment places/buys no uranium; on Step 2 entry seed tokens and enable refill/plant usage per manifest. |
| `russia` | Russia / Japan | `RESTRICTED_PLANT_MARKET` + `PLANT_TRADE_IN` (outdated plant exchange rules) | Market eligibility/market size filter and trade-in hook run during auction/plant discard; parameters author exact printed restriction and trade values. |
| `japan` | Russia / Japan | `MULTI_NETWORK(maxNetworks=2, zones=two frequency grids, forbidCrossZoneEdges=true, newNetworkStartMode=STANDARD)` | Up to two networks per player; second network starts in other zone at start-city cost; no cross-zone paths or merges; city counts sum. |
| `uk_ireland` | UK/Ireland / Northern Europe | `MULTI_NETWORK(maxNetworks=2, zones=GREAT_BRITAIN/IRELAND, forbidCrossZoneEdges=true, secondNetworkStartSurcharge=manifest value)` | Two islands with no edges between; starting second network pays printed surcharge; one network per island. |
| `northern_europe` | UK/Ireland / Northern Europe | `REGION_PLANT_BINDINGS` (7 country regions; 12 supplemental cards; active region choice determines which region-bound cards enter deck), variable `ACTIVE_REGIONS`, optional fuel/refill profile | Registry adds bound cards only for active regions; lobby shows region selector when count < regionCount; card IDs stable in `plants/supplemental.json`. |
| `australia` | Australia / Indian Subcontinent | `MULTI_NETWORK(maxNetworks=3, zones per grid), CONNECTION_COST_CAP(20)` | Up to three networks; connection path cost = `min(shortestPath, 20)` before slot cost; zones from manifest. |
| `indian_subcontinent` | Australia / Indian Subcontinent | `MULTI_NETWORK(maxNetworks=3, zones per grid), CONNECTION_COST_CAP(20)` | Same engine primitives as Australia with its own graph/zone/city data. |
| `south_africa` | South Africa / Middle East | `INITIAL_FUEL_OVERRIDE` + `REFILL_TABLE_OVERRIDE` resource profile (coal/uranium-rich printed setup) and any printed `REGION_POWER_CONSTRAINT` rows | All special rules expressed only through fuel/market/region hooks; exact values authored from the map sheet. |
| `middle_east` | South Africa / Middle East | `INITIAL_FUEL_OVERRIDE` + `REFILL_TABLE_OVERRIDE` (oil-rich printed setup), optional `REGION_POWER_CONSTRAINT`/`CONNECTION_COST_CAP` rows if printed | Same generic fuel/market hooks; no map-id branch. |
| `quebec` | Quebec / Baden-Württemberg | `DECK_AUGMENT` (extra ecological/hydro power plants reflecting hydroelectricity), optional `MARKET_SEED_OVERRIDE` | Renewable supplement card definitions in `plants/supplemental.json`; seeded/sorted via shared market logic. |
| `baden_wurttemberg` | Quebec / Baden-Württemberg | `PLAYER_ORDER_AFTER_AUCTION`, `DECK_EXCLUSIONS([base_29])` (41-card deck), printed map graph | Order recomputed after auction (per manifest rounds), plant 29 absent; tests verify deck size and order timing. |

**Map data authoring requirements:** each city has normalized coordinates inside `[0,1]`; every active-region subset in the lobby must be connected through `regionAdjacency`; all zone subgraphs must be connected enough for play; every edge cost is a non-negative integer from the board; no city duplicate coords within 1% unless offset hint provided; bilingual city/region names required. `PowerGridContentManifestTest` validates these rules for every map.

### 3.4 Modules (10 modules)

Every module is a `ModuleManifest` combined at match compile time. Modules that add runtime state declare a typed section in `ModuleRuntimeState`; core rules only see hook outputs.

| Module ID | Display name | Manifest rule(s) | Runtime/state and UX behavior |
| :--- | :--- | :--- | :--- |
| `plant_deck_2` | Power Plant Deck 2 | `PLANT_DECK_VARIANT(deckId="deck2", mode=REPLACE_BASE)` | Deck manifest `plants/deck2.json` supplies the full alternate deck (cards with stable `deck2_*` ids, numbers, capacities, fuel, storage, type tags). Draw/retire/step-3 logic is shared; market/setup/refill tests parameterized over decks. Conflict with other deck-replacement variants unless manifest allows. |
| `flux_generator` | Flux Generator | `FLEX_FUEL_PLANTS(plantIds, allowedFuels, wildCount, canMix, activation)` + embedded `addedPlants` | Adds flux equipment plates whose `FuelRequirementDef.WILD` accepts the configured fuel mix; storage allocator exposes flexible capacity; production action records exact fuel mix used. UI shows flux glyph, allowed fuel pips, and fuel picker when multiple mixes are feasible. |
| `umspannwerk` | Umspannwerk (Transformer Station) | `TRANSFORMER_STATION(usesPerGame=1, timing=BUILD, relayForConnectivity=true, noSlot/noCity)` | Each player gets one relay token. During their Build turn, `PlaceTransformer(cityId, networkId?)` pays the path connection cost to a reachable city (even if all city sockets are occupied), places a relay that becomes a network anchor for future connections, never counts as a city or powered city, and does not block/occupy a slot. UI shows relay glyph on city and in network list. |
| `rohstofflager` | Rohstofflager (Resource Warehouse) | `RESOURCE_WAREHOUSE(capacity, allowedFuels=ALL, usableForProduction=false)` | Adds per-player warehouse inventory separate from plant storage. `MoveFuelToWarehouse/FromWarehouse` actions move tokens on own turns; warehouse tokens count for conservation and can be returned to plants when capacity/type permits, but cannot fuel production directly. UI shows a depot box on the player terminal; accessibility list includes it. |
| `speicherkraftwerk` | Speicherkraftwerk (Storage Power Plant) | `STORAGE_POWER_PLANT` + embedded storage plant card(s) with charge/discharge params | Storage equipment plate has a charge gauge. During Resources, `ChargeStoragePlant(plantId, fuelAllocations/cash)` converts configured fuel/Elektro into stored units; during Bureaucracy, activation can discharge stored units as its fuel per manifest (`carryOver` controls persistence). UI shows battery segments and charge/discharge actions; final scoring counts feasible discharge capacity. |
| `robots` | Robots | `ROBOT_SEATS(maxRobotSeats, profiles, namesEn/Fa)` | Lobby can add robot seats (total seats remain 2–6); robot seats use `PowerGridBotAi` with chosen profile/difficulty and are driven by the VM bot loop. They are never human, never enter `DisconnectGraceCore` grace, cannot reclaim as human, and count normally for order/ending/scoring. Seat badges show Robot + profile. |
| `industriespionage` | Industriespionage (Industrial Espionage) | `ESPIONAGE(usesPerGame=1, timing=BUREAUCRACY, permission=BORROW_PLANT_FOR_ROUND, fee, maxBorrowedCapacity, targetPlantAlsoUsableByOwner, fuelPaidBySpy)` | Each player gets one spy token. During their Bureaucracy production step, `UseEspionage(targetPlayerId, targetPlantId)` spends the token, pays the manifest fee/fuel from their own stock, and adds the target plant's capacity as a virtual activation for this round only; target ownership is unchanged and target remains usable by owner unless manifest says otherwise. UI spy panel lists eligible opponent plants with borrowed capacity/fuel cost; invalid use rejects cleanly. |
| `steuereintreiber` | Steuereintreiber (Tax Collector) | `TAX_COLLECTOR(timing=AFTER_BUREAUCRACY_PAYOUT, targetMode, rateTable, cap, tieBreak, recipient=BANK)` | After payouts in Bureaucracy, hook calculates levy from manifest table/target (e.g., highest cash with deterministic tie-break by turn order), deducts without allowing negative cash, emits `TaxCollected` event/log, and shows a tax stamp on the target's cash meter. No extra player action unless manifest sets an optional payment mode. |
| `stock_companies` | The Stock Companies | `STOCK_COMPANIES_MODE(companies, sharesPerCompany, priceTrack, dividendTable, controlMode=MAJORITY, scoreMode=NET_WORTH)` | Switches economy to company/shareholder mode over the same board/plant/resource engines: `PowerGridStockCompanies` stores `OperatingCompanyState` (cash, plants, networks, fuel, share price) and shareholder holdings; actions `BuyShares`, `SellShares`, `CompanyAction` routed to company controller; dividends/price movement from manifest tables; winner by net worth (personal cash + share value), tie-break rules from manifest. Normal `PowerGridPlayerState` still supplies identity/seat colors; compatibility manifest can restrict with other modules/maps; all tables are data. |
| `fabled` | Fabled | `FABLED_POWERS(fables=[...], dealMode, activeTiming)` | Each player receives one Fabled card (seeded deal or manifest selection). Each `FableDef` has `effectKind` + typed params mapped to finite `FableEffectKind` handlers (`START_CASH`, `CONNECTION_DISCOUNT`, `STORAGE_BONUS`, `BID_CREDIT`, `PAYOUT_BONUS`, `FREE_FUEL_ONCE`, etc.); passive hooks apply automatically, active effects use `TriggerFable(fableId)` respecting `uses/timing`. UI shows Fabled card in terminal/menu with explanation and activation button when legal. No per-card code branches. |

**Compatibility and setup constraints**

- `ModuleManifest` carries `playersMin/Max`, `incompatibleModules`, `requiredMaps`, and `excludesDecks`; `ModuleRule` params can also declare assumptions. The lobby disables invalid toggles, explains the conflict in EN/FA, and never silently drops an option.
- Defaults: robots may fill any seat up to 6 total; Stock Companies module is a full economic variant and defaults incompatible with Robots/Stock-other variants unless manifest explicitly allows; Deck 2 is mutually exclusive with another deck-replacement variant; all other modules are off by default and individually combinable unless manifest says otherwise.
- All content manifests and rule summaries are localized; `PowerGridRuleStrings` has templates per `RuleKind`/parameter names for inspector/log/tutorial text, while each manifest carries a human-authored `summaryEn/Fa` and `bodyEn/Fa`.

---

## 4. Deterministic Engine, State Machine & Data Contracts

### 4.0 Engine principles and determinism

- **Pure Kotlin engine:** `games/powergrid/engine/**` has no Android, Compose, coroutine, IO, clock, or sound imports. All mutations are pure functions `(state, compiledContent, action) -> EngineResult`. State classes are immutable `data class`/`List`/`Map` collections; deep copies are created via structural copy helpers, never mutating lists in place.
- **Determinism:** all randomness is explicit and seed-derived. Setup shuffles use `kotlin.random.Random(seed)`; Step-3 reshuffle uses `Random(deriveSalt(seed, actionCounter, round, "STEP3_SHUFFLE"))`; bot tie-breaks use deterministic ordering (no `shuffle()`/`random()`); no `System.currentTimeMillis()` inside engine. Timers and disconnect grace live in `PowerGridDisconnectSupport`/ViewModel only.
- **Action contract:** clients/VM submit `PowerGridAction`; `PowerGridEngine.applyAction(state, action)` resolves the compiled content from `mapId`/`moduleIds` (cached registry), validates actor/phase/stage/guards, applies one atomic transition, appends ordered `PowerGridEvent`s, updates `actionCounter` (and `revision` outside engine or via caller), and returns `EngineResult`.
- **Invalid action contract:** returns `ok=false`, the original state instance (referential equality), empty events, typed error; no cash/fuel/market/log mutation. `error` maps to bilingual user copy via `PowerGridStrings.error(...)`.
- **Conservation invariants** (checked in tests/debug): for each fuel `supplyPool + Σ market tokens + Σ player fuelStore + Σ warehouse + Σ storage units/other fuel inventories` equals manifest total supply; every plant card is in exactly one of owned / market rows / draw stack / retired stack / removed; every player has ≤ max plant count (after discard resolution), ≤ 1 house per city, cash ≥ 0; every city owner count ≤ capacity(step); every owned city belongs to active region; every networked city belongs to exactly one player network; revision/actionCounter monotonic.

### 4.1 Immutable model and data classes

```kotlin
enum class FuelType { COAL, OIL, GARBAGE, URANIUM } // BRAZIL aliases GARBAGE display to BIOGAS
enum class PowerGridPhase { ORDER, AUCTION, RESOURCES, BUILD, BUREAUCRACY, GAME_OVER }
enum class GameStep(val number: Int) { STEP_1(1), STEP_2(2), STEP_3(3) }
enum class AuctionStage { IDLE, AWAITING_START, BIDDING, PENDING_DISCARD, COMPLETE }
enum class FuelDestination { PLANT_STORE, WAREHOUSE }

data class PowerGridPlayer(
    val id: String, val name: String, val avatarId: Int = 0, val seatIndex: Int,
    val isBot: Boolean = false, val botLevel: Int = 2, val isRobot: Boolean = false,
    val cash: Int = 50,
    val ownedPlants: List<OwnedPlant> = emptyList(),
    val fuelStore: Map<FuelType, Int> = emptyMap(), // aggregate across plants; allocation derived
    val networks: List<NetworkState> = emptyList(),
    val lastRoundPowered: Int = 0,
    val orderPositionHint: Int = 0,
) {
    val connectedCityIds: Set<String> get() = networks.flatMapTo(linkedSetOf()) { it.cityIds }
    val connectedCities: Int get() = connectedCityIds.size
    val highestPlantNumber: Int get() = ownedPlants.maxOfOrNull { it.number } ?: 0
}
data class OwnedPlant(
    val plantId: String, val number: Int, // number resolved from content manifest
    val acquiredRound: Int, val acquiredSeq: Int,
)

data class NetworkState(
    val id: String, val zoneId: String, val homeCityId: String,
    val cityIds: Set<String> = setOf(homeCityId),
)

data class PlantMarketState(
    val drawStack: List<String> = emptyList(), // top = index 0; may contain STEP3_CARD sentinel
    val retiredStack: List<String> = emptyList(), // high future plants set aside, shuffled in Step 3
    val actual: List<String> = emptyList(), // steps 1-2 actual row (4); step 3 all available (<=6)
    val future: List<String> = emptyList(), // steps 1-2 future row (4); empty in step 3
    val step3CardInMarket: Boolean = false,
    val removed: List<String> = emptyList(), // retired/purged/discarded out of game for audit/reference
)
data class CityState(val cityId: String, val slotOwners: List<String?> = listOf(null, null, null))
data class ResourceCell(val space: Int, val counts: Map<FuelType, Int> = emptyMap())
data class ResourceMarketState(
    val id: String, val cells: List<ResourceCell>, // space 1..max, price = space number
    val fuelConfig: Map<FuelType, MarketFuelConfig>, // space range/cap/allowed steps per fuel
)

data class AuctionState(
    val stage: AuctionStage = AuctionStage.AWAITING_START,
    val currentStarterId: String? = null, // null when phase complete
    val plantId: String? = null,
    val highBid: Int? = null,
    val highBidderId: String? = null,
    val currentBidderId: String? = null,
    val passedCurrentAuction: Set<String> = emptySet(),
    val passedOutThisRound: Set<String> = emptySet(),
    val boughtThisRound: Set<String> = emptySet(),
    val pendingDiscard: PendingDiscard? = null,
)
data class PendingDiscard(val playerId: String, val newlyAcquiredPlantId: String)

data class ResourcePhaseState(
    val order: List<String>, // reverse turn order
    val currentIndex: Int = 0,
    val done: Set<String> = emptySet(),
    val lockedMarketId: String? = null, // per active player's turn
)
data class BuildPhaseState(
    val order: List<String>, // reverse turn order
    val currentIndex: Int = 0,
    val done: Set<String> = emptySet(),
    val endTriggered: Boolean = false,
    val endTriggerCount: Int = 17,
)
data class BureaucracyPhaseState(
    val order: List<String>, // turn order
    val currentIndex: Int = 0,
    val done: Set<String> = emptySet(),
    val productions: Map<String, ProductionRecord> = emptyMap(),
    val step3TriggeredInPhase5: Boolean = false,
)

data class PowerGridLogEntry(
    val id: Int, val round: Int, val step: GameStep, val phase: PowerGridPhase,
    val actorId: String?, val templateKey: String, val args: Map<String, String> = emptyMap(),
    val tone: LogTone = LogTone.INFO,
)
data class PowerGridMatchState(
    val matchId: String,
    val seed: Long, // hidden from public redacted wire; host/offline only
    val contentVersion: Int,
    val mapId: String,
    val moduleIds: Set<String>,
    val activeRegionIds: Set<String>,
    val playerCount: Int,
    val maxPlantsPerPlayer: Int,
    val step2Threshold: Int = 7, // Resolved per player count by PowerGridRules.step2TriggerCities: 10 / 7 / 7 / 6 / 5 for 2–6 players
    val endTriggerCities: Int = 17,
    val seats: List<PowerGridPlayer>,
    val turnOrder: List<String>, // current round; first = first player
    val round: Int = 1,
    val phase: PowerGridPhase = PowerGridPhase.ORDER,
    val step: GameStep = GameStep.STEP_1,
    val actionCounter: Int = 0,
    val revision: Int = 0,
    val cities: Map<String, CityState> = emptyMap(),
    val plantMarket: PlantMarketState = PlantMarketState(),
    val resourceMarkets: List<ResourceMarketState> = emptyList(),
    val supplyPool: Map<FuelType, Int> = emptyMap(), // global bank; shared by all resource markets
    val auction: AuctionState? = null,
    val resourcePhase: ResourcePhaseState? = null,
    val buildPhase: BuildPhaseState? = null,
    val bureaucracy: BureaucracyPhaseState? = null,
    val modules: ModuleRuntimeState = ModuleRuntimeState(),
    val endTriggered: Boolean = false,
    val pendingStep3NextRound: Boolean = false,
    val logs: List<PowerGridLogEntry> = emptyList(),
    val finalResults: List<PlayerFinalScore> = emptyList(),
) {
    fun player(id: String): PowerGridPlayer? = seats.firstOrNull { it.id == id }
    fun activeActorId(): String? // derived purely from phase/substate
}
```

`ModuleRuntimeState` (all defaults empty; serialized only when relevant):

```kotlin
data class ModuleRuntimeState(
    val transformerByPlayer: Map<String, TransformerPlacement> = emptyMap(),
    val warehouseByPlayer: Map<String, Map<FuelType, Int>> = emptyMap(),
    val storageUnitsByPlant: Map<String, Int> = emptyMap(), // key = playerId + "|" + plantId
    val spyAvailableByPlayer: Map<String, Boolean> = emptyMap(),
    val borrowedPlantByPlayerThisRound: Map<String, BorrowedPlantUse> = emptyMap(),
    val taxCollectedByPlayer: Map<String, Int> = emptyMap(),
    val robotProfileBySeat: Map<String, Int> = emptyMap(),
    val fableByPlayer: Map<String, String> = emptyMap(),
    val fableUsedByPlayer: Map<String, Set<String>> = emptyMap(),
    val stockCompanies: StockCompaniesRuntime? = null,
)
data class TransformerPlacement(val networkId: String, val cityId: String)
data class BorrowedPlantUse(val sourcePlayerId: String, val sourcePlantId: String, val feePaid: Int)
```

Supporting result/event types:

```kotlin
data class PlantActivation(
    val plantId: String, val fuelMix: Map<FuelType, Int> = emptyMap(),
    val useStoredCharge: Int = 0,
)
data class ProductionPlan(val activations: List<PlantActivation>, val poweredCities: Int, val borrowedPlant: EspionageUse? = null)
data class ProductionRecord(val activations: List<PlantActivation>, val poweredCities: Int, val payout: Int, val consumedFuel: Map<FuelType, Int>)
data class PlayerFinalScore(
    val playerId: String, val rank: Int, val sharedRank: Boolean = false,
    val poweredCities: Int, val cash: Int, val connectedCities: Int,
    val tiebreakKey: String? = null, val netWorth: Int? = null,
)
sealed interface PowerGridEvent { val seq: Int; val kind: EventKind }
data class EngineResult(val ok: Boolean, val state: PowerGridMatchState,
    val events: List<PowerGridEvent> = emptyList(), val error: PowerGridError? = null)
```

`PowerGridLogEntry` is capped at 200 entries; template keys resolve through `PowerGridStrings`/`PowerGridRuleStrings`. Log writing is deterministic and side-effect free. Derived properties like cost previews (`PowerGridQueries`) are pure and not serialized.

### 4.2 Action set

`sealed interface PowerGridAction { val actorId: String }` with wire `type` strings:

| Wire `type` | Kotlin action | Phase / actor | Core semantics and guards |
| :--- | :--- | :--- | :--- |
| `START_AUCTION` | `StartAuction(actorId, plantId, openingBid)` | AUCTION / `currentStarter` | Plant is eligible in available market. Opening bid = integer ≥ plant number. If last eligible player, engine awards at minimum bid (contract: caller may pass min; values above min are clamped to min for last player). Round 1 cannot pass. |
| `BID` | `Bid(actorId, amount)` | AUCTION BIDDING / `currentBidderId` | Integer strictly > highBid, ≤ cash; actor eligible in current auction. Emits `BidPlaced`; updates next bidder. |
| `PASS_BID` | `PassBid(actorId)` | AUCTION BIDDING / `currentBidderId` | Adds to `passedCurrentAuction`; does not bar future auctions; if no bidder remains, high bidder wins. |
| `PASS_AUCTION_TURN` | `PassAuctionTurn(actorId)` | AUCTION AWAITING_START / `currentStarter` | Illegal in round 1 (`MUST_BUY_FIRST_ROUND`). Marks `passedOutThisRound`; advances starter; never re-enters phase this round. |
| `DISCARD_OWNED_PLANT` | `DiscardOwnedPlant(actorId, plantId, spill: Map<FuelType, Int> = emptyMap())` | AUCTION PENDING_DISCARD / buyer | Only when over plant cap; discards an owned plant (usually not the just-bought one; manifest `allowDiscardNewPlant=false`). `spill` must make remaining `fuelStore` feasible for retained plants; spills return to `supplyPool`. Then advance starter/refill logic continues. |
| `BUY_RESOURCE` | `BuyResource(actorId, fuel, quantity, marketId?, destination=PLANT_STORE)` | RESOURCES / active player | Quantity ≥1; market selection legal/locked; fuel config allows; atomic ladder purchase; cash sufficient; destination storage feasible/capacity available. |
| `MOVE_WAREHOUSE_FUEL` | `MoveWarehouseFuel(actorId, fuel, quantity, intoWarehouse)` | RESOURCES or own BUILD/BUREAUCRACY before production | Only with warehouse module; moves tokens between warehouse and plant store; maintains feasibility; no cash change. |
| `END_RESOURCE_TURN` | `EndResourceTurn(actorId)` | RESOURCES / active player | Marks done; advances reverse-order; phase ends after all done. |
| `BUILD_CITY` | `BuildCity(actorId, cityId, networkId: String? = null)` | BUILD / active player | `networkId != null` = expand that owned network; `networkId == null` = start a new network (first network or legal multi-network start). Validates active region, free slot, no duplicate city, path/cost/cap/surcharge, cash. |
| `PLACE_TRANSFORMER` | `PlaceTransformer(actorId, cityId, networkId)` | BUILD / active player | Umspannwerk enabled, one per game, reachable city, legal network; does not occupy slot or count as city. |
| `END_BUILD_TURN` | `EndBuildTurn(actorId)` | BUILD / active player | Marks done; advances reverse order; phase-end rules execute after all done. |
| `PRODUCE_ELECTRICITY` | `ProduceElectricity(actorId, activations, poweredCities, espionageUse?)` | BUREAUCRACY / active player | Validates activated own plants (unique, full fuel per requirement, available store), optional storage discharge/borrowed plant, region allocation, target poweredCities ≤ feasible max and ≥0; consumes fuel, pays table, emits event. |
| `SKIP_PRODUCTION` | `SkipProduction(actorId)` | BUREAUCRACY / active player | Equivalent to empty activations/0 cities; still earns 10 Elektro (0→10 payout). |
| `CHARGE_STORAGE_PLANT` | `ChargeStoragePlant(actorId, plantId, units, fuelMix, useElektro?)` | RESOURCES / own turn (and manifest timing) | Storage plant module; converts configured fuel/currency into `storageUnitsByPlant`; validates caps/params; emits `StorageCharged`. |
| `TRIGGER_FABLE` | `TriggerFable(actorId, fableId)` | Manifest timing / active player | Fabled module; validates owned fable, uses remaining, hook applies passive/active effect; emits `FableTriggered`. |
| `BUY_SHARES` | `BuyShares(actorId, companyId, shares)` | Stock Companies mode / active actor | Validates available shares, price track, personal cash; transfers cash/ownership; emits `SharesTraded`. |
| `SELL_SHARES` | `SellShares(actorId, companyId, shares)` | Stock Companies mode / active actor | Validates owned shares/price; transfers; emits `SharesTraded`. |
| `OPERATE_COMPANY` | `OperateCompany(actorId, companyId, delegated: PowerGridAction)` | Stock Companies mode / controller of company | Majority controller routes a legal company-level auction/resource/build/production action through shared controllers; actor auth checked. |

All actions include `actorId`; the engine rejects actor ≠ active actor (`NOT_ACTIVE_PLAYER`) except documented free module moves in the actor's own window. `PowerGridError` is a string enum (`WRONG_PHASE`, `WRONG_STAGE`, `NOT_ACTIVE_PLAYER`, `MUST_BUY_FIRST_ROUND`, `PLANT_NOT_ELIGIBLE`, `INVALID_BID`, `INSUFFICIENT_CASH`, `PLANT_LIMIT_EXCEEDED`, `INVALID_DISCARD`, `INVALID_FUEL`, `RESOURCE_UNAVAILABLE`, `MARKET_LOCKED`, `NO_STORAGE`, `NO_COMPATIBLE_PLANT`, `WAREHOUSE_FULL`, `FUEL_NOT_USABLE`, `CITY_UNAVAILABLE`, `CITY_ALREADY_OWNED`, `NO_SLOT_AVAILABLE`, `NOT_CONNECTED`, `WRONG_ZONE`, `NETWORK_LIMIT`, `INVALID_NETWORK`, `PLANT_NOT_OWNED`, `NOT_ENOUGH_FUEL`, `REGION_CONSTRAINT`, `EXCESS_POWER`, `MODULE_NOT_ENABLED`, `MODULE_ACTION_UNAVAILABLE`, `SPY_UNAVAILABLE`, `INVALID_SHARES`, `MATCH_FINISHED`, `UNSUPPORTED_ACTION`, `CONTENT_INVALID`).

### 4.3 Deterministic setup (`PowerGridSetup.createMatch`)

Input: `MatchConfig(matchId, seed, mapId, moduleIds, seats, activeRegionIds?)`. Seats size 2–6 after robots/bots/humans resolved; names already deduplicated by `PlayerNameUtils.deduplicateNames`.

1. Compile content (`PowerGridRuleCompiler`): validate map/modules/player count/compatibility/active region count. Default active regions: if omitted, deterministic manifest recommendation for player count; must be adjacent per `regionAdjacency`; player may choose in lobby.
2. Create seats with manifest `startingCash` (base 50), `seatIndex`, `isBot/isRobot/botLevel`, empty plants/networks/fuel. Store maxPlantsPerPlayer (base 2p→4, 3–6p→3) in state (compiled from manifest).
3. Build plant deck:
   - resolve active deck (`base_deck` or Deck 2 variant) + `DECK_AUGMENT` + `REGION_PLANT_BINDINGS` for active regions + `DECK_EXCLUSIONS`;
   - shuffle plants with `Random(seed)` using a stable string-sortable card id list before shuffle (so input order cannot differ);
   - place setup `topPlantId` (base `base_13`) face up on top of draw stack, leave market setup cards (`base_03..base_10`, or manifest `initialMarketIds`) out for market rows; place Step 3 trigger sentinel at bottom of draw stack (base rule: Step 3 card face down under stack); add retired stack empty. Apply `MARKET_SEED_OVERRIDE` hooks (extra plant(s) placed into actual/future sorting; replace low actual if required) per manifest order (market seed -> sort rows).
   - base initial market: 4 actual (`03–06`) and 4 future (`07–10`); actual/future sort by card number ascending (ties by id). `step3CardInMarket=false`.
4. Build resource markets from manifest:
   - base one market `"main"` with fuel configs: coal/oil/garbage spaces 1..8 cap 3; uranium spaces 1..16 cap 1. Initial cells per base: 3 coal on spaces 1–8; 3 oil on 3–8; 3 garbage on 7–8; 1 uranium on 14 and 16; all other counts 0.
   - map initial overrides and aliases/unlocks applied; multi-market maps create each market's cells/configs from manifest. `supplyPool[fuel] = totalSupply[fuel] - Σ tokens placed in all markets`; negative totals rejected at compile/load.
   - base total supply: 24 coal, 24 oil, 24 garbage, 12 uranium (manifest values; maps with scarcer pools may specify lower totals or placements).
5. Cities: create `CityState` for every manifest city with 3 null slots; active regions filter build legality later.
6. Module setup hooks: warehouses (empty maps), transformers unset, spies available, storage units 0, robots profiles, fable deal (seeded if required using sorted player ids), stock companies companies/holdings initialized from manifest.
7. Initial order: sort seat ids deterministically then shuffle with `Random(seed xor 0x5EED_0RDER)` (manifest may specify initial order); `turnOrder = initial`; `round=1`, `step=STEP_1`, `phase=ORDER`; resolve `ORDER` automatically via `PowerGridPhaseMachine.resolveOrder` (which establishes round-1 order and changes phase to AUCTION), emit initial `MatchStarted`/`PlayerOrderChanged` events. Base first round exception: after the first Auction phase, reorder by highest plant number (see §4.4/§4.13).
8. Base first-round mandatory purchase is enforced in Auction; no houses are placed at setup; the first city is built in the first Build phase at slot cost 10 with no connection cost.

### 4.4 Exact state machine

**Top-level phases (rounds repeat until GAME_OVER):**

| Phase | Entry | Who acts | Action loop | Exit |
| :--- | :--- | :--- | :--- | :--- |
| `ORDER` | Round start (including setup) | System auto (no player action) | `resolveOrder()` computes `turnOrder` per manifest timing, emits `PlayerOrderChanged` | Always immediately → `AUCTION` |
| `AUCTION` | From ORDER | Players in `turnOrder` | Start/Pass, Bid/PassBid, pending discard; each player max one plant | All players bought or passed out → end-of-auction resolution (no-sale retire; Step3 flag removal; first-round/reordered order) → `RESOURCES` |
| `RESOURCES` | After AUCTION | Players in reverse `turnOrder` | Each player may buy any number of resources or module moves then end turn | All done → `BUILD` |
| `BUILD` | After RESOURCES | Players in reverse `turnOrder` | Each player may build any number of cities/legal module build actions then end turn | All done → deferred Step2 check (if not ended) / end check → `BUREAUCRACY` or `GAME_OVER` |
| `BUREAUCRACY` | After BUILD if not ended | Players in `turnOrder` | Each produces once (or skips), then automatic payout hooks, resupply, market refresh | Round increment → `ORDER` (or `GAME_OVER` never here) |
| `GAME_OVER` | After Build resolves end trigger | None | All actions rejected `MATCH_FINISHED` | VM presents results/rematch |

**Auction sub-state machine:**

```
AWAITING_START --StartAuction--> BIDDING (or immediate award if no other eligible bidder)
BIDDING --Bid--> BIDDING (high bidder/amount updated; next bidder clockwise)
BIDDING --PassBid--> BIDDING (remove bidder from this auction only) or award when none left
BIDDING --award--> [PENDING_DISCARD if over cap] -> award/refill -> AWAITING_START or phase end
AWAITING_START --PassAuctionTurn--> AWAITING_START/next starter or phase end (illegal round 1)
```

- `currentBidderId` after an opening bid is the next player clockwise after the high bidder who is not bought/passedOut/passedCurrentAuction and is not the high bidder. If none, the high bidder wins immediately (this covers the last-player minimum rule). After a new bid, recompute clockwise from the new high bidder. After `PassBid`, recompute from current high bidder with expanded passed set. If no such bidder, award to high bidder.
- `currentStarterId` after award/discard:
  - if the starter was the winner, advance clockwise to next player not in `boughtThisRound`/`passedOutThisRound`;
  - if a non-starter won, the same starter retains the start turn (they were outbid) unless they have since passed/are ineligible; when they eventually pass or win, advance;
  - if no eligible starter remains, auction phase ends.
- All auctions in the phase draw from actual market only; in step 3 all six available cards are actual.
- **Refill hook on award:** remove purchased plant from market, add to winner's owned plants, mark `boughtThisRound`, mark `noPlantSold=false`; then draw top of draw stack. If top is the Step 3 sentinel: set `step3CardInMarket=true` (treat as highest future card; no plant added); else insert drawn plant and sort actual/future per step (steps1–2 actual 4/future 4; step3 actual up to 6/future empty). Then resolve pending discard if over cap; after discard continue starter loop. If no plant can be drawn and deck empty, market simply shrinks in step 3 (not before; sentinel always exists until step 3).
- **No sale:** in round >1, if `boughtThisRound.isEmpty()` at phase end, remove the lowest-numbered actual plant to `removed`, draw replacement from top of stack and sort; if that draw yields the Step 3 sentinel, follow the same Step-3 Auction path (sentinel placed highest future; end-of-phase removal occurs below).
- **Auction phase end** (after all players bought/passed out):
  1. If `boughtThisRound.isEmpty()`: execute no-sale retire+replacement (above).
  2. If `step3CardInMarket` is true: remove sentinel card and the lowest-numbered actual plant to `removed` with **no replacements**; move remaining actual+future plants together (sorted ascending) into step-3 market (should be 6 plants); clear `future`; clear flag; shuffle `drawStack + retiredStack` with deterministic Step3 shuffle into new `drawStack`; set `step=STEP_3`; emit `StepChanged(source=AUCTION)`. (Remaining market: actual+future plant cards minus lowest actual; if count differs due map rules, keep all remaining up to manifest limits.)
  3. Apply order hook: if manifest `PLAYER_ORDER_AFTER_AUCTION` applies, resolve order now using current cities/highest plant; else if round==1, base exception re-sorts `turnOrder` by highest plant number descending (cities all 0; fallback seat index); round≥2 order was set in ORDER.
  4. Clear auction state; create `ResourcePhaseState(order = turnOrder.reversed())`; phase=`RESOURCES`.

**Resource phase:** each player gets exactly one turn in reverse turn order. On their turn they can perform any number of legal `BUY_RESOURCE`, `MOVE_WAREHOUSE_FUEL`, and storage-charge actions (if module enabled), then must `END_RESOURCE_TURN`; `EndResourceTurn` is always legal even with zero purchases. On first purchase in a multi-market map, `marketId` is required and becomes `lockedMarketId` for the turn; a missing/other market rejects `MARKET_LOCKED`/`INVALID_MARKET`. After the last player ends, clear phase state; create `BuildPhaseState(order = turnOrder.reversed())`; phase=`BUILD`.

**Build phase:** each player gets one turn in reverse turn order; they may perform any number of `BUILD_CITY` (and legal module build actions like `PLACE_TRANSFORMER`) until `END_BUILD_TURN`. Each accepted city build immediately runs market purge and updates `endTriggered`. On each `EndBuildTurn`, advance. After last player ends:
1. If `endTriggered` (someone connected ≥ 17 during this phase): do not start Step 2 for a non-existent phase 5 and do not enter Bureaucracy; compute final scores (`PowerGridScoring.finalize`) and transition to `GAME_OVER` (emit `EndTriggered` if not yet emitted and `GameOver`). Any Step-3 trigger already caused by a Build replacement has already updated step/market in place; it does not change final scoring.
2. Else if `step == STEP_1` and `maxConnectedCities >= step2Threshold` (`10 / 7 / 7 / 6 / 5` for 2–6 players): execute Step 2 entry once (remove lowest actual plant → replacement; if sentinel is drawn, execute Step-3 path B: remove sentinel+lowest actual, shuffle, market becomes six available, step=3; else step=2); emit `StepChanged(source=BUILD_END)`; then Bureaucracy begins.
3. Else begin Bureaucracy (`BureaucracyPhaseState(order=turnOrder)`).

**Bureaucracy phase:** players act in `turnOrder`. Each submits exactly one `PRODUCE_ELECTRICITY` or `SKIP_PRODUCTION`; module pre-actions (`MOVE_WAREHOUSE_FUEL` before production, `TRIGGER_FABLE` at legal timing) may be taken on their turn before that submission if enabled. After each accepted production, add `ProductionRecord`, mark done, advance. After last player's production:
1. Run post-payout hooks in deterministic rule order (tax collector, fable payout modifiers, stock dividends, etc.), emitting events.
2. Resource market resupply (see §4.8) using the current `step` refill table and global supply pool; apply `REFILL_TABLE_OVERRIDE`/market configs/hooks; emit `ResourceMarketRefilled`.
3. Plant market refresh:
   - `step < STEP_3`: remove lowest-numbered or highest? **Base rule:** place the highest-numbered power plant from the future market face down under the draw stack (`retiredStack += card`) and draw a replacement from the top of the draw stack into the market sorted. If the draw returns Step-3 sentinel: execute Step-3 path C (remove sentinel + lowest actual to `removed`; no replacement; remaining actual+future minus lowest become step 3 market; shuffle remaining drawStack + retiredStack with deterministic Step-3 shuffle; set step=3 but mark `pendingStep3NextRound=true` so the Step-3 transition is announced/effective next round; resupply already used prior step per rules; emit `StepChanged(source=BUREAUCRACY, startsNextRound=true)`).
   - `step == STEP_3`: remove the lowest-numbered plant from `actual` to `removed`; if `drawStack` non-empty, draw top and insert/sort into actual (up to 6; if deck empty, actual shrinks); emit `MarketRefreshed`.
4. If `pendingStep3NextRound` was set: set `step=STEP_3`, clear flag; else step remains. Increment `round`; phase=`ORDER`; `resolveOrder()` → `AUCTION`; loop.

### 4.5 Auction rules in detail (2–6 players)

- **Turn order:** auction is conducted in `turnOrder` (most cities first; ties highest plant; initial round seeded random). Reverse order is used in Resources and Build; Bureaucracy uses forward order.
- **Market rows:** steps 1–2 have four actual plants (lowest numbers) and four future plants (higher numbers), all sorted ascending. Only actual plants can be auctioned. In step 3 there is no future row; up to six plants are displayed, all available. Future-row and step-3 sorting always uses `(card.number, card.id)`.
- **Eligibility:** only players not in `boughtThisRound` and not in `passedOutThisRound` can start or bid. Passing during a current auction (`PassBid`) removes that player only from the current auction; they can bid in later auctions and can still start later. Passing a start turn (`PassAuctionTurn`) removes the player from **all remaining auctions this round** and they cannot buy a plant this round. Round 1 forbids `PassAuctionTurn`.
- **Opening bid:** `openingBid >= plant.number` (minimum bid equals the number printed on the plant; also its reference number). Integer Elektro only. If the actor is the last eligible starter, the award is at `plant.number`; any higher supplied opening is clamped to minimum for that case and emitted event records actual price.
- **Raising:** `amount > highBid`, integer, `amount <= actor.cash`. There is no fixed increment; quick UI buttons suggest +1/+5/custom. Bidding continues clockwise starting with the player after the opener; after each bid, the next eligible clockwise after the new high bidder acts; the high bidder is never asked to outbid themselves. A player may bid multiple times if still eligible and not passed out of the current auction.
- **Passing bid:** removes from current auction permanently; when no eligible bidder remains other than high bidder, high bidder wins.
- **Winning and payment:** winner pays exact high bid; plant is added; winner exits the phase (`boughtThisRound`). If their owned plant count exceeds `maxPlantsPerPlayer` (base 2p=4, otherwise 3), they must discard an owned plant via `DISCARD_OWNED_PLANT`; discard disallows the newly acquired plant by default and validates `spill` so remaining fuel is storable on remaining plants; spilled fuel returns to `supplyPool`. After discard (or immediately), market refill/re-sort runs; `Step 3` sentinel sets `step3CardInMarket=true` and is treated as the highest future card until phase end. Then continue with starter logic in §4.4.
- **Start turn continuation:** if a non-starter wins, the starter (outbid) keeps the start turn and may start another auction or pass. If the starter wins, advance clockwise to the next eligible starter. If starter passed out, advance. If no eligible player remains, end phase. (Outbid auctioning player may choose a different plant from the current actual market or pass; plants change only via purchases/refills.)
- **Last eligible privilege:** if only one eligible player remains to start, no other player can bid (all others bought or passed out), so choosing any eligible plant buys it at exactly its minimum bid. This is not a separate rule branch; it follows from eligible bidder calculation and must be tested.
- **No-sale rule:** in any round after round 1, if nobody bought a plant, remove the lowest actual plant from the game (`removed`) and replace from the draw stack, re-sorting market. (If the replacement reveals Step 3 card, the auction-phase Step-3 path applies at phase end.) In round 1 every player must buy exactly one plant; if a player somehow cannot afford any plant, engine returns a setup error earlier (with 50 starting Elektro and plants 03–10 this cannot occur in base rules).
- **Step 3 card handling:** as described in §4.4/§4.9; test all three draw sources (Auction refill, Build replacement, Bureaucracy refresh) plus no-sale replacement.

### 4.6 Resource market rules in detail

- **Price ladder:** a resource token on space `s` costs `s` Elektro. The cheapest available token for a fuel is the lowest-numbered space with `count > 0`. Buying removes tokens from that lowest space first, then the next occupied space, etc.; the cost of a batch is the sum of those space numbers for each token in sequence. Tokens are indistinguishable; batch cost is deterministic order-independent for the same starting state.
- **Base fuel configs / initial state:** coal, oil, garbage occupy spaces 1–8 with max 3 per space; uranium occupies spaces 1–16 with max 1 per space. Initial: 3 coal on each space 1–8 (24 total), 3 oil on each 3–8 (18), 3 garbage on each 7–8 (6), 1 uranium on 14 and 16 (2). Total tokens: 24 coal, 24 oil, 24 garbage, 12 uranium. `supplyPool = totals - tokens in all markets`. Aliases (Brazil biogas) keep canonical `GARBAGE` accounting while display labels/icons change; unlock rules (Iberia uranium) remove fuel from setup/Step 1 and seed/enable at Step 2.
- **Buying constraints:** only the active player during their Resources turn; `quantity >= 1`; market exists and matches `lockedMarketId` (if already set); market fuel config allows fuel at current step; enough tokens in that market; enough cash; destination:
  - `PLANT_STORE`: after adding to `player.fuelStore`, `StorageAllocator.isFeasible(fuelStore+new, ownedPlants, compiledRules)` must be true. Resources can only be bought if some owned plant can accept that fuel (hybrid accepts coal/oil; WILD/flux per manifest; no plant of that type rejects `NO_COMPATIBLE_PLANT`; no capacity rejects `NO_STORAGE`). `flux` flexible capacity counts toward feasibility.
  - `WAREHOUSE`: only when warehouse module enabled; `warehouseUsed + quantity <= capacity` and fuel allowed; plant storage capacity not used. Warehouse tokens are not directly usable in production; they can be transferred via `MOVE_WAREHOUSE_FUEL`.
- **Storage allocator:** `StorageAllocator` is a pure bipartite allocation solver over ≤4 plants and 4 fuel types. For each plant, accepted fuel set and capacity units come from `PlantCardDef` + hooks (`storageMultiplier`, flux/wild, storage-plant rules); for hybrid capacity shared by coal+oil; for none = 0. `isFeasible(counts)` uses deterministic augmenting-path/max-flow or small exhaustive greedy with backtracking; `allocationForDisplay` assigns deterministically in seat-plant order for UI pips. This respects free rearrangement at any time without tracking per-plant token identity. Consuming fuel for production reduces `fuelStore`; discarded plant capacity/overflow validated as in §4.5.
- **Warehouse moves:** `MOVE_WAREHOUSE_FUEL` during the actor's Resources turn or before their production; moving into plant store checks feasibility, moving out checks warehouse cap; no cash/action points beyond being the player's accepted action. UI/accessible list mirrors.
- **Batch purchase event:** `ResourceBought` carries per-token unit prices (or succinct price list) and total cost for UI animation/price reflow; engine updates market cells/cash/supply? Tokens move from market to player, not supply. Cash goes to bank (not modeled).
- **End of turn:** `END_RESOURCE_TURN` marks done; can buy zero. No trade between players. Free rearrangement is automatic (aggregate store); no action cost.
- **Resupply (Bureaucracy):** after all players produce (and used fuel has been returned to `supplyPool`), for each market and each fuel in manifest order (default `COAL, OIL, GARBAGE, URANIUM`), compute amount from compiled refill table at `(step, playerCount)` plus rules modifiers (`REFILL_TABLE_OVERRIDE`, fuel unlock, market overrides). Fill spaces from highest to lowest: for uranium spaces max 1, others max 3 (or manifest cap); only spaces allowed for that fuel/config; never above configured space range; take `min(remainingAmount, perSpaceCap - current, supplyPool[fuel])`; subtract from `supplyPool`; stop for that fuel when amount/supply exhausted. Amounts left unfilled due to insufficient supply are allowed (scarcity) and no error. Used/spilled resources are back in supply before this step, so they may be replenished.
- **Korea two markets:** both markets exist for the whole match and share the global `supplyPool` (tokens are physical stock) while each has its own cells/config/refill table. On a player's turn, first purchase must name a market; it locks for that player's entire turn; buying from another rejects. `END_RESOURCE_TURN` works without choosing. UI shows North/South tabs with allowed-fuel/uranium absence labels; accessible table lists both markets.
- **Resource turn order:** reverse `turnOrder` (player with fewest cities / lowest priority buys first, matching base rules). Turn order for resources is the one set in phase 2/first-round exception.

### 4.7 Network, building and market-purge rules in detail

- **City slots:** each manifest city has 3 slots. At Step 1 only slot index 0 is legal (cost 10); Step 2 slots 0–1 (slot 1 cost 15); Step 3 slots 0–2 (slot 2 cost 20). Slot cost is paid for the first free slot within current step capacity; a city with `occupiedSlots >= stepCapacity` rejects `NO_SLOT_AVAILABLE`. A player can occupy at most one slot in a city (`CITY_ALREADY_OWNED` if any slot owner equals them, regardless of network). Slots are filled in order; engine materializes `slotOwners` with nulls; UI shows cost by step.
- **Active regions:** only cities whose `regionId ∈ activeRegionIds` may be built, owned, or powered. Buildings cannot be placed in closed regions; network paths may pass through closed regions? Base map path between active cities could cross unused region cities; connection costs are map edges and rule says players play in chosen areas only; closed areas/cities shouldn't be used as transit? In physical Power Grid, unused regions are out of play; paths likely only within active areas. Engine should build path graph restricted to active region cities/edges for that match (or manifest `closedRegionTransit=false` default). State `CompiledMap` can filter active subgraph per match. Document: paths use only active-region cities/edges; test. (If official allows transit, manifest flag; default false per "play in chosen areas".)
- **Starting network:** if player has no networks, `BUILD_CITY(actorId, cityId, networkId=null)` is allowed in any active city with free slot, costs start slot price only (10 in Step 1; 15/20 if their first city occurs later in Step 2/3), no connection cost, creates network in that city's zone with `homeCityId=cityId`. A player may delay first city to a later round.
- **Expanding (`networkId != null`):** target must not be in any of the player's networks/cities; network must belong to actor; shortest path cost from any city in the network (plus transformer relay anchors for that network if Umspannwerk active) to target city, restricted to active cities and zone if rules isolate zones. `connectionCost = min(shortestPathCost, connectionCostCap)` (cap applies to whole path; if no cap, full path). Total = connectionCost + nextSlotCost; require cash ≥ total. Pay, place slot owner, add target to that network's `cityIds` (if target was not in it). Building "through" cities is allowed: intermediate cities are not added/paid; only target slot cost and path edge costs. Do not require target adjacent to a city; path can pass through occupied/full cities.
- **Path reconstruction deterministic:** `MapGraph.shortestPath` selects minimum total edge cost; ties choose lexicographically smallest sequence by manifest city order then city id; emit `pathCityIds`, `pathEdgeCosts` for FX. Precompute APSP in `CompiledMap` per active region set; if active region subgraph filtering changes distances, precompute on filtered graph per `(mapId, activeRegionSet)` (small cache).
- **Multi-network start (`networkId == null` when player already has networks):** legal only if `MULTI_NETWORK` rule enabled, `networks.size < maxNetworks`, target zone has no existing network for this player when `maxNetworksPerZone=1` (all current maps with zones), target not in any of player's networks, free slot. Cost = target slot price + `newNetworkStartCost`/surcharge per manifest (base start city slot only + surcharge if printed). Creates a separate `NetworkState(zoneId=target.zone, homeCityId=target, cityIds={target})`; networks never merge. If target zone already has player's network, `networkId=null` start rejects `WRONG_ZONE`/`NETWORK_LIMIT`; UI must pass `networkId` to expand. For UK/Ireland, Japan, Australia, Indian Subcontinent the manifest has zone IDs and no cross-zone edges; on non-multi-network maps `networkId=null` with existing network rejects `NETWORK_LIMIT`.
- **Transformer station (Umspannwerk):** during Build turn, if module enabled and player has not placed theirs, `PLACE_TRANSFORMER(actorId, cityId, networkId)` pays path cost only from that network to a reachable active city (cap applies) and records `TransformerPlacement(networkId, cityId)`; city may be full/occupied; does not consume a slot, does not count as connected/powered city, does not block others' slots; acts as an additional connectivity anchor for that network's future builds (and its path previews) for the rest of the game. Rejects unreachable/wrong network/reuse. Transformer state is in `modules.transformerByPlayer`.
- **After each accepted city build:**
  1. Emit `CityConnected`/`HousePlaced` with path/slot/cost/network/new count/cash; update `lastRoundPowered`? no, only Bureaucracy updates that.
  2. **Market purge (immediate, cascading):** let `maxCities = seats.maxOf { it.connectedCities }`. While there is an available-market plant with `number <= maxCities` (available = `plantMarket.actual` in steps 1–2; all `actual` in step 3; future row is never purged):
     - choose the eligible plant with smallest number (tie id); remove it from market to `removed` (out of game).
     - if `step == STEP_3`: draw top of `drawStack` if nonempty and insert/sort into `actual` (up to manifest market size; if empty market shrinks); continue loop (step-3 plants high; loop safe).
     - else draw top of `drawStack`; if it is Step-3 sentinel: execute Step-3 path B immediately — remove sentinel + lowest current actual plant to `removed`, no replacements; shuffle remaining `drawStack + retiredStack` with deterministic Step-3 shuffle; move remaining actual+future plants (after removing lowest) into step-3 `actual` (sorted, all available), clear `future`/flag; set `step=STEP_3`; emit `StepChanged(source=BUILD)`. Stop purge loop and record that Step 3 starts phase 5 (Bureaucracy). (If this happens during Build, subsequent builds this phase use Step 3 slot 3/cost 20 and all-available market; the "second city slot" step 2 cannot start once step 3 is active.)
       - if drawn plant is normal: insert/sort market (actual 4/future 4 for steps1–2) and continue loop (the new plant could itself be ≤ maxCities → cascade).
     - if drawStack empty in steps1–2 and sentinel never found (should only happen malformed): stop purge after removal.
  3. **End trigger:** if any player's `connectedCities >= endTriggerCities` (17), set `endTriggered=true`, set `buildPhase.endTriggered=true`, emit `EndTriggered` once (idempotent). Do not switch to GAME_OVER yet; remaining players complete their Build turns.
- **Step 2 deferred trigger:** at the end of the Build phase (after all players end, and only if `!endTriggered`), if `step == STEP_1 && maxCities >= step2Threshold (10 / 7 / 7 / 6 / 5 for 2–6 players)`: set step=STEP_2; remove lowest actual plant to `removed`; draw replacement from top of drawStack (if sentinel: Step-3 path B; no normal replacement; remove sentinel+lowest actual; shuffle; move to step3 market; set step=STEP_3); otherwise insert/sort, emit `StepChanged(source=BUILD_END)`. This happens before Bureaucracy; Step-2 slot capacity/cost applies next round's Build (the current Build phase is already over), and Step-2 resource refill table applies to this round's Bureaucracy.
- **Step 2/3 slot availability:** engine derives capacity/cost from `state.step` at action time. Step 3 triggered during Build changes slot 3 legality for later Build actions in the same phase (manifest rule; test).

### 4.8 Bureaucracy production, payout, resupply and market refresh

**Production action (`PRODUCE_ELECTRICITY` / `SKIP_PRODUCTION`)**

1. **Actor and ownership checks:** active player in `BureaucracyPhaseState.order`; not already in `done`; every activated `plantId` exists in actor's `ownedPlants`, appears at most once in `activations`; `espionageUse` only when `ESPIONAGE` module compiled and unused.
2. **Per-plant fuel validation:**
   - `SPECIFIC(fuel, n)`: `fuelMix` must equal `{fuel: n}` and using `useStoredCharge=0` unless plant is a storage power plant.
   - `HYBRID(a, b, n)`: `fuelMix` keys ⊆ {a,b}, sum(n) = n, each ≥0.
   - `WILD(allowed, n)`: keys ⊆ allowed, sum = n, respects `canMix` if manifest forbids mixing.
   - `NONE` (eco/fusion): `fuelMix` must be empty.
   - Storage power plant (Speicherkraftwerk): activation can consume `useStoredCharge` from `storageUnitsByPlant` up to capacity and remaining fuel need, or use normal fuel per its `PlantCardDef`/module params; charge generation uses `CHARGE_STORAGE_PLANT` during Resources.
   - Flexible/flux plants use the `WILD` requirement authored in their card manifest; the engine never looks up a special plant id.
3. **Virtual plant from espionage:** `espionageUse(targetPlayerId, targetPlantId)` requires spy available, target owns that plant, fee ≤ actor cash, borrowed capacity/fuel config within manifest caps (`maxBorrowedCapacity`, `fuelPaidBySpy`, target usability flags). The actor pays fee and required fuel from own `fuelStore`; target's plant is never modified or consumed; borrowed capacity can be used only for this production, not future rounds. Consume spy token. If manifest permission differs from `BORROW_PLANT_FOR_ROUND`, its hook produces the same `ProductionPlan` extension without changing the core action shape.
4. **Fuel availability:** sum required fuel across all activations (+ borrowed plant if actor pays its fuel) per `FuelType` must be ≤ `actor.fuelStore[fuel]`. Warehouse stock does not count (`RESOURCE_WAREHOUSE.usableForProduction=false`). Plant storage is aggregate; `StorageAllocator` already guarantees the current store was feasible; after consumption the remainder necessarily is still feasible (feasibility is downward-closed). Reject `NOT_ENOUGH_FUEL` otherwise.
5. **Capacity and region constraints:** determine feasible powered-city maximum:
   - **Unconstrained maps:** `capacity = sum(activatedPlant.capacityCities) + borrowedCapacity`; `maxCities = min(capacity, actor.connectedCities)`.
   - **Maps with `REGION_POWER_CONSTRAINT`:** each activated/borrowed plant supplies its `capacityCities` capacity; each owned city belongs to a region; a plant's `typeTags` must match the region's allowed `PlantTypeTag` set (a plant with multiple tags can serve a region if any tag is allowed, or manifest specifies exact match); run `RegionAllocationSolver.maxFlow` from source → plant (cap = capacity) → allowed regions (infinite) → sink (cap = # actor's owned cities in that region). `maxCities = maxFlow`. The deterministic flow result also produces a region assignment for log/UI inspector; ties use region order then plant order. Changing plant subset can change max.
   - Borrowed plant capacity uses its own `typeTags`; transformer cities never count as powered cities.
6. **Requested cities:** `poweredCities` must be `0..maxCities` (reject `EXCESS_POWER` if > max). The player may deliberately power fewer cities to conserve fuel; excess capacity is wasted. `SKIP_PRODUCTION` == `{activations=[], poweredCities=0}` and still earns the 0-city payout (base 10 Elektro).
7. **Apply:** subtract consumed fuel from `actor.fuelStore`; return consumed fuel tokens to `supplyPool` (used resources are not destroyed; they re-enter the bank supply); reduce storage charge units used; deduct spy fee from cash; pay `payoutTable[poweredCities]` (manifest table, base values below); add payout to cash unless a rule hook modifies it (Fabled/Stock); set `lastRoundPowered`; append `ProductionRecord`; mark actor done; emit `BureaucracyProduction(playerId, activations, poweredCities, payout, consumedFuel, regionSummary)` and, if `poweredCities > 0`, per-plant activation effects. No fuel is moved between players; no plant is discarded.

**Base payout ladder** (compiled manifest table; default from rulebook): `0→10, 1→22, 2→33, 3→44, 4→54, 5→64, 6→73, 7→82, 8→90, 9→98, 10→105, 11→112, 12→118, 13→124, 14→129, 15→134, 16→138, 17→142, 18→145, 19→148, 20→150`. Because the game ends after the Build phase whenever any player reaches 17 connected cities, normal Bureaucracy production sees at most 16 cities; entries above 16 are retained for completeness/module edge cases. Override via manifest only if a map sheet changes the ladder.

**After the last player produces**

1. **Post-payout hooks:** run deterministic module hooks (`onPostPayout`) — e.g., `TAX_COLLECTOR` computes levy per manifest (default after payouts, target mode highest cash with tie-break by turn order or manifest; amount from rate table, capped at target's cash so cash never negative; deduct to bank and add to `taxCollectedByPlayer` + event/log); Fabled payout modifiers; Stock dividends. Hook order is sorted by `(moduleId ordinal, RuleKind ordinal)` and cannot introduce nondeterminism.
2. **Resource resupply:** capture `refillStep = state.step`; for each resource market in manifest order and each fuel in `FuelType.entries` order:
   - determine amount = compiled refill table for `(refillStep, playerCount)` + overrides; skip fuels not enabled at `refillStep` (e.g., Iberia uranium before Step 2); use market-specific refill params for Korea markets;
   - fill from highest allowed space downward using that fuel's config (`maxSpace`, `perSpaceCap`; uranium max 1, others max 3 by default; spaces 1–8 for coal/oil/garbage, 1–16 for uranium unless overridden);
   - move up to `supplyPool[fuel]` tokens from the global bank into empty space slots; if supply runs out, refill partially and continue (no failure).
   - emit `ResourceMarketRefilled(marketId, fuel, placedBySpace, shortfall)` and log. Base ordering means used resources returned to supply during production are available for this refill.
3. **Market refresh:** perform in a pure helper with a captured `stepBeforeRefresh = state.step`:
   - **If `stepBeforeRefresh < STEP_3`:** draw/retire logic: remove highest-numbered plant from `future` (if any) to `retiredStack`; draw top card of `drawStack`. If draw is a normal plant, insert/sort market to actual 4/future 4 and emit `MarketRefreshed`. If draw is Step-3 sentinel → **Path C:** remove sentinel and the lowest-numbered plant from `actual` to `removed` (no replacements); combine remaining `actual + future` plant cards, sort them ascending, put all into `actual` (up to 6), `future = empty`, `step3CardInMarket=false`; shuffle `drawStack + retiredStack` with deterministic Step-3 shuffle into new `drawStack`; `retiredStack=empty`; set `step=STEP_3`, `pendingStep3NextRound=true`; emit `StepChanged(source=BUREAUCRACY, startsNextRound=true)`. Resupply in step 2 above already used `stepBeforeRefresh` (Step 2) as required for a phase-5 draw.
   - **If `stepBeforeRefresh == STEP_3`:** remove lowest-numbered plant from `actual` to `removed`; if `drawStack` is nonempty draw top and insert/sort into `actual` (up to manifest step-3 market size, default 6); if deck is empty, market simply shrinks with a `DECK_EMPTY` note; emit `MarketRefreshed`. `retiredStack` should already be empty.
   - Apply `onMarketRefresh` hooks (e.g., Russia extra remapping if configured; no hardcoded map branches).
4. **Round rollover:** if `pendingStep3NextRound` was set, clear the flag (step is already STEP_3 and next round's ORDER/announcement notes Step 3); increment `round`; phase=`ORDER`; `PowerGridPhaseMachine.resolveOrder` computes `turnOrder`; phase=`AUCTION`. Logs include round/step transition. No end check here; game end only after Build.

### 4.9 Step 1/2/3 transitions — exact consolidated contract

| Transition | Trigger | Mandatory state changes | Market / deck effects | When effective |
| :--- | :--- | :--- | :--- | :--- |
| **Step 1** | Match start | Slot capacity 1/city; slot cost 10; Step-1 refill table; active cities only | Initial market 4 actual/4 future; resource setup; base draw stack with plant 13 on top and Step-3 card at bottom | Immediately |
| **Step 2** | After Build phase ends, if `step==STEP_1` and `!endTriggered` and max connected cities ≥ `step2Threshold` (`10 / 7 / 7 / 6 / 5` for 2–6 players); manifest may override via `STEP2_OVERRIDE` | Once only: `step=STEP_2`; second slot becomes legal (cost 15); Step-2 refill table for this round's Bureaucracy; emit `StepChanged`/log; no retroactive slot changes | Remove lowest-numbered actual plant to `removed`; draw top of `drawStack` and insert/sort. If drawn card is Step-3 sentinel, execute Step-3 **Path B** instead (below) rather than normal replacement | Before Bureaucracy of that round (Build phase is already finished; second slots are used starting next round unless Step 3 triggers within this Build phase from a purge draw) |
| **Step 3 Path A** | Step-3 sentinel drawn during a **market refill in AUCTION** (purchase or no-sale replacement) | Sentinel is placed as highest future card (`step3CardInMarket=true`); auctions continue; at end of Auction remove sentinel + lowest actual to `removed`; remaining actual+future plants become step-3 market (≤6, all available, `future=[]`); clear flag; shuffle `drawStack + retiredStack` with deterministic Step-3 RNG; `step=STEP_3`; slot capacity 3/cost 20; Step-3 refill table applies to this round's Bureaucracy | No replacement for removed sentinel/lowest; auction market becomes single all-available row; retired high plants return into draw stack | Step 3 starts at phase 3 (`RESOURCES`) of the same round |
| **Step 3 Path B** | Step-3 sentinel drawn during **BUILD** replacements (market purge or Step-2 replacement) | Immediately remove sentinel + lowest actual to `removed`; no replacements; remaining actual+future plants become step-3 market (≤6, all available, `future=[]`); clear sentinel flag; shuffle `drawStack + retiredStack` with deterministic Step-3 RNG; `step=STEP_3`; slot capacity 3/cost 20; `step3CardInMarket=false`; emit `StepChanged(source=BUILD)`; purge loop stops | Same market collapse; retired stack consumed into new deck. If this occurred during a city build, subsequent Build actions this phase see step-3 slots/prices | Step 3 starts at phase 5 (`BUREAUCRACY`) of the same round; its resupply uses Step-3 table |
| **Step 3 Path C** | Step-3 sentinel drawn during **BUREAUCRACY market refresh** (`stepBeforeRefresh < 3`) | Resupply already ran using the prior step (Step 2). Remove sentinel + lowest actual to `removed`; no replacements; remaining actual+future become step-3 market (≤6, all available, `future=[]`); clear flag; shuffle `drawStack + retiredStack` with deterministic Step-3 RNG; `step=STEP_3`; `pendingStep3NextRound=true`; emit `StepChanged(startsNextRound=true)` | Market refresh replaces normal retire/refill for that round; Step 3 resource refill table applies starting next round | Step 3 starts at phase 1 (`ORDER` → `AUCTION`) of the next round; current round's Bureaucracy resupply used Step 2 one final time |
| **Step 3 ongoing** | Already in STEP_3 | Market always all-available (≤6); third slot cost 20; Step-3 refill table; buy/sell/purge use step-3 rules | Purchase draws replacement from draw stack into actual up to 6; Bureaucracy refresh removes lowest actual and draws replacement; if draw stack empties, market may shrink and no error | Immediate |

- **Sentinel representation:** `PlantMarketState.drawStack` may contain reserved sentinel id `__STEP3_CARD__`; it is never a plant id, never inserted into a purchase row, never serialized as a card definition. `step3CardInMarket` records it while temporarily at the rack in Path A. When a shuffle consumes the sentinel, it is removed from all stacks.
- **Deterministic Step-3 shuffle:** `drawStack` order = deterministic shuffle of `(remaining drawStack plants + retiredStack)` using `Random(seed xor 0x53544550_33L xor (actionCounter * 1_000_003L) xor (round * 97_409L))`; Kotlin's deterministic `Random` implementation and input list ordering (stable sort by card id before shuffle) are required to reproduce tests across processes. No hash-map iteration is used for the input list.
- **Removed cards:** cards discarded by no-sale, market purge, Step-2 retire, Step-3 retire, Step-3 collapse, or fourth-plant discard go to `plantMarket.removed`; they are out of the game (not retired) and included in plant conservation tests. `retiredStack` is only for future-row plants removed in Bureaucracy; it returns at Step 3.
- **Step-2 plus Step-3 in same round:** if a Build purge triggers Path B, `step` is already STEP_3; the deferred Step-2 trigger condition checks `step==STEP_1` and is skipped. If end trigger occurs during these builds, final scoring still runs after all players finish Build; no Bureaucracy.
- **Rule hooks:** `STEP2_OVERRIDE`, `STEP3_OVERRIDE`, `SLOT_COST_OVERRIDE` read thresholds/market sizes/table overrides; the transition sequencing above is universal and covered by state-machine tests. Central Europe's step 2/3 changes are data rows for thresholds/costs/refills, never separate code paths.

### 4.10 End trigger, final scoring and tie-breakers

**End trigger**

- The end condition is checked as soon as any city build updates connected-city counts: if any player has `connectedCities >= endTriggerCities` (17 default; manifest override only if a printed map says otherwise), set `endTriggered=true` and emit `EndTriggered` once. This does **not** immediately freeze the table: every player completes their remaining Build turn in reverse order (including building more cities, paying costs, purging market); no Resources, plants, or new Bureaucracy occur after Build ends (no more purchases at end).
- At the end of Build (after all players call `END_BUILD_TURN`):
  - if `endTriggered`: skip Step-2 start and Bureaucracy; compute final scores and set phase `GAME_OVER`; emit `GameOver`; final round payouts are not made.
  - else: normal Step-2 check/Bureaucracy path.
- A player can cross 17 during their Build turn and continue building if they have cash; other players also get their Build turns. This is required for fairness because final score uses networks/plants/resources at the end of phase 4, and cash spent changes tie-breaks.

**Final scoring (no fuel spend, no payout)**

1. For each player compute `maximumPowerableCities(player, state)`:
   - Enumerate all subsets of the player's owned plants (base max 4; plus module virtual borrow options if enabled; validator bounds combinable plants to ≤8 to keep 2^n small) and feasible hybrid/wild fuel mixes using current `fuelStore`, storage plant charge units, Fabled modifiers, and `StorageAllocator` feasibility. Warehouse fuel is excluded where module says not usable.
   - For each feasible subset compute capacity via `RegionAllocationSolver.maxFlow` if `REGION_POWER_CONSTRAINT` exists, else `min(connectedCities, sum capacities + module additions)`.
   - Take maximum powered cities; deterministic tie-break selects subset with fewer fuel units used then lexicographic plant ids (only for reporting; score uses count). If Stock Companies module is active, the manifest `STOCK_COMPANIES_MODE` score mode runs its net-worth formula over company holdings instead of/in addition to standard scoring (documented in its handler; default remains powered/cash/cities).
   - No fuel is actually consumed; subsampling here is a pure feasibility calculation.
2. **Ranking (standard rules):** sort by `(poweredCities desc, cash desc, connectedCities desc)`.
   - If two or more players are identical on all three, they share the same rank and are co-winners (e.g., rank 1 shared; next rank after ties uses competition ranking; UI shows "Shared victory"). No further hidden tie-break exists.
   - `tiebreakKey` is recorded when a later key actually decided order: `"MOST_POWERED_CITIES"` normally, `"MOST_CASH"` when cash splits equal powered, `"MOST_CITIES"` when connected cities splits equal powered+cash, `"SHARED_VICTORY"` when all equal.
   - If a module changes score mode (Stock Companies net worth), its deterministic tie order is specified in module manifest; UI displays net-worth components as well.
3. Emit `PlayerFinalScore` list with rank/shared/shared components; cap log summary; phase `GAME_OVER`; no `PRODUCE_ELECTRICITY`/resource/building actions allowed. VM publishes match completion stats for achievements (`poweredCities`, `connectedCities`, `winner`, `shared`, `mapId`, modules count, etc.).

**Tie-breakers at a glance**

| Context | Order |
| :--- | :--- |
| Initial player order (round 1) | Seeded random shuffle of seat ids (`Random(seed)` with deterministic salt) |
| Round player order (standard, round ≥2 and after first auction) | Connected cities desc → highest owned plant number desc → previous order position → seat index |
| First-round post-auction reorder (base rule) | Highest owned plant number desc → previous order position → seat index (no cities yet) |
| Resource/Build phase actor order | Reverse of current `turnOrder` |
| Bureaucracy actor order | Current `turnOrder` |
| Player order when `PLAYER_ORDER_AFTER_AUCTION` applies | Computed after auction using connected cities desc → highest plant number desc (or manifest parameter); applied to subsequent phases |
| Auction winner tie | No tie: unique highest bid; ties impossible because raise must be strictly higher |
| Final winner | Maximum powered cities → most remaining cash → most connected cities → shared victory if identical |
| Tax collector target tie | Manifest `tieBreak` (default current `turnOrder` position) |

### 4.11 2–6 player rules table

| Players | Active regions (default base; adjacent) | Max owned plants | Cities to end | Step-2 threshold | Starting cash | First round mandatory plant auction | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 2 | 3 of 6 | 4 | 17 | 10 cities | 50 Elektro | Yes, each player buys one | Three contiguous regions active (official Power Grid rulebook); robots may fill to 2–6 seats. |
| 3 | 3 of 6 | 3 | 17 | 7 | 50 | Yes | Three contiguous regions active (official Power Grid rulebook). |
| 4 | 4 of 6 | 3 | 17 | 7 | 50 | Yes | Four contiguous regions active (official Power Grid rulebook). |
| 5 | 5 of 6 | 3 | 17 | 6 | 50 | Yes | Five contiguous regions active (official Power Grid rulebook). |
| 6 | 5 of 6 | 3 | 17 | 5 | 50 | Yes | Five contiguous regions active (official Power Grid rulebook); full turn loop supports 6 actors. |

- The active-region count/adjacency, max plants, end thresholds, starting cash, and table rows are all manifest/base-rule data (`BaseRulesManifest`), validated per player count; default values above follow the official Power Grid setup table (`3 / 3 / 4 / 5 / 5` contiguous regions for 2–6 players on 42-city boards; compact 20-city templates expand contiguously as needed so `END_GAME_CITIES` remains reachable). Expansion maps override via `ACTIVE_REGIONS`/rule params; engines must handle `regionCount` from manifest (e.g., Northern Europe).
- **2-player adjustments:** both players may own up to 4 plants before discarding; use 3 adjacent active regions; 17-city end still applies; all other auction/resource/build/bureaucracy/tie-break rules are identical. Refill table columns use player count 2.
- **Robots and bots:** seats count toward `playerCount` (regions/refill columns) and participate in every phase/order/tie-break; human and Smart Bot seats use identical rules. Robots cannot receive disconnect grace. A game with only robots/humans can be simulated deterministically; at least 2 total seats are required and ≤6 total seats.
- **First-round behavior:** no cities exist initially; Auction phase must end with every player owning one plant (round 1 `PASS_AUCTION_TURN` forbidden; last eligible takes min); after first auction order is re-sorted by highest plant number (base exception); Resources and Build run reverse of that order; first city may be placed in any active region (no starting city pre-placement) at slot cost 10, no connection cost.
- **Refill tables:** base refill quantities by `(step, playerCount)` are stored in `base_rules.json`; every new map/module must declare or inherit them; tests assert table completeness for players 2–6 and steps 1–3. No table values are hardcoded in phase logic.

### 4.12 Player order and turn-order algorithm

`resolveOrder(state, compiledRules, reason)` is pure:

- If manifest `PLAYER_ORDER_AFTER_AUCTION` applies to this phase and this round: sort by connected cities desc, then highest owned plant number desc, then previous turn order position, then seat index. (For the first round before any cities, only plant numbers/previous position apply.)
- Else if round == 1 and this is the initial ORDER phase: use the seeded initial random order from setup (no cities/plants yet).
- Else: sort by connected cities desc → highest owned plant number desc → previous turn order position → seat index. `previous order position` is stored from the prior `turnOrder`; seat index breaks any remaining tie.
- `highest owned plant number` uses the printed plant number (not card id, not count); a player with no plant is 0; duplicate numbers possible across decks/modules break by card id for deterministic comparison (compare sorted owned plant numbers descending lexicographically).
- Emit `PlayerOrderChanged(order, reason)` whenever order changes; UI updates active-player markers and reverse-order banners. `firstPlayerId = turnOrder.first()`; `reverseOrder = turnOrder.reversed()`.
- In first round after Auction phase end (standard/base and also when after-auction timing is only for phase order), re-sort by highest plant number descending as the base first-round exception; subsequent rounds use cities/highest plant.
- Turn-order changes never move resources, cities, or pending production; they only affect who acts next and reverse phase order in future phases.

### 4.13 Bot heuristics (`PowerGridBotAi` / `PowerGridSmartBotEngine`)

`PowerGridSmartBotEngine.nextAction(state, actorId)` returns **one** legal action or `null` at GAME_OVER; VM bot loop applies it and repeats until a human actor is active or game ends. Bots see only their information? Power Grid is perfect information with hidden decks; bot receives actor's view plus public state; it must not inspect hidden `drawStack`/`retiredStack` except counts (simulation tests may use full state for setup; action policy must be based on public state and known manifest, not hidden card identities). Use `PowerGridQueries.publicViewForBot(state, actorId, compiledContent)`.

**Shared valuation primitives (pure, deterministic)**

- `plantValuation(card, state, actor, difficulty)`:
  - `capacityValue = card.capacityCities * marginalCityValue(actor, cityCount)`, where marginal city value reflects payout step gains and closeness to 7/17 thresholds;
  - `fuelCostEstimate = expectedFuelCost(card.fuel, marketState, difficulty)` using current/future resource prices; eco/fusion cost 0; hybrid uses cheaper mix; flux uses cheapest allowed;
  - `specialValue`: manifest per-plant tags (eco earlier, storage charge, Russia trade-in etc.) with generic rule heuristics; no per-card ids;
  - `neededCapacity = max(0, targetNetworkSize - actor's current capacity + retiringOldCapacity)`; `reserve = cashReserve(actor, difficulty)` (enough for next connection + fuel); `maxBid = (capacityValue + specialValue - fuelCostEstimate - reserve).coerceAtMost(actor.cash)`. Level 1 uses face capacity and min bid only; level 2 adds one-round reserve; level 3 adds opponent denial, two-round payout, step timing, and resource scarcity.
- `cashReserve(actor, difficulty)`: minimum cost of the cheapest reachable next city + next-round fuel needs, reduced at endgame (if 17 reached or bot can win by powering); deterministic tie-break by cheapest city then id.
- `networkTarget(actor, difficulty)`: target city count = `min(available active cities for actor, max(actor.connectedCities + legalBuildsAffordable, capacityGoal))`; level 1 grows greedily; level 2/3 plan to match plant capacity and payout thresholds; bots may stop building if cash reserve would break.

**Phase heuristics**

- **Auction:**
  - If bot must buy (round 1) or sees a plant with `maxBid > minBid`, when it is eligible to start choose the plant/row with best `plantValuation - minBid`; opening bid = min bid (or +1 if last-player not applicable and it wants to signal? no reason; start at min bid to minimize price; level 3 may open above min to deter low-cash rivals only if `maxBid - opening > value margin`, deterministic); if currentStarter and no profitable plant, `PassAuctionTurn` (unless round 1 → choose best affordable plant).
  - When asked to bid on current plant, compute `maxBid`; if `currentHighBid + 1 <= maxBid` and estimated final value remains positive after overbid, bid `currentHighBid + 1` (or +5 at level 3 when denial matters and cash allows); else `PassBid`. Never bid more than cash or reserve; never bid if plant is ineligible. Last eligible: `StartAuction(plant, min)` auto-wins.
  - On over-cap purchase, discard lowest-valuation owned plant (never the newly purchased best plant unless tie and protected manifest), spill minimal fuel to satisfy storage; deterministic tie.
- **Resources:**
  - Determine desired activations for the upcoming round: for each owned plant, marginal payout contribution vs fuel market cost; prioritize plants needed to power `targetPowered = min(networkTarget, totalCapacity)`; estimate desired fuel mix using `StorageAllocator`/productions.
  - Level 1 buys exact fuel for all currently owned plants with available capacity, cheapest marginal token first, until cash reserve/need reached; level 2 buys for min(network target, capacity) and keeps 1 fuel buffer when prices are low; level 3 looks ahead for refill/scarcity/step changes and hybrid substitution, buys cheapest fuel that fills a feasible activation; evaluates storage warehouse moves if module enabled; Korea picks market that yields lower total batch cost for desired basket and locks it.
  - Uses `EvaluatePurchase` pure simulation of batch marginal cost (cash, storage feasibility, plant compatibility, flux wild rules); buys one fuel at a time (or batch) until no positive-value purchase; then `EndResourceTurn`. If no purchase needed, ends immediately. Never buys fuel with no compatible plant capacity; never spends below minimum build reserve unless it cannot power current cities and must boost payout.
- **Build:**
  - Enumerate legal candidate actions: every free-slot city in active regions, for each own network or a legal new network; compute cost via engine query (`connectionCost + slotCost + surcharge`), payout gain from adding city(s) (payout table marginal + capacity), denial/blocking score (how many free slots/cities opponent networks would lose, especially in step 1/2), path/region synergy, remaining cash after build vs reserve. Level 1 greedily takes cheapest positive-payout city until cash reserve; level 2 compares payout/cost and keeps reserve for resources; level 3 values 7/17 thresholds, opponent denial, multi-network maps (Japan/UK/Australia), and stopping to trigger 17 only when final-power estimate is winning.
  - If no profitable/legal build or cash too low, `EndBuildTurn`; if module build action improves position (transformer connecting to bottleneck, etc.) score through manifest hook values, else skip.
  - Deterministic ordering: highest score; ties lower cost, lower distance, manifest city order, cityId. Bot does not know hidden deck order; it may count remaining deck size/step status and known retired counts only.
- **Bureaucracy:**
  - Enumerate feasible activation subsets and hybrid/wild mixes (≤4 plants usual; cap 2^n per manifest ≤8); if region constraints exist use `RegionAllocationSolver`; value each plan = payout(now) + lookahead fuel shadow value (level 2/3) - spy/charge cost; choose max; for tie prefer fewer fuel units then lexicographic plant ids. Level 1 maximizes current payout only; level 2 reserves scarce fuel if next-round marginal payout offsets; level 3 plans two rounds ahead and may underpower by 1 city if fuel conservation increases expected total payout/win probability deterministic formula (no probabilities; evaluate public state).
  - Use `SKIP_PRODUCTION` if no legal positive plan; trigger Fabled/espionage only when manifest-valued benefit exceeds cost and action timing legal.
  - **Stock Companies / Fabled module hooks:** bots use deterministic manifest valuation (share price vs dividends/net worth); buy shares when expected net worth return positive and cash > reserve; trigger active fable when value positive; never perform illegal module action; fall back to standard loop otherwise.
- **Difficulty levels:**
  - Level 1 ("Smart I"): greedy immediate payoff, no opponent modeling, no lookahead beyond current phase, conservative bids (max valuation - reserve but ignores scarcity).
  - Level 2 ("Smart II", default): one-round lookahead, reserve for next city/fuel, basic denial, hybrid cost minimization, step awareness.
  - Level 3 ("Smart III"): two-round lookahead, market price/refill anticipation without hidden deck peeking, city denial/blocking, endgame 17-race valuation, module combos, multi-network optimization.
- **Determinism and termination:** no `Random`, no wall clock, no iteration over unordered maps; every tie-break explicit. `PowerGridSmartBotEngine` returns `PowerGridAction?`; bot loop has safety cap `MAX_BOT_ACTIONS_PER_MATCH = 20_000` and logs/returns error if exceeded (tests fail). Bots are validated by engine; if a chosen action is rejected due to a bug, loop must not spin (test catches; fallback `End...` action only if legal).
- **Robot seats:** `ROBOT_SEATS` assigns `isRobot=true`, `botLevel` profile (1–3) from manifest per seat; same `PowerGridBotAi`; they never receive human disconnect grace and never show "Reconnecting"; UI labels "Robot I/II/III" localized; they count as players for regions/refill/turn order.
- **Bot takeover:** when `DisconnectGraceCore` expires, VM sets seat `isBot=true` (a human who became Smart Bot) and the loop uses `PowerGridBotAi` at that seat's `botLevel` (default 2 or saved draft). On human reclaim, `isBot=false`; if bot is mid-delay, cancel job before state mutation; if bot already applied an action, keep it and let human act next; never double-apply.

### 4.14 `DisconnectGraceCore` integration (`PowerGridDisconnectSupport`)

Mirror the Wingspan/Mars pattern; timing/lifecycle policy delegates to `com.example.core.multiplayer.DisconnectGraceCore`.

```kotlin
object PowerGridDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS // 90_000L
    data class DisconnectRecord(val playerId: String, val disconnectedAtMs: Long)

    fun markDisconnected(records: Map<String, DisconnectRecord>, playerId: String, nowMs: Long): Map<String, DisconnectRecord>
    fun evaluateTimeouts(state: PowerGridMatchState, records: Map<String, DisconnectRecord>, nowMs: Long):
        Triple<PowerGridMatchState, Map<String, DisconnectRecord>, Set<String>> // newly taken over ids
    fun markReconnected(state: PowerGridMatchState, records: Map<String, DisconnectRecord>, playerId: String, restoreHumanSeat: Boolean = true):
        Pair<PowerGridMatchState, Map<String, DisconnectRecord>>
    fun remainingSeconds(records: Map<String, DisconnectRecord>, playerId: String, nowMs: Long): Int?
}
```

- `markDisconnected`: ignore non-human seats (`isRobot` or lobby bot seats; records only for human seats), ignore duplicates, delegate `DisconnectGraceCore.markDisconnected(nowMs)`. Convert core `Record` types at boundary as existing games do.
- `evaluateTimeouts`: build core records; call `DisconnectGraceCore.evaluateTimeouts(..., removeOnExpire = true, gracePeriodMs = RECONNECT_GRACE_MS)`; for each newly expired id set that player's `isBot=true` in immutable state (if not already), emit/track takeover set; prune expired records. Timeout boundary uses core `>=` so 89_999 ms remains grace, exactly 90_000 ms expires. Robots excluded; human seats that were lobby bots are not in records.
- `markReconnected`: remove record via core; if `restoreHumanSeat` and player is a human-origin seat currently `isBot` due takeover and not `isRobot`, set `isBot=false`; return state/records. The seat's cash/plants/network/fuel/order remain untouched; no state reset or penalty. If it is their turn while taken over, bot can act; if human reconnects before bot's delayed action executes, VM cancels pending bot job and lets human act immediately. If bot already made an accepted action before reconnect, that action stands and human takes over from the resulting state.
- **ViewModel wiring (all modes):**
  - Maintain `humanPlayerIds: Set<String>` from lobby roster (all non-bot/non-robot seats); seat ids map to online uid/nearby endpoint.
  - `disconnectTickerJob`: runs only while `disconnectedRecords` non-empty (1 s cadence; immediate tick at markDisconnected); computes remaining seconds/badges via `DisconnectGraceCore.hudBadgeFor(disconnectedAtMs, botTakeoverActive = seat.isBot, nowMs)`; updates UiState and calls `evaluateTimeouts`; on new takeover commits state (and broadcasts in Nearby/Online), logs, and lets bot loop act. Ticker cancels when records empty/ON_STOP.
  - `botJob`: single active coroutine; selects active actor; if seat.isBot/isRobot and phase needs player action, compute `PowerGridSmartBotEngine.nextAction`, delay ~250 ms for visible pacing (0 in debug/simulation), apply action, publish events/state, repeat; cancel immediately on seat reconnect, leave/termination, or ViewModel clear. For local Pass & Play, bots act only for non-human seats; human hotseat turns never require grace (no network disconnect); rotating/backgrounding local play does not trigger bot takeover.
  - **Pass & Play:** no grace records; all humans share device; VM exposes events/state; optional handoff banner when active handler changes (privacy not needed in Power Grid because public info; hidden deck never shown).
  - **Nearby P2P:** host is authoritative engine; guest human disconnects detected from `NearbyConnectionsManager` endpoint disconnects → `markDisconnected` on host; host broadcasts state/events; guest reconnect endpoint maps to same playerId → `markReconnected`; host sends full redacted snapshot and pending grace state; guests never run engine; robot/Smart Bot turns on host loop. If host disconnects, follow existing platform host-leave/termination flow (`HostLeaveOrTerminateDialog`/room lifecycle); no new migration protocol invented here.
  - **Online Firestore:** host-authoritative; presence heartbeat marks missing human seats disconnected (using existing repository conventions); host runs grace ticker and bot loop; state updates written via `PowerGridStateCodec.toFirestoreBoardState` redacted + public events + revision; reconnecting client's uid maps back to seat id, clears record, restores human control (`isBot=false`), receives current snapshot; a client whose grace expires sees "Smart Bot" badge and their own actions are rejected by host until reclaim (reclaim automatically permitted via core `canReclaimSeat` for replaced-from-human seat; UI shows Reclaim / Resume). Auth remains Google Sign-In only; host verifies `OnlineActionEnvelope.senderUid` maps to `actorId`.
  - **HUD badges:** `connectedRecords`/`isBot` feed `GuildTopHud`/rivals list; badge labels come from `DisconnectGraceCore.hudBadgeFor(...).labelEn/labelFa` with Persian digits; `isBot && !isRobot && humanPlayerIds` shows "Smart Bot takeover"; `isRobot` shows "Robot"; online/pass-and-play connected humans show nothing/reconnecting countdown only for disconnected. Robot seats are excluded from core records.
  - **Persistence:** local active match save stores full state (`encodeState`) with gameId `power_grid`; disconnect records are session-only (not persisted across app restarts for fairness; on process death rooms follow existing repository recovery). For online/Nearby, room state recovery uses redacted snapshot + host authority; no private card hands exist.

### 4.15 Moshi codec, redaction and Firestore/Nearby wire shape

`PowerGridStateCodec` follows Wingspan's explicit wire-DTO pattern (domain model stays clean; enums as strings; validation on decode). Exact API:

```kotlin
object PowerGridStateCodec {
    const val ENGINE_TAG = "POWERGRID_V1"
    const val CONTENT_VERSION = 1
    data class DecodedState(val state: PowerGridMatchState, val revision: Int = 0)

    fun encodeState(state: PowerGridMatchState, revision: Int = state.revision): String
    fun decodeEnvelope(json: String): DecodedState?
    fun decodeState(json: String): PowerGridMatchState? = decodeEnvelope(json)?.state
    fun redactState(state: PowerGridMatchState, viewerPlayerId: String? = null): PowerGridMatchState
    fun encodeRedactedState(state: PowerGridMatchState, viewerPlayerId: String? = null, revision: Int = state.revision): String
    fun encodeAction(action: PowerGridAction): String
    fun decodeAction(json: String): PowerGridAction?
    fun encodePublicEvents(events: List<PowerGridEvent>): String
    fun decodePublicEvents(json: String?): List<PowerGridEvent>
    fun toFirestoreBoardState(state: PowerGridMatchState, revision: Int, recentEvents: List<PowerGridEvent> = emptyList()): Map<String, Any>
    fun encodePrivateSeatPayloads(state: PowerGridMatchState, revision: Int, memberUids: List<String>, hostUid: String): Map<String, Map<String, Any>>
    fun fromFirestoreBoardState(rawBoardState: Map<String, Any?>?): DecodedState?
}
```

**State wire DTOs (explicit field names, no polymorphism)**

- `PowerGridStateWire(engine, contentVersion, matchId, revision, mapId, moduleIds, activeRegionIds, playerCount, maxPlantsPerPlayer, step2Threshold, endTriggerCities, seed, round, phase, step, actionCounter, turnOrder, players, cities, plantMarket, resourceMarkets, supplyPool, auction, resourcePhase, buildPhase, bureaucracy, modules, endTriggered, pendingStep3NextRound, logs, finalResults)`.
- `PlayerWire(id, name, avatarId, seatIndex, isBot, botLevel, isRobot, cash, plants:[PlantIdWire(plantId, acquiredRound, acquiredSeq)], fuelStore: Map<String,Int>, networks: [NetworkWire], lastRoundPowered)`.
  - **No `colorHex`:** seat color/glyph derives from `PowerGridPalette.seatColor(seatIndex)` in UI, keeping zero color literals outside core/theme.
- `CityWire(cityId, slotOwners: List<String?>)`; `PlantMarketWire(drawStack, retiredStack, actual, future, step3CardInMarket, removed)`; `ResourceMarketWire(id, cells: [ResourceCellWire(space, counts: Map<String,Int>)])`; `SupplyPool` map string→int.
- `AuctionWire`, `ResourcePhaseWire`, `BuildPhaseWire`, `BureaucracyWire` mirror immutable state with string enums. To keep JSON manageable, empty/null substates are omitted by Moshi (`serializeNulls` off).
- `ModuleStateWire` has nullable typed sections (transformer, warehouse, storageUnits, spy, borrowed, tax, robots, fables, stockCompanies). Each is encoded only if non-empty; decoder validates keys against compiled modules (if a section exists for a disabled module, reject decode as corrupted).
- `LogEntryWire(id, round, step, phase, actorId, templateKey, args, tone)`; `FinalScoreWire(playerId, rank, sharedRank, poweredCities, cash, connectedCities, tiebreakKey, netWorth)`.
- Wire enums are strings (`"STEP_1"`, `"AWAITING_START"`, `"COAL"`, action type); unknown enum/missing required field returns `null` (caller drops corrupt saved match and offers discard/resync; never crashes). Unknown JSON fields are ignored by Moshi for forward compatibility. Numeric guards: counts non-negative, playerCount 2..6, seats size = playerCount, unique ids, city ids and plant ids exist in catalog, slots size ≤3, market plant IDs exist in compiled decks, `phase`/`step` coherent (e.g., `GAME_OVER` has finalResults). `decodeEnvelope` validates and returns null on mismatch.
- Example redacted local/public JSON skeleton (host/offline includes real `seed`, `drawStack`; public redacted hides both):

```json
{
  "engine": "POWERGRID_V1", "contentVersion": 1, "matchId": "pg_5f2c",
  "revision": 12, "mapId": "usa", "moduleIds": ["umspannwerk"], "activeRegionIds": ["NE","SE","MW","SW"],
  "playerCount": 4, "maxPlantsPerPlayer": 3, "step2Threshold": 7, "endTriggerCities": 17,
  "seed": 0, "round": 2, "phase": "BUILD", "step": "STEP_1", "actionCounter": 37,
  "turnOrder": ["p2","p4","p1","p3"],
  "players": [{
    "id": "p1", "name": "Ali", "avatarId": 4, "seatIndex": 0, "isBot": false, "botLevel": 2, "isRobot": false,
    "cash": 31, "plants": [{"plantId": "base_14", "acquiredRound": 1, "acquiredSeq": 2}],
    "fuelStore": {"COAL": 2}, "lastRoundPowered": 3,
    "networks": [{"id": "net_0", "zoneId": "MAIN", "homeCityId": "c_boston", "cityIds": ["c_boston","c_new_york"]}]
  }],
  "cities": {"c_boston": ["p1", null, null]},
  "plantMarket": {"drawStack": ["hidden_0","hidden_1"], "retiredStack": ["hidden_0"],
    "actual": ["base_15","base_18","base_21","base_25"], "future": ["base_28","base_32","base_35","base_40"],
    "step3CardInMarket": false, "removed": ["base_03"]},
  "resourceMarkets": [{"id": "main", "cells": [{"space": 1, "counts": {"COAL": 0}}, {"space": 2, "counts": {"COAL": 2}}]}],
  "supplyPool": {"COAL": 17, "OIL": 19, "GARBAGE": 15, "URANIUM": 8},
  "auction": null, "resourcePhase": null,
  "buildPhase": {"order": ["p3","p1","p4","p2"], "currentIndex": 1, "done": ["p3"], "endTriggered": false, "endTriggerCount": 17},
  "bureaucracy": null,
  "modules": {"transformerByPlayer": {"p1": {"networkId": "net_0", "cityId": "c_albany"}}},
  "endTriggered": false, "pendingStep3NextRound": false,
  "logs": [{"id": 38, "round": 2, "step": "STEP_1", "phase": "BUILD", "actorId": "p1", "templateKey": "city_connected", "args": {"cityId": "c_new_york", "cost": "12"}, "tone": "ACTION"}],
  "finalResults": []
}
```

**Redaction (`redactState`)**

- Public information stays visible: all players (names, cash, owned plants, fuelStore, networks, connected cities, last powered), cities/slots, market actual/future, removed cards, auction/resource/build/bureaucracy substates, module state (transformer/warehouse? Warehouse/fuel is owner-public in standard rules; keep public), logs public.
- Hidden information is removed regardless of viewer (no private hand exists):
  - `seed = 0L`;
  - `plantMarket.drawStack = List<String>(n) { "hidden_$it" }` (preserve count; sentinel position hidden too);
  - `plantMarket.retiredStack = List<String>(n) { "hidden_$it" }`;
  - if Stock Companies has any hidden future market/dividend deck, hide via manifest flag; default public.
- `viewerPlayerId` parameter retained for API symmetry and future private modules; it does not change standard redaction.
- Redacted states **cannot** be passed to `PowerGridEngine.applyAction` (missing deck/sentinel); clients are host-authoritative and only render/query public legality. For local Pass & Play/debug/tests, use full `encodeState`/`decodeState` (host device private storage).
- `encodePublicEvents`: whitelist safe event kinds/payloads (bids, purchases, builds, path costs, production payouts, step changes, final scores, module public actions). Events that reveal hidden card identities (e.g., `DeckShuffled` contents) are encoded as counts only; UI only needs animation metadata. Events are bounded to last 8 per Firestore snapshot; clients also diff `revision`/`actionCounter` if events are absent/truncated.
- `toFirestoreBoardState`: map fields `engine = "POWERGRID_V1"`, `revision`, `phase`, `round`, `step`, `playerCount`, `publicRedacted = true`, `stateJson = encodeRedactedState(...)`, `recentEventsJson`; plus existing Firestore envelope fields managed by `FirestoreOnlineRepository` (room metadata etc. unchanged). `encodePrivateSeatPayloads`: hostUid gets full `encodeState`, other human member uids get redacted state; bots excluded; each payload includes engine/revision/phase/round/step/stateJson/recentEventsJson matching Wingspan's payload layout. `fromFirestoreBoardState` reads `stateJson`, decodes envelope, uses max of map revision and decoded revision.
- **Action wire (`PowerGridActionWire`):** `type: String`, `actorId`, optional `plantId`, `cityId`, `networkId`, `targetPlayerId`, `targetPlantId`, `companyId`, `fableId`, `fuel`, `marketId`, `destination`, `quantity`, `amount`, `openingBid`, `poweredCities`, `keepStore`, `activations: List<ActivationWire>`, `espionageUse`, `spill: Map<String,Int>`, `useElektro`. Decode maps strings/ints to domain enums/values with range guards (non-negative, list cap ≤8 activations, fuel keys valid); malformed/unknown `type` or missing action-specific fields returns `null`. Engine still performs full semantic validation; decode is defensive not authoritative.
- **Compatibility policy:** this is a new game (`POWERGRID_V1`), no prior payloads to preserve. Future versions bump `contentVersion`/`ENGINE_TAG`; `decodeEnvelope` rejects unsupported future versions rather than silently misinterpreting. `firestore.rules` must add `power_grid` to `isValidGameId` and action/state size limits consistent with existing games; tests mirror `firestore.test.js` cases.
- **Nearby/P2P wire:** reuse `NearbyWirePacket` JSON payload carrying `{engine, revision, stateJson (redacted or host-only), recentEventsJson}`; guests send action JSON + actionId; host deduplicates actionIds, validates auth endpoint→actorId, applies via engine, broadcasts new revision + events + redacted state; host also sends full state only to itself (never over P2P). Reconnect handshake sends redacted snapshot and disconnect record state; guest never receives deck order.
- **Idempotency/revision:** host increments `revision` on every accepted action/state transition and writes once per revision; duplicate action IDs ignored; stale/out-of-order online snapshots discarded unless revision is newer; lost event frames are recovered by snapshot. Local Pass & Play writes `ActiveMatchPersistenceStore` with gameId `power_grid` (full encoded state, revision); saved-match resume validates content/version.

---

## 5. Implementation File Breakdown (Every New Kotlin File < 500 Lines)

All new files live under `app/src/main/java/com/example/games/powergrid/` unless noted. Estimated line counts are targets; CI/review rejects any new file ≥ 500 lines unless it is generated resources or an existing integration file whose edit is minimal. Every file listed is focused, single-responsibility, and has no cross-game imports.

### 5.1 Core theme and reusable platform files

| File | Target lines | Responsibility |
| :--- | :---: | :--- |
| `core/theme/PowerGridPalette.kt` *(core)* | 170 | **Only** place with `Color(0x...)` for Power Grid: all tokens from §1.2, `seatColor(index)`, `regionWash(index)`, `regionHatchInk(index)`, `fuelColor(key)`, `fuelFacetColor(key)`. No game imports. |
| `core/theme/Type.kt` *(existing)* | unchanged | Reuse existing families/typography; no new font binaries. |
| `core/ui/GuildMenuComponents.kt`, `GuildEdgeToEdgeDialog.kt`, `ImmersiveFullscreenEffect.kt`, `core/audio/*`, `core/multiplayer/DisconnectGraceCore.kt` | unchanged | Reuse as-is; do not fork or wrap into game-specific copies. |

### 5.2 Model (immutable domain + wire contracts)

| File | Target lines | Responsibility |
| :--- | :---: | :--- |
| `model/PowerGridIds.kt` | 90 | String ID constants (`MAP_*`, `MODULE_*`, `DECK_*`, `STEP3_CARD_ID`, `ENGINE_TAG`), `RuleKind`, `PlantTypeTag`, `FuelType`, `PowerGridPhase`, `GameStep`, `AuctionStage`, `LogTone`, `PowerGridError`. |
| `model/PowerGridManifestModels.kt` | 300 | Serializable manifest DTOs: `MapManifest`, `RegionDef`, `CityDef`, `MapEdgeDef`, `ModuleManifest`, `RuleManifest`, `RuleParams`, `PlantCardDef`, `FuelRequirementDef`, `PlantDeckManifest`, `BilingualNote`, schema metadata. |
| `model/PowerGridModels.kt` | 420 | Immutable match/player/network/market/substate models from §4.1, log entries, events, `PlayerFinalScore`, `EngineResult`, `MatchConfig`, `PowerGridQueries` view types. Pure data/derived properties only. |
| `model/PowerGridActions.kt` | 230 | `PowerGridAction` sealed hierarchy + payload types (`PlantActivation`, `EspionageUse`, `ProductionPlan`) and action validation helpers. |
| `model/PowerGridModuleModels.kt` | 240 | `ModuleRuntimeState`, `TransformerPlacement`, `BorrowedPlantUse`, `StoragePlantRuntime`, `StockCompaniesRuntime`, `OperatingCompanyState`, `FableCardDef`, `FableEffectKind`, module action/event payloads. |
| `model/PowerGridWireDtos.kt` | 320 | Explicit Moshi wire DTOs (`PowerGridStateWire`, `PlayerWire`, `PlantMarketWire`, `ResourceMarketWire`, `AuctionWire`, phase sub-wires, `ModuleStateWire`, `PowerGridActionWire`, `LogEntryWire`, `FinalScoreWire`, event wires). Enums as strings; no domain annotations leaking wire quirks. |
| `model/PowerGridStateCodec.kt` | 430 | `encodeState`/`decodeEnvelope`/`decodeState`, `redactState`, `encodeRedactedState`, `encodeAction`/`decodeAction`, public event codec, `toFirestoreBoardState`, `encodePrivateSeatPayloads`, `fromFirestoreBoardState`, semantic validation hooks. |

### 5.3 Data and manifests

| File / resource | Target lines | Responsibility |
| :--- | :---: | :--- |
| `app/src/main/resources/power_grid/manifests/base_rules.json` | content | Base constant tables: initial market/cash, payout ladder, default refill tables for 2–6 players × steps 1–3, fuel configs, slot costs/capacity, defaults, initial resource setup, max plants/regions rules. |
| `app/src/main/resources/power_grid/manifests/plants/base_deck.json` | content | Base 42 power-plant cards `base_03..base_40, base_42, base_44, base_46, base_50` + Step 3 sentinel metadata, complete capacity/fuel/storage/type tags. |
| `app/src/main/resources/power_grid/manifests/plants/deck2.json` | content | Alternate complete 42-card Deck 2 (`deck2_*`), fuel/capacity/number/special rule fields. |
| `app/src/main/resources/power_grid/manifests/plants/supplemental.json` | content | Map/module/expansion plants: Northern Europe 12, Quebec green cards, Flux/Storage/other module plants, Fable/Stock definitions reference. |
| `app/src/main/resources/power_grid/manifests/maps/<id>.json` × 20 | content | One manifest per map in §3.3: bilingual city/region names, coords, edges, adjacency, rule rows, badge notes. |
| `app/src/main/resources/power_grid/manifests/modules/<id>.json` × 10 | content | One manifest per module in §3.4: rules, added plants, compatibility, summaries/badges. |
| `data/PowerGridManifestLoader.kt` | 320 | Classpath JSON reader + Moshi adapters (`RuleParams`, fuel requirements, `PlantCardDef`), strict parsing errors, resource path constants. No Android `Context`. |
| `data/PowerGridManifestValidator.kt` | 270 | Schema/ID/bilingual/completeness validation: every rule kind/params, unique IDs, city/edge/region references, adjacency, zones, deck counts, plant fuel validity, module compatibility, blank-text checks. Returns structured bilingual errors. |
| `data/PowerGridRuleCompiler.kt` | 320 | Pure merge of `BaseRules` + map rules + module rules → `CompiledRuleSet`; compatibility/deck constraints; active-region count selection; default rule hooks resolution; deterministic conflict order. |
| `data/PowerGridContentRegistry.kt` | 330 | Loads/caches all manifests and compiled content; exposes `map(id)`, `module(id)`, `plant(id)`, `deck(id)`, `compiled(mapId, modules, playerCount, activeRegions)`, `toggleCompatibility(...)`, `MapGraph` cache, `allMaps/allModules` for lobby/tests. |

### 5.4 Engine (pure Kotlin, deterministic)

| File | Target lines | Responsibility |
| :--- | :---: | :--- |
| `engine/PowerGridGraph.kt` | 240 | `MapGraph`: active-region filtering, zone filtering, all-pairs shortest distances + deterministic next-hop/path reconstruction, connection cap, tie-break by manifest city order. |
| `engine/PowerGridStorageAllocator.kt` | 230 | Plant capacity/type acceptance graph; `isFeasible(store)`, deterministic display allocation, hybrid/wild/flux/storage-plant capacities, overflow/spill validation, conservation checks. |
| `engine/PowerGridRegionAllocation.kt` | 230 | Deterministic max-flow for `REGION_POWER_CONSTRAINT`: plant capacity → allowed region tags → owned cities by region; returns max powered cities + assignment + reason. |
| `engine/PowerGridSetup.kt` | 320 | `createMatch(config)`: compile content, seats, decks (base/Deck2/augment/exclude/bindings), market seed, resource markets/supply, modules setup, initial order, initial `ORDER→AUCTION`; setup validation and events. |
| `engine/PowerGridPhaseMachine.kt` | 270 | Order resolution (`ORDER`), first-round/after-auction rules, round rollover, phase entry/exit helpers, active actor derivation, end-of-round cleanup, event/log helpers shared by controllers. |
| `engine/PowerGridAuctionEngine.kt` | 430 | Auction sub-state transitions, bid validation/turn computation, last-player rule, winner award/payment, plant limit discard, refill/sentinel handling, no-sale retire, end-of-auction Phase 2 effects, Step-3 Path A trigger calls. |
| `engine/PowerGridResourceEngine.kt` | 360 | Resource market ladder purchase, cash/storage checks, market lock/Korea two-market, warehouse moves, fuel aliases/unlocks, resupply fill algorithm, `REFILL_TABLE_OVERRIDE` handling, turn advancement. |
| `engine/PowerGridBuildEngine.kt` | 440 | Build eligibility, engine path cost query, new/expanded networks/multi-zone/surcharge, transformer, city payment/slot placement, market purge cascade, Build-phase Step-3 Path B, end trigger, deferred Step-2 entry at Build end, end-of-build routing to Bureaucracy/GAME_OVER. |
| `engine/PowerGridBureaucracyEngine.kt` | 430 | Production validation/application, fuel mix/chg/espionage/borrowed plants, region-constrained max cities, payout ladder, post-payout hooks trigger order, resupply/market refresh, Step-3 Path C, round rollover coordination. |
| `engine/PowerGridScoring.kt` | 250 | Final scoring: enumerate subsets/mixes, max powerable cities under constraints, Stock/Fable score hooks, ranking/tiebreakers/shared victory, final result builder. |
| `engine/PowerGridRuleHooks.kt` | 380 | Factored rule-hook dispatchers for `RuleKind` map/general module rules (fuel/alias/unlock/market/auction/deck/step/build/network/tax/espionage/fabled/warehouse/transformer/storage); small pure hook helpers. No map/module id branches. |
| `engine/PowerGridStockCompanies.kt` | 420 | Isolated Stock Companies economy: company/share runtime, share trading, price track/dividends, company-controlled action routing through shared controllers, net-worth scoring/tiebreak, manifest validation support. Never called unless compiled rule active. |
| `engine/PowerGridQueries.kt` | 300 | Pure read-only queries for UI/bots: legal hints, bid bounds, build cost/path preview, batch resource cost preview, storage preview, production preview, public view for bots (hides draw stack identities), active region/zone checks. |
| `engine/PowerGridEngine.kt` | 270 | Public facade `applyAction(state, action)` with registry resolution, common actor/phase validation, delegation to phase engines/module handlers, event seq stamping, log append/cap, final `EngineResult` assembly; no mutation. |
| `engine/PowerGridBotValuation.kt` | 230 | Deterministic bot valuation helpers: plant valuation, cash reserve, city/payout marginal value, market cost simulation, denial/strategic scores, manifest special values, difficulty scaling. |
| `engine/PowerGridBotAi.kt` | 390 | `nextAction(state, actorId, difficulty)` per phase/action + module choices, deterministic tie-breaks, bot fallbacks; calls valuation/queries only. |
| `engine/PowerGridSmartBotEngine.kt` | 60 | Thin `nextActionForBot(state, playerId)` facade over `PowerGridBotAi`; used by bot driver and disconnect takeover. |
| `engine/PowerGridDisconnectSupport.kt` | 140 | `PowerGridDisconnectSupport` wrapping `DisconnectGraceCore`: mark/evaluate/reconnect/records/takeover transitions; pure, VM clock injected. |

### 5.5 ViewModel and controllers

| File | Target lines | Responsibility |
| :--- | :---: | :--- |
| `viewmodel/PowerGridUiState.kt` | 230 | `PowerGridSeatDraft`, `PowerGridUiState`, `PowerGridMatchCompletion`, `PowerGridFixture`/pending timers, recent events frame, lobby options, mode/room fields, disconnected records; immutable updates. |
| `viewmodel/PowerGridLobbyConfig.kt` | 230 | Pure lobby selection model: map pair side, module toggle compatibility/explanations, player count/robots/bots, active-region chooser, names dedup call, summary pills, setup validation and compile check. |
| `viewmodel/PowerGridLocalController.kt` | 290 | Pass-and-Play orchestration: local match start/resume, persistence via `ActiveMatchPersistenceStore` gameId `power_grid`, local commits, saved match refresh/discard; no network logic. |
| `viewmodel/PowerGridBotDriver.kt` | 240 | Single bot/drive loop for bot/robot/takeover seats, delayed pacing, action application, cancellation on human reconnect/leave, disconnect ticker driving `PowerGridDisconnectSupport.evaluateTimeouts`, grace badge timing, safety caps. |
| `viewmodel/PowerGridNearbyController.kt` | 310 | Nearby P2P host/guest wiring via `NearbyConnectionsManager`: packets state/action/events, host authority, endpoint↔seat mapping, heartbeat/disconnect/reconnect handoffs, apply/redact; reuses core manager. |
| `viewmodel/PowerGridOnlineController.kt` | 310 | Online Firestore wiring via `FirestoreOnlineRepository`: room watch, host action processing with `processedOnlineActionIds`, redacted board writes + public events, heartbeat/disconnect/reconnect, member uid↔seat mapping, Google Sign-In assumptions, private payload map. |
| `viewmodel/PowerGridSessionViewModel.kt` | 430 | Facade wiring controllers + `UserPreferencesStore`/profile/avatar/sound attach, mission events, match completions for achievements, lobby actions, `startMatch/startNearby.../startOnline...`, leave/terminate cleanup, saved match exposure, ViewModel lifecycle. Delegates; no engine logic. |

### 5.6 UI: strings, motion/FX, theme mapping, components, screens

| File | Target lines | Responsibility |
| :--- | :---: | :--- |
| `ui/theme/PowerGridTokens.kt` | 110 | No color literals: maps `FuelType`/regions/seat indices to `PowerGridPalette` tokens; spacing/dimension/motion constants; typography role helpers. |
| `ui/PowerGridStrings.kt` | 360 | Bilingual core strings + helpers (`t`, `digits`, `number`, `currency`, `phase`, `step`, `fuel`, `city`, `map`, `module`, error mapping, a11y labels); no per-screen composable strings outside. |
| `ui/PowerGridRuleStrings.kt` | 220 | Bilingual templates for `RuleKind` summaries/params, module names, tutorial/rules notes, log templates, tie-break labels; merged with manifest bilingual notes. |
| `ui/fx/PowerGridFxModels.kt` | 190 | `PowerGridFxCue` sealed hierarchy, `PowerGridFxFrame`, timing specs, bound/aggregation metadata, `PowerGridAnnouncement` models; UI-only. |
| `ui/fx/PowerGridMotionPolicy.kt` | 90 | `rememberPowerGridMotionPolicy()`: system animator scale + persisted Reduce Motion preference → enabled flag, duration transform; no deprecated globals. |
| `ui/fx/PowerGridFxController.kt` | 300 | Queue/fast-forward/rebase logic turning engine events into narrowed cues, announcement state, speed-up/skip, lifecycle cancellation, cue bounds; no rules. |
| `ui/PowerGridVisuals.kt` | 470 | Original vector icon/glyph draw functions (fuel icons, seat glyphs, plant machine silhouettes, region hatch patterns, shared stamped borders, lamp gauges) + `PowerGridPalette` accessors; pure Compose drawing. |
| `ui/components/PowerGridBoardCanvas.kt` | 440 | Static/dynamic map layer split, cached paper/regions/edges/city lugs, pan/zoom/hit-testing, label projection/decluttering, selected/route highlights, camera fit, testTags/semantics hooks. |
| `ui/components/PowerGridBoardOverlay.kt` | 330 | Dynamic layer: path preview/trace drawing via `PathMeasure`, house plug drop/network rim, relay/tax/ownership markers, token flight overlay host, reduced-motion static fallbacks. |
| `ui/components/PowerGridPlantCard.kt` | 260 | Equipment plate anatomy (§1.4): stamp, capacity dial, fuel bar, storage pips, special seal, owner/auction/future states, 48 dp tap semantics, detail dialog trigger. |
| `ui/components/PowerGridPlantMarketPanel.kt` | 330 | Rack rows actual/future/step3, Step-3 card back, draw/retired counts, sorting animation/reorder, auction start buttons, inspector access; horizontal/vertical responsive variants. |
| `ui/components/PowerGridResourceMarketPanel.kt` | 310 | Four fuel columns, 1–16 price ladder, stacks, BUY markers, Korea market tabs/lock chip, batch stepper/preview, warehouse transfer, refit/shortfall markers. |
| `ui/components/PowerGridAuctionConsole.kt` | 300 | Auction high-bid plaque, bid history, bid entry/stepper/quick buttons, pass/start states, last-player min callout, winner/discard prompts, validation errors. |
| `ui/components/PowerGridPlayerTerminal.kt` | 290 | Seat plate/avatar, cash meter, 17-city progress, capacity gauge, plant slots, fuel/store pips, networks/transformer/warehouse/spies/fables/storage modules summary, active turn lamp. |
| `ui/components/PowerGridHud.kt` | 270 | L0–L2 HUD: Back, phase strip, round/step badge, active player + grace/bot badge, compact counters, `GuildTopHudDivider`, `GuildTopHudMenuButton` (`guild_match_menu_btn`), status ribbon. |
| `ui/components/PowerGridActionDock.kt` | 430 | Sticky phase-specific action dock with 48 dp controls and previews: auction, resources, build confirm/end, production checklist/skip, module actions, disabled reasons; accessible semantics. |
| `ui/components/PowerGridCityInspector.kt` | 240 | City/route/slot inspector sheet content: name/region/zone, slot owners/costs, network picker, path/cost breakdown, confirm build/cancel, transformer eligibility, blocked reasons. |
| `ui/components/PowerGridModulePanels.kt` | 340 | Module-specific panels/controls: transformer placement, warehouse transfer, storage charge/discharge, espionage target picker, Fabled card/button, tax stamp; only rendered from compiled module state/rules. |
| `ui/components/PowerGridStepBanner.kt` | 200 | Non-blocking phase/round ribbon, Step-2/Step-3/17-city stamped banners with reduced-motion fallback, skip support, accessibility announcements. |
| `ui/components/PowerGridDialogs.kt` | 460 | `GuildEdgeToEdgeDialog`-based rules/legend, plant reference, game log, player networks, warehouse/module details, discard-plant dialog, host/leave wrappers via core; no raw `AlertDialog`. |
| `ui/components/PowerGridVictoryOverlay.kt` | 280 | Final Dispatch victory reveal, score components/tiebreak chips/shared victory, network energize sweep, skip/reduced-motion, rematch/return/exit actions, vivid accessibility. |
| `ui/components/PowerGridAccessibleTableView.kt` | 280 | Non-visual/screen-reader table: sorted cities/reachable lists, plant/resource/auction/production controls mirrored as 48 dp semantic rows, live state descriptions. |
| `ui/components/PowerGridResponsiveWorkspace.kt` | 380 | Responsive layout shell: compact portrait map + Dispatch Console, compact landscape rail, medium/expanded three-pane; insets, console drag/detents, tabs, focus traversal order, layout instrumentation. |
| `ui/screens/PowerGridLobbyScreen.kt` | 230 | Pass-and-Play setup screen using `GuildLobbyScaffold`/header/body summary card/seat editor/bottom bar; opens settings sheet, starts/resumes match. |
| `ui/screens/PowerGridNearbyLobbyScreen.kt` | 300 | Nearby host/scan/connect lobby using `GuildLobbyScaffold`, roster, settings sheet, voice option, bottom bar; device name/room status/errors. |
| `ui/screens/PowerGridSettingsSheetContent.kt` | 360 | Full `GuildMatchSettingsSheet` content: map pack/side picker, module toggles with compatibility/rule badges, active regions, player count/seats/bots/robots, difficulty, module params, summary pills; zero option removal. |
| `ui/screens/PowerGridLobbySeatEditor.kt` | 230 | Seat rows/cards with `PixelAvatarView`, name edit, color/seat index, human/Smart Bot/robot toggle, bot difficulty selector, dedup naming; 48 dp controls. |
| `ui/screens/PowerGridMatchWorkspaceScreen.kt` | 420 | Workspace orchestrator: `GameImmersiveFullscreenEffect`/`GameLandscapeImmersiveEffect`, state/event collection, FX queue, top HUD/menu, `GuildInGameMenuSheet`, leave/host dialogs, responsive workspace wiring, victory overlay, accessible table toggle; mounts exact testTags. |
| `ui/screens/PowerGridTutorialScreen.kt` | 380 | Interactive EN/FA tutorial: guided slides/animated mock states (no engine mutation), rules notes for maps/modules, RTL support, 48 dp navigation, back/start actions; uses `GuildLobbyScaffold` or edge-to-edge shell with back. |

**Component guidance:** if any target file trends over 450 lines while implementing, split by extracted section (e.g., `PowerGridFx*` already split, `PowerGridVisuals` into fuel/plant subset files, `PowerGridBoardCanvas` into base/geometry/hit-test files, `PowerGridDialogs` into individual dialog files, `PowerGridActionDock` into phase docks). Never merge to exceed 500.

### 5.7 Existing integration files (minimal edits) and assets

| File / resource | Change |
| :--- | :--- |
| `core/registry/GameCatalog.kt` | Add `POWERGRID_ID = "power_grid"` descriptor already patterned like other games: EN/FA title/subtitle/badges, `minPlayers=2`, `maxPlayers=6`, `estimatedMinutes=60`, all 3 modes, tutorial/rules flags, original icon/banner resources `img_powergrid_icon`, `img_powergrid_banner`. |
| `res/drawable-nodpi/img_powergrid_icon.jpg`, `img_powergrid_banner.jpg` | Original disposal art in Load Dispatcher style (no official Power Grid logo/art): square icon + 16:9 banner. |
| `navigation/PowerGridNavGraph.kt` *(new ~160 lines)* | `NavGraphBuilder.powerGridNavGraph(ctx, powerGridViewModel)` mounting `POWERGRID_TUTORIAL`, `POWERGRID_PASS_AND_PLAY`, `POWERGRID_NEARBY`, `POWERGRID_MATCH`; reuses room chat, mission tutorial events, `GuildHallNavContext` exit/terminate/leave; no inline routes in `MainActivity`. |
| `MainActivity.kt` + `GuildHallRoutes` | Add `POWERGRID_TUTORIAL/PASS_AND_PLAY/NEARBY/MATCH` constants; ViewModel lifecycle sync/state collection; hub launcher dispatch; online room host start/resume; room chat/voice/sound/profile wiring; mission/completion/achievement hooks; keep diff small and delegate routes to `PowerGridNavGraph`. |
| `core/achievements/AchievementTracker.kt` (and ID/spec companions) | Five game-tagged IDs + bilingual specs + deterministic evaluator taking `PowerGridMatchCompletion`: first win, 17 cities trigger, high power output/blackout-free, module/expansion play, full-table 6-seat win. |
| `core/multiplayer/firebase/*`, hub/online screens | Generic game-id passes through; only add `power_grid` where existing `when`/id lists enumerate game IDs (room creation, leaderboard, active match, launch dispatch); keep platform patterns unchanged. |
| `firestore.rules` | Add `'power_grid'` to `isValidGameId(gameId)` and any game-specific length/field guards mirroring existing games. |
| `firebase-blueprint.json` | Add `power_grid` to allowed game IDs/enums and state payload schema hints/notes; match `POWERGRID_V1` envelope. |
| `firestore.test.js` | Add valid/invalid room & state rules cases for `power_grid` (owner/member writes, redacted state envelope, action validation, cross-game isolation). |
| `ContributingGuideComplianceTest.kt` | Extend expected game IDs set with `GameCatalog.POWERGRID_ID`, compliance scans for new game files, workspace/lobby/menu test tags, and platform checks; add new game routes. |
| `core/i18n/*` | Only if global catalog category strings require no change; game copy stays in `PowerGridStrings` (bilingual), so no global string bloat. |

Implementing against an existing parallel scaffold? Treat this section as the **normative target**: any pre-existing Power Grid files that exceed 500 lines or bypass manifest/rule hooks must be split/refactored along the boundaries above; do not add another monolithic file or ad-hoc map/module branch.

---

## 6. Test Plan

All tests are local JVM unit or Robolectric (`@Config(sdk = [36])`; never SDK 37) under `app/src/test/java/...`; no `androidTest/` or ADB scripts. Every new test file also stays under 500 lines (split by concern). Tests use a deterministic `TestFixtures` helper that loads manifests and constructs states via `createMatch`/scripted action sequences; no real clock/network.

### 6.1 Engine and rules unit tests

| Test file | Target lines | Key assertions |
| :--- | :---: | :--- |
| `PowerGridSetupTest.kt` | 380 | 2–6 player match creation for every map; active regions count/adjacency; initial cash 50; deck sizes/plant 13/seeded order/Step-3 sentinel placement; base resource setup/supply conservation; first round ORDER→AUCTION; invalid config/uncompiled modules rejected with localized errors; no mutation on invalid actions. |
| `PowerGridAuctionTest.kt` | 430 | Opening bid min/integer/cash; raise rules; pass-bid vs pass-auction semantics; turn order/clockwise skip; last eligible takes min; first-round mandatory buy (passes illegal); winner payment/ownership; 4th plant limit (2p=4, 3–6p=3) discard and fuel spill; no-sale retire+replace; market re-sort; `Step3` sentinel via auction refill → Path A; cascade and multiple simultaneous? 6-player loop; deterministic bids order independence. |
| `PowerGridResourceMarketTest.kt` | 420 | Ladder pricing (space removal order, batch cost, price shifts); storage feasibility for specific/hybrid/eco/flux; no compatible plant; cash insufficient; batch atomicity; resupply from highest spaces/caps/uranium 1/supply shortage partial; consumed/spilled fuel returns to supply; conservation invariant after each action; warehouse transfers; fuel unlock Step 2 seeds; alias GARBAGE/BIOGAS accounting; Korea market lock/two markets/no uranium North. |
| `PowerGridBuildNetworkTest.kt` | 470 | First city start cost slot only across active regions; expansion shortest path cost/path reconstruction/cap 20; building through occupied/full cities; slot capacity/cost Step 1/2/3; duplicate city ownership rejected; no slot; insufficient cash; inactive region; multi-network Japan (2 grids), UK/Ireland (surcharge/islands), Australia/India (3 networks/cap); new network start/zone restrictions; transformer relay placement/no slot/no city; deferred Step 2 at Build end on `step2Threshold` (`10 / 7 / 7 / 6 / 5` cities for 2–6 players); slot 2 availability next round; Step-3 Path B from purge/step2 replacement; end trigger 17 continues all Build turns; market purge cascade/purge of ≤ max cities/number ordering. |
| `PowerGridBureaucracyScoringTest.kt` | 460 | Production validation: specific/hybrid/wild/eco/storage/charge/espionage; fuel consumption returns to supply; targetPowered ≤ feasible max; region constraints max-flow cases (Central Europe synthetic); payout ladder 0–20; skip earns 10; lastRoundPowered; post-payout tax never negative; resupply ordering/shortage; market refresh steps 1–2 retire highest future to retired stack and extend draw; step 3 refresh removes lowest/refills until empty deck; Step-3 Path C keeps Step-2 refill then next-round Step 3; final max powerable subset/fuel mixes; tie-breaks powered→cash→cities→shared; no fuel consumed by final scoring; finalResults rank/shared/tiebreak keys. |
| `PowerGridStepTransitionTest.kt` | 360 | All step transitions in isolation: Step 2 once, not when endTriggered, skipped if Step 3 already; Path A/B/C exact market/deck/retired/removed/supply effects; round-1 after-auction order exception; round≥2 city/high-plant/previous-order tie order; reverse order resources/build; after-auction order rule (Baden-Württemberg); step 3 market size ≤6 once deck empties; no duplicate sentinel. |
| `PowerGridMapRulesTest.kt` | 440 | Parameterized across all 20 maps: rule compile success; expected rule kinds present; France early nuclear+uranium; Italy oil/coal lean+garbage rich; Benelux oil+eco; Central Europe region constraints + step refills; China planned auction + scarcity; Korea two markets; Brazil alias; Iberia uranium unlock; Russia restricted market/trade-in; Japan/UK/Australia/India networks and cap; Northern Europe bindings/7 regions; Quebec augment; Baden-Württemberg order+plant 29 removed; South Africa/Middle East resource profiles; every map graph connected per active configuration; no hardcoded map branches verified by compiling synthetic manifest names/clones. |
| `PowerGridModulesTest.kt` | 460 | Each of 10 modules individually + representative combos: Deck 2 replacement/incompatibility; Flux wild storage/activation; Umspannwerk one-use relay/no city/slot; Rohstofflager capacity/no production/direct transfer; Speicherkraftwerk charge/discharge/carry-over; Robots seats/no grace/profile; Industriespionage borrow/fee/one-use/owner unaffected; Steuereintreiber target/rate/cap/tie; Stock Companies share trading/dividends/company actions/net worth/tie-break; Fabled seeded deal/passive+active effects/uses; compatibility matrix validation; disable modules leaves state unchanged. |
| `PowerGridDeterminismTest.kt` | 280 | Same seed + same action list yields byte-identical encoded state/logs/events; identical bot plays identical; state immutability (original unchanged after apply); invalid action returns same state/no actionCounter increment; conservation/invariants fuzzed over 2–6 players random legal action sequences; registry synthetic-manifest test proves no mapId/moduleId comparisons in engine (static source scan + runtime clone). |

### 6.2 Manifest, bot, codec, disconnect tests

| Test file | Target lines | Key assertions |
| :--- | :---: | :--- |
| `PowerGridContentManifestTest.kt` | 420 | All 20 maps, 10 modules, decks/plants load; every manifest bilingual fields nonblank (EN/FA); all RuleKind params schema-valid; every declared rule kind has handler and test coverage map; plant numbers/capacities/fuel valid; duplicate IDs rejected; base deck has 42 plants + Step-3 sentinel; Deck 2 replacement count/IDs; module compatibility/required maps; plant conservation/card count; base payout/refill tables complete for 2–6 × steps 1–3; manifest JSON no unknown enum. |
| `PowerGridBotSimulationTest.kt` | 450 | Full all-bot games terminate under 20,000 actions for 2,3,4,5,6 players across every map and representative module combos/difficulties 1–3; invariants hold at every action; no negative cash/fuel/storage; no rejected bot actions (loop guard); deterministic repeat gives identical winner/rank/action count; bots do not see hidden deck card ids (policy test via public-view); robots + takeover seats play; no stalls in production/discard/step3. Keep seed matrix fast (e.g., 1 seed each + extra seeds for base maps) and separate longer soak tagged/optional. |
| `PowerGridStateCodecTest.kt` | 440 | Round-trip full state for states at every phase/step/module (encode→decode equals); revision envelope and max-revision Firestore parse; redaction hides seed/drawStack/retiredStack lengths while public fields equal; redacted decode cannot drive engine; private payload host vs member; action encode/decode every action type and malformed/unknown/range rejection; public event whitelist/redaction; corrupt/missing/unknown map/module/enum returns null gracefully; no `colorHex`/hardcoded color fields; JSON fixture stability/golden snapshots. |
| `PowerGridDisconnectSupportTest.kt` | 320 | `markDisconnected` ignores robots/bots/duplicates; 89,999 ms remains grace, 90,000 ms expires using `DisconnectGraceCore`; expiry flips human seat to `isBot=true` once/no penalty; reconnect before expiry clears record and leaves state; reconnect after takeover restores human `isBot=false` and preserves cash/plants/networks/fuel/turn; robot never grace/takeover; core badge labels EN/FA/countdown (`hudBadgeFor`); Bot takeover action driven by SmartBotEngine; no double state mutation; multiple disconnected players independent. |
| `PowerGridStringsRtlTest.kt` | 300 | Every visible string key has nonblank EN and FA; Persian digits ۰–۹ conversion; bidi isolation helper; no letterSpacing/uppercase in Persian styles helper; map/region/city/module/plant bilingual tests for all manifests; localization of logs/errors/tiebreak/tutorial; `PowerGridPalette` contrast token checks (compute contrast ratios core tokens against background pairs; assert body ≥4.5, large/icons ≥3). |
| `PowerGridFxPolicyTest.kt` | 260 | FX cue builders map each event type to bounded cues; batch token drops capped; reduced-motion policy yields zero-duration/static cues; announcements polite vs assertive; no engine imports of Compose/audio (static source check); log cap 200; cross-game import scan for `games.powergrid`. |
| `PowerGridPlatformComplianceTest.kt` | 340 | Robolectric/static checks: zero `Color(0x` outside core/theme; zero raw `AlertDialog(` under games/powergrid; no `requestedOrientation` assignment/findActivity duplicate; imports `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, `GuildMatchSettingsSheet`, `GuildTopHudMenuButton`, `GuildInGameMenuSheet`, leave/host dialogs, `GuildEdgeToEdgeDialog`, orientation effects, `rememberBoardHaptics`; `DisconnectGraceCore` usage; `PlayerNameUtils` usage; catalog 3 modes; Firestore rules/blueprint/tests contain `power_grid`; 5 achievements registered. Mirror/extend `ContributingGuideComplianceTest`. |
| `PowerGridUiRobolectricTest.kt` | 420 | Robolectric SDK 36 Compose tests: lobby uses canonical scaffold/summary/bottom bar/settings sheet and all map/module/player options reachable (zero option removal); workspace mounts top HUD menu with canonical testTag, menu sheet opens tools/leave; dialogs use edge-to-edge; phone portrait/landscape RTL layouts render without overlap; 48 dp minimum touch targets for primary controls; reduced-motion toggles collapse animations; Map city selection/preview/confirm, auction bid, resource stepper, production and victory overlay flows drive engine via VM; accessible table view exposes mirrored actions; no clipped primary labels at 200% font scale (where test harness supports). Split into additional file if approaching 500 lines. |

### 6.3 CI / regression gates

- Keep the full existing suite green (`:app:testDebugUnitTest`) including `ContributingGuideComplianceTest`; new tests must be deterministic and not use wall-clock waits (`runTest`/virtual time for tickers; injected `nowMs` for grace).
- Firestore rules tests run in the existing `/tmp/firestore-test-deps` emulator harness exactly as documented in `CONTRIBUTING.md`; add cases for `power_grid` to `firestore.test.js`.
- Static audits in `PowerGridPlatformComplianceTest` protect architecture rules even if reflection/structure changes.
- No `./gradlew clean`; no emulator/ADB tests.

---

## 7. Verification Checklist

### 7.1 Documentation and content sign-off (before coding complete)

- [ ] Design doc covers all 20 maps (base USA/Germany + 9 double-sided pairs) and all 10 modules, with each special rule represented as a `RuleKind` row in a map/module manifest; no map/module id branch exists in engine/UI logic.
- [ ] Rules reviewer has transcribed every numeric expansion/module value from the official map/module sheets into JSON manifests (initial/refill tables, graph edges, city names/coords, card stats, fees, Stock Companies/Fabled tables, module compatibilities). Base constants (50 Elektro, 10/15/20 slots, step-2 thresholds 10/7/7/6/5 for 2–6 players, 6-card Step-3 market, 17-city end, payout ladder, 42-card 03–40/42/44/46/50 deck, initial resource setup, 3/3/4/5/5 active-region rule, 2p max-4 plants) are golden-verified. **No expansion value is guessed in code.**
- [ ] Every map/module/city/region/plant/rule badge/log/error/tutorial string has nonblank EN and FA copy; no copied official art, card text, logo, or scan is committed.
- [ ] Only intended files changed in the implementation PR; this design task itself modified only `docs/power-grid-design.md`.

### 7.2 Automated gates (implement per `AGENTS.md` / `CONTRIBUTING.md`)

Run in this order before concluding implementation:

```bash
# 1. Architectural / compliance gate — zero failures
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# 2. Full unit + Robolectric suite (all 12 games including Power Grid)
./gradlew :app:testDebugUnitTest

# 3. Debug APK compilation
./gradlew :app:assembleDebug
```

- [ ] `ContributingGuideComplianceTest` passes with updated expected 12-game catalog (`POWERGRID_ID = "power_grid"`), routes, menus, orientation, dialogs, theme, and compliance tests added.
- [ ] Full unit/Robolectric suite passes with zero failures/errors, including all new tests in §6. Robolectric tests annotated `@Config(sdk = [36])`; no `androidTest/`, no `adb`/emulator automation, no `./gradlew clean`.
- [ ] Firestore rules tests pass via the repository's `/tmp/firestore-test-deps` harness documented in `CONTRIBUTING.md`; `firestore.test.js` includes valid/invalid `power_grid` room, redacted-state, action, and cross-game isolation cases.
- [ ] `firestore.rules` `isValidGameId` includes `'power_grid'`; `firebase-blueprint.json` updated; no anonymous auth/Sign-In regressions.
- [ ] `PowerGridContentManifestTest`: all 20 maps + 10 modules + decks load; all enums/params/rules covered; bilingual completeness; compatibility conflicts; base table completeness for players 2–6 and steps 1–3.
- [ ] `PowerGridAuctionTest`, `PowerGridResourceMarketTest`, `PowerGridBuildNetworkTest`, `PowerGridStepTransitionTest`, `PowerGridBureaucracyScoringTest`, `PowerGridMapRulesTest`, `PowerGridModulesTest`, `PowerGridDeterminismTest` all green across players 2–6.
- [ ] `PowerGridBotSimulationTest`: all-bot matches for 2–6 players terminate under action cap on every map and representative module/difficulty combos, invariants hold every step, bots never submit rejected actions, deterministic replay matches.
- [ ] `PowerGridDisconnectSupportTest`: 89,999 ms grace vs 90,000 ms expiry; Smart Bot takeover only for human seats; seamless human reclaim; robots/bots excluded; core badge labels/countdown EN/FA correct.
- [ ] `PowerGridStateCodecTest`: full round-trip for every phase/step/module; redacted payload hides seed/drawStack/retiredStack and preserves public state; Firestore host/member payloads match; malformed/unknown payloads fail safely; all action types encode/decode.
- [ ] `PowerGridFxPolicyTest` + `PowerGridUiRobolectricTest`: FX cue caps/reduced-motion zero durations, canonical test tags/menu kit, 48 dp targets, RTL/digits layout, accessible table, no clipped primary copy at 200% scale, lobby/settings zero option removal.

### 7.3 Static and architecture audits

- [ ] `grep -R "Color(0x" app/src/main/java/com/example/games/powergrid` returns nothing; all `Color(0x...)` lives only in `core/theme/` (`PowerGridPalette.kt` and existing palette files).
- [ ] `grep -R "AlertDialog(" app/src/main/java/com/example/games/powergrid` returns nothing; dialogs use `GuildEdgeToEdgeDialog` or M3 `Dialog(usePlatformDefaultWidth = false)`.
- [ ] No `requestedOrientation =` inside `games/powergrid`; no duplicated `findActivity()`; orientation/fullscreen uses `GameImmersiveFullscreenEffect`/`GameLandscapeImmersiveEffect`.
- [ ] No imports `com.example.games.<other>.*` from `games/powergrid/**` (and no Power Grid imports leaked into other games).
- [ ] Lobby uses `GuildLobbyScaffold`, `GuildLobbyHeader` via scaffold, `GuildLobbySettingsSummaryCard`, `GuildLobbyBottomBar`/`BeveledLacquerCtaButton`, `GuildMatchSettingsSheet`; workspace mounts `GuildTopHudMenuButton` with `testTag = "guild_match_menu_btn"`, `GuildInGameMenuSheet`, `LeaveTableConfirmDialog`, `HostLeaveOrTerminateDialog`; no dead-end controls.
- [ ] All new Kotlin files are <500 lines (`wc -l`); if any exceed, split along §5 boundaries rather than suppressing the rule.
- [ ] All touch targets ≥48 dp; meaningful icons have localized `contentDescription`; snake_case `testTag` on primary controls; `WindowInsets`/status/navigation/cutout padding present; audio/haptics exclusively via `rememberBoardHaptics()`/`LocalSoundManager`/`GuildSoundManager`; no language toggle in Power Grid screens.
- [ ] Five game-tagged achievements registered in `AchievementTracker` with bilingual specs/evaluator and completion wiring; catalog/launcher/online/room sync hooks added for `GameCatalog.POWERGRID_ID`; original icon/banner drawables exist.
- [ ] No direct engine imports of Android/Compose/coroutines/clock/audio; no mutable global/random/currentTimeMillis; engine emits events/logs only; hidden deck data never in redacted/public payloads.

### 7.4 Manual/UX review evidence (no ADB/emulator; use Robolectric screenshots, Compose previews, or desktop review)

- [ ] Phone portrait 320×568 dp, 360×640 dp, 412×915 dp; phone landscape 640×360 dp, 800×400 dp, 915×412 dp; tablet 800×1280 dp, 1280×800 dp; with notches/insets and font scales 100/150/200%.
- [ ] EN LTR and FA RTL screenshots/inspection for lobby, settings sheet, portrait workspace, landscape workspace, auction console, resource market, city inspector, rules/dialogs, victory overlay. Confirm map geometry unmirrored, chrome mirrored, Persian digits, isolated mixed tokens, no letterSpacing/uppercase gaps, 11 sp floor maintained.
- [ ] TalkBack/semantics review of accessible table view and map keys: every action reachable, announcements not spammy, focus trapped in dialogs and restored, focus order logical, 48 dp hit boxes.
- [ ] Reduced motion (system duration scale 0 and in-game Reduce Motion): all transitions instant/≤100 ms fade; no token flights, path trace, pan, sweeps, shake, or springs; rules-critical dialogs immediate; no input blocked by animation.
- [ ] Sound/haptics globals off: game remains fully operable/understandable; cues map to existing `BoardHaptics`/`BoardSfx` only.
- [ ] Full manual rule walkthrough against official rulebook: setup, first-round mandatory auction, last-player min bid, 4th-plant discard/spill, baseload production, step 2 at 10/7/7/6/5 cities (by player count), step 3 at card draw (all three paths), market purge cascades, 2-player 4-plant/3-region variant, 6-player turn loop, 17-city early end with final power-only scoring and tie-break display, plus one map and one module with distinct rules.
- [ ] Performance pass on target device: cached map base not redrawn during token/path/payout FX; no frame jank > budget; FX queue bounded; lifecycle cancellation on background; layout inspector shows no unexpected recomposition storms.

---

## 8. Assumptions, Risks and Content-Authoring Notes

1. **Official content values are manifest data.** Base rules were cross-checked against public rule summaries; expansion/module mechanics and tables (especially numeric refills, setup seeds, exact region/city graphs, Stock Companies/Fabled details, and module-specific edge cases) must be transcribed and reviewed from the official map/module rule sheets before shipping. The design's rule vocabulary covers the named content; if a printed rule cannot be expressed without new semantics, add a `RuleKind`/permission/hook + tests (never a map/module id branch).
2. **Edition variants.** Quebec/Baden-Württemberg, Northern Europe, Deck 2, and promo/module printings may have edition-specific values or compatible deck rules. Manifest `id` + params represent the chosen canonical edition; the lobby shows rule badges/summaries; tests pin the chosen values.
3. **Stock Companies and Fabled are isolated handlers.** They plug into the same immutable state via `STOCK_COMPANIES_MODE` / `FABLED_POWERS` and their own runtime sections/controllers. They must not complicate or slow the standard path when disabled; compile-time hooks ensure no dead options and no unverified assumptions. If exact official mechanics diverge, update the handler's manifest contract and tests.
4. **Map geometry is original.** All 20 maps need original normalized city coordinates, edge paths, region washes/hatches, and bilingual names; official board art is not embedded. City counts/regions may differ from 42/6; the engine derives everything from manifests.
5. **Hidden information model.** Power Grid is public information except deck order/seed. Host authority + redaction is the security boundary for Nearby/Online; local Pass & Play stores full state locally. Never accept state-changing actions from redacted clients.
6. **2–6 players with Robots/bots.** Seats include robots/bots in player count; active-region counts and refill tables are table-indexed 2–6. 2-player game keeps the 17-city end and max 4 plants. Bot takeover is identity-preserving and does not change seat/player count.
7. **No host migration invention.** Online/Nearby rely on existing platform host/room lifecycle; only human reconnect within the 90 s grace and Smart Bot takeover are added for every human seat per `DisconnectGraceCore`. Host disconnect/room termination follows existing `GuildHallNavContext`/repository behavior.
8. **No official assets.** Original art direction, vector draw commands, icon/banner art, and optionally generated textures must not copy Hasbro/Rio Grande/2F-Spiele logos, card illustrations, board diagrams, or card text. Rule names/factual mechanics are referenced as functional game rules only.
9. **Parallel scaffold note.** If implementation has already started in a worktree, use §5 as the target decomposition: split over-500-line files, replace ad-hoc map/module branches with manifests/rule hooks, preserve any existing passing serialized contracts/test tags, and re-run all gates. No implementation beyond this document was authored in this task.

---

## 9. Summary

**Document path:** `docs/power-grid-design.md`

**Key decisions:**
- Art direction **THE LOAD DISPATCHER'S TABLE**: an original mid-century municipal grid-control tabletop — cream enamel map sheet, copper bus traces, porcelain city lugs, steel/brass instrument panels, analog lamps/meters — with all color hexes centralized in `core/theme/PowerGridPalette.kt` (zero hardcoded colors in `games/powergrid`), 48 dp touch targets, ≥11 sp functional text, contrast/icon/shape alternatives, and full EN/FA RTL without mirroring geography.
- Motion/feedback is **event-driven and interruptible**: engine emits immutable `PowerGridEvent`s; UI cue controller animates bids, plant flights, resource token ladders, path traces/house plugs, bureaucracy payout pulses, phase/step banners, and victory reveal with skip/reduced-motion instant fallbacks and cached map layers/zero-recomposition FX.
- **All 20 maps and 10 modules are data-driven manifests** (`RuleKind` + typed `RuleParams` + `MapRule`/`ModuleRule` manifests under `app/src/main/resources/power_grid/manifests/`), compiled into `CompiledRuleSet`; no engine/UI branch on map or module ids. Base USA/Germany, 9 map-board pairs, Deck 2, Flux Generator, Umspannwerk, Rohstofflager, Speicherkraftwerk, Robots, Industriespionage, Steuereintreiber, Stock Companies, and Fabled each have explicit rule entries and compatibility validation.
- **Exact deterministic engine state machine** for 2–6 players: `ORDER → AUCTION → RESOURCES → BUILD → BUREAUCRACY → ORDER/GAME_OVER`; immutable models/actions/events; exact auction, resource ladder/refill, shortest-path building/slot/network/cap rules, market purge, step 2 (`10 / 7 / 7 / 6 / 5` cities for 2–6 players) and step 3 (all three card-draw paths), 17-city end-trigger after full Build phase, final power-only scoring, and tie-breaks. All randomness seeded; hidden deck order redacted; host-authoritative Online/Nearby via Moshi `POWERGRID_V1` payloads/Firestore map shape.
- **Bots and disconnects:** deterministic 3-level `PowerGridBotAi` plus robot seats for all phases; `PowerGridDisconnectSupport` delegates 90 s grace/takeover/reclaim to `DisconnectGraceCore` with seamless human control restoration and no grace for robots.
- **Modular delivery:** focused file breakdown under 500 lines each, complete test matrix (engine/rules/manifests/bots/codec/disconnect/FX/UI/Robolectric/compliance), Firestore rules/blueprint/test and 5-achievement integration, plus a concrete verification checklist and explicit content-authoring sign-off for official expansion tables.

