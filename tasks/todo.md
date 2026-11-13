# Task List: NetNest Box & Cloud Parent Session Security Hardening

- [x] Task 1.1: Enforce minimum 8-character passcode validation on `POST /api/v1/auth/setup`
- [x] Task 1.2: Add persistent rate limiting and account lockout (max 5 failed attempts in 5 minutes) backed by SQLite
- [x] Task 1.3: Add security headers middleware and local LAN CORS controls in `backend/app/main.py`
- [x] Task 1.4: Update and expand backend unit & API tests in `tests/api/test_auth.py`
- [x] Task 2.1: Update `AuthInterceptor.kt` and session domain to emit a `SessionExpired` event on 401
- [x] Task 2.2: Implement reactive session expiration observation in `DashboardViewModel` with re-auth feedback
- [x] Task 2.3: Add unit tests in `:core:network`, `:data:auth`, and `:feature:dashboard`
- [x] Task 3.1: Connect `StartupRouting` in `MainActivity.kt` for cold-start navigation
- [x] Task 3.2: Observe Firebase user token revocation in `FirebaseAuthRepositoryImpl`
- [x] Task 3.3: Verify regression tests and full build
