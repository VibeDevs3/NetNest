def test_create_profile(client, test_admin):
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    profile_data = {
        "name": "Kids Profile",
        "description": "For the kids"
    }
    response = client.post("/api/v1/profiles/", json=profile_data, headers=headers)
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "Kids Profile"

def test_unauthorized_access(client):
    response = client.get("/api/v1/profiles/")
    assert response.status_code == 401

def test_delete_profile_cascades_device_profile_id_to_null(client, test_admin, db):
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # 1. Create Profile
    profile_resp = client.post("/api/v1/profiles/", json={"name": "Tariq"}, headers=headers)
    assert profile_resp.status_code == 200
    profile_id = profile_resp.json()["id"]

    # 2. Create Device assigned to this profile
    from app.models.device import Device
    device = Device(
        name="Tariq's Tablet",
        network_identifier="AA:11:22:33:44:55",
        ip_address="192.168.0.77",
        profile_id=profile_id,
        enabled=True
    )
    db.add(device)
    db.commit()
    device_id = device.id

    # 3. Delete Profile
    del_resp = client.delete(f"/api/v1/profiles/{profile_id}", headers=headers)
    assert del_resp.status_code == 200

    # 4. Verify profile is gone
    get_profile_resp = client.get(f"/api/v1/profiles/{profile_id}", headers=headers)
    assert get_profile_resp.status_code == 404

    # 5. Verify device STILL exists, but its profile_id is now None (SET NULL)
    db.expire_all()
    updated_device = db.query(Device).filter(Device.id == device_id).first()
    assert updated_device is not None
    assert updated_device.profile_id is None

