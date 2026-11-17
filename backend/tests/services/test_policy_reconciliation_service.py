import pytest
from unittest.mock import MagicMock
from app.models.policy import Policy, Rule
from app.models.profile import Profile
from app.models.device import Device
from app.services.policy_reconciliation_service import (
    compile_adguard_rules,
    reconcile_policies,
    CATEGORY_DOMAINS,
    SAFE_SEARCH_REWRITES,
    SAFE_BROWSING_DOMAINS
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
    # Child assigned policy MUST NEVER leak as a global rule to the entire network
    assert "||badsite.com^" not in compiled
    assert "@@||goodsite.com^" not in compiled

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

    device = Device(
        name="Assigned Device",
        network_identifier="AA:BB:CC:DD:EE:99",
        ip_address="192.168.0.99",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    mock_client = MagicMock()
    mock_client.set_rules.return_value = True

    result = reconcile_policies(db, client=mock_client)

    assert "||malware.xyz^$client=192.168.0.99" in result
    assert "||malware.xyz^" not in result
    mock_client.set_rules.assert_called_once()
    called_rules = mock_client.set_rules.call_args[0][0]
    assert "||malware.xyz^$client=192.168.0.99" in called_rules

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

    device = Device(
        name="Child Phone",
        network_identifier="AA:BB:CC:DD:EE:77",
        ip_address="192.168.0.77",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    # Schedule: Monday-Friday from 09:00 to 17:00 UTC (curfew/downtime)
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
    assert "||*^$client=192.168.0.77" in rules_active
    assert "||restricted-time.com^$client=192.168.0.77" in rules_active

    # Unassigned policy in database MUST NEVER emit global rules
    unassigned_p = Policy(name="Unassigned Policy", enabled=True)
    db.add(unassigned_p)
    db.commit()
    unassigned_r = Rule(policy_id=unassigned_p.id, type="DOMAIN", target="unassigned-leak.com", action="BLOCK", enabled=True)
    db.add(unassigned_r)
    db.commit()
    rules_check = compile_adguard_rules(db, current_time_utc=inside_dt)
    assert "||unassigned-leak.com^" not in rules_check

def test_policy_isolation_between_children_and_unassigned_devices(db):
    # Child A: Alice with Policy A (block roblox.com)
    policy_a = Policy(name="Alice Policy", enabled=True)
    db.add(policy_a)
    db.commit()
    rule_a = Rule(policy_id=policy_a.id, type="DOMAIN", target="roblox.com", action="BLOCK", enabled=True)
    db.add(rule_a)
    profile_a = Profile(name="Alice", policy_id=policy_a.id, enabled=True)
    db.add(profile_a)
    db.commit()
    device_a = Device(
        name="Alice iPad",
        network_identifier="AA:00:00:00:00:01",
        ip_address="192.168.0.101",
        profile_id=profile_a.id,
        enabled=True
    )
    db.add(device_a)

    # Child B: Bob with Policy B (block minecraft.net)
    policy_b = Policy(name="Bob Policy", enabled=True)
    db.add(policy_b)
    db.commit()
    rule_b = Rule(policy_id=policy_b.id, type="DOMAIN", target="minecraft.net", action="BLOCK", enabled=True)
    db.add(rule_b)
    profile_b = Profile(name="Bob", policy_id=policy_b.id, enabled=True)
    db.add(profile_b)
    db.commit()
    device_b = Device(
        name="Bob PC",
        network_identifier="BB:00:00:00:00:02",
        ip_address="192.168.0.102",
        profile_id=profile_b.id,
        enabled=True
    )
    db.add(device_b)

    # Device C: Unassigned device (e.g. Smart TV or parent phone)
    device_c = Device(
        name="Parent Laptop",
        network_identifier="CC:00:00:00:00:03",
        ip_address="192.168.0.103",
        enabled=True
    )
    db.add(device_c)
    db.commit()

    compiled = compile_adguard_rules(db)

    # Alice's rule applies ONLY to Alice's IP
    assert "||roblox.com^$client=192.168.0.101" in compiled
    assert "||roblox.com^$client=192.168.0.102" not in compiled
    assert "||roblox.com^$client=192.168.0.103" not in compiled
    assert "||roblox.com^" not in compiled

    # Bob's rule applies ONLY to Bob's IP
    assert "||minecraft.net^$client=192.168.0.102" in compiled
    assert "||minecraft.net^$client=192.168.0.101" not in compiled
    assert "||minecraft.net^$client=192.168.0.103" not in compiled
    assert "||minecraft.net^" not in compiled

def test_device_override_precedence_over_child_policy(db):
    child_policy = Policy(name="Child Base Policy", enabled=True)
    override_policy = Policy(name="Device Override Policy", enabled=True)
    db.add_all([child_policy, override_policy])
    db.commit()

    rule_child = Rule(policy_id=child_policy.id, type="DOMAIN", target="tiktok.com", action="BLOCK", enabled=True)
    rule_override = Rule(policy_id=override_policy.id, type="DOMAIN", target="youtube.com", action="BLOCK", enabled=True)
    db.add_all([rule_child, rule_override])

    profile = Profile(name="Charlie", policy_id=child_policy.id, enabled=True)
    db.add(profile)
    db.commit()

    # Device 1: Inherits child policy
    device_normal = Device(
        name="Charlie Tablet",
        network_identifier="DD:00:00:00:00:01",
        ip_address="192.168.0.51",
        profile_id=profile.id,
        enabled=True
    )
    # Device 2: Same child, but has override policy
    device_override = Device(
        name="Charlie Phone",
        network_identifier="DD:00:00:00:00:02",
        ip_address="192.168.0.52",
        profile_id=profile.id,
        override_policy_id=override_policy.id,
        enabled=True
    )
    db.add_all([device_normal, device_override])
    db.commit()

    compiled = compile_adguard_rules(db)

    # Device 1 gets child policy rule
    assert "||tiktok.com^$client=192.168.0.51" in compiled
    # Device 2 has override, so it does NOT inherit child policy rule
    assert "||tiktok.com^$client=192.168.0.52" not in compiled
    # Device 2 gets its specific override rule
    assert "||youtube.com^$client=192.168.0.52" in compiled
    # Neither rule leaks globally
    assert "||tiktok.com^" not in compiled
    assert "||youtube.com^" not in compiled

def test_child_schedule_cross_midnight_activation(db):
    from datetime import datetime, time, timezone
    from app.models.schedule import Schedule

    bedtime_policy = Policy(name="Child Bedtime Policy", enabled=True)
    db.add(bedtime_policy)
    db.commit()

    rule = Rule(policy_id=bedtime_policy.id, type="DOMAIN", target="nightgames.com", action="BLOCK", enabled=True)
    db.add(rule)

    # Cross-midnight schedule: 21:00 to 06:00 UTC every day
    schedule = Schedule(
        name="Bedtime",
        policy_id=bedtime_policy.id,
        days="0,1,2,3,4,5,6",
        start_time=time(21, 0),
        end_time=time(6, 0),
        timezone="UTC",
        enabled=True
    )
    db.add(schedule)

    profile = Profile(name="David", policy_id=bedtime_policy.id, enabled=True)
    db.add(profile)
    db.commit()

    device = Device(
        name="David Console",
        network_identifier="EE:00:00:00:00:01",
        ip_address="192.168.0.70",
        profile_id=profile.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    # Time during bedtime (23:00 UTC) -> Curfew blackout is ACTIVE + Policy rule is ACTIVE for David's IP
    bedtime_dt = datetime(2026, 10, 20, 23, 0, tzinfo=timezone.utc)
    rules_during_bedtime = compile_adguard_rules(db, current_time_utc=bedtime_dt)
    assert "||*^$client=192.168.0.70" in rules_during_bedtime
    assert "||nightgames.com^$client=192.168.0.70" in rules_during_bedtime
    assert "||nightgames.com^" not in rules_during_bedtime

    # Time outside bedtime (14:00 UTC) -> Curfew blackout is LIFTED, but Layer 2 content policy remains active 24/7
    daytime_dt = datetime(2026, 10, 20, 14, 0, tzinfo=timezone.utc)
    rules_daytime = compile_adguard_rules(db, current_time_utc=daytime_dt)
    assert "||*^$client=192.168.0.70" not in rules_daytime
    assert "||nightgames.com^$client=192.168.0.70" in rules_daytime

def test_compile_rules_safe_search_enforcement(db):
    policy = Policy(name="SafeSearch Policy", safe_search_enabled=True, enabled=True)
    db.add(policy)
    db.commit()

    device = Device(
        name="Study Laptop",
        network_identifier="FF:00:00:00:00:01",
        ip_address="192.168.0.88",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    # SafeSearch rewrites should be compiled for the client IP
    assert "||google.com^$dnsrewrite=forcesafesearch.google.com,client=192.168.0.88" in compiled
    assert "||bing.com^$dnsrewrite=strict.bing.com,client=192.168.0.88" in compiled
    assert "||duckduckgo.com^$dnsrewrite=safe.duckduckgo.com,client=192.168.0.88" in compiled
    assert "||youtube.com^$dnsrewrite=restrict.youtube.com,client=192.168.0.88" in compiled

def test_compile_rules_safe_browsing_enforcement(db):
    policy = Policy(name="SafeBrowsing Policy", safe_browsing_enabled=True, enabled=True)
    db.add(policy)
    db.commit()

    device = Device(
        name="Family PC",
        network_identifier="FF:00:00:00:00:02",
        ip_address="192.168.0.89",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    for threat_domain in SAFE_BROWSING_DOMAINS:
        assert f"||{threat_domain}^$client=192.168.0.89" in compiled

def test_compile_rules_parental_control_enforcement(db):
    policy = Policy(name="Parental Control Policy", parental_control_enabled=True, enabled=True)
    db.add(policy)
    db.commit()

    device = Device(
        name="Kid Tablet",
        network_identifier="FF:00:00:00:00:03",
        ip_address="192.168.0.90",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    for adult_domain in CATEGORY_DOMAINS["adult"]:
        assert f"||{adult_domain}^$client=192.168.0.90" in compiled


def test_compile_rules_service_blocking(db):
    from app.services.policy_reconciliation_service import SERVICE_DOMAINS

    policy = Policy(name="Service Block Policy", enabled=True)
    db.add(policy)
    db.commit()

    rule_tiktok = Rule(policy_id=policy.id, type="SERVICE", target="tiktok", action="BLOCK", enabled=True)
    rule_youtube = Rule(policy_id=policy.id, type="SERVICE", target="youtube", action="BLOCK", enabled=True)
    db.add_all([rule_tiktok, rule_youtube])
    db.commit()

    device = Device(
        name="Kid Phone",
        network_identifier="AA:11:22:33:44:55",
        ip_address="192.168.0.77",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    for domain in SERVICE_DOMAINS["tiktok"]:
        assert f"||{domain}^$client=192.168.0.77" in compiled
    for domain in SERVICE_DOMAINS["youtube"]:
        assert f"||{domain}^$client=192.168.0.77" in compiled


def test_compile_rules_streaming_and_p2p_categories(db):
    policy = Policy(name="Streaming and P2P Block", enabled=True)
    db.add(policy)
    db.commit()

    rule_stream = Rule(policy_id=policy.id, type="CATEGORY", target="streaming", action="BLOCK", enabled=True)
    rule_p2p = Rule(policy_id=policy.id, type="CATEGORY", target="p2p", action="BLOCK", enabled=True)
    db.add_all([rule_stream, rule_p2p])
    db.commit()

    device = Device(
        name="Kid Laptop",
        network_identifier="BB:11:22:33:44:55",
        ip_address="192.168.0.78",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    for domain in CATEGORY_DOMAINS["streaming"]:
        assert f"||{domain}^$client=192.168.0.78" in compiled
    for domain in CATEGORY_DOMAINS["p2p"]:
        assert f"||{domain}^$client=192.168.0.78" in compiled


def test_compile_rules_game_expansion(db):
    policy = Policy(name="All Games Block", enabled=True)
    db.add(policy)
    db.commit()

    game_rules = [
        Rule(policy_id=policy.id, type="SERVICE", target="pubg", action="BLOCK", enabled=True),
        Rule(policy_id=policy.id, type="SERVICE", target="freefire", action="BLOCK", enabled=True),
        Rule(policy_id=policy.id, type="SERVICE", target="fcmobile", action="BLOCK", enabled=True),
        Rule(policy_id=policy.id, type="SERVICE", target="efootball", action="BLOCK", enabled=True),
    ]
    db.add_all(game_rules)
    db.commit()

    device = Device(
        name="Kid Gaming Phone",
        network_identifier="CC:11:22:33:44:99",
        ip_address="192.168.0.99",
        override_policy_id=policy.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    compiled = compile_adguard_rules(db)

    # All mobile game signatures must be present for the child's IP
    assert "||pubgmobile.com^$client=192.168.0.99" in compiled
    assert "||proximabeta.com^$client=192.168.0.99" in compiled
    assert "||freefiremobile.com^$client=192.168.0.99" in compiled
    assert "||garena.com^$client=192.168.0.99" in compiled
    assert "||ea.com^$client=192.168.0.99" in compiled
    assert "||fut.ea.com^$client=192.168.0.99" in compiled
    assert "||konami.net^$client=192.168.0.99" in compiled
    assert "||efootball.konami.net^$client=192.168.0.99" in compiled


def test_compile_rules_anti_circumvention_and_quic(db):
    compiled = compile_adguard_rules(db)

    # Global anti-circumvention rules must be compiled
    assert "||dns.google^" in compiled
    assert "||cloudflare-dns.com^" in compiled
    assert "||mask.icloud.com^" in compiled
    assert "||mask-h2.icloud.com^" in compiled
    assert "||use-application-dns.net^" in compiled
    assert "||cloudflareclient.com^" in compiled
    assert "||turbovpn.co^" in compiled
    assert "||supervpn.net^" in compiled
    assert "||thundervpn.com^" in compiled
    assert "||protonvpn.com^" in compiled


def test_sync_persistent_clients(db):
    from app.services.policy_reconciliation_service import sync_persistent_clients

    policy = Policy(
        name="Kid Social Policy",
        enabled=True,
        parental_control_enabled=True,
        safe_search_enabled=True,
        safe_browsing_enabled=True
    )
    db.add(policy)
    db.commit()

    rule_yt = Rule(policy_id=policy.id, type="SERVICE", target="youtube", action="BLOCK", enabled=True)
    rule_roblox = Rule(policy_id=policy.id, type="SERVICE", target="roblox", action="BLOCK", enabled=True)
    db.add_all([rule_yt, rule_roblox])
    db.commit()

    profile = Profile(name="Sarah", policy_id=policy.id, enabled=True)
    db.add(profile)
    db.commit()

    device = Device(
        name="Sarah iPad",
        network_identifier="AA:BB:CC:11:22:33",
        ip_address="192.168.0.155",
        profile_id=profile.id,
        enabled=True
    )
    db.add(device)
    db.commit()

    mock_client = MagicMock()
    mock_client.sync_client.return_value = True

    sync_persistent_clients(db, mock_client)

    sarah_calls = [c for c in mock_client.sync_client.call_args_list if c[0][0]["name"] == "Sarah (Sarah iPad)"]
    assert len(sarah_calls) == 1
    payload = sarah_calls[0][0][0]

    assert payload["name"] == "Sarah (Sarah iPad)"
    assert "192.168.0.155" in payload["ids"]
    assert "AA:BB:CC:11:22:33" in payload["ids"]
    assert payload["parental_enabled"] is True
    assert payload["safesearch_enabled"] is True
    assert payload["safebrowsing_enabled"] is True
    assert "youtube" in payload["blocked_services"]
    assert "roblox" in payload["blocked_services"]
    assert "user_child" in payload["tags"]


def test_sync_appliance_nat_redirects():
    from app.services.policy_reconciliation_service import sync_appliance_nat_redirects
    from unittest.mock import patch

    with patch("sys.platform", "win32"):
        # Safe no-op on non-linux
        assert sync_appliance_nat_redirects() is False

    with patch("sys.platform", "linux"), patch("shutil.which", return_value="/usr/sbin/iptables"), patch("subprocess.run") as mock_run:
        mock_run.return_value.returncode = 0
        assert sync_appliance_nat_redirects() is True
        assert mock_run.call_count >= 2


def test_sync_secondary_virtual_ip():
    from app.services.policy_reconciliation_service import sync_secondary_virtual_ip
    from unittest.mock import patch, MagicMock

    with patch("sys.platform", "win32"):
        # Safe no-op on non-linux
        assert sync_secondary_virtual_ip() is False

    with patch("sys.platform", "linux"), patch("shutil.which", return_value="/usr/sbin/ip"), patch("subprocess.run") as mock_run:
        # 1. Route returns default gateway dev enp0s3
        route_res = MagicMock(returncode=0, stdout="default via 192.168.0.1 dev enp0s3 proto dhcp src 192.168.0.171 metric 100")
        # 2. Addr returns 192.168.0.171/24 (without .172)
        addr_res_before = MagicMock(returncode=0, stdout="inet 192.168.0.171/24 brd 192.168.0.255 scope global dynamic enp0s3")
        # 3. Add command succeeds
        add_res = MagicMock(returncode=0, stdout="")

        mock_run.side_effect = [route_res, addr_res_before, add_res]

        assert sync_secondary_virtual_ip() is True
        assert mock_run.call_count == 3
        last_call_args = mock_run.call_args_list[-1][0][0]
        assert "192.168.0.172/24" in last_call_args
        assert "enp0s3:1" in last_call_args





