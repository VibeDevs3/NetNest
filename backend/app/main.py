import asyncio
import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from starlette.middleware.base import BaseHTTPMiddleware
from app.api.v1.api import api_router
from app.core.config import settings
from app.core.database import SessionLocal
from app.services.policy_reconciliation_service import reconcile_policies
from app.services.system_service import enforce_pause_expiry

logger = logging.getLogger(__name__)

class SecurityHeadersMiddleware(BaseHTTPMiddleware):
    """
    Enforces essential security headers across all API responses.
    Protects against MIME-type sniffing, clickjacking, and referrer leakage.
    """
    async def dispatch(self, request, call_next):
        response = await call_next(request)
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        response.headers["X-XSS-Protection"] = "1; mode=block"
        return response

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

# Enforce secure CORS policy: restrict to local RFC1918 private subnets, localhost, and loopback
app.add_middleware(
    CORSMiddleware,
    allow_origin_regex=r"^https?://(localhost|127\.0\.0\.1|192\.168\.\d+\.\d+|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+)(:\d+)?$",
    allow_credentials=True,
    allow_methods=["GET", "POST", "PUT", "DELETE", "OPTIONS"],
    allow_headers=["*"],
)
app.add_middleware(SecurityHeadersMiddleware)

app.include_router(api_router, prefix=settings.API_V1_STR)

