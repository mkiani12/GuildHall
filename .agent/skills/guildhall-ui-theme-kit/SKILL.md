---
name: guildhall-ui-theme-kit
description: Enforces GuildHall's centralized theme tokens, unified lobby/HUD menu kit, edge-to-edge dialogs, shared orientation helpers, bilingual EN/FA RTL support, and 48dp accessibility rules.
---

# GuildHall UI, Theme & UX Standards

Reference [`AGENTS.md`](../../../AGENTS.md) before writing or modifying any Jetpack Compose UI in GuildHall.

## 1. Centralized Color Tokens (Zero Hardcoded Hex)
- **NEVER** write `Color(0x...)` outside `app/src/main/java/com/example/core/theme/`.
- Prefer `MaterialTheme.colorScheme` first; if a game needs custom board/felt/terrain tokens, add named constants in `core/theme/` (`Color.kt`, `MarsColor.kt`, `DowColor.kt`, or a new `<Game>Color.kt` in `core/theme/`).
- Use `GuildHallTheme` and `MaterialTheme.typography`; do not create separate themes.

## 2. Unified Lobby & In-Game Menu Kit (`com.example.core.ui.GuildMenuComponents`)
- **Pre-Game Lobbies**:
  - Wrap with `GuildLobbyScaffold` (provides atmosphere background, header, max `620.dp` body, sticky `GuildLobbyBottomBar` with `BeveledLacquerCtaButton`).
  - Keep the main lobby uncluttered: (1) primary mode/host-scan controls, (2) one compact `GuildLobbySettingsSummaryCard`, (3) player roster.
  - Put ALL rules, variants, expansions, bot difficulty, preparation stage, and Nearby voice toggles inside `GuildMatchSettingsSheet` ("Zero Option Removal").
- **In-Game HUD & Match Menu**:
  - Mount `GuildTopHudMenuButton` without overriding its canonical `testTag = "guild_match_menu_btn"`.
  - Open `GuildInGameMenuSheet` with its 4-part layout: Match Status Header, Table Controls, Game Tools (`GuildMenuActionItem`), and Leave Table (`LeaveTableConfirmDialog` / `HostLeaveOrTerminateDialog`).

## 3. Edge-to-Edge Dialogs & Orientation Kit
- **Dialogs**: NEVER call raw `AlertDialog(` inside `games/`. Always use `GuildEdgeToEdgeDialog` (from `com.example.core.ui`) so landscape notches, cut-outs, and immersive bars render cleanly.
- **Orientation & Fullscreen**:
  - Import `findActivity`, `GameOrientationEffect`, `GameImmersiveFullscreenEffect`, or `GameLandscapeImmersiveEffect` from `com.example.core.ui`.
  - NEVER duplicate `fun Context.find*Activity()` or assign `activity.requestedOrientation = ...` directly in `games/`.

## 4. Shared Card UI Primitives (`com.example.core.cards`)
- Reuse `ShelemPlayingCard`, `ShelemCardBack`, `ShelemFannedHand`, `CardThrowFlightCoordinator`, `CardThrowFlightOverlay`, `OpponentEdgeCardFan`, and `computeNonOverlappingTrickLayout` from `com.example.core.cards`.
- Keep throw animations at smooth 60–120fps using the `MutableCardFlightPose` + `graphicsLayer` zero-recomposition pipeline.

## 5. Bilingual EN/FA RTL, Haptics & Accessibility
- Provide both English and Persian strings for every visible label.
- Keep the language toggle exclusively on `GuildHallHomeScreen` (never in in-game HUDs).
- Enforce `48.dp` minimum touch targets on every interactive control; never shrink an `IconButton` or clickable `Surface` below `48.dp`.
- Attach descriptive `contentDescription` and `snake_case` `Modifier.testTag(...)` to primary interactive controls.
- Trigger tactile/audio feedback via `rememberBoardHaptics()` and `LocalSoundManager.current`.
