import base64
import io
import json
import os
import signal
import tempfile
import unittest
from datetime import datetime
from unittest import mock
from pathlib import Path

from gh_driver.client import DriverError
from gh_driver.cli import Runtime, _create_jev, _terminate_pid_safely, main
from gh_driver.jev import JevError
from tests.fakes import (
    FakeDriver,
    FakeJev,
    PNG_BYTES,
    node,
    snapshot,
)

REPO_ROOT = Path(__file__).resolve().parents[3]
MAP_PATH = REPO_ROOT / "tools" / "gh-driver" / "map" / "guildhall.json"
SOURCE_ROOT = REPO_ROOT / "app" / "src" / "main" / "java"


class FakeClient:
    def __init__(
        self,
        script=None,
        *,
        state=None,
        screenshot_bytes=PNG_BYTES,
        connect_error=None,
        ping_error=None,
        act_error=None,
        screenshot_error=None,
    ):
        self.inner = FakeDriver(
            script or [],
            screenshot=screenshot_bytes,
            state=state,
            act_error=act_error,
            screenshot_error=screenshot_error,
        )
        self.connect_error = connect_error
        self.ping_error = ping_error
        self.connected = False
        self.closed = False
        self.shutdown_called = False
        self.ports = []
        self.ping_calls = 0
        self.connect_calls = 0
        self.acts = self.inner.acts
        self.snapshot_calls = []
        self.state_calls = 0
        self.screenshot_calls = 0

    def connect(self):
        self.connect_calls += 1
        if self.connect_error is not None:
            raise self.connect_error
        self.connected = True

    def ping(self):
        self.ping_calls += 1
        if self.ping_error is not None:
            raise self.ping_error
        return {"ok": True, "package": "fake", "version": 1}

    def close(self):
        self.closed = True

    def snapshot(self, screenshot=False):
        self.snapshot_calls.append(screenshot)
        reply = self.inner.snapshot(screenshot)
        if screenshot:
            reply = dict(reply)
            reply.setdefault(
                "png_base64",
                base64.b64encode(self.inner.screenshot_bytes).decode("ascii"),
            )
        return reply

    def act(self, action):
        return self.inner.act(action)

    def state(self):
        self.state_calls += 1
        return self.inner.state()

    def screenshot(self):
        self.screenshot_calls += 1
        return self.inner.screenshot()

    def shutdown(self):
        self.shutdown_called = True


class FakeService:
    def __init__(self, recorder, *, start_error=None, emulator_owned=True):
        self.recorder = recorder
        self.start_error = start_error
        self.emulator_owned = emulator_owned
        self.started = False
        self.stopped = False
        self.start_args = None

    def start(self, *, build=False, clean=False):
        self.recorder.append(("start", build, clean))
        if self.start_error is not None:
            raise self.start_error
        self.started = True
        self.start_args = (build, clean)
        return FakeClient()

    def stop(self):
        self.recorder.append(("stop",))
        self.stopped = True


class RuntimeBuilder:
    def __init__(self, testcase, tmp):
        self.tc = testcase
        self.tmp = Path(tmp)
        self.client_factory = None
        self.jev_factory = None
        self.service_factory = None
        self.state_file = self.tmp / "service.json"
        self.wait_for_stop = None
        self.terminate_pid = None
        self.now = lambda: datetime(2026, 12, 16, 12, 0, 0)
        self.port = 47653
        self.avd = "dow480"
        self.stdout = io.StringIO()
        self.stderr = io.StringIO()

    def build(self):
        kwargs = dict(
            project_root=REPO_ROOT,
            map_path=MAP_PATH,
            source_root=SOURCE_ROOT,
            port=self.port,
            avd=self.avd,
            state_file=self.state_file,
            now=self.now,
            wait_for_stop=self.wait_for_stop,
            terminate_pid=self.terminate_pid,
            stdout=self.stdout,
            stderr=self.stderr,
        )
        if self.client_factory is not None:
            kwargs["client_factory"] = self.client_factory
        if self.jev_factory is not None:
            kwargs["jev_factory"] = self.jev_factory
        if self.service_factory is not None:
            kwargs["service_factory"] = self.service_factory
        return Runtime(**kwargs)


def risk_script():
    return [
        snapshot(
            node("guildhall_home_screen", bounds=[0, 0, 480, 800]),
            node("game_card_risk_world", bounds=[10, 100, 470, 200]),
        ),
        snapshot(
            node("game_launcher_risk_world", bounds=[0, 0, 480, 800]),
            node("mode_pass_and_play_card", bounds=[10, 200, 470, 300]),
        ),
        snapshot(
            node("risk_pnp_lobby", bounds=[0, 0, 480, 800]),
            node("risk_start_pnp_match_btn", bounds=[10, 600, 470, 700]),
        ),
        snapshot(node("risk_match_workspace", bounds=[0, 0, 480, 800])),
    ]


class CliTestCase(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.tmp = Path(self._tmp.name)

    def runtime(self):
        builder = RuntimeBuilder(self, self.tmp)
        self.builder = builder
        return builder

    def run_cli(self, argv, runtime):
        code = main(argv, runtime=runtime)
        return code, runtime.stdout.getvalue(), runtime.stderr.getvalue()


class MapCommandsTest(CliTestCase):
    def test_map_coverage_text_contains_games(self):
        runtime = self.runtime().build()
        code, out, err = self.run_cli(["map", "coverage"], runtime)
        self.assertEqual(code, 0, err)
        self.assertIn("risk_world", out)
        self.assertIn("chinatown_1965", out)
        self.assertIn("games", out)

    def test_map_coverage_json(self):
        runtime = self.runtime().build()
        code, out, err = self.run_cli(["map", "coverage", "--json"], runtime)
        self.assertEqual(code, 0, err)
        report = json.loads(out)
        self.assertIn("risk_world", report["mapped_games"])
        self.assertIn("counts", report)
        self.assertIn("tags", report["counts"])

    def test_map_show_prints_map_json(self):
        runtime = self.runtime().build()
        code, out, err = self.run_cli(["map", "show"], runtime)
        self.assertEqual(code, 0, err)
        data = json.loads(out)
        self.assertIn("home", data["screens"])
        self.assertIn("play_default_risk_world", data["goals"])


class RunCommandTest(CliTestCase):
    def test_run_json_returns_handoff_and_writes_trace(self):
        client = FakeClient(risk_script())
        builder = self.runtime()
        builder.client_factory = lambda port: client
        self.assertEqual(builder.port, 47653)
        runtime = builder.build()
        trace_root = self.tmp / "traces"
        code, out, err = self.run_cli(
            [
                "run",
                "start default pass-and-play risk_world",
                "--trace-dir",
                str(trace_root),
                "--json",
            ],
            runtime,
        )
        self.assertEqual(code, 0, err)
        result = json.loads(out)
        self.assertEqual(result["status"], "needs_llm")
        self.assertTrue(result["reason"].startswith("handoff:"))
        self.assertEqual(result["screen_id"], "match_entry_risk_world")
        trace_dir = Path(result["trace_dir"])
        self.assertEqual(trace_dir, trace_root / "20261216-120000")
        self.assertTrue(trace_dir.is_dir())
        self.assertTrue((trace_dir / "trace.jsonl").exists())
        self.assertTrue((trace_dir / "trace.html").exists())
        self.assertTrue(Path(result["screenshot_path"]).exists())
        self.assertIn("elapsed_s", result)
        self.assertEqual(len(client.acts), 3)
        self.assertEqual(
            client.acts[1],
            {"op": "click", "selector": {"testTag": "mode_pass_and_play_card"}, "text": None},
        )
        self.assertTrue(client.closed)

    def test_run_no_jev_does_not_create_jev(self):
        client = FakeClient(risk_script())

        def fail_jev():
            raise AssertionError("jev factory should not be called with --no-jev")

        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = fail_jev
        runtime = builder.build()
        code, out, err = self.run_cli(
            [
                "run",
                "start default pass-and-play risk_world",
                "--trace-dir",
                str(self.tmp / "traces"),
                "--no-jev",
                "--json",
            ],
            runtime,
        )
        self.assertEqual(code, 0, err)
        self.assertEqual(json.loads(out)["status"], "needs_llm")

    def test_run_text_prints_handoff_line(self):
        client = FakeClient(risk_script())
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(
            [
                "run",
                "start default pass-and-play risk_world",
                "--trace-dir",
                str(self.tmp / "traces"),
                "--no-jev",
            ],
            runtime,
        )
        self.assertEqual(code, 0, err)
        handoff_lines = [line for line in out.splitlines() if line.startswith("[HANDOFF]")]
        self.assertEqual(len(handoff_lines), 1)
        line = handoff_lines[0]
        self.assertIn("status=needs_llm", line)
        self.assertIn("reason=handoff:match_entry_risk_world", line)
        self.assertIn("screen=match_entry_risk_world", line)
        self.assertIn("screenshot=", line)
        self.assertIn("trace=", line)

    def test_run_uses_jev_for_fuzzy_instruction(self):
        client = FakeClient(risk_script())
        jev = FakeJev(
            [
                {
                    "answers": {
                        "goal": {
                            "type": "choice",
                            "choice": "play_default_risk_world",
                            "confidence": 0.95,
                        }
                    }
                }
            ]
        )
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = lambda: jev
        runtime = builder.build()
        code, out, err = self.run_cli(
            [
                "run",
                "get me into a risk game",
                "--trace-dir",
                str(self.tmp / "traces"),
                "--json",
            ],
            runtime,
        )
        self.assertEqual(code, 0, err)
        self.assertEqual(len(jev.calls), 1)
        self.assertEqual(json.loads(out)["status"], "needs_llm")

    def test_run_missing_service_prints_actionable_error(self):
        client = FakeClient(connect_error=DriverError("transport", "connection refused"))
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(
            ["run", "start default pass-and-play risk_world", "--json"], runtime
        )
        self.assertEqual(code, 1)
        self.assertIn("serve", err)
        self.assertTrue(client.closed)


class LowLevelCommandsTest(CliTestCase):
    def test_act_test_tag_builds_selector_action(self):
        client = FakeClient()
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(["act", "--test-tag", "mode_pass_and_play_card"], runtime)
        self.assertEqual(code, 0, err)
        self.assertEqual(
            client.acts,
            [{"op": "click", "selector": {"testTag": "mode_pass_and_play_card"}}],
        )
        self.assertEqual(json.loads(out)["ok"], True)
        self.assertTrue(client.closed)

    def test_act_text_type_with_value(self):
        client = FakeClient()
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(
            ["act", "--text", "Player 1", "--op", "type", "--value", "Alice"], runtime
        )
        self.assertEqual(code, 0, err)
        self.assertEqual(
            client.acts,
            [{"op": "type", "selector": {"text": "Player 1"}, "text": "Alice"}],
        )

    def test_act_tap_and_swipe_and_back(self):
        client = FakeClient()
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        self.assertEqual(
            self.run_cli(["act", "--op", "tap", "--x", "0.4", "--y", "0.6"], runtime)[0], 0
        )
        self.assertEqual(self.run_cli(["act", "--op", "back"], runtime)[0], 0)
        self.assertEqual(
            self.run_cli(["act", "--op", "swipe", "--direction", "up"], runtime)[0], 0
        )
        self.assertEqual(
            client.acts,
            [
                {"op": "tap", "x": 0.4, "y": 0.6},
                {"op": "back"},
                {"op": "swipe", "direction": "up"},
            ],
        )

    def test_act_requires_selector_for_click(self):
        client = FakeClient()
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(["act"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("--test-tag", err)
        self.assertEqual(client.acts, [])

    def test_snapshot_json_prints_nodes(self):
        client = FakeClient(
            [snapshot(node("guildhall_home_screen", "GuildHall", bounds=[0, 0, 480, 100]))]
        )
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(["snapshot", "--json"], runtime)
        self.assertEqual(code, 0, err)
        data = json.loads(out)
        self.assertEqual(data["nodes"][0]["testTag"], "guildhall_home_screen")
        self.assertEqual(client.snapshot_calls, [False])

    def test_snapshot_screenshot_saves_png_and_prints_path(self):
        client = FakeClient([snapshot(node("guildhall_home_screen"))])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        out_path = self.tmp / "shots" / "snap.png"
        code, out, err = self.run_cli(
            ["snapshot", "--screenshot", "--out", str(out_path)], runtime
        )
        self.assertEqual(code, 0, err)
        self.assertEqual(client.snapshot_calls, [True])
        self.assertEqual(out_path.read_bytes(), PNG_BYTES)
        self.assertIn("guildhall_home_screen", out)
        self.assertIn(f"screenshot={out_path}", out)
        self.assertIn(f"bytes={len(PNG_BYTES)}", out)

    def test_snapshot_screenshot_json_reports_path_without_base64(self):
        client = FakeClient([snapshot(node("guildhall_home_screen"))])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        out_path = self.tmp / "snap.png"
        code, out, err = self.run_cli(
            ["snapshot", "--screenshot", "--out", str(out_path), "--json"],
            runtime,
        )
        self.assertEqual(code, 0, err)
        data = json.loads(out)
        self.assertEqual(data["screenshot_path"], str(out_path))
        self.assertEqual(data["screenshot_bytes"], len(PNG_BYTES))
        self.assertNotIn("png_base64", data)
        self.assertEqual(data["nodes"][0]["testTag"], "guildhall_home_screen")
        self.assertEqual(out_path.read_bytes(), PNG_BYTES)

    def test_snapshot_screenshot_defaults_to_cwd_snapshot_png(self):
        client = FakeClient([snapshot(node("guildhall_home_screen"))])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        with mock.patch("gh_driver.cli.Path.cwd", return_value=self.tmp):
            code, out, err = self.run_cli(["snapshot", "--screenshot"], runtime)
        self.assertEqual(code, 0, err)
        default_path = self.tmp / "snapshot.png"
        self.assertEqual(default_path.read_bytes(), PNG_BYTES)
        self.assertIn(f"screenshot={default_path}", out)

    def test_snapshot_out_without_screenshot_fails(self):
        client = FakeClient([snapshot(node("guildhall_home_screen"))])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(["snapshot", "--out", "x.png"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("--out requires --screenshot", err)
        self.assertEqual(client.snapshot_calls, [])

    def test_snapshot_screenshot_requires_valid_png_base64(self):
        for reply in (
            {"ok": True, "width": 1, "height": 1, "nodes": []},
            {"ok": True, "width": 1, "height": 1, "nodes": [], "png_base64": "!!!"},
        ):
            with self.subTest(reply=reply):
                client = FakeClient([snapshot(node("guildhall_home_screen"))])
                client.snapshot = lambda screenshot=False, _reply=reply: (
                    client.snapshot_calls.append(screenshot) or _reply
                )
                builder = self.runtime()
                builder.client_factory = lambda port: client
                runtime = builder.build()
                out_path = self.tmp / "bad.png"
                code, out, err = self.run_cli(
                    ["snapshot", "--screenshot", "--out", str(out_path)], runtime
                )
                self.assertEqual(code, 1)
                self.assertIn("png_base64", err)
                self.assertFalse(out_path.exists())

    def test_state_prints_json(self):
        client = FakeClient(state={"ok": True, "route": "guildhall_home"})
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        code, out, err = self.run_cli(["state"], runtime)
        self.assertEqual(code, 0, err)
        self.assertEqual(json.loads(out)["route"], "guildhall_home")

    def test_screenshot_writes_out_file(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        out_path = self.tmp / "nested" / "shot.png"
        code, out, err = self.run_cli(["screenshot", "--out", str(out_path)], runtime)
        self.assertEqual(code, 0, err)
        self.assertTrue(out_path.exists())
        self.assertEqual(out_path.read_bytes(), PNG_BYTES)
        self.assertIn(str(out_path), out)


def box_reply(box=(0.2, 0.4, 0.6, 0.8), confidence=0.9):
    return {
        "answers": {
            "target": {
                "type": "box",
                "box": list(box),
                "confidence": confidence,
            }
        }
    }


class LocateCommandTest(CliTestCase):
    def _runtime_with(self, client, jev_factory):
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = jev_factory
        return builder.build()

    def test_locate_returns_box_confidence_and_suggested_tap(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev([box_reply((0.2, 0.4, 0.6, 0.8), 0.9)])
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 0, err)
        self.assertIn("[0.2, 0.4, 0.6, 0.8]", out)
        self.assertIn("0.9", out)
        self.assertIn("act --op tap --x 0.400 --y 0.600", out)
        self.assertEqual(len(jev.calls), 1)
        call = jev.calls[0]
        self.assertEqual(call["images"], [PNG_BYTES])
        self.assertEqual(call["questions"]["target"]["type"], "box")
        self.assertIn("instructions", call["questions"]["target"])
        self.assertIn("Start button", json.dumps(call["state"]))
        self.assertNotIn("<image-1>", call["state"] if isinstance(call["state"], str) else json.dumps(call["state"]))
        self.assertEqual(client.screenshot_calls, 1)
        self.assertTrue(client.closed)

    def test_locate_json_output(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev([box_reply((0.1, 0.2, 0.3, 0.5), 0.75)])
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Play", "--json"], runtime)
        self.assertEqual(code, 0, err)
        data = json.loads(out)
        self.assertEqual(data["box"], [0.1, 0.2, 0.3, 0.5])
        self.assertAlmostEqual(data["confidence"], 0.75)
        self.assertAlmostEqual(data["center"]["x"], 0.2)
        self.assertAlmostEqual(data["center"]["y"], 0.35)
        self.assertEqual(data["suggested"], "act --op tap --x 0.200 --y 0.350")

    def test_locate_missing_jev_fails_cleanly(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)

        def missing():
            raise JevError("missing_api_key", "missing_api_key")

        runtime = self._runtime_with(client, missing)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("Jev", err)
        self.assertIn("missing_api_key", err)
        self.assertEqual(client.screenshot_calls, 0)

    def test_locate_none_jev_fails_cleanly(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        runtime = self._runtime_with(client, lambda: None)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("Jev", err)

    def test_locate_box_unsupported_error_is_clear(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev(
            [
                JevError(
                    "http_400",
                    "Jev HTTP 400: api_usage_error: Invalid request.",
                )
            ]
        )
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("box", err.lower())
        self.assertIn("does not support", err)
        self.assertIn("http_400", err)
        self.assertEqual(out, "")

    def test_locate_checks_api_key_before_connect_and_screenshot(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = None
        runtime = builder.build()
        with mock.patch(
            "gh_driver.cli.load_api_key",
            side_effect=JevError("missing_api_key", "missing_api_key"),
        ):
            code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("missing_api_key", err)
        self.assertEqual(client.connect_calls, 0)
        self.assertEqual(client.screenshot_calls, 0)

    def test_locate_default_client_loads_key_before_connect(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev([box_reply((0.2, 0.4, 0.6, 0.8), 0.9)])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = None
        runtime = builder.build()
        with mock.patch(
            "gh_driver.cli.load_api_key", return_value="test-key"
        ), mock.patch(
            "gh_driver.cli.JevClient", return_value=jev
        ) as jev_cls:
            code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 0, err)
        jev_cls.assert_called_once_with(api_key="test-key")
        self.assertEqual(client.screenshot_calls, 1)

    def test_locate_jev_error_fails_cleanly_without_leaking_key(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        secret = "sk-cli-test-secret"
        os.environ["OPENCODE_API_KEY"] = secret
        self.addCleanup(os.environ.pop, "OPENCODE_API_KEY", None)
        jev = FakeJev([JevError("http_500", f"bad auth {secret}")])
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("Jev", err)
        self.assertNotIn(secret, out + err)

    def test_locate_unparseable_answer_fails_cleanly(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev([{"answers": {"target": {"type": "box"}}}])
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("box", err.lower())

    def test_locate_rejects_pixel_space_box(self):
        client = FakeClient(screenshot_bytes=PNG_BYTES)
        jev = FakeJev([box_reply((200, 400, 600, 800), 0.9)])
        runtime = self._runtime_with(client, lambda: jev)
        code, out, err = self.run_cli(["locate", "Start button"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("box", err.lower())
        self.assertEqual(out, "")

    def test_locate_rejects_out_of_range_and_degenerate_boxes(self):
        for box in (
            (-0.1, 0.2, 0.5, 0.6),
            (0.2, 0.3, 1.2, 0.6),
            (0.4, 0.4, 0.4, 0.8),
            (0.2, 0.5, 0.6, 0.5),
        ):
            with self.subTest(box=box):
                client = FakeClient(screenshot_bytes=PNG_BYTES)
                jev = FakeJev([box_reply(box, 0.9)])
                runtime = self._runtime_with(client, lambda: jev)
                code, out, err = self.run_cli(["locate", "Start button"], runtime)
                self.assertEqual(code, 1)
                self.assertIn("box", err.lower())

    def test_locate_rejects_invalid_confidence(self):
        for confidence in (1.5, -0.1, float("nan"), float("inf"), "high"):
            with self.subTest(confidence=confidence):
                client = FakeClient(screenshot_bytes=PNG_BYTES)
                jev = FakeJev([box_reply((0.2, 0.4, 0.6, 0.8), confidence)])
                runtime = self._runtime_with(client, lambda: jev)
                code, out, err = self.run_cli(["locate", "Start button"], runtime)
                self.assertEqual(code, 1)
                self.assertIn("box", err.lower())


class ServeStopCommandsTest(CliTestCase):
    def test_serve_starts_writes_state_and_stops_on_signal_loop_exit(self):
        recorder = []
        service = FakeService(recorder, emulator_owned=True)
        builder = self.runtime()
        builder.service_factory = lambda: service
        captured = {}

        def wait_for_stop():
            captured["state"] = json.loads(builder.state_file.read_text())

        builder.wait_for_stop = wait_for_stop
        runtime = builder.build()
        code, out, err = self.run_cli(["serve", "--build", "--clean"], runtime)
        self.assertEqual(code, 0, err)
        ready = json.loads(out.strip().splitlines()[0])
        self.assertEqual(ready, {"status": "ready", "port": 47653})
        self.assertEqual(service.start_args, (True, True))
        self.assertTrue(service.stopped)
        self.assertEqual(captured["state"]["pid"], os.getpid())
        self.assertEqual(captured["state"]["port"], 47653)
        self.assertEqual(captured["state"]["avd"], "dow480")
        self.assertTrue(captured["state"]["emulator_owned"])
        self.assertFalse(builder.state_file.exists())

    def test_serve_start_failure_returns_1_and_no_state(self):
        recorder = []
        service = FakeService(recorder, start_error=RuntimeError("boom"))
        builder = self.runtime()
        builder.service_factory = lambda: service
        runtime = builder.build()
        code, out, err = self.run_cli(["serve"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("boom", err)
        self.assertTrue(service.stopped)
        self.assertFalse(builder.state_file.exists())

    def test_serve_installs_signal_handlers_before_start(self):
        seen = []
        before = signal.getsignal(signal.SIGTERM)

        class SignalCheckingService(FakeService):
            def start(self, *, build=False, clean=False):
                seen.append(signal.getsignal(signal.SIGTERM))
                return super().start(build=build, clean=clean)

        recorder = []
        service = SignalCheckingService(recorder)
        builder = self.runtime()
        builder.service_factory = lambda: service
        builder.wait_for_stop = lambda: None
        runtime = builder.build()
        code, out, err = self.run_cli(["serve"], runtime)
        self.assertEqual(code, 0, err)
        self.assertEqual(len(seen), 1)
        self.assertNotEqual(seen[0], before)
        self.assertNotEqual(seen[0], signal.SIG_DFL)
        self.assertEqual(signal.getsignal(signal.SIGTERM), before)

    def test_serve_interrupt_during_start_stops_service(self):
        recorder = []
        service = FakeService(recorder, start_error=KeyboardInterrupt())
        builder = self.runtime()
        builder.service_factory = lambda: service
        runtime = builder.build()
        code, out, err = self.run_cli(["serve"], runtime)
        self.assertEqual(code, 130)
        self.assertTrue(service.stopped)
        self.assertFalse(builder.state_file.exists())
        self.assertEqual(signal.getsignal(signal.SIGTERM), signal.SIG_DFL)

    def test_serve_cleanup_survives_interrupt_during_stop(self):
        before_int = signal.getsignal(signal.SIGINT)
        before_term = signal.getsignal(signal.SIGTERM)
        observed_signals = {}

        class InterruptingStopService(FakeService):
            def stop(self):
                observed_signals["int"] = signal.getsignal(signal.SIGINT)
                observed_signals["term"] = signal.getsignal(signal.SIGTERM)
                self.recorder.append(("stop",))
                self.stopped = True
                raise KeyboardInterrupt()

        recorder = []
        service = InterruptingStopService(recorder)
        builder = self.runtime()
        builder.service_factory = lambda: service

        def interrupted_wait():
            raise KeyboardInterrupt()

        builder.wait_for_stop = interrupted_wait
        runtime = builder.build()
        code, out, err = self.run_cli(["serve"], runtime)
        self.assertEqual(code, 0, err)
        self.assertTrue(service.stopped)
        self.assertFalse(builder.state_file.exists())
        self.assertEqual(observed_signals["int"], signal.SIG_IGN)
        self.assertEqual(observed_signals["term"], signal.SIG_IGN)
        self.assertEqual(signal.getsignal(signal.SIGINT), before_int)
        self.assertEqual(signal.getsignal(signal.SIGTERM), before_term)

    def test_serve_start_failure_cleanup_shields_signals_and_removes_state(self):
        before_int = signal.getsignal(signal.SIGINT)
        before_term = signal.getsignal(signal.SIGTERM)
        observed_signals = {}

        class InterruptingStartService(FakeService):
            def start(self, *, build=False, clean=False):
                self.recorder.append(("start", build, clean))
                raise KeyboardInterrupt()

            def stop(self):
                observed_signals["int"] = signal.getsignal(signal.SIGINT)
                observed_signals["term"] = signal.getsignal(signal.SIGTERM)
                self.recorder.append(("stop",))
                self.stopped = True
                raise KeyboardInterrupt()

        recorder = []
        service = InterruptingStartService(recorder)
        builder = self.runtime()
        builder.service_factory = lambda: service
        runtime = builder.build()
        code, out, err = self.run_cli(["serve"], runtime)
        self.assertEqual(code, 130)
        self.assertTrue(service.stopped)
        self.assertFalse(builder.state_file.exists())
        self.assertEqual(observed_signals["int"], signal.SIG_IGN)
        self.assertEqual(observed_signals["term"], signal.SIG_IGN)
        self.assertEqual(signal.getsignal(signal.SIGINT), before_int)
        self.assertEqual(signal.getsignal(signal.SIGTERM), before_term)

    def test_stop_shuts_down_client_and_terminates_recorded_pid(self):
        client = FakeClient()
        terminated = []
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.terminate_pid = lambda pid: terminated.append(pid) or True
        builder.state_file.write_text(
            json.dumps({"pid": 43210, "port": 47653, "avd": "dow480", "emulator_owned": True})
        )
        runtime = builder.build()
        code, out, err = self.run_cli(["stop"], runtime)
        self.assertEqual(code, 0, err)
        self.assertTrue(client.shutdown_called)
        self.assertTrue(client.closed)
        self.assertEqual(terminated, [43210])
        self.assertFalse(builder.state_file.exists())
        self.assertIn("stopped", json.loads(out)["status"])

    def test_stop_without_state_file_returns_1(self):
        builder = self.runtime()
        runtime = builder.build()
        code, out, err = self.run_cli(["stop"], runtime)
        self.assertEqual(code, 1)
        self.assertIn("serve", err)

    def test_stop_tolerates_dead_service_and_skips_own_pid(self):
        client = FakeClient(connect_error=DriverError("transport", "refused"))
        terminated = []
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.terminate_pid = lambda pid: terminated.append(pid) or True
        builder.state_file.write_text(json.dumps({"pid": os.getpid(), "port": 47653}))
        runtime = builder.build()
        code, out, err = self.run_cli(["stop"], runtime)
        self.assertEqual(code, 0, err)
        self.assertEqual(terminated, [])
        self.assertFalse(builder.state_file.exists())

    def test_stop_uses_port_from_state_file(self):
        client = FakeClient()
        seen_ports = []
        builder = self.runtime()
        builder.client_factory = lambda port: seen_ports.append(port) or client
        builder.terminate_pid = lambda pid: True
        builder.state_file.write_text(json.dumps({"pid": 999999, "port": 12345}))
        runtime = builder.build()
        code, out, err = self.run_cli(["stop"], runtime)
        self.assertEqual(code, 0, err)
        self.assertEqual(seen_ports, [12345])
        self.assertTrue(client.shutdown_called)

    def test_stop_default_terminator_waits_for_recorded_pid(self):
        client = FakeClient()
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.state_file.write_text(
            json.dumps({"pid": 43210, "port": 47653, "avd": "dow480"})
        )
        runtime = builder.build()
        with mock.patch(
            "gh_driver.cli._terminate_pid_safely", return_value=True
        ) as terminate:
            code, out, err = self.run_cli(["stop"], runtime)
        self.assertEqual(code, 0, err)
        terminate.assert_called_once_with(43210)
        payload = json.loads(out)
        self.assertEqual(payload["status"], "stopped")
        self.assertTrue(payload["terminated"])
        self.assertTrue(payload["shutdown_sent"])


class TerminatePidTest(unittest.TestCase):
    PID = 4242

    def _cmdline_patch(self, tokens):
        raw = b"\x00".join(token.encode("utf-8") for token in tokens) + b"\x00"
        return mock.patch(
            "gh_driver.cli.Path.read_bytes", return_value=raw
        )

    def test_refuses_own_pid(self):
        with mock.patch("gh_driver.cli.os.kill") as fake_kill:
            self.assertFalse(_terminate_pid_safely(os.getpid()))
        fake_kill.assert_not_called()

    def test_process_lookup_error_returns_false(self):
        with mock.patch(
            "gh_driver.cli.os.kill", side_effect=ProcessLookupError()
        ) as fake_kill:
            self.assertFalse(_terminate_pid_safely(self.PID))
        fake_kill.assert_called_once_with(self.PID, 0)

    def test_permission_error_does_not_signal(self):
        with mock.patch(
            "gh_driver.cli.os.kill", side_effect=PermissionError()
        ) as fake_kill:
            self.assertFalse(_terminate_pid_safely(self.PID))
        fake_kill.assert_called_once_with(self.PID, 0)

    def test_rejects_unrelated_process_even_with_gh_driver_path(self):
        tokens = [
            "/usr/bin/editor",
            "/data/game/GuildHall/tools/gh-driver/gh_driver/cli.py",
        ]
        with mock.patch("gh_driver.cli.os.kill") as fake_kill, self._cmdline_patch(
            tokens
        ):
            self.assertFalse(_terminate_pid_safely(self.PID))
        fake_kill.assert_called_once_with(self.PID, 0)

    def test_rejects_unreadable_cmdline(self):
        with mock.patch("gh_driver.cli.os.kill") as fake_kill, mock.patch(
            "gh_driver.cli.Path.read_bytes", side_effect=OSError("gone")
        ):
            self.assertFalse(_terminate_pid_safely(self.PID))
        fake_kill.assert_called_once_with(self.PID, 0)

    def test_sigterm_then_process_exit_returns_true(self):
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)
            if sig == 0 and calls.count(0) >= 2:
                raise ProcessLookupError()

        tokens = ["python3", "-m", "gh_driver", "serve"]
        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens):
            self.assertTrue(_terminate_pid_safely(self.PID))
        self.assertEqual(calls[0], 0)
        self.assertIn(signal.SIGTERM, calls)
        self.assertNotIn(signal.SIGKILL, calls)

    def test_sigterm_escalates_to_sigkill_when_process_stays_alive(self):
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)

        tokens = ["/usr/local/bin/gh_driver", "serve", "--build"]
        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens):
            self.assertTrue(_terminate_pid_safely(self.PID, timeout=0.0))
        self.assertIn(signal.SIGTERM, calls)
        self.assertIn(signal.SIGKILL, calls)

    def test_rejects_module_without_serve(self):
        tokens = ["python3", "-m", "gh_driver", "map", "coverage"]
        with mock.patch("gh_driver.cli.os.kill") as fake_kill, self._cmdline_patch(
            tokens
        ):
            self.assertFalse(_terminate_pid_safely(self.PID))
        fake_kill.assert_called_once_with(self.PID, 0)

    def test_accepts_direct_gh_driver_serve_command(self):
        tokens = ["gh_driver", "serve"]
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)
            if sig == 0 and calls.count(0) >= 2:
                raise ProcessLookupError()

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens):
            self.assertTrue(_terminate_pid_safely(self.PID))
        self.assertIn(signal.SIGTERM, calls)

    def test_default_graceful_wait_exceeds_old_two_second_kill(self):
        tokens = ["python3", "-m", "gh_driver", "serve"]
        clock = {"now": 0.0}
        calls = []
        zero_calls = 0

        def fake_monotonic():
            clock["now"] += 1.0
            return clock["now"]

        def fake_kill(pid, sig):
            nonlocal zero_calls
            calls.append(sig)
            if sig == 0:
                zero_calls += 1
                # Existence check is call 1; polls 2..6 stay alive, poll 7 exits
                # after more than the old 2s deadline but within the new one.
                if zero_calls >= 7:
                    raise ProcessLookupError()

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens), \
                mock.patch(
                    "gh_driver.cli.Path.read_text", side_effect=FileNotFoundError()
                ), \
                mock.patch("gh_driver.cli.time.monotonic", side_effect=fake_monotonic), \
                mock.patch("gh_driver.cli.time.sleep"):
            self.assertTrue(_terminate_pid_safely(self.PID))
        self.assertIn(signal.SIGTERM, calls)
        self.assertNotIn(signal.SIGKILL, calls)
        self.assertGreaterEqual(zero_calls, 7)

    def test_zombie_treated_as_exited_during_wait(self):
        tokens = ["python3", "-m", "gh_driver", "serve"]
        calls = []
        states = iter(
            [
                "4242 (python3) S 1 2 3 4 5 6 7 8 9 10 11 12",
                "4242 (python3) Z 1 2 3 4 5 6 7 8 9 10 11 12",
            ]
        )

        def fake_kill(pid, sig):
            calls.append(sig)

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens), \
                mock.patch(
                    "gh_driver.cli.Path.read_text",
                    side_effect=lambda *args, **kwargs: next(states),
                ), \
                mock.patch("gh_driver.cli.time.sleep"):
            self.assertTrue(_terminate_pid_safely(self.PID))
        self.assertIn(signal.SIGTERM, calls)
        self.assertNotIn(signal.SIGKILL, calls)

    def test_zombie_at_start_returns_false_without_signal(self):
        tokens = ["python3", "-m", "gh_driver", "serve"]
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens), \
                mock.patch(
                    "gh_driver.cli.Path.read_text",
                    return_value="4242 (python3) Z 1 2 3",
                ):
            self.assertFalse(_terminate_pid_safely(self.PID))
        self.assertEqual(calls, [0])

    def test_proc_unavailable_falls_back_to_os_kill(self):
        tokens = ["python3", "-m", "gh_driver", "serve"]
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)
            if sig == 0 and calls.count(0) >= 2:
                raise ProcessLookupError()

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens), \
                mock.patch(
                    "gh_driver.cli.Path.read_text", side_effect=OSError("no /proc")
                ), \
                mock.patch("gh_driver.cli.time.sleep"):
            self.assertTrue(_terminate_pid_safely(self.PID))
        self.assertIn(signal.SIGTERM, calls)
        self.assertNotIn(signal.SIGKILL, calls)

    def test_sigterm_race_exit_before_sigkill_returns_true(self):
        tokens = ["python3", "-m", "gh_driver", "serve"]
        calls = []

        def fake_kill(pid, sig):
            calls.append(sig)
            if sig == signal.SIGKILL:
                raise ProcessLookupError()

        with mock.patch("gh_driver.cli.os.kill", side_effect=fake_kill), \
                self._cmdline_patch(tokens), \
                mock.patch(
                    "gh_driver.cli.Path.read_text", side_effect=FileNotFoundError()
                ):
            self.assertTrue(_terminate_pid_safely(self.PID, timeout=0.0))
        self.assertIn(signal.SIGTERM, calls)
        self.assertIn(signal.SIGKILL, calls)


class JevFactoryTest(CliTestCase):
    def test_create_jev_missing_key_warns_and_returns_none(self):
        builder = self.runtime()
        runtime = builder.build()
        with mock.patch(
            "gh_driver.cli.load_api_key",
            side_effect=JevError("missing_api_key", "missing_api_key"),
        ):
            jev = _create_jev(runtime)
        self.assertIsNone(jev)
        self.assertIn(
            "warning: Jev unavailable (missing_api_key)", runtime.stderr.getvalue()
        )

    def test_create_jev_loads_api_key_for_default_client(self):
        builder = self.runtime()
        runtime = builder.build()
        with mock.patch("gh_driver.cli.load_api_key", return_value="test-key"):
            jev = _create_jev(runtime)
        self.assertIsNotNone(jev)
        self.assertEqual(jev.api_key, "test-key")

    def test_run_missing_key_warns_and_continues_without_jev(self):
        client = FakeClient(
            [snapshot(node("guildhall_home_screen", bounds=[0, 0, 480, 800]))]
        )
        builder = self.runtime()
        builder.client_factory = lambda port: client
        runtime = builder.build()
        with mock.patch(
            "gh_driver.cli.load_api_key",
            side_effect=JevError("missing_api_key", "missing_api_key"),
        ):
            code, out, err = self.run_cli(
                [
                    "run",
                    "do the unknown thing",
                    "--trace-dir",
                    str(self.tmp / "traces"),
                    "--json",
                ],
                runtime,
            )
        self.assertEqual(code, 0, err)
        self.assertIn("warning: Jev unavailable (missing_api_key)", err)
        self.assertEqual(json.loads(out)["reason"], "goal_uncertain")


class ExploreCommandTest(CliTestCase):
    def test_explore_fails_cleanly_when_service_unreachable(self):
        out_path = self.tmp / "candidates.json"
        builder = self.runtime()
        builder.client_factory = lambda port: FakeClient(
            connect_error=DriverError("transport", "connection refused")
        )
        runtime = builder.build()
        code, out, err = self.run_cli(
            ["explore", "--out", str(out_path), "--max-steps", "5"],
            runtime,
        )
        self.assertEqual(code, 1)
        self.assertIn("not reachable", err.lower())
        self.assertFalse(out_path.exists())

    def test_explore_writes_candidates_and_prints_summary(self):
        home = snapshot(
            node("guildhall_home_screen"),
            node("game_card_chinatown_1965"),
        )
        unknown = snapshot(node("mystery_screen", text="Mystery"))
        client = FakeClient([home, unknown])
        builder = self.runtime()
        builder.client_factory = lambda port: client
        builder.jev_factory = lambda: FakeJev([])
        runtime = builder.build()
        out_path = self.tmp / "candidates.json"
        with mock.patch(
            "gh_driver.cli.tempfile.mkdtemp",
            return_value=str(self.tmp / "trace"),
        ):
            code, out, err = self.run_cli(
                ["explore", "--out", str(out_path), "--max-steps", "1"],
                runtime,
            )
        self.assertEqual(code, 0, err)
        self.assertIn("candidates=1", out)
        self.assertIn("stopped=max_steps", out)
        candidates = json.loads(out_path.read_text(encoding="utf-8"))
        self.assertEqual(len(candidates), 1)
        self.assertEqual(candidates[0]["from_screen"], "home")
        self.assertEqual(candidates[0]["action_id"], "home_open_chinatown_1965")
        self.assertTrue(Path(candidates[0]["screenshot"]).exists())
        self.assertTrue(client.closed)

    def test_main_help_exits_zero_without_raising(self):
        runtime = self.runtime().build()
        with mock.patch("sys.stdout", io.StringIO()):
            code = main(["--help"], runtime=runtime)
        self.assertEqual(code, 0)


if __name__ == "__main__":
    unittest.main()
