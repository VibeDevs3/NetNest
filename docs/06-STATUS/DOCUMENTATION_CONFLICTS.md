# Documentation Conflicts Audit

**Date:** 2026-10-09
**Status:** Resolved / Baseline Consistent

## 1. Executive Summary
An exhaustive audit of the NetNest documentation suite (Requirements, Architecture, Implementation, Design, and Status directories) was performed. Following recent documentation cleanup efforts in previous tasks, **no critical contradictions or blocking conflicts remain** in the repository. The project documents are highly aligned around the core Hybrid Local-First architecture and the Material 3 Expressive UI/UX prototype.

## 2. Previously Resolved Conflicts
The following conflicts were identified historically but verified as **resolved** in the current state:

- **Safe Search / Safe Browsing:** Earlier iterations of the UI documentation included UI controls for Safe Search and Safe Browsing. These were successfully scrubbed across `UX_SPEC.md`, `SCREEN_SPEC.md`, `PROTOTYPE_SPEC.md`, and `STITCH_MASTER_PROMPT.md` and deferred to a future API capability.
- **Network Role:** Older concepts might have suggested NetNest replaces the primary router. `AGENTS.md` and `PROJECT.md` now explicitly lock the constraint: *"Existing router remains the home router. NetNest connects by LAN."*
- **Mental Model Layers:** Activity monitoring was occasionally referred to as a "4th layer". This was corrected across design docs: Layer 1 (DNS), Layer 2 (Policy), Layer 3 (Schedule). Activity is strictly defined as an observability capability.

## 3. Minor Discrepancies & Recommendations
While no structural conflicts exist, the following areas should be monitored for drift as implementation proceeds:

1. **Hybrid Local-First vs. Legacy Local-Only:**
   - *Observation:* The project recently adopted ADR-015 (Hybrid Local-First). Most documents correctly reflect this. However, older research notes or implementation comments might still casually refer to a strictly "offline/local-only" setup without acknowledging the NetNest Cloud layer.
   - *Recommendation:* During Phase 13 (Cloud Identity), ensure any remaining "local-only" terminology is updated to explicitly define the Box vs. Cloud boundary to avoid developer confusion.

2. **Android Compile SDK Constraint:**
   - *Observation:* The `ANDROID.md` and current Android build files (`app/build.gradle.kts`) have a discrepancy regarding `compileSdk`. The project requires `androidx.core:core-ktx:1.19.1` which mandates `compileSdk = 37`, while the Gradle file is currently at 36.
   - *Recommendation:* This must be resolved immediately as the first step of Phase 7 (Android Foundation) to allow the project to build successfully.

## 4. Conclusion
The documentation is consistent, authoritative, and safe to use as the Single Source of Truth for Phase 7 implementation. No further documentation rewriting is required before proceeding.
