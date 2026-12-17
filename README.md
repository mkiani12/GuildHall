# GuildHall (تالار صنف)

**GuildHall** is a modular, vintage-lacquer Android multiplayer game bundle built with Kotlin, Jetpack Compose, Material 3, Google Nearby Connections, and Firebase Firestore.

Inspired by social game halls, GuildHall gives every game a unified player identity, adaptive Light & Dark tabletop aesthetics, a bilingual English/Persian (RTL) experience with a 1-tap Home Hub switcher, and three standardized ways to play together.

---

## Core Platform Highlights

- **Curated Categories with Auto-Hide**: Four built-in categories — **Board Games**, **Cards**, **Shooter**, and **Others** — each with its own emblem. Empty categories are automatically hidden from the Home Hub via `GameCatalog.nonEmptyCategories()` until a game is registered in them.
- **Universal 3 Play Modes**: Every game launched from GuildHall supports:
  1. **Local Wi-Fi & Bluetooth (Nearby Connections)** — host or join nearby tables without internet, with host voice policy and live reconnect seat-reclaim.
  2. **Pass-and-Play (Single Device)** — hotseat play with privacy hand-off, configurable seats, and Smart Bot fill-ins.
  3. **Live Online Rooms (Firebase Firestore)** — Google Sign-In authenticated rooms with 6-character invite codes, real-time state sync, in-room text chat (`RoomChatModalSheet`), push-to-talk Walkie-Talkie voice, and 90-second disconnect countdown with automatic Smart Bot takeover and human seat reclamation.
- **Game Preparation Dice-Roll Stage**: Optional pre-match preparation phase (`GamePreparationOverlay`) where players roll initiative dice (re-rolling ties) to pick faction colors in descending roll order and play in reverse pick order.
- **Match Resume / Restart Recovery**: Active local and online matches persist checkpoints via DataStore/Firestore so players can resume mid-game cleanly or start fresh (`MatchRecoveryOverlay`).
- **Global Identity & 30 Pixel-Art Avatars**: One display name and a 32×32 procedural pixel-art avatar portrait shared across every game, lobby, scoreboard, leaderboard, and online room. Duplicate player names in any lobby automatically receive sequential numbers (`Ali 1`, `Ali 2`) via `PlayerNameUtils`.
- **Unified GuildHall Light & Dark Theme**: Adaptive Light (Rice Paper & Parchment) and Dark (Mahogany Obsidian) themes (`GuildHallTheme` with `LocalIsDarkTheme`), centralized palettes (`Color.kt`, `HubPalette.kt`, `ChinatownPalette.kt`, `RiskPalette.kt`, `MarsPalette.kt`), and shared typography (`Playfair Display`, `Plus Jakarta Sans`, `JetBrains Mono`, `Changa`, `Baloo Bhaijaan 2`).
- **Global Trophy Hall & Daily Missions**: Cross-game career ledger and filterable `AchievementTrophyCaseDialog` (with Chinatown, Risk, and Terraforming Mars badges), daily coin check-in, quests, friends hub, and direct voice calls.
- **Bilingual EN / FA (RTL), Audio & Haptics**: 1-tap EN/FA language switcher pill on `GuildHallHomeScreen` (plus Settings selector), synthesized sound effects (`GuildSoundManager`), tactile haptics (`BoardHaptics`), `>= 48.dp` touch targets, and full edge-to-edge / landscape cutout inset handling (`GameImmersiveFullscreenEffect`).

---

## Included Games

| Game | ID | Category | Players | Modes | Highlights |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Chinatown 1965** | `chinatown_1965` | Board Games | 3–5 | Nearby, Pass-and-Play, Online | 85-lot Mott Street map across 6 blocks, 90 shop tiles, 6-year trading & building cycle, interactive tutorial, rules aid, canonical tie-breaker ranking, and Smart Bot replacement |
| **Risk: Global Conquest** | `risk_world` | Board Games | 2–6 | Nearby, Pass-and-Play, Online | 42 territories across 6 continents, **Classic** (Secret Missions + progressive card sets) & **Revised** (Capitals, Cities, Airfields, Objectives) editions, 3D tumbling battle dice & blitz overlay, tactical drill academy, and Easy/Medium/Hard AI commanders |
| **Terraforming Mars** | `terraforming_mars` | Board Games | 1–5 | Nearby, Pass-and-Play, Online (including 1P Solo) | 61-hex Tharsis globe + orbital docks, Corporate Era, **Prelude Expansion** (`MARS_PRELUDE`), **Bonus Expansions**, Temperature/Oxygen/Ocean bonus-step trackers, live & endgame VP breakdown, played-cards & tag intel during draft/research, and Smart Bots |
| **Wingspan** | `wingspan` | Board Games | 1–5 | Pass-and-Play (with Smart Bots) | 72 real bird species (Wikimedia photography) across Base + **European**, **Oceania** (Nectar & star nests), **Asia** (Duet charter) and **Americas** expansions, FLUX-illustrated central board, birdfeeder dice, round goals, bonus cards, 4-round 8/7/6/5 engine and smart bots |

---

## Repository Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                           # GuildHall entry point & Compose router
├── core/                                     # Shared platform services used by all games
│   ├── achievements/                         # AchievementTracker (Chinatown/Risk/Mars), Trophy Hall & popups
│   ├── audio/                                # GuildSoundManager, BoardHaptics
│   ├── i18n/                                 # AppLocalization (EN / FA RTL strings)
│   ├── missions/                             # Daily missions & celebration overlays
│   ├── multiplayer/
│   │   ├── model/SharedMultiplayerModels.kt  # Shared GameMode, LobbySeat, OnlineUiState, RoomChatUiState
│   │   ├── nearby/                           # NearbyConnectionsManager, NearbySeatReconciler, protocol
│   │   └── firebase/                         # GoogleAuthHelper, FirestoreOnlineRepository, error mapping
│   ├── preparation/                          # Optional dice-roll initiative & reverse turn-order draft
│   ├── profile/                              # UserPreferencesStore, PlayerNameUtils, 30 Pixel Avatars
│   ├── registry/                             # GameCatalog (GameCategory, GuildPlayMode, auto-hide helpers)
│   ├── storage/                              # Active match persistence & local history checkpoints
│   ├── theme/                                # Color, Type, Theme, Hub/Chinatown/Risk/Mars Palettes
│   ├── ui/                                   # GuildHallComponents, Fullscreen insets, MatchResumeComponents
│   ├── update/                               # GitHub release update checker
│   └── voice/                                # WalkieTalkie voice manager/overlays & DirectFriendCall UI
├── hub/                                      # Bundle-level hub screens
│   ├── GuildHallHomeScreen.kt                # Hero with 1-tap EN/FA switcher, Profile, Trophy/Leaderboard, Shelves
│   ├── GameLauncherScreen.kt                 # Game launcher, rules/tutorial shortcuts, mode picker & resume
│   ├── OnlineLoungeScreen.kt                 # Game-tagged rooms, matchmaking, career ledger
│   ├── FriendsHubScreen.kt                   # Friends, room invites, direct voice call triggers
│   ├── GlobalLeaderboardScreen.kt            # Global & game-filtered leaderboard
│   ├── PlayerProfileScreen.kt                # Profile inspector & Career Ledger
│   ├── GuildHallSettingsScreen.kt            # Theme mode, sound, language, update & privacy settings
│   ├── AdvanceCreateRoomDialog.kt            # Game-aware online room creation dialog
│   ├── RecentMatchesComponents.kt            # Game-aware match history rows & theme cards
│   └── RoomChatComponents.kt                 # Real-time online room chat drawer & quick callouts
└── games/                                    # Self-contained game modules
    ├── chinatown/                            # model, engine (+ DisconnectSupport, SmartBot), viewmodel, ui
    ├── risk/                                 # model, engine (+ SmartBot, MapGeometry), viewmodel, ui
    └── mars/                                 # data, model, engine (+ DisconnectManager, SmartBot), ui, viewmodel
```

Root configuration files:
- `firebase-blueprint.json` — Firestore schema covering `onlineRooms/{roomId}` (`actions`, `messages`, `voicePackets`), `users/{userId}` (`matchHistory`, `blockedUsers`, `dailyMissions`, `missionRewards`, `dailyCoinClaims`, `coinTransactions`, `onlineMatchReceipts`, `callPrivacy`, `callExceptions`), `playerProfiles/{profileUid}`, `leaderboard/{profileUid}`, `friendships/{friendshipId}`, `roomInvites/{inviteId}`, and `directCalls/{callId}` (`voicePackets`).
- `firestore.rules` — Zero-trust Firestore security rules validating `gameId`, auth UIDs, action schemas (`CHINATOWN_*`, `RISK_*`, `MARS_*`), and room membership.
- `firestore.test.js` — Node syntax/emulator test suite validating Firestore security rules across Chinatown, Risk, and Terraforming Mars.
- `CONTRIBUTING.md` — Step-by-step developer guide and platform standards checklist for GuildHall.

---

## Building & Testing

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
With local Firestore emulator on port `8085`:
```bash
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Contributing

Want to add a new Card game, Board game, Shooter, or Party game to GuildHall? Read [CONTRIBUTING.md](CONTRIBUTING.md) for the full checklist, architectural rules, and registration steps.
