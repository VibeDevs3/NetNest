<p align="center">
  <img src="docs/04-DESIGN/logo/netnest-logo-symbol-512.png" width="96" alt="NetNest">
</p>

<h1 align="center">NetNest</h1>

<p align="center">
  <strong>Parental controls for the network you already have.</strong><br>
  NetNest One connects to the home router and filters DNS.<br>
  The Android app is how a parent sets the rules.
</p>

<p align="center">
  <a href="https://vibedevs3.github.io/NetNest-Legal/terms.html">Terms</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://vibedevs3.github.io/NetNest-Legal/privacy.html">Privacy</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="docs/00-START-HERE/PROJECT.md">Product rules</a>
</p>

---

NetNest does not replace the router. The router still does Wi-Fi, DHCP, and NAT. You point that router’s DNS at NetNest One. From then on, lookups from phones, tablets, PCs, and consoles on that Wi-Fi are decided on the box.

The parent signs in on Android. Child profiles, device assignment, app blocks, website rules, and bedtime live on the box. DNS history stays there too. The cloud account is sign-in, not a copy of what the kids opened.

## Product

### Pair the box

The first screen is empty until a NetNest One is paired. Search finds the box on the LAN. The parent sets an 8-character passcode. That passcode is the box session. It is stored on the appliance, not in the parent account.

| | |
| --- | --- |
| <img src="docs/readme/home-empty.png" width="240" alt="Home before a box is paired"> | **No box yet.** Home asks for one action: pair a box. |
| <img src="docs/readme/connect.png" width="240" alt="Create the NetNest One passcode"> | **Secure the appliance.** The passcode protects the rules. |
| <img src="docs/readme/box.png" width="240" alt="NetNest One profile, online"> | **The box, as a device.** Name, firmware, LAN address, DNS port, and the router guide. |

### Run the house from Home

Home is the parent’s status page: the box, whether filtering is on, a short pause, the children, bedtime, and today’s DNS traffic.

| | |
| --- | --- |
| <img src="docs/readme/home.png" width="240" alt="Home with family profiles and a DNS leak warning"> | **Connected.** The box, a pause, and each child. If the router still hands out a second DNS that is not NetNest, Home says so. |
| <img src="docs/readme/traffic.png" width="240" alt="Bedtime schedule and DNS traffic"> | **Today.** Bedtime for a child, queries, and how many were blocked. |

### Children, apps, and sites

A child is a profile: name, age stage, devices, and rules. DNS protection is one switch. Apps such as YouTube, TikTok, Instagram, and games are blocked by the domains they use. A parent can also block or allow a single site.

| | |
| --- | --- |
| <img src="docs/readme/children.png" width="240" alt="Children list"> | **Every child.** Age, devices, bedtime, and the protection switch. |
| <img src="docs/readme/add-child.png" width="240" alt="Create a child profile"> | **Create a profile.** Avatar, name, age stage, and which devices belong to them. |
| <img src="docs/readme/child.png" width="240" alt="Child profile with blocked apps"> | **One child.** Devices, the Kids app, and the apps that are blocked. |
| <img src="docs/readme/rule.png" width="240" alt="Block a domain"> | **One site.** Block or allow a domain without turning the whole category off. |

### Devices

Anything that shows up on the home network can be assigned to a child. Unassigned devices are not covered by that child’s rules.

| | |
| --- | --- |
| <img src="docs/readme/devices.png" width="240" alt="Device list"> | **Who is online.** Assign a device, or see which child already owns it. |
| <img src="docs/readme/device.png" width="240" alt="Device details"> | **One device.** Model, IP, MAC, and the child it follows. |

### More

The parent account, the box, router DNS, and the legal pages.

<img src="docs/readme/more.png" width="240" alt="More screen">

## How a lookup is decided

Three layers, in order. A later layer can only narrow what an earlier layer already allows.

```text
Internet
   |
Existing home router          Wi-Fi, DHCP, NAT
   |
   +-- phones, tablets, PCs, consoles
   |
   +-- Ethernet --> NetNest One
                       |
                       |  1. DNS        what is blocked
                       |  2. Policy     which child
                       |  3. Schedule   bedtime and bonus time
                       |
                       +-- AdGuard Home
                       +-- FastAPI + SQLite
```

The Android app talks to the box on the LAN. It keeps a local copy so a screen can still open from the last successful sync. Writes go to the box first.

## What a parent can do

- Pair NetNest One and protect it with a passcode.
- Create a child, pick an age stage, and assign their devices.
- Turn DNS protection on or off per child.
- Block apps and games by the services they use, or block a single domain.
- Set a bedtime and grant a short bonus window.
- Pause protection for the house for 15 minutes, 30 minutes, or 1 hour.
- See today’s queries and which devices are online.
- Point the router at the box, and see when a second DNS would let apps around it.

## What it will not do

- It will not replace the router.
- It will not stop a VPN, Android Private DNS, or mobile data. Those paths never ask the box.
- If both router DNS addresses are NetNest One, lookups stop while the box is unplugged. The WAN line is still up. There is no second resolver on another machine.

## Privacy

DNS history, device identity, child profiles, rules, and schedules stay on the box. The box keeps activity for about 30 days. The parent account stores sign-in identity, not the household’s lookup log. Details are in the [Privacy Policy](https://vibedevs3.github.io/NetNest-Legal/privacy.html).

## Repository

| Path | What it is |
| --- | --- |
| [`android/`](android/) | Parent app. Kotlin, Jetpack Compose, Material 3. |
| [`backend/`](backend/) | Box API. Python, FastAPI, SQLite, Alembic. |
| [`docs/00-START-HERE/`](docs/00-START-HERE/) | Product rules. Read this before changing behavior. |
| [`docs/02-ARCHITECTURE/DNS.md`](docs/02-ARCHITECTURE/DNS.md) | How filtering is wired to AdGuard Home. |
| [`public/`](public/) | Terms and Privacy source. Published from [NetNest-Legal](https://github.com/VibeDevs3/NetNest-Legal). |
| [`scripts/deploy_backend.py`](scripts/deploy_backend.py) | Copies the API onto the appliance and restarts `netnest-backend`. |

The box also runs AdGuard Home. NetNest compiles child, device, and schedule state into AdGuard rules. A timer pulls the query log back into the box about every 30 seconds.

## Develop

**Box API.** Python 3.11 or newer.

```bash
cd backend
python -m venv .venv
.venv\Scripts\activate
pip install -e ".[dev]"
copy .env.example .env
alembic upgrade head
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
pytest -q
```

On macOS or Linux, activate with `source .venv/bin/activate` and copy the env file with `cp`.

**Android.** Open `android/` in Android Studio, or from that directory:

```bash
gradlew :app:assembleDebug
gradlew :app:testDebugUnitTest
```

The app discovers the box on the LAN with mDNS (`_netnest._tcp`), then uses the passcode session for the API.

## License and contact

NetNest is built by VibeDevs3.

- Support: support@netnest.app
- Privacy: privacy@netnest.app
- Legal: legal@netnest.app
