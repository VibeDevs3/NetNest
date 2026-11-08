# Task List: Fix Setup VPN Trigger, Settings Guardian Crash & Uninstallation Flow

- [x] Task 1: Fix VPN Request Timing in Setup Wizard
  - [x] 1.1: Remove `requestVpn()` call from `PairingVerificationResult.Success` in `ChildMainActivity.kt`
  - [x] 1.2: Fix layout wrapping for setup progress pill (`$activeCount of 4 Ready`)
- [x] Task 2: Fix Settings Guardian Crash & Self-Interception
  - [x] 2.1: Add `kidsPairingManager` dependency and gate inspection behind `isSetupComplete`
  - [x] 2.2: Replace recursive node inspection with safe linear BFS queue (max 120 nodes)
  - [x] 2.3: Update `PinChallengeActivity` theme in `AndroidManifest.xml`
  - [x] 2.4: Granular Network & Internet protection allowing Wi-Fi, SIMs, and Airplane mode while blocking Private DNS and VPN tampering
- [x] Task 3: Implement Clean Parent Uninstallation & Child Anti-Uninstall Enforcement
  - [x] 3.1: Call `dpm.removeActiveAdmin(adminComponent)` in `handleUnpair()`
  - [x] 3.2: Stop VPN and launch `ACTION_DELETE` package intent for clean uninstallation
- [x] Task 4: Unit & Integration Tests (TDD)
  - [x] 4.1: Add unit tests for `isSetupComplete` gating in `KidsPairingManagerTest.kt`
  - [x] 4.2: Verify all unit tests pass: `.\gradlew.bat :app-child:testDebugUnitTest :feature:profiles:testDebugUnitTest`
- [x] Task 5: Physical Device Verification on Pixel 9
  - [x] 5.1: Build debug APK: `.\gradlew.bat :app-child:assembleDebug`
  - [x] 5.2: Install on Pixel 9 (`4C050DLAQ001CY`)
  - [x] 5.3: Verify all fixes live on device via screenshots (Zero early VPN prompt, zero Settings Guardian crash, clean unpair & admin removal, unblocked Wi-Fi & SIM settings)
