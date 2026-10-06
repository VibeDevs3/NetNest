from fastapi import APIRouter
from app.api.deps import SessionDep
from sqlalchemy import text

router = APIRouter()

@router.get("/")
def check_health(session: SessionDep):
    # Basic check to ensure DB is reachable
    session.execute(text("SELECT 1"))
    return {"status": "ok"}
