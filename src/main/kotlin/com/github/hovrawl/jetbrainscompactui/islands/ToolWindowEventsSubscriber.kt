package com.github.hovrawl.jetbrainscompactui.islands

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.Service.Level
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.ex.ToolWindowManagerListener

@Service(Level.PROJECT)
class ToolWindowEventsSubscriber(private val project: Project) : Disposable {

    private val connection = project.messageBus.connect(this)

    init {
        connection.subscribe(ToolWindowManagerListener.TOPIC, object : ToolWindowManagerListener {
            override fun toolWindowShown(toolWindow: ToolWindow) {
                project.getService(IslandManager::class.java).onToolWindowShown(toolWindow)
            }

            override fun stateChanged(toolWindowManager: ToolWindowManager) {
                // no-op
            }
        })
    }

    override fun dispose() {
        // connection disposed automatically by message bus via this Disposable
    }
}

