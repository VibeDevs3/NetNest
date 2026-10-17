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
