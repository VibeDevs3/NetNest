# Plan: Fix Setup VPN Trigger, Settings Guardian Crash & Uninstallation Flow

## 1. Executive Summary & Root Cause Analysis
User reported three critical defects in the NetNest Kids companion app (`:app-child`):
1. **Premature VPN prompt:** Right after 4-digit code pairing succeeds, `ChildMainActivity` immediately triggered `requestVpn()` while transitioning into the `PERMISSIONS_WIZARD` setup screen, popping up a system dialog out-of-order before Step 1 (Anti-Uninstall) or Step 2 (Settings Guardian).
2. **Settings Guardian crash:**
   - `NetNestAccessibilityService` was inspecting settings during initial onboarding (`!isSetupComplete`), self-triggering on Android's own accessibility enablement UI.
   - Recursive inspection called `getSubtreeText(node)` on every child, causing exponential tree traversal and Binder transaction buffer overflow.
   - `PinChallengeActivity` in `AndroidManifest.xml` had theme `@android:style/Theme.Translucent.NoTitleBar`, which is incompatible with Jetpack Compose `ComponentActivity`.
3. **Cannot uninstall the Kids app:**
   - `handleUnpair()` in `ChildMainActivity` only cleared SharedPreferences, but failed to call `DevicePolicyManager.removeActiveAdmin(adminComponent)`. Because Device Administrator remained locked in Android system, the parent could never uninstall the app.
   - Legitimate parent unpair must deactivate Device Admin, stop VPN, clear state, and launch `ACTION_DELETE` package intent for clean uninstallation.

---

## 2. Ponytail Audit Report (`:app-child`)
- `shrink:` Remove redundant premature `requestVpn()` in `PairingVerificationResult.Success`. Keep VPN invocation strictly scoped to Step 3 button `Start DNS Shield`.
- `shrink:` Replace exponential recursive tree traversal in `NetNestAccessibilityService` with linear BFS queue inspection (max 150 nodes).
- `delete:` Remove legacy platform translucent theme from `PinChallengeActivity`; use standard Material theme with Compose-level full-screen translucent scrim.
- `reuse:` Use `dpm.removeActiveAdmin()` upon parent PIN verification in `handleUnpair()` to seamlessly unlock uninstallation.
- `net:` 0 new dependencies, -80 risky lines of recursive traversal, 100% stable setup flow.

---

## 3. Task Breakdown

### Task 1: Fix VPN Request Timing in Setup Wizard
**Files:** `android/app-child/src/main/java/com/vibedevs3/netnest/kids/ui/ChildMainActivity.kt`
- Remove `requestVpn()` call from `PairingVerificationResult.Success`.
- Ensure `requestVpn()` is ONLY called when parent taps Step 3 ("Start DNS Shield").
- Fix setup header layout wrapping (`$activeCount of 4 Ready` and title weight).

### Task 2: Fix Settings Guardian Crash & Self-Interception
**Files:** `android/app-child/src/main/java/com/vibedevs3/netnest/kids/security/NetNestAccessibilityService.kt`, `android/app-child/src/main/AndroidManifest.xml`
- Inject `kidsPairingManager` into `NetNestAccessibilityService`.
- If `!pairingInfo.isPaired || !pairingInfo.isSetupComplete`: skip interception completely so parents can finish the setup wizard without interference.
- Replace exponential recursive node traversal with safe, linear BFS queue (max 150 nodes) with try-catch guarding.
- Update `PinChallengeActivity` theme in `AndroidManifest.xml` to `@android:style/Theme.Material.Light.NoActionBar` with Compose dark scrim overlay.

### Task 3: Implement Clean Parent Uninstallation & Child Anti-Uninstall Enforcement
**Files:** `android/app-child/src/main/java/com/vibedevs3/netnest/kids/ui/ChildMainActivity.kt`
- In `handleUnpair()`:
  - Verify PIN session is unlocked.
  - Call `dpm.removeActiveAdmin(adminComponent)` if active.
  - Call `NetNestVpnService.stop(this)`.
  - Call `kidsPairingManager.clearPairing()`.
  - Launch `Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))`.
- Ensure child cannot uninstall when Device Admin is active without going through Parent Controls.

### Task 4: Unit & Integration Tests (TDD)
**Files:** `android/app-child/src/test/java/com/vibedevs3/netnest/kids/pairing/KidsPairingManagerTest.kt`, `android/app-child/src/test/java/com/vibedevs3/netnest/kids/security/NetNestAccessibilityServiceTest.kt`
- Test: Verify setup complete flag gates accessibility inspection.
- Test: Verify unpair flow releases device admin and clears state.

### Task 5: Physical Device Verification on Pixel 9
- Build and install `:app-child:assembleDebug`.
- Step through full setup wizard on Pixel 9:
  1. Pairing -> verify NO early VPN prompt.
  2. Enable Device Admin -> Verify active.
  3. Enable Settings Guardian -> Verify NO crash.
  4. Enable VPN -> Verify system prompt appears at step 3.
  5. Enable Battery Exemption -> Verify active.
  6. Tap Parent Controls -> enter PIN -> tap Unpair -> verify clean uninstall prompt.
