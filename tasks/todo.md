# Task List: Dashboard Active Schedules with Child Attribution

- [x] Task 1: Model & ViewModel Foundation
  - [x] 1.1: Extend `ActiveScheduleUiModel` with `activeDaysSet`, `daysSummary`, `startTime`, `endTime`, `isPaused`, `pausedUntil`
  - [x] 1.2: Update `DashboardViewModel.observeSchedules()` to combine schedules and profiles reactively, filtering by `schedule.enabled`
  - [x] 1.3: Add `onGrantBonusTime` and `onResumeSchedule` in `DashboardViewModel`
- [x] Task 2: Dashboard UI Card Redesign
  - [x] 2.1: Replicate `ChildProfileScreen` schedule card structure in `DashboardScreen.kt` (24.dp rounded surface card, icon circle, time range, days summary, switch)
  - [x] 2.2: Add child attribution chip with circular avatar (`KidAvatarHelper.getAvatarForProfile`) and name
  - [x] 2.3: Add bonus time active banner (if paused) and quick +30m / +1h bonus time grant buttons (delete button omitted)
  - [x] 2.4: Ensure graceful empty state
- [x] Task 3: Automated Tests & Build Verification
  - [x] 3.1: Add unit tests in `DashboardViewModelTest.kt` verifying enabled schedule filtering and child attribution
  - [x] 3.2: Run `:feature:dashboard:testDebugUnitTest` (100% passing)
  - [x] 3.3: Verify build with `:app:assembleDebug` (BUILD SUCCESSFUL)
- [x] Task 4: Physical Device Verification & Documentation
  - [x] 4.1: Deploy to device (`4C050DLAQ001CY`) and capture screenshot
  - [x] 4.2: Update `CURRENT_STATUS.md` and `CHANGELOG.md`
  - [x] 4.3: Review git diff and commit
