package com.github.hovrawl.jetbrainscompactui.actions.compact

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service

class CompactModeToggleAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val mgr = service<CompactModeManager>()
        val svc = CompactUiState.getInstance()
        if (mgr.settings.enabled) {
            mgr.disable()
        } else {
            mgr.enable()
        }
        svc.data = svc.data.copy(compactMode = mgr.settings)
    }
}

