# NetNest — TODO

This file tracks verified outstanding work.

## Documentation

- [ ] Confirm all documentation files are synchronized.
- [ ] Add final hardware-specific setup details after board/OS selection is verified.
- [ ] Verify all external dependency versions before implementation.

## Architecture

- [x] Freeze final hardware model and supported Linux image.
- [ ] Validate actual DNS configuration flow on the target router/test network. (Testing from single client verified; router-wide enforcement pending manual configuration)
- [ ] Validate device identity behavior with modern Android clients.

## Phase 2 Prerequisites

- [x] **BLOCKER**: Configure DHCP reservation/static lease on the physical router for the NetNest VM (`192.168.0.171`). (Completed by user)
- [ ] **PENDING ACTION**: Manually configure the physical Tenda router's primary DHCP DNS to point to `192.168.0.171`.
## Backend

- [ ] Implement API foundation.
- [ ] Implement database migrations.
- [ ] Implement authentication/session layer.
- [ ] Implement device/profile model.
- [ ] Implement policy engine.
- [ ] Implement schedule engine.
- [ ] Implement AdGuard adapter.
- [ ] Implement activity logging.
- [ ] Implement reconciliation and health checks.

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
