<!--
Sync Impact Report
- Version change: none → v1.0.0
- Modified principles: n/a (initial ratification)
- Added sections: Principles; Governance
- Removed sections: none
- Templates requiring updates: 
  - .specify/templates/plan-template.md ⚠ pending (file not found)
  - .specify/templates/spec-template.md ⚠ pending (file not found)
  - .specify/templates/tasks-template.md ⚠ pending (file not found)
  - .specify/templates/commands/* ⚠ pending (directory not found)
  - README.md ✅ updated (plugin description aligned)
- Follow-up TODOs: none
-->

# Project Constitution: Jetbrains-Compact-UI

- Constitution Version: v1.0.0
- Ratification Date: 2025-10-12
- Last Amended Date: 2025-10-12

## Purpose
Jetbrains-Compact-UI enhances JetBrains IDEs with a compact, distraction‑reduced interface. It unifies "panes" and tool windows into cohesive islands, adds keyboard‑first toggles, introduces intelligent hover‑to‑expand behavior, provides a global compact mode that auto‑hides toolbars, and offers vertical tabs as a dedicated tool window.

## Principles

### 1. Compact by Default, Discoverable on Demand
- The UI MUST minimize persistent chrome while keeping core actions reachable.
- Hidden controls MUST be discoverable via hover, keyboard, or search.
- Default settings MUST avoid surprising users and preserve IDE parity.
Rationale: Reduces visual noise without sacrificing usability.

### 2. Pane/Island Unification
- Tool windows and side/bottom panes MUST be represented as islands (tabbed containers).
- Toggling an island affects both the pane container and its active tool window together.
- State (active tab, size, position) MUST persist across sessions.
Rationale: Users reason about a single unit, not two loosely coupled concepts.

### 3. Keyboard‑First Control
- Each island MUST have a configurable keybinding to toggle open/closed.
- Defaults MUST avoid conflicts with IDE platform bindings; collisions require explicit user consent.
- Keyboard actions MUST be accessible when focus is in editor, tool window, or dialogs where feasible.
Rationale: Efficient workflows rely on predictable, fast keyboard access.

### 4. Predictable Hover Expand/Collapse
- Islands MAY be set to float/collapse: hover expands to the last active tool; mouse‑out collapses.
- Implement dwell thresholds and hysteresis to avoid flicker and accidental activation.
- Hover behavior MUST NOT steal input focus unexpectedly; editor caret and selection are preserved.
- Provide explicit opt‑out and per‑island configuration.
Rationale: Encourages glanceable, low‑friction access without disruption.

### 5. Performance and Responsiveness
- Hover expansion SHOULD begin within 50–150ms and complete within 200ms on typical hardware.
- Animations MUST be smooth (target 60 fps) and cancelable; no long‑running UI thread work.
- Memory overhead MUST remain modest; do not retain heavy components when collapsed unless cached safely.
- Feature gates MUST disable behaviors on performance‑constrained environments.
Rationale: Compact UI is only valuable if it feels snappy and unobtrusive.

### 6. Accessibility and Inclusivity
- All hover‑only interactions MUST have keyboard alternatives.
- Respect IDE accessibility settings (reduced motion, high contrast, screen readers).
- Provide descriptive labels and announce state changes for assistive tech where supported.
Rationale: Compact must not exclude.

### 7. Compatibility and Graceful Degradation
- Support the latest two major JetBrains IDE platform releases unless documented otherwise.
- Use public, stable APIs where available; guard experimental APIs with runtime checks.
- Degrade gracefully when APIs are unavailable (disable feature, show tip, avoid errors).
Rationale: Stability across IDEs is essential.

### 8. Configurability and Safe Defaults
- Ship sensible defaults; expose settings per‑IDE and per‑project when appropriate.
- Settings MUST be exportable/importable via standard IDE mechanisms.
- Provide an emergency "Disable Compact UI" toggle that restores stock behavior immediately.
Rationale: Users can adapt the experience to their needs and recover quickly.

### 9. Data, Privacy, and Telemetry
- No analytics or telemetry is collected by default.
- If optional telemetry is later introduced, it MUST be opt‑in, documented, and minimal.
Rationale: Respect user privacy and organizational policies.

### 10. Reliability and Safety Nets
- Never block the EDT with long operations; offload to background threads with proper modality.
- Maintain robust null/edge‑case handling; prefer defensive programming at IDE boundaries.
- Log at INFO/DEBUG sparingly; avoid noisy logs by default.
Rationale: Compact UI must be dependable in daily use.

### 11. Vertical Tabs as a First‑Class Tool Window
- Provide a vertical tabs tool window that manages editor tabs independently of the editor header.
- Avoid duplicating tab UIs; migration MUST keep open file state and MRU ordering where possible.
- The vertical tabs UI MUST be navigable by keyboard and scale to large tab counts.
Rationale: Makes better use of vertical space and supports wide displays.

### 12. Quality, Testing, and Release Discipline
- Unit and UI tests MUST cover core behaviors (toggle, hover expand/collapse, compact mode, vertical tabs).
- Manual test plans MUST be documented for IDE versions and themes.
- Semantic versioning MUST be followed for plugin releases; changelogs detail user‑visible changes.
Rationale: Ship with confidence and traceability.

### 13. UX Consistency and Theming
- Follow IDE theming APIs; respect light/dark/contrast modes and accent colors.
- Use platform‑standard icons, spacing, and typography for a native look.
Rationale: Blends seamlessly with the IDE.

## Governance

### Amendment Procedure
- Proposals are submitted via pull request modifying this constitution.
- Each proposal includes: summary, rationale, principle changes, migration impact.
- Approval requires review by maintainers and at least one additional contributor.
- Once merged, update Last Amended Date and increment Constitution Version per policy.

### Versioning Policy (Constitution)
- MAJOR: Remove/redefine principles or change governance in backward‑incompatible ways.
- MINOR: Add new principles/sections or materially expand guidance.
- PATCH: Clarifications, wording, and non‑semantic refinements.

### Compliance Reviews
- Before releases that add or change UX, conduct a short constitution compliance check.
- Blockers: violations of Accessibility, Performance, or Reliability principles.
- Document exceptions with rationale and time‑boxed follow‑ups.

### Roles
- Maintainers: project owners with merge rights.
- Contributors: all community members via PRs/issues.
- Users: may file issues and feature requests; encouraged to participate in feedback.

### Review Cadence
- Quarterly review of principles against user feedback and IDE platform changes.
- Ad‑hoc amendments allowed when urgent platform/API changes occur.

