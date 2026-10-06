import pytest
from datetime import time, datetime, timezone, timedelta
from app.models.policy import Policy
from app.models.schedule import Schedule
from app.services.schedule_evaluator import is_policy_active
import zoneinfo

def test_is_policy_active_no_schedules(db):
    policy = Policy(name="No Schedule Policy")
    db.add(policy)
    db.commit()
    
    # Ambiguity resolved: no schedules attached = always active
    assert is_policy_active(db, policy.id, datetime.now(timezone.utc)) is True

def test_is_policy_active_normal_schedule(db):
    policy = Policy(name="Normal Schedule Policy")
    db.add(policy)
    db.commit()
    
    # 08:00 to 20:00 every day
    schedule = Schedule(
        name="Daytime",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(8, 0),
        end_time=time(20, 0),
        timezone="UTC"
    )
    db.add(schedule)
    db.commit()
    
    # Monday 10:00 UTC -> inside
    dt_inside = datetime(2024, 1, 1, 10, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_inside) is True
    
    # Monday 07:00 UTC -> outside
    dt_outside = datetime(2024, 1, 1, 7, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_outside) is False

def test_is_policy_active_cross_midnight(db):
    policy = Policy(name="Night Schedule Policy")
    db.add(policy)
    db.commit()
    
    # 22:00 to 07:00 on Monday and Tuesday (days 0, 1)
    schedule = Schedule(
        name="Nighttime",
        policy_id=policy.id,
        days="0,1",
        start_time=time(22, 0),
        end_time=time(7, 0),
        timezone="UTC"
    )
    db.add(schedule)
    db.commit()
    
    # Monday 23:00 -> inside (first half)
    dt_mon_23 = datetime(2024, 1, 1, 23, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_mon_23) is True
    
    # Tuesday 05:00 -> inside (second half of Monday's schedule)
    dt_tue_05 = datetime(2024, 1, 2, 5, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_tue_05) is True
    
    # Tuesday 23:00 -> inside (first half of Tuesday's schedule)
    dt_tue_23 = datetime(2024, 1, 2, 23, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_tue_23) is True
    
    # Wednesday 05:00 -> inside (second half of Tuesday's schedule)
    dt_wed_05 = datetime(2024, 1, 3, 5, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_wed_05) is True
    
    # Wednesday 23:00 -> outside (Wednesday is not an active day)
    dt_wed_23 = datetime(2024, 1, 3, 23, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_wed_23) is False

def test_is_policy_active_timezone(db):
    policy = Policy(name="TZ Schedule Policy")
    db.add(policy)
    db.commit()
    
    # 08:00 to 20:00 in Asia/Dhaka
    schedule = Schedule(
        name="Dhaka Daytime",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(8, 0),
        end_time=time(20, 0),
        timezone="Asia/Dhaka"
    )
    db.add(schedule)
    db.commit()
    
    # 05:00 UTC is 11:00 Dhaka -> inside
    dt_inside_utc = datetime(2024, 1, 1, 5, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_inside_utc) is True
    
    # 20:00 UTC is 02:00 Dhaka -> outside
    dt_outside_utc = datetime(2024, 1, 1, 20, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_outside_utc) is False
