package com.github.hovrawl.jetbrainscompactui.compact

data class CompactModeSettings(
    val enabled: Boolean = false,
    val scope: Scope = Scope(),
    val animationMs: Int = 150,
    val holdToRevealKey: String? = null,
) {
    data class Scope(
        val hideTopToolbar: Boolean = true,
        val hideNavBar: Boolean = true,
        val hideToolWindowStripes: Boolean = true,
        val hideStatusBar: Boolean = true,
    )
}

