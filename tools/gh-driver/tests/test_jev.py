import base64
import io
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from PIL import Image

from gh_driver.jev import (
    DEFAULT_BASE_URL,
    DEFAULT_MODEL,
    JevClient,
    JevError,
    load_api_key,
    parse_confidence,
    prepare_image,
)


def make_image(width, height, fmt="PNG", color=(255, 0, 0)):
    buf = io.BytesIO()
    Image.new("RGB", (width, height), color).save(buf, format=fmt)
    return buf.getvalue()


class PrepareImageTest(unittest.TestCase):
    def test_downsizes_landscape_preserving_aspect(self):
        png, fmt = prepare_image(make_image(2400, 1080))
        self.assertEqual(fmt, "png")
        image = Image.open(io.BytesIO(png))
        self.assertEqual(image.format, "PNG")
        self.assertEqual(image.size, (1280, 576))

    def test_small_image_keeps_dimensions(self):
        png, fmt = prepare_image(make_image(480, 800))
        self.assertEqual(fmt, "png")
        self.assertEqual(Image.open(io.BytesIO(png)).size, (480, 800))

    def test_accepts_jpeg_and_outputs_png(self):
        data = make_image(800, 600, fmt="JPEG")
        png, fmt = prepare_image(data)
        self.assertEqual(fmt, "png")
        self.assertTrue(png.startswith(b"\x89PNG\r\n\x1a\n"))
        self.assertEqual(Image.open(io.BytesIO(png)).size, (800, 600))

    def test_custom_max_dim(self):
        png, _ = prepare_image(make_image(1000, 500), max_dim=256)
        self.assertEqual(Image.open(io.BytesIO(png)).size, (256, 128))


class ParseConfidenceTest(unittest.TestCase):
    def test_accepts_finite_probabilities(self):
        self.assertEqual(parse_confidence(0), 0.0)
        self.assertEqual(parse_confidence(1), 1.0)
        self.assertAlmostEqual(parse_confidence(0.42), 0.42)

    def test_rejects_invalid_values(self):
        for value in (
            None,
            True,
            False,
            float("nan"),
            float("inf"),
            float("-inf"),
            -0.1,
            1.1,
            "0.9",
            {},
            [],
        ):
            with self.subTest(value=value):
                self.assertIsNone(parse_confidence(value))


class FakePost:
    def __init__(self, response=(200, {"model": DEFAULT_MODEL, "answers": {}, "usage": {}})):
        self.response = response
        self.calls = []

    def __call__(self, url, headers, payload, timeout):
        self.calls.append((url, headers, payload, timeout))
        return self.response


class JevClientTest(unittest.TestCase):
    def test_defaults(self):
        self.assertEqual(DEFAULT_BASE_URL, "https://opencode.ai/inference/systemone/v1/systemone")
        self.assertEqual(DEFAULT_MODEL, "jev-1.13-free")

    def test_decide_without_images(self):
        post = FakePost(response=(200, {"model": DEFAULT_MODEL, "answers": {"q": {"type": "noul", "noul": 0.9}}, "usage": {}}))
        client = JevClient(api_key="secret-key", http_post=post)
        result = client.decide("screen", {"q": {"type": "noul", "question": "ok?"}})
        self.assertEqual(result["answers"]["q"]["noul"], 0.9)
        self.assertEqual(len(post.calls), 1)
        url, headers, payload, timeout = post.calls[0]
        self.assertEqual(url, DEFAULT_BASE_URL)
        self.assertEqual(timeout, 20.0)
        self.assertEqual(headers["Authorization"], "Bearer secret-key")
        self.assertEqual(headers["Content-Type"], "application/json")
        self.assertEqual(payload, {
            "model": DEFAULT_MODEL,
            "state": "screen",
            "questions": {"q": {"type": "noul", "question": "ok?"}},
        })
        self.assertNotIn("assets", payload)

    def test_decide_with_images_wraps_state_and_adds_assets(self):
        post = FakePost()
        client = JevClient(api_key="secret-key", http_post=post)
        img1 = make_image(2400, 1080)
        img2 = make_image(100, 100, fmt="JPEG")
        client.decide("state one", {"q": {"type": "noul"}}, images=[img1, img2])
        _, headers, payload, _ = post.calls[0]
        self.assertIn("application/json", headers["Content-Type"])
        self.assertNotIn("multipart", headers["Content-Type"].lower())
        self.assertEqual(payload["state"], ["state one", "<image-1>", "<image-2>"])
        assets = payload["assets"]
        self.assertEqual(set(assets), {"<image-1>", "<image-2>"})
        for ref, image in zip(["<image-1>", "<image-2>"], [img1, img2]):
            asset = assets[ref]
            self.assertEqual(asset["type"], "image")
            self.assertEqual(asset["format"], "png")
            decoded = base64.b64decode(asset["data_base64"])
            self.assertTrue(decoded.startswith(b"\x89PNG\r\n\x1a\n"))
        self.assertEqual(Image.open(io.BytesIO(base64.b64decode(assets["<image-1>"]["data_base64"]))).size, (1280, 576))

    def test_decide_list_state_preserved_with_images(self):
        post = FakePost()
        client = JevClient(api_key="secret-key", http_post=post)
        client.decide(["a", "b"], {}, images=[make_image(10, 10)])
        self.assertEqual(post.calls[0][2]["state"], ["a", "b", "<image-1>"])

    def test_http_error_includes_detail_without_key(self):
        key = "super-secret-api-key-xyz"
        post = FakePost(response=(400, {"detail": {"error_type": "api_usage_error", "message": "Invalid image dimensions."}}))
        client = JevClient(api_key=key, http_post=post)
        with self.assertRaises(JevError) as ctx:
            client.decide("s", {})
        self.assertEqual(ctx.exception.code, "http_400")
        self.assertIn("Invalid image dimensions", str(ctx.exception))
        self.assertNotIn(key, str(ctx.exception))

    def test_timeout_raises_code(self):
        def post(url, headers, payload, timeout):
            raise TimeoutError("timed out")

        client = JevClient(api_key="k", http_post=post)
        with self.assertRaises(JevError) as ctx:
            client.decide("s", {})
        self.assertEqual(ctx.exception.code, "timeout")

    def test_urlerror_raises_network(self):
        def post(url, headers, payload, timeout):
            raise OSError("connection refused")

        client = JevClient(api_key="k", http_post=post)
        with self.assertRaises(JevError) as ctx:
            client.decide("s", {})
        self.assertEqual(ctx.exception.code, "network")

    def test_bad_response_raises_bad_response(self):
        for bad in ["not json", {"model": "m"}, {"answers": "nope"}]:
            post = FakePost(response=(200, bad))
            client = JevClient(api_key="k", http_post=post)
            with self.assertRaises(JevError) as ctx:
                client.decide("s", {})
            self.assertEqual(ctx.exception.code, "bad_response")

    def test_default_http_post_uses_urllib(self):
        client = JevClient(api_key="k")
        captured = {}

        class FakeResp:
            status = 200

            def read(self):
                return json.dumps({"model": DEFAULT_MODEL, "answers": {}, "usage": {}}).encode()

            def __enter__(self):
                return self

            def __exit__(self, *args):
                return False

        def fake_urlopen(req, timeout=None):
            captured["req"] = req
            captured["timeout"] = timeout
            return FakeResp()

        with mock.patch("urllib.request.urlopen", side_effect=fake_urlopen):
            result = client.decide("s", {})
        self.assertEqual(result["model"], DEFAULT_MODEL)
        req = captured["req"]
        self.assertEqual(req.full_url, DEFAULT_BASE_URL)
        self.assertEqual(req.get_method(), "POST")
        self.assertEqual(req.get_header("Authorization"), "Bearer k")
        self.assertTrue(req.get_header("User-agent"))

    def test_default_http_post_http_error(self):
        import urllib.error

        client = JevClient(api_key="k")

        def fake_urlopen(req, timeout=None):
            raise urllib.error.HTTPError(
                DEFAULT_BASE_URL, 400, "Bad Request", {},
                io.BytesIO(b'{"detail":{"message":"Invalid image dimensions."}}'),
            )

        with mock.patch("urllib.request.urlopen", side_effect=fake_urlopen):
            with self.assertRaises(JevError) as ctx:
                client.decide("s", {})
        self.assertEqual(ctx.exception.code, "http_400")
        self.assertIn("Invalid image dimensions", str(ctx.exception))

    def test_missing_api_key_when_no_env_or_config(self):
        with mock.patch.dict(os.environ, {"OPENCODE_API_KEY": ""}, clear=False):
            client = JevClient(api_key=None, http_post=FakePost())
            with mock.patch("gh_driver.jev.load_api_key", side_effect=JevError("missing_api_key")):
                with self.assertRaises(JevError):
                    client.decide("s", {})


class LoadApiKeyTest(unittest.TestCase):
    def test_prefers_env_over_config(self):
        with tempfile.TemporaryDirectory() as tmp:
            config = Path(tmp) / "config.json"
            config.write_text(json.dumps({"opencode_api_key": "from-config"}))
            with mock.patch.dict(os.environ, {"OPENCODE_API_KEY": "from-env"}):
                with mock.patch("gh_driver.jev.CONFIG_PATH", config):
                    before = config.read_text()
                    self.assertEqual(load_api_key(), "from-env")
                    self.assertEqual(config.read_text(), before)

    def test_reads_config_when_env_missing(self):
        with tempfile.TemporaryDirectory() as tmp:
            config = Path(tmp) / "config.json"
            config.write_text(json.dumps({"opencode_api_key": "from-config"}))
            env = {k: v for k, v in os.environ.items() if k != "OPENCODE_API_KEY"}
            with mock.patch.dict(os.environ, env, clear=True):
                with mock.patch("gh_driver.jev.CONFIG_PATH", config):
                    self.assertEqual(load_api_key(), "from-config")

    def test_missing_key_raises(self):
        with tempfile.TemporaryDirectory() as tmp:
            config = Path(tmp) / "missing.json"
            env = {k: v for k, v in os.environ.items() if k != "OPENCODE_API_KEY"}
            with mock.patch.dict(os.environ, env, clear=True):
                with mock.patch("gh_driver.jev.CONFIG_PATH", config):
                    with self.assertRaises(JevError) as ctx:
                        load_api_key()
                    self.assertEqual(ctx.exception.code, "missing_api_key")


if __name__ == "__main__":
    unittest.main()
