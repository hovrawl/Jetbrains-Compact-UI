package com.github.hovrawl.jetbrainscompactui.islands

import java.time.Instant

data class IslandState(
    val side: IslandSide,
    val isOpen: Boolean = false,
    val pinned: Boolean = false,
    val lastActiveToolId: String? = null,
    val sizePx: Int? = null,
    val updatedAt: Instant = Instant.now(),
)

