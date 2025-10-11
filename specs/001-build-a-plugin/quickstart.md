# Quickstart: Compact UI Plugin (Dev)

This guide helps you build, install, and try the Compact UI plugin locally.

## Prerequisites
- JDK 17+
- Gradle Wrapper (included)
- IntelliJ IDEA Community/Ultimate (2023.3+ recommended)

## Build

- On Windows (cmd):
  1. Build: `gradlew.bat build`
  2. Run tests: `gradlew.bat test`
  3. Run IDE with plugin: `gradlew.bat runIde`

## Try It

1. Launch the dev IDE (`runIde`).
2. Assign keybindings (Settings > Keymap):
   - Toggle Left Island
   - Toggle Bottom Island
   - Toggle Right Island
   - Compact Mode: Toggle
   - Compact Mode: Hold‑to‑Reveal (assign a key to hold)
3. Enable hover expand (Settings > Compact UI): per‑island, set dwell/collapse delays.
4. Toggle Vertical Tabs (View > Tool Windows > Vertical Tabs): horizontal tabs auto‑hide by default.
5. Compact Mode: enable via the action. Hover over toolbar regions to reveal, or hold the reveal key.

## Tips
- Accessibility: Enable reduced motion to minimize animations.
- Performance: Adjust hover delays if activation feels too sensitive.
- Safety: Use the emergency toggle to exit Compact Mode instantly.
# Data Model: Compact UI

Date: 2025-10-12  
Branch: 001-build-a-plugin

## Entities

### Island
- side: enum { left, right, bottom }
- isOpen: boolean
- pinned: boolean
- lastActiveToolId: string | null
- sizePx: int | null (persisted when pinned)
- updatedAt: datetime

Rules:
- At most one pinned island per side (FR-025).
- When opened via hover (not pinned), overlay editor; no layout reflow (FR-024).

### IslandPreferences
- side: enum { left, right, bottom }
- hoverEnabled: boolean (default: false)
- expandDelayMs: int (default: 150)
- collapseDelayMs: int (default: 250)
- defaultToolId: string | null

Validation:
- expandDelayMs ∈ [0, 1000]; collapseDelayMs ∈ [0, 2000]; collapseDelayMs ≥ expandDelayMs.

### CompactModeSettings
- enabled: boolean (default: false)
- scope: object
  - hideTopToolbar: boolean (default: true)
  - hideNavBar: boolean (default: true)
  - hideToolWindowStripes: boolean (default: true)
  - hideStatusBar: boolean (default: true)
- animationMs: int (default: 150; reduced to 0 when reduced motion)
- holdToRevealKey: string | null (user-assigned)

Rules:
- Provide both: global toggle and hold‑to‑reveal behavior (FR-023).
- Hidden UI must be available via hover or key within one step (SC‑008).

### VerticalTabsModel
- openFiles: array<FileRef>
- activeFile: FileRef | null
- order: enum { MRU, alphabetical } (default: MRU)
- horizontalTabsHidden: boolean (default: true when feature enabled)

Constraints:
- With many files (e.g., 200), navigation latency under 200 ms (SC‑005).

### FileRef
- path: string
- displayName: string
- projectId: string

## State Transitions

- Island.open(side, pinned=false):
  - If pinned=true: close any other pinned island on that side (FR‑025), set pinned=true, reflow editor.
  - If pinned=false: set isOpen=true, overlay editor; do not change pinned.
- Island.close(side): set isOpen=false; if pinned, set pinned=false; restore editor layout.
- CompactMode.enable()/disable(): toggle enabled; apply scope; show/hide via hover/hold‑to‑reveal as configured.
- VerticalTabs.enable(): set horizontalTabsHidden=true by default (FR‑010), can be overridden; keep MRU ordering.

## Persistence

- Use PersistentStateComponent to persist IslandPreferences, CompactModeSettings, VerticalTabsModel.
- Per‑user by default; consider per‑project overrides for Vertical Tabs ordering.

