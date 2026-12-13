/*
 * Copyright (C) 2026 Deagtom
 * Widget placement follows Summary.kt in Cobblemon 1.8.4.
 * Copyright (C) 2023 Cobblemon Contributors
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import com.cobblemon.mod.common.client.gui.common.MarkIcon
import com.cobblemon.mod.common.client.gui.summary.SummaryButton
import com.cobblemon.mod.common.client.gui.summary.widgets.MarkingsWidget
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.SummaryTab
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.info.InfoWidget
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.stats.StatWidget
import com.cobblemon.mod.common.pokemon.Pokemon
import dev.pokeshare.ALPHA_MARK
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** Standalone inspector. Never install a party, storage, move editor or Summary controller. */
internal class SharedPokemonScreen(private val pokemon: Pokemon) :
    Screen(Component.translatable("pokeshare.screen.title")) {
    private enum class Tab(val key: String) { INFO("info"), MOVES("moves"), STATS("stats") }

    private val portrait = Portrait(pokemon)
    // MarkingsWidget only shows geometric markings. Never attach the editable MarksWidget.
    private val alphaMark = pokemon.marks.firstOrNull { it.identifier == ALPHA_MARK }
    private val moves = MovePanel(pokemon.moveSet.getMoves())
    private var tab = Tab.INFO
    private var statTab = 0
    private var stats: StatWidget? = null
    private val left get() = (width - 211) / 2
    private val top get() = (height - 179) / 2
    private val fits get() = width >= 215 && height >= 183

    override fun init() {
        stats?.let { statTab = it.statTabIndex }
        stats = null
        val back = Component.translatable("gui.back")
        if (!fits) {
            addRenderableWidget(Button.builder(back) { onClose() }
                .bounds((width / 2 - 40).coerceAtLeast(2), (height / 2 + 12).coerceAtLeast(2), 80, 20).build())
            return
        }
        for (next in Tab.entries) {
            val widget = SummaryTab(left + 78 + next.ordinal * 41, top - 1,
                icon = texture("summary/summary_tab_icon_${next.key}")) {
                tab = next
                rebuildWidgets()
            }
            widget.toggleTab(next == tab)
            widget.tooltip = Tooltip.create(Component.translatable("pokeshare.tab.${next.key}"))
            addRenderableWidget(widget)
        }
        addRenderableOnly(portrait.model(left + 6, top + 32))
        addRenderableOnly(MarkingsWidget(left + 29, top + 102, pokemon, canEdit = false))
        when (tab) {
            Tab.INFO -> addRenderableOnly(InfoWidget(left + 77, top + 12, pokemon))
            Tab.MOVES -> moves.position(left + 77, top + 12)
            Tab.STATS -> stats = addRenderableWidget(StatWidget(left + 77, top + 12, pokemon, statTab))
        }
        val close = SummaryButton(
            left + 185f, top + 164f, 26, 13, { onClose() },
            resource = texture("common/back_button"), boldText = false, largeText = false
        )
        close.tooltip = Tooltip.create(back)
        addRenderableWidget(close)
    }

    override fun isPauseScreen() = false

    override fun mouseClicked(mx: Double, my: Double, button: Int): Boolean {
        if (fits && tab == Tab.MOVES && button == 0 && moves.select(mx, my)) return true
        return super.mouseClicked(mx, my, button)
    }

    override fun renderBackground(gui: GuiGraphics, mx: Int, my: Int, delta: Float) {
        super.renderBackground(gui, mx, my, delta)
        if (!fits) {
            gui.drawCenteredString(font, Component.translatable("pokeshare.hover.small"), width / 2, height / 2 - 12, WHITE)
            return
        }
        portrait.draw(gui, font, left, top, detailed = true)
        if (tab == Tab.MOVES) moves.draw(gui, font, mx, my)
    }

    override fun render(gui: GuiGraphics, mx: Int, my: Int, delta: Float) {
        super.render(gui, mx, my, delta)
        if (!fits) return
        gui.sprite("common/back_button_icon", left + 192, top + 167, 11, 6, 0, 0, 21, 11, 21, 11)
        alphaMark?.let { MarkIcon(left + 31, top + 144, it).render(gui, mx, my) }
        if (!portrait.item.isEmpty && mx in left + 3 until left + 19 && my in top + 104 until top + 120) {
            gui.renderTooltip(font, portrait.item.hoverName, mx, my)
        }
    }
}
