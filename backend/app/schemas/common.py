"""Shared schema helpers.

SQLite has no timezone-aware type, so every ``DateTime`` column in this project
stores **naive UTC**. A value read back through the ORM therefore carries no
``tzinfo``, and Pydantic would serialise it as ``"2026-10-27T16:18:44.429672"`` —
an ISO-8601 string with no offset. A client cannot place that on a clock without
guessing a timezone, and Android's ``OffsetDateTime``/``Instant`` parsers reject
it outright, so the raw string leaks into the UI.

Response models that are populated straight from ORM rows normalise their
datetimes through [as_utc] / [as_utc_optional] in an ``after`` field validator.
The Python value stays a ``datetime`` (so ``model_dump()`` keeps working for
internal callers such as the batch ingest path) and only its serialised form
gains the ``Z``/offset marker.

Endpoints that already normalise in the service layer — ``system_service``
returns ``_as_utc(...)`` values for pause state — need no extra handling.
"""

from datetime import datetime, timezone
from typing import Optional


def as_utc(value: datetime) -> datetime:
    """Return ``value`` as a timezone-aware UTC datetime.

    A naive value is interpreted as UTC, which is what every writer in this
    project persists.
    """
    if value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value.astimezone(timezone.utc)


def as_utc_optional(value: Optional[datetime]) -> Optional[datetime]:
    """[as_utc] for nullable columns, passing ``None`` through unchanged."""
    if value is None:
        return None
    return as_utc(value)
