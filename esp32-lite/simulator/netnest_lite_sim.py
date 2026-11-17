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
import subprocess
import re
import threading
from datetime import datetime, timezone
from http.server import HTTPServer, BaseHTTPRequestHandler
import json
import os
import urllib.parse

DNS_PORT = 53
HTTP_PORT = 8000
UPSTREAM_DNS = "1.1.1.1"
UPSTREAM_DNS_PRIMARY = "1.1.1.1"
UPSTREAM_DNS_SECONDARY = "8.8.8.8"

DNS_TYPE_A = 1
DNS_TYPE_AAAA = 28
DNS_TYPE_SVCB = 64
DNS_TYPE_HTTPS = 65

CANARY_DOMAINS = [
    "use-application-dns.net",   # Firefox DoH canary
    "mask.icloud.com",           # Apple Private Relay canary
    "mask-h2.icloud.com",        # Apple Private Relay HTTP/2 canary
]

SAFESEARCH_MAPPINGS = [
    ("google.com", "216.239.38.120", "2001:4860:4806::78"),
    ("bing.com", "204.79.197.220", "2620:1ec:c11::200"),
    ("duckduckgo.com", "52.142.124.215", None),
    ("youtube.com", "216.239.38.119", "2001:4860:4806::77"),
]

state_lock = threading.Lock()

SIM_AUTH_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "sim_auth.json")

def load_sim_auth():
    if os.path.exists(SIM_AUTH_FILE):
        try:
            with open(SIM_AUTH_FILE, "r") as f:
                data = json.load(f)
                return data.get("is_initialized", False), data.get("passcode")
        except Exception:
            pass
    return False, None

def save_sim_auth(is_init: bool, passcode: str | None):
    try:
        with open(SIM_AUTH_FILE, "w") as f:
            json.dump({"is_initialized": is_init, "passcode": passcode}, f)
    except Exception as e:
        print(f"[AUTH] Save error: {e}")

is_box_initialized, admin_passcode = load_sim_auth()
active_session_token = None

def get_current_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

# ---------------------------------------------------------------------------
# State Store & Real Device Discovery
# ---------------------------------------------------------------------------
filtering_global_enabled = True
filtering_paused_until = None

# Comprehensive IEEE OUI dictionary for top consumer household electronics
# (Exact mirror of backend/app/services/device_discovery_service.py)
VENDOR_OUIS = {
    # Realtek & Intel (PCs, Laptops, Motherboards)
    "00:e0:4c": ("Realtek", "Desktop / Laptop PC", "computer"),
    "48:5d:60": ("Realtek", "Desktop / Laptop PC", "computer"),
    "54:04:a6": ("Realtek", "Desktop / Laptop PC", "computer"),
    "70:85:c2": ("Realtek", "Desktop / Laptop PC", "computer"),
    "9c:5c:8e": ("Realtek", "Desktop / Laptop PC", "computer"),
    "b8:85:84": ("Realtek", "Desktop / Laptop PC", "computer"),
    "00:1b:21": ("Intel", "Personal Computer", "computer"),
    "00:1e:67": ("Intel", "Personal Computer", "computer"),
    "00:21:6a": ("Intel", "Personal Computer", "computer"),
    "00:24:d7": ("Intel", "Personal Computer", "computer"),
    "34:13:e8": ("Intel", "Personal Computer", "computer"),
    "3c:fd:fe": ("Intel", "Personal Computer", "computer"),
    "58:91:cf": ("Intel", "Personal Computer", "computer"),
    "68:05:ca": ("Intel", "Personal Computer", "computer"),
    "7c:b0:c2": ("Intel", "Personal Computer", "computer"),
    "80:86:f2": ("Intel", "Personal Computer", "computer"),
    "a4:4c:c8": ("Intel", "Personal Computer", "computer"),
    "c8:5b:76": ("Intel", "Personal Computer", "computer"),

    # Google (Pixel phones, Nest, Chromecast, Home)
    "3c:5a:37": ("Google", "Google Pixel Phone", "smartphone"),
    "d8:3b:bf": ("Google", "Google Pixel Phone", "smartphone"),
    "f4:f5:e8": ("Google", "Google Home / Nest", "smart_speaker"),
    "54:60:09": ("Google", "Google Nest / Chromecast", "smart_speaker"),
    "ac:37:43": ("Google", "Google Nest Device", "smart_speaker"),
    "44:00:10": ("Google", "Google Pixel Device", "smartphone"),
    "e4:f0:42": ("Google", "Google Pixel / Nest", "smartphone"),
    "a4:77:33": ("Google", "Google Chromecast", "smart_tv"),
    "20:df:b9": ("Google", "Google Home", "smart_speaker"),
    "00:1a:11": ("Google", "Google Device", "smartphone"),

    # LG Electronics (OLED/webOS Smart TVs, Appliances)
    "4c:ba:d7": ("LG Electronics", "LG webOS Smart TV", "smart_tv"),
    "74:e6:b8": ("LG Electronics", "LG webOS Smart TV", "smart_tv"),
    "00:1f:6b": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "10:f9:6f": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "20:3d:b2": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "a8:23:fe": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "cc:2d:8c": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "e8:f2:e2": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "58:fd:b1": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "88:36:6c": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "ac:fd:ce": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "bc:f5:ac": ("LG Electronics", "LG Smart TV", "smart_tv"),

    # Apple (iPhone, iPad, Mac, Apple TV, Watch)
    "a4:c3:f0": ("Apple", "Apple iPhone / iPad", "smartphone"),
    "ac:bc:32": ("Apple", "Apple iPhone / iPad", "smartphone"),
    "f0:18:98": ("Apple", "Apple iPhone / iPad", "smartphone"),
    "3c:22:fb": ("Apple", "Apple iPhone / iPad", "smartphone"),
    "f8:ff:c2": ("Apple", "Apple iPhone / iPad", "smartphone"),
    "dc:a9:04": ("Apple", "Apple Device", "smartphone"),
    "80:4e:81": ("Apple", "Apple Device", "smartphone"),
    "bc:d0:74": ("Apple", "Apple Device", "smartphone"),
    "14:7d:da": ("Apple", "Apple Device", "smartphone"),
    "98:01:a7": ("Apple", "Apple Device", "smartphone"),

    # Samsung (Galaxy Phones, Tablets, Smart TVs)
    "d8:ec:5e": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "50:01:d9": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "00:12:47": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "34:14:5f": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "70:2c:1f": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "bc:72:b9": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "e4:7c:f9": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "84:25:19": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "9c:28:bf": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "00:07:ab": ("Samsung", "Samsung Smart TV", "smart_tv"),
    "18:83:bf": ("Samsung", "Samsung Smart TV", "smart_tv"),
    "24:4b:fe": ("Samsung", "Samsung Smart TV", "smart_tv"),

    # Xiaomi (Phones, Smart Home, Tablets)
    "3e:70:94": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "8e:de:f9": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "48:2c:a0": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "28:6c:07": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "78:11:dc": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "64:90:c1": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "50:8f:4c": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "ec:d0:9f": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "04:cf:8c": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "18:59:36": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),

    # Sony (PlayStation 5, PlayStation 4, Bravia TV)
    "00:04:1f": ("Sony", "Sony PlayStation / Device", "gaming_console"),
    "f8:46:1b": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "70:9e:29": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "fc:0f:e6": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "00:24:8d": ("Sony", "Sony Bravia Smart TV", "smart_tv"),

    # Microsoft (Xbox Series X/S, Surface)
    "00:15:5d": ("Microsoft", "Microsoft Virtual / PC", "computer"),
    "7c:1e:52": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "28:18:78": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "dc:b4:c4": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "60:45:bd": ("Microsoft", "Microsoft Surface PC", "computer"),

    # Nintendo (Switch)
    "00:1f:32": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "00:26:59": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "34:af:2c": ("Nintendo", "Nintendo Switch Console", "gaming_console"),

    # Networking infrastructure fallback markers (routers to prune)
    "80:9f:e4": ("Tenda", "Tenda Wi-Fi Router", "router"),
    "00:1a:2b": ("Cisco", "Network Switch / Appliance", "router"),
}

def sweep_subnet_arp(box_ip="192.168.0.147"):
    """Active non-blocking UDP sweep across /24 subnet (mirrors NetNest One)."""
    try:
        parts = box_ip.split(".")
        if len(parts) == 4:
            base = f"{parts[0]}.{parts[1]}.{parts[2]}."
            sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            sock.setblocking(False)
            try:
                for i in range(1, 255):
                    target = f"{base}{i}"
                    if target != box_ip:
                        try:
                            sock.sendto(b"\x00", (target, 9))
                        except Exception:
                            pass
            finally:
                sock.close()
            time.sleep(0.2)
    except Exception:
        pass

def classify_device(ip: str, mac: str):
    """
    Exact classification logic from NetNest One (device_discovery_service.py).
    Returns (effective_name, brand, model, category, confidence, is_infra).
    """
    last_octet = ip.split(".")[-1] if ip else ""
    is_gw = ip.endswith(".1")
    oui = mac[:8].lower() if len(mac) >= 8 else ""

    # Check for router/gateway infrastructure (Pruned in NetNest One)
    if is_gw or (oui in VENDOR_OUIS and VENDOR_OUIS[oui][2] == "router"):
        return ("Wi-Fi Router (Gateway)", "Router", "Gateway", "router", 0.70, True)

    # 1. Known Companion App Client: User's Google Pixel 9
    if ip == "192.168.0.129":
        return ("Google Pixel 9", "Google", "Pixel 9", "smartphone", 0.95, False)

    # 2. IEEE OUI Table Lookup
    if oui in VENDOR_OUIS:
        v_brand, v_name, v_cat = VENDOR_OUIS[oui]
        model = f"{v_name} (.{last_octet})"
        name = model if v_brand.lower() in model.lower() else f"{v_brand} {model}"
        return (name, v_brand, model, v_cat, 0.70, False)

    # 3. Randomized MAC Check (Private MAC on Android 10+ / iOS 14+)
    try:
        first_byte = int(mac.split(":")[0], 16)
        if first_byte & 0x02 != 0:
            model = f"Mobile Device (.{last_octet})"
            return (model, "Mobile", model, "smartphone", 0.40, False)
    except Exception:
        pass

    # 4. Final Fallback (NetNest One naming convention)
    fallback_model = f"Device (.{last_octet})"
    return (fallback_model, "Generic", fallback_model, "iot_device", 0.20, False)

def scan_real_devices():
    discovered = {}
    idx = 1
    now_str = get_current_iso()
    try:
        sweep_subnet_arp("192.168.0.147")
        output = subprocess.check_output("arp -a", shell=True).decode("utf-8", errors="ignore")
        for line in output.splitlines():
            m = re.search(r"([0-9]+\.[0-9]+\.[0-9]+\.[0-9]+)\s+([0-9a-fA-F-]+)\s+dynamic", line)
            if m:
                ip, raw_mac = m.group(1), m.group(2)
                if ip.endswith(".255") or ip.startswith("224.") or ip.startswith("239.") or ip.startswith("169.254.") or ip == "192.168.0.147":
                    continue

                formatted_mac = raw_mac.replace("-", ":").upper()
                name, brand, model, cat, conf, is_infra = classify_device(ip, raw_mac.replace("-", ":").lower())

                # Strict NetNest One Rule: Never expose router, gateway, or NetNest box as client devices
                if is_infra:
                    continue

                discovered[idx] = {
                    "id": idx,
                    "name": name,
                    "custom_name": name,
                    "brand": brand,
                    "model": model,
                    "device_category": cat,
                    "confidence_score": conf,
                    "ip_address": ip,
                    "network_identifier": formatted_mac,
                    "profile_id": None,
                    "override_policy_id": None,
                    "enabled": True,
                    "last_seen": now_str,
                    "is_online": True,
                    "presence_updated_at": now_str,
                    "created_at": now_str,
                    "updated_at": now_str
                }
                idx += 1
    except Exception as e:
        print(f"[ARP Scan Warning] {e}")

    # Fallback for loopback test environments if ARP is empty
    if not discovered:
        discovered[1] = {
            "id": 1,
            "name": "Device (.1)",
            "custom_name": "Device (.1)",
            "brand": "Generic",
            "model": "Device (.1)",
            "device_category": "computer",
            "confidence_score": 0.85,
            "ip_address": "127.0.0.1",
            "network_identifier": "00:00:00:00:00:01",
            "profile_id": None,
            "override_policy_id": None,
            "enabled": True,
            "last_seen": now_str,
            "is_online": True,
            "presence_updated_at": now_str,
            "created_at": now_str,
            "updated_at": now_str
        }
        idx = 2

    return discovered, idx

# Dynamic Real Devices Store
devices_by_id, next_device_id = scan_real_devices()

# Profiles: Empty for NetNest Lite (no profiles on ESP32)
profiles_by_id = {}
next_profile_id = 1

# Built-in Default Blocked Domains for NetNest Lite Out-of-the-Box Protection.
# DNS filtering cannot isolate Reels/Shorts from the rest of an app, so the
# Reels categories block the full parent platform by design.
BUILTIN_DEFAULT_DOMAINS = [
    # Facebook Reels (whole Facebook)
    "facebook.com", "fb.com", "fb.watch", "fb.me", "fbcdn.net",
    "fbsbx.com", "facebook.net", "messenger.com", "m.me",
    # YouTube Reels / Shorts (whole YouTube)
    "youtube.com", "youtu.be", "yt.be", "ytimg.com", "yt3.ggpht.com",
    "ggpht.com", "googlevideo.com", "youtubei.googleapis.com",
    "youtubekids.com", "youtube-nocookie.com", "youtubeeducation.com",
    "youtubegaming.com",
    # Instagram Reels (whole Instagram)
    "instagram.com", "cdninstagram.com", "igcdn.com", "ig.me", "instagr.am",
    "threads.net", "threads.com",
    # TikTok
    "tiktok.com", "tiktokv.com", "tiktokv.us", "tiktokcdn.com",
    "tiktokcdn-in.com", "ttwstatic.com", "byteoversea.com", "ibytedtos.com",
    "ibyteimg.com", "musical.ly",
    # 18+ sites
    "pornhub.com", "xvideos.com", "xvideos2.com", "xnxx.com", "xhamster.com",
    "redtube.com", "youporn.com", "chaturbate.com", "stripchat.com",
    "onlyfans.com", "fansly.com", "manyvids.com", "cam4.com",
    "livejasmin.com", "bongacams.com", "camsoda.com", "myfreecams.com",
    "brazzers.com", "spankbang.com", "beeg.com", "porn.com", "tube8.com",
    "tnaflix.com", "hclips.com", "upornia.com", "vjav.com", "javhd.com",
    "motherless.com", "heavy-r.com", "eporner.com", "porntrex.com",
    "hqporner.com", "pornhd.com", "pornone.com", "txxx.com", "ixxx.com",
    "redgifs.com", "literotica.com", "youjizz.com", "jizzbunker.com",
    "sunporno.com", "porn300.com", "pornhat.com", "vrporn.com",
    "nhentai.net", "hanime.tv", "hentaihaven.xxx", "rule34.xxx", "e621.net",
    "adultfriendfinder.com", "ashleymadison.com", "ome.tv", "chatroulette.com",
    # Ads & trackers
    "doubleclick.net", "googlesyndication.com", "googleadservices.com",
    "google-analytics.com", "googletagmanager.com", "googletagservices.com",
    "adservice.google.com", "amazon-adsystem.com", "adnxs.com",
    "appnexus.com", "criteo.com", "criteo.net", "taboola.com",
    "outbrain.com", "moatads.com", "scorecardresearch.com", "quantserve.com",
    "quantcount.com", "zedo.com", "adcolony.com", "applovin.com",
    "unityads.unity3d.com", "vungle.com", "chartboost.com",
    "supersonicads.com", "mopub.com", "inmobi.com", "startapp.com",
    "tapjoy.com", "adform.net", "smartadserver.com", "rubiconproject.com",
    "pubmatic.com", "openx.net", "casalemedia.com", "33across.com",
    "sharethrough.com", "teads.tv", "spotxchange.com", "freewheel.tv",
    "adsafeprotected.com", "serving-sys.com", "flashtalking.com",
    "mathtag.com", "bluekai.com", "demdex.net", "krxd.net", "exelator.com",
    "rlcdn.com", "agkn.com", "hotjar.com", "mixpanel.com", "segment.io",
    "amplitude.com", "branch.io", "adjust.com", "appsflyer.com",
    "kochava.com", "clarity.ms",
    # Virus / malware / cryptomining
    "malware-traffic-analysis.net", "vxvault.net", "cybercrime-tracker.net",
    "malwaredomainlist.com", "bfore.ai", "tracker.zemana.com", "amtso.org",
    "malware.wicar.org", "coinhive.com", "coin-hive.com", "crypto-loot.com",
    "cryptoloot.pro", "webminepool.com", "webmine.pro", "minero.cc",
    "authedmine.com", "deepminer.net",
]

rules_by_id = {}
next_rule_id = 1

def init_builtin_rules():
    global next_rule_id
    rules_by_id.clear()
    next_rule_id = 1
    for d in BUILTIN_DEFAULT_DOMAINS:
        rules_by_id[next_rule_id] = {
            "id": next_rule_id,
            "policy_id": 1,
            "type": "DOMAIN",
            "target": d,
            "action": "BLOCK",
            "enabled": True
        }
        next_rule_id += 1

init_builtin_rules()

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

        # Passive DNS telemetry enrichment
        if dev_id and dev_id in devices_by_id:
            dev = devices_by_id[dev_id]
            if dev.get("confidence_score", 0.0) < 0.85:
                oct = client_ip.split(".")[-1]
                if any(k in domain for k in ("apple.com", "icloud.com", "aaplimg.com")):
                    dev["brand"] = "Apple"
                    dev["model"] = f"Apple iPhone / iPad (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "smartphone"
                    dev["confidence_score"] = 0.85
                elif any(k in domain for k in ("samsung.com", "samsungcloud.com")):
                    dev["brand"] = "Samsung"
                    dev["model"] = f"Samsung Galaxy Device (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "smartphone"
                    dev["confidence_score"] = 0.85
                elif any(k in domain for k in ("miui.com", "xiaomi.com", "xiaomi.net")):
                    dev["brand"] = "Xiaomi"
                    dev["model"] = f"Xiaomi Smart Device (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "smartphone"
                    dev["confidence_score"] = 0.85
                elif any(k in domain for k in ("lgtvcommon.com", "lge.com")):
                    dev["brand"] = "LG Electronics"
                    dev["model"] = f"LG webOS Smart TV (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "smart_tv"
                    dev["confidence_score"] = 0.88
                elif any(k in domain for k in ("playstation.net", "playstation.com")):
                    dev["brand"] = "Sony"
                    dev["model"] = f"Sony PlayStation (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "gaming_console"
                    dev["confidence_score"] = 0.85
                elif any(k in domain for k in ("msftconnecttest.com", "windowsupdate.com")):
                    dev["brand"] = "Microsoft"
                    dev["model"] = f"Windows PC (.{oct})"
                    dev["name"] = dev["model"]
                    dev["custom_name"] = dev["model"]
                    dev["device_category"] = "computer"
                    dev["confidence_score"] = 0.85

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
# DNS Engine (Port 53 UDP) - Commercial-Grade Engine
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

def parse_qname_and_type(data: bytes, offset: int = 12) -> tuple[str, int, int]:
    domain, end_of_qname = parse_qname(data, offset)
    qtype = 1
    if len(data) >= end_of_qname + 2:
        qtype = struct.unpack(">H", data[end_of_qname:end_of_qname + 2])[0]
    return domain, qtype, end_of_qname

def is_canary_domain(domain: str) -> bool:
    d = domain.lower().strip()
    return any(d == c or d.endswith("." + c) for c in CANARY_DOMAINS)

VPN_AND_RESOLVER_DOMAINS = [
    # DoH & DoT Encrypted DNS Resolvers (Disables Android Private DNS & Browser DoH)
    "dns.google",
    "cloudflare-dns.com",
    "one.one.one.one",
    "1dot1dot1dot1.cloudflare-dns.com",
    "dns.quad9.net",
    "dns.adguard.com",
    "doh.opendns.com",
    "dns.nextdns.io",
    "dns.cleanbrowsing.org",
    "doh.mullvad.net",

    # Cloudflare WARP (1.1.1.1 app bypass)
    "cloudflareclient.com",
    "warp.cloudflare.com",

    # Top Mobile VPNs Popular in Bangladesh & South Asia
    "turbovpn.co",
    "turbovpn.com",
    "innovativeconnecting.com",
    "supervpn.top",
    "supervpn.net",
    "supervpn.org",
    "thundervpn.net",
    "thundervpn.com",
    "signallab.org",
    "protonvpn.com",
    "protonvpn.ch",
    "nordvpn.com",
    "nordsec.com",
    "expressvpn.com",
    "expressapis.com",
    "surfshark.com",
    "surfshark.net",
    "psiphon3.com",
    "psiphon.ca",
    "windscribe.com",
    "cyberghostvpn.com",
    "hotspotshield.com",
    "anchorfree.com",
    "speedify.com",
    "tunnelbear.com",
    "hideman.net",
    "betternet.co",
    "touchvpn.net",
    "hola.org",
    "purevpn.com",
    "zenmate.com",
    "browsec.com",
    "urban-vpn.com"
]

def is_vpn_or_resolver_domain(domain: str) -> bool:
    d = domain.lower().strip()
    return any(d == v or d.endswith("." + v) for v in VPN_AND_RESOLVER_DOMAINS)

def make_nxdomain_response(query_data: bytes) -> bytes:
    if len(query_data) < 12:
        return b""
    q_id = query_data[:2]
    # QR=1, AA=1, RD=1, RA=1, RCODE=3 (NXDOMAIN) -> 0x8183
    flags = b"\x81\x83"
    counts = b"\x00\x01\x00\x00\x00\x00\x00\x00"
    _, end_of_qname = parse_qname(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]
    return q_id + flags + counts + question_sec

def get_safesearch_vip(domain: str, qtype: int) -> bytes | None:
    d = domain.lower().strip()
    for s_domain, ipv4_str, ipv6_str in SAFESEARCH_MAPPINGS:
        if d == s_domain or d.endswith("." + s_domain):
            if qtype == DNS_TYPE_A and ipv4_str:
                return socket.inet_aton(ipv4_str)
            elif qtype == DNS_TYPE_AAAA and ipv6_str:
                return socket.inet_pton(socket.AF_INET6, ipv6_str)
    return None

def make_safesearch_response(query_data: bytes, ip_bytes: bytes, qtype: int) -> bytes:
    if len(query_data) < 12:
        return b""
    q_id = query_data[:2]
    flags = b"\x81\x80"
    counts = b"\x00\x01\x00\x01\x00\x00\x00\x00"
    _, end_of_qname = parse_qname(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]

    ans_ptr = b"\xc0\x0c"
    ans_type = struct.pack(">H", qtype)
    ans_class = b"\x00\x01"
    ans_ttl = struct.pack(">I", 300)
    ans_len = struct.pack(">H", len(ip_bytes))
    return q_id + flags + counts + question_sec + ans_ptr + ans_type + ans_class + ans_ttl + ans_len + ip_bytes

def make_nodata_response(query_data: bytes) -> bytes:
    if len(query_data) < 12:
        return b""
    q_id = query_data[:2]
    flags = b"\x81\x80"
    counts = b"\x00\x01\x00\x00\x00\x00\x00\x00"
    _, end_of_qname = parse_qname(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]
    return q_id + flags + counts + question_sec

def make_sinkhole_response(query_data: bytes) -> bytes:
    if len(query_data) < 12:
        return b""
    domain, qtype, end_of_qname = parse_qname_and_type(query_data, 12)
    question_sec = query_data[12:end_of_qname + 4]
    q_id = query_data[:2]

    # Type HTTPS (65) or SVCB (64): return NODATA to block DoH / ECH bootstrap
    if qtype in (DNS_TYPE_HTTPS, DNS_TYPE_SVCB):
        return make_nodata_response(query_data)

    if qtype == DNS_TYPE_AAAA:
        # IPv6 sinkhole: :: (16 zero bytes)
        flags = b"\x81\x80"
        counts = b"\x00\x01\x00\x01\x00\x00\x00\x00"
        ans_ptr = b"\xc0\x0c"
        ans_type = struct.pack(">H", DNS_TYPE_AAAA)
        ans_class = b"\x00\x01"
        ans_ttl = struct.pack(">I", 300)
        ans_len = b"\x00\x10"
        ans_ip = b"\x00" * 16
        return q_id + flags + counts + question_sec + ans_ptr + ans_type + ans_class + ans_ttl + ans_len + ans_ip

    # Default Type A: 0.0.0.0
    flags = b"\x81\x80"
    counts = b"\x00\x01\x00\x01\x00\x00\x00\x00"
    ans_ptr = b"\xc0\x0c"
    ans_type = b"\x00\x01"
    ans_class = b"\x00\x01"
    ans_ttl = struct.pack(">I", 300)
    ans_len = b"\x00\x04"
    ans_ip = socket.inet_aton("0.0.0.0")

    return q_id + flags + counts + question_sec + ans_ptr + ans_type + ans_class + ans_ttl + ans_len + ans_ip

def forward_to_upstream(query_data: bytes) -> bytes:
    if len(query_data) < 12:
        return b""
    q_id = query_data[:2]
    # Dual upstream relay with timeout and TID verification
    for upstream in (UPSTREAM_DNS_PRIMARY, UPSTREAM_DNS_SECONDARY):
        try:
            sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            sock.settimeout(0.5)
            sock.sendto(query_data, (upstream, 53))
            response, _ = sock.recvfrom(2048)
            sock.close()
            if len(response) >= 12 and response[:2] == q_id:
                return response
        except Exception:
            continue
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

            # Parse QNAME and QTYPE
            domain, qtype, _ = parse_qname_and_type(data, 12)

            # 1. Anti-Bypass Shield (Canary Domains): always return NXDOMAIN
            if is_canary_domain(domain):
                resp = make_nxdomain_response(data)
                server_sock.sendto(resp, client_addr)
                with state_lock:
                    telemetry["blocked_queries"] += 1
                log_activity_event(client_ip, domain, "BLOCK", "Anti-Bypass Shield", "Canary Domain")
                continue

            # 2. Check device protection status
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
                log_activity_event(client_ip, domain, "ALLOW", "Bypass")
                continue

            # 2b. Anti-Bypass Shield: Sinkhole VPN Endpoints & DoH/DoT Bootstrap Resolvers
            if is_vpn_or_resolver_domain(domain):
                resp = make_sinkhole_response(data)
                server_sock.sendto(resp, client_addr)
                with state_lock:
                    telemetry["blocked_queries"] += 1
                log_activity_event(client_ip, domain, "BLOCK", "Anti-Bypass Shield", "VPN / DoH Resolver")
                continue

            # 3. Protected client: Strict SafeSearch Enforcement
            safesearch_ip = get_safesearch_vip(domain, qtype)
            if safesearch_ip:
                resp = make_safesearch_response(data, safesearch_ip, qtype)
                server_sock.sendto(resp, client_addr)
                with state_lock:
                    telemetry["allowed_queries"] += 1
                log_activity_event(client_ip, domain, "ALLOW", "SafeSearch", "Enforced VIP")
                continue

            # 4. Protected client: Parental Policy Domain Blocking
            if is_domain_blocked(domain):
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

        # Auto-register connecting client IP if on local network and not yet tracked
        caller_ip = self.client_address[0]
        if caller_ip not in ("127.0.0.1", "0.0.0.0"):
            with state_lock:
                found = any(d.get("ip_address") == caller_ip for d in devices_by_id.values())
                if not found:
                    global next_device_id
                    now_str = get_current_iso()
                    dev_name = "Google Pixel 9" if caller_ip == "192.168.0.129" else f"Pixel / Android Device ({caller_ip})"
                    devices_by_id[next_device_id] = {
                        "id": next_device_id,
                        "name": dev_name,
                        "custom_name": dev_name,
                        "brand": "Google" if caller_ip == "192.168.0.129" else "Android",
                        "model": "Pixel 9" if caller_ip == "192.168.0.129" else "Network Client",
                        "device_category": "smartphone",
                        "confidence_score": 0.95,
                        "ip_address": caller_ip,
                        "network_identifier": caller_ip,
                        "profile_id": None,
                        "override_policy_id": None,
                        "enabled": True,
                        "last_seen": now_str,
                        "is_online": True,
                        "presence_updated_at": now_str,
                        "created_at": now_str,
                        "updated_at": now_str
                    }
                    next_device_id += 1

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
            with state_lock:
                self._send_json(200, {"is_initialized": is_box_initialized})

        elif url_path == "/api/v1/auth/me":
            auth_hdr = self.headers.get("Authorization", "")
            with state_lock:
                if is_box_initialized and active_session_token and auth_hdr == f"Bearer {active_session_token}":
                    self._send_json(200, {"id": 1, "username": "admin"})
                else:
                    self._send_json(401, {"detail": "Unauthenticated local admin session"})

        # 3. SystemApi
        elif url_path == "/api/v1/system/info":
            with state_lock:
                self._send_json(200, {
                    "name": "NetNest Lite",
                    "box_name": "NetNest Lite",
                    "box_model": "ESP32-WROOM-32",
                    "firmware_version": "1.0.0",
                    "lan_ip": get_local_ip(),
                    "is_setup_mode": False,
                    "wifi_connected": True,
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

        # System Wi-Fi Scan & Captive Portal
        elif url_path == "/api/v1/system/wifi/scan":
            self._send_json(200, [
                {"ssid": "Home-Network-5G", "rssi": -48, "secure": True},
                {"ssid": "LivingRoom-2.4G", "rssi": -62, "secure": True},
                {"ssid": "Guest-WiFi", "rssi": -78, "secure": False}
            ])

        elif url_path in ("/", "/setup", "/hotspot-detect.html"):
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()
            html = "<!DOCTYPE html><html><head><title>NetNest Lite Setup</title></head><body><h1>NetNest Lite Setup</h1></body></html>"
            self.wfile.write(html.encode("utf-8"))

        elif url_path in ("/generate_204", "/gen_204", "/ncsi.txt", "/connecttest.txt"):
            self.send_response(302)
            self.send_header("Location", "http://192.168.4.1/setup")
            self.end_headers()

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

        # Auth Setup (New Box Passcode)
        if url_path == "/api/v1/auth/setup":
            passcode = str(payload.get("password") or payload.get("passcode") or "")
            if len(passcode) >= 4:
                with state_lock:
                    global is_box_initialized, admin_passcode, active_session_token
                    is_box_initialized = True
                    admin_passcode = passcode
                    active_session_token = f"netnest_session_{int(time.time())}"
                    save_sim_auth(is_box_initialized, admin_passcode)
                self._send_json(201, {"id": 1, "username": "admin"})
            else:
                self._send_json(400, {"detail": "Passcode must be at least 4 digits"})

        # Auth Login (Existing Box Passcode)
        elif url_path == "/api/v1/auth/login":
            passcode = payload.get("password") or payload.get("passcode")
            if not passcode and body:
                parsed = urllib.parse.parse_qs(body)
                passcode = parsed.get("password", [None])[0]

            with state_lock:
                if is_box_initialized and passcode and (passcode == admin_passcode):
                    active_session_token = f"netnest_session_{int(time.time())}"
                    self._send_json(200, {
                        "access_token": active_session_token,
                        "token_type": "bearer"
                    })
                else:
                    self._send_json(401, {"detail": "Invalid passcode credentials"})

        elif url_path == "/api/v1/auth/logout":
            with state_lock:
                active_session_token = None
            self._send_json(200, {"status": "ok"})

        elif url_path == "/api/v1/system/factory-reset":
            with state_lock:
                if os.path.exists(SIM_AUTH_FILE):
                    try:
                        os.remove(SIM_AUTH_FILE)
                    except Exception:
                        pass
                is_box_initialized = False
                admin_passcode = None
                active_session_token = None
                init_builtin_rules()
            self._send_json(200, {"success": True, "message": "Factory reset complete"})

        elif url_path == "/api/v1/system/wifi":
            ssid = payload.get("ssid", "")
            if ssid:
                self._send_json(200, {"status": "saved", "message": "Wi-Fi credentials saved, restarting..."})
            else:
                self._send_json(400, {"detail": "Invalid Wi-Fi credentials"})

        # Devices Discovery
        elif url_path in ("/api/v1/devices/discover", "/api/v1/devices/scan"):
            with state_lock:
                new_devs, _ = scan_real_devices()
                for d in new_devs.values():
                    existing = next((cur for cur in devices_by_id.values() if cur.get("ip_address") == d.get("ip_address")), None)
                    if not existing:
                        global next_device_id
                        d["id"] = next_device_id
                        devices_by_id[next_device_id] = d
                        next_device_id += 1
                self._send_json(200, list(devices_by_id.values()))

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

        # Change Passcode: PUT /api/v1/auth/password
        if url_path in ("/api/v1/auth/password", "/api/v1/auth/passcode"):
            curr_pass = str(payload.get("current_password") or payload.get("current_passcode") or "")
            new_pass = str(payload.get("new_password") or payload.get("new_passcode") or "")
            with state_lock:
                global is_box_initialized, admin_passcode, active_session_token
                if is_box_initialized and (curr_pass == admin_passcode) and len(new_pass) >= 4:
                    admin_passcode = new_pass
                    active_session_token = f"netnest_session_{int(time.time())}"
                    save_sim_auth(is_box_initialized, admin_passcode)
                    self._send_json(200, {
                        "access_token": active_session_token,
                        "token_type": "bearer"
                    })
                else:
                    self._send_json(400, {"detail": "Invalid current passcode or new passcode invalid"})
            return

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
