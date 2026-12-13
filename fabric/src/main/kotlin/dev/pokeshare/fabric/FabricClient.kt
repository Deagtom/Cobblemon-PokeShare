/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.fabric

import dev.pokeshare.SnapshotPayload
import dev.pokeshare.client.PokeShareClient
import dev.pokeshare.client.shareButton
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.minecraft.client.gui.screens.ChatScreen

class FabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SnapshotPayload.TYPE) { packet, _ ->
            PokeShareClient.receive(packet)
        }
        ClientPlayConnectionEvents.JOIN.register { _, _, _ -> PokeShareClient.reset() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> PokeShareClient.reset() }
        ClientTickEvents.END_CLIENT_TICK.register { PokeShareClient.tick() }
        ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
            shareButton(screen)?.let { Screens.getButtons(screen).add(it) }
            if (screen is ChatScreen) ScreenEvents.afterRender(screen).register(PokeShareClient::renderChat)
        }
    }
}
