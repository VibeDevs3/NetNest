# NetNest Stitch Prototype Specification

High-fidelity Android phone prototype before Phase 7. Must cover Splash, Discovery, Setup, Auth, Home, Children, Child Detail, Devices, Device Detail, Protection, Categories, Website Rules, Schedules, Schedule Editor, Temporary Pause, Activity, Activity Detail, System Status, Settings.

Critical flow: Discovery -> Setup -> Login -> Home -> Create Child -> Assign Device -> Protection -> Categories -> Website Rule -> Bedtime Schedule -> Activity -> System Status.

## States
Must include loading/empty/success/error/offline/session-expired/DNS-not-configured/unknown-device states.

## Constraints
Must use Material component patterns rather than custom approximations and must preserve NetNest product boundaries. No nested cards or decorative elevation.

## Realistic Content
The prototype must populate UI elements with realistic parent-control data (e.g., "Leo's iPad", "Bedtime Schedule", "Blocked tiktok.com") rather than generic placeholder text to demonstrate realistic visual hierarchy.

## Transitions
Screen transitions should mirror standard Android app navigation:
- Lateral swipe/fade for top-level navigation (Home/Children/Devices/Activity/More).
- Z-axis shared axis or slide-in for detail views (e.g., Children -> Child Detail).
- Modal slide-up for contextual overrides (Temporary Pause Bottom Sheet).
