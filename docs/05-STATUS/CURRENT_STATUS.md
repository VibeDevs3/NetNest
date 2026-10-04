# NetNest — Current Status

**Status:** Documentation baseline initialized  
**Version:** 1.0

## Architecture

LOCKED.

NetNest is a local parental-control appliance connected to the existing home router by LAN. Router DNS is configured to advertise NetNest as DNS.

## Three Layers

- Layer 1 — DNS-Based Blocking
- Layer 2 — Policy-Based Blocking
- Layer 3 — Schedule-Based Blocking

## Technology Baseline

### Android
Kotlin + Jetpack Compose

### Backend
Python + FastAPI + Pydantic + SQLite + migrations + Pytest

### DNS
AdGuard Home

### Appliance
Linux-based low-cost SBC

## Documentation

Completed baseline:
- PROJECT
- SRS
- SPEC
- BACKEND
- PHASE
- RESEARCH_NOTES
- AGENTS
- CLAUDE
- README

This documentation structure adds:
- DECISIONS
- ARCHITECTURE
- DNS
- ANDROID
- DATABASE
- API
- TESTING
- SECURITY
- TODO
- CHANGELOG

## Current Implementation State

No implementation state is assumed by this file. The coding agent must update this document after verified implementation milestones.

## Rule

Never mark a component complete because code merely exists. Completion requires passing its relevant tests and acceptance criteria.
