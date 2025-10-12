package com.github.hovrawl.jetbrainscompactui.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.github.hovrawl.jetbrainscompactui.compact.CompactModeSettings
import com.github.hovrawl.jetbrainscompactui.islands.IslandPreferences
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.github.hovrawl.jetbrainscompactui.islands.IslandState
import com.github.hovrawl.jetbrainscompactui.verticaltabs.VerticalTabsModel
import com.intellij.util.xmlb.annotations.Transient

@State(name = "CompactUiState", storages = [Storage("compact-ui.xml")])
@Service(Service.Level.APP)
class CompactUiState : PersistentStateComponent<CompactUiState.State> {

    data class State(
        var islands: MutableMap<IslandSide, IslandPreferences> = mutableMapOf(
            IslandSide.LEFT to IslandPreferences(IslandSide.LEFT),
            IslandSide.RIGHT to IslandPreferences(IslandSide.RIGHT),
            IslandSide.BOTTOM to IslandPreferences(IslandSide.BOTTOM),
        ),
        @Transient
        var islandStates: MutableMap<IslandSide, IslandState> = mutableMapOf(
            IslandSide.LEFT to IslandState(IslandSide.LEFT),
            IslandSide.RIGHT to IslandState(IslandSide.RIGHT),
            IslandSide.BOTTOM to IslandState(IslandSide.BOTTOM),
        ),
        var compactMode: CompactModeSettings = CompactModeSettings(),
        var verticalTabs: VerticalTabsModel = VerticalTabsModel(),
    )

    private var myState: State = State()

    // Public accessor for other components
    var data: State
        get() = myState
        set(value) { myState = value }

    override fun getState(): State = myState

    override fun loadState(state: State) {
        this.myState = state
    }

    companion object {
        @JvmStatic
        fun getInstance(): CompactUiState = service()
    }
}
