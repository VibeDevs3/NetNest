# NetNest — TODO

This file tracks verified outstanding work.

## Documentation

- [ ] Confirm all documentation files are synchronized.
- [ ] Add final hardware-specific setup details after board/OS selection is verified.
- [ ] Verify all external dependency versions before implementation.

## Architecture

- [x] Freeze final hardware model and supported Linux image.
- [x] Validate actual DNS configuration flow on the target router/test network. (Testing from Windows client verified; router-wide enforcement active)
- [ ] Validate device identity behavior with modern Android clients.

## Phase 2 Prerequisites

- [x] **BLOCKER**: Configure DHCP reservation/static lease on the physical router for the NetNest VM (`192.168.0.171`). (Completed by user)
- [x] **PENDING ACTION**: Manually configure the physical Tenda router's primary DHCP DNS to point to `192.168.0.171`. (Completed by user)
## Backend

- [x] Implement API foundation.
- [x] Implement database migrations.
- [x] Implement authentication/session layer.
- [x] Implement device/profile model.
- [x] Implement policy engine.
- [x] Implement schedule engine.
- [x] Implement activity logging and health check layer.
- [x] Implement AdGuard adapter.
- [ ] Implement reconciliation.

## Cloud Identity & Pairing (Future Phase)

- [ ] Design cloud account architecture (auth/metadata).
- [ ] Design secure Box pairing protocol.
- [ ] Define telemetry privacy constraints.

## Android

- [x] Implement Welcome/Onboarding (Navigation & persistence fix implemented; pending owner physical device acceptance).
- [ ] Implement dual-authentication:
  - [x] Sprint 1 Step 1: Firebase Authentication Repository & Hilt bindings.
  - [x] Sprint 1 Step 2: Production-Grade Authentication UI & UX (Sign In, Sign Up, Password Reset, Google Sign-In, Session Restoration & Physical Device Verified).
  - [x] Sprint 1 Step 3: Supabase Firebase 3rd-Party Auth & RLS (Tasks 3.1–3.6 Complete; Live Profile Persistence Verified & Step 3 Review Finalized).
  - [x] Email Verification Flow & Routing Gate (Firebase verification dispatch, UI state/screen, delayed profile sync, startup session gate & regression tests).
  - [x] Sign-up Full Name, Profile Picture Upload & Client-Side Image Compression (Tasks 1–7 Complete; 100% test coverage & clean assembleDebug build).
  - [x] Dedicated Profile Setup Screen & Streamlined Bottom Sheet UX (Clean Account Creation sheet, full-screen Material 3 setup screen, photo upload retry/skip fallback, startup routing & 100% automated test coverage).
  - [x] Sprint 1 Step 4: App Shell & Session Management (5-tab Material 3 Navigation Shell: Home, Children, Devices, Activity, More; Unconnected state placeholders; Legal & App Info links; 100% automated test coverage & assembleDebug verified).
- [-] Sprint 2: Box Connectivity, Local Auth & Device Management
  - [x] Increment 1: Dynamic Box Host & Network Layer (DynamicHostInterceptor, BoxUrlValidator, Token Host-Scoping in AuthInterceptor, DataStore boxBaseUrl persistence, host-change token invalidation).
  - [x] Increment 2: Screen-Specific Top Bar Refactoring (Reusable NetNestTopAppBar & NetNestSecondaryTopAppBar in :core:ui, HomeTopAppBar with profile avatar & status pill, screen-specific titles/subtitles for Children, Devices, Activity, More, and unit tests).
  - [x] Increment 2.1: Profile Role & Parent-Friendly Home Header (FamilyRole domain model, Supabase migration, required role dropdown in ProfileSetupScreen, HomeTopAppBar prominent name, relationship subtitle, Coil avatar loading & pill removal).
  - [x] Authentication Routing Fix: Profile completeness verification across Google and Email auth (DeterminePostAuthDestinationUseCase, cold start profile gate & tests).
  - [x] Profile Google Avatar Prefill & Retention: Coil integration in AvatarPicker, remote avatar prefill, zero redundant uploads, explicit avatar removal tracking, and 100% test coverage.
  - [x] Increment 3: Connect Box UX Redesign, mDNS Auto-Discovery & Devices Screen (Linux Avahi service, NsdManager multicast discovery, card-free empty states, secondary top bar rule enforced with NO subtitle, DevicesScreen with Room SSOT Flow observation, English + Bengali localization, 100% test coverage; pending owner physical device acceptance).
  - [x] Dashboard Production UX Redesign: Device-centric production redesign, antenna-free appliance hero artwork, accessible top bar '+' action, honest single-box MVP documentation, balanced centered M3 pair button, and live /health probe status (100% test coverage; pending owner physical device acceptance).
  - [x] Dashboard Connected-State UX Refinement: Single cohesive appliance card, antenna-free hardware thumbnail, honest "Online" badge, discrete secondary gateway diagnostics, compact 36dp Manage Box button, and 100% test coverage (pending owner physical device acceptance).
  - [x] Dashboard Unpaired State Refinement: Official hardware appliance asset (`img_netnest_box.png`), direct action-oriented copy, plus icon on pair button, and 100% test coverage (pending owner physical device acceptance).
  - [x] Dashboard Unpaired State Card Container & Pill Button: Flat zero-elevation Card wrapper, updated 3D hero appliance artwork, pill-shaped pair button, and 100% test coverage (pending owner physical device acceptance).
  - [x] Dashboard Connected Card Refinement: 3D hardware appliance image, dual status chips side by side on single row (Connected with wifi icon + Protected with shield-check icon / truthful Unavailable state in Increment 3), right arrow button at right center, and 100% test coverage (pending owner physical device acceptance).
  - [x] Increment 3 Physical-Device Feedback & Live-State Fixes: State decoupling, reconciled reachability cards, M3 pull-to-refresh on Dashboard, lifecycle ON_RESUME revalidation, discovery auto-start fix & timeout cancellation, and 100% test coverage (pending owner physical device acceptance).
  - [x] ADR-017: Lock Room Local Source of Truth and Offline-First Architecture across all remaining increments.
  - [ ] Increment 4: Local Box Admin Authentication (POST /auth/setup vs POST /auth/login, GET /auth/me session check, 401 disambiguation).
  - [ ] Increment 5: Connected Dashboard State (Real Box health observation, connected home hero card, placeholder dismissal).
  - [ ] Increment 6: Devices Screen Actions (Rename dialog, protection toggle, profile assignment).
- [ ] Implement secure pairing flow.
- [ ] Implement policy management.
- [ ] Implement schedules.
- [ ] Implement activity/status.
- [ ] Implement failure/offline states (Cloud vs Box disconnect).

## Verification

- [ ] Unit tests.
- [ ] Integration tests.
- [ ] DNS tests.
- [ ] End-to-end tests.
- [ ] Security tests.
- [ ] Performance tests.
- [ ] Reliability/reboot tests.
- [ ] Final defense/demo build.

## Rule

Only mark an item complete after evidence exists in code/tests/documentation.
