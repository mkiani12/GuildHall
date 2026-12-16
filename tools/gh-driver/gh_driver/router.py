"""Goal router: execute mapped action routes with Jev fallback and LLM handoff."""

from __future__ import annotations

import re
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from .client import DriverClient, DriverError
from .jev import JevClient, JevError, parse_confidence
from .mapstore import (
    UNSAFE_SELECTOR_SUBSTRINGS,
    Action,
    Goal,
    MapStore,
    ScreenMatch,
    is_unsafe_action,
    resolve_selector,
)
from .trace import TraceSession

_PUNCTUATION_RE = re.compile(r"[^\w\s]+", re.UNICODE)
_SELECTORLESS_OPS = {"back", "swipe", "tap", "wait"}


@dataclass
class RunResult:
    status: str
    reason: str
    screen_id: str | None
    trace_dir: str
    screenshot_path: str | None
    steps: list[dict]
    state: dict
    candidates: list[dict]

    def to_dict(self) -> dict[str, Any]:
        return {
            "status": self.status,
            "reason": self.reason,
            "screen_id": self.screen_id,
            "trace_dir": self.trace_dir,
            "screenshot_path": self.screenshot_path,
            "steps": self.steps,
            "state": self.state,
            "candidates": self.candidates,
        }


def _normalize(text: str) -> str:
    lowered = str(text or "").lower()
    cleaned = _PUNCTUATION_RE.sub(" ", lowered)
    return " ".join(cleaned.split())


def _elapsed_ms(started: float) -> int:
    return int(round((time.monotonic() - started) * 1000))


def _node_label(node: dict) -> str:
    for key in ("text", "contentDescription", "testTag"):
        value = node.get(key)
        if isinstance(value, str) and value:
            return value
    return ""


def _node_candidate(node: dict) -> dict[str, Any]:
    return {
        "index": node.get("index"),
        "label": _node_label(node),
        "testTag": node.get("testTag"),
        "text": node.get("text"),
        "contentDescription": node.get("contentDescription"),
    }


def _fallback_node_selector(node: dict, nodes: list) -> dict[str, str] | None:
    """Return the first node-derived selector that uniquely matches the snapshot."""
    candidates: list[dict[str, str]] = []
    tag = node.get("testTag")
    if isinstance(tag, str) and tag:
        candidates.append({"testTag": tag})
    text = node.get("text")
    if isinstance(text, str) and text:
        candidates.append({"text": text})
    description = node.get("contentDescription")
    if isinstance(description, str) and description:
        candidates.append({"contentDescription": description})
    for selector in candidates:
        if len(resolve_selector(selector, nodes)) == 1:
            return selector
    return None


def _node_descriptor(node: dict) -> str:
    parts = []
    for key in ("text", "contentDescription", "testTag"):
        value = node.get(key)
        if isinstance(value, str) and value:
            parts.append(value)
    return " / ".join(parts) if parts else f"node {node.get('index')}"


def _node_is_unsafe(node: dict) -> bool:
    joined = " ".join(
        value.lower()
        for key in ("testTag", "text", "contentDescription")
        for value in [node.get(key)]
        if isinstance(value, str) and value
    )
    return any(substring in joined for substring in UNSAFE_SELECTOR_SUBSTRINGS)


def _node_visible(node: dict, snapshot: dict) -> bool:
    if node.get("visible") is False:
        return False
    if "bounds" not in node:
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
        if width and height and (
            right <= 0
            or bottom <= 0
            or left >= float(width)
            or top >= float(height)
        ):
            return False
    except (TypeError, ValueError):
        pass
    return True


class Router:
    def __init__(
        self,
        driver: DriverClient,
        mapstore: MapStore,
        jev: JevClient | None,
        trace: TraceSession,
        *,
        jev_confidence: float = 0.7,
    ) -> None:
        self.driver = driver
        self.mapstore = mapstore
        self.jev = jev
        self.trace = trace
        self.jev_confidence = jev_confidence
        self._reset_run()

    def _reset_run(self) -> None:
        self._steps: list[dict] = []
        self._screen_id: str | None = None
        self._current_snapshot: dict | None = None
        self._screenshot_snapshot: dict | None = None
        self._last_screenshot_path: Path | None = None
        self._last_screenshot_name: str | None = None
        self._capture_seq = 0
        self._instruction = ""

    def snapshot_annotated(self) -> tuple[dict, Path]:
        self._capture_seq += 1
        name = f"snapshot_{self._capture_seq:02d}"
        snapshot, path = self._observe(name)
        if path is None:
            path = self.trace.directory / f"{name}_annotated.png"
        return snapshot, path

    def run(self, instruction: str) -> RunResult:
        self._reset_run()
        self._instruction = instruction
        empty = {"ok": True, "width": 0, "height": 0, "nodes": []}
        try:
            snapshot, _ = self._observe("step_00")
        except DriverError as exc:
            return self._handoff(f"action_failed:{exc.code}", empty)
        try:
            goal = self._resolve_goal(instruction)
            if goal is None:
                return self._handoff(
                    "goal_uncertain", snapshot, candidates=self._goal_candidates()
                )
            return self._run_goal(goal, snapshot)
        except JevError as exc:
            return self._handoff(
                f"jev_error:{exc.code}", self._current_snapshot or snapshot
            )

    # -- goal / screen resolution -----------------------------------------

    def _resolve_goal(self, instruction: str) -> Goal | None:
        normalized = _normalize(instruction)
        if normalized:
            for key, goal in self.mapstore.goals.items():
                goal_id = goal.id or key
                if normalized == _normalize(goal_id):
                    return goal
                for alias in goal.aliases:
                    if alias and normalized == _normalize(alias):
                        return goal
        if self.jev is None or not self.mapstore.goals:
            return None

        criteria: dict[str, str] = {}
        goals_by_id: dict[str, Goal] = {}
        for key, goal in self.mapstore.goals.items():
            goal_id = goal.id or key
            goals_by_id[goal_id] = goal
            aliases = [
                alias
                for alias in goal.aliases
                if isinstance(alias, str) and alias.strip()
            ]
            criteria[goal_id] = ", ".join(aliases) if aliases else goal_id
        state = {"instruction": instruction, "goals": criteria}
        questions = {
            "goal": {
                "type": "choice",
                "question": (
                    "Choose the goal that best matches the user's instruction."
                ),
                "criteria": criteria,
            }
        }
        response = self._ask_jev(state, questions)
        choice = self._confident_choice("goal", response, criteria.keys())
        if choice is None:
            return None
        return goals_by_id.get(choice)

    def _goal_candidates(self) -> list[dict[str, Any]]:
        return [
            {"goal_id": goal.id or key, "aliases": list(goal.aliases)}
            for key, goal in self.mapstore.goals.items()
        ]

    def _identify(self, snapshot: dict) -> ScreenMatch:
        match = self.mapstore.identify(snapshot)
        if match.screen_id is not None:
            self._screen_id = match.screen_id
            return match
        self._screen_id = None
        if self.jev is None or not self.mapstore.screens:
            return match

        criteria: dict[str, str] = {}
        for screen_id in sorted(self.mapstore.screens):
            criteria[screen_id] = self._screen_criteria(
                screen_id, self.mapstore.screens[screen_id]
            )
        criteria["unknown"] = "none of the known screens"
        state = self._screen_state(snapshot, match)
        questions = {
            "screen": {
                "type": "choice",
                "question": (
                    "Identify which GuildHall screen is currently displayed."
                ),
                "criteria": criteria,
            }
        }
        response = self._ask_jev(state, questions)
        choice = self._confident_choice("screen", response, criteria.keys())
        if choice is not None and choice != "unknown":
            self._screen_id = choice
            return ScreenMatch(screen_id=choice, candidates=[choice], matched_tags=[])
        return match

    @staticmethod
    def _screen_criteria(screen_id: str, screen: dict) -> str:
        if not isinstance(screen, dict):
            return screen_id
        parts = [str(screen.get("title") or screen_id)]
        tags: list[str] = []
        for key in ("testTagsAll", "testTagsAny"):
            for tag in screen.get(key) or []:
                if isinstance(tag, str) and tag:
                    tags.append(tag)
        if tags:
            parts.append("tags: " + ", ".join(dict.fromkeys(tags)))
        texts = [
            text for text in screen.get("textAny") or [] if isinstance(text, str) and text
        ]
        if texts:
            parts.append("text: " + ", ".join(texts))
        notes = screen.get("notes")
        if isinstance(notes, str) and notes:
            parts.append(notes)
        return "; ".join(parts)

    @staticmethod
    def _screen_state(snapshot: dict, match: ScreenMatch) -> dict[str, Any]:
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        if not isinstance(raw_nodes, list):
            raw_nodes = []
        nodes = []
        for position, node in enumerate(raw_nodes):
            if not isinstance(node, dict):
                continue
            nodes.append(
                {
                    "index": node.get("index", position),
                    "testTag": node.get("testTag"),
                    "text": node.get("text"),
                    "contentDescription": node.get("contentDescription"),
                    "enabled": node.get("enabled"),
                    "clickable": node.get("clickable"),
                }
            )
        return {
            "map_candidates": list(match.candidates),
            "nodes": nodes,
            "width": snapshot.get("width") if isinstance(snapshot, dict) else None,
            "height": snapshot.get("height") if isinstance(snapshot, dict) else None,
        }

    # -- route execution ----------------------------------------------------

    def _run_goal(self, goal: Goal, snapshot: dict) -> RunResult:
        match = self._identify(snapshot)
        screen_id = match.screen_id
        for index, step_id in enumerate(goal.steps):
            if screen_id is None:
                return self._screen_handoff(match, snapshot)
            if self._is_handoff_screen(screen_id, goal):
                return self._handoff(f"handoff:{screen_id}", snapshot)
            try:
                action = self.mapstore.find_action(step_id)
            except KeyError:
                return self._handoff("route_mismatch", snapshot)
            if action.from_screen != screen_id:
                return self._handoff("route_mismatch", snapshot)

            outcome = self._execute_action(action, snapshot)
            if not outcome.get("ok"):
                self._steps.append(
                    self._step_entry(
                        action,
                        screen_id,
                        outcome,
                        ok=False,
                        reason=outcome.get("reason"),
                    )
                )
                return self._handoff(
                    outcome.get("reason") or "action_failed:error",
                    snapshot,
                    candidates=outcome.get("candidates"),
                )

            try:
                after_snapshot, _ = self._observe(f"step_{index + 1:02d}")
            except DriverError as exc:
                reason = f"action_failed:{exc.code}"
                self._steps.append(
                    self._step_entry(
                        action, screen_id, outcome, ok=False, reason=reason
                    )
                )
                return self._handoff(reason, snapshot)
            after_match = self._identify(after_snapshot)
            after_screen = after_match.screen_id
            expected = action.expect_screen or action.to_screen
            if after_screen is None:
                self._steps.append(
                    self._step_entry(
                        action,
                        screen_id,
                        outcome,
                        ok=False,
                        reason=self._screen_reason(after_match),
                    )
                )
                return self._screen_handoff(after_match, after_snapshot)
            if expected is not None and after_screen != expected:
                entry = self._step_entry(
                    action,
                    screen_id,
                    outcome,
                    screen_after=after_screen,
                    ok=False,
                    reason="unexpected_screen",
                )
                entry["expected_screen"] = expected
                entry["actual_screen"] = after_screen
                self._steps.append(entry)
                return self._handoff("unexpected_screen", after_snapshot)

            self._steps.append(
                self._step_entry(
                    action,
                    screen_id,
                    outcome,
                    screen_after=after_screen,
                )
            )
            snapshot = after_snapshot
            match = after_match
            screen_id = after_screen

        if screen_id is None:
            return self._screen_handoff(match, snapshot)
        if self._is_handoff_screen(screen_id, goal):
            return self._handoff(f"handoff:{screen_id}", snapshot)
        return self._completed(snapshot)

    def _execute_action(self, action: Action, snapshot: dict) -> dict[str, Any]:
        op = action.op or "click"
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        nodes = raw_nodes if isinstance(raw_nodes, list) else []
        selector = dict(action.selector or {})
        fallback = False

        if selector:
            matches = resolve_selector(selector, nodes)
            if len(matches) > 1:
                return {
                    "ok": False,
                    "reason": "ambiguous_selector",
                    "op": op,
                    "selector": selector,
                    "duration_ms": 0,
                    "fallback": False,
                    "candidates": [
                        _node_candidate(node)
                        for node in matches
                        if isinstance(node, dict)
                    ],
                }
            problem: str | None = None
            if not matches:
                problem = "selector_not_found"
            elif op != "scroll_to" and not self._node_usable(matches[0], snapshot):
                problem = "not_clickable"
            if problem is not None:
                fallback_selector = self._jev_fallback_selector(
                    action, snapshot, problem, op
                )
                if fallback_selector is None:
                    return {
                        "ok": False,
                        "reason": problem,
                        "op": op,
                        "selector": selector,
                        "duration_ms": 0,
                        "fallback": False,
                    }
                selector = fallback_selector
                fallback = True
        elif op not in _SELECTORLESS_OPS:
            return {
                "ok": False,
                "reason": "selector_not_found",
                "op": op,
                "selector": selector,
                "duration_ms": 0,
                "fallback": False,
            }

        payload = {"op": op, "selector": selector, "text": action.value}
        for key in ("direction", "x", "y", "timeout_ms"):
            if action.extra.get(key) is not None:
                payload[key] = action.extra[key]
        started = time.monotonic()
        screen_before = self._last_screenshot_name
        try:
            reply = self.driver.act(payload)
        except DriverError as exc:
            duration_ms = _elapsed_ms(started)
            self.trace.record(
                "act",
                {"cmd": "act", **payload},
                {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                duration_ms=duration_ms,
                screen_before=screen_before,
            )
            return {
                "ok": False,
                "reason": f"action_failed:{exc.code}",
                "op": op,
                "selector": selector,
                "duration_ms": duration_ms,
                "fallback": fallback,
            }
        duration_ms = _elapsed_ms(started)
        response = reply if isinstance(reply, dict) else {"ok": True, "value": reply}
        self.trace.record(
            "act",
            {"cmd": "act", **payload},
            response,
            duration_ms=duration_ms,
            screen_before=screen_before,
        )
        return {
            "ok": True,
            "op": op,
            "selector": selector,
            "duration_ms": duration_ms,
            "fallback": fallback,
            "response": response,
        }

    def _jev_fallback_selector(
        self,
        action: Action,
        snapshot: dict,
        problem: str,
        op: str,
    ) -> dict[str, str] | None:
        if (
            self.jev is None
            or not action.safe_for_explore
            or is_unsafe_action(action)
        ):
            return None
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        nodes = raw_nodes if isinstance(raw_nodes, list) else []

        criteria: dict[str, str] = {}
        selectors: dict[str, dict[str, str]] = {}
        node_summaries: list[dict[str, Any]] = []
        for position, node in enumerate(nodes):
            if not isinstance(node, dict):
                continue
            if not self._node_usable(node, snapshot):
                continue
            if _node_is_unsafe(node):
                continue
            selector = _fallback_node_selector(node, nodes)
            if selector is None:
                continue
            index = node.get("index")
            if index is None:
                index = position
            label = _node_label(node)
            key = f"{index}:{label}" if label else f"{index}:"
            base_key = key
            suffix = 2
            while key in criteria:
                key = f"{base_key}#{suffix}"
                suffix += 1
            criteria[key] = _node_descriptor(node)
            selectors[key] = selector
            node_summaries.append(
                {
                    "index": index,
                    "testTag": node.get("testTag"),
                    "text": node.get("text"),
                    "contentDescription": node.get("contentDescription"),
                }
            )
        if not criteria:
            return None

        state = {
            "action": {
                "id": action.id,
                "label": action.label,
                "op": op,
                "selector": dict(action.selector or {}),
            },
            "screen_id": self._screen_id,
            "problem": problem,
            "nodes": node_summaries,
        }
        questions = {
            "node": {
                "type": "choice",
                "question": (
                    "Choose the safe clickable UI element that performs the "
                    f"action: {action.label or action.id}."
                ),
                "criteria": criteria,
            }
        }
        response = self._ask_jev(state, questions)
        choice = self._confident_choice("node", response, criteria.keys())
        if choice is None:
            return None
        return dict(selectors[choice])

    def _node_usable(self, node: dict, snapshot: dict) -> bool:
        if not isinstance(node, dict):
            return False
        if node.get("enabled") is False:
            return False
        if node.get("clickable") is False:
            return False
        return _node_visible(node, snapshot)

    def _is_handoff_screen(self, screen_id: str, goal: Goal) -> bool:
        screen = self.mapstore.screens.get(screen_id)
        if isinstance(screen, dict) and screen.get("handoff"):
            return True
        return goal.handoff_screen is not None and screen_id == goal.handoff_screen

    @staticmethod
    def _screen_reason(match: ScreenMatch) -> str:
        return "screen_ambiguous" if match.candidates else "screen_unmapped"

    def _screen_handoff(self, match: ScreenMatch, snapshot: dict) -> RunResult:
        self._screen_id = None
        if match.candidates:
            return self._handoff(
                "screen_ambiguous",
                snapshot,
                candidates=[
                    {"screen_id": screen_id} for screen_id in match.candidates
                ],
            )
        return self._handoff("screen_unmapped", snapshot)

    @staticmethod
    def _step_entry(
        action: Action,
        screen_before: str | None,
        outcome: dict[str, Any],
        *,
        screen_after: str | None = None,
        ok: bool = True,
        reason: str | None = None,
    ) -> dict[str, Any]:
        entry: dict[str, Any] = {
            "action": action.id,
            "label": action.label,
            "op": outcome.get("op") or action.op or "click",
            "selector": outcome.get("selector"),
            "screen_before": screen_before,
            "screen_after": screen_after,
            "duration_ms": int(outcome.get("duration_ms", 0)),
            "ok": ok,
        }
        if outcome.get("fallback"):
            entry["fallback"] = True
        if reason is not None:
            entry["reason"] = reason
        return entry

    # -- driver commands / trace -------------------------------------------

    def _observe(self, name: str) -> tuple[dict, Path | None]:
        previous = self._last_screenshot_name
        started = time.monotonic()
        try:
            snapshot = self.driver.snapshot()
        except DriverError as exc:
            self.trace.record(
                "snapshot",
                {"cmd": "snapshot", "screenshot": False},
                {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                duration_ms=_elapsed_ms(started),
                screen_before=previous,
            )
            raise
        duration_ms = _elapsed_ms(started)
        if not isinstance(snapshot, dict):
            snapshot = {"ok": True, "nodes": []}
        self._current_snapshot = snapshot
        path, annotated_name = self._capture_screenshot(snapshot, name)
        self.trace.record(
            "snapshot",
            {"cmd": "snapshot", "screenshot": False},
            snapshot,
            duration_ms=duration_ms,
            screen_before=previous,
            screen_after=annotated_name,
        )
        return snapshot, path

    def _capture_screenshot(
        self, snapshot: dict, name: str
    ) -> tuple[Path | None, str | None]:
        previous = self._last_screenshot_name
        started = time.monotonic()
        try:
            png = self.driver.screenshot()
        except DriverError as exc:
            self.trace.record(
                "screenshot",
                {"cmd": "screenshot"},
                {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                duration_ms=_elapsed_ms(started),
                screen_before=previous,
            )
            self._screenshot_snapshot = snapshot
            self._last_screenshot_path = None
            self._last_screenshot_name = None
            return None, None
        duration_ms = _elapsed_ms(started)
        raw_name = f"{name}_raw.png"
        annotated_name = f"{name}_annotated.png"
        raw_path = self.trace.save_png(raw_name, png)
        path: Path | None = None
        try:
            raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
            nodes = raw_nodes if isinstance(raw_nodes, list) else []
            path = self.trace.annotate(png, nodes, annotated_name)
        except (OSError, ValueError):
            path = None
        used_name = annotated_name if path is not None else raw_name
        if path is None:
            path = raw_path
        self.trace.record(
            "screenshot",
            {"cmd": "screenshot"},
            {"ok": True, "bytes": len(png)},
            duration_ms=duration_ms,
            screen_before=previous,
            screen_after=used_name,
        )
        self._screenshot_snapshot = snapshot
        self._last_screenshot_path = path
        self._last_screenshot_name = used_name
        return path, used_name

    def _ensure_screenshot(self, snapshot: dict) -> Path | None:
        if self._screenshot_snapshot is snapshot:
            return self._last_screenshot_path
        self._capture_seq += 1
        path, _ = self._capture_screenshot(snapshot, f"handoff_{self._capture_seq:02d}")
        return path

    def _get_state(self) -> dict:
        started = time.monotonic()
        previous = self._last_screenshot_name
        try:
            reply = self.driver.state()
        except DriverError as exc:
            self.trace.record(
                "state",
                {"cmd": "state"},
                {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                duration_ms=_elapsed_ms(started),
                screen_before=previous,
            )
            return {}
        duration_ms = _elapsed_ms(started)
        if not isinstance(reply, dict):
            reply = {"value": reply}
        self.trace.record(
            "state",
            {"cmd": "state"},
            reply,
            duration_ms=duration_ms,
            screen_before=previous,
        )
        return reply

    def _visible_candidates(self, snapshot: dict) -> list[dict[str, Any]]:
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        nodes = raw_nodes if isinstance(raw_nodes, list) else []
        candidates: list[dict[str, Any]] = []
        for node in nodes:
            if not isinstance(node, dict):
                continue
            if node.get("enabled") is False or node.get("clickable") is False:
                continue
            if not _node_visible(node, snapshot):
                continue
            if not _node_label(node):
                continue
            candidates.append(_node_candidate(node))
        return candidates

    # -- Jev helpers -------------------------------------------------------

    def _ask_jev(self, state: Any, questions: dict[str, dict]) -> dict:
        if self.jev is None:
            raise RuntimeError("Jev client is not configured")
        started = time.monotonic()
        question_record = {"state": state, "questions": questions}
        try:
            response = self.jev.decide(state, questions)
        except JevError as exc:
            self.trace.record_jev(
                question_record,
                {"error": exc.code, "message": str(exc)},
                duration_ms=_elapsed_ms(started),
            )
            raise
        if not isinstance(response, dict):
            response = {"response": response}
        self.trace.record_jev(
            question_record, response, duration_ms=_elapsed_ms(started)
        )
        return response

    def _confident_choice(
        self, question_id: str, response: dict, allowed: Any
    ) -> str | None:
        if not isinstance(response, dict):
            return None
        answers = response.get("answers")
        if not isinstance(answers, dict):
            return None
        answer = answers.get(question_id)
        if not isinstance(answer, dict):
            return None
        if answer.get("type") not in (None, "choice"):
            return None
        choice = answer.get("choice")
        if not isinstance(choice, str) or choice not in allowed:
            return None
        confidence = parse_confidence(answer.get("confidence", 0.0))
        if confidence is None or confidence < self.jev_confidence:
            return None
        return choice

    # -- results -----------------------------------------------------------

    def _handoff(
        self,
        reason: str,
        snapshot: dict,
        state: dict | None = None,
        candidates: list[dict] | None = None,
    ) -> RunResult:
        if not isinstance(snapshot, dict):
            snapshot = {"nodes": []}
        screenshot_path = self._ensure_screenshot(snapshot)
        if state is None:
            state = self._get_state()
        if candidates is None:
            candidates = self._visible_candidates(snapshot)
        screen_id = self._screen_id
        if screen_id is None:
            screen_id = self.mapstore.identify(snapshot).screen_id
        self.trace.render_html(self._html_title())
        return RunResult(
            status="needs_llm",
            reason=reason,
            screen_id=screen_id,
            trace_dir=str(self.trace.directory),
            screenshot_path=str(screenshot_path) if screenshot_path is not None else None,
            steps=list(self._steps),
            state=dict(state) if isinstance(state, dict) else {},
            candidates=list(candidates),
        )

    def _completed(self, snapshot: dict) -> RunResult:
        screenshot_path = self._ensure_screenshot(snapshot)
        state = self._get_state()
        candidates = self._visible_candidates(snapshot)
        self.trace.render_html(self._html_title())
        return RunResult(
            status="completed",
            reason="completed",
            screen_id=self._screen_id,
            trace_dir=str(self.trace.directory),
            screenshot_path=str(screenshot_path) if screenshot_path is not None else None,
            steps=list(self._steps),
            state=dict(state) if isinstance(state, dict) else {},
            candidates=candidates,
        )

    def _html_title(self) -> str:
        if self._instruction:
            return f"Run: {self._instruction}"
        return "Run"
