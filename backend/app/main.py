import asyncio
import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI
from app.api.v1.api import api_router
from app.core.config import settings
from app.core.database import SessionLocal
from app.services.policy_reconciliation_service import reconcile_policies
from app.services.system_service import enforce_pause_expiry

logger = logging.getLogger(__name__)

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Run initial reconciliation on startup
    try:
        db = SessionLocal()
        try:
            reconcile_policies(db)
        finally:
            db.close()
    except Exception as e:
        logger.warning(f"Initial policy reconciliation failed: {e}")

    # Periodic background task to reconcile schedule transitions (every 30s)
    async def periodic_reconcile_loop():
        while True:
            try:
                await asyncio.sleep(30)
                db = SessionLocal()
                try:
                    reconcile_policies(db)
                    enforce_pause_expiry(db)
                finally:
                    db.close()
            except asyncio.CancelledError:
                break
            except Exception as e:
                logger.warning(f"Periodic policy reconciliation error: {e}")

    task = asyncio.create_task(periodic_reconcile_loop())
    try:
        yield
    finally:
        task.cancel()
        try:
            await task
        except asyncio.CancelledError:
            pass

app = FastAPI(
    title=settings.PROJECT_NAME,
    openapi_url=f"{settings.API_V1_STR}/openapi.json",
    lifespan=lifespan
)

app.include_router(api_router, prefix=settings.API_V1_STR)

