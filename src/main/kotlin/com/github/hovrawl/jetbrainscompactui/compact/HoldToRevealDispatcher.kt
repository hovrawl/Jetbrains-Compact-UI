package com.github.hovrawl.jetbrainscompactui.compact

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent

@Service(Service.Level.APP)
class HoldToRevealDispatcher : Disposable {
    private var active = false
    private val dispatcher = KeyEventDispatcher { e ->
        if (e.id == KeyEvent.KEY_PRESSED && !active) {
            active = true
            ApplicationManager.getApplication().getService(CompactModeManager::class.java).revealWhileHeld(true)
        } else if (e.id == KeyEvent.KEY_RELEASED && active) {
            active = false
            ApplicationManager.getApplication().getService(CompactModeManager::class.java).revealWhileHeld(false)
        }
        false
    }

    init {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(dispatcher)
    }

    override fun dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(dispatcher)
    }
}
