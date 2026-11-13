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

def test_login_with_default_admin_username_for_single_admin(client, test_admin):
    # App sends username="admin" by default in passcode mode
    login_data = {
        "username": "admin",
        "password": "testpassword"
    }
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 200
    assert "access_token" in response.json()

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

def test_setup_password_too_short(client, db):
    from app.models.admin import Admin
    db.query(Admin).delete()
    db.commit()

    setup_data = {
        "username": "newadmin",
        "password": "short"
    }
    response = client.post("/api/v1/auth/setup", json=setup_data)
    assert response.status_code == 400
    assert response.json()["detail"] == "Password must be at least 8 characters long"

def test_setup_empty_username(client, db):
    from app.models.admin import Admin
    db.query(Admin).delete()
    db.commit()

    setup_data = {
        "username": "   ",
        "password": "validPassword123"
    }
    response = client.post("/api/v1/auth/setup", json=setup_data)
    assert response.status_code == 400
    assert response.json()["detail"] == "Username cannot be empty"

def test_security_headers_present(client):
    response = client.get("/api/v1/health")
    assert response.headers.get("X-Content-Type-Options") == "nosniff"
    assert response.headers.get("X-Frame-Options") == "DENY"
    assert response.headers.get("Referrer-Policy") == "strict-origin-when-cross-origin"

def test_missing_token(client):
    response = client.get("/api/v1/auth/me")
    assert response.status_code == 401
    assert response.json()["detail"] == "Not authenticated"

def test_invalid_token(client):
    response = client.get("/api/v1/auth/me", headers={"Authorization": "Bearer invalid.token.here"})
    assert response.status_code == 401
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

def test_rate_limit_db_persistence(client, test_admin, db):
    from app.models.auth_rate_limit import AuthRateLimit
    from app.api.v1.endpoints.auth import login_attempts
    import time

    login_attempts.clear()
    login_data = {
        "username": "testadmin",
        "password": "wrongpassword"
    }
    for _ in range(5):
        client.post("/api/v1/auth/login", data=login_data)

    # Verify DB has record with blocked_until
    record = db.query(AuthRateLimit).first()
    assert record is not None
    assert record.attempts == 5
    assert record.blocked_until > time.time()

    # Clear ONLY in-memory dict simulating app restart where RAM is lost but SQLite survives
    dict.clear(login_attempts)

    # Next attempt should still be 429 from SQLite
    response = client.post("/api/v1/auth/login", data=login_data)
    assert response.status_code == 429
    assert response.json()["detail"] == "Too many login attempts. Please try again later."

def test_auth_status_uninitialized(client, db):
    from app.models.admin import Admin
    db.query(Admin).delete()
    db.commit()

    response = client.get("/api/v1/auth/status")
    assert response.status_code == 200
    assert response.json() == {"is_initialized": False}

def test_auth_status_initialized(client, test_admin):
    response = client.get("/api/v1/auth/status")
    assert response.status_code == 200
    assert response.json() == {"is_initialized": True}

def test_change_password_success(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]

    change_payload = {
        "current_password": "testpassword",
        "new_password": "newSecurePassword123"
    }
    response = client.put(
        "/api/v1/auth/password",
        json=change_payload,
        headers={"Authorization": f"Bearer {token}"}
    )
    assert response.status_code == 200
    assert "access_token" in response.json()

    # Old password should no longer work
    r_old = client.post("/api/v1/auth/login", data=login_data)
    assert r_old.status_code == 400

    # New password should work
    r_new = client.post("/api/v1/auth/login", data={"username": "testadmin", "password": "newSecurePassword123"})
    assert r_new.status_code == 200

def test_change_password_incorrect_current(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]

    change_payload = {
        "current_password": "wrongOldPassword",
        "new_password": "newSecurePassword123"
    }
    response = client.put(
        "/api/v1/auth/password",
        json=change_payload,
        headers={"Authorization": f"Bearer {token}"}
    )
    assert response.status_code == 400
    assert response.json()["detail"] == "Incorrect current password"

def test_change_password_too_short(client, test_admin):
    login_data = {"username": "testadmin", "password": "testpassword"}
    r = client.post("/api/v1/auth/login", data=login_data)
    token = r.json()["access_token"]

    change_payload = {
        "current_password": "testpassword",
        "new_password": "short"
    }
    response = client.put(
        "/api/v1/auth/password",
        json=change_payload,
        headers={"Authorization": f"Bearer {token}"}
    )
    assert response.status_code == 400
    assert response.json()["detail"] == "Password must be at least 8 characters long"

def test_logout_revokes_the_token(client, test_admin):
    token = client.post(
        "/api/v1/auth/login",
        data={"username": "testadmin", "password": "testpassword"},
    ).json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    logout = client.post("/api/v1/auth/logout", headers=headers)
    assert logout.status_code == 204

    me = client.get("/api/v1/auth/me", headers=headers)
    assert me.status_code == 401


def test_password_change_revokes_the_previous_token(client, test_admin):
    token = client.post(
        "/api/v1/auth/login",
        data={"username": "testadmin", "password": "testpassword"},
    ).json()["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    changed = client.put(
        "/api/v1/auth/password",
        json={"current_password": "testpassword", "new_password": "newSecurePassword123"},
        headers=headers,
    )
    assert changed.status_code == 200

    stale = client.get("/api/v1/auth/me", headers=headers)
    assert stale.status_code == 401

    fresh = client.get(
        "/api/v1/auth/me",
        headers={"Authorization": f"Bearer {changed.json()['access_token']}"},
    )
    assert fresh.status_code == 200


def test_login_replaces_the_previous_session(client, test_admin):
    first = client.post(
        "/api/v1/auth/login",
        data={"username": "testadmin", "password": "testpassword"},
    ).json()["access_token"]
    second = client.post(
        "/api/v1/auth/login",
        data={"username": "testadmin", "password": "testpassword"},
    ).json()["access_token"]

    assert client.get(
        "/api/v1/auth/me",
        headers={"Authorization": f"Bearer {first}"},
    ).status_code == 401
    assert client.get(
        "/api/v1/auth/me",
        headers={"Authorization": f"Bearer {second}"},
    ).status_code == 200


def test_change_password_unauthorized(client):
    change_payload = {
        "current_password": "testpassword",
        "new_password": "newSecurePassword123"
    }
    response = client.put("/api/v1/auth/password", json=change_payload)
    assert response.status_code == 401

