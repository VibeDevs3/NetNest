# NetNest Illustration Specification & Asset Register

**Document ID:** DES-ILLUST-001  
**Date:** 2026-10-16  
**Status:** APPROVED  
**Applies to:** Android Compose Multiplatform UI, Web Platform  

---

## 1. Visual Language & Design Standards

NetNest's visual illustrations are designed for families and parents in Bangladesh. They convey digital safety, calm reassurance, and parental guidance without intimidating technical visual noise.

### 1.1 Core Principles
- **Clarity over Complexity:** Clean geometric forms, rounded corner radiuses (8–16dp), and balanced silhouettes.
- **Brand-Aligned Palette:**
  - **Deep Violet / Primary:** `#7C3AED` (Primary action, authority, guardian identity)
  - **Coral Rose / Secondary:** `#FB7185` (Warmth, alert accent, protection highlights)
  - **Soft Cyan / Tertiary:** `#38BDF8` (Wi-Fi waves, network activity, safe data)
  - **Emerald Green / Success:** `#10B981` (Online status, healthy checks)
  - **Midnight Slate / Surface:** `#1E1B4B` / `#2E1065` (Hardware chassis, contrast)
  - **Soft Tint / Background:** `#F5F3FF` / `#EDE9FE` / `#F3EDF7` (Ambient halos)
- **Zero Embedded Text:** Illustrations must never contain embedded text, numbers, or UI chrome. All descriptive text is handled natively via localized Android strings.
- **Card-Free Empty States:** Illustrations rest directly on the container/scaffold background without enclosing card borders.
- **Native Vector Formats & True Transparency:** All production Android assets are delivered as **Android XML Vector Drawables** (`<vector>`) or SVG (`.svg`) for density-independent rendering across all screen densities (ldpi to xxxhdpi). Background disks and solid container circles are strictly eliminated (100% transparent backdrops) so illustrations blend seamlessly into any M3 theme, surface elevation, dynamic color, or dark mode background.

---

## 2. Asset Register & Traceability Matrix

| Asset Name | Target Screen / State | Source & Model | Original Format | Final Format | Integration Path | Status |
|---|---|---|---|---|---|---|
| `ic_connect_box_hero.xml` | Connect Box First-Run / Search Hero | Nano Banana (AI reference) + Manual Vector Redraw | JPG reference (`1024×1024`) | Android XML Vector Drawable (`240×240dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_connect_box_hero.xml` | **Production Active** |
| `ic_empty_home.xml` | Dashboard Home Tab (Box unconfigured) | Nano Banana (AI reference) + Manual Vector Redraw | JPG reference (`1024×1024`) | Android XML Vector Drawable (`240×240dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_empty_home.xml` | **Production Active** |
| `ic_empty_box.xml` | Connect Box Discovery Timeout / Empty State | Vector Redraw | SVG (`200×200`) | Android XML Vector Drawable (`200×200dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_empty_box.xml` | **Production Active** |
| `ic_empty_devices.xml` | Devices Tab Empty (Connected with 0 devices) | Vector Redraw | SVG (`200×200`) | Android XML Vector Drawable (`200×200dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_empty_devices.xml` | **Production Active** |
| `ic_empty_children.xml` | Children Profiles Tab Empty | Vector Redraw | SVG (`200×200`) | Android XML Vector Drawable (`200×200dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_empty_children.xml` | **Production Active** |
| `ic_empty_activity.xml` | DNS Activity History Tab Empty | Vector Redraw | SVG (`200×200`) | Android XML Vector Drawable (`200×200dp`, transparent) | `android/core/ui/src/main/res/drawable/ic_empty_activity.xml` | **Production Active** |

---

## 3. Redraw & Vectorization Workflow

1. **Ideation & Concept Generation:** The Antigravity image generator and Nano Banana vision models generate conceptual composition references based on brand color constraints and negative prompts (no text, no UI frames, transparent backdrop).
2. **Path Decomposition & Geometric Simplification:** The composition is translated into clean SVG paths: concentric circular arcs for beacon waves, rounded rectangles for hardware chassis, and geometric shield paths for protection status.
3. **Android Vector Drawable Compilation:** Paths are assembled into XML `<vector>` definitions with semantic M3 palette fills and transparent root viewports. Gradients are structured to maintain compatibility across Android API 26+ without software-rendering degradation.
4. **Validation:** Each vector is verified on dark/light themes and audited for TalkBack content descriptions.

