from sqlalchemy import Column, Integer, String, Boolean, DateTime, ForeignKey
from sqlalchemy.orm import relationship
from datetime import datetime, timezone
from app.core.database import Base
import app.models.schedule  # Ensure Schedule is registered with SQLAlchemy mapper

class Policy(Base):
    __tablename__ = "policies"
    id = Column(Integer, primary_key=True, index=True)
    name = Column(String, unique=True, index=True)
    safe_search_enabled = Column(Boolean, default=False)
    safe_browsing_enabled = Column(Boolean, default=False)
    parental_control_enabled = Column(Boolean, default=False)
    enabled = Column(Boolean, default=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
    updated_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), onupdate=lambda: datetime.now(timezone.utc))

    rules = relationship("Rule", back_populates="policy", cascade="all, delete-orphan")
    schedules = relationship("Schedule", back_populates="policy", cascade="all, delete-orphan")

class Rule(Base):
    __tablename__ = "rules"
    id = Column(Integer, primary_key=True, index=True)
    policy_id = Column(Integer, ForeignKey("policies.id", ondelete="CASCADE"), nullable=False)
    type = Column(String, nullable=False)  # "DOMAIN" or "CATEGORY"
    target = Column(String, nullable=False)  # e.g. "youtube.com" or "adult"
    action = Column(String, nullable=False)  # "ALLOW" or "BLOCK"
    enabled = Column(Boolean, default=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
    
    policy = relationship("Policy", back_populates="rules")
