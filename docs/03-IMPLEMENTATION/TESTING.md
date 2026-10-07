# NetNest — Testing Strategy

## 1. Quality Goal

NetNest must be tested as a complete system, not only as isolated CRUD software.

## 2. Test Levels

### Unit
Pure policy evaluation, schedule logic, validation, repositories and utility functions.

### Integration
API + database, policy + DNS adapter, schedule + policy, authentication.

### DNS
Real resolver behavior in a controlled test environment.

### End-to-End
Android → API → policy → DNS engine → observable result.

### UI
Critical Android user journeys.

### Security
Authentication, authorization, input validation, secret handling, rate limiting and unsafe execution checks.

### Performance
DNS latency, API latency, memory, CPU, storage growth and sustained workload.

### Reliability
Restart, service recovery, network interruption and configuration reconciliation.

## 3. Mandatory Scenarios

- clean installation;
- first boot;
- router DNS setup;
- device discovery/registration;
- profile assignment;
- domain block;
- domain allow;
- category block;
- scheduled block;
- schedule expiry;
- temporary pause/override;
- reboot persistence;
- DNS service restart;
- backend restart;
- invalid API input;
- unauthorized request;
- expired session;
- database migration;
- activity retention;
- cloud outage simulation (local resilience).

## 4. Test Environment

Tests that require the physical appliance must identify:

- board model;
- OS/image;
- network topology;
- upstream DNS;
- test clients.

## 5. Definition of Done

A feature is not complete merely because its UI works.

It is complete when:

1. requirements are satisfied;
2. backend behavior is implemented;
3. persistence is correct;
4. security controls are present;
5. relevant tests pass;
6. failure states are handled;
7. documentation is updated;
8. integration behavior is verified where applicable.

## 6. Regression

Every architecture or policy-engine change must run the relevant regression suite before being considered complete.
