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

def test_is_policy_active_boundaries(db):
    policy = Policy(name="Boundary Policy")
    db.add(policy)
    db.commit()
    
    # 08:00 to 12:00 UTC
    schedule = Schedule(
        name="Boundary Daytime",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(8, 0),
        end_time=time(12, 0),
        timezone="UTC"
    )
    db.add(schedule)
    db.commit()
    
    # 08:00 is START INCLUSIVE
    dt_start = datetime(2024, 1, 1, 8, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_start) is True
    
    # 11:59 is ACTIVE
    dt_inside = datetime(2024, 1, 1, 11, 59, 59, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_inside) is True
    
    # 12:00 is END EXCLUSIVE
    dt_end = datetime(2024, 1, 1, 12, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_end) is False
    
    # Cross midnight boundaries
    # 22:00 to 07:00 on Monday
    cm_policy = Policy(name="CM Boundary Policy")
    db.add(cm_policy)
    db.commit()
    
    cm_schedule = Schedule(
        name="Nighttime",
        policy_id=cm_policy.id,
        days="0", # Monday only
        start_time=time(22, 0),
        end_time=time(7, 0),
        timezone="UTC"
    )
    db.add(cm_schedule)
    db.commit()
    
    # Monday 22:00 INCLUSIVE
    dt_cm_start = datetime(2024, 1, 1, 22, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, cm_policy.id, dt_cm_start) is True
    
    # Tuesday 00:00 ACTIVE
    dt_cm_mid = datetime(2024, 1, 2, 0, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, cm_policy.id, dt_cm_mid) is True
    
    # Tuesday 07:00 EXCLUSIVE
    dt_cm_end = datetime(2024, 1, 2, 7, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, cm_policy.id, dt_cm_end) is False

def test_is_policy_active_disabled_and_multiple(db):
    policy = Policy(name="Multiple Policy")
    db.add(policy)
    db.commit()
    
    # Disabled schedule: should be ignored
    s1 = Schedule(
        name="Disabled",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(0, 0),
        end_time=time(23, 59),
        timezone="UTC",
        enabled=False
    )
    db.add(s1)
    
    # Enabled schedule: 10:00 to 12:00
    s2 = Schedule(
        name="Enabled",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(10, 0),
        end_time=time(12, 0),
        timezone="UTC",
        enabled=True
    )
    db.add(s2)
    db.commit()
    
    # 09:00 -> False
    assert is_policy_active(db, policy.id, datetime(2024, 1, 1, 9, 0, tzinfo=timezone.utc)) is False
    
    # 11:00 -> True
    assert is_policy_active(db, policy.id, datetime(2024, 1, 1, 11, 0, tzinfo=timezone.utc)) is True

def test_is_policy_active_paused_until(db):
    policy = Policy(name="Paused Schedule Policy")
    db.add(policy)
    db.commit()

    # Schedule: 08:00 to 20:00 every day, paused until 11:00
    schedule = Schedule(
        name="Daytime Paused",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(8, 0),
        end_time=time(20, 0),
        timezone="UTC",
        enabled=True,
        paused_until=datetime(2024, 1, 1, 11, 0, tzinfo=timezone.utc)
    )
    db.add(schedule)
    db.commit()

    # 10:00 UTC -> inside normal window, but pause is active -> False
    dt_paused = datetime(2024, 1, 1, 10, 0, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_paused) is False

    # 11:30 UTC -> inside normal window, and pause has expired -> True
    dt_resumed = datetime(2024, 1, 1, 11, 30, tzinfo=timezone.utc)
    assert is_policy_active(db, policy.id, dt_resumed) is True

def test_is_curfew_active_behavior(db):
    from app.services.schedule_evaluator import is_curfew_active

    # 1. No schedules -> Curfew is False (normal daytime)
    policy = Policy(name="Child Policy No Schedule")
    db.add(policy)
    db.commit()
    assert is_curfew_active(db, policy.id, datetime.now(timezone.utc)) is False

    # 2. Bedtime: 21:00 to 07:00 UTC
    bedtime_sched = Schedule(
        name="Bedtime",
        policy_id=policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(21, 0),
        end_time=time(7, 0),
        timezone="UTC",
        enabled=True
    )
    db.add(bedtime_sched)
    db.commit()

    # During bedtime (23:00) -> Curfew is True (Blackout active!)
    dt_bedtime = datetime(2026, 11, 1, 23, 0, tzinfo=timezone.utc)
    assert is_curfew_active(db, policy.id, dt_bedtime) is True

    # During daytime (14:00) -> Curfew is False (Blackout lifted, Layer 2 active)
    dt_daytime = datetime(2026, 11, 1, 14, 0, tzinfo=timezone.utc)
    assert is_curfew_active(db, policy.id, dt_daytime) is False

    # Bonus time granted until 23:30
    bedtime_sched.paused_until = datetime(2026, 11, 1, 23, 30, tzinfo=timezone.utc)
    db.commit()

    # At 23:15 during bonus time -> Curfew is False (Lifting blackout for bonus time!)
    dt_bonus = datetime(2026, 11, 1, 23, 15, tzinfo=timezone.utc)
    assert is_curfew_active(db, policy.id, dt_bonus) is False

    # At 23:45 after bonus time expires -> Curfew is True again!
    dt_expired = datetime(2026, 11, 1, 23, 45, tzinfo=timezone.utc)
    assert is_curfew_active(db, policy.id, dt_expired) is True

