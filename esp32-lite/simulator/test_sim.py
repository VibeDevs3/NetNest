"""
Automated Unit & Integration Test for NetNest Lite Engine & Simulator
"""

import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import unittest
import socket
import struct
import json
import urllib.request
import threading
import time

from netnest_lite_sim import (
    parse_qname,
    parse_qname_and_type,
    make_sinkhole_response,
    make_nxdomain_response,
    make_nodata_response,
    make_safesearch_response,
    is_domain_blocked,
    is_canary_domain,
    is_vpn_or_resolver_domain,
    get_safesearch_vip,
    rules_by_id,
    devices_by_id,
    RestApiHandler,
    state_lock,
    DNS_TYPE_A,
    DNS_TYPE_AAAA,
    DNS_TYPE_SVCB,
    DNS_TYPE_HTTPS
)
from http.server import HTTPServer

TEST_HTTP_PORT = 8999

class TestNetNestLiteEngine(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = HTTPServer(("127.0.0.1", TEST_HTTP_PORT), RestApiHandler)
        cls.server_thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.server_thread.start()
        time.sleep(0.1)

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()

    def test_qname_parser(self):
        packet = b"\x12\x34\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06tiktok\x03com\x00\x00\x01\x00\x01"
        domain, end_idx = parse_qname(packet, 12)
        self.assertEqual(domain, "tiktok.com")
        self.assertEqual(end_idx, 24)

    def test_domain_blocking_suffix_logic(self):
        with state_lock:
            rules_by_id.clear()
            rules_by_id[1] = {"id": 1, "policy_id": 1, "type": "DOMAIN", "target": "tiktok.com", "action": "BLOCK", "enabled": True}
            rules_by_id[2] = {"id": 2, "policy_id": 1, "type": "DOMAIN", "target": "roblox.com", "action": "BLOCK", "enabled": True}

        self.assertTrue(is_domain_blocked("tiktok.com"))
        self.assertTrue(is_domain_blocked("www.tiktok.com"))
        self.assertTrue(is_domain_blocked("v16.musical.ly.tiktok.com"))
        self.assertTrue(is_domain_blocked("roblox.com"))
        self.assertFalse(is_domain_blocked("google.com"))
        self.assertFalse(is_domain_blocked("not-tiktok.com"))

    def test_sinkhole_packet_generation(self):
        packet = b"\xaa\xbb\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06tiktok\x03com\x00\x00\x01\x00\x01"
        resp = make_sinkhole_response(packet)
        self.assertGreater(len(resp), 12)
        self.assertEqual(resp[:2], b"\xaa\xbb")
        self.assertEqual(resp[2:4], b"\x81\x80")
        self.assertEqual(resp[6:8], b"\x00\x01")
        self.assertEqual(resp[-4:], b"\x00\x00\x00\x00")

    def test_parse_qname_and_type(self):
        # Type A (1)
        pkt_a = b"\x12\x34\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06google\x03com\x00\x00\x01\x00\x01"
        domain, qtype, end_idx = parse_qname_and_type(pkt_a, 12)
        self.assertEqual(domain, "google.com")
        self.assertEqual(qtype, DNS_TYPE_A)

        # Type AAAA (28)
        pkt_aaaa = b"\x12\x34\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06google\x03com\x00\x00\x1c\x00\x01"
        domain, qtype, end_idx = parse_qname_and_type(pkt_aaaa, 12)
        self.assertEqual(domain, "google.com")
        self.assertEqual(qtype, DNS_TYPE_AAAA)

        # Type HTTPS (65)
        pkt_https = b"\x12\x34\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06google\x03com\x00\x00\x41\x00\x01"
        domain, qtype, end_idx = parse_qname_and_type(pkt_https, 12)
        self.assertEqual(domain, "google.com")
        self.assertEqual(qtype, DNS_TYPE_HTTPS)

    def test_sinkhole_multi_type_dual_stack(self):
        # 1. Type A sinkhole returns 0.0.0.0
        pkt_a = b"\x01\x02\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06tiktok\x03com\x00\x00\x01\x00\x01"
        resp_a = make_sinkhole_response(pkt_a)
        self.assertEqual(resp_a[:2], b"\x01\x02")
        self.assertEqual(resp_a[2:4], b"\x81\x80")
        self.assertEqual(resp_a[6:8], b"\x00\x01")  # ANCOUNT=1
        self.assertEqual(resp_a[-4:], b"\x00\x00\x00\x00")

        # 2. Type AAAA sinkhole returns :: (16 zero bytes)
        pkt_aaaa = b"\x03\x04\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06tiktok\x03com\x00\x00\x1c\x00\x01"
        resp_aaaa = make_sinkhole_response(pkt_aaaa)
        self.assertEqual(resp_aaaa[:2], b"\x03\x04")
        self.assertEqual(resp_aaaa[2:4], b"\x81\x80")
        self.assertEqual(resp_aaaa[6:8], b"\x00\x01")  # ANCOUNT=1
        self.assertEqual(resp_aaaa[-16:], b"\x00" * 16)

        # 3. Type HTTPS / SVCB sinkhole returns NODATA (ANCOUNT=0, NOERROR)
        pkt_https = b"\x05\x06\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06tiktok\x03com\x00\x00\x41\x00\x01"
        resp_https = make_sinkhole_response(pkt_https)
        self.assertEqual(resp_https[:2], b"\x05\x06")
        self.assertEqual(resp_https[2:4], b"\x81\x80")  # NOERROR
        self.assertEqual(resp_https[6:8], b"\x00\x00")  # ANCOUNT=0 (NODATA)

    def test_canary_domains_anti_bypass_shield(self):
        # Detection
        self.assertTrue(is_canary_domain("use-application-dns.net"))
        self.assertTrue(is_canary_domain("sub.use-application-dns.net"))
        self.assertTrue(is_canary_domain("mask.icloud.com"))
        self.assertTrue(is_canary_domain("mask-h2.icloud.com"))
        self.assertTrue(is_canary_domain("prod.mask.icloud.com"))
        self.assertFalse(is_canary_domain("apple.com"))
        self.assertFalse(is_canary_domain("google.com"))

        # NXDOMAIN packet generation
        pkt = b"\x99\x88\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x17use-application-dns\x03net\x00\x00\x01\x00\x01"
        resp = make_nxdomain_response(pkt)
        self.assertEqual(resp[:2], b"\x99\x88")
        self.assertEqual(resp[2:4], b"\x81\x83")  # QR=1, AA=1, RCODE=3 (NXDOMAIN)
        self.assertEqual(resp[4:6], b"\x00\x01")  # QDCOUNT=1
        self.assertEqual(resp[6:8], b"\x00\x00")  # ANCOUNT=0

    def test_vpn_and_resolver_anti_bypass_shield(self):
        # 1. DoH / DoT Resolvers (Private DNS block)
        self.assertTrue(is_vpn_or_resolver_domain("dns.google"))
        self.assertTrue(is_vpn_or_resolver_domain("cloudflare-dns.com"))
        self.assertTrue(is_vpn_or_resolver_domain("one.one.one.one"))
        self.assertTrue(is_vpn_or_resolver_domain("1dot1dot1dot1.cloudflare-dns.com"))
        self.assertTrue(is_vpn_or_resolver_domain("sub.dns.nextdns.io"))

        # 2. Cloudflare WARP App
        self.assertTrue(is_vpn_or_resolver_domain("cloudflareclient.com"))
        self.assertTrue(is_vpn_or_resolver_domain("api.cloudflareclient.com"))
        self.assertTrue(is_vpn_or_resolver_domain("warp.cloudflare.com"))

        # 3. Popular Free Mobile VPNs (Bangladesh & South Asia)
        self.assertTrue(is_vpn_or_resolver_domain("turbovpn.co"))
        self.assertTrue(is_vpn_or_resolver_domain("api.turbovpn.com"))
        self.assertTrue(is_vpn_or_resolver_domain("supervpn.net"))
        self.assertTrue(is_vpn_or_resolver_domain("thundervpn.com"))
        self.assertTrue(is_vpn_or_resolver_domain("api.protonvpn.ch"))
        self.assertTrue(is_vpn_or_resolver_domain("nordvpn.com"))
        self.assertTrue(is_vpn_or_resolver_domain("expressvpn.com"))
        self.assertTrue(is_vpn_or_resolver_domain("psiphon3.com"))
        self.assertTrue(is_vpn_or_resolver_domain("surfshark.com"))

        # 4. Legitimate non-VPN domains must NOT be blocked
        self.assertFalse(is_vpn_or_resolver_domain("google.com"))
        self.assertFalse(is_vpn_or_resolver_domain("youtube.com"))
        self.assertFalse(is_vpn_or_resolver_domain("github.com"))
        self.assertFalse(is_vpn_or_resolver_domain("notcloudflareclient.com"))

    def test_safesearch_vips_and_rewrite(self):
        # 1. Google SafeSearch VIP (IPv4 & IPv6)
        google_a = get_safesearch_vip("google.com", DNS_TYPE_A)
        self.assertIsNotNone(google_a)
        self.assertEqual(socket.inet_ntoa(google_a), "216.239.38.120")

        google_aaaa = get_safesearch_vip("www.google.com", DNS_TYPE_AAAA)
        self.assertIsNotNone(google_aaaa)
        self.assertEqual(socket.inet_ntop(socket.AF_INET6, google_aaaa), "2001:4860:4806::78")

        # 2. Bing SafeSearch VIP (IPv4 & IPv6)
        bing_a = get_safesearch_vip("bing.com", DNS_TYPE_A)
        self.assertIsNotNone(bing_a)
        self.assertEqual(socket.inet_ntoa(bing_a), "204.79.197.220")

        bing_aaaa = get_safesearch_vip("www.bing.com", DNS_TYPE_AAAA)
        self.assertIsNotNone(bing_aaaa)
        self.assertEqual(socket.inet_ntop(socket.AF_INET6, bing_aaaa), "2620:1ec:c11::200")

        # 3. DuckDuckGo SafeSearch VIP
        ddg_a = get_safesearch_vip("duckduckgo.com", DNS_TYPE_A)
        self.assertIsNotNone(ddg_a)
        self.assertEqual(socket.inet_ntoa(ddg_a), "52.142.124.215")

        # 4. YouTube SafeSearch VIP
        yt_a = get_safesearch_vip("youtube.com", DNS_TYPE_A)
        self.assertIsNotNone(yt_a)
        self.assertEqual(socket.inet_ntoa(yt_a), "216.239.38.119")

        # 5. Non-search engine domain returns None
        self.assertIsNone(get_safesearch_vip("example.com", DNS_TYPE_A))

        # 6. Response packet verification
        pkt_google = b"\x77\x66\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00\x06google\x03com\x00\x00\x01\x00\x01"
        resp = make_safesearch_response(pkt_google, google_a, DNS_TYPE_A)
        self.assertEqual(resp[:2], b"\x77\x66")
        self.assertEqual(resp[2:4], b"\x81\x80")
        self.assertEqual(resp[6:8], b"\x00\x01")  # ANCOUNT=1
        self.assertEqual(resp[-4:], socket.inet_aton("216.239.38.120"))

    def test_rest_api_health(self):
        url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/health"
        with urllib.request.urlopen(url) as res:
            self.assertEqual(res.status, 200)
            data = json.loads(res.read().decode())
            self.assertEqual(data["status"], "healthy")
            self.assertEqual(data["dns_engine"], "active")

    def test_rest_api_system_info_flavor(self):
        url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/system/info"
        with urllib.request.urlopen(url) as res:
            self.assertEqual(res.status, 200)
            data = json.loads(res.read().decode())
            self.assertEqual(data["flavor"], "esp32")
            self.assertEqual(data["name"], "NetNest Lite")
            self.assertTrue(data["features"]["per_device_toggle"])

    def test_rest_api_device_dto_and_toggle(self):
        # 1. Fetch devices: returns List<DeviceDto>
        url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices"
        with urllib.request.urlopen(url) as res:
            self.assertEqual(res.status, 200)
            data = json.loads(res.read().decode())
            self.assertIsInstance(data, list)
            self.assertGreater(len(data), 0)
            self.assertIn("enabled", data[0])
            self.assertIn("network_identifier", data[0])

        # 2. Toggle device 1 to disabled
        put_url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices/1"
        req = urllib.request.Request(
            put_url,
            data=json.dumps({"enabled": False}).encode(),
            headers={"Content-Type": "application/json"},
            method="PUT"
        )
        with urllib.request.urlopen(req) as res:
            self.assertEqual(res.status, 200)
            dev = json.loads(res.read().decode())
            self.assertFalse(dev["enabled"])

        # 3. Add domain rule via POST policies/1/rules
        rule_url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/policies/1/rules"
        req_add = urllib.request.Request(
            rule_url,
            data=json.dumps({"type": "DOMAIN", "target": "example-block-test.com", "action": "BLOCK"}).encode(),
            headers={"Content-Type": "application/json"},
            method="POST"
        )
        with urllib.request.urlopen(req_add) as res:
            self.assertEqual(res.status, 201)
            rule = json.loads(res.read().decode())
            self.assertEqual(rule["target"], "example-block-test.com")
            rule_id = rule["id"]

        self.assertTrue(is_domain_blocked("example-block-test.com"))

        # 4. Delete rule
        del_url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/policies/rules/{rule_id}"
        req_del = urllib.request.Request(del_url, method="DELETE")
        with urllib.request.urlopen(req_del) as res:
            self.assertEqual(res.status, 200)

        self.assertFalse(is_domain_blocked("example-block-test.com"))

    def test_oui_device_classification(self):
        from netnest_lite_sim import classify_device

        # 1. Apple Device OUI
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.105", "a4:c3:f0:12:34:56")
        self.assertEqual(brand, "Apple")
        self.assertEqual(cat, "smartphone")
        self.assertAlmostEqual(conf, 0.70)
        self.assertFalse(is_infra)

        # 2. Samsung Galaxy OUI
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.108", "d8:ec:5e:aa:bb:cc")
        self.assertEqual(brand, "Samsung")
        self.assertEqual(cat, "smartphone")
        self.assertAlmostEqual(conf, 0.70)
        self.assertFalse(is_infra)

        # 3. LG webOS Smart TV OUI
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.115", "4c:ba:d7:11:22:33")
        self.assertEqual(brand, "LG Electronics")
        self.assertEqual(cat, "smart_tv")
        self.assertAlmostEqual(conf, 0.70)
        self.assertFalse(is_infra)

        # 4. Sony PlayStation Console OUI
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.120", "00:04:1f:44:55:66")
        self.assertEqual(brand, "Sony")
        self.assertEqual(cat, "gaming_console")
        self.assertAlmostEqual(conf, 0.70)
        self.assertFalse(is_infra)

        # 5. Realtek PC OUI
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.150", "00:e0:4c:77:88:99")
        self.assertEqual(brand, "Realtek")
        self.assertEqual(cat, "computer")
        self.assertAlmostEqual(conf, 0.70)
        self.assertFalse(is_infra)

    def test_randomized_mac_laa_detection(self):
        from netnest_lite_sim import classify_device

        # Modern iOS/Android Private Wi-Fi MACs have bit 1 of byte 0 set (e.g. da:..., 02:..., 7e:...)
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.160", "da:a1:19:12:34:56")
        self.assertEqual(brand, "Mobile")
        self.assertEqual(cat, "smartphone")
        self.assertIn("Mobile Device", model)
        self.assertAlmostEqual(conf, 0.40)
        self.assertFalse(is_infra)

    def test_gateway_infrastructure_pruning(self):
        from netnest_lite_sim import classify_device

        # Router Gateway IP (e.g. .1)
        name, brand, model, cat, conf, is_infra = classify_device("192.168.0.1", "00:11:22:33:44:55")
        self.assertTrue(is_infra)
        self.assertEqual(cat, "router")

    def test_passive_dns_telemetry_enrichment(self):
        from netnest_lite_sim import log_activity_event

        client_ip = "192.168.0.210"
        with state_lock:
            # Register generic device
            dev_id = 99
            devices_by_id[dev_id] = {
                "id": dev_id,
                "name": "Device (.210)",
                "custom_name": "Device (.210)",
                "brand": "Generic",
                "model": "Device (.210)",
                "device_category": "iot_device",
                "confidence_score": 0.20,
                "ip_address": client_ip,
                "network_identifier": "da:11:22:33:44:55",
                "profile_id": None,
                "override_policy_id": None,
                "enabled": True,
                "last_seen": "2026-11-17T00:00:00Z",
                "is_online": True,
                "presence_updated_at": "2026-11-17T00:00:00Z",
                "created_at": "2026-11-17T00:00:00Z",
                "updated_at": "2026-11-17T00:00:00Z"
            }

        # Device queries apple.com -> should be enriched to Apple
        log_activity_event(client_ip, "gateway.icloud.com", "ALLOW")
        with state_lock:
            dev = devices_by_id[dev_id]
            self.assertEqual(dev["brand"], "Apple")
            self.assertEqual(dev["device_category"], "smartphone")
            self.assertGreaterEqual(dev["confidence_score"], 0.85)

    def test_rest_api_devices_discover_and_scan(self):
        # 1. POST /api/v1/devices/discover
        url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices/discover"
        req = urllib.request.Request(url, data=b"{}", headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req) as res:
            self.assertEqual(res.status, 200)
            data = json.loads(res.read().decode())
            self.assertIsInstance(data, list)
            self.assertGreater(len(data), 0)

            # Strict verification of full Android DeviceDto parity
            dev0 = data[0]
            self.assertIn("id", dev0)
            self.assertIn("name", dev0)
            self.assertIn("custom_name", dev0)
            self.assertIn("brand", dev0)
            self.assertIn("model", dev0)
            self.assertIn("device_category", dev0)
            self.assertIn("confidence_score", dev0)
            self.assertIn("ip_address", dev0)
            self.assertIn("network_identifier", dev0)
            self.assertIn("enabled", dev0)
            self.assertIn("is_online", dev0)
            self.assertIn("created_at", dev0)
            self.assertIn("updated_at", dev0)

        # 2. POST /api/v1/devices/scan alias
        url_scan = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices/scan"
        req_scan = urllib.request.Request(url_scan, data=b"{}", headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req_scan) as res:
            self.assertEqual(res.status, 200)

    def test_rest_api_single_device_lookup(self):
        # GET existing device
        url = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices/1"
        with urllib.request.urlopen(url) as res:
            self.assertEqual(res.status, 200)
            dev = json.loads(res.read().decode())
            self.assertEqual(dev["id"], 1)

        # GET non-existent device -> 404
        url_none = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/devices/9999"
        try:
            with urllib.request.urlopen(url_none) as res:
                self.fail("Expected 404 HTTP error")
        except urllib.error.HTTPError as e:
            self.assertEqual(e.code, 404)

    def test_wifi_scan_and_setup_endpoints(self):
        # 1. GET /api/v1/system/wifi/scan
        url_scan = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/system/wifi/scan"
        with urllib.request.urlopen(url_scan) as res:
            self.assertEqual(res.status, 200)
            networks = json.loads(res.read().decode())
            self.assertIsInstance(networks, list)
            self.assertGreater(len(networks), 0)
            self.assertIn("ssid", networks[0])
            self.assertIn("rssi", networks[0])
            self.assertIn("secure", networks[0])

        # 2. GET /setup
        url_setup = f"http://127.0.0.1:{TEST_HTTP_PORT}/setup"
        with urllib.request.urlopen(url_setup) as res:
            self.assertEqual(res.status, 200)
            content = res.read().decode()
            self.assertIn("NetNest Lite Setup", content)

        # 3. POST /api/v1/system/wifi
        url_wifi = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/system/wifi"
        payload = json.dumps({"ssid": "MyHomeWifi", "password": "SecretPassword"}).encode()
        req_wifi = urllib.request.Request(url_wifi, data=payload, headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req_wifi) as res:
            self.assertEqual(res.status, 200)
            data = json.loads(res.read().decode())
            self.assertEqual(data.get("status"), "saved")

    def test_auth_login_form_urlencoded_and_factory_reset(self):
        # 1. Setup admin passcode
        url_setup = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/auth/setup"
        req_setup = urllib.request.Request(
            url_setup,
            data=json.dumps({"password": "testpasscode123"}).encode(),
            headers={"Content-Type": "application/json"},
            method="POST"
        )
        with urllib.request.urlopen(req_setup) as res:
            self.assertEqual(res.status, 201)

        # 2. Login via application/x-www-form-urlencoded (exact Retrofit AuthApi format)
        url_login = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/auth/login"
        form_data = urllib.parse.urlencode({"username": "admin", "password": "testpasscode123"}).encode()
        req_login = urllib.request.Request(
            url_login,
            data=form_data,
            headers={"Content-Type": "application/x-www-form-urlencoded"},
            method="POST"
        )
        with urllib.request.urlopen(req_login) as res:
            self.assertEqual(res.status, 200)
            token_resp = json.loads(res.read().decode())
            self.assertIn("access_token", token_resp)
            self.assertEqual(token_resp.get("token_type"), "bearer")

        # 3. Trigger Factory Reset
        url_reset = f"http://127.0.0.1:{TEST_HTTP_PORT}/api/v1/system/factory-reset"
        req_reset = urllib.request.Request(url_reset, data=b"{}", headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req_reset) as res:
            self.assertEqual(res.status, 200)
            reset_resp = json.loads(res.read().decode())
            self.assertTrue(reset_resp.get("success"))

if __name__ == "__main__":
    unittest.main()
