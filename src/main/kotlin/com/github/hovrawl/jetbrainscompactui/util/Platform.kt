package com.github.hovrawl.jetbrainscompactui.util

object Platform {
    fun isReducedMotionEnabled(): Boolean {
        // TODO: Query IDE/OS settings if available; fallback to false
        return false
    }
}

