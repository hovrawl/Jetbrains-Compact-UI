package com.github.hovrawl.jetbrainscompactui.compact

data class CompactModeSettings(
    var enabled: Boolean = false,
    var scope: Scope = Scope(),
    var animationMs: Int = 150,
    var holdToRevealKey: String? = null,
    var edgePaddingPx: Int = 6,
) {
    data class Scope(
        var hideTopToolbar: Boolean = true,
        var hideNavBar: Boolean = true,
        var hideToolWindowStripes: Boolean = true,
        var hideStatusBar: Boolean = true,
    )
}
