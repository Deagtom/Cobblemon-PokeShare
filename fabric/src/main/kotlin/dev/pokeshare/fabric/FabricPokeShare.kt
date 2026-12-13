/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.fabric

import dev.pokeshare.PokeShareServer
import dev.pokeshare.SnapshotPayload
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking

class FabricPokeShare : ModInitializer {
    override fun onInitialize() {
        PayloadTypeRegistry.playS2C().register(SnapshotPayload.TYPE, SnapshotPayload.CODEC)
        val server = PokeShareServer(
            canSend = { ServerPlayNetworking.canSend(it, SnapshotPayload.TYPE) },
            send = ServerPlayNetworking::send
        )
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> server.register(dispatcher) }
        ServerTickEvents.END_SERVER_TICK.register { server.tick(it.tickCount) }
        ServerLifecycleEvents.SERVER_STOPPED.register { server.stop() }
    }
}
