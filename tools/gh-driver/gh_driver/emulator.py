"""Emulator ownership guard and lifecycle for the disposable dow480 AVD."""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import time
from pathlib import Path
from typing import Any, Callable

from .adb import Adb, AdbError

_BOOT_POLL_INTERVAL_S = 2.0


class EmulatorInUseError(RuntimeError):
    """Raised when the target AVD or emulator port is owned by another process."""


def _list_processes() -> list[str]:
    """Return host process command lines (best effort)."""
    proc_root = Path("/proc")
    if proc_root.is_dir():
        lines = []
        for entry in proc_root.iterdir():
            if not entry.name.isdigit():
                continue
            try:
                raw = (entry / "cmdline").read_bytes()
            except OSError:
                continue
            line = raw.replace(b"\x00", b" ").decode("utf-8", errors="replace").strip()
            if line:
                lines.append(line)
        return lines
    result = subprocess.run(
        ["ps", "-eo", "args="], capture_output=True, text=True, check=False
    )
    return [line.strip() for line in result.stdout.splitlines() if line.strip()]


def _pid_alive(pid: int) -> bool:
    if pid <= 0:
        return False
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return False
    except PermissionError:
        return True
    return True


class EmulatorManager:
    def __init__(
        self,
        adb: Adb,
        avd: str = "dow480",
        serial: str = "emulator-5554",
        avd_home: Path = Path.home() / ".android" / "avd",
        lock_path: Path = Path("/tmp/guildhall-driver-dow480.json"),
        *,
        list_processes: Callable[[], list[str]] = _list_processes,
        popen: Callable[..., Any] = subprocess.Popen,
        sleep: Callable[[float], None] = time.sleep,
        boot_timeout_s: float = 180.0,
    ) -> None:
        self.adb = adb
        self.avd = avd
        self.serial = serial
        self.avd_home = Path(avd_home)
        self.lock_path = Path(lock_path)
        self._list_processes = list_processes
        self._popen = popen
        self._sleep = sleep
        self._boot_timeout_s = boot_timeout_s
        self._proc: Any | None = None

    def _read_lock(self) -> dict | None:
        try:
            data = json.loads(self.lock_path.read_text())
        except (OSError, ValueError):
            return None
        return data if isinstance(data, dict) else None

    def _write_lock(self) -> None:
        self.lock_path.parent.mkdir(parents=True, exist_ok=True)
        self.lock_path.write_text(
            json.dumps({"pid": os.getpid(), "serial": self.serial})
        )

    def is_owned(self) -> bool:
        lock = self._read_lock()
        if lock is None:
            return False
        pid = lock.get("pid")
        if not isinstance(pid, int) or isinstance(pid, bool):
            return False
        if pid != os.getpid():
            return False
        return _pid_alive(pid)

    def _process_uses_avd(self, line: str) -> bool:
        tokens = line.split()
        if not tokens:
            return False
        executable = os.path.basename(tokens[0]).lower()
        if "emulator" not in executable and "qemu-system" not in executable:
            return False
        return self.avd.lower() in line.lower()

    def _emulator_binary(self) -> str:
        adb_path = getattr(self.adb, "adb_path", "")
        if adb_path:
            candidate = (
                Path(adb_path).resolve().parent.parent / "emulator" / "emulator"
            )
            if candidate.exists():
                return str(candidate)
        return shutil.which("emulator") or "emulator"

    def ensure_running(self) -> None:
        if self.is_owned():
            return

        lock = self._read_lock()
        if lock is not None:
            pid = lock.get("pid")
            if (
                isinstance(pid, int)
                and not isinstance(pid, bool)
                and pid != os.getpid()
                and _pid_alive(pid)
            ):
                raise EmulatorInUseError(
                    f"AVD {self.avd!r} lock {self.lock_path} is held by live pid {pid}"
                )

        for line in self._list_processes():
            if self._process_uses_avd(line):
                raise EmulatorInUseError(
                    f"AVD {self.avd!r} is already running in another process: {line}"
                )

        if lock is not None:
            try:
                self.lock_path.unlink()
            except FileNotFoundError:
                pass

        for device_serial, _state in self.adb.devices():
            if device_serial == self.serial:
                raise EmulatorInUseError(
                    f"device {self.serial!r} is already attached and not owned by this driver"
                )

        self._start()

    def _start(self) -> None:
        cmd = [
            self._emulator_binary(),
            "-avd",
            self.avd,
            "-gpu",
            "lavapipe",
            "-no-snapshot-save",
        ]
        env = os.environ.copy()
        env["ANDROID_AVD_HOME"] = str(self.avd_home)
        proc = self._popen(
            cmd,
            env=env,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        self._proc = proc
        try:
            self._wait_for_boot()
        except BaseException:
            self._proc = None
            self._terminate(proc)
            raise
        self._write_lock()

    def _wait_for_boot(self) -> None:
        waited = 0.0
        while True:
            try:
                if self.adb.shell("getprop", "sys.boot_completed").strip() == "1":
                    return
            except AdbError:
                pass
            if waited >= self._boot_timeout_s:
                raise TimeoutError(
                    f"emulator {self.avd!r} did not finish booting within "
                    f"{self._boot_timeout_s}s"
                )
            self._sleep(_BOOT_POLL_INTERVAL_S)
            waited += _BOOT_POLL_INTERVAL_S

    @staticmethod
    def _terminate(proc: Any) -> None:
        proc.terminate()
        try:
            proc.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proc.kill()

    def stop(self) -> None:
        proc = self._proc
        self._proc = None
        if proc is not None:
            self._terminate(proc)
            self._wait_for_shutdown()
        if self.is_owned():
            try:
                self.lock_path.unlink()
            except FileNotFoundError:
                pass

    def _wait_for_shutdown(self, timeout_s: float = 10.0) -> None:
        deadline = time.monotonic() + timeout_s
        while time.monotonic() < deadline:
            attached = any(
                serial == self.serial for serial, _state in self.adb.devices()
            )
            running = any(
                self._process_uses_avd(line) for line in self._list_processes()
            )
            if not attached and not running:
                return
            self._sleep(0.25)
