"""
Automated Unit & Integration Test for NetNest Lite Engine & Simulator
"""

import sys
import unittest
import socket
import struct
import json
import urllib.request
import threading
import time

from netnest_lite_sim import (
    parse_qname,
    make_sinkhole_response,
    is_domain_blocked,
    rules_by_id,
    devices_by_id,
    RestApiHandler,
    state_lock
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

if __name__ == "__main__":
    unittest.main()
