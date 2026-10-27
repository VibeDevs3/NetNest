from typing import List, Optional, Literal
from zoneinfo import ZoneInfoNotFoundError

from fastapi import APIRouter, Query, HTTPException
from datetime import datetime
from app.api.deps import SessionDep, AdminDep
from app.core.config import settings
from app.schemas.activity import (
    ActivityEventResponse,
    ActivitySummaryResponse,
    ActivityClearResponse,
    ActivityTimeseriesResponse,
)
from app.services.activity_service import (
    get_recent_activity,
    get_summary,
    get_timeseries,
    clear_activity,
)

router = APIRouter()

@router.get("/", response_model=List[ActivityEventResponse])
def read_activity(
    db: SessionDep, 
    current_admin: AdminDep,
    skip: int = Query(0, ge=0), 
    limit: int = Query(100, ge=1, le=1000),
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    action: Optional[Literal["ALLOW", "BLOCK"]] = None,
    category: Optional[str] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
):
    """
    Retrieve paginated activity history, optionally filtered.
    """
    return get_recent_activity(
        db, 
        skip=skip, 
        limit=limit, 
        device_id=device_id, 
        profile_id=profile_id,
        action=action, 
        category=category,
        start_time=start_time, 
        end_time=end_time
    )

@router.get("/timeseries", response_model=ActivityTimeseriesResponse)
def read_activity_timeseries(
    db: SessionDep,
    current_admin: AdminDep,
    range: Literal["today", "7d"] = Query("today"),
    bucket: Literal["hour", "day"] = Query("hour"),
    tz: str = Query(default=settings.DEFAULT_TIMEZONE),
):
    """
    Retrieve bucketed query volume aligned to local midnight in ``tz``.

    Every bucket in the window is returned, including empty ones, so clients
    never have to infer missing periods.
    """
    try:
        return get_timeseries(db, range_key=range, bucket=bucket, tz_name=tz)
    except ZoneInfoNotFoundError:
        raise HTTPException(status_code=400, detail=f"Unknown timezone: {tz}")


@router.get("/summary", response_model=ActivitySummaryResponse)
def read_activity_summary(
    db: SessionDep, 
    current_admin: AdminDep,
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
):
    """
    Retrieve aggregated summary statistics for activity.
    """
    return get_summary(
        db, 
        device_id=device_id, 
        profile_id=profile_id,
        start_time=start_time, 
        end_time=end_time
    )

@router.delete("/", response_model=ActivityClearResponse)
def clear_activity_events(
    db: SessionDep,
    current_admin: AdminDep,
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    action: Optional[Literal["ALLOW", "BLOCK"]] = None,
):
    """
    Clear activity events with optional scoping by device, profile, or action.
    """
    deleted_count = clear_activity(
        db,
        device_id=device_id,
        profile_id=profile_id,
        action=action,
    )
    return ActivityClearResponse(status="success", deleted_count=deleted_count)
