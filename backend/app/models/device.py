from sqlalchemy import Column, Integer, String, Boolean, DateTime, Float, ForeignKey
from sqlalchemy.orm import relationship
from datetime import datetime, timezone
from app.core.database import Base

class Device(Base):
    __tablename__ = "devices"
    id = Column(Integer, primary_key=True, index=True)
    name = Column(String, index=True, nullable=False)
    custom_name = Column(String, nullable=True)
    brand = Column(String, nullable=True)
    model = Column(String, nullable=True)
    device_category = Column(String, default="generic", nullable=True)
    confidence_score = Column(Float, default=0.0, nullable=True)
    ip_address = Column(String, index=True, nullable=True)
    network_identifier = Column(String, unique=True, index=True, nullable=False)  # MAC address or synthetic ID
    profile_id = Column(Integer, ForeignKey("profiles.id", ondelete="SET NULL"), nullable=True)
    override_policy_id = Column(Integer, ForeignKey("policies.id", ondelete="SET NULL"), nullable=True)
    enabled = Column(Boolean, default=True)
    last_seen = Column(DateTime, nullable=True)
    # Presence is a timestamped observation from the most recent scan, not
    # durable identity. `presence_updated_at` records when that scan ran.
    is_online = Column(Boolean, default=False, nullable=False)
    presence_updated_at = Column(DateTime, nullable=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
    updated_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), onupdate=lambda: datetime.now(timezone.utc))

    profile = relationship("Profile", back_populates="devices")
    override_policy = relationship("Policy")
