import unittest
from rc_debug import choose_device, collect, driver_summary


class ReportTest(unittest.TestCase):
    def test_device(self):
        self.assertEqual(choose_device("List of devices attached\nabc\tdevice", None), "abc")
        self.assertEqual(choose_device("a device\nb device", "b"), "b")
        for devices in ("", "a offline", "a unauthorized", "a device\nb device"):
            with self.assertRaises(ValueError):
                choose_device(devices, None)

    def test_collect(self):
        def fake(*cmd):
            if "dumpsys" in cmd:
                return "  8: DJI embedded joystick\n   Classes: 0x123\n   Descriptor: PRIVATE\n   X: min=-1\n  9: PRIVATE"
            if "run-as" in cmd:
                return "PRIVATE\nHYDRA_RC 123 claim=false\n"
            if "getprop" in cmd:
                return "Android 10"
            return "DJI 1501\n1501 IF 00 driver hid-generic\nPRIVATE"
        report = collect(fake)
        for item in ("DJI embedded joystick", "0x123", "axes=X", "claim=false", "driver hid-generic"):
            self.assertIn(item, report)
        self.assertNotIn("PRIVATE", report)
        self.assertIn("unavailable", driver_summary("Permission denied")[0])


if __name__ == "__main__":
    unittest.main()
