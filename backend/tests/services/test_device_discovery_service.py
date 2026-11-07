import pytest
from datetime import datetime, timezone
from unittest.mock import MagicMock
from app.models.device import Device
from app.services.device_discovery_service import (
    parse_arp_table,
    discover_devices,
    DiscoveredArpEntry,
)
from app.integrations.adguard.schemas import (
    AdGuardClientsResponse,
    AdGuardAutoClient,
    AdGuardClientItem,
)

SAMPLE_ARP_TABLE = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.1      0x1         0x2         50:d4:f7:11:22:33     *        eth0
192.168.0.105    0x1         0x2         b4:2e:99:aa:bb:cc     *        eth0
192.168.0.106    0x1         0x0         00:00:00:00:00:00     *        eth0
192.168.0.107    0x1         0x2         B4:2E:99:DD:EE:FF     *        eth0
"""

def test_parse_arp_table():
    entries = parse_arp_table(SAMPLE_ARP_TABLE)
    assert len(entries) == 3  # 192.168.0.106 is incomplete (0x0 flag) and should be skipped
    
    ips = [e.ip_address for e in entries]
    assert "192.168.0.1" in ips
    assert "192.168.0.105" in ips
    assert "192.168.0.107" in ips
    assert "192.168.0.106" not in ips

    entry_105 = next(e for e in entries if e.ip_address == "192.168.0.105")
    assert entry_105.mac_address == "b4:2e:99:aa:bb:cc"

    # Normalized lowercase MAC
    entry_107 = next(e for e in entries if e.ip_address == "192.168.0.107")
    assert entry_107.mac_address == "b4:2e:99:dd:ee:ff"

def test_discover_devices_from_arp(db):
    db.query(Device).delete()
    db.commit()
    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])
    
    devices = discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=SAMPLE_ARP_TABLE,
        box_ip="192.168.0.171",
        box_mac="00:11:22:33:44:55",
        gateway_ip="192.168.0.1"
    )

    # Should register 105 and 107 (gateway 192.168.0.1 can either be marked Router or registered)
    macs = [d.network_identifier for d in devices]
    assert "b4:2e:99:aa:bb:cc" in macs
    assert "b4:2e:99:dd:ee:ff" in macs
    
    # Check DB persistence
    dev_105 = db.query(Device).filter(Device.network_identifier == "b4:2e:99:aa:bb:cc").first()
    assert dev_105 is not None
    assert dev_105.ip_address == "192.168.0.105"
    assert dev_105.enabled is True
    assert dev_105.last_seen is not None

def test_discover_devices_correlates_adguard_hostname(db):
    db.query(Device).delete()
    db.commit()
    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(
        clients=[],
        auto_clients=[
            AdGuardAutoClient(ip="192.168.0.105", name="Samsungs-Galaxy-S21", source="dhcp")
        ]
    )

    devices = discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=SAMPLE_ARP_TABLE,
        box_ip="192.168.0.171"
    )

    dev_105 = next(d for d in devices if d.ip_address == "192.168.0.105")
    assert dev_105.name == "Samsungs-Galaxy-S21"
    assert dev_105.network_identifier == "b4:2e:99:aa:bb:cc"

def test_discover_devices_preserves_custom_user_rename(db):
    db.query(Device).delete()
    db.commit()
    # Pre-populate device with a custom user rename
    custom_device = Device(
        name="Little Timmy's Tablet",
        network_identifier="b4:2e:99:aa:bb:cc",
        ip_address="192.168.0.105",
        enabled=True
    )

    db.add(custom_device)
    db.commit()

    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(
        clients=[],
        auto_clients=[
            AdGuardAutoClient(ip="192.168.0.105", name="SM-T290", source="dhcp")
        ]
    )

    devices = discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=SAMPLE_ARP_TABLE,
        box_ip="192.168.0.171"
    )

    dev = next(d for d in devices if d.network_identifier == "b4:2e:99:aa:bb:cc")
    # Must preserve the user's custom rename
    assert dev.name == "Little Timmy's Tablet"
    assert dev.last_seen is not None

def test_classify_device_upnp_smart_tv():
    from app.services.device_discovery_service import classify_device
    upnp = {
        "manufacturer": "LG Electronics",
        "model_name": "LG webOS TV",
        "model_number": "43UP7550PTC",
        "friendly_name": "Living Room TV"
    }
    fp = classify_device(
        ip="192.168.0.196",
        mac="4c:ba:d7:ca:9f:1e",
        existing_device=None,
        upnp_info=upnp,
        mdns_info=None,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    assert fp.brand == "LG Electronics"
    assert fp.model == "43UP7550PTC"
    assert fp.device_category == "smart_tv"
    assert fp.confidence_score >= 0.95

def test_classify_device_gateway_router():
    from app.services.device_discovery_service import classify_device
    upnp = {
        "manufacturer": "Tenda",
        "model_name": "Wi-Fi Protected Setup Router",
        "model_number": "RX2LPro",
        "friendly_name": "WPS Access Point"
    }
    fp = classify_device(
        ip="192.168.0.1",
        mac="80:9f:e4:3b:13:50",
        existing_device=None,
        upnp_info=upnp,
        mdns_info=None,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    assert fp.brand == "Tenda"
    assert "RX2LPro" in fp.model
    assert "Gateway" in fp.model
    assert fp.device_category == "router"
    assert fp.confidence_score == 1.0

def test_classify_device_custom_name_preserves_headline():
    from app.services.device_discovery_service import classify_device
    existing = Device(
        name="Alex's Phone",
        custom_name="Alex's Phone",
        ip_address="192.168.0.129",
        network_identifier="d2:ab:d9:9d:b9:8a",
        enabled=True
    )
    mdns = {
        "hostname": "Android_I6OF61RW",
        "category": "smartphone"
    }
    fp = classify_device(
        ip="192.168.0.129",
        mac="d2:ab:d9:9d:b9:8a",
        existing_device=existing,
        upnp_info=None,
        mdns_info=mdns,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    # Headline is preserved as custom name
    assert fp.name == "Alex's Phone"
    assert fp.custom_name == "Alex's Phone"
    # Hardware model is still accurately detected
    assert fp.model == "Android Phone (I6OF61RW)"
    assert fp.device_category == "smartphone"


def test_discover_devices_marks_seen_devices_online_and_absent_devices_offline(db):
    db.query(Device).delete()
    db.commit()

    seen_before = Device(
        name="Seen Phone",
        network_identifier="b4:2e:99:aa:bb:cc",
        ip_address="192.168.0.105",
        enabled=True,
        is_online=True,
    )
    absent_before = Device(
        name="Gone Tablet",
        network_identifier="aa:bb:cc:dd:ee:ff",
        ip_address="192.168.0.199",
        enabled=True,
        is_online=True,
    )
    db.add_all([seen_before, absent_before])
    db.commit()

    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])

    discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=SAMPLE_ARP_TABLE,
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    seen = db.query(Device).filter(Device.network_identifier == "b4:2e:99:aa:bb:cc").one()
    absent = db.query(Device).filter(Device.network_identifier == "aa:bb:cc:dd:ee:ff").one()
    assert seen.is_online is True
    assert seen.presence_updated_at is not None
    assert absent.is_online is False
    assert absent.presence_updated_at is not None


def test_discover_devices_keeps_presence_when_arp_snapshot_failed(db):
    db.query(Device).delete()
    db.commit()

    device = Device(
        name="Known Device",
        network_identifier="b4:2e:99:aa:bb:cc",
        ip_address="192.168.0.105",
        enabled=True,
        is_online=True,
    )
    db.add(device)
    db.commit()

    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])

    discover_devices(
        db=db,
        client=mock_adguard,
        arp_content="",
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    unchanged = db.query(Device).filter(Device.network_identifier == "b4:2e:99:aa:bb:cc").one()
    # An empty/failed ARP snapshot must not mark every device offline.
    assert unchanged.is_online is True



def test_discover_devices_prunes_synthetic_devices_and_rejects_unverified_ips(db):
    db.query(Device).delete()
    db.commit()

    synthetic_dev = Device(
        name="Device (.99)",
        network_identifier="ip-192-168-0-99",
        ip_address="192.168.0.99",
        enabled=True,
        is_online=False,
    )
    invalid_mac_dev = Device(
        name="none",
        network_identifier="invalid-mac",
        ip_address="192.168.0.200",
        enabled=True,
        is_online=False,
    )
    valid_dev = Device(
        name="Valid Client",
        network_identifier="b4:2e:99:aa:bb:cc",
        ip_address="192.168.0.105",
        enabled=True,
        is_online=True,
    )
    db.add_all([synthetic_dev, invalid_mac_dev, valid_dev])
    db.commit()

    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(
        clients=[],
        auto_clients=[
            AdGuardAutoClient(ip="192.168.0.88", name="", source="arp"),
            AdGuardAutoClient(ip="192.168.0.89", name="", source="rdns"),
        ]
    )

    devices = discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=SAMPLE_ARP_TABLE,
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    all_db_devices = db.query(Device).all()
    all_net_ids = [d.network_identifier for d in all_db_devices]
    assert "ip-192-168-0-99" not in all_net_ids
    assert "invalid-mac" not in all_net_ids
    assert not any(nid.startswith("ip-") for nid in all_net_ids)

    all_ips = [d.ip_address for d in all_db_devices]
    assert "192.168.0.88" not in all_ips
    assert "192.168.0.89" not in all_ips


def test_classify_device_mdns_pixel_9():
    from app.services.device_discovery_service import classify_device
    mdns = {
        "brand": "Google",
        "model": "Pixel 9",
        "category": "smartphone",
        "hostname": "Android_5JRY8F4L"
    }
    fp = classify_device(
        ip="192.168.0.128",
        mac="d2:ab:d9:9d:b9:8a",
        existing_device=None,
        upnp_info=None,
        mdns_info=mdns,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    assert fp.brand == "Google"
    assert fp.model == "Pixel 9"
    assert fp.device_category == "smartphone"
    assert fp.name == "Google Pixel 9"
    assert fp.confidence_score >= 0.95


def test_classify_device_upnp_discards_firmware_version():
    from app.services.device_discovery_service import classify_device
    upnp = {
        "manufacturer": "LG Electronics",
        "model_name": "LG webOS Smart TV",
        "model_number": "6.5.3",  # firmware version string
        "friendly_name": "[LG] webOS TV OLED55C3"
    }
    fp = classify_device(
        ip="192.168.0.196",
        mac="4c:ba:d7:ca:9f:1e",
        existing_device=None,
        upnp_info=upnp,
        mdns_info=None,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    assert fp.brand == "LG Electronics"
    assert fp.model != "6.5.3"
    assert "6.5.3" not in fp.model
    assert "LG" in fp.name
    assert fp.device_category == "smart_tv"


def test_classify_device_netbios_windows_pc():
    from app.services.device_discovery_service import classify_device
    netbios = {
        "brand": "Microsoft",
        "model": "OVI-LAPTOP (Windows PC)",
        "category": "computer",
        "computer_name": "OVI-LAPTOP"
    }
    fp = classify_device(
        ip="192.168.0.147",
        mac="00:e0:4c:36:01:c0",
        existing_device=None,
        upnp_info=None,
        mdns_info=None,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1",
        netbios_info=netbios
    )
    assert fp.brand == "Microsoft"
    assert "OVI-LAPTOP" in fp.model
    assert fp.device_category == "computer"


def test_classify_device_oui_lookup_fallback():
    from app.services.device_discovery_service import classify_device
    # Xiaomi OUI: 3e:70:94
    fp = classify_device(
        ip="192.168.0.117",
        mac="3e:70:94:f2:12:e0",
        existing_device=None,
        upnp_info=None,
        mdns_info=None,
        http_info=None,
        dns_info=None,
        adguard_name=None,
        gateway_ip="192.168.0.1"
    )
    assert fp.brand == "Xiaomi"
    assert fp.device_category == "smartphone"
    assert "Xiaomi" in fp.name


def test_parse_dhcp_packet_extracts_hostname_and_vendor():
    import socket
    from app.services.device_discovery_service import parse_dhcp_packet

    pkt = bytearray(300)
    pkt[28:34] = b"\xd2\xab\xd9\x9d\xb9\x8a"
    pkt[12:16] = socket.inet_aton("192.168.0.128")
    pkt[236:240] = b"\x63\x82\x53\x63"
    # Option 12: Host Name
    pkt[240] = 12
    pkt[241] = 10
    pkt[242:252] = b"My Pixel 9"
    # Option 60: Vendor
    pkt[252] = 60
    pkt[253] = 16
    pkt[254:270] = b"android-dhcp-14 "
    pkt[270] = 255  # End

    parsed = parse_dhcp_packet(bytes(pkt))
    assert parsed is not None
    mac, ip, hostname, vendor = parsed
    assert mac == "d2:ab:d9:9d:b9:8a"
    assert ip == "192.168.0.128"
    assert hostname == "My Pixel 9"
    assert vendor == "android-dhcp-14"


def test_discover_devices_self_healing_clears_corrupted_custom_names(db):
    db.query(Device).delete()
    db.commit()

    # Pre-populate device with corrupted auto-generated custom_name
    corrupted_tv = Device(
        name="6.5.3",
        custom_name="6.5.3",
        network_identifier="4c:ba:d7:ca:9f:1e",
        ip_address="192.168.0.196",
        enabled=True,
        is_online=True,
    )
    # Pre-populate device with real user custom name
    genuine_device = Device(
        name="Little Timmy's Tablet",
        custom_name="Little Timmy's Tablet",
        network_identifier="b4:2e:99:aa:bb:cc",
        ip_address="192.168.0.105",
        enabled=True,
        is_online=True,
    )
    db.add_all([corrupted_tv, genuine_device])
    db.commit()

    sample_arp = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.1      0x1         0x2         80:9f:e4:3b:13:50     *        eth0
192.168.0.196    0x1         0x2         4c:ba:d7:ca:9f:1e     *        eth0
192.168.0.105    0x1         0x2         b4:2e:99:aa:bb:cc     *        eth0
"""
    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])

    discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=sample_arp,
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    db_tv = db.query(Device).filter(Device.network_identifier == "4c:ba:d7:ca:9f:1e").first()
    assert db_tv is not None
    assert db_tv.custom_name is None  # Auto-generated custom_name was cleared!
    assert "LG" in db_tv.name
    assert db_tv.name != "6.5.3"

    db_genuine = db.query(Device).filter(Device.network_identifier == "b4:2e:99:aa:bb:cc").first()
    assert db_genuine is not None
    assert db_genuine.custom_name == "Little Timmy's Tablet"  # User rename was preserved!


def test_discover_devices_prunes_stale_low_confidence_offline_devices(db):
    db.query(Device).delete()
    db.commit()

    # Stale unassigned low-confidence ghost device that is offline
    stale_ghost = Device(
        name="Device (.197)",
        network_identifier="0e:8e:bd:f0:0a:a0",
        ip_address="192.168.0.197",
        confidence_score=0.20,
        enabled=True,
        is_online=False,
    )
    # Stale offline TV that has high confidence (real hardware, not a ghost)
    real_offline_tv = Device(
        name="6.5.3",
        brand="LG Electronics",
        model="LG webOS TV",
        network_identifier="4c:ba:d7:ca:9f:1e",
        ip_address="192.168.0.196",
        confidence_score=1.0,
        enabled=True,
        is_online=False,
    )
    # Stale device with user custom rename
    assigned_device = Device(
        name="Guest iPad",
        custom_name="Guest iPad",
        network_identifier="aa:bb:cc:11:22:33",
        ip_address="192.168.0.150",
        confidence_score=0.20,
        enabled=True,
        is_online=False,
    )
    db.add_all([stale_ghost, real_offline_tv, assigned_device])
    db.commit()

    sample_arp = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.1      0x1         0x2         80:9f:e4:3b:13:50     *        eth0
"""
    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])

    discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=sample_arp,
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    # Ghost device was pruned
    assert db.query(Device).filter(Device.network_identifier == "0e:8e:bd:f0:0a:a0").first() is None
    # Real offline TV was kept and self-healed
    tv = db.query(Device).filter(Device.network_identifier == "4c:ba:d7:ca:9f:1e").first()
    assert tv is not None
    assert tv.name == "LG webOS TV"
    # Assigned/renamed device was kept
    assert db.query(Device).filter(Device.network_identifier == "aa:bb:cc:11:22:33").first() is not None


def test_discover_devices_prevents_downgrade_of_high_confidence_models(db):
    db.query(Device).delete()
    db.commit()

    # Device already fingerprinted with high confidence (e.g. Google Pixel 9)
    pixel = Device(
        name="Google Pixel 9",
        brand="Google",
        model="Pixel 9",
        device_category="smartphone",
        confidence_score=0.95,
        network_identifier="d2:ab:d9:9d:b9:8a",
        ip_address="192.168.0.128",
        enabled=True,
        is_online=True,
    )
    db.add(pixel)
    db.commit()

    # Subsequent scan with empty/generic mDNS and randomized MAC (confidence 0.40)
    sample_arp = """IP address       HW type     Flags       HW address            Mask     Device
192.168.0.128    0x1         0x2         d2:ab:d9:9d:b9:8a     *        eth0
"""
    mock_adguard = MagicMock()
    mock_adguard.get_clients.return_value = AdGuardClientsResponse(clients=[], auto_clients=[])

    discover_devices(
        db=db,
        client=mock_adguard,
        arp_content=sample_arp,
        box_ip="192.168.0.171",
        gateway_ip="192.168.0.1",
    )

    updated_pixel = db.query(Device).filter(Device.network_identifier == "d2:ab:d9:9d:b9:8a").first()
    assert updated_pixel is not None
    # High-confidence model and brand are preserved!
    assert updated_pixel.model == "Pixel 9"
    assert updated_pixel.name == "Google Pixel 9"
    assert updated_pixel.brand == "Google"

