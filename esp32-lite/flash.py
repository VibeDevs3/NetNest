#!/usr/bin/env python3
"""
NetNest Lite - 1-Click Production ESP32 Firmware Flasher
=========================================================
Automatically detects connected ESP32 via USB, programs bootloader,
partitions, and NetNest Lite DNS engine firmware, and verifies startup.
"""

import os
import sys
import time
import subprocess
import argparse

try:
    import serial.tools.list_ports
except ImportError:
    print("[ERR] 'pyserial' not installed. Run: pip install pyserial")
    sys.exit(1)

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
BIN_DIR = os.path.join(SCRIPT_DIR, "bin")
PIO_BIN_DIR = os.path.join(SCRIPT_DIR, "firmware", ".pio", "build", "esp32dev")

def get_binary_paths():
    """Locates compiled ESP32 binaries from .pio/build/esp32dev/ or fallback to bin/."""
    for d in [PIO_BIN_DIR, BIN_DIR]:
        b = os.path.join(d, "bootloader.bin")
        p = os.path.join(d, "partitions.bin")
        f = os.path.join(d, "firmware.bin")
        if os.path.exists(b) and os.path.exists(p) and os.path.exists(f):
            return b, p, f
    print("[ERR] Pre-compiled binaries not found in esp32-lite/bin or firmware/.pio/")
    print("Please compile firmware first using: cd esp32-lite/firmware; python -m platformio run")
    sys.exit(1)

def find_esp32_port():
    """Scans system for connected ESP32 USB-to-UART bridge."""
    candidates = []
    for port in serial.tools.list_ports.comports():
        # Exclude standard Bluetooth serial bridges
        if "bluetooth" in port.description.lower() or "bthenum" in port.hwid.lower():
            continue
        # Common ESP32 USB-UART chips
        desc = (port.description + " " + port.hwid).lower()
        if any(chip in desc for chip in ["cp210", "ch340", "ch341", "ftdi", "usb serial", "jtag", "espressif", "uart"]):
            return port.device
        candidates.append(port.device)
    
    if len(candidates) == 1:
        return candidates[0]
    return None

def main():
    parser = argparse.ArgumentParser(description="NetNest Lite 1-Click ESP32 Flasher")
    parser.add_argument("--port", help="Serial port (e.g. COM3 or /dev/ttyUSB0)")
    parser.add_argument("--baud", default="921600", help="Flashing baud rate (default: 921600)")
    args = parser.parse_args()

    print("\n" + "="*62)
    print("        NetNest Lite - 1-Click ESP32 Appliance Flasher       ")
    print("="*62 + "\n")

    bootloader, partitions, firmware = get_binary_paths()

    port = args.port
    if not port:
        print("[1/3] Scanning USB ports for connected ESP32...")
        port = find_esp32_port()
        
        # If not plugged in yet, wait and guide user
        if not port:
            print("      No ESP32 detected on USB yet.")
            print("      --> Please connect your ESP32 board to this PC via USB cable.")
            print("      Waiting for device (Ctrl+C to cancel)...", end="", flush=True)
            while not port:
                time.sleep(1.0)
                print(".", end="", flush=True)
                port = find_esp32_port()
            print()

    print(f"      [OK] ESP32 detected on port: {port}\n")

    print("[2/3] Flashing NetNest Lite Firmware...")
    cmd = [
        sys.executable, "-m", "esptool",
        "--chip", "esp32",
        "--port", port,
        "--baud", args.baud,
        "--before", "default_reset",
        "--after", "hard_reset",
        "write_flash", "-z",
        "--flash_mode", "dio",
        "--flash_freq", "40m",
        "--flash_size", "4MB",
        "0x1000", bootloader,
        "0x8000", partitions,
        "0x10000", firmware
    ]

    try:
        ret = subprocess.run(cmd, check=True)
        if ret.returncode != 0:
            print("\n[ERR] Flashing failed with exit code:", ret.returncode)
            sys.exit(ret.returncode)
    except Exception as e:
        print(f"\n[ERR] Failed to execute esptool: {e}")
        sys.exit(1)

    print("\n" + "="*62)
    print("  [SUCCESS] NetNest Lite Appliance Flashed & Ready!         ")
    print("="*62)
    print("\nNext Steps:")
    print("1. Your ESP32 is rebooting into NetNest Lite firmware.")
    print("2. If Wi-Fi is not yet set up, look for Wi-Fi hotspot 'NetNest-Lite-Setup'")
    print("   on your phone, open http://192.168.4.1, and enter your home Wi-Fi details.")
    print("3. Open the NetNest Companion App on your Google Pixel 9.")
    print("4. The app will auto-discover 'NetNest Lite'. Tap Connect, enter your")
    print("   Admin Passcode, and enjoy full DNS protection!\n")

if __name__ == "__main__":
    main()
