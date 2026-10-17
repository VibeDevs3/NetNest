from typing import List
from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.api.deps import SessionDep, AdminDep
from app.models.policy import Policy, Rule
from app.schemas.policy import PolicyCreate, PolicyUpdate, PolicyResponse, RuleCreate, RuleResponse
from app.services.policy_reconciliation_service import reconcile_policies

router = APIRouter()

@router.post("/", response_model=PolicyResponse)
def create_policy(*, db: SessionDep, policy_in: PolicyCreate, current_admin: AdminDep):
    db_obj = Policy(
        name=policy_in.name,
        safe_search_enabled=policy_in.safe_search_enabled,
        safe_browsing_enabled=policy_in.safe_browsing_enabled,
        parental_control_enabled=policy_in.parental_control_enabled,
        enabled=policy_in.enabled
    )
    db.add(db_obj)
    db.commit()
    db.refresh(db_obj)
    
    if policy_in.rules:
        for rule_in in policy_in.rules:
            rule_obj = Rule(
                policy_id=db_obj.id,
                type=rule_in.type,
                target=rule_in.target,
                action=rule_in.action,
                enabled=rule_in.enabled
            )
            db.add(rule_obj)
        db.commit()
        db.refresh(db_obj)

    reconcile_policies(db)
    return db_obj

@router.get("/", response_model=List[PolicyResponse])
def read_policies(db: SessionDep, current_admin: AdminDep, skip: int = 0, limit: int = 100):
    return db.query(Policy).offset(skip).limit(limit).all()

@router.get("/{policy_id}", response_model=PolicyResponse)
def read_policy(policy_id: int, db: SessionDep, current_admin: AdminDep):
    policy = db.query(Policy).filter(Policy.id == policy_id).first()
    if not policy:
        raise HTTPException(status_code=404, detail="Policy not found")
    return policy

@router.put("/{policy_id}", response_model=PolicyResponse)
def update_policy(*, db: SessionDep, policy_id: int, policy_in: PolicyUpdate, current_admin: AdminDep):
    policy = db.query(Policy).filter(Policy.id == policy_id).first()
    if not policy:
        raise HTTPException(status_code=404, detail="Policy not found")
    
    update_data = policy_in.model_dump(exclude_unset=True)
    for field, value in update_data.items():
        setattr(policy, field, value)
        
    db.add(policy)
    db.commit()
    db.refresh(policy)
    reconcile_policies(db)
    return policy

@router.delete("/{policy_id}")
def delete_policy(*, db: SessionDep, policy_id: int, current_admin: AdminDep):
    policy = db.query(Policy).filter(Policy.id == policy_id).first()
    if not policy:
        raise HTTPException(status_code=404, detail="Policy not found")
    db.delete(policy)
    db.commit()
    reconcile_policies(db)
    return {"status": "success"}

@router.post("/{policy_id}/rules", response_model=RuleResponse)
def create_rule(*, db: SessionDep, policy_id: int, rule_in: RuleCreate, current_admin: AdminDep):
    policy = db.query(Policy).filter(Policy.id == policy_id).first()
    if not policy:
        raise HTTPException(status_code=404, detail="Policy not found")
        
    rule = Rule(
        policy_id=policy_id,
        type=rule_in.type,
        target=rule_in.target,
        action=rule_in.action,
        enabled=rule_in.enabled
    )
    db.add(rule)
    db.commit()
    db.refresh(rule)
    reconcile_policies(db)
    return rule

@router.delete("/rules/{rule_id}")
def delete_rule(*, db: SessionDep, rule_id: int, current_admin: AdminDep):
    rule = db.query(Rule).filter(Rule.id == rule_id).first()
    if not rule:
        raise HTTPException(status_code=404, detail="Rule not found")
    db.delete(rule)
    db.commit()
    reconcile_policies(db)
    return {"status": "success"}
