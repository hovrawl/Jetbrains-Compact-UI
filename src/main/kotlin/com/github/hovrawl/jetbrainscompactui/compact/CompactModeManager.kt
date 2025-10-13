package com.github.hovrawl.jetbrainscompactui.compact

import com.github.hovrawl.jetbrainscompactui.islands.IslandManager
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.github.hovrawl.jetbrainscompactui.util.Platform
import com.intellij.ide.ui.UISettingsListener
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.wm.WindowManager
import com.intellij.util.Alarm
import com.intellij.util.ui.JBUI
import java.awt.AWTEvent
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.WindowEvent
import java.util.WeakHashMap
import javax.swing.JComponent
import javax.swing.border.Border

@Service(Service.Level.APP)
class CompactModeManager : Disposable {
    private val log = Logger.getInstance(CompactModeManager::class.java)

    var settings: CompactModeSettings = CompactModeSettings()
        private set

    private var original: Map<String, Boolean>? = null

    // Hover/hold coordination
    private val hoverAlarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, ApplicationManager.getApplication())
    // Delayed re-apply to win races (separate alarm to avoid cancel interactions)
    private val reapplyAlarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, ApplicationManager.getApplication())
    private var hoverTopActive = false
    private var hoverBottomActive = false
    private var holdActive = false
    private var hoverLeftStripeActive = false
    private var hoverRightStripeActive = false
    private var hoverBottomStripeActive = false

    // Reentrancy guard for UISettings listener
    @Volatile private var internalApply = false

    // Store original borders per content pane to restore padding
    private val originalBorders = WeakHashMap<JComponent, Border?>()

    // Window state watcher to re-assert Compact Mode on maximize/restore
    private val windowListener = AWTEventListener { ev ->
        try {
            if (!settings.enabled) return@AWTEventListener
            if (ev is WindowEvent && (ev.id == WindowEvent.WINDOW_STATE_CHANGED || ev.id == WindowEvent.WINDOW_ACTIVATED)) {
                reapplyAlarm.cancelAllRequests()
                reapplyAlarm.addRequest({
                    applyScope(hide = true)
                    updateFramePadding()
                }, 120)
            }
        } catch (_: Throwable) {}
    }

    init {
        // Listen for external UISettings changes and re-assert compact visibility when enabled
        val app = ApplicationManager.getApplication()
        app.messageBus.connect(app).subscribe(UISettingsListener.TOPIC, UISettingsListener {
            if (settings.enabled && !internalApply) {
                applyScope(hide = true)
                updateFramePadding()
            }
        })
        // Watch window events (maximize/restore) to re-apply
        Toolkit.getDefaultToolkit().addAWTEventListener(windowListener, AWTEvent.WINDOW_EVENT_MASK)
    }

    fun enable() {
        settings = settings.copy(enabled = true)
        // Cancel any stale tasks
        hoverAlarm.cancelAllRequests()
        reapplyAlarm.cancelAllRequests()
        applyScope(hide = true)
        // Guard against Settings dialog re-applying UISettings shortly after Apply/OK
        reapplyAlarm.addRequest({ applyScope(hide = true) }, 250)
        // Apply persistent padding (New UI only)
        updateFramePadding()
        if (!settings.scope.hideToolWindowStripes) {
            collapseIslandsToIcons()
        }
        log.info("Compact Mode enabled")
    }

    fun disable() {
        // Mark disabled up front to gate listeners and reapply tasks
        settings = settings.copy(enabled = false)
        // Cancel any pending hover/reapply jobs that might re-hide UI
        hoverAlarm.cancelAllRequests()
        reapplyAlarm.cancelAllRequests()
        hoverTopActive = false
        hoverBottomActive = false
        holdActive = false
        hoverLeftStripeActive = false
        hoverRightStripeActive = false
        hoverBottomStripeActive = false
        // Restore borders first (EDT)
        clearFramePadding()
        // Restore original UI visibility; then force-show as a safety net
        restoreOriginal()
        // Regardless of snapshot result, force-show all UI bars to win races and scope mismatches
        forceShowAllUiBars()
        // Schedule a delayed reapply to handle lagging UISettings listeners
        reapplyAlarm.addRequest({ forceShowAllUiBars() }, 250)
        log.info("Compact Mode disabled")
    }

    fun setScope(scope: CompactModeSettings.Scope) {
        settings = settings.copy(scope = scope)
        // Cancel any pending reapply while we switch scope
        reapplyAlarm.cancelAllRequests()
        if (settings.enabled) {
            applyScope(hide = true)
            reapplyAlarm.addRequest({ applyScope(hide = true) }, 250)
            updateFramePadding()
            if (!settings.scope.hideToolWindowStripes) {
                collapseIslandsToIcons()
            }
        }
        log.info("Compact Mode scope updated: $scope")
    }

    fun applyAnimations(animationMs: Int) {
        val ms = if (Platform.isReducedMotionEnabled()) 0 else animationMs
        settings = settings.copy(animationMs = ms)
        log.info("Compact Mode animation set: ${ms}ms")
    }

    fun applyEdgePadding(pixels: Int) {
        val px = pixels.coerceIn(4, 48)
        settings = settings.copy(edgePaddingPx = px)
        if (settings.enabled) updateFramePadding()
        log.info("Compact Mode edge padding set: ${px}px")
    }

    fun revealWhileHeld(press: Boolean) {
        if (!settings.enabled) return
        holdActive = press
        ApplicationManager.getApplication().invokeLater {
            applyDerivedVisibility()
        }
    }

    fun onHoverTop(inside: Boolean) {
        if (!settings.enabled) return
        if (!settings.scope.hideTopToolbar && !settings.scope.hideNavBar) return
        hoverTopActive = inside
        hoverAlarm.cancelAllRequests()
        hoverAlarm.addRequest({ applyDerivedVisibility() }, if (inside) 60 else 120)
    }

    fun onHoverBottom(inside: Boolean) {
        if (!settings.enabled) return
        if (!settings.scope.hideStatusBar) return
        hoverBottomActive = inside
        hoverAlarm.cancelAllRequests()
        hoverAlarm.addRequest({ applyDerivedVisibility() }, if (inside) 60 else 120)
    }

    fun onHoverStripe(side: IslandSide, inside: Boolean) {
        if (!settings.enabled) return
        when (side) {
            IslandSide.LEFT -> hoverLeftStripeActive = inside
            IslandSide.RIGHT -> hoverRightStripeActive = inside
            IslandSide.BOTTOM -> hoverBottomStripeActive = inside
        }
        hoverAlarm.cancelAllRequests()
        hoverAlarm.addRequest({ applyDerivedVisibility() }, if (inside) 50 else 120)
    }

    private fun collapseIslandsToIcons() {
        try {
            ProjectManager.getInstance().openProjects.forEach { project ->
                val islandManager = project.getService(IslandManager::class.java) ?: return@forEach
                // Close all sides; Hover will reopen transiently on demand
                islandManager.close(IslandSide.LEFT)
                islandManager.close(IslandSide.RIGHT)
                islandManager.close(IslandSide.BOTTOM)
            }
        } catch (t: Throwable) {
            log.warn("Failed to collapse islands to icons: ${t.message}")
        }
    }

    private fun uiSettings(): Any? = try {
        val cls = Class.forName("com.intellij.ide.ui.UISettings")
        val getInstance = cls.getMethod("getInstance")
        getInstance.invoke(null)
    } catch (_: Throwable) { null }

    private fun isNewUI(): Boolean {
        return try {
            val ui = uiSettings() ?: return true // assume New UI for 2023.3+
            val m = ui.javaClass.methods.firstOrNull { it.name in listOf("isNewUI", "getNewUI", "getUseNewUI", "isUseNewUI") && it.parameterCount == 0 }
            (m?.invoke(ui) as? Boolean) ?: true
        } catch (_: Throwable) {
            true
        }
    }

    private fun fireSettingsChanged(ui: Any?) {
        try {
            if (ui == null) return
            val m = ui.javaClass.methods.firstOrNull { it.name == "fireUISettingsChanged" && it.parameterCount == 0 }
            m?.invoke(ui)
        } catch (t: Throwable) {
            log.debug("UISettings change notification not available: ${t.message}")
        }
    }

    private fun likelyFieldNames(fromMethodNames: List<String>): List<String> {
        fun dropPrefix(name: String): String {
            return when {
                name.startsWith("set") -> name.removePrefix("set")
                name.startsWith("get") -> name.removePrefix("get")
                name.startsWith("is") -> name.removePrefix("is")
                else -> name
            }.replaceFirstChar { it.lowercaseChar() }
        }
        val names = fromMethodNames.map { dropPrefix(it) }
        // Also include common backing variants
        return (names + names.map { "my" + it.replaceFirstChar { c -> c.uppercaseChar() } }).distinct()
    }

    private fun setBoolean(ui: Any, methodNames: List<String>, value: Boolean) {
        // Try setter first (primitive or boxed boolean)
        val setter = methodNames.asSequence()
            .mapNotNull { name ->
                ui.javaClass.methods.firstOrNull { m ->
                    m.name == name && m.parameterCount == 1 &&
                        (m.parameterTypes[0] == java.lang.Boolean.TYPE || m.parameterTypes[0] == java.lang.Boolean::class.java)
                }
            }
            .firstOrNull()
        if (setter != null) {
            setter.invoke(ui, value)
            return
        }
        // Fallback to field by derived names
        val candidates = likelyFieldNames(methodNames)
        val field = ui.javaClass.declaredFields.firstOrNull { f ->
            (f.type == java.lang.Boolean.TYPE || f.type == java.lang.Boolean::class.java) &&
                candidates.any { n -> f.name.equals(n, ignoreCase = true) }
        }
        if (field != null) {
            field.isAccessible = true
            if (field.type == java.lang.Boolean.TYPE) field.setBoolean(ui, value) else field.set(ui, value)
        }
    }

    private fun getBoolean(ui: Any, methodNames: List<String>): Boolean? {
        val getter = methodNames.asSequence()
            .mapNotNull { name ->
                ui.javaClass.methods.firstOrNull { m ->
                    m.name == name && m.parameterCount == 0 &&
                        (m.returnType == java.lang.Boolean.TYPE || m.returnType == java.lang.Boolean::class.java)
                }
            }
            .firstOrNull()
        if (getter != null) return (getter.invoke(ui) as? Boolean) ?: ((getter.invoke(ui) as? java.lang.Boolean)?.booleanValue())
        // Fallback to field
        val candidates = likelyFieldNames(methodNames)
        val field = ui.javaClass.declaredFields.firstOrNull { f ->
            (f.type == java.lang.Boolean.TYPE || f.type == java.lang.Boolean::class.java) &&
                candidates.any { n -> f.name.equals(n, ignoreCase = true) }
        }
        if (field != null) {
            field.isAccessible = true
            val v = field.get(ui)
            return (v as? Boolean) ?: ((v as? java.lang.Boolean)?.booleanValue())
        }
        return null
    }

    private fun runOnEdtSync(action: () -> Unit) {
        val app = ApplicationManager.getApplication()
        if (app.isDispatchThread) action() else app.invokeAndWait { action() }
    }

    private fun applyScope(hide: Boolean, temporary: Boolean = false) {
        runOnEdtSync {
            try {
                // Do not perform hide operations when the feature is disabled
                if (hide && !settings.enabled) return@runOnEdtSync
                if (!isNewUI()) return@runOnEdtSync
                val ui = uiSettings() ?: return@runOnEdtSync
                val keys = mapOf(
                    // getters coverage across IDE versions
                    "top" to listOf("isShowMainToolbar", "getShowMainToolbar", "isMainToolbarVisible", "getMainToolbarVisible", "isShowMainToolbarInNewUI", "getShowMainToolbarInNewUI"),
                    "nav" to listOf("isShowNavigationBar", "getShowNavigationBar", "isNavigationBarVisible", "getNavigationBarVisible"),
                    "stripesHide" to listOf("isHideToolStripes", "getHideToolStripes"),
                    "stripesShow" to listOf("isShowToolWindowsBars", "getShowToolWindowsBars", "isShowToolWindowBars", "getShowToolWindowBars"),
                    "status" to listOf("isShowStatusBar", "getShowStatusBar", "isStatusBarVisible", "getStatusBarVisible"),
                )

                if (!temporary && original == null) {
                    original = mapOf(
                        "top" to (getBoolean(ui, keys["top"]!!) ?: true),
                        "nav" to (getBoolean(ui, keys["nav"]!!) ?: true),
                        // Prefer positive show flag if available
                        "stripes" to (
                            (getBoolean(ui, keys["stripesShow"]!!) ?: true) && !(getBoolean(ui, keys["stripesHide"]!!) ?: false)
                        ),
                        "status" to (getBoolean(ui, keys["status"]!!) ?: true),
                    )
                }

                internalApply = true
                // Apply based on scope (full hide/show)
                if (settings.scope.hideTopToolbar) setBoolean(ui, listOf("setShowMainToolbar", "setMainToolbarVisible", "setShowMainToolbarInNewUI"), !hide)
                if (settings.scope.hideNavBar) setBoolean(ui, listOf("setShowNavigationBar", "setNavigationBarVisible"), !hide)
                if (settings.scope.hideToolWindowStripes) {
                    setBoolean(ui, listOf("setHideToolStripes"), hide)
                    setBoolean(ui, listOf("setShowToolWindowsBars", "setShowToolWindowBars"), !hide)
                }
                if (settings.scope.hideStatusBar) setBoolean(ui, listOf("setShowStatusBar", "setStatusBarVisible"), !hide)
                fireSettingsChanged(ui)
            } catch (t: Throwable) {
                log.warn("Compact Mode applyScope failed (graceful degradation): ${t.message}")
            } finally {
                internalApply = false
            }
        }
    }

    private fun restoreOriginal(): Boolean {
        var ok = false
        runOnEdtSync {
            ok = try {
                val snapshot = original ?: return@runOnEdtSync
                val ui = uiSettings() ?: return@runOnEdtSync
                internalApply = true
                // Restore each if present in snapshot
                snapshot["top"]?.let { setBoolean(ui, listOf("setShowMainToolbar", "setMainToolbarVisible", "setShowMainToolbarInNewUI"), it) }
                snapshot["nav"]?.let { setBoolean(ui, listOf("setShowNavigationBar", "setNavigationBarVisible"), it) }
                snapshot["stripes"]?.let {
                    // stripes snapshot represents visibility
                    setBoolean(ui, listOf("setHideToolStripes"), !it)
                    setBoolean(ui, listOf("setShowToolWindowsBars", "setShowToolWindowBars"), it)
                }
                snapshot["status"]?.let { setBoolean(ui, listOf("setShowStatusBar", "setStatusBarVisible"), it) }
                fireSettingsChanged(ui)
                original = null
                true
            } catch (t: Throwable) {
                log.warn("Failed to restore original UI settings: ${t.message}")
                false
            } finally {
                internalApply = false
            }
        }
        return ok
    }

    private fun applyDerivedVisibility() {
        runOnEdtSync {
            try {
                if (!settings.enabled) return@runOnEdtSync
                if (!isNewUI()) return@runOnEdtSync
                val ui = uiSettings() ?: return@runOnEdtSync
                val showTop = settings.scope.hideTopToolbar && (holdActive || hoverTopActive)
                val showNav = settings.scope.hideNavBar && (holdActive || hoverTopActive)
                val showStripes = settings.scope.hideToolWindowStripes && (holdActive || hoverLeftStripeActive || hoverRightStripeActive || hoverBottomStripeActive)
                val showStatus = settings.scope.hideStatusBar && (holdActive || hoverBottomActive)

                internalApply = true
                if (settings.scope.hideTopToolbar) setBoolean(ui, listOf("setMainToolbarVisible", "setShowMainToolbarInNewUI"), showTop)
                if (settings.scope.hideNavBar) setBoolean(ui, listOf("setNavigationBarVisible"), showNav)
                if (settings.scope.hideToolWindowStripes) {
                    setBoolean(ui, listOf("setHideToolStripes"), !showStripes)
                    setBoolean(ui, listOf("setShowToolWindowsBars", "setShowToolWindowBars"), showStripes)
                }
                if (settings.scope.hideStatusBar) setBoolean(ui, listOf("setStatusBarVisible"), showStatus)
                fireSettingsChanged(ui)
            } catch (t: Throwable) {
                log.warn("Compact Mode applyDerivedVisibility failed: ${t.message}")
            } finally {
                internalApply = false
            }
        }
    }

    private fun updateFramePadding() {
        runOnEdtSync {
            if (!settings.enabled) { clearFramePadding(); return@runOnEdtSync }
            if (!isNewUI()) { clearFramePadding(); return@runOnEdtSync }
            val pad = settings.edgePaddingPx.coerceAtLeast(4)
            val topPad = pad
            val leftPad = pad
            val bottomPad = pad
            val rightPad = pad
            ProjectManager.getInstance().openProjects.forEach { project ->
                val frame = WindowManager.getInstance().getFrame(project) ?: return@forEach
                val content = (frame.rootPane.contentPane as? JComponent) ?: return@forEach
                if (!originalBorders.containsKey(content)) {
                    originalBorders[content] = content.border
                }
                content.border = JBUI.Borders.empty(topPad, leftPad, bottomPad, rightPad)
                content.revalidate()
                content.repaint()
            }
        }
    }

    private fun clearFramePadding() {
        runOnEdtSync {
            ProjectManager.getInstance().openProjects.forEach { project ->
                val frame = WindowManager.getInstance().getFrame(project) ?: return@forEach
                val content = (frame.rootPane.contentPane as? JComponent) ?: return@forEach
                val orig = originalBorders.remove(content)
                if (orig != null) {
                    content.border = orig
                    content.revalidate()
                    content.repaint()
                } else {
                    // Safety: if we don't have a stored border but padding seems applied, set empty(0)
                    val current = content.border
                    if (current is javax.swing.border.EmptyBorder) {
                        content.border = JBUI.Borders.empty()
                        content.revalidate()
                        content.repaint()
                    }
                }
            }
        }
    }

    private fun forceShowAllUiBars() {
        runOnEdtSync {
            try {
                if (!isNewUI()) return@runOnEdtSync
                val ui = uiSettings() ?: return@runOnEdtSync
                internalApply = true
                // Unconditionally show main toolbar, nav bar, stripes, status bar
                setBoolean(ui, listOf("setShowMainToolbar", "setMainToolbarVisible", "setShowMainToolbarInNewUI"), true)
                setBoolean(ui, listOf("setShowNavigationBar", "setNavigationBarVisible"), true)
                setBoolean(ui, listOf("setHideToolStripes"), false)
                setBoolean(ui, listOf("setShowToolWindowsBars", "setShowToolWindowBars"), true)
                setBoolean(ui, listOf("setShowStatusBar", "setStatusBarVisible"), true)
                fireSettingsChanged(ui)
            } catch (t: Throwable) {
                log.warn("forceShowAllUiBars failed: ${t.message}")
            } finally {
                internalApply = false
            }
        }
    }

    override fun dispose() {
        try {
            Toolkit.getDefaultToolkit().removeAWTEventListener(windowListener)
        } catch (_: Throwable) { }
        hoverAlarm.cancelAllRequests()
        reapplyAlarm.cancelAllRequests()
        clearFramePadding()
    }
}
