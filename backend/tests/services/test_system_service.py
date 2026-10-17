from unittest.mock import MagicMock
import pytest
from app.services.system_service import get_global_filtering_status, set_global_filtering_status
from app.integrations.adguard.schemas import AdGuardStatus
from app.integrations.adguard.client import AdGuardUnavailableError

def test_get_global_filtering_status_success():
    mock_client = MagicMock()
    mock_client.get_status.return_value = AdGuardStatus(
        running=True,
        protection_enabled=True,
        version="v0.107.79",
        dns_port=53
    )
    assert get_global_filtering_status(client=mock_client) is True

def test_get_global_filtering_status_fallback_on_error():
    mock_client = MagicMock()
    mock_client.get_status.side_effect = AdGuardUnavailableError("Offline")
    # Should fall back to cached status rather than raising
    status = get_global_filtering_status(client=mock_client)
    assert isinstance(status, bool)

def test_set_global_filtering_status_success():
    mock_client = MagicMock()
    mock_client.set_protection.return_value = True
    assert set_global_filtering_status(False, client=mock_client) is False
    mock_client.set_protection.assert_called_once_with(False)

def test_set_global_filtering_status_raises_on_error():
    mock_client = MagicMock()
    mock_client.set_protection.side_effect = AdGuardUnavailableError("Connection dropped")
    with pytest.raises(AdGuardUnavailableError):
        set_global_filtering_status(True, client=mock_client)
