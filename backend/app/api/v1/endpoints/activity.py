from typing import List, Optional
from fastapi import APIRouter, Query, HTTPException
from datetime import datetime
from app.api.deps import SessionDep, AdminDep
from app.schemas.activity import ActivityEventResponse, ActivitySummaryResponse, ActivityEventCreate
from app.services.activity_service import get_recent_activity, get_summary, ingest_event

router = APIRouter()

@router.get("/", response_model=List[ActivityEventResponse])
def read_activity(
    db: SessionDep, 
    current_admin: AdminDep,
    skip: int = Query(0, ge=0), 
    limit: int = Query(100, ge=1, le=1000),
    device_id: Optional[int] = None,
    action: Optional[str] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
):
    """
    Retrieve paginated activity history, optionally filtered.
    """
    if action and action not in ["ALLOW", "BLOCK"]:
        raise HTTPException(status_code=400, detail="Action must be ALLOW or BLOCK")
        
    return get_recent_activity(
        db, 
        skip=skip, 
        limit=limit, 
        device_id=device_id, 
        action=action, 
        start_time=start_time, 
        end_time=end_time
    )

@router.get("/summary", response_model=ActivitySummaryResponse)
def read_activity_summary(
    db: SessionDep, 
    current_admin: AdminDep,
    device_id: Optional[int] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
):
    """
    Retrieve aggregated summary statistics for activity.
    """
    return get_summary(
        db, 
        device_id=device_id, 
        start_time=start_time, 
        end_time=end_time
    )

@router.post("/ingest", response_model=ActivityEventResponse)
def create_activity_event(
    db: SessionDep,
    event_in: ActivityEventCreate,
    current_admin: AdminDep
):
    """
    Ingest a single activity event.
    (Placeholder integration endpoint for future DNS Adapter)
    """
    if event_in.action not in ["ALLOW", "BLOCK"]:
        raise HTTPException(status_code=400, detail="Action must be ALLOW or BLOCK")
    return ingest_event(db, event_in)
