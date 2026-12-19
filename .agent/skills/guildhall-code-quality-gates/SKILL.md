---
name: guildhall-code-quality-gates
description: DRY/KISS audit checklist, static compliance checks, Robolectric testing conventions, and required verification commands for GuildHall.
---

# GuildHall Code Quality Gates & Verification

Reference [`AGENTS.md`](../../../AGENTS.md) before completing any feature, bugfix, or refactor.

## 1. DRY & KISS Architecture Audit
Before finishing a task, verify:
- **Zero Cross-Game Imports**: No file in `games/<A>/` imports `com.example.games.<B>.*`.
- **Zero Hardcoded Hex Colors**: No `Color(0x...)` outside `app/src/main/java/com/example/core/theme/`.
- **Zero Raw `AlertDialog(` in `games/`**: All game dialogs use `GuildEdgeToEdgeDialog`.
- **Zero Duplicated Infrastructure**:
  - `Context.findActivity()`, `GameOrientationEffect`, `GameLandscapeImmersiveEffect` live ONLY in `core/ui/ImmersiveFullscreenEffect.kt`.
  - 90s disconnect grace logic delegates to `core/multiplayer/DisconnectGraceCore.kt`.
  - Card primitives live in `core/cards/`.
  - Game navigation routes live in `app/src/main/java/com/example/navigation/` (not inline in `MainActivity.kt`).
- **File Modularity**: Keep new/refactored files focused and ideally under 500 lines.

## 2. Fast Static Pre-Check (Optional Grep)
```bash
grep -rnI "Color\s*(\s*0x" app/src/main/java/com/example/ --exclude-dir=theme
grep -rnI "AlertDialog(" app/src/main/java/com/example/games/
grep -rnI "^import com\.example\.games\." app/src/main/java/com/example/games/ | grep -vE "games/([^/]+)/.*:import com\.example\.games\.\1\."
grep -rnI "requestedOrientation\s*=" app/src/main/java/com/example/games/
```
All four commands must produce **zero output**.

## 3. Mandatory Automated Test & Build Gates
Run in this exact order before reporting completion:

```bash
# Step 1: Fail-fast GuildHall Compliance Gate (matches CI)
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"

# Step 2: Full JVM & Robolectric test suite across all 10 games
./gradlew :app:testDebugUnitTest

# Step 3: Verify Debug APK builds cleanly
./gradlew :app:assembleDebug
```

## 4. Testing Rules
- Pin Robolectric test classes to `@Config(sdk = [36])` (never SDK 37).
- Do NOT write `androidTest/` Espresso tests or call `adb`.
- Do NOT run `./gradlew clean` unless explicitly required.
- Never modify `debug.keystore*`, `signingConfigs`, or `local.properties`.
