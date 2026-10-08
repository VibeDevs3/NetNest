# Material 3 / Expressive Research Notes

## Official source reviewed

Material Design 3 Components:
https://m3.material.io/components

Relevant official component routes reviewed/verified:
- Components overview: https://m3.material.io/components
- Buttons: https://m3.material.io/components/buttons/overview
- FAB: https://m3.material.io/components/floating-action-button/overview
- App bars: https://m3.material.io/components/app-bars/overview
- Cards: https://m3.material.io/components/cards/overview

The current Material site is JavaScript-rendered. Automated text extraction therefore exposes limited page body content. This baseline does not pretend to reproduce exact live-site specifications that were not machine-readable.

## Design consequence

The NetNest documentation explicitly treats the Material 3 Components site as the visual/component source of truth and adds a component-selection layer specific to NetNest.

Exact component variants, dimensions, token names, and current Expressive additions must be verified against the live site/approved skill during design-system finalization and again before Android implementation.

## Important distinction

The NetNest design documentation does not copy Material documentation. It translates Material component families into:
- product-appropriate usage;
- screen mapping;
- interaction semantics;
- state requirements;
- accessibility requirements;
- NetNest visual constraints.

## Current component families considered

App bars, badges, buttons, cards, carousel, checkboxes, chips, dialogs, dividers, FABs, icon buttons, lists/list items, menus, navigation, progress, radio buttons, search, sliders, snackbars, switches, tabs, text fields, time/date pickers, tooltips, and bottom sheets.

Only components justified by NetNest tasks should appear in the final prototype.
