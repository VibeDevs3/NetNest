# Task List: Commercial Redesign of the More Screen

- [x] Task 1: Update String Resources & Title
  - [x] 1.1: Change `dashboard_topbar_more_title` to `"More"` in `feature/dashboard/src/main/res/values/strings.xml`
  - [x] 1.2: Add fallback string for parent email
- [x] Task 2: Redesign MoreTabContent & Components in `DashboardScreen.kt`
  - [x] 2.1: Implement `ParentProfileCard(user: UserUiModel?)` with illustrated avatar, async image, gradient initials badge, name, email, and non-clickable chevron
  - [x] 2.2: Implement `RouterDnsGuideCard` with surface background and 20dp shape
  - [x] 2.3: Convert Legal & Privacy and About NetNest sections to `groupedCornerShape(index, totalCount)` surfaces
  - [x] 2.4: Convert Sign Out dialog to `SignOutBottomSheet` using `NetNestModalBottomSheet`
  - [x] 2.5: Purge hardware, diagnostics, activity log, parent user guide, and 2-column grid cards from `MoreTabContent`
  - [x] 2.6: Pass `user = uiState.user` to `MoreTabContent` from `DashboardScreen`
- [x] Task 3: Automated Tests & Verification
  - [x] 3.1: Run `:feature:dashboard:testDebugUnitTest` (100% passing)
  - [x] 3.2: Verify `:app:assembleDebug` succeeds with zero errors (BUILD SUCCESSFUL)
- [x] Task 4: Documentation & Physical Device Verification
  - [x] 4.1: Update `CHANGELOG.md` and `CURRENT_STATUS.md`
  - [x] 4.2: Audit git diff and commit changes
