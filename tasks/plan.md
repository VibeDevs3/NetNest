# Implementation Plan: Off-home / unreachable box

## Overview
When the box is paired but unreachable (powered off or phone not on home Wi-Fi), main tabs show the existing offline empty (One photo + Retry). Box-required taps on remaining screens show a snackbar instead of failing silently.

## Architecture Decisions
- Unreachable = existing `isBoxReachable` / failed box fetch. No SSID detector.
- Home keeps the unreachable card.
- Children already has offline empty. Devices shows it even with cached devices. Activity treats load failure as unreachable, not “Connect Box”.
- Cloud actions (account, sign out) and local guides still work.
- Retry always allowed.

## Task List

### Phase 1
- [ ] Task 1: Shared offline copy + `rememberOfflineAction`
- [ ] Task 2: Devices / Activity / Children offline empty
- [ ] Task 3: Snackbar on More Box row, Child Profile mutations, Box Profile offline empty

### Checkpoint
- [ ] Compile affected modules

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Activity tests expect errorMessage on fetch fail | Med | Keep errorMessage; UI prefers offline empty |
