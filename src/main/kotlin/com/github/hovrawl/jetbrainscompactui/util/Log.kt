package com.github.hovrawl.jetbrainscompactui.util

import com.intellij.openapi.diagnostic.Logger

@Suppress("NOTHING_TO_INLINE")
inline fun logger(forClass: Class<*>): Logger = Logger.getInstance(forClass)
package com.github.hovrawl.jetbrainscompactui.islands

enum class IslandSide { LEFT, RIGHT, BOTTOM }

