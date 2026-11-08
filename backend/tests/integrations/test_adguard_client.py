import pytest
import httpx
from unittest.mock import MagicMock, patch
from app.integrations.adguard.client import AdGuardClient, AdGuardAuthError, AdGuardResponseError, AdGuardUnavailableError

@pytest.fixture
def client():
    return AdGuardClient("http://127.0.0.1", "admin", "secret")

def test_auth_missing():
    client = AdGuardClient("http://127.0.0.1", "", "")
    with pytest.raises(AdGuardAuthError):
        client.get_status()

def test_get_status_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    mock_resp.json.return_value = {
        "running": True,
        "protection_enabled": True,
        "version": "v0.107.79",
        "dns_port": 53
    }
    
    with patch("httpx.Client.get", return_value=mock_resp):
        status = client.get_status()
        assert status.running is True

def test_get_status_auth_error(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 401
    with patch("httpx.Client.get", return_value=mock_resp):
        with pytest.raises(AdGuardAuthError):
            client.get_status()

def test_get_status_unavailable(client):
    with patch("httpx.Client.get", side_effect=httpx.ConnectError("Connection refused")):
        with pytest.raises(AdGuardUnavailableError):
            client.get_status()

def test_get_querylog_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    mock_resp.json.return_value = {
        "oldest": "2023-11-20T10:00:00Z",
        "data": [
            {
                "time": "2023-11-20T15:00:00Z",
                "client": "10.0.0.1",
                "question": {"class": "IN", "name": "test.com", "type": "A"},
                "reason": "NotFilteredNotFound"
            }
        ]
    }
    
    with patch("httpx.Client.get", return_value=mock_resp):
        page = client.get_querylog(limit=10)
        assert len(page.data) == 1
        assert page.oldest == "2023-11-20T10:00:00Z"
        assert page.data[0].question.name == "test.com"

def test_get_querylog_invalid_json(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    mock_resp.json.return_value = {"data": "not_a_list"}
    
    with patch("httpx.Client.get", return_value=mock_resp):
        with pytest.raises(AdGuardResponseError):
            client.get_querylog()

def test_set_rules_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch("httpx.Client.post", return_value=mock_resp) as mock_post:
        result = client.set_rules(["||badsite.com^$client=192.168.0.50", "@@||goodsite.com^"])
        assert result is True
        mock_post.assert_called_once_with(
            "http://127.0.0.1/control/filtering/set_rules",
            json={"rules": ["||badsite.com^$client=192.168.0.50", "@@||goodsite.com^"]}
        )

def test_set_rules_auth_error(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 401
    with patch("httpx.Client.post", return_value=mock_resp):
        with pytest.raises(AdGuardAuthError):
            client.set_rules(["||badsite.com^"])

def test_set_rules_unavailable(client):
    with patch("httpx.Client.post", side_effect=httpx.ConnectError("Connection refused")):
        with pytest.raises(AdGuardUnavailableError):
            client.set_rules(["||badsite.com^"])

def test_set_protection_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch("httpx.Client.post", return_value=mock_resp) as mock_post:
        result = client.set_protection(False)
        assert result is True
        mock_post.assert_called_once_with(
            "http://127.0.0.1/control/protection",
            json={"enabled": False}
        )

def test_set_protection_auth_error(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 401
    with patch("httpx.Client.post", return_value=mock_resp):
        with pytest.raises(AdGuardAuthError):
            client.set_protection(True)

def test_set_protection_unavailable(client):
    with patch("httpx.Client.post", side_effect=httpx.ConnectError("Connection refused")):
        with pytest.raises(AdGuardUnavailableError):
            client.set_protection(True)

def test_get_stats_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    mock_resp.json.return_value = {
        "time_units": "hours",
        "dns_queries": [100, 250, 300],
        "blocked_filtering": [5, 10, 15],
        "num_dns_queries": 650,
        "num_blocked_filtering": 30,
    }

    with patch("httpx.Client.get", return_value=mock_resp) as mock_get:
        stats = client.get_stats(time_units="hours")
        assert stats.time_units == "hours"
        assert stats.dns_queries == [100, 250, 300]
        assert stats.blocked_filtering == [5, 10, 15]
        assert stats.num_dns_queries == 650
        assert stats.num_blocked_filtering == 30
        mock_get.assert_called_once_with(
            "http://127.0.0.1/control/stats",
            params={"time_units": "hours"}
        )

def test_get_stats_auth_error(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 401
    with patch("httpx.Client.get", return_value=mock_resp):
        with pytest.raises(AdGuardAuthError):
            client.get_stats()

def test_get_stats_unavailable(client):
    with patch("httpx.Client.get", side_effect=httpx.ConnectError("Connection refused")):
        with pytest.raises(AdGuardUnavailableError):
            client.get_stats()

def test_get_stats_invalid_json(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    mock_resp.json.return_value = {"dns_queries": "not_a_list"}
    with patch("httpx.Client.get", return_value=mock_resp):
        with pytest.raises(AdGuardResponseError):
            client.get_stats()

def test_add_client_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    payload = {"name": "Test Child", "ids": ["192.168.0.50"]}
    with patch("httpx.Client.post", return_value=mock_resp) as mock_post:
        assert client.add_client(payload) is True
        mock_post.assert_called_once_with(
            "http://127.0.0.1/control/clients/add",
            json=payload
        )

def test_update_client_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    payload = {"name": "Test Child", "ids": ["192.168.0.50"]}
    with patch("httpx.Client.post", return_value=mock_resp) as mock_post:
        assert client.update_client("Old Child", payload) is True
        mock_post.assert_called_once_with(
            "http://127.0.0.1/control/clients/update",
            json={"name": "Old Child", "data": payload}
        )

def test_delete_client_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch("httpx.Client.post", return_value=mock_resp) as mock_post:
        assert client.delete_client("Test Child") is True
        mock_post.assert_called_once_with(
            "http://127.0.0.1/control/clients/delete",
            json={"name": "Test Child"}
        )

def test_sync_client_adds_when_absent(client):
    mock_get = MagicMock()
    mock_get.status_code = 200
    mock_get.json.return_value = {"clients": []}

    mock_post = MagicMock()
    mock_post.status_code = 200

    payload = {"name": "New Child", "ids": ["192.168.0.60"]}
    with patch("httpx.Client.get", return_value=mock_get):
        with patch("httpx.Client.post", return_value=mock_post) as mock_p:
            assert client.sync_client(payload) is True
            mock_p.assert_called_once_with(
                "http://127.0.0.1/control/clients/add",
                json=payload
            )

def test_sync_client_updates_when_present(client):
    mock_get = MagicMock()
    mock_get.status_code = 200
    mock_get.json.return_value = {
        "clients": [
            {"name": "Existing Child", "ids": ["192.168.0.60"]}
        ]
    }

    mock_post = MagicMock()
    mock_post.status_code = 200

    payload = {"name": "Existing Child", "ids": ["192.168.0.60", "AA:BB:CC:DD:EE:FF"]}
    with patch("httpx.Client.get", return_value=mock_get):
        with patch("httpx.Client.post", return_value=mock_post) as mock_p:
            assert client.sync_client(payload) is True
            mock_p.assert_called_once_with(
                "http://127.0.0.1/control/clients/update",
                json={"name": "Existing Child", "data": payload}
            )

def test_clear_querylog_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch("httpx.Client.post", return_value=mock_resp) as mock_p:
        assert client.clear_querylog() is True
        mock_p.assert_called_once_with("http://127.0.0.1/control/querylog_clear")

def test_reset_stats_success(client):
    mock_resp = MagicMock()
    mock_resp.status_code = 200
    with patch("httpx.Client.post", return_value=mock_resp) as mock_p:
        assert client.reset_stats() is True
        mock_p.assert_called_once_with("http://127.0.0.1/control/stats_reset")
