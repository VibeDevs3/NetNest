from pydantic import BaseModel, Field
from typing import Optional, List, Dict
from datetime import datetime

class ActivityEventBase(BaseModel):
    timestamp: datetime
    device_id: Optional[int] = None
    domain: str
    action: str
    category: Optional[str] = None
    rule_source: Optional[str] = None

class ActivityEventCreate(ActivityEventBase):
    pass

class ActivityEventResponse(ActivityEventBase):
    id: int

    class Config:
        from_attributes = True

class ActivitySummaryResponse(BaseModel):
    total_queries: int = 0
    blocked_queries: int = 0
    allowed_queries: int = 0
    blocked_by_category: Dict[str, int] = Field(default_factory=dict)
