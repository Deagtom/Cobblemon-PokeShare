/*
 * Copyright (C) 2026 Deagtom
 * Evolve visibility check adapted from Summary.kt in Cobblemon 1.8.4.
 * Copyright (C) 2023 Cobblemon Contributors
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import com.cobblemon.mod.common.CobblemonItems
import com.cobblemon.mod.common.client.CobblemonClient
import com.cobblemon.mod.common.client.gui.pc.PCGUI
import com.cobblemon.mod.common.client.gui.summary.Summary
import com.cobblemon.mod.common.client.gui.summary.SummaryButton
import com.cobblemon.mod.common.pokemon.Pokemon
import dev.pokeshare.client.mixin.PcSelection
import dev.pokeshare.client.mixin.SummarySelection
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

// Cobblemon 1.8.4 Summary.init positions Evolve relative to the centred Summary texture.
private const val EVOLVE_X = 12
private const val EVOLVE_Y = 145
private const val BUTTON_WIDTH = 54
private const val BUTTON_HEIGHT = 15
private const val BUTTON_GAP = 2

private fun Screen.selection(): Pokemon? = when (this) {
    is SummarySelection -> pokeshareSelected()
    is PcSelection -> pokesharePreview()
    else -> null
}

private fun connection() = Minecraft.getInstance().connection?.takeIf {
    it.commands.root.getChild("pokeshare")?.getChild("share") != null
}

internal fun summaryPosition(width: Int, height: Int, evolving: Boolean): Pair<Int, Int>? {
    val x = (width - Summary.BASE_WIDTH) / 2 + EVOLVE_X
    val evolveY = (height - Summary.BASE_HEIGHT) / 2 + EVOLVE_Y
    val y = if (evolving) evolveY + BUTTON_HEIGHT + BUTTON_GAP else evolveY
    if (x < 0 || y < 0 || x + BUTTON_WIDTH > width || y + BUTTON_HEIGHT > height) return null
    return x to y
}

private fun Screen.positionButton(button: SummaryButton): Boolean {
    val pokemon = selection() ?: return false
    if (connection() == null) return false
    val (x, y) = if (this is Summary) {
        // Match the native evolution button, including changes without a new screen init.
        val evolving = pokemon.evolutionProxy.client().isNotEmpty() &&
            CobblemonClient.battle == null && pokemon.heldItem().item != CobblemonItems.EVERSTONE
        summaryPosition(width, height, evolving) ?: return false
    } else {
        val x = minOf(width - 56, (width + PCGUI.BASE_WIDTH) / 2 - 54).coerceAtLeast(2)
        x to ((height - PCGUI.BASE_HEIGHT) / 2 - 17).coerceAtLeast(2)
    }
    button.setPosFloat(x.toFloat(), y.toFloat())
    return true
}

fun shareButton(screen: Screen): SummaryButton? {
    if ((screen !is Summary && screen !is PCGUI) || connection() == null) return null
    return SummaryButton(
        0f, 0f, BUTTON_WIDTH, BUTTON_HEIGHT,
        clickAction = {
            screen.selection()?.let { pokemon -> connection()?.sendCommand("pokeshare share ${pokemon.uuid}") }
        },
        text = Component.translatable("pokeshare.share"),
        resource = texture("summary/summary_evolve_button"),
        renderRequirement = screen::positionButton,
        clickRequirement = screen::positionButton,
        boldText = false, largeText = false, textScale = 0.75f
    )
}
