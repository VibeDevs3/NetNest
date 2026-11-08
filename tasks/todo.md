# Task List: Option A — Family Protection & Client-Isolated UX

- [x] Task 1: Backend Policy Reconciliation Guard
  - [x] 1.1: Scope all content, category, service rules to `$client={ip}` in `policy_reconciliation_service.py`
  - [x] 1.2: Update and verify pytest in `test_policy_reconciliation_service.py` (156/156 passed)
  - [x] 1.3: Deploy backend to Debian appliance (`192.168.0.171`)
- [x] Task 2: Home Dashboard UI & Copy Harmonization
  - [x] 2.1: Update string resources in `feature/dashboard/res/values/strings.xml`
  - [x] 2.2: Update `HomeBoxProtectionStrip` in `DashboardScreen.kt` for dynamic child/device summary
  - [x] 2.3: Verify and update unit tests in `:feature:dashboard`
- [x] Task 3: Settings Box Profile UI & Copy Harmonization
  - [x] 3.1: Update string resources in `feature/settings/res/values/strings.xml`
  - [x] 3.2: Verify and update unit tests in `:feature:settings`
- [x] Task 4: Verification & Physical Device Deployment
  - [x] 4.1: Run all unit tests across modified modules
  - [x] 4.2: Build debug APK (`:app:assembleDebug`)
  - [x] 4.3: Install on Pixel 9 (`4C050DLAQ001CY`) and capture screenshot
