# Implementation Plan: ConnectBoxScreen commercial redesign

## Overview
Restyle every Connect Box wizard step to one visual system: `surface` cards at 24.dp, `groupedCornerShape()` lists, 50% pill buttons, `NetNestAttentionBanner` for status. Unpaired Box steps use `ic_netnest_box` (`home_max.xml`). Paired NetNest One uses `img_netnest_box_connected`. No ViewModel or pairing-logic changes.

## Architecture Decisions
- Copy `home_max.xml` into `:core:ui` as `ic_netnest_box`. Setup must not depend on `:feature:profiles`.
- Connected / unreachable remain the slim layout (hero + banner + actions). Passcode stays on Box Profile.
- SPEC §6.2 still says “show NetNest IP”; launch polish hid lab IPs. This change does not reintroduce IPs.
- Reuse `NetNestAttentionBanner`, `groupedCornerShape`, `NetNestHeroShape` / 24.dp. Drop OutlinedCard / 16–20.dp / 26.dp button corners on this screen.

## Task List

### Phase 1: Asset + tokens
- [x] Task 1: Copy Box glyph into `:core:ui`
- [x] Task 2: Shared hero / pill helpers in `ConnectBoxScreen.kt`

### Checkpoint: Foundation
- [x] Asset compiles from setup module

### Phase 2: Wizard steps
- [x] Task 3: Hardware guide (grouped steps, Box glyph)
- [x] Task 4: Radar, candidates, no-box
- [x] Task 5: Passcode create/enter + banners
- [x] Task 6: Connected + unreachable already on tokens; Box vs One art

### Checkpoint: Complete
- [x] `:feature:setup:compileDebugKotlin`
- [x] CHANGELOG

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| Glyph too small as hero | Med | Scale to 80.dp, primary tint |
| Feature-module drawable ref | High | Copy into core:ui |

## Open Questions
None — tokens were specified.
