# NetNest — TODO

This file tracks verified outstanding work.

## Documentation

- [ ] Confirm all documentation files are synchronized.
- [ ] Add final hardware-specific setup details after board/OS selection is verified.
- [ ] Verify all external dependency versions before implementation.

## Architecture

- [x] Freeze final hardware model and supported Linux image.
- [x] Validate actual DNS configuration flow on the target router/test network. (Testing from Windows client verified; router-wide enforcement active)
- [ ] Validate device identity behavior with modern Android clients.

## Phase 2 Prerequisites

- [x] **BLOCKER**: Configure DHCP reservation/static lease on the physical router for the NetNest VM (`192.168.0.171`). (Completed by user)
- [x] **PENDING ACTION**: Manually configure the physical Tenda router's primary DHCP DNS to point to `192.168.0.171`. (Completed by user)
## Backend

- [x] Implement API foundation.
- [x] Implement database migrations.
- [x] Implement authentication/session layer.
- [x] Implement device/profile model.
- [x] Implement policy engine.
- [x] Implement schedule engine.
- [x] Implement activity logging and health check layer.
- [ ] Implement AdGuard adapter.
- [ ] Implement reconciliation.

## Android

- [ ] Implement discovery/setup.
- [ ] Implement authentication.
- [ ] Implement dashboard.
- [ ] Implement device/profile management.
- [ ] Implement policy management.
- [ ] Implement schedules.
- [ ] Implement activity/status.
- [ ] Implement failure/offline states.

## Verification

- [ ] Unit tests.
- [ ] Integration tests.
- [ ] DNS tests.
- [ ] End-to-end tests.
- [ ] Security tests.
- [ ] Performance tests.
- [ ] Reliability/reboot tests.
- [ ] Final defense/demo build.

## Rule

Only mark an item complete after evidence exists in code/tests/documentation.
