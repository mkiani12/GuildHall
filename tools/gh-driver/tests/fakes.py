"""Shared fakes and snapshot helpers for router and CLI tests."""

from __future__ import annotations

import copy
import io
from typing import Any

from PIL import Image

from gh_driver.jev import JevError  # noqa: F401  (re-exported for tests)


def _make_png(
    size: tuple[int, int] = (480, 800),
    color: tuple[int, int, int] = (32, 64, 128),
) -> bytes:
    image = Image.new("RGB", size, color)
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    return buffer.getvalue()


PNG_BYTES = _make_png()


def node(
    tag: str | None = None,
    text: str | None = None,
    *,
    content_description: str | None = None,
    index: int | None = None,
    enabled: bool = True,
    clickable: bool = True,
    selected: bool = False,
    bounds: list[int] | None = None,
    role: str | None = None,
    visible: bool | None = None,
) -> dict[str, Any]:
    """Build a snapshot node dict matching the wire format."""
    result: dict[str, Any] = {
        "index": index,
        "testTag": tag,
        "text": text,
        "contentDescription": content_description,
        "role": role,
        "enabled": enabled,
        "clickable": clickable,
        "selected": selected,
        "bounds": list(bounds) if bounds is not None else [10, 10, 90, 40],
    }
    if visible is not None:
        result["visible"] = visible
    return result


def snapshot(*nodes: dict[str, Any], width: int = 480, height: int = 800) -> dict[str, Any]:
    """Build a snapshot dict, filling missing node indices from position."""
    items: list[dict[str, Any]] = []
    for position, item in enumerate(nodes):
        copied = copy.deepcopy(item)
        if isinstance(copied, dict) and copied.get("index") is None:
            copied["index"] = position
        items.append(copied)
    return {"ok": True, "width": width, "height": height, "nodes": items}


class FakeDriver:
    """Scripted driver: snapshot() pops script entries (repeats the last one)."""

    def __init__(
        self,
        script: list[dict[str, Any]],
        *,
        screenshot: bytes | None = None,
        state: dict[str, Any] | None = None,
        act_error: BaseException | None = None,
        act_errors: list[BaseException | None] | None = None,
        snapshot_errors: list[BaseException | None] | None = None,
        screenshot_error: BaseException | None = None,
        state_error: BaseException | None = None,
    ) -> None:
        self.script = [copy.deepcopy(item) for item in script]
        self.acts: list[dict[str, Any]] = []
        self.snapshot_count = 0
        self.screenshot_count = 0
        self.state_count = 0
        self.screenshot_bytes = screenshot if screenshot is not None else PNG_BYTES
        self.state_value = copy.deepcopy(state) if state is not None else {}
        self.act_error = act_error
        self.act_errors = list(act_errors) if act_errors is not None else None
        self.snapshot_errors = (
            list(snapshot_errors) if snapshot_errors is not None else None
        )
        self.screenshot_error = screenshot_error
        self.state_error = state_error

    def snapshot(self, screenshot: bool = False) -> dict[str, Any]:
        self.snapshot_count += 1
        if self.snapshot_errors:
            error = self.snapshot_errors.pop(0)
            if error is not None:
                raise error
        if not self.script:
            return {"ok": True, "width": 480, "height": 800, "nodes": []}
        if len(self.script) > 1:
            item = self.script.pop(0)
        else:
            item = self.script[0]
        return copy.deepcopy(item)

    def act(self, action: dict[str, Any]) -> dict[str, Any]:
        self.acts.append(copy.deepcopy(action))
        if self.act_errors is not None:
            if self.act_errors:
                error = self.act_errors.pop(0)
                if error is not None:
                    raise error
        elif self.act_error is not None:
            raise self.act_error
        return {"ok": True, "duration_ms": 1}

    def screenshot(self) -> bytes:
        self.screenshot_count += 1
        if self.screenshot_error is not None:
            raise self.screenshot_error
        return self.screenshot_bytes

    def state(self) -> dict[str, Any]:
        self.state_count += 1
        if self.state_error is not None:
            raise self.state_error
        return copy.deepcopy(self.state_value)


class FakeJev:
    """Scripted Jev client: records calls and returns or raises scripted responses."""

    def __init__(self, responses: list[Any] | None = None) -> None:
        self.responses = list(responses or [])
        self.questions: list[dict[str, Any]] = []
        self.states: list[Any] = []
        self.calls: list[dict[str, Any]] = []

    def decide(
        self,
        state: Any,
        questions: dict[str, dict[str, Any]],
        images: list[bytes] | None = None,
    ) -> dict[str, Any]:
        self.states.append(copy.deepcopy(state))
        self.questions.append(copy.deepcopy(questions))
        self.calls.append(
            {
                "state": copy.deepcopy(state),
                "questions": copy.deepcopy(questions),
                "images": list(images) if images is not None else None,
            }
        )
        if self.responses:
            response = self.responses.pop(0)
        else:
            response = jev_reply()
        if isinstance(response, BaseException):
            raise response
        return copy.deepcopy(response)


def choice_answer(choice: str, confidence: float = 0.9) -> dict[str, Any]:
    return {
        "type": "choice",
        "choice": choice,
        "confidence": confidence,
        "probabilities": {},
    }


def jev_reply(**answers: dict[str, Any]) -> dict[str, Any]:
    return {"model": "fake", "answers": dict(answers), "usage": {}}
