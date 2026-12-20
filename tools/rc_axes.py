"""Read only current ABS axis snapshots for the named controller, never key events."""
import re
import time

AXES = dict(enumerate(("X", "Y", "Z", "RX", "RY", "RZ")))
AXES.update({16: "HAT_X", 17: "HAT_Y"})
STEPS = [
    ("rest", "Отпусти стики и колёса"),
    ("left-X", "Левый стик влево и вправо"),
    ("left-Y", "Левый стик вверх и вниз"),
    ("right-X", "Правый стик влево и вправо"),
    ("right-Y", "Правый стик вверх и вниз"),
    ("dials", "Покрути оба колеса"),
]


def snapshots(output):
    devices = {}
    blocks = re.split(r"(?m)^\s*add device \d+:\s*(\S+)[ \t\r]*$", output)
    for path, block in zip(blocks[1::2], blocks[2::2]):
        if not re.fullmatch(r"/dev/input/event\d+", path):
            continue
        if not re.search(r'(?im)^\s*name:\s*"DJI embedded joystick"\s*$', block):
            continue
        values = {}
        for code, value in re.findall(r"\b([0-9a-fA-F]{4})\s*:\s*value\s+(-?\d+),", block):
            axis = AXES.get(int(code, 16))
            if axis:
                values[axis] = int(value)
        if values:
            devices[path] = values
    return devices


def collect_axes(adb, seconds=4):
    result = ["HYDRA RC axes | DJI embedded joystick | getevent -p"]
    raw = adb("shell", "getevent -p 2>&1")
    devices = snapshots(raw)
    if len(devices) != 1:
        if len(devices) > 1:
            result.append("Несколько джойстиков с осями. Выбор неоднозначен.")
        elif "permission denied" in raw.lower():
            result.append("Нет доступного джойстика с осями. Android ограничил доступ к устройствам ввода.")
        else:
            result.append("getevent не показал DJI embedded joystick с доступными значениями ABS.")
        return "\n".join(result) + "\n"
    path, baseline = next(iter(devices.items()))
    result.append("initial: " + str(baseline))
    print("Тест 24 с. Следуй подсказкам, задерживай стик в крайних положениях.", flush=True)
    for label, prompt in STEPS:
        print(prompt, flush=True)
        end = time.monotonic() + seconds
        samples = []
        while time.monotonic() < end:
            values = snapshots(adb("shell", "getevent -p " + path + " 2>&1")).get(path)
            if not values or values.keys() != baseline.keys():
                result.append(label + ": потерян доступ или изменился набор осей. Тест остановлен.")
                return "\n".join(result) + "\n"
            samples.append(values)
            time.sleep(0.10)
        ranges = []
        for axis in baseline:
            observed = [sample[axis] for sample in samples]
            ranges.append(f"{axis}={min(observed)}..{max(observed)}")
        result.append(f"{label} n={len(samples)} " + " ".join(ranges))
    return "\n".join(result) + "\n"
