# AGENTS.md — GuildHall Canonical Engineering & AI Agent Governance

This document is the **single source of truth** for all AI coding agents (Antigravity, Gemini, Claude Code, Codex, Cursor, Copilot) and human contributors working on **GuildHall**. Items marked **[CI-Enforced]** below fail `ContributingGuideComplianceTest` and `.github/workflows/android-ci.yml` automatically; items marked **[Review & Test Standard]** are verified via unit/Robolectric tests, Firestore Rules Emulator tests, and code review.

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
│   ├── theme/                    # ALL Color(0x...) tokens (<Game>Palette.kt), Typography, Shapes, GuildHallTheme
│   ├── ui/                       # GuildMenuComponents, GuildEdgeToEdgeDialog, ImmersiveFullscreenEffect, AsyncDrawableImage
│   ├── cards/                    # Shared playing-card primitives, fanned hand, 120Hz throw engine, layout solvers
│   ├── multiplayer/              # DisconnectGraceCore, NearbyConnectionsManager, FirestoreOnlineRepository
│   ├── registry/                 # GameCatalog (12 games, categories, 3 modes)
│   ├── achievements/             # Global Trophy Hall & per-game evaluators
│   ├── i18n/                     # Bilingual EN/FA (RTL) localization
│   ├── profile/                  # Global player profile, 30 pixel avatars, PlayerNameUtils
│   ├── audio/                    # GuildSoundManager, BoardHaptics & haptics CompositionLocals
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
1. **Zero Cross-Game Imports [CI-Enforced]**: A file under `games/<gameA>/` MUST NEVER import `com.example.games.<gameB>.*`. If a model, component, physics engine, or solver is shared by 2+ games, promote it to `com.example.core.*`.
2. **Modular Navigation [CI-Enforced]**: Never add large inline `composable(...)` blocks directly to `MainActivity.kt`. Register per-game routes in `app/src/main/java/com/example/navigation/` using `GuildHallNavContext` (`exitGameToHub`, `terminateHostGameToHub`, `leaveGameKeepOpenToHub`).
3. **File Size & Clarity (KISS) [Review & Test Standard]**: Keep source files focused, modular, and ideally under 500 lines. Prefer pure, deterministic engine functions over stateful ViewModel logic.
4. **No Regressions [Review & Test Standard]**: Never break existing serialized Firestore/Moshi/JSON payloads, route names, `testTag` identifiers, or gameplay options ("Zero Option Removal").

---

## 2. Hard UI, Theme & UX Contracts

> **Enforcement legend**: Items marked **[CI-Enforced]** fail `ContributingGuideComplianceTest` automatically. Items marked **[Review & Test Standard]** are verified during PR review and Robolectric/emulator test suites.

1. **Zero Hardcoded Hex Colors Outside `core/theme/` [CI-Enforced]**:
   - **NEVER** write `Color(0x...)` anywhere outside `app/src/main/java/com/example/core/theme/`.
   - Always use `MaterialTheme.colorScheme` or named palette tokens in `core/theme/` (`Color.kt` and `<Game>Palette.kt` such as `MarsPalette.kt`, `DeadOfWinterPalette.kt`, `PowerGridPalette.kt`, etc.).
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
   - All card games (`shelem`, `hokm`, `hearts`, `haftkhabis`, and future card games) MUST import and use `com.example.core.cards` for card models, cosmetics, fanned hands, 120Hz physics throws (`CardThrowFlightCoordinator`), trick layout solvers, and opponent edge fans.
6. **Bilingual EN / FA (RTL) & Accessibility [Review & Test Standard]**:
   - Every user-facing string MUST support both English and Persian (RTL).
   - Keep the **1-tap language switcher on `GuildHallHomeScreen`** and the **full language selector in `GuildHallSettingsScreen`**—never inside in-game HUDs.
   - Enforce minimum `48.dp` touch targets on all interactive controls, non-null `contentDescription` on meaningful icons/images, `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`), and `snake_case` `Modifier.testTag(...)` on primary actions.
   - Trigger audio/haptics exclusively via `LocalSoundManager` / `GuildSoundManager` and `rememberBoardHaptics()` (`core/audio/BoardHaptics.kt`).

---

## 3. Multiplayer, Bots, Security & Locked Rules Contracts

1. **All 3 Play Modes [CI-Enforced]**: Every game MUST support `GuildPlayMode.NEARBY_LOCAL`, `GuildPlayMode.PASS_AND_PLAY`, and `GuildPlayMode.ONLINE`.
2. **Shared 90-Second Disconnect Grace (`DisconnectGraceCore`) [CI-Enforced]**:
   - All 12 games MUST delegate disconnect grace timing (`DisconnectGraceCore.RECONNECT_GRACE_MS = 90_000L`), timeout expiration, and reconnect cleanup to `com.example.core.multiplayer.DisconnectGraceCore`, with **zero raw `90_000L`/`90000L` literals** inside `games/`.
   - Disconnected human seats get a 90s grace window, transition to `<Game>SmartBotEngine` takeover upon expiry, and seamlessly return control to the human upon reconnect.
3. **Network Trust Boundary [Review & Test Standard]**:
   - Strip `onlineUid` from Nearby roster/preparation wire payloads.
   - Never leak raw `sessionToken` on the wire; keep Nearby authentication channel-bound (UKEY2/ECDH) with constant-time token checks.
   - Bind remote action actor identity strictly to the authenticated endpoint or `senderUid`.
4. **Roster Deduplication [CI-Enforced]**: Always pass lobby rosters through `PlayerNameUtils.deduplicateNames(...)` (`"Ali"`, `"ali"` -> `"Ali 1"`, `"ali 2"`).
5. **Firestore & Auth [Review & Test Standard]**:
   - Authenticate cloud users exclusively with Google Sign-In via Jetpack `CredentialManager` (anonymous auth is strictly forbidden).
   - When adding a game or mission template, update `isValidGameId`, `isValidMissionGameId`, `maxPlayersForGame`, `isAllowedExtendedGameMap`, and `isCanonicalMissionSlotMeta` in `/firestore.rules`, `/firebase-blueprint.json`, `/firestore.test.js`, and `DailyMissionCatalog.kt` (3-way parity is verified by `ReviewAuditRegressionTest`).

### Locked Rules & Official Rule Sources
Every intentional rule interpretation or house-rule exception MUST be locked by deterministic engine tests:

| Game | Locked Rule / Interpretation | Reference / Locking Test |
| :--- | :--- | :--- |
| **Hokm** | Failed Baam (7-trick call) awards 2 points to defenders (house rule) | `HokmEngineTest` |
| **Catan** | Victory checks occur strictly on the active player's turn (official rule; off-turn longest-road shifts wait for that player's turn) | `CatanEngineTest` |
| **Power Grid** | Active regions `3/3/4/5/5` (compact 20-city maps expand to preserve 17-city trigger); Step 2 `10/7/7/6/5`; Japan 2-network bridging requires `startNewNetwork=true` (+15 base); Step 3 logs EN/FA `STEP` tone on all transitions; Fabled effects gated strictly by `PowerGridModule.FABLED in modules` | `PowerGridEngineTest`, `PowerGridUiTest`, `ReviewAuditRegressionTest` |
| **Wingspan** | `LayEggs` honors brown-power activation order and nest egg capacity caps | `WingspanEngineTest` |
| **Dead of Winter** | `HEAL_WOUND` & `REMOVE_DESPAIR` items target any of the active player's living afflicted survivors (rejected before consumption if none afflicted); Crossroads `REMOVE_DESPAIR` on `welcome_home` (Colony) & `dying_wish` (trigger location) enforce strict location match (no effect if none afflicted there) | `DowItemActionSheetTest`, `ReviewAuditRegressionTest` |
| **Monopoly** | 2P `PayEach` bankruptcy transfers estate & jail cards to sole creditor; multi-creditor `PayEach` liquidates pro-rata and returns jail cards to origin decks; all non-rent fees (including voluntary & 3rd-turn jail bail) emit `FEE_SETTLEMENT` without inflating `rentCollected` | `MonopolyEngineTest` |

---

## 4. Canonical Verification Commands & Testing Rules

Before finishing ANY code change, run these commands in order (single canonical verification block shared across all governance files and skills):

```bash
# 1. Fail-fast architectural & compliance gate (matches CI)
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# 2. Full JVM & Robolectric test suite across all 12 games (includes ReviewAuditRegressionTest & VerifiedReviewFixesTest)
./gradlew :app:testDebugUnitTest

# 3. Debug APK compilation check
./gradlew :app:assembleDebug

# 4. Release Android Lint check (CI-blocking)
./gradlew :app:lintRelease
```

When modifying `/firestore.rules`, `/firestore.test.js`, `/firebase-blueprint.json`, or `DailyMissionCatalog.kt`, also run the self-contained Firestore Rules Emulator harness (matches CI and keeps the repo root free of `node_modules`):

```bash
node --check firestore.test.js
mkdir -p /tmp/firestore-test-deps
npm --prefix /tmp/firestore-test-deps install --no-save --no-audit --no-fund \
  @firebase/rules-unit-testing@5.0.1 firebase@12.0.0 firebase-tools@15.38.1
NODE_PATH=/tmp/firestore-test-deps/node_modules \
  /tmp/firestore-test-deps/node_modules/.bin/firebase emulators:exec \
  --only firestore --project demo-no-project "node --test firestore.test.js"
```

### Testing & Determinism Standards
- **Robolectric SDK Pin [CI-Enforced]**: Every Robolectric `@Config(...)` annotation MUST explicitly include `sdk = [36]` (never SDK 37).
- **Skill Mirror Parity [CI-Enforced]**: `.agent/skills/*` and `.claude/skills/*` MUST remain byte-for-byte identical.
- **No Android Emulator / Espresso / ADB**: Never write `androidTest/` Espresso tests or run `adb` commands. *(Note: the Node **Firestore Rules Emulator** above IS required for rules/mission changes.)*
- **Deterministic Tests & Regression Gates [Review & Test Standard]**: Inject deterministic seeds/clocks into engines and tests (avoid wall-clock `System.currentTimeMillis()`, `UUID.randomUUID()`, or `Random.Default` in pure engine logic/tests); never commit skipped (`@Ignore`) tests; add a deterministic regression test (e.g., in the game's test suite, `ReviewAuditRegressionTest`, or `VerifiedReviewFixesTest`) for every bugfix.
- **No `./gradlew clean`**: Avoid running `clean` unless explicitly instructed.

---

## 5. Forbidden Actions & Toolchain/Asset Guardrails

- **Keystore & Signing**: NEVER modify `debug.keystore`, `debug.keystore.base64`, or `signingConfigs` in `app/build.gradle.kts`.
- **Secrets & Metadata**: NEVER create or edit `local.properties`, commit API keys/secrets in source code, or remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`.
- **Pinned Toolchain & R8**: NEVER bump pinned toolchain versions (Gradle `9.3.1` + `distributionSha256Sum`, AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.6`, Compose BOM `2024.09.00`, Robolectric `4.16.1`, `compileSdk`/`targetSdk 36`), remove `.github/dependabot.yml` ignore groups, or disable R8 (`isMinifyEnabled` / `isShrinkResources`) in `app/build.gradle.kts`.
- **Artwork & Async Decoding**: NEVER add JPEG drawables or synchronous `painterResource(` calls; bundle WebP artwork and load large drawables asynchronously via `AsyncDrawableImage` / `rememberAsyncDrawableBitmap`.
- **Play Policy & Permissions**: NEVER request broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`); use Android Photo Picker (`PickVisualMedia`).
- **Dead Code & Hygiene**: NEVER add dead-end UI controls, hardcoded mock AI responses, unverified third-party libraries, or test-only legacy screens. Before finalizing any refactor, grep changed/new public symbols across both `app/src/main` and `app/src/test` and remove zero-caller dead public symbols.
- **Git Workflow & Release Discipline**: Use `feat/`, `hotfix/`, or `refactor/` branch prefixes with GPG/SSH-signed commits and tags, squash merges on PRs, and never use `--no-gpg-sign`, `--no-verify`, or `Co-Authored-By:` trailers. NEVER bump `versionName`/`versionCode`, create or push commits/tags (`v*`), rewrite historical commits/tags, or publish a GitHub release unless explicitly instructed by the repository owner in that request.

---

## 6. Agent Skills Index

Specialized step-by-step workflows are maintained byte-identically for Antigravity (`.agent/skills/`) and Claude Code (`.claude/skills/`) and verified by `ContributingGuideComplianceTest`:

| Skill | Purpose |
| :--- | :--- |
| `guildhall-new-game` | End-to-end checklist for adding a new game module cleanly across all layers |
| `guildhall-ui-theme-kit` | Enforcing centralized `core/theme/` (`<Game>Palette.kt`) tokens, `GuildMenuComponents`, `GuildEdgeToEdgeDialog`, orientation kit, EN/FA RTL, and 48dp accessibility |
| `guildhall-multiplayer-bots` | Wiring 3 play modes, `DisconnectGraceCore`, network trust boundary, `PlayerNameUtils`, `SmartBotEngine`, and Firestore security rules |
| `guildhall-code-quality-gates` | Running DRY/KISS audits, `ContributingGuideComplianceTest`, full Robolectric suite, release lint, and Firestore rules emulator gates |
