# Task Checklist: NetNest Lite Empty States & Box Session Management Parity

- [x] Task 1: Extract `HomeUnpairedCard` into `ui/components/HomeUnpairedCard.kt`
- [x] Task 2: Extract `NetNestBoxUnreachableCard` into `ui/components/NetNestBoxUnreachableCard.kt`
- [x] Task 3: Extract `BoxSessionExpiredBanner` into `ui/components/BoxSessionExpiredBanner.kt`
- [x] Task 4: Refactor `DashboardScreen.kt` to use extracted components and verify compilation
- [x] Task 5: Enhance `LiteDashboardUiState` with reachability, configuration, and session fields
- [x] Task 6: Enhance `LiteDashboardViewModel` with reachability checking, session expiration listening, and re-authentication
- [x] Task 7: Update `LiteDashboardViewModelTest` with comprehensive unit tests for reachability and session management
- [x] Task 8: Update `LiteDashboardScreen.kt` to integrate `HomeUnpairedCard`, `NetNestBoxUnreachableCard`, `BoxSessionExpiredBanner`, and `BoxReauthBottomSheet`
- [x] Task 9: Execute `:feature:dashboard:testDebugUnitTest` to verify 100% test pass
- [x] Task 10: Execute `assembleDebug` to verify complete Android build
- [x] Task 11: Update `docs/06-STATUS/CURRENT_STATUS.md` and documentation
