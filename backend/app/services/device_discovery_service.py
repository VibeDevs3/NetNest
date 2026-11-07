import os
import re
import time
import socket
import logging
import threading
import subprocess
import urllib.request
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import List, Optional, Set, Dict, Tuple
from concurrent.futures import ThreadPoolExecutor
from sqlalchemy import not_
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

# Comprehensive IEEE OUI dictionary for top consumer household electronics
VENDOR_OUIS: Dict[str, Tuple[str, str, str]] = {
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
    "00:05:f9": ("LG Electronics", "LG Device", "smart_tv"),
    "00:0e:9b": ("LG Electronics", "LG Device", "smart_tv"),
    "00:19:63": ("LG Electronics", "LG Device", "smart_tv"),
    "00:1c:62": ("LG Electronics", "LG Device", "smart_tv"),
    "00:22:a9": ("LG Electronics", "LG Device", "smart_tv"),
    "00:24:83": ("LG Electronics", "LG Device", "smart_tv"),
    "00:26:e2": ("LG Electronics", "LG Device", "smart_tv"),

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
    "00:cd:fe": ("Apple", "Apple Device", "smartphone"),
    "28:cf:e9": ("Apple", "Apple Device", "smartphone"),
    "40:6c:8f": ("Apple", "Apple Device", "smartphone"),
    "68:9c:70": ("Apple", "Apple Device", "smartphone"),
    "70:3e:ac": ("Apple", "Apple Device", "smartphone"),
    "84:38:35": ("Apple", "Apple Device", "smartphone"),
    "9c:20:7b": ("Apple", "Apple Device", "smartphone"),
    "a8:5b:78": ("Apple", "Apple Device", "smartphone"),
    "b8:17:c2": ("Apple", "Apple Device", "smartphone"),
    "c8:69:cd": ("Apple", "Apple Device", "smartphone"),
    "d0:81:7a": ("Apple", "Apple Device", "smartphone"),
    "e0:ac:cb": ("Apple", "Apple Device", "smartphone"),
    "f4:37:b7": ("Apple", "Apple Device", "smartphone"),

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
    "38:01:46": ("Samsung", "Samsung Device", "smartphone"),
    "40:40:a7": ("Samsung", "Samsung Device", "smartphone"),
    "5c:3a:45": ("Samsung", "Samsung Device", "smartphone"),
    "68:eb:ae": ("Samsung", "Samsung Device", "smartphone"),
    "80:5b:65": ("Samsung", "Samsung Device", "smartphone"),
    "90:f1:aa": ("Samsung", "Samsung Device", "smartphone"),
    "a0:b4:39": ("Samsung", "Samsung Device", "smartphone"),
    "b4:07:f9": ("Samsung", "Samsung Device", "smartphone"),
    "c4:73:1e": ("Samsung", "Samsung Device", "smartphone"),
    "d0:c1:b1": ("Samsung", "Samsung Device", "smartphone"),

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
    "20:34:fb": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "34:80:0d": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "58:41:20": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "74:23:44": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "98:fa:e3": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),
    "b0:41:1d": ("Xiaomi", "Xiaomi Smart Device", "smartphone"),

    # Sony (PlayStation 5, PlayStation 4, Bravia TV)
    "00:04:1f": ("Sony", "Sony PlayStation / Device", "gaming_console"),
    "f8:46:1b": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "70:9e:29": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "fc:0f:e6": ("Sony", "Sony PlayStation Console", "gaming_console"),
    "00:24:8d": ("Sony", "Sony Bravia Smart TV", "smart_tv"),
    "04:98:f3": ("Sony", "Sony Bravia Smart TV", "smart_tv"),
    "28:0d:fc": ("Sony", "Sony Device", "gaming_console"),
    "40:b8:37": ("Sony", "Sony Device", "gaming_console"),
    "58:c3:8b": ("Sony", "Sony Device", "gaming_console"),
    "78:c8:81": ("Sony", "Sony Device", "gaming_console"),
    "a8:e3:ee": ("Sony", "Sony Device", "gaming_console"),
    "d4:9a:20": ("Sony", "Sony Device", "gaming_console"),

    # Microsoft (Xbox Series X/S, Surface)
    "00:15:5d": ("Microsoft", "Microsoft Virtual / PC", "computer"),
    "7c:1e:52": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "28:18:78": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "dc:b4:c4": ("Microsoft", "Xbox Gaming Console", "gaming_console"),
    "60:45:bd": ("Microsoft", "Microsoft Surface PC", "computer"),
    "98:5f:d3": ("Microsoft", "Microsoft Surface PC", "computer"),
    "b4:ae:2b": ("Microsoft", "Microsoft Surface PC", "computer"),

    # Nintendo (Switch, Wii U)
    "00:1f:32": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "00:26:59": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "34:af:2c": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "58:2f:40": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "70:48:0f": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "78:a2:a0": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "8c:cd:e8": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "98:b6:e9": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "cc:fb:65": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "d8:6b:f7": ("Nintendo", "Nintendo Switch Console", "gaming_console"),
    "e0:e7:51": ("Nintendo", "Nintendo Switch Console", "gaming_console"),

    # Amazon (Echo, Fire TV, Kindle)
    "00:fc:8b": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "0c:47:c9": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "18:74:2e": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "34:d2:70": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "38:f7:3d": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "40:b4:cd": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "44:65:0d": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "48:a1:95": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "50:dc:e7": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "68:37:e9": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "68:54:fd": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "74:c2:46": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "84:d6:d0": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),
    "ac:63:be": ("Amazon", "Amazon Echo / Fire TV", "smart_speaker"),

    # Roku (Streaming Stick, Roku TV)
    "00:0d:4b": ("Roku", "Roku Streaming Device", "smart_tv"),
    "08:05:81": ("Roku", "Roku Streaming Device", "smart_tv"),
    "10:59:32": ("Roku", "Roku Streaming Device", "smart_tv"),
    "20:82:c0": ("Roku", "Roku Streaming Device", "smart_tv"),
    "2c:aa:8e": ("Roku", "Roku Streaming Device", "smart_tv"),
    "84:ea:99": ("Roku", "Roku Streaming Device", "smart_tv"),
    "b0:a7:37": ("Roku", "Roku Streaming Device", "smart_tv"),
    "cc:6d:a0": ("Roku", "Roku Streaming Device", "smart_tv"),
    "d8:31:34": ("Roku", "Roku Streaming Device", "smart_tv"),

    # Raspberry Pi
    "dc:a6:32": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "e4:5f:01": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "b8:27:eb": ("Raspberry Pi", "Raspberry Pi", "computer"),
    "28:cd:c1": ("Raspberry Pi", "Raspberry Pi", "computer"),

    # Printers (HP, Canon, Epson)
    "00:1e:0b": ("HP", "HP Smart Printer", "printer"),
    "00:23:7d": ("HP", "HP Smart Printer", "printer"),
    "00:25:b3": ("HP", "HP Smart Printer", "printer"),
    "10:1f:74": ("HP", "HP Smart Printer", "printer"),
    "18:60:24": ("HP", "HP Smart Printer", "printer"),
    "30:e1:71": ("HP", "HP Smart Printer", "printer"),
    "00:00:85": ("Canon", "Canon Smart Printer", "printer"),
    "00:1e:8f": ("Canon", "Canon Smart Printer", "printer"),
    "18:0c:ac": ("Canon", "Canon Smart Printer", "printer"),
    "00:00:48": ("Epson", "Epson Smart Printer", "printer"),
    "00:26:ab": ("Epson", "Epson Smart Printer", "printer"),

    # Networking infrastructure fallback markers
    "80:9f:e4": ("Tenda", "Tenda Wi-Fi Router", "router"),
    "00:1a:2b": ("Cisco", "Network Switch / Appliance", "router"),
    "ec:8a:c4": ("Smart Device", "Smart Media Device", "iot_device"),
    "b4:2e:99": ("Smart Device", "Smart Home Device", "iot_device"),
}

# --- Passive DHCP Option Sniffing Cache & Listener ---
DHCP_SNIFFED_CLIENTS: Dict[str, Tuple[str, Optional[str], Optional[str], float]] = {}
_DHCP_SNIFFER_STARTED = False
_DHCP_LOCK = threading.Lock()

def parse_dhcp_packet(data: bytes) -> Optional[Tuple[str, str, Optional[str], Optional[str]]]:
    """
    Parses a standard DHCP packet (RFC 2131).
    Returns (mac_address, client_ip, hostname, vendor_class) or None.
    """
    if len(data) < 240 or data[236:240] != b"\x63\x82\x53\x63":
        return None

    raw_mac = data[28:34]
    mac = ":".join(f"{b:02x}" for b in raw_mac).lower()
    if not MAC_REGEX.match(mac) or mac == "00:00:00:00:00:00":
        return None

    ciaddr = socket.inet_ntoa(data[12:16])
    yiaddr = socket.inet_ntoa(data[16:20])
    ip = yiaddr if yiaddr != "0.0.0.0" else ciaddr

    hostname = None
    vendor_class = None

    idx = 240
    while idx < len(data):
        opt = data[idx]
        if opt == 255:
            break
        if opt == 0:
            idx += 1
            continue
        if idx + 1 >= len(data):
            break
        opt_len = data[idx + 1]
        val_start = idx + 2
        val_end = val_start + opt_len
        if val_end > len(data):
            break
        opt_val = data[val_start:val_end]
        if opt == 12:  # Host Name
            hostname = opt_val.decode("utf-8", errors="ignore").strip()
        elif opt == 60:  # Vendor Class Identifier
            vendor_class = opt_val.decode("utf-8", errors="ignore").strip()
        idx = val_end

    return (mac, ip, hostname, vendor_class)

def _passive_dhcp_sniffer_thread():
    """Background listener on UDP port 67 capturing DHCP broadcast packets."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        if hasattr(socket, "SO_BROADCAST"):
            sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        sock.bind(("0.0.0.0", 67))
        sock.settimeout(2.0)
        while True:
            try:
                data, _ = sock.recvfrom(4096)
                parsed = parse_dhcp_packet(data)
                if parsed:
                    mac, ip, hostname, vendor_class = parsed
                    if hostname or vendor_class:
                        with _DHCP_LOCK:
                            DHCP_SNIFFED_CLIENTS[mac] = (ip, hostname, vendor_class, time.time())
            except socket.timeout:
                continue
            except Exception:
                time.sleep(1.0)
    except Exception as e:
        logger.debug(f"Passive DHCP sniffer could not bind port 67: {e}")
    finally:
        sock.close()

def start_passive_dhcp_sniffer() -> None:
    """Spawns the background passive DHCP sniffer daemon once."""
    global _DHCP_SNIFFER_STARTED
    with _DHCP_LOCK:
        if not _DHCP_SNIFFER_STARTED:
            _DHCP_SNIFFER_STARTED = True
            t = threading.Thread(target=_passive_dhcp_sniffer_thread, daemon=True, name="NetNestDHCPSniffer")
            t.start()

# --- 1. Tier 1: SSDP / UPnP XML Descriptors ---
def probe_upnp_devices(timeout: float = 1.8) -> Dict[str, Dict]:
    """Broadcasts SSDP M-SEARCH for all devices and parses UPnP XML descriptors."""
    results = {}
    locations = {}
    targets = [
        'ssdp:all',
        'upnp:rootdevice',
        'urn:schemas-upnp-org:device:MediaRenderer:1'
    ]

    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM, socket.IPPROTO_UDP)
    try:
        sock.settimeout(timeout)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.bind(('', 0))
        for target in targets:
            m_search = (
                f'M-SEARCH * HTTP/1.1\r\n'
                f'HOST: 239.255.255.250:1900\r\n'
                f'MAN: "ssdp:discover"\r\n'
                f'MX: 1\r\n'
                f'ST: {target}\r\n\r\n'
            ).encode('utf-8')
            try:
                sock.sendto(m_search, ('239.255.255.250', 1900))
            except Exception:
                pass

        start_time = time.time()
        while time.time() - start_time < timeout:
            try:
                data, addr = sock.recvfrom(65507)
                ip = addr[0]
                text = data.decode('utf-8', errors='ignore')
                for line in text.splitlines():
                    if line.upper().startswith('LOCATION:'):
                        loc = line.split(':', 1)[1].strip()
                        locations[ip] = loc
            except socket.timeout:
                break
            except Exception:
                break
    except Exception as e:
        logger.debug(f"SSDP discovery error: {e}")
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
                dt = root.find('.//{*}deviceType')

                manufacturer = mf.text.strip() if mf is not None and mf.text else None
                model_name = md.text.strip() if md is not None and md.text else None
                model_number = mn.text.strip() if mn is not None and mn.text else None
                friendly_name = fn.text.strip() if fn is not None and fn.text else None
                device_type = dt.text.strip() if dt is not None and dt.text else None

                # Discard software/firmware version strings (e.g. "6.5.3", "1.0.0") falsely returned as modelNumber
                if model_number and (re.match(r"^\d+(\.\d+)+$", model_number) or (len(model_number) < 6 and "." in model_number)):
                    model_number = None

                chosen_model = None
                if friendly_name and not friendly_name.lower().startswith("http") and not friendly_name.lower().startswith("uuid:"):
                    chosen_model = friendly_name
                elif model_name:
                    chosen_model = model_name
                elif model_number:
                    chosen_model = model_number

                category = "iot_device"
                if device_type and "MediaRenderer" in device_type:
                    category = "smart_tv"
                elif (chosen_model and "tv" in chosen_model.lower()) or (model_name and "tv" in model_name.lower()):
                    category = "smart_tv"

                results[ip] = {
                    "manufacturer": manufacturer,
                    "model_name": chosen_model,
                    "model_number": model_number,
                    "friendly_name": friendly_name,
                    "category": category
                }
        except Exception as e:
            logger.debug(f"Failed to fetch UPnP XML for {ip}: {e}")

    return results

# --- 2. Tier 2: mDNS / Bonjour Universal Service Harvesting ---
def harvest_mdns_services(ips: List[str], timeout: float = 3.0) -> Dict[str, Dict]:
    """Harvests mDNS service and TXT records across all discovered services."""
    results: Dict[str, Dict] = {}
    
    try:
        cmd = ["timeout", str(int(timeout)), "avahi-browse", "-a", "-t", "-r", "-p"]
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout + 1)
        if proc.stdout:
            for line in proc.stdout.splitlines():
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

                    txt_attrs = {}
                    for item in txt_field.split('" "'):
                        item = item.strip('"')
                        if "=" in item:
                            k, v = item.split("=", 1)
                            txt_attrs[k.strip().lower()] = v.strip()

                    txt_model = (
                        txt_attrs.get("given_name")
                        or txt_attrs.get("name")
                        or txt_attrs.get("model")
                        or txt_attrs.get("md")
                        or txt_attrs.get("model_name")
                        or txt_attrs.get("ty")
                    )

                    if txt_model and not results[ip].get("model"):
                        results[ip]["model"] = txt_model
                        m_low = txt_model.lower()
                        if "pixel" in m_low:
                            results[ip]["brand"] = "Google"
                            results[ip]["category"] = "smartphone"
                        elif "iphone" in m_low or "appletv" in m_low or "ipad" in m_low or "mac" in m_low:
                            results[ip]["brand"] = "Apple"
                            if "iphone" in m_low:
                                results[ip]["category"] = "smartphone"
                            elif "ipad" in m_low:
                                results[ip]["category"] = "tablet"
                            elif "appletv" in m_low:
                                results[ip]["category"] = "smart_tv"
                            else:
                                results[ip]["category"] = "computer"
                        elif "galaxy" in m_low:
                            results[ip]["brand"] = "Samsung"
                            results[ip]["category"] = "smartphone"

                    txt_fn = txt_attrs.get("fn") or txt_attrs.get("friendly_name")
                    if txt_fn and not results[ip].get("friendly_name"):
                        results[ip]["friendly_name"] = txt_fn

                    txt_mf = txt_attrs.get("manufacturer") or txt_attrs.get("mf")
                    if txt_mf and not results[ip].get("brand"):
                        results[ip]["brand"] = txt_mf

                    if "_adb._tcp" in service_type:
                        results[ip]["category"] = "smartphone"
                        if not results[ip].get("brand"):
                            results[ip]["brand"] = "Google" if "pixel" in line.lower() else "Android"
                    elif "AirPlay" in service_type or "_airplay" in service_type:
                        results[ip]["category"] = "smart_tv"
                    elif "_googlecast" in service_type:
                        results[ip]["category"] = "smart_tv"
                        results[ip]["brand"] = "Google"
                    elif "_spotify-connect" in service_type:
                        if "TV" in line or "webOS" in line:
                            results[ip]["category"] = "smart_tv"
                        elif "Desktop" in line:
                            results[ip]["category"] = "computer"
                        else:
                            results[ip]["category"] = "smart_speaker"
                    elif "_printer" in service_type or "_ipp" in service_type or "_pdl-datastream" in service_type:
                        results[ip]["category"] = "printer"
    except Exception as e:
        logger.debug(f"avahi-browse scan skipped: {e}")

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

# --- 3. Tier 3: NetBIOS Node Status Prober ---
def probe_netbios_names(ips: List[str], timeout: float = 0.8) -> Dict[str, Dict]:
    """Queries NetBIOS Node Status (UDP port 137) to discover Windows PC computer names."""
    results: Dict[str, Dict] = {}
    if not ips:
        return results

    query = (
        b"\x13\x37\x00\x00\x00\x01\x00\x00\x00\x00\x00\x00"
        b"\x20CKAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA\x00"
        b"\x00\x21\x00\x01"
    )

    def probe_one(ip: str) -> Optional[Tuple[str, str]]:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        try:
            sock.settimeout(timeout)
            sock.sendto(query, (ip, 137))
            data, _ = sock.recvfrom(1024)
            if len(data) > 57:
                num_names = data[56]
                offset = 57
                for _ in range(num_names):
                    if offset + 18 <= len(data):
                        raw_name = data[offset:offset+15].decode("latin-1", errors="ignore").strip()
                        name_type = data[offset+15]
                        if name_type == 0x00 and raw_name and not raw_name.startswith("__MSBROWSE__") and not raw_name.startswith("WORKGROUP"):
                            return (ip, raw_name)
                        offset += 18
        except Exception:
            pass
        finally:
            sock.close()
        return None

    try:
        with ThreadPoolExecutor(max_workers=min(len(ips), 8)) as executor:
            for res in executor.map(probe_one, ips):
                if res:
                    ip, comp_name = res
                    results[ip] = {
                        "brand": "Microsoft",
                        "model": f"{comp_name} (Windows PC)",
                        "category": "computer",
                        "computer_name": comp_name
                    }
    except Exception as e:
        logger.debug(f"NetBIOS probing error: {e}")

    return results

# --- 4. Tier 4: HTTP Web GUI Banner Prober ---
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

# --- 5. Tier 5: Passive DNS Telemetry via AdGuard Home ---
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

# --- 6. Classification Engine ---
def classify_device(
    ip: str,
    mac: str,
    existing_device: Optional[Device],
    upnp_info: Optional[Dict],
    mdns_info: Optional[Dict],
    http_info: Optional[Dict],
    dns_info: Optional[Dict],
    adguard_name: Optional[str],
    gateway_ip: Optional[str],
    netbios_info: Optional[Dict] = None,
    dhcp_info: Optional[Tuple[str, Optional[str], Optional[str]]] = None
) -> DeviceFingerprint:
    last_octet = ip.split(".")[-1] if ip else ""
    is_gateway = (gateway_ip and ip == gateway_ip) or (ip and ip.endswith(".1"))

    brand: Optional[str] = None
    model: Optional[str] = None
    category: str = "generic"
    confidence: float = 0.0

    # 1. UPnP / SSDP Check (Highest Confidence: 1.0)
    if upnp_info:
        brand = upnp_info.get("manufacturer") or brand
        mn = upnp_info.get("model_number")
        if mn and (re.match(r"^\d+(\.\d+)+$", mn.strip()) or (len(mn.strip()) < 6 and "." in mn)):
            mn = None
        raw_model = mn or upnp_info.get("model_name") or upnp_info.get("friendly_name")
        if raw_model:
            model = raw_model
        category = upnp_info.get("category", category)
        confidence = 1.0
        if is_gateway:
            category = "router"
        elif any("tv" in (upnp_info.get(k) or "").lower() for k in ("model_name", "friendly_name", "model_number")):
            category = "smart_tv"
        elif category == "generic":
            category = "iot_device"

    # 2. mDNS / Bonjour Check (High Confidence: 0.95)
    if not model and mdns_info:
        brand = mdns_info.get("brand") or brand
        model = mdns_info.get("model") or mdns_info.get("friendly_name")
        category = mdns_info.get("category", category)
        confidence = 0.95
    elif mdns_info:
        if not brand and mdns_info.get("brand"):
            brand = mdns_info.get("brand")

    # 3. Passive DHCP Option Check (Confidence: 0.92)
    if not model and dhcp_info:
        _, dhcp_host, dhcp_vendor = dhcp_info
        if dhcp_host and not is_auto_generated_name(dhcp_host):
            model = dhcp_host
            confidence = 0.92
            h_low = dhcp_host.lower()
            if "pixel" in h_low:
                brand = "Google"
                category = "smartphone"
            elif "galaxy" in h_low:
                brand = "Samsung"
                category = "smartphone"
            elif "iphone" in h_low or "ipad" in h_low:
                brand = "Apple"
                category = "smartphone" if "iphone" in h_low else "tablet"
        if dhcp_vendor:
            v_low = dhcp_vendor.lower()
            if "android" in v_low:
                brand = brand or "Android"
                category = "smartphone"
            elif "msft" in v_low:
                brand = brand or "Microsoft"
                category = "computer"

    # 4. NetBIOS Node Status Check (Confidence: 0.90)
    if not model and netbios_info:
        brand = netbios_info.get("brand") or brand
        model = netbios_info.get("model")
        category = netbios_info.get("category", category)
        confidence = 0.90

    # 5. HTTP Signature Check (Confidence: 0.88)
    if not model and http_info:
        brand = http_info.get("brand") or brand
        model = http_info.get("model")
        category = http_info.get("category", category)
        confidence = 0.88

    # 6. AdGuard DHCP Client Name (Confidence: 0.85)
    if not model and adguard_name and not is_auto_generated_name(adguard_name):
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

    # 7. Passive DNS Telemetry (Confidence: 0.80)
    if not model and dns_info:
        brand = dns_info.get("brand")
        model = dns_info.get("model")
        category = dns_info.get("category", category)
        confidence = 0.80

    # 8. Hostname Check from mDNS / DNS (Confidence: 0.75)
    hostname = mdns_info.get("hostname") if mdns_info else None
    if not model and hostname and not is_auto_generated_name(hostname):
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
        elif "pc" in hn_lower or "desktop" in hn_lower or "laptop" in hn_lower:
            model = f"{hostname} (Desktop PC)"
            category = "computer"
            confidence = 0.75
        else:
            model = hostname
            confidence = 0.70

    # 9. Gateway Fallback
    if is_gateway:
        category = "router"
        if not model:
            brand = "Router"
            model = "Wi-Fi Router (Gateway)"
            confidence = 0.70
        elif "gateway" not in model.lower():
            model = f"{model} (Gateway)"

    # 10. Comprehensive OUI Lookup (Confidence: 0.70)
    oui = mac[:8].lower()
    if not model and oui in VENDOR_OUIS:
        v_brand, v_name, v_cat = VENDOR_OUIS[oui]
        brand = v_brand
        model = f"{v_name} (.{last_octet})"
        category = v_cat
        confidence = 0.70
    elif oui in VENDOR_OUIS and not brand:
        brand = VENDOR_OUIS[oui][0]

    # 10.5 Sticky High-Confidence Fingerprint Memory
    # If the device was previously classified with high confidence (e.g. mDNS/UPnP/DHCP)
    # and has a real model, retain that model instead of degrading to randomized/generic fallback!
    if not model and existing_device and existing_device.model and not is_auto_generated_name(existing_device.model):
        model = existing_device.model
        brand = existing_device.brand or brand
        category = existing_device.device_category or category
        confidence = existing_device.confidence_score or 0.85

    # 11. Randomized MAC Check (Confidence: 0.40)
    if not model:
        try:
            first_byte = int(mac.split(":")[0], 16)
            if first_byte & 0x02 != 0:
                model = f"Mobile Device (.{last_octet})"
                category = "smartphone"
                confidence = 0.40
        except Exception:
            pass

    # 12. Final Fallback (Confidence: 0.20)
    if not model:
        model = f"Device (.{last_octet})"
        confidence = 0.20

    # Build clean headline name
    if brand and model:
        if model.lower().startswith(brand.lower()) or brand.lower() in model.lower():
            effective_name = model
        else:
            effective_name = f"{brand} {model}"
    else:
        effective_name = model or brand or f"Device (.{last_octet})"

    custom_name = existing_device.custom_name if existing_device else None
    if custom_name and is_auto_generated_name(custom_name):
        custom_name = None

    # If user previously assigned a genuine custom name, keep it as headline
    if custom_name:
        effective_name = custom_name
    elif existing_device and existing_device.name and not is_auto_generated_name(existing_device.name):
        if existing_device.name != model and existing_device.name != effective_name:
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
    if not name or name.strip() in ("", "none", "Unknown Device", "Wi-Fi Router (Gateway)", "Test Device", "Test Pixel 9"):
        return True
    n = name.strip()
    # Software version numbers falsely grabbed from headers/UPnP (e.g. 6.5.3, 1.0.0, 14.2)
    if re.match(r"^\d+(\.\d+)+$", n):
        return True
    # Auto-generated prefixes
    if n.startswith("Device (") or n.startswith("Mobile Device (") or n.startswith("Mobile Phone ("):
        return True
    if n.startswith("Android Phone (") or n.startswith("Android ("):
        return True
    if n.startswith("Xiaomi Mi Device (") or n.startswith("Xiaomi Device (") or n.startswith("Xiaomi Smart Device ("):
        return True
    if n.startswith("Apple Device (") or n.startswith("Smart Device ("):
        return True
    if n.startswith("Desktop / Laptop PC ("):
        return True
    if AUTO_GENERATED_NAME_REGEX.match(n):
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

    # Start non-blocking passive DHCP broadcast sniffer if not already active
    try:
        start_passive_dhcp_sniffer()
    except Exception as e:
        logger.debug(f"Failed to start passive DHCP sniffer: {e}")

    # Trigger active Layer 2 ARP resolution so /proc/net/arp is fresh
    if arp_content is None:
        sweep_subnet_arp(box_ip)

    # 1. Ingest ARP table
    raw_arp = arp_content if arp_content is not None else read_proc_net_arp()
    arp_entries = parse_arp_table(raw_arp)

    # 2. Query AdGuard Home client names (friendly aliases)
    adguard_ip_names: Dict[str, str] = {}
    adguard_mac_names: Dict[str, str] = {}

    if client is not None:
        try:
            clients_resp = client.get_clients()
            for auto_c in getattr(clients_resp, "auto_clients", []):
                if auto_c.ip and auto_c.name and not is_special_ip(auto_c.ip):
                    adguard_ip_names[auto_c.ip] = auto_c.name
            for c in getattr(clients_resp, "clients", []):
                for cid in getattr(c, "ids", []):
                    if MAC_REGEX.match(cid):
                        adguard_mac_names[cid.lower()] = c.name
                    elif not is_special_ip(cid) and c.name:
                        adguard_ip_names[cid] = c.name
        except Exception as e:
            logger.warning(f"AdGuard client discovery failed: {e}")

    # Active IP address collection for multi-vector probing
    active_ips: List[str] = [
        arp.ip_address for arp in arp_entries
        if arp.ip_address != box_ip and not is_special_ip(arp.ip_address)
    ]

    # 3. Multi-Protocol Ingestion (SSDP, mDNS, NetBIOS, HTTP, DNS Telemetry)
    upnp_data = probe_upnp_devices()
    mdns_data = harvest_mdns_services(active_ips)
    netbios_data = probe_netbios_names(active_ips)
    http_data = probe_http_titles(active_ips)
    dns_data = harvest_dns_telemetry(client)

    # Map candidate identities: MAC -> (IP, data)
    # Strict rule: candidates MUST possess a real hardware Layer 2 MAC address.
    candidate_devices: Dict[str, Tuple[str, Optional[str]]] = {}
    for arp in arp_entries:
        if arp.ip_address == box_ip or (box_mac and arp.mac_address == box_mac.lower()):
            continue
        if is_special_ip(arp.ip_address):
            continue
        if gateway_ip and arp.ip_address == gateway_ip:
            continue
        if not MAC_REGEX.match(arp.mac_address) or arp.mac_address == "00:00:00:00:00:00":
            continue
        ag_name = adguard_mac_names.get(arp.mac_address) or adguard_ip_names.get(arp.ip_address)
        candidate_devices[arp.mac_address] = (arp.ip_address, ag_name)

    # 4. Synchronize with Database
    now = datetime.now(timezone.utc)
    snapshot_available = bool(raw_arp and raw_arp.strip())
    existing_devices = db.query(Device).all()
    has_changes = False

    # Self-heal legacy auto-generated or corrupted custom_names and headline names in DB
    for existing in existing_devices:
        if existing.custom_name and is_auto_generated_name(existing.custom_name):
            existing.custom_name = None
            has_changes = True

        # Upgrade existing headline name if it is a software version or auto-generated
        if is_auto_generated_name(existing.name) or (existing.name and re.match(r"^\d+(\.\d+)+$", existing.name)):
            better_name = None
            if existing.brand and existing.model and not is_auto_generated_name(existing.model):
                brand_words = [w.lower() for w in existing.brand.split()]
                if any(w in existing.model.lower() for w in brand_words):
                    better_name = existing.model
                else:
                    better_name = f"{existing.brand} {existing.model}"
            elif existing.model and not is_auto_generated_name(existing.model) and not re.match(r"^\d+(\.\d+)+$", existing.model):
                better_name = existing.model
            elif existing.brand:
                last_oct = existing.ip_address.split(".")[-1] if existing.ip_address else ""
                better_name = f"{existing.brand} Device (.{last_oct})"

            if better_name and existing.name != better_name:
                existing.name = better_name
                has_changes = True

    # Prune routers, gateways, NetNest appliance, synthetic phantom devices, obsolete test devices,
    # and unassigned low-confidence ghost devices that are offline
    phantom_and_infra_devices = [
        d for d in existing_devices
        if d.device_category in ("router", "gateway", "access_point")
        or (gateway_ip and d.ip_address == gateway_ip)
        or (box_ip and d.ip_address == box_ip)
        or (box_mac and d.network_identifier.lower() == box_mac.lower())
        or (d.name and any(kw in d.name.lower() for kw in ("router", "gateway", "netnest", "access point", "linux appliance")))
        or d.name in ("Test Pixel 9", "Test Device", "localhost", "ip6-allnodes", "ip6-allrouters", "none")
        or d.network_identifier.startswith("ip-")
        or not MAC_REGEX.match(d.network_identifier)
        or d.network_identifier in ("00:11:22:33:44:55", "test-device-id")
        or (d.ip_address and (":" in d.ip_address or d.ip_address.startswith("127.")))
        or (
            not d.is_online
            and not d.profile_id
            and not d.override_policy_id
            and not d.custom_name
            and is_auto_generated_name(d.name)
            and (d.confidence_score or 0) <= 0.40
        )
    ]
    for junk in phantom_and_infra_devices:
        db.delete(junk)
        if junk in existing_devices:
            existing_devices.remove(junk)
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

        dhcp_cached = DHCP_SNIFFED_CLIENTS.get(candidate_mac.lower())
        fp = classify_device(
            ip=ip,
            mac=candidate_mac,
            existing_device=dev,
            upnp_info=upnp_data.get(ip),
            mdns_info=mdns_data.get(ip),
            http_info=http_data.get(ip),
            dns_info=dns_data.get(ip),
            adguard_name=ag_name,
            gateway_ip=gateway_ip,
            netbios_info=netbios_data.get(ip),
            dhcp_info=dhcp_cached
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
            should_update_classification = (
                not dev.confidence_score
                or fp.confidence_score >= (dev.confidence_score - 0.05)
                or (not is_auto_generated_name(fp.model) and is_auto_generated_name(dev.model))
            )

            if should_update_classification:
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
                elif not dev.custom_name and fp.name and dev.name != fp.name:
                    dev.name = fp.name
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
        .filter(not_(Device.network_identifier.like("ip-%")))
        .all()
    )
