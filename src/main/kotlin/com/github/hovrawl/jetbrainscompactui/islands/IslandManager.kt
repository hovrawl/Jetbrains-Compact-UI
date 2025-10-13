package com.github.hovrawl.jetbrainscompactui.islands

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState
import java.awt.KeyboardFocusManager
import javax.swing.SwingUtilities

@Service(Service.Level.PROJECT)
class IslandManager(private val project: Project) {

    private val log = Logger.getInstance(IslandManager::class.java)

    private val appState: CompactUiState get() = service()

    // Track previous view mode for transient hover opens (type + autoHide)
    private data class PrevViewState(val typeEnum: Any?, val autoHide: Boolean?)
    private val prevView: MutableMap<String, PrevViewState> = mutableMapOf()

    // Track which tool window we opened via hover on each side (SLIDE mode)
    private val hoverOwned: MutableMap<IslandSide, String?> = mutableMapOf(
        IslandSide.LEFT to null,
        IslandSide.RIGHT to null,
        IslandSide.BOTTOM to null,
    )

    // Short suppression to avoid closing during manual switching between tools on the same side
    private val suppressCloseUntil: MutableMap<IslandSide, Long> = mutableMapOf(
        IslandSide.LEFT to 0L,
        IslandSide.RIGHT to 0L,
        IslandSide.BOTTOM to 0L,
    )

    private fun now() = System.currentTimeMillis()

    fun shouldSuppressClose(side: IslandSide): Boolean = (suppressCloseUntil[side] ?: 0L) > now()

    fun toggle(side: IslandSide, pinned: Boolean = true) {
        val manager = ToolWindowManager.getInstance(project)
        val anyVisible = toolWindowsOnSide(manager, side).any { it.isVisible }
        if (anyVisible) close(side) else open(side, pinned)
    }

    fun hoverEnter(side: IslandSide) { project.service<HoverController>().onPointerEnter(side) }
    fun hoverLeave(side: IslandSide) { project.service<HoverController>().onPointerLeave(side) }

    fun open(
        side: IslandSide,
        pinned: Boolean = false,
        transientPinned: Boolean = false,
        hoverType: HoverType? = null,
    ) {
        if (pinned && !transientPinned) hideAllOnSide(side)

        val state = appState.data
        val prefs = state.islands[side]?.validated() ?: IslandPreferences(side)
        val manager = ToolWindowManager.getInstance(project)

        val preferred = state.islandStates[side]?.lastActiveToolIds
            .takeIf { !it.isNullOrEmpty() }
            ?: prefs.defaultToolId?.let { listOf(it) }
            ?: emptyList()

        val candidates = selectToolWindowsForSide(manager, side, preferred)
        // In SLIDE mode, only open one tool window to avoid overlapping overlays
        val toOpen = if (hoverType == HoverType.SLIDE) candidates.take(1) else candidates
        if (toOpen.isNotEmpty()) {
            val focusOwner = if (!pinned || transientPinned) KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner else null

            // If SLIDE, hide any other visible tool windows on this side first to avoid stacking under/over
            if (hoverType == HoverType.SLIDE) {
                val keepIds = toOpen.map { it.id }.toSet()
                hideOthersOnSideRestoringView(side, keepIds)
            }

            // Snapshot previous view mode BEFORE any changes (including show()), as show() may force a default
            toOpen.forEach { tw ->
                if (hoverType != null && !prevView.containsKey(tw.id)) {
                    prevView[tw.id] = PrevViewState(typeEnum = getType(tw), autoHide = getAutoHide(tw))
                }
            }

            // Pre-apply desired hover view mode so the first show() uses it and avoids flicker
            if (hoverType != null) {
                toOpen.forEach { tw -> applyHoverViewMode(tw, hoverType) }
            }

            // Show after view mode has been set to minimize open-close-open flashes
            toOpen.forEach { it.show() }

            // Mark hover-owned if this was a hover SLIDE open (unpinned)
            if (hoverType == HoverType.SLIDE && !pinned) {
                hoverOwned[side] = toOpen.firstOrNull()?.id
            }

            // Then enforce desired hover view mode (Slide/Push) on EDT after show() to win races
            if (hoverType != null) {
                val windows = toOpen.toList()
                SwingUtilities.invokeLater {
                    windows.forEach { tw ->
                        // Only re-apply if still visible and still the current hover-owned on this side (for SLIDE)
                        if (hoverType == HoverType.SLIDE) {
                            val twSide = when (tw.anchor) {
                                com.intellij.openapi.wm.ToolWindowAnchor.LEFT -> IslandSide.LEFT
                                com.intellij.openapi.wm.ToolWindowAnchor.RIGHT -> IslandSide.RIGHT
                                com.intellij.openapi.wm.ToolWindowAnchor.BOTTOM -> IslandSide.BOTTOM
                                else -> null
                            }
                            if (twSide != null && hoverOwned[twSide] == tw.id && tw.isVisible) {
                                applyHoverViewMode(tw, hoverType)
                            }
                        } else {
                            applyHoverViewMode(tw, hoverType)
                        }
                    }
                }
            }

            if (focusOwner != null) {
                SwingUtilities.invokeLater { focusOwner.requestFocusInWindow() }
            }

            val persistPinned = if (transientPinned && pinned) false else pinned
            setState(side, isOpen = true, pinned = persistPinned, lastActiveToolIds = toOpen.map { it.id }.toMutableList())
        } else {
            log.warn("No tool windows found for side=$side to open")
            setState(side, isOpen = false, pinned = false)
        }
    }

    fun close(side: IslandSide) {
        val manager = ToolWindowManager.getInstance(project)
        val visible = toolWindowsOnSide(manager, side).filter { it.isVisible }
        val visibleIds = visible.map { it.id }.take(2)
        if (visibleIds.isNotEmpty()) updateLastActiveTools(side, visibleIds)

        // Restore previously saved view modes for transient hover windows
        visible.forEach { tw ->
            prevView.remove(tw.id)?.let { prev ->
                prev.typeEnum?.let { setType(tw, it) }
                prev.autoHide?.let { setAutoHide(tw, it) }
            }
        }

        toolWindowsOnSide(manager, side).forEach { tw -> if (tw.isVisible) tw.hide() }
        setState(side, isOpen = false, pinned = false)
        // Clear hover-owned marker for this side
        hoverOwned[side] = null
    }

    // Called when a tool window is shown (possibly manually by the user). If a different hover-opened
    // sliding window exists on the same side, make the newly shown tool the owner and hide others.
    fun onToolWindowShown(tw: ToolWindow) {
        try {
            val side = when (tw.anchor) {
                com.intellij.openapi.wm.ToolWindowAnchor.LEFT -> IslandSide.LEFT
                com.intellij.openapi.wm.ToolWindowAnchor.RIGHT -> IslandSide.RIGHT
                com.intellij.openapi.wm.ToolWindowAnchor.BOTTOM -> IslandSide.BOTTOM
                else -> return
            }
            val prefs = appState.data.islands[side]?.validated() ?: return
            // Always record the newly shown tool as the most recent for this side
            updateLastActiveTools(side, listOf(tw.id))

            if (prefs.hoverType == HoverType.SLIDE) {
                // Suppress hover-close for a short window to avoid collapsing during manual switching
                suppressCloseUntil[side] = now() + 500L
            }

            if (prefs.hoverType != HoverType.SLIDE) return

            // Transfer ownership to whatever is now shown
            hoverOwned[side] = tw.id

            // After the new tool is visible, hide any other visible tools on this side to avoid stacking
            SwingUtilities.invokeLater {
                val manager = ToolWindowManager.getInstance(project)
                val keep = setOf(tw.id)
                toolWindowsOnSide(manager, side).forEach { other ->
                    if (other.id !in keep && other.isVisible) {
                        // Restore view for the other if we modified it, then hide
                        prevView.remove(other.id)?.let { prev ->
                            try { prev.typeEnum?.let { setType(other, it) } } catch (_: Throwable) {}
                            try { prev.autoHide?.let { setAutoHide(other, it) } } catch (_: Throwable) {}
                        }
                        other.hide()
                    }
                }
            }
        } catch (_: Throwable) {
            // ignore safety
        }
    }

    fun isOpen(side: IslandSide): Boolean {
        val manager = ToolWindowManager.getInstance(project)
        return toolWindowsOnSide(manager, side).any { it.isVisible }
    }

    private fun setState(
        side: IslandSide,
        isOpen: Boolean,
        pinned: Boolean,
        lastActiveToolIds: MutableList<String>? = null,
        sizePx: Int? = null,
    ) {
        val prev = appState.data.islandStates[side]
        appState.data.islandStates[side] = IslandState(
            side = side,
            isOpen = isOpen,
            pinned = pinned,
            lastActiveToolIds = lastActiveToolIds ?: prev?.lastActiveToolIds?.toMutableList() ?: mutableListOf(),
            sizePx = sizePx ?: prev?.sizePx,
        )
    }

    private fun updateLastActiveTools(side: IslandSide, toolIds: List<String>) {
        val prev = appState.data.islandStates[side]
        appState.data.islandStates[side] = IslandState(
            side = side,
            isOpen = prev?.isOpen ?: false,
            pinned = prev?.pinned ?: false,
            lastActiveToolIds = toolIds.take(2).toMutableList(),
            sizePx = prev?.sizePx,
        )
    }

    private fun selectToolWindowsForSide(
        manager: ToolWindowManager,
        side: IslandSide,
        preferredIds: List<String>
    ): List<ToolWindow> {
        val fromPreferred = preferredIds.mapNotNull { id -> manager.getToolWindow(id)?.takeIf { anchorMatches(it, side) } }
        if (fromPreferred.isNotEmpty()) return fromPreferred.take(2)
        return toolWindowsOnSide(manager, side).firstOrNull()?.let { listOf(it) } ?: emptyList()
    }

    private fun hideAllOnSide(side: IslandSide) {
        val manager = ToolWindowManager.getInstance(project)
        toolWindowsOnSide(manager, side).forEach { tw -> if (tw.isVisible) tw.hide() }
    }

    private fun hideOthersOnSideRestoringView(side: IslandSide, keepIds: Set<String>) {
        val manager = ToolWindowManager.getInstance(project)
        toolWindowsOnSide(manager, side).forEach { tw ->
            if (tw.isVisible && !keepIds.contains(tw.id)) {
                // Restore view mode for this tool window before hiding
                prevView.remove(tw.id)?.let { prev ->
                    try { prev.typeEnum?.let { setType(tw, it) } } catch (_: Throwable) {}
                    try { prev.autoHide?.let { setAutoHide(tw, it) } } catch (_: Throwable) {}
                }
                tw.hide()
            }
        }
    }

    // --- View mode helpers ---
    private fun applyHoverViewMode(tw: ToolWindow, hover: HoverType) {
        try {
            if (!prevView.containsKey(tw.id)) {
                prevView[tw.id] = PrevViewState(typeEnum = getType(tw), autoHide = getAutoHide(tw))
            }
            when (hover) {
                HoverType.SLIDE -> {
                    if (!setType(tw, toolWindowTypeConst("SLIDING"))) {
                        setAutoHide(tw, true)
                    }
                }
                HoverType.PUSH -> {
                    val ok = setType(tw, toolWindowTypeConst("DOCKED"))
                    if (!ok) {
                        setAutoHide(tw, false)
                    } else {
                        setAutoHide(tw, false)
                    }
                }
            }
        } catch (t: Throwable) {
            log.debug("applyHoverViewMode failed for ${tw.id}: ${t.message}")
        }
    }

    private fun getAutoHide(tw: ToolWindow): Boolean? = try {
        val m = tw.javaClass.methods.firstOrNull { it.name in listOf("isAutoHide", "getAutoHide") && it.parameterCount == 0 }
        (m?.invoke(tw) as? Boolean)
    } catch (_: Throwable) { null }

    private fun setAutoHide(tw: ToolWindow, autoHide: Boolean): Boolean = try {
        val m = tw.javaClass.methods.firstOrNull { it.name == "setAutoHide" && it.parameterCount == 1 && it.parameterTypes[0] == Boolean::class.java }
        if (m != null) { m.invoke(tw, autoHide); true } else false
    } catch (t: Throwable) { log.debug("ToolWindow.setAutoHide reflection failed for ${tw.id}: ${t.message}"); false }

    private fun getType(tw: ToolWindow): Any? = try {
        // Accept any no-arg getType-like method returning an enum
        tw.javaClass.methods.firstOrNull { it.name.startsWith("getType") && it.parameterCount == 0 && it.returnType.isEnum }?.invoke(tw)
    } catch (_: Throwable) { null }

    private fun setType(tw: ToolWindow, typeEnum: Any?): Boolean {
        return try {
            if (typeEnum == null) return false
            val methods = tw.javaClass.methods.filter { it.name == "setType" && it.parameterCount >= 1 }
            val m = methods.firstOrNull { m ->
                val p0 = m.parameterTypes[0]
                p0.isEnum || p0.name.contains("ToolWindowType")
            } ?: return false
            val args: Array<Any?> = when (m.parameterCount) {
                1 -> arrayOf(typeEnum)
                2 -> {
                    val p1 = m.parameterTypes[1]
                    when {
                        p1 == java.lang.Boolean.TYPE -> arrayOf(typeEnum, java.lang.Boolean.TRUE)
                        Runnable::class.java.isAssignableFrom(p1) -> arrayOf(typeEnum, Runnable { })
                        else -> arrayOf(typeEnum, null)
                    }
                }
                else -> {
                    // Fill remaining with nulls
                    Array(m.parameterCount) { idx -> if (idx == 0) typeEnum else null }
                }
            }
            m.invoke(tw, *args)
            true
        } catch (t: Throwable) {
            log.debug("ToolWindow.setType reflection failed for ${tw.id}: ${t.message}")
            false
        }
    }

    private fun toolWindowTypeConst(name: String): Any? = try {
        val cls = Class.forName("com.intellij.openapi.wm.ToolWindowType")
        cls.enumConstants?.firstOrNull { (it as Enum<*>).name == name }
    } catch (_: Throwable) { null }

    private fun toolWindowsOnSide(manager: ToolWindowManager, side: IslandSide): List<ToolWindow> =
        manager.toolWindowIds.mapNotNull { id -> manager.getToolWindow(id) }.filter { anchorMatches(it, side) }

    private fun anchorMatches(tw: ToolWindow, side: IslandSide): Boolean {
        val anchor = tw.anchor
        return when (side) {
            IslandSide.LEFT -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.LEFT
            IslandSide.RIGHT -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.RIGHT
            IslandSide.BOTTOM -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.BOTTOM
        }
    }
}
