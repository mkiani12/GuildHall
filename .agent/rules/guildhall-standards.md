---
trigger: always_on
description: Enforces GuildHall's canonical architecture, DRY/KISS, UI/UX, multiplayer, and CI compliance gates defined in AGENTS.md.
---

# GuildHall Always-On Standards

You MUST follow [`AGENTS.md`](../../AGENTS.md) and [`CONTRIBUTING.md`](../../CONTRIBUTING.md) on every change to this repository.

## Hard Invariants (Zero Exceptions — Verified by CI)

1. **Zero Hardcoded Hex Colors**: Never write `Color(0x...)` outside `app/src/main/java/com/example/core/theme/`. Always reference `MaterialTheme.colorScheme` or named palette tokens in `core/theme/`.
2. **Zero Raw `AlertDialog(` in `games/`**: Never call Material `AlertDialog(` inside `app/src/main/java/com/example/games/`. Use `GuildEdgeToEdgeDialog` or themed M3 `Dialog(usePlatformDefaultWidth = false)`.
3. **Zero Cross-Game Imports**: Code inside `games/<A>/` must NEVER import `com.example.games.<B>.*`. Promote shared primitives into `com.example.core.*` (e.g., `core/cards/` for card games).
4. **Shared Orientation & Activity Kit**: Never duplicate `fun Context.find*Activity()` outside `core/ui/ImmersiveFullscreenEffect.kt`, and never mutate `requestedOrientation =` directly inside `games/`. Use `GameOrientationEffect` or `GameLandscapeImmersiveEffect`.
5. **Unified Menu & HUD Kit**: All lobbies must use `GuildLobbyScaffold`, `GuildLobbySettingsSummaryCard`, and `GuildMatchSettingsSheet` ("Zero Option Removal"). All workspaces must mount `GuildTopHudMenuButton` (`testTag = "guild_match_menu_btn"`) and `GuildInGameMenuSheet`.
6. **Modular Navigation**: Place per-game `NavGraphBuilder` routes under `app/src/main/java/com/example/navigation/` using `GuildHallNavContext`; do not inline game routes into `MainActivity.kt`.
7. **Shared Disconnect Grace**: Wire 90-second disconnect grace, Smart Bot takeover, and human seat reclaim through `com.example.core.multiplayer.DisconnectGraceCore`.
8. **Bilingual EN/FA & 48dp Touch Targets**: Support EN and FA (RTL) everywhere, keep the language switcher on `GuildHallHomeScreen` only, and guarantee >= `48.dp` touch targets with `contentDescription` and `Modifier.testTag(...)`.
9. **Build & Keystore Safety**: Never modify `debug.keystore*`, `signingConfigs`, `local.properties`, or remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`. Pin Robolectric tests to `@Config(sdk = [36])`.

## Mandatory Gate Before Finishing

Run and verify green:
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
```
