---
trigger: always_on
description: Enforces GuildHall's canonical architecture, DRY/KISS, UI/UX, multiplayer, and CI compliance gates defined in AGENTS.md.
---

# GuildHall Always-On Standards

You MUST follow [`AGENTS.md`](../../AGENTS.md) and [`CONTRIBUTING.md`](../../CONTRIBUTING.md) on every change to this repository.

## Hard Invariants — Verified Automatically by CI (`ContributingGuideComplianceTest`)

1. **Zero Hardcoded Hex Colors**: Never write `Color(0x...)` outside `app/src/main/java/com/example/core/theme/`. Always reference `MaterialTheme.colorScheme` or named palette tokens in `core/theme/` (`Color.kt`, `<Game>Palette.kt`).
2. **Zero Raw `AlertDialog(` in `games/`**: Never call Material `AlertDialog(` inside `app/src/main/java/com/example/games/`. Use `GuildEdgeToEdgeDialog` or themed M3 `Dialog(usePlatformDefaultWidth = false)`.
3. **Zero Cross-Game Imports**: Code inside `games/<A>/` must NEVER import `com.example.games.<B>.*`. Promote shared primitives into `com.example.core.*` (`core/cards/` is enforced for all 4 card games).
4. **Shared Orientation & Activity Kit**: Never duplicate `fun Context.find*Activity()` outside `core/ui/ImmersiveFullscreenEffect.kt`, and never mutate `requestedOrientation =` directly inside `games/`. Use `GameOrientationEffect` or `GameLandscapeImmersiveEffect`.
5. **Unified Menu & HUD Kit**: All lobbies must use `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, and `GuildMatchSettingsSheet` ("Zero Option Removal"). All workspaces must mount `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`) and `GuildInGameMenuSheet`.
6. **Modular Navigation**: Place per-game `NavGraphBuilder` routes under `app/src/main/java/com/example/navigation/` using `GuildHallNavContext`; do not inline game routes into `MainActivity.kt`.
7. **Shared Disconnect Grace**: Wire 90-second disconnect grace, Smart Bot takeover, and human seat reclaim through `com.example.core.multiplayer.DisconnectGraceCore` with zero raw `90_000L` literals in `games/`.
8. **Robolectric SDK Pin & Skill Parity**: Pin every Robolectric `@Config(...)` annotation to `sdk = [36]` (never SDK 37), and keep `.agent/skills/*` byte-identical to `.claude/skills/*`.

## Review & Test Standards (Verified by Tests & PR Review)

9. **Bilingual EN/FA, Switcher & Accessibility**: Support EN and FA (RTL) everywhere; keep the 1-tap language switcher on `GuildHallHomeScreen` and the full selector in `GuildHallSettingsScreen` (never in in-game HUDs); guarantee >= `48.dp` touch targets, `contentDescription`, and `Modifier.testTag(...)`; use `GuildSoundManager` and `rememberBoardHaptics()` (`core/audio/BoardHaptics.kt`).
10. **Build, Toolchain, Assets & Keystore Safety**: Never modify `debug.keystore*`, `signingConfigs`, `local.properties`, pinned toolchain versions, `.github/dependabot.yml` ignores, R8 shrink/minify flags, or remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`. Use WebP + `AsyncDrawableImage` (zero JPEGs, zero `painterResource(`).

## Mandatory Gate Before Finishing

Run and verify green (matches `AGENTS.md` §4):
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:lintRelease
```
When changing `firestore.rules`, `firestore.test.js`, `firebase-blueprint.json`, or `DailyMissionCatalog.kt`, also run the Firestore Rules Emulator harness in `AGENTS.md` §4.
