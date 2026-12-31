---
name: guildhall-new-game
description: Step-by-step workflow for adding a new game module to GuildHall in full compliance with AGENTS.md, CONTRIBUTING.md, and CI compliance gates.
---

# GuildHall New Game Workflow

Follow [`AGENTS.md`](../../../AGENTS.md) and [`CONTRIBUTING.md`](../../../CONTRIBUTING.md) whenever adding a new game or major game mode to GuildHall.

## 1. Create Isolated Game Package
Create `app/src/main/java/com/example/games/<slug>/` with strict layering:
- `model/` — Immutable `@Serializable` state, actions, seat drafts.
- `engine/` — Pure Kotlin deterministic engine (injected seeds/clocks; no wall-clock/`UUID`/`Random.Default`), `<Game>SmartBotEngine`, and `<Game>DisconnectSupport` delegating to `com.example.core.multiplayer.DisconnectGraceCore` (zero raw `90_000L` literals).
- `viewmodel/` — Session ViewModel coordinating Pass-and-Play, Nearby P2P (`NearbyConnectionsManager`), Online (`FirestoreOnlineRepository`), local saved-match persistence, and `UserPreferencesStore`.
- `ui/screens/` — Pass-and-Play lobby, Nearby lobby, Match Workspace, and interactive Tutorial.
- `ui/components/` — Focused, modular (< 500-line) UI components.

**Rules:**
- NEVER import from another game (`com.example.games.<other>.*`).
- For card games, reuse `com.example.core.cards.*` (`GuildPlayingCard`, `ShelemFannedHand`, `CardThrowFlightCoordinator`, `CardTrickLayoutSolver`, `OpponentEdgeCardFan`).

## 2. WebP Artwork & `<Game>Palette.kt` Theme Tokens
- Add WebP square icon (`img_<slug>_icon.webp`) and 16:9 banner (`img_<slug>_banner.webp`) to `app/src/main/res/drawable-nodpi/`. Never bundle JPEGs or call synchronous `painterResource(`; render large drawables with `AsyncDrawableImage` / `rememberAsyncDrawableBitmap`.
- Add game-specific color tokens ONLY inside `app/src/main/java/com/example/core/theme/<Game>Palette.kt` (zero `Color(0x...)` in `games/`).

## 3. Register in `GameCatalog` & Modular Navigation
1. Add a `GameDescriptor` in `app/src/main/java/com/example/core/registry/GameCatalog.kt` with bilingual EN/FA titles, subtitles, badges, and all 3 `GuildPlayMode` values (`NEARBY_LOCAL`, `PASS_AND_PLAY`, `ONLINE`).
   - **`titleEn` Compliance Rule**: Keep `titleEn` short — NEVER include `"Classic"`, `"1965"`, or `":"` (use marketing names only in README/docs).
   - **`badgeEn` Compliance Rule**: Use `"NP · ..."` or `"N–MP · ..."` format and keep `<= 26` characters.
2. Add route constants in `GuildHallRoutes` (`MainActivity.kt`).
3. Register `composable(...)` routes inside `app/src/main/java/com/example/navigation/` using `GuildHallNavContext` (`exitGameToHub`, `terminateHostGameToHub`, `leaveGameKeepOpenToHub`). Do NOT inline game routes into `MainActivity.kt`.
4. Sync sound, profile, online room, mission events, and match completions in `MainActivity.kt`.

## 4. Unified Menu, Dialogs & Orientation
- Lobbies MUST use `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, and `GuildMatchSettingsSheet`.
- Workspace MUST mount `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`), `GuildInGameMenuSheet`, `LeaveTableConfirmDialog`, and `HostLeaveOrTerminateDialog`.
- Dialogs MUST use `GuildEdgeToEdgeDialog` (zero raw `AlertDialog(`).
- Orientation/fullscreen MUST use `GameOrientationEffect` or `GameLandscapeImmersiveEffect` (never mutate `requestedOrientation =` directly or duplicate `Context.find*Activity()`).

## 5. Achievements, Canonical Daily Missions, Firestore & Docs
1. Add 5 game-tagged `AchievementId`s and an evaluator method in `AchievementTracker.kt`.
2. Keep the 3-way canonical daily mission catalog 100% synchronized if adding mission templates:
   - `DailyMissionCatalog.kt`
   - `isCanonicalMissionSlotMeta` in `/firestore.rules`
   - `ALL_35_TEMPLATES` (and template count assertions) in `/firestore.test.js` and `ReviewAuditRegressionTest.kt`.
3. Update Firestore rules & schema:
   - `isValidGameId`, `isValidMissionGameId`, `maxPlayersForGame`, and `isAllowedExtendedGameMap` (when applicable) in `/firestore.rules`
   - `/firebase-blueprint.json` and positive/negative cases in `/firestore.test.js`.
4. Update hardcoded game lists and lobby/workspace/HUD paths in `ContributingGuideComplianceTest.kt`.
5. Update game/board/card counts and listings in `.github/workflows/release.yml`, `README.md`, `AGENTS.md`, `metadata.json`, and `CHANGELOG.md`.
6. Add deterministic unit/Robolectric tests (full match, tie-breakers, house-rule/official-rule exceptions documented in `AGENTS.md` §3, `PlayerNameUtils.deduplicateNames`, 90s disconnect grace -> bot takeover -> human reclaim, achievements) with `@Config(sdk = [36])` on every Robolectric `@Config`.

## 6. Canonical Verification Gate (Matches `AGENTS.md` §4)
```bash
# 1. Fail-fast GuildHall Compliance Gate
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# 2. Full JVM & Robolectric test suite (includes ReviewAuditRegressionTest & VerifiedReviewFixesTest)
./gradlew :app:testDebugUnitTest

# 3. Debug APK compilation check
./gradlew :app:assembleDebug

# 4. Release Android Lint check (CI-blocking)
./gradlew :app:lintRelease

# 5. Self-contained Firestore Rules Emulator harness (required for new games & mission updates)
node --check firestore.test.js
mkdir -p /tmp/firestore-test-deps
npm --prefix /tmp/firestore-test-deps install --no-save --no-audit --no-fund \
  @firebase/rules-unit-testing@5.0.1 firebase@12.0.0 firebase-tools@15.38.1
NODE_PATH=/tmp/firestore-test-deps/node_modules \
  /tmp/firestore-test-deps/node_modules/.bin/firebase emulators:exec \
  --only firestore --project demo-no-project "node --test firestore.test.js"
```
