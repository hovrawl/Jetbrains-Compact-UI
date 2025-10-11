package com.github.hovrawl.jetbrainscompactui.islands

data class IslandPreferences(
    val side: IslandSide,
    val hoverEnabled: Boolean = false,
    val expandDelayMs: Int = 150,
    val collapseDelayMs: Int = 250,
    val defaultToolId: String? = null,
) {
    fun validated(): IslandPreferences {
        val expand = expandDelayMs.coerceIn(0, 1000)
        val collapseMin = expand.coerceAtLeast(0)
        val collapse = collapseDelayMs.coerceIn(collapseMin, 2000)
        return copy(expandDelayMs = expand, collapseDelayMs = collapse)
    }
}

