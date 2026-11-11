# NetNest Box — Service Deployment & mDNS Auto-Discovery

## 1. Avahi mDNS Service Advertisement

To enable zero-configuration automatic discovery from the NetNest Android app on local Wi-Fi / LAN, deploy the Avahi service file on the NetNest Debian appliance:

```bash
# 1. Ensure avahi-daemon and avahi-utils are installed
sudo apt update && sudo apt install -y avahi-daemon avahi-utils

# 2. Copy the NetNest service definition and set proper permissions
sudo cp /opt/netnest/backend/deploy/netnest.service /etc/avahi/services/netnest.service
sudo chmod 644 /etc/avahi/services/netnest.service

# 3. Enable and restart the Avahi daemon
sudo systemctl enable avahi-daemon
sudo systemctl restart avahi-daemon

# 4. Open required firewall ports (if ufw or nftables is enabled)
# UDP 5353 for mDNS multicast traffic (224.0.0.251)
sudo ufw allow 5353/udp comment "mDNS auto-discovery"
# TCP 8000 for NetNest FastAPI backend
sudo ufw allow 8000/tcp comment "NetNest API"

# 5. Verify local service registration and resolve TXT records
avahi-browse -rt _netnest._tcp
```

### Advertised Parameters:
- **Service Type**: `_netnest._tcp`
- **Port**: `8000`
- **TXT Records**:
  - `name=NetNest One`
  - `version=1.0.0`
  - `api=/api/v1`

---

## 2. Network Environment & VirtualBox Requirements

1. **Bridged Networking Required**:
   When running the NetNest Box in a VirtualBox VM (as in local development and testing), the VM network adapter MUST be set to **Bridged Adapter** (e.g. attached to your physical Wi-Fi or Ethernet adapter).
   - **Do NOT use NAT**: NAT creates an isolated subnet and blocks UDP multicast packets (`224.0.0.251:5353`), preventing the Android device from receiving mDNS advertisements from the VM.
2. **Access Point (AP) Isolation**:
   Some home Wi-Fi routers feature "AP Isolation" or "Client Isolation", which blocks peer-to-peer multicast between wireless clients. If mDNS discovery fails to find the Box, the Android app provides an immediate **Manual IP Connection** fallback (`http://<box-ip>:8000/api/v1/`).
3. **Android Client Requirements**:
   The Android app requests `CHANGE_WIFI_MULTICAST_STATE` and acquires a `WifiManager.MulticastLock` during the 12-second scanning window to ensure the radio firmware receives multicast packets.

