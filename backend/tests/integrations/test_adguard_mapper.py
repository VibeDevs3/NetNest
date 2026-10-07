from datetime import datetime, timezone
import pytest

from app.integrations.adguard.mapper import parse_adguard_time, map_query_log_item, fingerprint
from app.integrations.adguard.schemas import QueryLogItem, Question

def test_parse_adguard_time():
    # standard Z
    dt = parse_adguard_time("2023-11-20T15:04:05.123456789Z")
    assert dt == datetime(2023, 11, 20, 15, 4, 5, 123456, tzinfo=timezone.utc)
    
    # offset
    dt = parse_adguard_time("2023-11-20T15:04:05.123456789+06:00")
    assert dt == datetime(2023, 11, 20, 9, 4, 5, 123456, tzinfo=timezone.utc)
    
    # no fractional
    dt = parse_adguard_time("2023-11-20T15:04:05Z")
    assert dt == datetime(2023, 11, 20, 15, 4, 5, tzinfo=timezone.utc)
    
    # missing time
    assert parse_adguard_time("") is None

def test_fingerprint():
    f1 = fingerprint("time1", "1.1.1.1", "example.com", "A", "FilteredBlackList")
    f2 = fingerprint("time1", "1.1.1.1", "example.com", "A", "FilteredBlackList")
    assert f1 == f2
    assert f1 != fingerprint("time2", "1.1.1.1", "example.com", "A", "FilteredBlackList")

def test_map_query_log_item():
    ip_map = {"192.168.1.10": 42}
    
    # allowed
    item = QueryLogItem(
        time="2023-11-20T15:04:05.123456789Z",
        client="192.168.1.10",
        question=Question(**{"class": "IN", "name": "example.com", "type": "A"}),
        reason="NotFilteredNotFound"
    )
    mapped = map_query_log_item(item, ip_map)
    assert mapped is not None
    assert mapped.device_id == 42
    assert mapped.client_ip == "192.168.1.10"
    assert mapped.action == "ALLOW"
    assert mapped.category is None
    assert mapped.domain == "example.com"
    assert mapped.rule_source == "NotFilteredNotFound"
    
    # blocked list
    item.reason = "FilteredBlackList"
    item.rules = [{"text": "||example.com^"}]
    mapped = map_query_log_item(item, ip_map)
    assert mapped.action == "BLOCK"
    assert mapped.category is None
    assert mapped.matched_rule == "||example.com^"
    
    # blocked service
    item.reason = "FilteredBlockedService"
    item.service_name = "youtube"
    mapped = map_query_log_item(item, ip_map)
    assert mapped.action == "BLOCK"
    assert mapped.category == "youtube"
    
    # safe search rewrite
    item.reason = "FilteredSafeSearch"
    mapped = map_query_log_item(item, ip_map)
    assert mapped.action == "ALLOW"
    assert mapped.category == "safe_search"
    
    # unknown client
    item.client = "10.0.0.1"
    mapped = map_query_log_item(item, ip_map)
    assert mapped.device_id is None
    assert mapped.client_ip == "10.0.0.1"
    
    # missing required fields
    item.client = ""
    mapped = map_query_log_item(item, ip_map)
    assert mapped is None

    # invalid reason
    item.client = "192.168.1.10"
    item.reason = "SomeUnknownReason"
    mapped = map_query_log_item(item, ip_map)
    assert mapped is None
