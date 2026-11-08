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
        
    from app.services.schedule_evaluator import is_curfew_active
    from datetime import datetime, timezone
    
    # Check if internet access is currently paused by an active curfew / bedtime schedule (Layer 3)
    if is_curfew_active(db, policy.id, datetime.now(timezone.utc)):
        domain_rules = [r for r in policy.rules if r.enabled and r.type == "DOMAIN" and r.target == domain]
        if any(r.action == "ALLOW" for r in domain_rules):
            return "ALLOW"
        return "BLOCK"
        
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

    # 2. Specific Service rules evaluation (ADR-019)
    from app.services.policy_reconciliation_service import SERVICE_DOMAINS
    domain_lower = domain.strip().lower()
    service_rules = [r for r in rules if r.type == "SERVICE"]
    for s_rule in service_rules:
        svc_key = s_rule.target.strip().lower()
        svc_domains = SERVICE_DOMAINS.get(svc_key, [])
        if any(domain_lower == d or domain_lower.endswith("." + d) for d in svc_domains):
            if s_rule.action == "ALLOW":
                return "ALLOW"
            elif s_rule.action == "BLOCK":
                return "BLOCK"
        
    # 3. Category rules evaluation
    category_rules = [r for r in rules if r.type == "CATEGORY" and r.target in categories]
    
    # BLOCK category takes precedence over ALLOW category (a blocked category means block, even if another category is allowed)
    if any(r.action == "BLOCK" for r in category_rules):
        return "BLOCK"

    # 4. Policy-level Safety Shields evaluation (Parental Control & Safe Browsing)
    from app.services.policy_reconciliation_service import CATEGORY_DOMAINS, SAFE_BROWSING_DOMAINS

    domain_lower = domain.strip().lower()
    cat_lower = [c.strip().lower() for c in categories]

    if policy.parental_control_enabled:
        if "adult" in cat_lower or any(domain_lower == d or domain_lower.endswith("." + d) for d in CATEGORY_DOMAINS.get("adult", [])):
            return "BLOCK"

    if policy.safe_browsing_enabled:
        threat_categories = {"malware", "phishing", "security", "threat"}
        if any(cat in threat_categories for cat in cat_lower) or any(domain_lower == d or domain_lower.endswith("." + d) for d in SAFE_BROWSING_DOMAINS):
            return "BLOCK"
        
    # Default to ALLOW
    return "ALLOW"
