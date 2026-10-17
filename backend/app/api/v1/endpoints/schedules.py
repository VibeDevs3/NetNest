from typing import List
from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.api.deps import SessionDep, AdminDep
from app.models.schedule import Schedule
from app.models.policy import Policy
from app.schemas.schedule import ScheduleCreate, ScheduleUpdate, ScheduleResponse
from app.services.policy_reconciliation_service import reconcile_policies

router = APIRouter()

@router.post("/", response_model=ScheduleResponse)
def create_schedule(*, db: SessionDep, schedule_in: ScheduleCreate, current_admin: AdminDep):
    policy = db.query(Policy).filter(Policy.id == schedule_in.policy_id).first()
    if not policy:
        raise HTTPException(status_code=400, detail="Policy not found")

    db_obj = Schedule(**schedule_in.model_dump())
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
        
    if schedule_in.policy_id is not None:
        policy = db.query(Policy).filter(Policy.id == schedule_in.policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")
    
    update_data = schedule_in.model_dump(exclude_unset=True)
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
