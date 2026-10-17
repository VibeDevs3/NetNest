from unittest.mock import patch
from datetime import datetime, timezone
from app.services.health_service import check_health
from app.models.integration_sync_state import IntegrationSyncState

def test_health_endpoint_public_access(client):
    res = client.get("/api/v1/health/")
    assert res.status_code == 200
    data = res.json()
    assert "status" in data
    assert data["api"] == "healthy"
    assert data["database"] == "healthy"
    assert "dns_engine" in data
    assert "activity_sync" in data

def test_health_endpoint_delegates_to_check_health(client):
    with patch("app.api.v1.endpoints.health.check_health") as mock_check:
        mock_check.return_value = {
            "status": "ok",
            "api": "healthy",
            "database": "healthy",
            "dns_engine": "healthy",
            "activity_sync": "healthy",
        }
        res = client.get("/api/v1/health/")
        assert res.status_code == 200
        data = res.json()
        assert data["status"] == "ok"
        assert data["dns_engine"] == "healthy"
        assert data["activity_sync"] == "healthy"

def test_check_health_service_logic(db):
    db.query(IntegrationSyncState).delete()
    db.commit()

    with patch("app.services.health_service._get_dns_engine_status", return_value="healthy"):
        # 1. No sync state -> activity_sync = "never_run", overall = "degraded"
        h1 = check_health(db)
        assert h1["activity_sync"] == "never_run"
        assert h1["status"] == "degraded"

        # 2. Sync state with recent success -> activity_sync = "healthy", overall = "ok"
        now = datetime.now(timezone.utc)
        sync_state = IntegrationSyncState(
            name="adguard",
            last_success_at=now,
            last_error_code=None,
        )
        db.add(sync_state)
        db.commit()

        h2 = check_health(db)
        assert h2["activity_sync"] == "healthy"
        assert h2["status"] == "ok"

        # 3. Sync state with error -> activity_sync = "failing", overall = "degraded"
        sync_state.last_error_code = "AdGuardError"
        db.commit()

        h3 = check_health(db)
        assert h3["activity_sync"] == "failing"
        assert h3["status"] == "degraded"
