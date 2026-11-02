# Implementation Plan: Full-Screen Dialog for Add Child Profile

## Overview
Replace the bottom sheet implementation of Add Child Profile with a Material 3 Full-Screen Dialog (`Dialog` with `DialogProperties(usePlatformDefaultWidth = false)`). This aligns with the Material Design & Apple HIG guidelines for complex, multi-decision workflows (configuring devices, age stage rules, avatar selection), providing task focus, mental clarity, and immersive vertical space without sheet dragging jitter or nested sheet anti-patterns.

## User Intent & Design Rationale
Per the Medium reference guide (*"When to Use Bottom Sheets vs. Full Screens"*):
- **Bottom Sheets:** For simple, single-action, or contextual micro-interactions that don't pull the user away from their current screen.
- **Full-Screen Dialogs:** For complex workflows involving multi-step configuration, data entry, decision-making, and sub-flows.
- Add Child Profile involves name entry, age stage selection, kid avatar picking (from 145 avatars) or custom photo upload, and device assignment with filtering. It warrants full task focus as a full-screen dialog.

---

## Architecture & Technical Decisions

1. **Full-Screen Dialog Container (`AddChildProfileDialog.kt`)**:
   - Uses `androidx.compose.ui.window.Dialog` with `DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)`.
   - Outer container: `Surface(modifier = Modifier.fillMaxSize().statusBarsPadding(), color = MaterialTheme.colorScheme.background)`.
   - Deprecated alias: `AddChildProfileBottomSheet` will forward directly to `AddChildProfileDialog` for backward compatibility.

2. **In-Place Sub-View Navigation**:
   - `AddChildSubView { FORM, AVATAR_PICKER, ASSIGN_DEVICES }`.
   - Transitions via `AnimatedContent` with horizontal slide and fade.
   - `BackHandler`: System back button/gesture in `AVATAR_PICKER` or `ASSIGN_DEVICES` transitions back to `FORM`. In `FORM`, back dismisses the dialog.

3. **Sub-View Composition**:
   - `FORM`:
     - Top App Bar: Close `(X)` navigation icon (48dp touch target), Title "Add Child Profile", Subtitle "Set up rules, schedules, and device access".
     - Middle Content: Scrollable form (`weight(1f)`) with avatar hero (84dp), featured carousel, browse all 145 avatars, photo upload, name input, age stages, and device assignment summary card.
     - Sticky CTA Footer: `[ Create Child Profile ]` 52dp button with progress indicator, and `Cancel` text button anchored above `navigationBarsPadding()`.
   - `AVATAR_PICKER`:
     - Embeds `KidAvatarPickerContent` with back arrow `(<-)`, title "Choose Avatar", and 5-column grid of 145 kid avatars. Single tap selects avatar and returns to `FORM`.
   - `ASSIGN_DEVICES`:
     - Embeds `AssignDevicesContent` with back arrow `(<-)`, title "Assign Devices", filter chips (`All`, `Unassigned`), scrollable devices list, and sticky `[ Done ]` CTA returning to `FORM`.

4. **Integration with `:feature:dashboard`**:
   - `DashboardScreen.kt`: Update `if (uiState.showAddChildProfileSheet)` block to call `AddChildProfileDialog`.

---

## Tasks

### Phase 1: Full-Screen Dialog Implementation
- [ ] Task 1: Create `AddChildProfileDialog.kt` implementing the full-screen dialog with `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))`, `statusBarsPadding()`, and `BackHandler`.
- [ ] Task 2: Maintain backward-compatible `AddChildProfileBottomSheet` alias pointing to `AddChildProfileDialog`.

### Phase 2: Wiring in DashboardScreen
- [ ] Task 3: Update `DashboardScreen.kt` to use `AddChildProfileDialog`.

### Phase 3: Verification & DoD
- [ ] Task 4: Run unit test suites (`:core:ui`, `:feature:dashboard`, `:feature:profiles`, `:feature:devices`).
- [ ] Task 5: Run `assembleDebug` APK build.
- [ ] Task 6: Perform Ponytail review for complexity/bloat.
- [ ] Task 7: Update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`).
