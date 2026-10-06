from pydantic import BaseModel, ConfigDict
from typing import Optional
from datetime import datetime

class DeviceBase(BaseModel):
    name: str
    ip_address: Optional[str] = None
    network_identifier: str
    profile_id: Optional[int] = None
    override_policy_id: Optional[int] = None
    enabled: bool = True

class DeviceCreate(DeviceBase):
    pass

class DeviceUpdate(BaseModel):
    name: Optional[str] = None
    ip_address: Optional[str] = None
    network_identifier: Optional[str] = None
    profile_id: Optional[int] = None
    override_policy_id: Optional[int] = None
    enabled: Optional[bool] = None

class DeviceResponse(DeviceBase):
    id: int
    last_seen: Optional[datetime] = None
    created_at: datetime
    updated_at: datetime
    model_config = ConfigDict(from_attributes=True)
