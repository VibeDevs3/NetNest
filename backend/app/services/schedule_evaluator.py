from datetime import datetime, timedelta
from sqlalchemy.orm import Session
from app.models.schedule import Schedule
import zoneinfo

def is_policy_active(db: Session, policy_id: int, current_datetime_utc: datetime) -> bool:
    """
    Determines if a policy is currently active based on its schedules.
    Returns True if NO enabled schedules exist (policy is always active).
    Returns True if ANY enabled schedule is currently active.
    Otherwise returns False.
    """
    schedules = db.query(Schedule).filter(Schedule.policy_id == policy_id, Schedule.enabled == True).all()
    
    # If there are no schedules, it means no constraints, so it is always active
    if not schedules:
        return True
        
    for schedule in schedules:
        if _is_schedule_active(schedule, current_datetime_utc):
            return True
            
    return False

def is_curfew_active(db: Session, policy_id: int, current_datetime_utc: datetime) -> bool:
    """
    Determines if a child policy is currently under an active curfew/downtime schedule (Layer 3).
    Returns True if ANY enabled schedule attached to this policy is currently active (and not paused by bonus time).
    Returns False if there are no schedules or all schedules are inactive/paused.
    """
    schedules = db.query(Schedule).filter(Schedule.policy_id == policy_id, Schedule.enabled == True).all()
    if not schedules:
        return False
        
    for schedule in schedules:
        if _is_schedule_active(schedule, current_datetime_utc):
            return True
            
    return False

def _is_schedule_active(schedule: Schedule, current_datetime_utc: datetime) -> bool:
    if not schedule.enabled:
        return False
        
    if schedule.paused_until:
        paused_until = schedule.paused_until
        if paused_until.tzinfo is None:
            paused_until = paused_until.replace(tzinfo=zoneinfo.ZoneInfo("UTC"))
        current_utc = current_datetime_utc
        if current_utc.tzinfo is None:
            current_utc = current_utc.replace(tzinfo=zoneinfo.ZoneInfo("UTC"))
        if paused_until > current_utc:
            return False
        
    try:
        tz = zoneinfo.ZoneInfo(schedule.timezone)
    except Exception:
        # Fallback to UTC if timezone is invalid
        tz = zoneinfo.ZoneInfo("UTC")
        
    # Convert current UTC time to the schedule's local time
    local_dt = current_datetime_utc.astimezone(tz)
    
    current_time = local_dt.time()
    current_day = local_dt.weekday() # 0 = Monday, 6 = Sunday
    
    # Parse days
    active_days = set()
    if schedule.days:
        try:
            active_days = {int(d.strip()) for d in schedule.days.split(',')}
        except ValueError:
            pass
            
    start = schedule.start_time
    end = schedule.end_time
    
    if start < end:
        # Normal schedule (e.g., 08:00 to 20:00)
        if current_day in active_days:
            if start <= current_time < end:
                return True
    else:
        # Cross-midnight schedule (e.g., 22:00 to 07:00)
        # This implies it is active on the scheduled day from 22:00 to 23:59:59
        # AND it is active on the NEXT day from 00:00 to 07:00.
        
        # Check if we are in the evening block of an active day
        if current_day in active_days and current_time >= start:
            return True
            
        # Check if we are in the morning block of the day AFTER an active day
        yesterday_dt = local_dt - timedelta(days=1)
        yesterday = yesterday_dt.weekday()
        if yesterday in active_days and current_time < end:
            return True
            
    return False
