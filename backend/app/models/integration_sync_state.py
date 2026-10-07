from sqlalchemy import Column, String, DateTime
from datetime import datetime, timezone
from app.core.database import Base

class IntegrationSyncState(Base):
    __tablename__ = "integration_sync_state"

    name = Column(String(50), primary_key=True, index=True)
    last_attempt_at = Column(DateTime, nullable=True)
    last_success_at = Column(DateTime, nullable=True)
    last_error_code = Column(String(50), nullable=True) # unreachable, auth_failed, bad_response
    last_event_time = Column(DateTime, nullable=True)
