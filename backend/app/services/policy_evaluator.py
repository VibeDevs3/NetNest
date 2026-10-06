from sqlalchemy.orm import Session
from app.models.device import Device
from app.models.policy import Policy, Rule
from typing import List, Literal

def evaluate_request(
    db: Session, 
    network_identifier: str, 
    domain: str, 
    categories: List[str]
) -> Literal["ALLOW", "BLOCK"]:
    """
    Evaluates whether a DNS request should be allowed or blocked based on Layer 2 policy.
    
    Precedence:
    1. Resolve active Policy: Device `override_policy_id` OR Profile `policy_id`. If none, default to ALLOW.
    2. Explicit Domain Rules (ALLOW overrides BLOCK).
    3. Category Rules (BLOCK overrides ALLOW generally, depending on spec).
    4. Return decision.
    """
    device = db.query(Device).filter(Device.network_identifier == network_identifier).first()
    
    if not device or not device.enabled:
        return "ALLOW"
        
    # Resolve Policy
    policy_id = None
    if device.override_policy_id:
        policy_id = device.override_policy_id
    elif device.profile_id:
        # We need to make sure the profile is enabled
        if device.profile and device.profile.enabled:
            policy_id = device.profile.policy_id
            
    if not policy_id:
        return "ALLOW"
        
    policy = db.query(Policy).filter(Policy.id == policy_id).first()
    if not policy or not policy.enabled:
        return "ALLOW"
        
    from app.services.schedule_evaluator import is_policy_active
    from datetime import datetime, timezone
    
    if not is_policy_active(db, policy.id, datetime.now(timezone.utc)):
        return "ALLOW"
        
    # Find all active rules for this policy
    rules = [r for r in policy.rules if r.enabled]
    
    # 1. Domain rules evaluation
    domain_rules = [r for r in rules if r.type == "DOMAIN" and r.target == domain]
    
    # ALLOW domain rule takes highest precedence
    if any(r.action == "ALLOW" for r in domain_rules):
        return "ALLOW"
        
    # BLOCK domain rule takes next highest precedence
    if any(r.action == "BLOCK" for r in domain_rules):
        return "BLOCK"
        
    # 2. Category rules evaluation
    category_rules = [r for r in rules if r.type == "CATEGORY" and r.target in categories]
    
    # BLOCK category takes precedence over ALLOW category (a blocked category means block, even if another category is allowed)
    if any(r.action == "BLOCK" for r in category_rules):
        return "BLOCK"
        
    # Default to ALLOW
    return "ALLOW"
