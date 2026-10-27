from pydantic import BaseModel, Field, ConfigDict
from typing import Optional, Dict
from datetime import datetime

class ActivityEventBase(BaseModel):
    timestamp: datetime
    device_id: Optional[int] = None
    client_ip: Optional[str] = None
    domain: str
    action: str
    category: Optional[str] = None
    rule_source: Optional[str] = None
    matched_rule: Optional[str] = None

class ActivityEventCreate(ActivityEventBase):
    source_fingerprint: Optional[str] = None

class ActivityEventResponse(ActivityEventBase):
    id: int

    model_config = ConfigDict(from_attributes=True)

class ActivitySummaryResponse(BaseModel):
    total_queries: int = 0
    blocked_queries: int = 0
    allowed_queries: int = 0
    blocked_by_category: Dict[str, int] = Field(default_factory=dict)

class ActivityClearResponse(BaseModel):
    status: str = "success"
    deleted_count: int


class ActivityBucketResponse(BaseModel):
    # Bucket start in the requested timezone, including its UTC offset.
    start: datetime
    total: int = 0
    blocked: int = 0
    allowed: int = 0


class ActivityTotalsResponse(BaseModel):
    total: int = 0
    blocked: int = 0
    allowed: int = 0


class ActivityTimeseriesResponse(BaseModel):
    range: str
    bucket: str
    tz: str
    generated_at: datetime
    totals: ActivityTotalsResponse
    # Every bucket in the window is emitted, including empty ones, so the
    # client can render a truthful shape without inferring missing periods.
    buckets: list[ActivityBucketResponse] = Field(default_factory=list)

