import json
import shutil
import tempfile
import unittest
from pathlib import Path

from gh_driver.mapstore import (
    UNSAFE_SELECTOR_SUBSTRINGS,
    Action,
    Goal,
    MapStore,
    MapValidationError,
    ScreenMatch,
    is_unsafe_action,
    resolve_selector,
)

MAP_PATH = Path(__file__).resolve().parents[1] / "map" / "guildhall.json"

CATALOG_IDS = (
    "chinatown_1965",
    "risk_world",
    "terraforming_mars",
    "dead_of_winter",
    "shelem_classic",
    "hokm_classic",
    "hearts_classic",
    "haft_khabis",
)

LOBBY_TAGS = {
    "chinatown_1965": "chinatown_pnp_lobby",
    "risk_world": "risk_pnp_lobby",
    "terraforming_mars": "mars_pass_play_setup",
    "dead_of_winter": "dow_pnp_lobby",
    "shelem_classic": "shelem_pass_lobby_screen",
    "hokm_classic": "hokm_pass_lobby_screen",
    "hearts_classic": "hearts_pass_lobby_screen",
    "haft_khabis": "haft_khabis_pass_lobby_screen",
}


def sample_map():
    return {
        "version": 1,
        "screens": {
            "home": {
                "testTagsAny": ["guildhall_home_screen"],
                "route": "guildhall_home",
                "handoff": False,
            },
            "launcher_risk_world": {
                "testTagsAll": ["game_launcher_risk_world"],
                "route": "game_launcher/{gameId}",
                "game_id": "risk_world",
                "handoff": False,
            },
            "risk_pnp_lobby": {
                "testTagsAll": ["risk_pnp_lobby"],
                "textAny": ["Campaign War Room"],
                "handoff": False,
            },
            "match_entry_risk_world": {
                "testTagsAll": ["risk_match_workspace"],
                "handoff": True,
                "handoff_reason": "match_entry",
            },
        },
        "actions": [
            {
                "id": "home_open_risk_world",
                "from_screen": "home",
                "label": "Open Risk",
                "op": "click",
                "selector": {"testTag": "game_card_risk_world"},
                "to_screen": "launcher_risk_world",
                "expect_screen": "launcher_risk_world",
                "safe_for_explore": True,
                "extra_field": "kept",
            },
            {
                "id": "launcher_risk_world_pass_and_play",
                "from_screen": "launcher_risk_world",
                "label": "Pass and Play",
                "selector": {"testTag": "mode_pass_and_play_card"},
                "to_screen": "risk_pnp_lobby",
                "expect_screen": "risk_pnp_lobby",
            },
            {
                "id": "lobby_risk_world_start_match",
                "from_screen": "risk_pnp_lobby",
                "label": "Start Conquest",
                "selector": {"testTag": "risk_start_pnp_match_btn"},
                "to_screen": "match_entry_risk_world",
                "expect_screen": "match_entry_risk_world",
            },
        ],
        "goals": {
            "play_default_risk_world": {
                "aliases": ["start default pass-and-play risk_world"],
                "steps": [
                    "home_open_risk_world",
                    "launcher_risk_world_pass_and_play",
                    "lobby_risk_world_start_match",
                ],
                "handoff_screen": "match_entry_risk_world",
                "notes": "kept",
            }
        },
    }


def snapshot(*nodes):
    return {"nodes": list(nodes)}


def node(tag=None, text=None, description=None):
    return {
        "testTag": tag,
        "text": text,
        "contentDescription": description,
    }


class MapStoreLoadTest(unittest.TestCase):
    def setUp(self):
        self.directory = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.directory, ignore_errors=True)

    def _write(self, data):
        path = self.directory / "map.json"
        path.write_text(json.dumps(data), encoding="utf-8")
        return path

    def test_load_validate_round_trip_preserves_fields_and_extras(self):
        path = self._write(sample_map())

        store = MapStore.load(path)
        store.validate()

        self.assertEqual(store.version, 1)
        self.assertEqual(
            set(store.screens),
            {
                "home",
                "launcher_risk_world",
                "risk_pnp_lobby",
                "match_entry_risk_world",
            },
        )
        action = store.find_action("home_open_risk_world")
        self.assertEqual(action.from_screen, "home")
        self.assertEqual(action.to_screen, "launcher_risk_world")
        self.assertEqual(action.expect_screen, "launcher_risk_world")
        self.assertEqual(action.extra, {"extra_field": "kept"})
        self.assertTrue(action.safe_for_explore)
        second = store.find_action("launcher_risk_world_pass_and_play")
        self.assertEqual(second.op, "click")
        self.assertIsNone(second.value)
        self.assertTrue(second.safe_for_explore)

        goal = store.goals["play_default_risk_world"]
        self.assertEqual(goal.id, "play_default_risk_world")
        self.assertEqual(goal.handoff_screen, "match_entry_risk_world")
        self.assertEqual(goal.extra, {"notes": "kept"})

        reloaded = MapStore.load(self._write(store.to_dict()))
        reloaded.validate()
        self.assertEqual(store.to_dict(), reloaded.to_dict())

    def test_actions_from_returns_actions_in_order(self):
        store = MapStore.load(self._write(sample_map()))
        ids = [action.id for action in store.actions_from("home")]
        self.assertEqual(ids, ["home_open_risk_world"])
        self.assertEqual(store.actions_from("missing"), [])

    def test_find_action_unknown_raises(self):
        store = MapStore.load(self._write(sample_map()))
        with self.assertRaises(KeyError):
            store.find_action("missing_action")

    def test_validate_rejects_unknown_screen_references_with_action_id(self):
        data = sample_map()
        data["actions"][0]["from_screen"] = "no_such_screen"
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("home_open_risk_world", str(ctx.exception))
        self.assertIn("no_such_screen", str(ctx.exception))

        data = sample_map()
        data["actions"][1]["to_screen"] = "no_such_destination"
        with self.assertRaises(MapValidationError) as ctx:
            MapStore.load(self._write(data)).validate()
        self.assertIn("launcher_risk_world_pass_and_play", str(ctx.exception))
        self.assertIn("no_such_destination", str(ctx.exception))

        data = sample_map()
        data["actions"][2]["expect_screen"] = "no_such_expectation"
        with self.assertRaises(MapValidationError) as ctx:
            MapStore.load(self._write(data)).validate()
        self.assertIn("lobby_risk_world_start_match", str(ctx.exception))
        self.assertIn("no_such_expectation", str(ctx.exception))

    def test_validate_rejects_duplicate_action_ids(self):
        data = sample_map()
        duplicate = dict(data["actions"][0])
        data["actions"].append(duplicate)
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("home_open_risk_world", str(ctx.exception))

    def test_validate_rejects_goal_with_unknown_action(self):
        data = sample_map()
        data["goals"]["play_default_risk_world"]["steps"].append("ghost_action")
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("play_default_risk_world", str(ctx.exception))
        self.assertIn("ghost_action", str(ctx.exception))

    def test_validate_rejects_goal_with_missing_steps(self):
        data = sample_map()
        data["goals"]["play_default_risk_world"]["steps"] = []
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("play_default_risk_world", str(ctx.exception))

    def test_validate_rejects_unknown_handoff_screen(self):
        data = sample_map()
        data["goals"]["play_default_risk_world"]["handoff_screen"] = "ghost_screen"
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("play_default_risk_world", str(ctx.exception))
        self.assertIn("ghost_screen", str(ctx.exception))

    def test_validate_rejects_unknown_selector_keys_and_ops(self):
        data = sample_map()
        data["actions"][0]["selector"] = {"testTagg": "game_card_risk_world"}
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("home_open_risk_world", str(ctx.exception))
        self.assertIn("testTagg", str(ctx.exception))

        data = sample_map()
        data["actions"][0]["op"] = "tapp"
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("home_open_risk_world", str(ctx.exception))
        self.assertIn("tapp", str(ctx.exception))

        data = sample_map()
        data["actions"][0]["selector"] = {}
        store = MapStore.load(self._write(data))
        with self.assertRaises(MapValidationError) as ctx:
            store.validate()
        self.assertIn("home_open_risk_world", str(ctx.exception))
        self.assertIn("selector", str(ctx.exception))

    def test_validate_allows_selectorless_selectorless_ops(self):
        data = sample_map()
        data["actions"][0]["op"] = "back"
        data["actions"][0]["selector"] = {}
        store = MapStore.load(self._write(data))
        store.validate()


class IdentifyTest(unittest.TestCase):
    def setUp(self):
        self.store = MapStore(
            screens={
                "home": {"testTagsAny": ["guildhall_home_screen"]},
                "launcher_risk_world": {
                    "testTagsAll": ["game_launcher_risk_world"]
                },
                "risk_pnp_lobby": {
                    "testTagsAll": ["risk_pnp_lobby"],
                },
                "lobby_text_hint": {"textAny": ["Campaign War Room"]},
                "text_only_screen": {"textAny": ["Unique Text Fallback"]},
                "combined": {
                    "testTagsAll": ["shared_tag"],
                    "testTagsAny": ["mode_pass_and_play_card"],
                    "textAny": ["Pass and Play"],
                },
                "generic": {"testTagsAll": ["shared_tag"]},
                "specific": {"testTagsAll": ["shared_tag", "specific_tag"]},
                "tie_a": {"testTagsAny": ["tie_tag_a"]},
                "tie_b": {"testTagsAny": ["tie_tag_b"]},
                "tie_common": {"testTagsAll": ["tie_common_tag"]},
                "tie_common_two": {"testTagsAll": ["tie_common_tag"]},
                "empty": {},
            },
            actions=[],
            goals={},
        )

    def test_identify_unique_tag_match(self):
        match = self.store.identify(
            snapshot(node(tag="guildhall_home_screen"), node(tag="something_else"))
        )
        self.assertEqual(
            match,
            ScreenMatch(
                screen_id="home",
                candidates=["home"],
                matched_tags=["guildhall_home_screen"],
            ),
        )

    def test_identify_test_tags_any_requires_one(self):
        self.assertEqual(self.store.identify(snapshot()).screen_id, None)
        match = self.store.identify(snapshot(node(tag="risk_pnp_lobby")))
        self.assertEqual(match.screen_id, "risk_pnp_lobby")

    def test_identify_combined_requires_all_any_and_text(self):
        full = snapshot(
            node(tag="shared_tag"),
            node(tag="mode_pass_and_play_card"),
            node(text="Pass and Play"),
        )
        self.assertEqual(self.store.identify(full).screen_id, "combined")

        missing_text = snapshot(
            node(tag="shared_tag"), node(tag="mode_pass_and_play_card")
        )
        self.assertEqual(self.store.identify(missing_text).screen_id, "generic")

        missing_any = snapshot(node(tag="shared_tag"), node(text="Pass and Play"))
        self.assertEqual(self.store.identify(missing_any).screen_id, "generic")

    def test_identify_text_fallback_on_text_and_content_description(self):
        match = self.store.identify(
            snapshot(node(text="Title"), node(text="Unique Text Fallback"))
        )
        self.assertEqual(match.screen_id, "text_only_screen")
        self.assertEqual(match.matched_tags, [])

        match = self.store.identify(
            snapshot(node(description="Unique Text Fallback"))
        )
        self.assertEqual(match.screen_id, "text_only_screen")

        match = self.store.identify(snapshot(node(text="Campaign War Room · Risk")))
        self.assertEqual(match.screen_id, "lobby_text_hint")

    def test_identify_prefers_highest_matched_tag_count(self):
        match = self.store.identify(
            snapshot(node(tag="shared_tag"), node(tag="specific_tag"))
        )
        self.assertEqual(match.screen_id, "specific")
        self.assertEqual(match.matched_tags, ["shared_tag", "specific_tag"])

    def test_identify_ambiguous_tie_returns_none_and_sorted_candidates(self):
        match = self.store.identify(
            snapshot(node(tag="tie_tag_b"), node(tag="tie_tag_a"))
        )
        self.assertEqual(match.screen_id, None)
        self.assertEqual(match.candidates, ["tie_a", "tie_b"])
        self.assertEqual(match.matched_tags, [])

        match = self.store.identify(snapshot(node(tag="tie_common_tag")))
        self.assertEqual(match.screen_id, None)
        self.assertEqual(match.candidates, ["tie_common", "tie_common_two"])

    def test_identify_no_match_or_empty_screen(self):
        match = self.store.identify(snapshot(node(tag="unmapped_tag")))
        self.assertEqual(match, ScreenMatch(None, [], []))

        match = self.store.identify(snapshot())
        self.assertEqual(match, ScreenMatch(None, [], []))

    def test_identify_requires_visible_non_degenerate_nodes(self):
        clipped = {"nodes": [{"testTag": "risk_pnp_lobby", "bounds": [0, 0, 0, 0]}]}
        self.assertIsNone(self.store.identify(clipped).screen_id)

        hidden = {"nodes": [{"testTag": "risk_pnp_lobby", "visible": False}]}
        self.assertIsNone(self.store.identify(hidden).screen_id)

        offscreen = {
            "width": 480,
            "height": 800,
            "nodes": [
                {"testTag": "risk_pnp_lobby", "bounds": [480, 0, 900, 800]}
            ],
        }
        self.assertIsNone(self.store.identify(offscreen).screen_id)

        compatible = snapshot(node(tag="risk_pnp_lobby"))
        self.assertEqual(self.store.identify(compatible).screen_id, "risk_pnp_lobby")

        visible = {
            "width": 480,
            "height": 800,
            "nodes": [
                {"testTag": "risk_pnp_lobby", "bounds": [0, 0, 480, 800]}
            ],
        }
        self.assertEqual(self.store.identify(visible).screen_id, "risk_pnp_lobby")


class ResolveSelectorTest(unittest.TestCase):
    def setUp(self):
        self.nodes = [
            {
                "index": 0,
                "testTag": "mode_pass_and_play_card",
                "text": "Pass & Play",
                "contentDescription": "Start pass and play game",
            },
            {
                "index": 1,
                "testTag": "mode_pass_and_play_card",
                "text": "Pass & Play",
                "contentDescription": "Start pass and play game",
            },
            {
                "index": 2,
                "testTag": "mode_online_card",
                "text": "Online Arena",
                "contentDescription": "Play online with friends",
            },
            {
                "index": 3,
                "testTag": "risk_start_pnp_match_btn",
                "text": "Start Conquest",
                "contentDescription": None,
            },
        ]

    def _indexes(self, selector):
        return [node["index"] for node in resolve_selector(selector, self.nodes)]

    def test_test_tag_exact_including_duplicates(self):
        self.assertEqual(
            self._indexes({"testTag": "mode_pass_and_play_card"}), [0, 1]
        )
        self.assertEqual(self._indexes({"testTag": "mode_pass"}), [])

    def test_text_exact(self):
        self.assertEqual(self._indexes({"text": "Start Conquest"}), [3])
        self.assertEqual(self._indexes({"text": "Conquest"}), [])

    def test_text_contains(self):
        self.assertEqual(self._indexes({"textContains": "Conquest"}), [3])
        self.assertEqual(self._indexes({"textContains": "Pass and Play"}), [])

    def test_test_tag_prefix(self):
        self.assertEqual(self._indexes({"testTagPrefix": "mode_"}), [0, 1, 2])
        self.assertEqual(
            self._indexes({"testTagPrefix": "risk_start_"}), [3]
        )

    def test_content_description_exact(self):
        self.assertEqual(
            self._indexes({"contentDescription": "Play online with friends"}),
            [2],
        )
        self.assertEqual(
            self._indexes({"contentDescription": "Play online"}), []
        )

    def test_combined_criteria_are_and_ed(self):
        self.assertEqual(
            self._indexes(
                {"testTag": "mode_online_card", "textContains": "Online"}
            ),
            [2],
        )
        self.assertEqual(
            self._indexes(
                {"testTag": "mode_online_card", "text": "Pass & Play"}
            ),
            [],
        )

    def test_empty_or_unknown_selector_matches_nothing(self):
        self.assertEqual(self._indexes({}), [])
        self.assertEqual(self._indexes({"unknownKey": "x"}), [])


class UnsafeActionTest(unittest.TestCase):
    def _action(self, selector, label="Action"):
        return Action(
            id="a1",
            from_screen="home",
            label=label,
            op="click",
            selector=selector,
            value=None,
            to_screen=None,
            expect_screen=None,
            safe_for_explore=True,
        )

    def test_unsafe_selector_tags_detected(self):
        for tag in (
            "mode_online_card",
            "mode_nearby_card",
            "invite_friend_btn",
            "call_support_btn",
            "purchase_pack_btn",
            "delete_account_btn",
            "sign_out_btn",
            "request_permission_btn",
            "MODE_ONLINE_CARD",
        ):
            with self.subTest(tag=tag):
                self.assertTrue(
                    is_unsafe_action(self._action({"testTag": tag})),
                    tag,
                )

    def test_unsafe_label_or_selector_value_detected(self):
        self.assertTrue(
            is_unsafe_action(
                self._action({"testTag": "some_safe_tag"}, label="Play Online")
            )
        )
        self.assertTrue(
            is_unsafe_action(self._action({"textContains": "Invite a friend"}))
        )

    def test_safe_selectors_allowed(self):
        for tag in (
            "mode_pass_and_play_card",
            "risk_start_pnp_match_btn",
            "game_card_risk_world",
        ):
            with self.subTest(tag=tag):
                self.assertFalse(is_unsafe_action(self._action({"testTag": tag})))

    def test_expected_unsafe_substrings(self):
        self.assertEqual(
            UNSAFE_SELECTOR_SUBSTRINGS,
            (
                "online",
                "nearby",
                "invite",
                "call",
                "purchase",
                "delete",
                "sign_out",
                "permission",
            ),
        )


class SeedMapTest(unittest.TestCase):
    def setUp(self):
        self.store = MapStore.load(MAP_PATH)
        self.store.validate()

    def _screen_with_tag(self, tag):
        matches = [
            screen_id
            for screen_id, screen in self.store.screens.items()
            if tag in (screen.get("testTagsAll") or [])
            or tag in (screen.get("testTagsAny") or [])
        ]
        self.assertEqual(
            len(matches), 1, f"expected exactly one screen with tag {tag}: {matches}"
        )
        return matches[0]

    def test_seed_map_version_and_home_screen(self):
        self.assertEqual(self.store.version, 1)
        home = self.store.screens["home"]
        self.assertIn("guildhall_home_screen", home.get("testTagsAny", []))

    def test_all_catalog_games_have_launcher_and_lobby_screens(self):
        self.assertEqual(set(CATALOG_IDS), set(LOBBY_TAGS))
        for game_id in CATALOG_IDS:
            with self.subTest(game_id=game_id):
                launcher_tag = f"game_launcher_{game_id}"
                launcher_id = self._screen_with_tag(launcher_tag)
                launcher = self.store.screens[launcher_id]
                self.assertEqual(launcher.get("game_id"), game_id)
                self.assertFalse(launcher.get("handoff", False))

                lobby_tag = LOBBY_TAGS[game_id]
                lobby_id = self._screen_with_tag(lobby_tag)
                lobby = self.store.screens[lobby_id]
                self.assertEqual(lobby.get("game_id"), game_id)
                self.assertFalse(lobby.get("handoff", False))

                home_actions = [
                    action
                    for action in self.store.actions_from("home")
                    if action.selector.get("testTag") == f"game_card_{game_id}"
                ]
                self.assertEqual(len(home_actions), 1)
                self.assertEqual(home_actions[0].expect_screen, launcher_id)

                lobby_actions = [
                    action
                    for action in self.store.actions_from(launcher_id)
                    if action.selector.get("testTag") == "mode_pass_and_play_card"
                ]
                self.assertEqual(len(lobby_actions), 1)
                self.assertEqual(lobby_actions[0].expect_screen, lobby_id)

    def test_risk_goal_routes_to_match_entry_handoff(self):
        goal = self.store.goals["play_default_risk_world"]
        self.assertTrue(goal.aliases)
        self.assertEqual(len(goal.steps), 3)

        actions = [self.store.find_action(step) for step in goal.steps]
        self.assertEqual(actions[0].from_screen, "home")
        self.assertEqual(actions[0].selector, {"testTag": "game_card_risk_world"})
        self.assertEqual(actions[1].from_screen, actions[0].expect_screen)
        self.assertEqual(
            actions[1].selector, {"testTag": "mode_pass_and_play_card"}
        )
        self.assertEqual(actions[2].from_screen, actions[1].expect_screen)
        self.assertEqual(
            actions[2].selector, {"testTag": "risk_start_pnp_match_btn"}
        )
        self.assertEqual(actions[2].expect_screen, goal.handoff_screen)

        handoff_screen = self.store.screens[goal.handoff_screen]
        self.assertTrue(handoff_screen.get("handoff"))
        self.assertEqual(handoff_screen.get("handoff_reason"), "match_entry")
        self.assertIn("risk_match_workspace", handoff_screen.get("testTagsAll", []))

    def test_seed_map_actions_are_safe_and_have_real_selector_keys(self):
        for action in self.store.actions:
            with self.subTest(action=action.id):
                self.assertFalse(is_unsafe_action(action))
                self.assertTrue(
                    any(
                        key in action.selector
                        for key in (
                            "testTag",
                            "testTagPrefix",
                            "text",
                            "textContains",
                            "contentDescription",
                        )
                    )
                )


if __name__ == "__main__":
    unittest.main()
