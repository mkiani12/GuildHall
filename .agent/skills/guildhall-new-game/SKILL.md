---
name: guildhall-new-game
description: Step-by-step workflow for adding a new game module to GuildHall in full compliance with AGENTS.md, CONTRIBUTING.md, and CI compliance gates.
---

# GuildHall New Game Workflow

Follow [`AGENTS.md`](../../../AGENTS.md) and [`CONTRIBUTING.md`](../../../CONTRIBUTING.md) whenever adding a new game or major game mode to GuildHall.

## 1. Create Isolated Game Package
Create `app/src/main/java/com/example/games/<slug>/` with strict layering:
- `model/` — Immutable `@Serializable` state, actions, seat drafts.
- `engine/` — Pure Kotlin deterministic engine, `<Game>SmartBotEngine`, and `<Game>DisconnectSupport` delegating to `com.example.core.multiplayer.DisconnectGraceCore`.
- `viewmodel/` — Session ViewModel coordinating Pass-and-Play, Nearby P2P (`NearbyConnectionsManager`), Online (`FirestoreOnlineRepository`), local saved-match persistence, and `UserPreferencesStore`.
- `ui/screens/` — Pass-and-Play lobby, Nearby lobby, Match Workspace, and interactive Tutorial.
- `ui/components/` — Focused, modular (< 500-line) UI components.

**Rules:**
- NEVER import from another game (`com.example.games.<other>.*`).
- For card games, reuse `com.example.core.cards.*` (`GuildPlayingCard`, `ShelemFannedHand`, `CardThrowFlightCoordinator`, `CardTrickLayoutSolver`, `OpponentEdgeCardFan`).

## 2. Artwork & Theme Tokens
- Add square icon (`img_<slug>_icon_*.jpg`) and 16:9 banner (`img_<slug>_banner_*.jpg`) to `app/src/main/res/drawable-nodpi/`.
- Add any game-specific colors ONLY inside `app/src/main/java/com/example/core/theme/` (zero `Color(0x...)` in `games/`).

## 3. Register in `GameCatalog` & Modular Navigation
1. Add a `GameDescriptor` in `app/src/main/java/com/example/core/registry/GameCatalog.kt` with bilingual EN/FA titles, subtitles, badges, and all 3 `GuildPlayMode` values (`NEARBY_LOCAL`, `PASS_AND_PLAY`, `ONLINE`).
2. Add route constants in `GuildHallRoutes` (`MainActivity.kt`).
3. Register `composable(...)` routes inside `app/src/main/java/com/example/navigation/` using `GuildHallNavContext` (`exitGameToHub`, `terminateHostGameToHub`, `leaveGameKeepOpenToHub`). Do NOT inline game routes into `MainActivity.kt`.
4. Sync sound, profile, online room, mission events, and match completions in `MainActivity.kt`.

## 4. Unified Menu, Dialogs & Orientation
- Lobbies MUST use `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, and `GuildMatchSettingsSheet`.
- Workspace MUST mount `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`), `GuildInGameMenuSheet`, `LeaveTableConfirmDialog`, and `HostLeaveOrTerminateDialog`.
- Dialogs MUST use `GuildEdgeToEdgeDialog` (zero raw `AlertDialog(`).
- Orientation/fullscreen MUST use `GameOrientationEffect` or `GameLandscapeImmersiveEffect` (never mutate `requestedOrientation =` directly).

## 5. Achievements, Firestore & Compliance Tests
1. Add 5 game-tagged `AchievementId`s and an evaluator method in `AchievementTracker.kt`.
2. Add the new `gameId` to `isValidGameId(...)` in `firestore.rules`, update `firebase-blueprint.json`, and add cases in `firestore.test.js`.
3. Add deterministic unit tests (full match, tie-breaker, `PlayerNameUtils.deduplicateNames`, 90s disconnect grace -> bot takeover -> human reclaim, achievements).
4. Add the new game's lobby/workspace/HUD paths and game slug to `ContributingGuideComplianceTest.kt`.

## 6. Verification Gate
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
