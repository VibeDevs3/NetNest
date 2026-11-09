# Task List: Eliminate Kids App Overnight Battery Drain

- [x] Task 1: Fix DNS Timeout Storm in `NetNestVpnService.kt`
  - [x] 1.1: Reorder DNS servers in `NetNestVpnService.kt` to use ultra-fast, zero-timeout Family Protection DNS (`94.140.14.14`, `1.1.1.3`, `94.140.14.15`) as primary resolvers
  - [x] 1.2: Eliminate DNS timeouts and network monitor stall when box is offline
- [x] Task 2: Eliminate Accessibility Flooding
  - [x] 2.1: Update `accessibility_service_config.xml` to remove `typeWindowContentChanged`, keeping only `typeWindowStateChanged`
  - [x] 2.2: Increase `notificationTimeout` to 250ms for debounced screen transitions
  - [x] 2.3: Optimize node inspection in `NetNestAccessibilityService.kt`
- [x] Task 3: Remove Battery Optimization Exemption & Streamline Stepper to 3 Essential Shields
  - [x] 3.1: Remove `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` from `AndroidManifest.xml`
  - [x] 3.2: Streamline `CommercialStepperView` in `ChildMainActivity.kt` from 4 steps to 3 steps (`3 of 3 Ready`)
  - [x] 3.3: Remove battery exemption row from `ParentSettingsBottomSheet`
- [x] Task 4: Automated Tests & Verification
  - [x] 4.1: Run `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest`
  - [x] 4.2: Build `:app-child:assembleDebug` and `:app:assembleDebug` with zero warnings treated as errors
