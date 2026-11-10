# Implementation Plan: Dashboard Active Schedules with Child Profiles

## Overview
Elevate the Dashboard "Active Schedules" section to display all enabled child internet schedules with full child profile attribution (profile avatar and name chip) and the exact visual fidelity of the Child Profile schedule card (excluding the delete button).

## Architecture & Data Flow
1. **Domain & Data**:
   - `observeSchedulesUseCase()` emits `List<Schedule>` from local Room database.
   - `observeProfilesUseCase()` emits `List<Profile>` from local Room database.
   - Combine both flows reactively in `DashboardViewModel` so schedules and profiles remain synchronized in real-time.
2. **Filtering Criteria**:
   - Filter schedules where `it.enabled == true` ("show schedules only the schedule is turned on").
3. **Child Attribution**:
   - Match `profile.policyId == schedule.policyId`.
   - Provide child name, child ID, and avatar key to `ActiveScheduleUiModel`.
4. **UI Design Contract**:
   - 24.dp rounded surface card, clipped, zero borders.
   - Icon circle with schedule clock glyph.
   - Schedule name, formatted time range, and active days summary ("Every day", "Weekdays", etc.).
   - Material 3 Switch to toggle on/off.
   - Child profile pill chip with circular avatar (`KidAvatarHelper.getAvatarForProfile`) and name.
   - Bonus time active banner (if paused) and quick +30m / +1h bonus time grant buttons.
   - Delete button excluded.

## Task Breakdown

### Phase 1: Model & ViewModel Foundation
- [ ] Task 1.1: Extend `ActiveScheduleUiModel` with `activeDays`, `daysSummary`, `startTime`, `endTime`, `isPaused`, `pausedUntil`.
- [ ] Task 1.2: Update `DashboardViewModel.observeSchedules()` to combine schedules and profiles reactively, filtering by `schedule.enabled`.
- [ ] Task 1.3: Add `onGrantBonusTime` and `onResumeSchedule` to `DashboardViewModel`.

### Phase 2: Dashboard UI Card Implementation
- [ ] Task 2.1: Redesign `HomeActiveSchedulesSection` in `DashboardScreen.kt` to match the `ChildProfileScreen` schedule card structure.
- [ ] Task 2.2: Add the Child profile chip with avatar and name.
- [ ] Task 2.3: Add bonus time banner and quick grant pills.
- [ ] Task 2.4: Ensure clean empty state when no schedules are enabled.

### Phase 3: Automated Testing & Verification
- [ ] Task 3.1: Add unit test in `DashboardViewModelTest.kt` for enabled schedule filtering and child attribution.
- [ ] Task 3.2: Run `:feature:dashboard:testDebugUnitTest` and `:app:testDebugUnitTest`.
- [ ] Task 3.3: Build APK with `:app:assembleDebug`.

### Phase 4: Device Deployment & Documentation
- [ ] Task 4.1: Deploy updated APK to connected device (`4C050DLAQ001CY`) and capture screenshot.
- [ ] Task 4.2: Update `CHANGELOG.md` and `CURRENT_STATUS.md`.
- [ ] Task 4.3: Review git diff and commit with conventional commit.
