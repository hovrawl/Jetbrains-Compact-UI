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

    fun toggle(side: IslandSide, pinned: Boolean = true) {
        // Determine current status from actual UI visibility, not just stored state
        val manager = ToolWindowManager.getInstance(project)
        val anyVisible = toolWindowsOnSide(manager, side).any { it.isVisible }
        if (anyVisible) {
            close(side)
        } else {
            open(side, pinned)
        }
    }

    fun hoverEnter(side: IslandSide) {
        project.service<HoverController>().onPointerEnter(side)
    }

    fun hoverLeave(side: IslandSide) {
        project.service<HoverController>().onPointerLeave(side)
    }

    fun open(side: IslandSide, pinned: Boolean = false) {
        // Enforce one pinned island per side
        if (pinned) hideAllOnSide(side)

        val state = appState.data
        val prefs = state.islands[side]?.validated() ?: IslandPreferences(side)
        val manager = ToolWindowManager.getInstance(project)

        val preferred = state.islandStates[side]?.lastActiveToolIds
            .takeIf { !it.isNullOrEmpty() }
            ?: prefs.defaultToolId?.let { listOf(it) }
            ?: emptyList()

        val toOpen = selectToolWindowsForSide(manager, side, preferred)
        if (toOpen.isNotEmpty()) {
            // Capture current focus to restore later for transient opens
            val focusOwner = if (!pinned) KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner else null

            toOpen.forEach { it.show() }

            // Restore focus back to editor to avoid focus theft when hovering
            if (focusOwner != null) {
                SwingUtilities.invokeLater { focusOwner.requestFocusInWindow() }
            }

            // Persist state: remember exactly what we showed (ids, up to 2)
            setState(side, isOpen = true, pinned = pinned, lastActiveToolIds = toOpen.map { it.id }.toMutableList())
        } else {
            log.warn("No tool windows found for side=$side to open")
            setState(side, isOpen = false, pinned = false)
        }
    }

    fun close(side: IslandSide) {
        val manager = ToolWindowManager.getInstance(project)
        // Capture all currently visible tool windows on this side (deterministic order)
        val visibleIds = toolWindowsOnSide(manager, side)
            .filter { it.isVisible }
            .map { it.id }
            .take(2)
        if (visibleIds.isNotEmpty()) {
            updateLastActiveTools(side, visibleIds)
        }
        toolWindowsOnSide(manager, side).forEach { tw ->
            if (tw.isVisible) tw.hide()
        }
        setState(side, isOpen = false, pinned = false)
    }

    private fun getIsOpen(side: IslandSide): Boolean =
        ToolWindowManager.getInstance(project).let { manager ->
            toolWindowsOnSide(manager, side).any { it.isVisible }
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
        // Use preferred ids if they match the side and exist
        val fromPreferred = preferredIds.mapNotNull { id ->
            manager.getToolWindow(id)?.takeIf { anchorMatches(it, side) }
        }
        if (fromPreferred.isNotEmpty()) return fromPreferred.take(2)

        // Default behavior when nothing saved: open a single top/left tool
        return toolWindowsOnSide(manager, side).firstOrNull()?.let { listOf(it) } ?: emptyList()
    }

    private fun hideAllOnSide(side: IslandSide) {
        val manager = ToolWindowManager.getInstance(project)
        toolWindowsOnSide(manager, side).forEach { tw ->
            if (tw.isVisible) tw.hide()
        }
    }

    private fun toolWindowsOnSide(manager: ToolWindowManager, side: IslandSide): List<ToolWindow> {
        return manager.toolWindowIds
            .mapNotNull { id -> manager.getToolWindow(id) }
            .filter { anchorMatches(it, side) }
    }

    private fun anchorMatches(tw: ToolWindow, side: IslandSide): Boolean {
        val anchor = tw.anchor
        return when (side) {
            IslandSide.LEFT -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.LEFT
            IslandSide.RIGHT -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.RIGHT
            IslandSide.BOTTOM -> anchor == com.intellij.openapi.wm.ToolWindowAnchor.BOTTOM
        }
    }
}
