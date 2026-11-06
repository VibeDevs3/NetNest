import pytest
from app.models.policy import Policy, Rule
from app.models.profile import Profile
from app.models.device import Device
from app.services.policy_evaluator import evaluate_request

def test_evaluate_request_allow_by_default(db):
    assert evaluate_request(db, "unknown_mac", "example.com", []) == "ALLOW"

def test_evaluate_request_block_domain(db):
    policy = Policy(name="Block Example")
    rule = Rule(type="DOMAIN", target="example.com", action="BLOCK")
    policy.rules.append(rule)
    db.add(policy)
    db.commit()
    
    device = Device(name="Test Device", network_identifier="mac_1", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    assert evaluate_request(db, "mac_1", "example.com", []) == "BLOCK"
    assert evaluate_request(db, "mac_1", "other.com", []) == "ALLOW"

def test_evaluate_request_allow_overrides_block_domain(db):
    policy = Policy(name="Allow Example")
    rule1 = Rule(type="DOMAIN", target="example.com", action="BLOCK")
    rule2 = Rule(type="DOMAIN", target="example.com", action="ALLOW")
    policy.rules.extend([rule1, rule2])
    db.add(policy)
    db.commit()
    
    device = Device(name="Test Device 2", network_identifier="mac_2", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    assert evaluate_request(db, "mac_2", "example.com", []) == "ALLOW"

def test_evaluate_request_category_block(db):
    policy = Policy(name="Block Adult")
    rule = Rule(type="CATEGORY", target="adult", action="BLOCK")
    policy.rules.append(rule)
    db.add(policy)
    
    profile = Profile(name="Kids", policy=policy)
    db.add(profile)
    db.commit()
    
    device = Device(name="Kid iPad", network_identifier="mac_3", profile_id=profile.id)
    db.add(device)
    db.commit()

    assert evaluate_request(db, "mac_3", "pornhub.com", ["adult"]) == "BLOCK"
    assert evaluate_request(db, "mac_3", "google.com", ["search"]) == "ALLOW"

def test_evaluate_request_disabled_policy(db):
    policy = Policy(name="Disabled Policy", enabled=False)
    rule = Rule(type="DOMAIN", target="example.com", action="BLOCK")
    policy.rules.append(rule)
    db.add(policy)
    db.commit()
    
    device = Device(name="Test Device 3", network_identifier="mac_4", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    assert evaluate_request(db, "mac_4", "example.com", []) == "ALLOW"

def test_evaluate_request_parental_control_shield(db):
    policy = Policy(name="Parental Shield Policy", parental_control_enabled=True, enabled=True)
    db.add(policy)
    db.commit()

    device = Device(name="Kid iPad", network_identifier="mac_parental", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    # Domain category "adult" should be blocked
    assert evaluate_request(db, "mac_parental", "random-adult-site.com", ["adult"]) == "BLOCK"
    # Adult domain should be blocked by domain name even without category tags
    assert evaluate_request(db, "mac_parental", "pornhub.com", []) == "BLOCK"
    # Allowed education site should be allowed
    assert evaluate_request(db, "mac_parental", "khanacademy.org", ["education"]) == "ALLOW"

def test_evaluate_request_safe_browsing_shield(db):
    policy = Policy(name="Threat Defense Policy", safe_browsing_enabled=True, enabled=True)
    db.add(policy)
    db.commit()

    device = Device(name="Work Laptop", network_identifier="mac_threat", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    # Threat categories should be blocked
    assert evaluate_request(db, "mac_threat", "suspicious-link.net", ["malware"]) == "BLOCK"
    assert evaluate_request(db, "mac_threat", "login-fake.com", ["phishing"]) == "BLOCK"
    # Threat domains should be blocked
    assert evaluate_request(db, "mac_threat", "openphish.com", []) == "BLOCK"
    # Normal site should be allowed
    assert evaluate_request(db, "mac_threat", "google.com", ["search"]) == "ALLOW"


def test_evaluate_request_service_block(db):
    policy = Policy(name="Roblox Evaluator Policy", enabled=True)
    rule_roblox = Rule(type="SERVICE", target="roblox", action="BLOCK", enabled=True)
    rule_allow_domain = Rule(type="DOMAIN", target="rbxcdn.com", action="ALLOW", enabled=True)
    policy.rules.extend([rule_roblox, rule_allow_domain])
    db.add(policy)
    db.commit()

    device = Device(name="Gamer Tablet", network_identifier="mac_service", override_policy_id=policy.id)
    db.add(device)
    db.commit()

    # Roblox domain blocked
    assert evaluate_request(db, "mac_service", "roblox.com", []) == "BLOCK"
    # Specific allow domain takes precedence over service block
    assert evaluate_request(db, "mac_service", "rbxcdn.com", []) == "ALLOW"
    # Other domains allowed
    assert evaluate_request(db, "mac_service", "wikipedia.org", []) == "ALLOW"


