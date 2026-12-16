"""Command-line interface for the GuildHall Agent Driver."""

from __future__ import annotations

import argparse
import base64
import binascii
import json
import math
import os
import re
import signal
import sys
import tempfile
import threading
import time
from datetime import datetime
from pathlib import Path
from typing import Any, Callable

from .client import DriverClient, DriverError
from .explore import Explorer
from .inventory import coverage_report, scan_inventory
from .jev import JevClient, JevError, load_api_key, parse_confidence
from .mapstore import (
    SUPPORTED_ACT_OPS,
    SUPPORTED_SELECTOR_KEYS,
    Action,
    MapStore,
    MapValidationError,
)
from .router import Router
from .service import DriverService
from .trace import TraceSession

DEFAULT_PORT = 47653
DEFAULT_AVD = "dow480"
SERVICE_STATE_FILE = Path("/tmp/guildhall-driver-service.json")

PACKAGE_ROOT = Path(__file__).resolve().parent.parent
PROJECT_ROOT = PACKAGE_ROOT.parent.parent
MAP_PATH = PACKAGE_ROOT / "map" / "guildhall.json"
CANDIDATES_PATH = PACKAGE_ROOT / "map" / "candidates.json"
SOURCE_ROOT = PROJECT_ROOT / "app" / "src" / "main" / "java"

_SECRET_RE = re.compile(
    r"(?i)\b(authorization|api[_-]?key)\b\s*[:=]\s*(?:Bearer\s+)?\S+"
)
_SENSITIVE_KEY_RE = re.compile(r"(?i)(api[_-]?key|apikey|authorization|token|secret)")


class Runtime:
    """Injectable runtime dependencies for the CLI (overridable in tests)."""

    def __init__(
        self,
        *,
        project_root: Path | str | None = None,
        map_path: Path | str | None = None,
        source_root: Path | str | None = None,
        port: int = DEFAULT_PORT,
        avd: str = DEFAULT_AVD,
        client_factory: Callable[[int], Any] | None = None,
        jev_factory: Callable[[], Any] | None = None,
        service_factory: Callable[[], Any] | None = None,
        state_file: Path | str | None = None,
        now: Callable[[], datetime] | None = None,
        wait_for_stop: Callable[[], None] | None = None,
        terminate_pid: Callable[[int], bool] | None = None,
        stdout: Any = None,
        stderr: Any = None,
    ) -> None:
        self.project_root = Path(project_root) if project_root is not None else PROJECT_ROOT
        self.map_path = Path(map_path) if map_path is not None else MAP_PATH
        self.source_root = (
            Path(source_root) if source_root is not None else SOURCE_ROOT
        )
        self.port = int(port)
        self.avd = avd
        self.client_factory = client_factory
        self.jev_factory = jev_factory
        self.service_factory = service_factory
        self.state_file = (
            Path(state_file) if state_file is not None else SERVICE_STATE_FILE
        )
        self.now = now or datetime.now
        self.wait_for_stop = wait_for_stop
        self.terminate_pid = terminate_pid
        self.stdout = stdout if stdout is not None else sys.stdout
        self.stderr = stderr if stderr is not None else sys.stderr


# -- output / sanitisation helpers -----------------------------------------


def _scrub(text: str) -> str:
    env_key = os.environ.get("OPENCODE_API_KEY", "").strip()
    if env_key:
        text = text.replace(env_key, "<redacted>")
    return _SECRET_RE.sub(r"\1=<redacted>", text)


def _json_safe(value: Any) -> Any:
    if isinstance(value, dict):
        result = {}
        for key, item in value.items():
            name = str(key)
            if _SENSITIVE_KEY_RE.search(name):
                result[name] = "<redacted>"
            else:
                result[name] = _json_safe(item)
        return result
    if isinstance(value, (list, tuple, set)):
        return [_json_safe(item) for item in value]
    if isinstance(value, Path):
        return str(value)
    if isinstance(value, bytes):
        return f"<{len(value)} bytes>"
    if isinstance(value, datetime):
        return value.isoformat()
    if isinstance(value, (str, int, float, bool)) or value is None:
        return value
    return str(value)


def _print_json(stream: Any, payload: Any) -> None:
    stream.write(
        json.dumps(_json_safe(payload), ensure_ascii=False, separators=(",", ":"))
        + "\n"
    )
    stream.flush()


def _error(runtime: Runtime, message: str) -> int:
    runtime.stderr.write(f"error: {_scrub(str(message))}\n")
    runtime.stderr.flush()
    return 1


# -- client helpers ---------------------------------------------------------


def _make_client(runtime: Runtime) -> Any:
    if runtime.client_factory is not None:
        return runtime.client_factory(runtime.port)
    return DriverClient(host="127.0.0.1", port=runtime.port)


def _close(client: Any) -> None:
    try:
        client.close()
    except Exception:
        pass


def _connect(runtime: Runtime) -> Any:
    client = _make_client(runtime)
    try:
        client.connect()
        client.ping()
    except BaseException:
        _close(client)
        raise
    return client


def _not_running_message(runtime: Runtime, exc: BaseException) -> str:
    return (
        f"driver service is not reachable on 127.0.0.1:{runtime.port} ({exc}). "
        "Start it with: PYTHONPATH=tools/gh-driver python3 -m gh_driver serve"
    )


# -- serve / stop -----------------------------------------------------------


def _service_emulator_owned(service: Any) -> bool:
    owned = getattr(service, "_started_emulator", None)
    if owned is not None:
        return bool(owned)
    emulator = getattr(service, "emulator", None)
    is_owned = getattr(emulator, "is_owned", None)
    if callable(is_owned):
        try:
            return bool(is_owned())
        except Exception:
            return False
    return bool(getattr(service, "emulator_owned", False))


def _install_signal_handlers(stop_event: threading.Event) -> Callable[[], None]:
    def _handler(signum: int, frame: Any) -> None:
        stop_event.set()
        raise KeyboardInterrupt

    previous: dict[int, Any] = {}
    for sig in (signal.SIGINT, signal.SIGTERM):
        try:
            previous[sig] = signal.signal(sig, _handler)
        except (ValueError, OSError):
            pass

    def restore() -> None:
        for sig, handler in previous.items():
            try:
                signal.signal(sig, handler)
            except (ValueError, OSError):
                pass

    return restore


def _ignore_shutdown_signals() -> None:
    for sig in (signal.SIGINT, signal.SIGTERM):
        try:
            signal.signal(sig, signal.SIG_IGN)
        except (ValueError, OSError):
            pass


def _quiet_stop(service: Any) -> None:
    try:
        service.stop()
    except BaseException:
        pass


def _remove_state_file(path: Path, expected_pid: int | None = None) -> None:
    if expected_pid is not None:
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, ValueError):
            return
        if isinstance(data, dict) and data.get("pid") != expected_pid:
            return
    try:
        path.unlink()
    except OSError:
        pass


def _cmd_serve(args: argparse.Namespace, runtime: Runtime) -> int:
    if runtime.service_factory is not None:
        service = runtime.service_factory()
    else:
        service = DriverService(
            runtime.project_root, host_port=runtime.port, avd=runtime.avd
        )
    stop_event = threading.Event()
    restore_signals = _install_signal_handlers(stop_event)
    started = False
    try:
        try:
            service.start(build=args.build, clean=args.clean)
        except BaseException:
            _ignore_shutdown_signals()
            _quiet_stop(service)
            raise
        started = True

        state = {
            "pid": os.getpid(),
            "port": runtime.port,
            "host": "127.0.0.1",
            "avd": runtime.avd,
            "emulator_owned": _service_emulator_owned(service),
            "started_at": datetime.now().isoformat(timespec="seconds"),
        }
        try:
            runtime.state_file.parent.mkdir(parents=True, exist_ok=True)
            runtime.state_file.write_text(json.dumps(state), encoding="utf-8")
        except OSError as exc:
            return _error(
                runtime, f"failed to write state file {runtime.state_file}: {exc}"
            )

        runtime.stdout.write(
            json.dumps(
                {"status": "ready", "port": runtime.port}, separators=(",", ":")
            )
            + "\n"
        )
        runtime.stdout.flush()
        try:
            if runtime.wait_for_stop is not None:
                runtime.wait_for_stop()
            else:
                while not stop_event.is_set():
                    stop_event.wait(0.5)
        except KeyboardInterrupt:
            pass
        return 0
    except KeyboardInterrupt:
        return 0 if started else 130
    except Exception as exc:
        return _error(runtime, f"failed to start driver service: {exc}")
    finally:
        _ignore_shutdown_signals()
        try:
            if started:
                _quiet_stop(service)
        finally:
            try:
                _remove_state_file(runtime.state_file, os.getpid())
            finally:
                restore_signals()


def _process_cmdline(pid: int) -> list[str]:
    try:
        raw = Path(f"/proc/{pid}/cmdline").read_bytes()
    except OSError:
        return []
    parts = raw.split(b"\x00")
    return [part.decode("utf-8", errors="replace") for part in parts if part]


def _is_driver_serve_cmdline(tokens: list[str]) -> bool:
    if not tokens:
        return False
    for index in range(len(tokens) - 1):
        if tokens[index] == "-m" and tokens[index + 1] == "gh_driver":
            if "serve" in tokens[index + 2 :]:
                return True
    executable = os.path.basename(tokens[0])
    if executable in ("gh_driver", "gh-driver") and "serve" in tokens[1:]:
        return True
    return False


def _process_state(pid: int) -> str | None:
    """Return the Linux /proc state letter (e.g. R/S/Z), or None if unavailable."""
    try:
        raw = Path(f"/proc/{pid}/stat").read_text(
            encoding="utf-8", errors="replace"
        )
    except OSError:
        return None
    end = raw.rfind(")")
    if end == -1:
        return None
    fields = raw[end + 1 :].split()
    return fields[0] if fields else None


def _process_is_zombie(pid: int) -> bool:
    return _process_state(pid) in ("Z", "X", "x")


def _process_exited(pid: int) -> bool:
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return True
    except PermissionError:
        return False
    # A zombie has finished teardown; os.kill(pid, 0) still succeeds until reaped.
    return _process_is_zombie(pid)


_STOP_GRACEFUL_TIMEOUT_S = 30.0


def _terminate_pid_safely(
    pid: int, timeout: float = _STOP_GRACEFUL_TIMEOUT_S
) -> bool:
    if not isinstance(pid, int) or pid <= 0 or pid == os.getpid():
        return False
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return False
    except PermissionError:
        return False
    if _process_is_zombie(pid):
        return False
    if not _is_driver_serve_cmdline(_process_cmdline(pid)):
        return False
    try:
        os.kill(pid, signal.SIGTERM)
    except OSError:
        return False
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if _process_exited(pid):
            return True
        time.sleep(0.05)
    try:
        os.kill(pid, signal.SIGKILL)
    except ProcessLookupError:
        return True
    except OSError:
        pass
    return True


def _cmd_stop(args: argparse.Namespace, runtime: Runtime) -> int:
    state_file = runtime.state_file
    if not state_file.exists():
        return _error(
            runtime,
            f"no running service state at {state_file}. "
            "Start one with: PYTHONPATH=tools/gh-driver python3 -m gh_driver serve",
        )
    try:
        state = json.loads(state_file.read_text(encoding="utf-8"))
        if not isinstance(state, dict):
            raise ValueError("state must be a JSON object")
    except (OSError, ValueError) as exc:
        return _error(runtime, f"invalid service state file {state_file}: {exc}")

    port = state.get("port", runtime.port)
    try:
        port = int(port)
    except (TypeError, ValueError):
        port = runtime.port
    pid = state.get("pid")

    shutdown_sent = False
    client = None
    try:
        if runtime.client_factory is not None:
            client = runtime.client_factory(port)
        else:
            client = DriverClient(host="127.0.0.1", port=port)
        try:
            client.connect()
            client.shutdown()
            shutdown_sent = True
        except DriverError:
            pass
        except OSError:
            pass
    except Exception:
        pass
    finally:
        if client is not None:
            _close(client)

    terminated = False
    if isinstance(pid, int) and pid > 0 and pid != os.getpid():
        terminator = runtime.terminate_pid or _terminate_pid_safely
        try:
            terminated = bool(terminator(pid))
        except Exception:
            terminated = False

    try:
        state_file.unlink()
    except OSError:
        pass

    _print_json(
        runtime.stdout,
        {
            "status": "stopped",
            "pid": pid,
            "port": port,
            "shutdown_sent": shutdown_sent,
            "terminated": terminated,
        },
    )
    return 0


# -- run --------------------------------------------------------------------


def _create_jev(runtime: Runtime) -> Any:
    try:
        if runtime.jev_factory is not None:
            return runtime.jev_factory()
        return JevClient(api_key=load_api_key())
    except JevError as exc:
        runtime.stderr.write(
            f"warning: Jev unavailable ({exc.code}); continuing without Jev\n"
        )
        runtime.stderr.flush()
        return None


def _cmd_run(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        mapstore = MapStore.load(runtime.map_path)
        mapstore.validate()
    except Exception as exc:
        return _error(runtime, f"failed to load map {runtime.map_path}: {exc}")

    try:
        client = _connect(runtime)
    except Exception as exc:
        if isinstance(exc, DriverError):
            return _error(runtime, _not_running_message(runtime, exc))
        return _error(runtime, _not_running_message(runtime, exc))

    try:
        jev = None if args.no_jev else _create_jev(runtime)
        trace_root = (
            Path(args.trace_dir) if args.trace_dir else Path.cwd() / "traces"
        )
        timestamp = runtime.now().strftime("%Y%m%d-%H%M%S")
        trace_dir = trace_root / timestamp
        trace = TraceSession(trace_dir)
        router = Router(client, mapstore, jev, trace)
        started = time.monotonic()
        result = router.run(args.instruction)
        elapsed_s = round(time.monotonic() - started, 3)
        payload = _json_safe(result.to_dict())
        payload["instruction"] = args.instruction
        payload["elapsed_s"] = elapsed_s
    except DriverError as exc:
        return _error(runtime, f"driver error ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"run failed: {exc}")
    finally:
        _close(client)

    if args.json:
        _print_json(runtime.stdout, payload)
    else:
        tag = "HANDOFF" if payload.get("status") == "needs_llm" else "DONE"
        steps = payload.get("steps") or []
        lines = [
            f"steps={len(steps)} elapsed={elapsed_s:.2f}s",
            (
                f"[{tag}] status={payload.get('status')} "
                f"reason={payload.get('reason')} "
                f"screen={payload.get('screen_id')} "
                f"screenshot={payload.get('screenshot_path')} "
                f"trace={payload.get('trace_dir')}"
            ),
        ]
        runtime.stdout.write(_scrub("\n".join(lines)) + "\n")
        runtime.stdout.flush()

    status = payload.get("status")
    return 0 if status in ("completed", "needs_llm") else 1


# -- low-level client commands ---------------------------------------------


def _cmd_snapshot(args: argparse.Namespace, runtime: Runtime) -> int:
    if args.out is not None and not args.screenshot:
        return _error(runtime, "--out requires --screenshot")
    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    try:
        reply = client.snapshot(screenshot=args.screenshot)
    except DriverError as exc:
        return _error(runtime, f"snapshot failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"snapshot failed: {exc}")
    finally:
        _close(client)

    reply = _json_safe(reply)
    screenshot_path: Path | None = None
    screenshot_bytes = 0
    if args.screenshot:
        if not isinstance(reply, dict):
            return _error(runtime, "snapshot --screenshot failed: invalid reply")
        encoded = reply.get("png_base64")
        if not isinstance(encoded, str) or not encoded.strip():
            return _error(
                runtime,
                "snapshot --screenshot failed: server did not return png_base64",
            )
        try:
            png = base64.b64decode("".join(encoded.split()), validate=True)
        except (binascii.Error, ValueError) as exc:
            return _error(
                runtime,
                f"snapshot --screenshot failed: invalid png_base64: {exc}",
            )
        screenshot_path = (
            Path(args.out) if args.out is not None else Path.cwd() / "snapshot.png"
        )
        try:
            screenshot_path.parent.mkdir(parents=True, exist_ok=True)
            screenshot_path.write_bytes(png)
        except OSError as exc:
            return _error(
                runtime,
                f"failed to write screenshot {screenshot_path}: {exc}",
            )
        screenshot_bytes = len(png)
        reply = dict(reply)
        reply.pop("png_base64", None)
        reply["screenshot_path"] = str(screenshot_path)
        reply["screenshot_bytes"] = screenshot_bytes

    if args.json:
        _print_json(runtime.stdout, reply)
        return 0
    if not isinstance(reply, dict):
        runtime.stdout.write(str(reply) + "\n")
        return 0
    nodes = reply.get("nodes") if isinstance(reply.get("nodes"), list) else []
    runtime.stdout.write(
        f"width={reply.get('width')} height={reply.get('height')} nodes={len(nodes)}\n"
    )
    if screenshot_path is not None:
        runtime.stdout.write(
            f"screenshot={screenshot_path} bytes={screenshot_bytes}\n"
        )
    for node in nodes:
        if not isinstance(node, dict):
            continue
        parts = [f"[{node.get('index')}]"]
        for key in ("testTag", "text", "contentDescription"):
            value = node.get(key)
            if value:
                parts.append(f"{key}={value}")
        if node.get("bounds") is not None:
            parts.append(f"bounds={node.get('bounds')}")
        if node.get("clickable"):
            parts.append("clickable")
        if node.get("enabled") is False:
            parts.append("disabled")
        runtime.stdout.write(_scrub(" ".join(parts)) + "\n")
    runtime.stdout.flush()
    return 0


def _cmd_state(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    try:
        reply = client.state()
    except DriverError as exc:
        return _error(runtime, f"state failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"state failed: {exc}")
    finally:
        _close(client)
    _print_json(runtime.stdout, reply)
    return 0


def _cmd_screenshot(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    try:
        png = client.screenshot()
    except DriverError as exc:
        return _error(runtime, f"screenshot failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"screenshot failed: {exc}")
    finally:
        _close(client)

    out_path = Path(args.out)
    try:
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_bytes(png)
    except OSError as exc:
        return _error(runtime, f"failed to write screenshot {out_path}: {exc}")
    _print_json(
        runtime.stdout, {"screenshot": str(out_path), "bytes": len(png)}
    )
    return 0


def build_act_action(args: argparse.Namespace) -> dict[str, Any]:
    """Build the driver `act` payload from parsed CLI flags."""
    op = args.op or "click"
    action: dict[str, Any] = {"op": op}
    selector: dict[str, str] = {}
    if args.test_tag:
        selector["testTag"] = args.test_tag
    if args.text:
        selector["text"] = args.text

    if op in ("click", "type", "scroll_to"):
        if not selector:
            raise ValueError(
                f"--test-tag or --text is required for op '{op}'"
            )
        action["selector"] = selector
        if op == "type":
            if args.value is None:
                raise ValueError("--value is required for op 'type'")
            action["text"] = args.value
    elif op == "back":
        pass
    elif op == "swipe":
        if args.direction not in ("up", "down"):
            raise ValueError("--direction up|down is required for op 'swipe'")
        action["direction"] = args.direction
    elif op == "tap":
        if args.x is None or args.y is None:
            raise ValueError("--x and --y are required for op 'tap'")
        if not (0.0 <= args.x <= 1.0 and 0.0 <= args.y <= 1.0):
            raise ValueError("--x and --y must be normalized coordinates in 0..1")
        action["x"] = args.x
        action["y"] = args.y
    else:
        raise ValueError(f"unknown op '{op}'")
    return action


def _cmd_act(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        action = build_act_action(args)
    except ValueError as exc:
        return _error(runtime, str(exc))
    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    try:
        reply = client.act(action)
    except DriverError as exc:
        return _error(runtime, f"act failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"act failed: {exc}")
    finally:
        _close(client)
    _print_json(runtime.stdout, reply)
    return 0


# -- locate -----------------------------------------------------------------

_BOX_ANSWER_KEYS = ("box", "bounds", "bbox", "rect")


def _extract_box(value: Any) -> list[float] | None:
    if isinstance(value, dict):
        for keys in (
            ("x1", "y1", "x2", "y2"),
            ("xmin", "ymin", "xmax", "ymax"),
            ("left", "top", "right", "bottom"),
        ):
            if all(key in value for key in keys):
                return [value[key] for key in keys]
        if all(key in value for key in ("x", "y", "width", "height")):
            x, y, w, h = (value[key] for key in ("x", "y", "width", "height"))
            return [x, y, x + w, y + h]
        for key in _BOX_ANSWER_KEYS:
            if key in value:
                return _extract_box(value[key])
        return None
    if isinstance(value, (list, tuple)) and len(value) == 4:
        return list(value)
    return None


def _parse_box_answer(
    response: Any,
) -> tuple[list[float], float | None] | None:
    if not isinstance(response, dict):
        return None
    answer: Any = None
    answers = response.get("answers")
    if isinstance(answers, dict):
        for item in answers.values():
            if not isinstance(item, dict):
                continue
            if any(key in item for key in _BOX_ANSWER_KEYS) or _extract_box(item):
                answer = item
                break
        if answer is None:
            for item in answers.values():
                if isinstance(item, dict):
                    answer = item
                    break
    if answer is None and any(key in response for key in _BOX_ANSWER_KEYS):
        answer = response
    if not isinstance(answer, dict):
        return None
    raw_box = None
    for key in _BOX_ANSWER_KEYS:
        if key in answer:
            raw_box = answer[key]
            break
    if raw_box is None:
        raw_box = answer
    coords = _extract_box(raw_box)
    if coords is None:
        return None
    try:
        values = [float(value) for value in coords]
    except (TypeError, ValueError):
        return None
    if not all(math.isfinite(value) for value in values):
        return None
    x1, y1, x2, y2 = values
    tolerance = 1e-6
    if any(
        value < -tolerance or value > 1.0 + tolerance
        for value in (x1, y1, x2, y2)
    ):
        return None
    if x1 > x2:
        x1, x2 = x2, x1
    if y1 > y2:
        y1, y2 = y2, y1
    if x2 <= x1 or y2 <= y1:
        return None
    box = [
        max(0.0, min(1.0, x1)),
        max(0.0, min(1.0, y1)),
        max(0.0, min(1.0, x2)),
        max(0.0, min(1.0, y2)),
    ]
    confidence: float | None = None
    for key in ("confidence", "probability", "score"):
        if key in answer and answer[key] is not None:
            parsed = parse_confidence(answer[key])
            if parsed is None:
                return None
            confidence = parsed
            break
    return box, confidence


def _locate_payload(target: str, box: list[float], confidence: float | None) -> dict:
    cx = round((box[0] + box[2]) / 2.0, 4)
    cy = round((box[1] + box[3]) / 2.0, 4)
    return {
        "target": target,
        "box": [round(value, 4) for value in box],
        "confidence": confidence,
        "center": {"x": cx, "y": cy},
        "suggested": f"act --op tap --x {cx:.3f} --y {cy:.3f}",
    }


def _cmd_locate(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        if runtime.jev_factory is not None:
            jev = runtime.jev_factory()
        else:
            jev = JevClient(api_key=load_api_key())
    except JevError as exc:
        return _error(runtime, f"Jev is not available ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"Jev is not available: {exc}")
    if jev is None:
        return _error(
            runtime,
            "Jev is not available (missing client or API key). Set OPENCODE_API_KEY "
            "or configure ~/.config/guildhall-driver/config.json",
        )

    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    try:
        png = client.screenshot()
    except DriverError as exc:
        return _error(runtime, f"screenshot failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"screenshot failed: {exc}")
    finally:
        _close(client)

    state = {
        "task": "locate",
        "target": args.target,
        "note": "Find the requested UI element in the attached screenshot.",
    }
    questions = {
        "target": {
            "type": "box",
            "question": f"Where is '{args.target}' in this screenshot?",
            "instructions": (
                "Return a normalized bounding box [x1, y1, x2, y2] with coordinates "
                "in 0..1, where (0, 0) is the top-left of the screenshot and "
                "(1, 1) is the bottom-right."
            ),
        }
    }
    try:
        response = jev.decide(state, questions, images=[png])
    except JevError as exc:
        detail = str(exc)
        if exc.code == "http_400" and (
            "api_usage_error" in detail or "invalid request" in detail.lower()
        ):
            return _error(
                runtime,
                "Jev locate failed: the configured Jev gateway/model does not "
                f"support box questions ({exc.code}: {detail}). Use "
                "`screenshot --out PATH` with `act --op tap`, or map selectors.",
            )
        return _error(runtime, f"Jev locate failed ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"Jev locate failed: {exc}")

    parsed = _parse_box_answer(response)
    if parsed is None:
        return _error(runtime, "Jev did not return a valid box answer")
    box, confidence = parsed
    payload = _locate_payload(args.target, box, confidence)

    if args.json:
        _print_json(runtime.stdout, payload)
    else:
        conf_text = "None" if confidence is None else f"{confidence:.3f}"
        runtime.stdout.write(
            f"box: {json.dumps(payload['box'])}\n"
            f"confidence: {conf_text}\n"
            f"suggested: {payload['suggested']}\n"
        )
        runtime.stdout.flush()
    return 0


# -- map commands -----------------------------------------------------------


def _cmd_map_coverage(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        mapstore = MapStore.load(runtime.map_path)
        mapstore.validate()
    except Exception as exc:
        return _error(runtime, f"failed to load map {runtime.map_path}: {exc}")
    inventory = scan_inventory(runtime.source_root)
    report = coverage_report(mapstore, inventory)
    if args.json:
        _print_json(runtime.stdout, report)
        return 0
    counts = report.get("counts", {})

    def _limited(items: Any, limit: int = 20) -> str:
        values = [str(item) for item in (items or [])]
        if not values:
            return "-"
        if len(values) <= limit:
            return ", ".join(values)
        return ", ".join(values[:limit]) + f", ... (+{len(values) - limit} more)"

    lines = [
        "coverage: "
        + ", ".join(
            f"{name}={entry.get('mapped', 0)}/{entry.get('total', 0)}"
            for name, entry in counts.items()
        ),
        "mapped_games: " + _limited(report.get("mapped_games", [])),
        "unmapped_games: " + _limited(report.get("unmapped_games", [])),
        "mapped_screens: " + _limited(report.get("mapped_screens", [])),
        "unmapped_screens: " + _limited(report.get("unmapped_screens", [])),
        "mapped_goals: " + _limited(report.get("mapped_goals", [])),
        "unmapped_goals: " + _limited(report.get("unmapped_goals", [])),
        "unmapped_routes: " + _limited(report.get("unmapped_routes", [])),
        "unmapped_tags: " + _limited(report.get("unmapped_tags", [])),
    ]
    runtime.stdout.write("\n".join(lines) + "\n")
    runtime.stdout.flush()
    return 0


def _cmd_map_show(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        mapstore = MapStore.load(runtime.map_path)
    except Exception as exc:
        return _error(runtime, f"failed to load map {runtime.map_path}: {exc}")
    runtime.stdout.write(
        json.dumps(_json_safe(mapstore.to_dict()), ensure_ascii=False, indent=2) + "\n"
    )
    runtime.stdout.flush()
    return 0


def _slugify(text: str) -> str:
    slug = re.sub(r"[^a-z0-9]+", "_", str(text or "").lower()).strip("_")
    return slug or "action"


def _unique_action_id(mapstore: MapStore, from_screen: str, label: str) -> str:
    existing = {action.id for action in mapstore.actions}
    base = f"{from_screen}__{_slugify(label)}"
    candidate = base
    suffix = 2
    while candidate in existing:
        candidate = f"{base}_{suffix}"
        suffix += 1
    return candidate


def _atomic_write_map(map_path: Path, mapstore: MapStore) -> None:
    content = json.dumps(mapstore.to_dict(), ensure_ascii=False, indent=2) + "\n"
    fd, temp_name = tempfile.mkstemp(
        dir=str(map_path.parent),
        prefix=f".{map_path.name}.",
        suffix=".tmp",
    )
    temp_path = Path(temp_name)
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as handle:
            handle.write(content)
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(temp_path, map_path)
    except BaseException:
        try:
            temp_path.unlink()
        except OSError:
            pass
        raise


def _cmd_map_add_action(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        mapstore = MapStore.load(runtime.map_path)
    except Exception as exc:
        return _error(runtime, f"failed to load map {runtime.map_path}: {exc}")
    try:
        selector = json.loads(args.selector_json)
    except (TypeError, ValueError) as exc:
        return _error(runtime, f"invalid --selector-json: {exc}")
    if not isinstance(selector, dict):
        return _error(runtime, "--selector-json must be a JSON object")
    if not selector:
        return _error(
            runtime,
            "--selector-json must contain at least one supported selector key: "
            + ", ".join(SUPPORTED_SELECTOR_KEYS),
        )
    unknown_keys = sorted(
        str(key) for key in selector if key not in SUPPORTED_SELECTOR_KEYS
    )
    if unknown_keys:
        return _error(
            runtime,
            "unsupported selector key(s): "
            + ", ".join(unknown_keys)
            + "; supported: "
            + ", ".join(SUPPORTED_SELECTOR_KEYS),
        )
    if not any(key in selector for key in SUPPORTED_SELECTOR_KEYS):
        return _error(
            runtime,
            "--selector-json must contain at least one supported selector key: "
            + ", ".join(SUPPORTED_SELECTOR_KEYS),
        )
    op = args.op or "click"
    if op not in SUPPORTED_ACT_OPS:
        return _error(
            runtime,
            f"unsupported op '{op}'; supported: " + ", ".join(SUPPORTED_ACT_OPS),
        )

    action_id = args.id or _unique_action_id(
        mapstore, args.from_screen, args.label
    )
    action = Action(
        id=action_id,
        from_screen=args.from_screen,
        label=args.label,
        op=op,
        selector=selector,
        value=None,
        to_screen=args.to_screen or args.expect_screen,
        expect_screen=args.expect_screen,
        safe_for_explore=bool(args.safe),
    )
    mapstore.actions.append(action)
    try:
        mapstore.validate()
    except MapValidationError as exc:
        return _error(runtime, f"invalid action: {exc}")
    try:
        _atomic_write_map(Path(runtime.map_path), mapstore)
    except OSError as exc:
        return _error(
            runtime, f"failed to write map {runtime.map_path}: {exc}"
        )
    _print_json(
        runtime.stdout,
        {
            "status": "added",
            "id": action.id,
            "action": action.to_dict(),
            "map": str(runtime.map_path),
        },
    )
    return 0


# -- explore ----------------------------------------------------------------


def _cmd_explore(args: argparse.Namespace, runtime: Runtime) -> int:
    try:
        mapstore = MapStore.load(runtime.map_path)
        mapstore.validate()
    except Exception as exc:
        return _error(runtime, f"failed to load map {runtime.map_path}: {exc}")
    try:
        client = _connect(runtime)
    except Exception as exc:
        return _error(runtime, _not_running_message(runtime, exc))
    trace_dir = Path(tempfile.mkdtemp(prefix="guildhall-explore-"))
    try:
        jev = _create_jev(runtime)
        trace = TraceSession(trace_dir)
        explorer = Explorer(
            client, mapstore, jev, trace, max_steps=args.max_steps
        )
        result = explorer.explore(Path(args.out))
    except DriverError as exc:
        return _error(runtime, f"driver error ({exc.code}): {exc}")
    except Exception as exc:
        return _error(runtime, f"explore failed: {exc}")
    finally:
        _close(client)

    payload = {
        "visited": result.visited,
        "candidates": result.candidates,
        "candidates_path": result.candidates_path,
        "stopped_reason": result.stopped_reason,
        "trace_dir": str(trace_dir),
    }
    if getattr(args, "json", False):
        _print_json(runtime.stdout, payload)
    else:
        lines = [
            (
                f"explored visited={len(result.visited)} "
                f"candidates={len(result.candidates)} "
                f"stopped={result.stopped_reason}"
            ),
            f"visited_screens={','.join(result.visited) or '-'}",
            f"candidates_out={result.candidates_path}",
            f"trace_dir={trace_dir}",
        ]
        runtime.stdout.write(_scrub("\n".join(lines)) + "\n")
        runtime.stdout.flush()
    return 0


# -- parser -----------------------------------------------------------------


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="gh_driver", description="GuildHall Agent Driver CLI"
    )
    subparsers = parser.add_subparsers(dest="command")

    serve = subparsers.add_parser("serve", help="start the driver service and stay alive")
    serve.add_argument("--build", action="store_true", help="build APKs before starting")
    serve.add_argument(
        "--clean", action="store_true", help="clear app data on the disposable AVD"
    )
    serve.set_defaults(handler=_cmd_serve)

    stop = subparsers.add_parser("stop", help="stop a running driver service")
    stop.set_defaults(handler=_cmd_stop)

    run = subparsers.add_parser("run", help="run a goal instruction through the router")
    run.add_argument("instruction")
    run.add_argument("--trace-dir", default=None, help="trace root directory")
    run.add_argument("--no-jev", action="store_true", help="disable Jev fallback")
    run.add_argument("--json", action="store_true", help="emit JSON output")
    run.set_defaults(handler=_cmd_run)

    snap = subparsers.add_parser("snapshot", help="fetch semantics snapshot")
    snap.add_argument(
        "--screenshot",
        action="store_true",
        help="also capture a PNG screenshot (saved to --out, default snapshot.png)",
    )
    snap.add_argument(
        "--out",
        default=None,
        help="output PNG path for --screenshot (default: snapshot.png)",
    )
    snap.add_argument("--json", action="store_true")
    snap.set_defaults(handler=_cmd_snapshot)

    state = subparsers.add_parser("state", help="fetch driver state")
    state.set_defaults(handler=_cmd_state)

    screenshot = subparsers.add_parser("screenshot", help="save a PNG screenshot")
    screenshot.add_argument("--out", required=True, help="output PNG path")
    screenshot.set_defaults(handler=_cmd_screenshot)

    act = subparsers.add_parser("act", help="perform a driver action")
    selector_group = act.add_mutually_exclusive_group()
    selector_group.add_argument("--test-tag", default=None)
    selector_group.add_argument("--text", default=None)
    act.add_argument(
        "--op",
        choices=["click", "type", "back", "scroll_to", "swipe", "tap"],
        default=None,
    )
    act.add_argument("--value", default=None)
    act.add_argument("--direction", choices=["up", "down"], default=None)
    act.add_argument("--x", type=float, default=None)
    act.add_argument("--y", type=float, default=None)
    act.set_defaults(handler=_cmd_act)

    locate = subparsers.add_parser("locate", help="locate a UI target with Jev")
    locate.add_argument("target")
    locate.add_argument("--json", action="store_true")
    locate.set_defaults(handler=_cmd_locate)

    map_parser = subparsers.add_parser("map", help="map utilities")
    map_sub = map_parser.add_subparsers(dest="map_command")
    coverage = map_sub.add_parser("coverage", help="compare map against source inventory")
    coverage.add_argument("--json", action="store_true")
    coverage.set_defaults(handler=_cmd_map_coverage)
    show = map_sub.add_parser("show", help="print the map JSON")
    show.set_defaults(handler=_cmd_map_show)
    add_action = map_sub.add_parser(
        "add-action", help="append a mapped action to the JSON map"
    )
    add_action.add_argument("--from-screen", required=True)
    add_action.add_argument("--label", required=True)
    add_action.add_argument("--selector-json", required=True)
    add_action.add_argument("--expect-screen", required=True)
    add_action.add_argument("--to-screen", default=None)
    add_action.add_argument("--op", default="click")
    add_action.add_argument("--id", default=None)
    safe_group = add_action.add_mutually_exclusive_group()
    safe_group.add_argument(
        "--safe", dest="safe", action="store_true", default=True
    )
    safe_group.add_argument(
        "--no-safe", dest="safe", action="store_false"
    )
    add_action.set_defaults(handler=_cmd_map_add_action)

    explore = subparsers.add_parser("explore", help="explore mapped safe actions")
    explore.add_argument("--out", default=str(CANDIDATES_PATH))
    explore.add_argument("--max-steps", type=int, default=50)
    explore.add_argument("--json", action="store_true", help="emit JSON output")
    explore.set_defaults(handler=_cmd_explore)

    return parser


def main(argv: list[str] | None = None, runtime: Runtime | None = None) -> int:
    parser = build_parser()
    try:
        args = parser.parse_args(argv)
    except SystemExit as exc:
        code = exc.code
        return code if isinstance(code, int) else 0
    handler = getattr(args, "handler", None)
    if handler is None:
        parser.print_help(runtime.stdout if runtime is not None else None)
        return 2
    rt = runtime if runtime is not None else Runtime()
    try:
        return int(handler(args, rt))
    except KeyboardInterrupt:
        return 130


if __name__ == "__main__":
    raise SystemExit(main())
