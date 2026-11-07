import os
import re
import time
import socket
import logging
import subprocess
import urllib.request
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import List, Optional, Set, Dict, Tuple
from concurrent.futures import ThreadPoolExecutor
from sqlalchemy.orm import Session

from app.models.device import Device
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.services.policy_reconciliation_service import reconcile_policies
from app.core.config import settings

logger = logging.getLogger(__name__)

MAC_REGEX = re.compile(r"^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$")
AUTO_GENERATED_NAME_REGEX = re.compile(r"^.*\(\.\d{1,3}\)$")

@dataclass
class DiscoveredArpEntry:
    ip_address: str
    mac_address: str
    device_interface: str

@dataclass
class DeviceFingerprint:
    ip_address: str
    mac_address: str
    name: str
    custom_name: Optional[str] = None
    brand: Optional[str] = None
    model: Optional[str] = None
    device_category: str = "generic"
    confidence_score: float = 0.0

def sweep_subnet_arp(box_ip: Optional[str] = None) -> None:
    """
    Actively triggers kernel ARP discovery across the local /24 subnet by dispatching
    rapid non-blocking UDP discard probes. The Linux network stack automatically issues
    Layer 2 ARP requests for all IP targets, ensuring /proc/net/arp is freshly populated
    with all active devices on the home network (including Pixel phones, laptops, and smart TVs).
    """
    if not box_ip:
        box_ip = get_local_ip()
    if not box_ip or box_ip.startswith("127.") or is_special_ip(box_ip):
        return
    parts = box_ip.split(".")
    if len(parts) != 4:
        return
    base_prefix = f"{parts[0]}.{parts[1]}.{parts[2]}."

    try:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.setblocking(False)
        try:
            for i in range(1, 255):
                target_ip = f"{base_prefix}{i}"
                if target_ip != box_ip:
                    try:
                        sock.sendto(b"\x00", (target_ip, 9))
                    except Exception:
                        pass
        finally:
            sock.close()
        # Brief pause to allow kernel network driver to receive ARP replies
        time.sleep(0.3)
    except Exception as e:
        logger.debug(f"Subnet ARP sweep error: {e}")

def read_proc_net_arp() -> str:
    """Reads Linux kernel ARP table from /proc/net/arp if available, or falls back to arp -a."""
    if os.path.exists("/proc/net/arp"):
        try:
            with open("/proc/net/arp", "r", encoding="utf-8") as f:
                return f.read()
        except Exception as e:
            logger.warning(f"Failed to read /proc/net/arp: {e}")

    # Fallback for Windows/macOS or environments without /proc/net/arp
    try:
        proc = subprocess.run(["arp", "-a"], capture_output=True, text=True, timeout=3)
        if proc.returncode == 0 and proc.stdout:
            lines = ["IP address       HW type     Flags       HW address            Mask     Device"]
            for raw_line in proc.stdout.splitlines():
                parts = raw_line.strip().split()
                if len(parts) >= 2:
                    ip = parts[0]
                    mac = parts[1].replace("-", ":").lower()
                    if MAC_REGEX.match(mac) and mac != "ff:ff:ff:ff:ff:ff" and mac != "00:00:00:00:00:00":
                        lines.append(f"{ip} 0x1 0x2 {mac} * eth0")
            return "\n".join(lines)
    except Exception as e:
        logger.debug(f"Fallback arp -a failed: {e}")
    return ""


def parse_arp_table(content: str) -> List[DiscoveredArpEntry]:
    """
    Parses /proc/net/arp table text.
    Filters out incomplete ARP entries (flag 0x0 or zero MAC).
    Normalizes MAC addresses to lowercase colon-separated format.
    """
    entries = []
    lines = content.strip().splitlines()
    if not lines:
        return entries

    for line in lines[1:]:
        parts = line.split()
        if len(parts) < 6:
            continue
        
        ip = parts[0]
        flags = parts[2]
        mac = parts[3].lower()
        dev = parts[5]

        # 0x2 is ATF_COM (complete ARP entry)
        if flags == "0x0" or mac == "00:00:00:00:00:00" or not MAC_REGEX.match(mac):
            continue

        entries.append(DiscoveredArpEntry(
            ip_address=ip,
            mac_address=mac,
            device_interface=dev
        ))
    return entries

def get_local_ip() -> str:
    """Retrieves local IPv4 address used to communicate on LAN."""
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "127.0.0.1"
    finally:
        s.close()

def get_default_gateway_ip() -> Optional[str]:
    """Gets default gateway IP from /proc/net/route if available."""
    try:
        if os.path.exists("/proc/net/route"):
            with open("/proc/net/route", "r") as f:
                for line in f:
                    fields = line.strip().split()
                    if len(fields) >= 3 and fields[1] == "00000000":
                        import struct
                        return socket.inet_ntoa(struct.pack("<L", int(fields[2], 16)))
    except Exception as e:
        logger.debug(f"Failed to read default gateway: {e}")
    return None

def get_local_mac() -> Optional[str]:
    """Gets MAC address of the local active network interface."""
    try:
        if os.path.exists("/sys/class/net"):
            for iface_dir in os.listdir("/sys/class/net"):
                if iface_dir != "lo":
                    addr_path = os.path.join("/sys/class/net", iface_dir, "address")
                    if os.path.exists(addr_path):
                        with open(addr_path, "r") as f:
                            mac = f.read().strip().lower()
                            if MAC_REGEX.match(mac) and mac != "00:00:00:00:00:00":
                                return mac
    except Exception:
        pass
    try:
        import uuid
        raw_hex = "%012x" % uuid.getnode()
        mac = ":".join(raw_hex[i:i+2] for i in range(0, 12, 2)).lower()
        if MAC_REGEX.match(mac) and mac != "00:00:00:00:00:00":
            return mac
    except Exception:
        pass
    return None

VENDOR_OUIS = {
    "00:e0:4c": ("Realtek", "Desktop / Laptop PC", "computer"),
    "4c:ba:d7": ("LG Electronics", "LG Smart TV", "smart_tv"),
    "ec:8a:c4": ("Smart Device", "Smart Media Device", "iot_device"),
    "80:9f:e4": ("Tenda", "Tenda Wi-Fi Router", "router"),
    "00:1a:2b": ("Cisco", "Network Switch / Appliance", "router"),
    "b4:2e:99": ("Smart Device", "Smart Home Device", "iot_device"),
    "f4:f5:e8": ("Google", "Google Home / Nest", "smart_speaker"),
    "d8:ec:5e": ("Samsung", "Samsung Galaxy Device", "smartphone"),
    "dc:a6:32": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "e4:5f:01": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "b8:27:eb": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "3e:70:94": ("Xiaomi", "Xiaomi Mi Device", "smartphone"),
    "8e:de:f9": ("Xiaomi", "Xiaomi Mi Device", "smartphone"),
    "48:2c:a0": ("Xiaomi", "Xiaomi Mi Device", "smartphone"),
    "28:6c:07": ("Xiaomi", "Xiaomi Mi Device", "smartphone"),
    "78:11:dc": ("Xiaomi", "Xiaomi Mi Device", "smartphone"),
    "a4:c3:f0": ("Apple", "Apple Device", "smartphone"),
    "ac:bc:32": ("Apple", "Apple Device", "smartphone"),
    "f0:18:98": ("Apple", "Apple Device", "smartphone"),
    "3c:22:fb": ("Apple", "Apple Device", "smartphone"),
    "f8:ff:c2": ("Apple", "Apple Device", "smartphone"),
    "74:e6:b8": ("LG Electronics", "LG Smart TV", "smart_tv"),
}

# --- 1. Tier 1: SSDP / UPnP XML Descriptors ---
def probe_upnp_devices(timeout: float = 1.8) -> Dict[str, Dict]:
    """Broadcasts SSDP M-SEARCH and parses UPnP XML descriptors."""
    results = {}
    locations = {}
    m_search = (
        'M-SEARCH * HTTP/1.1\r\n'
        'HOST: 239.255.255.250:1900\r\n'
        'MAN: "ssdp:discover"\r\n'
        'MX: 1\r\n'
        'ST: ssdp:all\r\n\r\n'
    ).encode('utf-8')

    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM, socket.IPPROTO_UDP)
    try:
        sock.settimeout(timeout)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.bind(('', 0))
        sock.sendto(m_search, ('239.255.255.250', 1900))
        while True:
            data, addr = sock.recvfrom(65507)
            ip = addr[0]
            text = data.decode('utf-8', errors='ignore')
            for line in text.splitlines():
                if line.upper().startswith('LOCATION:'):
                    loc = line.split(':', 1)[1].strip()
                    locations[ip] = loc
    except (socket.timeout, Exception):
        pass
    finally:
        sock.close()

    for ip, loc in locations.items():
        try:
            req = urllib.request.Request(loc, headers={'User-Agent': 'NetNestDiscovery/1.0'})
            with urllib.request.urlopen(req, timeout=1.5) as resp:
                xml_text = resp.read().decode('utf-8', errors='ignore')
                root = ET.fromstring(xml_text)
                fn = root.find('.//{*}friendlyName')
                mf = root.find('.//{*}manufacturer')
                md = root.find('.//{*}modelName')
                mn = root.find('.//{*}modelNumber')

                manufacturer = mf.text.strip() if mf is not None and mf.text else None
                model_name = md.text.strip() if md is not None and md.text else None
                model_number = mn.text.strip() if mn is not None and mn.text else None
                friendly_name = fn.text.strip() if fn is not None and fn.text else None

                results[ip] = {
                    "manufacturer": manufacturer,
                    "model_name": model_name,
                    "model_number": model_number,
                    "friendly_name": friendly_name
                }
        except Exception as e:
            logger.debug(f"Failed to fetch UPnP XML for {ip}: {e}")

    return results

# --- 2. Tier 2: mDNS / Bonjour TXT Record Harvesting ---
def harvest_mdns_services(ips: List[str], timeout: float = 2.0) -> Dict[str, Dict]:
    """Harvests mDNS service and TXT records (AirPlay, HomeKit, Spotify Connect, Google Cast)."""
    results: Dict[str, Dict] = {}
    
    # Try avahi-browse -a -t -r -p on Linux
    try:
        cmd = ["timeout", str(int(timeout)), "avahi-browse", "-a", "-t", "-r", "-p"]
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout + 1)
        if proc.stdout:
            for line in proc.stdout.splitlines():
                # Format: =;interface;protocol;name;service_type;domain;hostname;ip;port;txt
                parts = line.split(";")
                if len(parts) >= 10 and parts[0] == "=":
                    ip = parts[7]
                    service_type = parts[4]
                    hostname = parts[6]
                    txt_field = parts[9]

                    if ip not in results:
                        results[ip] = {}
                    
                    if hostname and not results[ip].get("hostname"):
                        results[ip]["hostname"] = hostname.replace(".local", "")

                    # AirPlay video / audio
                    if "AirPlay" in service_type or "_airplay" in service_type:
                        for item in txt_field.split('" "'):
                            item = item.strip('"')
                            if item.startswith("manufacturer="):
                                results[ip]["brand"] = item.split("=", 1)[1]
                            elif item.startswith("model="):
                                results[ip]["model"] = item.split("=", 1)[1]
                        results[ip]["category"] = "smart_tv"

                    # HomeKit / HAP
                    elif "_hap" in service_type:
                        for item in txt_field.split('" "'):
                            item = item.strip('"')
                            if item.startswith("md="):
                                results[ip]["model"] = item.split("=", 1)[1]
                        results[ip]["category"] = "smart_tv"

                    # Spotify Connect
                    elif "_spotify-connect" in service_type:
                        if "Desktop" in line:
                            results[ip]["category"] = "computer"
                        elif "TV" in line or "webOS" in line:
                            results[ip]["category"] = "smart_tv"
                        else:
                            results[ip]["category"] = results[ip].get("category", "smart_speaker")

                    # Google Cast
                    elif "_googlecast" in service_type:
                        for item in txt_field.split('" "'):
                            item = item.strip('"')
                            if item.startswith("md="):
                                results[ip]["model"] = item.split("=", 1)[1]
                            elif item.startswith("fn="):
                                results[ip]["friendly_name"] = item.split("=", 1)[1]
                        results[ip]["category"] = "smart_tv"
    except Exception as e:
        logger.debug(f"avahi-browse scan skipped: {e}")

    # Fallback to avahi-resolve for remaining IPs
    remaining_ips = [ip for ip in ips if ip not in results or "hostname" not in results[ip]]
    if remaining_ips:
        try:
            cmd = ["timeout", "2", "avahi-resolve", "-a"] + remaining_ips
            proc = subprocess.run(cmd, capture_output=True, text=True, timeout=3)
            if proc.stdout:
                for line in proc.stdout.splitlines():
                    parts = line.strip().split("\t")
                    if len(parts) >= 2:
                        ip = parts[0].strip()
                        host = parts[1].strip()
                        if host.endswith(".local"):
                            host = host[:-6]
                        if ip not in results:
                            results[ip] = {}
                        if host:
                            results[ip]["hostname"] = host
        except Exception:
            pass

    return results

# --- 3. Tier 3: HTTP Web GUI Banner Prober ---
def probe_one_http(ip: str) -> Tuple[str, Optional[Dict]]:
    for port in (80, 8080, 443):
        try:
            protocol = "https" if port == 443 else "http"
            url = f"{protocol}://{ip}:{port}/"
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (NetNest Discovery)"})
            with urllib.request.urlopen(req, timeout=1.2) as resp:
                content = resp.read(8192).decode("latin-1", errors="ignore")
                match = re.search(r"<title[^>]*>(.*?)</title>", content, re.IGNORECASE | re.DOTALL)
                title = match.group(1).strip() if match else ""
                
                # Signatures
                if "tenda" in title.lower() or "tenda" in content.lower():
                    return (ip, {"brand": "Tenda", "model": "Tenda Wi-Fi Router", "category": "router", "title": title})
                if "miwifi" in content.lower() or "xiaomi" in title.lower():
                    return (ip, {"brand": "Xiaomi", "model": "Xiaomi Mi Wi-Fi Router", "category": "router", "title": title})
                if title and title.lower() not in ["302 found", "404 not found", "error", "untitled"]:
                    return (ip, {"brand": None, "model": title, "category": "router", "title": title})
        except Exception:
            pass
    return (ip, None)

def probe_http_titles(ips: List[str]) -> Dict[str, Dict]:
    titles = {}
    if not ips:
        return titles
    try:
        with ThreadPoolExecutor(max_workers=min(len(ips), 8)) as executor:
            for ip, info in executor.map(probe_one_http, ips):
                if info:
                    titles[ip] = info
    except Exception as e:
        logger.debug(f"HTTP title probing failed: {e}")
    return titles

# --- 4. Tier 4: Passive DNS Telemetry via AdGuard Home ---
def harvest_dns_telemetry(client: Optional[AdGuardClient]) -> Dict[str, Dict]:
    telemetry = {}
    if not client:
        return telemetry
    try:
        logs = client.get_query_log(limit=150)
        for entry in getattr(logs, "data", []):
            client_ip = entry.get("client")
            question = entry.get("question", {}).get("name", "").lower()
            if not client_ip or not question:
                continue

            if client_ip not in telemetry:
                telemetry[client_ip] = {"domains": set()}
            telemetry[client_ip]["domains"].add(question)
    except Exception as e:
        logger.debug(f"Passive DNS telemetry collection skipped: {e}")

    results = {}
    for ip, data in telemetry.items():
        domains = data["domains"]
        if any("icloud.com" in d or "apple.com" in d for d in domains):
            results[ip] = {"brand": "Apple", "category": "smartphone", "model": "Apple Device"}
        elif any("samsung" in d for d in domains):
            results[ip] = {"brand": "Samsung", "category": "smartphone", "model": "Samsung Galaxy Device"}
        elif any("miui.com" in d or "xiaomi.net" in d for d in domains):
            results[ip] = {"brand": "Xiaomi", "category": "smartphone", "model": "Xiaomi Mi Device"}
        elif any("lgtvcommon" in d or "lge.com" in d for d in domains):
            results[ip] = {"brand": "LG", "category": "smart_tv", "model": "LG Smart TV"}
        elif any("playstation" in d for d in domains):
            results[ip] = {"brand": "Sony", "category": "gaming_console", "model": "PlayStation"}
        elif any("msftconnecttest" in d or "windowsupdate" in d for d in domains):
            results[ip] = {"brand": "Microsoft", "category": "computer", "model": "Windows PC"}
    return results

# --- 5. Classification Engine ---
def classify_device(
    ip: str,
    mac: str,
    existing_device: Optional[Device],
    upnp_info: Optional[Dict],
    mdns_info: Optional[Dict],
    http_info: Optional[Dict],
    dns_info: Optional[Dict],
    adguard_name: Optional[str],
    gateway_ip: Optional[str]
) -> DeviceFingerprint:
    last_octet = ip.split(".")[-1] if ip else ""
    is_gateway = (gateway_ip and ip == gateway_ip) or (ip and ip.endswith(".1"))

    brand: Optional[str] = None
    model: Optional[str] = None
    category: str = "generic"
    confidence: float = 0.0

    # 1. UPnP / SSDP Check (Highest Confidence: 100%)
    if upnp_info:
        brand = upnp_info.get("manufacturer") or brand
        raw_model = upnp_info.get("model_number") or upnp_info.get("model_name")
        if raw_model:
            model = raw_model
        if is_gateway:
            category = "router"
            confidence = 1.0
        elif upnp_info.get("model_name") and "tv" in upnp_info["model_name"].lower():
            category = "smart_tv"
            confidence = 1.0
        else:
            category = "iot_device"
            confidence = 0.95

    # 2. mDNS / Bonjour Check (High Confidence: 95%)
    if not model and mdns_info:
        brand = mdns_info.get("brand") or brand
        model = mdns_info.get("model")
        category = mdns_info.get("category", category)
        confidence = 0.95

    # 3. HTTP Signature Check (Confidence: 90%)
    if not model and http_info:
        brand = http_info.get("brand") or brand
        model = http_info.get("model")
        category = http_info.get("category", category)
        confidence = 0.90

    # 4. AdGuard DHCP Client Name (Confidence: 85%)
    if not model and adguard_name:
        ag_lower = adguard_name.lower()
        if "galaxy" in ag_lower or "samsung" in ag_lower:
            brand = "Samsung"
            category = "smartphone"
        elif "iphone" in ag_lower or "ipad" in ag_lower:
            brand = "Apple"
            category = "smartphone" if "iphone" in ag_lower else "tablet"
        elif "pixel" in ag_lower:
            brand = "Google"
            category = "smartphone"
        model = adguard_name
        confidence = 0.85

    # 5. Passive DNS Telemetry (Confidence: 80%)
    if not model and dns_info:
        brand = dns_info.get("brand")
        model = dns_info.get("model")
        category = dns_info.get("category", category)
        confidence = 0.80

    # 6. Hostname Check from mDNS
    hostname = mdns_info.get("hostname") if mdns_info else None
    if not model and hostname:
        hn_lower = hostname.lower()
        if "lgwebostv" in hn_lower or "webos" in hn_lower:
            brand = "LG Electronics"
            model = "LG webOS Smart TV"
            category = "smart_tv"
            confidence = 0.90
        elif hn_lower.startswith("android_"):
            brand = "Android"
            suffix = hostname.split("_", 1)[1]
            model = f"Android Phone ({suffix})"
            category = "smartphone"
            confidence = 0.75
        elif hn_lower == "linux":
            brand = "Linux"
            model = "Linux Appliance"
            category = "computer"
            confidence = 0.75
        elif "pc" in hn_lower or "desktop" in hn_lower:
            model = f"{hostname} (Desktop PC)"
            category = "computer"
            confidence = 0.75
        else:
            model = hostname
            confidence = 0.70

    # 7. Gateway Fallback
    if is_gateway:
        category = "router"
        if not model:
            brand = "Router"
            model = "Wi-Fi Router (Gateway)"
            confidence = 0.70
        elif "gateway" not in model.lower():
            model = f"{model} (Gateway)"

    # 8. OUI Lookup (Confidence: 60%)
    oui = mac[:8].lower()
    if not model and oui in VENDOR_OUIS:
        v_brand, v_name, v_cat = VENDOR_OUIS[oui]
        brand = v_brand
        model = f"{v_name} (.{last_octet})"
        category = v_cat
        confidence = 0.60

    # 9. Randomized MAC Check (Confidence: 40%)
    if not model:
        try:
            first_byte = int(mac.split(":")[0], 16)
            if first_byte & 0x02 != 0:
                model = f"Mobile Device (.{last_octet})"
                category = "smartphone"
                confidence = 0.40
        except Exception:
            pass

    # Final Fallback
    if not model:
        model = f"Device (.{last_octet})"
        confidence = 0.20

    # Clean up model name
    effective_name = model
    custom_name = existing_device.custom_name if existing_device else None

    # If user previously assigned a custom name, keep it as effective headline
    if custom_name:
        effective_name = custom_name
    elif existing_device and existing_device.name and not is_auto_generated_name(existing_device.name) and existing_device.name != model:
        # User renamed device via old field
        custom_name = existing_device.name
        effective_name = custom_name

    return DeviceFingerprint(
        ip_address=ip,
        mac_address=mac,
        name=effective_name,
        custom_name=custom_name,
        brand=brand,
        model=model,
        device_category=category,
        confidence_score=confidence
    )

def is_auto_generated_name(name: Optional[str]) -> bool:
    """Returns True if the device name was automatically generated and should be upgraded if a real model is found."""
    if not name or name in ("Unknown Device", "Wi-Fi Router (Gateway)", "Test Device", "Test Pixel 9"):
        return True
    if name.startswith("Device (") or name.startswith("Mobile Device (") or name.startswith("Mobile Phone ("):
        return True
    if AUTO_GENERATED_NAME_REGEX.match(name):
        return True
    return False

def is_special_ip(ip: str) -> bool:
    if not ip or ip in ("127.0.0.1", "0.0.0.0", "255.255.255.255", "::1", "::"):
        return True
    if ip.startswith("127.") or ip.startswith("224.") or ip.startswith("239.") or ":" in ip:
        return True
    return False

def discover_devices(
    db: Session,
    client: Optional[AdGuardClient] = None,
    arp_content: Optional[str] = None,
    box_ip: Optional[str] = None,
    box_mac: Optional[str] = None,
    gateway_ip: Optional[str] = None
) -> List[Device]:
    """
    Executes the NetNest Multi-Vector Device Recognition Engine:
    Ingests Layer 2 ARP, UPnP SSDP XML, mDNS Bonjour TXT, HTTP Web Banners, and Passive DNS Telemetry.
    Updates the Network Source of Truth (NSoT) database and triggers policy reconciliation.
    """
    box_ip = box_ip or get_local_ip()
    box_mac = box_mac or get_local_mac()
    gateway_ip = gateway_ip or get_default_gateway_ip()

    # Trigger active Layer 2 ARP resolution so /proc/net/arp is fresh
    if arp_content is None:
        sweep_subnet_arp(box_ip)

    # 1. Ingest ARP table
    raw_arp = arp_content if arp_content is not None else read_proc_net_arp()
    arp_entries = parse_arp_table(raw_arp)

    # 2. Query AdGuard Home clients
    adguard_ip_names: Dict[str, str] = {}
    adguard_mac_names: Dict[str, str] = {}
    adguard_known_ips: Set[str] = set()

    if client is not None:
        try:
            clients_resp = client.get_clients()
            for auto_c in getattr(clients_resp, "auto_clients", []):
                if auto_c.ip:
                    adguard_known_ips.add(auto_c.ip)
                    if auto_c.name:
                        adguard_ip_names[auto_c.ip] = auto_c.name
            for c in getattr(clients_resp, "clients", []):
                for cid in getattr(c, "ids", []):
                    if MAC_REGEX.match(cid):
                        adguard_mac_names[cid.lower()] = c.name
                    elif not is_special_ip(cid):
                        adguard_known_ips.add(cid)
                        adguard_ip_names[cid] = c.name
        except Exception as e:
            logger.warning(f"AdGuard client discovery failed: {e}")

    # Active IP address collection
    active_ips: List[str] = []
    for arp in arp_entries:
        if arp.ip_address != box_ip and not is_special_ip(arp.ip_address):
            active_ips.append(arp.ip_address)
    for ip in adguard_known_ips:
        if ip != box_ip and not is_special_ip(ip) and ip not in active_ips:
            active_ips.append(ip)

    # 3. Multi-Protocol Ingestion (SSDP, mDNS, HTTP, DNS Telemetry)
    upnp_data = probe_upnp_devices()
    mdns_data = harvest_mdns_services(active_ips)
    http_data = probe_http_titles(active_ips)
    dns_data = harvest_dns_telemetry(client)

    # Map candidate identities: MAC -> (IP, data)
    candidate_devices: Dict[str, Tuple[str, Optional[str]]] = {}
    for arp in arp_entries:
        if arp.ip_address == box_ip or (box_mac and arp.mac_address == box_mac.lower()):
            continue
        if is_special_ip(arp.ip_address):
            continue
        if gateway_ip and arp.ip_address == gateway_ip:
            continue
        ag_name = adguard_mac_names.get(arp.mac_address) or adguard_ip_names.get(arp.ip_address)
        candidate_devices[arp.mac_address] = (arp.ip_address, ag_name)

    for ip in adguard_known_ips:
        if ip == box_ip or is_special_ip(ip) or (gateway_ip and ip == gateway_ip):
            continue
        if not any(entry[0] == ip for entry in candidate_devices.values()):
            synthetic_mac = f"ip-{ip.replace('.', '-')}"
            candidate_devices[synthetic_mac] = (ip, adguard_ip_names.get(ip))

    # 4. Synchronize with Database
    now = datetime.now(timezone.utc)
    snapshot_available = bool(raw_arp and raw_arp.strip())
    existing_devices = db.query(Device).all()
    has_changes = False

    # Prune routers, gateways, NetNest appliance, and obsolete test devices
    infrastructure_devices = [
        d for d in existing_devices
        if d.device_category in ("router", "gateway", "access_point")
        or (gateway_ip and d.ip_address == gateway_ip)
        or (box_ip and d.ip_address == box_ip)
        or (box_mac and d.network_identifier.lower() == box_mac.lower())
        or (d.name and any(kw in d.name.lower() for kw in ("router", "gateway", "netnest", "access point", "linux appliance")))
        or d.name in ("Test Pixel 9", "Test Device", "localhost", "ip6-allnodes", "ip6-allrouters")
        or d.network_identifier in ("00:11:22:33:44:55", "test-device-id")
        or (d.ip_address and (":" in d.ip_address or d.ip_address.startswith("127.")))
    ]
    for infra in infrastructure_devices:
        db.delete(infra)
        if infra in existing_devices:
            existing_devices.remove(infra)
        has_changes = True

    devices_by_mac = {d.network_identifier.lower(): d for d in existing_devices}
    devices_by_ip = {d.ip_address: d for d in existing_devices if d.ip_address}

    # Presence is derived from this scan only. When the ARP snapshot is
    # available we can trust it as the authoritative "connected now" set.
    # If the snapshot itself failed we must not mark everything offline.
    if snapshot_available:
        for existing in existing_devices:
            existing.is_online = False
            existing.presence_updated_at = now

    for candidate_mac, (ip, ag_name) in candidate_devices.items():
        dev = devices_by_mac.get(candidate_mac)
        if not dev and ip in devices_by_ip:
            dev = devices_by_ip[ip]
            if dev.network_identifier.startswith("ip-") and not candidate_mac.startswith("ip-"):
                dev.network_identifier = candidate_mac
                has_changes = True

        fp = classify_device(
            ip=ip,
            mac=candidate_mac,
            existing_device=dev,
            upnp_info=upnp_data.get(ip),
            mdns_info=mdns_data.get(ip),
            http_info=http_data.get(ip),
            dns_info=dns_data.get(ip),
            adguard_name=ag_name,
            gateway_ip=gateway_ip
        )

        # Routers, gateways, access points, and NetNest box must NEVER be shown as client devices
        if (
            fp.device_category in ("router", "gateway", "access_point")
            or (gateway_ip and ip == gateway_ip)
            or (box_ip and ip == box_ip)
            or (box_mac and candidate_mac.lower() == box_mac.lower())
            or (fp.name and any(kw in fp.name.lower() for kw in ("router", "gateway", "netnest", "access point", "linux appliance")))
        ):
            if dev:
                db.delete(dev)
                if dev in existing_devices:
                    existing_devices.remove(dev)
                has_changes = True
            continue

        if dev:
            dev.last_seen = now
            if snapshot_available:
                dev.is_online = True
                dev.presence_updated_at = now
            if dev.ip_address != fp.ip_address:
                dev.ip_address = fp.ip_address
                has_changes = True
            if fp.brand and dev.brand != fp.brand:
                dev.brand = fp.brand
                has_changes = True
            if fp.model and dev.model != fp.model:
                dev.model = fp.model
                has_changes = True
            if fp.device_category and dev.device_category != fp.device_category:
                dev.device_category = fp.device_category
                has_changes = True
            if fp.confidence_score and dev.confidence_score != fp.confidence_score:
                dev.confidence_score = fp.confidence_score
                has_changes = True

            # Update headline name and preserve custom rename
            if fp.custom_name and dev.custom_name != fp.custom_name:
                dev.custom_name = fp.custom_name
                dev.name = fp.custom_name
                has_changes = True
            elif not dev.custom_name and fp.model and dev.name != fp.model:
                dev.name = fp.model
                has_changes = True
        else:
            new_dev = Device(
                name=fp.name,
                custom_name=fp.custom_name,
                brand=fp.brand,
                model=fp.model,
                device_category=fp.device_category,
                confidence_score=fp.confidence_score,
                ip_address=fp.ip_address,
                network_identifier=candidate_mac,
                enabled=True,
                last_seen=now,
                is_online=snapshot_available,
                presence_updated_at=now if snapshot_available else None,
                created_at=now,
                updated_at=now
            )
            db.add(new_dev)
            devices_by_mac[candidate_mac] = new_dev
            devices_by_ip[fp.ip_address] = new_dev
            has_changes = True

    if snapshot_available or has_changes:
        db.commit()
        if has_changes:
            try:
                reconcile_policies(db)
            except Exception as e:
                logger.warning(f"Policy reconciliation after discovery failed: {e}")

    return (
        db.query(Device)
        .filter(Device.device_category.notin_(["router", "gateway", "access_point"]))
        .all()
    )
