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

def test_read_devices_discovers_network_devices(client, test_admin, monkeypatch):
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    sample_arp = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.105    0x1         0x2         b4:2e:99:aa:bb:cc     *        eth0
"""
    from app.services import device_discovery_service
    monkeypatch.setattr(device_discovery_service, "read_proc_net_arp", lambda: sample_arp)

    # Calling GET /api/v1/devices/ should automatically discover LAN devices
    response = client.get("/api/v1/devices/", headers=headers)
    assert response.status_code == 200
    devices = response.json()
    assert len(devices) >= 1
    dev = next(d for d in devices if d["network_identifier"] == "b4:2e:99:aa:bb:cc")
    assert dev["ip_address"] == "192.168.0.105"
    assert dev["enabled"] is True
    assert dev["is_online"] is True
    assert dev["presence_updated_at"] is not None

def test_discover_devices_endpoint(client, test_admin, monkeypatch):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    sample_arp = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.200    0x1         0x2         cc:dd:ee:11:22:33     *        eth0
"""
    from app.services import device_discovery_service
    monkeypatch.setattr(device_discovery_service, "read_proc_net_arp", lambda: sample_arp)

    response = client.post("/api/v1/devices/discover", headers=headers)
    assert response.status_code == 200
    discovered = response.json()
    assert any(d["network_identifier"] == "cc:dd:ee:11:22:33" for d in discovered)

