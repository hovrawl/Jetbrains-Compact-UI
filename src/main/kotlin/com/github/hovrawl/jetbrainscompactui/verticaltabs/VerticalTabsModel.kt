package com.github.hovrawl.jetbrainscompactui.verticaltabs

data class VerticalTabsModel(
    val openFiles: List<FileRef> = emptyList(),
    val activeFile: FileRef? = null,
    val order: Order = Order.MRU,
    val horizontalTabsHidden: Boolean = true,
) {
    enum class Order { MRU, ALPHABETICAL }
}

