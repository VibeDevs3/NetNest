# TODO: Commercial-Grade In-App Setup & Network Hand-Off

- [x] Phase 1: Hardening Firmware & APIs
  - [x] `GET /api/v1/system/info` reports `is_setup_mode`, `wifi_connected`, and softAP IP when in AP mode in `rest_server.cpp`
  - [x] Mirror in `netnest_lite_sim.py` and verify in `test_sim.py`
- [x] Phase 2: DataStore & Host Provider Safeguards
  - [x] Guard `DataStoreAppSettingsRepository.kt` against saving `192.168.4.1` as permanent `boxBaseUrl`
  - [x] Filter out / clear any legacy `192.168.4.1` on read
- [x] Phase 3: Domain & ViewModel Provisioning Engine
  - [x] Add `SetupWizardStep.PROVISION_LITE_WIFI` and `SetupWizardStep.LITE_CONNECTING_WAIT` in `ConnectBoxUiState.kt`
  - [x] Route `192.168.4.1` and setup mode boxes to `PROVISION_LITE_WIFI` (never to `SECURE_NEW_BOX`)
  - [x] Add `submitLiteProvisioning()` (passcode + Wi-Fi credentials dispatch)
  - [x] Add `startLiteHandOffDiscovery(targetSsid, passcode)` with LAN polling and auto-login
- [x] Phase 4: M3 Expressive UI Implementation
  - [x] Add `LiteProvisioningSection` in `ConnectBoxScreen.kt` (Wi-Fi network selector, password, admin passcode)
  - [x] Add `LiteConnectingWaitSection` in `ConnectBoxScreen.kt` (reassuring hand-off progress + timeout recovery)
  - [x] Add string resources in `values/strings.xml`
- [x] Phase 5: Verification, Tests & Flashing
  - [x] Python simulator unit tests (`pytest esp32-lite/simulator/test_sim.py` -> 19/19 passing)
  - [x] Android unit tests (`ConnectBoxViewModelTest.kt` -> 52/52 passing)
  - [x] PlatformIO firmware compile & flash on `COM7`
  - [x] Android Gradle compile (`./gradlew assembleDebug` -> SUCCESSFUL)
  - [x] Physical device acceptance checklist

