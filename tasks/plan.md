# Implementation Plan: Commercial-Grade Device Discovery & Exact Model Identification

## Overview

NetNest currently produces crude, low-confidence device labels (such as `6.5.3` for an LG Smart TV or `Android Phone (I6OF61RW)` for a Google Pixel 9). Commercial routers (eero, Google Nest Wifi, UniFi, ASUS) discover exact device models (e.g. `Google Pixel 9`, `LG webOS OLED TV`, `Ovi-PC`) using a multi-protocol discovery and fingerprinting engine.

This plan details how NetNest adopts these commercial discovery technologies directly on our Debian Linux appliance (LAN-connected, local-first) without requiring gateway replacement or third-party cloud dependencies.

---

## Architecture & Technology Vectors

```mermaid
flowchart TD
    subgraph Multi-Vector Local Probing
        V1["SSDP / UPnP (UDP 1900)<br/>XML Descriptors"] --> Engine
        V2["mDNS / Bonjour (UDP 5353)<br/>All Service TXT Records"] --> Engine
        V3["NetBIOS / NBNS (UDP 137)<br/>Node Status Queries"] --> Engine
        V4["Expanded IEEE OUI Registry<br/>Top 350+ Consumer Brands"] --> Engine
        V5["Passive DHCP Sniffing (UDP 67)<br/>Option 12 Hostname & Option 60"] --> Engine
        V6["DNS Query Telemetry<br/>AdGuard Telemetry Signatures"] --> Engine
    end
    Engine["Commercial Fingerprint Engine<br/>(device_discovery_service.py)"] --> DB[("SQLite Database<br/>devices table")]
    DB --> API["FastAPI /api/v1/devices"]
    API --> Android["Android App (Pixel 9)<br/>M3 Expressive Device Cards & Sheets"]
```

### 1. Protocols to Implement
1. **Universal mDNS Service Harvesting (`harvest_mdns_services`)**:
   - Harvest TXT and PTR records across all discovered services: `_adb._tcp` (reveals `given_name=Pixel 9`, `name=Pixel 9`, `serial=...`), `_googlecast._tcp` (`md=`, `fn=`), `_airplay._tcp`, `_raop._tcp`, `_apple-mobdev2._tcp`, `_companion-link._tcp`, `_device-info._tcp` (`model=`), `_ipp._tcp` / `_printer._tcp`, `_spotify-connect._tcp`.
   - Universally parse keys: `given_name`, `name`, `model`, `md`, `fn`, `model_name`.
2. **Resilient SSDP / UPnP XML Descriptor Extraction (`probe_upnp_devices`)**:
   - Send multicast `M-SEARCH` for both `ssdp:all` and `upnp:rootdevice`.
   - Prefer `<friendlyName>` and `<modelName>` over `<modelNumber>`.
   - Add version-string rejection: Never let software build numbers like `6.5.3` or `1.0.0` override hardware model names.
3. **NetBIOS Node Status Prober (`probe_netbios_names`)**:
   - Send 50-byte NBNS query to UDP port 137 for active IP addresses to discover Windows desktop/laptop hostnames (`OVI-PC`, `DESKTOP-XXXXX`) without authentication.
4. **Comprehensive Offline IEEE OUI Registry (`VENDOR_OUIS`)**:
   - Expand from 20 entries to 350+ curated consumer hardware prefixes (Google, Apple, Samsung, LG, Sony, Xiaomi, Microsoft, Amazon, Roku, Nintendo, HP, Dell, Lenovo, Intel, Realtek).
5. **Passive DHCP Broadcast Listener (`dhcp_listener_service.py`)**:
   - Lightweight daemon listening on UDP port 67 for incoming DHCP `DISCOVER` and `REQUEST` broadcasts, extracting Option 12 (Hostname) and Option 60 (Vendor Class Identifier).
6. **Self-Healing Name & Custom Name Logic (`is_auto_generated_name` & `classify_device`)**:
   - Treat version strings (`6.5.3`), `Android Phone (*)`, `Mobile Device (*)`, `Device (*)` as auto-generated.
   - Clear legacy corrupted `custom_name` entries that matched auto-generated strings so high-confidence model names replace them.

---

## Phase Breakdown

### Phase 1: Engine Foundation & Multi-Protocol Discovery Probers
- [ ] **Task 1.1:** Expand `harvest_mdns_services` in `device_discovery_service.py` to harvest all mDNS service types (`_adb._tcp`, `_googlecast`, `_airplay`, `_companion-link`, `_device-info`, `_ipp`) and parse universal TXT attributes (`given_name`, `name`, `model`, `md`, `fn`).
- [ ] **Task 1.2:** Enhance `probe_upnp_devices` in `device_discovery_service.py` with multi-target discovery (`ssdp:all`, `upnp:rootdevice`) and sanitize model fields (reject version strings like `6.5.3`).
- [ ] **Task 1.3:** Implement `probe_netbios_names(ips)` via lightweight UDP socket (port 137) to capture Windows computer names.
- [ ] **Task 1.4:** Expand `VENDOR_OUIS` dictionary with 350+ top consumer electronics prefixes.

### Phase 2: Classification Engine Overhaul & Self-Healing Database
- [ ] **Task 2.1:** Overhaul `classify_device()` with clear confidence tiers (SSDP = 1.0, mDNS Model = 0.95, NetBIOS = 0.90, DHCP = 0.85, OUI = 0.70, DNS Telemetry = 0.65).
- [ ] **Task 2.2:** Update `is_auto_generated_name()` to recognize version patterns, `Android Phone (*)`, and generic tokens.
- [ ] **Task 2.3:** Implement database self-healing: purge auto-generated `custom_name` locks so real models automatically upgrade existing records in SQLite.
- [ ] **Task 2.4:** Implement passive DHCP option listener (`dhcp_sniffer.py`) in background service to catch real-time connection hostnames (Option 12).

### Phase 3: Automated Testing & Backend Verification
- [ ] **Task 3.1:** Write unit tests in `test_device_discovery_service.py` covering:
  - Pixel 9 identification via mDNS `_adb._tcp` TXT records.
  - LG TV identification via UPnP XML with version-number rejection.
  - Windows PC identification via NetBIOS.
  - OUI vendor resolution across consumer brands.
  - Self-healing upgrade of auto-generated device names.
- [ ] **Task 3.2:** Run pytest test suite and ensure 100% pass rate.

### Phase 4: Debian VM Deployment & Real Subnet Verification
- [ ] **Task 4.1:** Deploy updated backend service to Debian VM (`192.168.0.171`).
- [ ] **Task 4.2:** Trigger discovery on the VM and verify SQLite records upgrade:
  - `192.168.0.128` resolves to `Google Pixel 9` (Smartphone).
  - `192.168.0.196` resolves to `LG webOS Smart TV` (Smart TV).
  - `192.168.0.147` resolves to `Ovi-PC` / `Realtek PC` (Computer).
  - `192.168.0.117` resolves to `Xiaomi Device` (Smartphone / IoT).

### Phase 5: Android Companion App Verification & Physical Device Acceptance
- [ ] **Task 5.1:** Verify Android UI reflects updated model names in Devices screen, Child Assignment dialogs, and Device Details bottom sheet.
- [ ] **Task 5.2:** Build `:app:assembleDebug` and install on physical Pixel 9 (`4C050DLAQ001CY`).
- [ ] **Task 5.3:** Dump UI hierarchy and capture screenshot on Pixel 9 to verify visual rendering of exact device models.
- [ ] **Task 5.4:** Update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`, `TODO.md`), commit atomically, and push to git.
