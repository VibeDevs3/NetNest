from datetime import datetime
from typing import Optional

from pydantic import BaseModel, Field


class FilteringStatusResponse(BaseModel):
    filtering_enabled: bool
    # Populated when a temporary pause is scheduled. Filtering is disabled
    # while this instant is in the future and is re-enabled automatically by
    # the reconciliation loop once it passes.
    paused_until: Optional[datetime] = None


class FilteringUpdateRequest(BaseModel):
    enabled: bool


class FilteringPauseRequest(BaseModel):
    duration_minutes: int = Field(default=30, ge=1, le=1440)


class SystemInfoResponse(BaseModel):
    box_name: str
    lan_ip: Optional[str] = None
    dns_port: int = 53
    dns_engine_version: Optional[str] = None
    # Median of three real DNS probes. None when the probe cannot complete;
    # never reported as zero.
    dns_latency_ms: Optional[int] = None
    filtering_enabled: bool
    filtering_paused_until: Optional[datetime] = None
    last_activity_sync_at: Optional[datetime] = None
