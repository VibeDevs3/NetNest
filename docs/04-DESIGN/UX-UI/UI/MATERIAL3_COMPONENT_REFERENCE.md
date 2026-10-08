# Material 3 Component Reference

**Product:** NetNest  
**Platform:** Android  
**UI framework:** Jetpack Compose  
**Design language:** Material 3 / Material 3 Expressive  
**Status:** Production UI reference

## 1. Purpose

This document defines the approved Material 3 component usage for NetNest. It is a product-specific reference: components are selected according to NetNest's parent-first UX, local-first architecture, accessibility requirements, and protection-management workflows.

NetNest should use Material 3 components as functional building blocks rather than decorative UI elements.

## 2. Core Principles

- Prefer standard Material 3 components before custom components.
- Use expressive styling through shape, typography, spacing, iconography, and state—not decoration.
- Avoid nested cards.
- Avoid decorative elevation and card shadows.
- Keep primary actions obvious and parent-friendly.
- Use clear labels instead of backend terminology where possible.
- Preserve strong loading, success, empty, error, and offline states.
- Use destructive actions only with clear confirmation.
- Support light and dark themes.
- Keep touch targets accessible.
- Do not imply that DNS protection is equivalent to device-level Internet disconnection.

## 3. Component Reference

| Component | NetNest usage | Primary screens | Guidance |
|---|---|---|---|
| Top App Bar | Screen title, navigation, contextual actions | Detail, editor, settings | Keep titles short. Use back navigation where appropriate. |
| Center-Aligned / Small Top App Bar | Primary screen titles | Home, Children, Devices, Activity | Use when the screen has simple hierarchy. |
| Large Top App Bar | High-level overview screens | Dashboard | Use only when the additional title hierarchy improves scanning. |
| Badge | Counts/status indicators | Children, Devices, Activity | Use for meaningful counts, not decoration. |
| Button | Primary/secondary actions | Setup, editors, settings | Use filled buttons for the strongest action. |
| Filled Tonal Button | Important but non-destructive secondary action | Dashboard, detail | Good for actions such as “Add Device” when not the sole primary action. |
| Outlined Button | Secondary action | Forms, confirmation areas | Avoid using many competing outlined buttons. |
| Text Button | Low-emphasis action | Lists, supporting actions | Use sparingly. |
| Icon Button | Compact contextual actions | App bar, list rows | Every icon-only action needs a meaningful content description. |
| FAB | Primary creation action when appropriate | Children, Devices, Schedules | Use only when a persistent creation action materially helps. Do not add FABs everywhere. |
| Extended FAB | Creation action with label | Children, Devices, Schedules | Preferred when the action benefits from explicit wording. |
| Card | Group related information | Dashboard, profile detail | Use flat/low-emphasis treatment; never nest cards. |
| List | Repeated entities | Devices, Activity, settings | Preferred for scannable collections. |
| List Item | Device, child, schedule, event row | Children, Devices, Activity | Use clear primary/secondary text and trailing state/action. |
| Divider | Structural separation | Lists, settings | Use when hierarchy needs clarification; do not over-divide. |
| Chip | Filters, compact state, category | Activity, categories | Use Filter Chips for filtering and Assist/Suggestion patterns only where appropriate. |
| Filter Chip | Activity filtering | Activity | Good for Device, Category, Time filters. |
| Assist Chip | Contextual action | Dashboard/detail | Use for lightweight actions, not primary navigation. |
| Input Chip | Selected entity/filter | Assignment flows | Use when users select multiple devices or profiles. |
| Checkbox | Multi-select preferences | Categories, settings | Use when multiple independent options can be selected. |
| Switch | Immediate on/off state | Protection, schedules, settings | Use for enabled/disabled states. |
| Radio Button | Mutually exclusive choice | Setup, rule configuration | Use when all options should be visible together. |
| Text Field | Domain/name/time-related input | Editors | Use supporting labels and validation text. |
| Search | Search/filter large lists | Devices, Activity | Use when the dataset becomes large enough to justify it. |
| Dropdown/Menu | Small set of contextual choices | Filters, actions | Keep menus concise. |
| Dialog | Confirmation or focused decision | Delete, destructive changes | Do not use dialogs for routine navigation. |
| Bottom Sheet | Temporary contextual controls | Quick Control, filters | Preferred for Quick Control and temporary overrides. |
| Snackbar | Short-lived feedback | All | Use for successful non-critical actions and reversible feedback. |
| Progress Indicator | Loading/background operation | Setup, sync, activity | Prefer determinate progress when known; otherwise use indeterminate. |
| Linear Progress | Inline loading/status | Dashboard, setup | Keep visually subordinate. |
| Circular Progress | Local loading | Button/content loading | Do not replace an entire screen unless necessary. |
| Tabs | Switching closely related views | Potential detail subviews | Use only when views are peers and frequently switched. |
| Navigation Bar | Primary navigation | App shell | Fixed structure: Home, Children, Devices, Activity, More. |
| Navigation Drawer | Secondary destinations if required | More/secondary navigation | Do not duplicate the bottom navigation unnecessarily. |
| Date Picker | Schedule date configuration if required | Schedule editor | Use only when a date is actually part of the rule. |
| Time Picker | Schedule start/end time | Schedule editor | Use for precise schedule times. |
| Tooltip | Explain unfamiliar icon-only controls | Contextual | Keep concise and non-essential to core operation. |
| Carousel | Limited contextual onboarding/education | Setup/onboarding only | Do not use as the primary mechanism for core management data. |
| Slider | Bounded numeric setting | Future configurable controls | Do not use for binary settings or schedule times. |
| Snackbar | Confirmation/status | All mutation flows | Keep message short and actionable where possible. |

## 4. NetNest Navigation

Primary navigation:

**Home | Children | Devices | Activity | More**

Technical destinations such as System Status and Settings belong under More rather than primary navigation.

## 5. Component Selection Rules

### Use a Switch when:
- the setting takes effect immediately;
- there are exactly two states;
- the state can be described as enabled/disabled.

Examples:
- Protection enabled
- Schedule enabled

### Use Checkbox when:
- several independent choices may be selected.

Examples:
- category selections
- multiple content controls

### Use Radio Button when:
- exactly one option can be selected from a visible set.

### Use Filter Chips when:
- the user is filtering an existing dataset.

Example:
- Activity → Device / Category / Time

### Use a Bottom Sheet when:
- the action is contextual and temporary;
- the user should remain on the current screen.

Example:
- Quick Control / Temporary Override

### Use a Dialog when:
- confirmation is necessary;
- the decision is consequential or destructive.

Examples:
- Remove device
- Delete profile
- Disable an important protection rule

## 6. NetNest-Specific States

Every major screen should define:

- Loading
- Content
- Empty
- Error
- Offline
- Disabled where applicable

Connection-sensitive screens should clearly distinguish:

- NetNest offline
- Cloud unavailable
- Session expired
- DNS not configured

The interface must not hide local-first behavior behind generic network-error wording.

## 7. Accessibility

- Maintain accessible contrast.
- Never rely on color alone to communicate blocked/allowed/error state.
- Provide content descriptions for meaningful icon buttons.
- Keep controls comfortably touchable.
- Ensure text remains readable in both themes.
- Support dynamic text sizing without breaking primary workflows.
- Error messages should identify the problem and the recovery action.

## 8. Custom Components

Custom Compose components are allowed only when:
1. Material 3 does not provide a suitable component;
2. the custom component solves a documented NetNest requirement;
3. its states and accessibility behavior are specified;
4. it remains visually consistent with Material 3.

Custom components must not be created merely to reproduce existing Material 3 components.
