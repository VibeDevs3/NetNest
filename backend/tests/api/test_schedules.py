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

def test_schedule_crud_lifecycle(client, test_admin, db):
    policy = Policy(name="CRUD Test Policy")
    db.add(policy)
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # 1. Create
    create_data = {
        "name": "Bedtime Routine",
        "policy_id": policy.id,
        "days": "0,1,2,3,4,5,6",
        "start_time": "21:30:00",
        "end_time": "07:00:00",
        "timezone": "UTC",
        "enabled": True
    }
    create_res = client.post("/api/v1/schedules/", json=create_data, headers=headers)
    assert create_res.status_code == 200
    schedule_id = create_res.json()["id"]

    # 2. Read single
    read_res = client.get(f"/api/v1/schedules/{schedule_id}", headers=headers)
    assert read_res.status_code == 200
    assert read_res.json()["name"] == "Bedtime Routine"

    # 3. Read list
    list_res = client.get("/api/v1/schedules/", headers=headers)
    assert list_res.status_code == 200
    assert any(s["id"] == schedule_id for s in list_res.json())

    # 4. Update
    update_data = {
        "name": "Updated Bedtime",
        "enabled": False
    }
    update_res = client.put(f"/api/v1/schedules/{schedule_id}", json=update_data, headers=headers)
    assert update_res.status_code == 200
    assert update_res.json()["name"] == "Updated Bedtime"
    assert update_res.json()["enabled"] is False

    # 5. Delete
    delete_res = client.delete(f"/api/v1/schedules/{schedule_id}", headers=headers)
    assert delete_res.status_code == 200
    assert delete_res.json()["status"] == "success"

    # 6. Verify 404 after deletion
    get_after_del = client.get(f"/api/v1/schedules/{schedule_id}", headers=headers)
    assert get_after_del.status_code == 404
