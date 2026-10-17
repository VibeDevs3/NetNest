from typing import List
from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.api.deps import SessionDep, AdminDep
from app.models.profile import Profile
from app.models.policy import Policy
from app.schemas.profile import ProfileCreate, ProfileUpdate, ProfileResponse
from app.services.policy_reconciliation_service import reconcile_policies

router = APIRouter()

@router.post("/", response_model=ProfileResponse)
def create_profile(*, db: SessionDep, profile_in: ProfileCreate, current_admin: AdminDep):
    if profile_in.policy_id:
        policy = db.query(Policy).filter(Policy.id == profile_in.policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")
            
    db_obj = Profile(**profile_in.model_dump())
    db.add(db_obj)
    db.commit()
    db.refresh(db_obj)
    if db_obj.policy_id:
        reconcile_policies(db)
    return db_obj

@router.get("/", response_model=List[ProfileResponse])
def read_profiles(db: SessionDep, current_admin: AdminDep, skip: int = 0, limit: int = 100):
    return db.query(Profile).offset(skip).limit(limit).all()

@router.get("/{profile_id}", response_model=ProfileResponse)
def read_profile(profile_id: int, db: SessionDep, current_admin: AdminDep):
    profile = db.query(Profile).filter(Profile.id == profile_id).first()
    if not profile:
        raise HTTPException(status_code=404, detail="Profile not found")
    return profile

@router.put("/{profile_id}", response_model=ProfileResponse)
def update_profile(*, db: SessionDep, profile_id: int, profile_in: ProfileUpdate, current_admin: AdminDep):
    profile = db.query(Profile).filter(Profile.id == profile_id).first()
    if not profile:
        raise HTTPException(status_code=404, detail="Profile not found")
        
    if profile_in.policy_id is not None:
        policy = db.query(Policy).filter(Policy.id == profile_in.policy_id).first()
        if not policy:
            raise HTTPException(status_code=400, detail="Policy not found")
    
    update_data = profile_in.model_dump(exclude_unset=True)
    for field, value in update_data.items():
        setattr(profile, field, value)
        
    db.add(profile)
    db.commit()
    db.refresh(profile)
    reconcile_policies(db)
    return profile

@router.delete("/{profile_id}")
def delete_profile(*, db: SessionDep, profile_id: int, current_admin: AdminDep):
    profile = db.query(Profile).filter(Profile.id == profile_id).first()
    if not profile:
        raise HTTPException(status_code=404, detail="Profile not found")
    db.delete(profile)
    db.commit()
    reconcile_policies(db)
    return {"status": "success"}
