package com.github.hovrawl.jetbrainscompactui.settings

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.github.hovrawl.jetbrainscompactui.compact.CompactModeSettings
import com.github.hovrawl.jetbrainscompactui.islands.IslandPreferences
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.*
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JComponent
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel

class CompactUiConfigurable : Configurable {
    private var panel: JBPanel<*>? = null
    private val enableCompactMode = JBCheckBox("Enable Compact Mode (preview)")

    private val leftDefaultTool = JBTextField()
    private val rightDefaultTool = JBTextField()
    private val bottomDefaultTool = JBTextField()

    private val hideTop = JBCheckBox("Hide Top Toolbar", true)
    private val hideNav = JBCheckBox("Hide Navigation Bar", true)
    private val hideStripes = JBCheckBox("Hide Tool Window Stripes", true)
    private val hideStatus = JBCheckBox("Hide Status Bar", true)
    private val animMs = JSpinner(SpinnerNumberModel(150, 0, 1000, 10))

    // Per-island hover settings
    private data class HoverRow(val enable: JBCheckBox, val expand: JSpinner, val collapse: JSpinner)
    private val hoverLeft = HoverRow(JBCheckBox("Enable Hover (Left)"), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))
    private val hoverRight = HoverRow(JBCheckBox("Enable Hover (Right)"), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))
    private val hoverBottom = HoverRow(JBCheckBox("Enable Hover (Bottom)"), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))

    override fun getDisplayName(): String = "Compact UI"

    override fun createComponent(): JComponent {
        val p = JBPanel<JBPanel<*>>(GridBagLayout())
        val c = GridBagConstraints().apply {
            gridx = 0
            gridy = 0
            anchor = GridBagConstraints.WEST
        }
        p.add(enableCompactMode, c)

        fun row(label: String, comp: JComponent) {
            c.gridy++
            c.gridx = 0
            p.add(JBLabel(label), c)
            c.gridx = 1
            p.add(comp, c)
        }

        row("Default Left ToolWindow ID:", leftDefaultTool)
        row("Default Right ToolWindow ID:", rightDefaultTool)
        row("Default Bottom ToolWindow ID:", bottomDefaultTool)

        c.gridy++
        c.gridx = 0
        c.gridwidth = 2
        p.add(JBLabel("Per-Island Hover Settings:"), c)
        c.gridwidth = 1

        fun hoverRow(name: String, hr: HoverRow) {
            c.gridy++
            c.gridx = 0
            p.add(JBLabel("$name:"), c)
            val rowPanel = JBPanel<JBPanel<*>>()
            rowPanel.add(hr.enable)
            rowPanel.add(JBLabel("Expand (ms):"))
            rowPanel.add(hr.expand)
            rowPanel.add(JBLabel("Collapse (ms):"))
            rowPanel.add(hr.collapse)
            c.gridx = 1
            p.add(rowPanel, c)
        }

        hoverRow("Left", hoverLeft)
        hoverRow("Right", hoverRight)
        hoverRow("Bottom", hoverBottom)

        c.gridy++
        c.gridx = 0
        c.gridwidth = 2
        p.add(JBLabel("Compact Mode Scope:"), c)
        c.gridwidth = 1
        row("Top Toolbar:", hideTop)
        row("Navigation Bar:", hideNav)
        row("Tool Window Stripes:", hideStripes)
        row("Status Bar:", hideStatus)
        row("Animation (ms):", animMs)

        // Initialize from state
        val s = CompactUiState.getInstance().data
        enableCompactMode.isSelected = s.compactMode.enabled
        leftDefaultTool.text = s.islands[IslandSide.LEFT]?.defaultToolId.orEmpty()
        rightDefaultTool.text = s.islands[IslandSide.RIGHT]?.defaultToolId.orEmpty()
        bottomDefaultTool.text = s.islands[IslandSide.BOTTOM]?.defaultToolId.orEmpty()

        fun initHover(side: IslandSide, hr: HoverRow) {
            val pref = s.islands[side]
            hr.enable.isSelected = pref?.hoverEnabled ?: false
            (hr.expand.model as SpinnerNumberModel).value = pref?.expandDelayMs ?: 150
            (hr.collapse.model as SpinnerNumberModel).value = pref?.collapseDelayMs ?: 250
        }
        initHover(IslandSide.LEFT, hoverLeft)
        initHover(IslandSide.RIGHT, hoverRight)
        initHover(IslandSide.BOTTOM, hoverBottom)

        hideTop.isSelected = s.compactMode.scope.hideTopToolbar
        hideNav.isSelected = s.compactMode.scope.hideNavBar
        hideStripes.isSelected = s.compactMode.scope.hideToolWindowStripes
        hideStatus.isSelected = s.compactMode.scope.hideStatusBar
        (animMs.model as SpinnerNumberModel).value = s.compactMode.animationMs

        panel = p
        return p
    }

    override fun isModified(): Boolean {
        val s = CompactUiState.getInstance().data
        fun hoverModified(side: IslandSide, hr: HoverRow): Boolean {
            val pref = s.islands[side]
            return hr.enable.isSelected != (pref?.hoverEnabled ?: false) ||
                    (hr.expand.model as SpinnerNumberModel).number.toInt() != (pref?.expandDelayMs ?: 150) ||
                    (hr.collapse.model as SpinnerNumberModel).number.toInt() != (pref?.collapseDelayMs ?: 250)
        }
        return enableCompactMode.isSelected != s.compactMode.enabled ||
                leftDefaultTool.text != (s.islands[IslandSide.LEFT]?.defaultToolId ?: "") ||
                rightDefaultTool.text != (s.islands[IslandSide.RIGHT]?.defaultToolId ?: "") ||
                bottomDefaultTool.text != (s.islands[IslandSide.BOTTOM]?.defaultToolId ?: "") ||
                hoverModified(IslandSide.LEFT, hoverLeft) ||
                hoverModified(IslandSide.RIGHT, hoverRight) ||
                hoverModified(IslandSide.BOTTOM, hoverBottom) ||
                hideTop.isSelected != s.compactMode.scope.hideTopToolbar ||
                hideNav.isSelected != s.compactMode.scope.hideNavBar ||
                hideStripes.isSelected != s.compactMode.scope.hideToolWindowStripes ||
                hideStatus.isSelected != s.compactMode.scope.hideStatusBar ||
                (animMs.model as SpinnerNumberModel).number.toInt() != s.compactMode.animationMs
    }

    override fun apply() {
        val stateSvc = CompactUiState.getInstance()
        fun update(side: IslandSide, value: String) {
            val current = stateSvc.data.islands[side] ?: IslandPreferences(side)
            stateSvc.data.islands[side] = current.copy(defaultToolId = value.ifBlank { null }).validated()
        }
        update(IslandSide.LEFT, leftDefaultTool.text)
        update(IslandSide.RIGHT, rightDefaultTool.text)
        update(IslandSide.BOTTOM, bottomDefaultTool.text)

        fun applyHover(side: IslandSide, hr: HoverRow) {
            val expand = (hr.expand.model as SpinnerNumberModel).number.toInt().coerceIn(0, 1000)
            val collapseRaw = (hr.collapse.model as SpinnerNumberModel).number.toInt().coerceIn(0, 2000)
            val collapse = collapseRaw.coerceAtLeast(expand)
            val current = stateSvc.data.islands[side] ?: IslandPreferences(side)
            stateSvc.data.islands[side] = current.copy(
                hoverEnabled = hr.enable.isSelected,
                expandDelayMs = expand,
                collapseDelayMs = collapse,
            ).validated()
        }
        applyHover(IslandSide.LEFT, hoverLeft)
        applyHover(IslandSide.RIGHT, hoverRight)
        applyHover(IslandSide.BOTTOM, hoverBottom)

        val scope = CompactModeSettings.Scope(
            hideTopToolbar = hideTop.isSelected,
            hideNavBar = hideNav.isSelected,
            hideToolWindowStripes = hideStripes.isSelected,
            hideStatusBar = hideStatus.isSelected,
        )
        val reducedMotion = com.github.hovrawl.jetbrainscompactui.util.Platform.isReducedMotionEnabled()
        val animation = (animMs.model as SpinnerNumberModel).number.toInt().let { if (reducedMotion) 0 else it }

        // Apply to runtime manager and persist
        val mgr = service<CompactModeManager>()
        mgr.setScope(scope)
        mgr.applyAnimations(animation)
        if (enableCompactMode.isSelected) mgr.enable() else mgr.disable()

        stateSvc.data = stateSvc.data.copy(compactMode = mgr.settings)
    }
}
