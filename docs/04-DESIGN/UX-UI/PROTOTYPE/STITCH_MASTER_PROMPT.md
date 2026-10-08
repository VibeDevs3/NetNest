# NetNest Stitch Master Prompt

Design a high-fidelity Android parent-control prototype for NetNest using Material 3 Expressive and the approved NetNest brand.

## 1. Brand & Theme
Brand: #7C3AED primary, #FB7185 restrained accent. 
Logo: NetNest Shield Check (Violet shield, Coral check).
Theme: Both Light and Dark themes mandatory.

## 2. Navigation & Architecture
Bottom Navigation: Home | Children | Devices | Activity | More.
System Status and Settings reside inside the 'More' tab.

Mental Model:
- WHAT: Protection / Categories / Website Rules
- WHO: Child / Profile / Device
- WHEN: Schedules / Temporary Override

Architecture Rules:
- Layer 1 = DNS-Based Blocking
- Layer 2 = Policy-Based Blocking
- Layer 3 = Schedule-Based Blocking
- Activity is observability (Not Layer 4).
- Do not add SMS/message monitoring, location, contacts, guaranteed app blocking, VPN detection, firewall/gateway claims, iOS/web dashboards or mandatory cloud control.

## 3. Components & Visual Language
Use standard Material components: app bars, badges, buttons, cards (for meaningful grouping only), FABs (for primary creation), checkboxes (independent multi-select), chips (filters), dialogs (destructive confirmation), bottom sheets (temporary pause), lists (repeated content), switches (binary settings), text fields, menus, search, snackbars, progress, date/time pickers where required.

Strict UI Constraints:
- Do NOT use nested cards.
- Do NOT use decorative shadows, glassmorphism, neon cyber styling, excessive gradients or 3D.
- Use Material 3 elevation only when semantically required.
- Clear screen transitions (e.g. lateral movement for peer screens, Z-axis for detail screens).

## 4. Required Screens & States
Critical flow: Discovery -> Setup -> Login -> Home -> Create Child -> Assign Device -> Protection -> Categories -> Website Rule -> Bedtime Schedule -> Activity -> System Status.

Must include states: loading, empty, success, error, offline, session-expired, DNS-not-configured, unknown-device.

## 5. Realistic Sample Content
Use realistic family-centric sample data in the prototype:
- Children: "Leo", "Emma"
- Devices: "Leo's iPad", "Emma's Chromebook", "Living Room Apple TV"
- Categories: "Social Media", "Gaming", "Adult Content", "Streaming"
- Website Rules: "youtube.com" (Allowed), "tiktok.com" (Blocked)
- Schedules: "School Night Bedtime" (9 PM - 7 AM), "Homework Focus" (3 PM - 5 PM)
- Activity: "Blocked tiktok.com on Leo's iPad at 8:45 PM"
