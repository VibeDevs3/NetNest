# NetNest Lite Hardware & Deployment Playbook

## 1. ESP32 Hardware Selection Guide (Bangladesh)
When purchasing your ESP32 board tomorrow from local stores (e.g. TechShopBD, RoBu, MakerLab, or Patuatuli / Elephant Road):
- **Target Model:** **ESP32-WROOM-32** (30-pin or 38-pin NodeMCU ESP-WROOM-32 DevKit V1).
- **USB Interface:** Either Micro-USB or USB-C (ensure your USB cable supports **data transfer**, not just power charging).
- **Typical Price:** ~450 to 650 BDT.
- **Specifications:** Dual-Core Tensilica Xtensa 32-bit LX6 @ 240 MHz, 520 KB SRAM, 4 MB SPI Flash, 2.4 GHz 802.11 b/g/n Wi-Fi.

---

## 2. Pre-Compiled Binaries Ready in Repository
All firmware binaries have already been built and staged in `esp32-lite/bin/`:
- `esp32-lite/bin/bootloader.bin` (0x1000)
- `esp32-lite/bin/partitions.bin` (0x8000)
- `esp32-lite/bin/firmware.bin` (0x10000)

---

## 3. 1-Click Flashing Instructions (Tomorrow)

### Step 1: Plug in the ESP32
Connect the ESP32 board to any USB port on your Windows PC using a data USB cable.

### Step 2: Run the 1-Click Flasher
Either:
- **Option A:** Double-click `esp32-lite\flash.bat` in Windows File Explorer.
- **Option B:** Tell me in this chat: *"I plugged it in, flash it."* and I will run `python esp32-lite/flash.py`.

The flasher will automatically:
1. Detect your ESP32's COM port (filtering out Bluetooth ports).
2. Upload the bootloader, partition table, and NetNest Lite DNS engine firmware in ~5 seconds.
3. Reset the board into active operation.

---

## 4. Connecting NetNest Lite to Home Wi-Fi
Once flashed:
1. If Wi-Fi is unconfigured, the ESP32 automatically broadcasts an open hotspot: **`NetNest-Lite-Setup`**.
2. On your phone or PC, connect to **`NetNest-Lite-Setup`**.
3. Open your browser and navigate to:
   ```text
   http://192.168.4.1/
   ```
4. Enter your home Wi-Fi Name (SSID) and Password, then tap **Save & Connect**.
5. The ESP32 will restart and join your home Wi-Fi network.

---

## 5. Pairing with the Android Companion App
1. Open the NetNest Companion App on your **Google Pixel 9**.
2. Tap **Setup New Box** &rarr; The radar scan will automatically find **NetNest Lite** via mDNS (`_netnest._tcp`).
3. Tap **Connect**.
4. The app prompts you to create a **6-Digit Admin Passcode** (e.g. `123456`).
5. You are in! You will see:
   - **Google Pixel 9**
   - **Other Home Devices**
   - Per-device DNS blocking switches.

---

## 6. Point Router DNS to NetNest Lite (Household Protection)
To protect all phones, tablets, smart TVs, and laptops in your home automatically:
1. Open your router admin page in your browser (typically `http://192.168.0.1` or `http://192.168.1.1`).
2. Go to **Network** / **DHCP Server** / **LAN Settings**.
3. Change **Primary DNS** to the NetNest Lite IP address (e.g. `192.168.0.xxx`).
4. Set **Secondary DNS** to `1.1.1.1` or leave blank.
5. Save & Reboot the router.
*All household devices are now routed through NetNest Lite without installing any app on their devices.*
