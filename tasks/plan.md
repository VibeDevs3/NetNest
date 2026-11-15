# Implementation Plan: Dedicated Appliance-Driven Dashboards for NetNest One & NetNest Lite

## 1. Architectural Strategy: Hardware-Driven Dashboard Separation
Following professional enterprise/companion software patterns (e.g. Ubiquiti UniFi Dream Machine vs UniFi Express, Google Nest Hub vs Nest Mini), the UI strictly adapts to the connected appliance tier rather than interleaving hundreds of conditional branches inside a single screen:

### A. NetNest One (Pro Hardware / Debian Box)
- **Bottom Navigation**: 5 standard tabs (`Home`, `Children`, `Devices`, `Activity`, `More`).
- **Home Tab**: Renders existing, untouched **`DashboardScreen`** (`DashboardViewModel`):
  1. `HomeTopAppBar`
  2. `DnsHealthCard`
  3. `HomeBoxProtectionStrip`
  4. `HomeFamilyProfilesSection`
  5. `HomeActiveSchedulesSection`
  6. `HomeDnsTrafficHeroCard`
  7. `HomeRecentDnsRequestsSection`
- **Devices Tab**: Renders original, pure **`DevicesScreen`** (no Lite header hacks).

### B. NetNest Lite (ESP32 IoT Appliance)
- **Bottom Navigation**: 2 focused tabs (`Home`, `More`).
- **Home Tab**: Renders dedicated **`LiteDashboardScreen`** (`LiteDashboardViewModel`):
  1. `HomeTopAppBar` (User avatar, greeting, status)
  2. `HomeBoxProtectionStrip` (Shared component: Connected box graphic, "NetNest Lite", "Connected" online pill, "Manage Box" chevron, "Box DNS" switch, and 15 min / 30 min / 1 hour Quick Pause options)
  3. `LiteBlockedDomainsCard` (Dedicated card for pre-seeded + custom blocked domains with 1-tap delete and `+ Add Domain` button / dialog)
  4. `LiteDevicesSection` (Discovered LAN devices list with Active/Offline filter pills, 1-tap per-device protection switch, rename dialog, and detail sheet)
- **More Tab**: Renders standard **`MoreScreen`** (Box Profile, Wi-Fi Setup, Passcode Change, Firmware Update, Factory Reset, Unpair, Disconnect).

---

## 2. Advantages of Separate Dashboard Screens
1. **Single Responsibility Principle (SRP)**:
   - `DashboardViewModel` remains focused exclusively on NetNest One (Family profiles, schedules, 24h traffic graph, DNS leaks, recent threats).
   - `LiteDashboardViewModel` remains focused exclusively on NetNest Lite (ESP32 status, universal filtering switch, timed pause, custom blocked domains, discovered devices).
2. **Zero Regression Risk**:
   - `DashboardScreen.kt`, `DashboardViewModel.kt`, and `DashboardViewModelTest.kt` remain pristine.
3. **Clean Code & Testability**:
   - `LiteDashboardViewModelTest` tests NetNest Lite independently.

---

## 3. Detailed Tasks Breakdown

### Phase 1: Revert `feature:devices` to Clean Baseline
- [ ] **Task 1.1**: Revert `android/feature/devices/src/main/java/com/vibedevs3/netnest/feature/devices/ui/DevicesScreen.kt` to clean baseline.
- [ ] **Task 1.2**: Remove unused helper `DevicesHomeTopAppBar.kt` from `:feature:devices`.
- [ ] **Task 1.3**: Run `:feature:devices:testDebugUnitTest` to confirm clean baseline.

### Phase 2: Extract Reusable `HomeBoxProtectionStrip`
- [ ] **Task 2.1**: Extract `HomeBoxProtectionStrip` from `DashboardScreen.kt` into a standalone, shared component at `android/feature/dashboard/src/main/java/com/vibedevs3/netnest/feature/dashboard/ui/components/HomeBoxProtectionStrip.kt`.
- [ ] **Task 2.2**: Ensure both `DashboardScreen` and `LiteDashboardScreen` import and use this shared component.

### Phase 3: Implement Dedicated `LiteDashboardViewModel` & `LiteDashboardUiState`
- [ ] **Task 3.1**: Create `android/feature/dashboard/src/main/java/com/vibedevs3/netnest/feature/dashboard/viewmodel/LiteDashboardUiState.kt`:
  - `user: UserUiModel?`
  - `isFilteringEnabled: Boolean`, `filteringPausedUntil: String?`, `isTogglingFiltering: Boolean`, `isPausingFiltering: Boolean`
  - `blockedDomains: List<BlockedDomainUiModel>`
  - `devices: List<DeviceUiModel>`
  - `isAddingDomain: Boolean`, `newDomainInput: String`, `isSavingDomain: Boolean`
  - `selectedDeviceForRename: DeviceUiModel?`, `renameInput: String`, `isRenaming: Boolean`
  - `selectedDeviceForDetail: DeviceUiModel?`
  - `isLoading: Boolean`, `isRefreshing: Boolean`, `errorMessage: String?`
- [ ] **Task 3.2**: Create `android/feature/dashboard/src/main/java/com/vibedevs3/netnest/feature/dashboard/viewmodel/LiteDashboardViewModel.kt`:
  - Injects `SetFilteringStatusUseCase`, `PauseFilteringUseCase`, `ResumeFilteringUseCase`, `GetFilteringStateUseCase`.
  - Injects `ObserveDevicesUseCase`, `SyncDevicesUseCase`, `ToggleDeviceProtectionUseCase`, `UpdateDeviceUseCase`.
  - Injects `ObservePoliciesUseCase`, `AddBlockedDomainUseCase`, `DeletePolicyRuleUseCase`.
  - Injects `CloudAuthRepository`, `GetUserProfileUseCase`, `ProbeBoxHealthUseCase`.
- [ ] **Task 3.3**: Write comprehensive unit tests in `LiteDashboardViewModelTest.kt`.

### Phase 4: Implement Dedicated `LiteDashboardScreen`
- [ ] **Task 4.1**: Create `android/feature/dashboard/src/main/java/com/vibedevs3/netnest/feature/dashboard/ui/LiteDashboardScreen.kt`:
  - Top bar: `HomeTopAppBar`
  - Hero Card: `HomeBoxProtectionStrip`
  - Blocked Domains Card: `LiteBlockedDomainsCard` (with `AddDomainDialog`)
  - Devices Section: `LiteDevicesSection` (Filter pills, device cards with 1-tap protection switch, rename dialog, detail bottom sheet)

### Phase 5: Wire Routing in `MainScreen.kt`
- [ ] **Task 5.1**: In `MainScreen.kt`:
  - `visibleTabs = if (isLiteMode) listOf(AppTab.HOME, AppTab.MORE) else AppTab.entries`
  - Under `when (tab) { AppTab.HOME -> ... }`:
    - If `isLiteMode`: Render `LiteDashboardScreen(onSignOut = onSignOut, onConnectBox = onConnectBox, onManageBoxProfile = onManageBoxProfile)`
    - If `!isLiteMode`: Render existing `DashboardScreen(...)`

### Phase 6: Verification & Delivery
- [ ] **Task 6.1**: Run `:feature:dashboard:testDebugUnitTest`.
- [ ] **Task 6.2**: Run `:feature:devices:testDebugUnitTest`.
- [ ] **Task 6.3**: Build fresh `assembleDebug` APK.
- [ ] **Task 6.4**: Verify on physical phone using live simulator.
