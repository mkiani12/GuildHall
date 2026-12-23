# AGENTS.md — GuildHall Canonical Engineering & AI Agent Governance

This document is the **single source of truth** for all AI coding agents (Antigravity, Gemini, Claude Code, Codex, Cursor, Copilot) and human contributors working on **GuildHall**. Structural, theming, dialog, orientation, card-kit, and disconnect-core invariants below are automatically enforced by `ContributingGuideComplianceTest` and `.github/workflows/android-ci.yml`; broader UX, security, and Play Policy standards are verified via unit/Robolectric tests, Firestore emulator rules tests, and code review.

---

## 1. Repository Architecture & Strict Module Boundaries

GuildHall is a Kotlin + Jetpack Compose (Material 3) Android tabletop platform hosting 12 games:
`catan`, `chinatown`, `deadofwinter`, `haftkhabis`, `hearts`, `hokm`, `mars`, `monopoly`, `powergrid`, `risk`, `shelem`, `wingspan`.

```text
app/src/main/java/com/example/
├── MainActivity.kt               # App shell, ViewModel lifecycle sync, NavHost root
├── navigation/                   # Modular per-game NavGraphBuilder files + GuildHallNavContext
├── hub/                          # Home hub, GameLauncher, OnlineLounge, Profile, Settings, Chat
├── core/
│   ├── theme/                    # ALL Color(0x...) tokens, Typography, Shapes, GuildHallTheme
│   ├── ui/                       # GuildMenuComponents, GuildEdgeToEdgeDialog, ImmersiveFullscreenEffect, BoardHaptics
│   ├── cards/                    # Shared playing-card primitives, fanned hand, 120Hz throw engine, layout solvers
│   ├── multiplayer/              # DisconnectGraceCore, NearbyConnectionsManager, FirestoreOnlineRepository
│   ├── registry/                 # GameCatalog (12 games, categories, 3 modes)
│   ├── achievements/             # Global Trophy Hall & per-game evaluators
│   ├── i18n/                     # Bilingual EN/FA (RTL) localization
│   ├── profile/                  # Global player profile, 30 pixel avatars, PlayerNameUtils
│   ├── audio/                    # GuildSoundManager & haptics CompositionLocals
│   ├── missions/                 # Daily missions & celebration overlay
│   ├── preparation/              # Turn-order & color-pick preparation stage
│   └── voice/                    # Walkie-talkie & friend voice call controller
└── games/<slug>/
    ├── model/                    # @Serializable immutable state, actions, seats
    ├── engine/                   # Pure Kotlin deterministic engine + SmartBotEngine + DisconnectSupport
    ├── viewmodel/                # Session ViewModel wired to Nearby, Firestore, and local persistence
    └── ui/
        ├── screens/              # Lobby screens, MatchWorkspaceScreen, TutorialScreen
        └── components/           # Game-specific canvas, HUD, drawers, overlays
```

### Non-Negotiable Architecture Rules (DRY & KISS)
1. **Zero Cross-Game Imports**: A file under `games/<gameA>/` MUST NEVER import `com.example.games.<gameB>.*`. If a model, component, physics engine, or solver is shared by 2+ games, promote it to `com.example.core.*`.
2. **Modular Navigation**: Never add large inline `composable(...)` blocks directly to `MainActivity.kt`. Register per-game routes in `app/src/main/java/com/example/navigation/` using `GuildHallNavContext` (`exitGameToHub`, `terminateHostGameToHub`, `leaveGameKeepOpenToHub`).
3. **File Size & Clarity (KISS)**: Keep source files focused, modular, and ideally under 500 lines. Prefer pure, deterministic engine functions over stateful ViewModel logic.
4. **No Regressions**: Never break existing serialized Firestore/Moshi/JSON payloads, route names, `testTag` identifiers, or gameplay options ("Zero Option Removal").

---

## 2. Hard UI, Theme & UX Contracts

> **Enforcement legend**: Items marked **[CI-Enforced]** fail `ContributingGuideComplianceTest` automatically. Items marked **[Review & Test Standard]** are verified during PR review and Robolectric/emulator test suites.

1. **Zero Hardcoded Hex Colors Outside `core/theme/` [CI-Enforced]**:
   - **NEVER** write `Color(0x...)` anywhere outside `app/src/main/java/com/example/core/theme/`.
   - Always use `MaterialTheme.colorScheme` or named palette tokens in `core/theme/` (`Color.kt`, `MarsColor.kt`, `DowColor.kt`, etc.).
2. **Zero Raw `AlertDialog(` in `games/` [CI-Enforced]**:
   - **NEVER** use raw Material `AlertDialog(` inside `app/src/main/java/com/example/games/`.
   - Always use `GuildEdgeToEdgeDialog` (from `com.example.core.ui`) or themed Material 3 `Dialog` with `usePlatformDefaultWidth = false`.
3. **Unified Lobby & In-Game Menu Kit (`com.example.core.ui.GuildMenuComponents`) [CI-Enforced]**:
   - Every game's Pass-and-Play and Nearby lobbies MUST use `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, and `GuildMatchSettingsSheet`.
   - Every game's Match Workspace MUST mount `GuildTopHudMenuButton` (preserving canonical `testTag = "guild_match_menu_btn"`) and `GuildInGameMenuSheet`.
   - Every game's exit flow MUST use `LeaveTableConfirmDialog` and `HostLeaveOrTerminateDialog`.
4. **Shared Orientation, Fullscreen & Activity Helpers (`com.example.core.ui.ImmersiveFullscreenEffect`) [CI-Enforced]**:
   - **NEVER** duplicate `fun Context.find*Activity()` outside `core/ui/ImmersiveFullscreenEffect.kt`.
   - **NEVER** mutate `activity.requestedOrientation = ...` directly inside `games/`. Always use `GameOrientationEffect`, `GameImmersiveFullscreenEffect`, or `GameLandscapeImmersiveEffect`.
5. **Shared Card Primitives (`com.example.core.cards`) [CI-Enforced]**:
   - All card games (`shelem`, `hokm`, `hearts`, `haftkhabis`, and future card games) MUST use `com.example.core.cards` for card models, cosmetics, fanned hands, 120Hz physics throws (`CardThrowFlightCoordinator`), trick layout solvers, and opponent edge fans.
6. **Bilingual EN / FA (RTL) & Accessibility [Review & Test Standard]**:
   - Every user-facing string MUST support both English and Persian (RTL).
   - Keep the 1-tap language switcher on `GuildHallHomeScreen` (plus Settings) and never inside in-game HUDs.
   - Enforce minimum `48.dp` touch targets on all interactive controls, non-null `contentDescription` on meaningful icons/images, `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`), and `snake_case` `Modifier.testTag(...)` on primary actions.
   - Trigger audio/haptics exclusively via `LocalSoundManager` / `GuildSoundManager` and `rememberBoardHaptics()`.

---

## 3. Multiplayer, Bots & Data Contracts

1. **All 3 Play Modes**: Every game MUST support `GuildPlayMode.NEARBY_LOCAL`, `GuildPlayMode.PASS_AND_PLAY`, and `GuildPlayMode.ONLINE`.
2. **Shared 90-Second Disconnect Grace (`DisconnectGraceCore`)**:
   - All games MUST delegate disconnect grace timing (`RECONNECT_GRACE_MS = 90_000L`), timeout expiration, and reconnect cleanup to `com.example.core.multiplayer.DisconnectGraceCore`.
   - Disconnected human seats get a 90s grace window, transition to `<Game>SmartBotEngine` takeover upon expiry, and seamlessly return control to the human upon reconnect.
3. **Roster Deduplication**: Always pass lobby rosters through `PlayerNameUtils.deduplicateNames(...)` (`"Ali"`, `"ali"` -> `"Ali 1"`, `"ali 2"`).
4. **Firestore & Auth**:
   - Authenticate cloud users exclusively with Google Sign-In via Jetpack `CredentialManager` (anonymous auth is forbidden).
   - When adding a game, update `isValidGameId(gameId)` in `/firestore.rules`, `/firebase-blueprint.json`, and `/firestore.test.js`.

---

## 4. Verification Commands & Testing Rules

Before finishing ANY code change, run these commands in order:

```bash
# 1. Fast architectural & compliance gate (must pass with zero failures)
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# 2. Full unit & Robolectric test suite across all 12 games
./gradlew :app:testDebugUnitTest

# 3. Debug APK compilation check
./gradlew :app:assembleDebug
```

- **Robolectric SDK Pin**: Always annotate Robolectric tests with `@Config(sdk = [36])` (never SDK 37).
- **No Emulator / ADB**: Never write `androidTest/` Espresso tests or run `adb` commands.
- **No `./gradlew clean`**: Avoid running `clean` unless explicitly instructed.

---

## 5. Forbidden Actions

- NEVER modify `debug.keystore`, `debug.keystore.base64`, or `signingConfigs` in `app/build.gradle.kts`.
- NEVER create or edit `local.properties` or commit API keys/secrets in source code.
- NEVER remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`.
- NEVER request broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`); use Android Photo Picker (`PickVisualMedia`).
- NEVER add dead-end UI controls, hardcoded mock AI responses, or unverified third-party libraries.
- NEVER bump the app version (`versionName` / `versionCode`), create or push version tags (`v*`), or publish a new GitHub release unless the user explicitly instructs a release in that request. Code fixes and features go to `main` without versioning by default.

---

## 6. Agent Skills Index

Specialized step-by-step workflows are maintained in parallel for Antigravity (`.agent/skills/`) and Claude Code (`.claude/skills/`):

| Skill | Purpose |
| :--- | :--- |
| `guildhall-new-game` | End-to-end checklist for adding a new game module cleanly across all layers |
| `guildhall-ui-theme-kit` | Enforcing centralized `core/theme/` tokens, `GuildMenuComponents`, `GuildEdgeToEdgeDialog`, orientation kit, EN/FA RTL, and 48dp accessibility |
| `guildhall-multiplayer-bots` | Wiring 3 play modes, `DisconnectGraceCore`, `PlayerNameUtils`, `SmartBotEngine`, and Firestore security rules |
| `guildhall-code-quality-gates` | Running DRY/KISS audits, `ContributingGuideComplianceTest`, full Robolectric suite, and CI gates |
