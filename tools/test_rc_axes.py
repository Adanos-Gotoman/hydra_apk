import unittest
from unittest.mock import patch
from rc_axes import snapshots, collect_axes

DATA = '''add device 1: /dev/input/event3
  name: "Touch screen"
  ABS (0003): 0000 : value 5555, min 0
add device 2: /dev/input/event8
  name: "DJI embedded joystick"
  ABS (0003): 0000 : value -34, min -660
              0010 : value 1, min -1
add device 3: /dev/input/event9
  name: "DJI embedded joystick"
  KEY (0001): 0101
'''


class AxisTest(unittest.TestCase):
    def test_select_axes(self):
        self.assertEqual(snapshots(DATA), {"/dev/input/event8": {"X": -34, "HAT_X": 1}})
        self.assertFalse(snapshots(DATA.replace("event8", "event8;cmd")))

    def test_blocked(self):
        self.assertIn("ограничил", collect_axes(lambda *cmd: "Permission denied"))
        self.assertIn("потерян", collect_axes(lambda *cmd: "" if "event8" in cmd[-1] else DATA))

    @patch("rc_axes.time.sleep")
    @patch("rc_axes.time.monotonic", side_effect=[0, 1, 2, 5] * 6)
    def test_ranges(self, clock, sleep):
        outputs = iter([DATA] + [DATA, DATA.replace("-34", "100")] * 6)
        result = collect_axes(lambda *cmd: next(outputs))
        self.assertEqual(result.count("X=-34..100"), 6)
        self.assertNotIn("5555", result)


if __name__ == "__main__":
    unittest.main()
