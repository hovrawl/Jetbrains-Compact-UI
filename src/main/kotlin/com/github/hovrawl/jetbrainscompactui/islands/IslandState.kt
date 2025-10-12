package com.github.hovrawl.jetbrainscompactui.islands

// XML-serialization-friendly state holder for an island. Defaults allow safe deserialization
// even when some fields are missing or when older saved states are present.
data class IslandState(
    var side: IslandSide = IslandSide.LEFT,
    var isOpen: Boolean = false,
    var pinned: Boolean = false,
    var lastActiveToolIds: MutableList<String> = mutableListOf(),
    var sizePx: Int? = null,
    var updatedAtMillis: Long = System.currentTimeMillis(),
)
