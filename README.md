<p align="center">
  <img src="docs/04-DESIGN/logo/netnest-logo-symbol-512.png" width="88" alt="NetNest">
</p>

<h1 align="center">NetNest</h1>

<p align="center">
  Parental controls for the home network.<br>
  NetNest One sits on your LAN and filters DNS. The parent app decides who is blocked, and when.
</p>

<p align="center">
  <a href="https://vibedevs3.github.io/NetNest-Legal/terms.html">Terms</a>
  &nbsp;·&nbsp;
  <a href="https://vibedevs3.github.io/NetNest-Legal/privacy.html">Privacy</a>
</p>

---

## The parent app

Pair the box, add a child, assign their devices, and block the apps that eat the evening. Rules run on the box. The phone is the remote.

<p align="center">
  <img src="docs/readme/home-empty.png" width="200" alt="Home before a box is paired">
  &nbsp;
  <img src="docs/readme/connect.png" width="200" alt="Set a passcode for NetNest One">
  &nbsp;
  <img src="docs/readme/box.png" width="200" alt="NetNest One online, with firmware and LAN address">
</p>

<p align="center">
  <img src="docs/readme/home.png" width="200" alt="Home with the box connected and family profiles">
  &nbsp;
  <img src="docs/readme/children.png" width="200" alt="Children list with protection switches">
  &nbsp;
  <img src="docs/readme/child.png" width="200" alt="A child profile with blocked apps">
</p>

<p align="center">
  <img src="docs/readme/add-child.png" width="200" alt="Add a child profile">
  &nbsp;
  <img src="docs/readme/rule.png" width="200" alt="Block a website for a child">
  &nbsp;
  <img src="docs/readme/devices.png" width="200" alt="Devices on the home network">
</p>

<p align="center">
  <img src="docs/readme/device.png" width="200" alt="Device details for a phone">
  &nbsp;
  <img src="docs/readme/traffic.png" width="200" alt="Bedtime schedule and today's DNS traffic">
  &nbsp;
  <img src="docs/readme/more.png" width="200" alt="More: box, router DNS, and legal">
</p>

## What it does

Your existing router stays the router. NetNest One connects by Ethernet. You point the router DNS at the box once. After that, three layers decide each lookup:

1. **DNS** decides what is blocked. Ads, adult sites, and the domains behind apps such as YouTube, TikTok, Instagram, and games.
2. **Policy** decides who it applies to. Each child has a profile. Each phone, tablet, or PC is assigned to a child.
3. **Schedule** decides when. Bedtime can pause the open internet and still leave a bonus window.

The parent app is the control. The box is the filter. DNS history stays on the box.

## What is in the repo

| Piece | Role |
| --- | --- |
| Android app | Kotlin and Jetpack Compose. Home, Children, Devices, Activity, and More. |
| Box API | Python, FastAPI, and SQLite. Profiles, devices, policies, schedules, and activity. |
| DNS engine | AdGuard Home on the appliance. NetNest pushes the rules. |
| Parent account | Sign-in only. It does not store household DNS history. |

## For contributors

Product rules live in [`docs/00-START-HERE/PROJECT.md`](docs/00-START-HERE/PROJECT.md). The box API is under [`backend/`](backend/). The Android app is under [`android/`](android/).

NetNest does not replace the home router, and it does not claim to stop a VPN, Private DNS, or mobile data.
