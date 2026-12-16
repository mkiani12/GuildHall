"""Map storage, validation, screen identification, and selector matching."""

from __future__ import annotations

import json
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

UNSAFE_SELECTOR_SUBSTRINGS = (
    "online",
    "nearby",
    "invite",
    "call",
    "purchase",
    "delete",
    "sign_out",
    "permission",
)

SUPPORTED_SELECTOR_KEYS = (
    "testTag",
    "testTagPrefix",
    "text",
    "textContains",
    "contentDescription",
)

SUPPORTED_ACT_OPS = (
    "click",
    "type",
    "back",
    "wait",
    "scroll_to",
    "swipe",
    "tap",
)

_SELECTOR_REQUIRED_OPS = {"click", "type", "scroll_to"}

_ACTION_KEYS = {
    "id",
    "from_screen",
    "label",
    "op",
    "selector",
    "value",
    "to_screen",
    "expect_screen",
    "safe_for_explore",
}

_GOAL_KEYS = {"id", "aliases", "steps", "handoff_screen"}

_SCREEN_TAG_KEYS = ("testTagsAll", "testTagsAny")


class MapValidationError(ValueError):
    """Raised when a map fails structural or reference validation."""


@dataclass
class ScreenMatch:
    screen_id: str | None
    candidates: list[str]
    matched_tags: list[str]


@dataclass
class Action:
    id: str
    from_screen: str
    label: str
    op: str = "click"
    selector: dict[str, Any] = field(default_factory=dict)
    value: Any = None
    to_screen: str | None = None
    expect_screen: str | None = None
    safe_for_explore: bool = True
    extra: dict[str, Any] = field(default_factory=dict)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Action":
        extra = {key: value for key, value in data.items() if key not in _ACTION_KEYS}
        return cls(
            id=data["id"],
            from_screen=data["from_screen"],
            label=data.get("label", ""),
            op=data.get("op") or "click",
            selector=dict(data.get("selector") or {}),
            value=data.get("value"),
            to_screen=data.get("to_screen"),
            expect_screen=data.get("expect_screen"),
            safe_for_explore=bool(data.get("safe_for_explore", True)),
            extra=extra,
        )

    def to_dict(self) -> dict[str, Any]:
        data = dict(self.extra)
        data.update(
            {
                "id": self.id,
                "from_screen": self.from_screen,
                "label": self.label,
                "op": self.op,
                "selector": dict(self.selector),
                "value": self.value,
                "to_screen": self.to_screen,
                "expect_screen": self.expect_screen,
                "safe_for_explore": self.safe_for_explore,
            }
        )
        return data


@dataclass
class Goal:
    id: str
    aliases: list[str] = field(default_factory=list)
    steps: list[str] = field(default_factory=list)
    handoff_screen: str | None = None
    extra: dict[str, Any] = field(default_factory=dict)

    @classmethod
    def from_dict(cls, goal_id: str, data: dict[str, Any]) -> "Goal":
        extra = {key: value for key, value in data.items() if key not in _GOAL_KEYS}
        return cls(
            id=goal_id or str(data.get("id", "")),
            aliases=list(data.get("aliases") or []),
            steps=list(data.get("steps") or []),
            handoff_screen=data.get("handoff_screen"),
            extra=extra,
        )

    def to_dict(self) -> dict[str, Any]:
        data = dict(self.extra)
        data.update(
            {
                "aliases": list(self.aliases),
                "steps": list(self.steps),
                "handoff_screen": self.handoff_screen,
            }
        )
        return data


class MapStore:
    def __init__(
        self,
        screens: dict[str, dict] | None = None,
        actions: list[Action] | None = None,
        goals: dict[str, Goal] | None = None,
        *,
        version: int = 1,
        extra: dict[str, Any] | None = None,
    ) -> None:
        self.version = version
        self.screens: dict[str, dict] = dict(screens or {})
        self.actions: list[Action] = list(actions or [])
        self.goals: dict[str, Goal] = dict(goals or {})
        self.extra: dict[str, Any] = dict(extra or {})

    @classmethod
    def load(cls, path: Path) -> "MapStore":
        data = json.loads(Path(path).read_text(encoding="utf-8"))
        if not isinstance(data, dict):
            raise MapValidationError("map root must be a JSON object")

        raw_screens = data.get("screens") or {}
        if not isinstance(raw_screens, dict):
            raise MapValidationError("screens must be an object keyed by screen id")
        screens: dict[str, dict] = {}
        for screen_id, screen in raw_screens.items():
            if not isinstance(screen, dict):
                raise MapValidationError(f"screen '{screen_id}' must be an object")
            screens[str(screen_id)] = dict(screen)

        raw_actions = data.get("actions") or []
        if not isinstance(raw_actions, list):
            raise MapValidationError("actions must be a list")
        actions: list[Action] = []
        for index, item in enumerate(raw_actions):
            if not isinstance(item, dict):
                raise MapValidationError(f"action at index {index} must be an object")
            try:
                actions.append(Action.from_dict(item))
            except KeyError as exc:
                raise MapValidationError(
                    f"action at index {index} is missing field '{exc.args[0]}'"
                ) from exc

        raw_goals = data.get("goals") or {}
        if not isinstance(raw_goals, dict):
            raise MapValidationError("goals must be an object keyed by goal id")
        goals: dict[str, Goal] = {}
        for goal_id, item in raw_goals.items():
            if not isinstance(item, dict):
                raise MapValidationError(f"goal '{goal_id}' must be an object")
            goal = Goal.from_dict(str(goal_id), item)
            goals[goal.id] = goal

        extra = {
            key: value
            for key, value in data.items()
            if key not in {"version", "screens", "actions", "goals"}
        }
        return cls(
            screens=screens,
            actions=actions,
            goals=goals,
            version=int(data.get("version", 1)),
            extra=extra,
        )

    def to_dict(self) -> dict[str, Any]:
        data = dict(self.extra)
        data.update(
            {
                "version": self.version,
                "screens": {
                    screen_id: dict(screen)
                    for screen_id, screen in self.screens.items()
                },
                "actions": [action.to_dict() for action in self.actions],
                "goals": {
                    goal_id: goal.to_dict() for goal_id, goal in self.goals.items()
                },
            }
        )
        return data

    def validate(self) -> None:
        seen_action_ids: set[str] = set()
        for action in self.actions:
            if not action.id:
                raise MapValidationError("action has an empty id")
            if action.id in seen_action_ids:
                raise MapValidationError(f"duplicate action id '{action.id}'")
            seen_action_ids.add(action.id)

        for action in self.actions:
            if action.from_screen not in self.screens:
                raise MapValidationError(
                    f"action '{action.id}' references unknown from_screen "
                    f"'{action.from_screen}'"
                )
            for field_name in ("to_screen", "expect_screen"):
                target = getattr(action, field_name)
                if target is not None and target not in self.screens:
                    raise MapValidationError(
                        f"action '{action.id}' references unknown {field_name} "
                        f"'{target}'"
                    )
            if action.op not in SUPPORTED_ACT_OPS:
                raise MapValidationError(
                    f"action '{action.id}' has unsupported op '{action.op}'; "
                    f"supported: {', '.join(SUPPORTED_ACT_OPS)}"
                )
            if not isinstance(action.selector, dict):
                raise MapValidationError(
                    f"action '{action.id}' selector must be an object"
                )
            unknown_keys = sorted(
                str(key)
                for key in action.selector
                if key not in SUPPORTED_SELECTOR_KEYS
            )
            if unknown_keys:
                raise MapValidationError(
                    f"action '{action.id}' has unsupported selector key(s): "
                    f"{', '.join(unknown_keys)}; supported: "
                    f"{', '.join(SUPPORTED_SELECTOR_KEYS)}"
                )
            if action.selector and not any(
                key in action.selector for key in SUPPORTED_SELECTOR_KEYS
            ):
                raise MapValidationError(
                    f"action '{action.id}' selector must include at least one "
                    "supported key"
                )
            if not action.selector and action.op in _SELECTOR_REQUIRED_OPS:
                raise MapValidationError(
                    f"action '{action.id}' op '{action.op}' requires a non-empty "
                    "selector"
                )

        for goal_key, goal in self.goals.items():
            goal_id = goal.id or goal_key
            if not goal.steps:
                raise MapValidationError(f"goal '{goal_id}' is missing steps")
            for step in goal.steps:
                if step not in seen_action_ids:
                    raise MapValidationError(
                        f"goal '{goal_id}' step references unknown action '{step}'"
                    )
            if (
                goal.handoff_screen is not None
                and goal.handoff_screen not in self.screens
            ):
                raise MapValidationError(
                    f"goal '{goal_id}' references unknown handoff_screen "
                    f"'{goal.handoff_screen}'"
                )

    def identify(self, snapshot: dict) -> ScreenMatch:
        nodes = snapshot.get("nodes", []) if isinstance(snapshot, dict) else []
        if not isinstance(nodes, list):
            nodes = []

        present_tags: set[str] = set()
        texts: list[str] = []
        for node in nodes:
            if not is_visible_node(node, snapshot):
                continue
            tag = node.get("testTag")
            if isinstance(tag, str) and tag:
                present_tags.add(tag)
            for key in ("text", "contentDescription"):
                value = node.get(key)
                if isinstance(value, str) and value:
                    texts.append(value)

        matches: list[tuple[int, str, list[str]]] = []
        for screen_id in sorted(self.screens):
            screen = self.screens[screen_id]
            if not isinstance(screen, dict):
                continue
            all_tags = [
                tag
                for tag in screen.get("testTagsAll") or []
                if isinstance(tag, str) and tag
            ]
            any_tags = [
                tag
                for tag in screen.get("testTagsAny") or []
                if isinstance(tag, str) and tag
            ]
            text_any = [
                text
                for text in screen.get("textAny") or []
                if isinstance(text, str) and text
            ]
            if not all_tags and not any_tags and not text_any:
                continue
            if any(tag not in present_tags for tag in all_tags):
                continue
            matched_any = [tag for tag in any_tags if tag in present_tags]
            if any_tags and not matched_any:
                continue
            if text_any and not any(
                hint in text for hint in text_any for text in texts
            ):
                continue
            matched_tags = list(dict.fromkeys(all_tags + matched_any))
            matches.append((len(matched_tags), screen_id, matched_tags))

        if not matches:
            return ScreenMatch(screen_id=None, candidates=[], matched_tags=[])

        best_score = max(score for score, _, _ in matches)
        best = [
            (screen_id, matched_tags)
            for score, screen_id, matched_tags in matches
            if score == best_score
        ]
        if len(best) > 1:
            return ScreenMatch(
                screen_id=None,
                candidates=sorted(screen_id for screen_id, _ in best),
                matched_tags=[],
            )
        screen_id, matched_tags = best[0]
        return ScreenMatch(
            screen_id=screen_id,
            candidates=[screen_id],
            matched_tags=matched_tags,
        )

    def find_action(self, action_id: str) -> Action:
        for action in self.actions:
            if action.id == action_id:
                return action
        raise KeyError(action_id)

    def actions_from(self, screen_id: str) -> list[Action]:
        return [action for action in self.actions if action.from_screen == screen_id]


def is_visible_node(node: Any, snapshot: dict | None = None) -> bool:
    """Return whether a snapshot node has visible, non-degenerate on-screen bounds."""
    if not isinstance(node, dict):
        return False
    if node.get("visible") is False:
        return False
    if "bounds" not in node or node.get("bounds") is None:
        return True
    bounds = node.get("bounds")
    if not isinstance(bounds, (list, tuple)) or len(bounds) != 4:
        return False
    try:
        left, top, right, bottom = (float(value) for value in bounds)
    except (TypeError, ValueError):
        return False
    if right <= left or bottom <= top:
        return False
    width = snapshot.get("width") if isinstance(snapshot, dict) else None
    height = snapshot.get("height") if isinstance(snapshot, dict) else None
    try:
        if width is not None and height is not None:
            width_f = float(width)
            height_f = float(height)
            if (
                right <= 0
                or bottom <= 0
                or left >= width_f
                or top >= height_f
            ):
                return False
    except (TypeError, ValueError):
        pass
    return True


def resolve_selector(selector: dict, nodes: list[dict]) -> list[dict]:
    if not isinstance(selector, dict) or not selector:
        return []
    criteria = [
        (key, value)
        for key, value in selector.items()
        if key
        in {
            "testTag",
            "testTagPrefix",
            "text",
            "textContains",
            "contentDescription",
        }
    ]
    if not criteria:
        return []

    matches: list[dict] = []
    for node in nodes:
        if not isinstance(node, dict):
            continue
        matched = True
        for key, expected in criteria:
            if key == "testTag":
                matched = node.get("testTag") == expected
            elif key == "testTagPrefix":
                tag = node.get("testTag")
                matched = (
                    isinstance(tag, str)
                    and isinstance(expected, str)
                    and tag.startswith(expected)
                )
            elif key == "text":
                matched = node.get("text") == expected
            elif key == "textContains":
                text = node.get("text")
                matched = (
                    isinstance(text, str)
                    and isinstance(expected, str)
                    and expected in text
                )
            elif key == "contentDescription":
                matched = node.get("contentDescription") == expected
            if not matched:
                break
        if matched:
            matches.append(node)
    return matches


def is_unsafe_action(action: Action) -> bool:
    values: list[str] = [action.label or ""]

    def collect(value: Any) -> None:
        if isinstance(value, str):
            values.append(value)
        elif isinstance(value, dict):
            for item in value.values():
                collect(item)
        elif isinstance(value, (list, tuple, set)):
            for item in value:
                collect(item)

    collect(action.selector)
    for value in values:
        lowered = value.lower()
        if any(substring in lowered for substring in UNSAFE_SELECTOR_SUBSTRINGS):
            return True
    return False


def screen_tags(screen: dict[str, Any]) -> list[str]:
    """Return configured match tags for a screen in declaration order."""
    tags: list[str] = []
    for key in _SCREEN_TAG_KEYS:
        for tag in screen.get(key) or []:
            if isinstance(tag, str) and tag:
                tags.append(tag)
    return tags
