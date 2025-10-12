<!--
Sync Impact Report
- Version change: 1.0.0 → 1.0.1
- Modified principles: None
- Added sections: None
- Removed sections: None
- Templates requiring updates:
  ✅ .specify/templates/plan-template.md (no vertical-tabs coupling found)
  ✅ .specify/templates/spec-template.md (generic; no updates needed)
  ✅ .specify/templates/tasks-template.md (generic; no updates needed)
  ✅ .github/prompts/* (no vertical-tabs coupling found)
- Runtime docs updated:
  ✅ README.md (removed Vertical Tabs feature bullet)
  ✅ specs/001-build-a-plugin/spec.md (removed Vertical Tabs story, FRs, entities, assumptions, SC, and mappings)
  ✅ specs/001-build-a-plugin/plan.md (removed Vertical Tabs scope items and checks)
  ✅ specs/001-build-a-plugin/tasks.md (removed Vertical Tabs phases/tasks and references)
  ✅ specs/001-build-a-plugin/contracts/openapi.yaml (removed vertical-tabs endpoints)
- Deferred TODOs: None
-->

# Project Constitution: Compact UI

Identity
- Project Name: Compact UI
- Plugin ID: com.github.hovrawl.jetbrainscompactui
- Repository: https://github.com/hovrawl/Jetbrains-Compact-UI
- Target Platforms: JetBrains IDEs (IntelliJ Platform 2023.3–2024.x)
- Constitution Version: 1.0.1
- Ratification Date: 2025-10-12
- Last Amended Date: 2025-10-12

## Principles

1. Naming Compliance (Non‑negotiable)
   - The plugin display name MUST NOT contain the word "JetBrains" or variants (e.g., "Jetbrains").
   - The Marketplace listing title and in‑IDE display name MUST be "Compact UI" (or agreed variant without reserved terms).
   - Repository slugs and documentation MAY mention JetBrains as a company or marketplace, but NOT as part of the plugin name.
   Rationale: Respect JetBrains trademark policies and Marketplace naming requirements.

2. Keyboard‑First, Compact UX
   - Core interactions MUST be accessible via keyboard shortcuts.
   - UI density MUST prioritize screen space, minimizing persistent chrome.
   - Hover‑reveal behaviors MUST be optional and never block keyboard workflows.
   Rationale: Deliver a distraction‑reduced, efficient workflow for power users.

3. Safety and Reversibility
   - Provide a global Compact Mode toggle that can fully revert to stock UI behavior.
   - Defaults MUST be sensible; experimental features MUST be opt‑in.
   - No destructive UI changes without an obvious escape hatch.
   Rationale: Ensure users can quickly recover from unexpected behaviors.

4. Performance and Responsiveness
   - UI operations MUST avoid blocking the EDT and keep interactions smooth.
   - Animations (if any) MUST degrade gracefully on low‑end hardware and respect reduced‑motion settings.
   - Features MUST remain responsive under typical project sizes.
   Rationale: Maintain a snappy IDE experience.

5. Accessibility and Respect for User Settings
   - Respect high‑contrast, reduced‑motion, and font scaling settings.
   - Click/target sizes MUST remain usable; color contrast MUST be sufficient.
   Rationale: Inclusivity and usability across diverse needs.

6. Platform Compatibility
   - Support IntelliJ Platform releases 2023.3–2024.x per project spec.
   - Use stable, documented IntelliJ APIs where possible; guard optional features.
   - Fail safely on older/newer IDEs—do not crash or corrupt state.
   Rationale: Predictable behavior across IDE versions.

7. Privacy by Default
   - No analytics/telemetry collection by default.
   - If diagnostics are ever added, they MUST be opt‑in, documented, and minimal.
   Rationale: Respect user privacy and expectations.

8. Testability and CI Discipline
   - Include unit tests for core logic where feasible; keep a passing CI baseline.
   - Critical flows (e.g., island toggles, Compact Mode) MUST have at least smoke tests.
   Rationale: Prevent regressions and ensure maintainability.

9. Clear User Communication
   - README and in‑product descriptions MUST accurately reflect capabilities and constraints.
   - Installation instructions MUST reference the approved plugin name (Compact UI).
   Rationale: Reduce support burden and avoid confusion.

10. Versioning and Releases
   - Follow Semantic Versioning for the plugin: MAJOR.MINOR.PATCH.
   - Breaking UX/behavior changes require a MAJOR bump and clear release notes.
   Rationale: Set expectations for consumers and maintainers.

## Governance

Amendments
- Propose changes via Pull Request referencing the impacted principles.
- Require at least one maintainer approval to merge.
- Upon merge, update Constitution Version per:
  - MAJOR: Remove/redefine principles incompatibly.
  - MINOR: Add principles or materially expand guidance.
  - PATCH: Clarifications/typo fixes without changing requirements.
- Set Last Amended Date to the merge date.

Compliance Reviews
- Before each release, confirm:
  - Plugin display name is "Compact UI" in plugin.xml and Marketplace metadata.
  - README and docs do not use reserved terms in the plugin name.
  - Target platform versions remain accurate.
  - Tests and CI status are green.

Exceptions
- Temporary deviations MUST be documented with scope, justification, and expiry date.

Ownership
- Maintainer(s): hovrawl (GitHub @hovrawl). Update this list as maintainers change.

Audit Log
- 2025-10-12: Constitution adopted as v1.0.0 (initial).
- 2025-10-12: Amended to v1.0.1 (PATCH) — Removed "Vertical Tabs" feature from project scope; updated specs/plan/tasks/README and contracts accordingly.
