package com.github.hovrawl.jetbrainscompactui.settings

import com.github.hovrawl.jetbrainscompactui.compact.CompactModeManager
import com.github.hovrawl.jetbrainscompactui.compact.CompactModeSettings
import com.github.hovrawl.jetbrainscompactui.islands.IslandPreferences
import com.github.hovrawl.jetbrainscompactui.islands.IslandSide
import com.github.hovrawl.jetbrainscompactui.islands.HoverType
import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.ui.TitledSeparator
import com.intellij.ui.components.*
import com.intellij.util.ui.JBUI
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Dimension
import javax.swing.*
import javax.swing.SpinnerNumberModel

class CompactUiConfigurable : Configurable {
    private var panel: JBPanel<*>? = null

    // Compact Mode section
    private val enableCompactMode = JBCheckBox("Enable Compact Mode")
    private val hideTop = JBCheckBox("Hide Top Toolbar", true)
    private val hideNav = JBCheckBox("Hide Navigation Bar", true)
    private val hideStripes = JBCheckBox("Hide Tool Window Stripes", true)
    private val hideStatus = JBCheckBox("Hide Status Bar", true)
    private val animMs = JSpinner(SpinnerNumberModel(150, 0, 1000, 10))
    private val edgePadPx = JSpinner(SpinnerNumberModel(6, 4, 48, 1))

    // Per-island hover settings section
    private data class HoverRow(val enable: JBCheckBox, val type: JComboBox<HoverType>, val expand: JSpinner, val collapse: JSpinner)
    private val hoverLeft = HoverRow(JBCheckBox("Enable Hover (Left)"), JComboBox(HoverType.entries.toTypedArray()), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))
    private val hoverRight = HoverRow(JBCheckBox("Enable Hover (Right)"), JComboBox(HoverType.entries.toTypedArray()), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))
    private val hoverBottom = HoverRow(JBCheckBox("Enable Hover (Bottom)"), JComboBox(HoverType.entries.toTypedArray()), JSpinner(SpinnerNumberModel(150, 0, 1000, 10)), JSpinner(SpinnerNumberModel(250, 0, 2000, 10)))

    override fun getDisplayName(): String = "Compact UI"

    override fun createComponent(): JComponent {
        val p = JBPanel<JBPanel<*>>(GridBagLayout())
        val c = GridBagConstraints().apply {
            gridx = 0
            gridy = 0
            anchor = GridBagConstraints.WEST
            fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0
            insets = JBUI.insets(0)
        }

        // Compact Mode section
        p.add(TitledSeparator("Compact Mode"), c)
        c.gridy++
        c.insets = JBUI.insets(2, 0, 4, 0)
        p.add(enableCompactMode, c)

        // Add scope checkboxes directly, slightly indented
        fun addScopeCheckbox(cb: JBCheckBox) {
            c.gridy++
            c.gridx = 0
            c.insets = JBUI.insets(2, 12, 0, 0)
            p.add(cb, c)
        }
        addScopeCheckbox(hideTop)
        addScopeCheckbox(hideNav)
        addScopeCheckbox(hideStripes)
        addScopeCheckbox(hideStatus)

        // Compact, inline rows
        fun addInlineRow(label: String, comp: JComponent) {
            c.gridy++
            c.gridx = 0
            c.insets = JBUI.insets(6, 12, 4, 0)
            val row = JBPanel<JBPanel<*>>()
            row.add(JBLabel(label))
            row.add(comp)
            p.add(row, c)
        }
        // Animation row
        val animEditor = JSpinner.NumberEditor(animMs, "###")
        animMs.editor = animEditor
        animEditor.textField.columns = 3
        animMs.preferredSize = Dimension(64, animMs.preferredSize.height)
        addInlineRow("Animation (ms):", animMs)
        // Edge padding row
        val padEditor = JSpinner.NumberEditor(edgePadPx, "##")
        edgePadPx.editor = padEditor
        padEditor.textField.columns = 2
        edgePadPx.preferredSize = Dimension(56, edgePadPx.preferredSize.height)
        addInlineRow("Edge padding (px):", edgePadPx)

        // Hover section
        c.gridy++
        c.gridx = 0
        c.insets = JBUI.insets(12, 0, 0, 0)
        p.add(TitledSeparator("Hover Behaviour"), c)

        fun hoverGroup(name: String, hr: HoverRow) {
            // Toggle row
            c.gridy++
            c.gridx = 0
            c.insets = JBUI.insets(6, 0, 2, 0)
            hr.enable.text = "Enable hover ($name)"
            p.add(hr.enable, c)

            // Nested settings panel
            val nested = JBPanel<JBPanel<*>>()
            nested.add(JBLabel("Hover type:"))
            nested.add(hr.type)
            nested.add(JBLabel("Expand (ms):"))
            nested.add(hr.expand)
            nested.add(JBLabel("Collapse (ms):"))
            nested.add(hr.collapse)

            fun updateNestedEnabled() {
                val enabled = hr.enable.isSelected
                listOf(hr.type, hr.expand, hr.collapse).forEach { it.isEnabled = enabled }
            }
            hr.enable.addChangeListener { updateNestedEnabled() }
            updateNestedEnabled()

            c.gridx = 0
            c.gridy++
            c.insets = JBUI.insets(0, 16, 4, 0) // indent nested under toggle
            p.add(nested, c)
        }

        hoverGroup("Left", hoverLeft)
        hoverGroup("Right", hoverRight)
        hoverGroup("Bottom", hoverBottom)

        // Initialize from state
        val s = CompactUiState.getInstance().data
        enableCompactMode.isSelected = s.compactMode.enabled

        fun initHover(side: IslandSide, hr: HoverRow) {
            val pref = s.islands[side]
            hr.enable.isSelected = pref?.hoverEnabled ?: false
            hr.type.selectedItem = pref?.hoverType ?: HoverType.SLIDE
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
        (edgePadPx.model as SpinnerNumberModel).value = s.compactMode.edgePaddingPx

        fun updateScopeEnablement() {
            val enabled = enableCompactMode.isSelected
            listOf(hideTop, hideNav, hideStripes, hideStatus, animMs, edgePadPx).forEach { it.isEnabled = enabled }
        }
        enableCompactMode.addChangeListener { updateScopeEnablement() }
        updateScopeEnablement()

        panel = p
        return p
    }

    override fun isModified(): Boolean {
        val s = CompactUiState.getInstance().data
        fun hoverModified(side: IslandSide, hr: HoverRow): Boolean {
            val pref = s.islands[side]
            return hr.enable.isSelected != (pref?.hoverEnabled ?: false) ||
                    (hr.type.selectedItem as HoverType) != (pref?.hoverType ?: HoverType.SLIDE) ||
                    (hr.expand.model as SpinnerNumberModel).number.toInt() != (pref?.expandDelayMs ?: 150) ||
                    (hr.collapse.model as SpinnerNumberModel).number.toInt() != (pref?.collapseDelayMs ?: 250)
        }
        return enableCompactMode.isSelected != s.compactMode.enabled ||
                hoverModified(IslandSide.LEFT, hoverLeft) ||
                hoverModified(IslandSide.RIGHT, hoverRight) ||
                hoverModified(IslandSide.BOTTOM, hoverBottom) ||
                hideTop.isSelected != s.compactMode.scope.hideTopToolbar ||
                hideNav.isSelected != s.compactMode.scope.hideNavBar ||
                hideStripes.isSelected != s.compactMode.scope.hideToolWindowStripes ||
                hideStatus.isSelected != s.compactMode.scope.hideStatusBar ||
                (animMs.model as SpinnerNumberModel).number.toInt() != s.compactMode.animationMs ||
                (edgePadPx.model as SpinnerNumberModel).number.toInt() != s.compactMode.edgePaddingPx
    }

    override fun apply() {
        val stateSvc = CompactUiState.getInstance()

        fun applyHover(side: IslandSide, hr: HoverRow) {
            val expand = (hr.expand.model as SpinnerNumberModel).number.toInt().coerceIn(0, 1000)
            val collapseRaw = (hr.collapse.model as SpinnerNumberModel).number.toInt().coerceIn(0, 2000)
            val collapse = collapseRaw.coerceAtLeast(expand)
            val current = stateSvc.data.islands[side] ?: IslandPreferences(side)
            stateSvc.data.islands[side] = current.copy(
                hoverEnabled = hr.enable.isSelected,
                hoverType = (hr.type.selectedItem as HoverType),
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
        val edgePad = (edgePadPx.model as SpinnerNumberModel).number.toInt().coerceIn(0, 48)

        // Apply to runtime manager and persist
        val mgr = service<CompactModeManager>()
        mgr.setScope(scope)
        mgr.applyAnimations(animation)
        mgr.applyEdgePadding(edgePad)
        if (enableCompactMode.isSelected) mgr.enable() else mgr.disable()

        // Persist settings snapshot from manager
        stateSvc.data.compactMode = mgr.settings
    }
}
