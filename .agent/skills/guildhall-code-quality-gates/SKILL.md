---
name: guildhall-code-quality-gates
description: DRY/KISS audit checklist, static compliance checks, Robolectric testing conventions, and required verification commands for GuildHall.
---

# GuildHall Code Quality Gates & Verification

Reference [`AGENTS.md`](../../../AGENTS.md) before completing any feature, bugfix, or refactor.

## 1. DRY, KISS & Dead-Code Audit
Before finishing a task, verify:
- **Zero Cross-Game Imports [CI-Enforced]**: No file in `games/<A>/` imports `com.example.games.<B>.*`.
- **Zero Hardcoded Hex Colors [CI-Enforced]**: No `Color(0x...)` outside `app/src/main/java/com/example/core/theme/`.
- **Zero Raw `AlertDialog(` in `games/` [CI-Enforced]**: All game dialogs use `GuildEdgeToEdgeDialog`.
- **Zero Duplicated Infrastructure [CI-Enforced]**:
  - `Context.findActivity()`, `GameOrientationEffect`, `GameLandscapeImmersiveEffect` live ONLY in `core/ui/ImmersiveFullscreenEffect.kt`.
  - 90s disconnect grace logic delegates to `core/multiplayer/DisconnectGraceCore.kt` with zero raw `90_000L` literals in `games/`.
  - All 4 card games consume `core/cards/`.
  - Game navigation routes live in `app/src/main/java/com/example/navigation/` (not inline in `MainActivity.kt`).
  - `.agent/skills/*` and `.claude/skills/*` are byte-for-byte identical.
- **Dead-Code Hygiene**: Grep every new or modified public symbol across `app/src/main` and `app/src/test`, remove zero-caller dead public symbols, and never add test-only legacy screens.
- **File Modularity**: Keep new/refactored files focused and ideally under 500 lines.

## 2. Portable Static Pre-Check (Optional; `ContributingGuideComplianceTest` Is Authoritative)
```bash
grep -rnI "Color\s*(\s*0x" app/src/main/java/com/example/ --exclude-dir=theme
grep -rnI "AlertDialog(" app/src/main/java/com/example/games/
grep -rnI "^import com\.example\.games\." app/src/main/java/com/example/games/ \
  | awk -F: '{ split($1, p, "/"); g = ""; for (i in p) if (p[i] == "games") { g = p[i+1]; break } if (g != "" && $0 !~ ("import com\\.example\\.games\\." g "\\.")) print }'
grep -rnI "requestedOrientation\s*=" app/src/main/java/com/example/games/
grep -rnI "90_000L\|90000L" app/src/main/java/com/example/games/
```
All five commands must produce **zero output**.

## 3. Canonical Automated Test & Build Gates (Matches `AGENTS.md` §4)
Run in this exact order before reporting completion:

```bash
# Step 1: Fail-fast GuildHall Compliance Gate (matches CI)
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# Step 2: Full JVM & Robolectric test suite across all 12 games
# (includes required ReviewAuditRegressionTest & VerifiedReviewFixesTest gates)
./gradlew :app:testDebugUnitTest

# Step 3: Verify Debug APK builds cleanly
./gradlew :app:assembleDebug

# Step 4: Release Android Lint check (CI-blocking)
./gradlew :app:lintRelease
```

Whenever `/firestore.rules`, `/firestore.test.js`, `/firebase-blueprint.json`, or `DailyMissionCatalog.kt` changed, also run the self-contained Firestore Rules Emulator harness:

```bash
node --check firestore.test.js
mkdir -p /tmp/firestore-test-deps
npm --prefix /tmp/firestore-test-deps install --no-save --no-audit --no-fund \
  @firebase/rules-unit-testing@5.0.1 firebase@12.0.0 firebase-tools@15.38.1
NODE_PATH=/tmp/firestore-test-deps/node_modules \
  /tmp/firestore-test-deps/node_modules/.bin/firebase emulators:exec \
  --only firestore --project demo-no-project "node --test firestore.test.js"
```

## 4. Deterministic Testing & Build Safety Rules
- **Robolectric SDK Pin [CI-Enforced]**: Every Robolectric `@Config(...)` annotation MUST explicitly include `sdk = [36]` (never SDK 37).
- **Determinism & Regression Coverage**: Inject deterministic seeds/clocks into engines and tests (avoid wall-clock, `UUID.randomUUID()`, or `Random.Default`); never commit skipped (`@Ignore`) tests; add a regression test for every bugfix (and update `ReviewAuditRegressionTest` / `VerifiedReviewFixesTest` when appropriate).
- **No Android Emulator / Espresso / ADB**: Never write `androidTest/` Espresso tests or run `adb` commands. *(The Node Firestore Rules Emulator IS required for rules/mission changes.)*
- **Build & Toolchain Safety**: Do NOT run `./gradlew clean` unless explicitly instructed; never modify `debug.keystore*`, `signingConfigs`, `local.properties`, pinned toolchain versions, `.github/dependabot.yml` ignores, or R8 `isMinifyEnabled`/`isShrinkResources`.
