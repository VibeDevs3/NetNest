# Activity Logs Architecture Overhaul Task List

## Phase 1: AdGuard Client Stats & Schema Integration
- [x] Task 1.1: Add `AdGuardStatsResponse` schema in `backend/app/integrations/adguard/schemas.py`
- [x] Task 1.2: Add `get_stats()` method in `backend/app/integrations/adguard/client.py`
- [x] Task 1.3: Add unit tests for `get_stats()` in `backend/tests/integrations/test_adguard_client.py`

## Phase 2: Decoupled Timeseries & Summary Engine
- [x] Task 2.1: Refactor `get_timeseries()` in `backend/app/services/activity_service.py` to consume AdGuard stats for total volume
- [x] Task 2.2: Refactor `get_summary()` in `backend/app/services/activity_service.py` to consume AdGuard stats for total query counts
- [x] Task 2.3: Update `backend/app/api/v1/endpoints/activity.py` to inject `AdGuardClient` into timeseries and summary endpoints

## Phase 3: Block-Only Ingestion Invariant & Storage Cleanup
- [x] Task 3.1: Enforce block-only ingestion invariant in `backend/app/services/activity_sync_service.py`
- [x] Task 3.2: Create and execute storage reclamation script to purge legacy `ALLOW` rows from SQLite

## Phase 4: Automated Testing & Verification
- [x] Task 4.1: Update `backend/tests/services/test_activity_service.py` with mock stats tests
- [x] Task 4.2: Update `backend/tests/services/test_activity_sync_service.py` for block-only guarantees
- [x] Task 4.3: Run full pytest suite to verify 100% pass rate (142/142 tests passing)

## Phase 5: Appliance Deployment & Acceptance
- [x] Task 5.1: Deploy updated backend to Debian VM (`192.168.0.171`)
- [x] Task 5.2: Execute storage cleanup on Debian VM (909 ALLOW rows purged, VACUUM executed)
- [x] Task 5.3: Verify `/api/v1/activity/` and `/api/v1/activity/timeseries` live on VM (24 hourly buckets, 0 allowed rows)
- [x] Task 5.4: Verify Android build (`:app:assembleDebug`) and update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`)
