from sqlalchemy.orm import Session
from sqlalchemy import func, select, delete
from sqlalchemy.dialects.sqlite import insert
from app.models.activity import ActivityEvent, HourlyActivityAggregate
from app.models.device import Device
from app.integrations.adguard.schemas import AdGuardStatsResponse
from app.schemas.activity import (
    ActivityBucketResponse,
    ActivityEventCreate,
    ActivitySummaryResponse,
    ActivityTimeseriesResponse,
    ActivityTotalsResponse,
)
from datetime import datetime, timedelta, timezone
from typing import List, Optional
from zoneinfo import ZoneInfo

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

def sync_hourly_stats(db: Session, stats: AdGuardStatsResponse, now: datetime) -> int:
    """
    Ingests hourly aggregated query counts from AdGuard Home into HourlyActivityAggregate.
    AdGuard returns a sliding 24-hour array where stats.dns_queries[-1] is the current hour.
    """
    if not stats or not isinstance(getattr(stats, "dns_queries", None), list) or not stats.dns_queries:
        return 0

    now_utc = now if now.tzinfo is not None else now.replace(tzinfo=timezone.utc)
    current_hour = now_utc.replace(minute=0, second=0, microsecond=0)

    total_buckets = len(stats.dns_queries)
    blocked_buckets = len(stats.blocked_filtering) if stats.blocked_filtering else 0

    upserted = 0
    for i in range(total_buckets):
        hours_ago = (total_buckets - 1) - i
        hour_start = (current_hour - timedelta(hours=hours_ago)).replace(tzinfo=None)
        total_q = stats.dns_queries[i]
        blocked_q = stats.blocked_filtering[i] if i < blocked_buckets else 0

        # Query existing record
        rec = db.query(HourlyActivityAggregate).filter(HourlyActivityAggregate.hour_start == hour_start).first()
        if rec:
            if rec.total_queries != total_q or rec.blocked_queries != blocked_q:
                rec.total_queries = max(rec.total_queries, total_q)
                rec.blocked_queries = max(rec.blocked_queries, blocked_q)
                rec.updated_at = now_utc.replace(tzinfo=None)
                upserted += 1
        else:
            new_rec = HourlyActivityAggregate(
                hour_start=hour_start,
                total_queries=total_q,
                blocked_queries=blocked_q,
                created_at=now_utc.replace(tzinfo=None),
                updated_at=now_utc.replace(tzinfo=None)
            )
            db.add(new_rec)
            upserted += 1

    db.commit()
    return upserted

def delete_expired_aggregates(db: Session, now: datetime, retention_days: int) -> int:
    cutoff = now - timedelta(days=retention_days)
    if cutoff.tzinfo is not None:
        cutoff = cutoff.replace(tzinfo=None)
    stmt = delete(HourlyActivityAggregate).where(HourlyActivityAggregate.hour_start < cutoff).execution_options(synchronize_session=False)
    result = db.execute(stmt)
    db.commit()
    return result.rowcount

def purge_allowed_events(db: Session) -> int:
    """Purges all legacy ALLOW rows from activity_events, strictly enforcing block-only storage."""
    stmt = delete(ActivityEvent).where(ActivityEvent.action == "ALLOW")
    result = db.execute(stmt)
    db.commit()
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
    end_time: Optional[datetime] = None,
    client: Optional[object] = None,
) -> ActivitySummaryResponse:
    if client and hasattr(client, "get_stats"):
        try:
            stats = client.get_stats(time_units="hours")
            sync_hourly_stats(db, stats, datetime.now(timezone.utc))
        except Exception:
            pass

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

    # If unfiltered across the network, source total queries and blocks from HourlyActivityAggregate
    if device_id is None and profile_id is None:
        agg_query = db.query(
            func.coalesce(func.sum(HourlyActivityAggregate.total_queries), 0),
            func.coalesce(func.sum(HourlyActivityAggregate.blocked_queries), 0)
        )
        if start_time_utc:
            agg_query = agg_query.filter(HourlyActivityAggregate.hour_start >= start_time_utc.replace(tzinfo=None))
        if end_time_utc:
            agg_query = agg_query.filter(HourlyActivityAggregate.hour_start <= end_time_utc.replace(tzinfo=None))
        agg_total, agg_blocked = agg_query.first()
        if agg_total > 0:
            total = max(agg_total, total)
            blocked = max(agg_blocked, blocked)
            allowed = max(0, total - blocked)
    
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


_TIMESERIES_STEPS = {
    "hour": timedelta(hours=1),
    "day": timedelta(days=1),
}


def get_timeseries(
    db: Session,
    range_key: str = "today",
    bucket: str = "hour",
    tz_name: str = "Asia/Dhaka",
    now: Optional[datetime] = None,
    client: Optional[object] = None,
) -> ActivityTimeseriesResponse:
    """Bucketed query volume for the dashboard chart.

    Buckets are aligned to local midnight in ``tz_name``, not to UTC, so a
    "today" chart starts when the parent's day starts. Aggregation runs in two
    passes: SQLite groups by UTC hour (cheap, indexed on timestamp), then each
    hourly label is shifted into the target zone and folded into the requested
    bucket. This keeps the scan bounded and avoids trusting SQLite's timezone
    handling.
    """
    if range_key not in ("today", "7d"):
        raise ValueError(f"Unsupported range: {range_key}")
    if bucket not in _TIMESERIES_STEPS:
        raise ValueError(f"Unsupported bucket: {bucket}")

    tz = ZoneInfo(tz_name)
    now_utc = now or datetime.now(timezone.utc)
    if now_utc.tzinfo is None:
        now_utc = now_utc.replace(tzinfo=timezone.utc)
    now_local = now_utc.astimezone(tz)

    if client and hasattr(client, "get_stats"):
        try:
            stats = client.get_stats(time_units="hours")
            sync_hourly_stats(db, stats, now_utc)
        except Exception:
            pass

    window_days = 1 if range_key == "today" else 7
    start_local = now_local.replace(hour=0, minute=0, second=0, microsecond=0)
    start_local -= timedelta(days=window_days - 1)
    end_local = start_local + timedelta(days=window_days)

    step = _TIMESERIES_STEPS[bucket]
    bucket_count = window_days * 24 if bucket == "hour" else window_days
    bucket_starts = [start_local + (step * index) for index in range(bucket_count)]

    start_utc = start_local.astimezone(timezone.utc)
    end_utc = end_local.astimezone(timezone.utc)

    start_utc_naive = start_utc.replace(tzinfo=None)
    end_utc_naive = end_utc.replace(tzinfo=None)

    # 1. Fetch metric-plane hourly aggregates
    aggregates = (
        db.query(
            HourlyActivityAggregate.hour_start,
            HourlyActivityAggregate.total_queries,
            HourlyActivityAggregate.blocked_queries,
        )
        .filter(HourlyActivityAggregate.hour_start >= start_utc_naive)
        .filter(HourlyActivityAggregate.hour_start < end_utc_naive)
        .all()
    )

    # 2. Fetch event-plane discrete records
    rows = (
        db.query(
            func.strftime("%Y-%m-%d %H", ActivityEvent.timestamp).label("hour_key"),
            ActivityEvent.action,
            func.count(ActivityEvent.id),
        )
        .filter(ActivityEvent.timestamp >= start_utc)
        .filter(ActivityEvent.timestamp < end_utc)
        .group_by("hour_key", ActivityEvent.action)
        .all()
    )

    accumulator = [{"total": 0, "blocked": 0, "allowed": 0} for _ in range(bucket_count)]

    # Fold aggregates into buckets
    for hour_start, total_q, blocked_q in aggregates:
        hour_dt = hour_start if hour_start.tzinfo is not None else hour_start.replace(tzinfo=timezone.utc)
        local_hour = hour_dt.astimezone(tz).replace(minute=0, second=0, microsecond=0)
        if bucket == "hour":
            index = int((local_hour - start_local).total_seconds() // 3600)
        else:
            index = (local_hour.date() - start_local.date()).days

        if 0 <= index < bucket_count:
            entry = accumulator[index]
            entry["total"] += total_q
            entry["blocked"] += blocked_q

    # Fold discrete events into temporary bucket map
    event_counts = [{"total": 0, "blocked": 0, "allowed": 0} for _ in range(bucket_count)]
    for hour_key, action, count in rows:
        if not hour_key:
            continue
        try:
            hour_utc = datetime.strptime(hour_key, "%Y-%m-%d %H").replace(tzinfo=timezone.utc)
        except ValueError:
            continue

        local_hour = hour_utc.astimezone(tz).replace(minute=0, second=0, microsecond=0)
        if bucket == "hour":
            index = int((local_hour - start_local).total_seconds() // 3600)
        else:
            index = (local_hour.date() - start_local.date()).days

        if 0 <= index < bucket_count:
            ev = event_counts[index]
            ev["total"] += count
            if action == "BLOCK":
                ev["blocked"] += count
            elif action == "ALLOW":
                ev["allowed"] += count

    # Combine: aggregate metric plane takes precedence for total/blocked volume,
    # and event-plane provides discrete fallback.
    for index in range(bucket_count):
        entry = accumulator[index]
        ev = event_counts[index]
        entry["total"] = max(entry["total"], ev["total"])
        entry["blocked"] = max(entry["blocked"], ev["blocked"])
        if entry["total"] > 0:
            entry["allowed"] = max(ev["allowed"], entry["total"] - entry["blocked"])
        else:
            entry["allowed"] = 0

    buckets = [
        ActivityBucketResponse(
            start=bucket_starts[index],
            total=entry["total"],
            blocked=entry["blocked"],
            allowed=entry["allowed"],
        )
        for index, entry in enumerate(accumulator)
    ]

    return ActivityTimeseriesResponse(
        range=range_key,
        bucket=bucket,
        tz=tz_name,
        generated_at=now_utc,
        totals=ActivityTotalsResponse(
            total=sum(entry["total"] for entry in accumulator),
            blocked=sum(entry["blocked"] for entry in accumulator),
            allowed=sum(entry["allowed"] for entry in accumulator),
        ),
        buckets=buckets,
    )
