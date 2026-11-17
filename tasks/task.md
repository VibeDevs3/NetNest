# Task Checklist: Commercial In-App Setup, Appliance Disambiguation & Hardened Lifecycle

## Phase 1: ESP32 Firmware Fixes & Simulator Parity
- [x] **Task 1.1**: Update `POST /api/v1/auth/login` in `esp32-lite/firmware/src/rest_server.cpp` to support `application/x-www-form-urlencoded` inside `onRequest` alongside JSON in `onBody`.
- [x] **Task 1.2**: Update `POST /api/v1/system/factory-reset` in `esp32-lite/firmware/src/rest_server.cpp` to delete `/config/wifi.json` and execute deferred FreeRTOS reboot (`vTaskDelay(pdMS_TO_TICKS(1200)); ESP.restart();`).
- [x] **Task 1.3**: Update `esp32-lite/simulator/netnest_lite_sim.py` to support `application/x-www-form-urlencoded` in `POST /api/v1/auth/login` and wipe simulated Wi-Fi on factory reset.
- [x] **Task 1.4**: Add automated test cases in `esp32-lite/simulator/test_sim.py` for form-urlencoded login and factory reset; verify all simulator tests pass.

## Phase 2: Android Data Layer & Candidate Base URL Scoping
- [x] **Task 2.1**: Update `ConnectBoxViewModel.kt` to store `selectedBox` and `selectedFlavor` as transient UI state, removing premature calls to `appSettingsRepository.setBoxBaseUrl` and `setBoxFlavor` during initial box selection.
- [x] **Task 2.2**: Update `submitCreatePasscode()` and `submitEnterPasscode()` to commit `setBoxBaseUrl` and `setBoxFlavor` to `appSettingsRepository` *only* after `loginLocalAdminUseCase()` succeeds.
- [x] **Task 2.3**: Clear transient candidate state and verify that backing out from the passcode dialog leaves DataStore empty (no premature Home/More screen rendering).

## Phase 3: Android Presentation Layer Updates
- [x] **Task 3.1**: Update `BoxProfileScreen.kt` topbar to bind dynamically to `uiState.boxName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.box_profile_title)`.
- [x] **Task 3.2**: Add string resources for NetNest Lite hardware setup steps in `android/feature/setup/src/main/res/values/strings.xml`.
- [x] **Task 3.3**: Update `HardwareSetupGuideSection` in `ConnectBoxScreen.kt` with a dual-hardware selector (`[NetNest One]` vs `[NetNest Lite]`) showing hardware-accurate steps (Ethernet for One, USB + Wi-Fi for Lite).

## Phase 4: In-App NetNest Lite Wi-Fi Setup Flow
- [x] **Task 4.1**: Add `fetchAvailableWifiNetworks()` and `provisionLiteWifiAndPasscode()` in `ConnectBoxViewModel.kt` with appropriate UI state models.
- [x] **Task 4.2**: Implement `LiteWifiProvisioningBottomSheet` in `ConnectBoxScreen.kt` allowing parents to pick home Wi-Fi from a dropdown, enter password, and create admin passcode inside the app.

## Phase 5: Build, Test & Hardware Verification
- [x] **Task 5.1**: Run Python simulator test suite (`pytest esp32-lite/simulator/test_sim.py` / `python esp32-lite/simulator/test_sim.py` -> 19/19 passed).
- [x] **Task 5.2**: Run Android unit tests (`:feature:setup:testDebugUnitTest` 50/50 passed, `:feature:settings:testDebugUnitTest` passed).
- [x] **Task 5.3**: Recompile ESP32 firmware via PlatformIO (`python -m platformio run -d esp32-lite/firmware`) and refresh `esp32-lite/bin/`.
- [x] **Task 5.4**: Flash physical ESP32 on `COM6` (`python esp32-lite/flash.py --port COM6`) and verify live serial boot output.
- [x] **Task 5.5**: Run Android Gradle build (`./gradlew assembleDebug` -> BUILD SUCCESSFUL).
- [x] **Task 5.6**: Update `CURRENT_STATUS.md`, `TODO.md`, and `CHANGELOG.md`.
