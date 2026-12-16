# GuildHall Agent Driver — Design

Date: 2026-12-16
Status: Draft for approval

## Intent and why

Driving GuildHall today is slow: an LLM takes an `adb screencap` /
`uiautomator dump`, looks at the screenshot, and issues one tap at a time.
Going from app launch to an in-match Risk game takes roughly 10 minutes.

We want an app-specific tool that an LLM can call like any other tool:
given a high-level instruction (for example "start a 3-player
pass-and-play Risk game with 2 medium bots"), it navigates GuildHall
deterministically in seconds, returns a structured result and a visual
trace, knows the game's mechanics well enough to stop at the right
moment, and hands control back to the LLM at real decision points or when
it meets something unmapped.

The tool is a systematic map of GuildHall (hub, launcher, all games),
not a Risk-only script. Version 1 stops at each game's pass-and-play
setup with default configuration and default player count, then enters
the match and hands off; more of the app (other modes, screens,
overlays) is mapped incrementally as debugging needs arise.

## Goals

- Navigate the entire GuildHall app from a pre-built, verified screen map
  using semantic identifiers (`testTag`, text, content descriptions,
  nav routes) — no vision loop per tap.
- Execute a high-level navigation instruction in seconds and return:
  compact result summary, structured screen/game state, and a trace
  (JSONL + annotated screenshots + optional HTML viewer).
- Use **Jev** (OpenCode Go / OpenCode free decision model) as the fast
  semantic router for fuzzy decisions: mapping free-form instructions to
  goals, picking among candidate actions when the UI is unexpected,
  verifying screen transitions, and locating targets visually.
- Stop and hand the wheel back to the calling LLM at configured handoff
  points (e.g. actual Risk moves) or when Jev is not confident / the
  screen is unmapped, with enough context (screenshot, state, trace,
  legal/suggested actions) for the LLM to take over.
- Grow the map over time: the LLM or an exploration pass can record new
  screens/transitions into the map.

## Non-goals

- No autonomous strategic gameplay: the LLM decides moves; the router
  gets there and reports state.
- No release-build support, no CI/emulator farm, no cloud orchestration.
- Not replacing app unit/UI tests; the tool is a driver harness, though
  its mapped routes can inform tests later.
- v1 does not cover live nearby/online matches or room creation that
  notifies other players; those screens are mapped later as needed.
- v1 is English UI only; Persian UI support comes later.

## Anti-goals

- A vision/screenshot-per-tap loop (the current slow workflow).
- Hard-coded coordinate scripts or brittle macros that break on minor UI
  changes with no map/semantics basis.
- Any interaction that sends real invites/calls, spends money, grants
  permissions, follows external links, or modifies accounts during
  mapping/exploration without an explicit caller instruction.
- Committing API keys to the repository.

## Constraints

- GuildHall is a single-activity Jetpack Compose app (`MainActivity` with
  `NavHost` and `GuildHallRoutes`), debug package
  `com.aistudio.applet.augdtl.debug`. UI already carries many `testTag`s.
- Debug build already has Compose UI test dependencies
  (`androidTestImplementation` compose ui-test-junit4/espresso/runner,
  `debugImplementation` ui-test-manifest), so an **instrumented test
  process** can drive Compose semantics in-process without touching the
  main source set.
- Targets: the `dow480` AVD with a fresh/disposable test profile; host
  commands use `/data/android-sdk/sdk/platform-tools/adb`. The driver
  must check the emulator is not already owned by another process or
  session before launching/using it (detect a running/attached device or
  lock on the AVD and refuse rather than hijack it).
- Debug package: the debug build type carries `applicationIdSuffix =
  ".debug"` in the main checkout (`com.aistudio.applet.augdtl.debug`).
  If the working branch lacks it, the driver aligns the debug
  `applicationIdSuffix` (debug-only change) and verifies the installed
  package is debuggable; it refuses non-debuggable packages.
- Jev is a **decision model**, not a chat model. It answers typed
  questions (`choice`, `boolean`/`noul`, `score`, `box`) with
  probabilities/confidence; it cannot generate prose or tool calls.
- Jev access verified 2026-12-16 with the provided key:
  - Zen endpoint `https://opencode.ai/inference/systemone/v1/systemone`,
    model `jev-1.13-free` (cost 0, `billing_source: "free"`). The same
    key also reaches Go endpoint
    `https://opencode.ai/inference/go/systemone/v1/systemone` with
    `jev-1.14` (`billing_source: "go"`).
  - Text decisions work; round trip ~0.7–0.8 s.
  - Image input works **only via JSON** with inline assets:
    `"assets": {"<image-1>": {"type": "image", "format": "png",
    "data_base64": "..."}}` and the reference string `<image-1>` in
    state — not multipart (gateway returns 400). Accepted test sizes:
    512×512 and 1280×720 PNG; 720×1600 was rejected with
    `Invalid image dimensions`. Screenshots must be downscaled/kept
    landscape-friendly (e.g. long side ≤ 1280).
  - API key comes from `OPENCODE_API_KEY` env var or an untracked local
    config file; never hardcoded/committed.

## Approaches considered

1. **In-app debug bridge + host router (chosen).** Debug-only driver
   served from the app/instrumentation process exposing snapshot/act/
   state/screenshot/trace over a forwarded local port; host CLI holds the
   map, plans routes, calls Jev for fuzzy steps, and produces traces.
   Fastest (in-process semantics, no adb shell round trips), can read
   real app/game state, only touches debug test code.
2. **Black-box accessibility driver** (UiAutomator2/Appium or thin
   accessibility service). No app changes, works on any APK, but
   100–500 ms per action, cannot read internal state, limited to exposed
   semantics. Rejected as primary; its mechanics could be a fallback.
3. **Code-generated map + deep links.** Extract routes/screens/tags from
   source and add debug intents that jump straight to targets. Very fast
   for hot paths but jumps can skip setup side effects and drift as code
   changes. Rejected as primary; jump intents may be layered in later if
   a hot path needs it.

## Design

### 1. Driver server (Android, `androidTest`, debug build)

An instrumented test class (e.g. `AgentDriverServerTest`) launched via
`am instrument`, using `createAndroidComposeRule<MainActivity>()` so the
real app runs in the same process as the driver. It opens a localhost
TCP server (e.g. port 47653), reached from the host via
`adb forward tcp:47653 tcp:47653`. It speaks newline-delimited JSON
request/response.

Commands (v1):

- `ping` — version/package/device info, map/route liveness.
- `snapshot` — current screen match (against map signatures), visible
  semantics nodes (`testTag`, text, `contentDescription`, role, enabled,
  clickable, selected, bounds), nav route/backstack if accessible,
  `screenshot: true` optionally returns/saves a PNG.
- `act` — perform one action: click by selector (prefer `testTag`, then
  text/contentDescription), text input, clear text, back, scroll/swipe,
  wait-for-selector. Executed in-process through Compose semantics
  actions (`performClick`, `performTextInput`, etc.) with idle waits;
  coordinate tap only as a fallback. Returns after-state snapshot and
  duration.
- `state` — structured state: current route/screen, plus optional
  game-specific state adapters (see playbooks) where readable from
  ViewModel/app state; falls back to screen semantics summary.
- `screenshot` — PNG of current display (landscape/downscaled variants
  for Jev), plus annotated variant with numbered node boxes.
- `trace` — start/stop/export current session trace.
- `reset` — restart the activity to its entry screen in-process
  (does not clear preferences, matches, or sign-in; host-side data wipe
  is a separate explicit `--clean` option only for the disposable
  emulator profile).

Failures are structured (`unknown_selector`, `not_clickable`,
`timeout`, `screen_unmapped`, ...) with current snapshot included.

### 2. Host CLI + router (`tools/gh-driver`, Python 3)

A CLI and importable module using stdlib + Pillow (already available).
Subcommands and capabilities:

- `gh-driver connect | serve` — manage the instrumented driver lifecycle
  (build/install if requested, `am instrument`, port forward, health).
- `gh-driver run "<instruction>" [--trace-dir ...]` — the smart router:
  1. Interpret instruction into goal(s) using the map's goal catalog
     (Jev choice when the match is not exact).
  2. Plan a route over the map graph (deterministic lookup/BFS with
     guards/preconditions), using playbooks for game-specific setup
     knowledge.
  3. Execute step by step: before/after snapshots, verify destination
     screen (map predicates + Jev check when needed), retry/recover via
     Jev candidate selection for expected dialogs/modals.
  4. Stop at handoff points or when confidence is low/unmapped; return
     handoff packet.
  5. Always write trace and return compact summary + trace path.
- Low-level commands for the LLM to drive directly after handoff or
  inspection: `snapshot`, `act`, `state`, `screenshot`, `map show/add`,
  `trace view`.
- `gh-driver explore [--safe]` — systematic mapping pass: walks mapped
  safe actions, discovers new screens/edges, uses Jev to label/classify
  unknown screens, records candidates for map; skips external/unsafe
  actions.
- `gh-driver map coverage` — compares the static inventory (routes,
  screen composables, `testTag`s extracted from source) against mapped
  screens/actions and prints gaps.

### 3. Screen map and playbooks

- `tools/gh-driver/map/guildhall.json` — versioned graph:
  - `screens`: `id`, `match` (root testTags, route, text hints),
    `handoff` flag/reason, `notes`.
  - `actions`: `from`, `label`, `selector` (`testTag` first; dynamic
    patterns e.g. `risk_bot_level_*`), optional `value`/input recipe,
    `to`, `expect`, `guards`, `safe_for_explore`.
  - `goals`: instruction aliases → target screen/action chain. v1
    goals: for every catalog game, reach its pass-and-play lobby with
    default config/default player count, start the match, and hand off
    at match entry.
- `tools/gh-driver/playbooks/<game>.md` + optional JSON — game mechanics
  facts the router and LLM need: phases, controls/testTags, setup fields,
  handoff points (e.g. Risk: after lobby start, stop before first move),
  and how to summarize state.
- Map is seeded from source (routes/screens/`testTag`s) and validated by
  actual runs; new entries learned by `explore` or recorded when the LLM
  solves an unmapped screen (`map add`). Every route in the map is
  verified by a smoke run. v1 map scope: hub, launcher, pass-and-play
  setup/match-entry for all catalog games; nearby/online mapped later.
- Selectors are `testTag`-first (language-independent). v1 pins the app
  UI to English; text-fallback selectors are English and Persian parity
  is deferred.

### 4. Jev integration (`tools/gh-driver/jev.py`)

- Configurable endpoint/model; default Zen `jev-1.13-free` via
  `/inference/systemone/v1/systemone`, JSON body.
- Text or JSON state; images attached as inline base64 `assets` with
  `<image-N>` references; screenshots resized/padded to accepted
  dimensions before sending.
- Used for typed decisions only:
  - instruction → goal (choice over goal catalog),
  - current screen verification/classification (choice/boolean),
  - unexpected UI: pick next action from candidates or dismiss (choice),
  - visual element localization when no semantic selector exists (`box`),
  - confidence-gated: below threshold or uncertain → handoff to LLM.
- Latency expected ~0.7–0.8 s per call; router batches related questions
  in one request and only calls Jev at decision points, not per tap.
- Calls and answers are logged in the trace.

### 5. Handoff to the LLM

Triggered when: route completes at a `handoff` screen (e.g. in-match
Risk decision), a screen is unmapped, an action fails/verification is
uncertain, or the caller asks to stop. Output includes a clear marker
(`status: "needs_llm"`), reason, current screen/structured state,
annotated screenshot path, trace path, and candidate/suggested actions
with Jev confidence. The LLM then continues with `act`/low-level
commands or decides gameplay, and may record newly learned transitions.

### 6. Trace and visualization

Each session directory contains: `trace.jsonl` (timestamp, command,
selector, Jev question/answer/confidence, before/after screen, duration),
per-step PNGs (raw + annotated with numbered boxes), and a generated
self-contained `trace.html` timeline for human viewing. `run` output is
compact text/JSON plus the trace directory path.

### 7. Safety and credentials

- Tool targets debug builds only on the disposable `dow480` emulator
  profile; refuses if the emulator is owned by another process, and
  verifies the package is debuggable.
- Explorer and router never trigger online/nearby invitations, room
  creation that notifies others, voice calls, external links, payments,
  permission grants, or account/data changes unless the explicit
  instruction names them; maps may list these screens as external leaves.
- API key read from `OPENCODE_API_KEY` or untracked user config; never
  logged or committed.

## Milestones

1. **Driver handshake + core commands**: instrumentation server with
   `ping`/`snapshot`/`act`/`screenshot` working against installed debug
   APK on device/emulator; host client.
2. **CLI + map + router**: map schema, goals for hub → launcher → Risk
   pass-and-play lobby → in-match handoff, Jev client, trace + HTML
   viewer, handoff packet. Demo: one instruction reaches Risk in-match in
   seconds.
3. **v1 coverage + playbooks**: systematic map for hub, launcher, and
   pass-and-play setup → match entry for every catalog game (default
   config/player count), `explore` and coverage report, playbooks for
   each game; verified smoke routes. Nearby/online/more screens follow
   incrementally.
4. **Iterate with real usage**: record gaps, tune Jev thresholds and
   screenshot sizing, add game state adapters where needed.

## Success criteria

- From app home, `gh-driver run "start a 3-player pass-and-play Risk
  game with 2 medium bots"` reaches the in-match decision point and
  returns a handoff packet in a few seconds (excluding one-time
  build/install/instrumentation startup), with trace + screenshots.
- `map coverage` shows hub, launcher, and pass-and-play setup →
  match entry mapped and smoke-verified for every catalog game using
  defaults; knowledge of each game's playbook available on handoff.
- Default-port paths such as "start default pass-and-play <game>" work
  for every catalog game; multiplayer live matches remain outside v1.
- Any unmapped or uncertain step yields a clean handoff rather than a
  wrong tap, with enough context for the LLM to continue.

## Decisions made (calls)

- Driver lives in `androidTest` using `createAndroidComposeRule` rather
  than adding a debug product service, keeping the main source set
  untouched; debug build has the needed test dependencies.
- Host tooling in Python 3 (stdlib + Pillow), matching existing
  `tools/` scripting.
- Jev defaults to free `jev-1.13-free` via Zen JSON API; Go `jev-1.14`
  is a config fallback.
- Trace format JSONL + PNG + generated HTML; returned to LLM as paths and
  compact summary.
- Safety allowlist for exploration; external/network/irreversible actions
  require explicit instruction.
- v1 scope: pass-and-play with defaults/default player count per catalog
  game only; no live nearby/online matchmaking.
- Emulator-only on `dow480` with a disposable profile; refuse if the
  emulator is in use by another process/session.
- English-only v1 UI with `testTag`-first selectors.
- `reset` is an in-process activity restart; data wipe is an explicit
  host `--clean` for the disposable emulator profile only.
- Align debug `applicationIdSuffix = ".debug"` if the branch lacks it,
  and verify debuggability instead of relying on the package name alone.

## Left to the builder

- Exact Compose test APIs to enumerate the semantics tree and invoke
  actions off the main thread, and how to expose route/backstack and
  ViewModel state from inside the instrumentation process.
- Map JSON schema field names and selector syntax details.
- HTML trace viewer styling and CLI output formatting.
- Thresholds for Jev confidence and retry/backoff behavior.
- How `explore` prioritizes screens and deduplicates candidates.
