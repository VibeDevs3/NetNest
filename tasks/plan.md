# Implementation Plan: Shared empty states on main tabs

## Overview
Home, Children, Devices, and Activity use the same card-free empty: existing hero image, title, subtitle, 48.dp pill action. Reuse `NetNestEmptyState`. No new component.

## Architecture Decisions
- Unconnected / offline / loading stay as they are.
- Content-empty only: Home no profiles, Children no profiles, Devices no devices, Activity no events.
- Keep each screen’s current illustration.
- Pill is `NetNestPillShape` / 50%, height 48.dp, filled `Button`.

## Task List

### Phase 1
- [x] Task 1: Home family empty → `NetNestEmptyState`
- [x] Task 2: Children no-profiles pill action
- [x] Task 3: Devices no-devices pill action
- [x] Task 4: Activity unfiltered empty drop Card; delete `ActivityUnfilteredEmptyCard`

### Checkpoint
- [x] Compile dashboard, profiles, devices, activity

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Home empty too tall in a section | Low | Same empty used on other tabs; user asked same design |

## Open Questions
None — layout was specified.
