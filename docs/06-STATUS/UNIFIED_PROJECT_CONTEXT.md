# Unified Project Context

## 1. Product Identity
**NetNest** is a self-hosted parental network guardian. It is a local appliance (NetNest Box) connected to the existing home router via LAN, acting as the authoritative DNS server and policy engine for the network. It does NOT replace the primary router (which handles Wi-Fi, DHCP, NAT).

## 2. Core Architecture: Hybrid Local-First
NetNest operates on a **Hybrid Local-First** architecture (ADR-015):
- **NetNest Box (Local):** Provides autonomous enforcement, DNS evaluation, schedules, and activity logging. It continues functioning during internet outages.
- **NetNest Cloud:** Responsible strictly for user identity, remote pairing, subscriptions, and telemetry. Implementation of the Cloud layer is pending (Phase 13).
- **Android App:** The primary management interface. Connects to the local Box API when on the same network.

## 3. The Three Layers of Protection
The mental model follows a strict parent-friendly hierarchy (WHAT, WHO, WHEN):
- **Layer 1: DNS-Based Blocking (WHAT):** Core domain and category filtering (powered by AdGuard Home).
- **Layer 2: Policy-Based Blocking (WHO):** Assigning devices to profiles (children), applying policies, overrides, and rules to specific individuals.
- **Layer 3: Schedule-Based Blocking (WHEN):** Time-bound constraints (e.g., Bedtime, Homework) that integrate into the policy evaluator.
- *(Note: Activity logging and System Health are observability features, not a 4th layer of protection).*

## 4. Brand and UI/UX Strategy
- **Logo:** NetNest Shield Check (Violet shield, Coral check). Meaning: A protected home network.
- **Colors:** Primary: Bright Violet (`#7C3AED`); Secondary/Accent: Coral Pink (`#FB7185`). Coral must never be used for body text on light backgrounds.
- **Design System:** Material 3 Expressive. Mandates clean surfaces. Strictly **no** nested cards, decorative shadows, glassmorphism, or complex 3D elements.
- **Themes:** Light and Dark modes are mandatory.
- **Navigation:** Bottom Navigation with 5 tabs: Home, Children, Devices, Activity, More (Settings/Health).
- **UX Constraints:** Removed "Safe Search / Safe Browsing" from current prototype scope.

## 5. Backend & Engine Specs
- **DNS Engine:** AdGuard Home (Ports 53 and 80).
- **Backend App:** Python + FastAPI + SQLite + SQLAlchemy + Alembic + Pytest.
- **Activity Sync:** Ingested via a background systemd timer polling AdGuard every 30 seconds. Deterministic mapping to ALLOW/BLOCK using `source_fingerprint`.
- **API Security:** Bcrypt hashing, JWT tokens, strict rate limits. No raw SQL.
- **API Spec:** Local Box API is strictly defined in `openapi.yaml` (v1).

## 6. Implementation Status
- **Completed:** Phase 1 (Linux setup), Phase 2 (DNS setup), Phase 3 (Backend/Auth), Phase 4 (Policy Engine), Phase 5 (Schedule Engine), Phase 6 (Activity/Health integration). All tests passing.
- **Pending:** Phase 7 (Android App Foundation).

## 7. Directives for Agents
- Do NOT invent cryptography or bypass the Hybrid Local-First constraints.
- Do NOT implement features excluded from the UI scope (like SMS monitoring or Safe Search).
- ALWAYS prioritize explicit SSOT (Single Source of Truth) in the local Box.
- NEVER assume the Android device time is authoritative; the Box dictates schedule time boundaries.
