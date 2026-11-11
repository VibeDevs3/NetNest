from datetime import datetime, timezone
from unittest.mock import patch

from app.integrations.adguard.client import AdGuardUnavailableError


def _auth_headers(client):
    r = client.post(
        "/api/v1/auth/login",
        data={"username": "testadmin", "password": "testpassword"},
    )
    return {"Authorization": f"Bearer {r.json()['access_token']}"}


def _reset_pause(db):
    from app.models.system_state import SystemState
    db.query(SystemState).delete()
    db.commit()


def test_system_pause_endpoints_require_auth(client):
    assert client.post("/api/v1/system/filtering/pause", json={"duration_minutes": 30}).status_code == 401
    assert client.post("/api/v1/system/filtering/resume").status_code == 401
    assert client.get("/api/v1/system/info").status_code == 401


def test_pause_persists_server_side_expiry(client, test_admin, db):
    _reset_pause(db)
    headers = _auth_headers(client)

    with patch("app.services.system_service.set_global_filtering_status", return_value=False) as mock_set:
        res = client.post(
            "/api/v1/system/filtering/pause",
            json={"duration_minutes": 30},
            headers=headers,
        )

    assert res.status_code == 200
    body = res.json()
    assert body["filtering_enabled"] is False
    assert body["paused_until"] is not None
    mock_set.assert_called_once_with(False, client=None)

    # The expiry must survive as box state, not as client state.
    from app.models.system_state import SystemState
    state = db.query(SystemState).filter_by(id=1).one()
    assert state.filtering_paused_until is not None


def test_resume_clears_pause(client, test_admin, db):
    _reset_pause(db)
    headers = _auth_headers(client)

    with patch("app.services.system_service.set_global_filtering_status", return_value=False):
        client.post("/api/v1/system/filtering/pause", json={"duration_minutes": 15}, headers=headers)

    with patch("app.services.system_service.set_global_filtering_status", return_value=True) as mock_set:
        res = client.post("/api/v1/system/filtering/resume", headers=headers)

    assert res.status_code == 200
    assert res.json() == {"filtering_enabled": True, "paused_until": None}
    mock_set.assert_called_once_with(True, client=None)

    from app.models.system_state import SystemState
    state = db.query(SystemState).filter_by(id=1).one()
    assert state.filtering_paused_until is None


def test_pause_duration_bounds(client, test_admin):
    headers = _auth_headers(client)
    assert client.post(
        "/api/v1/system/filtering/pause", json={"duration_minutes": 0}, headers=headers
    ).status_code == 422
    assert client.post(
        "/api/v1/system/filtering/pause", json={"duration_minutes": 1441}, headers=headers
    ).status_code == 422


def test_pause_propagates_dns_engine_failure(client, test_admin):
    headers = _auth_headers(client)
    with patch(
        "app.services.system_service.set_global_filtering_status",
        side_effect=AdGuardUnavailableError("connection refused"),
    ):
        res = client.post(
            "/api/v1/system/filtering/pause", json={"duration_minutes": 30}, headers=headers
        )
    assert res.status_code == 503


def test_pause_expiry_is_enforced_by_the_box(db):
    from app.models.system_state import SystemState
    from app.services import system_service

    _reset_pause(db)

    from datetime import timedelta
    state = SystemState(id=1, filtering_paused_until=datetime.now(timezone.utc) - timedelta(minutes=1))
    db.add(state)
    db.commit()

    with patch("app.services.system_service.set_global_filtering_status", return_value=True) as mock_set:
        resumed = system_service.enforce_pause_expiry(db)

    assert resumed is True
    mock_set.assert_called_once_with(True)
    db.refresh(state)
    assert state.filtering_paused_until is None


def test_pause_expiry_does_not_resume_early(db):
    from datetime import timedelta
    from app.models.system_state import SystemState
    from app.services import system_service

    _reset_pause(db)
    state = SystemState(id=1, filtering_paused_until=datetime.now(timezone.utc) + timedelta(minutes=5))
    db.add(state)
    db.commit()

    with patch("app.services.system_service.set_global_filtering_status") as mock_set:
        assert system_service.enforce_pause_expiry(db) is False
    mock_set.assert_not_called()


def test_system_info_reports_engine_and_latency(client, test_admin):
    headers = _auth_headers(client)
    fake_status = type(
        "Status",
        (),
        {"running": True, "protection_enabled": True, "version": "0.107.52", "dns_port": 53},
    )()
    fake_client = type("Client", (), {"get_status": lambda self: fake_status})()

    with patch("app.services.system_service.get_system_adguard_client", return_value=fake_client), \
         patch("app.services.system_service.measure_dns_latency_ms", return_value=4):
        res = client.get("/api/v1/system/info", headers=headers)

    assert res.status_code == 200
    body = res.json()
    assert body["dns_engine_version"] == "0.107.52"
    assert body["dns_latency_ms"] == 4
    assert body["dns_port"] == 53
    assert body["box_name"] == "NetNest Box"
    assert body["box_model"] == "NetNest One"
    assert body["firmware_version"] == "1.0.0"


def test_latency_is_null_when_probe_fails(monkeypatch):
    from app.services import system_service

    monkeypatch.setattr(system_service, "_single_dns_probe", lambda timeout_seconds=1.0: None)
    assert system_service.measure_dns_latency_ms(force=True) is None
