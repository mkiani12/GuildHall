# GEMINI.md — GuildHall Instructions for Gemini & Antigravity Agents

> **MANDATORY:** Read and strictly follow [`AGENTS.md`](./AGENTS.md) and [`CONTRIBUTING.md`](./CONTRIBUTING.md) before modifying any file in this repository. `AGENTS.md` is the canonical single source of truth for all GuildHall architectural contracts, DRY/KISS rules, and forbidden actions.

## Antigravity Rules & Skills

- Always-on workspace rule: [`.agent/rules/guildhall-standards.md`](./.agent/rules/guildhall-standards.md)
- Load the matching skill under `.agent/skills/` before editing code:
  - `.agent/skills/guildhall-new-game/SKILL.md` — Adding or wiring a new game across all 10-game platform standards
  - `.agent/skills/guildhall-ui-theme-kit/SKILL.md` — Theme tokens, `GuildMenuComponents`, `GuildEdgeToEdgeDialog`, shared orientation kit, EN/FA RTL, and 48dp touch targets
  - `.agent/skills/guildhall-multiplayer-bots/SKILL.md` — 3 play modes, `DisconnectGraceCore`, `SmartBotEngine`, roster deduplication, and Firestore rules
  - `.agent/skills/guildhall-code-quality-gates/SKILL.md` — Running compliance gates, static checks, Robolectric tests (`@Config(sdk = [36])`), and build verification

## Required Verification Before Concluding

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
