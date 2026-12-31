---
name: guildhall-multiplayer-bots
description: Implementation guide for GuildHall's 3 standardized play modes, shared DisconnectGraceCore 90s takeover engine, network trust boundary, SmartBotEngine, roster deduplication, and Firestore security rules.
---

# GuildHall Multiplayer, Bots & Disconnect Standards

Reference [`AGENTS.md`](../../../AGENTS.md) before touching Nearby P2P, Online Firestore rooms, bot engines, or seat lifecycle code.

## 1. Three Required Play Modes [CI-Enforced]
Every game MUST support:
- `GuildPlayMode.PASS_AND_PLAY` — Single-device hotseat with privacy curtains / handoff overlays and saved-local-match resume.
- `GuildPlayMode.NEARBY_LOCAL` — Wi-Fi / Bluetooth via `NearbyConnectionsManager` scoped by `gameId`, reconciled via `NearbySeatReconciler`.
- `GuildPlayMode.ONLINE` — Cloud Firestore via `FirestoreOnlineRepository`, gated behind Google Sign-In (`CredentialManager`). Anonymous auth is strictly prohibited.

## 2. Shared 90-Second Disconnect Grace (`DisconnectGraceCore`) [CI-Enforced]
All 12 games MUST delegate disconnect grace timing to `com.example.core.multiplayer.DisconnectGraceCore`:
- `DisconnectGraceCore.RECONNECT_GRACE_MS = 90_000L` (90 seconds).
- For map-based tracking (e.g., `Monopoly`, `Catan`, `Hokm`, `Hearts`, `Haft Khabis`, `Wingspan`, `Power Grid`):
  - `DisconnectGraceCore.markDisconnected(records, playerId, nowMs)`
  - `DisconnectGraceCore.evaluateTimeouts(records, nowMs)` -> apply bot takeover to `newlyExpiredPlayerIds`
  - `DisconnectGraceCore.markReconnected(records, playerId)` -> restore human seat
- For inline-state tracking (e.g., `Chinatown`, `Risk`, `Mars`, `Dead of Winter`, `Shelem`):
  - Use `DisconnectGraceCore.RECONNECT_GRACE_MS`, `DisconnectGraceCore.isGraceExpired(disconnectedAtEpochMs, nowMs)`, and `DisconnectGraceCore.graceRemainingSeconds(disconnectedAtEpochMs, nowMs)`.
- NEVER hardcode raw `90_000L` / `90000L` literals or custom timeout math inside `games/` (enforced by `ContributingGuideComplianceTest`).

## 3. Network Trust Boundary [Review & Test Standard]
- **Strip `onlineUid` on Nearby**: Never broadcast `onlineUid` inside Nearby roster or preparation wire payloads (`NearbyConnectionsManager`, `GamePreparationEngine`).
- **Protect `sessionToken`**: Never transmit raw `sessionToken` in clear payloads; keep Nearby authentication channel-bound (UKEY2/ECDH) with constant-time verification and explicit token rotation / disconnect retention.
- **Bind Actor Identity**: Always validate and bind remote action sender/actor identity strictly to the authenticated Nearby endpoint ID or Firestore `senderUid` — never trust self-declared `playerId` fields from untrusted peers.

## 4. Deterministic Smart Bots & Roster Deduplication
- Provide `<Game>SmartBotEngine` as pure, deterministic Kotlin functions accepting immutable state and injected seeds so unit tests can simulate full matches without flaky timing.
- Run every lobby roster through `PlayerNameUtils.deduplicateNames(...)` (`"Ali"`, `"ali"` -> `"Ali 1"`, `"ali 2"`).
- Always preserve backward compatibility of serialized Firestore/Moshi/JSON models when updating game state.

## 5. Host Leave vs. Terminate Flows
- Wire match exit callbacks in `app/src/main/java/com/example/navigation/` through `GuildHallNavContext`:
  - `ctx.exitGameToHub(gameId, gameVm::leave)`
  - `ctx.terminateHostGameToHub(gameVm::leave)`
  - `ctx.leaveGameKeepOpenToHub(gameVm::leave)`

## 6. Firestore Rules & Canonical Verification Gate (Matches `AGENTS.md` §4)
Whenever adding a game or changing room/mission/profile payloads:
1. Update `isValidGameId`, `isValidMissionGameId`, `maxPlayersForGame`, `isAllowedExtendedGameMap`, and `isCanonicalMissionSlotMeta` in `/firestore.rules`, update `/firebase-blueprint.json`, and add positive & negative cases in `/firestore.test.js`.
2. Run the canonical verification suite plus the self-contained Firestore Rules Emulator harness:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ./gradlew :app:lintRelease

   node --check firestore.test.js
   mkdir -p /tmp/firestore-test-deps
   npm --prefix /tmp/firestore-test-deps install --no-save --no-audit --no-fund \
     @firebase/rules-unit-testing@5.0.1 firebase@12.0.0 firebase-tools@15.38.1
   NODE_PATH=/tmp/firestore-test-deps/node_modules \
     /tmp/firestore-test-deps/node_modules/.bin/firebase emulators:exec \
     --only firestore --project demo-no-project "node --test firestore.test.js"
   ```
