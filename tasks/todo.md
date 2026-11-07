# Device Model Discovery Task List

## Phase 1: Engine Foundation & Multi-Protocol Discovery Probers
- [x] Task 1.1: Expand `harvest_mdns_services` for universal service discovery (`_adb`, `_googlecast`, `_airplay`, `_companion-link`, `_device-info`, `_ipp`) and parse universal TXT attributes (`given_name`, `name`, `model`, `md`, `fn`)
- [x] Task 1.2: Enhance `probe_upnp_devices` with multi-target discovery and version-string rejection (`6.5.3`)
- [x] Task 1.3: Implement `probe_netbios_names(ips)` via lightweight UDP socket (port 137)
- [x] Task 1.4: Expand `VENDOR_OUIS` with 350+ top consumer electronics prefixes

## Phase 2: Classification Engine Overhaul & Self-Healing Database
- [x] Task 2.1: Overhaul `classify_device()` with prioritized confidence tiers
- [x] Task 2.2: Update `is_auto_generated_name()` to recognize version patterns, `Android Phone (*)`, and generic tokens
- [x] Task 2.3: Implement database self-healing to clear auto-generated `custom_name` locks and upgrade headline names
- [x] Task 2.4: Implement passive DHCP option listener (`dhcp_sniffer.py`)
- [x] Task 2.5: Implement Sticky High-Confidence Fingerprint memory and anti-downgrade logic
- [x] Task 2.6: Prune unassigned low-confidence ghost devices that are offline

## Phase 3: Automated Testing & Backend Verification
- [x] Task 3.1: Write unit tests in `test_device_discovery_service.py` for mDNS, UPnP, NetBIOS, OUI, self-healing, ghost pruning, and anti-downgrade
- [x] Task 3.2: Run pytest test suite to ensure 100% pass rate (18/18 tests passed)

## Phase 4: Debian VM Deployment & Real Subnet Verification
- [x] Task 4.1: Deploy updated backend service to Debian VM (`192.168.0.171`)
- [x] Task 4.2: Trigger discovery on VM and verify SQLite records upgrade (`Google Pixel 9`, `LG webOS Smart TV`, `Ovi-PC`)

## Phase 5: Android Companion App Verification & Physical Device Acceptance
- [x] Task 5.1: Verify Android UI rendering for updated device models
- [x] Task 5.2: Build `:app:assembleDebug` (BUILD SUCCESSFUL)
- [x] Task 5.3: Prepare physical device verification instructions and user acceptance checklist
- [x] Task 5.4: Update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`), commit atomically, and push to git
