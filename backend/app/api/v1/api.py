from fastapi import APIRouter
from app.api.v1.endpoints import auth, health

api_router = APIRouter()
api_router.include_router(auth.router, prefix="/auth", tags=["auth"])
api_router.include_router(health.router, prefix="/health", tags=["health"])

from app.api.v1.endpoints import devices, profiles, policies, schedules, activity, system
api_router.include_router(devices.router, prefix="/devices", tags=["devices"])
api_router.include_router(profiles.router, prefix="/profiles", tags=["profiles"])
api_router.include_router(policies.router, prefix="/policies", tags=["policies"])
api_router.include_router(schedules.router, prefix="/schedules", tags=["schedules"])
api_router.include_router(activity.router, prefix="/activity", tags=["activity"])
api_router.include_router(system.router, prefix="/system", tags=["system"])
