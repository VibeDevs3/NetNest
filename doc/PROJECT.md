# NetNest --- Self-Hosted Parental Network Guardian

## Project Overview

NetNest is a local-first home-network parental-control appliance that
operates alongside an existing household router/LAN. The academic
project targets a complete **Layer 1 + Layer 2 + Layer 3 prototype**
within five months for technical evaluation and project showcasing.

**Tagline:** A Safer Internet, Right at Home.

## Product Model

Internet → Existing Router/Wi-Fi AP → Home LAN → NetNest Box → Parent
App.

The NetNest Box contains NetNest Guard, DNS, Policy Engine, Scheduler,
Device Registry, Local API, and persistent storage. The existing router
is not initially replaced.

## Layer 1 --- Core Control

-   Device discovery and registration
-   Device naming and profiles
-   Per-device policies
-   Domain allow/block
-   Domain suffix/subdomain matching
-   Curated category/service blocking
-   Schedules and bedtime rules
-   DNS forwarding and caching
-   Deterministic policy evaluation
-   Local events/status
-   Authentication
-   Persistent configuration
-   Restart/power-cycle recovery
-   Dedicated Parent App

## Layer 2 --- Stronger Network Enforcement

Layer 2 is part of the academic prototype. Within the five-month scope
it will investigate and implement selected: - DNS enforcement and bypass
mitigation - DoH/DoT handling where feasible - IPv6-aware enforcement -
Gateway/firewall proof-of-concept where required - Stronger
credential/key handling - Secure communication and update/security
proof-of-concepts - Failure/recovery behavior

## Layer 3 --- Remote/Extended Control

Layer 3 provides a bounded remote-control prototype: - authenticated
remote communication - NetNest device identity/trust - secure
communication channel - remote status - remote policy/configuration -
synchronization - offline/disconnected behavior

It is not a production-scale cloud service.

## Prototype Hardware

Target maximum prototype hardware cost: **approximately BDT 3,000**.
Hardware selection must be validated by real benchmarks. Prototype cost
is not the final commercial BOM.

Future commercial hardware may use custom PCB, optimized components,
integrated networking/power, production enclosure, provisioning, secure
boot, and signed updates.

## Product Position

NetNest does not claim to invent parental network control. Its
differentiation hypothesis is: - Bangladesh-focused affordability -
local-first operation - dedicated appliance - simple parent UX -
network-wide control - subscription-free core - prototype-to-custom-PCB
commercialization path

## Non-Goals

-   100% bypass resistance
-   deep packet inspection
-   HTTPS page-content inspection
-   AI content moderation
-   complete mobile-data protection
-   production-scale cloud infrastructure
-   mass manufacturing/certification

## Architecture Principles

1.  Guard is the enforcement core.
2.  API mediates application-to-system operations.
3.  UI never accesses the database directly.
4.  Policy semantics are platform-neutral.
5.  Hardware-specific functions use adapters.
6.  Layer 1/2/3 have explicit boundaries and acceptance criteria.
7.  Security and failure behavior are implementation requirements.
8.  Network/security features require real-device validation.

## Success Criteria

A repeatable demonstration must show real devices, discovery, policies,
blocking/allowing, schedules, persistence, authenticated app control,
defined Layer 2 enforcement, a working Layer 3 path, restart recovery,
measured performance, security results, and documented limitations.
