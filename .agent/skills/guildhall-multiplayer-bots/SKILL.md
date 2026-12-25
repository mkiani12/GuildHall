---
name: guildhall-multiplayer-bots
description: Implementation guide for GuildHall's 3 standardized play modes, shared DisconnectGraceCore 90s takeover engine, SmartBotEngine, roster deduplication, and Firestore security rules.
---

# GuildHall Multiplayer, Bots & Disconnect Standards

Reference [`AGENTS.md`](../../../AGENTS.md) before touching Nearby P2P, Online Firestore rooms, bot engines, or seat lifecycle code.

## 1. Three Required Play Modes
Every game MUST support:
- `GuildPlayMode.PASS_AND_PLAY` — Single-device hotseat with privacy curtains / handoff overlays and saved-local-match resume.
- `GuildPlayMode.NEARBY_LOCAL` — Wi-Fi / Bluetooth via `NearbyConnectionsManager` scoped by `gameId`, reconciled via `NearbySeatReconciler`.
- `GuildPlayMode.ONLINE` — Cloud Firestore via `FirestoreOnlineRepository`, gated behind Google Sign-In (`CredentialManager`). Anonymous auth is strictly prohibited.

## 2. Shared 90-Second Disconnect Grace (`DisconnectGraceCore`)
All 12 games MUST delegate disconnect grace timing to `com.example.core.multiplayer.DisconnectGraceCore`:
- `DisconnectGraceCore.RECONNECT_GRACE_MS = 90_000L` (90 seconds).
- For map-based tracking (e.g., `Monopoly`, `Catan`, `Hokm`, `Hearts`, `Haft Khabis`, `Wingspan`, `Power Grid`):
  - `DisconnectGraceCore.markDisconnected(records, playerId, nowMs)`
  - `DisconnectGraceCore.evaluateTimeouts(records, nowMs)` -> apply bot takeover to `newlyExpiredPlayerIds`
  - `DisconnectGraceCore.markReconnected(records, playerId)` -> restore human seat
- For inline-state tracking (e.g., `Chinatown`, `Risk`, `Mars`, `Dead of Winter`, `Shelem`):
  - Use `DisconnectGraceCore.isGraceExpired(disconnectedAtEpochMs, nowMs)` and `DisconnectGraceCore.graceRemainingSeconds(disconnectedAtEpochMs, nowMs)`.
- NEVER hardcode separate `90_000L` timers or custom timeout math in individual game modules.

## 3. Deterministic Smart Bots & Roster Deduplication
- Provide `<Game>SmartBotEngine` as pure, deterministic Kotlin functions accepting immutable state so unit tests can simulate full matches without flaky timing.
- Run every lobby roster through `PlayerNameUtils.deduplicateNames(...)` (`"Ali"`, `"ali"` -> `"Ali 1"`, `"ali 2"`).
- Always preserve backward compatibility of serialized Firestore/Moshi/JSON models when updating game state.

## 4. Host Leave vs. Terminate Flows
- Wire match exit callbacks in `app/src/main/java/com/example/navigation/` through `GuildHallNavContext`:
  - `ctx.exitGameToHub(gameId, gameVm::leave)`
  - `ctx.terminateHostGameToHub(gameVm::leave)`
  - `ctx.leaveGameKeepOpenToHub(gameVm::leave)`

## 5. Firestore Rules & Tests
Whenever adding a game or changing room/profile payloads:
1. Update `isValidGameId(gameId)` in `/firestore.rules` and schema notes in `/firebase-blueprint.json`.
2. Add positive & negative rules test cases in `/firestore.test.js` and run:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
