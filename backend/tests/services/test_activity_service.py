import pytest
from datetime import datetime, timezone
from app.models.activity import ActivityEvent
from app.services.activity_service import get_recent_activity, get_summary

def test_activity_service(db):
    # Clear existing events from other tests
    db.query(ActivityEvent).delete()
    db.commit()
    
    # Insert dummy data
    t1 = datetime(2024, 1, 1, 10, 0, tzinfo=timezone.utc)
    t2 = datetime(2024, 1, 1, 11, 0, tzinfo=timezone.utc)
    t3 = datetime(2024, 1, 1, 12, 0, tzinfo=timezone.utc)
    
    e1 = ActivityEvent(timestamp=t1, device_id=1, domain="google.com", action="ALLOW")
    e2 = ActivityEvent(timestamp=t2, device_id=1, domain="ads.com", action="BLOCK", category="Ads")
    e3 = ActivityEvent(timestamp=t3, device_id=2, domain="malware.com", action="BLOCK", category="Security")
    db.add_all([e1, e2, e3])
    db.commit()
    
    # Test recent activity filtering
    all_events = get_recent_activity(db)
    assert len(all_events) == 3
    # Order should be descending timestamp (t3, t2, t1)
    assert all_events[0].domain == "malware.com"
    
    dev1_events = get_recent_activity(db, device_id=1)
    assert len(dev1_events) == 2
    
    blocked_events = get_recent_activity(db, action="BLOCK")
    assert len(blocked_events) == 2
    
    # Test summary
    summary = get_summary(db)
    assert summary.total_queries == 3
    assert summary.allowed_queries == 1
    assert summary.blocked_queries == 2
    assert "Ads" in summary.blocked_by_category
    assert summary.blocked_by_category["Ads"] == 1
    assert summary.blocked_by_category["Security"] == 1
    
    dev1_summary = get_summary(db, device_id=1)
    assert dev1_summary.total_queries == 2
    assert dev1_summary.blocked_queries == 1
    assert "Security" not in dev1_summary.blocked_by_category
