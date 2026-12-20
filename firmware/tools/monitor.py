"""Read-only HYDRA monitor for Gradle processes without an interactive stdin."""
import argparse

import serial
from serial.tools import list_ports


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("port", nargs="?")
    port = parser.parse_args().port
    if not port:
        ports = [item.device for item in list_ports.comports() if item.vid is not None]
        if len(ports) != 1:
            parser.error(f"USB ports: {ports}. Specify -PespPort=COM5 with your port.")
        port = ports[0]
    try:
        with serial.Serial(port, 115200, timeout=0.5) as stream:
            print(f"{port} @ 115200. Tap BOOT for Wi-Fi. Keep password private. Ctrl+C to exit.")
            while True:
                data = stream.read_until(size=1024)
                if data:
                    print(data.decode("utf-8", errors="replace"), end="")
    except KeyboardInterrupt:
        pass
    except (OSError, ValueError) as error:
        parser.error(f"{port}: {error}")


if __name__ == "__main__":
    main()
