# Contributing to GuildHall

Welcome! GuildHall is designed so new games can plug into the bundle cleanly while inheriting the shared theme, global player profile, 30 pixel-art avatars, bilingual EN/FA support, Global Trophy Hall, and three standardized play modes.

This guide walks through the architecture rules and exact steps required to add a new game.

---

## Platform Standards (Required for Every Game)

Before writing a new game module, make sure your design follows every GuildHall contract:

1. **Same 3 Play Modes**: Every game MUST support all three `GuildPlayMode` options:
   - `NEARBY_LOCAL` (Wi-Fi / Bluetooth via `NearbyConnectionsManager`, scoped by `gameId`)
   - `PASS_AND_PLAY` (single-device hotseat with clear turn hand-off)
   - `ONLINE` (Cloud Firestore via `FirestoreOnlineRepository`, authenticated with Google Sign-In)
2. **Global Theme**: Use `GuildHallTheme` and `MaterialTheme.colorScheme` / `MaterialTheme.typography` from `com.example.core.theme`. Do not create a separate theme or hardcode unrelated brand palettes.
3. **Global Profile, Avatars & Duplicate Naming**:
   - Read the player's global display name and `avatarId` (`0..29`) from `UserPreferencesStore`.
   - Render player portraits with `PixelAvatarView` (`com.example.core.profile`).
   - Run every lobby roster through `PlayerNameUtils.deduplicateNames(...)` so duplicate names automatically become `Name 1`, `Name 2`, etc.
4. **Bilingual EN / FA (RTL) & Main-Menu-Only Switcher**:
   - Add both English and Persian strings to `com.example.core.i18n.AppLocalization`.
   - Keep the language toggle exclusively on `GuildHallHomeScreen` (do not place redundant language switchers inside in-game HUDs).
5. **Smart Bot Replacement**:
   - Provide a deterministic bot engine (`<Game>SmartBotEngine`) capable of taking over for disconnected or departed players and handing control back seamlessly if they return.
6. **Edge-to-Edge & Accessibility**:
   - Respect `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`, or `Scaffold` content insets).
   - Keep all interactive touch targets at least `48.dp` with meaningful `contentDescription` and `Modifier.testTag(...)` labels.
7. **Audio & Haptics**:
   - Trigger feedback through `GuildSoundManager` and `BoardHaptics` so the user's global sound toggle controls every game uniformly.
8. **Strict Unified Menu & HUD UI/UX Standard (All 4 Games)**:
   Every game (`Chinatown`, `Risk`, `Terraforming Mars`, `Dead of Winter`, and any future game) **MUST** present the exact same pre-game lobby and in-game menu structure using the shared GuildHall Menu UI Kit in `com.example.core.ui.GuildMenuComponents`:
   - **Pre-Game Lobbies (Pass-and-Play & Nearby P2P)**:
     - Wrap the screen in `GuildLobbyScaffold` (which provides `TabletopAtmosphereBackground`, `GuildLobbyHeader`, centered `maxWidth = 620.dp` body, and sticky `GuildLobbyBottomBar` with `BeveledLacquerCtaButton`).
     - **De-Crowd Rule**: Never render long inline walls of rules toggles, expansion chips, variant pickers, AI difficulty selectors, or voice policy switches directly on the main lobby screen. Keep the main lobby focused on:
       1. Primary mode/table controls (e.g., Solo vs Multi or Host/Scan for Nearby),
       2. One compact `GuildLobbySettingsSummaryCard` displaying active rules as gilded pills with a **Customize** trigger, and
       3. The player roster / seats.
     - **Match Settings Sheet (Zero Option Removal)**: Place **every** game-specific option (editions, scenarios, expansions, variants, bot difficulty, preparation stage, and Nearby voice policy) inside `GuildMatchSettingsSheet`, reachable from both `GuildLobbySettingsSummaryCard` and the header settings gear (`onOpenSettings`). **No existing option may ever be removed**—only organized cleanly inside `GuildMatchSettingsSheet`.
   - **In-Game Top HUD & Unified Match Menu**:
     - Keep the top HUD concise: Back button, turn/match telemetry, at most 1–2 essential live game counters (plus optional online Room Chat icon with unread badge), and the standardized `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`).
     - Tapping `GuildTopHudMenuButton` **MUST** open `GuildInGameMenuSheet` with the canonical 4-part layout:
       1. **Match Status Header** (game title, round/year/generation badge, play mode badge, close button),
       2. **Table Controls** (Sound & Haptics toggle, Rules Reference, and Online Room Chat when applicable),
       3. **Game Tools** (`GuildMenuActionItem` rows preserving 100% of game-specific overlays, decks, logs, panels, and toggles), and
       4. **Leave Table** action wired to the shared leave/host-terminate confirmation dialog.
   - **Visual & Accessibility Consistency**:
     - Zero hardcoded hex colors (`Color(0x...)`) in Composables; always use `MaterialTheme.colorScheme` and shared GuildHall theme tokens.
     - Minimum `48.dp` touch targets, `statusBarsPadding()` / `navigationBarsPadding()`, full EN/FA bilingual parity, and deterministic `Modifier.testTag(...)` on primary controls.

---

## Step-by-Step: Adding a New Game

Suppose you are adding a card game with `gameId = "hokm_classic"` under `GameCategory.CARDS`.

### 1. Create the Game Module Directory
Keep all game-specific code isolated under `app/src/main/java/com/example/games/<slug>/`:

```text
app/src/main/java/com/example/games/hokm/
├── model/        # @Serializable state, actions, seats
├── engine/       # Pure Kotlin deterministic engine + SmartBotEngine
├── viewmodel/    # Session ViewModel wired to Nearby, Firestore, and UserPreferencesStore
└── ui/
    ├── screens/  # Lobby screens, MatchWorkspaceScreen, optional TutorialScreen
    └── components/
```

### 2. Add Game Artwork Assets
Place a square game icon and wide banner image in `app/src/main/res/drawable-nodpi/` using the vintage gilded-lacquer GuildHall style:
- `img_hokm_icon_<id>.jpg` (1:1 square icon displayed in category cards & launcher)
- `img_hokm_banner_<id>.jpg` (16:9 hero banner displayed in `GameLauncherScreen`)

### 3. Register the Game in `GameCatalog.kt`
Open `app/src/main/java/com/example/core/registry/GameCatalog.kt` and add a `GameDescriptor` entry to `GameCatalog.allGames`:

```kotlin
const val HOKM_ID = "hokm_classic"

GameDescriptor(
    gameId = HOKM_ID,
    category = GameCategory.CARDS,
    titleEn = "Hokm Royal",
    titleFa = "حکم سلطنتی",
    subtitleEn = "Classic four-player trump trick-taking parlor deck.",
    subtitleFa = "بازی کارتی چهارنفره کلاسیک با حکم و برگ‌برنده.",
    badgeEn = "PARLOR DECK · 4P",
    badgeFa = "بازی کارتی · ۴ نفره",
    iconRes = R.drawable.img_hokm_icon_...,
    bannerRes = R.drawable.img_hokm_banner_...,
    minPlayers = 4,
    maxPlayers = 4,
    estimatedMinutes = 15,
    supportedModes = listOf(
        GuildPlayMode.NEARBY_LOCAL,
        GuildPlayMode.PASS_AND_PLAY,
        GuildPlayMode.ONLINE,
    ),
    hasInteractiveTutorial = true,
    hasRulesAid = true,
)
```

> **Automatic Category Visibility**: As soon as a `GameDescriptor` is added under `GameCategory.CARDS`, `GameCatalog.nonEmptyCategories()` automatically reveals the **Cards** shelf (complete with its custom emblem) on `GuildHallHomeScreen`. Categories with zero games remain hidden automatically.

### 4. Wire Navigation Routes in `MainActivity.kt`
In `app/src/main/java/com/example/MainActivity.kt`:
- Dispatch the launcher's 3 play-mode callbacks (`onLaunchNearby`, `onLaunchPassAndPlay`, `onLaunchOnline`) for your `gameId`.
- Register your game's Lobby, Match Workspace, Rules, and Tutorial composables in the `NavHost`.

### 5. Register Game-Tagged Achievements
In `app/src/main/java/com/example/core/achievements/AchievementTracker.kt`:
- Add new `AchievementId` entries and `AchievementSpec` items with `gameId = GameCatalog.HOKM_ID`.
- They will automatically appear in the **Global Trophy Hall** with a dedicated game filter chip and badge tag.

### 6. Update Firestore Schema, Security Rules & Tests
Online rooms and Career Ledger entries validate `gameId` server-side in Firestore:
1. Update `isValidGameId(gameId)` in `/firestore.rules` to include your new `gameId`.
2. Update the schema notes in `/firebase-blueprint.json`.
3. Add positive & negative rules test cases in `/firestore.test.js` and verify them against the emulator:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```

### 7. Add Unit & Engine Tests
Add deterministic tests under `app/src/test/java/com/example/` covering:
- Full round/match progression and win/tie-breaker logic.
- Duplicate name deduplication via `PlayerNameUtils`.
- Smart Bot takeover & human restoration.
- Achievement evaluation.

Run the full verification suite before opening a PR:
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

---

## Code Style & Policy Reminders

- **No hardcoded colors** in Composables; always reference `MaterialTheme.colorScheme` or tokens in `core/theme/Color.kt`.
- **Keep files focused & modular** (aim for under 500 lines per file).
- **Never commit secrets or `local.properties`**, and never modify `debug.keystore*` or Gradle `signingConfigs`.
- **Google Play compliance**: Do not request broad storage permissions (use Android Photo Picker if media selection is ever needed), and keep authentication strictly on Google Sign-In via Jetpack Credential Manager.
