# GuildHall (تالار صنف)

**GuildHall** is a modular, vintage-lacquer Android multiplayer game bundle built with Kotlin, Jetpack Compose, Material 3, Google Nearby Connections, and Firebase Firestore.

Inspired by social game halls, GuildHall gives every game a unified player identity, adaptive Light & Dark tabletop aesthetics, a bilingual English/Persian (RTL) experience with a 1-tap Home Hub switcher, and three standardized ways to play together.

---

## Core Platform Highlights

- **Curated Categories with Auto-Hide**: Four built-in categories — **Board Games** (8), **Cards** (4), **Shooter**, and **Others** — each with its own emblem. Empty categories are automatically hidden from the Home Hub via `GameCatalog.nonEmptyCategories()` until a game is registered in them.
- **Universal 3 Play Modes**: Every game launched from GuildHall supports:
  1. **Local Wi-Fi & Bluetooth (Nearby Connections)** — host or join nearby tables without internet, with host voice policy and live reconnect seat-reclaim.
  2. **Pass-and-Play (Single Device)** — hotseat play with privacy hand-off, configurable seats, and Smart Bot fill-ins.
  3. **Live Online Rooms (Firebase Firestore)** — Google Sign-In authenticated rooms with 6-character invite codes, real-time state sync with public-redacted `boardState` plus per-seat locked `privateSeats/{seatUid}` documents, in-room text chat (`RoomChatModalSheet`), push-to-talk Walkie-Talkie voice, and unified 90-second disconnect grace (`DisconnectGraceCore`) with automatic Smart Bot takeover and human seat reclamation.
- **Game Preparation Dice-Roll Stage**: Optional pre-match preparation phase (`GamePreparationOverlay`) where players roll initiative dice (re-rolling ties) to pick faction colors in descending roll order and play in reverse pick order.
- **Match Resume / Restart Recovery**: Active local and online matches persist checkpoints via DataStore/Firestore so players can resume mid-game cleanly or start fresh (`MatchRecoveryOverlay`).
- **Global Identity & 30 Pixel-Art Avatars**: One display name and a 32×32 procedural pixel-art avatar portrait shared across every game, lobby, scoreboard, 12-game leaderboard, and online room. Duplicate player names in any lobby automatically receive sequential numbers (`Ali 1`, `Ali 2`) via `PlayerNameUtils`.
- **Unified GuildHall Light & Dark Theme**: Adaptive Light (Rice Paper & Parchment) and Dark (Mahogany Obsidian) themes (`GuildHallTheme` with `LocalIsDarkTheme`), centralized palettes under `core/theme/`, and shared typography (`Playfair Display`, `Plus Jakarta Sans`, `JetBrains Mono`, `Changa`, `Baloo Bhaijaan 2`).
- **Global Trophy Hall, 12-Game Leaderboards & Daily Missions**: Cross-game career ledger, verified online match receipts across all 12 games, filterable `AchievementTrophyCaseDialog`, daily coin check-in, quests, friends hub, and direct voice calls.
- **Bilingual EN / FA (RTL), Audio & Haptics**: 1-tap EN/FA language switcher pill on `GuildHallHomeScreen` (plus Settings selector), synthesized sound effects (`GuildSoundManager`), tactile haptics (`BoardHaptics`), `48.dp` primary touch-target guidelines, and full edge-to-edge / landscape cutout inset handling (`GameImmersiveFullscreenEffect`).

---

## Included Games (12)

| Game | ID | Category | Players | Modes | Highlights |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Chinatown 1965** | `chinatown_1965` | Board Games | 3–5 | Nearby, Pass-and-Play, Online | 85-lot Mott Street map across 6 blocks, 90 shop tiles, 6-year trading & building cycle, interactive tutorial, rules aid, canonical tie-breaker ranking, and Smart Bots |
| **Risk: Global Conquest** | `risk_world` | Board Games | 2–6 | Nearby, Pass-and-Play, Online | 42 territories across 6 continents, **Classic** (Secret Missions + progressive card sets) & **Revised** (Capitals, Cities, Airfields, Objectives) editions, 3D tumbling battle dice & blitz overlay, and Easy/Medium/Hard AI commanders |
| **Terraforming Mars** | `terraforming_mars` | Board Games | 1–5 | Nearby, Pass-and-Play, Online (incl. 1P Solo) | 61-hex Tharsis globe + orbital docks, Corporate Era, **Prelude Expansion** (`MARS_PRELUDE`), bonus expansions, global parameter trackers, live VP breakdown, and Smart Bots |
| **Dead of Winter** | `dead_of_winter` | Board Games | 2–5 | Nearby, Pass-and-Play, Online | Semi-cooperative colony survival with Secret Objectives & Betrayer mechanic, Crossroads narrative cards, exposure dice, morale/crisis management, snowbound town map, and Smart Bots |
| **Wingspan** | `wingspan` | Board Games | 1–5 | Nearby, Pass-and-Play, Online | 72 real bird species (Wikimedia photography) across Base + **European**, **Oceania** (Nectar & star nests), **Asia** (Duet charter) and **Americas** expansions, FLUX-illustrated central board, birdfeeder dice, round goals, bonus cards, 4-round 8/7/6/5 engine and smart bots |
| **Monopoly Classic** | `monopoly_classic` | Board Games | 2–6 | Nearby, Pass-and-Play, Online | Classic 40-space board with auctions, mortgages, houses/hotels with bank pool scarcity, Chance/Community Chest decks, player-to-player trade offers, bankruptcy handling, and Smart Bots |
| **Catan Classic** | `catan_classic` | Board Games | 3–6 | Nearby, Pass-and-Play, Online | Procedural 3–4P and expanded 5–6P island hexes, animated dice & harvest flights, Longest Road / Largest Army / Harbor Master / Gold Hex variants, maritime & counter-offer trading, live production forecast, and Smart Bots |
| **Power Grid** | `power_grid` | Board Games | 2–6 | Nearby, Pass-and-Play, Online | Illustrated zoomable Germany board (42 cities, 6 regions, 82 links — 69 printed + 13 estimated; 19 additional procedural map templates remain in code for future expansion), 10 optional variant toggles, full plant auction & resource markets, Steps 1–3, 17-city end trigger, and 3-level Smart Bots |
| **Shelem** | `shelem_classic` | Cards | 3–5 | Nearby, Pass-and-Play, Online | Classic Persian 3-, 4- (2v2), and 5-player trick-taking with bidding, widow exchange, optional Jokers/Barcode, 120Hz card throws, table themes, and Smart Bots |
| **Hokm** | `hokm_classic` | Cards | 4 (2v2) | Nearby, Pass-and-Play, Online | Classic Persian trump trick-taking with Hakem rotation, Kot/Baam scoring, 5-card trump declaration, 120Hz shared card physics, and Smart Bots |
| **Hearts** | `hearts_classic` | Cards | 2–5 (4–10 Cancelling) | Nearby, Pass-and-Play, Online | Classic 2–5P Hearts (and 4–10P Cancelling Hearts) with 2P Draw Stock, 3-card passing rotation, Shooting the Moon, Queen of Spades, optional J♦ (-10), and Smart Bots |
| **Haft Khabis** | `haft_khabis` | Cards | 2–5 | Nearby, Pass-and-Play, Online | Classic Persian 2–5 player shedding game with stackable Evil 7 (+2), targeted 2, 8 bonus, 10 reverse, Ace skip, wild Jack, Tak-Kart!, and Smart Bots |

---

## Repository Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                           # GuildHall entry point & Compose NavHost shell
├── navigation/                               # Modular per-game NavGraphBuilder route files + GuildHallNavContext
├── core/                                     # Shared platform services used by all 12 games
│   ├── achievements/                         # AchievementTracker, Trophy Hall & popups
│   ├── audio/                                # GuildSoundManager, BoardHaptics
│   ├── cards/                                # Shared playing-card primitives, fanned hands, 120Hz throw engine
│   ├── i18n/                                 # AppLocalization (EN / FA RTL strings)
│   ├── missions/                             # Daily missions & celebration overlays
│   ├── multiplayer/
│   │   ├── DisconnectGraceCore.kt            # Shared 90-second disconnect grace & timeout core
│   │   ├── model/SharedMultiplayerModels.kt  # Shared GameMode, LobbySeat, OnlineUiState, RoomChatUiState
│   │   ├── nearby/                           # NearbyConnectionsManager, NearbySeatReconciler, protocol
│   │   └── firebase/                         # GoogleAuthHelper, FirestoreOnlineRepository (redacted + privateSeats), Leaderboards
│   ├── preparation/                          # Optional dice-roll initiative & reverse turn-order draft
│   ├── profile/                              # UserPreferencesStore, PlayerNameUtils, 30 Pixel Avatars
│   ├── registry/                             # GameCatalog (12 games, categories, 3 modes, auto-hide helpers)
│   ├── storage/                              # Active match persistence & local history checkpoints
│   ├── theme/                                # Centralized Color, Type, Theme & per-game palettes
│   ├── ui/                                   # GuildMenuComponents, GuildEdgeToEdgeDialog, ImmersiveFullscreenEffect, MatchResumeComponents
│   ├── update/                               # GitHub release update checker
│   └── voice/                                # WalkieTalkie voice manager/overlays & DirectFriendCall UI
├── hub/                                      # Bundle-level hub screens
│   ├── GuildHallHomeScreen.kt                # Hero with 1-tap EN/FA switcher, Profile, Trophy/Leaderboard, Shelves
│   ├── GameLauncherScreen.kt                 # Game launcher, rules/tutorial shortcuts, mode picker & resume
│   ├── OnlineLoungeScreen.kt                 # Game-tagged rooms, matchmaking, career ledger
│   ├── FriendsHubScreen.kt                   # Friends, room invites, direct voice call triggers
│   ├── GlobalLeaderboardScreen.kt            # Global & 12-game filterable leaderboard
│   ├── PlayerProfileScreen.kt                # Profile inspector & Career Ledger
│   ├── GuildHallSettingsScreen.kt            # Theme mode, sound, language, update & privacy settings
│   ├── AdvanceCreateRoomDialog.kt            # Game-aware online room creation dialog
│   ├── RecentMatchesComponents.kt            # Game-aware match history rows & theme cards
│   └── RoomChatComponents.kt                 # Real-time online room chat drawer & quick callouts
└── games/                                    # 12 self-contained game modules (zero cross-game imports; marketing names shown—GameCatalog.titleEn omits "Classic"/"1965"/":")
    ├── catan/                                # Catan Classic (catalog titleEn: "Catan")
    ├── chinatown/                            # Chinatown 1965 (catalog titleEn: "Chinatown")
    ├── deadofwinter/                         # Dead of Winter
    ├── haftkhabis/                           # Haft Khabis
    ├── hearts/                               # Hearts
    ├── hokm/                                 # Hokm
    ├── mars/                                 # Terraforming Mars
    ├── monopoly/                             # Monopoly Classic (catalog titleEn: "Monopoly")
    ├── powergrid/                            # Power Grid
    ├── risk/                                 # Risk: Global Conquest (catalog titleEn: "Risk")
    ├── shelem/                               # Shelem
    └── wingspan/                             # Wingspan
```

Root configuration & governance files:
- `firebase-blueprint.json` — Firestore schema covering `onlineRooms/{roomId}` (`privateSeats/{seatUid}`, `privateVoice/{recipientUid}/packets/{packetId}`, `actions`, `messages`, `voicePackets`), `users/{userId}` (`matchHistory`, `blockedUsers`, `dailyMissions`, `missionRewards`, `dailyCoinClaims`, `coinTransactions`, `onlineMatchReceipts`, `callPrivacy`, `callExceptions`), `playerProfiles/{profileUid}`, `leaderboard/{profileUid}`, `friendships/{friendshipId}`, `roomInvites/{inviteId}`, and `directCalls/{callId}` (`voicePackets`).
- `firestore.rules` — Zero-trust Firestore security rules validating all 12 `gameId`s, auth UIDs, private per-seat access (`privateSeats/{seatUid}`), deterministic `friendshipPairId`s, verified match receipts, and room membership.
- `firestore.test.js` — Node emulator test suite validating Firestore security rules across all 12 games and security invariants.
- `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.agent/skills/`, `.claude/skills/` — Engineering rules and specialized agent workflows.
- `CONTRIBUTING.md` — Step-by-step developer guide and platform standards checklist for GuildHall.

---

## Building & Testing

### First-Time Local Prerequisite (`debug.keystore`)
If `debug.keystore` is not yet present in the repo root (it is gitignored), generate one once:
```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug --console=plain
```

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest --rerun --console=plain
```

### Validate Firestore Security Rules Tests
Syntax check:
```bash
node --check firestore.test.js
```
Run the full Firestore emulator rules suite using the same isolated `/tmp/firestore-test-deps` harness as CI (keeps the repo root free of `node_modules`):
```bash
mkdir -p /tmp/firestore-test-deps
npm --prefix /tmp/firestore-test-deps install --no-save --no-audit --no-fund \
  @firebase/rules-unit-testing@5.0.1 firebase@12.0.0 firebase-tools@15.38.1
NODE_PATH=/tmp/firestore-test-deps/node_modules \
  /tmp/firestore-test-deps/node_modules/.bin/firebase emulators:exec \
  --only firestore --project demo-no-project "node --test firestore.test.js"
```

---

## Contributing

Want to add a new Card game, Board game, Shooter, or Party game to GuildHall? Read [CONTRIBUTING.md](CONTRIBUTING.md) for the full checklist, architectural rules, and registration steps.
