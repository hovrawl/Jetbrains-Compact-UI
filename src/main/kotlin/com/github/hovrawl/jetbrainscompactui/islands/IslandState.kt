package com.github.hovrawl.jetbrainscompactui.islands

import java.time.Instant

data class IslandState(
    val side: IslandSide,
    val isOpen: Boolean = false,
    val pinned: Boolean = false,
    val lastActiveToolIds: List<String> = emptyList(),
    val sizePx: Int? = null,
    val updatedAt: Instant = Instant.now(),
)
