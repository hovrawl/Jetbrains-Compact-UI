package com.github.hovrawl.jetbrainscompactui.actions.islands

import com.github.hovrawl.jetbrainscompactui.islands.IslandManager
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service

class ToggleBottomIslandAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        project.service<IslandManager>().toggle(IslandSide.BOTTOM, pinned = true)
    }
}


