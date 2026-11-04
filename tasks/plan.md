# Implementation Plan: ChildProfileScreen Redesign + Child-Specific Policy/Schedule

## Overview

Redesign `ChildProfileScreen` to match `ChildrenScreen` M3 Expressive design patterns. Policy/schedule blocking is already per-child in domain — this is a UX/UI improvement. Add Edit (TopBar) and Delete Child (bottom) capabilities directly from `ChildProfileScreen`.

## Architecture Decisions

- Policy/schedule ARE already per-child via `profile.policyId` filtering in `ChildProfileViewModel.observeChildData()`. No domain changes needed.
- Edit: `ChildProfileViewModel` needs edit/delete state + `DeleteProfileUseCase`. `AddChildProfileDialog` gets optional `initialName`/`initialAgeStage`/`initialAvatarKey` params for pre-fill in edit mode.
- Delete: Confirm `AlertDialog` → call `DeleteProfileUseCase` → emit `NavigateBack` event.
- GroupedCornerShape applied to: device rows, category toggle rows, domain rule rows, schedule rows.
- Section headers renamed: "Policy Blocking (Layer 2)" → "Content Filtering", "Schedule Blocking (Layer 3)" → "Internet Schedules".

## Tasks

- [x] Task 1: Update `ChildProfileUiState` — add `showEditDialog`, `showDeleteDialog`, `isDeleting` flags + `assignableDevices` list
- [x] Task 2: Update `ChildProfileViewModel` — add `DeleteProfileUseCase`, `UpdateProfileUseCase`-based edit, `openEditDialog/dismissEditDialog/openDeleteDialog/dismissDeleteDialog/confirmDelete` actions
- [x] Task 3: Update `AddChildProfileDialog` — add optional `initialName`, `initialAgeStage`, `initialAvatarKey` params for edit mode pre-fill
- [x] Task 4: Rewrite `ChildProfileScreen` — full M3 Expressive redesign matching ChildrenScreen patterns
- [x] Task 5: Add string resources for new strings
- [x] Task 6: assembleDebug + unit tests

## Risks

| Risk | Mitigation |
|------|------------|
| `DeleteProfileUseCase` not injected into `ChildProfileViewModel` | Add injection — same Hilt module |
| `AddChildProfileDialog` signature change breaks `ChildrenScreen` | All new params have defaults — backward compatible |
