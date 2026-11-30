#!/usr/bin/env python3
"""Windows mouse bridge for Freelander Touchpad. No third-party packages required."""

from __future__ import annotations

import os
import shutil
import socket
import subprocess
import sys
import time
from pathlib import Path

PORT = 8766
HOST = "127.0.0.1"

# Win32 mouse_event flags
MOUSEEVENTF_MOVE = 0x0001
MOUSEEVENTF_LEFTDOWN = 0x0002
MOUSEEVENTF_LEFTUP = 0x0004
MOUSEEVENTF_RIGHTDOWN = 0x0008
MOUSEEVENTF_RIGHTUP = 0x0010
MOUSEEVENTF_MIDDLEDOWN = 0x0020
MOUSEEVENTF_MIDDLEUP = 0x0040
MOUSEEVENTF_WHEEL = 0x0800

KEYEVENTF_KEYUP = 0x0002
VK_CONTROL = 0x11
VK_MENU = 0x12
VK_SHIFT = 0x10
VK_LEFT = 0x25
VK_RIGHT = 0x27
VK_TAB = 0x09

BUTTON_FLAGS = {
    1: (MOUSEEVENTF_LEFTDOWN, MOUSEEVENTF_LEFTUP),
    2: (MOUSEEVENTF_RIGHTDOWN, MOUSEEVENTF_RIGHTUP),
    3: (MOUSEEVENTF_MIDDLEDOWN, MOUSEEVENTF_MIDDLEUP),
}


def find_adb() -> str | None:
    """Find adb on PATH, via ADB environment variable, or beside this script."""
    candidates = [
        os.environ.get("ADB"),
        shutil.which("adb"),
        str(Path(__file__).resolve().parent / "platform-tools" / "adb.exe"),
        str(Path(__file__).resolve().parent / "adb.exe"),
        r"C:\platform-tools\platform-tools\adb.exe",
        r"C:\platform-tools\adb.exe",
        str(Path(os.environ.get("LOCALAPPDATA", "")) / "Android" / "Sdk" / "platform-tools" / "adb.exe"),
    ]
    for candidate in candidates:
        if candidate and Path(candidate).is_file():
            return str(Path(candidate).resolve())
    return None


def run_adb(adb: str, *args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [adb, *args],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        check=check,
        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0),
    )


def prepare_adb(adb: str) -> tuple[str, ...]:
    result = run_adb(adb, "devices")
    devices = []
    unauthorized = []

    for line in result.stdout.splitlines()[1:]:
        parts = line.strip().split()
        if len(parts) >= 2:
            if parts[1] == "device":
                devices.append(parts[0])
            elif parts[1] == "unauthorized":
                unauthorized.append(parts[0])

    if not devices:
        if unauthorized:
            raise RuntimeError(
                "Планшет найден, но ADB не авторизован. Разблокируй планшет и подтверди запрос USB-отладки."
            )
        raise RuntimeError(
            "Планшет не найден. Проверь USB-кабель, включённую USB-отладку и команду adb devices."
        )

    if len(devices) > 1:
        print("Найдено несколько устройств ADB. Используется первое:", devices[0])

    serial_args = ("-s", devices[0])

    # Remove a stale mapping left by a previous run, then create a fresh one.
    run_adb(adb, *serial_args, "forward", "--remove", f"tcp:{PORT}", check=False)
    run_adb(adb, *serial_args, "forward", f"tcp:{PORT}", f"tcp:{PORT}")
    print(f"ADB Forward готов: ПК 127.0.0.1:{PORT} -> планшет :{PORT}")
    return serial_args


def connect_to_tablet() -> socket.socket:
    deadline = time.monotonic() + 25
    last_message = 0.0
    while time.monotonic() < deadline:
        try:
            connection = socket.create_connection((HOST, PORT), timeout=1.5)
            connection.settimeout(0.35)
            return connection
        except OSError:
            now = time.monotonic()
            if now - last_message >= 5:
                print("Жду сервер на планшете. Открой Freelander Touchpad на планшете...")
                last_message = now
            time.sleep(0.5)
    raise RuntimeError(
        "Не удалось подключиться к планшету. Убедись, что Freelander Touchpad открыт и сервер запущен."
    )


def send_mouse_event(user32, flags: int, dx: int = 0, dy: int = 0, data: int = 0) -> None:
    # Relative movement and wheel deltas are signed values passed through DWORD.
    user32.mouse_event(
        flags,
        dx & 0xFFFFFFFF,
        dy & 0xFFFFFFFF,
        data & 0xFFFFFFFF,
        0,
    )


def tap_key_combo(user32, keys: tuple[int, ...]) -> None:
    """Press a short key combination and release all keys in reverse order."""
    pressed: list[int] = []
    try:
        for key in keys:
            user32.keybd_event(key, 0, 0, 0)
            pressed.append(key)
    finally:
        for key in reversed(pressed):
            user32.keybd_event(key, 0, KEYEVENTF_KEYUP, 0)


def send_zoom(user32, delta: int) -> None:
    """Send Ctrl+wheel, a widely supported zoom gesture on Windows apps."""
    user32.keybd_event(VK_CONTROL, 0, 0, 0)
    try:
        send_mouse_event(user32, MOUSEEVENTF_WHEEL, data=delta)
    finally:
        user32.keybd_event(VK_CONTROL, 0, KEYEVENTF_KEYUP, 0)


def process_command(user32, line: str) -> None:
    parts = line.strip().split()
    if not parts:
        return

    try:
        command = parts[0]
        if command == "M" and len(parts) == 3:
            dx, dy = int(parts[1]), int(parts[2])
            # Keep malformed or extreme packets from generating huge jumps.
            dx = max(-2000, min(2000, dx))
            dy = max(-2000, min(2000, dy))
            send_mouse_event(user32, MOUSEEVENTF_MOVE, dx=dx, dy=dy)

        elif command == "S" and len(parts) == 2:
            delta = max(-1200, min(1200, int(parts[1])))
            send_mouse_event(user32, MOUSEEVENTF_WHEEL, data=delta)

        elif command == "B" and len(parts) == 3:
            button = int(parts[1])
            is_down = int(parts[2]) != 0
            flags = BUTTON_FLAGS.get(button)
            if flags:
                send_mouse_event(user32, flags[0] if is_down else flags[1])

        elif command == "Z" and len(parts) == 2:
            delta = max(-1200, min(1200, int(parts[1])))
            if delta:
                send_zoom(user32, delta)

        elif command == "N" and len(parts) == 2:
            direction = parts[1].upper()
            if direction == "BACK":
                tap_key_combo(user32, (VK_MENU, VK_LEFT))
            elif direction == "FORWARD":
                tap_key_combo(user32, (VK_MENU, VK_RIGHT))

        elif command == "T" and len(parts) == 2:
            direction = parts[1].upper()
            if direction == "NEXT":
                tap_key_combo(user32, (VK_CONTROL, VK_TAB))
            elif direction == "PREV":
                tap_key_combo(user32, (VK_CONTROL, VK_SHIFT, VK_TAB))

        # PONG is the tablet's response to our connection keepalive.
    except (ValueError, OverflowError):
        print(f"Пропущена некорректная команда: {line[:100]!r}")


def release_all_buttons(user32) -> None:
    for up_flag in (MOUSEEVENTF_LEFTUP, MOUSEEVENTF_RIGHTUP, MOUSEEVENTF_MIDDLEUP):
        send_mouse_event(user32, up_flag)


def run_bridge(connection: socket.socket) -> None:
    if os.name != "nt":
        raise RuntimeError("Эта часть программы предназначена для Windows.")

    import ctypes
    from ctypes import wintypes

    user32 = ctypes.WinDLL("user32", use_last_error=True)
    user32.mouse_event.argtypes = (
        wintypes.DWORD,
        wintypes.DWORD,
        wintypes.DWORD,
        wintypes.DWORD,
        ctypes.c_size_t,
    )
    user32.mouse_event.restype = None
    user32.keybd_event.argtypes = (
        wintypes.BYTE,
        wintypes.BYTE,
        wintypes.DWORD,
        ctypes.c_size_t,
    )
    user32.keybd_event.restype = None

    buffer = b""
    next_ping = 0.0
    print("Связь установлена. Двигай пальцем по экрану планшета.")
    print("Для выхода нажми Ctrl+C.\n")

    try:
        while True:
            now = time.monotonic()
            if now >= next_ping:
                connection.sendall(b"PING\n")
                next_ping = now + 1.0

            try:
                chunk = connection.recv(4096)
            except socket.timeout:
                continue

            if not chunk:
                print("Планшет отключился.")
                break

            buffer += chunk
            while b"\n" in buffer:
                raw_line, buffer = buffer.split(b"\n", 1)
                process_command(user32, raw_line.decode("utf-8", errors="replace"))

    finally:
        release_all_buttons(user32)


def main() -> int:
    if os.name != "nt":
        print("Запусти этот файл на Windows 10/11.")
        return 1

    adb = find_adb()
    if not adb:
        print("Не найден adb.exe. Добавь Android platform-tools в PATH или положи adb.exe рядом со скриптом.")
        return 1

    connection = None
    serial_args: tuple[str, ...] = ()
    try:
        serial_args = prepare_adb(adb)
        connection = connect_to_tablet()
        run_bridge(connection)
    except KeyboardInterrupt:
        print("\nОстановка Freelander Touchpad...")
    except (OSError, RuntimeError, subprocess.CalledProcessError) as error:
        print("Ошибка:", error)
        if isinstance(error, subprocess.CalledProcessError) and error.stderr:
            print(error.stderr.strip())
        return 1
    finally:
        if connection is not None:
            try:
                connection.close()
            except OSError:
                pass
        try:
            if serial_args:
                run_adb(adb, *serial_args, "forward", "--remove", f"tcp:{PORT}", check=False)
        except Exception:
            pass

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
