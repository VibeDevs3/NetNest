import hashlib
from datetime import datetime, timezone
import logging
from typing import Literal

from .schemas import QueryLogItem
from app.schemas.activity import ActivityEventCreate

logger = logging.getLogger(__name__)

# Action mapping (from AdGuard FilteringReason)
REASON_TO_ACTION: dict[str, tuple[Literal["ALLOW", "BLOCK"], str | None]] = {
    "NotFilteredNotFound": ("ALLOW", None),
    "NotFilteredWhiteList": ("ALLOW", None),
    "NotFilteredError": ("ALLOW", None),
    "Rewrite": ("ALLOW", None),
    "RewriteEtcHosts": ("ALLOW", None),
    "RewriteRule": ("ALLOW", None),
    "FilteredSafeSearch": ("ALLOW", "safe_search"),
    "FilteredBlackList": ("BLOCK", None),
    "FilteredSafeBrowsing": ("BLOCK", "safe_browsing"),
    "FilteredParental": ("BLOCK", "parental"),
    "FilteredBlockedService": ("BLOCK", "service_name"), # category handled separately to extract actual service
    "FilteredInvalid": ("BLOCK", None),
}

def parse_adguard_time(raw: str) -> datetime | None:
    """Parses AdGuard's nanosecond RFC 3339 time into UTC datetime."""
    try:
        # Example format: 2023-11-20T15:04:05.123456789Z or 2023-11-20T15:04:05.123456789+06:00
        # We need to truncate to microseconds to use datetime.fromisoformat safely
        if not raw:
            return None
        
        # Split into base and tz
        if "+" in raw:
            base, tz = raw.rsplit("+", 1)
            tz = "+" + tz
        elif "-" in raw[10:]: # find timezone minus after the date part
            idx = raw.rfind("-")
            base, tz = raw[:idx], raw[idx:]
        elif raw.endswith("Z"):
            base, tz = raw[:-1], "+00:00"
        else:
            base, tz = raw, "+00:00"

        # Truncate fractional seconds to 6 digits (microseconds)
        if "." in base:
            dt_part, frac = base.split(".")
            frac = frac[:6].ljust(6, "0")
            base = f"{dt_part}.{frac}"
            
        dt = datetime.fromisoformat(f"{base}{tz}")
        return dt.astimezone(timezone.utc)
    except Exception as e:
        logger.warning(f"Failed to parse AdGuard time: {raw} - {e}")
        return None

def fingerprint(time_raw: str, client: str, q_name: str, q_type: str, reason: str) -> str:
    """Generates a stable SHA-256 fingerprint for deduplication."""
    text = f"{time_raw}|{client}|{q_name}|{q_type}|{reason}"
    return hashlib.sha256(text.encode("utf-8")).hexdigest()

def map_query_log_item(item: QueryLogItem, ip_to_device: dict[str, int]) -> ActivityEventCreate | None:
    """Maps an AdGuard query log item to an ActivityEventCreate schema."""
    if not item.time or not item.client or not item.question or not item.question.name:
        logger.warning("Skipping malformed query log item (missing required fields)")
        return None
        
    dt = parse_adguard_time(item.time)
    if not dt:
        return None

    if item.reason not in REASON_TO_ACTION:
        logger.warning(f"Skipping query log item with unknown reason: {item.reason}")
        return None

    action, category = REASON_TO_ACTION[item.reason]
    
    # Special handling for FilteredBlockedService to use the actual service name
    if item.reason == "FilteredBlockedService" and item.service_name:
        category = item.service_name

    matched_rule = None
    if item.rules and len(item.rules) > 0:
        matched_rule = item.rules[0].get("text")

    device_id = ip_to_device.get(item.client)
    
    # In case there are duplicates or missing, it just keeps device_id as it is (can be None)
    
    source_fingerprint = fingerprint(
        item.time, item.client, item.question.name, item.question.type, item.reason
    )

    return ActivityEventCreate(
        timestamp=dt,
        device_id=device_id,
        client_ip=item.client,
        domain=item.question.name,
        action=action,
        rule_source=item.reason,
        matched_rule=matched_rule,
        category=category,
        source_fingerprint=source_fingerprint,
    )
