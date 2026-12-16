import subprocess
import unittest

from gh_driver.adb import Adb, AdbError

ADB = "/data/android-sdk/sdk/platform-tools/adb"
SERIAL = "emulator-5554"
PACKAGE = "com.aistudio.applet.augdtl.debug"


def completed(cmd, returncode=0, stdout="", stderr=""):
    return subprocess.CompletedProcess(cmd, returncode, stdout=stdout, stderr=stderr)


class FakeRunner:
    def __init__(self, responses=None):
        self.calls = []
        self.kwargs = []
        self.responses = list(responses or [])

    def __call__(self, cmd, **kwargs):
        self.calls.append(list(cmd))
        self.kwargs.append(kwargs)
        if self.responses:
            return self.responses.pop(0)
        return completed(cmd)


class AdbTest(unittest.TestCase):
    def test_default_adb_path(self):
        self.assertEqual(Adb().adb_path, ADB)

    def test_devices_parses_attached_devices_and_ignores_header(self):
        runner = FakeRunner(
            [
                completed(
                    ["adb", "devices"],
                    stdout="List of devices attached\nemulator-5554\tdevice\n\n",
                )
            ]
        )
        adb = Adb(runner=runner)

        self.assertEqual(adb.devices(), [("emulator-5554", "device")])
        self.assertEqual(runner.calls, [[ADB, "devices"]])

    def test_devices_parses_multiple_devices_and_states(self):
        runner = FakeRunner(
            [
                completed(
                    ["adb", "devices"],
                    stdout=(
                        "List of devices attached\n"
                        "emulator-5554\tdevice\n"
                        "emulator-5556\toffline\n"
                    ),
                )
            ]
        )
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertEqual(
            adb.devices(),
            [("emulator-5554", "device"), ("emulator-5556", "offline")],
        )
        self.assertEqual(runner.calls, [[ADB, "devices"]])

    def test_shell_uses_serial_and_strips_output(self):
        runner = FakeRunner([completed(["adb"], stdout="  hello world \r\n")])
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertEqual(adb.shell("getprop", "sys.boot_completed"), "hello world")
        self.assertEqual(
            runner.calls,
            [[ADB, "-s", SERIAL, "shell", "getprop", "sys.boot_completed"]],
        )

    def test_shell_without_serial_omits_s_flag(self):
        runner = FakeRunner([completed(["adb"], stdout="ok\n")])
        adb = Adb(runner=runner)

        self.assertEqual(adb.shell("echo", "ok"), "ok")
        self.assertEqual(runner.calls, [[ADB, "shell", "echo", "ok"]])

    def test_package_debuggable_true_only_when_flag_present(self):
        runner = FakeRunner(
            [
                completed(
                    ["adb"],
                    stdout=(
                        "Package [com.aistudio.applet.augdtl.debug] (abc):\n"
                        "  pkgFlags=[ DEBUGGABLE HAS_CODE ]\n"
                    ),
                ),
                completed(
                    ["adb"],
                    stdout="Package [com.aistudio.applet.augdtl.debug] (abc):\n",
                ),
            ]
        )
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertTrue(adb.package_debuggable(PACKAGE))
        self.assertFalse(adb.package_debuggable(PACKAGE))
        self.assertEqual(
            runner.calls[0],
            [ADB, "-s", SERIAL, "shell", "dumpsys", "package", PACKAGE],
        )

    def test_package_debuggable_false_when_dumpsys_fails(self):
        runner = FakeRunner(
            [completed(["adb"], returncode=1, stderr="error: device offline")]
        )
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertFalse(adb.package_debuggable(PACKAGE))

    def test_forward_passes_ports(self):
        runner = FakeRunner()
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertIsNone(adb.forward(47653, 47653))
        self.assertEqual(
            runner.calls,
            [[ADB, "-s", SERIAL, "forward", "47653", "47653"]],
        )

    def test_install_uses_replace_flag(self):
        runner = FakeRunner([completed(["adb"], stdout="Success\n")])
        adb = Adb(serial=SERIAL, runner=runner)

        self.assertIsNone(adb.install("/tmp/app-debug.apk"))
        self.assertEqual(
            runner.calls,
            [[ADB, "-s", SERIAL, "install", "-r", "/tmp/app-debug.apk"]],
        )

    def test_nonzero_return_code_raises_adb_error(self):
        runner = FakeRunner(
            [
                completed(
                    ["adb"],
                    returncode=1,
                    stderr="error: no devices/emulators found\n",
                )
            ]
        )
        adb = Adb(serial=SERIAL, runner=runner)

        with self.assertRaises(AdbError) as ctx:
            adb.shell("getprop", "sys.boot_completed")
        message = str(ctx.exception)
        self.assertIn("no devices/emulators found", message)
        self.assertIn("1", message)

    def test_adb_error_redacts_secret_like_values(self):
        runner = FakeRunner(
            [
                completed(
                    ["adb"],
                    returncode=1,
                    stderr="failed with API_KEY=super-secret-value\n",
                )
            ]
        )
        adb = Adb(serial=SERIAL, runner=runner)

        with self.assertRaises(AdbError) as ctx:
            adb.devices()
        message = str(ctx.exception)
        self.assertNotIn("super-secret-value", message)
        self.assertIn("API_KEY=<redacted>", message)


if __name__ == "__main__":
    unittest.main()
