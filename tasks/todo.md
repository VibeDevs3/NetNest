# Task Checklist: Dedicated Appliance Dashboards

- [x] Task 1.1: Revert `DevicesScreen.kt` to clean baseline
- [x] Task 1.2: Remove unused `DevicesHomeTopAppBar.kt`
- [x] Task 1.3: Run `:feature:devices:testDebugUnitTest`
- [x] Task 2.1: Extract `HomeBoxProtectionStrip` to shared component in `:feature:dashboard:ui:components`
- [x] Task 3.1: Create `LiteDashboardUiState.kt`
- [x] Task 3.2: Create `LiteDashboardViewModel.kt`
- [x] Task 3.3: Create unit tests in `LiteDashboardViewModelTest.kt`
- [x] Task 4.1: Create `LiteDashboardScreen.kt` with `HomeTopAppBar`, `HomeBoxProtectionStrip`, `LiteBlockedDomainsCard`, and `LiteDevicesSection`
- [x] Task 5.1: Update `MainScreen.kt` to route `AppTab.HOME` to `LiteDashboardScreen` (in Lite mode) or `DashboardScreen` (in NetNest One mode)
- [x] Task 6.1: Run `:feature:dashboard:testDebugUnitTest`
- [x] Task 6.2: Run `:feature:devices:testDebugUnitTest`
- [x] Task 6.3: Build clean `assembleDebug` APK
- [x] Task 6.4: Test live with simulator and provide APK download link
