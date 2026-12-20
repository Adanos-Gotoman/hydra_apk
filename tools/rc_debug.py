"""HYDRA RC report. Read-only ADB diagnostics for a single authorized controller."""
import argparse
import datetime
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
PACKAGES = ("com.example.myapplication", "com.adanos.hydra")
# Restrict driver inspection to the two devices observed on the RM510B.
DRIVERS = """for dev in /sys/bus/usb/devices/*; do
  vid=$(cat "$dev/idVendor" 2>/dev/null) || continue
  case "$vid" in 2ca3|2CA3) ;; *) continue ;; esac
  pid=$(cat "$dev/idProduct" 2>/dev/null) || continue
  case "$pid" in 1501|0040) ;; *) continue ;; esac
  echo "DJI $pid"
  for intf in "$dev":*; do
    num=$(cat "$intf/bInterfaceNumber" 2>/dev/null) || continue
    driver=$(readlink "$intf/driver" 2>/dev/null) || driver=unknown
    echo "$pid IF $num driver ${driver##*/}"
  done
done"""


def find_adb():
    sdk = ROOT / "local.properties"
    paths = []
    if sdk.is_file():
        for line in sdk.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.strip().startswith("sdk.dir="):
                paths.append(line.split("=", 1)[1].strip().replace("\\\\", "\\").replace("\\:", ":"))
    paths.extend([os.getenv("ANDROID_HOME"), os.getenv("ANDROID_SDK_ROOT")])
    if os.getenv("LOCALAPPDATA"):
        paths.append(str(Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk"))
    for path in filter(None, paths):
        exe = Path(path) / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")
        if exe.is_file():
            return str(exe)
    return shutil.which("adb")


def choose_device(output, serial):
    devices = {}
    for line in output.splitlines():
        fields = line.split()
        if len(fields) >= 2 and fields[1] in ("device", "offline", "unauthorized"):
            devices[fields[0]] = fields[1]
    if not devices:
        raise ValueError("Нет устройств ADB. Проверьте подключение и отладку по USB.")
    if not serial and len(devices) != 1:
        raise ValueError("Несколько устройств. Выберите пульт через -PrcSerial=... или отключите остальные.")
    target = serial or next(iter(devices))
    if devices.get(target) == "unauthorized":
        raise ValueError("Подтвердите отладку по USB на пульте.")
    if devices.get(target) != "device":
        raise ValueError("Выбранный пульт недоступен или offline.")
    return target


def input_summary(data):
    # Never include the raw dump, descriptors, key events or other apps' windows.
    blocks = re.split(r"(?m)^\s*(?:Device )?-?\d+:\s+", data)
    result = []
    for block in blocks:
        if not block.lower().startswith("dji embedded joystick"):
            continue
        masks = re.findall(r"(?mi)^\s*(?:Sources|Classes):\s*(0x[0-9a-f]+)", block)
        axes = sorted(set(re.findall(r"(?mi)^\s*(X|Y|Z|RX|RY|RZ|HAT_X|HAT_Y):\s", block)))
        result.append("DJI embedded joystick | masks=" + ",".join(masks) + " | axes=" + ",".join(axes))
    return sorted(set(result)) or ["DJI joystick: no matching entry in available dumpsys input"]


def driver_summary(data):
    safe = [line for line in data.splitlines() if re.fullmatch(
        r"(?:DJI (?:1501|0040)|(?:1501|0040) IF [a-fA-F0-9]{2} driver [a-zA-Z0-9_.-]+)", line)]
    return safe or ["Driver info unavailable (no visible matching interfaces or access restricted)"]


def collect(adb):
    rows = ["HYDRA RC diagnostic v1", datetime.datetime.now().isoformat(timespec="seconds")]
    for prop in ("ro.product.model", "ro.build.version.release", "ro.build.version.sdk"):
        value = adb("shell", "getprop", prop).strip()
        if re.fullmatch(r"[\w .()+-]{1,60}", value):
            rows.append(prop + " = " + value)
    rows += ["", "[USB drivers • unknown does not imply free]"] + driver_summary(adb("shell", DRIVERS))
    rows += ["", "[Android input]"] + input_summary(adb("shell", "dumpsys", "input"))
    found = False
    for package in PACKAGES:
        log = adb("exec-out", "run-as", package, "cat", "no_backup/hydra-rc.log")
        entries = [line for line in log.splitlines() if line.startswith("HYDRA_RC ")][-250:]
        if entries:
            rows += ["", "[" + package + "]"] + entries
            found = True
    if not found:
        rows.append("No private HYDRA log. Use a debug APK with RC logging, run RC Monitor and retry.")
    return "\n".join(rows) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL"))
    parser.add_argument("--live", action="store_true")
    parser.add_argument("--axes", action="store_true")
    args = parser.parse_args()
    exe = find_adb()
    if not exe:
        raise ValueError("adb не найден. Установите Android SDK Platform-Tools в SDK Manager.")
    def call(*cmd):
        return subprocess.run([exe, *cmd], capture_output=True, timeout=25,
                              encoding="utf-8", errors="replace").stdout
    target = choose_device(call("devices"), args.serial)
    def adb(*cmd):
        return call("-s", target, *cmd)
    if args.live:
        return subprocess.call([exe, "-s", target, "logcat", "-v", "time", "-T", "1", "HYDRA_RC:I", "*:S"])
    if args.axes:
        from rc_axes import collect_axes
        report = collect_axes(adb)
    else:
        report = collect(adb)
    if adb("get-state").strip() != "device":
        raise ValueError("Пульт отключён во время проверки.")
    path = ROOT / "build" / "reports" / "hydra" / ("rc-axes.txt" if args.axes else "rc-debug.txt")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(report, encoding="utf-8")
    print(report)
    print("Отчёт:", path)
    return 0


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    try:
        sys.exit(main())
    except (ValueError, OSError, subprocess.TimeoutExpired) as e:
        sys.exit("HYDRA: " + ("ADB timeout" if isinstance(e, subprocess.TimeoutExpired) else str(e)))
