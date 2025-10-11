package com.github.hovrawl.jetbrainscompactui.islands

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowAnchor
import com.intellij.openapi.wm.ToolWindowManager
import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState

@Service(Service.Level.PROJECT)
class IslandManager(private val project: Project) {

    private val log = Logger.getInstance(IslandManager::class.java)

    private val appState: CompactUiState get() = service()

    fun toggle(side: IslandSide, pinned: Boolean = true) {
        val isOpen = getIsOpen(side)
        if (isOpen) {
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

        val toolWindow = selectToolWindowForSide(manager, side, state.islandStates[side]?.lastActiveToolId
            ?: prefs.defaultToolId)
        if (toolWindow != null) {
            // Show (pinned open implies normal show; overlay hover is separate story)
            toolWindow.show()
            // Persist state
            setState(side, isOpen = true, pinned = pinned, lastActiveToolId = toolWindow.id)
        } else {
            log.warn("No tool window found for side=$side to open")
            setState(side, isOpen = false, pinned = false)
        }
    }

    fun close(side: IslandSide) {
        val manager = ToolWindowManager.getInstance(project)
        // Capture currently visible tool window on this side to restore later
        val currentVisible = toolWindowsOnSide(manager, side).firstOrNull { it.isVisible }
        if (currentVisible != null) {
            updateLastActiveTool(side, currentVisible.id)
        }
        toolWindowsOnSide(manager, side).forEach { tw ->
            if (tw.isVisible) tw.hide()
        }
        setState(side, isOpen = false, pinned = false)
    }

    private fun getIsOpen(side: IslandSide): Boolean = appState.data.islandStates[side]?.isOpen == true

    private fun setState(
        side: IslandSide,
        isOpen: Boolean,
        pinned: Boolean,
        lastActiveToolId: String? = null,
        sizePx: Int? = null,
    ) {
        val prev = appState.data.islandStates[side]
        appState.data.islandStates[side] = IslandState(
            side = side,
            isOpen = isOpen,
            pinned = pinned,
            lastActiveToolId = lastActiveToolId ?: prev?.lastActiveToolId,
            sizePx = sizePx ?: prev?.sizePx,
        )
    }

    private fun updateLastActiveTool(side: IslandSide, toolId: String) {
        val prev = appState.data.islandStates[side]
        appState.data.islandStates[side] = IslandState(
            side = side,
            isOpen = prev?.isOpen ?: false,
            pinned = prev?.pinned ?: false,
            lastActiveToolId = toolId,
            sizePx = prev?.sizePx,
        )
    }

    private fun selectToolWindowForSide(
        manager: ToolWindowManager,
        side: IslandSide,
        preferredId: String?
    ): ToolWindow? {
        // Prefer preferredId if matches side and exists
        preferredId?.let { id ->
            val tw = manager.getToolWindow(id)
            if (tw != null && anchorMatches(tw, side)) return tw
        }
        // Otherwise choose first available on the side
        return toolWindowsOnSide(manager, side).firstOrNull()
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
