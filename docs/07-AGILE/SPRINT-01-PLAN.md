# Sprint 01: Discovery, Auth & Shell

## 1. Sprint Goal and Value
Enable the user to connect to the NetNest Box via Manual IP, safely distinguish between a new setup and an existing Box, log in as the local administrator, and land on the main Dashboard navigation shell.

## 2. Scope and Non-Goals
- **In Scope:** UI-driven initialization routing, Manual IP connection, Local Admin Login, JWT Storage, Bottom Navigation Shell.
- **Non-Goals:** Supabase Cloud Auth (Deferred), mDNS Discovery (Unsupported by backend), rendering actual Dashboard metrics (Shell only).

## 3. Prerequisites and Dependencies
- Sprint 00 architecture scaffolded.
- API Support: `/health`, `/auth/setup`, `/auth/login`.

## 4. UI-Driven Setup vs Login Flow (Correction)
*Because `POST /auth/setup` requires an `AdminCreate` schema and is a mutating endpoint, it MUST NOT be used as a status probe.*
* **Flow:** The App will present a starting UI asking: "Setup New Box" or "Connect to Existing Box".
  * **New Box:** User enters IP and desired Admin credentials. App executes `POST /auth/setup`. If the Box is already initialized, it returns `400 Admin account already exists`, and the App alerts the user: "Box already set up, please login."
  * **Existing Box:** User enters IP and Admin credentials. App executes `POST /auth/login`.

## 5. User Stories and Backlog
1. **FEAT-101 (Manual Connection):** As a user, I can manually enter the Box IP address.
2. **FEAT-102 (UI Initialization Routing):** As a user, I can explicitly choose to setup a new Box or log into an existing one.
3. **FEAT-103 (Local Login):** As a user, I can authenticate with my local admin credentials and store my session securely.
4. **FEAT-104 (Dashboard Shell):** As a user, I see a bottom navigation bar allowing me to switch between core features.

## 6. Technical Design Boundaries
- Modules: `:feature:setup`, `:feature:auth`, `:feature:dashboard`.
- Dependencies: `:data:auth`, `:domain:auth`.

## 7. API / Endpoints
- `POST /auth/setup`: Create initial admin.
- `POST /auth/login`: Authenticate and receive Local JWT.

## 8. UI Flows and States
- **Setup/Login Selection Screen:** Buttons for "New Setup" / "Existing Login".
- **Setup Screen:** IP Input, Admin Credentials Input, Loading, Error (400), Success (Navigate to Dashboard).
- **Login Screen:** IP Input, Admin Credentials Input, Loading, Error (401), Success (Navigate to Dashboard).

## 9. Security, Privacy, and Authentication
- JWT stored exclusively in `EncryptedTokenDataStore`.
- Cleartext HTTP permitted in `debug/AndroidManifest.xml` only. Token interception risk accepted for prototype.

## 10. Automated Test Requirements
- Unit Tests: ViewModel state transitions (Turbine) for Setup and Login flows. Mock successful/failed API responses.
- Regression Checks: Verify `AuthInterceptor` attaches the JWT properly.

## 11. Definition of Ready & Definition of Done
- **DoR:** UX wireframes for the Setup/Login split are understood.
- **DoD:** App successfully connects to VM Box. Successful login navigates to an empty Dashboard shell. Tests pass.

## 12. Risks and Unresolved Decisions
- **Owner Decision:** Approve the Manual IP fallback and the UI-driven Setup/Login split.

## 13. Sprint Review and Exit Criteria
- Owner demo showing the Setup vs Login flow and the rendering of the Dashboard Shell.
