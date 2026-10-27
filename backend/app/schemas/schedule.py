from pydantic import BaseModel, ConfigDict, field_validator
from typing import Optional, List
from datetime import time, datetime
try:
    from zoneinfo import ZoneInfo, available_timezones
except ImportError:
    from backports.zoneinfo import ZoneInfo, available_timezones

from app.schemas.common import as_utc_optional

class ScheduleBase(BaseModel):
    name: str
    policy_id: int
    days: str # "0,1,2,3,4,5,6"
    start_time: time
    end_time: time
    timezone: str = "UTC"
    enabled: bool = True
    paused_until: Optional[datetime] = None

    @field_validator("timezone")
    @classmethod
    def validate_timezone(cls, v: str) -> str:
        if v not in available_timezones():
            raise ValueError("Invalid timezone")
        return v
        
    @field_validator("days")
    @classmethod
    def validate_days(cls, v: str) -> str:
        parts = v.split(',')
        try:
            for p in parts:
                day = int(p.strip())
                if day < 0 or day > 6:
                    raise ValueError("Day must be between 0 and 6")
        except ValueError:
             raise ValueError("Days must be comma-separated integers 0-6")
        return v

class ScheduleCreate(ScheduleBase):
    target_profile_id: Optional[int] = None
    target_device_id: Optional[int] = None

class ScheduleUpdate(BaseModel):
    name: Optional[str] = None
    policy_id: Optional[int] = None
    days: Optional[str] = None
    start_time: Optional[time] = None
    end_time: Optional[time] = None
    timezone: Optional[str] = None
    enabled: Optional[bool] = None
    paused_until: Optional[datetime] = None
    target_profile_id: Optional[int] = None
    target_device_id: Optional[int] = None

class SchedulePauseRequest(BaseModel):
    duration_minutes: int = 60

    @field_validator("duration_minutes")
    @classmethod
    def validate_duration(cls, v: int) -> int:
        if v <= 0:
            raise ValueError("Duration must be greater than 0 minutes")
        return v

class ScheduleResponse(ScheduleBase):
    id: int
    created_at: datetime
    updated_at: datetime

    model_config = ConfigDict(from_attributes=True)

    @field_validator("paused_until", "created_at", "updated_at", mode="after")
    @classmethod
    def _timestamps_as_utc(cls, value: Optional[datetime]) -> Optional[datetime]:
        """Emit unambiguous instants for the timestamps the app displays.

        ``paused_until`` drives the "Paused until 9:30 PM" card, so a value with
        no offset would be unparseable on the client and the pause would look
        like it had expired the instant it started.
        """
        return as_utc_optional(value)
