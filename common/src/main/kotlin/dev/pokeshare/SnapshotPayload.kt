/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import java.util.UUID

/** An opaque, bounded copy. Even a local connection never shares a mutable Pokémon with the server. */
internal class Snapshot(val owner: String, data: ByteArray) {
    init {
        require(owner.length in 1..MAX_OWNER && owner.none { it.isISOControl() })
        require(data.size in 1..MAX_BYTES)
    }

    private val bytes = data.copyOf()

    fun copyBytes() = bytes.copyOf()

    fun writeTo(buf: FriendlyByteBuf) {
        buf.writeUtf(owner, MAX_OWNER)
        buf.writeByteArray(bytes)
    }

    companion object {
        const val MAX_BYTES = 64 * 1024
        const val MAX_OWNER = 64
    }
}

class SnapshotPayload internal constructor(
    val id: UUID,
    internal val snapshot: Snapshot,
    internal val open: Boolean,
    internal val remaining: Long
) : CustomPacketPayload {
    init {
        require(remaining in 1..SHARE_LIFETIME)
    }

    override fun type() = TYPE

    internal fun writeTo(buf: FriendlyByteBuf) {
        buf.writeUUID(id)
        buf.writeBoolean(open)
        buf.writeLong(remaining)
        snapshot.writeTo(buf)
    }

    companion object {
        // The channel itself is versioned so Fabric's canSend also rejects the old wire format.
        val TYPE = CustomPacketPayload.Type<SnapshotPayload>(
            ResourceLocation.fromNamespaceAndPath("pokeshare", "snapshot_v2")
        )
        val CODEC: StreamCodec<RegistryFriendlyByteBuf, SnapshotPayload> =
            StreamCodec.of({ buf, payload -> payload.writeTo(buf) }, ::readFrom)

        internal fun readFrom(buf: FriendlyByteBuf): SnapshotPayload {
            val id = buf.readUUID()
            val flag = buf.readUnsignedByte().toInt()
            require(flag in 0..1)
            val lifetime = buf.readLong()
            val owner = buf.readUtf(Snapshot.MAX_OWNER)
            val data = buf.readByteArray(Snapshot.MAX_BYTES)
            require(!buf.isReadable)
            return SnapshotPayload(id, Snapshot(owner, data), flag == 1, lifetime)
        }
    }
}
