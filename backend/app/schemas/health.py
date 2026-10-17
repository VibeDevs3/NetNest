from pydantic import BaseModel

class HealthResponse(BaseModel):
    status: str
    api: str
    database: str
    dns_engine: str
    activity_sync: str
    filtering_enabled: bool = True

