# GEMINI.md — GuildHall Instructions for Gemini & Antigravity Agents

> **MANDATORY:** Read and strictly follow [`AGENTS.md`](./AGENTS.md) and [`CONTRIBUTING.md`](./CONTRIBUTING.md) before modifying any file in this repository. `AGENTS.md` is the canonical single source of truth for all GuildHall architectural contracts, DRY/KISS rules, and forbidden actions.

## Antigravity Rules & Skills

- Always-on workspace rule: [`.agent/rules/guildhall-standards.md`](./.agent/rules/guildhall-standards.md)
- Load the matching skill under `.agent/skills/` before editing code (kept byte-identical with `.claude/skills/`):
  - `.agent/skills/guildhall-new-game/SKILL.md` — Adding or wiring a new game across all 12-game platform standards
  - `.agent/skills/guildhall-ui-theme-kit/SKILL.md` — Theme tokens (`<Game>Palette.kt`), `GuildMenuComponents`, `GuildEdgeToEdgeDialog`, shared orientation kit, EN/FA RTL, and 48dp touch targets
  - `.agent/skills/guildhall-multiplayer-bots/SKILL.md` — 3 play modes, `DisconnectGraceCore`, network trust boundary, `SmartBotEngine`, roster deduplication, and Firestore rules
  - `.agent/skills/guildhall-code-quality-gates/SKILL.md` — Running compliance gates, static checks, Robolectric tests (`@Config(sdk = [36])`), release lint, and Firestore rules verification

## Required Verification Before Concluding

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:lintRelease
```

When modifying `firestore.rules`, `firestore.test.js`, `firebase-blueprint.json`, or `DailyMissionCatalog.kt`, also run the self-contained Firestore Rules Emulator harness documented in `AGENTS.md` §4 (`node --check firestore.test.js` + `firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"`).
