# GuildHall Agent Driver

Host-side tooling and an on-device instrumentation server for driving the GuildHall Android app on the disposable `dow480` emulator. The driver performs mapped navigation to a known handoff screen (for example, a game's match entry) and then hands off to an LLM or a human with a screenshot, UI snapshot, and structured trace.

## Setup

### Prerequisites

- Android SDK at `/data/android-sdk/sdk` (adb defaults to `/data/android-sdk/sdk/platform-tools/adb`; Gradle resolves the SDK from `local.properties`).
- AVD `dow480` (serial `emulator-5554`) treated as disposable. The driver refuses to touch a foreign emulator/device.
- Debug build prerequisites in the project root: `local.properties` and `debug.keystore`.
- Python 3 with Pillow (`PIL`) installed for screenshots/traces.
- Debug APK artifacts built under:
  - `app/build/outputs/apk/debug/app-debug.apk`
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`

### Jev (LLM) configuration

The optional Jev vision-language fallback is configured by either:

- `OPENCODE_API_KEY` environment variable, or
- `~/.config/guildhall-driver/config.json`:

```json
{"opencode_api_key": "..."}
```

Never commit or print this key; CLI output and traces redact known secrets. Default model is `jev-1.13-free`. Missing keys degrade gracefully in `run` and `explore` (mapped routes and exploration still work; Jev fallback is disabled with a warning on stderr), and `locate` fails before connecting to the driver with a clear missing-key error.

### Start the driver service

```bash
cd <repo root>
PYTHONPATH=tools/gh-driver python3 -m gh_driver serve --build --clean
```

- `--build` runs `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest` first.
- `--clean` clears the debug app's data (`pm clear`) only on the owned `dow480` AVD.
- The emulator is launched with `-no-snapshot-save -gpu lavapipe` (lavapipe avoids host software-renderer crashes on this AVD).
- On startup the service installs both APKs, verifies the debug package is debuggable, forwards host port `47653` to the device, spawns `am instrument` for `AgentDriverServerTest`, and prints `{"status":"ready","port":47653}`.
- Service state is recorded in `/tmp/guildhall-driver-service.json`.

Stop it with:

```bash
PYTHONPATH=tools/gh-driver python3 -m gh_driver stop
```

### Host tests and live smoke

```bash
PYTHONPATH=tools/gh-driver python3 -m unittest discover -s tools/gh-driver/tests -t tools/gh-driver -v
GH_DRIVER_LIVE_GAMES=1 PYTHONPATH=tools/gh-driver python3 -m unittest tests.test_live_games -v
```

The live smoke test is gated on `GH_DRIVER_LIVE_GAMES=1`; it boots a clean emulator profile per catalog game, runs the mapped pass-and-play route, and checks handoff screen, reason, and navigation duration.

## Commands

All commands are run with `PYTHONPATH=tools/gh-driver python3 -m gh_driver <command>`.

| Command | Purpose |
| --- | --- |
| `serve [--build] [--clean]` | Start emulator + instrumentation driver service and stay alive. |
| `stop` | Ask the running service to shut down and clean up its process/emulator. |
| `run "<instruction>" [--trace-dir DIR] [--no-jev] [--json]` | Route an instruction through the map (with Jev fallback) and print handoff/completion output. |
| `snapshot [--screenshot [--out PATH.png]] [--json]` | Fetch the current Compose semantics snapshot (node tags, text, descriptions, bounds, enabled/clickable). With `--screenshot`, the server also returns `png_base64`; the CLI decodes it and writes the PNG to `--out` (default `snapshot.png`), printing `screenshot=<path> bytes=<N>` or, with `--json`, replacing `png_base64` with `screenshot_path` and `screenshot_bytes`. Without `--screenshot`, output is unchanged. |
| `state` | Fetch driver state (`package`, `activity`). |
| `screenshot --out PATH.png` | Save a raw PNG screenshot from the device. |
| `act [--op OP] [--test-tag TAG \| --text TEXT] [--value VAL] [--direction up\|down] [--x X --y Y]` | Perform a low-level action. Ops: `click` (default), `type`, `back`, `scroll_to`, `swipe`, `tap`. |
| `locate "<target>" [--json]` | Ask Jev to locate a target in a screenshot and return a normalized box + suggested `act --op tap`. Requires `box` question support from the Jev gateway/model; the current `jev-1.13-free` gateway rejects `box` questions with HTTP 400 `api_usage_error` ("Invalid request."), so `locate` fails cleanly with a message directing you to `screenshot` + `act --op tap` or map selectors. |
| `map coverage [--json]` | Compare the map against static Kotlin source inventory (tags, routes, games, screens, goals). |
| `map show` | Print the current map JSON. |
| `map add-action --from-screen S --label L --selector-json JSON --expect-screen S [--to-screen S] [--op OP] [--id ID] [--safe \| --no-safe]` | Append a validated action to the map JSON atomically. `--selector-json` must be a non-empty object using only `testTag`, `testTagPrefix`, `text`, `textContains`, `contentDescription`; `--op` must be one of `click` (default), `type`, `back`, `wait`, `scroll_to`, `swipe`, `tap`. Defaults to `safe_for_explore: true` (`--no-safe` sets it false) and derives a unique action id when `--id` is omitted. Invalid selectors/ops or references exit 1 without modifying the map or leaving temp files. |
| `explore [--out PATH] [--max-steps N] [--json]` | Walk mapped safe actions from the currently displayed mapped screen using a live driver. For each action with `safe_for_explore` and no unsafe substrings: resolve the selector against the current snapshot, act, snapshot, and identify the destination; unknown destinations are recorded as candidates (with visible tags/text, optional Jev label, and an annotated screenshot) and exploration returns via `back` to continue; known destinations are added to `visited`. Writes the candidates JSON list atomically to `--out` (default `tools/gh-driver/map/candidates.json`), stopping after `--max-steps` (default 50) with `stopped_reason`; never edits `guildhall.json`. Uses a temporary trace directory (`guildhall-explore-*`) printed as `trace_dir`, and leaves existing candidates untouched if the initial snapshot fails. |

### `run` examples

```bash
PYTHONPATH=tools/gh-driver python3 -m gh_driver run "start default pass-and-play risk_world" --trace-dir traces
PYTHONPATH=tools/gh-driver python3 -m gh_driver run "play chinatown_1965" --json --no-jev
PYTHONPATH=tools/gh-driver python3 -m gh_driver snapshot --json | head -c 400
PYTHONPATH=tools/gh-driver python3 -m gh_driver act --test-tag game_card_risk_world
PYTHONPATH=tools/gh-driver python3 -m gh_driver act --op scroll_to --test-tag game_card_shelem_classic
PYTHONPATH=tools/gh-driver python3 -m gh_driver map coverage
```

## Handoff output format

`run` prints a short summary by default:

```text
steps=3 elapsed=4.21s
[HANDOFF] status=needs_llm reason=handoff:match_entry_risk_world screen=match_entry_risk_world screenshot=<trace>/step_03_annotated.png trace=<trace dir>
```

`status` is `needs_llm` (handoff) or `completed` (route finished without a handoff screen). Common `reason` values:

- `handoff:<screen_id>` — reached a screen marked `handoff: true` (e.g. `handoff:match_entry_risk_world`).
- `goal_uncertain` — instruction could not be matched to a mapped goal.
- `screen_unmapped` / `screen_ambiguous` — current screen matches no/too many mapped screens.
- `action_failed:<code>`, `selector_not_found`, `ambiguous_selector`, `not_clickable`, `unexpected_screen`, `route_mismatch`, `jev_error:<code>` — route/action problems.

`--json` emits a single JSON object with `status`, `reason`, `screen_id`, `trace_dir`, `screenshot_path`, `steps` (action, selectors, screen_before/after, duration, fallback), `state`, `candidates` (visible clickable nodes for the LLM/human), `instruction`, and `elapsed_s`.

## Trace layout

`run --trace-dir <root>` creates `<root>/<YYYYmmdd-HHMMSS>/` (default root: `./traces`) containing:

- `trace.jsonl` — newline-delimited command/Jev records with sanitized requests/responses, timings, and before/after screen names.
- `step_NN_raw.png` and `step_NN_annotated.png` — raw and numbered-box annotated screenshots for each observation.
- `handoff_NN_annotated.png` — screenshot captured at handoff if not already captured.
- `trace.html` — self-contained HTML report with request/response panels and screenshot gallery.

Secrets/API keys are redacted before writing traces and CLI output.

## Safety boundaries

- **Emulator ownership:** refuses to start if AVD `dow480` is running in another process, the `emulator-5554` serial is already attached without driver ownership, or a live lock belongs to another PID. Never kills a foreign emulator; stops only processes/emulators it started.
- **Debug package only:** verifies `com.aistudio.applet.augdtl.debug` is debuggable before launching instrumentation.
- **Disposable profile:** `--clean` clears app data only for the owned `dow480` AVD.
- **Selector safety:** selectors containing unsafe substrings (`online`, `nearby`, `invite`, `call`, `purchase`, `delete`, `sign_out`, `permission`) are rejected as unsafe for exploration/Jev fallback; the v1 map has no online/nearby goals. Catch-all nodes are excluded from Jev fallback.
- **Bounded automation:** mapped actions execute only from the expected screen; unexpected/ambiguous screens, failed actions, or LLM uncertainty produce a handoff (`needs_llm`) rather than blind clicking. Screen identification only considers visible nodes (non-zero on-screen bounds, not hidden), so a clipped outgoing transition cannot be mistaken for the destination handoff screen.
- **No credential leakage:** API keys are never printed, and trace/CLI JSON redacts sensitive keys.

## Adding map entries incrementally

The map lives at `tools/gh-driver/map/guildhall.json` with three sections: `screens`, `actions`, `goals`.

1. **Observe live:** start the service, navigate with `snapshot`/`act`, and record stable `testTag`s (preferred over text), bounds, and unique screen markers.
2. **Add a screen:** give it `title`, optional `game_id`/`route`, `testTagsAll` (best for a unique multi-tag signature), `testTagsAny`, `textAny`, `handoff`, and `handoff_reason` (e.g. `match_entry`). Identification ignores clipped/hidden nodes (zero bounds or `visible: false`), so the destination's tags must be visibly laid out in the handoff snapshot. Use `testTagsAll` with two or more distinctive tags when a screen can share a snapshot with another visible screen.
3. **Add actions:** each action needs `id`, `from_screen`, `label`, `op` (`click`, `type`, `back`, `wait`, `scroll_to`, `swipe`, `tap`), `selector` (`testTag`, `testTagPrefix`, `text`, `textContains`, `contentDescription`), optional `value`, `to_screen`, `expect_screen`, and `safe_for_explore`. Use a `scroll_to` step before clicking cards that are offscreen in a scrollable list. Add actions atomically from the CLI with validation, for example:

   ```bash
   PYTHONPATH=tools/gh-driver python3 -m gh_driver map add-action \
     --from-screen home --label "Open Settings" \
     --selector-json '{"testTag": "home_settings_btn"}' \
     --expect-screen settings
   ```

   `--op` defaults to `click`; `--no-safe` marks an action as not safe for `explore`; unknown selector keys or ops and invalid screen references are rejected with exit 1 without changing the map. Add a selectorless action by editing the JSON only if its op is selectorless (`back`, `swipe`, `tap`, `wait`).
4. **Add a goal:** `play_default_<game_id>` with `aliases` (`start default pass-and-play <game_id>`, `play <game_id>`), ordered `steps` from `home` through the handoff screen, and `handoff_screen` equal to the last step's `expect_screen`.
5. **Add a playbook:** `tools/gh-driver/playbooks/<game_id>.md` documenting mode/defaults, entry screen/handoff point, key testTags, phases/mechanics summary, and handoff reason.
6. **Verify:** run `python3 -m gh_driver map coverage`, `map show`, the host suite (`tests.test_map_v1` validates map structure, safe selectors, playbooks, and zero unmapped catalog games), then the gated live smoke test.
