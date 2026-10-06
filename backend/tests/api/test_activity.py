from datetime import datetime, timezone

def test_activity_endpoints(client, db, test_admin):
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}
    
    # 1. Ingest an event
    event_data = {
        "timestamp": datetime.now(timezone.utc).isoformat(),
        "device_id": 1,
        "domain": "example.com",
        "action": "ALLOW",
        "rule_source": "Default"
    }
    r_ingest = client.post("/api/v1/activity/ingest", json=event_data, headers=headers)
    assert r_ingest.status_code == 200
    
    # 2. Get activity list
    r_list = client.get("/api/v1/activity/", headers=headers)
    assert r_list.status_code == 200
    assert len(r_list.json()) >= 1
    
    # 3. Get activity summary
    r_summary = client.get("/api/v1/activity/summary", headers=headers)
    assert r_summary.status_code == 200
    summary = r_summary.json()
    assert summary["total_queries"] >= 1
    assert summary["allowed_queries"] >= 1
    
    # 4. Unauthorized access
    r_unauth = client.get("/api/v1/activity/")
    assert r_unauth.status_code == 401
    
    # 5. Invalid action filter
    r_invalid = client.get("/api/v1/activity/?action=FAKE", headers=headers)
    assert r_invalid.status_code == 400
