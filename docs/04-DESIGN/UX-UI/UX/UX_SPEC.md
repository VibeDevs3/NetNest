# NetNest UX Specification

## Purpose
Parent-first control of a local-first home network guardian.

## Architecture & Mental Model
Product Architecture Layers:
- Layer 1 = DNS-Based Blocking
- Layer 2 = Policy-Based Blocking
- Layer 3 = Schedule-Based Blocking
- Activity = Observability (Not Layer 4)

Parent Mental Model (WHAT -> WHO -> WHEN):
- WHAT: Protection / Categories / Website Rules
- WHO: Child / Profile / Device
- WHEN: Schedules / Temporary Override

## Principles
Simple parent language; progressive disclosure; explicit status; reversible actions; safe destructive actions; honest DNS-level claims; accessibility; privacy; explicit loading/empty/error/offline states.

## Navigation
Home | Children | Devices | Activity | More.

## Daily journey
Home -> Child -> Protection -> Schedule -> optional temporary pause -> Activity.
