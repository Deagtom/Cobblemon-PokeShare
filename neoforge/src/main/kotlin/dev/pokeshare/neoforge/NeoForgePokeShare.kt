/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.neoforge

import dev.pokeshare.PokeShareServer
import dev.pokeshare.SnapshotPayload
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent

@Mod("pokeshare")
class NeoForgePokeShare(modBus: IEventBus, dist: Dist) {
    init {
        val receive: (SnapshotPayload) -> Unit = if (dist == Dist.CLIENT) NeoForgeClient.register() else { _ -> }
        modBus.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar("2").optional().playToClient(SnapshotPayload.TYPE, SnapshotPayload.CODEC) { packet, _ ->
                receive(packet)
            }
        }
        val server = PokeShareServer(
            canSend = { it.connection.hasChannel(SnapshotPayload.TYPE) },
            send = { player, packet -> PacketDistributor.sendToPlayer(player, packet) }
        )
        NeoForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> server.register(event.dispatcher) }
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Post -> server.tick(event.server.tickCount) }
        NeoForge.EVENT_BUS.addListener { _: ServerStoppedEvent -> server.stop() }
    }
}
