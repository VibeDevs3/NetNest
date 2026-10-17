from datetime import datetime, timezone, timedelta
from typing import List
from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.api.deps import SessionDep, AdminDep
from app.models.schedule import Schedule
from app.models.policy import Policy, Rule
from app.models.profile import Profile
from app.models.device import Device
from app.schemas.schedule import ScheduleCreate, ScheduleUpdate, ScheduleResponse, SchedulePauseRequest
from app.services.policy_reconciliation_service import reconcile_policies

router = APIRouter()

def _clone_policy(db: Session, original_policy: Policy, target_name: str) -> Policy:
    base_name = f"{original_policy.name} ({target_name})"
    clone_name = base_name
    counter = 1
    while db.query(Policy).filter(Policy.name == clone_name).first():
        clone_name = f"{base_name} {counter}"
        counter += 1

    cloned = Policy(
        name=clone_name,
        safe_search_enabled=original_policy.safe_search_enabled,
        safe_browsing_enabled=original_policy.safe_browsing_enabled,
        parental_control_enabled=original_policy.parental_control_enabled,
        enabled=original_policy.enabled
    )
    db.add(cloned)
    db.commit()
    db.refresh(cloned)

    for rule in original_policy.rules:
        new_rule = Rule(
            policy_id=cloned.id,
            type=rule.type,
            target=rule.target,
            action=rule.action,
            enabled=rule.enabled
        )
        db.add(new_rule)
    db.commit()
    db.refresh(cloned)
    return cloned

@router.post("/", response_model=ScheduleResponse)
def create_schedule(*, db: SessionDep, schedule_in: ScheduleCreate, current_admin: AdminDep):
    target_policy_id = schedule_in.policy_id

    # If target_profile_id is specified, ensure schedule change isolates to this child
    if schedule_in.target_profile_id:
        profile = db.query(Profile).filter(Profile.id == schedule_in.target_profile_id).first()
        if not profile:
            raise HTTPException(status_code=400, detail="Target profile not found")

        current_policy_id = profile.policy_id or target_policy_id
        policy = db.query(Policy).filter(Policy.id == current_policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")

        profile_count = db.query(Profile).filter(Profile.policy_id == policy.id).count()
        device_count = db.query(Device).filter(Device.override_policy_id == policy.id).count()

        if profile_count > 1 or device_count > 0:
            cloned = _clone_policy(db, policy, profile.name)
            profile.policy_id = cloned.id
            db.add(profile)
            db.commit()
            db.refresh(profile)
            target_policy_id = cloned.id
        else:
            target_policy_id = policy.id
            if profile.policy_id != target_policy_id:
                profile.policy_id = target_policy_id
                db.add(profile)
                db.commit()

    elif schedule_in.target_device_id:
        device = db.query(Device).filter(Device.id == schedule_in.target_device_id).first()
        if not device:
            raise HTTPException(status_code=400, detail="Target device not found")

        current_policy_id = device.override_policy_id or target_policy_id
        policy = db.query(Policy).filter(Policy.id == current_policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")

        profile_count = db.query(Profile).filter(Profile.policy_id == policy.id).count()
        device_count = db.query(Device).filter(Device.override_policy_id == policy.id).count()

        if profile_count > 0 or device_count > 1:
            cloned = _clone_policy(db, policy, device.name)
            device.override_policy_id = cloned.id
            db.add(device)
            db.commit()
            db.refresh(device)
            target_policy_id = cloned.id
        else:
            target_policy_id = policy.id
            if device.override_policy_id != target_policy_id:
                device.override_policy_id = target_policy_id
                db.add(device)
                db.commit()
    else:
        policy = db.query(Policy).filter(Policy.id == target_policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")

    dump_data = schedule_in.model_dump(exclude={"target_profile_id", "target_device_id"})
    dump_data["policy_id"] = target_policy_id

    db_obj = Schedule(**dump_data)
    db.add(db_obj)
    db.commit()
    db.refresh(db_obj)
    reconcile_policies(db)
    return db_obj

@router.get("/", response_model=List[ScheduleResponse])
def read_schedules(db: SessionDep, current_admin: AdminDep, skip: int = 0, limit: int = 100):
    return db.query(Schedule).offset(skip).limit(limit).all()

@router.get("/{schedule_id}", response_model=ScheduleResponse)
def read_schedule(schedule_id: int, db: SessionDep, current_admin: AdminDep):
    schedule = db.query(Schedule).filter(Schedule.id == schedule_id).first()
    if not schedule:
        raise HTTPException(status_code=404, detail="Schedule not found")
    return schedule

@router.put("/{schedule_id}", response_model=ScheduleResponse)
def update_schedule(*, db: SessionDep, schedule_id: int, schedule_in: ScheduleUpdate, current_admin: AdminDep):
    schedule = db.query(Schedule).filter(Schedule.id == schedule_id).first()
    if not schedule:
        raise HTTPException(status_code=404, detail="Schedule not found")

    target_policy_id = schedule_in.policy_id if schedule_in.policy_id is not None else schedule.policy_id

    # If updating schedule for a specific profile or device, isolate if shared
    if schedule_in.target_profile_id:
        profile = db.query(Profile).filter(Profile.id == schedule_in.target_profile_id).first()
        if profile:
            policy = db.query(Policy).filter(Policy.id == target_policy_id).first()
            if policy:
                profile_count = db.query(Profile).filter(Profile.policy_id == policy.id).count()
                device_count = db.query(Device).filter(Device.override_policy_id == policy.id).count()
                if profile_count > 1 or device_count > 0:
                    cloned = _clone_policy(db, policy, profile.name)
                    profile.policy_id = cloned.id
                    db.add(profile)
                    db.commit()
                    db.refresh(profile)
                    target_policy_id = cloned.id
                    schedule.policy_id = target_policy_id
    elif schedule_in.target_device_id:
        device = db.query(Device).filter(Device.id == schedule_in.target_device_id).first()
        if device:
            policy = db.query(Policy).filter(Policy.id == target_policy_id).first()
            if policy:
                profile_count = db.query(Profile).filter(Profile.policy_id == policy.id).count()
                device_count = db.query(Device).filter(Device.override_policy_id == policy.id).count()
                if profile_count > 0 or device_count > 1:
                    cloned = _clone_policy(db, policy, device.name)
                    device.override_policy_id = cloned.id
                    db.add(device)
                    db.commit()
                    db.refresh(device)
                    target_policy_id = cloned.id
                    schedule.policy_id = target_policy_id
    else:
        if schedule_in.policy_id is not None:
            policy = db.query(Policy).filter(Policy.id == schedule_in.policy_id).first()
            if not policy:
                raise HTTPException(status_code=400, detail="Policy not found")

    update_data = schedule_in.model_dump(exclude_unset=True, exclude={"target_profile_id", "target_device_id"})
    if "policy_id" in update_data:
        update_data["policy_id"] = target_policy_id

    for field, value in update_data.items():
        setattr(schedule, field, value)

    db.add(schedule)
    db.commit()
    db.refresh(schedule)
    reconcile_policies(db)
    return schedule

@router.delete("/{schedule_id}")
def delete_schedule(*, db: SessionDep, schedule_id: int, current_admin: AdminDep):
    schedule = db.query(Schedule).filter(Schedule.id == schedule_id).first()
    if not schedule:
        raise HTTPException(status_code=404, detail="Schedule not found")
    db.delete(schedule)
    db.commit()
    reconcile_policies(db)
    return {"status": "success"}

@router.post("/{schedule_id}/pause", response_model=ScheduleResponse)
def pause_schedule(*, db: SessionDep, schedule_id: int, pause_in: SchedulePauseRequest, current_admin: AdminDep):
    schedule = db.query(Schedule).filter(Schedule.id == schedule_id).first()
    if not schedule:
        raise HTTPException(status_code=404, detail="Schedule not found")

    now_utc = datetime.now(timezone.utc)
    schedule.paused_until = now_utc + timedelta(minutes=pause_in.duration_minutes)
    db.add(schedule)
    db.commit()
    db.refresh(schedule)
    reconcile_policies(db)
    return schedule

@router.post("/{schedule_id}/resume", response_model=ScheduleResponse)
def resume_schedule(*, db: SessionDep, schedule_id: int, current_admin: AdminDep):
    schedule = db.query(Schedule).filter(Schedule.id == schedule_id).first()
    if not schedule:
        raise HTTPException(status_code=404, detail="Schedule not found")

    schedule.paused_until = None
    db.add(schedule)
    db.commit()
    db.refresh(schedule)
    reconcile_policies(db)
    return schedule
