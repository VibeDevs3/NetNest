from fastapi import APIRouter
from app.api.deps import SessionDep
from app.schemas.health import HealthResponse
from app.services.health_service import check_health

router = APIRouter()

@router.get("/", response_model=HealthResponse)
def get_health(session: SessionDep):
    return check_health(session)
