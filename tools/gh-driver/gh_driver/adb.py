"""Thin wrapper around the host `adb` binary."""

from __future__ import annotations

import re
import subprocess
from typing import Callable

DEFAULT_ADB_PATH = "/data/android-sdk/sdk/platform-tools/adb"

_SECRET_PATTERN = re.compile(
    r"(?i)\b([A-Z0-9_]*(?:KEY|TOKEN|SECRET|PASSWORD)[A-Z0-9_]*)\s*[=:]\s*\S+"
)
_MAX_ERROR_DETAIL = 500


class AdbError(RuntimeError):
    """Raised when an `adb` command exits with a non-zero status."""


def _sanitize(text: str) -> str:
    redacted = _SECRET_PATTERN.sub(r"\1=<redacted>", text.strip())
    if len(redacted) > _MAX_ERROR_DETAIL:
        redacted = redacted[:_MAX_ERROR_DETAIL] + "..."
    return redacted


class Adb:
    def __init__(
        self,
        adb_path: str = DEFAULT_ADB_PATH,
        serial: str | None = None,
        runner: Callable[..., subprocess.CompletedProcess] = subprocess.run,
    ) -> None:
        self.adb_path = adb_path
        self.serial = serial
        self._runner = runner

    def _command(self, *args: str) -> list[str]:
        cmd = [self.adb_path]
        if self.serial:
            cmd.extend(["-s", self.serial])
        cmd.extend(args)
        return cmd

    def _run(self, *args: str, use_serial: bool = True) -> subprocess.CompletedProcess:
        cmd = self._command(*args) if use_serial else [self.adb_path, *args]
        result = self._runner(cmd, capture_output=True, text=True, check=False)
        if result.returncode != 0:
            detail = _sanitize(result.stderr or result.stdout or "")
            raise AdbError(
                f"adb {' '.join(args)} failed (exit {result.returncode}): {detail}"
            )
        return result

    def devices(self) -> list[tuple[str, str]]:
        result = self._run("devices", use_serial=False)
        devices: list[tuple[str, str]] = []
        for line in result.stdout.splitlines():
            line = line.strip()
            if not line or line.startswith("List of devices attached"):
                continue
            parts = line.split()
            if len(parts) >= 2:
                devices.append((parts[0], parts[1]))
        return devices

    def forward(self, local_port: int, remote_port: int) -> None:
        self._run("forward", str(local_port), str(remote_port))

    def install(self, apk_path: str) -> None:
        self._run("install", "-r", apk_path)

    def shell(self, *args: str) -> str:
        return self._run("shell", *args).stdout.strip()

    def package_debuggable(self, package: str) -> bool:
        try:
            output = self.shell("dumpsys", "package", package)
        except AdbError:
            return False
        return "DEBUGGABLE" in output
