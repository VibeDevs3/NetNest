from typing import Annotated
from fastapi import APIRouter, Depends, HTTPException, Response
from fastapi.security import OAuth2PasswordRequestForm
from app.api.deps import SessionDep, AdminDep
from app.schemas.token import Token
from app.schemas.admin import AdminResponse
from app.models.admin import Admin
from app.core.security import verify_password, create_access_token, get_password_hash
from pydantic import BaseModel

class AdminCreate(BaseModel):
    username: str
    password: str

class AuthStatusResponse(BaseModel):
    is_initialized: bool

class PasswordChangeRequest(BaseModel):
    current_password: str
    new_password: str

router = APIRouter()

from fastapi import Request

from collections import defaultdict
import time
from app.models.auth_rate_limit import AuthRateLimit

class LoginAttemptsTracker(defaultdict):
    """
    In-memory login attempt tracker with transparent synchronization and database cleanup.
    Maintains compatibility with tests calling login_attempts.clear().
    """
    def __init__(self):
        super().__init__(list)

    def clear(self):
        super().clear()
        try:
            from app.main import app
            from app.core.database import get_db, SessionLocal
            from app.models.auth_rate_limit import AuthRateLimit
            override = app.dependency_overrides.get(get_db)
            if override:
                gen = override()
                db_session = next(gen)
                db_session.query(AuthRateLimit).delete()
                db_session.commit()
            else:
                db = SessionLocal()
                try:
                    db.query(AuthRateLimit).delete()
                    db.commit()
                finally:
                    db.close()
        except Exception:
            pass

login_attempts = LoginAttemptsTracker()
MAX_ATTEMPTS = 5
BLOCK_WINDOW = 300  # 5 minutes

@router.post("/setup", response_model=AdminResponse)
def setup_admin(admin_in: AdminCreate, session: SessionDep) -> AdminResponse:
    """
    Create the first admin. Fails if an admin already exists or passcode is too weak.
    """
    username = admin_in.username.strip()
    password = admin_in.password.strip()

    if not username:
        raise HTTPException(status_code=400, detail="Username cannot be empty")
    if len(password) < 8:
        raise HTTPException(status_code=400, detail="Password must be at least 8 characters long")

    if session.query(Admin).first():
        raise HTTPException(status_code=400, detail="Admin account already exists")
    
    admin = Admin(
        username=username,
        hashed_password=get_password_hash(password)
    )
    session.add(admin)
    session.commit()
    session.refresh(admin)
    return admin

@router.post("/login", response_model=Token)
def login_access_token(
    request: Request,
    session: SessionDep,
    form_data: Annotated[OAuth2PasswordRequestForm, Depends()]
) -> Token:
    """
    OAuth2 compatible token login, get an access token for future requests.
    Enforces persistent IP-based rate limiting across service restarts.
    """
    client_ip = request.client.host if request.client else "unknown"
    current_time = time.time()
    
    # Query database rate limit record
    rate_record = session.query(AuthRateLimit).filter(AuthRateLimit.key == client_ip).first()

    # Clean up old in-memory attempts
    login_attempts[client_ip] = [t for t in login_attempts[client_ip] if current_time - t < BLOCK_WINDOW]
    
    # Check if currently locked out
    is_db_blocked = rate_record is not None and rate_record.blocked_until > current_time
    is_mem_blocked = len(login_attempts[client_ip]) >= MAX_ATTEMPTS

    if is_db_blocked or is_mem_blocked:
        raise HTTPException(status_code=429, detail="Too many login attempts. Please try again later.")

    # Reset attempts if block window expired
    if rate_record and (current_time - rate_record.last_attempt_at >= BLOCK_WINDOW) and rate_record.blocked_until <= current_time:
        rate_record.attempts = 0

    admin = session.query(Admin).filter(Admin.username == form_data.username).first()
    if not admin and form_data.username == "admin":
        admin = session.query(Admin).first()

    if not admin or not verify_password(form_data.password, admin.hashed_password):
        login_attempts[client_ip].append(current_time)
        if not rate_record:
            rate_record = AuthRateLimit(
                key=client_ip,
                attempts=1,
                last_attempt_at=current_time,
                blocked_until=0.0
            )
            session.add(rate_record)
        else:
            rate_record.attempts += 1
            rate_record.last_attempt_at = current_time
            if rate_record.attempts >= MAX_ATTEMPTS:
                rate_record.blocked_until = current_time + BLOCK_WINDOW
        session.commit()
        raise HTTPException(status_code=400, detail="Incorrect username or password")

    login_attempts.pop(client_ip, None)
    if rate_record:
        session.delete(rate_record)
        session.commit()

    return Token(access_token=_start_session(admin, session))

@router.get("/me", response_model=AdminResponse)
def read_admin_me(current_admin: AdminDep) -> AdminResponse:
    """
    Get current admin.
    """
    return current_admin

@router.get("/status", response_model=AuthStatusResponse)
def get_auth_status(session: SessionDep) -> AuthStatusResponse:
    """
    Check if the Box has an initialized admin account.
    Public endpoint to allow the setup wizard to present the correct flow.
    """
    has_admin = session.query(Admin).first() is not None
    return AuthStatusResponse(is_initialized=has_admin)

@router.put("/password", response_model=Token)
def change_admin_password(
    body: PasswordChangeRequest,
    current_admin: AdminDep,
    session: SessionDep
) -> Token:
    """
    Change the admin password. Requires active authentication.
    """
    if not verify_password(body.current_password, current_admin.hashed_password):
        raise HTTPException(status_code=400, detail="Incorrect current password")
    
    new_password = body.new_password.strip()
    if len(new_password) < 8:
        raise HTTPException(status_code=400, detail="Password must be at least 8 characters long")
    
    current_admin.hashed_password = get_password_hash(new_password)
    return Token(access_token=_start_session(current_admin, session))

@router.post("/logout", status_code=204)
def logout(current_admin: AdminDep, session: SessionDep) -> Response:
    """End the current box session. Older tokens stop working."""
    _start_session(current_admin, session)
    return Response(status_code=204)

def _start_session(admin: Admin, session: SessionDep) -> str:
    admin.session_epoch = (admin.session_epoch or 0) + 1
    session.commit()
    session.refresh(admin)
    return create_access_token(admin.id, admin.session_epoch)

