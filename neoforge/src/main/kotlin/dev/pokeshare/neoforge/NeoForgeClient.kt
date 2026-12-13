/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.neoforge

import dev.pokeshare.SnapshotPayload
import dev.pokeshare.client.PokeShareClient
import dev.pokeshare.client.shareButton
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.common.NeoForge

internal object NeoForgeClient {
    fun register(): (SnapshotPayload) -> Unit {
        val bus = NeoForge.EVENT_BUS
        bus.addListener { _: ClientPlayerNetworkEvent.LoggingIn -> PokeShareClient.reset() }
        bus.addListener { _: ClientPlayerNetworkEvent.LoggingOut -> PokeShareClient.reset() }
        bus.addListener { _: ClientTickEvent.Post -> PokeShareClient.tick() }
        bus.addListener { event: ScreenEvent.Init.Post -> shareButton(event.screen)?.let(event::addListener) }
        bus.addListener { event: ScreenEvent.Render.Post ->
            PokeShareClient.renderChat(event.screen, event.guiGraphics, event.mouseX, event.mouseY, event.partialTick)
        }
        return PokeShareClient::receive
    }
}
