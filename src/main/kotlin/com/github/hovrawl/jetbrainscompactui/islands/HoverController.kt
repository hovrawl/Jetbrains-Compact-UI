package com.github.hovrawl.jetbrainscompactui.islands

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState
import com.github.hovrawl.jetbrainscompactui.util.Platform
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.util.Alarm

@Service(Service.Level.PROJECT)
class HoverController(private val project: Project) {
    private val log = Logger.getInstance(HoverController::class.java)
    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, project)

    private data class Pending(var enter: Boolean = false, var leave: Boolean = false)
    private val pending = mutableMapOf<IslandSide, Pending>()

    // Grace period after opening to avoid flaky initial leave before the sliding panel settles
    private val suppressLeaveUntil: MutableMap<IslandSide, Long> = mutableMapOf()
    private fun now() = System.currentTimeMillis()

    private val state: CompactUiState get() = service()
    private val islands: IslandManager get() = project.service()
    private val compact: CompactModeManager get() = service()

    fun enable(side: IslandSide) {
        log.info("Enable hover for $side")
        pending[side] = Pending()
    }

    fun disable(side: IslandSide) {
        log.info("Disable hover for $side")
        pending.remove(side)
    }

    fun onPointerEnter(side: IslandSide) {
        val prefs = state.data.islands[side]?.validated() ?: return
        val hoverAllowed = prefs.hoverEnabled || compact.settings.enabled
        if (!hoverAllowed) return
        val delay = if (Platform.isReducedMotionEnabled()) 0 else prefs.expandDelayMs
        val p = pending.getOrPut(side) { Pending() }
        p.enter = true
        p.leave = false
        alarm.cancelAllRequests()
        alarm.addRequest({
            if (p.enter && !p.leave) {
                when (prefs.hoverType) {
                    HoverType.SLIDE -> {
                        islands.open(side, pinned = false, transientPinned = false, hoverType = HoverType.SLIDE)
                        // Suppress leave briefly to let the UI attach and our edge watcher pick up rectangles
                        suppressLeaveUntil[side] = now() + 260L
                        // Re-check visibility shortly after; if not open while we still intend to be, reopen once
                        alarm.addRequest({
                            if (p.enter && !p.leave && !islands.isOpen(side)) {
                                islands.open(side, pinned = false, transientPinned = false, hoverType = HoverType.SLIDE)
                                suppressLeaveUntil[side] = now() + 200L
                            }
                        }, 160)
                    }
                    HoverType.PUSH -> {
                        islands.open(side, pinned = true, transientPinned = true, hoverType = HoverType.PUSH)
                        suppressLeaveUntil[side] = now() + 200L
                    }
                }
            }
        }, delay)
    }

    fun onPointerLeave(side: IslandSide) {
        val prefs = state.data.islands[side]?.validated() ?: return
        val hoverAllowed = prefs.hoverEnabled || compact.settings.enabled
        if (!hoverAllowed) return
        // If we just opened, ignore transient leave flicker
        val until = suppressLeaveUntil[side] ?: 0L
        if (now() < until) return
        val delay = if (Platform.isReducedMotionEnabled()) 0 else prefs.collapseDelayMs
        val p = pending.getOrPut(side) { Pending() }
        p.leave = true
        p.enter = false
        alarm.cancelAllRequests()
        alarm.addRequest({
            if (p.leave && !p.enter) {
                val pinned = state.data.islandStates[side]?.pinned == true
                if (!pinned) {
                    islands.close(side)
                }
            }
        }, delay)
    }
}
