from fastapi import APIRouter
from app.api.deps import SessionDep
from sqlalchemy import text
from app.schemas.health import HealthResponse

router = APIRouter()

@router.get("/", response_model=HealthResponse)
def check_health(session: SessionDep):
    db_status = "unhealthy"
    try:
        session.execute(text("SELECT 1"))
        db_status = "healthy"
    except Exception:
        db_status = "unhealthy"
        
    api_status = "healthy"
    dns_engine_status = "unknown" # Pending Phase 7 AdGuard Adapter integration
    
    overall_status = "ok" if db_status == "healthy" else "degraded"
    
    return {
        "status": overall_status,
        "api": api_status,
        "database": db_status,
        "dns_engine": dns_engine_status
    }
