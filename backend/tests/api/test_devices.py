def test_create_device(client, test_admin):
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    device_data = {
        "name": "Kid's iPad",
        "network_identifier": "AA:BB:CC:DD:EE:FF"
    }
    response = client.post("/api/v1/devices/", json=device_data, headers=headers)
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "Kid's iPad"
    assert data["network_identifier"] == "AA:BB:CC:DD:EE:FF"

def test_unauthorized_access(client):
    response = client.get("/api/v1/devices/")
    assert response.status_code == 401
