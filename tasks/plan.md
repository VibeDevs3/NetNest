# Implementation Plan: Commercial-Grade DNS Engine for NetNest Lite (ESP32 Firmware)

## Overview
Elevate NetNest Lite's DNS blocking engine from a basic UDP port 53 suffix matcher into a commercial-grade, leak-proof parental control DNS filter running on bare-metal ESP32 FreeRTOS/lwIP. The implementation targets the user's real physical ESP32 board and mirrors all behavior in the test simulator.

## Key Deficiencies Resolved
1. **Dual-Stack IPv6 & HTTPS/SVCB Leakage**: Previously returned a 4-byte `A` record for all query types. Now returns `0.0.0.0` for Type A (1), `::` (16 bytes) for Type AAAA (28), and `NODATA (NOERROR)` for Type HTTPS (65)/SVCB (64).
2. **Encrypted DNS & Private Relay Bypass**: Hardcodes RFC-compliant canary domain triggers:
   - `use-application-dns.net` -> NXDOMAIN (Forces Firefox & Chromium to disable DoH and use network DNS).
   - `mask.icloud.com` & `mask-h2.icloud.com` -> NXDOMAIN (Forces iOS/macOS Safari to disable iCloud Private Relay on local Wi-Fi).
   - Blocks known public DoH resolver domains (`cloudflare-dns.com`, `dns.google`, etc.) on child devices.
3. **Strict SafeSearch Enforcement**: Automatically intercepts search engine queries from protected child devices and rewrites A/AAAA records to official SafeSearch VIPs:
   - Google (`*.google.*`) -> `216.239.38.120` / `2001:4860:4806::78`
   - Bing (`bing.com`, `www.bing.com`) -> `204.79.197.220` / `2620:1ec:c11::200`
   - DuckDuckGo (`duckduckgo.com`) -> `52.142.124.215`
   - YouTube (`youtube.com`, `m.youtube.com`) -> `216.239.38.119` (when not globally blocked)
4. **Resilient Dual Upstream with Transaction ID Matching**: Replaces the single 80ms timeout with primary (`1.1.1.1`) and secondary (`1.0.0.1` / `8.8.8.8`) upstream servers, 500ms non-blocking timeout, and strict transaction ID verification to prevent query cross-talk.
5. **Turnkey Binary Generation**: Automatically builds and stages `esp32-lite/bin/firmware.bin` so the user can flash their physical board in 1 click.

---

## Task Breakdown

### Phase 1: ESP32 Firmware Core Engine Overhaul (`esp32-lite/firmware/`)
- [ ] Task 1.1: Update `dns_engine.h` with QTYPE constants (`A`, `AAAA`, `HTTPS`, `SVCB`), upstream failover endpoints, and SafeSearch helper declarations.
- [ ] Task 1.2: Implement multi-type sinkhole response (`sendSinkholeResponse`) supporting `A` (`0.0.0.0`), `AAAA` (`::`), and `HTTPS/SVCB` (`NODATA/NOERROR`).
- [ ] Task 1.3: Implement canary domain detection and `sendNxdomainResponse` for `use-application-dns.net`, `mask.icloud.com`, and `mask-h2.icloud.com`.
- [ ] Task 1.4: Implement SafeSearch detection and IP rewrite response (`sendSafeSearchResponse`) for Google, Bing, DuckDuckGo, and YouTube.
- [ ] Task 1.5: Upgrade upstream relay (`relayToUpstream`) with dual upstream IPs (`1.1.1.1`, `1.0.0.1`), 500ms non-blocking timeout, and transaction ID matching.

### Phase 2: PlatformIO Compilation & Production Binary Refresh
- [ ] Task 2.1: Compile ESP32 firmware using `python -m platformio run -d esp32-lite/firmware`.
- [ ] Task 2.2: Copy newly generated `firmware.bin` to `esp32-lite/bin/firmware.bin`.
- [ ] Task 2.3: Verify flash readiness with `python esp32-lite/flash.py --help`.

### Phase 3: Simulator Parity & Automated Verification
- [ ] Task 3.1: Update `esp32-lite/simulator/netnest_lite_sim.py` with multi-type sinkholing, canary NXDOMAIN, SafeSearch rewrites, and dual upstream relay.
- [ ] Task 3.2: Expand `esp32-lite/simulator/test_sim.py` with comprehensive test suite for multi-type sinkholing, canary domains, SafeSearch, and subdomain matching.
- [ ] Task 3.3: Execute simulator tests to verify 100% pass rate.

### Phase 4: Documentation & Status Updates
- [ ] Task 4.1: Update `CURRENT_STATUS.md`, `CHANGELOG.md`, and `esp32-lite/README.md`.
- [ ] Task 4.2: Supply step-by-step physical hardware flashing instructions for the user's ESP32 board.
