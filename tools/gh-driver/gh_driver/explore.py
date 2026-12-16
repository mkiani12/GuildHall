"""Incremental explorer: walk mapped safe actions and record map candidates."""

from __future__ import annotations

import json
import os
import tempfile
import time
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

from .client import DriverClient, DriverError
from .jev import JevClient, JevError, parse_confidence
from .mapstore import (
    UNSAFE_SELECTOR_SUBSTRINGS,
    Action,
    MapStore,
    is_unsafe_action,
    is_visible_node,
    resolve_selector,
)
from .trace import TraceSession

_LABEL_QUESTION = "label"
_JEV_CONFIDENCE = 0.7
_SELECTORLESS_OPS = {"back", "swipe", "tap", "wait"}
_UNSET = object()


@dataclass
class ExploreResult:
    visited: list[str]
    candidates: list[dict]
    candidates_path: str
    stopped_reason: str


def _elapsed_ms(started: float) -> int:
    return int(round((time.monotonic() - started) * 1000))


def _node_is_unsafe(node: dict) -> bool:
    joined = " ".join(
        value.lower()
        for key in ("testTag", "text", "contentDescription")
        for value in [node.get(key)]
        if isinstance(value, str) and value
    )
    return any(substring in joined for substring in UNSAFE_SELECTOR_SUBSTRINGS)


def _visible_metadata(snapshot: dict) -> tuple[list[str], list[str]]:
    raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
    nodes = raw_nodes if isinstance(raw_nodes, list) else []
    tags: list[str] = []
    texts: list[str] = []
    seen_tags: set[str] = set()
    seen_texts: set[str] = set()
    for node in nodes:
        if not isinstance(node, dict):
            continue
        if not is_visible_node(node, snapshot):
            continue
        tag = node.get("testTag")
        if isinstance(tag, str) and tag and tag not in seen_tags:
            seen_tags.add(tag)
            tags.append(tag)
        for key in ("text", "contentDescription"):
            value = node.get(key)
            if isinstance(value, str) and value and value not in seen_texts:
                seen_texts.add(value)
                texts.append(value)
    return tags, texts


class Explorer:
    def __init__(
        self,
        driver: DriverClient,
        mapstore: MapStore,
        jev: JevClient | None,
        trace: TraceSession,
        *,
        max_steps: int = 50,
    ) -> None:
        self.driver = driver
        self.mapstore = mapstore
        self.jev = jev
        self.trace = trace
        self.max_steps = max_steps
        self._candidates: list[dict[str, Any]] = []
        self._tried: set[str] = set()
        self._screenshot_seq = 0

    def explore(self, output_path: Path) -> ExploreResult:
        output_path = Path(output_path)
        self._candidates = []
        self._tried = set()
        self._screenshot_seq = 0
        visited: list[str] = []

        snapshot = self.driver.snapshot()
        if not isinstance(snapshot, dict):
            snapshot = {"ok": True, "nodes": []}

        match = self.mapstore.identify(snapshot)
        source_screen = match.screen_id
        if source_screen is None:
            stopped = "screen_ambiguous" if match.candidates else "screen_unmapped"
            return self._finish(visited, output_path, stopped)

        visited.append(source_screen)
        actions = [
            action
            for action in self.mapstore.actions_from(source_screen)
            if action.safe_for_explore and not is_unsafe_action(action)
        ]
        current_snapshot = snapshot
        steps = 0
        stopped = "completed"

        while True:
            action = next(
                (item for item in actions if item.id not in self._tried), None
            )
            if action is None:
                stopped = "completed"
                break
            if steps >= self.max_steps:
                stopped = "max_steps"
                break

            self._tried.add(action.id)
            steps += 1
            selector = dict(action.selector or {})
            resolved = self._resolve_action(action, selector, current_snapshot)
            if "reason" in resolved:
                self._record_candidate(
                    from_screen=source_screen,
                    action=action,
                    selector=selector,
                    snapshot=current_snapshot,
                    reason=resolved["reason"],
                )
                continue

            payload = self._action_payload(action, selector)
            started = time.monotonic()
            try:
                reply = self.driver.act(payload)
            except DriverError as exc:
                self.trace.record(
                    "act",
                    {"cmd": "act", **payload},
                    {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                    duration_ms=_elapsed_ms(started),
                    screen_before=source_screen,
                )
                self._record_candidate(
                    from_screen=source_screen,
                    action=action,
                    selector=selector,
                    snapshot=current_snapshot,
                    reason=f"action_failed:{exc.code}",
                )
                continue
            response = (
                reply
                if isinstance(reply, dict)
                else {"ok": True, "value": reply}
            )
            self.trace.record(
                "act",
                {"cmd": "act", **payload},
                response,
                duration_ms=_elapsed_ms(started),
                screen_before=source_screen,
            )

            try:
                after_snapshot = self.driver.snapshot()
            except DriverError as exc:
                stopped = f"snapshot_failed:{exc.code}"
                break
            if not isinstance(after_snapshot, dict):
                after_snapshot = {"ok": True, "nodes": []}
            after_match = self.mapstore.identify(after_snapshot)
            destination = after_match.screen_id

            if destination is None:
                png, screenshot_path = self._capture_screenshot(after_snapshot)
                label, label_error = self._jev_label(
                    action, source_screen, after_snapshot, png
                )
                reason = (
                    "screen_ambiguous" if after_match.candidates else None
                )
                self._record_candidate(
                    from_screen=source_screen,
                    action=action,
                    selector=selector,
                    snapshot=after_snapshot,
                    to_screen=None,
                    label=label,
                    label_error=label_error,
                    reason=reason,
                    screenshot_path=screenshot_path,
                )
                remaining = any(
                    item.id not in self._tried for item in actions
                )
                if remaining and steps < self.max_steps:
                    restored, restored_snapshot = self._back_to(source_screen)
                    if not restored:
                        stopped = "lost_track"
                        break
                    if restored_snapshot is not None:
                        current_snapshot = restored_snapshot
                continue

            if destination == source_screen:
                current_snapshot = after_snapshot
                continue

            if destination not in visited:
                visited.append(destination)
            restored, restored_snapshot = self._back_to(source_screen)
            if not restored:
                stopped = "lost_track"
                break
            if restored_snapshot is not None:
                current_snapshot = restored_snapshot

        return self._finish(visited, output_path, stopped)

    # -- action resolution / execution -------------------------------------

    def _resolve_action(
        self, action: Action, selector: dict[str, Any], snapshot: dict
    ) -> dict[str, Any]:
        op = action.op or "click"
        if not selector:
            if op in _SELECTORLESS_OPS:
                return {"node": None}
            return {"reason": "selector_not_found"}
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        nodes = raw_nodes if isinstance(raw_nodes, list) else []
        matches = resolve_selector(selector, nodes)
        if not matches:
            return {"reason": "selector_not_found"}
        if len(matches) > 1:
            return {"reason": "ambiguous_selector"}
        node = matches[0]
        if not isinstance(node, dict):
            return {"reason": "selector_not_found"}
        if op != "scroll_to" and not is_visible_node(node, snapshot):
            return {"reason": "hidden_node"}
        if node.get("enabled") is False:
            return {"reason": "disabled_node"}
        if op != "scroll_to" and node.get("clickable") is False:
            return {"reason": "not_clickable"}
        if _node_is_unsafe(node):
            return {"reason": "unsafe_node"}
        return {"node": node}

    @staticmethod
    def _action_payload(
        action: Action, selector: dict[str, Any]
    ) -> dict[str, Any]:
        payload: dict[str, Any] = {
            "op": action.op or "click",
            "selector": selector,
            "text": action.value,
        }
        for key in ("direction", "x", "y", "timeout_ms"):
            if action.extra.get(key) is not None:
                payload[key] = action.extra[key]
        return payload

    def _back_to(self, source_screen: str) -> tuple[bool, dict | None]:
        payload = {"op": "back"}
        started = time.monotonic()
        try:
            reply = self.driver.act(payload)
        except DriverError as exc:
            self.trace.record(
                "act",
                {"cmd": "act", **payload},
                {"ok": False, "error": {"code": exc.code, "message": str(exc)}},
                duration_ms=_elapsed_ms(started),
            )
            return False, None
        response = reply if isinstance(reply, dict) else {"ok": True, "value": reply}
        try:
            snapshot = self.driver.snapshot()
        except DriverError:
            self.trace.record(
                "act",
                {"cmd": "act", **payload},
                response,
                duration_ms=_elapsed_ms(started),
            )
            return False, None
        if not isinstance(snapshot, dict):
            snapshot = {"ok": True, "nodes": []}
        match = self.mapstore.identify(snapshot)
        self.trace.record(
            "act",
            {"cmd": "act", **payload},
            response,
            duration_ms=_elapsed_ms(started),
            screen_after=match.screen_id,
        )
        if match.screen_id != source_screen:
            return False, snapshot
        return True, snapshot

    # -- candidates / screenshots / Jev ------------------------------------

    def _record_candidate(
        self,
        *,
        from_screen: str,
        action: Action,
        selector: dict[str, Any],
        snapshot: dict,
        to_screen: str | None = None,
        reason: str | None = None,
        label: str | None = None,
        label_error: str | None = None,
        screenshot_path: Any = _UNSET,
    ) -> None:
        if screenshot_path is _UNSET:
            _, screenshot_path = self._capture_screenshot(snapshot)
        visible_tags, visible_text = _visible_metadata(snapshot)
        candidate: dict[str, Any] = {
            "from_screen": from_screen,
            "action_id": action.id,
            "selector": dict(selector),
            "to_screen": to_screen,
            "visible_tags": visible_tags,
            "visible_text": visible_text,
            "label": label,
            "screenshot": screenshot_path,
            "created_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        }
        if reason is not None:
            candidate["reason"] = reason
        if label_error is not None:
            candidate["label_error"] = label_error
        self._candidates.append(candidate)

    def _capture_screenshot(
        self, snapshot: dict
    ) -> tuple[bytes | None, str | None]:
        try:
            png = self.driver.screenshot()
        except Exception:
            return None, None
        self._screenshot_seq += 1
        raw_nodes = snapshot.get("nodes") if isinstance(snapshot, dict) else []
        nodes = raw_nodes if isinstance(raw_nodes, list) else []
        base = f"candidate_{self._screenshot_seq:02d}"
        try:
            path = self.trace.annotate(
                png, nodes, f"{base}_annotated.png"
            )
        except (OSError, ValueError):
            try:
                path = self.trace.save_png(f"{base}.png", png)
            except OSError:
                path = None
        return png, str(path) if path is not None else None

    def _jev_label(
        self,
        action: Action,
        from_screen: str,
        snapshot: dict,
        png: bytes | None,
    ) -> tuple[str | None, str | None]:
        if self.jev is None:
            return None, None
        visible_tags, visible_text = _visible_metadata(snapshot)
        criteria: dict[str, str] = {}
        label_by_key: dict[str, str] = {}
        for label in list(visible_text) + list(visible_tags):
            if label in label_by_key.values():
                continue
            key = label
            suffix = 2
            while key in criteria:
                key = f"{label}#{suffix}"
                suffix += 1
            criteria[key] = label
            label_by_key[key] = label
        if not criteria:
            return None, None

        state = {
            "task": "label_unknown_screen",
            "from_screen": from_screen,
            "action": {
                "id": action.id,
                "label": action.label,
                "op": action.op or "click",
                "selector": dict(action.selector or {}),
            },
            "visible_tags": visible_tags,
            "visible_text": visible_text,
        }
        questions = {
            _LABEL_QUESTION: {
                "type": "choice",
                "question": (
                    "Which label best describes this newly discovered screen?"
                ),
                "criteria": criteria,
            }
        }
        question_record = {"state": state, "questions": questions}
        started = time.monotonic()
        try:
            if png is not None:
                response = self.jev.decide(state, questions, images=[png])
            else:
                response = self.jev.decide(state, questions)
        except JevError as exc:
            self.trace.record_jev(
                question_record,
                {"error": exc.code, "message": str(exc)},
                duration_ms=_elapsed_ms(started),
            )
            return None, exc.code

        if not isinstance(response, dict):
            response = {"value": response}
        self.trace.record_jev(
            question_record, response, duration_ms=_elapsed_ms(started)
        )
        answers = response.get("answers")
        if not isinstance(answers, dict):
            return None, None
        answer = answers.get(_LABEL_QUESTION)
        if not isinstance(answer, dict):
            return None, None
        if answer.get("type") not in (None, "choice"):
            return None, None
        choice = answer.get("choice")
        if not isinstance(choice, str) or choice not in label_by_key:
            return None, None
        confidence = parse_confidence(answer.get("confidence", 0.0))
        if confidence is None or confidence < _JEV_CONFIDENCE:
            return None, None
        return label_by_key[choice], None

    def _write_candidates(self, output_path: Path) -> None:
        output_path = Path(output_path)
        output_path.parent.mkdir(parents=True, exist_ok=True)
        content = json.dumps(self._candidates, ensure_ascii=False, indent=2) + "\n"
        fd, temp_name = tempfile.mkstemp(
            dir=str(output_path.parent),
            prefix=f".{output_path.name}.",
            suffix=".tmp",
        )
        temp_path = Path(temp_name)
        try:
            with os.fdopen(fd, "w", encoding="utf-8") as handle:
                handle.write(content)
                handle.flush()
                os.fsync(handle.fileno())
            os.replace(temp_path, output_path)
        except BaseException:
            try:
                temp_path.unlink()
            except OSError:
                pass
            raise

    def _finish(
        self, visited: list[str], output_path: Path, stopped: str
    ) -> ExploreResult:
        self._write_candidates(output_path)
        return ExploreResult(
            visited=list(visited),
            candidates=list(self._candidates),
            candidates_path=str(output_path),
            stopped_reason=stopped,
        )
