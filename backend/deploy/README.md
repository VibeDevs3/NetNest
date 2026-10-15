# NetNest Box — Service Deployment & mDNS Auto-Discovery

## Avahi mDNS Service Advertisement

To enable zero-configuration automatic discovery from the NetNest Android app on local Wi-Fi / LAN, deploy the Avahi service file on the NetNest Debian appliance:

```bash
# 1. Ensure avahi-daemon is installed and running
sudo apt update && sudo apt install -y avahi-daemon

# 2. Copy the NetNest service definition
sudo cp /opt/netnest/backend/deploy/netnest.service /etc/avahi/services/netnest.service

# 3. Reload Avahi daemon
sudo systemctl restart avahi-daemon

# 4. Verify service registration
avahi-browse -r _netnest._tcp
```

### Advertised Parameters:
- **Service Type**: `_netnest._tcp`
- **Port**: `8000`
- **TXT Records**:
  - `name=NetNest Box`
  - `version=1.0.0`
  - `api=/api/v1`
