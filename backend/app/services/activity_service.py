from sqlalchemy.orm import Session
from sqlalchemy import func, select, delete
from sqlalchemy.dialects.sqlite import insert
from app.models.activity import ActivityEvent
from app.models.device import Device
from app.schemas.activity import ActivityEventCreate, ActivitySummaryResponse
from datetime import datetime, timedelta, timezone
from typing import List, Optional

def ingest_batch(db: Session, events_in: list[ActivityEventCreate]) -> int:
    if not events_in:
        return 0
    
    stmt = insert(ActivityEvent).values([e.model_dump() for e in events_in])
    stmt = stmt.on_conflict_do_nothing(index_elements=['source_fingerprint'])
    
    result = db.execute(stmt)
    return result.rowcount

def delete_expired(db: Session, now: datetime, retention_days: int, chunk_size: int = 5000) -> int:
    cutoff = now - timedelta(days=retention_days)
    
    # SQLite delete with limit isn't standard, but we can delete in chunks if needed.
    # Simple approach for SQLite:
    stmt = delete(ActivityEvent).where(ActivityEvent.timestamp < cutoff)
    result = db.execute(stmt)
    return result.rowcount

def clear_activity(
    db: Session,
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    action: Optional[str] = None
) -> int:
    stmt = delete(ActivityEvent)
    if device_id is not None:
        stmt = stmt.where(ActivityEvent.device_id == device_id)
    elif profile_id is not None:
        device_ids_subquery = select(Device.id).where(Device.profile_id == profile_id)
        stmt = stmt.where(ActivityEvent.device_id.in_(device_ids_subquery))
    if action:
        stmt = stmt.where(ActivityEvent.action == action)
    result = db.execute(stmt)
    db.commit()
    return result.rowcount

def _normalize_dt(dt: datetime | None) -> datetime | None:
    if not dt:
        return None
    return dt.astimezone(timezone.utc)

def get_recent_activity(
    db: Session, 
    skip: int = 0, 
    limit: int = 100,
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    action: Optional[str] = None,
    category: Optional[str] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
) -> List[ActivityEvent]:
    
    query = db.query(ActivityEvent)
    
    if device_id is not None:
        query = query.filter(ActivityEvent.device_id == device_id)
    elif profile_id is not None:
        device_ids_subquery = select(Device.id).where(Device.profile_id == profile_id)
        query = query.filter(ActivityEvent.device_id.in_(device_ids_subquery))
    if action:
        query = query.filter(ActivityEvent.action == action)
    if category:
        query = query.filter(ActivityEvent.category == category)
        
    start_time_utc = _normalize_dt(start_time)
    end_time_utc = _normalize_dt(end_time)
        
    if start_time_utc:
        query = query.filter(ActivityEvent.timestamp >= start_time_utc)
    if end_time_utc:
        query = query.filter(ActivityEvent.timestamp <= end_time_utc)
        
    # Order by timestamp descending for recent history
    return query.order_by(ActivityEvent.timestamp.desc()).offset(skip).limit(limit).all()

def get_summary(
    db: Session,
    device_id: Optional[int] = None,
    profile_id: Optional[int] = None,
    start_time: Optional[datetime] = None,
    end_time: Optional[datetime] = None
) -> ActivitySummaryResponse:
    
    query = db.query(ActivityEvent.action, func.count(ActivityEvent.id))
    
    if device_id is not None:
        query = query.filter(ActivityEvent.device_id == device_id)
    elif profile_id is not None:
        device_ids_subquery = select(Device.id).where(Device.profile_id == profile_id)
        query = query.filter(ActivityEvent.device_id.in_(device_ids_subquery))
        
    start_time_utc = _normalize_dt(start_time)
    end_time_utc = _normalize_dt(end_time)
        
    if start_time_utc:
        query = query.filter(ActivityEvent.timestamp >= start_time_utc)
    if end_time_utc:
        query = query.filter(ActivityEvent.timestamp <= end_time_utc)
        
    stats = query.group_by(ActivityEvent.action).all()
    
    total = sum(count for _, count in stats)
    allowed = sum(count for action, count in stats if action == "ALLOW")
    blocked = sum(count for action, count in stats if action == "BLOCK")
    
    # Blocked by category
    category_query = db.query(ActivityEvent.category, func.count(ActivityEvent.id)).\
        filter(ActivityEvent.action == "BLOCK").\
        filter(ActivityEvent.category.isnot(None))
        
    if device_id is not None:
        category_query = category_query.filter(ActivityEvent.device_id == device_id)
    elif profile_id is not None:
        device_ids_subquery = select(Device.id).where(Device.profile_id == profile_id)
        category_query = category_query.filter(ActivityEvent.device_id.in_(device_ids_subquery))
    if start_time_utc:
        category_query = category_query.filter(ActivityEvent.timestamp >= start_time_utc)
    if end_time_utc:
        category_query = category_query.filter(ActivityEvent.timestamp <= end_time_utc)
        
    category_stats = category_query.group_by(ActivityEvent.category).all()
    
    blocked_by_cat = {cat: count for cat, count in category_stats if cat}
    
    return ActivitySummaryResponse(
        total_queries=total,
        allowed_queries=allowed,
        blocked_queries=blocked,
        blocked_by_category=blocked_by_cat
    )
