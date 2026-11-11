# Implementation Plan: Home Add Child + Pair Box navigation

## Overview
Home Add Child Profile opens the existing AddChildProfileDialog via DashboardViewModel. Top-bar + stays on ConnectBoxRoute (Pair Another Box).

## Architecture Decisions
- Reuse DashboardViewModel create-child APIs already present.
- Reuse profiles `AddChildProfileDialog`; dashboard depends on `:feature:profiles`.
- Delete duplicate dashboard `AssignableDeviceUiModel`; use profiles model.
- No new nav route.

## Task List

### Phase 1
- [x] Task 1: dashboard → profiles dep; shared AssignableDeviceUiModel
- [x] Task 2: Wire dialog on Home; drop Children-tab redirect for Add Child
- [x] Task 3: Top-bar + content desc Pair Another Box

### Checkpoint: Complete
- [x] Compile / focused tests
- [x] CHANGELOG + tasks docs

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Feature module cycle | High | profiles does not depend on dashboard |

## Open Questions
None
