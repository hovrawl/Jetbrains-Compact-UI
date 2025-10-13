package com.github.hovrawl.jetbrainscompactui.startup

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.github.hovrawl.jetbrainscompactui.compact.HoldToRevealDispatcher
import com.github.hovrawl.jetbrainscompactui.islands.EdgeHoverWatcher
import com.github.hovrawl.jetbrainscompactui.islands.ToolWindowEventsSubscriber
import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

class MyProjectActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        // Initialize hover edge watcher for this project
        project.service<EdgeHoverWatcher>()
        // Subscribe to tool window events to reconcile manual vs. hover-opened windows
        project.service<ToolWindowEventsSubscriber>()

        // Apply persisted Compact Mode settings to runtime manager
        val appMgr = service<CompactModeManager>()
        val persisted = CompactUiState.getInstance().data.compactMode
        appMgr.setScope(persisted.scope)
        appMgr.applyAnimations(persisted.animationMs)
        appMgr.applyEdgePadding(persisted.edgePaddingPx)
        if (persisted.enabled) appMgr.enable() else appMgr.disable()

        // Ensure hold-to-reveal dispatcher is installed
        service<HoldToRevealDispatcher>()

        thisLogger().info("Compact UI startup applied: compactMode.enabled=${persisted.enabled}")
    }
}