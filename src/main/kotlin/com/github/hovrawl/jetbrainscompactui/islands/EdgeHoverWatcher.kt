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
        val height = frame.height
        val width = frame.width

        val threshold = stripeHoverThresholdPx()

        val nowInside = mutableSetOf<IslandSide>()
        if (x in 0..threshold) nowInside += IslandSide.LEFT
        if (x in (width - threshold)..width) nowInside += IslandSide.RIGHT
        if (y in (height - threshold)..height) nowInside += IslandSide.BOTTOM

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

    private fun stripeHoverThresholdPx(): Int {
        // If tool window stripes are visible, widen hover zone to approx. stripe size
        return if (areStripesVisible()) 48 else 6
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
