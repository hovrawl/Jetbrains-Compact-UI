# Implementation Plan: Compact UI for JetBrains IDEs (Islands, Hover, Compact Mode, Vertical Tabs)

**Branch**: `001-build-a-plugin` | **Date**: 2025-10-12 | **Spec**: ../001-build-a-plugin/spec.md  
**Input**: Feature specification from `/specs/001-build-a-plugin/spec.md`

Note: This plan aligns with the ratified constitution at `.specify/memory/constitution.md` and the clarified spec.

## Summary

Deliver a Compact UI plugin that unifies side/bottom panes and their tool windows into “islands” with:
- Keyboard toggle actions per island (left/right/bottom) that open/close as a single unit and restore prior state.
- Optional hover‑to‑expand/collapse behavior (overlay when floating; reflow when pinned) with configurable delays and no focus theft.
- Global Compact Mode that hides all toolbars by default (incl. status bar), reveals on hover, with both global toggle and hold‑to‑reveal emergency access; fully user‑customizable scope.
- Vertical Tabs tool window that auto‑hides horizontal editor tabs by default, supports MRU ordering, and full keyboard navigation.

## Technical Context

**Language/Version**: Kotlin (JVM) + IntelliJ Platform (2023.3–2024.x)  
**Primary Dependencies**: IntelliJ Platform SDK (ToolWindowManager, Actions API, UI components), Kotlin stdlib  
**Storage**: IntelliJ PersistentStateComponent for user settings and island state (per‑user; optional per‑project overrides)  
**Testing**: IntelliJ Platform Test Framework + JUnit (template-based)  
**Target Platform**: JetBrains IDEs on Windows, macOS, Linux (latest two platform releases)  
**Project Type**: Single IntelliJ Platform plugin project (Gradle + Kotlin DSL)  
**Performance Goals**: 60 fps animations; hover expansion start ≤150 ms; completion ≤200 ms; reflow ≤200 ms  
**Constraints**: No EDT blocking; accessibility compliance (reduced motion, high contrast); minimal logging; graceful degradation of unavailable APIs  
**Scale/Scope**: N/A (desktop UI plugin); vertical tabs must remain responsive with ~200 open files

## Constitution Check

Gate assessment against `.specify/memory/constitution.md`:
- Compact by Default, Discoverable on Demand: PASS (hover targets, keymap actions, hold‑to‑reveal; onboarding hints planned)
- Pane/Island Unification: PASS (single unit open/close; state persistence)
- Keyboard‑First Control: PASS (actions per island; configurable)
- Predictable Hover Expand/Collapse: PASS (delays, hysteresis, no focus theft)
- Performance and Responsiveness: PASS (quantified targets; EDT avoidance)
- Accessibility and Inclusivity: PASS (keyboard alternatives; respect reduced motion, high contrast)
- Compatibility and Degradation: PASS (public APIs; runtime guards)
- Configurability and Safe Defaults: PASS (customizable scopes; emergency toggle)
- Privacy/Telemetry: PASS (none by default)
- Reliability and Safety Nets: PASS (defensive handling; minimal logging)
- Vertical Tabs First‑Class: PASS (MRU, keyboardable; hide editor tabs)
- Quality/Testing/Release: PASS (unit/UI tests planned; metrics captured)
- UX Consistency/Theming: PASS (platform theming)

No violations identified; proceed to Phase 0.

## Post-Design Constitution Check (after Phase 0/1)

- Artifacts created: [research.md](./research.md), [data-model.md](./data-model.md), [contracts/openapi.yaml](./contracts/openapi.yaml), [quickstart.md](./quickstart.md)
- Re-evaluation result: PASS — Designs adhere to principles (no EDT blocking, accessible alternatives, graceful degradation, test coverage planned).
- Notes: No new risks introduced. Keep performance targets and accessibility toggles enforced during implementation.

## Project Structure

### Documentation (this feature)

```
specs/001-build-a-plugin/
├── plan.md              # This file (/speckit.plan)
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
└── tasks.md             # Phase 2 output (/speckit.tasks)
```

### Source Code (repository root)

```
src/
├── main/
│  ├── kotlin/com/github/hovrawl/jetbrainscompactui/
│  │  ├── services/
│  │  ├── startup/
│  │  └── toolWindow/
│  └── resources/META-INF/plugin.xml
└── test/
   └── kotlin/
```

**Structure Decision**: Single IntelliJ plugin project; features implemented as actions, services, and UI components under `src/main/kotlin`, with persisted settings via PersistentStateComponent; tests under `src/test/kotlin` using IntelliJ test framework.
