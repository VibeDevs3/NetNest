from fastapi import APIRouter, HTTPException, status

from app.api.deps import AdminDep, SessionDep
from app.schemas.system import (
    FilteringPauseRequest,
    FilteringStatusResponse,
    FilteringUpdateRequest,
    SystemInfoResponse,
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
