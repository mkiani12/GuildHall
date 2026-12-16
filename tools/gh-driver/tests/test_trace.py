import io
import json
import shutil
import tempfile
import unittest
from pathlib import Path

from PIL import Image

from gh_driver.trace import TraceSession

SECRET = "fake-api-key-do-not-leak-12345"


def png_bytes(size=(100, 100), color=(0, 0, 255)):
    image = Image.new("RGB", size, color)
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    return buffer.getvalue()


class TraceSessionTest(unittest.TestCase):
    def setUp(self):
        self.directory = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.directory, ignore_errors=True)
        self.session = TraceSession(self.directory)

    def _trace_entries(self):
        text = (self.directory / "trace.jsonl").read_text(encoding="utf-8")
        return [json.loads(line) for line in text.splitlines() if line.strip()]

    def test_directory_attribute(self):
        self.assertEqual(self.session.directory, self.directory)

    def test_record_appends_one_json_line_per_call(self):
        self.session.record(
            "act",
            {"cmd": "act", "op": "click"},
            {"ok": True, "duration_ms": 3},
            duration_ms=12,
            screen_before="before.png",
            screen_after="after.png",
        )
        self.session.record("ping", {"cmd": "ping"}, {"ok": True}, duration_ms=1)

        entries = self._trace_entries()

        self.assertEqual(len(entries), 2)
        self.assertEqual(entries[0]["command"], "act")
        self.assertEqual(entries[0]["request"], {"cmd": "act", "op": "click"})
        self.assertEqual(entries[0]["response"], {"ok": True, "duration_ms": 3})
        self.assertEqual(entries[0]["duration_ms"], 12)
        self.assertEqual(entries[0]["screen_before"], "before.png")
        self.assertEqual(entries[0]["screen_after"], "after.png")
        self.assertEqual(entries[1]["command"], "ping")
        self.assertEqual(entries[1]["duration_ms"], 1)
        self.assertIsNone(entries[1]["screen_before"])
        self.assertIsNone(entries[1]["screen_after"])

    def test_record_sanitizes_secrets(self):
        self.session.record(
            "act",
            {"cmd": "act", "authorization": f"Bearer {SECRET}", "op": "click"},
            {"ok": True},
            duration_ms=2,
        )

        text = (self.directory / "trace.jsonl").read_text(encoding="utf-8")
        self.assertNotIn(SECRET, text)

    def test_record_jev_sanitizes_authorization_and_api_key_fields(self):
        question = {
            "model": "jev-1.13-free",
            "api_key": SECRET,
            "headers": {"Authorization": f"Bearer {SECRET}", "X-Test": "ok"},
            "body": {"messages": [{"role": "user", "content": "which screen?"}]},
        }
        response = {
            "ok": True,
            "usage": {"API_KEY": SECRET, "authorization": f"Bearer {SECRET}"},
            "choice": "home",
        }

        self.session.record_jev(question, response, duration_ms=50)

        text = (self.directory / "trace.jsonl").read_text(encoding="utf-8")
        self.assertNotIn(SECRET, text)
        entry = self._trace_entries()[0]
        self.assertEqual(entry["duration_ms"], 50)
        self.assertEqual(entry["question"]["body"], question["body"])
        self.assertEqual(entry["response"]["choice"], "home")
        self.assertEqual(entry["question"]["api_key"], "<redacted>")
        self.assertEqual(entry["question"]["headers"]["Authorization"], "<redacted>")
        self.assertEqual(entry["question"]["headers"]["X-Test"], "ok")
        self.assertEqual(entry["response"]["usage"]["API_KEY"], "<redacted>")
        self.assertEqual(entry["response"]["usage"]["authorization"], "<redacted>")
        # Source dicts must not be mutated.
        self.assertEqual(question["api_key"], SECRET)
        self.assertEqual(response["usage"]["API_KEY"], SECRET)

    def test_save_png_writes_bytes(self):
        data = png_bytes()

        path = self.session.save_png("shot.png", data)

        self.assertEqual(path, self.directory / "shot.png")
        self.assertEqual(path.read_bytes(), data)

    def test_annotate_preserves_dimensions_and_marks_first_node_box(self):
        source = png_bytes(size=(100, 100), color=(0, 0, 255))
        nodes = [
            {"index": 3, "bounds": [10, 10, 40, 40], "testTag": "first"},
            {"index": 4, "bounds": [60, 60, 90, 90], "testTag": "second"},
        ]

        path = self.session.annotate(source, nodes, "annotated.png")

        self.assertEqual(path, self.directory / "annotated.png")
        with Image.open(path) as annotated, Image.open(io.BytesIO(source)) as original:
            self.assertEqual(annotated.size, original.size)
            self.assertEqual(annotated.size, (100, 100))
            diff = [
                (x, y)
                for y in range(100)
                for x in range(100)
                if annotated.convert("RGB").getpixel((x, y))
                != original.convert("RGB").getpixel((x, y))
            ]
        self.assertTrue(diff, "annotated image has no modified pixels")
        self.assertTrue(
            any(10 <= x <= 40 and 10 <= y <= 40 for x, y in diff),
            "pixels inside first node bounds were not modified",
        )
        self.assertTrue(
            any(x == 10 and 10 <= y <= 40 for x, y in diff),
            "first node outline was not drawn",
        )

    def test_annotate_ignores_nodes_without_bounds(self):
        source = png_bytes(size=(20, 20), color=(0, 0, 255))

        path = self.session.annotate(source, [{"index": 0, "bounds": None}], "out.png")

        self.assertTrue(path.exists())
        with Image.open(path) as image:
            self.assertEqual(image.size, (20, 20))
            self.assertEqual(image.convert("RGB").getpixel((5, 5)), (0, 0, 255))

    def test_render_html_contains_commands_images_and_no_secret(self):
        self.session.save_png("before.png", png_bytes(size=(10, 10)))
        self.session.save_png("after.png", png_bytes(size=(10, 10)))
        self.session.record(
            "act",
            {"cmd": "act", "op": "click"},
            {"ok": True},
            duration_ms=12,
            screen_before="before.png",
            screen_after="after.png",
        )
        self.session.record(
            "snapshot",
            {"cmd": "snapshot"},
            {"ok": True, "nodes": []},
            duration_ms=5,
        )
        self.session.record_jev(
            {
                "api_key": SECRET,
                "headers": {"Authorization": f"Bearer {SECRET}"},
                "question": "which screen?",
            },
            {"ok": True, "choice": "home"},
            duration_ms=40,
        )

        path = self.session.render_html("Run Title")

        self.assertEqual(path, self.directory / "trace.html")
        html = path.read_text(encoding="utf-8")
        self.assertIn("Run Title", html)
        self.assertIn("act", html)
        self.assertIn("snapshot", html)
        self.assertIn("jev", html)
        self.assertIn("before.png", html)
        self.assertIn("after.png", html)
        self.assertIn("<img", html)
        self.assertNotIn(SECRET, html)

    def test_render_html_without_trace_file(self):
        path = self.session.render_html()

        self.assertEqual(path, self.directory / "trace.html")
        self.assertTrue(path.exists())

    def test_disabled_session_writes_nothing(self):
        directory = self.directory / "disabled"
        session = TraceSession(directory, enabled=False)

        session.record("ping", {"cmd": "ping"}, {"ok": True}, duration_ms=1)
        session.record_jev({"api_key": SECRET}, {"ok": True}, duration_ms=1)
        saved = session.save_png("shot.png", png_bytes())
        annotated = session.annotate(png_bytes(), [{"bounds": [1, 1, 5, 5]}], "a.png")
        html = session.render_html("x")

        self.assertEqual(session.directory, directory)
        self.assertEqual(saved, directory / "shot.png")
        self.assertEqual(annotated, directory / "a.png")
        self.assertEqual(html, directory / "trace.html")
        self.assertFalse(directory.exists())


if __name__ == "__main__":
    unittest.main()
