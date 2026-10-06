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
