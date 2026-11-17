# Task Checklist: Commercial-Grade Device Discovery for NetNest Lite (ESP32)

- [x] Task 1.1: Expand `DeviceEntry` in `device_registry.h` (MAC, brand, model, category, confidence, timestamps)
- [x] Task 1.2: Implement Flash-based `PROGMEM` OUI table in `device_registry.cpp` (Apple, Samsung, Xiaomi, Google, LG, Sony, etc.)
- [x] Task 1.3: Implement `classifyDevice()` (OUI, randomized MAC LAA bit, infrastructure filtering)
- [x] Task 2.1: Implement non-blocking subnet ARP sweep (`sweepSubnetArp()`) via UDP discard probes
- [x] Task 2.2: Implement `lookupMac()` and `syncFromLwipArp()` using `lwip/etharp.h` APIs
- [x] Task 2.3: Implement `discoverDevices()` orchestrating sweep, ARP ingestion, and device registration
- [x] Task 2.4: Integrate passive DNS telemetry enrichment (`recordDnsTelemetry()`)
- [x] Task 3.1: Implement `POST /api/v1/devices/discover` and `GET /api/v1/devices/{id}` in `rest_server.cpp`
- [x] Task 3.2: Upgrade `getDevicesJson()` to emit complete `DeviceDto` attributes with real MAC
- [x] Task 4.1: Synchronize `esp32-lite/simulator/netnest_lite_sim.py` with discovery endpoints and classification
- [x] Task 4.2: Add unit tests in `esp32-lite/simulator/test_sim.py` and execute test suite (17/17 passed)
- [x] Task 5.1: Compile ESP32 firmware via PlatformIO (`python -m platformio run -d esp32-lite/firmware`)
- [x] Task 5.2: Refresh `esp32-lite/bin/firmware.bin`
- [x] Task 6.1: Update `CURRENT_STATUS.md` and `CHANGELOG.md`
