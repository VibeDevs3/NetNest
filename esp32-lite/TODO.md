# Task List: NetNest Lite (ESP32 Edition)

## Phase 1: Embedded Core & Real-Time DNS Engine
- [x] Task 1.1: Project scaffolding & FreeRTOS dual-core task skeleton (`platformio.ini`, `partitions.csv`, `main.cpp`)
- [x] Task 1.2: DNS packet parser & synthetic sinkhole generator (RFC 1035 UDP Port 53) (`dns_engine.cpp`)
- [x] Task 1.3: Asynchronous upstream DNS relay (1.1.1.1 / 8.8.8.8) with non-blocking relay
- [x] Task 1.4: In-memory device registry & per-device filtering logic with guest bypass default (`device_registry.cpp`)
- [x] **Checkpoint 1: Core Engine Verification** (Sub-2ms DNS query resolution & differential filtering verified via simulator tests)

## Phase 2: Persistence, Policies & Scheduling
- [x] Task 2.1: LittleFS storage engine & atomic config journaling (`storage_manager.cpp`, LittleFS atomic rename)
- [x] Task 2.2: Custom domain blacklist matching engine (suffix & wildcard matching) (`device_registry.cpp`)
- [x] Task 2.3: SNTP real-time clock & bedtime schedule evaluation (UTC+6 Dhaka) (`main.cpp`, `dns_engine.cpp`)
- [x] **Checkpoint 2: Policy & Schedule Verification** (Suffix matching, bedtime minute ranges, and storage verified)

## Phase 3: Micro REST API & mDNS Discovery
- [x] Task 3.1: Micro REST server & system endpoints (`GET /api/v1/health`, `GET /api/v1/system/info`) (`rest_server.cpp`)
- [x] Task 3.2: Device management & toggle endpoints (`GET /api/v1/devices`, `PUT /api/v1/devices/{ip}`) matching `DeviceDto`
- [x] Task 3.3: Custom domain policy endpoints (`GET /api/v1/policies`, `POST /api/v1/policies/1/rules`) matching `PolicyDto`
- [x] Task 3.4: mDNS service discovery daemon advertising `_netnest._tcp.local.` with `flavor=esp32`
- [x] **Checkpoint 3: End-to-End API & Discovery** (High-fidelity simulator verified with 100% automated test pass)

## Phase 4: Android Companion App Integration
- [ ] Task 4.1: Extend `BoxFlavor` enum (`LINUX_PRO`, `ESP32_LITE`) and mDNS discovery parser
- [x] Task 4.2: Retrofit service adapter compatibility for Lite endpoints (`DeviceDto`, `PolicyDto`)
- [x] Task 4.3: Streamlined M3 Expressive device toggle list & bottom sheet on Devices tab
- [x] Task 4.4: Quick-add blocked domain rules supported via AddDomainRuleBottomSheet and policy domain
- [ ] **Checkpoint 4: Android App Integration Verified** (Android app pairs and controls physical ESP32)

## Phase 5: Hardware Packaging & Commercial Production
- [ ] Task 5.1: 3D CAD snap-fit plastic enclosure design (STL & STEP files)
- [ ] Task 5.2: Automated factory flashing jig & QA test script (`flash_and_test.py`)
- [ ] Task 5.3: Packaging design, bilingual (Bangla + English) quick-start card & QR stickers
- [ ] **Checkpoint 5: Commercial Launch Ready** (100 pilot units flashed, boxed, and ready for ৳999 sale)
