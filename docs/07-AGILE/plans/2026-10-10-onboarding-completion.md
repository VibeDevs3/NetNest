# Welcome / Onboarding Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete the Welcome/Onboarding feature end-to-end so that it tracks completion state in DataStore and routes users appropriately on app launch.

**Architecture:** Use AndroidX DataStore (Preferences) to store a boolean `isOnboardingCompleted`. A `SettingsRepository` will manage this state. The `MainActivity` / `NavHost` will observe this state to determine the start destination (`onboarding` vs `auth`).

**Tech Stack:** Jetpack Compose, Navigation Compose, Hilt, DataStore Preferences, Coroutines/Flow.

**Spec:** NetNest Phase 8 Android Implementation Master Plan

## Global Constraints
- No Hardcoded Strings (i18n).
- Strict UI Data Models.
- Background Work using Coroutines/Flow.

## Review Focus
- **First Launch:** User sees Onboarding. Pressing "Get Started" marks it complete and navigates to Auth.
- **Subsequent Launches:** User skips Onboarding and goes directly to Auth.
- **Process Death:** State is persisted in DataStore, so returning users do not see Onboarding again.

---

### Task 1: DataStore and Repository Setup

**Files:**
- Create: `android/data/settings/src/main/java/com/vibedevs3/netnest/data/settings/repository/SettingsRepositoryImpl.kt`
- Create: `android/domain/settings/src/main/java/com/vibedevs3/netnest/domain/settings/repository/SettingsRepository.kt`
- Create: `android/data/settings/src/main/java/com/vibedevs3/netnest/data/settings/di/SettingsModule.kt`

**Interfaces:**
- Produces: `SettingsRepository.kt` with `val isOnboardingCompleted: Flow<Boolean>` and `suspend fun setOnboardingCompleted(completed: Boolean)`

- [ ] **Step 1: Write the failing test**
Write a simple unit test for `SettingsRepositoryImpl` using a test DataStore.
- [ ] **Step 2: Run test to verify it fails**
- [ ] **Step 3: Implement `SettingsRepository` and `SettingsRepositoryImpl`**
Use `androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")`.
- [ ] **Step 4: Run test to verify it passes**
- [ ] **Step 5: Commit**

---

### Task 2: UI State and Navigation Wiring

**Files:**
- Modify: `android/app/src/main/java/com/vibedevs3/netnest/MainActivity.kt`
- Create: `android/app/src/main/java/com/vibedevs3/netnest/MainViewModel.kt`
- Modify: `android/feature/auth/src/main/java/com/vibedevs3/netnest/feature/auth/ui/OnboardingScreen.kt`

**Interfaces:**
- Consumes: `SettingsRepository`

- [ ] **Step 1: Write the failing test**
Create `MainViewModelTest` to verify it correctly exposes the start destination based on `SettingsRepository`.
- [ ] **Step 2: Run test to verify it fails**
- [ ] **Step 3: Implement `MainViewModel` and update `MainActivity`**
`MainViewModel` should observe `isOnboardingCompleted`. `MainActivity` uses this to set `startDestination`.
- [ ] **Step 4: Run test to verify it passes**
- [ ] **Step 5: Commit**
