def test_login_success(client, test_admin):
    login_data = {
        "username": "testadmin",
        "password": "testpassword"
    }
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 200
    tokens = response.json()
    assert "access_token" in tokens
    assert tokens["token_type"] == "bearer"

def test_login_incorrect_password(client, test_admin):
    login_data = {
        "username": "testadmin",
        "password": "wrongpassword"
    }
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 400
    assert response.json()["detail"] == "Incorrect username or password"

def test_login_nonexistent_user(client):
    login_data = {
        "username": "nonexistent",
        "password": "testpassword"
    }
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 400
    assert response.json()["detail"] == "Incorrect username or password"

def test_read_users_me(client, test_admin):
    # First login to get token
    login_data = {
        "username": "testadmin",
        "password": "testpassword"
    }
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]
    
    # Use token
    response = client.get(
        "/api/v1/auth/me",
        headers={"Authorization": f"Bearer {token}"}
    )
    assert response.status_code == 200
    admin_data = response.json()
    assert admin_data["username"] == "testadmin"
    assert "password" not in admin_data
    assert "hashed_password" not in admin_data
