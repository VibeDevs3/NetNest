from sqlalchemy.orm import Session
from sqlalchemy import select
from datetime import datetime, timezone, timedelta
import logging

from app.models.integration_sync_state import IntegrationSyncState
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.core.config import settings

logger = logging.getLogger(__name__)

# Simple in-memory cache for AdGuard status to prevent hammering on /health calls
_adguard_status_cache = None
_adguard_status_time = None
_adguard_protection_cache = True
CACHE_TTL = 15

def _get_dns_engine_status() -> str:
    global _adguard_status_cache, _adguard_status_time, _adguard_protection_cache
    
    now = datetime.now(timezone.utc)
    if _adguard_status_time and (now - _adguard_status_time).total_seconds() < CACHE_TTL:
        return _adguard_status_cache
        
    if not settings.ADGUARD_USERNAME or not settings.ADGUARD_PASSWORD:
        _adguard_status_cache = "unconfigured"
        _adguard_protection_cache = True
        _adguard_status_time = now
        return _adguard_status_cache
        
    client = AdGuardClient(
        base_url=settings.ADGUARD_BASE_URL,
        username=settings.ADGUARD_USERNAME,
        password=settings.ADGUARD_PASSWORD.get_secret_value() if settings.ADGUARD_PASSWORD else None,
        timeout_seconds=2
    )
    
    try:
        status = client.get_status()
        _adguard_status_cache = "healthy" if status.running else "unhealthy"
        _adguard_protection_cache = status.protection_enabled
    except AdGuardError as e:
        logger.warning(f"Health check failed to connect to AdGuard: {e}")
        _adguard_status_cache = "unhealthy"
        
    _adguard_status_time = now
    return _adguard_status_cache

def check_health(db: Session) -> dict:
    dns_status = _get_dns_engine_status()
    
    activity_sync = "never_run"
    try:
        sync_state = db.execute(select(IntegrationSyncState).filter_by(name="adguard")).scalar_one_or_none()
        if sync_state:
            if sync_state.last_error_code:
                activity_sync = "failing"
            elif sync_state.last_success_at:
                now = datetime.now(timezone.utc)
                # Ensure the last success was at most ~90 seconds ago (timer is 30s)
                if (now - sync_state.last_success_at.replace(tzinfo=timezone.utc)).total_seconds() > 90:
                    activity_sync = "stale"
                else:
                    activity_sync = "healthy"
        db_status = "healthy"
    except Exception as e:
        logger.error(f"Database health check failed: {e}")
        db_status = "unhealthy"
        activity_sync = "failing"

    overall_status = "ok" if (db_status == "healthy" and dns_status == "healthy" and activity_sync == "healthy") else "degraded"
    
    return {
        "status": overall_status,
        "api": "healthy",
        "database": db_status,
        "dns_engine": dns_status,
        "activity_sync": activity_sync,
        "filtering_enabled": _adguard_protection_cache,
    }
