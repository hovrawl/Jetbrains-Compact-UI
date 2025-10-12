package com.github.hovrawl.jetbrainscompactui.islands

data class IslandPreferences(
    var side: IslandSide = IslandSide.LEFT,
    var hoverEnabled: Boolean = false,
    var hoverType: HoverType = HoverType.SLIDE,
    var expandDelayMs: Int = 150,
    var collapseDelayMs: Int = 250,
    var defaultToolId: String? = null,
) {
    fun validated(): IslandPreferences {
        val expand = expandDelayMs.coerceIn(0, 1000)
        val collapseMin = expand.coerceAtLeast(0)
        val collapse = collapseDelayMs.coerceIn(collapseMin, 2000)
        return copy(expandDelayMs = expand, collapseDelayMs = collapse)
    }
}
