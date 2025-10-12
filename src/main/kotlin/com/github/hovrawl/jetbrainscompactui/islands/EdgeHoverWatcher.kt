package com.github.hovrawl.jetbrainscompactui.islands

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowAnchor
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.WindowManager
import java.awt.AWTEvent
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import kotlin.math.max
import kotlin.math.min

@Service(Service.Level.PROJECT)
class EdgeHoverWatcher(private val project: Project) : Disposable {
    private val log = Logger.getInstance(EdgeHoverWatcher::class.java)

    private val hover = project.service<HoverController>()
    private val listener = AWTEventListener { event ->
        try {
            if (event is MouseEvent && event.id == MouseEvent.MOUSE_MOVED) {
                handleMouseMoved()
            }
        } catch (t: Throwable) {
            log.warn("EdgeHoverWatcher mouse handling failed: ${t.message}")
        }
    }

    // Track current inside state to send leave events when leaving edge zones
    private val inside = mutableSetOf<IslandSide>()

    init {
        Toolkit.getDefaultToolkit().addAWTEventListener(listener, AWTEvent.MOUSE_MOTION_EVENT_MASK)
    }

    private fun handleMouseMoved() {
        val frame = WindowManager.getInstance().getFrame(project) ?: return
        val mouseOnScreen = MouseInfo.getPointerInfo()?.location ?: return
        val frameLoc = frame.locationOnScreen
        val x = mouseOnScreen.x - frameLoc.x
        val y = mouseOnScreen.y - frameLoc.y
        if (x < 0 || y < 0 || x > frame.width || y > frame.height) {
            // Outside frame; send leave to any active sides
            leaveAll()
            return
        }
        val height = frame.height
        val width = frame.width

        val stripesVisible = areStripesVisible()
        val edgePx = 6
        val leftStripePx = if (stripesVisible) 48 else edgePx
        val rightStripePx = if (stripesVisible) 48 else edgePx
        val bottomStripePx = if (stripesVisible) 36 else edgePx

        // Detect if pointer is inside any visible tool window area on each side
        val inLeftTool = isPointerInOpenToolArea(IslandSide.LEFT, x, y, frameLoc, frame.height)
        val inRightTool = isPointerInOpenToolArea(IslandSide.RIGHT, x, y, frameLoc, frame.height)
        val inBottomTool = isPointerInOpenToolArea(IslandSide.BOTTOM, x, y, frameLoc, frame.height)

        val nowInside = mutableSetOf<IslandSide>()
        if (inLeftTool || x in 0..leftStripePx) nowInside += IslandSide.LEFT
        if (inRightTool || x in (width - rightStripePx)..width) nowInside += IslandSide.RIGHT
        if (inBottomTool || y in (height - bottomStripePx)..height) nowInside += IslandSide.BOTTOM

        // Enter newly entered sides
        (nowInside - inside).forEach { side ->
            hover.onPointerEnter(side)
        }
        // Leave sides no longer in edge
        (inside - nowInside).forEach { side ->
            hover.onPointerLeave(side)
        }
        inside.clear(); inside.addAll(nowInside)
    }

    private fun isPointerInOpenToolArea(
        side: IslandSide,
        pointerXInFrame: Int,
        pointerYInFrame: Int,
        frameLocOnScreen: java.awt.Point,
        frameHeight: Int,
    ): Boolean {
        return try {
            val manager = ToolWindowManager.getInstance(project)
            val rects = manager.toolWindowIds.asSequence()
                .mapNotNull { id -> manager.getToolWindow(id) }
                .filter { tw ->
                    tw.isVisible && when (side) {
                        IslandSide.LEFT -> tw.anchor == ToolWindowAnchor.LEFT
                        IslandSide.RIGHT -> tw.anchor == ToolWindowAnchor.RIGHT
                        IslandSide.BOTTOM -> tw.anchor == ToolWindowAnchor.BOTTOM
                    }
                }
                .flatMap { tw ->
                    val cm = tw.contentManager
                    cm.contents.asSequence()
                        .mapNotNull { it?.component }
                        .filter { it.isShowing && it.isVisible }
                        .mapNotNull { comp ->
                            try {
                                val compLoc = comp.locationOnScreen
                                // Convert to frame coordinates
                                val fx = compLoc.x - frameLocOnScreen.x
                                val fy = compLoc.y - frameLocOnScreen.y
                                // Expand upwards to include the tool window header area (approx 36px)
                                val header = 36
                                val rx = fx
                                val ry = max(0, fy - header)
                                val rwidth = comp.width
                                val rheight = min(frameHeight - ry, comp.height + header)
                                Rectangle(rx, ry, rwidth, rheight)
                            } catch (_: Throwable) {
                                null
                            }
                        }
                }
                .toList()
            rects.any { r -> r.contains(pointerXInFrame, pointerYInFrame) }
        } catch (_: Throwable) {
            false
        }
    }

    private fun areStripesVisible(): Boolean {
        return try {
            val cls = Class.forName("com.intellij.ide.ui.UISettings")
            val getInstance = cls.getMethod("getInstance")
            val ui = getInstance.invoke(null)
            val hideGetter = ui.javaClass.methods.firstOrNull { it.name in listOf("isHideToolStripes", "getHideToolStripes") && it.parameterCount == 0 }
            val showGetter = ui.javaClass.methods.firstOrNull { it.name in listOf("isShowToolWindowsBars", "getShowToolWindowsBars") && it.parameterCount == 0 }
            val hide = (hideGetter?.invoke(ui) as? Boolean)
            val show = (showGetter?.invoke(ui) as? Boolean)
            when {
                hide != null -> !hide
                show != null -> show
                else -> true // default assume visible
            }
        } catch (_: Throwable) {
            true
        }
    }

    private fun leaveAll() {
        inside.toList().forEach { side -> hover.onPointerLeave(side) }
        inside.clear()
    }

    override fun dispose() {
        leaveAll()
        Toolkit.getDefaultToolkit().removeAWTEventListener(listener)
    }
}
