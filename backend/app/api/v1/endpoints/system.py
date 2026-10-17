from fastapi import APIRouter, HTTPException, status
from app.api.deps import AdminDep
from app.schemas.system import FilteringStatusResponse, FilteringUpdateRequest
from app.services import system_service
from app.integrations.adguard.client import AdGuardError

router = APIRouter()

@router.get("/filtering", response_model=FilteringStatusResponse)
def get_filtering_status(admin: AdminDep):
    """
    Get current global DNS filtering protection status from AdGuard Home.
    """
    enabled = system_service.get_global_filtering_status()
    return FilteringStatusResponse(filtering_enabled=enabled)

@router.put("/filtering", response_model=FilteringStatusResponse)
def set_filtering_status(payload: FilteringUpdateRequest, admin: AdminDep):
    """
    Set global DNS filtering protection status (ON/OFF) on AdGuard Home.
    """
    try:
        enabled = system_service.set_global_filtering_status(payload.enabled)
        return FilteringStatusResponse(filtering_enabled=enabled)
    except AdGuardError as e:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"DNS engine unavailable: {str(e)}"
        )
