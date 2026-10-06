from typing import Annotated
from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import OAuth2PasswordRequestForm
from app.api.deps import SessionDep, AdminDep
from app.schemas.token import Token
from app.schemas.admin import AdminResponse
from app.models.admin import Admin
from app.core.security import verify_password, create_access_token

router = APIRouter()

@router.post("/login", response_model=Token)
def login_access_token(
    session: SessionDep, form_data: Annotated[OAuth2PasswordRequestForm, Depends()]
) -> Token:
    """
    OAuth2 compatible token login, get an access token for future requests
    """
    admin = session.query(Admin).filter(Admin.username == form_data.username).first()
    if not admin or not verify_password(form_data.password, admin.hashed_password):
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
