from fastapi import APIRouter, HTTPException, status

from app.api.deps import AdminDep, SessionDep
from app.schemas.system import (
    FilteringPauseRequest,
    FilteringStatusResponse,
    FilteringUpdateRequest,
    SystemInfoResponse,
    DhcpStatusResponse,
    DhcpUpdateRequest,
    FactoryResetResponse,
)
from app.services import system_service
from app.integrations.adguard.client import AdGuardError

router = APIRouter()


@router.get("/filtering", response_model=FilteringStatusResponse)
def get_filtering_status(admin: AdminDep, db: SessionDep):
    """
    Get current global DNS filtering protection status from AdGuard Home.
    """
    enabled = system_service.get_global_filtering_status()
    return FilteringStatusResponse(
        filtering_enabled=enabled,
        paused_until=system_service.get_paused_until(db),
    )


@router.put("/filtering", response_model=FilteringStatusResponse)
def set_filtering_status(payload: FilteringUpdateRequest, admin: AdminDep, db: SessionDep):
    """
    Set global DNS filtering protection status (ON/OFF) on AdGuard Home.

    Enabling filtering clears any pending temporary pause.
    """
    try:
        enabled = system_service.set_global_filtering_status(payload.enabled)
        if enabled:
            state = system_service.get_or_create_state(db)
            state.filtering_paused_until = None
            db.commit()
        return FilteringStatusResponse(
            filtering_enabled=enabled,
            paused_until=system_service.get_paused_until(db),
        )
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"DNS engine unavailable: {str(e)}"
        )


@router.post("/filtering/pause", response_model=FilteringStatusResponse)
def pause_filtering(payload: FilteringPauseRequest, admin: AdminDep, db: SessionDep):
    """
    Temporarily pause global DNS filtering.

    The expiry is persisted on the box, so protection is restored automatically
    by the background reconciliation loop even if the requesting app is closed.
    """
    try:
        enabled, paused_until = system_service.pause_filtering(
            db, duration_minutes=payload.duration_minutes
        )
        return FilteringStatusResponse(filtering_enabled=enabled, paused_until=paused_until)
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"DNS engine unavailable: {str(e)}"
        )


@router.post("/filtering/resume", response_model=FilteringStatusResponse)
def resume_filtering(admin: AdminDep, db: SessionDep):
    """
    Restore global DNS filtering and clear any pending pause.
    """
    try:
        enabled = system_service.resume_filtering(db)
        return FilteringStatusResponse(filtering_enabled=enabled, paused_until=None)
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"DNS engine unavailable: {str(e)}"
        )


@router.get("/info", response_model=SystemInfoResponse)
def get_system_info(admin: AdminDep, db: SessionDep):
    """
    Appliance identity and DNS diagnostics used by the dashboard status strip.
    """
    return SystemInfoResponse(**system_service.get_system_info(db))


@router.get("/dhcp", response_model=DhcpStatusResponse)
def get_dhcp_status(admin: AdminDep, db: SessionDep):
    """
    Get current AdGuard Home DHCP server status.
    """
    try:
        raw = system_service.get_dhcp_status()
        v4 = raw.get("v4", {})
        return DhcpStatusResponse(
            enabled=raw.get("enabled", False),
            interface_name=raw.get("interface_name", ""),
            gateway_ip=v4.get("gateway_ip"),
            subnet_mask=v4.get("subnet_mask", "255.255.255.0"),
            range_start=v4.get("range_start"),
            range_end=v4.get("range_end"),
            lease_duration=v4.get("lease_duration", 86400),
        )
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"DNS engine DHCP unavailable: {str(e)}"
        )


@router.put("/dhcp", response_model=DhcpStatusResponse)
def set_dhcp_status(payload: DhcpUpdateRequest, admin: AdminDep, db: SessionDep):
    """
    Enable or disable AdGuard Home DHCP server.
    Used for ISP Lock Breaker when router DNS settings cannot be modified.
    """
    try:
        config = {
            "enabled": payload.enabled,
            "interface_name": payload.interface_name,
            "v4": {
                "gateway_ip": payload.gateway_ip,
                "subnet_mask": payload.subnet_mask,
                "range_start": payload.range_start,
                "range_end": payload.range_end,
                "lease_duration": payload.lease_duration,
            }
        }
        system_service.set_dhcp_config(config)
        return get_dhcp_status(admin, db)
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"Failed to update DHCP config: {str(e)}"
        )


@router.post("/factory-reset", response_model=FactoryResetResponse)
def factory_reset_appliance(admin: AdminDep, db: SessionDep):
    """
    Execute a full appliance factory reset:
    - Atomically wipes all SQLite tables (admins, profiles, devices, policies, rules, schedules, activity events).
    - Clears all AdGuard custom rules and registered clients.
    - Reverts the Box to is_initialized: false.
    """
    try:
        system_service.factory_reset(db)
        return FactoryResetResponse(
            success=True,
            message="Appliance factory reset completed successfully. Re-initialization required."
        )
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Factory reset failed: {str(e)}"
        )
