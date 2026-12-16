"""Host-side lifecycle for the Android instrumentation driver service."""

from __future__ import annotations

import subprocess
import threading
import time
from collections import deque
from pathlib import Path
from typing import Any, Callable

from .adb import Adb, AdbError
from .client import DriverClient, DriverError
from .emulator import EmulatorManager

DEBUG_PACKAGE = "com.aistudio.applet.augdtl.debug"
TEST_RUNNER = "com.aistudio.applet.augdtl.debug.test/androidx.test.runner.AndroidJUnitRunner"
TEST_CLASS = "com.example.driver.AgentDriverServerTest"

_DEFAULT_AVD = "dow480"
_EMULATOR_SERIAL = "emulator-5554"
_DEBUG_APK = "app/build/outputs/apk/debug/app-debug.apk"
_TEST_APK = "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"


class DriverService:
    def __init__(
        self,
        project_root: Path,
        adb: Adb | None = None,
        emulator: EmulatorManager | None = None,
        host_port: int = 47653,
        remote_port: int = 47653,
        avd: str = _DEFAULT_AVD,
        *,
        build_runner: Callable[..., Any] | None = None,
        popen: Callable[..., Any] | None = None,
        client_factory: Callable[..., Any] | None = None,
        sleep: Callable[[float], None] | None = None,
        clock: Callable[[], float] | None = None,
        start_timeout_s: float = 120.0,
        poll_interval_s: float = 0.5,
        stop_timeout_s: float = 5.0,
    ) -> None:
        self.project_root = Path(project_root)
        if adb is None:
            serial = getattr(emulator, "serial", None) if emulator is not None else None
            adb = Adb(serial=serial or _EMULATOR_SERIAL)
        self.adb = adb
        if emulator is None:
            emulator = EmulatorManager(
                self.adb,
                avd=avd,
                serial=getattr(self.adb, "serial", None) or _EMULATOR_SERIAL,
            )
        self.emulator = emulator
        self.host_port = host_port
        self.remote_port = remote_port
        self.avd = avd

        self._build_runner = build_runner or subprocess.run
        self._popen = popen or subprocess.Popen
        self._client_factory = client_factory or DriverClient
        self._sleep = sleep or time.sleep
        self._clock = clock or time.monotonic
        self._start_timeout_s = start_timeout_s
        self._poll_interval_s = poll_interval_s
        self._stop_timeout_s = stop_timeout_s

        self._proc: Any | None = None
        self._client: Any | None = None
        self._started_emulator = False
        self._output: deque[str] = deque(maxlen=200)
        self._drain_thread: threading.Thread | None = None

    def build(self) -> None:
        cmd = [
            "./gradlew",
            ":app:assembleDebug",
            ":app:assembleDebugAndroidTest",
        ]
        self._build_runner(cmd, cwd=self.project_root, check=True)

    def install(self) -> None:
        self.adb.install(str(self.project_root / _DEBUG_APK))
        self.adb.install(str(self.project_root / _TEST_APK))

    def start(self, *, build: bool = False, clean: bool = False) -> DriverClient:
        if build:
            self.build()

        was_owned = self.emulator.is_owned()
        self.emulator.ensure_running()
        self._started_emulator = (not was_owned) and self.emulator.is_owned()

        try:
            self.install()
            if not self.adb.package_debuggable(DEBUG_PACKAGE):
                raise RuntimeError(
                    f"package {DEBUG_PACKAGE} is not debuggable; refusing to start driver"
                )
            if (
                clean
                and getattr(self.emulator, "avd", self.avd) == _DEFAULT_AVD
                and self.emulator.is_owned()
            ):
                self.adb.shell("pm", "clear", DEBUG_PACKAGE)
            self._forward()
            self._spawn()
            client = self._wait_ready()
        except BaseException:
            self.stop()
            raise

        self._client = client
        return client

    def _forward(self) -> None:
        try:
            self.adb.forward(self.host_port, self.remote_port)
        except AdbError as exc:
            if "socket specification" not in str(exc):
                raise
            # Newer adb versions require explicit `tcp:` specs.
            run = getattr(self.adb, "_run", None)
            if not callable(run):
                raise
            run(
                "forward",
                f"tcp:{self.host_port}",
                f"tcp:{self.remote_port}",
            )

    def _instrument_command(self) -> list[str]:
        cmd = [getattr(self.adb, "adb_path", "adb")]
        serial = getattr(self.adb, "serial", None)
        if serial:
            cmd.extend(["-s", serial])
        cmd.extend(
            [
                "shell",
                "am",
                "instrument",
                "-w",
                "-e",
                "class",
                TEST_CLASS,
                TEST_RUNNER,
            ]
        )
        return cmd

    def _spawn(self) -> None:
        cmd = self._instrument_command()
        proc = self._popen(
            cmd,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            bufsize=1,
        )
        self._proc = proc
        stream = getattr(proc, "stdout", None)
        if stream is not None:
            thread = threading.Thread(
                target=self._drain_output, args=(stream,), daemon=True
            )
            thread.start()
            self._drain_thread = thread

    def _drain_output(self, stream: Any) -> None:
        try:
            for line in stream:
                if line:
                    self._output.append(str(line).rstrip())
        except Exception:
            pass
        finally:
            try:
                stream.close()
            except Exception:
                pass

    def _wait_ready(self) -> Any:
        client = self._client_factory(host="127.0.0.1", port=self.host_port)
        deadline = self._clock() + self._start_timeout_s
        last_error: Exception | None = None
        while True:
            try:
                client.connect()
                client.ping()
                return client
            except DriverError as exc:
                last_error = exc
                try:
                    client.close()
                except Exception:
                    pass

            proc = self._proc
            poll = getattr(proc, "poll", None) if proc is not None else None
            if callable(poll):
                exit_code = poll()
                if isinstance(exit_code, int):
                    detail = "; ".join(self._output) or "no output"
                    raise RuntimeError(
                        f"am instrument exited early with code {exit_code}: {detail}"
                    ) from last_error

            if self._clock() >= deadline:
                raise TimeoutError(
                    f"driver did not become ready within "
                    f"{self._start_timeout_s}s: {last_error}"
                ) from last_error
            self._sleep(self._poll_interval_s)

    def _stop_process(self, proc: Any) -> None:
        try:
            proc.wait(timeout=self._stop_timeout_s)
            return
        except subprocess.TimeoutExpired:
            pass
        except BaseException:
            pass
        try:
            proc.terminate()
        except BaseException:
            pass
        try:
            proc.wait(timeout=self._stop_timeout_s)
            return
        except subprocess.TimeoutExpired:
            pass
        except BaseException:
            pass
        try:
            proc.kill()
        except BaseException:
            pass
        try:
            proc.wait(timeout=self._stop_timeout_s)
        except BaseException:
            pass

    def stop(self) -> None:
        try:
            client = self._client
            self._client = None
            if client is not None:
                try:
                    client.shutdown()
                except BaseException:
                    pass
                try:
                    client.close()
                except BaseException:
                    pass

            proc = self._proc
            self._proc = None
            try:
                if proc is not None:
                    self._stop_process(proc)
            finally:
                thread = self._drain_thread
                self._drain_thread = None
                if thread is not None:
                    try:
                        thread.join(timeout=1.0)
                    except BaseException:
                        pass
        finally:
            if self._started_emulator:
                self._started_emulator = False
                try:
                    self.emulator.stop()
                except BaseException:
                    pass
