package com.github.hovrawl.jetbrainscompactui.islands

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowAnchor
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.WindowManager
import com.intellij.util.Alarm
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
    private val compact by lazy { service<CompactModeManager>() }
    private val listener = AWTEventListener { event ->
        try {
            if (event is MouseEvent && event.id == MouseEvent.MOUSE_MOVED) {
                handleMouseMoved()
            }
        } catch (t: Throwable) {
            log.warn("EdgeHoverWatcher mouse handling failed: ${t.message}")
        }
    }

    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, project)

    // Track current inside state to send leave events when leaving edge zones
    private val inside = mutableSetOf<IslandSide>()
    private var insideTopUi = false
    private var insideBottomUi = false
    private var insideLeftStripe = false
    private var insideRightStripe = false
    private var insideBottomStripe = false

    // After revealing stripes, suppress island open a bit to let stripe become interactable
    private val suppressOpenUntil: MutableMap<IslandSide, Long> = mutableMapOf()
    private fun now() = System.currentTimeMillis()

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
            // Outside frame; send leave to any active sides and UI strips
            leaveAll()
            return
        }
        val height = frame.height
        val width = frame.width

        val compactEnabled = compact.settings.enabled
        val baseEdge = max(4, compact.settings.edgePaddingPx)
        val stripesVisible = areStripesVisible()
        // When stripes are visible, hover zone should include their thickness; else use padding/edge
        val leftStripePx = if (stripesVisible) 48 else baseEdge
        val rightStripePx = if (stripesVisible) 48 else baseEdge
        val bottomStripePx = if (stripesVisible) 36 else baseEdge
        val topEdgePx = baseEdge

        // Detect if pointer is inside any visible tool window area on each side
        val inLeftTool = isPointerInOpenToolArea(IslandSide.LEFT, x, y, frameLoc, frame.height)
        val inRightTool = isPointerInOpenToolArea(IslandSide.RIGHT, x, y, frameLoc, frame.height)
        val inBottomTool = isPointerInOpenToolArea(IslandSide.BOTTOM, x, y, frameLoc, frame.height)

        // Stripe/padding edge checks
        val inLeftStripeEdge = x in 0..leftStripePx
        val inRightStripeEdge = x in (width - rightStripePx)..width
        val inBottomStripeEdge = y in (height - bottomStripePx)..height
        val inTopUiEdge = y in 0..topEdgePx

        // If entering padding while stripes are hidden, reveal stripes and suppress island open briefly
        fun enterStripe(side: IslandSide, entering: Boolean) {
            if (entering && !stripesVisible) {
                suppressOpenUntil[side] = now() + 200
                alarm.addRequest({ handleMouseMoved() }, 210)
            }
        }

        // Determine newly entering stripe edges compared to previous state
        enterStripe(IslandSide.LEFT, inLeftStripeEdge && !insideLeftStripe)
        enterStripe(IslandSide.RIGHT, inRightStripeEdge && !insideRightStripe)
        enterStripe(IslandSide.BOTTOM, inBottomStripeEdge && !insideBottomStripe)

        val canOpenLeft = now() >= (suppressOpenUntil[IslandSide.LEFT] ?: 0L)
        val canOpenRight = now() >= (suppressOpenUntil[IslandSide.RIGHT] ?: 0L)
        val canOpenBottom = now() >= (suppressOpenUntil[IslandSide.BOTTOM] ?: 0L)

        val nowInside = mutableSetOf<IslandSide>()
        if ((inLeftTool || (inLeftStripeEdge && (stripesVisible || canOpenLeft)))) nowInside += IslandSide.LEFT
        if ((inRightTool || (inRightStripeEdge && (stripesVisible || canOpenRight)))) nowInside += IslandSide.RIGHT
        if ((inBottomTool || (inBottomStripeEdge && (stripesVisible || canOpenBottom)))) nowInside += IslandSide.BOTTOM

        // Enter newly entered sides (for island hover)
        (nowInside - inside).forEach { side ->
            hover.onPointerEnter(side)
        }
        // Leave sides no longer in edge/tool
        (inside - nowInside).forEach { side ->
            hover.onPointerLeave(side)
        }
        inside.clear(); inside.addAll(nowInside)

        // Top/bottom UI reveal zones (top toolbar/nav, status bar)
        if (compactEnabled) {
            val wantTop = (compact.settings.scope.hideTopToolbar || compact.settings.scope.hideNavBar)
            val wantBottomUi = compact.settings.scope.hideStatusBar

            val nowTop = wantTop && inTopUiEdge
            val nowBottomUiEdge = wantBottomUi && inBottomStripeEdge

            if (nowTop != insideTopUi) {
                insideTopUi = nowTop
                compact.onHoverTop(insideTopUi)
            }
            if (nowBottomUiEdge != insideBottomUi) {
                insideBottomUi = nowBottomUiEdge
                compact.onHoverBottom(insideBottomUi)
            }
        } else {
            if (insideTopUi) { insideTopUi = false; compact.onHoverTop(false) }
            if (insideBottomUi) { insideBottomUi = false; compact.onHoverBottom(false) }
        }

        // Tool window stripes reveal (left/right/bottom) via padding or stripe hover
        if (compactEnabled && compact.settings.scope.hideToolWindowStripes) {
            val newLeftStripe = inLeftStripeEdge || inLeftTool
            val newRightStripe = inRightStripeEdge || inRightTool
            val newBottomStripe = inBottomStripeEdge || inBottomTool

            if (newLeftStripe != insideLeftStripe) {
                insideLeftStripe = newLeftStripe
                compact.onHoverStripe(IslandSide.LEFT, insideLeftStripe)
            }
            if (newRightStripe != insideRightStripe) {
                insideRightStripe = newRightStripe
                compact.onHoverStripe(IslandSide.RIGHT, insideRightStripe)
            }
            if (newBottomStripe != insideBottomStripe) {
                insideBottomStripe = newBottomStripe
                compact.onHoverStripe(IslandSide.BOTTOM, insideBottomStripe)
            }
        } else {
            if (insideLeftStripe) { insideLeftStripe = false; compact.onHoverStripe(IslandSide.LEFT, false) }
            if (insideRightStripe) { insideRightStripe = false; compact.onHoverStripe(IslandSide.RIGHT, false) }
            if (insideBottomStripe) { insideBottomStripe = false; compact.onHoverStripe(IslandSide.BOTTOM, false) }
        }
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
            val showGetter = ui.javaClass.methods.firstOrNull { it.name in listOf("isShowToolWindowsBars", "getShowToolWindowsBars", "isShowToolWindowBars", "getShowToolWindowBars") && it.parameterCount == 0 }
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
        if (insideTopUi) { insideTopUi = false; compact.onHoverTop(false) }
        if (insideBottomUi) { insideBottomUi = false; compact.onHoverBottom(false) }
        if (insideLeftStripe) { insideLeftStripe = false; compact.onHoverStripe(IslandSide.LEFT, false) }
        if (insideRightStripe) { insideRightStripe = false; compact.onHoverStripe(IslandSide.RIGHT, false) }
        if (insideBottomStripe) { insideBottomStripe = false; compact.onHoverStripe(IslandSide.BOTTOM, false) }
    }

    override fun dispose() {
        leaveAll()
        Toolkit.getDefaultToolkit().removeAWTEventListener(listener)
    }
}
