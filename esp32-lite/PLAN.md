# Implementation Plan: NetNest Lite (ESP32 Edition)

> **Goal:** Build, test, and release an ultra-low-cost (৳999 BDT / $9 USD) ESP32-based parental control appliance with per-device DNS toggling, custom domain blacklists, bedtime schedules, and seamless Android app integration.  
> **Status:** APPROVED & READY FOR SPRINT PLANNING  

---

## 1. Architecture Decisions Summary
- **Target Microcontroller:** ESP32-WROOM-32 (Xtensa Dual-Core 240MHz, 520KB SRAM, 4MB Flash).
- **Core Separation:** Core 0 runs real-time UDP Port 53 DNS filtering; Core 1 runs HTTP REST API, mDNS, and SNTP.
- **Default Policy:** Unregistered / Guest devices default to **BYPASS (Unfiltered)**; Child devices are explicitly toggled to **PROTECTED**.
- **Storage:** LittleFS on SPI NOR flash with atomic rename protocol (immune to Bangladesh load-shedding).
- **Timekeeping:** SNTP syncing with `bd.pool.ntp.org` for Bangladesh Standard Time (UTC+6).
- **Android Integration:** Zero breaking changes to Clean Architecture; auto-detects `BoxFlavor.ESP32_LITE` via mDNS and renders streamlined M3 Expressive UI.

---

## 2. Dependency Graph

```
Phase 1: Embedded Core & DNS Engine (lwIP / UDP 53)
    │
    ├── Phase 2: Persistence, Policies & Scheduling (LittleFS + SNTP)
    │       │
    │       └── Phase 3: Micro REST API & mDNS (Port 80 + _netnest._tcp)
    │               │
    │               └── Phase 4: Android Companion App Integration
    │                       │
    │                       └── Phase 5: Hardware Packaging & Production
```

---

## 3. Phase Breakdown & Tasks

### Phase 1: Embedded Core & Real-Time DNS Engine

#### Task 1.1: Project Scaffolding & FreeRTOS Dual-Core Skeleton
- **Description:** Set up PlatformIO / ESP-IDF project structure, configure `partitions.csv` (OTA dual-bank + LittleFS), initialize Wi-Fi station mode, and create pinned tasks on Core 0 (`DnsEngineTask`) and Core 1 (`SystemManagerTask`).
- **Acceptance Criteria:**
  - Firmware compiles cleanly with zero warnings.
  - ESP32 connects to Wi-Fi and obtains an IP address via DHCP.
  - Tasks start on assigned cores with verified task stack safety margins.
- **Verification:** Monitor serial console (`115200 baud`) showing FreeRTOS task startup and Wi-Fi IP acquisition.
- **Estimated Scope:** S (3 files: `platformio.ini`, `partitions.csv`, `main.cpp`).

#### Task 1.2: DNS Packet Parser & Synthetic Sinkhole Generator
- **Description:** Implement RFC 1035 UDP listener on port 53. Parse binary questions to extract `QNAME` string. Implement synthetic 16-byte `A` record response generator resolving blocked domains to `0.0.0.0` with 300s TTL.
- **Acceptance Criteria:**
  - Accurately decodes standard multi-label domain names (e.g., `\x06tiktok\x03com\x00` ➔ `tiktok.com`).
  - Generates valid DNS response headers matching query ID with `QR=1`, `ANCOUNT=1`, `RCODE=0`.
- **Verification:** Run `nslookup -port=53 test.com <esp32-ip>` from PC terminal and verify `0.0.0.0` returned in < 2ms.
- **Estimated Scope:** S (2 files: `dns_parser.h`, `dns_parser.cpp`).

#### Task 1.3: Asynchronous Upstream DNS Relay
- **Description:** Implement transparent forwarding of non-blocked queries to Cloudflare (`1.1.1.1`) or Google (`8.8.8.8`). Maintain a circular transaction ID table to route upstream answers back to the originating client IP and port.
- **Acceptance Criteria:**
  - Allowed domains (e.g. `google.com`, `wikipedia.org`) resolve correctly with identical answers to upstream.
  - Supports at least 64 concurrent pending queries without packet loss.
- **Verification:** Run `dig @<esp32-ip> google.com` and verify valid IP response with upstream latency.
- **Estimated Scope:** M (2 files: `dns_relay.h`, `dns_relay.cpp`).

#### Task 1.4: In-Memory Device Registry & Per-Device Filtering Logic
- **Description:** Extract client IPv4 from incoming UDP packet header (`client_addr.sin_addr.s_addr`). Check against in-memory `DeviceEntry` table. If device is unknown or marked `protection_enabled = false`, forward immediately to upstream (Guest/Parent bypass). If marked `protection_enabled = true`, route through blocklist check.
- **Acceptance Criteria:**
  - Client queries from Device A (Parent, `protection = false`) are never blocked.
  - Client queries from Device B (Child, `protection = true`) are filtered against blocklist.
  - New IPs automatically register as `protection = false` (safe guest default).
- **Verification:** Send queries from two different IP addresses (laptop vs phone) and verify differential blocking.
- **Estimated Scope:** M (2 files: `device_registry.h`, `device_registry.cpp`).

#### Checkpoint 1: Core Engine Verification
- [ ] Bare-metal DNS server operational on ESP32 Core 0.
- [ ] Sub-2ms response time for blocked domains.
- [ ] Differential per-device filtering verified across multiple test devices.

---

### Phase 2: Persistence, Policies & Scheduling

#### Task 2.1: LittleFS Storage Engine & Atomic Journaling
- **Description:** Initialize LittleFS filesystem on 1.375MB SPI flash partition. Implement atomic file save (`.tmp` write followed by `rename()`) for `/config/devices.json`, `/config/policies.json`, and `/config/settings.json`.
- **Acceptance Criteria:**
  - Configurations persist across hardware reboots.
  - Hard power cuts during writes do not corrupt files or brick filesystem.
- **Verification:** Perform 20 sudden power disconnect cycles during active writes; confirm zero filesystem corruption.
- **Estimated Scope:** S (2 files: `storage_manager.h`, `storage_manager.cpp`).

#### Task 2.2: Custom Domain Blacklist Matching Engine
- **Description:** Implement exact and suffix domain matching for up to 500 domains. For example, rule `tiktok.com` matches `tiktok.com`, `www.tiktok.com`, and `v16.musical.ly`. Include optional 6KB Bloom filter for top 5,000 adult domains.
- **Acceptance Criteria:**
  - Sub-domain queries match parent domain rules accurately.
  - Matching execution time is under 25 microseconds for 500 rules.
- **Verification:** Unit tests verifying matches for `sub.example.com` against rule `example.com`.
- **Estimated Scope:** M (2 files: `policy_engine.h`, `policy_engine.cpp`).

#### Task 2.3: SNTP Real-Time Clock & Bedtime Schedules
- **Description:** Implement SNTP client syncing with `bd.pool.ntp.org` for Bangladesh Standard Time (UTC+6). Implement minute-of-day bedtime schedule evaluator (`current_min >= start_min || current_min < end_min`).
- **Acceptance Criteria:**
  - Device clock synchronizes within 3 seconds of Wi-Fi connection.
  - When bedtime is active, protected child devices receive `0.0.0.0` for all non-essential domains.
- **Verification:** Set mock bedtime matching current system time; verify child device blocked while parent phone remains unblocked.
- **Estimated Scope:** S (2 files: `time_manager.h`, `time_manager.cpp`).

#### Checkpoint 2: Policy & Schedule Verification
- [ ] Blacklist rules persist and match efficiently.
- [ ] Bedtime schedules activate and deactivate on time.
- [ ] Filesystem survives power-loss torture test.

---

### Phase 3: Micro REST API & mDNS Discovery

#### Task 3.1: Micro REST Server & System Endpoints
- **Description:** Implement embedded HTTP server on Core 1 listening on port 80. Implement `GET /api/v1/health` and `GET /api/v1/system/info` with JSON serialization.
- **Acceptance Criteria:**
  - Responds with valid JSON containing uptime, free heap, firmware version, and model `NetNest Lite (ESP32)`.
  - HTTP responses do not introduce jitter or packet loss on Core 0 DNS processing.
- **Verification:** `curl http://<esp32-ip>/api/v1/health` returns HTTP 200 with valid JSON.
- **Estimated Scope:** M (2 files: `rest_server.h`, `rest_server.cpp`).

#### Task 3.2: Device Management & Toggle Endpoints
- **Description:** Implement `GET /api/v1/devices`, `PUT /api/v1/devices/{ip}/toggle`, and `PUT /api/v1/devices/{ip}` (friendly name and bedtime hours). Persist mutations to LittleFS.
- **Acceptance Criteria:**
  - Toggling device state via REST API instantly updates Core 0 filtering state in < 1 millisecond.
  - Modified friendly names and toggles survive reboot.
- **Verification:** Call `PUT /api/v1/devices/192.168.0.105/toggle` with `{"protection_enabled": true}`; verify phone blocked immediately.
- **Estimated Scope:** M (2 files: `api_devices.h`, `api_devices.cpp`).

#### Task 3.3: Custom Domain Policy Endpoints
- **Description:** Implement `GET /api/v1/policies`, `POST /api/v1/policies` (add domain), and `DELETE /api/v1/policies/{domain}`.
- **Acceptance Criteria:**
  - Added domains take effect immediately without requiring reboot.
  - Duplicate domains are rejected with HTTP 409 or ignored gracefully.
- **Verification:** Add `roblox.com` via POST; verify `roblox.com` blocked on child phone within 1 second.
- **Estimated Scope:** S (2 files: `api_policies.h`, `api_policies.cpp`).

#### Task 3.4: mDNS Service Discovery Daemon
- **Description:** Configure mDNS responder advertising `_netnest._tcp.local.` on port 80 with TXT records: `model=NetNest Lite`, `flavor=esp32`, `fw=1.0.0`.
- **Acceptance Criteria:**
  - Advertises cleanly on the local LAN.
  - Discovered by Android `NsdManager` in < 2 seconds.
- **Verification:** Run `avahi-browse -r _netnest._tcp` or test via Android Companion App discovery scan.
- **Estimated Scope:** S (1 file: `mdns_service.cpp`).

#### Checkpoint 3: End-to-End API & Discovery
- [ ] All REST endpoints tested and documented.
- [ ] mDNS discovery verified on Android.
- [ ] Mutex locking verified between Core 0 and Core 1.

---

### Phase 4: Android Companion App Integration

#### Task 4.1: BoxFlavor Domain & Network Model
- **Description:** Add `BoxFlavor` enum (`LINUX_PRO`, `ESP32_LITE`) to `:core:model`. Update `ConnectBoxViewModel` and `NsdDiscoveryDataSource` to extract `flavor` from mDNS TXT records or `/api/v1/system/info`.
- **Acceptance Criteria:**
  - Android app correctly categorizes connected box as `ESP32_LITE` or `LINUX_PRO`.
  - Stored in Room/DataStore as active appliance flavor.
- **Verification:** Automated unit test in `ConnectBoxViewModelTest`.
- **Estimated Scope:** S (3 files in `:core:model`, `:data:discovery`).

#### Task 4.2: Retrofit Service Adapter for Lite Endpoints
- **Description:** Ensure `:core:network` BoxApiService covers NetNest Lite endpoints (`/api/v1/devices/{ip}/toggle`, etc.) with proper JSON DTO mapping.
- **Acceptance Criteria:**
  - Retrofit client serializes and deserializes Lite payloads cleanly.
  - Token authentication header passed consistently.
- **Verification:** Unit tests with MockWebServer asserting request URLs and payload formats.
- **Estimated Scope:** S (3 files in `:core:network`).

#### Task 4.3: Streamlined M3 Expressive Device Toggle List
- **Description:** Update `DevicesScreen` / `FamilyScreen` in presentation layer to display an M3 Expressive Switch per device when in Lite mode.
- **Acceptance Criteria:**
  - Immediate optimistic UI update when parent flips switch.
  - Snackbars display on error or offline.
  - Accessible touch targets (>= 48dp).
- **Verification:** Compose UI tests asserting switch state changes.
- **Estimated Scope:** M (3 files in `:feature:devices`).

#### Task 4.4: Quick-Add Blocked Domain Chips
- **Description:** In `PoliciesScreen`, add horizontal scrollable chips for 1-tap blocking of high-frequency services (`+ Block TikTok`, `+ Block YouTube`, `+ Block Facebook`, `+ Block Roblox`, `+ Block Adult Sites`).
- **Acceptance Criteria:**
  - Tapping a chip calls `AddBlockedDomainUseCase` and appends domain bundle to active rules.
  - Already-blocked services display as active/selected chips.
- **Verification:** Compose UI preview and unit test in `PoliciesViewModelTest`.
- **Estimated Scope:** S (2 files in `:feature:policies`).

#### Checkpoint 4: Android App Integration Verified
- [ ] Android companion app automatically pairs with ESP32.
- [ ] 1-tap device toggle works in real-time.
- [ ] Quick-add domain chips work seamlessly.

---

### Phase 5: Hardware Packaging & Commercial Production

#### Task 5.1: 3D CAD Enclosure & Tooling
- **Description:** Design snap-fit plastic enclosure (65mm x 45mm x 20mm) with ventilation slots, USB-C/Micro-USB cutout, and light pipe for status LED. Export STL for 3D printing and STEP for injection mold tooling.
- **Acceptance Criteria:**
  - Tight friction/snap fit without requiring screws.
  - Protects internal electronics while dissipating heat under ambient 35°C Dhaka temperatures.
- **Verification:** 3D print sample fit check with ESP32 board.
- **Estimated Scope:** M (CAD models and production drawings).

#### Task 5.2: Automated Production Flashing Jig & QA Script
- **Description:** Develop Python flashing script (`flash_device.py`) that flashes bootloader, partition table, LittleFS image, and application binary via USB in < 15 seconds. Generates unique device serial number and default admin passcode sticker.
- **Acceptance Criteria:**
  - 1-click automated flash and automated hardware self-test (Wi-Fi scan, flash read/write, LED check).
  - Operator receives GREEN (Pass) or RED (Fail) audio/visual indicator.
- **Verification:** Run batch flashing on 10 consecutive boards; verify 100% pass rate.
- **Estimated Scope:** S (1 script: `scripts/flash_and_test.py`).

#### Task 5.3: Packaging, Bilingual Manual & Retail Box
- **Description:** Design 10cm x 10cm branded kraft packaging box, bilingual (Bangla + English) quick-start card with 3-step illustrated setup guide, and app download QR code sticker.
- **Acceptance Criteria:**
  - Professional, consumer-grade packaging suitable for retail stores and online e-commerce.
  - Clear router DNS setup instructions in Bengali and English.
- **Verification:** Printed physical mockups reviewed and approved.
- **Estimated Scope:** S (Print-ready PDF/Illustrator files).

#### Checkpoint 5: Ready for Commercial Launch at ৳999
- [ ] 100 pilot units assembled, flashed, and quality-verified.
- [ ] Packaging and manuals printed.
- [ ] Android companion app released with NetNest Lite support.
