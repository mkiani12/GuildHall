import io
import subprocess
import tempfile
import unittest
from pathlib import Path

from gh_driver.adb import AdbError
from gh_driver.client import DriverError
from gh_driver.service import (
    DEBUG_PACKAGE,
    TEST_CLASS,
    TEST_RUNNER,
    DriverService,
)


class FakeAdb:
    adb_path = "/fake/adb"
    serial = "emulator-5554"

    def __init__(self, recorder, debuggable=True):
        self.recorder = recorder
        self.debuggable = debuggable

    def install(self, apk_path):
        self.recorder.append(("install", str(apk_path)))

    def package_debuggable(self, package):
        self.recorder.append(("package_debuggable", package))
        return self.debuggable

    def forward(self, local_port, remote_port):
        self.recorder.append(("forward", local_port, remote_port))

    def shell(self, *args):
        self.recorder.append(("shell",) + args)
        return ""


class FakeEmulator:
    def __init__(self, adb, recorder, avd="dow480", initially_owned=False, becomes_owned=True):
        self.adb = adb
        self.avd = avd
        self.serial = "emulator-5554"
        self.recorder = recorder
        self._owned = initially_owned
        self._becomes_owned = becomes_owned

    def is_owned(self):
        return self._owned

    def ensure_running(self):
        self.recorder.append(("ensure_running",))
        if self._becomes_owned:
            self._owned = True

    def stop(self):
        self.recorder.append(("emulator_stop",))
        self._owned = False


class FakeProc:
    def __init__(self, stdout="", wait_exits=False):
        self.stdout = io.StringIO(stdout)
        self.stderr = None
        self._exited = wait_exits
        self._wait_calls = 0
        self.waits = []
        self.terminated = False
        self.killed = False

    def wait(self, timeout=None):
        self.waits.append(timeout)
        self._wait_calls += 1
        if self._exited or self._wait_calls > 1:
            self._exited = True
            return 0
        raise subprocess.TimeoutExpired("am instrument", timeout)

    def terminate(self):
        self.terminated = True
        self._exited = True

    def kill(self):
        self.killed = True
        self._exited = True

    def poll(self):
        return 0 if self._exited else None


class FakePopen:
    def __init__(self, recorder, proc=None):
        self.recorder = recorder
        self.proc = proc or FakeProc()
        self.calls = []

    def __call__(self, cmd, **kwargs):
        self.calls.append((cmd, kwargs))
        self.recorder.append(("popen", list(cmd)))
        return self.proc


class FakeRunner:
    def __init__(self, recorder):
        self.recorder = recorder
        self.calls = []

    def __call__(self, cmd, **kwargs):
        self.calls.append((cmd, kwargs))
        self.recorder.append(("build", list(cmd)))


class FakeClient:
    def __init__(self, state):
        self.state = state
        self.connected = False
        self.closed = False
        self.shutdown_called = False

    def connect(self):
        self.connected = True
        self.closed = False
        self.state["events"].append("connect")

    def close(self):
        self.closed = True
        self.state["events"].append("close")

    def ping(self):
        self.state["events"].append("ping")
        self.state["pings"] += 1
        if self.state["pings"] <= self.state["fail_pings"]:
            raise DriverError("transport", "not ready")
        return {"ok": True, "package": DEBUG_PACKAGE, "version": 1}

    def shutdown(self):
        self.shutdown_called = True
        self.state["events"].append("shutdown")


class ClientFactory:
    def __init__(self, fail_pings=0):
        self.state = {"events": [], "pings": 0, "fail_pings": fail_pings}
        self.created = []
        self.calls = []

    def __call__(self, **kwargs):
        self.calls.append(kwargs)
        client = FakeClient(self.state)
        self.created.append(client)
        self.state["events"].append("client")
        return client


class DriverServiceTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.project_root = Path(self._tmp.name)
        self.recorder = []
        self.adb = FakeAdb(self.recorder)
        self.emulator = FakeEmulator(self.adb, self.recorder)
        self.runner = FakeRunner(self.recorder)
        self.popen = FakePopen(self.recorder)
        self.factory = ClientFactory()
        self.sleep_calls = []

    def _service(self, *, emulator=None, **kwargs):
        service = DriverService(
            self.project_root,
            adb=self.adb,
            emulator=emulator or self.emulator,
            build_runner=self.runner,
            popen=self.popen,
            client_factory=self.factory,
            sleep=self.sleep_calls.append,
        )
        for key, value in kwargs.items():
            setattr(service, key, value)
        return service

    def test_build_invokes_gradle_in_project_root(self):
        service = self._service()
        service.build()
        self.assertEqual(len(self.runner.calls), 1)
        cmd, kwargs = self.runner.calls[0]
        self.assertEqual(
            cmd,
            ["./gradlew", ":app:assembleDebug", ":app:assembleDebugAndroidTest"],
        )
        self.assertEqual(Path(kwargs["cwd"]), self.project_root)
        self.assertTrue(kwargs.get("check", True))

    def test_start_full_lifecycle(self):
        service = self._service()
        client = service.start(build=True, clean=True)

        self.assertIs(client, self.factory.created[-1])
        self.assertTrue(client.connected)
        self.assertEqual(client.ping()["package"], DEBUG_PACKAGE)

        self.assertEqual(len(self.runner.calls), 1)
        self.assertIn(("install", str(self.project_root / "app/build/outputs/apk/debug/app-debug.apk")), self.recorder)
        self.assertIn(("install", str(self.project_root / "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk")), self.recorder)
        self.assertIn(("shell", "pm", "clear", DEBUG_PACKAGE), self.recorder)
        self.assertIn(("forward", 47653, 47653), self.recorder)

        # build happens before install, emulator starts before install/forward/popen.
        names = [entry[0] for entry in self.recorder]
        self.assertLess(names.index("build"), names.index("install"))
        self.assertLess(names.index("ensure_running"), names.index("install"))
        self.assertLess(names.index("install"), names.index("popen"))
        self.assertLess(names.index("forward"), names.index("popen"))
        self.assertLess(names.index("shell"), names.index("popen"))

        cmd, _kwargs = self.popen.calls[0]
        self.assertEqual(
            cmd,
            [
                "/fake/adb",
                "-s",
                "emulator-5554",
                "shell",
                "am",
                "instrument",
                "-w",
                "-e",
                "class",
                TEST_CLASS,
                TEST_RUNNER,
            ],
        )
        self.assertEqual(self.factory.calls[0], {"host": "127.0.0.1", "port": 47653})

    def test_start_forwards_with_tcp_specs_when_adb_requires_them(self):
        recorder = []

        class TcpAdb(FakeAdb):
            def forward(self, local_port, remote_port):
                raise AdbError("unknown socket specification")

            def _run(self, *args, use_serial=True):
                recorder.append(("raw",) + args)

        adb = TcpAdb(recorder)
        emulator = FakeEmulator(adb, recorder)
        service = DriverService(
            self.project_root,
            adb=adb,
            emulator=emulator,
            build_runner=FakeRunner(recorder),
            popen=FakePopen(recorder),
            client_factory=ClientFactory(),
            sleep=lambda _s: None,
        )
        service.start()
        self.assertIn(("raw", "forward", "tcp:47653", "tcp:47653"), recorder)

    def test_start_refuses_non_debuggable_package(self):
        recorder = []
        adb = FakeAdb(recorder, debuggable=False)
        emulator = FakeEmulator(adb, recorder)
        popen = FakePopen(recorder)
        service = DriverService(
            self.project_root,
            adb=adb,
            emulator=emulator,
            build_runner=FakeRunner(recorder),
            popen=popen,
            client_factory=ClientFactory(),
            sleep=lambda _s: None,
        )
        with self.assertRaises(RuntimeError):
            service.start(clean=True)
        self.assertIn(("package_debuggable", DEBUG_PACKAGE), recorder)
        self.assertFalse(any(entry[0] == "popen" for entry in recorder))
        self.assertFalse(any(entry[0] == "forward" for entry in recorder))
        self.assertFalse(any(entry[0] == "shell" for entry in recorder))
        self.assertEqual(popen.calls, [])

    def test_start_without_build_or_clean_skips_gradle_and_pm_clear(self):
        service = self._service()
        service.start()
        self.assertEqual(self.runner.calls, [])
        self.assertFalse(any(entry[0] == "shell" for entry in self.recorder))
        self.assertTrue(any(entry[0] == "install" for entry in self.recorder))
        self.assertTrue(any(entry[0] == "forward" for entry in self.recorder))

    def test_start_clean_only_for_owned_dow480(self):
        for avd, becomes_owned, expect_clear in (
            ("other", True, False),
            ("dow480", False, False),
            ("dow480", True, True),
        ):
            with self.subTest(avd=avd, becomes_owned=becomes_owned):
                recorder = []
                adb = FakeAdb(recorder)
                emulator = FakeEmulator(
                    adb, recorder, avd=avd, becomes_owned=becomes_owned
                )
                factory = ClientFactory()
                service = DriverService(
                    self.project_root,
                    adb=adb,
                    emulator=emulator,
                    build_runner=FakeRunner(recorder),
                    popen=FakePopen(recorder),
                    client_factory=factory,
                    sleep=lambda _s: None,
                )
                service.start(clean=True)
                cleared = ("shell", "pm", "clear", DEBUG_PACKAGE) in recorder
                self.assertEqual(cleared, expect_clear)
                service.stop()

    def test_start_uses_custom_ports(self):
        service = DriverService(
            self.project_root,
            adb=self.adb,
            emulator=self.emulator,
            host_port=12345,
            remote_port=23456,
            build_runner=self.runner,
            popen=self.popen,
            client_factory=self.factory,
            sleep=self.sleep_calls.append,
        )
        service.start()
        self.assertIn(("forward", 12345, 23456), self.recorder)
        self.assertEqual(self.factory.calls[0], {"host": "127.0.0.1", "port": 12345})

    def test_start_polls_ping_until_success(self):
        self.factory = ClientFactory(fail_pings=2)
        service = self._service()
        client = service.start()
        self.assertEqual(self.factory.state["pings"], 3)
        self.assertEqual(len(self.sleep_calls), 2)
        self.assertIsInstance(client, FakeClient)
        self.assertEqual(len(self.factory.created), 1)
        self.assertFalse(client.closed)

    def test_start_raises_when_instrumentation_exits_early(self):
        class ExitedProc(FakeProc):
            def poll(self):
                return 1

        recorder = []
        adb = FakeAdb(recorder)
        emulator = FakeEmulator(adb, recorder)
        popen = FakePopen(recorder, proc=ExitedProc())
        factory = ClientFactory(fail_pings=10**9)
        service = DriverService(
            self.project_root,
            adb=adb,
            emulator=emulator,
            build_runner=FakeRunner(recorder),
            popen=popen,
            client_factory=factory,
            sleep=lambda _s: None,
        )
        with self.assertRaises(RuntimeError) as raised:
            service.start()
        self.assertIn("exited early with code 1", str(raised.exception))
        self.assertEqual(factory.state["pings"], 1)
        self.assertTrue(popen.proc.terminated)

    def test_start_raises_on_ping_timeout(self):
        self.factory = ClientFactory(fail_pings=10**9)
        now = [0.0]
        service = DriverService(
            self.project_root,
            adb=self.adb,
            emulator=self.emulator,
            build_runner=self.runner,
            popen=self.popen,
            client_factory=self.factory,
            clock=lambda: now[0],
            sleep=lambda seconds: now.__setitem__(0, now[0] + seconds),
            start_timeout_s=1.0,
            poll_interval_s=0.25,
        )
        with self.assertRaises(TimeoutError):
            service.start()
        self.assertGreater(self.factory.state["pings"], 1)
        self.assertTrue(self.popen.proc.terminated)

    def test_stop_sends_shutdown_terminates_process_and_stops_emulator(self):
        service = self._service()
        client = service.start()
        service.stop()

        self.assertTrue(client.shutdown_called)
        self.assertTrue(client.closed)
        self.assertTrue(self.popen.proc.terminated)
        self.assertIn(("emulator_stop",), self.recorder)

    def test_stop_does_not_stop_emulator_not_started_by_service(self):
        recorder = []
        adb = FakeAdb(recorder)
        emulator = FakeEmulator(adb, recorder, initially_owned=True)
        service = DriverService(
            self.project_root,
            adb=adb,
            emulator=emulator,
            build_runner=FakeRunner(recorder),
            popen=FakePopen(recorder),
            client_factory=ClientFactory(),
            sleep=lambda _s: None,
        )
        service.start()
        service.stop()
        self.assertNotIn(("emulator_stop",), recorder)

    def test_stop_without_start_is_noop(self):
        service = self._service()
        service.stop()
        self.assertNotIn(("emulator_stop",), self.recorder)
        self.assertFalse(any(entry[0] == "popen" for entry in self.recorder))

    def test_stop_completes_cleanup_when_proc_wait_is_interrupted(self):
        class InterruptOnceProc(FakeProc):
            def __init__(self):
                super().__init__()
                self._interrupted = False

            def wait(self, timeout=None):
                self.waits.append(timeout)
                if not self._interrupted:
                    self._interrupted = True
                    raise KeyboardInterrupt()
                self._exited = True
                return 0

        proc = InterruptOnceProc()
        self.popen.proc = proc
        service = self._service()
        service.start()
        service.stop()
        self.assertTrue(proc.terminated)
        self.assertIn(("emulator_stop",), self.recorder)

    def test_stop_completes_cleanup_when_client_shutdown_is_interrupted(self):
        service = self._service()
        service.start()

        def interrupted_shutdown():
            raise KeyboardInterrupt()

        service._client.shutdown = interrupted_shutdown
        service.stop()
        self.assertIn(("emulator_stop",), self.recorder)
        self.assertTrue(self.popen.proc.terminated)


if __name__ == "__main__":
    unittest.main()
