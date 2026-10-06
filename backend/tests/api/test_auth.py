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

def test_setup_success(client, db):
    from app.models.admin import Admin
    # Ensure clean state
    db.query(Admin).delete()
    db.commit()

    setup_data = {
        "username": "newadmin",
        "password": "newpassword"
    }
    response = client.post("/api/v1/auth/setup", json=setup_data)
    assert response.status_code == 200
    assert response.json()["username"] == "newadmin"
    
    # Try setup again
    response = client.post("/api/v1/auth/setup", json=setup_data)
    assert response.status_code == 400
    assert response.json()["detail"] == "Admin account already exists"

def test_missing_token(client):
    response = client.get("/api/v1/auth/me")
    assert response.status_code == 401
    assert response.json()["detail"] == "Not authenticated"

def test_invalid_token(client):
    response = client.get("/api/v1/auth/me", headers={"Authorization": "Bearer invalid.token.here"})
    assert response.status_code == 403
    assert response.json()["detail"] == "Could not validate credentials"

def test_rate_limit(client, test_admin):
    from app.api.v1.endpoints.auth import login_attempts
    login_attempts.clear()

    login_data = {
        "username": "testadmin",
        "password": "wrongpassword"
    }
    # Fail 5 times
    for _ in range(5):
        response = client.post("/api/v1/auth/login", data=login_data)
        assert response.status_code == 400
        
    # 6th time should be 429
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 429
    assert response.json()["detail"] == "Too many login attempts. Please try again later."
