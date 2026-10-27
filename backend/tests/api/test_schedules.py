from datetime import datetime, timezone, timedelta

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

def test_create_schedule_isolates_shared_policy_for_child(client, test_admin, db):
    from app.models.profile import Profile
    from app.models.policy import Rule

    # Shared policy used by both Child 1 and Child 2
    shared_policy = Policy(name="Family Shared Policy", enabled=True)
    db.add(shared_policy)
    db.commit()

    rule = Rule(policy_id=shared_policy.id, type="DOMAIN", target="distraction.com", action="BLOCK", enabled=True)
    db.add(rule)

    child1 = Profile(name="Child One", policy_id=shared_policy.id, enabled=True)
    child2 = Profile(name="Child Two", policy_id=shared_policy.id, enabled=True)
    db.add_all([child1, child2])
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Add schedule specifically targeting Child 1
    schedule_data = {
        "name": "Child One Bedtime",
        "policy_id": shared_policy.id,
        "target_profile_id": child1.id,
        "days": "0,1,2,3,4",
        "start_time": "21:00:00",
        "end_time": "07:00:00",
        "timezone": "UTC",
        "enabled": True
    }

    response = client.post("/api/v1/schedules/", json=schedule_data, headers=headers)
    assert response.status_code == 200
    res_data = response.json()

    # Refresh profiles from db
    db.refresh(child1)
    db.refresh(child2)

    # Child 1 must now have a cloned policy to ensure schedule isolation
    assert child1.policy_id != shared_policy.id
    # Schedule must be attached to Child 1's isolated policy
    assert res_data["policy_id"] == child1.policy_id

    # Child 2 must STILL have the original shared policy without the schedule
    assert child2.policy_id == shared_policy.id
    assert len(shared_policy.schedules) == 0

def test_pause_and_resume_schedule(client, test_admin, db):
    policy = Policy(name="Pause Test Policy")
    db.add(policy)
    db.commit()

    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    create_data = {
        "name": "Homework Bedtime",
        "policy_id": policy.id,
        "days": "0,1,2,3,4,5,6",
        "start_time": "21:00:00",
        "end_time": "07:00:00",
        "timezone": "UTC",
        "enabled": True
    }
    create_res = client.post("/api/v1/schedules/", json=create_data, headers=headers)
    assert create_res.status_code == 200
    schedule_id = create_res.json()["id"]

    # 1. Pause schedule for 60 minutes
    pause_res = client.post(f"/api/v1/schedules/{schedule_id}/pause", json={"duration_minutes": 60}, headers=headers)
    assert pause_res.status_code == 200
    pause_data = pause_res.json()
    assert pause_data["paused_until"] is not None

    # The app renders this as "Paused until 9:30 PM", so it must be an instant:
    # a naive value would be unparseable on the client and the pause would look
    # like it had already expired.
    paused_until_raw = pause_data["paused_until"]
    assert paused_until_raw.endswith("Z") or paused_until_raw.endswith("+00:00"), paused_until_raw
    paused_until = datetime.fromisoformat(paused_until_raw.replace("Z", "+00:00"))
    assert paused_until.tzinfo is not None
    assert timedelta(minutes=55) < paused_until - datetime.now(timezone.utc) <= timedelta(minutes=60)

    # created_at/updated_at use the same contract.
    for field in ("created_at", "updated_at"):
        assert pause_data[field].endswith("Z") or pause_data[field].endswith("+00:00"), pause_data[field]

    # 2. Pause with invalid duration (0 minutes)
    invalid_pause_res = client.post(f"/api/v1/schedules/{schedule_id}/pause", json={"duration_minutes": 0}, headers=headers)
    assert invalid_pause_res.status_code == 422

    # 3. Resume schedule
    resume_res = client.post(f"/api/v1/schedules/{schedule_id}/resume", headers=headers)
    assert resume_res.status_code == 200
    resume_data = resume_res.json()
    assert resume_data["paused_until"] is None

