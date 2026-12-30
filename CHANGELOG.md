# Changelog

All notable changes to **GuildHall** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed
- **Dead of Winter**: Require choosing a living survivor with despair when playing Antidote (`REMOVE_DESPAIR`) instead of silently targeting any survivor; guard `HEAL_WOUND` and `REMOVE_DESPAIR` against invalid/dead/unaffected targets in `DowEngine`; clarify `raxxon_log` draw copy to explicitly reference the Raxxon deck.
- **Power Grid**: Render the inactive-region veil in a single boolean-unioned path (`Union(inactive) - Union(active)`) so overlapping regions never double-darken or tint active cities; gate all Fabled Expansion rule effects behind `PowerGridModule.FABLED in state.modules`; emit bilingual `PowerGridLogTone.STEP` logs on Step 3 transitions.
- **Monopoly**: Handle multi-creditor `PayEach` bankruptcy liquidations cleanly by returning Get Out of Jail Free cards to their decks, distributing liquidation proceeds across remaining creditors, logging `FEE_SETTLEMENT` ledger entries, and keeping `rentCollected` strictly for rent payments.
- **UI & Image Loading**: Bypass `BoxWithConstraints` subcomposition in `AsyncDrawableImage` when explicit `targetWidthDp`/`targetHeightDp` are supplied, add a Robolectric-only opt-in sync-decode flag for screenshot review tests with distinct-pixel assertions, and remove 40 stale `painterResource` imports.

### Changed
- **Code Hygiene**: Removed 6 verified zero-caller public composables and ~2,225 lines of unreachable private procedural Canvas token fallback code from Dead of Winter art files.
- **CI/CD & Supply Chain**: Extracted shared `.github/actions/run-firestore-rules` and `.github/actions/setup-android-build` composite actions used by both `android-ci.yml` and `release.yml`, pinned `distributionSha256Sum` in `gradle-wrapper.properties`, and added `.github/dependabot.yml`.

## [1.8.1] - 2026-04-16

### Added
- 12-game tabletop suite (`catan`, `chinatown`, `deadofwinter`, `haftkhabis`, `hearts`, `hokm`, `mars`, `monopoly`, `powergrid`, `risk`, `shelem`, `wingspan`) with Pass-and-Play, Offline Nearby Connections, and Firestore Online multiplayer modes.
- Release pipeline hardening (`compute_release_version.sh`, AAB signer certificate SHA-256 verification, APK badging checks, optional cryptographic tag verification via `REQUIRE_SIGNED_TAGS`, and R8 mapping artifact retention).
- Zero-trust Firestore security rules covering all 12 games, online rooms, friend graph, daily missions, and voice calls.
