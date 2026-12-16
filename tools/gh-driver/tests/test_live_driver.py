import base64
import os
import unittest
from pathlib import Path

from gh_driver.client import DriverClient
from gh_driver.service import DEBUG_PACKAGE, DriverService

PNG_MAGIC = b"\x89PNG\r\n\x1a\n"


@unittest.skipUnless(os.environ.get("GH_DRIVER_LIVE") == "1", "live emulator test")
class LiveDriverTest(unittest.TestCase):
    def test_driver_lifecycle(self):
        project_root = Path(__file__).resolve().parents[3]
        service = DriverService(project_root)
        client = None
        try:
            client = service.start(build=True, clean=True)
            self.assertEqual(client.ping()["package"], DEBUG_PACKAGE)

            snapshot = client.snapshot()
            tags = [node.get("testTag") for node in snapshot["nodes"]]
            self.assertIn("guildhall_home_screen", tags)

            png = client.screenshot()
            self.assertTrue(png.startswith(PNG_MAGIC), "screenshot is not a PNG")

            snap_with_png = client.snapshot(screenshot=True)
            encoded = snap_with_png.get("png_base64")
            self.assertIsInstance(encoded, str)
            decoded = base64.b64decode(encoded)
            self.assertTrue(decoded.startswith(PNG_MAGIC), "snapshot PNG is not a PNG")
            tags_with_png = [n.get("testTag") for n in snap_with_png["nodes"]]
            self.assertIn("guildhall_home_screen", tags_with_png)

            self.assertTrue(client.reset()["ok"])
            client.shutdown()
        finally:
            if client is not None:
                try:
                    client.close()
                except Exception:
                    pass
            service.stop()

    def test_concurrent_clients_while_readiness_connection_open(self):
        project_root = Path(__file__).resolve().parents[3]
        service = DriverService(project_root)
        readiness = None
        second = None
        try:
            readiness = service.start(build=True, clean=True)
            self.assertEqual(readiness.ping()["package"], DEBUG_PACKAGE)

            second = DriverClient(port=service.host_port, timeout=10.0)
            second.connect()
            self.assertTrue(second.ping()["ok"])
            snapshot = second.snapshot()
            tags = [node.get("testTag") for node in snapshot["nodes"]]
            self.assertIn("guildhall_home_screen", tags)

            # The original readiness connection stays usable alongside the new one.
            self.assertTrue(readiness.ping()["ok"])
            service.stop()
        finally:
            for client in (readiness, second):
                if client is not None:
                    try:
                        client.close()
                    except Exception:
                        pass
            service.stop()


if __name__ == "__main__":
    unittest.main()
