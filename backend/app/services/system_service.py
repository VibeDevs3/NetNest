import logging
import os
import socket
import struct
import time
from datetime import datetime, timedelta, timezone
from statistics import median
from typing import Optional

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.models.integration_sync_state import IntegrationSyncState
from app.models.system_state import SystemState
from app.models.activity import ActivityEvent, HourlyActivityAggregate
from app.models.admin import Admin
from app.models.auth_rate_limit import AuthRateLimit
from app.models.device import Device
from app.models.policy import Policy, Rule
from app.models.profile import Profile
from app.models.schedule import Schedule

from app.services import health_service

logger = logging.getLogger(__name__)

# Latency probes are cheap but pointless to repeat on every dashboard refresh.
_LATENCY_CACHE_TTL_SECONDS = 15
_latency_cache: Optional[int] = None
_latency_cache_at: Optional[datetime] = None


def get_system_adguard_client() -> AdGuardClient:
    return AdGuardClient(
        base_url=settings.ADGUARD_BASE_URL,
        username=settings.ADGUARD_USERNAME,
        password=settings.ADGUARD_PASSWORD.get_secret_value() if settings.ADGUARD_PASSWORD else None,
        timeout_seconds=settings.ADGUARD_TIMEOUT_SECONDS,
    )


def _as_utc(value: Optional[datetime]) -> Optional[datetime]:
    """SQLite drops tzinfo; treat stored values as UTC."""
    if value is None:
        return None
    if value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value.astimezone(timezone.utc)


# --------------------------------------------------------------------------- #
# Global filtering state
# --------------------------------------------------------------------------- #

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


# --------------------------------------------------------------------------- #
# Temporary pause (server-authoritative)
# --------------------------------------------------------------------------- #

def get_or_create_state(db: Session) -> SystemState:
    state = db.execute(
        select(SystemState).filter_by(id=SystemState.SINGLETON_ID)
    ).scalar_one_or_none()
    if state is None:
        state = SystemState(id=SystemState.SINGLETON_ID)
        db.add(state)
        db.flush()
    return state


def get_paused_until(db: Session) -> Optional[datetime]:
    state = db.execute(
        select(SystemState).filter_by(id=SystemState.SINGLETON_ID)
    ).scalar_one_or_none()
    if state is None:
        return None
    paused_until = _as_utc(state.filtering_paused_until)
    if paused_until is None:
        return None
    if paused_until <= datetime.now(timezone.utc):
        return None
    return paused_until


def pause_filtering(
    db: Session,
    duration_minutes: int,
    client: AdGuardClient | None = None,
    now: datetime | None = None,
) -> tuple[bool, datetime]:
    """Disable filtering for a bounded window.

    The expiry is persisted so that protection returns even if the app that
    requested the pause is closed, killed, or the box reboots.
    """
    now = now or datetime.now(timezone.utc)
    paused_until = now + timedelta(minutes=duration_minutes)

    set_global_filtering_status(False, client=client)

    state = get_or_create_state(db)
    state.filtering_paused_until = paused_until
    db.commit()

    logger.info(f"DNS filtering paused until {paused_until.isoformat()}")
    return False, paused_until


def resume_filtering(
    db: Session,
    client: AdGuardClient | None = None,
) -> bool:
    enabled = set_global_filtering_status(True, client=client)

    state = get_or_create_state(db)
    state.filtering_paused_until = None
    db.commit()

    logger.info("DNS filtering pause cleared")
    return enabled


def enforce_pause_expiry(db: Session, now: datetime | None = None) -> bool:
    """Re-enable filtering when a temporary pause has elapsed.

    Called by the periodic reconciliation loops. Returns True when filtering
    was restored as a result of this call. Never raises: a failure here must
    not terminate the background loop.
    """
    now = now or datetime.now(timezone.utc)
    try:
        state = db.execute(
            select(SystemState).filter_by(id=SystemState.SINGLETON_ID)
        ).scalar_one_or_none()
        if state is None or state.filtering_paused_until is None:
            return False

        paused_until = _as_utc(state.filtering_paused_until)
        if paused_until is None or paused_until > now:
            return False

        set_global_filtering_status(True)
        state.filtering_paused_until = None
        db.commit()
        logger.info("Temporary DNS filtering pause expired; protection restored")
        return True
    except Exception as e:  # pragma: no cover - defensive
        db.rollback()
        logger.warning(f"Failed to enforce filtering pause expiry: {e}")
        return False


# --------------------------------------------------------------------------- #
# Diagnostics
# --------------------------------------------------------------------------- #

def _build_dns_query(qname: str = ".", qtype: int = 2) -> bytes:
    """Minimal DNS query packet (root NS by default).

    The root namespace is never blocked by parental rules, so the measurement
    reflects resolver health rather than filter behaviour.
    """
    transaction_id = os.urandom(2)
    header = transaction_id + b"\x01\x00" + b"\x00\x01" + b"\x00" * 6
    labels = b"".join(
        bytes([len(label)]) + label.encode("ascii")
        for label in qname.split(".")
        if label
    )
    question = labels + b"\x00" + struct.pack(">HH", qtype, 1)
    return header + question


def _single_dns_probe(timeout_seconds: float = 1.0) -> Optional[float]:
    packet = _build_dns_query()
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.settimeout(timeout_seconds)
    try:
        started = time.perf_counter()
        sock.sendto(packet, (settings.DNS_PROBE_HOST, settings.DNS_PROBE_PORT))
        sock.recvfrom(512)
        return (time.perf_counter() - started) * 1000.0
    except OSError as e:
        logger.debug(f"DNS latency probe failed: {e}")
        return None
    finally:
        sock.close()


def measure_dns_latency_ms(force: bool = False) -> Optional[int]:
    """Median of three real DNS probes, or None when the resolver is silent."""
    global _latency_cache, _latency_cache_at

    now = datetime.now(timezone.utc)
    if (
        not force
        and _latency_cache_at is not None
        and (now - _latency_cache_at).total_seconds() < _LATENCY_CACHE_TTL_SECONDS
    ):
        return _latency_cache

    samples = [value for value in (_single_dns_probe() for _ in range(3)) if value is not None]
    _latency_cache = int(round(median(samples))) if samples else None
    _latency_cache_at = now
    return _latency_cache


def detect_lan_ip() -> Optional[str]:
    """Best-effort LAN address without emitting traffic."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.connect(("8.8.8.8", 80))
        return sock.getsockname()[0]
    except OSError:
        return None
    finally:
        sock.close()


def get_system_info(db: Session) -> dict:
    client = get_system_adguard_client()

    version: Optional[str] = None
    dns_port = settings.DNS_PROBE_PORT
    try:
        status = client.get_status()
        version = status.version
        dns_port = status.dns_port
        health_service._adguard_protection_cache = status.protection_enabled
    except AdGuardError as e:
        logger.warning(f"System info could not reach AdGuard: {e}")

    last_sync = None
    try:
        sync_state = db.execute(
            select(IntegrationSyncState).filter_by(name="adguard")
        ).scalar_one_or_none()
        if sync_state is not None:
            last_sync = _as_utc(sync_state.last_success_at)
    except Exception as e:  # pragma: no cover - defensive
        logger.warning(f"System info could not read sync state: {e}")

    return {
        "box_name": settings.BOX_NAME,
        "box_model": settings.BOX_MODEL,
        "firmware_version": settings.FIRMWARE_VERSION,
        "lan_ip": detect_lan_ip(),
        "dns_port": dns_port,
        "dns_engine_version": version,
        "dns_latency_ms": measure_dns_latency_ms(),
        "filtering_enabled": health_service._adguard_protection_cache,
        "filtering_paused_until": get_paused_until(db),
        "last_activity_sync_at": last_sync,
    }


def get_dhcp_status(client: AdGuardClient | None = None) -> dict:
    if client is None:
        client = get_system_adguard_client()
    try:
        status = client.get_dhcp_status()
        return status.model_dump()
    except AdGuardError as e:
        logger.warning(f"Failed to query AdGuard DHCP status: {e}")
        raise


def set_dhcp_config(config: dict, client: AdGuardClient | None = None) -> bool:
    if client is None:
        client = get_system_adguard_client()
    try:
        return client.set_dhcp_config(config)
    except AdGuardError as e:
        logger.warning(f"Failed to set AdGuard DHCP config: {e}")
        raise


def factory_reset(
    db: Session,
    client: AdGuardClient | None = None,
) -> bool:
    """
    Execute a full appliance factory reset:
    1. Reset AdGuard Home:
       - Clear custom user filtering rules (set_rules([]))
       - Delete all registered clients
       - Ensure protection is restored to enabled
    2. Wipe all application data:
       - Activity log events
       - Content policies & rules
       - Bedtime/downtime schedules
       - Network devices
       - Child profiles
       - Admins (local auth credentials)
       - Integration sync states
       - System state (clearing pause)
    3. Reset in-memory status caches.
    4. Commit transaction so GET /api/v1/auth/status returns is_initialized: false.
    """
    if client is None:
        client = get_system_adguard_client()
    try:
        client.set_rules([])
        clients_resp = client.get_clients()
        for c in clients_resp.clients:
            client.delete_client(c.name)
        if hasattr(client, "clear_querylog"):
            client.clear_querylog()
        if hasattr(client, "reset_stats"):
            client.reset_stats()
        client.set_protection(True)
    except Exception as e:
        logger.warning(f"AdGuard reset warning during factory reset: {e}")

    try:
        db.query(ActivityEvent).delete()
        db.query(HourlyActivityAggregate).delete()
        db.query(Rule).delete()
        db.query(Policy).delete()
        db.query(Schedule).delete()
        db.query(Device).delete()
        db.query(Profile).delete()
        db.query(Admin).delete()
        db.query(AuthRateLimit).delete()
        db.query(IntegrationSyncState).delete()
        db.query(SystemState).delete()
        db.commit()

        health_service._adguard_status_time = None
        health_service._adguard_protection_cache = True
        logger.info("Factory reset completed successfully. Box reverted to uninitialized state.")
        return True
    except Exception as e:
        db.rollback()
        logger.error(f"Failed to factory reset database: {e}")
        raise
