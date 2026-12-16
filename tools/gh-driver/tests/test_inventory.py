import shutil
import tempfile
import unittest
from pathlib import Path

from gh_driver.inventory import coverage_report, scan_inventory
from gh_driver.mapstore import Action, Goal, MapStore

REPO_ROOT = Path(__file__).resolve().parents[3]
SOURCE_ROOT = REPO_ROOT / "app" / "src" / "main" / "java"

TEMP_KOTLIN = """
package com.example

object GuildHallRoutes {
    const val HOME_HUB = "guildhall_home"
    const val RISK_PASS_AND_PLAY = "risk_pass_and_play"
    const val GAME_LAUNCHER_PATTERN = "game_launcher/{gameId}"
    const val HOME_DUPLICATE = "guildhall_home"
    const val NOT_A_STRING = 42
}

object OtherRoutes {
    const val HIDDEN = "should_not_appear"
}

object GameCatalog {
    const val CHINATOWN_ID = "chinatown_1965"
    const val RISK_ID = "risk_world"
    val allGames = listOf("ignored")
}

object OtherCatalog {
    const val OTHER_ID = "other_game"
}

@Composable
fun HomeScreen() {
    Box(Modifier.testTag("guildhall_home_screen"))
    Box(Modifier.testTag("guildhall_home_screen"))
    Box(Modifier.testTag("mode_pass_and_play_card"))
    // testTag("commented_out_tag")
}
"""


class ScanInventoryTest(unittest.TestCase):
    def setUp(self):
        self.directory = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.directory, ignore_errors=True)
        self.source_root = self.directory / "app" / "src" / "main" / "java"
        source_file = self.source_root / "com" / "example" / "Test.kt"
        source_file.parent.mkdir(parents=True)
        source_file.write_text(TEMP_KOTLIN, encoding="utf-8")

    def test_scan_inventory_extracts_deduplicated_sorted_values(self):
        inventory = scan_inventory(self.source_root)

        self.assertEqual(
            inventory["routes"],
            [
                "game_launcher/{gameId}",
                "guildhall_home",
                "risk_pass_and_play",
            ],
        )
        self.assertEqual(
            inventory["test_tags"],
            ["guildhall_home_screen", "mode_pass_and_play_card"],
        )
        self.assertEqual(inventory["games"], ["chinatown_1965", "risk_world"])

    def test_scan_inventory_missing_root_returns_empty_lists(self):
        inventory = scan_inventory(self.directory / "missing")
        self.assertEqual(
            inventory, {"routes": [], "test_tags": [], "games": []}
        )

    def test_scan_real_source_finds_home_route_tags_and_catalog_games(self):
        inventory = scan_inventory(SOURCE_ROOT)
        self.assertIn("guildhall_home", inventory["routes"])
        self.assertIn("risk_pass_and_play", inventory["routes"])
        self.assertIn("guildhall_home_screen", inventory["test_tags"])
        self.assertIn("mode_pass_and_play_card", inventory["test_tags"])
        self.assertIn("risk_match_workspace", inventory["test_tags"])
        for game_id in (
            "chinatown_1965",
            "risk_world",
            "terraforming_mars",
            "dead_of_winter",
            "shelem_classic",
            "hokm_classic",
            "hearts_classic",
            "haft_khabis",
        ):
            with self.subTest(game_id=game_id):
                self.assertIn(game_id, inventory["games"])


class CoverageReportTest(unittest.TestCase):
    def setUp(self):
        self.inventory = {
            "routes": [
                "guildhall_home",
                "game_launcher/{gameId}",
                "risk_pass_and_play",
                "unused_route",
            ],
            "test_tags": [
                "guildhall_home_screen",
                "mode_pass_and_play_card",
                "game_launcher_risk_world",
                "unused_tag",
            ],
            "games": ["chinatown_1965", "risk_world"],
        }
        self.store = MapStore(
            screens={
                "home": {
                    "testTagsAny": ["guildhall_home_screen"],
                    "route": "guildhall_home",
                },
                "launcher_risk_world": {
                    "testTagsAll": ["game_launcher_risk_world"],
                    "route": "game_launcher/{gameId}",
                    "game_id": "risk_world",
                },
                "lobby_risk_world": {
                    "testTagsAll": ["risk_pnp_lobby"],
                    "route": "risk_pass_and_play",
                    "game_id": "risk_world",
                },
                "placeholder_unknown": {"testTagsAll": ["not_in_inventory"]},
            },
            actions=[
                Action(
                    id="home_open_risk_world",
                    from_screen="home",
                    label="Open Risk",
                    selector={"testTag": "game_card_risk_world"},
                    to_screen="launcher_risk_world",
                    expect_screen="launcher_risk_world",
                ),
                Action(
                    id="launcher_risk_world_pass_and_play",
                    from_screen="launcher_risk_world",
                    label="Pass and Play",
                    selector={"testTag": "mode_pass_and_play_card"},
                    to_screen="lobby_risk_world",
                    expect_screen="lobby_risk_world",
                ),
            ],
            goals={
                "play_default_risk_world": Goal(
                    id="play_default_risk_world",
                    aliases=["play risk_world"],
                    steps=[
                        "home_open_risk_world",
                        "launcher_risk_world_pass_and_play",
                    ],
                    handoff_screen="lobby_risk_world",
                )
            },
        )

    def test_coverage_report_tags_routes_screens_goals_and_games(self):
        report = coverage_report(self.store, self.inventory)

        self.assertEqual(
            report["mapped_tags"],
            [
                "game_launcher_risk_world",
                "guildhall_home_screen",
                "mode_pass_and_play_card",
            ],
        )
        self.assertEqual(report["unmapped_tags"], ["unused_tag"])

        self.assertEqual(
            report["mapped_routes"],
            ["game_launcher/{gameId}", "guildhall_home", "risk_pass_and_play"],
        )
        self.assertEqual(report["unmapped_routes"], ["unused_route"])

        self.assertEqual(report["mapped_games"], ["risk_world"])
        self.assertEqual(report["unmapped_games"], ["chinatown_1965"])

        self.assertEqual(
            report["mapped_screens"],
            ["home", "launcher_risk_world", "lobby_risk_world"],
        )
        self.assertEqual(report["unmapped_screens"], ["placeholder_unknown"])

        self.assertEqual(report["mapped_goals"], ["play_default_risk_world"])
        self.assertEqual(
            report["unmapped_goals"], ["play_default_chinatown_1965"]
        )

        self.assertEqual(
            report["counts"]["tags"], {"mapped": 3, "unmapped": 1, "total": 4}
        )
        self.assertEqual(
            report["counts"]["routes"], {"mapped": 3, "unmapped": 1, "total": 4}
        )
        self.assertEqual(
            report["counts"]["games"], {"mapped": 1, "unmapped": 1, "total": 2}
        )
        self.assertEqual(
            report["counts"]["screens"], {"mapped": 3, "unmapped": 1, "total": 4}
        )
        self.assertEqual(
            report["counts"]["goals"], {"mapped": 1, "unmapped": 1, "total": 2}
        )

        self.assertEqual(
            report["per_game"]["risk_world"],
            {
                "mapped": True,
                "mapped_screens": ["launcher_risk_world", "lobby_risk_world"],
                "unmapped_screens": [],
                "mapped_goals": ["play_default_risk_world"],
                "unmapped_goals": [],
            },
        )
        self.assertEqual(
            report["per_game"]["chinatown_1965"],
            {
                "mapped": False,
                "mapped_screens": [],
                "unmapped_screens": [],
                "mapped_goals": [],
                "unmapped_goals": ["play_default_chinatown_1965"],
            },
        )

    def test_unmapped_goals_tracks_missing_expected_goals(self):
        store = MapStore(
            screens={"home": {}},
            actions=[],
            goals={
                "custom_goal": Goal(id="custom_goal", steps=[]),
            },
        )
        report = coverage_report(
            store,
            {"routes": [], "test_tags": [], "games": ["risk_world"]},
        )
        self.assertEqual(report["mapped_goals"], [])
        self.assertEqual(report["unmapped_goals"], ["play_default_risk_world"])
        self.assertEqual(
            report["counts"]["goals"], {"mapped": 0, "unmapped": 1, "total": 1}
        )

    def test_coverage_report_test_tag_prefix_maps_matching_inventory_tags(self):
        inventory = {
            "routes": [],
            "test_tags": ["mode_pass_and_play_card", "mode_online_card"],
            "games": [],
        }
        store = MapStore(
            screens={"home": {"testTagsAll": ["guildhall_home_screen"]}},
            actions=[
                Action(
                    id="pick_mode",
                    from_screen="home",
                    label="Pick pass and play",
                    selector={"testTagPrefix": "mode_pass_"},
                )
            ],
            goals={},
        )

        report = coverage_report(store, inventory)

        self.assertEqual(report["mapped_tags"], ["mode_pass_and_play_card"])
        self.assertEqual(report["unmapped_tags"], ["mode_online_card"])


if __name__ == "__main__":
    unittest.main()
