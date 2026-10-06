def test_create_policy(client, test_admin):
    policy_data = {
        "name": "Strict Policy",
        "safe_search_enabled": True,
        "rules": [
            {
                "type": "DOMAIN",
                "target": "example.com",
                "action": "BLOCK"
            }
        ]
    }
    # Login to get token
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    response = client.post("/api/v1/policies/", json=policy_data, headers=headers)
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "Strict Policy"
    assert data["safe_search_enabled"] is True
    assert len(data["rules"]) == 1
    assert data["rules"][0]["target"] == "example.com"

def test_unauthorized_access(client):
    response = client.get("/api/v1/policies/")
    assert response.status_code == 401
