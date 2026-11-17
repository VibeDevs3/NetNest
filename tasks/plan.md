# Implementation Plan: Commercial In-App Setup, Appliance Disambiguation & Hardened Lifecycle for NetNest Lite and NetNest One

## 1. Overview & Objective
Deliver a unified, consumer-grade In-App Setup flow for non-technical parents (Bangladesh & global) across both **NetNest One** (Linux Ethernet appliance) and **NetNest Lite** (ESP32 Wi-Fi appliance).
Resolve all 5 identified architectural and UX defects across firmware and Android companion code so that users never get trapped in browser captive portals, never encounter HTTP 501 errors, and never experience unauthenticated box pairing.

---

## 2. Problem Statement & Audit Findings

### Issue 1: Premature DataStore Commit in `ConnectBoxViewModel.kt`
- **Behavior**: Tapping a discovered box in the radar list writes `box_base_url` and `box_flavor` to DataStore immediately. If the user presses Back or exits before entering/creating a passcode, `MainScreen.kt` evaluates `boxBaseUrl != null` and displays the `Home` and `More` tabs for an unauthenticated box.
- **Root Cause**: `appSettingsRepository.setBoxBaseUrl()` and `setBoxFlavor()` are called at line 387 of `ConnectBoxViewModel.kt` prior to passcode authentication.
- **Resolution**: Retain the candidate box and flavor in transient UI state (`ConnectBoxUiState`). Only persist to DataStore inside `submitCreatePasscode()` and `submitEnterPasscode()` *after* `loginLocalAdminUseCase()` succeeds.

### Issue 2: HTTP 501 Not Implemented on Passcode Login (NetNest Lite)
- **Behavior**: When submitting a newly created passcode or logging in, the UI displays *"Incorrect passcode. Please check and try again"*, caused by an underlying `HTTP 501 Not Implemented`.
- **Root Cause**: `AuthApi.kt:login()` uses `@FormUrlEncoded`. In `ESPAsyncWebServer`, form-urlencoded POST requests set `_isPlainPost = true` and bypass `onBody`, invoking `onRequest`. In `rest_server.cpp`, `onRequest` was registered as an empty lambda `[](AsyncWebServerRequest *request) {}` that sent no response, triggering `ESPAsyncWebServer`'s automatic fallback: `501 Not Implemented: Handler did not handle the request`.
- **Resolution**: Extract `request->getParam("password", true)` inside `onRequest` in `rest_server.cpp` to seamlessly handle `application/x-www-form-urlencoded` payloads alongside JSON in `onBody`.

### Issue 3: Hardware Setup Guide Hardcodes Ethernet for NetNest Lite
- **Behavior**: `HardwareSetupGuideSection` in `ConnectBoxScreen.kt` instructs users to plug an Ethernet cable into their NetNest Box and router LAN port. NetNest Lite (ESP32) has **no physical Ethernet port**; it connects over 2.4 GHz Wi-Fi. Non-technical parents are confused looking for a non-existent port.
- **Resolution**: Add an adaptive appliance toggle (`NetNest One (Ethernet)` vs `NetNest Lite (Wi-Fi)`) rendering hardware-accurate setup steps.

### Issue 4: Hardcoded "NetNest One" Title in Box Profile Screen
- **Behavior**: When connected to NetNest Lite, `BoxProfileScreen` topbar displays `"NetNest One"`.
- **Root Cause**: Topbar uses `stringResource(R.string.box_profile_title)`, ignoring `uiState.boxName` (which contains `"NetNest Lite"`).
- **Resolution**: Bind topbar title dynamically to `uiState.boxName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.box_profile_title)`.

### Issue 5: Incomplete Factory Reset on NetNest Lite
- **Behavior**: Factory reset clears policies and devices, but leaves `/config/wifi.json` intact. The ESP32 restarts and reconnects to the old Wi-Fi instead of reverting to the out-of-the-box `NetNest-Lite-Setup` hotspot. Additionally, synchronous `delay(500); ESP.restart();` inside the async callback can tear down the TCP socket before the HTTP 200 packet flushes.
- **Resolution**: Add `LittleFS.remove("/config/wifi.json")` in `POST /api/v1/system/factory-reset` and schedule a deferred FreeRTOS reboot task (`vTaskDelay(pdMS_TO_TICKS(1200)); ESP.restart();`).

### Strategic UX Upgrade: Native In-App Wi-Fi Provisioning
- Enable parents to scan, select, and connect NetNest Lite to their home Wi-Fi directly inside the NetNest Android app (using `/api/v1/system/wifi/scan` and `POST /api/v1/system/wifi`), keeping the captive portal web page strictly as an emergency zero-app fallback.

---

## 3. Technical Architecture & Component Interaction

```
┌────────────────────────────────────────────────────────────────────────┐
│                        ANDROID COMPANION APP                           │
├────────────────────────────────────────────────────────────────────────┤
│ 1. ConnectBoxScreen:                                                  │
│    - Tab Toggle: [ NetNest One (LAN) ]  |  [ NetNest Lite (Wi-Fi) ]    │
│    - Lite Flow: Detects NetNest-Lite-Setup -> Native Wi-Fi Modal       │
│                                                                        │
│ 2. ConnectBoxViewModel:                                                │
│    - candidateBox held in UI state (DataStore UNTOUCHED)               │
│    - In-App Wi-Fi Scan -> GET /api/v1/system/wifi/scan                 │
│    - Submit Wi-Fi + Passcode -> POST /system/wifi + POST /auth/setup   │
│    - On Login Success -> Commit to DataStore & open Dashboard          │
│                                                                        │
│ 3. BoxProfileScreen:                                                   │
│    - Topbar dynamically reflects uiState.boxName                       │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ HTTP REST (Port 80)
┌───────────────────────────────────▼────────────────────────────────────┐
│                      NETNEST LITE FIRMWARE (ESP32)                     │
├────────────────────────────────────────────────────────────────────────┤
│ 1. rest_server.cpp:                                                    │
│    - POST /api/v1/auth/login: handles form-urlencoded & JSON           │
│    - POST /api/v1/system/factory-reset: wipes wifi.json + deferred task│
│    - GET /api/v1/system/wifi/scan: async background network scan       │
│ 2. LittleFS:                                                           │
│    - Wiped completely on factory reset -> Boots to NetNest-Lite-Setup  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Implementation Steps

### Phase 1: ESP32 Firmware Fixes & Simulator Parity
- **Task 1.1**: Update `POST /api/v1/auth/login` in `rest_server.cpp` to support `application/x-www-form-urlencoded` inside `onRequest`.
- **Task 1.2**: Update `POST /api/v1/system/factory-reset` in `rest_server.cpp` to delete `/config/wifi.json` and use deferred FreeRTOS task.
- **Task 1.3**: Update `esp32-lite/simulator/netnest_lite_sim.py` to mirror form-urlencoded login and factory reset behavior.
- **Task 1.4**: Add automated tests to `test_sim.py` verifying form-urlencoded login and factory reset.

### Phase 2: Android Data & Transient Candidate Scoping
- **Task 2.1**: Update `ConnectBoxViewModel.kt` to prevent premature `setBoxBaseUrl` and `setBoxFlavor` calls on box selection.
- **Task 2.2**: Ensure dynamic host routing supports candidate box during the pairing sequence before DataStore commitment.
- **Task 2.3**: Commit to DataStore only upon successful login in `submitCreatePasscode()` and `submitEnterPasscode()`.

### Phase 3: Android Presentation Layer Updates
- **Task 3.1**: In `BoxProfileScreen.kt`, bind the topbar title to `uiState.boxName ?: stringResource(R.string.box_profile_title)`.
- **Task 3.2**: In `ConnectBoxScreen.kt`, add an adaptive hardware selector in `HardwareSetupGuideSection` for NetNest One vs NetNest Lite.
- **Task 3.3**: Add bilingual string resources in `values/strings.xml` and `values-bn/strings.xml` for NetNest Lite setup guidance.

### Phase 4: In-App NetNest Lite Wi-Fi Setup Flow
- **Task 4.1**: In `ConnectBoxViewModel.kt`, add state and methods for in-app Wi-Fi scanning (`fetchAvailableWifiNetworks()`) and submission (`provisionLiteWifiAndPasscode()`).
- **Task 4.2**: In `ConnectBoxScreen.kt`, create `LiteWifiProvisioningBottomSheet` displaying scanned networks, signal icons, password toggle, and admin passcode creation.

### Phase 5: Verification & Hardware Flash
- **Task 5.1**: Run Python simulator tests (`pytest esp32-lite/simulator/test_sim.py`).
- **Task 5.2**: Run Android unit tests (`ConnectBoxViewModelTest.kt`, `BoxProfileViewModelTest.kt`).
- **Task 5.3**: Recompile ESP32 firmware via PlatformIO and flash physical board on `COM6`.
- **Task 5.4**: Verify serial boot logs and test in-app pairing end-to-end.
