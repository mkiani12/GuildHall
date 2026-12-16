import base64
import json
import socketserver
import threading
import unittest

from gh_driver.client import DriverClient, DriverError

PNG_BYTES = b"\x89PNG\r\n\x1a\nfake-png-payload"


class _FakeServer(socketserver.ThreadingTCPServer):
    allow_reuse_address = True
    daemon_threads = True


class _FakeHandler(socketserver.StreamRequestHandler):
    def handle(self):
        for line in self.rfile:
            request = json.loads(line.decode("utf-8"))
            self.server.raw_requests.append(line)
            self.server.requests.append(request)
            if self.server.replies:
                reply = self.server.replies.pop(0)
            else:
                reply = {"ok": True}
            if reply is None:
                return
            if isinstance(reply, bytes):
                payload = reply
            else:
                payload = (json.dumps(reply, ensure_ascii=False) + "\n").encode("utf-8")
            try:
                self.wfile.write(payload)
                self.wfile.flush()
            except OSError:
                return


class DriverClientTest(unittest.TestCase):
    def setUp(self):
        self.server = _FakeServer(("127.0.0.1", 0), _FakeHandler)
        self.server.requests = []
        self.server.raw_requests = []
        self.server.replies = []
        self.thread = threading.Thread(
            target=lambda: self.server.serve_forever(poll_interval=0.05), daemon=True
        )
        self.thread.start()
        self.client = DriverClient(port=self.server.server_address[1], timeout=5.0)
        self.client.connect()
        self.addCleanup(self._stop)

    def _stop(self):
        self.client.close()
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=5)

    def test_ping_sends_cmd_ping(self):
        self.server.replies.append(
            {"ok": True, "package": "com.aistudio.applet.augdtl.debug", "version": 1}
        )

        reply = self.client.ping()

        self.assertEqual(reply["package"], "com.aistudio.applet.augdtl.debug")
        self.assertEqual(self.server.requests, [{"cmd": "ping"}])

    def test_snapshot_returns_nodes_list(self):
        nodes = [
            {
                "index": 0,
                "testTag": "guildhall_home_screen",
                "text": None,
                "contentDescription": None,
                "role": None,
                "enabled": True,
                "clickable": False,
                "selected": False,
                "bounds": [0, 0, 100, 100],
            }
        ]
        self.server.replies.append(
            {"ok": True, "width": 100, "height": 100, "nodes": nodes}
        )

        snapshot = self.client.snapshot()

        self.assertEqual(snapshot["nodes"], nodes)
        self.assertEqual(
            self.server.requests, [{"cmd": "snapshot", "screenshot": False}]
        )

    def test_snapshot_forwards_screenshot_flag(self):
        encoded = base64.b64encode(PNG_BYTES).decode("ascii")
        self.server.replies.append(
            {"ok": True, "width": 1, "height": 1, "nodes": [], "png_base64": encoded}
        )

        reply = self.client.snapshot(screenshot=True)

        self.assertEqual(self.server.requests, [{"cmd": "snapshot", "screenshot": True}])
        self.assertEqual(reply["png_base64"], encoded)

    def test_act_sends_action_fields(self):
        action = {"op": "click", "selector": {"testTag": "x"}}
        self.server.replies.append({"ok": True, "duration_ms": 7})

        reply = self.client.act(action)

        self.assertEqual(reply["duration_ms"], 7)
        self.assertEqual(self.server.requests, [{"cmd": "act", **action}])

    def test_request_preserves_non_ascii_text(self):
        self.server.replies.append({"ok": True})
        self.client.act({"op": "type", "selector": {"testTag": "name"}, "text": "título"})

        self.assertIn("título".encode("utf-8"), self.server.raw_requests[0])

    def test_ok_false_raises_driver_error_with_code_and_message(self):
        self.server.replies.append(
            {
                "ok": False,
                "error": {
                    "code": "selector_not_found",
                    "message": "no node matched testTag=x",
                },
            }
        )

        with self.assertRaises(DriverError) as ctx:
            self.client.act({"op": "click", "selector": {"testTag": "x"}})

        self.assertIsInstance(ctx.exception, RuntimeError)
        self.assertEqual(ctx.exception.code, "selector_not_found")
        self.assertIn("no node matched testTag=x", str(ctx.exception))

    def test_malformed_reply_raises_transport_error(self):
        self.server.replies.append(b"this is not json\n")

        with self.assertRaises(DriverError) as ctx:
            self.client.ping()

        self.assertEqual(ctx.exception.code, "transport")

    def test_reply_without_ok_field_raises_transport_error(self):
        self.server.replies.append({"package": "x"})

        with self.assertRaises(DriverError) as ctx:
            self.client.ping()

        self.assertEqual(ctx.exception.code, "transport")

    def test_closed_connection_raises_transport_error(self):
        self.server.replies.append(None)

        with self.assertRaises(DriverError) as ctx:
            self.client.ping()

        self.assertEqual(ctx.exception.code, "transport")

    def test_screenshot_decodes_png_bytes(self):
        encoded = base64.b64encode(PNG_BYTES).decode("ascii")
        self.server.replies.append({"ok": True, "png_base64": encoded})

        data = self.client.screenshot()

        self.assertEqual(data, PNG_BYTES)
        self.assertEqual(self.server.requests, [{"cmd": "screenshot"}])

    def test_screenshot_invalid_base64_raises_transport_error(self):
        self.server.replies.append({"ok": True, "png_base64": "not base64!!!"})

        with self.assertRaises(DriverError) as ctx:
            self.client.screenshot()

        self.assertEqual(ctx.exception.code, "transport")

    def test_state_reset_and_shutdown_commands(self):
        self.server.replies.extend(
            [
                {"ok": True, "package": "pkg", "activity": "act"},
                {"ok": True},
                {"ok": True},
            ]
        )

        state = self.client.state()
        self.assertEqual(state["activity"], "act")
        self.assertEqual(self.client.reset(), {"ok": True})
        self.assertIsNone(self.client.shutdown())
        self.assertEqual(
            self.server.requests,
            [{"cmd": "state"}, {"cmd": "reset"}, {"cmd": "shutdown"}],
        )

    def test_request_before_connect_raises_transport_error(self):
        client = DriverClient(port=1, timeout=0.1)

        with self.assertRaises(DriverError) as ctx:
            client.ping()

        self.assertEqual(ctx.exception.code, "transport")

    def test_connect_failure_raises_transport_error(self):
        client = DriverClient(port=1, timeout=0.1)

        with self.assertRaises(DriverError) as ctx:
            client.connect()

        self.assertEqual(ctx.exception.code, "transport")


if __name__ == "__main__":
    unittest.main()
