# Research: Compact UI for JetBrains IDEs

Date: 2025-10-12  
Branch: 001-build-a-plugin  
Spec: ./spec.md

This document consolidates key decisions, rationale, and alternatives considered. No open "NEEDS CLARIFICATION" items remain in the spec.

## Island Unification and Toggle Actions

- Decision: Represent left/right/bottom as unified "islands" that open/close as a unit; provide actions: Toggle Left/Right/Bottom Island. Restore last active tool and size.
- Rationale: Aligns with user mental model; reduces friction and improves predictability. State restoration preserves flow.
- Alternatives: Manage tools individually (status quo) — rejected; confuses users by splitting container vs tool control.

## Hover Expand/Collapse (Overlay vs Reflow)

- Decision: Adaptive: overlay when floating (hover), reflow when pinned (toggled open). Configure dwell and collapse delays; add hysteresis.
- Rationale: Overlay favors peek interactions without layout jumps; reflow for persistent open state is stable and expected.
- Alternatives: Always overlay — rejected for pinned state; Always reflow — rejected for hover due to jitter and cost.

## Compact Mode Scope and Emergency Access

- Decision: Default Compact Mode hides all toolbars (including status bar); scope is user‑customizable. Provide both a global toggle and a hold‑to‑reveal shortcut.
- Rationale: Maximizes space savings with safe recovery and discoverability; configurable scope fits diverse preferences.
- Alternatives: Hide fewer bars (safer default) — rejected per owner guidance; No hold‑to‑reveal — rejected due to discoverability.

## Vertical Tabs

- Decision: Provide a Vertical Tabs tool window with MRU ordering, full keyboard navigation, and auto‑hide of horizontal tabs by default (user override).
- Rationale: Improves usability at scale and on wide monitors; reduces horizontal clutter.
- Alternatives: Keep both visible always — rejected (space waste by default).

## Pinned Island Concurrency (Per-Side)

- Decision: Only one pinned island per side; opening one auto‑closes the other on the same side; other sides remain independent.
- Rationale: Prevents cramped layouts and reduces cognitive overhead.
- Alternatives: Single global pinned island — too restrictive; Multiple per side — clutter and layout instability.

## Key APIs and Patterns (IntelliJ Platform)

- Decision:
  - Tool windows: ToolWindowManager/ToolWindow APIs for open/close, active tool tracking, and sizing.
  - Actions and keybindings: ActionManager + AnAction for toggle/compact/vertical tabs control; Keymap customization left to users.
  - State persistence: PersistentStateComponent for IslandPreferences, CompactModeSettings, VerticalTabsModel.
  - Hover detection and timers: Mouse listeners with Swing Timer/Alarm; ensure no EDT blocking and cancel on mouse out.
  - Accessibility: Respect IDE settings (reduced motion, high contrast); minimize animations accordingly; ensure keyboard alternatives exist.
  - Toolbar visibility: Interact with IDE root pane/toolbar components via supported APIs; guard with runtime capability checks and degrade gracefully where not supported.
- Rationale: Uses public/stable APIs where possible; guards experimental or version‑specific behavior.
- Alternatives: Custom window overlays — rejected due to fragility and cross‑IDE inconsistencies.

## Performance Targets and Logging

- Decision: Hover begin ≤150 ms; complete ≤200 ms; pinned reflow ≤200 ms; minimal INFO logging; errors with actionable context.
- Rationale: Keeps UX snappy and logs useful without noise.
- Alternatives: Heavier logging — rejected (noise); slower targets — rejected (UX impact).

## Testing Approach

- Decision: Unit tests for model/state logic; UI tests for toggle/hover/compact mode/vertical tabs; manual test plan per IDE version/theme.
- Rationale: Confidence across releases; covers core behaviors per constitution.
- Alternatives: Manual-only — rejected.

