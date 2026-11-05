# Implementation Plan: Unified TopAppBar Architecture Across All Screens

## Overview

Standardize all TopAppBars across the entire NetNest Android app so every screen shares the exact same visual design tokens:
- **Title:** Same font family (`FontFamily.Default`), font size and style (`titleLarge` / 22sp), font weight (`FontWeight.Bold`), color (`MaterialTheme.colorScheme.onBackground`), single-line with ellipsis.
- **Action Buttons:** Standardized `NetNestTopBarActionButton` component with identical button container size (`40.dp`), icon size (`24.dp`), icon color (`MaterialTheme.colorScheme.onBackground`), and ripple semantics.
- **Navigation (Back) Button:** Identical button container size (`40.dp`), icon size (`24.dp`), and color (`MaterialTheme.colorScheme.onBackground`).
- **Container Dimensions & Colors:** Identical height (`CompactTopAppBarHeight = 45.dp`) and background color (`MaterialTheme.colorScheme.background`) across all primary and secondary top app bars.

## Architecture Decisions

1. **Centralize Shared Tokens & Action Button in `:core:ui` (`NetNestTopAppBar.kt`):**
   - Define `NetNestTopBarActionButton` with `icon: ImageVector`, `contentDescription: String?`, `onClick: () -> Unit`, `modifier: Modifier = Modifier`, `tint: Color = MaterialTheme.colorScheme.onBackground`, `enabled: Boolean = true`, and fixed `40.dp` button size with `24.dp` icon size.
   - Unify `NetNestSecondaryTopAppBar` title typography to match `NetNestTopAppBar`: `MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)` and `color = MaterialTheme.colorScheme.onBackground`.
   - Ensure the navigation back icon in `NetNestSecondaryTopAppBar` has explicit `24.dp` icon size and `onBackground` tint.
2. **Refactor `HomeTopAppBar.kt` in `:feature:dashboard`:**
   - Align `HomeTopAppBar` with `CompactTopAppBarHeight = 45.dp`.
   - Update user display name styling to `titleLarge.copy(fontWeight = FontWeight.Bold)` and `color = MaterialTheme.colorScheme.onBackground`.
   - Update Add Box action button to `NetNestTopBarActionButton(icon = Icons.Default.Add, ...)`.
3. **Refactor All Feature Screens to Use Standard Components & Actions:**
   - `:feature:devices` (`DevicesScreen.kt`): Replace raw `IconButton` with `NetNestTopBarActionButton`.
   - `:feature:activity` (`ActivityScreen.kt`): Replace raw `IconButton` (which had `onSurfaceVariant` tint and 48dp size) with `NetNestTopBarActionButton`.
   - `:feature:profiles` (`ChildProfileScreen.kt`): Replace raw `IconButton` with `NetNestTopBarActionButton`.
   - `:feature:settings` (`BoxProfileScreen.kt`): Replace raw `IconButton` with `NetNestTopBarActionButton`.
   - `:feature:settings` (`DiagnosticsScreen.kt` & `RouterDnsGuideScreen.kt`): Verify `NetNestSecondaryTopAppBar` consistency.
   - `:feature:setup` (`ConnectBoxScreen.kt`): Verify `NetNestSecondaryTopAppBar` consistency.
   - `:feature:profiles` (`ChildrenScreen.kt`): Verify `NetNestTopAppBar` consistency.
   - `:feature:dashboard` (`DashboardScreen.kt`): Verify `NetNestTopAppBar` consistency for More tab.

## Task Breakdown

### Phase 1: Foundation in `:core:ui`
- [ ] Task 1.1: Update `NetNestTopAppBar.kt` with `NetNestTopBarActionButton`.
- [ ] Task 1.2: Unify typography and icon tokens in `NetNestTopAppBar` and `NetNestSecondaryTopAppBar`.
- [ ] Task 1.3: Add unit tests in `:core:ui` for `NetNestTopBarActionButton` and TopAppBar components.

### Phase 2: Feature Refactoring
- [ ] Task 2.1: Refactor `HomeTopAppBar.kt` in `:feature:dashboard` to use unified tokens and action button.
- [ ] Task 2.2: Refactor `DevicesScreen.kt` in `:feature:devices` to use `NetNestTopBarActionButton`.
- [ ] Task 2.3: Refactor `ActivityScreen.kt` in `:feature:activity` to use `NetNestTopBarActionButton`.
- [ ] Task 2.4: Refactor `ChildProfileScreen.kt` in `:feature:profiles` to use `NetNestTopBarActionButton`.
- [ ] Task 2.5: Refactor `BoxProfileScreen.kt` in `:feature:settings` to use `NetNestTopBarActionButton`.
- [ ] Task 2.6: Verify and align all secondary screens (`DiagnosticsScreen`, `RouterDnsGuideScreen`, `ConnectBoxScreen`).

### Phase 3: Verification & Documentation
- [ ] Task 3.1: Execute unit tests across all feature modules (`:core:ui`, `:feature:dashboard`, `:feature:devices`, `:feature:profiles`, `:feature:activity`, `:feature:settings`, `:feature:setup`).
- [ ] Task 3.2: Execute full Gradle build `:app:assembleDebug`.
- [ ] Task 3.3: Update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`).
- [ ] Task 3.4: Atomic git commit.

## Risks & Mitigations

| Risk | Impact | Mitigation |
| :--- | :--- | :--- |
| Long titles clipping in `CompactTopAppBarHeight` | Medium | Single-line with `TextOverflow.Ellipsis` ensures graceful degradation without wrapping. |
| Breaking existing tests checking specific composables | Low | `NetNestTopAppBar` parameter signatures remain fully backward compatible. |
