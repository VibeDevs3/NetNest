# NetNest — DNS Architecture

## 1. Purpose

DNS is the primary network enforcement mechanism for NetNest.

## 2. Engine

AdGuard Home is the baseline DNS engine.

NetNest must integrate through a dedicated adapter/service boundary.

## 3. DNS Responsibilities

The DNS subsystem must support:

- domain blocking;
- category-oriented filtering where supported;
- custom blocklists;
- custom allowlists;
- parental protection where supported;
- safe browsing/search capabilities where supported;
- upstream forwarding;
- caching;
- health reporting;
- activity integration.

## 4. Policy Context

The DNS engine alone does not define the complete NetNest policy model.

NetNest maintains:

- devices;
- profiles;
- policies;
- schedules;
- overrides.

The integration layer converts applicable state into DNS-enforceable rules.

## 5. Important Limitation

DNS filtering is not equivalent to complete traffic inspection.

NetNest must explicitly document that users may bypass DNS-based enforcement through mechanisms such as:

- manually configured DNS;
- encrypted DNS;
- VPN;
- proxy;
- mobile data;
- other alternate network paths.

The capstone must not claim universal bypass prevention.

## 6. Failure Handling

If DNS configuration synchronization fails:

- persisted NetNest state must remain consistent;
- the failure must be observable;
- retry behavior must be bounded and safe;
- the system must not silently report that a rule is active when the DNS engine has not accepted it.

## 7. Testing

DNS tests must cover:

- allowed domain;
- blocked domain;
- allowlist precedence;
- category rule;
- profile-specific rule;
- schedule activation/deactivation;
- restart persistence;
- upstream failure;
- configuration reconciliation.
