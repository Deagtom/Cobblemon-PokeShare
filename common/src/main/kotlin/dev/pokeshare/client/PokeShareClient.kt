/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client

import dev.pokeshare.ExpiringCache
import dev.pokeshare.INSERTION_PREFIX
import dev.pokeshare.MAX_SHARES
import dev.pokeshare.SHARE_LIFETIME
import dev.pokeshare.Snapshot
import dev.pokeshare.SnapshotPayload
import dev.pokeshare.log
import dev.pokeshare.parseId
import dev.pokeshare.restore
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import java.util.UUID

/** Loader callbacks enter here on the client thread. Only decode the Pokémon being viewed. */
object PokeShareClient {
    private val cache = ExpiringCache<UUID, Snapshot>(MAX_SHARES, SHARE_LIFETIME)
    private var hovered: UUID? = null
    private var card: HoverCard? = null
    private var ticks = 0

    fun reset() {
        cache.clear()
        clearHover()
    }

    private fun clearHover() {
        hovered = null
        card = null
    }

    fun tick() {
        if (++ticks % 20 == 0) cache.prune()
        if (hovered != null && Minecraft.getInstance().screen !is ChatScreen) clearHover()
    }

    fun receive(packet: SnapshotPayload) {
        val client = Minecraft.getInstance()
        val player = client.player ?: return
        cache.put(packet.id, packet.snapshot, packet.remaining)
        if (!packet.open) return
        try {
            val pokemon = packet.snapshot.restore(player.registryAccess())
            client.setScreen(SharedPokemonScreen(pokemon))
        } catch (ex: RuntimeException) {
            log.warn("Cannot open snapshot {}", packet.id, ex)
            player.displayClientMessage(Component.translatable("pokeshare.error.internal"), false)
        }
    }

    fun renderChat(screen: Screen, gui: GuiGraphics, mx: Int, my: Int, delta: Float) {
        if (screen !is ChatScreen) return
        val client = Minecraft.getInstance()
        val style = client.gui.chat.getClickedComponentStyleAt(mx.toDouble(), my.toDouble())
        val marker = style?.insertion
        if (marker == null || !marker.startsWith(INSERTION_PREFIX)) return clearHover()
        val id = parseId(marker.substring(INSERTION_PREFIX.length)) ?: return clearHover()
        val snapshot = cache[id]
        if (snapshot == null) {
            clearHover()
            gui.renderTooltip(client.font, Component.translatable("pokeshare.hover.missing"), mx, my)
            return
        }
        if (id != hovered) {
            val player = client.player ?: return clearHover()
            hovered = id
            card = try {
                HoverCard(snapshot.restore(player.registryAccess()))
            } catch (ex: RuntimeException) {
                log.warn("Cannot preview snapshot {}", id, ex)
                null
            }
        }
        card?.render(gui, client.font, screen, mx, my, delta)
            ?: gui.renderTooltip(client.font, Component.translatable("pokeshare.hover.click"), mx, my)
    }
}
