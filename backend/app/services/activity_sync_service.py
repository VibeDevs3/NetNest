import logging
from datetime import datetime, timedelta, timezone
from sqlalchemy.orm import Session
from sqlalchemy import select

from app.models.device import Device
from app.models.integration_sync_state import IntegrationSyncState
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.integrations.adguard.mapper import map_query_log_item
from app.services import activity_service
from app.core.config import settings

logger = logging.getLogger(__name__)

class SyncResult:
    def __init__(self):
        self.inserted: int = 0
        self.skipped_malformed: int = 0
        self.skipped_allowed: int = 0
        self.pages: int = 0
        self.deleted_expired: int = 0
        self.truncated: bool = False

def run_activity_sync(db: Session, client: AdGuardClient, now: datetime) -> SyncResult:
    result = SyncResult()
    
    # 1. Get or create sync state
    sync_state = db.execute(select(IntegrationSyncState).filter_by(name="adguard")).scalar_one_or_none()
    if not sync_state:
        sync_state = IntegrationSyncState(name="adguard")
        db.add(sync_state)
    
    sync_state.last_attempt_at = now
    
    cursor = sync_state.last_event_time
    if cursor and cursor.tzinfo is None:
        cursor = cursor.replace(tzinfo=timezone.utc)
    if not cursor:
        cursor = now - timedelta(hours=settings.ACTIVITY_SYNC_INITIAL_LOOKBACK_HOURS)
    
    # Run device discovery so new clients are registered as devices
    try:
        from app.services.device_discovery_service import discover_devices
        discover_devices(db, client=client)
    except Exception as e:
        logger.warning(f"Device discovery during activity sync failed: {e}")

    # Load device IP map
    devices = db.execute(select(Device)).scalars().all()

    # Map IPs to Device ID. If multiple devices share an IP, we ignore it to prevent guessing.
    ip_to_device: dict[str, int] = {}
    duplicate_ips = set()
    for d in devices:
        if not d.ip_address:
            continue
        if d.ip_address in ip_to_device:
            duplicate_ips.add(d.ip_address)
        else:
            ip_to_device[d.ip_address] = d.id
    
    for ip in duplicate_ips:
        logger.warning(f"Multiple devices found with IP {ip}. Will not map activity for this IP.")
        del ip_to_device[ip]

    older_than = None
    max_event_time = sync_state.last_event_time
    if max_event_time and max_event_time.tzinfo is None:
        max_event_time = max_event_time.replace(tzinfo=timezone.utc)
    
    try:
        for page in range(settings.ACTIVITY_SYNC_MAX_PAGES):
            result.pages += 1
            page_data = client.get_querylog(limit=settings.ACTIVITY_SYNC_PAGE_SIZE, older_than=older_than)
            
            if not page_data.data:
                break
                
            batch = []
            stop_paging = False
            
            for item in page_data.data:
                mapped = map_query_log_item(item, ip_to_device)
                if not mapped:
                    result.skipped_malformed += 1
                    continue
                    
                if mapped.timestamp < cursor:
                    stop_paging = True
                    break
                    
                if max_event_time is None or mapped.timestamp > max_event_time:
                    max_event_time = mapped.timestamp

                # Under Option A, only persist protection/block events to prevent SBC flash degradation
                if settings.ACTIVITY_SYNC_BLOCKED_ONLY and mapped.action != "BLOCK":
                    result.skipped_allowed += 1
                    continue

                batch.append(mapped)
            
            if batch:
                inserted = activity_service.ingest_batch(db, batch)
                result.inserted += inserted
                
            if stop_paging or not page_data.oldest:
                break
                
            older_than = page_data.oldest
            
            if page == settings.ACTIVITY_SYNC_MAX_PAGES - 1:
                result.truncated = True
                
    except AdGuardError as e:
        logger.error(f"AdGuard sync failed: {e}")
        sync_state.last_error_code = e.__class__.__name__
        db.commit()
        raise e
        
    sync_state.last_success_at = now
    sync_state.last_error_code = None
    if max_event_time:
        sync_state.last_event_time = max_event_time
        
    db.commit()
    
    # Run retention cleanup
    result.deleted_expired = activity_service.delete_expired(
        db, now, settings.ACTIVITY_RETENTION_DAYS, chunk_size=5000
    )

    # Sync hourly aggregate stats from AdGuard /control/stats
    try:
        if hasattr(client, 'get_stats'):
            stats = client.get_stats(time_units='hours')
            activity_service.sync_hourly_stats(db, stats, now)
            activity_service.delete_expired_aggregates(db, now, settings.ACTIVITY_RETENTION_DAYS)
    except Exception as e:
        logger.warning(f'AdGuard stats sync failed: {e}')
    
    return result
