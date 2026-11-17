# Implementation Plan: Commercial-Grade Device Discovery for NetNest Lite (ESP32)

## Overview
Elevate NetNest Lite's device discovery mechanism on bare-metal ESP32 (`esp32-lite/firmware/`) to commercial-grade standards matching NetNest One (`backend/app/services/device_discovery_service.py`), while rigorously respecting the ESP32's tight RAM (320 KB) and Flash (1.25 MB partition) constraints.
Keep the Python simulator (`esp32-lite/simulator/netnest_lite_sim.py`) and automated test suite (`esp32-lite/simulator/test_sim.py`) in lockstep.

## Problem Statement
1. **Placeholder Devices**: NetNest Lite previously stored only IP addresses and returned hardcoded `"brand": "Generic"`, `"model": "Client"`, `"network_identifier": ip_str` with no hardware MAC address.
2. **No Active Discovery**: Devices were only registered if they made an active DNS query. If a parent clicked "Scan for Devices" in the Android companion app, unqueried devices were invisible.
3. **Missing Discovery Endpoint**: Android's `DeviceApi` invokes `POST /api/v1/devices/discover`, which did not exist on the ESP32 firmware, leading to 404 errors during discovery.
4. **Router/Infrastructure Leakage**: Routers and the NetNest appliance itself must never be presented as manageable child client devices.
5. **Memory Constraints**: ESP32 cannot afford large runtime hash maps or heavy regex engines. Discovery must be zero-dynamic-RAM, utilizing Flash `PROGMEM` tables and lwIP's built-in ARP cache.

---

## Technical Architecture

### 1. Zero-RAM PROGMEM OUI Database
- Flash-based lookup table for top consumer electronics (Apple, Samsung, Xiaomi, Google, LG, Sony, Nintendo, Microsoft, Amazon, Roku, Intel, Realtek, HP, Raspberry Pi).
- Compact 3-byte prefix matching with static string literals stored in Flash (`PROGMEM`), consuming zero dynamic heap.

### 2. lwIP Layer 2 ARP Cache Lookup
- Integrate with lwIP's internal ARP table using `etharp_find_addr` and `etharp_get_entry` (`lwip/etharp.h`).
- Map IPv4 addresses to physical 6-byte Ethernet/Wi-Fi MAC addresses (`XX:XX:XX:XX:XX:XX`).

### 3. Active Subnet UDP Discard Sweep
- Send rapid non-blocking UDP discard probes (port 9) across the local `/24` subnet.
- The underlying lwIP stack automatically generates Layer 2 ARP requests for each IP on the subnet, rapidly populating lwIP's ARP cache without blocking FreeRTOS tasks.

### 4. Randomized MAC (LAA) Detection
- Check IEEE 802 Local Administered Address bit (`(mac[0] & 0x02) != 0`).
- Classify modern iOS (Private Wi-Fi Address) and Android 10+ randomized MAC devices with appropriate `smartphone` category and 0.40 confidence score.

### 5. Infrastructure Pruning
- Prune `WiFi.gatewayIP()`, `WiFi.localIP()`, broadcast addresses (`.255`), and multicast ranges so the router and NetNest Lite never appear in the client list.

### 6. Passive DNS Telemetry Enrichment
- Intercept DNS queries in `dns_engine.cpp` to dynamically refine device brand/category (e.g. Apple queries -> Apple; Sony PlayStation queries -> gaming console).

### 7. REST Endpoints & DTO Parity
- Implement `POST /api/v1/devices/discover` and `GET /api/v1/devices/{id}`.
- Emit full `DeviceDto` JSON attributes: `id`, `name`, `custom_name`, `brand`, `model`, `device_category`, `confidence_score`, `ip_address`, `network_identifier` (real MAC), `enabled`, `is_online`, `created_at`, `updated_at`.

---

## Task Breakdown

### Phase 1: Data Model & Flash OUI Engine (`esp32-lite/firmware/`)
- [ ] Task 1.1: Expand `DeviceEntry` in `device_registry.h` with real MAC, brand, model, category, confidence score, timestamps, and online status.
- [ ] Task 1.2: Implement Flash-based `PROGMEM` OUI table in `device_registry.cpp` for top consumer electronics.
- [ ] Task 1.3: Implement `classifyDevice()` with OUI matching, randomized MAC detection, and infrastructure pruning.

### Phase 2: Active Subnet Sweep & lwIP ARP Integration (`esp32-lite/firmware/`)
- [ ] Task 2.1: Implement non-blocking subnet ARP sweep (`sweepSubnetArp()`) sending UDP discard probes across the `/24` subnet.
- [ ] Task 2.2: Implement `lookupMac()` and `syncFromLwipArp()` using `etharp_find_addr` and `etharp_get_entry`.
- [ ] Task 2.3: Implement `discoverDevices()` orchestrating sweep, lwIP ARP ingestion, and classification.
- [ ] Task 2.4: Integrate passive DNS telemetry enrichment in `DeviceRegistry::recordDnsTelemetry()`.

### Phase 3: REST Server Endpoints & DTO Serialization (`esp32-lite/firmware/src/rest_server.cpp`)
- [ ] Task 3.1: Implement `POST /api/v1/devices/discover` to trigger active discovery and return the device list.
- [ ] Task 3.2: Implement `GET /api/v1/devices/{id}` and `DELETE /api/v1/devices/{id}`.
- [ ] Task 3.3: Upgrade `getDevicesJson()` to output complete `DeviceDto` JSON matching Android and NetNest One.

### Phase 4: Simulator Parity & Automated Verification (`esp32-lite/simulator/`)
- [ ] Task 4.1: Ensure simulator `netnest_lite_sim.py` mirrors all classification logic, endpoints, and DTO schemas.
- [ ] Task 4.2: Add unit tests in `esp32-lite/simulator/test_sim.py` covering OUI classification, randomized MAC, gateway exclusion, and `POST /api/v1/devices/discover`.
- [ ] Task 4.3: Execute simulator automated test suite and ensure 100% pass rate.

### Phase 5: Firmware Compilation & Binary Refresh
- [ ] Task 5.1: Build ESP32 firmware with `python -m platformio run -d esp32-lite/firmware`.
- [ ] Task 5.2: Refresh `esp32-lite/bin/firmware.bin` with the compiled binary.
- [ ] Task 5.3: Verify RAM and Flash budgets.

### Phase 6: Documentation & Status Updates
- [ ] Task 6.1: Update `CURRENT_STATUS.md` and `CHANGELOG.md`.
- [ ] Task 6.2: Provide user verification guide.
