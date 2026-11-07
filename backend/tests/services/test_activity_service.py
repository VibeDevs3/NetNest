from datetime import datetime, timezone, timedelta
from app.models.activity import ActivityEvent
from app.schemas.activity import ActivityEventCreate
from app.services.activity_service import (
    ingest_batch,
    delete_expired,
    get_recent_activity,
    get_summary,
)

def test_ingest_batch_and_conflict_resolution(db):
    now = datetime.now(timezone.utc)
    events = [
        ActivityEventCreate(
            timestamp=now - timedelta(minutes=5),
            client_ip="192.168.1.50",
            domain="youtube.com",
            action="BLOCK",
            reason="adult_filter",
            category="adult",
            source_fingerprint="fp_1",
            device_id=None,
        ),
        ActivityEventCreate(
            timestamp=now - timedelta(minutes=4),
            client_ip="192.168.1.50",
            domain="google.com",
            action="ALLOW",
            reason=None,
            category=None,
            source_fingerprint="fp_2",
            device_id=None,
        ),
    ]

    inserted = ingest_batch(db, events)
    assert inserted == 2

    # Ingesting empty returns 0
    assert ingest_batch(db, []) == 0

    # Ingesting same fingerprint does conflict ignore
    duplicate_events = [
        ActivityEventCreate(
            timestamp=now - timedelta(minutes=3),
            client_ip="192.168.1.50",
            domain="youtube.com",
            action="BLOCK",
            reason="adult_filter",
            category="adult",
            source_fingerprint="fp_1",
            device_id=None,
        ),
        ActivityEventCreate(
            timestamp=now - timedelta(minutes=2),
            client_ip="192.168.1.50",
            domain="wikipedia.org",
            action="ALLOW",
            reason=None,
            category=None,
            source_fingerprint="fp_3",
            device_id=None,
        ),
    ]
    inserted_dup = ingest_batch(db, duplicate_events)
    # Only fp_3 was new
    assert inserted_dup == 1

def test_delete_expired(db):
    now = datetime.now(timezone.utc)
    old_event = ActivityEvent(
        timestamp=now - timedelta(days=35),
        client_ip="192.168.1.100",
        domain="old.com",
        action="ALLOW",
        source_fingerprint="fp_old",
    )
    new_event = ActivityEvent(
        timestamp=now - timedelta(days=2),
        client_ip="192.168.1.100",
        domain="recent.com",
        action="ALLOW",
        source_fingerprint="fp_recent",
    )
    db.add_all([old_event, new_event])
    db.commit()

    deleted = delete_expired(db, now=now, retention_days=30)
    assert deleted >= 1

    remaining = db.query(ActivityEvent).filter(ActivityEvent.source_fingerprint == "fp_recent").first()
    assert remaining is not None
    expired = db.query(ActivityEvent).filter(ActivityEvent.source_fingerprint == "fp_old").first()
    assert expired is None

def test_get_recent_activity_filters(db):
    db.query(ActivityEvent).delete()
    db.commit()

    from app.models.device import Device
    d1 = Device(name="Dev 101", network_identifier="act_svc_dev_101", ip_address="192.168.1.10", enabled=True)
    d2 = Device(name="Dev 102", network_identifier="act_svc_dev_102", ip_address="192.168.1.20", enabled=True)
    db.add_all([d1, d2])
    db.commit()
    db.refresh(d1)
    db.refresh(d2)

    now = datetime.now(timezone.utc)
    e1 = ActivityEvent(
        timestamp=now - timedelta(minutes=10),
        client_ip="192.168.1.10",
        domain="gaming.com",
        action="BLOCK",
        category="gaming",
        device_id=d1.id,
        source_fingerprint="filter_1",
    )
    e2 = ActivityEvent(
        timestamp=now - timedelta(minutes=5),
        client_ip="192.168.1.10",
        domain="school.edu",
        action="ALLOW",
        category=None,
        device_id=d1.id,
        source_fingerprint="filter_2",
    )
    e3 = ActivityEvent(
        timestamp=now - timedelta(minutes=1),
        client_ip="192.168.1.20",
        domain="casino.com",
        action="BLOCK",
        category="gambling",
        device_id=d2.id,
        source_fingerprint="filter_3",
    )
    db.add_all([e1, e2, e3])
    db.commit()

    # Filter by device_id
    res_dev = get_recent_activity(db, device_id=d1.id)
    assert len(res_dev) == 2
    assert res_dev[0].domain == "school.edu" # Ordered descending

    # Filter by action
    res_action = get_recent_activity(db, action="BLOCK")
    assert len(res_action) >= 2
    assert all(e.action == "BLOCK" for e in res_action)

    # Filter by category
    res_cat = get_recent_activity(db, category="gaming")
    assert len(res_cat) == 1
    assert res_cat[0].domain == "gaming.com"

    # Filter by time range
    res_time = get_recent_activity(
        db,
        start_time=now - timedelta(minutes=6),
        end_time=now,
    )
    domains = [e.domain for e in res_time]
    assert "school.edu" in domains
    assert "casino.com" in domains
    assert "gaming.com" not in domains

def test_get_summary(db):
    from app.models.device import Device
    d201 = Device(name="Dev 201", network_identifier="act_svc_dev_201", ip_address="192.168.1.30", enabled=True)
    db.add(d201)
    db.commit()
    db.refresh(d201)

    now = datetime.now(timezone.utc)
    events = [
        ActivityEvent(
            timestamp=now - timedelta(minutes=10),
            client_ip="192.168.1.30",
            domain="a.com",
            action="ALLOW",
            device_id=d201.id,
            source_fingerprint="sum_1",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=8),
            client_ip="192.168.1.30",
            domain="b.com",
            action="ALLOW",
            device_id=d201.id,
            source_fingerprint="sum_2",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=5),
            client_ip="192.168.1.30",
            domain="adult.xxx",
            action="BLOCK",
            category="adult",
            device_id=d201.id,
            source_fingerprint="sum_3",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=2),
            client_ip="192.168.1.30",
            domain="gamble.com",
            action="BLOCK",
            category="gambling",
            device_id=d201.id,
            source_fingerprint="sum_4",
        ),
    ]
    db.add_all(events)
    db.commit()

    summary = get_summary(db, device_id=d201.id)
    assert summary.total_queries == 4
    assert summary.allowed_queries == 2
    assert summary.blocked_queries == 2
    assert summary.blocked_by_category == {"adult": 1, "gambling": 1}

def test_sync_hourly_stats_and_aggregates(db):
    from app.integrations.adguard.schemas import AdGuardStatsResponse
    from app.models.activity import HourlyActivityAggregate
    from app.services.activity_service import sync_hourly_stats, delete_expired_aggregates

    db.query(HourlyActivityAggregate).delete()
    db.commit()

    now = datetime(2026, 11, 8, 14, 30, tzinfo=timezone.utc)
    stats = AdGuardStatsResponse(
        time_units="hours",
        dns_queries=[500, 1200, 850],
        blocked_filtering=[10, 25, 15],
        num_dns_queries=2550,
        num_blocked_filtering=50,
    )

    upserted = sync_hourly_stats(db, stats, now)
    assert upserted == 3

    rows = db.query(HourlyActivityAggregate).order_by(HourlyActivityAggregate.hour_start.asc()).all()
    assert len(rows) == 3
    # Index 2 is the current hour (14:00)
    assert rows[2].total_queries == 850
    assert rows[2].blocked_queries == 15
    # Index 1 is 1 hour ago (13:00)
    assert rows[1].total_queries == 1200
    assert rows[1].blocked_queries == 25
    # Index 0 is 2 hours ago (12:00)
    assert rows[0].total_queries == 500
    assert rows[0].blocked_queries == 10

    # Test retention deletion
    deleted = delete_expired_aggregates(db, now=now + timedelta(days=35), retention_days=30)
    assert deleted == 3
    assert db.query(HourlyActivityAggregate).count() == 0

def test_purge_allowed_events(db):
    from app.services.activity_service import purge_allowed_events
    db.query(ActivityEvent).delete()
    db.commit()

    now = datetime.now(timezone.utc)
    e_allow = ActivityEvent(
        timestamp=now - timedelta(minutes=5),
        client_ip="192.168.1.10",
        domain="allowed-site.com",
        action="ALLOW",
        source_fingerprint="purge_allow_1",
    )
    e_block = ActivityEvent(
        timestamp=now - timedelta(minutes=2),
        client_ip="192.168.1.10",
        domain="blocked-malware.com",
        action="BLOCK",
        source_fingerprint="purge_block_1",
    )
    db.add_all([e_allow, e_block])
    db.commit()

    purged = purge_allowed_events(db)
    assert purged == 1

    remaining = db.query(ActivityEvent).all()
    assert len(remaining) == 1
    assert remaining[0].action == "BLOCK"
    assert remaining[0].domain == "blocked-malware.com"

def test_get_summary_with_hourly_aggregates(db):
    from app.models.activity import HourlyActivityAggregate
    db.query(HourlyActivityAggregate).delete()
    db.query(ActivityEvent).delete()
    db.commit()

    now = datetime(2026, 11, 8, 12, 0, tzinfo=timezone.utc)
    # Seed HourlyActivityAggregate: 5000 total queries, 50 blocked
    agg = HourlyActivityAggregate(
        hour_start=now - timedelta(hours=1),
        total_queries=5000,
        blocked_queries=50,
        created_at=now,
        updated_at=now,
    )
    db.add(agg)

    # Seed ActivityEvent with ONLY blocked events (no ALLOW stored)
    e_block = ActivityEvent(
        timestamp=now - timedelta(minutes=30),
        client_ip="192.168.1.55",
        domain="phishing.com",
        action="BLOCK",
        category="security",
        source_fingerprint="sum_agg_1",
    )
    db.add(e_block)
    db.commit()

    summary = get_summary(db)
    assert summary.total_queries == 5000
    assert summary.blocked_queries == 50
    assert summary.allowed_queries == 4950
    assert summary.blocked_by_category == {"security": 1}

