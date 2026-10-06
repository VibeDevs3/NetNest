from sqlalchemy.orm import Session
from sqlalchemy import func
from app.models.activity import ActivityEvent
from app.schemas.activity import ActivityEventCreate, ActivitySummaryResponse
from datetime import datetime
from typing import List, Optional

def ingest_event(db: Session, event_in: ActivityEventCreate) -> ActivityEvent:
    """
    Ingests a single DNS event.
    Note: Currently, AdGuard integration is pending Phase 7. 
    This serves as the ingestion hook once the adapter is built.
    """
    db_obj = ActivityEvent(**event_in.model_dump())
    db.add(db_obj)
    db.commit()
    db.refresh(db_obj)
    return db_obj

def get_recent_activity(
    db: Session, 
    skip: int = 0, 
    limit: int = 100,
    device_id: Optional[int] = None,
    action: Optional[str] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
) -> List[ActivityEvent]:
    
    query = db.query(ActivityEvent)
    
    if device_id is not None:
        query = query.filter(ActivityEvent.device_id == device_id)
    if action:
        query = query.filter(ActivityEvent.action == action)
    if start_time:
        query = query.filter(ActivityEvent.timestamp >= start_time)
    if end_time:
        query = query.filter(ActivityEvent.timestamp <= end_time)
        
    # Order by timestamp descending for recent history
    return query.order_by(ActivityEvent.timestamp.desc()).offset(skip).limit(limit).all()

def get_summary(
    db: Session,
    device_id: Optional[int] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
) -> ActivitySummaryResponse:
    
    query = db.query(ActivityEvent)
    
    if device_id is not None:
        query = query.filter(ActivityEvent.device_id == device_id)
    if start_time:
        query = query.filter(ActivityEvent.timestamp >= start_time)
    if end_time:
        query = query.filter(ActivityEvent.timestamp <= end_time)
        
    total = query.count()
    allowed = query.filter(ActivityEvent.action == "ALLOW").count()
    blocked = query.filter(ActivityEvent.action == "BLOCK").count()
    
    # Blocked by category
    category_query = db.query(ActivityEvent.category, func.count(ActivityEvent.id)).\
        filter(ActivityEvent.action == "BLOCK").\
        filter(ActivityEvent.category.isnot(None))
        
    if device_id is not None:
        category_query = category_query.filter(ActivityEvent.device_id == device_id)
    if start_time:
        category_query = category_query.filter(ActivityEvent.timestamp >= start_time)
    if end_time:
        category_query = category_query.filter(ActivityEvent.timestamp <= end_time)
        
    category_stats = category_query.group_by(ActivityEvent.category).all()
    
    blocked_by_cat = {cat: count for cat, count in category_stats if cat}
    
    return ActivitySummaryResponse(
        total_queries=total,
        allowed_queries=allowed,
        blocked_queries=blocked,
        blocked_by_category=blocked_by_cat
    )
