from typing import Annotated
import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from pydantic import ValidationError
from sqlalchemy.orm import Session
from jwt.exceptions import InvalidTokenError

from app.core.config import settings
from app.core.database import get_db
from app.core.security import ALGORITHM
from app.models.admin import Admin
from app.schemas.token import TokenPayload

reusable_oauth2 = OAuth2PasswordBearer(
    tokenUrl=f"{settings.API_V1_STR}/auth/login"
)

SessionDep = Annotated[Session, Depends(get_db)]
TokenDep = Annotated[str, Depends(reusable_oauth2)]

def get_current_admin(session: SessionDep, token: TokenDep) -> Admin:
    try:
        payload = jwt.decode(
            token, settings.SECRET_KEY, algorithms=[ALGORITHM]
        )
        token_data = TokenPayload(**payload)
    except (InvalidTokenError, ValidationError):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Could not validate credentials",
        )
    admin = session.query(Admin).filter(Admin.id == int(token_data.sub)).first()
    if not admin:
        raise HTTPException(status_code=404, detail="Admin not found")
    return admin

AdminDep = Annotated[Admin, Depends(get_current_admin)]
