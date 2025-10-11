# Feature Specification: Compact UI for JetBrains IDEs (Islands, Hover, Compact Mode, Vertical Tabs)

**Feature Branch**: `001-build-a-plugin`  
**Created**: 2025-10-12  
**Status**: Draft  
**Input**: User description: "Build a plugin for Jetbrains IDEs. The plugin is designed as a 'Compact UI' set of features. It will focus on reframing the tool windows from individual panes on the 'left, right and bottom' as a tab of that pane. The distinction is that right now you cannot toggle the pane open and close, only the tool window itself. Uniting the two concepts of panes/islands will allow us extra functionality. The first functionality we want is to add a keybind to toggle each island open and closed. The next is to allow a 'floating and collapsing' behaviour of the islands, where you can mouse over the island and it will expand to the previously open tool, after mousing out it will close down. The next feature is the full compact mode, primarily focussing on the top toolbar of the window but extending to all over toolbars around the ide, we will hide them entirely, and when mousing over where they were before we re-show them. The next feature will be a vertical tabs feature. With moving/removing the horizontal tabs from the current code editor pane, and having it as its own tool window to manage all our code tabs."

## Clarifications

### Session 2025-10-12

- Q: What should Compact Mode hide by default? → A: Default D (hide all toolbars, including status bar), allow customization
- Q: Should enabling Vertical Tabs auto-hide horizontal editor tabs by default? → A: Auto-hide immediately when Vertical Tabs is enabled (user can override)
- Q: How should the “Emergency Disable/Reveal” for Compact Mode be accessed? → A: Both toggle and hold-to-reveal (global toggle and hold key)
- Q: When an island expands on hover, should it overlay or reflow the editor? → A: Adaptive — overlay when floating; reflow when pinned
- Q: When opening islands via toggle, should other pinned islands auto-close? → A: One per side (opening a left/right/bottom island closes other islands on the same side only)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Toggle islands via keyboard (Priority: P1)

As a keyboard‑first user, I want a shortcut to toggle each side/bottom island open/closed so I can quickly reveal or hide the active tool area without using the mouse.

**Why this priority**: Frequent, low‑friction access drives adoption; this provides immediate value even without other features.

**Independent Test**: With only the toggle feature enabled, verify that pressing the assigned action toggles the corresponding island container and its active tool window as a single unit (open/close) from anywhere in the IDE.

**Acceptance Scenarios**:

1. Given focus is in the editor and the left island is closed, When the user invokes "Toggle Left Island", Then the left island opens to its last active tool and previous size.
2. Given the left island is open, When the user invokes "Toggle Left Island" again, Then the entire left island (container + tool) closes.
3. Given no default shortcut is assigned, When the user opens Keymap settings, Then the actions "Toggle Left Island", "Toggle Bottom Island", and "Toggle Right Island" are discoverable and bindable without conflicts.
4. Given an island is opened via a toggle (pinned open), When it becomes visible, Then the editor reflows to make space and remains until the island is closed.
5. Given a right-side island is already pinned open, When the user toggles a different right-side island to open, Then the previously pinned right-side island closes automatically and the newly opened one remains pinned; left/bottom islands remain unaffected.

---

### User Story 2 - Hover to expand/collapse islands (Priority: P2)

As a mouse user, I want islands to expand on hover to the last active tool and collapse when I move away so I can glance at information without leaving my flow.

**Why this priority**: Complements the keyboard toggle and supports glanceable workflows.

**Independent Test**: With hover behavior enabled and keybinds disabled, verify expand/collapse behavior works with sensible delays and no focus theft.

**Acceptance Scenarios**:

1. Given hover expand is enabled and the right island is collapsed, When the pointer dwells near the right edge for the configured threshold, Then the right island expands to the last active tool.
2. Given an island is expanded via hover, When the pointer leaves the island for longer than the configured collapse delay, Then the island collapses.
3. Given the editor has selection/caret, When an island expands/collapses, Then editor focus/caret is preserved and not stolen.
4. Given hover expand is enabled, When an island expands on hover, Then it overlays the editor without causing layout reflow; When the pointer leaves and the island collapses, Then the editor content does not jump.

---

### User Story 3 - Global Compact Mode hides toolbars (Priority: P3)

As a user who prefers a distraction‑reduced layout, I want a compact mode that hides the top toolbar and other toolbars until I hover where they were, so I can maximize content space while retaining discoverability.

**Why this priority**: Provides tangible space savings across screens and IDEs.

**Independent Test**: With compact mode enabled alone, verify top/auxiliary toolbars auto‑hide, reappear on hover, and remain keyboard accessible.

**Acceptance Scenarios**:

1. Given Compact Mode is enabled, When the user is not hovering over the top toolbar region, Then the toolbar is hidden and no controls are visible.
2. Given Compact Mode is enabled, When the user hovers over the top toolbar region, Then the toolbar fades in within the configured animation duration and is fully interactive.
3. Given Compact Mode is enabled, When the user disables the feature via the emergency toggle, Then all toolbars immediately return to default visibility.
4. Given Compact Mode is enabled, When the user presses and holds the configured hold-to-reveal key, Then all hidden UI surfaces are revealed only while the key is held, and they re-hide upon release.
5. Given Compact Mode is enabled, When the user invokes the global Compact Mode toggle action, Then Compact Mode is disabled immediately and all toolbars remain visible until re-enabled.

---

### User Story 4 - Vertical Tabs tool window (Priority: P4)

As a user working with many files, I want editor tabs in a dedicated vertical tool window with keyboard navigation so I can manage tabs efficiently without consuming horizontal space.

**Why this priority**: Significant usability boost for wide monitors and large tab counts.

**Independent Test**: With only vertical tabs enabled, verify editor horizontal tabs can be hidden, open files are listed in a vertical tool window with MRU ordering, and navigation works fully by keyboard.

**Acceptance Scenarios**:

1. Given vertical tabs are enabled, When the user opens multiple files, Then they appear in the vertical tabs list with the active file highlighted and MRU order maintained.
2. Given vertical tabs are enabled, When the user toggles "Hide Editor Tabs", Then the horizontal editor tabs are hidden without losing open file state.
3. Given the vertical tabs tool window has focus, When the user performs keyboard navigation (up/down, select, close), Then the corresponding editor tab actions occur.
4. Given vertical tabs are enabled (default settings), When the feature is turned on, Then the horizontal editor tabs are automatically hidden, and a setting allows restoring them if desired.

---

### Edge Cases

- Keymap conflicts: What happens when a user assigns a shortcut already used elsewhere? The action should warn and allow override per standard keymap behavior.
- Rapid hover oscillation: Dwell and collapse thresholds should prevent flicker when the pointer skirts the boundary.
- Performance constraints: On low‑end systems, animations should reduce or disable per accessibility/performance settings.
- Accessibility: With reduced motion enabled, animations should be minimized or replaced with instant transitions.
- Multi‑monitor/window sizes: Behavior should be consistent across windowed/fullscreen modes and HiDPI scaling.
- No previous active tool: If an island has never been opened, expand to a sensible default tool or show a placeholder prompt.
- Hidden toolbars + hover target: Ensure hover hit‑area is discoverable and not too small to trigger reliably.
- Large tab counts: Vertical tabs must remain responsive and navigable with hundreds of open files.
- With the status bar hidden by default, ensure system notifications, progress indicators, and status widgets remain reachable (hover‑to‑reveal region and keyboard access); provide fallback surfacing (e.g., balloons or a minimal indicator) if needed.

## Assumptions

- Default keybindings are not pre‑assigned to avoid conflicts; users bind them in Keymap. Actions are always available by name.
- Hover behavior is opt‑in and per‑island configurable; defaults are off to avoid surprises.
- Compact Mode hides the top toolbar and other non‑essential toolbars; status bar remains visible by default.
- Vertical tabs can hide the horizontal editor tabs while preserving open files and MRU ordering. Users can toggle this at any time.
- Enabling Vertical Tabs auto‑hides the horizontal editor tabs by default; users can disable this behavior in settings.
- All settings persist per user across projects, with per‑project overrides where supported by the host IDE.
- Default Compact Mode scope is to hide all toolbars, including the status bar; users can customize the scope to be less aggressive (e.g., keep specific bars visible).
- Compact Mode provides both a global toggle and a hold-to-reveal shortcut for emergency access to hidden UI.
- Hover-floating expansions overlay the editor (no layout shift); pinned islands reflow the editor to make space.
- When pinning islands via toggle, only one pinned island per side is allowed by default; islands on different sides can be pinned concurrently.

## Dependencies

- Runs on supported JetBrains IDE versions (latest two major platform releases), honoring available UI capabilities; features gracefully disable if unavailable.
- Relies on the IDE’s concept of side/bottom tool window panes, keymap actions, toolbar visibility controls, and persisted user settings.
- Requires standard mouse and keyboard input events; accessibility preferences (reduced motion, high contrast) are respected.
- No external services or network connectivity are required for core functionality.

## Requirements *(mandatory)*

### Functional Requirements

- FR-001: The system MUST unify side/bottom panes and their tool windows into "islands" that open/close as a single unit (container + active tool window).
- FR-002: The system MUST provide discrete actions: "Toggle Left Island", "Toggle Bottom Island", and "Toggle Right Island" discoverable in the Keymap.
- FR-003: By default, no keyboard shortcuts are pre‑assigned to these actions to avoid conflicts; users MUST be able to assign shortcuts.
- FR-004: When toggling an island open, the system MUST restore the last active tool and the island’s previous size/position.
- FR-005: The system MUST provide an optional hover expand/collapse mode per island with configurable dwell (expand) and collapse delays.
- FR-006: Hover expansion/collapse MUST NOT steal input focus from the editor or active component.
- FR-007: The system MUST provide a Compact Mode that, by default, hides all toolbars including the status bar when inactive and reveals them on hover in the relevant regions; the scope MUST be user‑customizable.
- FR-008: Compact Mode MUST include an emergency toggle to instantly restore default toolbar visibility.
- FR-009: The system MUST provide a Vertical Tabs tool window listing all open files, highlighting the active file, and supporting MRU ordering.
- FR-010: When Vertical Tabs is enabled, the system MUST auto‑hide the horizontal editor tabs by default without losing open file state; users MUST be able to re‑enable horizontal tabs via a setting.
- FR-011: Vertical tabs MUST support full keyboard navigation (move focus, open/activate, close, context actions where applicable).
- FR-012: All feature settings (per‑island hover, delays, compact mode, vertical tabs options) MUST persist across sessions.
- FR-013: The system SHOULD meet responsiveness targets: hover expansion begins within 50–150 ms; animations complete within 200 ms on typical hardware.
- FR-014: The system MUST respect accessibility settings (reduced motion, high contrast) and provide keyboard alternatives for hover actions.
- FR-015: The system MUST degrade gracefully where platform capabilities are unavailable (feature disables cleanly without errors).
- FR-016: The system MUST avoid collecting analytics/telemetry by default; any future telemetry MUST be opt‑in (out of scope for this feature).
- FR-017: The system MUST log minimally by default and avoid noisy logs; errors are reported with actionable context.
- FR-018: The system SHOULD provide onboarding hints/tooltips for first use of Compact Mode and Vertical Tabs.
- FR-019: The system MUST provide per‑island configuration (enable hover, delays, default tool when none recorded).
- FR-020: The system MUST preserve editor caret/selection state during all island and toolbar transitions.
- FR-021: The Compact Mode scope MUST be configurable to include/exclude specific UI surfaces (e.g., top toolbar, navigation bar, tool window stripes, status bar).
- FR-022: Users MUST be able to override the default Vertical Tabs behavior to keep horizontal tabs visible while Vertical Tabs are enabled.
- FR-023: Compact Mode MUST expose both (a) a global keyboard toggle to enable/disable the mode and (b) a hold-to-reveal shortcut that reveals hidden UI only while held.
- FR-024: Hover-floating island expansions MUST overlay the editor without reflow; when an island is pinned/open via toggle, the layout MUST reflow to accommodate it until closed.
- FR-025: When an island is opened (pinned) via toggle, the system MUST auto‑close any other pinned island on the same side; islands on different sides MAY remain pinned simultaneously.

### Key Entities *(include if feature involves data)*

- Island: Represents a unified container for a side/bottom pane and its tool windows. Attributes: side (left/right/bottom), isOpen, pinned, lastActiveTool, size.
- IslandPreferences: Per‑island settings including hoverEnabled, expandDelayMs, collapseDelayMs, defaultTool.
- CompactModeSettings: Flags controlling which toolbars auto‑hide, hover reveal regions, animation durations.
- VerticalTabsModel: Collection of open files/tabs with active index and MRU ordering.
- Persistence: Storage of preferences and last known state across sessions.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- SC-001: Users can toggle any island open/closed via a bound shortcut in under 250 ms from action invocation, measured on typical hardware.
- SC-002: With hover enabled, islands begin expansion within 150 ms of dwell and complete in under 200 ms; collapse occurs within 300 ms of mouse‑out.
- SC-003: In a usability test, 90% of users can enable Compact Mode and reveal the top toolbar on hover without guidance.
- SC-004: Screen real estate used by static toolbars is reduced by at least 30% in Compact Mode in a standard IDE window configuration.
- SC-005: With 200 open files, Vertical Tabs remains responsive (navigation latency under 200 ms) and supports full keyboard navigation.
- SC-006: No crashes or uncaught errors are reported across a 1‑week beta with at least 20 active users; error log noise does not increase over baseline.
- SC-007: Accessibility check: With reduced motion enabled, all animations are minimized or disabled, and all actions remain keyboard achievable.
- SC-008: With Compact Mode default scope, users can access any hidden toolbar/status information within one hover or one keystroke.
- SC-009: Hold-to-reveal responsiveness: hidden UI appears within 150 ms of key press and re-hides within 150 ms of key release on typical hardware.
- SC-010: Hover expansions cause zero editor layout shift; when pinned, reflow completes within 200 ms and caret/viewport are preserved.
