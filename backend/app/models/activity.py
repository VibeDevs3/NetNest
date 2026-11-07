from sqlalchemy import Column, Integer, String, DateTime, ForeignKey, Index
from datetime import datetime, timezone
from app.core.database import Base

class ActivityEvent(Base):
    __tablename__ = "activity_events"

    id = Column(Integer, primary_key=True, index=True)
    timestamp = Column(DateTime, default=lambda: datetime.now(timezone.utc), nullable=False)
    
    device_id = Column(Integer, ForeignKey("devices.id", ondelete="SET NULL"), nullable=True)
    client_ip = Column(String(45), nullable=True)
    
    domain = Column(String, nullable=False)
    action = Column(String, nullable=False) # "ALLOW" or "BLOCK"
    category = Column(String, nullable=True)
    rule_source = Column(String, nullable=True)
    matched_rule = Column(String(1024), nullable=True)
    source_fingerprint = Column(String(64), unique=True, nullable=True)

    __table_args__ = (
        Index("ix_activity_timestamp", "timestamp"),
        Index("ix_activity_device_id", "device_id"),
        Index("ix_activity_action", "action"),
    )

class HourlyActivityAggregate(Base):
    __tablename__ = "hourly_activity_aggregates"

    id = Column(Integer, primary_key=True, index=True)
    hour_start = Column(DateTime, unique=True, index=True, nullable=False)
    total_queries = Column(Integer, default=0, nullable=False)
    blocked_queries = Column(Integer, default=0, nullable=False)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), nullable=False)
    updated_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), onupdate=lambda: datetime.now(timezone.utc), nullable=False)

