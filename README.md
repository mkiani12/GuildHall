# GuildHall (تالار صنف)

**GuildHall** is a modular, vintage-lacquer Android multiplayer game bundle built with Kotlin, Jetpack Compose, Material 3, Google Nearby Connections, and Firebase Firestore.

Inspired by social game halls like Plato, GuildHall gives every game in the bundle a unified player identity, consistent tactile aesthetic, bilingual English/Persian (RTL) experience, and three standardized ways to play together.

---

## Core Platform Highlights

- **Curated Categories with Auto-Hide**: Four built-in categories — **Board Games**, **Cards**, **Shooter**, and **Others** — each with its own custom emblem. Empty categories are automatically hidden from the Home Hub via `GameCatalog.nonEmptyCategories()` until a game is registered in them.
- **Universal 3 Play Modes**: Every game launched from GuildHall supports:
  1. **Local Wi-Fi & Bluetooth (Nearby Connections)** — host or join nearby tables without internet.
  2. **Pass-and-Play (Single Device)** — hotseat play with privacy hand-off and configurable seats.
  3. **Live Online Rooms (Firebase Firestore)** — Google Sign-In authenticated rooms with 6-character invite codes, real-time state sync, game-tagged room lists, and a persistent Career Ledger.
- **Global Identity & 30 Pixel-Art Avatars**: One display name and a 32×32 procedural pixel-art avatar portrait shared across every game, lobby, scoreboard, and online room. Duplicate player names in any lobby automatically receive sequential numbers (`Ali 1`, `Ali 2`) via `PlayerNameUtils`.
- **Unified GuildHall Aesthetic**: Warm lacquer vermilion, imperial jade, forged brass gold, aged parchment, and deep mahogany typography (`Playfair Display`, `Plus Jakarta Sans`, `JetBrains Mono`, and `Vazirmatn` for Persian RTL).
- **Global Trophy Hall**: Aggregated career stats across the entire bundle with per-game filter chips and game-tagged achievement medallions.
- **Smart Bot Replacement**: Mid-match disconnect resilience — when a player drops, a game-specific smart bot can step in seamlessly until the human reconnects.
- **Bilingual EN / FA (RTL) & Audio/Haptics**: Main-menu locale switcher, synthesized sound effects (`GuildSoundManager`), and tactile haptics (`BoardHaptics`), all respecting edge-to-edge system insets.

---

## Included Games

| Game | Category | Players | Modes | Highlights |
| :--- | :--- | :--- | :--- | :--- |
| **Chinatown 1965** (`chinatown_1965`) | Board Games | 3–5 | Nearby, Pass-and-Play, Online | 85-lot Mott Street map across 6 blocks, 90 shop tiles, atomic cash/lot/shop trading, interactive tutorial, rules aid, and active-trading Smart Bot |
| **Dead of Winter** (`dead_of_winter`) | Board Games | 2–5 | Nearby, Pass-and-Play, Online | Semi-cooperative colony survival with 74 survivors, 22 story scenarios, 30 crises, 60 crossroads, hidden betrayer, exposure dice, Raxxon/Improvements/Bandits modules, Warring Colonies content, Lone Wolf, zoomable physical-style board, statistics, and cooperative/betrayer bots. |

---

## Repository Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                    # GuildHall entry point & Navigation Compose router
├── core/                              # Shared platform services used by ALL games
│   ├── registry/
│   │   └── GameCatalog.kt             # GameCategory, GuildPlayMode, GameDescriptor, auto-hide registry
│   ├── theme/
│   │   ├── Color.kt                   # Global lacquer, jade, gold, parchment palette
│   │   ├── Type.kt                    # Playfair Display, Plus Jakarta Sans, JetBrains Mono, Vazirmatn
│   │   └── Theme.kt                   # GuildHallTheme (and ChinatownTheme alias)
│   ├── profile/
│   │   ├── UserPreferencesStore.kt    # DataStore for global name, avatarId, locale, sound, trophies
│   │   ├── PlayerNameUtils.kt         # Global duplicate-name sequential numbering
│   │   ├── PixelAvatarArtwork.kt      # 30 procedural 32x32 pixel-art avatars
│   │   └── PixelAvatarView.kt         # Composable avatar renderer & picker sheet
│   ├── i18n/
│   │   └── AppLocalization.kt         # Bilingual EN / FA string registry & RTL layout helper
│   ├── audio/
│   │   ├── GuildSoundManager.kt       # Shared procedural sound effects engine
│   │   └── BoardHaptics.kt            # Shared tactile feedback helpers
│   ├── achievements/
│   │   ├── AchievementTracker.kt      # Game-tagged AchievementSpec & LocalAchievementState
│   │   └── AchievementComponents.kt   # Global Trophy Hall sheet with game filter chips & banners
│   └── multiplayer/
│       ├── nearby/
│       │   └── NearbyConnectionsManager.kt  # Game-scoped Wi-Fi & Bluetooth Nearby transport
│       └── firebase/
│           ├── GoogleAuthHelper.kt          # Credential Manager Google Sign-In
│           ├── FirestoreOnlineRepository.kt # Game-tagged onlineRooms & matchHistory repository
│           └── FirestoreErrorHandler.kt     # User-friendly Firestore error mapping
├── hub/                               # Bundle-level screens
│   ├── GuildHallHomeScreen.kt         # Main Hub: Hero, Profile Card, Trophy/Lounge, Category Shelves
│   ├── GameLauncherScreen.kt          # Per-game launcher: banner, rules/tutorial, 3 play modes
│   └── OnlineLoungeScreen.kt          # Game-tagged Online Rooms, Room Creation & Career Ledger
└── games/                             # Self-contained game modules
    ├── deadofwinter/
    │   ├── model/                     # DowModels.kt (state, actions, cards)
    │   ├── data/                      # survivors, items, stories, crises, crossroads, board
    │   ├── engine/                    # DowEngine, DowBotAi, DowStateCodec
    │   ├── viewmodel/                 # DowSessionViewModel (hotseat/Nearby/online)
    │   └── ui/                        # board, HUD, dialogs, lobbies, tutorial, archive
    └── chinatown/
        ├── model/                     # ChinatownModels.kt
        ├── engine/                    # ChinatownBoardLayout, ChinatownEngine, ChinatownSmartBotEngine
        ├── viewmodel/                 # GameSessionViewModel.kt
        └── ui/
            ├── screens/               # ChinatownLobbyScreens, MatchWorkspaceScreen, InteractiveTutorialScreen
            └── components/            # Board canvas, Trade Desk, Phase Action Bar, Victory Overlay, etc.
```

Root configuration files:
- `firebase-blueprint.json` — Firestore data schema (`onlineRooms`, `users/{uid}/matchHistory`, `users/{uid}/profile`).
- `firestore.rules` — Zero-trust Firestore security rules validating `gameId`, auth, and room membership.
- `firestore.test.js` — Node test suite validating Firestore security rules against the local emulator.
- `CONTRIBUTING.md` — Step-by-step developer guide for adding new games to GuildHall.

---

## Building & Testing

### Build Debug APK
```bash
gradle :app:assembleDebug
```

### Run Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```

### Run Firestore Security Rules Tests
Start the local Firestore emulator on port `8085` and run the Node test suite:
```bash
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Contributing

Want to add a new Card game, Board game, Shooter, or Party game to GuildHall? Read [CONTRIBUTING.md](CONTRIBUTING.md) for the full checklist, architectural rules, and registration steps.
