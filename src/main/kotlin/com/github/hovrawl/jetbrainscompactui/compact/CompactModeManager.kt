package com.github.hovrawl.jetbrainscompactui.compact

import com.github.hovrawl.jetbrainscompactui.islands.IslandManager
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.github.hovrawl.jetbrainscompactui.util.Platform
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.ProjectManager

@Service(Service.Level.APP)
class CompactModeManager {
    private val log = Logger.getInstance(CompactModeManager::class.java)

    var settings: CompactModeSettings = CompactModeSettings()
        private set

    private var original: Map<String, Boolean>? = null

    fun enable() {
        settings = settings.copy(enabled = true)
        applyScope(hide = true)
        // When stripes are not hidden, collapse islands down to their icons by closing any open tool windows
        if (!settings.scope.hideToolWindowStripes) {
            collapseIslandsToIcons()
        }
        log.info("Compact Mode enabled")
    }

    fun disable() {
        applyScope(hide = false)
        settings = settings.copy(enabled = false)
        log.info("Compact Mode disabled")
    }

    fun setScope(scope: CompactModeSettings.Scope) {
        settings = settings.copy(scope = scope)
        if (settings.enabled) {
            applyScope(hide = true)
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

    fun revealWhileHeld(press: Boolean) {
        if (!settings.enabled) return
        ApplicationManager.getApplication().invokeLater {
            applyScope(hide = !press, temporary = true)
        }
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

    private fun applyScope(hide: Boolean, temporary: Boolean = false) {
        try {
            val cls = Class.forName("com.intellij.ide.ui.UISettings")
            val getInstance = cls.getMethod("getInstance")
            val ui = getInstance.invoke(null)

            fun getBoolean(propNames: List<String>): Boolean? {
                val getter = propNames.mapNotNull { name ->
                    ui.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.isEmpty() && it.returnType == Boolean::class.java }
                }.firstOrNull()
                return getter?.invoke(ui) as? Boolean
            }

            fun setBoolean(propNames: List<String>, value: Boolean) {
                // Try setter first
                val setter = propNames.mapNotNull { name ->
                    ui.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.contentEquals(arrayOf(Boolean::class.java)) }
                }.firstOrNull()
                if (setter != null) {
                    setter.invoke(ui, value)
                    return
                }
                // Fallback to field
                val field = ui.javaClass.declaredFields.firstOrNull { f -> f.type == Boolean::class.javaPrimitiveType && propNames.any { n -> f.name.equals(n, true) } }
                if (field != null) {
                    field.isAccessible = true
                    field.setBoolean(ui, value)
                }
            }

            val keys = mapOf(
                "top" to listOf("isShowMainToolbar", "getShowMainToolbar"),
                "nav" to listOf("isShowNavigationBar", "getShowNavigationBar"),
                "stripes" to listOf("isHideToolStripes", "getHideToolStripes", "isShowToolWindowsBars", "getShowToolWindowsBars"),
                "status" to listOf("isShowStatusBar", "getShowStatusBar"),
            )

            if (!temporary && original == null) {
                // Snapshot
                original = mapOf(
                    "top" to (getBoolean(keys["top"]!!) ?: true),
                    "nav" to (getBoolean(keys["nav"]!!) ?: true),
                    "stripes" to (getBoolean(keys["stripes"]!!) ?: false),
                    "status" to (getBoolean(keys["status"]!!) ?: true),
                )
            }

            // Apply based on scope
            if (settings.scope.hideTopToolbar) setBoolean(listOf("setShowMainToolbar"), !hide)
            if (settings.scope.hideNavBar) setBoolean(listOf("setShowNavigationBar"), !hide)
            if (settings.scope.hideToolWindowStripes) {
                // Some versions use hide flag, others show flag
                setBoolean(listOf("setHideToolStripes"), hide)
                setBoolean(listOf("setShowToolWindowsBars"), !hide)
            }
            if (settings.scope.hideStatusBar) setBoolean(listOf("setShowStatusBar"), !hide)
        } catch (t: Throwable) {
            log.warn("Compact Mode applyScope failed (graceful degradation): ${t.message}")
        }
    }
}
