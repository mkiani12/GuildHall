import json
import os
import sys
import tempfile
import time
import unittest
from pathlib import Path

from gh_driver.jev import JevClient, JevError, load_api_key
from gh_driver.mapstore import MapStore, is_visible_node, screen_tags
from gh_driver.router import Router
from gh_driver.service import DriverService
from gh_driver.trace import TraceSession

PNG_MAGIC = b"\x89PNG\r\n\x1a\n"

CATALOG_GAME_IDS = (
    "chinatown_1965",
    "risk_world",
    "terraforming_mars",
    "dead_of_winter",
    "shelem_classic",
    "hokm_classic",
    "hearts_classic",
    "haft_khabis",
)


def _build_jev():
    try:
        return JevClient(api_key=load_api_key())
    except JevError:
        return None


def _start_service(project_root, game_id):
    last_error = None
    for attempt in range(2):
        service = DriverService(project_root, start_timeout_s=75.0)
        try:
            client = service.start(build=False, clean=True)
            return service, client
        except (RuntimeError, TimeoutError) as exc:
            last_error = exc
            try:
                service.stop()
            except Exception:
                pass
            if attempt == 0:
                print(
                    f"[live-games] {game_id}: service start failed "
                    f"({type(exc).__name__}); retrying clean profile",
                    flush=True,
                )
    raise last_error


def _last_ok_snapshot(trace_dir: Path):
    trace_file = trace_dir / "trace.jsonl"
    last = None
    for line in trace_file.read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        entry = json.loads(line)
        if entry.get("command") != "snapshot":
            continue
        response = entry.get("response")
        if isinstance(response, dict) and response.get("ok"):
            last = response
    return last


@unittest.skipUnless(
    os.environ.get("GH_DRIVER_LIVE_GAMES") == "1", "live all-games smoke test"
)
class LiveGamesSmokeTest(unittest.TestCase):
    def test_default_pass_and_play_routes_hand_off_for_all_games(self):
        project_root = Path(__file__).resolve().parents[3]
        driver_root = Path(__file__).resolve().parents[1]
        mapstore = MapStore.load(driver_root / "map" / "guildhall.json")
        mapstore.validate()

        timings = []
        with tempfile.TemporaryDirectory(prefix="gh-driver-live-games-") as tmp:
            for game_id in CATALOG_GAME_IDS:
                with self.subTest(game_id=game_id):
                    service = None
                    try:
                        service, client = _start_service(project_root, game_id)
                        trace_dir = Path(tmp) / game_id / "trace"
                        trace = TraceSession(trace_dir)
                        router = Router(client, mapstore, _build_jev(), trace)

                        started = time.monotonic()
                        result = router.run(
                            f"start default pass-and-play {game_id}"
                        )
                        elapsed = time.monotonic() - started
                        timings.append((game_id, elapsed))
                        print(
                            f"[live-games] {game_id}: navigation_s={elapsed:.3f} "
                            f"status={result.status} screen={result.screen_id} "
                            f"reason={result.reason} steps={len(result.steps)}",
                            flush=True,
                        )

                        self.assertEqual(result.status, "needs_llm")
                        self.assertTrue(
                            result.reason.startswith("handoff:"),
                            f"unexpected reason {result.reason!r}",
                        )
                        self.assertEqual(result.screen_id, f"match_entry_{game_id}")
                        self.assertLess(
                            elapsed,
                            15.0,
                            f"{game_id} navigation took {elapsed:.3f}s",
                        )

                        final_snapshot = _last_ok_snapshot(trace_dir)
                        self.assertIsNotNone(final_snapshot)
                        self.assertEqual(
                            mapstore.identify(final_snapshot).screen_id,
                            f"match_entry_{game_id}",
                        )
                        visible_tags = {
                            node.get("testTag")
                            for node in final_snapshot.get("nodes", [])
                            if is_visible_node(node, final_snapshot)
                            and isinstance(node.get("testTag"), str)
                        }
                        match_tags = set(
                            screen_tags(
                                mapstore.screens[f"match_entry_{game_id}"]
                            )
                        )
                        lobby_tags = set(
                            screen_tags(mapstore.screens[f"lobby_{game_id}"])
                        )
                        self.assertTrue(
                            match_tags.issubset(visible_tags),
                            f"{game_id} match tags not visible: "
                            f"{match_tags - visible_tags}",
                        )
                        self.assertEqual(
                            lobby_tags & visible_tags,
                            set(),
                            f"{game_id} outgoing lobby still visible at handoff",
                        )

                        clickable_keys = {
                            (
                                node.get("testTag"),
                                node.get("text"),
                                node.get("contentDescription"),
                            )
                            for node in final_snapshot.get("nodes", [])
                            if isinstance(node, dict)
                            and is_visible_node(node, final_snapshot)
                            and node.get("clickable")
                            and node.get("enabled") is not False
                        }
                        self.assertTrue(result.candidates)
                        for candidate in result.candidates:
                            self.assertIn(
                                (
                                    candidate.get("testTag"),
                                    candidate.get("text"),
                                    candidate.get("contentDescription"),
                                ),
                                clickable_keys,
                            )

                        self.assertIsNotNone(result.screenshot_path)
                        shot = Path(result.screenshot_path)
                        self.assertTrue(shot.is_file())
                        self.assertTrue(shot.read_bytes().startswith(PNG_MAGIC))
                    finally:
                        if service is not None:
                            service.stop()

        print("=== Live all-games navigation timings ===", flush=True)
        for game_id, elapsed in timings:
            print(f"{game_id}: {elapsed:.3f}s", flush=True)
        sys.stdout.flush()


if __name__ == "__main__":
    unittest.main()
