import logging
from app.core.config import settings
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.services import health_service

logger = logging.getLogger(__name__)

def get_system_adguard_client() -> AdGuardClient:
    return AdGuardClient(
        base_url=settings.ADGUARD_BASE_URL,
        username=settings.ADGUARD_USERNAME,
        password=settings.ADGUARD_PASSWORD.get_secret_value() if settings.ADGUARD_PASSWORD else None,
        timeout_seconds=settings.ADGUARD_TIMEOUT_SECONDS,
    )

def get_global_filtering_status(client: AdGuardClient | None = None) -> bool:
    """
    Retrieve live global DNS filtering protection status from AdGuard Home.
    """
    if client is None:
        client = get_system_adguard_client()
    try:
        status = client.get_status()
        health_service._adguard_protection_cache = status.protection_enabled
        return status.protection_enabled
    except AdGuardError as e:
        logger.warning(f"Failed to query AdGuard filtering status: {e}")
        return health_service._adguard_protection_cache

def set_global_filtering_status(enabled: bool, client: AdGuardClient | None = None) -> bool:
    """
    Set global DNS filtering protection status on AdGuard Home.
    When enabled=False, all DNS filtering rules are paused globally while DNS resolution remains active.
    When enabled=True, DNS filtering protection rules are restored.
    """
    if client is None:
        client = get_system_adguard_client()
    try:
        client.set_protection(enabled)
        health_service._adguard_protection_cache = enabled
        health_service._adguard_status_time = None  # Invalidate cached status timestamp
        logger.info(f"Successfully updated AdGuard global protection to {enabled}")
        return enabled
    except AdGuardError as e:
        logger.error(f"Failed to update AdGuard global protection to {enabled}: {e}")
        raise
