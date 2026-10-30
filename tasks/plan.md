# Implementation Plan: Kids Avatars, Dedicated Device Assignment Sheet & Bottom Sheet UX Patterns

## Overview
Transform the "Add Child Profile" experience into a professional, production-grade mobile UX by replacing placeholder color circles with 145 bundled kid avatars (while preserving custom photo upload), separating device assignment into a dedicated full-screen modal sheet with filter chips and search, and strictly applying the 3 Bottom Sheet UX patterns across all relevant sheets in the app.

## Bottom Sheet Patterns Applied
1. **Forms & Multi-input (Fixed Header + Sticky CTA):**
   - Applied to: `AddChildProfileBottomSheet`, `AssignDevicesBottomSheet`, `CreateProfileBottomSheet`, `EditProfileBottomSheet`.
   - Layout: Fixed top header (title, subtitle, close icon) + Scrollable middle body + Sticky bottom CTA container anchored above system navigation bars.
2. **Action Menus & Pickers (Single-Tap Action):**
   - Applied to: `KidAvatarPickerBottomSheet`, `AssignProfileBottomSheet`.
   - Layout: Fixed header + Scrollable grid/list + Immediate dismissal on item tap without redundant bottom button.
3. **Previews & Exploratory Views (Peek to Expanded):**
   - Applied to: `ParentUserGuideSheet`, `ChildDetailBottomSheet`.
   - Layout: Fixed or pinned header on full expand, scrollable structured cards.

---

## Architecture & Data Flow Decisions

1. **Avatar Asset Management (`KidAvatarHelper.kt` in `:core:ui`)**:
   - 145 WebP avatar assets bundled in `core:ui/src/main/res/drawable-nodpi/` named `ic_avatar_kid_1.webp` through `ic_avatar_kid_145.webp`.
   - `KidAvatarHelper` provides:
     - `getAllKidAvatarResIds(): List<Int>`
     - `getAvatarResId(avatarKey: String?): Int?`
     - `getAvatarForProfile(profileId: Int, description: String?): Int` (deterministic kid avatar fallback)
     - `buildDescription(avatarKey: String?, ageStage: String): String` (e.g. `avatar:12|Kid (6-12)`)
     - `parseAgeStage(description: String?): String`
     - `parseAvatarKey(description: String?): String?`
   - Backward compatible: If `description` does not contain `avatar:`, legacy age stages (`Kid (6-12)`, etc.) are parsed without failure.

2. **Add Child Profile Flow (`AddChildProfileBottomSheet.kt`)**:
   - Fixed header with title, subtitle, close icon.
   - Middle scrollable form:
     - **Profile Picture**: 88dp circular hero avatar preview with smooth animation, horizontal carousel of featured avatars, `Browse All 145` button (opens `KidAvatarPickerBottomSheet`), and `Upload Photo` button (using `ActivityResultContracts.PickVisualMedia`).
     - **Child Name**: `OutlinedTextField` with leading icon and validation.
     - **Age Stage**: 3 interactive cards (`Toddler`, `Kid`, `Teen`) with descriptions.
     - **Assign Devices**: Summary card showing assigned count, preview chips of selected devices, and `[ Select Devices > ]` CTA opening `AssignDevicesBottomSheet`.
   - Sticky footer: `[ Create Child Profile ]` CTA (52dp height) and optional cancel.

3. **Dedicated Device Selection Sheet (`AssignDevicesBottomSheet.kt`)**:
   - Opens as a full-screen sheet over or within the child creation flow.
   - Fixed header: title `Assign Devices`, close button, filter chips (`All`, `Unassigned`, `Online`), quick "Select All Unassigned" action.
   - Scrollable middle: `LazyColumn` of assignable devices with device type icons, IP, existing profile indicator, and checkbox.
   - Sticky footer: `[ Assign N Devices ]` / `[ Continue without Devices ]` CTA.

4. **Universal Avatar Rendering**:
   - Update `ProfileCard` (`ProfilesScreen.kt`), `ChildHeaderCard` (`ChildProfileScreen.kt`), and `ChildDetailBottomSheet.kt` to render the colorful kid avatar image rather than plain letter initials.

---

## Tasks

### Phase 1: Foundations & Assets
- [ ] Task 1: Verify 145 avatar assets in `:core:ui` and implement `KidAvatarHelper` with full unit test coverage.
- [ ] Checkpoint: `KidAvatarHelperTest` passes, `:core:ui` compiles cleanly.

### Phase 2: Avatar Picker & Dedicated Assign Devices Sheet
- [ ] Task 2: Implement `KidAvatarPickerBottomSheet` (Pattern 2: Single-tap action grid with 145 avatars).
- [ ] Task 3: Implement `AssignDevicesBottomSheet` (Pattern 1: Fixed header with filters + scrollable device list + sticky CTA).
- [ ] Checkpoint: Device selection and avatar selection components compile with 0 warnings.

### Phase 3: Add Child Profile Sheet Redesign (Fixed Header + Sticky CTA)
- [ ] Task 4: Re-architect `AddChildProfileBottomSheet` to conform to Pattern 1 with kid avatars, photo upload, and device assignment summary card.
- [ ] Task 5: Wire `DashboardScreen` and `DashboardViewModel` with the new avatar and device selection flow.
- [ ] Checkpoint: Create child flow with avatars and devices works end-to-end.

### Phase 4: Profile Display Polish & Existing Sheets Audit
- [ ] Task 6: Update `ProfileCard`, `ChildHeaderCard`, and `ChildDetailBottomSheet` to display the selected kid avatar.
- [ ] Task 7: Audit and conform `ProfileFormBottomSheet` (edit profile) and `AssignProfileBottomSheet` to the Bottom Sheet pattern rules.
- [ ] Checkpoint: Full test suite passes across `:feature:dashboard`, `:feature:profiles`, `:feature:devices`.

### Phase 5: Verification & DoD
- [ ] Task 8: Run unit tests, assemble debug APK, perform Ponytail review, and update status documents (`CURRENT_STATUS.md`, `CHANGELOG.md`).
