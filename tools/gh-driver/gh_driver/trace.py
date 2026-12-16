"""Local trace session: JSONL command log, PNG captures, annotated screenshots, HTML report."""

from __future__ import annotations

import html
import io
import json
import re
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

_SECRET_PATTERN = re.compile(
    r"(?i)\b(authorization|api[_-]?key)\b\s*[:=]\s*(?:Bearer\s+)?\S+"
)


def _is_sensitive_key(key: str) -> bool:
    normalized = key.lower().replace("-", "_")
    return "authorization" in normalized or "api_key" in normalized or "apikey" in normalized


def _sanitize(value: Any) -> Any:
    if isinstance(value, dict):
        return {
            key: "<redacted>" if _is_sensitive_key(str(key)) else _sanitize(item)
            for key, item in value.items()
        }
    if isinstance(value, (list, tuple)):
        return [_sanitize(item) for item in value]
    if isinstance(value, str):
        return _SECRET_PATTERN.sub(r"\1=<redacted>", value)
    return value


def _valid_bounds(bounds: Any) -> tuple[int, int, int, int] | None:
    if not isinstance(bounds, (list, tuple)) or len(bounds) != 4:
        return None
    try:
        left, top, right, bottom = (int(round(float(v))) for v in bounds)
    except (TypeError, ValueError):
        return None
    return left, top, right, bottom


class TraceSession:
    def __init__(self, directory: Path, enabled: bool = True) -> None:
        self.directory = Path(directory)
        self.enabled = enabled
        if self.enabled:
            self.directory.mkdir(parents=True, exist_ok=True)

    def _append(self, entry: dict[str, Any]) -> None:
        line = json.dumps(entry, ensure_ascii=False) + "\n"
        with (self.directory / "trace.jsonl").open("a", encoding="utf-8") as handle:
            handle.write(line)

    def record(
        self,
        command: str,
        request: dict,
        response: dict,
        *,
        duration_ms: int,
        screen_before: str | None = None,
        screen_after: str | None = None,
    ) -> None:
        if not self.enabled:
            return
        self._append(
            {
                "type": "command",
                "command": command,
                "request": _sanitize(request),
                "response": _sanitize(response),
                "duration_ms": duration_ms,
                "screen_before": screen_before,
                "screen_after": screen_after,
            }
        )

    def record_jev(self, question: dict, response: dict, *, duration_ms: int) -> None:
        if not self.enabled:
            return
        self._append(
            {
                "type": "jev",
                "command": "jev",
                "question": _sanitize(question),
                "response": _sanitize(response),
                "duration_ms": duration_ms,
            }
        )

    def save_png(self, name: str, data: bytes) -> Path:
        path = self.directory / name
        if not self.enabled:
            return path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        return path

    def annotate(self, png_bytes: bytes, nodes: list[dict], name: str) -> Path:
        path = self.directory / name
        if not self.enabled:
            return path
        with Image.open(io.BytesIO(png_bytes)) as source:
            image = source.convert("RGB")
        draw = ImageDraw.Draw(image)
        for position, node in enumerate(nodes):
            bounds = _valid_bounds(node.get("bounds"))
            if bounds is None:
                continue
            left, top, right, bottom = bounds
            draw.rectangle(bounds, outline=(255, 0, 0), width=2)
            label = str(node.get("index", position))
            text_position = (left + 3, top + 3)
            try:
                text_box = draw.textbbox(text_position, label)
                draw.rectangle(text_box, fill=(255, 255, 0))
                draw.text(text_position, label, fill=(0, 0, 0))
            except (ValueError, OverflowError):
                pass
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path, format="PNG")
        return path

    def _load_entries(self) -> list[dict[str, Any]]:
        trace_file = self.directory / "trace.jsonl"
        if not trace_file.exists():
            return []
        entries: list[dict[str, Any]] = []
        for line in trace_file.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line:
                continue
            try:
                entry = json.loads(line)
            except json.JSONDecodeError:
                continue
            if isinstance(entry, dict):
                entries.append(_sanitize(entry))
        return entries

    @staticmethod
    def _render_image(filename: Any) -> str:
        if not filename:
            return ""
        escaped = html.escape(str(filename), quote=True)
        return (
            f'<figure><img src="{escaped}" alt="{escaped}">'
            f"<figcaption>{html.escape(str(filename))}</figcaption></figure>"
        )

    def render_html(self, title: str = "") -> Path:
        path = self.directory / "trace.html"
        if not self.enabled:
            return path
        heading = title or "Driver trace"
        entries = self._load_entries()
        sections: list[str] = []
        for number, entry in enumerate(entries, start=1):
            command = str(entry.get("command") or entry.get("type") or "unknown")
            if entry.get("type") == "jev":
                request_payload = entry.get("question", {})
            else:
                request_payload = entry.get("request", {})
            response_payload = entry.get("response", {})
            request_json = html.escape(
                json.dumps(request_payload, ensure_ascii=False, indent=2)
            )
            response_json = html.escape(
                json.dumps(response_payload, ensure_ascii=False, indent=2)
            )
            images = "".join(
                self._render_image(entry.get(key))
                for key in ("screen_before", "screen_after")
            )
            duration = entry.get("duration_ms")
            duration_text = f"{duration} ms" if duration is not None else ""
            sections.append(
                "<section>"
                f"<h2>{number}. {html.escape(command)}</h2>"
                f'<p class="duration">{html.escape(duration_text)}</p>'
                f"<h3>Request</h3><pre>{request_json}</pre>"
                f"<h3>Response</h3><pre>{response_json}</pre>"
                f'<div class="images">{images}</div>'
                "</section>"
            )
        gallery = "".join(
            self._render_image(png.name)
            for png in sorted(self.directory.glob("*.png"))
        )
        gallery_section = (
            f"<section><h2>Screenshots</h2>{gallery}</section>" if gallery else ""
        )
        document = (
            "<!doctype html>\n"
            '<html lang="en">\n<head>\n<meta charset="utf-8">\n'
            f"<title>{html.escape(heading)}</title>\n"
            "<style>"
            "body{font-family:system-ui,sans-serif;margin:2rem;background:#f7f7f8;color:#1a1a1a}"
            "section{background:#fff;border:1px solid #ddd;border-radius:6px;padding:1rem;margin:1rem 0}"
            "pre{background:#f0f0f2;padding:.75rem;overflow:auto;white-space:pre-wrap}"
            "figure{display:inline-block;margin:.5rem;vertical-align:top}"
            "img{max-width:320px;border:1px solid #ccc;display:block}"
            "figcaption{font-size:.8rem;color:#555;margin-top:.25rem}"
            "</style>\n</head>\n<body>\n"
            f"<h1>{html.escape(heading)}</h1>\n"
            + "\n".join(sections)
            + "\n"
            + gallery_section
            + "\n</body>\n</html>\n"
        )
        path.write_text(document, encoding="utf-8")
        return path
