package com.github.hovrawl.jetbrainscompactui.islands

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.WindowManager
import java.awt.AWTEvent
import java.awt.MouseInfo
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent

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
        val edge = 6 // px threshold
        val height = frame.height
        val width = frame.width

        val nowInside = mutableSetOf<IslandSide>()
        if (x in 0..edge) nowInside += IslandSide.LEFT
        if (x in (width - edge)..width) nowInside += IslandSide.RIGHT
        if (y in (height - edge)..height) nowInside += IslandSide.BOTTOM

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

    private fun leaveAll() {
        inside.toList().forEach { side -> hover.onPointerLeave(side) }
        inside.clear()
    }

    override fun dispose() {
        leaveAll()
        Toolkit.getDefaultToolkit().removeAWTEventListener(listener)
    }
}
