# Contributing to GuildHall

Welcome! GuildHall is a modular Android tabletop platform hosting 10 games (`Chinatown 1965`, `Risk: Global Conquest`, `Terraforming Mars`, `Dead of Winter`, `Shelem`, `Hokm Royal`, `Hearts`, `Haft Khabis`, `Monopoly Classic`, and `Catan Classic`) built on a shared theme, global player profile, 30 pixel-art avatars, bilingual EN/FA RTL support, Global Trophy Hall, and three standardized play modes.

> **AI Agents & Automated Tooling:** See [`AGENTS.md`](./AGENTS.md) for the canonical, machine-readable architecture rules, quality gates, and skills index (`GEMINI.md`, `CLAUDE.md`, `.agent/skills/`, `.claude/skills/`).

---

## Platform Standards (Required for Every Game — Enforced by CI)

All rules below are automatically verified by `ContributingGuideComplianceTest` in CI on every push and PR:

1. **Same 3 Play Modes**: Every game MUST support all three `GuildPlayMode` options:
   - `NEARBY_LOCAL` (Wi-Fi / Bluetooth via `NearbyConnectionsManager`, scoped by `gameId`)
   - `PASS_AND_PLAY` (single-device hotseat with clear turn hand-off)
   - `ONLINE` (Cloud Firestore via `FirestoreOnlineRepository`, authenticated with Google Sign-In)
2. **Centralized Theme Tokens (Zero Hardcoded Hex Colors)**:
   - Use `GuildHallTheme`, `MaterialTheme.colorScheme`, `MaterialTheme.typography`, and named tokens inside `com.example.core.theme` (`Color.kt`, `MarsColor.kt`, `DowColor.kt`, etc.).
   - **Zero `Color(0x...)` literals** are allowed anywhere outside `app/src/main/java/com/example/core/theme/`.
3. **Zero Cross-Game Imports (Strict Module Isolation)**:
   - Code under `com.example.games.<gameA>.*` MUST NEVER import `com.example.games.<gameB>.*`.
   - Any primitive shared by 2+ games belongs in `com.example.core.*` (for example, `com.example.core.cards` for playing cards, fanned hands, physics throws, and table layout solvers; `com.example.core.multiplayer.DisconnectGraceCore` for 90s disconnect grace).
4. **Global Profile, Avatars & Duplicate Naming**:
   - Read the player's global display name and `avatarId` (`0..29`) from `UserPreferencesStore`.
   - Render player portraits with `PixelAvatarView` (`com.example.core.profile`).
   - Run every lobby roster through `PlayerNameUtils.deduplicateNames(...)` so duplicate names automatically become `Name 1`, `Name 2`, etc.
5. **Bilingual EN / FA (RTL) & Main-Menu-Only Switcher**:
   - Provide both English and Persian strings via `com.example.core.i18n.AppLocalization` or the game's localized string bundle.
   - Keep the language toggle exclusively on `GuildHallHomeScreen` (never place redundant language switchers inside in-game HUDs).
6. **Shared 90-Second Disconnect Grace & Smart Bot Takeover (`DisconnectGraceCore`)**:
   - Provide a deterministic bot engine (`<Game>SmartBotEngine`) and wire disconnect handling through `com.example.core.multiplayer.DisconnectGraceCore` (`RECONNECT_GRACE_MS = 90_000L`) so disconnected players get a 90s reconnect window, transition smoothly to Smart Bot takeover, and reclaim their seat seamlessly upon return.
7. **Shared Orientation, Immersive Fullscreen & Activity Helpers**:
   - Never duplicate `Context.findActivity()` or mutate `activity.requestedOrientation` directly inside `games/`.
   - Always use `com.example.core.ui.findActivity`, `GameOrientationEffect`, `GameImmersiveFullscreenEffect`, or `GameLandscapeImmersiveEffect`.
8. **Edge-to-Edge Dialogs & Accessibility**:
   - Never use raw `AlertDialog(` inside `games/`; use `GuildEdgeToEdgeDialog` (or themed Material 3 `Dialog` with `usePlatformDefaultWidth = false`).
   - Respect `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`, or `Scaffold` insets).
   - Keep all interactive touch targets at least `48.dp` with meaningful `contentDescription` and `Modifier.testTag(...)` labels.
9. **Audio & Haptics**:
   - Trigger feedback through `GuildSoundManager` and `rememberBoardHaptics()` so the global audio and haptics toggles control every game uniformly.
10. **Strict Unified Menu & HUD UI/UX Standard (All 10 Games)**:
    Every game **MUST** present the exact same pre-game lobby and in-game menu structure using `com.example.core.ui.GuildMenuComponents`:
    - **Pre-Game Lobbies (Pass-and-Play & Nearby P2P)**:
      - Wrap the screen in `GuildLobbyScaffold` (`TabletopAtmosphereBackground`, `GuildLobbyHeader`, centered `maxWidth = 620.dp` body, and sticky `GuildLobbyBottomBar` with `BeveledLacquerCtaButton`).
      - **De-Crowd Rule**: Keep the main lobby focused on (1) primary mode/table controls, (2) one compact `GuildLobbySettingsSummaryCard` displaying active rules as gilded pills with a **Customize** trigger, and (3) the player roster / seats.
      - **Match Settings Sheet (Zero Option Removal)**: Place every game-specific option (editions, scenarios, expansions, variants, bot difficulty, preparation stage, and Nearby voice policy) inside `GuildMatchSettingsSheet`, reachable from both `GuildLobbySettingsSummaryCard` and the header settings gear (`onOpenSettings`). **No existing option may ever be removed.**
    - **In-Game Top HUD & Unified Match Menu**:
      - Keep the top HUD concise: Back button, turn/match telemetry, essential live counters (plus optional online Room Chat icon with unread badge), and the standardized `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`).
      - Tapping `GuildTopHudMenuButton` **MUST** open `GuildInGameMenuSheet` with its canonical 4-part layout: (1) Match Status Header, (2) Table Controls, (3) Game Tools (`GuildMenuActionItem` rows), and (4) Leave Table wired to `LeaveTableConfirmDialog` / `HostLeaveOrTerminateDialog`.

---

## Step-by-Step: Adding a New Game

Suppose you are adding a new tabletop or card game under `app/src/main/java/com/example/games/<slug>/`:

### 1. Create the Isolated Game Module
```text
app/src/main/java/com/example/games/<slug>/
├── model/        # @Serializable state, actions, seats
├── engine/       # Pure Kotlin deterministic engine + SmartBotEngine + DisconnectSupport (using DisconnectGraceCore)
├── viewmodel/    # Session ViewModel wired to Nearby, Firestore, and UserPreferencesStore
└── ui/
    ├── screens/  # Lobby screens (GuildLobbyScaffold), MatchWorkspaceScreen (GuildInGameMenuSheet), TutorialScreen
    └── components/
```
If your game is a card game, reuse `com.example.core.cards` (`GuildPlayingCard`, `ShelemFannedHand`, `CardThrowFlightCoordinator`, `CardTrickLayoutSolver`, `OpponentEdgeCardFan`) instead of duplicating card widgets or importing another game.

### 2. Add Game Artwork & Theme Tokens
- Place square icon (`img_<slug>_icon_*.jpg`) and 16:9 banner (`img_<slug>_banner_*.jpg`) in `app/src/main/res/drawable-nodpi/`.
- Add any game-specific palette tokens inside `app/src/main/java/com/example/core/theme/` (never hardcode `Color(0x...)` inside `games/`).

### 3. Register the Game in `GameCatalog.kt`
Open `app/src/main/java/com/example/core/registry/GameCatalog.kt` and add a `GameDescriptor` with bilingual EN/FA titles, subtitles, badges, and all 3 `GuildPlayMode` entries. `GameCatalog.nonEmptyCategories()` reveals new categories automatically.

### 4. Wire Navigation Routes via Modular `com.example.navigation`
1. Add route constants in `GuildHallRoutes` (`MainActivity.kt`).
2. Add your game's `composable(...)` routes in a modular `NavGraphBuilder` file under `app/src/main/java/com/example/navigation/` using `GuildHallNavContext` (`exitGameToHub`, `terminateHostGameToHub`, `leaveGameKeepOpenToHub`).
3. Wire launcher dispatch & ViewModel lifecycle sync in `MainActivity.kt`.

### 5. Register Game-Tagged Achievements
Add `AchievementId` entries, `AchievementSpec` items, and an evaluator method in `app/src/main/java/com/example/core/achievements/AchievementTracker.kt`.

### 6. Update Firestore Schema, Security Rules & Tests
1. Add the new `gameId` to `isValidGameId(gameId)` in `/firestore.rules`.
2. Update `/firebase-blueprint.json` and add rules test cases in `/firestore.test.js`:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```

### 7. Add Engine, Compliance & Robolectric Tests
- Add deterministic engine tests (full match, tie-breakers, name dedup, 90s disconnect grace + bot takeover + human reclaim, achievements).
- Add your game's lobby/workspace/HUD paths to `ContributingGuideComplianceTest.kt`.
- Pin Robolectric tests to `@Config(sdk = [36])` (never SDK 37).

Run the verification suite before opening a PR:
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## Code Style & Policy Reminders

- **DRY & KISS**: Extract shared logic into `core/` once used by 2+ games; keep files focused and ideally under 500 lines.
- **No hardcoded colors** outside `core/theme/`; **no raw `AlertDialog(`** inside `games/`.
- **Never commit secrets or `local.properties`**, and never modify `debug.keystore*` or Gradle `signingConfigs`.
- **Google Play compliance**: Never request broad storage permissions (use Android Photo Picker), and keep cloud authentication strictly on Google Sign-In via Jetpack Credential Manager.
