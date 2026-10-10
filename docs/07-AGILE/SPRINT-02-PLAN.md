# Sprint 02: Profiles, Policies & Devices

## 1. Sprint Goal and Value
Deliver the core Layer 2 parental controls. Allow the user to view LAN devices, organize them into Profiles, and apply domain-blocking Policies to those Profiles.

## 2. Scope and Non-Goals
- **In Scope:** Profiles UI (CRUD), Policies UI (CRUD + Domain Rules via `POST /policies/{id}/rules`), Devices UI (List, Rename, Assign Profile).
- **Non-Goals:** Schedule-based blocking (Layer 3), DNS activity viewing.

## 3. Prerequisites and Dependencies
- Sprint 01 completed (Dashboard Navigation Shell and Auth).
- Box API must be reachable and returning 200 OK for CRUD endpoints.

## 4. Documentation References
- `openapi.yaml` (`/profiles`, `/policies`, `/policies/{id}/rules`, `/devices`).

## 5. User Stories and Backlog
1. **FEAT-201 (Profiles):** As a user, I can create and manage Profiles (e.g., "Kids", "IoT"). I can assign a `policy_id` to a Profile.
2. **FEAT-202 (Policies):** As a user, I can create Policies and add specific domain block rules.
3. **FEAT-203 (Devices):** As a user, I can view all devices on my LAN, rename them, and assign them to a Profile via `profile_id`.

## 6. Technical Design Boundaries
- Modules: `:feature:profiles`, `:feature:policies`, `:feature:devices`.
- Adheres strictly to the **Global Room Cache Policy** (Sprint 00): Box API is authoritative, writes hit the API first, Room caches on HTTP 2xx.

## 7. API / Endpoints
- `GET/POST/PUT/DELETE /profiles` (Supports `policy_id` assignment).
- `GET/POST/PUT/DELETE /policies`
- `POST /policies/{policy_id}/rules` (Creates domain rules on policy).
- `DELETE /policies/rules/{rule_id}`
- `GET/PUT /devices` (Supports `profile_id` assignment).

## 8. UI Flows and States
- **List Screens:** Loading, Empty (illustration), Populated List, Offline (Stale Data visual warning indicator).
- **Editor Screens:** Form validation (e.g., valid domain format for rules), API Error dialogs.

## 9. Automated Test Requirements
- Unit Tests: ViewModel state flows, ensuring Room is updated correctly *only* after successful network calls.
- Repository Tests: Verify local caching vs network fallback logic.

## 10. Definition of Ready & Definition of Done
- **DoR:** API schemas for Profile, Policy, and Device assignment verified.
- **DoD:** User can successfully create a Profile, create a Policy, add a rule, and assign a device to that Profile. Offline behavior displays cached data with a warning.

## 11. Risks and Unresolved Decisions
- Cache invalidation bugs if the backend modifies data out-of-band. Rely on `GET` refetches after mutations.

## 12. Sprint Review and Exit Criteria
- Owner demo showing the complete Profile/Policy creation and Device assignment flow.
