"""Client for the Jev vision-language decision API and screenshot preparation."""

from __future__ import annotations

import base64
import io
import json
import math
import os
import socket
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any, Callable

from PIL import Image

DEFAULT_BASE_URL = "https://opencode.ai/inference/systemone/v1/systemone"
DEFAULT_MODEL = "jev-1.13-free"
CONFIG_PATH = Path.home() / ".config" / "guildhall-driver" / "config.json"


class JevError(RuntimeError):
    """Raised when Jev configuration, transport, or response handling fails."""

    def __init__(self, code: str, message: str | None = None) -> None:
        super().__init__(message or code)
        self.code = code


def parse_confidence(value: Any) -> float | None:
    """Return a valid confidence in [0, 1], or None for invalid input."""
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        return None
    parsed = float(value)
    if not math.isfinite(parsed) or parsed < 0.0 or parsed > 1.0:
        return None
    return parsed


def load_api_key() -> str:
    """Return the Jev API key from the environment or local config; never writes it."""
    env_key = os.environ.get("OPENCODE_API_KEY", "").strip()
    if env_key:
        return env_key
    try:
        config = json.loads(CONFIG_PATH.read_text(encoding="utf-8"))
        key = str(config.get("opencode_api_key", "")).strip()
    except (OSError, ValueError, AttributeError):
        key = ""
    if key:
        return key
    raise JevError("missing_api_key", "missing_api_key")


def prepare_image(data: bytes, max_dim: int = 1280) -> tuple[bytes, str]:
    """Decode PNG/JPEG bytes and return a PNG resized so max(width, height) <= max_dim."""
    with Image.open(io.BytesIO(data)) as image:
        image.load()
        if image.mode not in ("RGB", "RGBA"):
            if "A" in image.getbands() or "transparency" in image.info:
                image = image.convert("RGBA")
            else:
                image = image.convert("RGB")
        if max(image.size) > max_dim:
            image.thumbnail((max_dim, max_dim), Image.LANCZOS)
        out = io.BytesIO()
        image.save(out, format="PNG")
    return out.getvalue(), "png"


def _parse_body(raw: bytes) -> dict | str:
    text = raw.decode("utf-8", errors="replace")
    try:
        return json.loads(text)
    except ValueError:
        return text


def _default_http_post(
    url: str, headers: dict[str, str], payload: dict[str, Any], timeout: float
) -> tuple[int, dict | str]:
    body = json.dumps(payload).encode("utf-8")
    request = urllib.request.Request(url, data=body, headers=headers, method="POST")
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.status, _parse_body(response.read())
    except urllib.error.HTTPError as exc:
        try:
            raw = exc.read()
        except OSError:
            raw = b""
        return exc.code, _parse_body(raw)


def _error_detail(body: dict | str) -> str:
    if isinstance(body, dict):
        detail = body.get("detail", body)
        if isinstance(detail, dict):
            message = detail.get("message") or detail.get("error") or json.dumps(detail)
            error_type = detail.get("error_type")
            if error_type:
                return f"{error_type}: {message}"
            return str(message)
        return str(detail)
    return body or ""


class JevClient:
    def __init__(
        self,
        api_key: str | None = None,
        base_url: str = DEFAULT_BASE_URL,
        model: str = DEFAULT_MODEL,
        timeout: float = 20.0,
        http_post: Callable[[str, dict, dict, float], tuple[int, dict | str]] | None = None,
    ) -> None:
        self.api_key = api_key
        self.base_url = base_url
        self.model = model
        self.timeout = timeout
        self.http_post = http_post or _default_http_post

    def decide(
        self,
        state: str | dict | list,
        questions: dict[str, dict],
        images: list[bytes] | None = None,
    ) -> dict:
        api_key = self.api_key
        if api_key is None:
            api_key = load_api_key()
        payload: dict[str, Any] = {"model": self.model}
        if images:
            if isinstance(state, list):
                state_list = list(state)
            else:
                state_list = [state]
            assets: dict[str, dict[str, str]] = {}
            for index, image in enumerate(images, start=1):
                ref = f"<image-{index}>"
                png, fmt = prepare_image(image)
                state_list.append(ref)
                assets[ref] = {
                    "type": "image",
                    "format": fmt,
                    "data_base64": base64.b64encode(png).decode("ascii"),
                }
            payload["state"] = state_list
            payload["assets"] = assets
        else:
            payload["state"] = state
        payload["questions"] = questions
        headers = {
            "Authorization": f"Bearer {api_key}",
            "Content-Type": "application/json",
            # The gateway rejects the default Python-urllib User-Agent (Cloudflare 1010).
            "User-Agent": "gh-driver/1.0",
        }
        try:
            status, body = self.http_post(self.base_url, headers, payload, self.timeout)
        except (TimeoutError, socket.timeout) as exc:
            raise JevError("timeout", "Jev request timed out") from exc
        except urllib.error.URLError as exc:
            reason = getattr(exc, "reason", None)
            if isinstance(reason, (TimeoutError, socket.timeout)):
                raise JevError("timeout", "Jev request timed out") from exc
            raise JevError("network", f"Jev request failed: {reason or exc}") from exc
        except OSError as exc:
            raise JevError("network", f"Jev request failed: {exc}") from exc
        if not 200 <= status < 300:
            detail = _error_detail(body)
            message = f"Jev HTTP {status}: {detail}" if detail else f"Jev HTTP {status}"
            if api_key:
                message = message.replace(api_key, "***")
            raise JevError(f"http_{status}", message)
        if not isinstance(body, dict) or not isinstance(body.get("answers"), dict):
            raise JevError("bad_response", "Jev response missing answers object")
        return body
