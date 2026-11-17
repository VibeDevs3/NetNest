# Implementation Plan: Commercial-Grade In-App Setup & Network Hand-Off for NetNest Lite & One

## 1. Overview & Goal
Deliver a best-in-class, consumer-grade onboarding and provisioning experience for **NetNest Lite** (ESP32 Wi-Fi) and **NetNest One** (Linux Ethernet).
Eliminate all confusion, captive portal mismatches, broken dashboard states, and premature `192.168.4.1` pairing.

---

## 2. Root Cause Analysis
1. **Hotspot Misidentification**: When connected to `NetNest-Lite-Setup` (`192.168.4.1`), `ConnectBoxViewModel` treated `192.168.4.1` like a permanent appliance on the home network, prompting only for an Admin Passcode (`SECURE_NEW_BOX`).
2. **Missing Wi-Fi Credentials**: The app never collected or transmitted home Wi-Fi credentials to the ESP32. The ESP32 remained stuck in SoftAP mode with no home router or internet access.
3. **Dead Dashboard URL**: The app committed `http://192.168.4.1/api/v1/` to DataStore. When the phone switched back to home Wi-Fi, `192.168.4.1` was unreachable, rendering the dashboard completely inoperable.
4. **Portal Disconnect**: The web portal at `http://192.168.4.1/setup` asked for Wi-Fi + Password + Passcode, while the app asked only for Passcode, creating massive UX friction and confusion for non-technical parents.

---

## 3. Commercial UX Architecture (The 4-Step Gold Standard)

```
┌────────────────────────────────────────────────────────────────────────┐
│                        ANDROID COMPANION APP                           │
├────────────────────────────────────────────────────────────────────────┤
│ STEP 1: APPLIANCE SELECTION & HOTSPOT DETECTION                        │
│   - Tabs: [ NetNest One (Ethernet) ]  |  [ NetNest Lite (Wi-Fi) ]      │
│   - NetNest Lite shows 1-tap: "Set Up NetNest Lite"                    │
│   - If phone is on NetNest-Lite-Setup (192.168.4.1), auto-advance!     │
├────────────────────────────────────────────────────────────────────────┤
│ STEP 2: UNIFIED IN-APP PROVISIONING SCREEN (PROVISION_LITE_WIFI)       │
│   - Auto-scans 2.4 GHz Wi-Fi networks from ESP32 (/api/v1/wifi/scan)   │
│   - Network Picker (SSID, Signal RSSI icon, Lock icon, Refresh)        │
│   - Wi-Fi Password Input (with show/hide eye toggle)                   │
│   - Admin Passcode Creation (4-8 digits + confirmation matching)       │
│   - Action: "Connect NetNest Lite"                                     │
├────────────────────────────────────────────────────────────────────────┤
│ STEP 3: DUAL CREDENTIAL DISPATCH & REBOOT HAND-OFF                     │
│   - Sends Admin Passcode -> POST /api/v1/auth/setup                    │
│   - Sends Wi-Fi Credentials -> POST /api/v1/system/wifi                │
│   - ESP32 saves to LittleFS and initiates clean reboot to join home AP │
├────────────────────────────────────────────────────────────────────────┤
│ STEP 4: NETWORK HAND-OFF & AUTO-DISCOVERY (LITE_CONNECTING_WAIT)       │
│   - Reassuring M3 Expressive waiting screen:                           │
│       "NetNest Lite is connecting to [Selected Wi-Fi]..."              │
│       "Please ensure your phone is connected to [Selected Wi-Fi]"      │
│   - Background polling on home LAN (mDNS _netnest._tcp / subnet sweep) │
│   - Discovers NetNest Lite at REAL Home LAN IP (e.g. 192.168.1.105)    │
│   - Auto-logs in with the created Passcode                             │
│   - Commits REAL Home LAN IP to DataStore (NEVER 192.168.4.1)          │
│   - Transitions straight to active Home Dashboard!                     │
│   - 45s Graceful Timeout with troubleshooting & manual IP fallback     │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Implementation Steps

### Phase 1: Hardening Firmware & APIs
- **Task 1.1**: In `esp32-lite/firmware/src/rest_server.cpp`, update `GET /api/v1/system/info` to explicitly report `is_setup_mode: true/false`, `wifi_connected: true/false`, and correct `lan_ip` (SoftAP IP when in setup mode).
- **Task 1.2**: In `esp32-lite/simulator/netnest_lite_sim.py`, mirror `is_setup_mode` in system info and ensure simulator tests validate this contract.

### Phase 2: DataStore & Host Provider Safeguards
- **Task 2.1**: In `DataStoreAppSettingsRepository.kt`, reject storing `192.168.4.1` in `setBoxBaseUrl()` and purge any existing `192.168.4.1` in `boxBaseUrl` flow to instantly heal any previously broken state.

### Phase 3: Domain & ViewModel Provisioning Engine
- **Task 3.1**: Add `SetupWizardStep.PROVISION_LITE_WIFI` and `SetupWizardStep.LITE_CONNECTING_WAIT` to `ConnectBoxUiState.kt`.
- **Task 3.2**: In `ConnectBoxViewModel.kt`:
  - When candidate URL is `192.168.4.1` or in setup mode, route directly to `PROVISION_LITE_WIFI` (never to `SECURE_NEW_BOX`).
  - Implement `submitLiteProvisioning()`: calls `setupLocalAdminUseCase()` followed by `configureWifiUseCase()`.
  - Implement `startLiteHandOffDiscovery(targetSsid, passcode)`: transitions to `LITE_CONNECTING_WAIT`, polls mDNS/LAN discovery on home network, logs in with the created passcode, saves the real home IP, and saves connection.
  - Implement retry/troubleshooting actions if discovery times out.

### Phase 4: M3 Expressive UI Implementation
- **Task 4.1**: In `ConnectBoxScreen.kt`, implement `LiteProvisioningSection`:
  - Full-screen wizard step (replacing cramped bottom sheet).
  - Scanned Wi-Fi network selector dropdown with signal bars & security lock.
  - Wi-Fi password input.
  - Admin Passcode & Confirm Passcode fields.
  - Primary button: "Connect NetNest Lite".
- **Task 4.2**: In `ConnectBoxScreen.kt`, implement `LiteConnectingWaitSection`:
  - M3 expressive loading animation (pulsing shield/Wi-Fi).
  - Clear step progression (Credentials Sent -> Box Joining Wi-Fi -> Discovering on Home Network).
  - Clear prompt for parents to switch phone to the home Wi-Fi.
  - Troubleshooting error state with "Try Again" and "Connect Manually" if timeout occurs.
- **Task 4.3**: Add all required English string resources in `values/strings.xml`.

### Phase 5: Verification, Tests & Flashing
- **Task 5.1**: Update and run Python simulator tests (`test_sim.py`).
- **Task 5.2**: Update and run Android unit tests (`ConnectBoxViewModelTest.kt`).
- **Task 5.3**: Recompile firmware with PlatformIO and reflash ESP32 on `COM6`.
- **Task 5.4**: Recompile Android debug APK (`./gradlew assembleDebug`).
- **Task 5.5**: Update documentation and provide physical device acceptance guide.
