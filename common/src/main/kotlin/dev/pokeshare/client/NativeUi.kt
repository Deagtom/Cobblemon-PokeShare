/*
 * Copyright (C) 2026 Deagtom
 * Portrait and size icon follow Summary.kt and InfoWidget.kt in Cobblemon 1.8.4.
 * Copyright (C) 2023 Cobblemon Contributors
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import com.cobblemon.mod.common.client.gui.TypeIcon
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget
import com.cobblemon.mod.common.pokemon.Gender
import com.cobblemon.mod.common.pokemon.Pokemon
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

internal const val WHITE = -0x111112 // FFEEEEEE
private val textures = mutableMapOf<String, ResourceLocation>()

internal fun texture(path: String) = textures.getOrPut(path) {
    ResourceLocation.fromNamespaceAndPath("cobblemon", "textures/gui/$path.png")
}

internal fun GuiGraphics.sprite(
    path: String, x: Int, y: Int, w: Int, h: Int, u: Int = 0, v: Int = 0,
    regionW: Int = w, regionH: Int = h, textureW: Int = w, textureH: Int = h
) = blit(texture(path), x, y, w, h, u.toFloat(), v.toFloat(), regionW, regionH, textureW, textureH)

internal inline fun GuiGraphics.withPose(draw: () -> Unit) {
    pose().pushPose()
    try {
        draw()
    } finally {
        pose().popPose()
    }
}

internal fun GuiGraphics.text(
    font: Font, value: String, x: Int, y: Int, maxWidth: Int,
    scale: Float, color: Int = WHITE, centered: Boolean = false
) {
    val fitted = font.plainSubstrByWidth(value, (maxWidth / scale).toInt())
    withPose {
        pose().translate(x.toFloat(), y.toFloat(), 0f)
        pose().scale(scale, scale, 1f)
        drawString(font, fitted, if (centered) -font.width(fitted) / 2 else 0, 0, color)
    }
}

/** Shared by the two read-only views. The model never receives input. */
internal class Portrait(private val pokemon: Pokemon) {
    val item = pokemon.heldItem()
    private val ball = pokemon.caughtBall.name.withPath { "textures/item/poke_balls/$it.png" }
    private val level = Component.translatable("pokeshare.level", pokemon.level)
    private val heldItem = Component.translatable("pokeshare.held_item")
    private val name = pokemon.getDisplayName(false)

    // Keep the native profile scale. A more front-facing pose leaves room for long tails.
    fun model(x: Int, y: Int) = ModelWidget(
        x, y, 66, 66, pokemon.asRenderablePokemon(), baseScale = 2f,
        rotationY = if (pokemon.isAlpha) 340f else 325f, offsetY = -10.0
    )

    fun draw(gui: GuiGraphics, font: Font, x: Int, y: Int, detailed: Boolean) = with(gui) {
        sprite("summary/portrait_background", x + 6, y + 32, 66, 66)
        val w = if (detailed) 211 else 77
        val h = if (detailed) 161 else 144
        sprite("summary/summary_base", x, y, w, h, 0, 0, w, h, 331, 161)
        text(font, level.string, x + 3, y + 5, 37, 0.8f)
        blit(ball, x + 3, y + 15, 8, 8, 0f, 0f, 16, 16, 16, 16)
        text(font, name.string, x + 13, y + 16, 59, 0.8f)
        when (pokemon.gender) {
            Gender.MALE -> text(font, "♂", x + 39, y + 5, 12, 0.8f, 0xFF75B8FF.toInt(), true)
            Gender.FEMALE -> text(font, "♀", x + 39, y + 5, 12, 0.8f, 0xFFFF759C.toInt(), true)
            Gender.GENDERLESS -> Unit
        }
        // InfoWidget already draws the size in the detailed view.
        if (!detailed && pokemon.isAlpha) withPose {
            pose().scale(0.5f, 0.5f, 1f)
            sprite("summary/icon_size_alpha", x * 2 + 105, y * 2 + 8, 37, 16)
        }
        if (pokemon.shiny) sprite("summary/icon_shiny", x + 63, y + 34, 8, 8, 0, 0, 16, 16, 16, 16)
        if (!item.isEmpty) renderItem(item, x + 3, y + 104)
        text(font, heldItem.string, x + 23, y + 114, 42, 0.65f)
        val spacer = if (pokemon.secondaryType == null) "summary/type_spacer" else "summary/type_spacer_double"
        sprite(spacer, x + 6, y + 126, 66, 12, 0, 0, 132, 24, 132, 24)
        flush()
        TypeIcon(x + 39, y + 123, pokemon.primaryType, pokemon.secondaryType, true, false, 15f, 7.5f, 1f).render(gui)
    }
}
