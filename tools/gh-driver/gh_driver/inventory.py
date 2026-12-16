"""Static Kotlin source inventory and map coverage reporting."""

from __future__ import annotations

import re
from pathlib import Path
from typing import Any

from gh_driver.mapstore import MapStore, screen_tags

_CONST_STRING_RE = re.compile(
    r'const\s+val\s+[A-Za-z_][A-Za-z0-9_]*\s*(?::\s*String\s*)?=\s*"((?:[^"\\]|\\.)*)"'
)
_GAME_ID_RE = re.compile(
    r'const\s+val\s+[A-Za-z_][A-Za-z0-9_]*_ID\s*(?::\s*String\s*)?=\s*"([^"]+)"'
)
_TEST_TAG_RE = re.compile(r'testTag\(\s*"((?:[^"\\]|\\.)*)"\s*\)')


def _strip_comments(text: str) -> str:
    """Remove Kotlin line and block comments while preserving string contents."""
    output: list[str] = []
    index = 0
    length = len(text)
    in_string = False
    in_char = False
    in_line_comment = False
    in_block_comment = False
    while index < length:
        char = text[index]
        nxt = text[index + 1] if index + 1 < length else ""
        if in_line_comment:
            if char == "\n":
                in_line_comment = False
                output.append(char)
            index += 1
            continue
        if in_block_comment:
            if char == "*" and nxt == "/":
                in_block_comment = False
                index += 2
                continue
            if char == "\n":
                output.append(char)
            index += 1
            continue
        if in_string:
            output.append(char)
            if char == "\\" and index + 1 < length:
                output.append(nxt)
                index += 2
                continue
            if char == '"':
                in_string = False
            index += 1
            continue
        if in_char:
            output.append(char)
            if char == "\\" and index + 1 < length:
                output.append(nxt)
                index += 2
                continue
            if char == "'":
                in_char = False
            index += 1
            continue
        if char == "/" and nxt == "/":
            in_line_comment = True
            index += 2
            continue
        if char == "/" and nxt == "*":
            in_block_comment = True
            index += 2
            continue
        if char == '"':
            in_string = True
            output.append(char)
            index += 1
            continue
        if char == "'":
            in_char = True
            output.append(char)
            index += 1
            continue
        output.append(char)
        index += 1
    return "".join(output)


def _object_body(text: str, name: str) -> str:
    match = re.search(rf"\bobject\s+{re.escape(name)}\b", text)
    if not match:
        return ""
    start = text.find("{", match.end())
    if start == -1:
        return ""
    depth = 0
    index = start
    length = len(text)
    in_string = False
    while index < length:
        char = text[index]
        nxt = text[index + 1] if index + 1 < length else ""
        if in_string:
            if char == "\\" and index + 1 < length:
                index += 2
                continue
            if char == '"':
                in_string = False
        elif char == '"':
            in_string = True
        elif char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                return text[start + 1 : index]
        index += 1
    return text[start + 1 :]


def _unescape(value: str) -> str:
    return value.replace('\\"', '"').replace("\\\\", "\\")


def scan_inventory(source_root: Path) -> dict:
    root = Path(source_root)
    if not root.exists():
        return {"routes": [], "test_tags": [], "games": []}

    routes: set[str] = set()
    test_tags: set[str] = set()
    games: set[str] = set()

    files = sorted(root.rglob("*.kt")) if root.is_dir() else [root]
    for path in files:
        try:
            raw = path.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        text = _strip_comments(raw)

        routes_body = _object_body(text, "GuildHallRoutes")
        if routes_body:
            for match in _CONST_STRING_RE.finditer(routes_body):
                routes.add(_unescape(match.group(1)))

        catalog_body = _object_body(text, "GameCatalog")
        if catalog_body:
            for match in _GAME_ID_RE.finditer(catalog_body):
                games.add(match.group(1))

        for match in _TEST_TAG_RE.finditer(text):
            test_tags.add(_unescape(match.group(1)))

    return {
        "routes": sorted(routes),
        "test_tags": sorted(test_tags),
        "games": sorted(games),
    }


def _game_for_screen(
    screen_id: str, screen: dict[str, Any], inventory_games: set[str]
) -> str | None:
    game_id = screen.get("game_id")
    if isinstance(game_id, str) and game_id in inventory_games:
        return game_id
    for candidate in inventory_games:
        if screen_id in {
            f"launcher_{candidate}",
            f"lobby_{candidate}",
            f"match_entry_{candidate}",
        }:
            return candidate
    return None


def _screen_is_source_backed(
    screen_id: str,
    screen: dict[str, Any],
    inventory_tags: set[str],
    inventory_routes: set[str],
    inventory_games: set[str],
) -> bool:
    if any(tag in inventory_tags for tag in screen_tags(screen)):
        return True
    route = screen.get("route")
    if isinstance(route, str) and route in inventory_routes:
        return True
    return _game_for_screen(screen_id, screen, inventory_games) is not None


def coverage_report(mapstore: MapStore, inventory: dict) -> dict:
    inventory_tags = sorted(set(inventory.get("test_tags") or []))
    inventory_routes = sorted(set(inventory.get("routes") or []))
    inventory_games = sorted(set(inventory.get("games") or []))
    inventory_tag_set = set(inventory_tags)
    inventory_route_set = set(inventory_routes)
    inventory_game_set = set(inventory_games)

    exact_tags: set[str] = set()
    tag_prefixes: list[str] = []
    for screen in mapstore.screens.values():
        if isinstance(screen, dict):
            exact_tags.update(screen_tags(screen))
    for action in mapstore.actions:
        selector = action.selector or {}
        tag = selector.get("testTag")
        if isinstance(tag, str) and tag:
            exact_tags.add(tag)
        prefix = selector.get("testTagPrefix")
        if isinstance(prefix, str) and prefix:
            tag_prefixes.append(prefix)

    mapped_tags = [
        tag
        for tag in inventory_tags
        if tag in exact_tags
        or any(tag.startswith(prefix) for prefix in tag_prefixes)
    ]
    mapped_tag_set = set(mapped_tags)
    unmapped_tags = [tag for tag in inventory_tags if tag not in mapped_tag_set]

    map_routes = {
        screen.get("route")
        for screen in mapstore.screens.values()
        if isinstance(screen, dict)
        and isinstance(screen.get("route"), str)
        and screen.get("route")
    }
    mapped_routes = [route for route in inventory_routes if route in map_routes]
    unmapped_routes = [route for route in inventory_routes if route not in map_routes]

    expected_goal_ids = {f"play_default_{game_id}": game_id for game_id in inventory_games}
    mapped_goal_set = set(expected_goal_ids) & set(mapstore.goals)
    mapped_goals = sorted(mapped_goal_set)
    unmapped_goals = sorted(set(expected_goal_ids) - mapped_goal_set)
    mapped_games = sorted(
        expected_goal_ids[goal_id] for goal_id in mapped_goals
    )
    mapped_game_set = set(mapped_games)
    unmapped_games = [
        game_id for game_id in inventory_games if game_id not in mapped_game_set
    ]

    screen_games: dict[str, str | None] = {}
    mapped_screens: list[str] = []
    unmapped_screens: list[str] = []
    for screen_id in sorted(mapstore.screens):
        screen = mapstore.screens[screen_id]
        if not isinstance(screen, dict):
            screen = {}
        screen_games[screen_id] = _game_for_screen(
            screen_id, screen, inventory_game_set
        )
        if _screen_is_source_backed(
            screen_id,
            screen,
            inventory_tag_set,
            inventory_route_set,
            inventory_game_set,
        ):
            mapped_screens.append(screen_id)
        else:
            unmapped_screens.append(screen_id)
    mapped_screen_set = set(mapped_screens)

    per_game: dict[str, dict[str, Any]] = {}
    for game_id in inventory_games:
        associated = [
            screen_id
            for screen_id in sorted(mapstore.screens)
            if screen_games.get(screen_id) == game_id
        ]
        expected_goal = f"play_default_{game_id}"
        has_goal = expected_goal in mapstore.goals
        per_game[game_id] = {
            "mapped": has_goal,
            "mapped_screens": [
                screen_id for screen_id in associated if screen_id in mapped_screen_set
            ],
            "unmapped_screens": [
                screen_id for screen_id in associated if screen_id not in mapped_screen_set
            ],
            "mapped_goals": [expected_goal] if has_goal else [],
            "unmapped_goals": [] if has_goal else [expected_goal],
        }

    def _counts(mapped: list[str], unmapped: list[str]) -> dict[str, int]:
        return {
            "mapped": len(mapped),
            "unmapped": len(unmapped),
            "total": len(mapped) + len(unmapped),
        }

    return {
        "mapped_tags": mapped_tags,
        "unmapped_tags": unmapped_tags,
        "mapped_routes": mapped_routes,
        "unmapped_routes": unmapped_routes,
        "mapped_games": mapped_games,
        "unmapped_games": unmapped_games,
        "mapped_screens": mapped_screens,
        "unmapped_screens": unmapped_screens,
        "mapped_goals": mapped_goals,
        "unmapped_goals": unmapped_goals,
        "counts": {
            "tags": _counts(mapped_tags, unmapped_tags),
            "routes": _counts(mapped_routes, unmapped_routes),
            "games": _counts(mapped_games, unmapped_games),
            "screens": _counts(mapped_screens, unmapped_screens),
            "goals": _counts(mapped_goals, unmapped_goals),
        },
        "per_game": per_game,
    }
