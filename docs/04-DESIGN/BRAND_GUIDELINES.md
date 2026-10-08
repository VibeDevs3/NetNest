# NetNest Logo & Brand Guidelines

## 1. Logo Concept: NetNest Shield Check
The NetNest logo is intentionally reduced to its most essential form: **SHIELD + CHECK**.

By stripping away excess symbolism (no routers, nodes, nests, or locks), the mark achieves maximum clarity. The shield universally communicates protection, boundary, and safety. The check mark universally communicates activation, correctness, and peace of mind. Together, they communicate exactly what NetNest provides: "A protected home network."

## 2. Logo Rationale
The identity is designed to feel modern, clean, trustworthy, and consumer-friendly. It avoids aggressive, military, or "hacker-like" cybersecurity clichés. The simplicity ensures that the logo functions perfectly as an Android app icon and remains recognizable at any scale.

## 3. Symbol Construction
- **The Shield**: A solid, flat-vector geometric shield serving as the dominant container and primary brand identifier.
- **The Check**: A thick, proportionally balanced check mark punched out of (or overlaid on) the right side of the shield.
- **The Master File**: The authoritative geometry is defined exclusively by `docs/04-DESIGN/logo/shield-check.svg`.

## 4. Color Rationale
The color palette represents modern, energetic consumer technology, differentiating NetNest from traditional enterprise security tools.
- **Violet** provides strong structural authority while feeling fresh, optimistic, and digital-native.
- **Coral** provides a warm, inviting accent, representing the human element (the family) at the center of the technology.

## 5. Primary Brand Color
- **Name**: NetNest Violet
- **HEX**: `#7C3AED`
- **RGB**: `124, 58, 237`
- **HSL**: `262°, 83%, 58%`
- **Usage**: Dominant color for the Shield geometry.

## 6. Secondary Brand Color
- **Name**: Core Coral
- **HEX**: `#FB7185`
- **RGB**: `251, 113, 133`
- **HSL**: `351°, 94%, 71%`
- **Usage**: Accent color for the Check mark geometry.

## 7. Wordmark
For this stage, the primary logo is the **standalone symbol**. No wordmark ("NetNest") or tagline is included inside or permanently locked to the master symbol files. If a wordmark is paired with the symbol in the future, it must remain visually distinct from the standalone symbol geometry.

## 8. Clear-Space Rule
The clear space around the logo must be equal to or greater than **25% of the symbol's total width**. No other visual elements or typography may encroach upon this space.

## 9. Minimum-Size Rule
- **Digital**: Minimum height of 16px.
- The extreme simplicity of the Shield + Check geometry ensures perfect scalability without optical collapse.

## 10. Light-Background Usage
Use the Primary Logo (Violet Shield and Coral Check) on white or very light gray backgrounds.

## 11. Dark-Background Usage
Use the Reversed Logo on dark backgrounds. The Violet shield structure turns White (`#FFFFFF`), while the Check remains Coral (`#FB7185`) to maintain the brand's distinct focal point and contrast.

## 12. Monochrome Usage
For single-color applications (receipts, embossing, simplified UI), use the Monochrome Logo. The Shield assumes the dominant solid color (e.g., `#000000`), and the Check is knocked out (`#FFFFFF` or transparent) to preserve the internal geometry.

## 13. App-Icon Usage (Android)
The symbol functions flawlessly as a standalone Android app icon.
- **Foreground**: The core symbol (`netnest-icon-foreground.svg`), with a White shield and Coral check, scaled to 55% to fit safely within the 108dp adaptive icon safe zone.
- **Background**: A solid fill of the Primary Brand Color (`#7C3AED`).
- Do **not** include any text inside the icon.
- Do not bake drop shadows into the asset; rely on Android OS environmental shadows.

## 14. Incorrect Usage
To maintain brand integrity, do NOT:
- Stretch, skew, or rotate the symbol.
- Arbitrarily recolor the symbol (use only approved Violet, Coral, Black, or White).
- Add drop shadows, glows, glassmorphism, or 3D effects.
- Add additional symbols (e.g., Wi-Fi waves, network nodes, text) inside the shield.
- Redraw the shield silhouette or check mark shape.

## 15. Accessibility Considerations
- **NetNest Violet (`#7C3AED`)** on White (`#FFFFFF`) yields a contrast ratio of **~4.9:1**, passing WCAG AA standards.
- **Core Coral (`#FB7185`)** on White yields a low contrast ratio. Coral must **never** be used for general-purpose text or critical UI elements against light backgrounds. It is strictly reserved for the Check mark accent and sufficiently large, non-text visual elements. The clarity of the logo relies on the shape and the strong Violet contrast, not just the Coral accent.
