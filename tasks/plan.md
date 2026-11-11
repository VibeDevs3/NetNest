# Implementation Plan: Launch polish — Box identity and Home IP cleanup

## Overview
Ship commercial box identity from the appliance API (name NetNest Box, model NetNest One) and strip lab/dev network strings from Home, while keeping live LAN IP only on Box Profile and Router DNS Guide.

## Architecture Decisions
- Extend existing `GET /api/v1/system/info`. No new identity route.
- No Room entity, no DataStore name cache, no parent rename UI.
- Home never shows IP, `:8000`, or `/api/v1`. Box Profile and Router Guide show live `lan_ip` only.

## Task List

### Phase 1: Foundation
- [x] Task 1: Backend identity (`BOX_MODEL`, `FIRMWARE_VERSION`, Avahi TXT, OpenAPI, pytest)
- [x] Task 2: Android contract (`BoxSystemInfo`, `SystemInfoDto`, mDNS model TXT, `BoxUrlValidator.hostOnly`)

### Checkpoint: Foundation
- [x] system/info returns name, model, firmware

### Phase 2: Core Features
- [x] Task 3: Home dashboard binds name/model; unreachable card drops displayHost
- [x] Task 4: Box Profile fetches system/info; LAN IP is host-only
- [x] Task 5: Router lab fallbacks, diagnostics/version/Kids/ConnectBox copy

### Checkpoint: Core Features
- [x] Home has no management URL; Box Profile IP has no `:8000`

### Phase 3: Polish
- [x] Task 6: Tests, assembleDebug, CURRENT_STATUS + CHANGELOG

### Checkpoint: Complete
- [x] Ready for physical-device acceptance

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Box unreachable so system/info is empty | Med | Fallback strings match BOX_NAME / BOX_MODEL |
| Router IPs unknown | Low | Disable copy/open instead of inventing lab addresses |

## Open Questions
- None. SKU locked: NetNest Box / NetNest One / 1.0.0.
