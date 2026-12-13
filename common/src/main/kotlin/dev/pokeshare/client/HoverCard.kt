/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.stats.StatWidget
import com.cobblemon.mod.common.pokemon.Pokemon
import com.mojang.blaze3d.systems.RenderSystem
import dev.pokeshare.log
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import org.joml.Matrix4fStack

private const val SCALE = 0.875f
private const val CHART_WIDTH = 118 // ceil(134 * SCALE)
private const val WIDTH = 4 + 77 + 3 + CHART_WIDTH + 3 + CHART_WIDTH + 4
private const val HEIGHT = 148

/** One card per hovered snapshot. None of these widgets is attached to the chat screen. */
internal class HoverCard(private val pokemon: Pokemon) {
    private val portrait = Portrait(pokemon)
    private var model: ModelWidget? = null
    private var modelFailed = false
    private var failed = false
    private val ivLabel = Component.translatable("pokeshare.hover.iv")
    private val statLabel = Component.translatable("pokeshare.hover.stats")
    private val ivs by lazy { StatWidget(0, 0, pokemon, 1) }
    private val stats by lazy { StatWidget(0, 0, pokemon, 0) }

    fun render(gui: GuiGraphics, font: Font, screen: Screen, mx: Int, my: Int, delta: Float) {
        if (screen.width < WIDTH + 4 || screen.height < HEIGHT + 4) {
            gui.renderTooltip(font, Component.translatable("pokeshare.hover.small"), mx, my)
            return
        }
        if (failed) {
            gui.renderTooltip(font, Component.translatable("pokeshare.hover.click"), mx, my)
            return
        }
        val x = (mx + 12).coerceIn(2, screen.width - WIDTH - 2)
        val y = (my - HEIGHT - 8).coerceIn(2, screen.height - HEIGHT - 2)
        val chartX = x + 4 + 77 + 3
        try {
            gui.withPose {
                gui.pose().translate(0f, 0f, 300f)
                gui.sprite("summary/summary_base", x, y, WIDTH, HEIGHT, 78, 12, 1, 1, 331, 161)
                gui.sprite("summary/summary_base", x + 1, y + 1, WIDTH - 2, HEIGHT - 2, 100, 5, 1, 1, 331, 161)
                gui.flush()
            }
            chart(gui, font, ivs, chartX, y + 9, ivLabel, delta)
            chart(gui, font, stats, chartX + CHART_WIDTH + 3, y + 9, statLabel, delta)
            gui.withPose {
                gui.pose().translate(0f, 0f, 320f)
                portrait.draw(gui, font, x + 4, y, detailed = false)
                drawModel(gui, x + 10, y + 32, delta)
                gui.flush()
            }
        } catch (ex: RuntimeException) {
            failed = true
            log.warn("Native preview could not render", ex)
        }
    }

    private fun drawModel(gui: GuiGraphics, x: Int, y: Int, delta: Float) {
        if (modelFailed) return
        try {
            val widget = model ?: portrait.model(x, y).also { model = it }
            widget.setPosition(x, y)
            widget.render(gui, -1000, -1000, delta)
        } catch (ex: RuntimeException) {
            modelFailed = true
            log.warn("Preview model could not render", ex)
        }
    }

    private fun chart(
        gui: GuiGraphics, font: Font, widget: StatWidget, x: Int, y: Int, label: Component, delta: Float
    ) {
        widget.setPosition(x, y)
        // StatWidget emits raw polygon vertices. Transform both those and the GUI in model-view space.
        val view: Matrix4fStack = RenderSystem.getModelViewStack()
        view.pushMatrix()
        try {
            view.translate(x.toFloat(), y.toFloat(), 320f)
            view.scale(SCALE, SCALE, 1f)
            view.translate(-x.toFloat(), -y.toFloat(), 0f)
            RenderSystem.applyModelViewMatrix()
            // Scissor coordinates are in screen space. Hide the interactive row of tabs.
            gui.enableScissor(x, y, x + CHART_WIDTH, y + 123)
            try {
                widget.render(gui, -1000, -1000, delta)
                gui.flush()
            } finally {
                gui.disableScissor()
            }
            gui.sprite("summary/summary_stats_chart_base", x, y + 140, 134, 8, 0, 140, 134, 8, 134, 148)
            gui.text(font, label.string, x + 67, y + 141, 126, 0.75f, centered = true)
            gui.flush()
        } finally {
            view.popMatrix()
            RenderSystem.applyModelViewMatrix()
        }
    }
}
