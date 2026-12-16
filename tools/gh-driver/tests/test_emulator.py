import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

from gh_driver.emulator import EmulatorInUseError, EmulatorManager


class FakeAdb:
    def __init__(self, devices=None, boot_outputs=None):
        self._devices = list(devices or [])
        self.boot_outputs = list(boot_outputs or ["1"])
        self.shell_calls = []

    def devices(self):
        return list(self._devices)

    def shell(self, *args):
        self.shell_calls.append(args)
        if args == ("getprop", "sys.boot_completed"):
            if len(self.boot_outputs) > 1:
                return self.boot_outputs.pop(0)
            return self.boot_outputs[0]
        return ""


class FakeProc:
    def __init__(self, pid=4242):
        self.pid = pid
        self.terminated = False
        self.killed = False
        self.waits = []

    def terminate(self):
        self.terminated = True

    def wait(self, timeout=None):
        self.waits.append(timeout)
        return 0

    def kill(self):
        self.killed = True


class FakePopen:
    def __init__(self, proc=None):
        self.calls = []
        self.kwargs = []
        self.proc = proc or FakeProc()

    def __call__(self, cmd, **kwargs):
        self.calls.append(list(cmd))
        self.kwargs.append(kwargs)
        return self.proc


class FakeSleep:
    def __init__(self):
        self.calls = []

    def __call__(self, seconds):
        self.calls.append(seconds)


def dead_pid() -> int:
    proc = subprocess.Popen(["true"])
    proc.wait()
    return proc.pid


class EmulatorManagerTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp = Path(self._tmp.name)
        self.lock_path = self.tmp / "lock.json"
        self.avd_home = self.tmp / "avd"

    def tearDown(self):
        self._tmp.cleanup()

    def make_manager(self, adb=None, processes=None, popen=None, sleep=None, **kwargs):
        self.adb = adb or FakeAdb()
        self.popen = popen or FakePopen()
        self.sleep = sleep or FakeSleep()
        self.processes = list(processes or [])
        return EmulatorManager(
            self.adb,
            avd_home=self.avd_home,
            lock_path=self.lock_path,
            list_processes=lambda: list(self.processes),
            popen=self.popen,
            sleep=self.sleep,
            **kwargs,
        )

    def write_lock(self, pid):
        self.lock_path.parent.mkdir(parents=True, exist_ok=True)
        self.lock_path.write_text(
            json.dumps({"pid": pid, "serial": "emulator-5554"})
        )

    def test_refuses_when_dow480_emulator_process_runs_without_lock(self):
        for line in (
            "/data/android-sdk/sdk/emulator/emulator -avd dow480 -no-snapshot-save",
            "qemu-system-x86_64 -avd dow480 -no-snapshot-save",
        ):
            with self.subTest(line=line):
                manager = self.make_manager(processes=[line])
                with self.assertRaises(EmulatorInUseError):
                    manager.ensure_running()
                self.assertEqual(self.popen.calls, [])
                self.assertFalse(self.lock_path.exists())

    def test_refuses_when_dow480_process_runs_and_lock_belongs_to_another_live_pid(self):
        self.write_lock(os.getppid())
        manager = self.make_manager(
            processes=["emulator -avd dow480"],
        )
        with self.assertRaises(EmulatorInUseError):
            manager.ensure_running()
        self.assertEqual(self.popen.calls, [])
        self.assertEqual(
            json.loads(self.lock_path.read_text())["pid"], os.getppid()
        )

    def test_refuses_when_device_attached_and_lock_not_owned(self):
        manager = self.make_manager(
            adb=FakeAdb(devices=[("emulator-5554", "device")]),
        )
        with self.assertRaises(EmulatorInUseError):
            manager.ensure_running()
        self.assertEqual(self.popen.calls, [])

    def test_refuses_when_device_attached_and_lock_belongs_to_other_live_pid(self):
        self.write_lock(os.getppid())
        manager = self.make_manager(
            adb=FakeAdb(devices=[("emulator-5554", "device")]),
        )
        with self.assertRaises(EmulatorInUseError):
            manager.ensure_running()
        self.assertEqual(self.popen.calls, [])

    def test_ignores_emulator_processes_for_other_avds(self):
        manager = self.make_manager(
            processes=["/data/android-sdk/sdk/emulator/emulator -avd other_avd"],
        )
        manager.ensure_running()
        self.assertEqual(len(self.popen.calls), 1)

    def test_removes_stale_lock_starts_emulator_and_polls_boot(self):
        self.write_lock(dead_pid())
        adb = FakeAdb(boot_outputs=["", "0", "1"])
        manager = self.make_manager(adb=adb, popen=FakePopen(FakeProc(pid=4242)))

        manager.ensure_running()

        self.assertEqual(len(self.popen.calls), 1)
        cmd = self.popen.calls[0]
        self.assertIn("-avd", cmd)
        self.assertEqual(cmd[cmd.index("-avd") + 1], "dow480")
        self.assertIn("-no-snapshot-save", cmd)
        boot_calls = [
            call
            for call in adb.shell_calls
            if call == ("getprop", "sys.boot_completed")
        ]
        self.assertEqual(len(boot_calls), 3)
        self.assertEqual(
            json.loads(self.lock_path.read_text()),
            {"pid": os.getpid(), "serial": "emulator-5554"},
        )
        self.assertTrue(manager.is_owned())

    def test_uses_configured_avd_home_for_emulator(self):
        manager = self.make_manager()
        manager.ensure_running()
        env = self.popen.kwargs[0].get("env", {})
        self.assertEqual(env.get("ANDROID_AVD_HOME"), str(self.avd_home))

    def test_is_owned_false_without_lock_or_with_other_pid(self):
        manager = self.make_manager()
        self.assertFalse(manager.is_owned())
        self.write_lock(os.getppid())
        self.assertFalse(manager.is_owned())

    def test_stop_terminates_started_process_and_removes_lock(self):
        proc = FakeProc(pid=4242)
        manager = self.make_manager(popen=FakePopen(proc))
        manager.ensure_running()
        self.assertTrue(manager.is_owned())

        manager.stop()

        self.assertTrue(proc.terminated)
        self.assertFalse(self.lock_path.exists())
        self.assertFalse(manager.is_owned())

    def test_stop_without_started_process_does_not_kill_or_remove_foreign_lock(self):
        self.write_lock(os.getppid())
        manager = self.make_manager()
        self.assertFalse(manager.is_owned())

        manager.stop()

        self.assertEqual(self.popen.calls, [])
        self.assertTrue(self.lock_path.exists())
        self.assertEqual(
            json.loads(self.lock_path.read_text())["pid"], os.getppid()
        )

    def test_stop_without_lock_is_noop(self):
        manager = self.make_manager()
        manager.stop()
        self.assertEqual(self.popen.calls, [])
        self.assertFalse(self.lock_path.exists())


    def test_ignores_non_emulator_process_that_mentions_avd(self):
        manager = self.make_manager(
            processes=["/usr/bin/zsh -c echo emulator dow480"],
        )
        manager.ensure_running()
        self.assertEqual(len(self.popen.calls), 1)

    def test_start_uses_lavapipe_gpu_mode(self):
        manager = self.make_manager()
        manager.ensure_running()
        cmd = self.popen.calls[0]
        self.assertIn("-gpu", cmd)
        self.assertEqual(cmd[cmd.index("-gpu") + 1], "lavapipe")

    def test_stop_waits_for_device_and_process_shutdown(self):
        class SeqAdb(FakeAdb):
            def __init__(self):
                super().__init__()
                self.device_calls = 0

            def devices(self):
                self.device_calls += 1
                if self.device_calls <= 1:
                    return []
                if self.device_calls <= 3:
                    return [("emulator-5554", "offline")]
                return []

        proc_calls = {"n": 0}

        def list_proc():
            proc_calls["n"] += 1
            if proc_calls["n"] == 1:
                return []
            if proc_calls["n"] <= 3:
                return ["qemu-system-x86_64 -avd dow480"]
            return []

        manager = EmulatorManager(
            SeqAdb(),
            avd_home=self.avd_home,
            lock_path=self.lock_path,
            list_processes=list_proc,
            popen=FakePopen(FakeProc(pid=4242)),
            sleep=FakeSleep(),
        )
        manager.ensure_running()
        self.assertTrue(manager.is_owned())

        manager.stop()

        self.assertEqual(len(manager._sleep.calls), 2)
        self.assertFalse(self.lock_path.exists())
        self.assertFalse(manager.is_owned())


if __name__ == "__main__":
    unittest.main()
