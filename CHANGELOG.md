# Changelog

All notable changes to **GuildHall** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed
- **Dead of Winter**: Require choosing a living afflicted survivor when playing Medicine (`HEAL_WOUND`) or Antidote (`REMOVE_DESPAIR`) cards and reject plays before consuming the card when no living survivor has wounds, frostbite, or despair; honor `Raxxon Serum`'s 2-wound heal budget; align Medicine/Antidote card copy to player-owned survivors; clarify `raxxon_log` copy to reference the Raxxon deck with consistent Persian spelling (`راکسون`).
- **Power Grid**: Render the inactive-region veil in a single boolean-unioned path (`Union(inactive) - Union(active)`) sharing production reserved map rects; gate all Fabled Expansion engine, network, and UI banner/panel code behind `PowerGridModule.FABLED in state.modules`; emit bilingual EN/FA `PowerGridLogTone.STEP` logs on Step 3 transitions.
- **Monopoly**: Handle multi-creditor `PayEach` bankruptcy liquidations cleanly by returning Get Out of Jail Free cards to their origin decks, distributing liquidation proceeds pro-rata across remaining creditors, emitting `FEE_SETTLEMENT` ledger entries across all non-rent payouts (`PayEach`, queued `CollectFromEach`, non-rent settlements, and mortgage transfer fees), and keeping `rentCollected` strictly for rent payments.
- **UI & Image Loading**: Bypass `BoxWithConstraints` subcomposition in `AsyncDrawableImage` when explicit `targetWidthDp`/`targetHeightDp` are supplied while clamping to measured layout bounds via `onSizeChanged`; isolate Robolectric opt-in sync decode via `ThreadLocal` with tiny- and large-token pixel assertions; remove all 40 stale `painterResource` imports.

### Changed
- **Code Hygiene**: Removed 11 verified zero-caller public symbols (`MissionRewardHistoryDialog`, `DowCrossroadsDialog`, `DowExileVoteDialog`, `RecentMatchesDashboardCard`, `GuildHallSettingsScreen`, `GitHubUpdateAvailableDialog`, `DowBoardCrossroadsBanner`, `RiskBattleLogSheet`, `DailyMissionsDashboardSection` with its private-only helpers, `computeEdgeFanCenter`, and `ThemeModeTogglePill`) plus 2,288 deleted lines (net 2,277) of unreachable private procedural Canvas token fallback code from Dead of Winter art files (`DowMapTokenArt.kt` and `DowSurvivorConditionArt.kt`).
- **CI/CD & Supply Chain**: Extracted four shared composite actions (`.github/actions/run-firestore-rules`, `setup-android-build`, `run-android-tests-and-firebase`, and `run-android-lint-and-upload`) shared by both `android-ci.yml` and `release.yml`, pinned `distributionSha256Sum` in `gradle-wrapper.properties`, and tuned `.github/dependabot.yml` with pinned-toolchain ignore rules and minor/patch grouping.

## [1.8.2] - 2026-12-28

### Fixed
- Resolved Android Release Lint `ResourceType` error in `AsyncDrawableImage.kt` and migrated the final four synchronous `painterResource(` token decodes to `AsyncDrawableImage` (0 `painterResource` calls remaining).
- Added exhaustive 35-template Firestore security rules validation (`firestore.test.js` Test #42), Power Grid multi-map active-region contiguity and fallback bot auction checks, and Dead of Winter `raxxon_pill` survivor selection and bot `REQUEST_CARD` exposure roll propagation.

## [1.8.1] - 2026-12-22

### Added
- 12-game tabletop suite (`catan`, `chinatown`, `deadofwinter`, `haftkhabis`, `hearts`, `hokm`, `mars`, `monopoly`, `powergrid`, `risk`, `shelem`, `wingspan`) with Pass-and-Play, Offline Nearby Connections, and Firestore Online multiplayer modes.
- Release pipeline hardening (`compute_release_version.sh`, AAB signer certificate SHA-256 verification, APK badging checks, optional cryptographic tag verification via `REQUIRE_SIGNED_TAGS`, and R8 mapping artifact retention).
- Zero-trust Firestore security rules covering all 12 games, online rooms, friend graph, daily missions, and voice calls.
