# CLAUDE.md — GuildHall Instructions for Claude Code

> **MANDATORY:** Read and strictly follow [`AGENTS.md`](./AGENTS.md) and [`CONTRIBUTING.md`](./CONTRIBUTING.md) before modifying any file in this repository. `AGENTS.md` is the canonical single source of truth for all GuildHall architectural contracts, DRY/KISS rules, and forbidden actions.

## Claude Code Skills

Load the matching skill under `.claude/skills/` before implementing features or refactors (kept byte-identical with `.agent/skills/`):
- `.claude/skills/guildhall-new-game/SKILL.md` — Adding or wiring a new game across all 12-game platform standards
- `.claude/skills/guildhall-ui-theme-kit/SKILL.md` — Theme tokens (`core/theme/<Game>Palette.kt`), `GuildMenuComponents`, `GuildEdgeToEdgeDialog`, shared orientation/fullscreen kit, EN/FA RTL, and 48dp accessibility
- `.claude/skills/guildhall-multiplayer-bots/SKILL.md` — 3 play modes, `DisconnectGraceCore`, network trust boundary, `SmartBotEngine`, roster deduplication, and Firestore rules
- `.claude/skills/guildhall-code-quality-gates/SKILL.md` — Running compliance gates, static audits, Robolectric tests (`@Config(sdk = [36])`), release lint, and Firestore rules verification

## Required Verification Before Concluding

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:lintRelease
```

When modifying `firestore.rules`, `firestore.test.js`, `firebase-blueprint.json`, or `DailyMissionCatalog.kt`, also run the self-contained Firestore Rules Emulator harness documented in `AGENTS.md` §4 (`node --check firestore.test.js` + `firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"`).
