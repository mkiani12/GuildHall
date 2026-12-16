import unittest
from pathlib import Path

from gh_driver.inventory import coverage_report, scan_inventory
from gh_driver.mapstore import (
    UNSAFE_SELECTOR_SUBSTRINGS,
    MapStore,
    is_unsafe_action,
    is_visible_node,
    screen_tags,
)

DRIVER_ROOT = Path(__file__).resolve().parents[1]
PROJECT_ROOT = DRIVER_ROOT.parent.parent
MAP_PATH = DRIVER_ROOT / "map" / "guildhall.json"
PLAYBOOK_DIR = DRIVER_ROOT / "playbooks"
SOURCE_ROOT = PROJECT_ROOT / "app" / "src" / "main" / "java"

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


def _all_strings(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, dict):
        for item in value.values():
            yield from _all_strings(item)
    elif isinstance(value, (list, tuple, set)):
        for item in value:
            yield from _all_strings(item)


class MapV1ValidationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.mapstore = MapStore.load(MAP_PATH)
        cls.actions_by_id = {action.id: action for action in cls.mapstore.actions}

    def test_map_validate_passes(self):
        self.mapstore.validate()

    def test_every_catalog_game_has_play_default_goal(self):
        for game_id in CATALOG_GAME_IDS:
            with self.subTest(game_id=game_id):
                goal_id = f"play_default_{game_id}"
                self.assertIn(goal_id, self.mapstore.goals)
                goal = self.mapstore.goals[goal_id]
                self.assertTrue(goal.steps, f"{goal_id} has no steps")
                self.assertIn(f"start default pass-and-play {game_id}", goal.aliases)
                self.assertIn(f"play {game_id}", goal.aliases)

                handoff_screen = goal.handoff_screen
                self.assertIsNotNone(handoff_screen)
                last_step_id = goal.steps[-1]
                self.assertIn(last_step_id, self.actions_by_id)
                last_step = self.actions_by_id[last_step_id]
                self.assertEqual(last_step.expect_screen, handoff_screen)

                screen = self.mapstore.screens[handoff_screen]
                self.assertTrue(screen.get("handoff"))
                self.assertEqual(screen.get("handoff_reason"), "match_entry")
                self.assertEqual(screen.get("game_id"), game_id)

    def test_goal_steps_form_contiguous_route(self):
        for game_id in CATALOG_GAME_IDS:
            with self.subTest(game_id=game_id):
                goal = self.mapstore.goals[f"play_default_{game_id}"]
                previous_screen = "home"
                for step_id in goal.steps:
                    action = self.actions_by_id[step_id]
                    self.assertEqual(action.from_screen, previous_screen)
                    self.assertIsNotNone(action.expect_screen)
                    previous_screen = action.expect_screen

    def test_no_goal_or_action_selector_contains_unsafe_substrings(self):
        for action in self.mapstore.actions:
            with self.subTest(action=action.id):
                self.assertFalse(is_unsafe_action(action))
                for text in _all_strings(action.selector):
                    lowered = text.lower()
                    for unsafe in UNSAFE_SELECTOR_SUBSTRINGS:
                        self.assertNotIn(unsafe, lowered)
        for goal_id, goal in self.mapstore.goals.items():
            with self.subTest(goal=goal_id):
                for text in _all_strings(
                    [goal_id, goal.aliases, goal.steps, goal.handoff_screen]
                ):
                    lowered = str(text).lower()
                    for unsafe in UNSAFE_SELECTOR_SUBSTRINGS:
                        self.assertNotIn(unsafe, lowered)

    def test_playbooks_exist_and_are_not_empty(self):
        for game_id in CATALOG_GAME_IDS:
            with self.subTest(game_id=game_id):
                playbook = PLAYBOOK_DIR / f"{game_id}.md"
                self.assertTrue(playbook.is_file(), f"missing playbook {playbook}")
                content = playbook.read_text(encoding="utf-8").strip()
                self.assertTrue(content, f"playbook {playbook} is empty")

    def test_coverage_reports_no_unmapped_catalog_games(self):
        inventory = scan_inventory(SOURCE_ROOT)
        self.assertEqual(set(inventory["games"]), set(CATALOG_GAME_IDS))
        report = coverage_report(self.mapstore, inventory)
        self.assertEqual(report["unmapped_games"], [])
        self.assertEqual(report["counts"]["games"]["unmapped"], 0)
        self.assertEqual(report["counts"]["games"]["mapped"], len(CATALOG_GAME_IDS))

    def test_transition_shaped_snapshot_ignores_clipped_match_entry(self):
        for game_id in CATALOG_GAME_IDS:
            with self.subTest(game_id=game_id):
                lobby_id = f"lobby_{game_id}"
                match_id = f"match_entry_{game_id}"
                lobby_tag = screen_tags(self.mapstore.screens[lobby_id])[0]
                match_tags = screen_tags(self.mapstore.screens[match_id])
                self.assertTrue(match_tags, f"{match_id} has no matching tags")

                transition_nodes = [
                    {
                        "testTag": lobby_tag,
                        "bounds": [0, 0, 480, 800],
                        "enabled": True,
                        "clickable": True,
                    }
                ]
                for tag in match_tags:
                    transition_nodes.append(
                        {
                            "testTag": tag,
                            "bounds": [0, 0, 0, 0],
                            "enabled": True,
                            "clickable": False,
                        }
                    )
                transition_nodes.append(
                    {
                        "testTag": match_tags[0],
                        "bounds": [0, 0, 480, 800],
                        "visible": False,
                    }
                )
                transition_snapshot = {
                    "ok": True,
                    "width": 480,
                    "height": 800,
                    "nodes": transition_nodes,
                }
                self.assertFalse(is_visible_node(transition_nodes[1], transition_snapshot))
                match = self.mapstore.identify(transition_snapshot)
                self.assertEqual(match.screen_id, lobby_id)

                visible_snapshot = {
                    "ok": True,
                    "width": 480,
                    "height": 800,
                    "nodes": [
                        {
                            "testTag": tag,
                            "bounds": [0, 0, 480, 800],
                            "enabled": True,
                            "clickable": False,
                        }
                        for tag in match_tags
                    ],
                }
                self.assertEqual(
                    self.mapstore.identify(visible_snapshot).screen_id, match_id
                )


if __name__ == "__main__":
    unittest.main()
