from datetime import datetime, timezone, timedelta
from app.models.activity import ActivityEvent

def test_unauthorized_activity_access(client):
    res1 = client.get("/api/v1/activity/")
    assert res1.status_code == 401

    res2 = client.get("/api/v1/activity/summary")
    assert res2.status_code == 401

def test_get_activity_feed_and_filters(client, test_admin, db):
    # Authenticate
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Seed events
    from app.models.device import Device
    d5 = Device(id=5, name="Device 5", network_identifier="dev_5", ip_address="192.168.1.15", enabled=True)
    db.add(d5)
    db.commit()

    now = datetime.now(timezone.utc)
    e1 = ActivityEvent(
        timestamp=now - timedelta(minutes=15),
        client_ip="192.168.1.15",
        domain="roblox.com",
        action="BLOCK",
        category="gaming",
        device_id=5,
        source_fingerprint="api_act_1",
    )
    e2 = ActivityEvent(
        timestamp=now - timedelta(minutes=10),
        client_ip="192.168.1.15",
        domain="wikipedia.org",
        action="ALLOW",
        category=None,
        device_id=5,
        source_fingerprint="api_act_2",
    )
    db.add_all([e1, e2])
    db.commit()

    # 1. Fetch all
    res = client.get("/api/v1/activity/", headers=headers)
    assert res.status_code == 200
    data = res.json()
    assert len(data) >= 2

    # 2. Filter by action
    res_block = client.get("/api/v1/activity/?action=BLOCK", headers=headers)
    assert res_block.status_code == 200
    block_data = res_block.json()
    assert all(item["action"] == "BLOCK" for item in block_data)

    # 3. Filter by device_id
    res_dev = client.get("/api/v1/activity/?device_id=5", headers=headers)
    assert res_dev.status_code == 200
    dev_data = res_dev.json()
    assert len(dev_data) >= 2
    assert all(item["device_id"] == 5 for item in dev_data)

    # 4. Filter by category
    res_cat = client.get("/api/v1/activity/?category=gaming", headers=headers)
    assert res_cat.status_code == 200
    cat_data = res_cat.json()
    assert len(cat_data) == 1
    assert cat_data[0]["domain"] == "roblox.com"

def test_get_activity_summary(client, test_admin, db):
    # Authenticate
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Seed events for device 99
    from app.models.device import Device
    d99 = Device(id=99, name="Device 99", network_identifier="dev_99", ip_address="192.168.1.99", enabled=True)
    db.add(d99)
    db.commit()

    now = datetime.now(timezone.utc)
    events = [
        ActivityEvent(
            timestamp=now - timedelta(minutes=5),
            client_ip="192.168.1.99",
            domain="safe.org",
            action="ALLOW",
            device_id=99,
            source_fingerprint="summary_api_1",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=4),
            client_ip="192.168.1.99",
            domain="bad.xxx",
            action="BLOCK",
            category="adult",
            device_id=99,
            source_fingerprint="summary_api_2",
        ),
    ]
    db.add_all(events)
    db.commit()

    res = client.get("/api/v1/activity/summary?device_id=99", headers=headers)
    assert res.status_code == 200
    summary = res.json()
    assert summary["total_queries"] == 2
    assert summary["allowed_queries"] == 1
    assert summary["blocked_queries"] == 1
    assert summary["blocked_by_category"]["adult"] == 1

def test_clear_activity_unauthorized(client):
    res = client.delete("/api/v1/activity/")
    assert res.status_code == 401

def test_clear_activity_scoped(client, test_admin, db):
    from app.models.profile import Profile
    from app.models.device import Device

    # Authenticate
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Setup profiles & devices
    p1 = Profile(name="Clear Scope Profile 1")
    p2 = Profile(name="Clear Scope Profile 2")
    db.add_all([p1, p2])
    db.commit()
    db.refresh(p1)
    db.refresh(p2)

    d1 = Device(name="Clear Device 1", network_identifier="AA:BB:CC:DD:EE:91", ip_address="192.168.1.101", profile_id=p1.id)
    d2 = Device(name="Clear Device 2", network_identifier="AA:BB:CC:DD:EE:92", ip_address="192.168.1.102", profile_id=p2.id)
    db.add_all([d1, d2])
    db.commit()
    db.refresh(d1)
    db.refresh(d2)

    now = datetime.now(timezone.utc)
    events = [
        ActivityEvent(
            timestamp=now - timedelta(minutes=10),
            client_ip="192.168.1.101",
            domain="d1-allowed.org",
            action="ALLOW",
            device_id=d1.id,
            source_fingerprint="clear_test_1",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=8),
            client_ip="192.168.1.101",
            domain="d1-blocked.org",
            action="BLOCK",
            device_id=d1.id,
            source_fingerprint="clear_test_2",
        ),
        ActivityEvent(
            timestamp=now - timedelta(minutes=5),
            client_ip="192.168.1.102",
            domain="d2-allowed.org",
            action="ALLOW",
            device_id=d2.id,
            source_fingerprint="clear_test_3",
        ),
    ]
    db.add_all(events)
    db.commit()

    # Clear scoped by device_id (d1)
    res_dev = client.delete(f"/api/v1/activity/?device_id={d1.id}", headers=headers)
    assert res_dev.status_code == 200
    assert res_dev.json()["deleted_count"] == 2

    # Verify d1 events are gone but d2 event remains
    feed = client.get("/api/v1/activity/", headers=headers).json()
    assert not any(e["device_id"] == d1.id for e in feed)
    assert any(e["device_id"] == d2.id for e in feed)

    # Clear scoped by profile_id (p2)
    res_prof = client.delete(f"/api/v1/activity/?profile_id={p2.id}", headers=headers)
    assert res_prof.status_code == 200
    assert res_prof.json()["deleted_count"] == 1

    # Verify all gone
    feed_after = client.get(f"/api/v1/activity/?device_id={d2.id}", headers=headers).json()
    assert len(feed_after) == 0

    # Cleanup created devices & profiles
    db.delete(d1)
    db.delete(d2)
    db.delete(p1)
    db.delete(p2)
    db.commit()


def test_activity_timestamp_is_an_unambiguous_utc_instant(client, test_admin, db):
    """SQLite stores naive UTC, but the API must still emit an explicit offset.

    Without the normalization the feed returned "2026-10-27T16:18:44.429672" â€”
    a string Android's OffsetDateTime/Instant parsers reject â€” so the activity
    rows printed raw ISO instead of a 12-hour clock time.
    """
    login_data = {"username": "testadmin", "password": "testpassword"}
    token = client.post("/api/v1/auth/login", data=login_data).json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    instant = datetime(2026, 10, 27, 16, 18, 44, 429672, tzinfo=timezone.utc)
    db.add(ActivityEvent(
        timestamp=instant,
        client_ip="192.168.1.150",
        domain="timezone.example",
        action="ALLOW",
        source_fingerprint="api_act_tz_1",
    ))
    db.commit()

    feed = client.get("/api/v1/activity/", headers=headers)
    assert feed.status_code == 200
    event = next(e for e in feed.json() if e["domain"] == "timezone.example")

    raw = event["timestamp"]
    assert raw.endswith("Z") or raw.endswith("+00:00"), raw

    parsed = datetime.fromisoformat(raw.replace("Z", "+00:00"))
    assert parsed.tzinfo is not None
    assert parsed.astimezone(timezone.utc) == instant
