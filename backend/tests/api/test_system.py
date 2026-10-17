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
        assert res.json() == {"filtering_enabled": True}

    with patch("app.services.system_service.get_global_filtering_status", return_value=False):
        res = client.get("/api/v1/system/filtering", headers=headers)
        assert res.status_code == 200
        assert res.json() == {"filtering_enabled": False}

def test_put_system_filtering_status_success(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    with patch("app.services.system_service.set_global_filtering_status", return_value=False) as mock_set:
        res = client.put("/api/v1/system/filtering", json={"enabled": False}, headers=headers)
        assert res.status_code == 200
        assert res.json() == {"filtering_enabled": False}
        mock_set.assert_called_once_with(False)

    with patch("app.services.system_service.set_global_filtering_status", return_value=True) as mock_set:
        res = client.put("/api/v1/system/filtering", json={"enabled": True}, headers=headers)
        assert res.status_code == 200
        assert res.json() == {"filtering_enabled": True}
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
