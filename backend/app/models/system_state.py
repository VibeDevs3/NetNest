from sqlalchemy import Column, Integer, DateTime
from datetime import datetime, timezone
from app.core.database import Base


class SystemState(Base):
    """Singleton row holding box-wide operational state.

    The row is addressed by a fixed primary key so that concurrent writers
    converge on the same record instead of creating duplicate state.
    """

    __tablename__ = "system_state"

    id = Column(Integer, primary_key=True, default=1)

    # UTC instant at which a temporary filtering pause expires.
    # NULL means filtering is not paused.
    filtering_paused_until = Column(DateTime, nullable=True)

    updated_at = Column(
        DateTime,
        default=lambda: datetime.now(timezone.utc),
        onupdate=lambda: datetime.now(timezone.utc),
        nullable=False,
    )

    SINGLETON_ID = 1
