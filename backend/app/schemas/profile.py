from pydantic import BaseModel, ConfigDict
from typing import Optional
from datetime import datetime

class ProfileBase(BaseModel):
    name: str
    description: Optional[str] = None
    enabled: bool = True
    policy_id: Optional[int] = None

class ProfileCreate(ProfileBase):
    pass

class ProfileUpdate(BaseModel):
    name: Optional[str] = None
    description: Optional[str] = None
    enabled: Optional[bool] = None
    policy_id: Optional[int] = None

class ProfileResponse(ProfileBase):
    id: int
    created_at: datetime
    updated_at: datetime
    model_config = ConfigDict(from_attributes=True)
