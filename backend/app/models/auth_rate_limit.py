from sqlalchemy import Column, String, Integer, Float
from app.core.database import Base

class AuthRateLimit(Base):
    __tablename__ = "auth_rate_limits"

    key = Column(String, primary_key=True, index=True)
    attempts = Column(Integer, nullable=False, default=0, server_default="0")
    last_attempt_at = Column(Float, nullable=False, default=0.0, server_default="0.0")
    blocked_until = Column(Float, nullable=False, default=0.0, server_default="0.0")
