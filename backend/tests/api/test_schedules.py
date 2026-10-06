from app.models.policy import Policy

def test_create_schedule(client, test_admin, db):
    policy = Policy(name="API Test Policy")
    db.add(policy)
    db.commit()

    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    schedule_data = {
        "name": "School Hours",
        "policy_id": policy.id,
        "days": "1,2,3,4,5",
        "start_time": "08:00:00",
        "end_time": "15:00:00",
        "timezone": "UTC",
        "enabled": True
    }
    
    response = client.post("/api/v1/schedules/", json=schedule_data, headers=headers)
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "School Hours"
    assert data["days"] == "1,2,3,4,5"
    assert data["timezone"] == "UTC"

def test_invalid_timezone(client, test_admin, db):
    policy = Policy(name="API Test Policy 2")
    db.add(policy)
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    schedule_data = {
        "name": "Invalid TZ",
        "policy_id": policy.id,
        "days": "1",
        "start_time": "08:00:00",
        "end_time": "15:00:00",
        "timezone": "Fake/Timezone",
        "enabled": True
    }
    
    response = client.post("/api/v1/schedules/", json=schedule_data, headers=headers)
    assert response.status_code == 422
    
def test_invalid_days(client, test_admin, db):
    policy = Policy(name="API Test Policy 3")
    db.add(policy)
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    schedule_data = {
        "name": "Invalid Days",
        "policy_id": policy.id,
        "days": "7", # 0-6 only
        "start_time": "08:00:00",
        "end_time": "15:00:00",
        "timezone": "UTC"
    }
    
    response = client.post("/api/v1/schedules/", json=schedule_data, headers=headers)
    assert response.status_code == 422
