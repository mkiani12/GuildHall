"""Client for the on-device GuildHall agent driver server (newline-delimited JSON)."""

from __future__ import annotations

import base64
import binascii
import json
import socket
from typing import Any


class DriverError(RuntimeError):
    """Raised when the driver server returns an error or the transport fails."""

    def __init__(self, code: str, message: str) -> None:
        super().__init__(message)
        self.code = code


class DriverClient:
    def __init__(
        self,
        host: str = "127.0.0.1",
        port: int = 47653,
        timeout: float = 30.0,
    ) -> None:
        self.host = host
        self.port = port
        self.timeout = timeout
        self._sock: socket.socket | None = None
        self._file: Any = None

    def connect(self) -> None:
        if self._sock is not None:
            self.close()
        try:
            sock = socket.create_connection((self.host, self.port), timeout=self.timeout)
        except OSError as exc:
            raise DriverError(
                "transport", f"failed to connect to {self.host}:{self.port}: {exc}"
            ) from exc
        sock.settimeout(self.timeout)
        self._sock = sock
        self._file = sock.makefile("rwb")

    def close(self) -> None:
        file, sock = self._file, self._sock
        self._file = None
        self._sock = None
        if file is not None:
            try:
                file.close()
            except OSError:
                pass
        if sock is not None:
            try:
                sock.close()
            except OSError:
                pass

    def request(self, cmd: str, **params: Any) -> dict[str, Any]:
        if self._file is None:
            raise DriverError("transport", "not connected")
        payload = {"cmd": cmd, **params}
        line = json.dumps(payload, ensure_ascii=False).encode("utf-8") + b"\n"
        try:
            self._file.write(line)
            self._file.flush()
            raw = self._file.readline()
        except (OSError, ValueError) as exc:
            raise DriverError("transport", f"{cmd}: {exc}") from exc
        if not raw:
            raise DriverError("transport", f"{cmd}: connection closed by server")
        try:
            reply = json.loads(raw.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise DriverError("transport", f"{cmd}: invalid JSON reply: {exc}") from exc
        if not isinstance(reply, dict) or "ok" not in reply:
            raise DriverError("transport", f"{cmd}: malformed reply")
        if not reply["ok"]:
            error = reply.get("error")
            if isinstance(error, dict):
                code = str(error.get("code") or "error")
                message = str(error.get("message") or code)
            else:
                code = "error"
                message = str(error or "unknown error")
            raise DriverError(code, message)
        return reply

    def ping(self) -> dict[str, Any]:
        return self.request("ping")

    def snapshot(self, screenshot: bool = False) -> dict[str, Any]:
        return self.request("snapshot", screenshot=screenshot)

    def act(self, action: dict[str, Any]) -> dict[str, Any]:
        return self.request("act", **action)

    def state(self) -> dict[str, Any]:
        return self.request("state")

    def screenshot(self) -> bytes:
        reply = self.request("screenshot")
        encoded = reply.get("png_base64")
        if not isinstance(encoded, str):
            raise DriverError("transport", "screenshot: missing png_base64")
        try:
            return base64.b64decode("".join(encoded.split()), validate=True)
        except (binascii.Error, ValueError) as exc:
            raise DriverError("transport", f"screenshot: invalid png_base64: {exc}") from exc

    def reset(self) -> dict[str, Any]:
        return self.request("reset")

    def shutdown(self) -> None:
        self.request("shutdown")
