"""Prepare the pinned SDL tree in a private build dependency directory."""
from pathlib import Path
import subprocess
import shutil

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / ".hydra-sdl"
PIN = "683181b47cfabd293e3ea409f838915b8297a4fd"
JAVA = "android-project/app/src/main/java/org/libsdl/app/"
HID = "src/joystick/hidapi/"


def patch(path, before, after):
    file = SRC / path
    original = subprocess.check_output(["git", "show", PIN + ":" + path], cwd=SRC).decode()
    if original.count(before) != 1:
        raise RuntimeError("Unexpected SDL source: " + path)
    file.write_text("// Modified for HYDRA RM510 diagnostics.\n" + original.replace(before, after), encoding="utf-8")


def prepare():
    if not SRC.exists():
        subprocess.run(["git", "clone", "--depth", "1", "--branch", "release-3.4.2",
                        "https://github.com/libsdl-org/SDL.git", str(SRC)], check=True)
    if subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=SRC).decode().strip() != PIN:
        raise RuntimeError("Expected SDL 3.4.2 at " + PIN)
    # Restrict the dedicated activity's USB backend to the specified embedded joystick.
    method = "private boolean isHIDDeviceInterface(UsbDevice usbDevice, UsbInterface usbInterface) {"
    patch(JAVA + "HIDDeviceManager.java", method, method + """
        if (usbDevice != null) {
            return usbDevice.getVendorId() == 0x2ca3 && usbDevice.getProductId() == 0x1501 &&
                usbInterface.getId() == 0 && usbInterface.getAlternateSetting() == 0 &&
                usbInterface.getInterfaceClass() == 255;
        }""")
    usb = JAVA + "HIDDeviceUSB.java"
    patch(usb, "if (!mConnection.claimInterface(iface, true)) {", """
        if (!com.example.myapplication.SdlTestActivity.approved ||
            getVendorId() != 0x2ca3 || getProductId() != 0x1501 || iface.getId() != 0 ||
            !mConnection.claimInterface(iface, true)) {
            com.example.myapplication.SdlTestActivity.usbState = -1;""")
    def modify(path, before, after):
        file = SRC / path
        text = file.read_text(encoding="utf-8")
        if text.count(before) != 1:
            raise RuntimeError("Patch mismatch: " + before)
        file.write_text(text.replace(before, after), encoding="utf-8")

    modify(usb, "protected boolean mRunning;", "protected volatile boolean mRunning;")
    modify(usb, "protected boolean mFrozen;", "protected volatile boolean mFrozen;")
    modify(usb, "public int writeReport(byte[] report, boolean feature) {",
           "public int writeReport(byte[] report, boolean feature) {\n        if (getVendorId() == 0x2ca3) return -1;")
    modify(usb, "int packetSize = mInputEndpoint.getMaxPacketSize();", """
            if (getVendorId() == 0x2ca3) {
                android.hardware.usb.UsbRequest request = new android.hardware.usb.UsbRequest();
                try {
                    if (!request.initialize(mConnection, mInputEndpoint)) throw new IllegalStateException();
                    com.example.myapplication.SdlTestActivity.usbState = 1;
                    java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocateDirect(mInputEndpoint.getMaxPacketSize());
                    boolean pending = false;
                    while (mRunning) {
                        if (!pending) {
                            buf.clear();
                            if (!request.queue(buf)) throw new IllegalStateException();
                            pending = true;
                        }
                        try {
                            if (mConnection.requestWait(150L) != request) throw new IllegalStateException();
                        } catch (java.util.concurrent.TimeoutException timeout) {
                            continue;
                        }
                        pending = false;
                        if (!mFrozen && buf.position() > 0) {
                            byte[] packet = new byte[buf.position()];
                            buf.flip();
                            buf.get(packet);
                            com.example.myapplication.SdlTestActivity.packets++;
                            com.example.myapplication.SdlTestActivity.lastSize = packet.length;
                            mManager.HIDDeviceInputReport(mDeviceId, packet);
                        }
                    }
                    if (pending) request.cancel();
                } catch (RuntimeException error) {
                    com.example.myapplication.SdlTestActivity.usbState = -2;
                } finally {
                    request.close();
                }
                return;
            }
            int packetSize = mInputEndpoint.getMaxPacketSize();""")
    patch(HID + "SDL_hidapijoystick.c", "    if (interface_number == 0 &&\n        interface_class == LIBUSB_CLASS_VENDOR_SPEC &&\n        interface_subclass == XBONE_IFACE_SUBCLASS",
          """    if (vendor == 0x2ca3 && product == 0x1501) return SDL_GAMEPAD_TYPE_XBOXONE;

    if (interface_number == 0 &&
        interface_class == LIBUSB_CLASS_VENDOR_SPEC &&
        interface_subclass == XBONE_IFACE_SUBCLASS""")
    xbox = HID + "SDL_hidapi_xboxone.c"
    patch(xbox, "    if (interface_class &&", """    if (vendor_id == 0x2ca3 && product_id == 0x1501) return true;
    if (interface_class &&""")
    target = "ctx->vendor_id == 0x2ca3 && ctx->product_id == 0x1501"
    modify(xbox, "    if (!ControllerSendsAnnouncement(device->vendor_id, device->product_id)) {",
           "    if (" + target + ") {\n        ctx->init_state = XBOX_ONE_INIT_STATE_COMPLETE;\n    } else if (!ControllerSendsAnnouncement(device->vendor_id, device->product_id)) {")
    modify(xbox, "    joystick->nbuttons = 11;", "    if (" + target + """) {
        joystick->nbuttons = 16;
        joystick->naxes = 6;
        joystick->nhats = 0;
        return true;
    }
    joystick->nbuttons = 11;""")
    modify(xbox, "        if (ctx->descriptor) {\n            if (!joystick) {", "        if (" + target + """) {
            HydraReport report;
            if (joystick && hydra_decode(data, size, &report)) {
                Uint64 now = SDL_GetTicksNS();
                SDL_PropertiesID props = SDL_GetGlobalProperties();
                for (int i = 0; i < 6; ++i) SDL_SendJoystickAxis(now, joystick, (Uint8)i, report.axes[i]);
                for (int i = 0; i < 16; ++i) SDL_SendJoystickButton(now, joystick, (Uint8)i, (report.buttons & (1u << i)) != 0);
                SDL_SetNumberProperty(props, "hydra.frames", SDL_GetNumberProperty(props, "hydra.frames", 0) + 1);
            }
            continue;
        }
        if (ctx->descriptor) {
            if (!joystick) {""")
    modify(xbox, '#include "SDL_internal.h"', '#include "SDL_internal.h"\n#include "rm510.h"')
    shutil.copyfile(ROOT / "app/src/sdl/cpp/rm510.h", SRC / HID / "rm510.h")


if __name__ == "__main__":
    prepare()
