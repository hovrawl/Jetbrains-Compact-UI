package com.github.hovrawl.jetbrainscompactui.verticaltabs

import com.github.hovrawl.jetbrainscompactui.settings.CompactUiState
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBPanel
import com.intellij.ui.content.ContentFactory
import java.awt.BorderLayout
import javax.swing.DefaultListModel

class VerticalTabsToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = VerticalTabsPanel(project)
        val content = ContentFactory.getInstance().createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
        panel.refreshFiles()
        panel.applyHorizontalTabsPreference()
    }

    override fun shouldBeAvailable(project: Project) = true
}

private class VerticalTabsPanel(private val project: Project) : JBPanel<JBPanel<*>>(BorderLayout()) {
    private val model = DefaultListModel<VirtualFile>()
    private val list = JBList(model)
    private val hideHorizontalTabs = JBCheckBox("Hide Horizontal Tabs by Default")

    init {
        add(list, BorderLayout.CENTER)
        val south = JBPanel<JBPanel<*>>()
        south.add(hideHorizontalTabs)
        add(south, BorderLayout.SOUTH)

        VerticalTabsActions.bind(list) { project }
        hideHorizontalTabs.addActionListener {
            val svc = CompactUiState.getInstance()
            svc.data = svc.data.copy(verticalTabs = svc.data.verticalTabs.copy(horizontalTabsHidden = hideHorizontalTabs.isSelected))
            applyHorizontalTabsPreference()
        }

        project.messageBus.connect().subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, object : FileEditorManagerListener {
            override fun selectionChanged(event: FileEditorManagerEvent) {
                refreshFiles()
                event.newFile?.let { file ->
                    val idx = (0 until model.size()).firstOrNull { model.get(it) == file } ?: -1
                    if (idx >= 0) list.selectedIndex = idx
                }
            }
        })
    }

    fun refreshFiles() {
        model.clear()
        val fem = FileEditorManager.getInstance(project)
        val files = fem.openFiles.toList()
        files.forEach { model.addElement(it) }
        val active = fem.selectedEditor?.file
        if (active != null) {
            val idx = (0 until model.size()).firstOrNull { model.get(it) == active } ?: -1
            if (idx >= 0) list.selectedIndex = idx
        }
    }

    fun applyHorizontalTabsPreference() {
        val pref = CompactUiState.getInstance().data.verticalTabs.horizontalTabsHidden
        hideHorizontalTabs.isSelected = pref
        if (pref) autoHideEditorTabs() else showEditorTabs()
    }

    private fun autoHideEditorTabs() {
        try {
            val cls = Class.forName("com.intellij.ide.ui.UISettings")
            val getInstance = cls.getMethod("getInstance")
            val ui = getInstance.invoke(null)
            val methods = listOf("setShowTabsInEditors", "setShowEditorTabs", "setShowTabs")
            val setter = methods.mapNotNull { name -> ui.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.contentEquals(arrayOf(Boolean::class.java)) } }.firstOrNull()
            if (setter != null) setter.invoke(ui, false)
        } catch (_: Throwable) {
            // Graceful degradation
        }
    }

    private fun showEditorTabs() {
        try {
            val cls = Class.forName("com.intellij.ide.ui.UISettings")
            val getInstance = cls.getMethod("getInstance")
            val ui = getInstance.invoke(null)
            val methods = listOf("setShowTabsInEditors", "setShowEditorTabs", "setShowTabs")
            val setter = methods.mapNotNull { name -> ui.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.contentEquals(arrayOf(Boolean::class.java)) } }.firstOrNull()
            if (setter != null) setter.invoke(ui, true)
        } catch (_: Throwable) {
            // Graceful degradation
        }
    }
}
