"""
NetNest Lite Appliance Production-Grade Simulator
-------------------------------------------------
Emulates the exact FreeRTOS dual-core ESP32 appliance in pure Python.
- UDP Port 53: Real-time DNS resolver, QNAME parser, 0.0.0.0 sinkhole generator,
               upstream relay to 1.1.1.1, per-device client IP filtering,
               and dynamic live activity logging.
- HTTP Port 8000: Micro REST API matching 100% of Android Clean Architecture contracts:
               AuthApi, SystemApi, DeviceApi, ProfileApi, PolicyApi, ScheduleApi, ActivityApi.
"""

import sys
import time
import socket
import struct
import threading
from datetime import datetime, timezone
from http.server import HTTPServer, BaseHTTPRequestHandler
import json

DNS_PORT = 53
HTTP_PORT = 8000
UPSTREAM_DNS = "1.1.1.1"

state_lock = threading.Lock()

# ---------------------------------------------------------------------------
# State Store
# ---------------------------------------------------------------------------
filtering_global_enabled = True
filtering_paused_until = None

# Initial Devices
devices_by_id = {
    1: {
        "id": 1,
        "name": "Rahim's Phone (Galaxy A14)",
        "custom_name": "Rahim's Phone",
        "brand": "Samsung",
        "model": "Galaxy A14",
        "device_category": "smartphone",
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
        "device_category": "laptop",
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

# Profiles
profiles_by_id = {
    1: {
        "id": 1,
        "name": "Kids Profile",
        "description": "Protected Child Profile for Rahim",
        "enabled": True,
        "policy_id": 1,
        "created_at": "2026-11-15T10:00:00Z",
        "updated_at": "2026-11-15T10:00:00Z"
    }
}
next_profile_id = 2

# Blocked domain rules
rules_by_id = {
    1: {"id": 1, "policy_id": 1, "type": "DOMAIN", "target": "tiktok.com", "action": "BLOCK", "enabled": True},
    2: {"id": 2, "policy_id": 1, "type": "DOMAIN", "target": "tiktokv.com", "action": "BLOCK", "enabled": True},
    3: {"id": 3, "policy_id": 1, "type": "DOMAIN", "target": "musical.ly", "action": "BLOCK", "enabled": True},
    4: {"id": 4, "policy_id": 1, "type": "DOMAIN", "target": "roblox.com", "action": "BLOCK", "enabled": True}
}
next_rule_id = 5

# Schedules
schedules_by_id = {}
next_schedule_id = 1

# Live Activity Log (Ring buffer of last 200 events)
activity_events = []
next_event_id = 1

telemetry = {
    "total_queries": 0,
    "blocked_queries": 0,
    "allowed_queries": 0,
    "start_time": time.time()
}

def get_current_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

def log_activity_event(client_ip: str, domain: str, action: str, category: str = "General", matched_rule: str = None):
    global next_event_id
    with state_lock:
        now_str = get_current_iso()
        # Find device if known
        dev_id = None
        for d in devices_by_id.values():
            if d.get("ip_address") == client_ip:
                dev_id = d["id"]
                d["last_seen"] = now_str
                d["is_online"] = True
                break
        
        # Auto-register new client IP if unseen
        if dev_id is None and client_ip not in ("127.0.0.1", "0.0.0.0"):
            global next_device_id
            dev_id = next_device_id
            devices_by_id[dev_id] = {
                "id": dev_id,
                "name": f"Device ({client_ip})",
                "custom_name": f"Device ({client_ip})",
                "brand": "Generic",
                "model": "Network Client",
                "device_category": "phone" if "phone" in client_ip else "generic",
                "confidence_score": 0.80,
                "ip_address": client_ip,
                "network_identifier": client_ip,
                "profile_id": None,
                "override_policy_id": None,
                "enabled": True,  # Protect new devices by default
                "last_seen": now_str,
                "is_online": True,
                "presence_updated_at": now_str,
                "created_at": now_str,
                "updated_at": now_str
            }
            next_device_id += 1

        event = {
            "id": next_event_id,
            "timestamp": now_str,
            "device_id": dev_id,
            "client_ip": client_ip,
            "domain": domain,
            "action": action,
            "category": category,
            "rule_source": "Lite DNS Engine" if action == "BLOCK" else None,
            "matched_rule": matched_rule
        }
        next_event_id += 1
        activity_events.append(event)
        if len(activity_events) > 200:
            activity_events.pop(0)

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

# ---------------------------------------------------------------------------
# DNS Engine (Port 53 UDP)
# ---------------------------------------------------------------------------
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
    flags = b"\x81\x80"
    counts = b"\x00\x01\x00\x01\x00\x00\x00\x00"

    domain, end_of_qname = parse_qname(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]

    ans_ptr = b"\xc0\x0c"
    ans_type = b"\x00\x01"
    ans_class = b"\x00\x01"
    ans_ttl = struct.pack(">I", 300)
    ans_len = b"\x00\x04"
    ans_ip = socket.inet_aton("0.0.0.0")

    return q_id + flags + counts + question_sec + ans_ptr + ans_type + ans_class + ans_ttl + ans_len + ans_ip

def forward_to_upstream(query_data: bytes) -> bytes:
    try:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.settimeout(1.5)
        sock.sendto(query_data, (UPSTREAM_DNS, 53))
        response, _ = sock.recvfrom(2048)
        sock.close()
        return response
    except Exception:
        return b""

def dns_worker():
    server_sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        server_sock.bind(("0.0.0.0", DNS_PORT))
    except Exception as e:
        print(f"[DNS Engine ERROR] Failed to bind 0.0.0.0:{DNS_PORT}: {e}")
        return

    print(f"[DNS Engine] Active & listening on 0.0.0.0:{DNS_PORT}")

    while True:
        try:
            data, client_addr = server_sock.recvfrom(2048)
            if len(data) < 12:
                continue

            client_ip = client_addr[0]
            with state_lock:
                telemetry["total_queries"] += 1

            # Check device protection status
            is_protected = True
            with state_lock:
                for dev in devices_by_id.values():
                    if dev.get("ip_address") == client_ip:
                        is_protected = dev.get("enabled", False)
                        break

            # If device is NOT protected, bypass to upstream immediately
            if not is_protected:
                ans = forward_to_upstream(data)
                if ans:
                    server_sock.sendto(ans, client_addr)
                with state_lock:
                    telemetry["allowed_queries"] += 1
                domain, _ = parse_qname(data, 12)
                log_activity_event(client_ip, domain, "ALLOW", "Bypass")
                continue

            # Protected child: parse domain
            domain, _ = parse_qname(data, 12)
            if is_domain_blocked(domain):
                # Sinkhole block
                resp = make_sinkhole_response(data)
                server_sock.sendto(resp, client_addr)
                with state_lock:
                    telemetry["blocked_queries"] += 1
                log_activity_event(client_ip, domain, "BLOCK", "Parental Policy", domain)
            else:
                # Allowed
                ans = forward_to_upstream(data)
                if ans:
                    server_sock.sendto(ans, client_addr)
                with state_lock:
                    telemetry["allowed_queries"] += 1
                log_activity_event(client_ip, domain, "ALLOW", "General")

        except Exception as ex:
            pass

# ---------------------------------------------------------------------------
# REST API (Port 8000 HTTP)
# ---------------------------------------------------------------------------
class LiteRestHandler(BaseHTTPRequestHandler):
    def _send_json(self, status: int, data: any):
        resp_bytes = json.dumps(data).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(resp_bytes)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
        self.end_headers()
        self.wfile.write(resp_bytes)

    def do_OPTIONS(self):
        self.send_response(200)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
        self.end_headers()

    def do_GET(self):
        url_path = self.path.split("?")[0]

        # 1. Health
        if url_path == "/api/v1/health":
            uptime = int(time.time() - telemetry["start_time"])
            self._send_json(200, {
                "status": "healthy",
                "uptime_seconds": uptime,
                "dns_engine": "active",
                "free_heap_bytes": 184320
            })

        # 2. AuthApi
        elif url_path == "/api/v1/auth/status":
            self._send_json(200, {"is_initialized": True})

        elif url_path == "/api/v1/auth/me":
            self._send_json(200, {"id": 1, "username": "admin"})

        # 3. SystemApi
        elif url_path == "/api/v1/system/info":
            with state_lock:
                self._send_json(200, {
                    "name": "NetNest Lite",
                    "box_name": "NetNest Lite",
                    "box_model": "ESP32-WROOM-32",
                    "firmware_version": "1.0.0",
                    "lan_ip": get_local_ip(),
                    "dns_port": 53,
                    "dns_engine_version": "NetNest-Lite-1.0",
                    "dns_latency_ms": 2,
                    "filtering_enabled": filtering_global_enabled,
                    "filtering_paused_until": filtering_paused_until,
                    "last_activity_sync_at": get_current_iso(),
                    "flavor": "esp32",
                    "features": {
                        "per_device_toggle": True,
                        "custom_domain_blacklist": True,
                        "bedtime_schedules": True,
                        "adguard_engine": False,
                        "deep_activity_history": False
                    }
                })

        elif url_path == "/api/v1/system/filtering":
            with state_lock:
                self._send_json(200, {
                    "filtering_enabled": filtering_global_enabled,
                    "paused_until": filtering_paused_until
                })

        # 4. DeviceApi
        elif url_path == "/api/v1/devices":
            with state_lock:
                self._send_json(200, list(devices_by_id.values()))

        elif url_path.startswith("/api/v1/devices/"):
            parts = url_path.split("/")
            dev_id = int(parts[4]) if len(parts) > 4 and parts[4].isdigit() else -1
            with state_lock:
                dev = devices_by_id.get(dev_id)
                if dev:
                    self._send_json(200, dev)
                else:
                    self._send_json(404, {"error": "Device not found"})

        # 5. ProfileApi
        elif url_path == "/api/v1/profiles":
            with state_lock:
                self._send_json(200, list(profiles_by_id.values()))

        elif url_path.startswith("/api/v1/profiles/"):
            parts = url_path.split("/")
            prof_id = int(parts[4]) if len(parts) > 4 and parts[4].isdigit() else -1
            with state_lock:
                prof = profiles_by_id.get(prof_id)
                if prof:
                    self._send_json(200, prof)
                else:
                    self._send_json(404, {"error": "Profile not found"})

        # 6. PolicyApi
        elif url_path == "/api/v1/policies":
            with state_lock:
                rule_list = list(rules_by_id.values())
                self._send_json(200, [{
                    "id": 1,
                    "name": "Default Parental Policy",
                    "safe_search_enabled": True,
                    "safe_browsing_enabled": True,
                    "parental_control_enabled": True,
                    "enabled": True,
                    "rules": rule_list,
                    "created_at": "2026-11-15T10:00:00Z",
                    "updated_at": "2026-11-15T12:00:00Z"
                }])

        # 7. ScheduleApi
        elif url_path == "/api/v1/schedules":
            with state_lock:
                self._send_json(200, list(schedules_by_id.values()))

        # 8. ActivityApi
        elif url_path == "/api/v1/activity":
            with state_lock:
                # Return newest first
                self._send_json(200, list(reversed(activity_events)))

        elif url_path == "/api/v1/activity/summary":
            with state_lock:
                total = telemetry["total_queries"]
                blocked = telemetry["blocked_queries"]
                allowed = telemetry["allowed_queries"]
                self._send_json(200, {
                    "total_queries": total,
                    "blocked_queries": blocked,
                    "allowed_queries": allowed,
                    "blocked_by_category": {
                        "Social Media": blocked,
                        "Adult Content": 0,
                        "Malware": 0
                    }
                })

        elif url_path == "/api/v1/activity/timeseries":
            with state_lock:
                total = telemetry["total_queries"]
                blocked = telemetry["blocked_queries"]
                allowed = telemetry["allowed_queries"]
                self._send_json(200, {
                    "range": "24h",
                    "bucket": "1h",
                    "tz": "UTC",
                    "generated_at": get_current_iso(),
                    "totals": {
                        "total": total,
                        "blocked": blocked,
                        "allowed": allowed
                    },
                    "buckets": []
                })

        else:
            self._send_json(404, {"error": "Endpoint not found", "path": self.path})

    def do_POST(self):
        url_path = self.path.split("?")[0]
        content_len = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(content_len).decode("utf-8") if content_len > 0 else ""
        payload = {}
        try:
            if body:
                payload = json.loads(body)
        except Exception:
            pass

        # Auth
        if url_path in ("/api/v1/auth/login", "/api/v1/auth/setup"):
            self._send_json(200, {
                "access_token": "netnest_lite_session_token",
                "token_type": "bearer"
            })

        elif url_path == "/api/v1/auth/logout":
            self.send_response(200)
            self.end_headers()

        # Filtering Pause / Resume
        elif url_path == "/api/v1/system/filtering/pause":
            global filtering_global_enabled, filtering_paused_until
            with state_lock:
                filtering_global_enabled = False
                mins = payload.get("duration_minutes", 15)
                filtering_paused_until = f"+{mins}m"
                self._send_json(200, {"filtering_enabled": False, "paused_until": filtering_paused_until})

        elif url_path == "/api/v1/system/filtering/resume":
            with state_lock:
                filtering_global_enabled = True
                filtering_paused_until = None
                self._send_json(200, {"filtering_enabled": True, "paused_until": None})

        # Add Rule: POST /api/v1/policies/{id}/rules
        elif "/rules" in url_path:
            target = payload.get("target") or payload.get("domain", "")
            action = payload.get("action", "BLOCK")
            rule_type = payload.get("type", "DOMAIN")
            global next_rule_id
            with state_lock:
                new_rule = {
                    "id": next_rule_id,
                    "policy_id": 1,
                    "type": rule_type,
                    "target": target.strip().lower(),
                    "action": action,
                    "enabled": True,
                    "created_at": get_current_iso()
                }
                rules_by_id[next_rule_id] = new_rule
                next_rule_id += 1
                self._send_json(201, new_rule)

        # Create Profile
        elif url_path == "/api/v1/profiles":
            global next_profile_id
            with state_lock:
                new_profile = {
                    "id": next_profile_id,
                    "name": payload.get("name", "New Profile"),
                    "description": payload.get("description", ""),
                    "enabled": payload.get("enabled", True),
                    "policy_id": payload.get("policy_id", 1),
                    "created_at": get_current_iso(),
                    "updated_at": get_current_iso()
                }
                profiles_by_id[next_profile_id] = new_profile
                next_profile_id += 1
                self._send_json(201, new_profile)

        # Create Schedule
        elif url_path == "/api/v1/schedules":
            global next_schedule_id
            with state_lock:
                new_sched = {
                    "id": next_schedule_id,
                    "name": payload.get("name", "Bedtime"),
                    "policy_id": payload.get("policy_id", 1),
                    "days": payload.get("days", "MON,TUE,WED,THU,FRI,SAT,SUN"),
                    "start_time": payload.get("start_time", "22:00"),
                    "end_time": payload.get("end_time", "06:00"),
                    "timezone": payload.get("timezone", "Asia/Dhaka"),
                    "enabled": payload.get("enabled", True),
                    "paused_until": None,
                    "created_at": get_current_iso(),
                    "updated_at": get_current_iso()
                }
                schedules_by_id[next_schedule_id] = new_sched
                next_schedule_id += 1
                self._send_json(201, new_sched)

        else:
            self._send_json(404, {"error": "Endpoint not found"})

    def do_PUT(self):
        url_path = self.path.split("?")[0]
        content_len = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(content_len).decode("utf-8") if content_len > 0 else ""
        payload = {}
        try:
            if body:
                payload = json.loads(body)
        except Exception:
            pass

        # Update Device: PUT /api/v1/devices/{id}
        if url_path.startswith("/api/v1/devices/"):
            parts = url_path.split("/")
            dev_id = int(parts[4]) if len(parts) > 4 and parts[4].isdigit() else -1
            with state_lock:
                dev = devices_by_id.get(dev_id)
                if not dev:
                    self._send_json(404, {"error": "Device not found"})
                    return

                if "enabled" in payload:
                    dev["enabled"] = bool(payload["enabled"])
                if "name" in payload and payload["name"]:
                    dev["name"] = payload["name"]
                if "custom_name" in payload and payload["custom_name"]:
                    dev["custom_name"] = payload["custom_name"]
                if "profile_id" in payload:
                    dev["profile_id"] = payload["profile_id"]
                dev["updated_at"] = get_current_iso()
                self._send_json(200, dev)

        # Update Filtering: PUT /api/v1/system/filtering
        elif url_path == "/api/v1/system/filtering":
            global filtering_global_enabled
            with state_lock:
                if "enabled" in payload:
                    filtering_global_enabled = bool(payload["enabled"])
                self._send_json(200, {
                    "filtering_enabled": filtering_global_enabled,
                    "paused_until": filtering_paused_until
                })

        # Update Profile: PUT /api/v1/profiles/{id}
        elif url_path.startswith("/api/v1/profiles/"):
            parts = url_path.split("/")
            prof_id = int(parts[4]) if len(parts) > 4 and parts[4].isdigit() else -1
            with state_lock:
                prof = profiles_by_id.get(prof_id)
                if not prof:
                    self._send_json(404, {"error": "Profile not found"})
                    return
                for k in ("name", "description", "enabled", "policy_id"):
                    if k in payload:
                        prof[k] = payload[k]
                prof["updated_at"] = get_current_iso()
                self._send_json(200, prof)

        else:
            self._send_json(404, {"error": "Endpoint not found"})

    def do_DELETE(self):
        url_path = self.path.split("?")[0]
        # DELETE /api/v1/policies/rules/{rule_id}
        if "/rules/" in url_path or url_path.startswith("/api/v1/policies/rules/"):
            rule_id_str = url_path.split("/")[-1]
            if rule_id_str.isdigit():
                rule_id = int(rule_id_str)
                with state_lock:
                    if rule_id in rules_by_id:
                        del rules_by_id[rule_id]
                        self._send_json(200, {"status": "success", "deleted_rule_id": rule_id})
                        return
            self._send_json(404, {"error": "Rule not found"})

        # DELETE /api/v1/devices/{id}
        elif url_path.startswith("/api/v1/devices/"):
            dev_id_str = url_path.split("/")[-1]
            if dev_id_str.isdigit():
                dev_id = int(dev_id_str)
                with state_lock:
                    if dev_id in devices_by_id:
                        del devices_by_id[dev_id]
                        self.send_response(204)
                        self.end_headers()
                        return
            self._send_json(404, {"error": "Device not found"})

        # DELETE /api/v1/profiles/{id}
        elif url_path.startswith("/api/v1/profiles/"):
            prof_id_str = url_path.split("/")[-1]
            if prof_id_str.isdigit():
                prof_id = int(prof_id_str)
                with state_lock:
                    if prof_id in profiles_by_id:
                        del profiles_by_id[prof_id]
                        self.send_response(204)
                        self.end_headers()
                        return
            self._send_json(404, {"error": "Profile not found"})

        # DELETE /api/v1/activity
        elif url_path == "/api/v1/activity":
            with state_lock:
                cnt = len(activity_events)
                activity_events.clear()
                self._send_json(200, {"status": "success", "deleted_count": cnt})

        else:
            self._send_json(404, {"error": "Endpoint not found"})

    def log_message(self, format, *args):
        # Concise logging for production simulator
        sys.stderr.write(f"[REST API] {self.command} {self.path} - {args[1] if len(args) > 1 else ''}\n")

RestApiHandler = LiteRestHandler

def get_local_ip() -> str:
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
    except Exception:
        ip = "127.0.0.1"
    finally:
        s.close()
    return ip

def start_mdns_beacon(local_ip: str):
    try:
        from zeroconf import Zeroconf, ServiceInfo
        desc = {
            'name': 'NetNest Lite',
            'model': 'NetNest Lite (ESP32)',
            'flavor': 'esp32',
            'api': '/api/v1',
            'fw': '1.0.0'
        }
        info = ServiceInfo(
            '_netnest._tcp.local.',
            'NetNest Lite._netnest._tcp.local.',
            addresses=[socket.inet_aton(local_ip)],
            port=HTTP_PORT,
            properties=desc,
            server='netnest-lite.local.'
        )
        zc = Zeroconf()
        zc.register_service(info)
        print(f"  mDNS Beacon:     _netnest._tcp.local on {local_ip}:{HTTP_PORT} (AUTO-DISCOVERY READY)")
        return zc, info
    except Exception as e:
        print(f"  [WARN] mDNS beacon failed: {e}")
        return None, None

def http_worker():
    server = HTTPServer(("0.0.0.0", HTTP_PORT), LiteRestHandler)
    print(f"[REST Server] Active & listening on http://0.0.0.0:{HTTP_PORT}/api/v1/")
    server.serve_forever()

if __name__ == "__main__":
    local_ip = get_local_ip()
    print("=" * 60)
    print("       NetNest Lite Production-Grade Appliance Simulator       ")
    print("=" * 60)
    print(f"  DNS UDP Engine:  0.0.0.0:{DNS_PORT} (Upstream: {UPSTREAM_DNS})")
    print(f"  HTTP REST API:   http://0.0.0.0:{HTTP_PORT}/api/v1/")
    zc, zc_info = start_mdns_beacon(local_ip)
    print("=" * 60)

    t_dns = threading.Thread(target=dns_worker, daemon=True)
    t_dns.start()

    try:
        http_worker()
    finally:
        if zc and zc_info:
            zc.unregister_service(zc_info)
            zc.close()
