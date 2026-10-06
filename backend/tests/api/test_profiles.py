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
