/*
 * Copyright (C) 2026 Deagtom
 * Move layout follows MovesWidget.kt and MoveSlotWidget.kt in Cobblemon 1.8.4.
 * Copyright (C) 2023 Cobblemon Contributors
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import com.cobblemon.mod.common.api.gui.blitk
import com.cobblemon.mod.common.api.moves.Move
import com.cobblemon.mod.common.client.gui.MoveCategoryIcon
import com.cobblemon.mod.common.client.gui.TypeIcon
import com.cobblemon.mod.common.util.math.toRGB
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component

/** Selection changes only the displayed description. There is no drag or reorder action. */
internal class MovePanel(moves: List<Move>) {
    private val moves = moves.take(4)
    private val fields = listOf("power", "accuracy", "effect")
    private val labels = fields.map { Component.translatable("pokeshare.move.$it") }
    private var x = 0
    private var y = 0
    private var selected: Int? = null

    fun position(left: Int, top: Int) {
        x = left
        y = top
    }

    private fun rowY(i: Int) = y + 6 + i * 25

    private fun moveAt(mx: Double, my: Double): Int? {
        if (mx < x + 13 || mx >= x + 121) return null
        return moves.indices.firstOrNull { my >= rowY(it) && my < rowY(it) + 22 }
    }

    fun select(mx: Double, my: Double): Boolean {
        selected = moveAt(mx, my) ?: return false
        return true
    }

    fun draw(gui: GuiGraphics, font: Font, mx: Int, my: Int) {
        gui.sprite("summary/summary_moves_base", x, y, 134, 148)
        val hovered = moveAt(mx.toDouble(), my.toDouble())
        moves.forEachIndexed { index, move ->
            val rx = x + 13
            val ry = rowY(index)
            if (index == selected) gui.sprite("summary/summary_move_selected_overlay", rx - 1, ry - 1, 110, 24)
            val (red, green, blue) = move.type.hue.toRGB()
            gui.flush()
            blitk(gui.pose(), texture("summary/summary_move"), rx, ry,
                height = 22, width = 108, vOffset = if (index == hovered) 22 else 0,
                textureHeight = 44, red = red, green = green, blue = blue)
            gui.sprite("summary/summary_move_overlay", rx, ry, 108, 22)
            gui.sprite("summary/summary_move_overlay_bar", rx + 60, ry + 13, 47, 8)
            TypeIcon(rx + 2, ry + 2, move.type, null, false, false, 15f, 7.5f, 1f).render(gui)
            gui.text(font, move.displayName.string, rx + 28, ry + 3, 78, 0.8f)
            MoveCategoryIcon(rx + 66, ry + 13.5, move.damageCategory, 1f).render(gui)
            gui.text(font, "${move.currentPp}/${move.maxPp}", rx + 93, ry + 13, 26, 0.7f, centered = true)
        }
        val move = (hovered ?: selected)?.let { moves[it] }
        val values = listOf(
            move?.power?.takeIf { it > 0 }?.toInt()?.toString(),
            move?.accuracy?.takeIf { it > 0 }?.toInt()?.toString(),
            move?.effectChances?.firstOrNull()?.let { "${it.toInt()}%" }
        )
        fields.forEachIndexed { i, field ->
            val row = y + 115 + i * 11
            gui.sprite("summary/summary_moves_icon_$field", x + 7, row, 5, 5, 0, 0, 10, 10, 10, 10)
            gui.text(font, labels[i].string, x + 15, row, 31, 0.6f)
            gui.text(font, values[i] ?: "—", x + 56, row, 20, 0.65f, centered = true)
        }
        if (move != null) gui.withPose {
            gui.pose().translate(x + 72f, y + 113f, 0f)
            gui.pose().scale(0.6f, 0.6f, 1f)
            font.split(move.description, 94).take(5).forEachIndexed { i, line ->
                gui.drawString(font, line, 0, i * 9, WHITE)
            }
        }
    }
}
