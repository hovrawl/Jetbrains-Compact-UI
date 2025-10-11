package com.github.hovrawl.jetbrainscompactui.verticaltabs

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.vfs.VirtualFile
import java.awt.event.ActionEvent
import javax.swing.*

object VerticalTabsActions {
    fun bind(list: JList<VirtualFile>, projectProvider: () -> com.intellij.openapi.project.Project) {
        val im = list.inputMap
        val am = list.actionMap

        im.put(KeyStroke.getKeyStroke("UP"), "vt.up")
        am.put("vt.up", object : AbstractAction() {
            override fun actionPerformed(e: ActionEvent) {
                val idx = (list.selectedIndex - 1).coerceAtLeast(0)
                list.selectedIndex = idx
                list.ensureIndexIsVisible(idx)
            }
        })

        im.put(KeyStroke.getKeyStroke("DOWN"), "vt.down")
        am.put("vt.down", object : AbstractAction() {
            override fun actionPerformed(e: ActionEvent) {
                val idx = (list.selectedIndex + 1).coerceAtMost(list.model.size - 1)
                list.selectedIndex = idx
                list.ensureIndexIsVisible(idx)
            }
        })

        im.put(KeyStroke.getKeyStroke("ENTER"), "vt.select")
        am.put("vt.select", object : AbstractAction() {
            override fun actionPerformed(e: ActionEvent) {
                val file = list.selectedValue ?: return
                val project = projectProvider()
                FileEditorManager.getInstance(project).openFile(file, true)
            }
        })

        im.put(KeyStroke.getKeyStroke("DELETE"), "vt.close")
        am.put("vt.close", object : AbstractAction() {
            override fun actionPerformed(e: ActionEvent) {
                val file = list.selectedValue ?: return
                val project = projectProvider()
                FileEditorManager.getInstance(project).closeFile(file)
            }
        })
    }
}

