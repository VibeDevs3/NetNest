from typing import List
from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.api.deps import SessionDep, AdminDep
from app.models.device import Device
from app.models.profile import Profile
from app.models.policy import Policy
from app.schemas.device import DeviceCreate, DeviceUpdate, DeviceResponse
from app.services.policy_reconciliation_service import reconcile_policies

router = APIRouter()

@router.post("/", response_model=DeviceResponse)
def create_device(*, db: SessionDep, device_in: DeviceCreate, current_admin: AdminDep):
    # Check if network_identifier already exists
    existing_device = db.query(Device).filter(Device.network_identifier == device_in.network_identifier).first()
    if existing_device:
        raise HTTPException(status_code=400, detail="Device with this network identifier already exists")

    if device_in.profile_id:
        profile = db.query(Profile).filter(Profile.id == device_in.profile_id).first()
        if not profile:
            raise HTTPException(status_code=400, detail="Profile not found")
            
    if device_in.override_policy_id:
        policy = db.query(Policy).filter(Policy.id == device_in.override_policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Override Policy not found")

    db_obj = Device(**device_in.model_dump())
    db.add(db_obj)
    db.commit()
    db.refresh(db_obj)
    reconcile_policies(db)
    return db_obj

@router.get("/", response_model=List[DeviceResponse])
def read_devices(db: SessionDep, current_admin: AdminDep, skip: int = 0, limit: int = 100):
    return db.query(Device).offset(skip).limit(limit).all()

@router.get("/{device_id}", response_model=DeviceResponse)
def read_device(device_id: int, db: SessionDep, current_admin: AdminDep):
    device = db.query(Device).filter(Device.id == device_id).first()
    if not device:
        raise HTTPException(status_code=404, detail="Device not found")
    return device

@router.put("/{device_id}", response_model=DeviceResponse)
def update_device(*, db: SessionDep, device_id: int, device_in: DeviceUpdate, current_admin: AdminDep):
    device = db.query(Device).filter(Device.id == device_id).first()
    if not device:
        raise HTTPException(status_code=404, detail="Device not found")
        
    if device_in.profile_id is not None:
        profile = db.query(Profile).filter(Profile.id == device_in.profile_id).first()
        if not profile:
            raise HTTPException(status_code=400, detail="Profile not found")
            
    if device_in.override_policy_id is not None:
        policy = db.query(Policy).filter(Policy.id == device_in.override_policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Override Policy not found")
    
    update_data = device_in.model_dump(exclude_unset=True)
    for field, value in update_data.items():
        setattr(device, field, value)
        
    db.add(device)
    db.commit()
    db.refresh(device)
    reconcile_policies(db)
    return device

@router.delete("/{device_id}")
def delete_device(*, db: SessionDep, device_id: int, current_admin: AdminDep):
    device = db.query(Device).filter(Device.id == device_id).first()
    if not device:
        raise HTTPException(status_code=404, detail="Device not found")
    db.delete(device)
    db.commit()
    reconcile_policies(db)
    return {"status": "success"}
