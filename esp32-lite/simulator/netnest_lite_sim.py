"""
NetNest Lite Appliance High-Fidelity Simulator
------------------------------------------------
Emulates the exact FreeRTOS dual-core ESP32 appliance in pure Python.
- UDP Port 53: Real-time DNS resolver, QNAME parser, 0.0.0.0 sinkhole generator,
               upstream relay to 1.1.1.1, and per-device client IP filtering.
- HTTP Port 8000: Micro REST API matching Android Retrofit contracts (DeviceDto, PolicyDto).
"""

import sys
import time
import socket
import struct
import threading
from http.server import HTTPServer, BaseHTTPRequestHandler
import json

DNS_PORT = 53
HTTP_PORT = 8000
UPSTREAM_DNS = "1.1.1.1"

# Shared in-memory state
state_lock = threading.Lock()

# Initial pre-seeded devices
devices_by_id = {
    1: {
        "id": 1,
        "name": "Rahim's Phone (Galaxy A14)",
        "custom_name": "Rahim's Phone",
        "brand": "Samsung",
        "model": "Galaxy A14",
        "device_category": "phone",
        "confidence_score": 0.95,
        "ip_address": "192.168.0.105",
        "network_identifier": "192.168.0.105",
        "profile_id": 1,
        "override_policy_id": None,
        "enabled": True,  # Protected child
        "last_seen": "2026-11-15T12:00:00Z",
        "is_online": True,
        "presence_updated_at": "2026-11-15T12:00:00Z",
        "created_at": "2026-11-15T10:00:00Z",
        "updated_at": "2026-11-15T12:00:00Z"
    },
    2: {
        "id": 2,
        "name": "Father's Laptop",
        "custom_name": "Father's Laptop",
        "brand": "Dell",
        "model": "XPS 15",
        "device_category": "computer",
        "confidence_score": 0.90,
        "ip_address": "192.168.0.102",
        "network_identifier": "192.168.0.102",
        "profile_id": None,
        "override_policy_id": None,
        "enabled": False,  # Parent bypass
        "last_seen": "2026-11-15T12:05:00Z",
        "is_online": True,
        "presence_updated_at": "2026-11-15T12:05:00Z",
        "created_at": "2026-11-15T10:00:00Z",
        "updated_at": "2026-11-15T12:05:00Z"
    }
}
next_device_id = 3

# Blocked domain rules (id -> rule)
rules_by_id = {
    1: {"id": 1, "policy_id": 1, "type": "DOMAIN", "target": "tiktok.com", "action": "BLOCK", "enabled": True},
    2: {"id": 2, "policy_id": 1, "type": "DOMAIN", "target": "tiktokv.com", "action": "BLOCK", "enabled": True},
    3: {"id": 3, "policy_id": 1, "type": "DOMAIN", "target": "musical.ly", "action": "BLOCK", "enabled": True},
    4: {"id": 4, "policy_id": 1, "type": "DOMAIN", "target": "roblox.com", "action": "BLOCK", "enabled": True}
}
next_rule_id = 5

telemetry = {
    "total_queries": 0,
    "blocked_queries": 0,
    "start_time": time.time()
}

def is_domain_blocked(domain: str) -> bool:
    domain = domain.lower().strip()
    with state_lock:
        for r in rules_by_id.values():
            if not r["enabled"]:
                continue
            rule = r["target"].lower().strip()
            if domain == rule or domain.endswith("." + rule):
                return True
    return False

def parse_qname(data: bytes, offset: int = 12) -> tuple[str, int]:
    labels = []
    idx = offset
    while idx < len(data):
        length = data[idx]
        if length == 0:
            idx += 1
            break
        if (length & 0xC0) == 0xC0:
            idx += 2
            break
        idx += 1
        labels.append(data[idx:idx + length].decode("ascii", errors="ignore"))
        idx += length
    return ".".join(labels).lower(), idx

def make_sinkhole_response(query_data: bytes) -> bytes:
    if len(query_data) < 12:
        return b""
    q_id = query_data[:2]
    flags = b"\x81\x80"  # QR=1, RD=1, RA=1, No error
    counts = b"\x00\x01\x00\x01\x00\x00\x00\x00"  # QD=1, AN=1, NS=0, AR=0

    domain, end_of_qname = parse_qname(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]

    ans_ptr = b"\xc0\x0c"
    ans_type = b"\x00\x01"  # A Record
    ans_class = b"\x00\x01"  # IN
    ans_ttl = struct.pack(">I", 300)
    ans_len = b"\x00\x04"
    ans_ip = socket.inet_aton("0.0.0.0")

    return q_id + flags + counts + question_sec + ans_ptr + ans_type + ans_class + ans_ttl + ans_len + ans_ip

def dns_worker():
    """Runs UDP Port 53 DNS listener emulating Core 0 of ESP32."""
    global next_device_id
    try:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.bind(("0.0.0.0", DNS_PORT))
        print(f"[DNS Engine] Listening on UDP port {DNS_PORT} (Real-time Core 0)")
    except PermissionError:
        print(f"[DNS Engine] Port {DNS_PORT} requires Admin. Falling back to port 5354 for user test.")
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.bind(("0.0.0.0", 5354))

    upstream_sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    upstream_sock.settimeout(1.0)

    while True:
        try:
            data, client_addr = sock.recvfrom(2048)
            client_ip, client_port = client_addr

            with state_lock:
                telemetry["total_queries"] += 1
                # Find device by IP
                matched_dev = None
                for d in devices_by_id.values():
                    if d["ip_address"] == client_ip:
                        matched_dev = d
                        d["last_seen"] = time.strftime("%Y-%m-%dT%H:%M:%SZ")
                        break

                if not matched_dev:
                    # Auto-register new device with default BYPASS (protection = False)
                    matched_dev = {
                        "id": next_device_id,
                        "name": f"Device {client_ip}",
                        "custom_name": None,
                        "brand": "Generic",
                        "model": "Client",
                        "device_category": "generic",
                        "confidence_score": 0.5,
                        "ip_address": client_ip,
                        "network_identifier": client_ip,
                        "profile_id": None,
                        "override_policy_id": None,
                        "enabled": False,  # Default: Guest / Unprotected
                        "last_seen": time.strftime("%Y-%m-%dT%H:%M:%SZ"),
                        "is_online": True,
                        "presence_updated_at": time.strftime("%Y-%m-%dT%H:%M:%SZ"),
                        "created_at": time.strftime("%Y-%m-%dT%H:%M:%SZ"),
                        "updated_at": time.strftime("%Y-%m-%dT%H:%M:%SZ")
                    }
                    devices_by_id[next_device_id] = matched_dev
                    next_device_id += 1

                is_protected = matched_dev["enabled"]

            # 1. Unprotected / Guest / Parent ➔ Transparent Upstream Relay
            if not is_protected:
                try:
                    upstream_sock.sendto(data, (UPSTREAM_DNS, 53))
                    resp, _ = upstream_sock.recvfrom(2048)
                    sock.sendto(resp, client_addr)
                except Exception:
                    pass
                continue

            # 2. Protected Child Device ➔ Check Domain Blocklist
            domain, _ = parse_qname(data, 12)
            if is_domain_blocked(domain):
                sinkhole_packet = make_sinkhole_response(data)
                sock.sendto(sinkhole_packet, client_addr)
                with state_lock:
                    telemetry["blocked_queries"] += 1
                print(f"[BLOCKED] Child ({client_ip}) -> Domain: {domain}")
            else:
                try:
                    upstream_sock.sendto(data, (UPSTREAM_DNS, 53))
                    resp, _ = upstream_sock.recvfrom(2048)
                    sock.sendto(resp, client_addr)
                except Exception:
                    pass

        except Exception:
            time.sleep(0.01)

class RestApiHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        pass

    def _send_json(self, status: int, data):
        body = json.dumps(data).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self._send_json(200, {"status": "ok"})

    def do_GET(self):
        if self.path == "/api/v1/health":
            uptime = int(time.time() - telemetry["start_time"])
            self._send_json(200, {
                "status": "healthy",
                "dns_engine": "active",
                "dns_port": DNS_PORT,
                "uptime_seconds": uptime,
                "free_heap_bytes": 262144
            })
        elif self.path == "/api/v1/system/info":
            self._send_json(200, {
                "name": "NetNest Lite",
                "model": "NetNest Lite (ESP32)",
                "hardware": "ESP32-WROOM-32",
                "firmware_version": "1.0.0",
                "flavor": "esp32",
                "local_ip": "127.0.0.1",
                "dns_port": DNS_PORT,
                "features": {
                    "per_device_toggle": True,
                    "custom_domain_blacklist": True,
                    "bedtime_schedules": True,
                    "adguard_engine": False,
                    "deep_activity_history": False
                }
            })
        elif self.path.startswith("/api/v1/devices"):
            with state_lock:
                dev_list = list(devices_by_id.values())
            self._send_json(200, dev_list)  # Standard List<DeviceDto>
        elif self.path.startswith("/api/v1/policies"):
            with state_lock:
                rule_list = list(rules_by_id.values())
                policy = {
                    "id": 1,
                    "name": "NetNest Lite Protection Policy",
                    "safe_search_enabled": False,
                    "safe_browsing_enabled": True,
                    "parental_control_enabled": True,
                    "enabled": True,
                    "rules": rule_list,
                    "created_at": "2026-11-15T10:00:00Z",
                    "updated_at": "2026-11-15T12:00:00Z"
                }
            self._send_json(200, [policy])  # Standard List<PolicyDto>
        elif self.path == "/api/v1/activity/stats":
            with state_lock:
                total = telemetry["total_queries"]
                blocked = telemetry["blocked_queries"]
                dev_count = len(devices_by_id)
                prot_count = sum(1 for d in devices_by_id.values() if d["enabled"])
            self._send_json(200, {
                "queries_today": total,
                "blocked_today": blocked,
                "total_devices": dev_count,
                "protected_devices": prot_count
            })
        else:
            self._send_json(404, {"detail": "Endpoint not found"})

    def do_PUT(self):
        length = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(length) if length > 0 else b"{}"
        try:
            payload = json.loads(body.decode("utf-8"))
        except Exception:
            payload = {}

        if self.path.startswith("/api/v1/devices/"):
            parts = self.path.split("/")
            dev_id_str = parts[4]
            with state_lock:
                dev = None
                # Support by int ID or by IP
                if dev_id_str.isdigit() and int(dev_id_str) in devices_by_id:
                    dev = devices_by_id[int(dev_id_str)]
                else:
                    for d in devices_by_id.values():
                        if d["ip_address"] == dev_id_str:
                            dev = d
                            break

                if dev:
                    if "enabled" in payload:
                        dev["enabled"] = payload["enabled"]
                    if "protection_enabled" in payload:
                        dev["enabled"] = payload["protection_enabled"]
                    if "custom_name" in payload and payload["custom_name"]:
                        dev["custom_name"] = payload["custom_name"]
                        dev["name"] = payload["custom_name"]
                    dev["updated_at"] = time.strftime("%Y-%m-%dT%H:%M:%SZ")
                    self._send_json(200, dev)  # Returns updated DeviceDto
                    return

            self._send_json(404, {"detail": "Device not found"})
        else:
            self._send_json(404, {"detail": "Endpoint not found"})

    def do_POST(self):
        global next_rule_id
        length = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(length) if length > 0 else b"{}"
        try:
            payload = json.loads(body.decode("utf-8"))
        except Exception:
            payload = {}

        if "/rules" in self.path:
            # POST /api/v1/policies/{policy_id}/rules (RuleCreateDto)
            target = payload.get("target") or payload.get("domain", "")
            target = target.strip().lower()
            if target:
                with state_lock:
                    new_rule = {
                        "id": next_rule_id,
                        "policy_id": 1,
                        "type": payload.get("type", "DOMAIN"),
                        "target": target,
                        "action": payload.get("action", "BLOCK"),
                        "enabled": payload.get("enabled", True),
                        "created_at": time.strftime("%Y-%m-%dT%H:%M:%SZ")
                    }
                    rules_by_id[next_rule_id] = new_rule
                    next_rule_id += 1
                self._send_json(201, new_rule)  # PolicyRuleDto
            else:
                self._send_json(400, {"detail": "Target domain required"})
        elif self.path == "/api/v1/policies":
            # Simple domain add
            domain = (payload.get("domain") or payload.get("target", "")).strip().lower()
            if domain:
                with state_lock:
                    new_rule = {
                        "id": next_rule_id,
                        "policy_id": 1,
                        "type": "DOMAIN",
                        "target": domain,
                        "action": "BLOCK",
                        "enabled": True,
                        "created_at": time.strftime("%Y-%m-%dT%H:%M:%SZ")
                    }
                    rules_by_id[next_rule_id] = new_rule
                    next_rule_id += 1
                self._send_json(201, {"status": "added", "domain": domain})
            else:
                self._send_json(400, {"detail": "Invalid domain"})
        else:
            self._send_json(404, {"detail": "Endpoint not found"})

    def do_DELETE(self):
        if "/rules/" in self.path:
            # DELETE /api/v1/policies/rules/{rule_id}
            rule_id_str = self.path.split("/")[-1]
            if rule_id_str.isdigit():
                rule_id = int(rule_id_str)
                with state_lock:
                    if rule_id in rules_by_id:
                        del rules_by_id[rule_id]
                        self._send_json(200, {"status": "deleted", "rule_id": rule_id})
                        return
            self._send_json(404, {"detail": "Rule not found"})
        elif self.path.startswith("/api/v1/policies/"):
            domain = self.path.split("/")[-1].strip().lower()
            with state_lock:
                to_delete = None
                for rid, r in rules_by_id.items():
                    if r["target"] == domain:
                        to_delete = rid
                        break
                if to_delete:
                    del rules_by_id[to_delete]
                    self._send_json(200, {"status": "removed", "domain": domain})
                    return
            self._send_json(404, {"detail": "Domain not found"})
        else:
            self._send_json(404, {"detail": "Endpoint not found"})

def run_simulator():
    dns_thread = threading.Thread(target=dns_worker, daemon=True)
    dns_thread.start()

    http_server = HTTPServer(("0.0.0.0", HTTP_PORT), RestApiHandler)
    print(f"[REST Server] Listening on http://0.0.0.0:{HTTP_PORT} (Running on Core 1)")
    print("=============================================================")
    print("  NetNest Lite High-Fidelity Simulator Ready for Android     ")
    print("=============================================================")
    try:
        http_server.serve_forever()
    except KeyboardInterrupt:
        print("\nSimulator stopped.")

if __name__ == "__main__":
    run_simulator()
