import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from gh_driver.client import DriverError
from gh_driver.cli import Runtime, main
from gh_driver.explore import Explorer
from gh_driver.jev import JevError
from gh_driver.mapstore import Action, MapStore
from gh_driver.trace import TraceSession
from tests.fakes import (
    FakeDriver,
    FakeJev,
    PNG_BYTES,
    choice_answer,
    jev_reply,
    node,
    snapshot,
)

REPO_ROOT = Path(__file__).resolve().parents[3]
MAP_PATH = REPO_ROOT / "tools" / "gh-driver" / "map" / "guildhall.json"


def home_map():
    return MapStore(
        screens={
            "home": {"title": "Home", "testTagsAll": ["home_screen"]},
            "settings": {"title": "Settings", "testTagsAll": ["settings_screen"]},
        },
        actions=[
            Action(
                id="open_settings",
                from_screen="home",
                label="Open settings",
                selector={"testTag": "settings_btn"},
                to_screen="settings",
                expect_screen="settings",
            ),
            Action(
                id="mode_online_card",
                from_screen="home",
                label="Play online",
                selector={"testTag": "mode_online_card"},
            ),
            Action(
                id="skip_me",
                from_screen="home",
                label="Not for exploration",
                selector={"testTag": "game_card"},
                safe_for_explore=False,
            ),
            Action(
                id="open_game",
                from_screen="home",
                label="Open game",
                selector={"testTag": "game_card"},
            ),
        ],
    )


class ExplorerTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.tmp = Path(self._tmp.name)
        self.trace = TraceSession(self.tmp / "trace")

    def explore(self, mapstore, driver, jev=None, *, max_steps=50):
        output_path = self.tmp / "candidates.json"
        explorer = Explorer(
            driver, mapstore, jev, self.trace, max_steps=max_steps
        )
        return explorer.explore(output_path), output_path

    def test_walks_safe_actions_skips_unsafe_and_captures_new_screen(self):
        home = snapshot(
            node("home_screen"),
            node("settings_btn", text="Settings"),
            node("game_card", text="Game"),
            node("mode_online_card", text="Online"),
        )
        settings = snapshot(node("settings_screen", text="Settings screen"))
        unknown = snapshot(
            node("mystery_screen", text="Mystery Screen"),
            node("hidden_tag", text="Hidden thing", visible=False),
        )
        driver = FakeDriver([home, settings, home, unknown])
        jev = FakeJev(
            [jev_reply(label=choice_answer("Mystery Screen", 0.9))]
        )

        result, output_path = self.explore(home_map(), driver, jev)

        self.assertEqual(
            [act.get("selector") for act in driver.acts],
            [
                {"testTag": "settings_btn"},
                None,
                {"testTag": "game_card"},
            ],
        )
        self.assertEqual(driver.acts[1], {"op": "back"})
        for act in driver.acts:
            selector = act.get("selector") or {}
            self.assertNotEqual(selector.get("testTag"), "mode_online_card")
        self.assertEqual(result.visited, ["home", "settings"])
        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual(result.candidates_path, str(output_path))

        candidates = json.loads(output_path.read_text(encoding="utf-8"))
        self.assertEqual(len(candidates), 1)
        candidate = candidates[0]
        self.assertEqual(candidate["from_screen"], "home")
        self.assertEqual(candidate["action_id"], "open_game")
        self.assertEqual(candidate["selector"], {"testTag": "game_card"})
        self.assertIsNone(candidate["to_screen"])
        self.assertEqual(candidate["visible_tags"], ["mystery_screen"])
        self.assertEqual(candidate["visible_text"], ["Mystery Screen"])
        self.assertEqual(candidate["label"], "Mystery Screen")
        self.assertTrue(Path(candidate["screenshot"]).exists())
        self.assertTrue(Path(candidate["screenshot"]).is_file())
        self.assertTrue(candidate["created_at"])

        self.assertEqual(len(jev.calls), 1)
        question = jev.calls[0]["questions"]["label"]
        self.assertEqual(question["type"], "choice")
        self.assertTrue(question["question"])
        self.assertIn("Mystery Screen", question["criteria"])
        self.assertEqual(jev.calls[0]["images"], [PNG_BYTES])
        self.assertNotIn("<image-1>", json.dumps(jev.calls[0]["state"]))

    def test_ambiguous_selector_records_candidate_without_acting(self):
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=[
                Action(
                    id="ambiguous",
                    from_screen="home",
                    label="Play",
                    selector={"text": "Play"},
                )
            ],
        )
        home = snapshot(
            node("home_screen"),
            node("play_a", text="Play"),
            node("play_b", text="Play"),
        )
        driver = FakeDriver([home])

        result, _ = self.explore(mapstore, driver)

        self.assertEqual(driver.acts, [])
        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual(len(result.candidates), 1)
        candidate = result.candidates[0]
        self.assertEqual(candidate["reason"], "ambiguous_selector")
        self.assertEqual(candidate["action_id"], "ambiguous")
        self.assertEqual(candidate["from_screen"], "home")
        self.assertIsNone(candidate["to_screen"])
        self.assertIsNone(candidate["label"])

    def test_disabled_and_hidden_nodes_are_skipped(self):
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=[
                Action(
                    id="disabled",
                    from_screen="home",
                    label="Disabled",
                    selector={"testTag": "disabled_btn"},
                ),
                Action(
                    id="hidden",
                    from_screen="home",
                    label="Hidden",
                    selector={"testTag": "hidden_btn"},
                ),
            ],
        )
        home = snapshot(
            node("home_screen"),
            node("disabled_btn", enabled=False),
            node("hidden_btn", visible=False),
        )
        driver = FakeDriver([home])

        result, _ = self.explore(mapstore, driver)

        self.assertEqual(driver.acts, [])
        reasons = {
            candidate["action_id"]: candidate["reason"]
            for candidate in result.candidates
        }
        self.assertEqual(
            reasons, {"disabled": "disabled_node", "hidden": "hidden_node"}
        )

    def test_scroll_to_acts_on_offscreen_node(self):
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=[
                Action(
                    id="scroll_to_offscreen",
                    from_screen="home",
                    label="Scroll to offscreen card",
                    op="scroll_to",
                    selector={"testTagPrefix": "game_card_offscreen"},
                    to_screen="home",
                    expect_screen="home",
                )
            ],
        )
        home = snapshot(
            node("home_screen"),
            node(
                "game_card_offscreen",
                bounds=[10, 900, 470, 980],
                clickable=False,
            ),
            height=800,
        )
        driver = FakeDriver([home])

        result, _ = self.explore(mapstore, driver)

        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual(len(driver.acts), 1)
        self.assertEqual(driver.acts[0]["op"], "scroll_to")
        self.assertEqual(
            driver.acts[0]["selector"],
            {"testTagPrefix": "game_card_offscreen"},
        )
        self.assertEqual(result.candidates, [])

    def test_max_steps_respected(self):
        actions = [
            Action(
                id=f"click_{name}",
                from_screen="home",
                label=f"Click {name}",
                selector={"testTag": f"{name}_btn"},
            )
            for name in ("a", "b", "c")
        ]
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=actions,
        )
        home = snapshot(
            node("home_screen"),
            node("a_btn"),
            node("b_btn"),
            node("c_btn"),
        )
        driver = FakeDriver([home])

        result, _ = self.explore(mapstore, driver, max_steps=2)

        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(
            [act["selector"]["testTag"] for act in driver.acts],
            ["a_btn", "b_btn"],
        )
        self.assertEqual(result.stopped_reason, "max_steps")

    def test_lost_track_after_back_mismatch_stops_exploration(self):
        mapstore = MapStore(
            screens={
                "home": {"testTagsAll": ["home_screen"]},
                "settings": {"testTagsAll": ["settings_screen"]},
            },
            actions=[
                Action(
                    id="open_settings",
                    from_screen="home",
                    label="Open settings",
                    selector={"testTag": "settings_btn"},
                    to_screen="settings",
                    expect_screen="settings",
                ),
                Action(
                    id="open_more",
                    from_screen="home",
                    label="Open more",
                    selector={"testTag": "more_btn"},
                ),
            ],
        )
        home = snapshot(node("home_screen"), node("settings_btn"), node("more_btn"))
        settings = snapshot(node("settings_screen"))
        # The back action fails to restore home (stays on settings).
        driver = FakeDriver([home, settings, settings])

        result, _ = self.explore(mapstore, driver)

        self.assertEqual(result.stopped_reason, "lost_track")
        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(driver.acts[1], {"op": "back"})
        self.assertEqual(result.visited, ["home", "settings"])

    def test_jev_error_fails_soft_with_null_label(self):
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=[
                Action(
                    id="open_game",
                    from_screen="home",
                    label="Open game",
                    selector={"testTag": "game_card"},
                )
            ],
        )
        home = snapshot(node("home_screen"), node("game_card"))
        unknown = snapshot(node("mystery_screen", text="Mystery Screen"))
        driver = FakeDriver([home, unknown])
        jev = FakeJev([JevError("timeout", "Jev request timed out")])

        result, _ = self.explore(mapstore, driver, jev)

        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual(len(result.candidates), 1)
        self.assertIsNone(result.candidates[0]["label"])
        self.assertEqual(len(driver.acts), 1)
        self.assertEqual(len(jev.calls), 1)

    def test_explore_never_modifies_map_file(self):
        initial = MAP_PATH.read_bytes()
        map_copy = self.tmp / "guildhall.json"
        map_copy.write_bytes(initial)
        mapstore = MapStore.load(map_copy)
        home = snapshot(node("guildhall_home_screen"))
        driver = FakeDriver([home])

        result, _ = self.explore(mapstore, driver, max_steps=2)

        self.assertEqual(map_copy.read_bytes(), initial)
        self.assertEqual(MAP_PATH.read_bytes(), initial)
        self.assertEqual(driver.acts, [])
        self.assertEqual(result.stopped_reason, "max_steps")
        self.assertTrue(result.candidates)
        self.assertTrue(
            all(
                candidate["reason"] == "selector_not_found"
                for candidate in result.candidates
            )
        )

    def test_initial_snapshot_failure_preserves_existing_candidates(self):
        output_dir = self.tmp / "out"
        output_dir.mkdir()
        output_path = output_dir / "candidates.json"
        existing = '[{"from_screen": "keep_me"}]\n'
        output_path.write_text(existing, encoding="utf-8")
        driver = FakeDriver(
            [], snapshot_errors=[DriverError("transport", "no connection")]
        )
        explorer = Explorer(driver, home_map(), None, self.trace)
        with self.assertRaises(DriverError):
            explorer.explore(output_path)
        self.assertEqual(output_path.read_text(encoding="utf-8"), existing)
        self.assertEqual([path.name for path in output_dir.iterdir()], ["candidates.json"])

    def test_candidates_write_is_atomic_and_cleans_up_temp_file(self):
        output_dir = self.tmp / "out"
        output_dir.mkdir()
        output_path = output_dir / "candidates.json"
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}}, actions=[]
        )
        driver = FakeDriver([snapshot(node("home_screen"))])
        explorer = Explorer(driver, mapstore, None, self.trace)

        result = explorer.explore(output_path)

        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual([path.name for path in output_dir.iterdir()], ["candidates.json"])
        self.assertEqual(json.loads(output_path.read_text(encoding="utf-8")), [])

        existing = '[{"from_screen": "keep_me"}]\n'
        output_path.write_text(existing, encoding="utf-8")
        with mock.patch(
            "gh_driver.explore.os.replace", side_effect=OSError("disk full")
        ):
            with self.assertRaises(OSError):
                Explorer(
                    FakeDriver([snapshot(node("home_screen"))]),
                    mapstore,
                    None,
                    self.trace,
                ).explore(output_path)
        self.assertEqual(output_path.read_text(encoding="utf-8"), existing)
        self.assertEqual([path.name for path in output_dir.iterdir()], ["candidates.json"])

    def test_jev_label_rejects_invalid_confidence(self):
        mapstore = MapStore(
            screens={"home": {"testTagsAll": ["home_screen"]}},
            actions=[
                Action(
                    id="open_game",
                    from_screen="home",
                    label="Open game",
                    selector={"testTag": "game_card"},
                )
            ],
        )
        home = snapshot(node("home_screen"), node("game_card"))
        unknown = snapshot(node("mystery_screen", text="Mystery Screen"))
        for confidence in (
            float("nan"),
            float("inf"),
            float("-inf"),
            1.5,
            -0.1,
            True,
            "0.9",
            None,
        ):
            with self.subTest(confidence=confidence):
                driver = FakeDriver([home, unknown])
                jev = FakeJev(
                    [jev_reply(label=choice_answer("Mystery Screen", confidence))]
                )
                result, _ = self.explore(mapstore, driver, jev)
                self.assertEqual(len(result.candidates), 1)
                self.assertIsNone(result.candidates[0]["label"])

    def test_unknown_destination_returns_to_source_to_continue(self):
        mapstore = MapStore(
            screens={
                "home": {"testTagsAll": ["home_screen"]},
                "settings": {"testTagsAll": ["settings_screen"]},
            },
            actions=[
                Action(
                    id="open_game",
                    from_screen="home",
                    label="Open game",
                    selector={"testTag": "game_card"},
                ),
                Action(
                    id="open_settings",
                    from_screen="home",
                    label="Open settings",
                    selector={"testTag": "settings_btn"},
                ),
            ],
        )
        home = snapshot(
            node("home_screen"), node("game_card"), node("settings_btn")
        )
        unknown = snapshot(node("mystery_screen", text="Mystery Screen"))
        settings = snapshot(node("settings_screen"))
        driver = FakeDriver([home, unknown, home, settings, home])

        result, _ = self.explore(mapstore, driver, max_steps=5)

        self.assertEqual(result.stopped_reason, "completed")
        self.assertEqual(len(result.candidates), 1)
        self.assertEqual(
            [act["op"] for act in driver.acts],
            ["click", "back", "click", "back"],
        )
        self.assertEqual(
            driver.acts[2]["selector"], {"testTag": "settings_btn"}
        )
        self.assertEqual(result.visited, ["home", "settings"])


class MapAddActionTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.tmp = Path(self._tmp.name)
        self.map_path = self.tmp / "guildhall.json"
        mapstore = MapStore(
            screens={
                "home": {"title": "Home", "testTagsAll": ["home_screen"]},
                "settings": {
                    "title": "Settings",
                    "testTagsAll": ["settings_screen"],
                },
            },
            actions=[],
        )
        self.map_path.write_text(
            json.dumps(mapstore.to_dict(), ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )

    def run_cli(self, argv):
        runtime = Runtime(
            map_path=self.map_path,
            stdout=io.StringIO(),
            stderr=io.StringIO(),
        )
        code = main(argv, runtime=runtime)
        return code, runtime.stdout.getvalue(), runtime.stderr.getvalue()

    def test_map_add_action_appends_valid_action_and_leaves_no_temp_file(self):
        code, out, err = self.run_cli(
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                '{"testTag": "settings_btn"}',
                "--expect-screen",
                "settings",
            ]
        )
        self.assertEqual(code, 0, err)
        payload = json.loads(out)
        self.assertEqual(payload["status"], "added")
        self.assertEqual(payload["id"], "home__open_settings")

        mapstore = MapStore.load(self.map_path)
        mapstore.validate()
        action = mapstore.find_action("home__open_settings")
        self.assertEqual(action.from_screen, "home")
        self.assertEqual(action.label, "Open settings")
        self.assertEqual(action.op, "click")
        self.assertEqual(action.selector, {"testTag": "settings_btn"})
        self.assertEqual(action.expect_screen, "settings")
        self.assertEqual(action.to_screen, "settings")
        self.assertTrue(action.safe_for_explore)
        self.assertEqual(
            sorted(path.name for path in self.tmp.iterdir()),
            ["guildhall.json"],
        )

        code, out, err = self.run_cli(
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                '{"testTag": "settings_btn"}',
                "--expect-screen",
                "settings",
                "--id",
                "custom_action",
                "--no-safe",
                "--op",
                "scroll_to",
            ]
        )
        self.assertEqual(code, 0, err)
        mapstore = MapStore.load(self.map_path)
        custom = mapstore.find_action("custom_action")
        self.assertFalse(custom.safe_for_explore)
        self.assertEqual(custom.op, "scroll_to")
        self.assertEqual(
            sorted(path.name for path in self.tmp.iterdir()),
            ["guildhall.json"],
        )

        # Default id derivation stays unique.
        code, out, err = self.run_cli(
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                '{"testTag": "settings_btn"}',
                "--expect-screen",
                "settings",
            ]
        )
        self.assertEqual(code, 0, err)
        self.assertEqual(json.loads(out)["id"], "home__open_settings_2")

    def test_map_add_action_rejects_invalid_references_without_changing_map(self):
        initial = self.map_path.read_bytes()
        cases = [
            [
                "map",
                "add-action",
                "--from-screen",
                "missing_screen",
                "--label",
                "Open settings",
                "--selector-json",
                '{"testTag": "settings_btn"}',
                "--expect-screen",
                "settings",
            ],
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                '{"testTag": "settings_btn"}',
                "--expect-screen",
                "missing_screen",
            ],
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                "{not json",
                "--expect-screen",
                "settings",
            ],
            [
                "map",
                "add-action",
                "--from-screen",
                "home",
                "--label",
                "Open settings",
                "--selector-json",
                "[]",
                "--expect-screen",
                "settings",
            ],
        ]
        for argv in cases:
            with self.subTest(argv=argv):
                code, out, err = self.run_cli(argv)
                self.assertEqual(code, 1)
                self.assertTrue(err.strip())
                self.assertEqual(self.map_path.read_bytes(), initial)
                self.assertEqual(
                    sorted(path.name for path in self.tmp.iterdir()),
                    ["guildhall.json"],
                )

    def test_map_add_action_rejects_invalid_selector_and_op(self):
        initial = self.map_path.read_bytes()
        cases = [
            (
                [
                    "map", "add-action",
                    "--from-screen", "home",
                    "--label", "Open settings",
                    "--selector-json", "{}",
                    "--expect-screen", "settings",
                ],
                "selector",
            ),
            (
                [
                    "map", "add-action",
                    "--from-screen", "home",
                    "--label", "Open settings",
                    "--selector-json", '{"testTagg": "settings_btn"}',
                    "--expect-screen", "settings",
                ],
                "unsupported selector key",
            ),
            (
                [
                    "map", "add-action",
                    "--from-screen", "home",
                    "--label", "Open settings",
                    "--selector-json", '{"testTag": "settings_btn", "bogus": "x"}',
                    "--expect-screen", "settings",
                ],
                "unsupported selector key",
            ),
            (
                [
                    "map", "add-action",
                    "--from-screen", "home",
                    "--label", "Open settings",
                    "--selector-json", '{"testTag": "settings_btn"}',
                    "--expect-screen", "settings",
                    "--op", "tapp",
                ],
                "unsupported op 'tapp'",
            ),
        ]
        for argv, fragment in cases:
            with self.subTest(fragment=fragment, argv=argv):
                code, out, err = self.run_cli(argv)
                self.assertEqual(code, 1)
                self.assertIn(fragment, err)
                self.assertEqual(self.map_path.read_bytes(), initial)
                self.assertEqual(
                    sorted(path.name for path in self.tmp.iterdir()),
                    ["guildhall.json"],
                )

    def test_map_add_action_atomic_write_failure_preserves_map(self):
        initial = self.map_path.read_bytes()
        with mock.patch(
            "gh_driver.cli.os.replace", side_effect=OSError("disk full")
        ):
            code, out, err = self.run_cli(
                [
                    "map",
                    "add-action",
                    "--from-screen",
                    "home",
                    "--label",
                    "Open settings",
                    "--selector-json",
                    '{"testTag": "settings_btn"}',
                    "--expect-screen",
                    "settings",
                ]
            )
        self.assertEqual(code, 1)
        self.assertIn("disk full", err)
        self.assertEqual(self.map_path.read_bytes(), initial)
        self.assertEqual(
            sorted(path.name for path in self.tmp.iterdir()),
            ["guildhall.json"],
        )


if __name__ == "__main__":
    unittest.main()
