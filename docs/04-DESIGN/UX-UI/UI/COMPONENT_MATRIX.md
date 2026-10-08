# NetNest Material 3 Component Matrix

**Product:** NetNest  
**Platform:** Android / Jetpack Compose  
**Design language:** Material 3 / Material 3 Expressive  
**Status:** Production UI matrix

## 1. Purpose

This matrix maps NetNest screens and user actions to the Material 3 components that should be used in implementation.

It is the implementation bridge between the UX specification, screen specification, design system, and Jetpack Compose code.

## 2. Screen-to-Component Matrix

| Screen / Flow | Primary components | Secondary components | Key states |
|---|---|---|---|
| Splash / Launch | Progress Indicator | Logo/branding | Loading, startup failure |
| Discover NetNest | Top App Bar, Button | List, Card | Scanning, found, not found, error |
| Initial Setup | Top App Bar, Text Field, Button | Progress Indicator, Radio Button | Loading, validation error, success |
| Authentication | Top App Bar, Text Field, Button | Checkbox where needed, Progress Indicator | Empty, validation error, loading, success |
| Dashboard | Top App Bar, Card, Button | Badge, List, Assist Chip, FAB where justified | Loading, healthy, offline, empty |
| Children | Top App Bar, List | Badge, FAB/Extended FAB, Empty State | Loading, empty, error |
| Child Detail | Top App Bar, Card, List, Switch | Chip, Button, Divider | Loading, protected, paused, offline |
| Devices | Top App Bar, List | Search, Badge, Filter Chip, FAB | Loading, empty, unknown devices |
| Device Detail | Top App Bar, Card, List, Switch | Dialog, Button, Chip | Assigned, unassigned, offline, remove confirmation |
| Protection / Policy Detail | Top App Bar, Switch, List | Button, Chip, Divider | Enabled, disabled, validation error |
| Categories | Top App Bar, List, Checkbox/Switch | Filter Chip, Divider | Loading, configured, empty |
| Custom Website Rules | Top App Bar, List, Text Field | Button, Chip, Dialog, FAB | Empty, validation error, success |
| Schedules | Top App Bar, List | Badge, Switch, Extended FAB | Empty, active, disabled, error |
| Schedule Editor | Top App Bar, Text Field, Time Picker, Switch | Checkbox, Radio Button, Button | Validation, cross-midnight, success |
| Quick Control | Bottom Sheet | Button, Radio/choice controls | Active override, expiry |
| Activity | Top App Bar, List | Search, Filter Chip, Date Picker if required | Loading, empty, offline |
| Activity Detail | Top App Bar, Card/List | Chip, Divider | Event found, unavailable |
| System Status | Top App Bar, List/Card | Badge, Progress Indicator | Healthy, degraded, offline |
| Settings | Top App Bar, List | Switch, Navigation, Dialog | Normal, error, session expired |

## 3. Action-to-Component Matrix

| User action | Preferred component | Reason |
|---|---|---|
| Create child | Extended FAB / Filled Button | Clear primary creation action |
| Add device | Extended FAB / Filled Button | Primary creation action |
| Add schedule | Extended FAB / Filled Button | Primary creation action |
| Enable/disable protection | Switch | Immediate binary state |
| Enable/disable schedule | Switch | Immediate binary state |
| Select categories | Checkbox or Switch | Multiple independent choices |
| Choose one policy mode | Radio Button | Mutually exclusive choice |
| Add website rule | Text Field + Button | Structured domain entry |
| Filter activity | Filter Chips | Dataset filtering |
| Search devices/activity | Search | Large-list navigation |
| Temporary protection pause | Bottom Sheet | Contextual, temporary action |
| Delete/remove | Dialog | Consequential action |
| Confirm successful save | Snackbar | Lightweight feedback |
| Configure schedule time | Time Picker | Precise time input |
| Select date | Date Picker | Only when date is part of the rule |
| Show event status | Badge/Chip | Compact state communication |
| Navigate primary sections | Navigation Bar | Stable app-level navigation |

## 4. Component Priority

### Tier 1 — Core
These components should be treated as the default NetNest vocabulary:

- Top App Bar
- Navigation Bar
- Button
- Icon Button
- List / List Item
- Card
- Switch
- Checkbox
- Text Field
- Filter Chip
- Dialog
- Bottom Sheet
- Snackbar
- Progress Indicator

### Tier 2 — Frequent
- Badge
- Search
- FAB / Extended FAB
- Divider
- Menu
- Time Picker
- Radio Button

### Tier 3 — Conditional
Use only when the UX requirement is clear:

- Tabs
- Carousel
- Slider
- Tooltip
- Navigation Drawer
- Date Picker
- Assist Chip
- Input Chip

## 5. Screen Navigation Matrix

| Destination | Primary navigation location | Navigation pattern |
|---|---|---|
| Home | Bottom Navigation | Direct |
| Children | Bottom Navigation | Direct |
| Devices | Bottom Navigation | Direct |
| Activity | Bottom Navigation | Direct |
| Schedules | More | Secondary navigation |
| System Status | More | Secondary navigation |
| Settings | More | Secondary navigation |
| Child Detail | Children | Drill-down |
| Device Detail | Devices | Drill-down |
| Protection Detail | Child Detail | Drill-down |
| Schedule Editor | Schedules | Drill-down |
| Activity Detail | Activity | Drill-down |

## 6. State Matrix

| Component | Loading | Empty | Error | Offline | Disabled |
|---|---|---|---|---|---|
| List | Progress indicator | Empty-state message + action | Error + retry | Offline message + local recovery | Disabled rows where applicable |
| Button | Inline progress | N/A | Error feedback | Disable only if action truly requires connection | Reduced emphasis |
| Switch | Skeleton/progress where needed | N/A | Restore previous state + error | Explain local/cloud dependency | Disabled switch |
| Text Field | Enabled unless form unavailable | Placeholder/label | Supporting validation text | Disable only when necessary | Disabled field |
| Activity | Progress indicator | No activity explanation | Retry | Clearly identify unavailable source | N/A |
| Dashboard | Loading placeholders | Setup guidance | Recovery action | NetNest offline state | Individual unavailable sections |
| Dialog | N/A | N/A | Explicit error | Explain dependency | Disabled action |

## 7. Visual Rules

- Do not nest cards.
- Do not use elevation as decoration.
- Do not use a card for every piece of information.
- Prefer lists for repeated data.
- Prefer sections and dividers for hierarchy.
- Keep primary actions visually stronger than secondary actions.
- Use brand violet as the primary brand/accent role according to the color system.
- Use coral as an accent, not as normal body text where contrast is insufficient.
- Maintain consistent shape, spacing, typography, and icon sizing across screens.
- Expressiveness should support hierarchy and recognition, not add visual noise.

## 8. Compose Implementation Mapping

| Material concept | Compose implementation direction |
|---|---|
| Top App Bar | Material 3 `TopAppBar` family |
| Navigation Bar | Material 3 `NavigationBar` |
| Button | Material 3 Button variants |
| Icon Button | Material 3 IconButton variants |
| Card | Material 3 Card variants |
| List | Material 3 layout primitives + ListItem |
| Switch | Material 3 Switch |
| Checkbox | Material 3 Checkbox |
| Radio | Material 3 RadioButton |
| Text Field | Material 3 TextField / OutlinedTextField |
| Chips | Material 3 Assist/Filter/Input/Suggestion Chip families |
| Dialog | Material 3 AlertDialog / Dialog |
| Bottom Sheet | Material 3 ModalBottomSheet / appropriate sheet |
| Snackbar | Material 3 Snackbar + SnackbarHost |
| Progress | Material 3 LinearProgressIndicator / CircularProgressIndicator |
| FAB | Material 3 FloatingActionButton variants |
| Search | Material 3 search components/patterns appropriate to the current library |
| Time Picker | Material 3 TimePicker |
| Date Picker | Material 3 DatePicker |
| Menu | Material 3 DropdownMenu / menu components |

## 9. Decision Rule

When implementing a NetNest screen:

1. Check this matrix first.
2. Use the specified Material 3 component if it fits.
3. Check the detailed Material 3 component reference.
4. Check the screen specification for behavior and states.
5. Only introduce a custom Compose component when the Material 3 vocabulary cannot express the documented requirement.
6. Document the reason for any custom component in the design decisions/changelog.

## 10. Prototype Fidelity

The Stitch prototype should visually communicate the same component hierarchy defined here. Prototype-only custom styling must not become an implementation requirement unless it is added to the approved design system.
