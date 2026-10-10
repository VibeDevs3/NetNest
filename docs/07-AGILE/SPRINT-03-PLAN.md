# Sprint 03: Schedules, Activity & Settings

## 1. Sprint Goal and Value
Deliver Layer 3 scheduling capabilities and system observability. Allow the user to enforce time-based rules, view DNS activity logs, and monitor Box health (excluding Uptime).

## 2. Scope and Non-Goals
- **In Scope:** Schedules UI (Time pickers, assignments), Activity UI (Paginated history), System Settings UI (Health indicators).
- **Non-Goals:** Real-time WebSocket activity streaming (polling/pagination only), Cloud Identity pairing (Phase 13), Box Uptime display.

## 3. Prerequisites and Dependencies
- Sprint 02 completed (Policies are required to assign Schedules).

## 4. Documentation References
- `openapi.yaml` (`/schedules`, `/activity`, `/activity/summary`, `/health`).

## 5. User Stories and Backlog
1. **FEAT-301 (Schedules):** As a user, I can create a daily/weekly schedule (e.g., Bedtime) and link it to a Policy.
2. **FEAT-302 (Activity History):** As a user, I can view a paginated list of allowed/blocked DNS queries.
3. **FEAT-303 (Activity Filters):** As a user, I can filter activity by specific devices or time ranges.
4. **FEAT-304 (System Settings):** As a user, I can view internal service health (`api`, `database`, `dns_engine`).

## 6. Technical Design Boundaries
- Modules: `:feature:schedules`, `:feature:activity`, `:feature:settings`.
- Adheres strictly to the **Global Room Cache Policy** (Sprint 00).

## 7. API / Endpoints
- `GET/POST/PUT/DELETE /schedules`
- `GET /activity` (Pagination & Filters)
- `GET /activity/summary` (Populate Dashboard metrics)
- `GET /health` (Populate Settings)

## 8. UI Flows and States
- **Schedules:** Material 3 Time Pickers for cross-midnight logic.
- **Activity:** Infinite scrolling list (LazyColumn with Paging 3 or manual pagination). Offline state displays an error, as activity is not fully cached.
- **Settings:** Read-only health indicators. *Note: Box IP will be pulled from local App connection preferences, not from the API payload.*

## 9. Security, Privacy, and Authentication
- Activity logs contain sensitive browsing data. Ensure no PII or logs are ever transmitted to crash reporting or telemetry frameworks.

## 10. Automated Test Requirements
- Unit Tests: Timezone/midnight boundary logic for Schedules. Pagination state loading for Activity.

## 11. Definition of Ready & Definition of Done
- **DoR:** Uptime metric omitted from UI designs.
- **DoD:** User can create a schedule. Activity history renders correctly and filters work. Dashboard summary populates.

## 12. Risks and Unresolved Decisions
- **API Gap Accepted:** `ActivitySummaryResponse` and `HealthResponse` do not contain Box Uptime. Dashboard and Settings will deliberately omit Uptime.

## 13. Sprint Review and Exit Criteria
- Owner demo showing Schedule creation and Activity pagination.
- Owner approval required to officially close Phase 8 Local MVP implementation.
