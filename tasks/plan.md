# Implementation Plan: NetNest Lite Empty States & Box Session Management Parity

## Overview
Achieve 100% exact parity between NetNest One and NetNest Lite on the Home Dashboard for:
1. **Unpaired / Unconfigured Box Empty State (`!uiState.isBoxConfigured`)**: Render `HomeUnpairedCard` using `NetNestEmptyState` with `ic_netnest_box`, title, subtitle, and "Pair NetNest Box" CTA.
2. **Unreachable Box Empty/Error State (`!uiState.isBoxReachable`)**: Render `NetNestBoxUnreachableCard` with connected box graphic, OFFLINE status pill, 3-step troubleshooting checklist (Power, Cable, Wi-Fi), Retry Connection button (with progress spinner while checking reachability), and Manage Box action.
3. **Box Session Management & Expiration Parity (`uiState.isBoxSessionExpired`)**: Observe `GetLocalAdminSessionUseCase.sessionExpiredEvents`, display `BoxSessionExpiredBanner` on the dashboard, present `BoxReauthBottomSheet` for 6-digit passcode authentication, handle `LoginLocalAdminUseCase` re-authentication with error mapping (`InvalidCredentialsException`, `RateLimitedException`, `BoxUnreachableException`), and revalidate on `Lifecycle.Event.ON_RESUME`.

## Ponytail Audit & Architectural Reuse Decisions
- `reuse:` Extract `HomeUnpairedCard` from `DashboardScreen.kt` into `com.vibedevs3.netnest.feature.dashboard.ui.components.HomeUnpairedCard.kt` and reuse in both `DashboardScreen` and `LiteDashboardScreen`.
- `reuse:` Extract `NetNestBoxUnreachableCard` from `DashboardScreen.kt` into `com.vibedevs3.netnest.feature.dashboard.ui.components.NetNestBoxUnreachableCard.kt` and reuse in both `DashboardScreen` and `LiteDashboardScreen`.
- `reuse:` Extract `BoxSessionExpiredBanner` from `DashboardScreen.kt` into `com.vibedevs3.netnest.feature.dashboard.ui.components.BoxSessionExpiredBanner.kt` and reuse in both `DashboardScreen` and `LiteDashboardScreen`.
- `reuse:` Directly reuse existing `BoxReauthBottomSheet` in `LiteDashboardScreen`.
- `shrink:` Reuse domain use cases (`AppSettingsRepository`, `ProbeBoxHealthUseCase`, `GetLocalAdminSessionUseCase`, `LoginLocalAdminUseCase`) across both view models.

## Task List

### Phase 1: Shared Dashboard Component Extraction
- [x] Task 1: Extract `HomeUnpairedCard` into `ui/components/HomeUnpairedCard.kt`
- [x] Task 2: Extract `NetNestBoxUnreachableCard` into `ui/components/NetNestBoxUnreachableCard.kt`
- [x] Task 3: Extract `BoxSessionExpiredBanner` into `ui/components/BoxSessionExpiredBanner.kt`
- [x] Task 4: Update `DashboardScreen.kt` to import and use the extracted components and verify no regressions

### Phase 2: Lite Dashboard State & ViewModel Parity
- [x] Task 5: Enhance `LiteDashboardUiState` with box configuration, reachability, and session expiration properties
- [x] Task 6: Enhance `LiteDashboardViewModel` with `AppSettingsRepository`, `ProbeBoxHealthUseCase`, `GetLocalAdminSessionUseCase`, and `LoginLocalAdminUseCase`
- [x] Task 7: Update and expand `LiteDashboardViewModelTest` to cover unconfigured state, unreachable state, session expiration, and re-authentication

### Phase 3: Lite Dashboard UI Parity
- [x] Task 8: Update `LiteDashboardScreen.kt` with full-screen loading, `HomeUnpairedCard`, `NetNestBoxUnreachableCard`, `BoxSessionExpiredBanner`, `BoxReauthBottomSheet`, and `ON_RESUME` lifecycle revalidation
- [x] Task 9: Verify `MainScreen.kt` wiring and tab behavior

### Phase 4: Automated Verification & Documentation
- [x] Task 10: Run full test suite `:feature:dashboard:testDebugUnitTest` and `:app:assembleDebug`
- [x] Task 11: Update `docs/06-STATUS/CURRENT_STATUS.md` and changelog
