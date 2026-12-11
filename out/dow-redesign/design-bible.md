# THE FROSTLINE LEDGER
## Dead of Winter — complete redesign bible for the parallel build

**Status:** implementable art direction, anatomy, dice contract, and file ownership. This is a brief, not a mood board.
**Scope:** the Dead of Winter feature in `feature/dead-of-winter` only. No other game is touched.
**Reference rule:** the local photographs and the public rules summary are used for composition, material, hierarchy, and interaction only. No card art, card text, illustration, logo, or scan is copied. All new art is original Compose/Canvas art or the existing local imagery (`img_dow_loc_*.jpg`, `img_dow_cardback.jpg`, `img_dead_of_winter_hero`).

---

## 0. Evidence ledger and non-negotiables

### What was read and run in this session

- Current UI: `ui/components/DowBoardCanvas.kt` (1,397 lines), `DowVisualPrimitives.kt` (370), `DowDialogs.kt` (1,207), `DowHudAndDock.kt` (944), `DowArchiveAndEnd.kt` (689), `ui/screens/DowMatchWorkspaceScreen.kt` (784), `DowLobbyScreens.kt` (992), `DowTutorialScreen.kt` (647), `ui/DowStrings.kt`, `ui/DowThemeTokens.kt`, `core/theme/Type.kt`.
- Current rules/state: `model/DowModels.kt`, `engine/DowEngine.kt` (2,214), `engine/DowBotAi.kt`, `engine/DowStateCodec.kt`, `data/DowBoard.kt`, `data/DowSurvivors.kt`, `data/DowItems.kt` structure.
- References viewed: `dow-pics/20261207_012134.jpg` (colony board and occupant strip), `012417.jpg` (survivor cards and rose exposure die), `012302.jpg` (location-card anatomy), `012339.jpg` (rose exposure die), `012206.jpg` (item cards), and `review-live/dow720_board_v2.png`.
- Baseline check run: `./gradlew :app:testDebugUnitTest --tests 'com.example.games.deadofwinter.*' --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 1m 26s**; test XML totals 3+9+7+3+9+5+7 = **43 tests, 0 failures, 0 errors**.
- Contrast check run with `python3 -I`: Ink `#1B1917` on Parchment `#D8C9A6` **10.71:1**; Oxblood `#6F1D27` on Parchment **6.82:1**; Crimson `#9B2340` on Parchment **4.74:1**; Bone `#F4EEDC` on Ink **15.12:1**; Parchment on ColonyPlate `#2C3D4D` **6.82:1**; Hazard on Ink **7.25:1**; Oxblood on Table `#120F0C` **1.71:1** (do not use). Full table in §8.
- Dice probabilities recomputed with `python3 -I`; exact values in §6.3.
- Supplied audits are cited as **[BOARD]**, **[COLONY]**, **[CARDS]**, **[DICE]**, **[UX]** for observations not re-read line-by-line here.

### Not run / not verified
- No Android emulator, adb, or live build was run in this session. Portrait, RTL, font-scale, and target-viewport screenshots are **not verified**. The supplied `dow-pics/review-live/` set is mixed-build: `dow720_board_v2.png` matches the current 34dp/4dp controls, while `dow720_school_focus.png` matches the pre-`4fe9f27` 40dp/180dp layout **[BOARD]**.
- The full project test suite and `assembleDowtest` were not run; only the DOW unit suite above.
- New dice tests do not exist yet; they are specified in §6.10.

### Non-negotiables
1. **Rules truth beats art.** The engine's shared three-slot entrance capacity (`DowEngine.kt:1536`, `:1557`), colony capacity 8 (`DowEngine.kt:29`), location capacity 4 (`DowBoard.kt:34`), and noise cap 3 (`DowEngine.kt:464-466`) are the source of truth. The reference's 24 occupant circles and 4 ear sockets are not copied into UI if they contradict state.
2. **Readability floor.** No functional text below **11sp** effective; stamps/labels at least **9sp**; 8sp only for non-essential card codes. No platform `FontFamily.Serif`. No text inside a scaled camera layer.
3. **RTL is structural.** Mirror chrome, cards, and dialogs; do not mirror the map. Every number goes through `DowStrings.digit`/`number`, with bidi isolation for compounds.
4. **Determinism.** No `Random.Default` or `UUID.randomUUID()` inside the engine; every die kind, face, draw, and bite decision lives in state and is replayable.
5. **No copied assets/text.** Use existing local photos as photo panels; draw everything else. Do not reproduce the photographed Persian card text, the handprint/bite card scan, the food-brand label, the card illustrations, the board illustration, or any logo. The references are for composition, material, hierarchy, and interaction only.

---

## 1. The visual direction: **THE FROSTLINE LEDGER**

> A snowbound 1954 municipal survival diorama on a dark oak table. Every surface is official paper — warm index cards, cool mimeographed forms, fibrous manila envelopes — printed in coal ink, oxblood, rust, and hazard yellow, with brass hardware and frost at the edges. The colony is a walled floor plan with six numbered doors, a brass morale rail, a pantry of tins, and a named care corner. Location cards are field dossiers with full-bleed winter photographs and die-cut threat sockets. Items are evidence-bag still-lifes. Dice are physical objects: parchment action dice and a rose polyhedral exposure die. The horror is bureaucratic and quiet — missing names, a stamped OVERRUN, a lamp dimming as morale falls.

### 1.1 Five pillars
1. **The colony is a place, not a dashboard.** Walls, roof, chimney, snow load, six doors, bunks, stove, pantry, waste heap, workshop, radio, memorial. The player reads danger by direction, not by a table.
2. **Cards are objects on a table.** Every card has paper stock, edge thickness, a contact shadow, one deck tab, one handling mark, and a physical way to reveal it. No card is a UI tile.
3. **People before numbers.** Survivor portraits, names, base rings, conditions; helpless people are named tokens. Numbers are stamped instruments around them, not the largest thing in the room.
4. **The cold is the clock.** Morale, food, waste, and frost are visible pressure. The lamp dims, windows frost, snow gathers at doors. Death is quiet and stamped, never gory.
5. **Readability is the art.** Screen-space cards and colony; only the map camera scales. 11sp floor, 4.5:1 body contrast, 48dp targets, no hidden primary actions.

### 1.2 What survives from the current build
- The frozen-town map sheet, deckled paper, fold lines, grain, snow, rust, dark wood table (`DowBoardCanvas.kt:343-389`, `:559-587`).
- The four hand-drawn vignettes: pond, rail depot, row houses, church/graveyard (`DowBoardCanvas.kt:469-557`). Relocate them into visible map margins; do not discard.
- The location photo family and dossier language (`DowBoardCanvas.kt:619-716`, `DowVisualPrimitives.kt:45-98`).
- The palette in `DowThemeTokens.kt:12-39`: Parchment, Ink, Oxblood, Hazard, Rust, Moss, Frost, Navy. Refine, do not replace.
- Wax seals, stamped labels, standee silhouettes, pip dice, parchment action tiles (`DowVisualPrimitives.kt:120-179`, `DowHudAndDock.kt:634-660`). Extend this vocabulary.
- Bilingual content and per-surface RTL (`DowBoardCanvas.kt:618`, `:899`).
- Deterministic seed 1954 for static map texture (`DowBoardCanvas.kt:341`).

### 1.3 What is killed
- The 1600×1000dp poster scaled by one `graphicsLayer` (`DowBoardCanvas.kt:144-168`, `:223-234`). This is the root cause of the 2.7sp card copy and 8–11dp standees.
- The navy rounded dashboard colony (`DowBoardCanvas.kt:900-932`) and its 27sp title over a 9sp crisis (`:936-950`, `:1118-1134`).
- The 2×3 row-major entrance table (`DowBoardCanvas.kt:1165-1181`).
- Location photos on item cards (`DowHudAndDock.kt:876-886`).
- 5.4–6sp HUD labels (`DowHudAndDock.kt:290`, `:300-310`) and 30dp icon targets (`:266-275`).
- The fixed 330dp privacy card with a 288dp image and no scroll (`DowDialogs.kt:901-977`).
- The 172dp crisis mini-card in a horizontal scroll (`DowHudAndDock.kt:345-357`, `:191-212`).
- The 54dp module rail scaled to 18dp (`DowBoardCanvas.kt:122`, `:1331-1388`).
- Generic Material icons on game objects (Restaurant/Build/Warning/Shield/Delete at `DowHudAndDock.kt:911-921`).
- `FontFamily.Serif` in cards and dialogs (`DowBoardCanvas.kt:700`, `DowHudAndDock.kt:796`, `DowDialogs.kt:958`).

### 1.4 Palette (Foundation)

| Token | Hex | Role |
|---|---|---|
| `Table` | `#120F0C` | Dark oak table; darkest field |
| `TableWood` | `#241A13` | Table grain |
| `TableEdge` | `#080706` | Vignette edge |
| `Ink` | `#1B1917` | Primary print |
| `InkSoft` | `#39332C` | Secondary print |
| `InkMuted` | `#4A423A` | Body copy on paper (7.03:1 on Index) |
| `Parchment` | `#D8C9A6` | Default paper |
| `ParchmentLight` | `#EDE4CE` | Paper highlight |
| `ParchmentWarm` | `#CBB88E` | Paper shadow |
| `ParchmentDark` | `#A8926A` | Aged edge |
| `PaperIndex` | `#E6D9B8` | Warm index stock (items, survivors) |
| `PaperForm` | `#D9D2BF` | Cool mimeographed stock (crisis, crossroads) |
| `Manila` | `#C8AE80` | Envelopes, secret objectives |
| `Bone` | `#F4EEDC` | Chalk/bone ink on dark |
| `PaperShadow` | `#6E5C3F` | Contact shadow |
| `Oxblood` | `#6F1D27` | Wax, danger labels on paper (6.82:1) |
| `Crimson` | `#9B2340` | Active danger, bite (4.74:1 on Parchment) |
| `Blood` | `#4A1118` | Dried blood, dark red |
| `ExposureRose` | `#A64C5A` | Rose polyhedral exposure die body (not text) |
| `Rust` | `#8A4B2A` | Waste, wear, metal |
| `Hazard` | `#C9A227` | Alert band, selection pin, crisis |
| `Brass` | `#B08A4A` | Morale rail, pins, clips |
| `Moss` | `#4F6B4E` | Safe icons only (4.23:1 on Index) |
| `MossInk` | `#3F5A3E` | Safe text (5.46:1 on Index) |
| `Frost` | `#8EA3B0` | Cold, bots, frostbite |
| `Ice` | `#BFD2DA` | Ice highlight |
| `Steel` | `#5B6B72` | Utility chrome |
| `ColonyPlate` | `#2C3D4D` | Colony floor plate, blue-gray (not navy block) |
| `ColonyPlateLight` | `#3A5062` | Colony plan highlight |
| `Snow` | `#DCE6EA` | Snow, frost on glass |
| `Purple` | `#5B4565` | Raxxon/special zombie only |
| `Lamp` | `#E8B968` | Warm interior light |

Rules: red is reserved for danger/betrayal; hazard yellow is an instrument, not decoration; no Material palette; no glossy digital gradients. On dark chrome use `Bone`/`Parchment`/`Hazard`; never Oxblood text on Table (1.71:1).

### 1.5 Materials (Foundation)

| Material | Construction | Use |
|---|---|---|
| `INDEX` | warm `PaperIndex` + 70-grain cache + rust flecks + top-left 1dp Bone highlight + 2dp bottom-right shadow | items, survivors, location cards |
| `FORM` | cool `PaperForm` + mimeo lines + punch holes + slight misregistration | crisis, crossroads, reports |
| `MANILA` | `Manila` + fiber + string/wax | secret objectives, envelopes |
| `PHOTO` | white 3dp border, 1dp Ink rule, photo paper | location/survivor photo windows |
| `CARD_BACK` | manila/ink, deck seal, no glossy | decks, contribution backs |
| `BRASS` | flat brass, 0.6 alpha specular, no chrome | morale rail, pins, clips, tracks |
| `WAX` | radial oxblood, 1dp darker rim, stamped imprint | seals, selection tabs |
| `FROST` | translucent `Ice` edge crystals, never over text | frozen windows, standee edge, door drift |

Every card and token gets:
- a **contact shadow** (2dp, 0.35 alpha, offset 0,2) and **ambient shadow** (8dp, 0.22);
- a **1dp paper-edge highlight** on the top-left and a 1dp `PaperShadow` line on the bottom-right;
- **one** handling mark chosen deterministically from card id: date stamp, paper clip, punch hole, coffee ring, tape, wax fleck. No uniform grunge overlay.

### 1.6 Typography (Foundation)

Bundled families only, from `core/theme/Type.kt`: `PlayfairDisplayFontFamily`, `PlusJakartaSansFontFamily`, `JetBrainsMonoFontFamily`, `ChangaFontFamily`, `BalooBhaijaan2FontFamily`.

| Role | EN | FA | Size / weight | Use |
|---|---|---|---|---|
| Display | Playfair Display Bold (700) | Changa 750 | 28–34sp | scenario, victory, colony sign |
| Card title | Playfair Display Bold | Changa 700 | 20–22sp | crisis, crossroads |
| Object name | Plus Jakarta Sans Bold (700) | Baloo 800 | 14–16sp | location, survivor, item |
| Body | Plus Jakarta Sans | Baloo 400/500 | 11–13sp, line 1.35–1.5 | rules, narrative, logs |
| Label / stamp | Plus Jakarta Sans Bold, caps 0.8–1.2 tracking (EN only) | Baloo 700, caps, **0 tracking** | 9–11sp | DOORS, OVERRUN, QUIET |
| Instrument | JetBrains Mono Bold | Baloo 800 | 10–12sp | numbers, codes, die ranks |
| Micro | JetBrains Mono | Baloo | 8sp | card code only, never rules |

Bans: platform `FontFamily.Serif`; essential text below 11sp; fixed-height text containers; Persian letter-spacing; Latin digits inside Persian sentences. `DowStrings.number()` wraps compounds in FSI/PDI (`\u2068…\u2069`).

### 1.7 Icon language (Foundation)

No Material icons on cards, board, tokens, or tracks. Define `enum class DowGlyph` with the members below and procedural Canvas drawings, with two silhouettes per glyph family where needed:

| Glyph | Shape | Meaning |
|---|---|---|
| `TIN` | cylinder with key tab | food |
| `JERRYCAN` | rectangle + handle | fuel |
| `PILL` | capsule / cross | medicine |
| `RIFLE` | long barrel + stock | weapon |
| `WRENCH` | hex head + handle | tool |
| `BUST` | head + shoulders | survivor |
| `CARTRIDGE` | capsule with rim | bullet |
| `FLASK` | conical flask | experiment |
| `BUNDLE` | tied irregular polygon | junk |
| `EAR` | circle + two arcs | noise |
| `SHAMBLER` | drooped head + shoulders | zombie |
| `PLANKS` | three angled rectangles | barricade |
| `SNOWFLAKE` | six-point crystal | frostbite |
| `DROP` | teardrop | wound/bleeding |
| `BLACK_DROP` | teardrop with slit | despair |
| `TEETH` | arc with three notches | bitten |
| `BELL` | bell | morale |
| `PINNED_SHEET` | sheet + pin | objective |
| `RADIO_TOWER` | triangle + waves | crisis |
| `DOOR` | arch + inward arrow | entrance |
| `HOUSE` | roof + chimney | colony |
| `CROSSROADS` | signpost | crossroads |
| `SEAL` | wax circle | secret/personal |

Color-blind rule: shape + glyph + label + position, never color alone. The nine item kinds share glyphs and deck-tab shapes: FOOD (circle tab), FUEL (square), MEDICINE (pentagon), WEAPON (long tab), TOOL (hex), SURVIVOR (bust tab), BULLET (capsule), EXPERIMENT (flask tab), JUNK (torn tab). FOOD and EXPERIMENT may both be Moss, but their glyph/tab differ.

### 1.8 Texture and lighting

- **Light:** single key from top-left (315°), warm `Lamp` at 22%, cool `Frost` fill at 8% from bottom-right. Every object casts down-right.
- **Paper:** cached grain bitmap, not 70 `drawCircle` calls per frame (`DowVisualPrimitives.kt:76-95`); deckle edge via `paperEdgePath` (`DowVisualPrimitives.kt:318-344`), currently dead code — use it on map sheet and envelope flaps.
- **Ink:** letterpress deboss (0.5dp offset), stamp ink bleed (0.6 alpha), slight misregistration of accent rules (0.5dp).
- **Snow:** drifts at doors, frost crystals at window corners, breath fog near the stove. No full-screen noise.
- **Table:** dark oak with grain and cup rings; the map sheet has a visible deckled top/bottom edge and a 24dp table margin at fit.

### 1.9 Horror tone

Quiet bureaucratic dread. Blood is brown-black, not bright; a bite is a handprint/teeth indentation, not viscera; a dead survivor is a covered shape with a red `LOST` stamp; the memorial wall has names. One high-contrast red mark per surface, maximum. Sound is wind, wood, paper, a stove; no screams. The copy voice is short, human, sentence case; all-caps only for stamps. Examples (original copy, not card text):

- “Six doors. One stove. Everyone eats.” / «شش در. یک اجاق. همه غذا می‌خورند.»
- “Three tins into the pot. Six left.” / «سه قوطی در دیگ. شش باقی مانده.»
- “The pot is empty. Starvation 2: −2 morale.” / «دیگ خالی است. گرسنگی ۲: −۲ روحیه.»
- “They’re at the door.” / «پشت در هستند.»
- “Door 03 is full. The next one kills.” / «در ۰۳ پر است. نفر بعدی می‌کشد.»
- “___ is gone. They were in our care.” / «___ رفت. آن‌ها زیر پرستار ما بودند.»
- “Bitten. They don’t come back.” / «گاز گرفته شد. برنمی‌گردند.»
- “The chain stops here. ___ lives.” / «زنجیره اینجا می‌ایستد. ___ زنده می‌ماند.»
- “The lamp is low.” / «چراغ کم‌سو شده.»
- “The colony endures. For now.” / «کلنی دوام می‌آورد. برای حالا.»

---

## 2. Board anatomy

### 2.1 Architectural rule: split the camera from the objects

The board is **not** one scaled poster. It has four layers:

1. **Map camera layer** (Canvas, `withTransform`): map sheet, roads, districts, landmarks, district labels, weather. Only this layer scales and pans.
2. **Colony plan overlay** (Canvas/Composable): screen-space, anchored at the center of the play area on phone and tablet. It never scales with the map camera, so the anchor cannot disappear.
3. **Location cards** (Compose overlays): screen-space, fixed dp sizes, projected from rail slots; never inside the camera transform.
4. **Chrome/tracks/controls**: screen-space, outside the camera, inside safe bands.

This is the structural answer to the 2.7sp card copy and 8dp standees. Map zoom is an inspection tool; card text never depends on it. The prior `focus()` requests 2.45× then `clampPan` truncates it (`DowBoardCanvas.kt:180-202`, `:171-178`), and FIT resets to 1.0 (`:296-299`), shrinking the board to 302×189dp at 640×360. The new camera never fakes a center it cannot reach: `reveal(id)` either fits the target, pans to the nearest safe frame, or just highlights the rail card.

### 2.2 Canonical map geometry (logical 1600×1000, in `DowBoardCanvas.kt`)

| Object | Logical rect/point | Notes |
|---|---|---|
| Map sheet | `(24,20)-(1576,976)` | visible deckle + table margin |
| Colony compound | `(520,300)-(1080,700)` | 560×400; floor plan + roof + chimney |
| Grocery district | center `(230,170)` | top-left; awning + cans |
| School district | `(800,150)` | top-center; bell tower |
| Gas district | `(1380,170)` | top-right; canopy |
| Police district | `(230,850)` | bottom-left; lamp |
| Hospital district | `(800,880)` | bottom-center; cross |
| Library district | `(1380,850)` | bottom-right; columns |
| Raxxon | `(180,520)` | left edge; sealed lab |
| Bandits | `(1420,520)` | right edge; fence |
| Graveyard | `(250,730)` | left-bottom; stones |
| Lone Wolf den | `(1370,730)` | right-bottom; shed |
| Frozen pond | `(80,400)-(300,680)` | visible west margin |
| Rail line | y≈80, x=0..1600 | visible top margin |
| Church | `(1180,60)` | visible top-right |
| Row houses | `(60,780)` | visible bottom-left |
| Main street | cubic path x=80..1520, y=520±40 | replaces uniform grid |

Vignettes are redrawn into these margins, not hidden under cards. The map uses `Path`/`cubicTo`/`drawLine`; no `Random` in draw. Precompute paths in `drawWithCache`. Faded street labels are stenciled 9sp, low contrast, decorative; do not carry essential state.

### 2.3 Wide landscape phone (533×320dp and 640×360dp)

**Chrome budget:** HUD 48dp + deck 88dp. Board viewport 184dp at 533×320 (**57.5% of height**) and 224dp at 640×360 (**62%**), versus the current 168dp/152dp after `top=50`/`bottom=118` (`DowMatchWorkspaceScreen.kt:173`). The 48dp touch areas may extend 4dp beyond a visual band without clipping.

```
┌──────────────────────────────────────────────────────────────┐
│ HUD 48: [48 exit] [TURN Reza · PLAYER TURN] [3/6] [CRISIS 3/4] [48 menu] │
├────────────┬───────────────────────────────┬─────────────────┤
│ 01 GROCERY │                               │ 04 POLICE       │
│ 02 SCHOOL  │      COLONY PLAN 200×180      │ 05 HOSPITAL     │
│ 03 GAS     │      frozen map behind        │ 06 LIBRARY      │
│ 136×58     │      [48 MAP]                 │ 136×58          │
├────────────┴───────────────────────────────┴─────────────────┤
│ DECK 88: identity 24+88 │ 4 survivors 4×36 │ dice 4×34 │ 6 actions 6×52 │ 68 END │
└──────────────────────────────────────────────────────────────┘
```

- **Side rails:** 136dp wide; three cards per side, each `weight(1f)` with a 4–7dp gap, min 48dp, max 72dp (≈58dp at 533, 70dp at 640). Cards are collapsed tabs (§3.2), not full cards. Tap opens the full location sheet.
- **Center:** 245dp wide at 533, 324dp at 640. Colony plan 190×170 at 533, 240×200 at 640. Six door plates are 44×32 visual with 48dp hit boxes (2 left, 2 bottom, 2 right). Map art behind; a 48dp `MAP` button opens the full map sheet.
- **No permanent zoom column.** The old `CenterEnd` column (`DowBoardCanvas.kt:282-300`) overlapped cards/colony. Zoom lives in the reserved map sheet and in a 48dp tray that appears only when the map sheet is open.
- **Deck:** two bands. Band 1 (40dp, 48dp hit areas allowed to extend): 24dp avatar + 88dp name/status + 4 survivor chips (36dp visual) + 4 dice (34dp visual) + loaded-die chip. Band 2 (48dp): Move, Search, Attack, Barricade, Item, Ability (6×52dp, icon + 11sp label, 2 lines allowed) + 48dp More + 68×48 End Turn. All primary actions visible; no horizontal scroll for primary actions.
- **HUD duplicates removed.** No FOOD/WASTE/HELPLESS/MORALE/OBJECTIVE duplication; the colony plan shows the instruments. HUD keeps turn/phase, round, crisis score/needed, exit, menu.
- **Feedback:** 3s ink-stamp toast above the deck; one-line event ticker; delta chips (`+1 morale`, `−1 food`, `+2 zombies`).

### 2.4 Tablet landscape (≥900×600dp; reference 1280×800)

**Chrome budget:** HUD 56dp + deck 72dp; board 672dp at 800 (**84%**).

```
┌───────────────────────────────────────────────────────────────────────┐
│ HUD 56: [48 exit] [TURN chip] [round 1..max] [CRISIS 3/4] [48 menu]  │
├──────────────┬───────────────────────────────────────┬───────────────┤
│ 01 GROCERY   │        frozen town map + margins       │ 04 POLICE     │
│ 176×216      │   ┌─────────────────────────────┐     │ 176×216       │
│ 02 SCHOOL    │   │ COLONY 560×440              │     │ 05 HOSPITAL   │
│ 03 GAS       │   │ 8 bunks · 6 doors · tracks  │     │ 06 LIBRARY    │
│              │   │ pantry/heap/workshop/radio  │     │               │
│              │   └─────────────────────────────┘     │               │
│              │   [outposts 4 × 128×76]               │               │
├──────────────┴───────────────────────────────────────┴───────────────┤
│ DECK 72: identity 228 │ survivors 4×44 │ dice 5×38 │ actions 6×58 │ 86 END │
└───────────────────────────────────────────────────────────────────────┘
```

- Centered composition: margins 160dp, left rail 160–336, center 360–920 (560dp), right rail 944–1120. Cards 176×216, 3 per rail, 8dp gaps, 664dp total; board local y 4–668.
- Full location-card anatomy fits at 176×216: 24 nameplate + 100 photo (150×100, exact 3:2) + 30 hazard + 42 search + 20 footer.
- Colony 560×440; door plates 80×56 visual (48dp hit); 8 occupant pegs; morale rail east wall; objective west wall; crisis radio south; supply tray southwest; waste heap southeast; workshop northeast; memorial west-south; stove center-south; lamp center.
- **Reserved zoom gutter:** 48dp wide at x=1224–1272, y=240–408, outside the camera and cards. +/−/fit, 48dp each, scale readout `1.0×`. No overlap with colony or cards.
- Round track 1..maxRounds along the top map margin, right-to-left in RTL.

### 2.5 Portrait (320×533dp and 360×640dp)

Portrait is a **field journal**, not a squeezed landscape. Remove the landscape lock (`DowMatchWorkspaceScreen.kt:772-784`); use `SCREEN_ORIENTATION_UNSPECIFIED` inside DOW.

```
┌──────────────────────────────┐
│ HUD 56: exit | turn | 3/6 | crisis 3/4 | menu │
├──────────────────────────────┤
│ COLONY summary 176–232dp     │
│ plan + 6 doors + morale/food │
├──────────────────────────────┤
│ MAP banner 56–88dp [OPEN MAP]│
├──────────────────────────────┤
│ 01 GROCERY   │ 02 SCHOOL     │
│ 03 GAS       │ 04 POLICE     │
│ 05 HOSPITAL  │ 06 LIBRARY    │
│ 2×3 grid, 96–112dp rows      │
├──────────────────────────────┤
│ OUTSKIRTS row 4×64dp         │
├──────────────────────────────┤
│ DECK 128 (identity + 2×48 rows)│
└──────────────────────────────┘
```

- Content viewport 456dp at 360×640 (640−56−128), 349dp at 320×533. At 360: colony 232 + map 88 + gap 16 + first row 112 = 448 ≤456. At 320: colony 176 + map 56 + gap 16 + first row 96 = 344 ≤349. First paint shows the colony, map, and first location row; the rest scrolls. No zoom is required to read any location; the full map sheet is optional.
- Portrait colony summary is a **room card**, not a dashboard: plan, six doors, 8 pegs, morale rail number, food tins, waste heap, care corner. Tap opens the full colony room.
- Location tabs are 164×112 at 360, 148×104 at 320; name 11–12sp, 3 door sockets, survivor count, deck count. Tap opens the full sheet.
- The deck is an identity band plus two 48dp action rows, so all 6 primary actions + More + End keep 11sp labels and 48dp targets.

### 2.5b Portrait lobby and story picker

The lobby is portrait-first but must not collapse in landscape.

- **Portrait 320–360dp:** 120dp hero (not 158dp); 64dp sticky Start summary bar with `2 survivors · Stockpile · Ready` or an inline reason; content scrolls beneath. Story picker is a 2-column grid of 148×176 cards (original typographic poster per story, not the same hero crop four times), with goal/difficulty on the card and a 48dp wax-seal check + gold rim + 1.02 scale for selection. Seats are a vertical strip of 48dp avatar/color/delete controls; rules collapse by default.
- **Landscape 533×320 / 640×360:** 96dp hero, 56dp sticky Start bar, two-pane content: left 60% story picker (horizontal snap), right 40% seats (scroll); both panes scroll independently. Start is always visible; the seats and rules are not below the fold.
- **Tablet:** same two-pane, 120dp hero, 3-column story grid, more air; no 640dp content cap.
- **Start validation:** disabled with an inline reason (`Need 2 survivors`, `Need one human`) computed from `uiState.passAndPlaySeats`; no silent no-op. The current Start button is always enabled (`DowLobbyScreens.kt:850-860`) and the only validation lands in an unread `bannerMessage` (`DowSessionViewModel.kt:370-385`) [UX].

### 2.6 Colony plan anatomy (screen-space)

| Zone | Position | Content |
|---|---|---|
| Bunks / occupant rail | north wall, 8 pegs | survivors standing; names 11sp on inspector |
| Care corner | northwest floor mats | named helpless people, seated/bowed |
| Memorial wall | west-south | names of the fallen, chalk ticks |
| Objective sheet | west wall | pinned paper, progress stamp `3/10`, goal 11sp |
| Morale rail | east wall | 10 brass holes, red peg, starvation tags |
| Workshop | northeast | 3 improvement slots, bullets box, scorch marks |
| Radio / crisis | south wall | pinned crisis card, score/needed badge |
| Pantry | southwest | tins, required-food tag |
| Waste heap | southeast | paper heap, 10-notch bundle, `−1 morale` tag |
| Stove + lamp | center-south | warm light; lamp dims with morale |
| Doors | perimeter | 01/02 west, 03/04 south, 05/06 east |

**Door plates:** 3 shared sockets each (zombie or barricade competes), inward arrow, number plate, snowdrift wedge 0–3, next-arrival pin (`colonyZombieEntranceCursor`), and a state stamp:
- `QUIET`: 0 zombies, 0 barricades.
- `STIRRING`: 1–2 pieces.
- `SEALED`: at least one barricade, capacity full or not.
- `FULL — NEXT KILLS`: 3 zombies, 0 barricades.
- `OVERRUN`: a kill just happened; red crack/stamp for one beat.

The current engine already absorbs a zombie into a barricade at a non-full door (`DowEngine.kt:1536-1548`); keep that. The current engine auto-picks the most threatened door for a barricade (`DowEngine.kt:1917-1926`) because `DowSessionViewModel.barricade()` sends no entrance index (`DowSessionViewModel.kt:527-534`). The UI must label the button with the predicted door (`Barricade door 03`) and highlight it; do not imply a tap-to-target gesture that the dispatcher cannot send. Door-specific targeting is an **unowned VM dependency** (§9.4).

### 2.7 Map art and card pockets

- Under each rail card, draw a printed pocket: four corner brackets, dashed stitch, location number, 6dp offset. On tablet it sits on the map; on phone it is a 4dp bracket at the rail edge.
- A 1dp leader line runs from the card's inner edge to its district; selected card's line becomes 2dp hazard yellow; others 0.6 alpha.
- A small landmark silhouette at each pocket: awning, bell tower, gas canopy, police lamp, hospital cross, library columns.
- Replace the uniform road grid with main street, rail line, frozen pond/river at one edge, irregular lots, faded street labels.
- Draw the colony compound footprint under the panel. Restore the deckled top/bottom sheet edge and table margin at fit.
- Module outposts are places, not a rail (§2.10).
- Rail cards get seeded ±0.6° rotation and 1–3dp jitter from card id; the selected card straightens, lifts 6dp, and gets a brass pin; others dim to 0.85 alpha. No perfect grid.

### 2.8 Camera, focus, and zoom

- `BoardCamera(fitScale, zoom, pan)`; `fitScale` computed from content bounds, not 1.0.
- `zoom` range `fitScale..2.4×fitScale`; only the map layer scales.
- `reveal(id)` behavior:
  1. If the location card is in a rail: select it, scroll rail if needed, draw ring/leader; do not zoom.
  2. If it is an outpost: open the outpost sheet and highlight.
  3. If `focusMap(id)` is requested: compute the district rect; if it fits at ≤2.4×, animate scale+pan together; if not, pan to the nearest safe frame with 24dp padding and draw a focus ring.
  4. Never center an edge card by clamping and pretending; no 12-step linear loop.
- `FIT` animates to computed fit, 320ms; double-tap toggles fit/2× anchored at the tap.
- One-finger drag pans only when `zoom > fitScale`; two-finger pinch always; no gestures on cards.
- Zoom controls: 48dp, reserved gutter on tablet; map sheet on phone. Scale readout `1.5×`, disabled states, semantics, haptics. `FIT` is labeled “Overview” in copy, not a tiny three-letter button.

### 2.9 Safe bands and insets

- Root uses `WindowInsets.safeDrawing`; HUD at top, deck at bottom, board between them in a `Column`, not guessed padding.
- `displayCutoutPadding` on HUD/deck horizontal edges; 24dp minimum from a cutout to a control.
- Landscape notch: exit at least 24dp from the edge; End Turn not under the gesture bar.
- Side margins 8dp on phone, 24dp on tablet; 8dp minimum between interactive edges.
- The board never draws under the status bar or navigation bar; the old launcher issue (`GameLauncherScreen` scroll uses only nav padding) is outside DOW ownership but must not be repeated here.

### 2.10 Module outposts

Default settings enable Raxxon, Bandits, Improvements, Random Items (`DowSessionViewModel.kt:73-77`). The old `wideModuleRail` is a 54dp status strip (`DowBoardCanvas.kt:122`) with 7.5sp names (`:1363-1382`) and a non-focusing tap (`:1359`); at 640×360 it is ~18dp tall. Replace:

- **Tablet:** bottom center strip of four mini cards `128×76`: 36dp photo, name 11sp, three shared sockets (12dp), survivor count, deck stack count. Tap selects + `focusMap(id)` + opens the outpost sheet.
- **Phone landscape:** one 48dp `OUTSKIRTS 3` chip pinned above the deck at map center; opens a bottom sheet of mini cards, each with 48dp hit.
- **Portrait:** horizontal row of four `72×64` chips; tap opens the same sheet.
- Modules are visible, readable, and playable; no 7.5sp names inside the scaled layer.

### 2.11 Tracks and threat instruments

- **Morale:** one home only: 10-hole brass rail on the colony east wall, red peg. HUD keeps a compact number; no 10-segment bar in the resource rail (currently duplicated `DowBoardCanvas.kt:1046` vs `DowHudAndDock.kt:132-135`). Starvation tags under the rail: one tag per `colony.starvation`; a cause tag on change (“Bitten: Mara”, “Crisis: Lost Patrol”, “Starvation 2”).
- **Round:** 1..maxRounds notches; HUD `3/6` + pips; tablet top map edge; no 48dp circular badge that competes with the objective.
- **Food:** tins; count 20sp; required-food tag `NEEDS 3` computed from `ceil(colonyOccupants/2)` (`DowEngine.kt:1119-1120`).
- **Waste:** heap with 10-notch bundle; `+10 = −1 morale` tag.
- **Helpless:** care corner count and named tokens; shares the 8-space capacity.
- **Objective:** pinned paper; progress stamp; 11sp goal; the largest type in the colony is no longer a 26sp resource count (`DowBoardCanvas.kt:1033-1040`).
- **Crisis:** pinned radio card with `score/needed`; tap opens the full crisis card. No 172dp mini-card in a scroll.
- **Threat states:** location and door use three sockets + stamp (QUIET/STIRRING/SEALED/FULL/OVERRUN). Special zombies are purple hexagons; normal zombies black circles; barricades planks; noise ears.

---

## 3. Location-card and colony anatomy

### 3.1 Full location card (portrait dossier; tablet rail 176×216, full sheet 5:7 at 180×252+)

| Zone | Height at 176×216 | Content |
|---|---|---|
| Nameplate | 24dp | number box `01`–`06` at 18–20sp; name 13–14sp Bold; set/deck glyph; 6 item pips (10dp) |
| Photo window | 100dp | 150×100 (3:2) inset 13dp; existing `img_dow_loc_*` full image, no 4.8:1 crop; snow/light overlay; 4 dashed standee sockets along the bottom edge |
| Hazard band | 30dp | three shared entrance sockets (16dp): zombie circle / barricade plank / special hex; label `THEY'RE AT THE DOOR` 9sp; `QUIET`/`SEALED`/`FULL` stamp |
| Search well | 42dp | dark ink recess; magnifier watermark; three-card offset deck stack + count 14sp; three noise ear sockets + `NOISE` count (engine cap 3) |
| Footer | 20dp | location code `L-01`, set mark, handling mark; 8sp mono |

The physical card's photo is the identity; the app currently crops 640×360 assets into a 62–100dp header across 300–304dp (`DowBoardCanvas.kt:628-640`), keeping only 20–37% of the image height. The new window is exactly 3:2, so the full photo survives. The reference's three dashed circles are a motif; the engine capacity is **4** (`DowBoard.kt:34`), so draw **four** sockets. The reference's four ear sockets are a motif; the engine caps noise at **3** (`DowEngine.kt:464-466`), so draw three sockets plus a `MAX 3` stamp.

### 3.2 Collapsed rail tab (phone 136×60, tablet 176×72)

- Left: 18–20sp number box.
- Middle: name 11–12sp, 1 line, ellipsis; subtitle omitted.
- Right: three door sockets 12dp, survivor count `2/4` 11sp, deck count 11sp.
- Bottom 2dp accent rule; selected = straighten, 2dp Oxblood border + wax tab + 4dp lift; not color alone.
- Entire tab 48dp+ target; semantics: “Grocery Store, 2 survivors, 1 zombie, 1 barricade, 14 cards, selected”.

### 3.3 Full location sheet

- **Landscape phone:** two-pane sheet at 92% height: left 180×252 card face, right action rail; header 48dp; sticky close; scroll if needed.
- **Tablet:** 320×448 floating dossier, 1:1 anatomy; action rail.
- **Portrait:** full-width 320×448 scroll, actions sticky.
- Actions: **Travel here** (`moveSelected`), **Search** (`search(noise)`), **Attack** (picker), **Barricade** (honest auto-target label), **Ability** (`useAbility`), **Inspect survivors**.
- Sections: photo, threat sockets, survivor roster with names/conditions, search deck composition, noise, module special (Raxxon experiment, bandits, graveyard), item deck count.
- No vital text on the board card; the rail tab is for recognition, the sheet is for reading.

### 3.4 Colony room anatomy

| Zone | Content | Readout + interaction |
|---|---|---|
| Plan | walls, roof, chimney, snow load, lit windows, cast shadow | always visible; tap colony opens room |
| Bunks | 8 pegs (engine cap 8, `DowEngine.kt:29`) | every player survivor + helpless person occupies one; tap opens survivor/helpless sheet |
| Care corner | named helpless tokens, bowed figures with blankets | “IN OUR CARE 2”; tap name card; death removes token to memorial |
| Memorial | chalk names / photo cards | the fallen; tap reads cause/place |
| Morale rail | 10 brass holes, red peg | one home; starvation tags; lamp dims |
| Objective | pinned sheet | progress stamp; 11sp goal; tap opens objective archive |
| Crisis | radio + pinned card | `score/needed`; tap opens crisis |
| Workshop | 3 improvement slots, bullets box, scorch | completed improvements visible; module off = ghost bench |
| Pantry | tins | count + required tag |
| Waste | heap | count + 10-notch bundle + morale tag |
| Stove/lamp | warm light | morale-linked light and window frost |
| Doors | 6 plates | 3 sockets each, inward arrow, stamp; tap opens door inspector |

The reference's 24 occupant circles are not engine truth. Draw **8 pegs**; if legacy state has `helpless > 8` (possible today), show an overflow paper strip with `+N` and a warning, and the migration clamps/normalizes. Never print “8/8 FULL” when only 6 people are drawn.

### 3.5 Food, waste, helpless, morale

- **Food:** stamped pantry shelf; each tin 8dp; count 20sp; `NEEDS 3` tag. `spendFood` raises a die up to its kind's max rank, not a hard 6 (`DowEngine.kt:750`).
- **Waste:** paper heap; 10 cards = 1 morale (`DowEngine.kt:1153-1157`); draw 10-notch bundle; tag `−1 MORALE` when ≥10. No abstract number tile identical to waste.
- **Helpless:** replace `helpless: Int` presentation with named people (`DowHelplessState`). Each token: bowed figure, blanket, 24dp visual, 48dp hit; nameplate 11sp in inspector. Count = list size; shares capacity 8. On add, enforce capacity; on death, move to memorial and keep name for debrief. Never show only “HELPLESS 0”.
- **Morale:** one brass rail; number 20sp; red peg; starvation tags; cause tag. At ≤2, lamp alpha 0.55, windows frost; at 0, snow blows through the room and standees fall. Remove duplicate bars/dots.
- **Objective/crisis hierarchy:** objective and crisis are pinned paper at 11sp, not annotations under a 27sp title. The colony sign “THE COLONY” is a painted sign over the door at 18–22sp, not a 27sp header.

### 3.6 Entrances and overrun

Mapping from engine index to physical door:

| Index | Plate | Position |
|---|---|---|
| 0 | 01 | west upper |
| 1 | 02 | west lower |
| 2 | 03 | south left |
| 3 | 04 | south right |
| 4 | 05 | east lower |
| 5 | 06 | east upper |

- Sockets: 3 per plate; zombie and barricade compete. A barricade covers a socket with a plank; a special zombie is a purple hex; empty is an open dashed circle. Count >3 is impossible at a location; at the colony, a full door routes to the next (`DowEngine.kt:1534-1548`), and if all six are full, a survivor dies.
- Stamp states: `QUIET`, `STIRRING`, `SEALED`, `FULL — NEXT KILLS`, `OVERRUN`. Empty capacity is always visible as open circles; “CLEAR” as a text label is retired.
- Next-arrival pin: `colonyZombieEntranceCursor` shows which door the next zombie reaches; draw a small snow-blue pin on the plate edge.
- Barricade button: label `Barricade door 03` using the same `zombies*2 − barricades` prediction (`DowEngine.kt:1917-1926`); highlight that door. This is honest until the VM passes `entranceIndex` (§9.4).
- Attack at the colony removes a zombie from the fullest door (`DowEngine.kt:1595-1600`); show the target door with a crosshair before/after.

### 3.7 Colony phase as a six-beat night

Board owns the sequence overlay in `DowMatchWorkspaceScreen.kt`; Cards owns the optional ledger.

1. **Pantry** — move `requiredFood` tins to the pot; “Three tins into the pot. Six left.”
2. **Heap** — grow the waste pile; flip a 10-bundle if it crosses.
3. **Crisis** — turn the card, reveal per-player contributions; stamp prevented/failed.
4. **Doors** — zombies shamble door to door, barricades splinter, name the overrun victim.
5. **Objective** — stamp the sheet.
6. **Calendar** — flip the round, pass the first-player token.

Each beat 420ms + a human sentence; 1.2s total per beat; “quick resolve” toggle; the ledger is optional and never hides the board. The old modal table (`DowDialogs.kt:847-877`) becomes the ledger.

---

## 4. Card anatomy

### 4.1 One card system

Every card uses the same seven devices:
1. **Stock** (INDEX / FORM / MANILA / PHOTO).
2. **Deck tab** at the top or left edge, 10–12% of height, with a unique glyph + card number.
3. **Title plate** overlapping the art's lower edge; title 14–22sp depending on card class.
4. **Rule block** at 11sp/15; never below 11sp for rules. Dense card copy moves to the detail sheet, not below the floor.
5. **Footer rail** with slot/cost, deck code, set mark, and one handling mark.
6. **Wax seal or stamp** for state: SELECTED, CONTRIBUTED, SEALED, BITTEN, LOST, OVERRUN.
7. **Contact shadow + paper edge**; 0.4–1.2° rotation when laid on the table; 0° when selected.

No card uses `Spacer(weight(1f))` to push a watermark into a hole; every zone has a job. No card repeats the kind label in two places. No platform serif.

### 4.2 Item card (portrait 5:7, 150×210)

| Zone | Height | Content |
|---|---|---|
| File tab | 16 | deck-color tab + set glyph + card code `G-014` (8sp mono) |
| Specimen window | 92 | original still-life plate: one object at 60–70% of the window, top-left key, cast shadow, paper sweep tinted by deck; 3 deterministic wear overlays (frost/rust/tape/grime) |
| Title plate | 28 | item name 15sp Bold; 1-line; deck kind 9sp; overlapping art's bottom edge |
| Effect block | 54 | 11sp/15, max 3 lines; one bold action sentence + one condition; no ellipsis for the action sentence |
| Footer | 20 | slot/cost (`HAND`, `EQUIP`, `1 FOOD`), deck code, `EQUIPPABLE`/`DISCARD` tag |

- **Art:** `DowItemDef` gains `artKey: String = ""`, `frameVariant: Int = 0`, `shortTextEn/Fa: String = ""` (defaults derived from `id`/`text`; no edits to `DowItems.kt`, which is unowned). Foundation builds `DowItemPlate` from 12 object families × 3 container shapes × 4 palettes × deterministic wear; 35 templates map to distinct compositions. No location photos on items; the current `itemPhotoRes()` mapping (`DowHudAndDock.kt:876-886`) is deleted.
- **Copies:** physical item copies are identical; do not invent per-copy art. Identity comes from template + deck code. The supplied [CARDS] audit's “191 indistinguishable copies” is true of the physical game; the defect is the six location photos, not identical copies.
- **Kind:** 9 kinds, 9 glyphs, 9 tab shapes; FOOD/EXPERIMENT both Moss but distinguishable. No `Restaurant`/`Warning`/`Delete` Material icons (`DowHudAndDock.kt:911-921`).
- **Selection:** lift 4dp, wax tab, 2dp Oxblood outline, `SELECTED` stamp; not only a border.

### 4.3 Survivor card (landscape 7:5, 220×157)

| Zone | Size | Content |
|---|---|---|
| Portrait | 136×143 | original 1950s ID-badge/yearbook bust; 3/4 view, eye line upper third; cold key top-left, warm rim bottom-right; 2-stop blurred location background |
| Nameplate | top-left 24dp overlay | name 16sp; role 9sp |
| Influence gutter | 40dp right | large stamped numeral 24–28sp; ATTACK/SEARCH icon+mono 11sp |
| Ability band | bottom 42dp | ability text 11sp/14; `PASSIVE`/`ACTIVE`/`NARRATIVE` stamp; cost chip `4+` |
| Footer | 12dp | set mark, card number, player-color 2dp edge |

- Portrait system: 12 bust archetypes × 6 role props × 4 palettes + 12–16 bespoke leaders. At 32dp the silhouette + prop must read. Player color is a 2dp edge/base ring, never the face.
- `DowSurvivorDef` gains `portraitSeed`, `woundLimit`, exposure policies; defaults derived from id. No new portrait raster assets; Foundation draws them.
- The survivor card is the identity source for the standee and roster mini-card; same portrait, same name, same stats.

### 4.4 Crisis card (portrait 5:7, 180×252)

| Zone | Height | Content |
|---|---|---|
| Alert band | 30 | diagonal hazard stripes, `CRISIS`, round stamp, seal |
| Title | 50 | 20–22sp Playfair/Changa; 2 lines max |
| Scene window | 96 | original civil-defense plate (8–10 procedural variants); no photo copy |
| Prevent row | 30 | 2–3 large glyphs with counts (`MEDICINE ×2`, `TOOL ×1`), 11sp |
| Failure band | 46 | every consequence: morale, colony zombies, location zombies, despair, waste, bandits; success reward if bonus morale |

- The current failure line shows only morale + colony zombies (`DowDialogs.kt:546-556`) although `DowCrisisDef` carries all types (`DowModels.kt:651-660`). Show all.
- Contribution tray is **outside** the card: face-down item backs with player-color tabs and a count stamp; sticky `Contribute` bar. Score preview: `+3 / need 4`, `short 1`, and `−1` warnings for nonmatching cards. Never label raw card count as “Contributed” (`DowDialogs.kt:492-493`, `:540`, `:560-598`).
- HUD crisis badge: 48dp, `3/4`, red if short; tap opens the card. No 172dp chip in a horizontal scroll.

### 4.5 Crossroads card (portrait 5:7, 180×252)

| Zone | Height | Content |
|---|---|---|
| Scene window | 112 | one of 12 original scene plates × 3 grades × 2 prop overlays; 8 bespoke hero scenes |
| Title band | 28 | 20–22sp; no generic house triangle for all 61 cards (`DowDialogs.kt:639-673`) |
| Trigger tab | 18 | color-coded by trigger type (start-turn, move, search, attack, crisis, clean-waste, play-item, barricade), 9sp label |
| Narrative | 56 | 11.5sp/18, scrollable if needed |
| Choice tabs | 38 | two tear-off paper tabs with labels; `TABLE VOTE` and `MATURE` as stamps, not 8sp footnotes |

- The current single template for 61 cards (`DowDialogs.kt:639-673`, `:701-730`) is replaced by the scene system. Trigger types are counted from `DowCrossroads.kt`; use the existing data, do not invent new triggers.
- Choice tabs must be 48dp targets; destructive options get a tear line and a confirm stamp.

### 4.6 Secret objective and envelope

- **Envelope card** (landscape 7:5, 220×157): manila, string/wax closure, typed player label, one `PERSONAL` stamp. No second `CLASSIFIED` label.
- **Reveal:** seal cracks 320ms, flap opens 120°, typed card slides out 280ms; card is mostly typography with generous margins and a few footer marks. Betrayal gets one large `SABOTEUR` stamp with ink bleed; no full red theme.
- **Privacy cover:** the same envelope standing on the table, full-screen; no 330dp fixed card, no 288dp cropped image. Image height ≤34% of viewport and ≤240dp; scrollable body; pinned 48dp Reveal; full-screen pointer/semantics barrier; no back; blocks all game input until Reveal. Show `Player 2 of 3 · Round 3`.
- The current cover (`DowDialogs.kt:888-981`) has a ~474dp minimum content height and puts Reveal at ~343–363dp on 320/360dp heights, below the viewport [UX]; it also lacks a pointer/semantics barrier. This is a P0 fix.

### 4.7 Card backs

- **Item back:** deck tab color, municipal seal, deck glyph, `SUPPLY` 9sp.
- **Crisis back:** hazard stripe, radio tower, `CRISIS`.
- **Crossroads back:** signpost, `CROSSROADS`.
- **Secret:** manila envelope, string, wax, typed name, `PERSONAL`.
- Use `img_dow_cardback.jpg` as a paper texture inside a correctly proportioned envelope, not as a 330×288 `ContentScale.Crop` hero (`DowDialogs.kt:910-940`); or replace it with the procedural envelope if the crop cannot be avoided.

### 4.8 Reveal, selection, and contribution states

| State | Visual | Semantics |
|---|---|---|
| Hidden | card back / envelope; no text | “Hidden card” |
| Peek (owner only) | lift 4dp, privacy dim, hold-to-peek | “Private, press and hold” |
| Revealed | face-up, seal broken, `SEEN` stamp | name, kind, rules |
| Selected | 4dp lift, wax tab, 2dp outline, `SELECTED` | “Selected” |
| Contributed | face-down, player-color tab, count stamp | “Contributed by Reza” |
| Disabled | 0.55 alpha, lock glyph | reason on tap |
| Destroyed/discarded | tear line, slide to waste | “Discarded” |

Selection is always seal + outline + label, never color alone. Card semantics merge children and expose name, kind, rules, selected state.

### 4.9 One dialog language

`DowCardDialog` is the only card surface:

```kotlin
@Composable
fun DowCardDialog(
    title: String,
    subtitle: String? = null,
    stock: DowPaperStock = DowPaperStock.INDEX,
    onDismiss: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)
```

- 180ms paper unfold (scaleY 0.96→1, alpha), 120ms scrim; sticky header/footer; 48dp close; body scrolls.
- Used by hand, crisis, search, crossroads, hand-off, play-item, location sheet, colony sheet, report ledger.
- Stock `AlertDialog` only for OS-level exit/confirm. Destructive actions get a tear line and a second tap, not a stock button.
- Close is a paper tab/wax seal, 48dp, not a 32dp circular X (`DowDialogs.kt:134-138`).
- The eight stock `AlertDialog`s in card-adjacent flows (`DowDialogs.kt:376, 429, 809, 852, 992, 1045, 1095, 1135, 1183`) are replaced.

### 4.10 Hand, search, crisis interactions

- **Hand:** overlapping fan 56–64%, ±6°, 18dp lift on focus; grouped by kind with paper dividers; tap opens detail; drag reorders; selected card gets a wax tab. Crisis mode flips selected cards face-down and slides them to a crisis tray with player-color tabs and a count stamp. Equipment is visible slots on the survivor card, not 8sp chips (`DowDialogs.kt:300-330`).
- **Search:** recessed drawer/tray; deck stack on one side; 4–6 cards fanned with overlap and slight rotation; tap lifts a card and reveals a `KEEP` paper tag; chosen card flips face-up and stays, others slide back under the deck. Show location stamp and noise token on the tray, not a separate 9sp instruction line (`DowDialogs.kt:786-793`). Cards are sized by aspect ratio/column width, not fixed 170×250 (`DowDialogs.kt:764-775`).
- **Crisis:** contribution tray outside the card; face-down backs; score preview; sticky Contribute; per-player tabs; predicted outcome. The current eligible count vs raw contribution confusion (`DowDialogs.kt:492-493`, `:496`, `:560-598`) is removed.
- **Hand-off:** envelope-style privacy card; player name, `PERSONAL`, 260ms close, 120ms hold, 300ms open; reduced motion crossfade.

### 4.11 Archive, stats, victory, log

- **Archive:** card catalog with index-tab rail, deck dividers, actual card fronts in a specimen grid, detail pane. 2 columns compact, 4 expanded. Stories, characters, crossroads, items, rules. No text walls; 11sp.
- **Stats:** after-action ledger on ruled paper; per-round sparkline (Canvas), survivor portraits, objective rings, mono totals; show frostbiteTaken/despairTaken and helpless lost names. 11sp `StatLine`s.
- **Victory:** two-column landscape debrief (outcome/summary left, player rows right) with sticky bottom actions; staged reveal 900ms: 300 dim, 400 title, 70 stagger per winner, betrayer seal last; tap to skip. Portrait single column with sticky actions. Labels honest: `Rematch` only if a rematch can start, otherwise `Return to Hall`; the current `Play Again` is wired to `onExitToHub` for online/nearby (`DowMatchWorkspaceScreen.kt:488-493`).
- **Debrief roll call:** “The Fallen” with portrait, name, place, cause (bitten/overrun/frostbite/despair), morale cost; bite-chain recap (first bitten, each link, where it stopped); helpless losses by name; final colony state (empty bunks, waste height, broken doors). The end overlay currently lists players/objectives only (`DowArchiveAndEnd.kt:638-673`).
- **Log:** record ledger with category chips; high-value engine events get typed keys (`DEATH`, `EXPOSURE`, `BITE`, `FROSTBITE`, `STARVATION`, `OVERRUN`, `CRISIS`) and localized copy; raw English falls back to a “field record” label. No 8.5sp modal wall.

### 4.12 Card copy rules

- Item: one action sentence + one condition; no ellipsis; full text in detail.
- Crisis: show every consequence and the success reward; no “see rules”.
- Crossroads: trigger, narrative, two choices; `TABLE VOTE`/`MATURE` stamps; no footnote-only rules.
- Secret: goal + condition in 11sp; the hand strip's 220dp/2-line goal (`DowDialogs.kt:182-218`) becomes a full envelope card.
- Survivor: ability text in the band; `NARRATIVE` stamp for the 21 FLAVOR abilities; do not claim an effect the engine lacks.
- Every number goes through `strings.digit`/`number`; no Latin digits in Persian compounds.

---

## 5. Character presentation

### 5.1 Survivor identity

Every survivor has:
- a **portrait seed** and role prop (original 1950s ID badge),
- the same portrait on card, standee, and roster mini-card,
- a **nameplate** at 10–11sp on the board inspector and 16sp on the card,
- a **player-color base ring** only, never the face.

The current build passes `player.avatarId` to every standee (`DowBoardCanvas.kt:794`, `:1305`; `DowHudAndDock.kt:495`, `:581`) and draws the survivor name transparent at 1sp (`DowVisualPrimitives.kt:252-256`). Delete both. A player's four survivors must look different from each other and the same as their cards.

### 5.2 Standee

- 40dp die-cut full-body art, 1.5dp Bone cut edge, 2dp extrusion; clear acrylic base with player-color rim.
- Wound notches on the base; frostbite crystals on the edge; despair crack on the base.
- Dead: lies flat, 60% desaturation, red `LOST` stamp; body stays until the end of the round, then moves to the memorial.
- Selected: lifts 4dp, paper name tag, brass pin; 48dp hit target via `minimumInteractiveComponentSize`.
- Semantics: “Alexis Grey, 2 wounds, frostbite, selected”.

### 5.3 Conditions: wound, frostbite, bleeding, despair

Replace the summed red badge (current `DowVisualPrimitives.kt:230-241`) with a **3-slot condition track** around the portrait/base:
- red blood drop = wound/bleeding,
- blue six-point snowflake = frostbite,
- black drop = despair.
- Fill left-to-right; at 2 filled, pulsing ring and “one more wound kills”; at 3, the standee falls.
- Types are always glyph + count, never a single “2” that hides which type.
- Frostbite is a wound token **and** a condition: at the start of the owner's turn, if the survivor has **any** frostbite, add **one** wound (not one per token). The current `repeat(survivor.frostbite)` (`DowEngine.kt:1023-1031`) over-punishes and contradicts the app's own rules copy (`DowContent.kt:122`) and the public rule. Add a `FROSTBITE` beat before applying it.
- Per-survivor wound limit: 3 default, Buddy 4 (`DowSurvivors.kt:106-110`). The current hardcoded `totalWounds() < 3` (`DowModels.kt:266`) and `>= 3` (`DowEngine.kt:1453`) cannot express Buddy; `woundLimit` moves into state and def.
- Despair must run the same death check; current `addDespairToRandomSurvivor` only increments (`DowEngine.kt:1718-1722`, `:1981-1984`), so a survivor can sit at 3 without dying.
- Bleeding is the die-face label for a wound token; the persisted symbol remains `WOUND` for save compatibility. UI copy: “Bleeding” on the die; “Wound” on the track.

### 5.4 Helpless humans

Replace `helpless: Int` (`DowModels.kt:298`) with:

```kotlin
data class DowHelplessState(
    val instanceId: String,
    val nameEn: String,
    val nameFa: String,
    val portraitSeed: Int,
    val arrivedRound: Int,
    val takenInByPlayerId: String? = null,
    val sourceCardId: String? = null,
    val status: String = "IN_CARE",
)
```

- `DowColonyState.helplessPeople: List<DowHelplessState> = emptyList()`; keep `helpless: Int` as a legacy mirror, updated in lockstep.
- Static pool of 16 original names/portraits in `DowModels.kt` (`DowHelplessPool`); no copyrighted names.
- Render each as a bowed figure with a blanket, seated in the care corner; 24dp visual, 48dp hit. Tap card: name, who brought them in, what they need, “one of the mouths we feed”. On death: memorial token, name retained for debrief, `totalHelplessLost` and report.
- Enforce capacity on `ADD_HELPLESS` and crossroads; current `ADD_HELPLESS` increments without check (`DowEngine.kt:694`) and crossroads do the same (`:1688`) [DICE/COLONY]. If no space, no add.
- `occupiedSurvivorSpaces` (`DowModels.kt:459-462`) uses the list size on the colony; the board never shows “8/8” when only 6 people are drawn.
- Colony report adds `helplessLostNames`; the debrief lists them.

### 5.5 Roster

- Split into **Survivors** and **In our care**.
- Rows grouped by player/location, each with a player-color file tab, count, and 52×36 survivor mini-cards (portrait, name, 3 stat pips, status stamp). Tap expands to the full 220×157 card.
- Active player row gets a paper clip, not just a tint. Overflow `+N`.
- The current `DowRosterDialog` lists players only (`DowMatchWorkspaceScreen.kt:631-684`); the archive is a text row (`DowArchiveAndEnd.kt:307-353`). Both call the same `DowSurvivorMini` primitive.

### 5.6 Bite chain

- On BITTEN: freeze the board, stamp `BITTEN` across the portrait, slide the standee to a body outline/blood stain for the rest of the round, move the morale peg with a visible hand.
- Chain panel: vertical portraits/names; each link shows the die face and depth; on blank, stamp `THE CHAIN STOPS HERE`; name the stopped-at survivor.
- Public rule: the target's controller chooses **kill without rolling** or **roll**; blank stops, any other face kills and continues. The current engine always rolls and kills on any non-blank (`DowEngine.kt:1413-1432`) [DICE].
- This build: engine auto-resolves the chain by default because no owned UI file can dispatch `CHOOSE_BITE_SPREAD` (the VM is unowned and its dispatcher is private; `DowSessionViewModel.kt:665`). The pure `chooseBiteSpread` API and `pendingBite` state are implemented and tested; enabling the two-tab choice requires a public VM dispatcher (§9.4). Do not soft-lock: default auto-resolution must record every link in `rollFeed` and show the chain panel.
- Sparky: `bitePolicy=TO_WOUND`; `biteSpreadPolicy=IGNORED` (others' spread skips him). The current filter only checks `BITE_SPREAD_IMMUNE`, which is never assigned (`DowEngine.kt:1415`; `DowSurvivors.kt:511-517`), so Sparky is not skipped today. Fix.
- Hugo: his exposure die results are blanks except BITTEN **when moving**. The current data uses `MOVE_NO_EXPOSURE` (`DowSurvivors.kt:302-308`), which skips the roll, making P(bite)=0 instead of 1/12. Replace with `EXPOSURE_FACE_OVERRIDE` + `{WOUND→BLANK, FROSTBITE→BLANK}` for `MOVE`.
- Harman: `FROSTBITE_TO_WOUND`, no frostbite condition; current `FROSTBITE_TO_WOUND` works (`DowEngine.kt:1379-1389`) but add `frostbitePolicy=TO_WOUND` so upkeep is not applied.
- Chain cap: candidate count, not 12 (`DowEngine.kt:1413`).
- The current bite sound is `sfx_woodblock_decline.wav` (`GuildSoundManager.kt:37`); replace with a distinct bite hit.

### 5.7 Death and memorial

- Death: morale −1, equipped cards return, leader promotion, replacement draw/elimination (`DowEngine.kt:1460-1527`). Add a visible body, `LOST` stamp, and a named log key.
- Memorial wall: name + cause + round. The current `dead` parameter of `DowStandee` is unused (`DowVisualPrimitives.kt:189-197`); use it.
- Debrief: “The Fallen” roll call; helpless dead by name; bite-chain recap.

### 5.8 Ability honesty

- 21 of 74 survivors are `FLAVOR` and have no mechanical effect [DICE]. The card and inspector must show a `NARRATIVE` stamp and the line “No mechanical effect in this edition” rather than pretending.
- Four genuinely wrong probability cases are fixed: Hugo, Sparky, Harman, Buddy. Ability costs are charged only after a changed state is possible (`abilityEffectOrNull`); the current code spends the die then no-ops (`DowEngine.kt:772-776`, `:833-837`).
- `SEARCH_EXTRA` for 8 survivors is wired by adding `abilityValue` to the draw count when the location tag matches; the current `if` body is only a comment (`DowEngine.kt:451-455`).
- Ruckus's `ATTACK_NO_EXPOSURE` cost-4 no-op (`DowSurvivors.kt:490-495`) is either implemented as a passive + junk cost or explicitly marked narrative; do not charge a die for nothing.

---

## 6. The dice system

### 6.1 Design rules

1. **Face-first.** A die shows one symbol and one consequence before it shows percentages.
2. **Risk before commitment.** The UI can show P(blank/bleed/frost/bite), the wound threshold, and expected chain deaths at this location.
3. **One catalog.** No face table outside `DowDiceSystem.kt`; the current d12 mapping is duplicated (`DowEngine.kt:1368-1374`, `:1419-1425`).
4. **Special dice change the shape of risk, not just the magnitude.** Frost attrition, bleed stacking, bite chains, blank safety.
5. **Determinism is part of the rules contract.** Every die instance, face, draw, and bite choice is saved.
6. **Backward compatibility.** New fields are defaulted; legacy `unusedDice`/`usedDice` remain; migration is idempotent.
7. **Bots pay the same costs and use the same odds.** Difficulty changes risk tolerance/lookahead, never hidden dice.
8. **Preserve the baseline economy.** At round start each player gets 1 action die + 1 per living survivor, all rolled; unused dice are discarded at end of turn (`DowEngine.kt:1073-1084`, `:986-990`). Attack/search thresholds remain the printed value after equipment bonuses, clamped 1..6 (`DowEngine.kt:1873-1883`). Special dice change the face pool, not these thresholds.

### 6.2 Exact die catalog

All face lists are ordered physical faces; `sides == faces.size`.

**Action dice**

| Kind | Sides | Faces (ranks) | Notes |
|---|---|---|---|
| `ACTION_STANDARD` | 6 | `1,2,3,4,5,6` | baseline d6 |
| `ACTION_REINFORCED` | 8 | `1,2,3,4,5,6,7,8` | d8; 7–8 auto-success |
| `ACTION_BLESSED` | 10 | `1,2,3,4,5,6,6,7,7,8` | d10; duplicate 6/7 |
| `ACTION_CURSED` | 8 | `1,1,2,2,3,3,4,6` | d8; one 6 keeps cost-6 reachable |

**Exposure dice**

| Kind | Sides | Blank | Wound/bleeding | Frostbite | Bitten |
|---|---|---|---|---|---|
| `EXPOSURE_STANDARD` | 12 | 6 | 3 | 2 | 1 |
| `EXPOSURE_MILD` | 16 | 10 | 3 | 2 | 1 |
| `EXPOSURE_COLD_SNAP` | 16 | 5 | 5 | 5 | 1 |
| `EXPOSURE_BLOODBATH` | 12 | 4 | 5 | 1 | 2 |
| `EXPOSURE_WHITEOUT` | 16 | 4 | 4 | 5 | 3 |
| `EXPOSURE_PLAGUE` | 16 | 6 | 3 | 2 | 5 |

**Bite-spread dice**

| Kind | Sides | Blank | Bitten | `q = 1 − pBlank` |
|---|---|---|---|---|
| `INHERIT` (sentinel, not a die) | — | inherits trigger kind | inherits | `1 − pBlank(kind)` |
| `BITE_SPREAD_STANDARD` | 12 | 6 | 6 | .500 |
| `BITE_SPREAD_SLOW` | 12 | 8 | 4 | .333 |
| `BITE_SPREAD_FAST` | 8 | 3 | 5 | .625 |

Default `INHERIT` is a sentinel resolved by `spreadKindFor(profile, exposureKindId)`, not a die kind: the spread roll uses the same exposure kind, and only BLANK stops the chain.

**Profiles** (opt-in, never random)

| Profile | Action | Exposure | Intended use |
|---|---|---|---|
| `STANDARD` | STANDARD | STANDARD | every existing scenario until it opts in |
| `FIRST_NIGHT` | STANDARD | MILD | tutorial / first game |
| `COLD_SNAP` | STANDARD | COLD_SNAP | frost attrition scenario |
| `BLOODBATH` | REINFORCED | BLOODBATH | immediate bleed stacking; medicine matters |
| `WHITEOUT` | BLESSED | WHITEOUT | hardcore/outdoor override only |
| `PLAGUE` | STANDARD | PLAGUE | Raxxon; chain-driven deaths |

### 6.3 Exact probabilities and expected values

Computed with `python3 -I`; `m=2` other eligible survivors at the location; `W=3` default wound limit; `E[deaths @0w]` = immediate bite deaths only; `E[deaths @2w]` adds the wound/frost kill.

| Kind | pBlank | pBleed | pFrost | pBite | E[wound tokens] | q | E[chain m=2] | E[deaths @0w] | E[deaths @2w] |
|---|---|---|---|---|---|---|---|---|---|
| STANDARD d12 | .5000 | .2500 | .1667 | .0833 | .4167 | .5000 | .7500 | .1458 | .5625 |
| MILD d16 | .6250 | .1875 | .1250 | .0625 | .3125 | .3750 | .5156 | .0947 | .4072 |
| COLD_SNAP d16 | .3125 | .3125 | .3125 | .0625 | .6250 | .6875 | 1.1602 | .1350 | .7600 |
| BLOODBATH d12 | .3333 | .4167 | .0833 | .1667 | .5000 | .6667 | 1.1111 | .3519 | .8519 |
| WHITEOUT d16 | .2500 | .2500 | .3125 | .1875 | .5625 | .7500 | 1.3125 | .4336 | .9961 |
| PLAGUE d16 | .3750 | .1875 | .1250 | .3125 | .3125 | .6250 | 1.0156 | .6299 | .9424 |

Formulas (pure functions in `DowDiceSystem`):

```
n = faces.size
p(symbol) = count(symbol) / n
E[wound tokens per roll] = pWound + pFrostbite
q = 1 - pBlank(spreadKind)
E[extra chain deaths | m] = Σ_{j=1..m} q^j = q(1 - q^m)/(1 - q)
E[deaths | w, m] = (w >= W-1 ? pWound + pFrostbite : 0) + pBite × (1 + E[extra chain deaths])
P(action success | t) = |{f.rank >= t}| / n
P(raise +1 food | t) = |{f.rank >= t-1}| / n
```

Policy adjustments:
- `BITE_TO_WOUND` adds `pBite` to the wound-token term and removes `pBite × (1 + chain)`.
- `BITE_SPREAD_IGNORED`/`IMMUNE` reduce `m` (or remove the target) from the chain expectation; it does not change the victim's own bite.
- `EXPOSURE_FACE_OVERRIDE` remaps `WOUND`/`FROSTBITE` to `BLANK` **before** the formula; `BITTEN` remains.
- `FROSTBITE_TO_WOUND` moves `pFrostbite` into the wound/bleed term and removes frostbite upkeep.
- `woundLimit` replaces `W` (Buddy 4); `E[deaths @w]` uses `w >= W-1`.

Action-die probabilities:

| Kind | P(≥4) | P(≥6) | Mean |
|---|---|---|---|
| STANDARD d6 | .500 | .167 | 3.500 |
| REINFORCED d8 | .625 | .375 | 4.500 |
| BLESSED d10 | .700 | .500 | 4.900 |
| CURSED d8 | .250 | .125 | 2.750 |

CURSED with 4 dice: P(at least one 6) = 1 − (7/8)^4 = **.4138**, so cost-6 abilities remain reachable. All thresholds stay 1..6; ranks 7+ are automatic successes. Do not compress special dice back to d6.

### 6.4 Balance rationale

- **MILD** is strictly gentler on wound/frost/bite (.1875/.125/.0625 vs .25/.1667/.0833) but keeps a 1/16 bite so the lesson lands. It is the tutorial profile.
- **COLD_SNAP** halves the bite rate but makes frostbite 1.9× and expected wound tokens 1.5×. It is delayed attrition: it taxes future turns and healing, not the current one.
- **BLOODBATH** makes bleeding 1.67× and bite 2× but frostbite 0.5×. It is immediate wound stacking; pair with REINFORCED action dice so medicine/attack remain viable.
- **WHITEOUT** has no safe face (pBlank .25) and E[deaths @2w] .9961. Hardcore only; pair with BLESSED action dice so the action economy can keep up.
- **PLAGUE** makes bite 3.75× while bleed/frost fall to .75×. Deaths are chain-driven; quarantine and spacing matter. E[deaths @0w] .6299 is the highest early-death risk.
- **REINFORCED/BLESSED** are paid for by exposure severity; never pair a strong action die with MILD. **CURSED** is for a custom despair scenario, not a default.
- The standard d12 distribution (6/3/2/1) is an implementation assumption; the public rules do not publish face counts [DICE]. Preserve it as a named baseline, not an unexamined constant.

### 6.5 State fields (all defaulted, save-safe)

Add at the end of `DowGameState`:

```kotlin
val schemaVersion: Int = 0,          // new states write 2; old JSON decodes 0
val diceProfile: String = "STANDARD",
val rng: DowRngState = DowRngState(),
val pendingBite: DowPendingBite? = null,
val nextDieSeq: Int = 0,
val nextLogSeq: Int = 0,
val rollFeed: List<DowDiceRoll> = emptyList(),
```

`DowColonyState` adds `val helplessPeople: List<DowHelplessState> = emptyList()` at the end, next to the legacy `helpless: Int` mirror.

```kotlin
data class DowRngState(val seed: Long = 0L, val draws: Long = 0L)

data class DowDieInstance(
    val id: String,
    val kindId: String,
    val faceId: String,
    val rank: Int,
    val spent: Boolean = false,
    val origin: String = "TURN_ROLL",
    val ownerSurvivorId: String? = null,
)

data class DowPendingBite(
    val locationId: String,
    val sourceSurvivorId: String,
    val sourceKindId: String,
    val targetPlayerId: String,
    val targetSurvivorId: String,
    val depth: Int = 1,
    val waitingForPlayerId: String? = null,
)
```

`DowPlayerState` adds `val dice: List<DowDieInstance> = emptyList()` at the end; keep `unusedDice`/`usedDice` as legacy mirrors. `DowSurvivorState` adds `influence: Int = 0`, `woundLimit: Int = 3`; `isAlive()` uses `woundLimit`. `DowLocationState`/`DowColonyState` add `exposureDieKind: String? = null` at the end.

Catalog types in `DowDiceSystem.kt`:

```kotlin
enum class DowDieClass { ACTION, EXPOSURE, BITE_SPREAD, TEST }
enum class DowDieSymbol { PIP, STAR, BLANK, WOUND, FROSTBITE, BITTEN }
enum class DowExposureCause { MOVE, ATTACK_ZOMBIE, ATTACK_SURVIVOR, SEARCH_RAXXON, CROSSROADS, START_TURN, COLONY_PHASE, TEST }
enum class DowBiteChoice { KILL, ROLL }

data class DowDieFace(
    val id: String,
    val rank: Int,
    val symbol: DowDieSymbol,
    val labelEn: String,
    val labelFa: String,
)

data class DowDieKind(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val dieClass: DowDieClass,
    val sides: Int,
    val faces: List<DowDieFace>,
    val tags: Set<String> = emptySet(),
)

data class DowDiceProfile(
    val id: String,
    val actionKindId: String,
    val exposureKindId: String,
    val biteSpreadKindId: String = "INHERIT",
)

data class DowDieResult(
    val dieId: String,
    val kindId: String,
    val faceId: String,
    val rank: Int,
    val symbol: DowDieSymbol,
    val sides: Int,
)

data class DowExposureOdds(
    val kindId: String,
    val sides: Int,
    val pBlank: Double,
    val pWound: Double,
    val pFrostbite: Double,
    val pBitten: Double,
    val expectedWoundTokens: Double,
)

data class DowExposureResult(
    val state: DowGameState,
    val rolls: List<DowDiceRoll>,
)
```

`DowDiceSystem` exposes `val kinds: Map<String, DowDieKind>`, `val profiles: Map<String, DowDiceProfile>`, `fun kind(id): DowDieKind`, `fun profile(id): DowDiceProfile`, `fun odds(kindId): DowExposureOdds`, `fun pAtLeast(kindId, threshold): Double`, `fun spreadKindFor(profile, exposureKindId): String`, `fun expectedDeaths(kindId, currentWounds, othersAtLocation, policy): Double`, `fun roll(kindId, random): DowDieResult`, and `fun legacyDice(player): List<DowDieInstance>`.

`DowDiceRoll` extends with defaults only:

```kotlin
val dieKind: String = "",
val sides: Int = 0,
val faceId: String? = null,
val rank: Int? = null,
val spreadDepth: Int = 0,
val targetSurvivorId: String? = null,
```

Keep `label`, `values`, `face`, `survivorId`, `playerId` unchanged for old saves and UI. `face` remains `BLANK/WOUND/FROSTBITE/BITTEN` for exposure.

`DowLogEntry` adds `key: String? = null`, `args: List<String> = emptyList()` for localized high-value events.
`DowAction` adds `dieId: String? = null`, `biteChoice: String? = null`, `autoPick: Boolean = true` at the end.
`DowActionTypes.CHOOSE_BITE_SPREAD = "DOW_CHOOSE_BITE_SPREAD"`.

### 6.6 Engine API contract

```kotlin
fun createNewMatch(..., random: Random? = null): DowGameState
fun applyAction(state: DowGameState, action: DowAction, random: Random? = null): DowActionOutcome

fun rollActionDice(state: DowGameState, random: Random? = null): DowGameState
fun takeDie(
    state: DowGameState,
    playerId: String,
    requestedIndex: Int,
    minValue: Int,
    dieId: String? = null,
    autoPick: Boolean = true,
): Pair<DowGameState, Int>?
fun canSpendDie(state: DowGameState, playerId: String, dieId: String, threshold: Int): Boolean

fun resolveExposure(
    state: DowGameState,
    playerId: String,
    survivorId: String,
    cause: DowExposureCause,
    random: Random? = null,
    kindOverride: String? = null,
): DowExposureResult
fun exposureKindFor(state: DowGameState, survivor: DowSurvivorState, cause: DowExposureCause): String

fun beginBiteSpread(state: DowGameState, playerId: String, survivorId: String): DowGameState
fun chooseBiteSpread(state: DowGameState, choice: DowBiteChoice): DowGameState
fun resolveBiteSpread(
    state: DowGameState,
    locationId: String,
    sourceKindId: String,
    faces: List<DowDieResult>,
): DowGameState

fun spendFood(state: DowGameState, playerId: String, dieId: String?, amount: Int): DowGameState
```

- `DowExposureCause { MOVE, ATTACK_ZOMBIE, ATTACK_SURVIVOR, SEARCH_RAXXON, CROSSROADS, START_TURN, COLONY_PHASE, TEST }`.
- Exposure is rolled only on move (`DowEngine.kt:339-341`), attack zombie (`:381-383`), Raxxon search resolve (`:513-517`), and crossroads EXPOSURE (`:1697-1710`). Not on barricade, clean waste, attract, play item, build improvement, contain Raxxon, attack survivor, or bandit. `exposureKindFor` precedence: explicit override > survivor `exposureDieKind` > location `exposureDieKind` > colony `exposureDieKind` > profile.
- `takeDie` semantics without a VM change: if `requestedIndex >= 0` and that die is insufficient, **return null** (no silent substitution); if `requestedIndex < 0`, auto-pick the lowest qualifying die. This fixes the silent 5-for-4 substitution (`DowEngine.kt:2111-2117`) while preserving every existing call site.
- `spendFood` caps at `DowDiceSystem.kind(die.kindId).maxRank`, not a hard 6 (`DowEngine.kt:750`); reject a no-gain spend at cap.
- `applyAction` with `random == null` uses `StateDowRandom(state.rng)` and writes the advanced `DowRngState` back into the returned state. With a non-null `random`, it uses the supplied `Random` and leaves `state.rng` untouched (legacy tests). `createNewMatch` seeds from `settings.randomSeed` when nonzero; otherwise one `random.nextLong()` after setup so existing seeded setup sequences stay unchanged.
- Remove every `Random.Default` and `UUID.randomUUID()` inside the engine. `addZombieToColony` and `addZombieToLocation` receive the seeded random (`DowEngine.kt:1550`, `:1554`, `:1221`). Log ids use `nextLogSeq`; die ids use `nextDieSeq`.
- `rollActionDice` creates `dice` from the profile's action kind, count = 1 + living survivors; every die has `ownerSurvivorId`. `unusedDice` mirrors ranks for old UI.
- Fix `beginPlayerTurn` frostbite: if `frostbite > 0`, add **one** wound and log `key="FROSTBITE_UPKEEP"`; frostbite tokens still count toward the wound limit.
- Fix `SEARCH_EXTRA`: `drawCount = 1 + noise + abilityValue` when the location tag matches.
- Fix `addDespairToRandomSurvivor` to run the death check.
- `BITE_TO_WOUND` (Sparky): a bite becomes a wound token, no spread. `BITE_SPREAD_IGNORED` (Sparky): other chains skip him. `BITE_SPREAD_IMMUNE`: skip him always. Keep both policies distinct.
- `EXPOSURE_FACE_OVERRIDE` (Hugo): remap faces before effect; BITTEN remains; applies only to `MOVE`.
- `FROSTBITE_TO_WOUND` (Harman): frost face adds a wound, no frostbite condition/upkeep.
- `woundLimit` per survivor: Buddy 4. Increment `frostbiteTaken`/`despairTaken` when those tokens are applied; keep `influence`/`woundLimit` snapshotted on the survivor at draw time and fill them in migration.

### 6.7 Migration and determinism

- `schemaVersion`: new states write **2**; default on decode is **0**.
- `DowStateCodec.stateFromJson` calls `DowEngine.migrateState(decoded)`.
- Migration, idempotent, only when `schemaVersion < 2`:
  1. If `dice` is empty, synthesize `ACTION_STANDARD` dice from `unusedDice` (unspent) and `usedDice` (spent), with deterministic ids `die_${player.id}_${index}`.
  2. If `rng.seed == 0`, seed from `settings.randomSeed` or `sessionId.hashCode().toLong()`; set `draws=0`.
  3. If `helplessPeople` is empty and `helpless > 0`, synthesize that many named tokens from `DowHelplessPool`, `arrivedRound = 1`.
  4. Fill `influence`/`woundLimit` from `DowContent.survivorById(cardId)`.
  5. Set `schemaVersion=2`; leave `pendingBite=null`.
- New saves write both `dice` and the legacy mirrors; old app builds can still read `unusedDice`/`usedDice`.
- Golden old-JSON test: `{"unusedDice":[1,4,6],"usedDice":[2],"helpless":2,...}` without new fields decodes, migrates, and round-trips.
- Deterministic replay: decode the same JSON twice and apply the same action sequence with `random=null`; assert identical state JSON, including log ids and `rollFeed`.

### 6.8 Bot implications

- Use `DowDiceSystem.expectedDeaths(profile/exposure kind, survivor.totalWounds(), othersAtDestination, policy)`; all difficulties use the same die odds (no hidden dice).
- `risk = expectedDeaths(...)`; `strategicRisk = risk × (1 + influence/4 + (leader?1:0)) × (morale<=2 ? 2 : 1)`; subtract `(strategicRisk × 40)` from move/attack candidate scores.
- `EASY` uses a flat 1/12 bite and ignores chains; `MEDIUM` uses the exact table but ignores chains; `HARD` uses exact table + chain + morale weighting. This is information/risk tolerance, not cheating.
- `pendingBite` (if choice is ever enabled): `KILL` when morale ≤2 or the target is a leader/influence ≥5; otherwise `ROLL`. In auto mode, the engine records the chain; the bot does not get a special rule.
- Reroll ability score = `100 × (P(new >= needed) − P(old >= needed))` using the die's face table. Keep spending the lowest qualifying die (`autoPick=true`).
- Bot tests: 2-wound survivor + PLAGUE + safe barricade candidate → bot does not move; 0-wound + MILD → bot moves; pending bite at morale 1 → KILL; blessed vs cursed threshold reroll scores.

### 6.9 UI contract for dice

- `DowDie` accepts `DowDieInstance` + `DowDieKind`, not a raw `Int`: pips 1–6, numerals 7–10, exposure glyphs (blank dot/blood drop/snowflake/teeth), kind rim (Brass REINFORCED, Frost BLESSED, Oxblood CURSED, `ExposureRose` EXPOSURE), sides badge `d8`/`d10`/`d12`/`d16`.
- 36dp visual / 48dp hit on the deck; 44–56dp exposure die in the center overlay.
- Tray shows spent dice with kind; selecting a die sets `selectedDieIndex`; if the selected die fails the requirement, shake and show “Needs 4+; selected 2” — the engine now rejects instead of substituting.
- Exposure overlay: 380ms tumble, two diminishing bounces, 450ms face hold, apply; show survivor name and one consequence line; log every face, not only death; queue multiple rolls as “1 of 3”.
- Long-press a die or the odds chip opens `DowDiceOddsSheet`: for an action die, `P(≥1..6)` and the selected die's marginal value (`P(new≥t) − P(old≥t)`); for an exposure die, exact percentages and E[deaths] at current wounds; bilingual.
- The HUD's “Loaded die: 5” chip is the selected die. End Turn confirms if unused dice remain.

### 6.10 Required tests (`DowDiceProbabilityTest.kt` + existing suite)

1. Every kind: `faces.size == sides`, counts sum to sides, no duplicate face ids.
2. Exposure exact counts for all 6 kinds; distinct `(pWound,pFrost,pBite)` vectors.
3. Action exact `P(>=t)` for t=1..6 for all 4 kinds.
4. `E[wound tokens]`, `E[chain m]` for m=0..5, `E[deaths]` at 0/1/2 wounds; compare to §6.3 ±1e-9.
5. Bite spread: BITTEN then BLANK stops; WOUND/FROSTBITE also kill and continue; KILL choice stops without a roll; IGNORED/IMMUNE skipped; cap = candidate count.
6. Frostbite: one wound at start of turn even with 2 tokens; death at 3; Buddy survives 3, dies at 4.
7. Harman frost→wound; Sparky bite→wound and spread-ignored; Hugo WOUND/FROST→BLANK on move but BITTEN still kills; Mike/Danica attack no exposure; Rod move no exposure.
8. Action-die count/kind per profile; `takeDie` explicit-insufficient rejects vs auto-pick; food cap for d8.
9. Exposure cause matrix: move/attack zombie/Raxxon search/crossroads roll; barricade/search/attack survivor/bandit do not.
10. Crossroads EXPOSURE with 3 rolls produces 3 typed rolls.
11. Seeded golden sequence: `Random(12345)`, first 16 `faceId`s hardcoded; same seed → same sequence.
12. 120,000-roll distribution per kind, fixed seed, 4-sigma tolerance; no out-of-range face.
13. Legacy JSON migration; new save round-trip with special dice/rng/pendingBite/rollFeed; deterministic replay.
14. Old save without new fields decodes; `settings.randomSeed` seeds the same future sequence from the same migrated state.
15. All 43 existing DOW tests pass unchanged.

### 6.11 Known integration limits (stated, not faked)

- **Bite choice UI:** the pure API and `pendingBite` are implementable, but no owned file can dispatch the new action because `DowSessionViewModel.sendLocalAction` is private (`DowSessionViewModel.kt:665`) and the VM is unassigned. Default auto-resolution is required for this build; enabling the choice needs a one-line public dispatcher (`fun chooseBiteSpread(choice)` or `fun barricade(entranceIndex)`), outside the allowed file set. Do not leave a pending bite that the UI cannot answer.
- **Door-specific barricade/attack:** the engine accepts `entranceIndex` (`DowEngine.kt:542-545`) and has a targeted `placeColonyBarricade` (`:1917-1926`), but the VM sends none (`DowSessionViewModel.kt:527-534`). The board must label the auto-picked door honestly. A targeted gesture is a follow-up requiring VM ownership.
- **Full localization of engine logs:** only new high-value events get typed keys; the raw log remains a secondary “field record” in English until the engine is keyed end-to-end.

---

## 7. Motion language: **INK & FROST**

### 7.1 Tokens (Foundation: `ui/DowMotion.kt`)

| Token | Duration | Easing | Use |
|---|---|---|---|
| `Tap` | 90ms | emphasized-decelerate | button/tile press |
| `Lift` | 120ms | spring(damping .78, stiffness 320) | card/token lift |
| `Settle` | 160ms | spring(.82, 420) | drop/land |
| `Flip` | 200ms | emphasized | card flip |
| `Deal` | 220ms | emphasized | card deal |
| `Draw` | 280ms | emphasized | draw/slide |
| `StampIn` | 140ms | fast-out | stamp in |
| `StampHold` | 60ms | linear | stamp hold |
| `StampOut` | 120ms | fast-in | stamp fade |
| `Tear` | 260ms | accelerate | destructive tear |
| `SealCrack` | 320ms | emphasized | envelope seal |
| `Phase` | 420ms | emphasized | colony beat |
| `CurtainClose` | 260ms | emphasized | privacy close |
| `CurtainOpen` | 300ms | emphasized | privacy open |
| `DiceTumble` | 380ms | linear/emphasis | die roll |
| `DiceBounce` | 120ms + 80ms | spring | two diminishing bounces |
| `DiceHold` | 450ms | none | show face before apply |
| `Damage` | 240ms | fast-out | wound stamp |
| `Handoff` | 480ms total | emphasized | pass device |
| `Camera` | 260ms | emphasized | scale+pan together |
| `Fit` | 320ms | emphasized | overview |
| `Victory` | 900ms total | staged | 300 dim + 400 title + 70/player |
| `Toast` | 180 in / 2400 hold / 180 out | emphasized | feedback stamp |

`Emphasized = CubicBezier(0.2, 0, 0, 1)`. Spatial moves use emphasized-decelerate; exits use accelerate. At most **two** simultaneous motions. Every sequence is skippable by tap. No infinite loop in the match; the launcher's beacon/sheen (`TabletopChrome.kt:436-455`) gets a static reduced-motion path.

### 7.2 Choreography

- **Camera focus:** scale and translation animate together; focus ring 180ms; other places dim to 0.85 alpha; no instant zoom before pan.
- **Board reset:** 320ms to computed fit; no jump to 1.0; double-tap toggles fit/2×.
- **Card draw:** 280ms slide + 120ms lift; flip 200ms with midpoint face swap; selected card settles 0°.
- **Envelope reveal:** 320ms seal crack, flap 120°, card slides 280ms; privacy close 260ms, hold 120ms, open 300ms.
- **Dice tumble:** 380ms tumble, two bounces, 450ms face hold, apply; BITTEN adds a red vignette and heavy haptic; multiple rolls queue with 200ms between.
- **Token placement:** 180ms drop with 8dp bounce and shadow; damage 240ms stamp + 60ms hold; morale peg 180ms slide + peg-drop sound.
- **Turn handoff:** dim board 200ms, envelope close 260ms, hold 120ms, open 300ms; no auto-skip; only after Reveal does input resume.
- **Colony phase:** six beats, each 420ms + 1.2s sentence; food tins, heap growth, crisis turn, door shamble, objective stamp, calendar flip; quick-resolve toggle.
- **Victory:** 300ms dim, 400ms title, 70ms stagger per winner, betrayer seal last; tap skips.
- **HUD:** tap 90ms, resource tick 180/240ms, phase chip 420ms; toast 180/2400/180.

### 7.3 Reduced motion and feedback

- `DowMotion.LocalReducedMotion`; honor system `MotionDurationScale`. Reduced mode: 80ms crossfade, no scale/rotation/translation loops, no infinite motion; every animated outcome keeps a static text label.
- Add a **Reduce Motion** toggle in match setup and honor it in the lobby/tutorial.
- Wire the existing “Sound & haptics” row (`DowMatchWorkspaceScreen.kt:720-736`) to `LocalHapticsEnabled` and `BoardHaptics`; it currently toggles sound only and no DOW file uses haptics.
- SFX: paper slide, stamp thud, wax crack, die clatter on wood, bite hit (replace `sfx_woodblock_decline.wav`, `GuildSoundManager.kt:37`), door thud, plank splinter, stove crackle, peg drop, wind bed. Haptics: light tick/selection, medium die land, heavy bite, light handoff, heavy victory.

---

## 8. Responsive and accessibility rules

### 8.1 Breakpoints and layout law

| Class | Width | Match layout |
|---|---|---|
| Compact | <600dp | phone rails (landscape) or portrait journal |
| Medium | 600–899dp | two-band deck; phone rails with wider center; portrait two-column lobby |
| Expanded | ≥900dp | full ring tablet; one-row deck only ≥1000dp |

Height class: short `<400dp` (533×320, 640×360) and medium-short `800×480`. At **800×480** use the rail layout, not the full ring: 176×80 collapsed tabs, 48+88dp chrome, 344dp board. The full ring is only for ≥900×600 with 216dp cards. The old 50/118dp padding (`DowMatchWorkspaceScreen.kt:173`) and 40+54dp deck (`DowHudAndDock.kt:455-545`) are replaced by a measured 48+88dp stack on short, 56+72dp on expanded.

- Portrait is supported; remove the landscape lock (`DowMatchWorkspaceScreen.kt:772-784`).
- Tablet uses the full ring, not a capped 640dp launcher; the launcher cap is shared-file/out-of-scope, noted in §9.4.
- No primary action lives in a horizontal scroll (`DowHudAndDock.kt:191-212`, `:526-539`). Use a More sheet for secondary actions.
- Dialogs fit 320–360dp heights: sticky header/footer, body scroll, aspect-ratio cards, 48dp close. Fixed 212/250dp cards (`DowDialogs.kt:253-265`, `:560-573`, `:764-775`) are replaced by column-width cards.
- Story picker auto-scrolls to the selected card and uses a seal + gold rim + 1.02 scale; the 158×190 card (`DowLobbyScreens.kt:451-465`) becomes 148×176 compact, 2-column.
- Mode launcher is shared `GameLauncherScreen` (not DOW-owned); the DOW pass-and-play entry must still be reachable above the fold. If the shared file cannot be edited, the DOW lobby must open with a direct entry and a Learn chip.

### 8.2 Typography floor and contrast

- Functional text ≥11sp; stamps/labels ≥9sp; 8sp only non-essential codes. No 5.4sp/6sp HUD labels (`DowHudAndDock.kt:290`, `:300-310`).
- Body contrast ≥4.5:1; large ≥3:1; borders/icons ≥3:1 where they carry state. Verified pairs: Ink/Parchment 10.71, Oxblood/Parchment 6.82, Crimson/Parchment 4.74, Bone/Ink 15.12, Parchment/ColonyPlate 6.82, Hazard/Ink 7.25, Frost/Ink 6.69, MossInk/Index 5.46.
- Ban Oxblood text on Table (1.71:1); use Bone/Parchment/Hazard. Moss (`#4F6B4E`) only icons/large; use `MossInk` for text.
- Accent hues are not body text on paper: Hazard on Parchment is 1.48:1, Brass 1.95:1, Frost 1.60:1, Rust 4.11:1; Steel 3.38:1. Use them as fields, rules, pins, icons, or large stamps; put stamp text in Ink/Bone on an accent field. `Rust` may be label/large on Index (4.80:1) but not body on Parchment.
- Test fontScale 1.0, 1.3, 2.0. At 2.0, rails become list rows, cards become detail sheets, no clipped functional text. No fixed-height text containers.

### 8.3 Touch, semantics, and input

- 48dp minimum, 56dp primary; 8dp spacing. Current 30dp HUD icons (`DowHudAndDock.kt:266-275`), 34dp zoom (`DowBoardCanvas.kt:321-333`), 26/30dp dice (`DowHudAndDock.kt:504-513`, `:593-602`), 28–34dp standees (`:495-500`, `:580-586`), 18/24dp lobby controls (`DowLobbyScreens.kt:823-837`), 32dp dialog close (`DowDialogs.kt:134-138`), and 28dp archive close (`DowArchiveAndEnd.kt:158-166`) are all below standard.
- Every card, die, standee, door, track, toggle, and HUD group gets `contentDescription`/`stateDescription`; card semantics merge children; TalkBack order follows the ring (colony → left rail → right rail → outposts → deck).
- Disabled actions explain themselves on tap via a 3s ink stamp; no silent rejection.
- Zoom controls: 48dp, semantics, disabled states, scale readout; one-finger pan only when zoomed.
- Insets: `safeDrawing` + `displayCutout`; 24dp from cutout; no controls under gesture bars.

### 8.4 RTL / Persian

- Mirror chrome, card anatomy, dialogs, rails, and progress tracks; keep map orientation LTR. In RTL, 01 appears on the right rail, 06 on the left; leader lines adapt.
- `DowStrings.number()` localizes and bidi-isolates compounds (`3/6`, `+2`, `−1`, `4+`). Use FSI/PDI; test with `TextDirection.ContentOrRtl`.
- Persian: Changa display + Baloo body, **0 tracking**, line height +2sp; digits Persian everywhere, including resource numbers currently bypassing `strings.digit` (`DowBoardCanvas.kt:1033-1040`, `:1065`; `DowHudAndDock.kt:294`, `:316`).
- Replace hardcoded English “noise”, “ATK/SRC”, “R”, “ATK/SRCH” (`DowDialogs.kt:394`, `:754`; `DowArchiveAndEnd.kt:436`) with strings; localize high-value engine events via `DowLogEntry.key`.
- Test Persian at 320×533 and 533×320 with overflow assertions; presence-only tests (`DowPersianUiTest`) are insufficient.

### 8.5 Performance

- Cache paper grain as an `ImageBitmap`/shader; stop 70+ `drawCircle` calls per card per frame (`DowVisualPrimitives.kt:79-88`; `DowHudAndDock.kt:742-746`).
- `drawWithCache` for map paths, deckle edges, and static vignettes; no `Random` in draw.
- Animate only the active card + neighbors; avoid recomposing the whole board on every die tick; use `derivedStateOf`.
- Target 60fps at 720×1280; no more than two simultaneous animations; no infinite match loops.
- Precompute `DowDiceSystem` face counts; no allocations in probability hot paths.

### 8.6 Accessibility of dice and hidden information

- Never encode a die face by color alone: glyph + numeral + bilingual label + semantics.
- Hidden cards expose only “hidden” to TalkBack until the owner reveals; privacy cover has `clearAndSetSemantics` on the game behind it and consumes all pointer input.
- Odds sheet is optional, not required to play; the face result and consequence are always text.

---

## 9. Disjoint file assignments for the parallel build

**Six owners: five visual/integration owners plus the dice/engine owner.** No path appears twice. No other DOW production file may be edited. `DowSessionViewModel.kt`, `DowItems.kt`, `DowCrises.kt`, `DowCrossroads.kt`, `DowObjectives.kt`, `DowModules.kt`, `DowBoard.kt`, and shared launcher/theme/test-harness files are **unassigned**.

| Path | Owner | Work |
|---|---|---|
| `app/src/main/java/com/example/games/deadofwinter/ui/DowThemeTokens.kt` | `foundation` | Palette tokens above, `DowMaterials`, `DowType` roles, semantic aliases, keep legacy names (`Green`, `ColonyNavy`). No composables. |
| `app/src/main/java/com/example/games/deadofwinter/ui/components/DowVisualPrimitives.kt` | `foundation` | Paper stocks with cached grain, `DowCardFrame`, `DowItemCardFace`, `DowSurvivorCardFace`, `DowCrisisCardFace`, `DowCrossroadsCardFace`, `DowEnvelope`, `DowPortrait`, `DowStandee`, `DowSurvivorMini`, `DowChip`, `DowDie`, `DowTrack`, `DowGlyph`, `paperEdgePath` used. Public signatures in §9.2. Move `DowItemCardFace` here from HUD and leave HUD a thin delegate only if other call sites remain. |
| `app/src/main/java/com/example/games/deadofwinter/ui/DowMotion.kt` | `foundation` | `DowMotion` tokens/easings, `LocalReducedMotion`, `rememberDowMotion`, choreography helpers. New file. |
| `app/src/main/java/com/example/games/deadofwinter/ui/DowStrings.kt` | `foundation` | All new keys/copy (doors, quiet, in our care, heap, pantry, bitten, overrun, sealed, lost, narrative-only, map, odds, chain-stops), `number()` with bidi isolation, keep existing API. |
| `app/src/main/java/com/example/games/deadofwinter/ui/components/DowBoardCanvas.kt` | `board` | Screen-space board stage, map camera, colony plan, location rail cards, full location sheet, door plates, outposts, camera/focus/zoom, portrait/tablet/phone compositions, map vignettes/pockets. No root scaling of cards/text. |
| `app/src/main/java/com/example/games/deadofwinter/ui/screens/DowMatchWorkspaceScreen.kt` | `board` | Chrome budget (Column HUD/board/deck), safe insets, remove landscape lock, feedback layer (banner toast, roll overlay, event ticker), privacy barrier host, colony-phase six-beat host, pending-bite/chain host, wire public VM methods. |
| `app/src/main/java/com/example/games/deadofwinter/ui/components/DowDialogs.kt` | `cards` | `DowCardDialog` system, hand fan, crisis tray/score preview, search drawer, crossroads card, secret envelope/privacy curtain, item/survivor detail dialogs, hand-off/play-item, exile/spend-food/exit confirmations. No stock AlertDialog for card surfaces. |
| `app/src/main/java/com/example/games/deadofwinter/ui/components/DowArchiveAndEnd.kt` | `cards` | Archive card catalog, stats ledger, victory debrief, “The Fallen” roll call, log record. Honest Rematch/Return labels. |
| `app/src/main/java/com/example/games/deadofwinter/ui/components/DowHudAndDock.kt` | `hud` | 48/56dp HUD, 88/72dp deck, turn/phase chip, round pips, crisis badge, one overflow menu, survivor chips, dice tray, 6 primary actions + More, 48dp targets, requirement chips, loaded-die chip, disabled-reason stamp. Remove duplicate resources/objective; remove `DowItemCardFace` implementation to Foundation. |
| `app/src/main/java/com/example/games/deadofwinter/ui/screens/DowLobbyScreens.kt` | `lobby` | 120dp hero, sticky start summary with inline validation, 2-column/auto-scroll story picker + original typographic posters, 48dp seat strip, landscape two-pane, rules collapsed. No repeated hero image per story. |
| `app/src/main/java/com/example/games/deadofwinter/ui/screens/DowTutorialScreen.kt` | `lobby` | Six-beat tutorial, exposure die demo with exact odds, colony voice, 48dp controls, RTL/font-scale. |
| `app/src/main/java/com/example/games/deadofwinter/model/DowModels.kt` | `dice` | New fields/classes from §6.5, `DowHelplessState`, `DowHelplessPool`, `woundLimit`/`influence`, `DowDiceRoll`/`DowLogEntry`/`DowAction` extensions, `schemaVersion`, policies. All defaults. |
| `app/src/main/java/com/example/games/deadofwinter/engine/DowEngine.kt` | `dice` | Dice catalog usage, RNG, migration, exposure/bite/frostbite, `takeDie`/`spendFood`/`SEARCH_EXTRA`, ability atomicity, helpless capacity/death, despair check, typed log keys, remove `Random.Default`/UUID. |
| `app/src/main/java/com/example/games/deadofwinter/data/DowSurvivors.kt` | `dice` | Add policy fields and set Hugo/Sparky/Harman/Buddy/Mike/Danica/Rod; set `woundLimit`, `portraitSeed`; do not rewrite all 74. |
| `app/src/main/java/com/example/games/deadofwinter/engine/DowBotAi.kt` | `dice` | Expected-death scoring, profile odds, difficulty tiers, reroll scoring, pending-bite policy. |
| `app/src/main/java/com/example/games/deadofwinter/engine/DowStateCodec.kt` | `dice` | `migrateState` on decode, new action fields in `decodeAction`, schema 2 write, legacy mirror compatibility. |
| `app/src/main/java/com/example/games/deadofwinter/engine/DowDiceSystem.kt` | `dice` | New file: `DowDieClass`, `DowDieSymbol`, `DowDieFace`, `DowDieKind`, `DowDieInstance`, `DowDieResult`, `DowExposureOdds`, `DowDiceProfile`, immutable `kinds`, `profiles`, `odds`, `expectedDeaths`, `roll`, `legacyDice`. No face table elsewhere. |
| `app/src/test/java/com/example/games/deadofwinter/DowDiceProbabilityTest.kt` | `dice` | New test file: §6.10 tests. |

### 9.2 Interface contracts every builder must honor

Foundation publishes the primitive signatures below; Cards publishes `DowCardDialog`; Board/HUD/Cards/Lobby use these without redefining. `DowItemCardFace` moves out of `DowHudAndDock.kt` into Foundation, so HUD and Cards call the same face.

```kotlin
@Composable fun DowPaper(
    modifier: Modifier = Modifier,
    stock: DowPaperStock = DowPaperStock.INDEX,
    rotation: Float = 0f,
    elevation: Dp = 6.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
)

@Composable fun DowCardDialog(
    title: String,
    subtitle: String? = null,
    stock: DowPaperStock = DowPaperStock.INDEX,
    onDismiss: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)

@Composable fun DowItemCardFace(
    item: DowItemDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
)

@Composable fun DowSurvivorCardFace(
    def: DowSurvivorDef,
    state: DowSurvivorState,
    playerColor: Color,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
)

@Composable fun DowStandee(
    portraitSeed: Int,
    name: String,
    playerColor: Color,
    wounds: Int = 0,
    frostbite: Int = 0,
    despair: Int = 0,
    dead: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
)

@Composable fun DowDie(
    die: DowDieInstance,
    kind: DowDieKind,
    selected: Boolean = false,
    spent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
)

@Composable fun DowChip(
    glyph: DowGlyph,
    count: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
)

@Composable fun DowCrisisCardFace(
    crisis: DowCrisisDef,
    score: Int,
    needed: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
)

@Composable fun DowCrossroadsCardFace(
    card: DowCrossroadsDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onChoose: (Int) -> Unit,
)
```

Dice publishes `DowDiceSystem.kind(id)`, `profile(id)`, `odds(kindId)`, `pAtLeast(kindId, t)`, `expectedDeaths(...)`, `roll(kindId, random)`, `legacyDice(player)`. HUD/Board may use `legacyDice` when `player.dice` is empty.

Keep the current `DowPaper` call-site parameters (`rotation`, `elevation`, `selected`, `onClick`) and add `stock`; keep `borderColor` as an optional alias so old call sites compile during the parallel build. Keep `DowSectionLabel`, `DowWaxSeal`, `DowCounter`, `DowGauge` names as delegates, even if their internals change, so Cards/HUD/Lobby do not collide.

`DowGameHud`, `DowCommandDeck`, `DowBoardCanvas`, `DowHandDialog`, `DowCrisisDialog`, `DowCrossroadsDialog`, `DowSearchDialog`, and `DowVictoryOverlay` keep their existing public parameter lists; add new parameters only with defaults, so Board/Cards/HUD compile independently.

### 9.3 Build order (parallel with contract stubs)

1. **Foundation + Dice contracts first:** tokens, motion, strings, `DowDiceSystem`, model fields. Publish signatures/stubs.
2. **Board/HUD/Cards/Lobby in parallel** against the contracts; no duplicate primitives.
3. **Integration:** Board wires feedback, privacy, phase, chain; Cards provides dialogs; HUD provides deck; Lobby provides setup.
4. **Dice behavior:** replace stubs; run tests; migrate saves.
5. **Visual verification** at 533×320, 640×360, 1280×800, 320×533, 360×640, Persian, fontScale 1.3/2.0. If no emulator, use the render harness; current snapshots pin 1600×1000 and are insufficient.

### 9.4 Unowned dependencies (do not silently “fix” in an owned file)

- `DowSessionViewModel.kt` has private dispatch (`:665`) and no `barricade(entranceIndex)`/`chooseBiteSpread`. Door-targeted barricade and player bite choice need a public dispatcher there. Until granted, label auto-target honestly and default bite auto-resolution.
- `DowItems.kt`/`DowCrises.kt`/`DowCrossroads.kt`/`DowObjectives.kt`/`DowModules.kt` are content data; new card art keys use defaults/derivation, no edits.
- `DowBoard.kt` location capacities (4) and ids stay; do not “fix” capacity to 3 to match the reference photo.
- Shared `GameLauncherScreen.kt` mode cards/status-bar overlap is a real UX defect [UX] but out of DOW ownership; do not edit it in this build.
- Test harness `DowRenderSnapshotTest.kt` pins `w1600dp-h1000dp-mdpi` (`:47`) and cannot validate phones; adding target-size snapshot tests needs an owner. Flag for integration.

---

## 10. Acceptance checklist

### Visual fidelity

- [ ] At 533×320dp, six locations are visible in rails, cards are ≥136×58dp, names readable at 11sp+, and the board occupies ≥55% of height (target 57.5%). No root `graphicsLayer` scaling of card text.
- [ ] At 640×360dp, six locations visible, board ≥60% (target 62%), deck primary actions all visible, no horizontal scroll for primary actions.
- [ ] At 1280×800dp, full ring visible: left/right 176×216 cards, colony 560×440, outposts strip, map margins with vignettes, 48dp zoom gutter; no 312dp dead margin.
- [ ] At 320×533dp and 360×640dp, portrait journal: colony summary + map banner + 2×3 location grid; no zoom required to read; content scrolls; deck primary actions visible.
- [ ] Location cards show a 3:2 photo window; building silhouettes (awning, tower, canopy, lamp, cross, columns) are visible; no 4.8:1 crop.
- [ ] Item cards never use location photos; object art is original procedural still-life; card has tab, specimen, title plate, effect block, footer; no duplicate kind label.
- [ ] Colony has walls/roof/chimney/snow load, six numbered doors in the physical positions, 3 shared sockets each, 8 occupant pegs, brass morale rail, pantry tins, waste heap, care corner, workshop, radio, objective, memorial.
- [ ] Every card/token has paper stock, contact shadow, edge highlight, and one deterministic handling mark; no uniform grunge overlay.
- [ ] Selected/locked/contributed/bitten/overrun states use seal/outline/label, not color alone.
- [ ] No `FontFamily.Serif`, no Material card icons, no 5.4–6sp functional labels.

### Mechanics and dice

- [ ] `DowDiceSystem` is the only face table; exact §6.2 counts; no `nextInt(1,13)` outside it.
- [ ] `takeDie` rejects an explicitly selected insufficient die; `-1` auto-picks lowest qualifying; no silent substitution.
- [ ] `spendFood` caps at die max rank; no no-gain spend.
- [ ] Exposure causes match §6.6; every face is logged with kind/sides/faceId/rank.
- [ ] Frostbite upkeep is one wound if any frostbite, not per token; death threshold per survivor (Buddy 4); despair runs the death check.
- [ ] Hugo/WOUND-FROST→BLANK on move only; Sparky bite→wound + spread-ignored; Harman frost→wound; Mike/Danica attack no exposure; Rod move no exposure.
- [ ] Bite chain records every link; blank stops; KILL/ROLL pure API tested; default auto mode cannot soft-lock; cap = candidate count.
- [ ] Helpless people are named tokens; capacity guard; death to memorial; report/debrief names.
- [ ] Every save round-trips with schema 2; legacy JSON migrates idempotently; same state + actions + `random=null` produces identical JSON.
- [ ] No `Random.Default`/`UUID.randomUUID()` in `DowEngine`.
- [ ] All 43 baseline DOW tests still pass; new §6.10 tests pass.

### Motion / accessibility / RTL

- [ ] Every surface has a motion beat from §7.2; reduced-motion mode removes transforms and infinite loops; all sequences skippable.
- [ ] 48dp minimum targets; 56dp primary; no hidden primary action; disabled actions explain on tap.
- [ ] Body contrast ≥4.5:1; no Oxblood text on Table; measured pairs in §8.2.
- [ ] Font scale 1.3/2.0: no clipped functional text; cards reflow/scroll; rails become list rows at 2.0.
- [ ] RTL mirrors chrome/cards/dialogs but not the map; all digits localized; Persian 0 tracking; no hardcoded “noise”/“ATK/SRC”.
- [ ] Semantics on cards/dice/doors/standees/tracks; privacy cover has a pointer/semantics barrier and blocks input until Reveal; TalkBack order follows the ring.
- [ ] Safe insets and cutouts on HUD/deck; no control under a notch or gesture bar.
- [ ] Grain cached; no `Random` in draw; 60fps target; ≤2 simultaneous animations.

### Checks to run

1. `./gradlew :app:testDebugUnitTest --tests 'com.example.games.deadofwinter.*' --rerun-tasks --console=plain` — baseline passed 43/43 in 1m26s; must pass 43 + new tests.
2. `rg -n 'nextInt\\(1, ?13\\)|Random\\.Default|UUID\\.randomUUID' app/src/main/java/com/example/games/deadofwinter/engine` — expect no matches (outside tests/seams).
3. `rg -n 'FontFamily\\.Serif|img_dow_loc_' app/src/main/java/com/example/games/deadofwinter/ui` — expect no platform serif; location photos only in location/card photo panels, not item faces.
4. `rg -n 'lastRolls|bannerMessage|searchReveal' app/src/main/java/com/example/games/deadofwinter/ui` — expect consumers in Board/HUD, not only declarations.
5. `./gradlew :app:assembleDowtest` or `:app:assembleDebug` — **not run in this session**; must pass before merge.
6. Target-viewport render/emulator captures at 533×320, 640×360, 1280×800, 320×533, 360×640, Persian, fontScale 1.3/2.0 — **not run in this session**; the current snapshot harness pins 1600×1000 (`DowRenderSnapshotTest.kt:47`) and does not count.

### Process

- [ ] Only the 18 assigned paths changed; no other game or shared launcher file touched.
- [ ] No copied card art/text; existing local imagery used only as allowed; new art is procedural/original.
- [ ] Contract signatures from §9.2 compile across all six owners; no duplicate `DowItemCardFace`/`DowDie`/`DowPaper`.
- [ ] Unowned dependencies in §9.4 are reported, not silently patched.

---

## Appendix A: Layout numbers quick sheet

| Surface | Compact 533×320 | Compact 640×360 | Tablet 1280×800 | Portrait 360×640 |
|---|---|---|---|---|
| HUD | 48 | 48 | 56 | 56 |
| Deck | 88 | 88 | 72 | 128 |
| Board/content | 184 (57.5%) | 224 (62%) | 672 (84%) | 456/349 scroll |
| Rail card | 136×58 | 150×70 | 176×216 | 164×112 |
| Colony | 190×170 | 240×200 | 560×440 | 232×200 |
| Location grid | — | — | ring | 2×3, 112 rows |
| Zoom | map sheet | map sheet | 48dp gutter | map sheet |
| Body floor | 11sp | 11sp | 11sp | 11sp |

## Appendix B: Reading order and evidence map

- Board scaling root cause: `DowBoardCanvas.kt:144-168`, `:223-234`; card type `:702`, `:710`, `:767`, `:836-840`; HUD/dock heights `DowMatchWorkspaceScreen.kt:173`, `DowHudAndDock.kt:449-545`.
- Colony dashboard: `DowBoardCanvas.kt:900-932`, title `:936-950`, resource `:1033-1040`, entrances `:1165-1181`; engine capacity `DowEngine.kt:1536`, `:1557`, `:29`.
- Location crop: `DowBoardCanvas.kt:628-640`; assets 640×360; current `ContentScale.Crop`.
- Item photos: `DowHudAndDock.kt:876-886`; card not using `DowPaper` `:715-721`; tiny labels `:764-870`.
- Privacy: `DowDialogs.kt:888-981`; match host `DowMatchWorkspaceScreen.kt:244-251`.
- Exposure mapping duplicated: `DowEngine.kt:1368-1374`, `:1419-1425`; roll invisible: `DowSessionViewModel.kt:743`, no UI consumer; bite auto: `DowEngine.kt:1405-1435`.
- Frostbite per token: `DowEngine.kt:1023-1031`; rules copy `DowContent.kt:122`.
- `takeDie` substitution: `DowEngine.kt:2111-2117`; food cap `:750`.
- Helpless: `DowModels.kt:298`, `:459-462`; add/crossroads `DowEngine.kt:694`, `:1688`; kill `:1587-1591`.
- Unlocks: `DowSessionViewModel.kt:527-534` (barricade no index), `:665` (private dispatch).
- Fonts: `core/theme/Type.kt:20-103`.
- References: `dow-pics/20261207_012134.jpg` (colony/occupants/doors), `012417.jpg` (survivor cards, rose die), `012302.jpg` (location card), `012339.jpg` (exposure die), `012206.jpg` (item cards).

---

*End of bible. Build against the contracts, not against the current pixels.*
