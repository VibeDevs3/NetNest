from unittest.mock import MagicMock, patch
from app.integrations.adguard.client import AdGuardUnavailableError

def test_system_filtering_unauthorized(client):
    res_get = client.get("/api/v1/system/filtering")
    assert res_get.status_code == 401

    res_put = client.put("/api/v1/system/filtering", json={"enabled": False})
    assert res_put.status_code == 401

def test_get_system_filtering_status(client, test_admin):
    # Login
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    with patch("app.services.system_service.get_global_filtering_status", return_value=True):
        res = client.get("/api/v1/system/filtering", headers=headers)
        assert res.status_code == 200
        assert res.json()["filtering_enabled"] is True

    with patch("app.services.system_service.get_global_filtering_status", return_value=False):
        res = client.get("/api/v1/system/filtering", headers=headers)
        assert res.status_code == 200
        assert res.json()["filtering_enabled"] is False

def test_put_system_filtering_status_success(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    with patch("app.services.system_service.set_global_filtering_status", return_value=False) as mock_set:
        res = client.put("/api/v1/system/filtering", json={"enabled": False}, headers=headers)
        assert res.status_code == 200
        assert res.json()["filtering_enabled"] is False
        mock_set.assert_called_once_with(False)

    with patch("app.services.system_service.set_global_filtering_status", return_value=True) as mock_set:
        res = client.put("/api/v1/system/filtering", json={"enabled": True}, headers=headers)
        assert res.status_code == 200
        assert res.json()["filtering_enabled"] is True
        mock_set.assert_called_once_with(True)

def test_put_system_filtering_status_adguard_error(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    with patch("app.services.system_service.set_global_filtering_status", side_effect=AdGuardUnavailableError("Connection refused")):
        res = client.put("/api/v1/system/filtering", json={"enabled": False}, headers=headers)
        assert res.status_code == 503
        assert "DNS engine unavailable" in res.json()["detail"]


def test_system_dhcp_unauthorized(client):
    res_get = client.get("/api/v1/system/dhcp")
    assert res_get.status_code == 401

    res_put = client.put("/api/v1/system/dhcp", json={"enabled": True})
    assert res_put.status_code == 401


def test_get_system_dhcp_status_success(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    fake_dhcp = {
        "enabled": True,
        "interface_name": "eth0",
        "v4": {
            "gateway_ip": "192.168.0.1",
            "subnet_mask": "255.255.255.0",
            "range_start": "192.168.0.100",
            "range_end": "192.168.0.250",
            "lease_duration": 86400,
        }
    }

    with patch("app.services.system_service.get_dhcp_status", return_value=fake_dhcp):
        res = client.get("/api/v1/system/dhcp", headers=headers)
        assert res.status_code == 200
        assert res.json()["enabled"] is True
        assert res.json()["gateway_ip"] == "192.168.0.1"
        assert res.json()["range_start"] == "192.168.0.100"


def test_put_system_dhcp_status_success(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    fake_dhcp = {
        "enabled": False,
        "interface_name": "eth0",
        "v4": {
            "gateway_ip": "192.168.0.1",
            "subnet_mask": "255.255.255.0",
            "range_start": "192.168.0.100",
            "range_end": "192.168.0.250",
            "lease_duration": 86400,
        }
    }

    with patch("app.services.system_service.set_dhcp_config", return_value=True) as mock_set, \
         patch("app.services.system_service.get_dhcp_status", return_value=fake_dhcp):
        res = client.put("/api/v1/system/dhcp", json={"enabled": False}, headers=headers)
        assert res.status_code == 200
        assert res.json()["enabled"] is False
        mock_set.assert_called_once()


def test_factory_reset_unauthorized(client):
    res = client.post("/api/v1/system/factory-reset")
    assert res.status_code == 401


def test_factory_reset_success(client, test_admin, db):
    from datetime import datetime, timezone
    from app.models.profile import Profile
    from app.models.device import Device
    from app.models.admin import Admin
    from app.models.activity import ActivityEvent, HourlyActivityAggregate

    # Seed test profile, device, activity event, and hourly activity aggregate
    prof = Profile(name="FactoryResetChildUnique", description="Test Profile")
    db.add(prof)
    db.commit()
    dev = Device(name="FactoryResetPhone", network_identifier="FE:DC:BA:98:76:54", ip_address="192.168.0.222", profile_id=prof.id)
    db.add(dev)
    act = ActivityEvent(domain="example.com", client_ip="192.168.0.222", action="BLOCK", timestamp=datetime.now(timezone.utc))
    db.add(act)
    agg = HourlyActivityAggregate(hour_start=datetime.now(timezone.utc).replace(minute=0, second=0, microsecond=0, tzinfo=None), total_queries=100, blocked_queries=20)
    db.add(agg)
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Verify initialized before reset
    status_before = client.get("/api/v1/auth/status")
    assert status_before.json()["is_initialized"] is True

    fake_agh = MagicMock()
    fake_agh.set_rules.return_value = True
    fake_agh.get_clients.return_value = MagicMock(clients=[])
    fake_agh.clear_querylog.return_value = True
    fake_agh.reset_stats.return_value = True
    fake_agh.set_protection.return_value = True

    with patch("app.services.system_service.get_system_adguard_client", return_value=fake_agh):
        res = client.post("/api/v1/system/factory-reset", headers=headers)
        assert res.status_code == 200
        assert res.json()["success"] is True

        fake_agh.set_rules.assert_called_once_with([])
        fake_agh.clear_querylog.assert_called_once()
        fake_agh.reset_stats.assert_called_once()
        fake_agh.set_protection.assert_called_once_with(True)

    # Check database is completely wiped
    assert db.query(Admin).count() == 0
    assert db.query(Profile).count() == 0
    assert db.query(Device).count() == 0
    assert db.query(ActivityEvent).count() == 0
    assert db.query(HourlyActivityAggregate).count() == 0

    # Verify auth status reverts to uninitialized
    status_after = client.get("/api/v1/auth/status")
    assert status_after.json()["is_initialized"] is False
