# Implementation Plan: NetNest Box & Cloud Parent Session Security Hardening

## Overview
Harden Box authorization, session lifecycles, and Cloud Parent authentication across backend and Android companion apps with persistent rate-limiting, security headers, reactive session invalidation UX, and resilient cold-start routing.

## Architecture Decisions
1. **Appliance Security Defense-in-Depth**:
   - Add CORS policy restricted to local companion schemes and local appliance origins.
   - Inject baseline HTTP security headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`).
   - Enforce minimum 8-character passcode validation and trim whitespace on initial `POST /api/v1/auth/setup` matching `PUT /api/v1/auth/password`.
2. **Persistent Box Rate Limiting & Account Lockout**:
   - Store failed attempts and lockout expiration in a lightweight SQLite table (`auth_attempts`) to survive process/daemon restarts, preventing brute-force password cracking across reboots while ensuring lean single-row footprint.
3. **Reactive Box Session Invalidation UX**:
   - Maintain the lean `session_epoch` integer on the `admins` table.
   - Introduce a reactive `BoxSessionEvents` / `SessionExpired` trigger in Android `:core:network` / `:domain:auth`.
   - When a 401 is received on an active box request, notify the presentation layer so the user receives an immediate, clear re-authentication prompt instead of leaving the UI in an ambiguous "unreachable" state.
4. **Cloud Parent Auth Gate Restoration & Revocation Handling**:
   - Wire `StartupRouting.determineStartDestination` into `MainActivity.kt` so cold launch properly evaluates Onboarding -> Firebase Auth -> Profile Setup -> Dashboard.
   - Listen for Firebase Auth revocation events to trigger graceful sign-out and local data sanitization.

---

## Tasks & Checkpoints

### Workstream 1: Backend Box Auth & Security Hardening
- [ ] Task 1.1: Enforce minimum 8-character passcode validation and input sanitation on `POST /api/v1/auth/setup`.
- [ ] Task 1.2: Add persistent rate limiting and account lockout (max 5 failed attempts in 5 minutes) backed by SQLite database.
- [ ] Task 1.3: Add security headers middleware and local LAN CORS controls in `backend/app/main.py`.
- [ ] Task 1.4: Update and expand backend unit & API tests in `tests/api/test_auth.py` covering setup constraints, lockout persistence, and epoch revocation.

### Workstream 2: Android Box Session Handling & Reactive Re-Auth UX
- [ ] Task 2.1: Update `AuthInterceptor.kt` and session domain to emit a `SessionExpired` event when a 401 response is received.
- [ ] Task 2.2: Implement reactive session expiration observation in `DashboardViewModel` and top-level UI with localized re-authentication feedback.
- [ ] Task 2.3: Add unit tests in `:core:network`, `:data:auth`, and `:feature:dashboard` verifying session expiry emissions and re-auth handling.

### Workstream 3: Cloud Parent Account Session Management & Cold-Start Routing
- [ ] Task 3.1: Connect `StartupRouting` in `MainActivity.kt` so cold launch respects Onboarding, AuthRoute, ProfileSetupRoute, and DashboardRoute.
- [ ] Task 3.2: Observe Firebase user token revocation in `FirebaseAuthRepositoryImpl` to trigger safe cleanup when credentials expire or are revoked remotely.
- [ ] Task 3.3: Verify regression tests across `:app`, `:feature:auth`, and `:core:network`.
