import pytest
from unittest.mock import MagicMock
from app.models.policy import Policy, Rule
from app.models.profile import Profile
from app.models.device import Device
from app.services.policy_reconciliation_service import (
    compile_adguard_rules,
    reconcile_policies,
    CATEGORY_DOMAINS
)
from app.integrations.adguard.client import AdGuardUnavailableError

def test_compile_rules_returns_list(db):
    rules = compile_adguard_rules(db)
    assert isinstance(rules, list)

def test_compile_rules_device_policy(db):
    # Create policy with domain block & allow rules
    policy = Policy(name="Kid Protection", enabled=True)
    db.add(policy)
    db.commit()

    rule1 = Rule(policy_id=policy.id, type="DOMAIN", target="badsite.com", action="BLOCK", enabled=True)
    rule2 = Rule(policy_id=policy.id, type="DOMAIN", target="goodsite.com", action="ALLOW", enabled=True)
    db.add_all([rule1, rule2])
    db.commit()

    # Create profile and device
    profile = Profile(name="Emma", policy_id=policy.id, enabled=True)
    db.add(profile)
    db.commit()

    device = Device(
        name="Emma's Tablet",
        network_identifier="AA:BB:CC:DD:EE:01",
        ip_address="192.168.0.55",
        profile_id=profile.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    # Allow rule must be present and prefixed with @@||
    assert "@@||goodsite.com^$client=192.168.0.55" in compiled
    # Block rule must be present and prefixed with ||
    assert "||badsite.com^$client=192.168.0.55" in compiled

def test_compile_rules_category_expansion(db):
    policy = Policy(name="Adult & Gambling Block", enabled=True)
    db.add(policy)
    db.commit()

    rule_adult = Rule(policy_id=policy.id, type="CATEGORY", target="adult", action="BLOCK", enabled=True)
    db.add(rule_adult)
    db.commit()

    device = Device(
        name="Test Phone",
        network_identifier="11:22:33:44:55:66",
        ip_address="192.168.0.120",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    for adult_domain in CATEGORY_DOMAINS["adult"]:
        assert f"||{adult_domain}^$client=192.168.0.120" in compiled

def test_reconcile_policies_pushes_to_client(db):
    policy = Policy(name="Test Policy", enabled=True)
    db.add(policy)
    db.commit()

    rule = Rule(policy_id=policy.id, type="DOMAIN", target="malware.xyz", action="BLOCK", enabled=True)
    db.add(rule)
    db.commit()

    mock_client = MagicMock()
    mock_client.set_rules.return_value = True

    result = reconcile_policies(db, client=mock_client)

    assert "||malware.xyz^" in result
    mock_client.set_rules.assert_called_once()
    called_rules = mock_client.set_rules.call_args[0][0]
    assert "||malware.xyz^" in called_rules

def test_reconcile_policies_handles_adguard_error_gracefully(db):
    mock_client = MagicMock()
    mock_client.set_rules.side_effect = AdGuardUnavailableError("Connection refused")

    # Should not raise exception
    result = reconcile_policies(db, client=mock_client)
    assert isinstance(result, list)

def test_compile_rules_respects_active_schedule(db):
    from datetime import datetime, time, timezone
    from app.models.schedule import Schedule

    policy = Policy(name="Scheduled Policy", enabled=True)
    db.add(policy)
    db.commit()

    rule = Rule(policy_id=policy.id, type="DOMAIN", target="restricted-time.com", action="BLOCK", enabled=True)
    db.add(rule)
    db.commit()

    # Schedule: Monday-Friday from 09:00 to 17:00 UTC
    schedule = Schedule(
        name="Daytime Study",
        policy_id=policy.id,
        days="0,1,2,3,4",
        start_time=time(9, 0),
        end_time=time(17, 0),
        timezone="UTC",
        enabled=True
    )
    db.add(schedule)
    db.commit()

    # Time inside schedule: Monday 12:00 UTC (day 0: 2026-10-19 is a Monday)
    inside_dt = datetime(2026, 10, 19, 12, 0, tzinfo=timezone.utc)
    rules_active = compile_adguard_rules(db, current_time_utc=inside_dt)
    assert "||restricted-time.com^" in rules_active

    # Time outside schedule: Monday 20:00 UTC (day 0)
    outside_dt = datetime(2026, 10, 19, 20, 0, tzinfo=timezone.utc)
    rules_inactive = compile_adguard_rules(db, current_time_utc=outside_dt)
    assert "||restricted-time.com^" not in rules_inactive
