from typing import Annotated
from fastapi import APIRouter, Depends, HTTPException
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

router = APIRouter()

from fastapi import Request

# Simple in-memory rate limiter for login
from collections import defaultdict
import time

login_attempts = defaultdict(list)
MAX_ATTEMPTS = 5
BLOCK_WINDOW = 300  # 5 minutes

@router.post("/setup", response_model=AdminResponse)
def setup_admin(admin_in: AdminCreate, session: SessionDep) -> AdminResponse:
    """
    Create the first admin. Fails if an admin already exists.
    """
    if session.query(Admin).first():
        raise HTTPException(status_code=400, detail="Admin account already exists")
    
    admin = Admin(
        username=admin_in.username,
        hashed_password=get_password_hash(admin_in.password)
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
    OAuth2 compatible token login, get an access token for future requests
    """
    client_ip = request.client.host if request.client else "unknown"
    current_time = time.time()
    
    # Clean up old attempts
    login_attempts[client_ip] = [t for t in login_attempts[client_ip] if current_time - t < BLOCK_WINDOW]
    
    if len(login_attempts[client_ip]) >= MAX_ATTEMPTS:
        raise HTTPException(status_code=429, detail="Too many login attempts. Please try again later.")
        
    admin = session.query(Admin).filter(Admin.username == form_data.username).first()
    if not admin or not verify_password(form_data.password, admin.hashed_password):
        login_attempts[client_ip].append(current_time)
        raise HTTPException(status_code=400, detail="Incorrect username or password")
    
    return Token(
        access_token=create_access_token(admin.id)
    )

@router.get("/me", response_model=AdminResponse)
def read_admin_me(current_admin: AdminDep) -> AdminResponse:
    """
    Get current admin.
    """
    return current_admin
