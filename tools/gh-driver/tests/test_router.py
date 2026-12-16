import json
import shutil
import tempfile
import unittest
from pathlib import Path

from gh_driver.client import DriverError
from gh_driver.jev import JevError
from gh_driver.mapstore import Action, Goal, MapStore
from gh_driver.router import Router, RunResult
from gh_driver.trace import TraceSession
from tests.fakes import (
    FakeDriver,
    FakeJev,
    choice_answer,
    jev_reply,
    node,
    snapshot,
)


def make_map(screens=None, actions=None, goals=None):
    base_screens = {
        "home": {
            "title": "GuildHall Home",
            "testTagsAny": ["home_screen"],
            "handoff": False,
        },
        "launcher": {
            "title": "Risk Launcher",
            "testTagsAll": ["launcher_screen"],
            "handoff": False,
        },
        "lobby": {
            "title": "Risk Lobby",
            "testTagsAll": ["lobby_screen"],
            "handoff": False,
        },
        "match_entry": {
            "title": "Risk Match Entry",
            "testTagsAll": ["match_screen"],
            "handoff": True,
            "handoff_reason": "match_entry",
        },
    }
    base_actions = [
        Action(
            id="open_launcher",
            from_screen="home",
            label="Open launcher",
            selector={"testTag": "open_btn"},
            to_screen="launcher",
            expect_screen="launcher",
        ),
        Action(
            id="start_match",
            from_screen="launcher",
            label="Start match",
            selector={"testTag": "start_btn"},
            to_screen="match_entry",
            expect_screen="match_entry",
        ),
    ]
    base_goals = {
        "play_risk": Goal(
            id="play_risk",
            aliases=["play risk", "start default risk"],
            steps=["open_launcher", "start_match"],
            handoff_screen="match_entry",
        )
    }
    return MapStore(
        screens=base_screens if screens is None else screens,
        actions=base_actions if actions is None else actions,
        goals=base_goals if goals is None else goals,
    )


def home_snap(open_node=None):
    if open_node is None:
        open_node = node("open_btn", "Open", index=1)
    return snapshot(node("home_screen", clickable=False, index=0), open_node)


def launcher_snap():
    return snapshot(
        node("launcher_screen", clickable=False, index=0),
        node("start_btn", "Start match", index=1),
    )


def lobby_snap():
    return snapshot(
        node("lobby_screen", clickable=False, index=0),
        node("back_btn", "Back", index=1),
    )


def match_snap():
    return snapshot(
        node("match_screen", clickable=False, index=0),
        node("attack_btn", "Attack", index=1),
        node("end_turn_btn", "End Turn", index=2),
    )


def overlay_snap(*extra):
    return snapshot(node("mystery_overlay", clickable=False, index=0), *extra)


class RouterTestBase(unittest.TestCase):
    def setUp(self):
        self.tmp = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.tmp, ignore_errors=True)

    def make_router(self, driver, jev=None, mapstore=None, **kwargs):
        trace = TraceSession(self.tmp / "trace")
        router = Router(driver, mapstore or make_map(), jev, trace, **kwargs)
        return router, trace

    def trace_entries(self, trace):
        path = trace.directory / "trace.jsonl"
        if not path.exists():
            return []
        return [
            json.loads(line)
            for line in path.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]

    def assert_choice_question(self, question):
        self.assertEqual(question["type"], "choice")
        self.assertEqual(set(question), {"type", "question", "criteria"})
        self.assertIsInstance(question["question"], str)
        self.assertTrue(question["question"].strip())
        self.assertIsInstance(question["criteria"], dict)
        self.assertTrue(question["criteria"])
        self.assertNotIn("instructions", question)


class ExactRouteTest(RouterTestBase):
    def test_exact_alias_route_runs_actions_in_order_and_hands_off(self):
        driver = FakeDriver(
            [home_snap(), launcher_snap(), match_snap()],
            state={"phase": "setup", "player": "red"},
        )
        router, trace = self.make_router(driver)

        result = router.run("  Play RISK!! ")

        self.assertIsInstance(result, RunResult)
        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(result.screen_id, "match_entry")
        self.assertEqual(
            [act["selector"] for act in driver.acts],
            [{"testTag": "open_btn"}, {"testTag": "start_btn"}],
        )
        self.assertEqual([act["op"] for act in driver.acts], ["click", "click"])
        self.assertEqual([act["text"] for act in driver.acts], [None, None])
        self.assertEqual(len(result.steps), 2)
        self.assertTrue(all(step["ok"] for step in result.steps))
        self.assertEqual(result.steps[0]["action"], "open_launcher")
        self.assertEqual(result.steps[0]["screen_before"], "home")
        self.assertEqual(result.steps[0]["screen_after"], "launcher")
        self.assertEqual(result.steps[1]["action"], "start_match")
        self.assertEqual(result.steps[1]["screen_after"], "match_entry")
        self.assertEqual(result.state, {"phase": "setup", "player": "red"})
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertIsNotNone(result.screenshot_path)
        screenshot = Path(result.screenshot_path)
        self.assertTrue(screenshot.exists())
        self.assertEqual(screenshot.parent, trace.directory)
        self.assertIn("_annotated", screenshot.name)
        candidate_tags = [c.get("testTag") for c in result.candidates]
        self.assertIn("attack_btn", candidate_tags)
        self.assertIn("end_turn_btn", candidate_tags)
        self.assertIn("Attack", [c.get("label") for c in result.candidates])

        data = result.to_dict()
        json.dumps(data)
        self.assertEqual(data["status"], "needs_llm")
        self.assertEqual(data["reason"], "handoff:match_entry")
        self.assertEqual(data["trace_dir"], str(trace.directory))
        self.assertIsInstance(data["screenshot_path"], str)
        self.assertEqual(len(data["steps"]), 2)
        self.assertEqual(data["state"]["phase"], "setup")

        entries = self.trace_entries(trace)
        commands = [entry["command"] for entry in entries]
        self.assertIn("act", commands)
        self.assertIn("snapshot", commands)
        for entry in entries:
            self.assertIn("duration_ms", entry)
            self.assertIn("screen_before", entry)
            self.assertIn("screen_after", entry)
        self.assertTrue((trace.directory / "trace.jsonl").exists())
        self.assertTrue((trace.directory / "trace.html").exists())
        pngs = list(trace.directory.glob("*.png"))
        self.assertTrue(any(name.endswith("_raw.png") for name in (p.name for p in pngs)))
        self.assertTrue(
            any(name.endswith("_annotated.png") for name in (p.name for p in pngs))
        )

    def test_exact_goal_id_matches_without_jev(self):
        driver = FakeDriver([home_snap(), launcher_snap(), match_snap()])
        jev = FakeJev([])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play_risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(jev.calls, [])
        self.assertEqual(len(driver.acts), 2)

    def test_text_value_is_passed_as_act_text(self):
        actions = [
            Action(
                id="type_name",
                from_screen="home",
                label="Type name",
                op="type",
                selector={"testTag": "name_field"},
                value="Alice",
                to_screen="home",
                expect_screen="home",
            )
        ]
        goals = {
            "type_only": Goal(id="type_only", aliases=["type name"], steps=["type_name"])
        }
        mapstore = make_map(actions=actions, goals=goals)
        field_snap = snapshot(
            node("home_screen", clickable=False, index=0),
            node("name_field", index=1, clickable=True),
        )
        driver = FakeDriver([field_snap, field_snap])
        router, _ = self.make_router(driver, mapstore=mapstore)

        result = router.run("type name")

        self.assertEqual(result.status, "completed")
        self.assertEqual(
            driver.acts,
            [{"op": "type", "selector": {"testTag": "name_field"}, "text": "Alice"}],
        )

    def test_completed_route_without_handoff_returns_completed(self):
        goals = {
            "open_only": Goal(
                id="open_only", aliases=["open launcher"], steps=["open_launcher"]
            )
        }
        mapstore = make_map(goals=goals)
        driver = FakeDriver([home_snap(), launcher_snap()], state={"ok": True})
        router, trace = self.make_router(driver, mapstore=mapstore)

        result = router.run("open launcher")

        self.assertEqual(result.status, "completed")
        self.assertEqual(result.reason, "completed")
        self.assertEqual(result.screen_id, "launcher")
        self.assertIsNotNone(result.screenshot_path)
        self.assertTrue(Path(result.screenshot_path).exists())
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertEqual(len(result.steps), 1)
        self.assertIn("start_btn", [c.get("testTag") for c in result.candidates])
        json.dumps(result.to_dict())

    def test_handoff_screen_before_next_step_stops_route(self):
        screens = {
            "home": {"title": "Home", "testTagsAny": ["home_screen"], "handoff": False},
            "launcher": {
                "title": "Launcher",
                "testTagsAll": ["launcher_screen"],
                "handoff": True,
                "handoff_reason": "launcher_ready",
            },
            "match_entry": {
                "title": "Match",
                "testTagsAll": ["match_screen"],
                "handoff": True,
            },
        }
        driver = FakeDriver([home_snap(), launcher_snap()])
        router, _ = self.make_router(driver, mapstore=make_map(screens=screens))

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:launcher")
        self.assertEqual(result.screen_id, "launcher")
        self.assertEqual(len(driver.acts), 1)

    def test_route_mismatch_hands_off_without_acting(self):
        goals = {
            "play_risk": Goal(
                id="play_risk",
                aliases=["play risk"],
                steps=["start_match"],
                handoff_screen=None,
            )
        }
        driver = FakeDriver([home_snap()])
        router, _ = self.make_router(driver, mapstore=make_map(goals=goals))

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "route_mismatch")
        self.assertEqual(result.screen_id, "home")
        self.assertEqual(driver.acts, [])
        self.assertIsNotNone(result.screenshot_path)


class GoalClassificationTest(RouterTestBase):
    def test_jev_goal_classification_high_confidence_picks_goal(self):
        driver = FakeDriver([home_snap(), launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(goal=choice_answer("play_risk", 0.9))])
        router, trace = self.make_router(driver, jev=jev)

        result = router.run("take me to the risk board")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(len(jev.calls), 1)
        question = jev.questions[0]["goal"]
        self.assertEqual(question["type"], "choice")
        self.assertEqual(set(question["criteria"]), {"play_risk"})
        self.assertIn("play risk", question["criteria"]["play_risk"])
        self.assertEqual(jev.states[0]["instruction"], "take me to the risk board")
        jev_entries = [e for e in self.trace_entries(trace) if e["type"] == "jev"]
        self.assertEqual(len(jev_entries), 1)
        self.assertIn("duration_ms", jev_entries[0])
        self.assertEqual(jev_entries[0]["response"]["answers"]["goal"]["choice"], "play_risk")

    def test_jev_goal_classification_low_confidence_hands_off_goal_uncertain(self):
        driver = FakeDriver([home_snap()], state={"on_home": True})
        jev = FakeJev([jev_reply(goal=choice_answer("play_risk", 0.3))])
        router, trace = self.make_router(driver, jev=jev)

        result = router.run("something ambiguous")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "goal_uncertain")
        self.assertEqual(driver.acts, [])
        self.assertEqual(len(jev.calls), 1)
        self.assertIn("play_risk", [c.get("goal_id") for c in result.candidates])
        self.assertIsNotNone(result.screenshot_path)
        self.assertTrue(Path(result.screenshot_path).exists())
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertEqual(result.state, {"on_home": True})

    def test_goal_uncertain_without_jev_hands_off(self):
        driver = FakeDriver([home_snap()])
        router, _ = self.make_router(driver, jev=None)

        result = router.run("do the unknown thing")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "goal_uncertain")
        self.assertEqual(driver.acts, [])
        self.assertIn("play_risk", [c.get("goal_id") for c in result.candidates])
        self.assertIsNotNone(result.screenshot_path)

    def test_jev_goal_choice_ignores_unknown_choice_key(self):
        driver = FakeDriver([home_snap()])
        jev = FakeJev([jev_reply(goal=choice_answer("not_a_goal", 0.99))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("something ambiguous")

        self.assertEqual(result.reason, "goal_uncertain")
        self.assertEqual(driver.acts, [])

    def test_jev_goal_classification_rejects_invalid_confidence(self):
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
                driver = FakeDriver([home_snap()])
                jev = FakeJev(
                    [jev_reply(goal=choice_answer("play_risk", confidence))]
                )
                router, _ = self.make_router(driver, jev=jev)

                result = router.run("take me to the risk board")

                self.assertEqual(result.reason, "goal_uncertain")
                self.assertEqual(driver.acts, [])


class SelectorResolutionTest(RouterTestBase):
    def test_duplicate_selector_nodes_handoff_ambiguous_selector_no_act(self):
        dup_home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("open_btn", "One", index=1),
            node("open_btn", "Two", index=2),
        )
        driver = FakeDriver([dup_home])
        jev = FakeJev([jev_reply(node=choice_answer("1:One", 0.99))])
        router, trace = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "ambiguous_selector")
        self.assertEqual(driver.acts, [])
        self.assertEqual(jev.calls, [])
        self.assertEqual(
            sorted(c.get("text") for c in result.candidates), ["One", "Two"]
        )
        self.assertNotIn("act", [e["command"] for e in self.trace_entries(trace)])
        self.assertIsNotNone(result.screenshot_path)

    def test_disabled_or_hidden_node_hands_off_not_clickable_no_act(self):
        variants = {
            "disabled": {"enabled": False},
            "not_clickable": {"clickable": False},
            "hidden_bounds": {"bounds": [0, 0, 0, 0]},
            "hidden_flag": {"visible": False},
        }
        for name, kwargs in variants.items():
            with self.subTest(name=name):
                driver = FakeDriver(
                    [home_snap(node("open_btn", "Open", index=1, **kwargs))]
                )
                router, _ = self.make_router(driver, jev=None)

                result = router.run("play risk")

                self.assertEqual(result.status, "needs_llm")
                self.assertEqual(result.reason, "not_clickable")
                self.assertEqual(driver.acts, [])
                self.assertIsNotNone(result.screenshot_path)

    def test_missing_selector_hands_off_selector_not_found_no_act(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Other", index=1),
        )
        driver = FakeDriver([home])
        router, _ = self.make_router(driver, jev=None)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "selector_not_found")
        self.assertEqual(driver.acts, [])
        self.assertIn("other_btn", [c.get("testTag") for c in result.candidates])

    def test_jev_fallback_picks_tagged_safe_node(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Continue", index=1),
        )
        driver = FakeDriver([home, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(node=choice_answer("1:Continue", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(driver.acts[0]["selector"], {"testTag": "other_btn"})
        question = jev.questions[0]["node"]
        self.assertEqual(question["type"], "choice")
        self.assertIn("1:Continue", question["criteria"])
        self.assertIn("other_btn", question["criteria"]["1:Continue"])
        self.assertTrue(result.steps[0].get("fallback"))

    def test_jev_fallback_picks_text_only_node(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node(None, "Continue", index=1),
        )
        driver = FakeDriver([home, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(node=choice_answer("1:Continue", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(driver.acts[0]["selector"], {"text": "Continue"})

    def test_jev_fallback_skips_nodes_with_only_ambiguous_selectors(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("dup_btn", "Same", index=1),
            node("dup_btn", "Same", index=2),
        )
        driver = FakeDriver([home])
        jev = FakeJev([])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "selector_not_found")
        self.assertEqual(jev.calls, [])
        self.assertEqual(driver.acts, [])

    def test_jev_fallback_uses_unique_text_selector_when_tag_duplicated(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("dup_btn", "First", index=1),
            node("dup_btn", "Second", index=2),
            node("open_btn", "Open", index=3, enabled=False),
        )
        driver = FakeDriver([home, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(node=choice_answer("2:Second", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(driver.acts[0]["selector"], {"text": "Second"})

    def test_jev_fallback_excludes_unsafe_and_unusable_nodes(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("online_btn", "Play online", index=1),
            node("disabled_btn", "Disabled", index=2, enabled=False),
            node("other_btn", "Continue", index=3),
        )
        driver = FakeDriver([home, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(node=choice_answer("3:Continue", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        criteria = jev.questions[0]["node"]["criteria"]
        self.assertIn("3:Continue", criteria)
        self.assertNotIn("1:Play online", criteria)
        self.assertNotIn("2:Disabled", criteria)

    def test_jev_fallback_low_confidence_hands_off(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Continue", index=1),
        )
        driver = FakeDriver([home])
        jev = FakeJev([jev_reply(node=choice_answer("1:Continue", 0.5))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "selector_not_found")
        self.assertEqual(driver.acts, [])
        self.assertEqual(len(jev.calls), 1)

    def test_jev_fallback_rejects_invalid_confidence(self):
        for confidence in (
            float("nan"),
            float("inf"),
            1.5,
            -0.1,
            True,
            "0.9",
        ):
            with self.subTest(confidence=confidence):
                home = snapshot(
                    node("home_screen", clickable=False, index=0),
                    node("other_btn", "Continue", index=1),
                )
                driver = FakeDriver([home])
                jev = FakeJev(
                    [jev_reply(node=choice_answer("1:Continue", confidence))]
                )
                router, _ = self.make_router(driver, jev=jev)

                result = router.run("play risk")

                self.assertEqual(result.reason, "selector_not_found")
                self.assertEqual(driver.acts, [])

    def test_unsafe_action_never_gets_jev_fallback(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Continue", index=1),
        )
        unsafe_cases = [
            (
                "unsafe_label",
                Action(
                    id="open_online",
                    from_screen="home",
                    label="Play online with nearby friends",
                    selector={"testTag": "online_btn"},
                    to_screen="launcher",
                    expect_screen="launcher",
                ),
            ),
            (
                "not_safe_for_explore",
                Action(
                    id="open_online",
                    from_screen="home",
                    label="Continue",
                    selector={"testTag": "online_btn"},
                    to_screen="launcher",
                    expect_screen="launcher",
                    safe_for_explore=False,
                ),
            ),
        ]
        for name, action in unsafe_cases:
            with self.subTest(name=name):
                goals = {
                    "go": Goal(
                        id="go",
                        aliases=["go"],
                        steps=[action.id],
                        handoff_screen=None,
                    )
                }
                mapstore = make_map(actions=[action], goals=goals)
                driver = FakeDriver([home])
                jev = FakeJev([jev_reply(node=choice_answer("1:Continue", 0.99))])
                router, _ = self.make_router(driver, mapstore=mapstore, jev=jev)

                result = router.run("go")

                self.assertEqual(result.status, "needs_llm")
                self.assertEqual(result.reason, "selector_not_found")
                self.assertEqual(jev.calls, [])
                self.assertEqual(driver.acts, [])

    def test_unsafe_action_with_disabled_node_never_gets_jev_fallback(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("online_btn", "Online", index=1, enabled=False),
            node("other_btn", "Continue", index=2),
        )
        action = Action(
            id="open_online",
            from_screen="home",
            label="Open online",
            selector={"testTag": "online_btn"},
            to_screen="launcher",
            expect_screen="launcher",
        )
        goals = {"go": Goal(id="go", aliases=["go"], steps=[action.id])}
        driver = FakeDriver([home])
        jev = FakeJev([jev_reply(node=choice_answer("2:Continue", 0.99))])
        router, _ = self.make_router(
            driver, mapstore=make_map(actions=[action], goals=goals), jev=jev
        )

        result = router.run("go")

        self.assertEqual(result.reason, "not_clickable")
        self.assertEqual(jev.calls, [])
        self.assertEqual(driver.acts, [])


class ActionExecutionExtrasTest(RouterTestBase):
    def test_scroll_to_offscreen_node_skips_visibility_and_executes(self):
        actions = [
            Action(
                id="scroll_card",
                from_screen="home",
                label="Scroll to card",
                op="scroll_to",
                selector={"testTag": "card"},
                to_screen="home",
                expect_screen="home",
            ),
            Action(
                id="open_launcher",
                from_screen="home",
                label="Open launcher",
                selector={"testTag": "open_btn"},
                to_screen="launcher",
                expect_screen="launcher",
            ),
        ]
        goals = {
            "play_risk": Goal(
                id="play_risk",
                aliases=["play risk"],
                steps=["scroll_card", "open_launcher"],
                handoff_screen="launcher",
            )
        }
        mapstore = make_map(actions=actions, goals=goals)
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("card", bounds=[0, 0, 0, 0], clickable=True, index=1),
            node("open_btn", "Open", clickable=True, index=2),
        )
        driver = FakeDriver([home, home, launcher_snap()])
        router, _ = self.make_router(driver, mapstore=mapstore)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:launcher")
        self.assertEqual(
            driver.acts[0],
            {"op": "scroll_to", "selector": {"testTag": "card"}, "text": None},
        )

    def test_swipe_action_forwards_direction_from_extra(self):
        action = Action.from_dict(
            {
                "id": "swipe_up",
                "from_screen": "home",
                "label": "Swipe up",
                "op": "swipe",
                "selector": {},
                "to_screen": "home",
                "expect_screen": "home",
                "direction": "up",
            }
        )
        goals = {
            "swipe_only": Goal(
                id="swipe_only", aliases=["swipe"], steps=["swipe_up"]
            )
        }
        mapstore = make_map(actions=[action], goals=goals)
        driver = FakeDriver([home_snap(), home_snap()])
        router, _ = self.make_router(driver, mapstore=mapstore)

        result = router.run("swipe")

        self.assertEqual(result.status, "completed")
        self.assertEqual(
            driver.acts,
            [
                {
                    "op": "swipe",
                    "selector": {},
                    "text": None,
                    "direction": "up",
                }
            ],
        )


class ScreenIdentificationTest(RouterTestBase):
    def test_unknown_overlay_hands_off_screen_unmapped_without_jev(self):
        overlay = overlay_snap(node("close_btn", "Close", index=1))
        driver = FakeDriver([overlay])
        router, trace = self.make_router(driver, jev=None)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "screen_unmapped")
        self.assertIsNone(result.screen_id)
        self.assertEqual(driver.acts, [])
        self.assertIsNotNone(result.screenshot_path)
        self.assertTrue(Path(result.screenshot_path).exists())
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertIn("close_btn", [c.get("testTag") for c in result.candidates])

    def test_ambiguous_screen_hands_off_screen_ambiguous(self):
        ambiguous = snapshot(
            node("home_screen", clickable=False, index=0),
            node("launcher_screen", clickable=False, index=1),
        )
        driver = FakeDriver([ambiguous])
        router, _ = self.make_router(driver, jev=None)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "screen_ambiguous")
        self.assertIsNone(result.screen_id)
        self.assertEqual(driver.acts, [])
        self.assertEqual(
            [c.get("screen_id") for c in result.candidates],
            ["home", "launcher"],
        )
        self.assertIsNotNone(result.screenshot_path)

    def test_unknown_overlay_resolved_by_jev(self):
        overlay = snapshot(
            node("mystery_overlay", clickable=False, index=0),
            node("open_btn", "Open", index=1),
        )
        driver = FakeDriver([overlay, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(screen=choice_answer("home", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(result.screen_id, "match_entry")
        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(driver.acts[0]["selector"], {"testTag": "open_btn"})
        self.assertEqual(result.steps[0]["screen_before"], "home")
        question = jev.questions[0]["screen"]
        self.assertEqual(question["type"], "choice")
        self.assertIn("home", question["criteria"])
        self.assertIn("launcher", question["criteria"])
        self.assertIn("unknown", question["criteria"])

    def test_unknown_overlay_jev_choosing_unknown_hands_off(self):
        overlay = overlay_snap()
        driver = FakeDriver([overlay])
        jev = FakeJev([jev_reply(screen=choice_answer("unknown", 0.95))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "screen_unmapped")
        self.assertIsNone(result.screen_id)
        self.assertEqual(driver.acts, [])

    def test_ambiguous_screen_resolved_by_jev(self):
        ambiguous = snapshot(
            node("home_screen", clickable=False, index=0),
            node("launcher_screen", clickable=False, index=1),
            node("open_btn", "Open", index=2),
        )
        driver = FakeDriver([ambiguous, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(screen=choice_answer("home", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(len(driver.acts), 2)

    def test_unexpected_screen_after_action_hands_off(self):
        driver = FakeDriver([home_snap(), lobby_snap()])
        router, _ = self.make_router(driver, jev=None)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "unexpected_screen")
        self.assertEqual(result.screen_id, "lobby")
        self.assertEqual(len(driver.acts), 1)
        self.assertEqual(len(result.steps), 1)
        self.assertEqual(result.steps[0]["reason"], "unexpected_screen")
        self.assertEqual(result.steps[0]["expected_screen"], "launcher")
        self.assertEqual(result.steps[0]["actual_screen"], "lobby")
        self.assertFalse(result.steps[0]["ok"])
        serialized = json.dumps(result.to_dict())
        self.assertIn("launcher", serialized)
        self.assertIn("lobby", serialized)
        self.assertIsNotNone(result.screenshot_path)

    def test_overlay_after_action_resolved_by_jev(self):
        overlay = snapshot(
            node("mystery_overlay", clickable=False, index=0),
            node("start_btn", "Start", index=1),
        )
        driver = FakeDriver([home_snap(), overlay, match_snap()])
        jev = FakeJev([jev_reply(screen=choice_answer("launcher", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(len(driver.acts), 2)
        self.assertEqual(len(jev.calls), 1)
        self.assertIn("launcher", jev.questions[0]["screen"]["criteria"])

    def test_unresolved_overlay_after_action_hands_off_screen_unmapped(self):
        overlay = overlay_snap()
        driver = FakeDriver([home_snap(), overlay])
        jev = FakeJev([jev_reply(screen=choice_answer("unknown", 0.95))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "screen_unmapped")
        self.assertIsNone(result.screen_id)
        self.assertEqual(len(driver.acts), 1)


class FailureHandoffTest(RouterTestBase):
    def test_action_driver_error_hands_off_action_failed(self):
        driver = FakeDriver(
            [home_snap()],
            act_error=DriverError("not_clickable", "button is disabled"),
        )
        router, trace = self.make_router(driver)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "action_failed:not_clickable")
        self.assertEqual(result.screen_id, "home")
        self.assertEqual(len(driver.acts), 1)
        self.assertEqual(len(result.steps), 1)
        self.assertFalse(result.steps[0]["ok"])
        self.assertEqual(result.steps[0]["reason"], "action_failed:not_clickable")
        self.assertIsNotNone(result.screenshot_path)
        self.assertEqual(result.trace_dir, str(trace.directory))
        act_entries = [
            e for e in self.trace_entries(trace) if e["command"] == "act"
        ]
        self.assertEqual(len(act_entries), 1)
        self.assertFalse(act_entries[0]["response"]["ok"])
        self.assertEqual(act_entries[0]["response"]["error"]["code"], "not_clickable")

    def test_jev_error_during_goal_classification_hands_off(self):
        driver = FakeDriver([home_snap()])
        jev = FakeJev([JevError("timeout", "Jev request timed out")])
        router, trace = self.make_router(driver, jev=jev)

        result = router.run("something unmatched")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "jev_error:timeout")
        self.assertEqual(driver.acts, [])
        self.assertIsNotNone(result.screenshot_path)
        self.assertTrue(Path(result.screenshot_path).exists())
        self.assertEqual(result.trace_dir, str(trace.directory))
        jev_entries = [e for e in self.trace_entries(trace) if e["type"] == "jev"]
        self.assertEqual(len(jev_entries), 1)
        self.assertEqual(jev_entries[0]["response"]["error"], "timeout")

    def test_jev_error_during_screen_identification_hands_off(self):
        overlay = overlay_snap()
        driver = FakeDriver([overlay])
        jev = FakeJev([JevError("http_500", "Jev HTTP 500")])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "jev_error:http_500")
        self.assertIsNone(result.screen_id)
        self.assertEqual(driver.acts, [])
        self.assertIsNotNone(result.screenshot_path)

    def test_jev_error_during_selector_fallback_hands_off(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Continue", index=1),
        )
        driver = FakeDriver([home])
        jev = FakeJev([JevError("network", "connection failed")])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "jev_error:network")
        self.assertEqual(driver.acts, [])

    def test_snapshot_driver_error_after_action_hands_off(self):
        driver = FakeDriver(
            [home_snap(), launcher_snap()],
            snapshot_errors=[None, DriverError("transport", "connection lost")],
        )
        router, trace = self.make_router(driver)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "action_failed:transport")
        self.assertEqual(result.screen_id, "home")
        self.assertEqual(len(driver.acts), 1)
        self.assertEqual(result.steps[-1]["reason"], "action_failed:transport")
        self.assertIsNotNone(result.screenshot_path)
        self.assertEqual(result.trace_dir, str(trace.directory))

    def test_initial_snapshot_driver_error_hands_off(self):
        driver = FakeDriver(
            [],
            snapshot_errors=[DriverError("transport", "no connection")],
        )
        router, trace = self.make_router(driver)

        result = router.run("play risk")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "action_failed:transport")
        self.assertIsNone(result.screen_id)
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertIsNotNone(result.screenshot_path)

    def test_driver_error_on_screenshot_is_best_effort(self):
        driver = FakeDriver(
            [home_snap(), launcher_snap(), match_snap()],
            screenshot_error=DriverError("transport", "no screenshot"),
        )
        router, trace = self.make_router(driver)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(len(driver.acts), 2)
        self.assertIsNone(result.screenshot_path)
        self.assertEqual(result.trace_dir, str(trace.directory))

    def test_state_error_is_best_effort_on_handoff(self):
        driver = FakeDriver(
            [home_snap(), launcher_snap(), match_snap()],
            state_error=DriverError("transport", "no state"),
        )
        router, _ = self.make_router(driver)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assertEqual(result.state, {})


class SeedMapRouteTest(RouterTestBase):
    def test_seed_map_risk_route_handoff(self):
        map_path = Path(__file__).resolve().parents[1] / "map" / "guildhall.json"
        mapstore = MapStore.load(map_path)
        mapstore.validate()
        home = snapshot(
            node("guildhall_home_screen", clickable=False, index=0),
            node("game_card_risk_world", "Risk", index=1),
        )
        launcher = snapshot(
            node("game_launcher_risk_world", clickable=False, index=0),
            node("mode_pass_and_play_card", "Pass and Play", index=1),
        )
        lobby = snapshot(
            node("risk_pnp_lobby", clickable=False, index=0),
            node("risk_start_pnp_match_btn", "Start match", index=1),
        )
        match_entry = snapshot(
            node("risk_match_workspace", clickable=False, index=0),
            node("risk_end_turn_btn", "End Turn", index=1),
        )
        driver = FakeDriver([home, launcher, lobby, match_entry])
        router, trace = self.make_router(driver, mapstore=mapstore)

        result = router.run("start default pass-and-play risk_world")

        self.assertEqual(result.status, "needs_llm")
        self.assertEqual(result.reason, "handoff:match_entry_risk_world")
        self.assertEqual(result.screen_id, "match_entry_risk_world")
        self.assertEqual(
            [act["selector"] for act in driver.acts],
            [
                {"testTag": "game_card_risk_world"},
                {"testTag": "mode_pass_and_play_card"},
                {"testTag": "risk_start_pnp_match_btn"},
            ],
        )
        self.assertEqual(len(result.steps), 3)
        self.assertEqual(result.trace_dir, str(trace.directory))
        self.assertIsNotNone(result.screenshot_path)
        self.assertTrue(Path(result.screenshot_path).exists())
        self.assertIn("risk_end_turn_btn", [c.get("testTag") for c in result.candidates])


    def test_risk_route_does_not_handoff_on_clipped_transition_match(self):
        map_path = Path(__file__).resolve().parents[1] / "map" / "guildhall.json"
        mapstore = MapStore.load(map_path)
        mapstore.validate()
        home = snapshot(
            node("guildhall_home_screen", clickable=False, index=0),
            node("game_card_risk_world", "Risk", index=1),
        )
        launcher = snapshot(
            node("game_launcher_risk_world", clickable=False, index=0),
            node("mode_pass_and_play_card", "Pass and Play", index=1),
        )
        lobby = snapshot(
            node("risk_pnp_lobby", clickable=False, index=0),
            node("risk_start_pnp_match_btn", "Start match", index=1),
        )
        transition_match = snapshot(
            node("risk_pnp_lobby", clickable=False, index=0),
            node("risk_start_pnp_match_btn", "Start match", index=1),
            node("risk_match_workspace", bounds=[0, 0, 0, 0], index=2),
        )
        driver = FakeDriver([home, launcher, lobby, transition_match])
        router, _ = self.make_router(driver, mapstore=mapstore)

        result = router.run("start default pass-and-play risk_world")

        self.assertEqual(result.status, "needs_llm")
        self.assertFalse(result.reason.startswith("handoff:"))
        self.assertEqual(result.reason, "unexpected_screen")
        self.assertEqual(result.screen_id, "lobby_risk_world")
        self.assertEqual(result.steps[-1]["reason"], "unexpected_screen")


class JevQuestionShapeTest(RouterTestBase):
    def test_goal_question_uses_live_choice_schema(self):
        driver = FakeDriver([home_snap(), launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(goal=choice_answer("play_risk", 0.9))])
        router, trace = self.make_router(driver, jev=jev)

        result = router.run("unmatched instruction")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assert_choice_question(jev.questions[0]["goal"])
        jev_entries = [e for e in self.trace_entries(trace) if e["type"] == "jev"]
        self.assertEqual(len(jev_entries), 1)
        self.assertEqual(
            set(jev_entries[0]["question"]["questions"]["goal"]),
            {"type", "question", "criteria"},
        )

    def test_screen_question_uses_live_choice_schema(self):
        overlay = snapshot(
            node("mystery_overlay", clickable=False, index=0),
            node("open_btn", "Open", index=1),
        )
        driver = FakeDriver([overlay, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(screen=choice_answer("home", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assert_choice_question(jev.questions[0]["screen"])

    def test_node_question_uses_live_choice_schema(self):
        home = snapshot(
            node("home_screen", clickable=False, index=0),
            node("other_btn", "Continue", index=1),
        )
        driver = FakeDriver([home, launcher_snap(), match_snap()])
        jev = FakeJev([jev_reply(node=choice_answer("1:Continue", 0.9))])
        router, _ = self.make_router(driver, jev=jev)

        result = router.run("play risk")

        self.assertEqual(result.reason, "handoff:match_entry")
        self.assert_choice_question(jev.questions[0]["node"])


class HelperTest(RouterTestBase):
    def test_snapshot_annotated_returns_snapshot_and_existing_path(self):
        driver = FakeDriver([home_snap()])
        router, trace = self.make_router(driver)

        snap, path = router.snapshot_annotated()

        self.assertEqual(snap["nodes"][0]["testTag"], "home_screen")
        self.assertIsInstance(path, Path)
        self.assertTrue(path.exists())
        self.assertEqual(path.parent, trace.directory)
        self.assertIn("_annotated", path.name)
        commands = [e["command"] for e in self.trace_entries(trace)]
        self.assertIn("snapshot", commands)
        self.assertIn("screenshot", commands)

    def test_run_result_to_dict_is_json_serializable(self):
        result = RunResult(
            status="needs_llm",
            reason="handoff:home",
            screen_id="home",
            trace_dir="/tmp/trace",
            screenshot_path="/tmp/trace/a.png",
            steps=[{"action": "x", "ok": True}],
            state={"phase": "setup"},
            candidates=[{"index": 1, "label": "Open"}],
        )

        data = result.to_dict()

        self.assertEqual(
            data,
            {
                "status": "needs_llm",
                "reason": "handoff:home",
                "screen_id": "home",
                "trace_dir": "/tmp/trace",
                "screenshot_path": "/tmp/trace/a.png",
                "steps": [{"action": "x", "ok": True}],
                "state": {"phase": "setup"},
                "candidates": [{"index": 1, "label": "Open"}],
            },
        )
        json.dumps(data)

    def test_resolve_goal_matches_alias_case_and_punctuation(self):
        driver = FakeDriver([])
        router, _ = self.make_router(driver, jev=None)

        goal = router._resolve_goal("  START default RISK!! ")

        self.assertIsNotNone(goal)
        self.assertEqual(goal.id, "play_risk")


if __name__ == "__main__":
    unittest.main()
