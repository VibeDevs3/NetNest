import pytest
from datetime import datetime, timezone, timedelta
from unittest.mock import MagicMock
from app.models.device import Device
from app.models.integration_sync_state import IntegrationSyncState
from app.models.activity import ActivityEvent
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.integrations.adguard.schemas import QueryLogPage, QueryLogItem, Question
from app.services.activity_sync_service import run_activity_sync

def test_run_activity_sync_success(db):
    db.query(ActivityEvent).delete()
    db.query(Device).delete()
    db.query(IntegrationSyncState).delete()
    db.commit()

    now = datetime(2026, 10, 17, 12, 0, 0, tzinfo=timezone.utc)

    # 1. Add device
    dev = Device(
        name="Kid Tablet",
        network_identifier="AA:BB:CC:11:22:33",
        ip_address="192.168.1.50",
    )
    db.add(dev)
    db.commit()

    # 2. Mock AdGuardClient
    mock_client = MagicMock(spec=AdGuardClient)
    query_item = QueryLogItem(
        time="2026-10-17T11:55:00.000000Z",
        client="192.168.1.50",
        question=Question(name="tiktok.com", type="A", **{"class": "IN"}),
        reason="FilteredBlockedService",
        service_name="tiktok",
        rules=[{"text": "||tiktok.com^"}],
    )
    mock_client.get_querylog.return_value = QueryLogPage(
        oldest=None,
        data=[query_item]
    )

    res = run_activity_sync(db, mock_client, now)
    assert res.inserted == 1
    assert res.skipped_malformed == 0
    assert res.pages == 1

    # Verify event stored with device mapping
    event = db.query(ActivityEvent).filter(ActivityEvent.domain == "tiktok.com").first()
    assert event is not None
    assert event.device_id == dev.id
    assert event.action == "BLOCK"
    assert event.category == "tiktok"

    # Verify sync state
    sync_state = db.query(IntegrationSyncState).filter_by(name="adguard").first()
    assert sync_state is not None
    assert sync_state.last_success_at == now.replace(tzinfo=None)
    assert sync_state.last_error_code is None

def test_run_activity_sync_duplicate_ips_unmapped(db):
    db.query(ActivityEvent).delete()
    db.query(Device).delete()
    db.query(IntegrationSyncState).delete()
    db.commit()

    now = datetime(2026, 10, 17, 12, 0, 0, tzinfo=timezone.utc)

    # Two devices sharing the same IP
    d1 = Device(name="Dev 1", network_identifier="AA:11:11:11:11:11", ip_address="192.168.1.88")
    d2 = Device(name="Dev 2", network_identifier="BB:22:22:22:22:22", ip_address="192.168.1.88")
    db.add_all([d1, d2])
    db.commit()

    mock_client = MagicMock(spec=AdGuardClient)
    query_item = QueryLogItem(
        time="2026-10-17T11:58:00.000000Z",
        client="192.168.1.88",
        question=Question(name="blocked-site.com", type="A", **{"class": "IN"}),
        reason="FilteredBlackList",
    )
    mock_client.get_querylog.return_value = QueryLogPage(
        oldest=None,
        data=[query_item]
    )

    res = run_activity_sync(db, mock_client, now)
    assert res.inserted == 1

    event = db.query(ActivityEvent).filter(ActivityEvent.domain == "blocked-site.com").first()
    assert event is not None
    assert event.device_id is None # Unmapped due to duplicate IP
    assert event.action == "BLOCK"

def test_run_activity_sync_skips_allowed_when_blocked_only(db, monkeypatch):
    db.query(ActivityEvent).delete()
    db.query(Device).delete()
    db.query(IntegrationSyncState).delete()
    db.commit()

    from app.core.config import settings
    monkeypatch.setattr(settings, "ACTIVITY_SYNC_BLOCKED_ONLY", True)

    now = datetime(2026, 10, 17, 12, 0, 0, tzinfo=timezone.utc)
    mock_client = MagicMock(spec=AdGuardClient)

    query_allowed = QueryLogItem(
        time="2026-10-17T11:58:00.000000Z",
        client="192.168.1.55",
        question=Question(name="wikipedia.org", type="A", **{"class": "IN"}),
        reason="NotFilteredNotFound",
    )
    query_blocked = QueryLogItem(
        time="2026-10-17T11:59:00.000000Z",
        client="192.168.1.55",
        question=Question(name="badphishing.com", type="A", **{"class": "IN"}),
        reason="FilteredSafeBrowsing",
    )

    mock_client.get_querylog.return_value = QueryLogPage(
        oldest=None,
        data=[query_blocked, query_allowed]
    )

    res = run_activity_sync(db, mock_client, now)
    assert res.inserted == 1
    assert res.skipped_allowed == 1

    stored = db.query(ActivityEvent).all()
    assert len(stored) == 1
    assert stored[0].domain == "badphishing.com"
    assert stored[0].action == "BLOCK"

def test_run_activity_sync_adguard_error_records_state(db):
    db.query(IntegrationSyncState).delete()
    db.commit()

    now = datetime(2026, 10, 17, 12, 0, 0, tzinfo=timezone.utc)
    mock_client = MagicMock(spec=AdGuardClient)
    mock_client.get_querylog.side_effect = AdGuardError("Connection refused")

    with pytest.raises(AdGuardError):
        run_activity_sync(db, mock_client, now)

    sync_state = db.query(IntegrationSyncState).filter_by(name="adguard").first()
    assert sync_state is not None
    assert sync_state.last_error_code == "AdGuardError"
    assert sync_state.last_attempt_at == now.replace(tzinfo=None)


def test_run_activity_sync_syncs_hourly_stats(db):
    from app.models.activity import HourlyActivityAggregate
    from app.integrations.adguard.schemas import AdGuardStatsResponse

    db.query(HourlyActivityAggregate).delete()
    db.commit()

    now = datetime(2026, 10, 17, 14, 0, 0, tzinfo=timezone.utc)
    mock_client = MagicMock(spec=AdGuardClient)
    mock_client.get_querylog.return_value = QueryLogPage(oldest=None, data=[])
    mock_client.get_stats.return_value = AdGuardStatsResponse(
        time_units='hours',
        dns_queries=[450, 780],
        blocked_filtering=[12, 34],
        num_dns_queries=1230,
        num_blocked_filtering=46,
    )

    res = run_activity_sync(db, mock_client, now)
    assert res.inserted == 0

    aggs = db.query(HourlyActivityAggregate).order_by(HourlyActivityAggregate.hour_start.asc()).all()
    assert len(aggs) == 2
    assert aggs[0].total_queries == 450
    assert aggs[0].blocked_queries == 12
    assert aggs[1].total_queries == 780
    assert aggs[1].blocked_queries == 34
