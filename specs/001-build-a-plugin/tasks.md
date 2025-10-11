---
description: "Actionable, dependency-ordered tasks for the Compact UI plugin feature"
---

# Tasks: Compact UI for JetBrains IDEs (Islands, Hover, Compact Mode, Vertical Tabs)

Input: Design docs from `D:/Hovrawl/Jetbrains-Compact-UI/specs/001-build-a-plugin/`
Prerequisites discovered via script: FEATURE_DIR=`D:/Hovrawl/Jetbrains-Compact-UI/specs/001-build-a-plugin` | AVAILABLE_DOCS=[plan.md, spec.md, research.md, data-model.md (empty), contracts/openapi.yaml, quickstart.md (contains data model section)]

Tests: Optional. Not explicitly requested for TDD in spec; this plan includes independent test criteria per story but omits dedicated test tasks.

Organization: Tasks are grouped by user story to enable independent implementation and testing of each story.

Format: [ID] [P?] [Story] Description
- [P]: Can run in parallel (different files, no dependencies)
- [Story]: US1, US2, US3, US4
- Include exact file paths (relative to repo root)

Path Conventions (from plan.md)
- Single IntelliJ plugin project
- Source: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/`
- Resources: `src/main/resources/`
- Tests (if any): `src/test/kotlin/`

---

## Phase 1: Setup (Shared Infrastructure)

Purpose: Ensure plugin project skeleton and directories align with plan.md

- [ ] T001 Verify Gradle + IntelliJ plugin setup and target IDE range
  - Files: `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`
  - Ensure Kotlin/JVM + IntelliJ Platform (2023.3–2024.x) are configured; keep JDK 17+.
- [ ] T002 Validate base plugin metadata and extension root
  - File: `src/main/resources/META-INF/plugin.xml`
  - Confirm id, name, vendor placeholders present; ensure `resources/messages/MyBundle.properties` is loaded.
- [ ] T003 Create feature package skeletons per plan
  - Create directories under `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/`: `actions/`, `islands/`, `compact/`, `verticaltabs/`, `settings/`, `util/`

---

## Phase 2: Foundational (Blocking Prerequisites)

Purpose: Core models, state, services, and registrations that all stories build on

CRITICAL: Complete before any user story work begins

- [ ] T004 [P] Define core island models
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/IslandSide.kt` (enum: LEFT, RIGHT, BOTTOM)
  - File: `.../islands/IslandState.kt` (side, isOpen, pinned, lastActiveToolId, sizePx, updatedAt)
  - File: `.../islands/IslandPreferences.kt` (side, hoverEnabled, expandDelayMs, collapseDelayMs, defaultToolId)
- [ ] T005 [P] Define Compact Mode settings model
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/compact/CompactModeSettings.kt` (scope flags, animationMs, holdToRevealKey)
- [ ] T006 [P] Define Vertical Tabs models
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/verticaltabs/VerticalTabsModel.kt` (openFiles, activeFile, order, horizontalTabsHidden)
  - File: `.../verticaltabs/FileRef.kt` (path, displayName, projectId)
- [ ] T007 Implement persistent state component for all settings
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/settings/CompactUiState.kt`
  - Create PersistentStateComponent to persist IslandPreferences (per side), CompactModeSettings, VerticalTabsModel
  - Register service in plugin.xml
- [ ] T008 [P] Create IslandManager (Project service)
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/IslandManager.kt`
  - Responsibilities: unify ToolWindow panes as islands; toggle open/close; restore lastActiveTool & size; ensure one pinned per side (auto-close others on same side)
- [ ] T009 [P] Create HoverController skeleton (no-op behavior yet)
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/HoverController.kt`
  - Provide hooks: enable(side), disable(side), onPointerEnter/Leave, timers using Alarm; no focus theft
- [ ] T010 [P] Create CompactModeManager skeleton (App service)
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/compact/CompactModeManager.kt`
  - Provide methods: enable(), disable(), setScope(), applyAnimations(); include runtime capability guards
- [ ] T011 [P] Create Vertical Tabs ToolWindow skeleton
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/verticaltabs/VerticalTabsToolWindowFactory.kt`
  - Register ToolWindow id="Vertical Tabs"; content panel placeholder
- [ ] T012 Update plugin.xml for services and extensions
  - File: `src/main/resources/META-INF/plugin.xml`
  - Register: applicationService(CompactModeManager), projectService(IslandManager), PersistentStateComponent, ToolWindowFactory, a root action group id="CompactUI.Actions"
- [ ] T013 Create Settings UI skeleton (Configurable)
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/settings/CompactUiConfigurable.kt`
  - Register in plugin.xml; expose per-island hover enable/delays and compact mode scope placeholders
- [ ] T014 [P] Add ActionIds constants
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/actions/ActionIds.kt`
  - Provide: ToggleLeftIsland, ToggleRightIsland, ToggleBottomIsland, CompactModeToggle, CompactHoldReveal, VerticalTabsToggle (if needed)
- [ ] T015 [P] Platform/capability helpers and minimal logging
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/util/Platform.kt` (version guards, reduced motion check)
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/util/Log.kt`

Checkpoint: Foundation ready — user story implementation can now begin in parallel

---

## Phase 3: User Story 1 — Toggle islands via keyboard (Priority: P1) — MVP

Goal: Shortcut actions toggle each side/bottom island open/closed as a single unit (container + active tool)

Independent Test: With only the toggle feature enabled, invoking the action toggles the island container and its active tool as a single unit from anywhere in the IDE; opening one pinned island per side auto-closes other pinned ones on that side.

Implementation Tasks

- [ ] T016 [US1] Implement Toggle Left Island action
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/actions/islands/ToggleLeftIslandAction.kt`
  - Register in `plugin.xml` under `CompactUI.Actions`; no default shortcut
- [ ] T017 [P] [US1] Implement Toggle Right Island action
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/actions/islands/ToggleRightIslandAction.kt`
  - Register in `plugin.xml`
- [ ] T018 [P] [US1] Implement Toggle Bottom Island action
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/actions/islands/ToggleBottomIslandAction.kt`
  - Register in `plugin.xml`
- [ ] T019 [US1] Implement pinned open/close logic and state restore in IslandManager
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/IslandManager.kt`
  - Restore last active tool and previous size; reflow editor when pinned open
- [ ] T020 [US1] Persist island state transitions
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/settings/CompactUiState.kt`
  - Save lastActiveToolId, sizePx, isOpen/pinned per side
- [ ] T021 [US1] Default tool fallback behavior when none recorded
  - Files: IslandManager + `.../settings/CompactUiConfigurable.kt`
  - Provide configurable default tool per side
- [ ] T022 [US1] Action presentation and i18n strings
  - Files: `src/main/resources/META-INF/plugin.xml`, `src/main/resources/messages/MyBundle.properties`
  - Add action text/description; ensure discoverable in Keymap settings

Checkpoint: US1 independently functional (MVP). Keymap actions toggle islands correctly with per-side single pinned island policy.

---

## Phase 4: User Story 2 — Hover to expand/collapse islands (Priority: P2)

Goal: Islands expand on hover to last active tool and collapse on mouse-out with configurable delays; no focus theft; overlay when floating

Independent Test: With hover enabled and keybinds disabled, expansion begins after dwell threshold, overlays editor without layout shift, preserves editor focus, and collapses after configured delay.

Implementation Tasks

- [ ] T023 [US2] Implement HoverController behavior and timers
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/HoverController.kt`
  - Dwell/collapse delays, hysteresis; overlay expansion (unpinned) with zero layout reflow
- [ ] T024 [US2] Integrate hover with IslandManager
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/islands/IslandManager.kt`
  - Open unpinned on hover enter; collapse on leave; do not change pinned state
- [ ] T025 [US2] Settings: per-island hover enable + delay validation
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/settings/CompactUiConfigurable.kt`
  - Persist through `CompactUiState`; enforce ranges (expand 0–1000 ms, collapse 0–2000 ms; collapse ≥ expand)
- [ ] T026 [US2] Respect reduced motion and preserve editor focus
  - Files: `.../util/Platform.kt`, `.../islands/HoverController.kt`
  - Disable animations if reduced motion; no focus theft (caret/selection preserved)

Checkpoint: US2 independently functional with hover-only mode; editor focus and layout remain stable.

---

## Phase 5: User Story 3 — Global Compact Mode hides toolbars (Priority: P3)

Goal: Compact Mode hides top toolbar and other toolbars until hover; includes global toggle and hold-to-reveal

Independent Test: With compact mode enabled alone, toolbars auto-hide and reveal on hover; global toggle and hold-to-reveal shortcuts work; keyboard access remains.

Implementation Tasks

- [ ] T027 [US3] Implement CompactModeManager hide/show mechanics and hover reveal regions
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/compact/CompactModeManager.kt`
  - Hide: top toolbar, navigation bar, tool window stripes, status bar (default); hover targets restore visibility while hovered
  - Include runtime guards and graceful degradation across IDE versions
- [ ] T028 [P] [US3] Implement Compact Mode Toggle action
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/actions/compact/CompactModeToggleAction.kt`
  - Register in `plugin.xml`; no default shortcut
- [ ] T029 [P] [US3] Implement Hold-to-Reveal key dispatcher
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/compact/HoldToRevealDispatcher.kt`
  - Key press shows hidden UI; key release re-hides; link to settings key
- [ ] T030 [US3] Settings: scope flags and animation duration
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/settings/CompactUiConfigurable.kt`
  - Persist via `CompactUiState`; expose hideTopToolbar, hideNavBar, hideToolWindowStripes, hideStatusBar, animationMs
- [ ] T031 [US3] Respect reduced motion; emergency access discoverability
  - Files: `.../compact/CompactModeManager.kt`, `.../util/Platform.kt`, `plugin.xml`
  - Set animationMs=0 with reduced motion; ensure actions are searchable and documented

Checkpoint: US3 independently functional with toggle and hold-to-reveal; scope configurable; degrades gracefully.

---

## Phase 6: User Story 4 — Vertical Tabs tool window (Priority: P4)

Goal: Provide a dedicated vertical tabs tool window with MRU ordering, full keyboard navigation, and optional auto-hide of horizontal tabs

Independent Test: With only vertical tabs enabled, horizontal tabs auto-hide by default, open files are listed vertically with MRU ordering, and full keyboard navigation works.

Implementation Tasks

- [ ] T032 [US4] Implement Vertical Tabs UI and model wiring
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/verticaltabs/VerticalTabsToolWindowFactory.kt`
  - Build panel with JBList (or similar); populate from FileEditorManager; highlight active; maintain MRU order
- [ ] T033 [P] [US4] Implement keyboard navigation and actions
  - File: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/verticaltabs/VerticalTabsActions.kt`
  - Actions: up, down, select, close; connect to editor
- [ ] T034 [US4] Auto-hide horizontal editor tabs by default with override
  - Files: `.../verticaltabs/VerticalTabsToolWindowFactory.kt`, `.../settings/CompactUiState.kt`
  - On enable, hide horizontal tabs (UISettings); setting allows re-enabling
- [ ] T035 [US4] Persist Vertical Tabs preferences and performance tuning
  - Files: `.../verticaltabs/VerticalTabsModel.kt`, `.../settings/CompactUiState.kt`
  - Ensure responsiveness with large tab counts (virtualized list, lightweight renderer)

Checkpoint: US4 independently functional with MRU list, keyboard navigation, and horizontal tab visibility control.

---

## Phase N: Polish & Cross-Cutting Concerns

Purpose: Improvements across all stories

- [ ] T036 [P] Documentation updates (README, quickstart)
  - Files: `README.md`, `specs/001-build-a-plugin/quickstart.md`
  - Add usage notes, shortcuts list, settings guidance
- [ ] T037 Code cleanup and refactors across modules
  - Files: `src/main/kotlin/com/github/hovrawl/jetbrainscompactui/**`
- [ ] T038 Performance tuning of animations and hover thresholds
  - Files: `.../islands/HoverController.kt`, `.../compact/CompactModeManager.kt`
- [ ] T039 [P] Accessibility audit and adjustments
  - Files: `.../util/Platform.kt`, `.../*.kt`
  - Respect reduced motion, high contrast; ensure keyboard alternatives everywhere
- [ ] T040 Logging hardening (minimal by default; actionable errors)
  - Files: `.../util/Log.kt`, across services
- [ ] T041 Validate quickstart instructions end-to-end
  - File: `specs/001-build-a-plugin/quickstart.md`

---

## Contracts Mapping (from contracts/openapi.yaml)

- US1: POST /actions/islands/toggle → ToggleLeft/Right/BottomIsland actions via IslandManager
- US2: POST /actions/islands/hover → HoverController enter/leave handling
- US3: POST /actions/compact/toggle, POST /actions/compact/hold-reveal → CompactModeToggleAction, HoldToRevealDispatcher
- US4: POST /actions/vertical-tabs/enable, POST /actions/vertical-tabs/navigate → Vertical Tabs enable/hide behavior and navigation actions

---

## Dependencies & Execution Order

Phase Dependencies
- Setup (Phase 1): No dependencies — start immediately
- Foundational (Phase 2): Depends on Setup completion — BLOCKS all user stories
- User Stories (Phases 3–6): Depend on Foundational — may proceed in parallel or in priority order (P1 → P2 → P3 → P4)
- Polish (Final): Depends on desired user stories being complete

User Story Dependencies
- US1 (P1): No dependency on other stories (depends on Phase 2). Provides IslandManager needed by US2 integration.
- US2 (P2): Depends on IslandManager from US1 only for integration points, but can use skeleton from Phase 2 to develop independently. Deliver hover-only mode without toggles if needed.
- US3 (P3): Independent (CompactModeManager is app-level)
- US4 (P4): Independent; relies on ToolWindowFactory skeleton from Phase 2

Within Each User Story
- Models → Services → Actions/UI → Integration
- Persist settings before wiring UI
- Ensure story is independently testable before moving on

---

## Parallel Opportunities

- Phase 2: T004–T006 (models) can run in parallel; T008–T011 (service skeletons) can run in parallel; T014–T015 can run in parallel
- US1: T017 and T018 in parallel; T022 i18n can be parallel to T020 after action ids are fixed
- US2: T023 (behavior) and T025 (settings UI) can proceed in parallel; integrate at T024
- US3: T028 and T029 can proceed in parallel; T027 integrates them
- US4: T033 can proceed in parallel with T032; T034 integrates

Parallel Execution Examples
- US1: Run T017 and T018 together while T016 is under review; follow with T019–T021
- US2: Run T023 and T025 in parallel; then T024 integrates hover with IslandManager
- US3: Run T028 and T029 in parallel; then connect via T027/T030
- US4: Run T033 in parallel with T032; finalize with T034–T035

---

## Implementation Strategy

MVP First (US1 Only)
1. Complete Phase 1 (Setup)
2. Complete Phase 2 (Foundational)
3. Complete Phase 3 (US1 — Toggle islands)
4. Stop and validate US1 independently in a dev IDE session (runIde)

Incremental Delivery
1. Foundation ready → Deliver US1 (MVP)
2. Add US2 (hover) → Validate independently
3. Add US3 (Compact Mode) → Validate independently
4. Add US4 (Vertical Tabs) → Validate independently

---

## Independent Test Criteria (per story)

- US1: Actions toggle islands as a unit; reflow when pinned; auto-close other pinned island on same side; actions visible in Keymap without default shortcuts
- US2: Hover dwell expands island over editor with no layout shift; collapse after delay; editor focus/caret preserved; reduced motion respected
- US3: Compact Mode hides scoped toolbars by default; hover reveals targeted areas; global toggle and hold-to-reveal work; reduced motion disables animations
- US4: Vertical Tabs lists open files with MRU order; horizontal tabs auto-hide by default (override available); keyboard navigation (up/down/select/close) fully functional

---

## Notes

- Accessibility and performance targets: Begin expansion ≤150 ms; animations ≤200 ms; MRU navigation latency ≤200 ms (with ~200 files)
- Degrade gracefully where APIs are limited; prefer public/stable APIs and guard versions
- Minimal logging by default; provide actionable error messages

