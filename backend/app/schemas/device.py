from pydantic import BaseModel, ConfigDict
from typing import Optional
from datetime import datetime

class DeviceBase(BaseModel):
    name: str
    custom_name: Optional[str] = None
    brand: Optional[str] = None
    model: Optional[str] = None
    device_category: Optional[str] = "generic"
    confidence_score: Optional[float] = 0.0
    ip_address: Optional[str] = None
    network_identifier: str
    profile_id: Optional[int] = None
    override_policy_id: Optional[int] = None
    enabled: bool = True

class DeviceCreate(DeviceBase):
    pass

class DeviceUpdate(BaseModel):
    name: Optional[str] = None
    custom_name: Optional[str] = None
    brand: Optional[str] = None
    model: Optional[str] = None
    device_category: Optional[str] = None
    confidence_score: Optional[float] = None
    ip_address: Optional[str] = None
    network_identifier: Optional[str] = None
    profile_id: Optional[int] = None
    override_policy_id: Optional[int] = None
    enabled: Optional[bool] = None

class DeviceResponse(DeviceBase):
    id: int
    last_seen: Optional[datetime] = None
    is_online: bool = False
    presence_updated_at: Optional[datetime] = None
    created_at: datetime
    updated_at: datetime
    model_config = ConfigDict(from_attributes=True)
