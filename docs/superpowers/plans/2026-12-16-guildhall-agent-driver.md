# GuildHall Agent Driver Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a debug-only driver server inside GuildHall and a host CLI/router that navigates the app from a mapped screen graph in seconds, using Jev for typed fuzzy decisions, returning traces and handing control back to the LLM at match entry or when uncertain.

**Architecture:** An Android instrumented test (`androidTest`) runs the real Compose app in-process and serves a newline-delimited JSON protocol (`ping`, `snapshot`, `act`, `state`, `screenshot`, `reset`, `shutdown`) over a forwarded localhost port. A Python package `tools/gh-driver` manages the `dow480` emulator and instrumentation, holds a JSON screen/action/goal map plus game playbooks, plans and executes routes deterministically, calls the free Jev decision model (`jev-1.13-free`) for fuzzy choice/boolean/box decisions, writes JSONL+PNG+HTML traces, and stops with a handoff packet when a handoff screen or uncertainty is reached.

**Tech Stack:** Kotlin + Jetpack Compose UI Test (`createAndroidComposeRule`), Android instrumentation runner, Python 3.12 stdlib + Pillow, Jev System One HTTP API.

**Spec:** `docs/superpowers/specs/2026-12-16-guildhall-agent-driver-design.md`

## Global Constraints

- Target only the `dow480` AVD (`emulator-5554`) with a fresh/disposable profile; refuse to start/use it if another process or session owns it.
- Target debug builds only: debug `applicationIdSuffix = ".debug"`, package `com.aistudio.applet.augdtl.debug`; verify package is debuggable.
- English UI only in v1; selectors are `testTag`-first, with text/contentDescription fallbacks.
- Never trigger live nearby/online matches, room creation that notifies others, invitations, voice calls, purchases, external links, permission grants, or account changes unless an explicit instruction names them; explorer skips them.
- v1 goals cover hub → launcher → pass-and-play lobby with default config/default player count → match entry for all catalog games: `chinatown_1965`, `risk_world`, `terraforming_mars`, `dead_of_winter`, `shelem_classic`, `hokm_classic`, `hearts_classic`, `haft_khabis`.
- Jev: endpoint `https://opencode.ai/inference/systemone/v1/systemone`, default model `jev-1.13-free`, JSON body with inline images as `assets` (`{"<image-1>": {"type": "image", "format": "png", "data_base64": "..."}}`), reference strings `<image-1>` in state, resized so max(width, height) ≤ 1280. Multipart is rejected by this gateway.
- API key from `OPENCODE_API_KEY` or `~/.config/guildhall-driver/config.json` (`{"opencode_api_key": "..."}`); never in the repo, logs, traces, or error messages.
- Host tool code lives in `tools/gh-driver`; Python 3 stdlib + Pillow only; tests run with `PYTHONPATH=tools/gh-driver python3 -m unittest discover -s tools/gh-driver/tests -t tools/gh-driver -v`.
- Traces stay local under the session trace directory (`trace.jsonl`, PNGs, `trace.html`).
- No commits unless the user asks; task steps show commit messages for when committing is desired.

## Review Focus

- **Duplicate/ambiguous selector match:** if two visible nodes match an action selector (e.g. repeated "Start"/"Play"), the router must not tap the first one; it hands off with `ambiguous_selector` and sends no action.
- **Disabled or hidden control:** if the resolved node is `enabled: false` or not clickable, hand off with `not_clickable` rather than tapping or falling back to coordinates.
- **Unexpected overlay/dialog mid-route:** if an extra screen (resume banner, update prompt, sheet) appears, do not continue blindly; either a mapped action resolves it or the router hands off with the current snapshot.
- **Emulator already owned / stale lock:** if `dow480` or `emulator-5554` is held by another process or the lock file names a live PID not owned by this driver, refuse with a clear error and never kill it.
- **Jev failure or bad image size:** HTTP error, timeout, or unparseable response, or an image above accepted dimensions, must fail closed to handoff (or be resized first); never send wrong taps.

---

### Task 1: Python package, ADB wrapper, and emulator ownership guard

**Files:**
- Create: `tools/gh-driver/gh_driver/__init__.py`
- Create: `tools/gh-driver/gh_driver/adb.py`
- Create: `tools/gh-driver/gh_driver/emulator.py`
- Create: `tools/gh-driver/tests/__init__.py`
- Create: `tools/gh-driver/tests/test_adb.py`
- Create: `tools/gh-driver/tests/test_emulator.py`
- Modify: `app/build.gradle.kts:53-57` (add `applicationIdSuffix = ".debug"` in `debug` block)

**Interfaces:**
- Consumes: none.
- Produces:
  - `gh_driver/adb.py`: `class AdbError(RuntimeError)`, `class Adb(adb_path: str = "/data/android-sdk/sdk/platform-tools/adb", serial: str | None = None, runner: Callable[..., subprocess.CompletedProcess] = subprocess.run)` with `devices() -> list[tuple[str, str]]`, `forward(local_port: int, remote_port: int) -> None`, `install(apk_path: str) -> None`, `shell(*args: str) -> str`, `package_debuggable(package: str) -> bool`.
  - `gh_driver/emulator.py`: `class EmulatorInUseError(RuntimeError)`, `class EmulatorManager(adb: Adb, avd: str = "dow480", serial: str = "emulator-5554", avd_home: Path = Path.home() / ".android" / "avd", lock_path: Path = Path("/tmp/guildhall-driver-dow480.json"), *, list_processes: Callable[[], list[str]] = ..., popen: Callable[..., Any] = subprocess.Popen, sleep: Callable[[float], None] = time.sleep, boot_timeout_s: float = 180.0)` with `ensure_running() -> None`, `stop() -> None`, `is_owned() -> bool`.

- [ ] **Step 1: Add the debug application ID suffix**

In `app/build.gradle.kts`, inside `buildTypes { debug { ... } }`, add `applicationIdSuffix = ".debug"` after the signingConfig line. Do not change release.

- [ ] **Step 2: Write failing ADB tests**

`tools/gh-driver/tests/test_adb.py` covers: `devices()` parses `emulator-5554\tdevice` and ignores `List of devices attached`; `shell` builds `[adb, "-s", serial, "shell", *args]` and strips output; `package_debuggable("com.aistudio.applet.augdtl.debug")` returns True only when `dumpsys package` output contains `DEBUGGABLE`; `AdbError` on non-zero return code. Use a fake `runner` recording calls and returning `subprocess.CompletedProcess`.

- [ ] **Step 3: Run tests to verify failure**

Run: `PYTHONPATH=tools/gh-driver python3 -m unittest discover -s tools/gh-driver/tests -t tools/gh-driver -p test_adb.py -v` from repo root. Expected: import error / missing module.

- [ ] **Step 4: Implement `adb.py`**

Implement with `subprocess.CompletedProcess`, raising `AdbError` with sanitized stderr/message (never include env/keys).

- [ ] **Step 5: Write failing emulator tests**

`tools/gh-driver/tests/test_emulator.py` covers:
- refuses (`EmulatorInUseError`) when `list_processes()` contains a command line with `emulator`/`qemu-system` and `dow480` and lock file is absent or references another live PID;
- refuses when `adb.devices()` already lists `emulator-5554` and lock file is not owned by this process;
- removes a stale lock whose PID is dead, then starts emulator via injected `popen` with args containing `-avd`, `dow480`, `-no-snapshot-save`, waits until `adb.shell("getprop", "sys.boot_completed") == "1"`, writes lock JSON `{"pid": <own pid>, "serial": "emulator-5554"}`;
- `stop()` only kills a process it started (records `popen` handle PID) and deletes its lock; no kill when not owned.

- [ ] **Step 6: Run tests to verify failure**

Run standard discover filtered to `test_emulator`. Expected: FAIL (module missing).

- [ ] **Step 7: Implement `emulator.py`**

Use `os.getpid()` ownership in lock JSON. `is_owned()` returns True only if lock exists, JSON pid == `os.getpid()`, and a process with that pid exists (`os.kill(pid, 0)`). `ensure_running()` checks ownership first, then other owners, stale lock cleanup, existing `emulator-5554` device refusal, then starts emulator and polls boot. `stop()` terminates only a handle it started in this instance.

- [ ] **Step 8: Run all host tests**

Run: `PYTHONPATH=tools/gh-driver python3 -m unittest discover -s tools/gh-driver/tests -t tools/gh-driver -v`
Expected: all PASS.

---

### Task 2: Driver client protocol and trace session

**Files:**
- Create: `tools/gh-driver/gh_driver/client.py`
- Create: `tools/gh-driver/gh_driver/trace.py`
- Create: `tools/gh-driver/tests/test_client.py`
- Create: `tools/gh-driver/tests/test_trace.py`

**Interfaces:**
- Consumes: none.
- Produces:
  - `gh_driver/client.py`: `class DriverError(RuntimeError)` with `code: str` attribute; `class DriverClient(host: str = "127.0.0.1", port: int = 47653, timeout: float = 30.0)` with `connect() -> None`, `close() -> None`, `request(cmd: str, **params: Any) -> dict[str, Any]`, `ping() -> dict[str, Any]`, `snapshot(screenshot: bool = False) -> dict[str, Any]`, `act(action: dict[str, Any]) -> dict[str, Any]`, `state() -> dict[str, Any]`, `screenshot() -> bytes`, `reset() -> dict[str, Any]`, `shutdown() -> None`.
  - `gh_driver/trace.py`: `class TraceSession(directory: Path, enabled: bool = True)` with `record(command: str, request: dict, response: dict, *, duration_ms: int, screen_before: str | None = None, screen_after: str | None = None) -> None`, `record_jev(question: dict, response: dict, *, duration_ms: int) -> None`, `save_png(name: str, data: bytes) -> Path`, `annotate(png_bytes: bytes, nodes: list[dict], name: str) -> Path`, `render_html(title: str = "") -> Path`, attribute `directory: Path`.

**Wire protocol:** client sends one JSON object per line `{"cmd": <name>, ...params}`; server replies one JSON line `{"ok": true, ...}` or `{"ok": false, "error": {"code": "...", "message": "..."}}`. Client raises `DriverError(code, message)` on `ok: false`; `DriverError("transport", ...)` on socket/JSON failures. `screenshot` expects `{"ok": true, "png_base64": "..."}` and returns decoded bytes.

- [ ] **Step 1: Write failing client tests**

Use a `socketserver.ThreadingTCPServer` fake in a fixture answering newline JSON. Assert `ping()` sends `{"cmd":"ping"}`, `snapshot()` returns nodes list, `act({"op":"click","selector":{"testTag":"x"}})` sends action fields, `ok:false` raises `DriverError` with code, malformed reply raises `DriverError("transport")`, `screenshot()` decodes PNG bytes.

- [ ] **Step 2: Run tests to verify failure**

Expected: module missing / FAIL.

- [ ] **Step 3: Implement `client.py`**

Use `socket.create_connection`, a buffered file (`sock.makefile("rwb")` or text) with `\n` framing; set timeout; JSON `ensure_ascii=False`.

- [ ] **Step 4: Write failing trace tests**

Assert: `record()` appends one JSON line with command/request/response/duration/screens; `record_jev()` sanitizes any `authorization`/`api_key` fields; `save_png()` writes bytes; `annotate()` outputs same dimensions as input PNG and modifies pixels inside the first node's box bounds (create a solid-color 100x100 PNG via Pillow, node bounds `[10,10,40,40]`); `render_html()` creates `trace.html` containing the command names and image references, and never contains a fake API key.

- [ ] **Step 5: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 6: Implement `trace.py`**

Use Pillow `ImageDraw.rectangle` + `text` with numbered labels; HTML is a simple static page referencing relative PNG filenames in the session directory.

- [ ] **Step 7: Run host tests**

Expected: all PASS.

---

### Task 3: Android instrumentation driver server and service lifecycle

**Files:**
- Create: `app/src/androidTest/java/com/example/driver/AgentDriverServerTest.kt`
- Create: `tools/gh-driver/gh_driver/service.py`
- Create: `tools/gh-driver/tests/test_service.py`
- Create: `tools/gh-driver/tests/test_live_driver.py`

**Interfaces:**
- Consumes: `Adb`, `EmulatorManager` (Task 1), `DriverClient`, `DriverError` (Task 2).
- Produces:
  - Kotlin class `com.example.driver.AgentDriverServerTest` with `@get:Rule val rule = createAndroidComposeRule<MainActivity>()`, one `@Test fun serveDriver()` that listens on TCP `127.0.0.1:47653` and processes commands on the test thread until `{"cmd":"shutdown"}`.
  - `gh_driver/service.py`: `class DriverService(project_root: Path, adb: Adb | None = None, emulator: EmulatorManager | None = None, host_port: int = 47653, remote_port: int = 47653, avd: str = "dow480")` with `build() -> None`, `install() -> None`, `start(*, build: bool = False, clean: bool = False) -> DriverClient`, `stop() -> None`. Package constants `DEBUG_PACKAGE = "com.aistudio.applet.augdtl.debug"`, `TEST_RUNNER = "com.aistudio.applet.augdtl.debug.test/androidx.test.runner.AndroidJUnitRunner"`, `TEST_CLASS = "com.example.driver.AgentDriverServerTest"`.

**Server command shapes:**
- `ping` → `{"ok":true,"package":"com.aistudio.applet.augdtl.debug","version":1}`.
- `snapshot` → `{"ok":true,"width":<int>,"height":<int>,"nodes":[{"index":<int>,"testTag":<str|null>,"text":<str|null>,"contentDescription":<str|null>,"role":<str|null>,"enabled":<bool>,"clickable":<bool>,"selected":<bool>,"bounds":[l,t,r,b]}]}` (merged tree; include nodes having at least one non-null tag/text/description; `bounds` from `boundsInRoot` rounded to Int).
- `act` params `{"op":"click"|"type"|"back"|"wait"|"scroll_to"|"swipe"|"tap","selector":{...},"text":<str>,"direction":"up"|"down","x":<float>,"y":<float>,"timeout_ms":<int>}`; selector keys `testTag`, `testTagPrefix`, `text`, `textContains`, `contentDescription`. `scroll_to` calls `performScrollTo()` on the selected node; `swipe` performs `performTouchInput { swipeUp()/swipeDown() }` on the screen width center (use when a target is not composed yet); `tap` clicks normalized coordinates `x`,`y` in `[0,1]` on the root node via `performTouchInput { click(Offset(x * width, y * height)) }`. Returns `{"ok":true,"duration_ms":<int>}` or `{"ok":false,"error":{"code":"selector_not_found"|"ambiguous_selector"|"not_clickable"|"timeout"|"bad_request","message":"..."}}`.
- `state` → `{"ok":true,"package":DEBUG_PACKAGE,"activity":"com.example.MainActivity"}`.
- `screenshot` → `{"ok":true,"png_base64":"..."}` from `InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()` compressed PNG.
- `reset` → restarts activity via `rule.activityRule.scenario.recreate()` (or finish/launch via scenario) and returns `{"ok":true}` without clearing app data.
- `shutdown` → `{"ok":true}` then closes server and ends test.

Implementation notes: socket I/O thread puts `(JSONObject, CompletableFuture<JSONObject>)` on a `LinkedBlockingQueue`; test method drains queue calling Compose test APIs and completes futures. Resolve selector matcher over `rule.onAllNodes(matcher, useUnmergedTree = false)` using `fetchSemanticsNodes()`; `fetchSemanticsNodes().size`: 0 → `selector_not_found`, >1 → `ambiguous_selector`; for click verify `SemanticsActions.OnClick` present and not `SemanticsProperties.Disabled` else `not_clickable`; call `onNode(matcher).performClick()` / `performTextInput`; after action call `rule.waitForIdle()`. `text` matches `SemanticsProperties.Text` joined strings exactly; `textContains` substring; `testTagPrefix` startsWith. Use `org.json.JSONObject`/`JSONArray` (Android built-in). Shutdown closes `ServerSocket`.

- [ ] **Step 1: Write failing live driver test**

`tools/gh-driver/tests/test_live_driver.py` with `@unittest.skipUnless(os.environ.get("GH_DRIVER_LIVE") == "1", "live emulator test")`: start `DriverService(Path(__file__).resolve().parents[3])`, `client = service.start(build=True, clean=True)`, assert `client.ping()["package"] == DEBUG_PACKAGE`, `snap = client.snapshot()` has `nodes` containing a node with `testTag == "guildhall_home_screen"`, call `client.screenshot()` starts with PNG magic `\x89PNG`, call `client.reset()`, `client.shutdown()`, `service.stop()` in `finally`.

- [ ] **Step 2: Run live test to verify failure**

Run: `cd /data/game/GuildHall/.claude/worktrees/magical-spence-ca0cfb && GH_DRIVER_LIVE=1 PYTHONPATH=tools/gh-driver python3 -m unittest tests.test_live_driver -v`
Expected: FAIL (driver server missing).

- [ ] **Step 3: Implement `AgentDriverServerTest.kt`**

Implement command loop and semantics helpers as specified. Use a background daemon thread accepting one connection at a time and reading lines; always send exactly one response line per request. Do not log the payload bodies to logcat.

- [ ] **Step 4: Write failing service tests (unit, no emulator)**

`test_service.py` with fake `Adb` and fake `EmulatorManager` and fake process: `start()` calls `emulator.ensure_running()`, `adb.install` for both APKs after `build()` when requested, `adb.forward(47653, 47653)`, spawns `am instrument` with exact runner/class args, polls `client.ping()` via injected client factory until success, raises on timeout; `clean=True` runs `pm clear com.aistudio.applet.augdtl.debug` only when `emulator.avd == "dow480"` and ownership is held; `stop()` sends `shutdown`, terminates the `am instrument` process, stops emulator only if started by this service. `build()` invokes `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest` in `project_root`.

- [ ] **Step 5: Run service tests to verify failure**

Expected: FAIL (module missing).

- [ ] **Step 6: Implement `service.py`**

Use `subprocess.Popen` for `am instrument -w -e class com.example.driver.AgentDriverServerTest <TEST_RUNNER>`; keep handle; stream/drain stdout/stderr to avoid blocking; stop on shutdown.

- [ ] **Step 7: Run live driver test**

Run the live test command from Step 2. Expected: PASS on `dow480`; `guildhall_home_screen` appears in snapshot and PNG is valid.

---

### Task 4: Jev client and screenshot preparation

**Files:**
- Create: `tools/gh-driver/gh_driver/jev.py`
- Create: `tools/gh-driver/tests/test_jev.py`
- Create: `tools/gh-driver/tests/test_live_jev.py`

**Interfaces:**
- Consumes: none.
- Produces:
  - `gh_driver/jev.py`: `class JevError(RuntimeError)`; `DEFAULT_BASE_URL = "https://opencode.ai/inference/systemone/v1/systemone"`, `DEFAULT_MODEL = "jev-1.13-free"`; `load_api_key() -> str` (env `OPENCODE_API_KEY` then `~/.config/guildhall-driver/config.json` key `opencode_api_key`; raises `JevError("missing_api_key")`); `prepare_image(data: bytes, max_dim: int = 1280) -> tuple[bytes, str]` returns PNG bytes resized preserving aspect with `max(width, height) <= max_dim` and format `"png"`; `class JevClient(api_key: str | None = None, base_url: str = DEFAULT_BASE_URL, model: str = DEFAULT_MODEL, timeout: float = 20.0, http_post: Callable[[str, dict, dict, float], tuple[int, dict | str]] | None = None)` with `decide(state: str | dict | list, questions: dict[str, dict], images: list[bytes] | None = None) -> dict` returning `{"answers": {...}, "usage": {...}, "model": "..."}`.

**Request mapping:** When `images` non-empty, state becomes a list: if caller passed a list use it, if str/dict wrap as `[state]`, then append `"<image-1>"`, `"<image-2>"`, ... and set `assets` mapping each reference to `{"type": "image", "format": "png", "data_base64": <base64 of prepare_image(image)>}`. Send header `Authorization: Bearer <key>` and `Content-Type: application/json`. Use `urllib.request` with `json.dumps` body; default `http_post` performs the POST and returns `(status, parsed_json_or_text)`. Raise `JevError` with code `http_<status>` or `timeout`/`network`/`bad_response`; messages must not include the API key.

- [ ] **Step 1: Write failing Jev tests**

`test_jev.py`: `prepare_image` downsizes 2400x1080 PNG to long side 1280 and keeps aspect (`1280x576`); 480x800 stays 480x800; accepts JPEG input and outputs PNG. `decide()` without images sends JSON body `{model, state, questions}` with no `assets`, authorization header present (via fake `http_post` inspecting args). `decide()` with 2 images wraps state and adds `assets` with keys `<image-1>`, `<image-2>` and `data_base64` decodable, and no multipart. HTTP 400 `{"detail":{"error_type":"api_usage_error","message":"Invalid image dimensions."}}` raises `JevError` whose message contains `Invalid image dimensions` and not the API key. Timeout/URLError raises `JevError("timeout"/"network")`. `load_api_key()` prefers env over config file and never writes it.

- [ ] **Step 2: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 3: Implement `jev.py`**

Use Pillow `Image.open(io.BytesIO(data))`, convert RGB/RGBA as needed, `thumbnail`/`resize` with LANCZOS preserving ratio, save PNG bytes. Use `urllib.request.Request`/`urlopen` respecting proxy env.

- [ ] **Step 4: Run unit tests**

Expected: PASS.

- [ ] **Step 5: Write and run live Jev test**

`test_live_jev.py` gated on `GH_DRIVER_JEV_LIVE=1`: use `load_api_key()`, send choice question with state `"Screen has buttons Pass and Play, Nearby, Online"` asking which starts local hotseat; assert `answers["choice"]["choice"] == "pass_play"`, `usage["opencode"]["billing_source"] == "free"` (if present); send generated 512x512 red-rectangle PNG as image and ask boolean `noul` "Is the rectangle red?"; assert probability > 0.5 and response status 200 accounting. Run: `GH_DRIVER_JEV_LIVE=1 PYTHONPATH=tools/gh-driver python3 -m unittest tests.test_live_jev -v`. Expected: PASS with `jev-1.13-free`.

---

### Task 5: Map store, screen identification, source inventory, and seed map

**Files:**
- Create: `tools/gh-driver/gh_driver/mapstore.py`
- Create: `tools/gh-driver/gh_driver/inventory.py`
- Create: `tools/gh-driver/map/guildhall.json`
- Create: `tools/gh-driver/tests/test_mapstore.py`
- Create: `tools/gh-driver/tests/test_inventory.py`

**Interfaces:**
- Consumes: none.
- Produces:
  - `gh_driver/mapstore.py`:
    - dataclasses `ScreenMatch(screen_id: str | None, candidates: list[str], matched_tags: list[str])`, `Action(id, from_screen, label, op, selector, value, to_screen, expect_screen, safe_for_explore)`, `Goal(id, aliases, steps, handoff_screen)`.
    - `class MapStore(screens: dict[str, dict], actions: list[Action], goals: dict[str, Goal])` with `load(path: Path) -> MapStore`, `to_dict() -> dict`, `validate() -> None` (raises `MapValidationError` for unknown screen/action refs, duplicate action ids, goal steps missing, handoff_screen unknown), `identify(snapshot: dict) -> ScreenMatch`, `find_action(action_id: str) -> Action`, `actions_from(screen_id: str) -> list[Action]`.
    - `resolve_selector(selector: dict, nodes: list[dict]) -> list[dict]` exact matching for keys `testTag`, `testTagPrefix`, `text`, `textContains`, `contentDescription`.
    - `UNSAFE_SELECTOR_SUBSTRINGS = ("online", "nearby", "invite", "call", "purchase", "delete", "sign_out", "permission")`; `is_unsafe_action(action: Action) -> bool` (True if selector/tag/label contains any unsafe substring).
  - `gh_driver/inventory.py`: `scan_inventory(source_root: Path) -> dict` returning `{"routes": list[str], "test_tags": list[str], "games": list[str]}` extracted from `GuildHallRoutes` constants and `testTag("...")` literals in `app/src/main/java`; `coverage_report(mapstore: MapStore, inventory: dict) -> dict` with counts/lists of mapped vs unmapped screens/goals per game id.

**Screen matching:** a screen matches if every tag in `testTagsAll` is present in snapshot node testTags, and (if `testTagsAny` non-empty) at least one is present, and (if `textAny` non-empty) at least one substring appears in any node text/contentDescription. Pick highest number of matched tags; if tie among ≥2 candidates, return `screen_id=None, candidates=[...]`; zero matches → `screen_id=None, candidates=[]`.

**Seed map (`map/guildhall.json`):** version 1, screens: `home` (testTagsAny `guildhall_home_screen`), launcher screens `launcher_<game>` (testTagsAll `game_launcher_<gameId>`), pass-and-play lobbies using known root tags: `risk_pnp_lobby`, `chinatown_pnp_lobby`, `mars_pass_play_setup`, `dow_pnp_lobby`, `shelem_pass_lobby_screen`, `hokm_pass_lobby_screen`, `hearts_pass_lobby_screen`, `haft_khabis_pass_lobby_screen`; launch actions using selectors discovered from source/live snapshot (pass-and-play card `mode_pass_and_play_card`); Risk goal `play_default_risk_world` with steps home → launcher → pass-and-play card → Risk lobby → `risk_start_pnp_match_btn`; lobby screens marked not handoff; Risk match-entry screen to be completed live in Task 8. Every selector must be a real testTag or English text from source.

- [ ] **Step 1: Write failing mapstore tests**

Fixtures with sample snapshots/nodes. Assert: load/validate round-trip; unknown action in goal fails validation; `identify` unique match, ambiguous tie (returns None + candidates), text fallback; `resolve_selector` testTag/text/textContains/testTagPrefix and duplicate nodes; `is_unsafe_action` detects `mode_online_card`, `mode_nearby_card`, invite/call tags and allows `mode_pass_and_play_card`.

- [ ] **Step 2: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 3: Implement `mapstore.py`**

Parse JSON into dataclasses; keep raw extra fields for future. Validation errors include offending id.

- [ ] **Step 4: Run mapstore tests**

Expected: PASS.

- [ ] **Step 5: Write failing inventory tests**

`test_inventory.py` writes a tiny temp source tree with `object GuildHallRoutes { const val HOME_HUB = "guildhall_home" ... }` and `.testTag("guildhall_home_screen")`; asserts `scan_inventory` extracts route strings and tags deduplicated; `coverage_report` reports unmapped route/tag lists and counts games found in `GameCatalog` ids from a temp file.

- [ ] **Step 6: Run inventory tests to verify failure**

Expected: FAIL.

- [ ] **Step 7: Implement `inventory.py`**

Regex-scan Kotlin source strings; game ids from `GameCatalog` `const val *_ID = "..."`; coverage maps screen match tags and action selectors into tag sets; report `mapped_tags`, `unmapped_tags`, `mapped_games`, `unmapped_games`.

- [ ] **Step 8: Write seed map and map validation test**

Create `map/guildhall.json` with home/launcher/lobby screens and launch actions for all 8 catalog games (known lobby root tags above, launcher tag `game_launcher_<id>`, pass-and-play selector `mode_pass_and_play_card`, Risk start selector `risk_start_pnp_match_btn`). Add test that `MapStore.load("map/guildhall.json").validate()` passes and that all 8 catalog game ids have a launcher screen and pass-and-play lobby screen.

- [ ] **Step 9: Run host tests**

Expected: all PASS.

---

### Task 6: Router engine with Jev fallback and handoff

**Files:**
- Create: `tools/gh-driver/gh_driver/router.py`
- Create: `tools/gh-driver/tests/test_router.py`
- Create: `tools/gh-driver/tests/fakes.py`

**Interfaces:**
- Consumes: `MapStore`, `Action`, `ScreenMatch`, `resolve_selector`, `is_unsafe_action` (Task 5); `DriverClient`, `DriverError` (Task 2); `JevClient`, `JevError` (Task 4); `TraceSession` (Task 2).
- Produces:
  - `gh_driver/router.py`: `@dataclass class RunResult(status: str, reason: str, screen_id: str | None, trace_dir: str, screenshot_path: str | None, steps: list[dict], state: dict, candidates: list[dict])` with `to_dict() -> dict`; `class Router(driver: DriverClient, mapstore: MapStore, jev: JevClient | None, trace: TraceSession, *, jev_confidence: float = 0.7)` with `run(instruction: str) -> RunResult`, `snapshot_annotated() -> tuple[dict, Path]`, and helper `_resolve_goal(instruction)`, `_identify(snapshot)`, `_execute_action(action, snapshot)`, `_handoff(reason, snapshot, state=None, candidates=None) -> RunResult`.

**Router behavior:**
1. Resolve goal: normalize instruction (lowercase, strip punctuation); exact alias or goal id match first; otherwise if Jev available ask `choice` over goal ids with criteria `{goal_id: "aliases joined"}` and use choice only if `confidence >= jev_confidence`; else handoff `goal_uncertain` with goal candidates.
2. Loop steps from goal: take snapshot, identify screen; if unknown/ambiguous ask Jev choice among known screen ids or `"unknown"` if Jev available and confident; else handoff `screen_unmapped`/`screen_ambiguous`.
3. If current screen is marked `handoff: true` or equals goal `handoff_screen` before next step → handoff reason `handoff:<screen_id>` (or screen's `handoff_reason`).
4. For next action: require `action.from_screen == current screen` else handoff `route_mismatch`; resolve selector on snapshot; if >1 matches handoff `ambiguous_selector` (never act); if 0 or node disabled/not clickable: if Jev available and action is safe, ask Jev choice among clickable safe nodes with criteria `{index_label: text/tag}`; if confident pick that node's testTag/text selector, else handoff `selector_not_found` / `not_clickable`; if unsafe never Jev-fallback → handoff.
5. Execute via `driver.act({"op": action.op or "click", "selector": ..., "text": action.value})`; on `DriverError` handoff `action_failed:<code>`. After snapshot, identify; if unknown/ambiguous use Jev as in 2; if expected screen differs from actual: handoff `unexpected_screen` (with actual + expected). Record trace entry per command with screen_before/after and duration; save raw + annotated PNG at start/end or per step.
6. On success reaching goal end or handoff screen: save annotated screenshot, `state = driver.state()` (best-effort), candidates = visible clickable node labels/tags, return `status="needs_llm"`, reason `handoff:<screen>`, `screenshot_path` set; completed route with no handoff screen returns `status="completed"`.
7. Any `JevError` during routing → handoff with `reason="jev_error:<code>"`. All handoffs include trace_dir.

- [ ] **Step 1: Create test fakes**

`tests/fakes.py`: `FakeDriver(script: list[dict])` where each `snapshot()` pops next scripted snapshot (or repeats last), `act()` records calls and optionally raises `DriverError`; `FakeJev(responses: list[dict])` records questions and raises `JevError` when scripted; `node(tag=None, text=None, ...)` helper and `snapshot(*nodes)` helper.

- [ ] **Step 2: Write failing router tests**

Cover: exact goal route runs actions in order and returns handoff at handoff screen with trace files; Jev goal classification with confidence 0.9 picks goal, confidence 0.3 hands off `goal_uncertain`; duplicate selector nodes → handoff `ambiguous_selector` and `driver.acts == []`; disabled node → handoff `not_clickable` no act; unknown overlay snapshot → handoff `screen_unmapped` (or Jev resolved when scripted); action raises DriverError → handoff `action_failed`; JevError during classification → handoff `jev_error`; unsafe action never Jev-fallback; handoff result includes `trace_dir`, `screenshot_path`, candidates.

- [ ] **Step 3: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 4: Implement `router.py`**

Keep steps data small; record `jev` calls through `trace.record_jev`. Annotate screenshots with `trace.annotate`.

- [ ] **Step 5: Run tests**

Expected: all PASS.

---

### Task 7: CLI and service/run commands

**Files:**
- Create: `tools/gh-driver/gh_driver/cli.py`
- Create: `tools/gh-driver/gh_driver/__main__.py`
- Create: `tools/gh-driver/tests/test_cli.py`
- Modify: `tools/gh-driver/gh_driver/__init__.py`
- Modify: `.gitignore` (add `/traces/` and `/tools/gh-driver/map/candidates.json`)

**Interfaces:**
- Consumes: `DriverService`, `Adb`, `EmulatorManager`, `DriverClient`, `MapStore`, `JevClient`, `TraceSession`, `Router`.
- Produces: `main(argv: list[str] | None = None) -> int` in `cli.py`; module entry `python3 -m gh_driver`. Subcommands/flags:
  - `serve [--build] [--clean]` — starts service and keeps process alive; prints `{"status":"ready","port":47653}`; on SIGINT/SIGTERM stops service.
  - `stop` — shuts down running service (read `/tmp/guildhall-driver-service.json` written by serve containing pid/port/emulator-owned info; send shutdown/terminate safely).
  - `run "<instruction>" [--trace-dir DIR] [--no-jev] [--json]` — loads map `tools/gh-driver/map/guildhall.json`, connects client (optionally launch service if not running? require running; error message tells user to run `serve`), creates trace dir `<trace-dir or ./traces>/<timestamp>`, Router.run; prints compact text summary and `[HANDOFF] status=... reason=... screen=... screenshot=... trace=...` or JSON with `--json`; returns exit code 0 for completed/needs_llm, 1 for error.
  - `snapshot [--screenshot] [--json]`, `state`, `screenshot --out PATH`, `act --test-tag TAG | --text TEXT [--op click|type|back|scroll_to|swipe|tap] [--value STR] [--direction up|down] [--x F --y F]`, `locate "<target>" [--json]` (screenshot + Jev `box` question asking where the target is; prints normalized box, confidence, and a suggested `act --op tap --x <center_x> --y <center_y>`; requires Jev), `map coverage [--json]`, `map show`, `explore [--out PATH] [--max-steps N]`.
  - Add `/traces/` and `/tools/gh-driver/map/candidates.json` to `.gitignore`; default trace root is `./traces`.

- [ ] **Step 1: Write failing CLI tests**

Test `main(["map","coverage"])` prints coverage JSON/contains games. Test `main(["run","start default pass-and-play risk_world","--json"])` with injected runtime factory/fakes returns parsed JSON with `status=="needs_llm"` and trace dir; test `--no-jev` works; test missing service connection prints actionable error and exit 1; test `act --test-tag mode_pass_and_play_card` builds correct action dict; test `snapshot --json` prints node JSON; test `locate "Start button"` with a fake Jev box answer returns box and suggested tap center coordinates, and fails cleanly with exit 1 if Jev is missing. Inject dependencies via optional `runtime` parameter on `main` or module-level factory functions patched in tests.

- [ ] **Step 2: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 3: Implement `cli.py`, `__main__.py`, `__init__.py`**

Use `argparse`; keep output compact for LLM consumption; never print API key; resolve map path relative to `Path(__file__).resolve().parent.parent / "map" / "guildhall.json"`.

- [ ] **Step 4: Run host tests**

Expected: all PASS.

- [ ] **Step 5: Manual demo on emulator**

Build/install/start: `PYTHONPATH=tools/gh-driver python3 -m gh_driver serve --build --clean` (in background). Then `PYTHONPATH=tools/gh-driver python3 -m gh_driver snapshot --screenshot --json` shows `guildhall_home_screen`; `act --test-tag ...` clicks. Verify trace files exist.

---

### Task 8: Complete v1 map for all catalog games + playbooks + smoke verification

**Files:**
- Modify: `tools/gh-driver/map/guildhall.json`
- Create: `tools/gh-driver/playbooks/<game_id>.md` for all 8 ids
- Create: `tools/gh-driver/tests/test_map_v1.py`
- Create: `tools/gh-driver/tests/test_live_games.py`
- Create: `tools/gh-driver/README.md`

**Interfaces:**
- Consumes: all previous tasks.
- Produces: completed map with goals `play_default_<game_id>` for each catalog game, handoff screen for each match entry; playbook files; smoke test.

**Map requirements:** For each game:
- Home screen action opening launcher for that game (use real English text or testTag discovered from live snapshot/source; if duplicate/ambiguous, refine selector or hand off). If a game card is offscreen/not yet composed, include a `scroll_to` or `swipe` action before it; verify via live snapshot.
- Launcher action clicking `mode_pass_and_play_card` → expected lobby screen using known root tags: `chinatown_pnp_lobby`, `risk_pnp_lobby`, `mars_pass_play_setup`, `dow_pnp_lobby`, `shelem_pass_lobby_screen`, `hokm_pass_lobby_screen`, `hearts_pass_lobby_screen`, `haft_khabis_pass_lobby_screen`.
- Lobby action clicking CTA: `start_pass_and_play_button`, `risk_start_pnp_match_btn`, `mars_launch_mission_btn`, `dow_pnp_start_btn`, `shelem_pass_start_btn`, `hokm_pass_start_btn`, `hearts_pass_start_btn`, `haft_khabis_pass_start_btn`; record actual destination screen signature from live snapshot as `match_entry_<game_id>` with `handoff: true`, `handoff_reason: "match_entry"`.
- No nearby/online actions; mark any online/nearby screen as non-goal/unmapped or omitted.
- Goals aliases include `"start default pass-and-play <game_id>"`, `"play <game_id>"`; steps list all actions through match entry.

**Playbook requirements:** each `<game_id>.md` has sections: Mode/defaults (player count, bot defaults, setup style for Risk), Entry screen/handoff point, Key testTags (lobby root, CTA, match screen), Game phases/mechanics summary (Risk: Classic/Revised, phases reinforce/attack/fortify; other games as applicable), Handoff reason. English content; concise.

- [ ] **Step 1: Discover real selectors and match screen signatures on emulator**

Start driver on clean emulator; for each game run low-level snapshots/acts manually to walk home → launcher → pass-and-play lobby → start; save observed node tags/text/screens. Record actual match entry testTags. Use `map/guildhall.json` edits accordingly.

- [ ] **Step 2: Write failing map v1 validation test**

`test_map_v1.py`: load map; assert `validate()` passes; assert for every catalog id in `("chinatown_1965","risk_world","terraforming_mars","dead_of_winter","shelem_classic","hokm_classic","hearts_classic","haft_khabis")`: goal `play_default_<id>` exists, its last step `expect_screen` equals goal `handoff_screen`, that screen has `handoff: true`; no goal/action selector contains unsafe substrings; playbook file exists and is non-empty; map coverage reports 0 unmapped catalog games.

- [ ] **Step 3: Run test to verify failure**

Expected: FAIL (missing goals/playbooks).

- [ ] **Step 4: Write map entries for all 8 games and playbooks**

Fill `map/guildhall.json` and create the 8 playbook markdown files.

- [ ] **Step 5: Run map v1 validation test**

Expected: PASS.

- [ ] **Step 6: Write live smoke test for all games**

`test_live_games.py` gated on `GH_DRIVER_LIVE_GAMES=1`: for each catalog game id, stop the previous driver if running, start `DriverService(clean=True)` on the disposable emulator profile, connect client, build Router with real Jev (if key available) and trace dir, time `router.run(f"start default pass-and-play {game_id}")`; assert `status == "needs_llm"`, `reason` starts with `"handoff:"`, `screen_id == f"match_entry_{game_id}"`, and recorded navigation duration `< 15.0` seconds; write timing report to stdout. Repeat per game with `service.stop()` in `finally` so every game starts from a clean profile.

- [ ] **Step 7: Run live smoke test**

Run: `GH_DRIVER_LIVE_GAMES=1 PYTHONPATH=tools/gh-driver python3 -m unittest tests.test_live_games -v`
Expected: PASS for all 8 games; each navigation in seconds.

- [ ] **Step 8: Write `tools/gh-driver/README.md`**

Document setup (emulator `dow480`, `OPENCODE_API_KEY`/config file), commands (`serve`, `run`, `act`, `snapshot`, `map coverage`, `explore`), handoff output format, trace layout, safety boundaries, and how to add map entries incrementally.

---

### Task 9: Incremental explorer and candidate capture

**Files:**
- Create: `tools/gh-driver/gh_driver/explore.py`
- Create: `tools/gh-driver/tests/test_explore.py`
- Modify: `tools/gh-driver/gh_driver/cli.py` (wire `explore` command)

**Interfaces:**
- Consumes: `DriverClient`, `MapStore`, `JevClient`, `TraceSession`.
- Produces: `@dataclass class ExploreResult(visited: list[str], candidates: list[dict], candidates_path: str, stopped_reason: str)`; `class Explorer(driver: DriverClient, mapstore: MapStore, jev: JevClient | None, trace: TraceSession, *, max_steps: int = 50)` with `explore(output_path: Path) -> ExploreResult`.
- Adds CLI `map add-action --from-screen SCREEN --label LABEL --selector-json JSON --expect-screen SCREEN [--op click]` that loads `map/guildhall.json`, validates the new action with `MapStore.validate()`, appends it, and saves the JSON map atomically (write temp + rename); this is how an LLM records a transition it solved after a handoff.

**Explorer behavior:** starts from current screen snapshot; identify screen; iterates actions from that screen with `safe_for_explore == true` and `not is_unsafe_action(action)` not yet tried, up to `max_steps`; for each: resolve selector, skip ambiguous/disabled (`candidates` entry with reason), act; snapshot after; identify destination; if unknown create candidate `{from_screen, action_id, selector, to_screen: null, visible_tags: [...], visible_text: [...], label: <Jev choice result or null>, screenshot: path, created_at}`; if destination is known and differs, attempt one `back` and verify return to source, otherwise stop with `stopped_reason="lost_track"`; always skip unsafe actions and never create online/nearby rooms. Writes candidates JSON list to `output_path`, never edits `guildhall.json`.

- [ ] **Step 1: Write failing explorer tests**

`test_explore.py` with fakes: walks two safe actions, skips unsafe action (`mode_online_card`), captures one new-screen candidate with visible tags and screenshot path; ambiguous selector produces candidate with `reason="ambiguous_selector"` and no act; `max_steps` respected; lost track after back mismatch sets `stopped_reason`; map file unchanged. Add `test_map_add_action` asserting CLI `map add-action` appends a valid action, rejects invalid references (`MapValidationError`) without modifying the map, and leaves no temp file behind.

- [ ] **Step 2: Run tests to verify failure**

Expected: FAIL.

- [ ] **Step 3: Implement `explore.py` and wire CLI**

In CLI, `explore` loads current map, connects client, uses Jev if available, writes candidates JSON (default `tools/gh-driver/map/candidates.json`), prints summary.

- [ ] **Step 4: Run all host tests**

Run: `PYTHONPATH=tools/gh-driver python3 -m unittest discover -s tools/gh-driver/tests -t tools/gh-driver -v`
Expected: all PASS (live tests skipped unless env vars set).

- [ ] **Step 5: Final live verification**

Run on `dow480`: `gh_driver serve --build --clean` then `gh_driver run "start default pass-and-play risk_world"` and confirm output shows handoff at `match_entry_risk_world`, trace directory with `trace.html`, annotated screenshot, and elapsed seconds; run `gh_driver run "start default pass-and-play dead_of_winter"` after reset/clean to confirm second game; run `gh_driver map coverage` and confirm catalog games mapped.
