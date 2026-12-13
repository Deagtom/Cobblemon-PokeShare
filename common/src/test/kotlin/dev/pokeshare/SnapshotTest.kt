/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import com.cobblemon.mod.common.util.DataKeys
import io.netty.buffer.Unpooled
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.network.FriendlyByteBuf
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapshotTest {
    private val id = UUID.randomUUID()

    @Test
    fun acceptsOnlyCanonicalUuids() {
        assertEquals(id, parseId(id.toString().uppercase()))
        for (invalid in listOf("", "1-1-1-1-1", "$id ", "z".repeat(36), "$id/extra")) {
            assertNull(parseId(invalid))
        }
    }

    @Test
    fun detachedNbtIsIndependentOfLaterChanges() {
        val originalId = UUID.randomUUID()
        val tag = CompoundTag().apply {
            putUUID(DataKeys.POKEMON_UUID, originalId)
            putUUID(DataKeys.TETHERING_ID, this@SnapshotTest.id)
            putBoolean(DataKeys.POKEMON_TRADEABLE, true)
            put(DataKeys.POKEMON_PERSISTENT_DATA, CompoundTag().apply { putString("private", "data") })
            putString(DataKeys.POKEMON_FORM_ID, "regional")
            putInt(DataKeys.POKEMON_LEVEL, 12)
            putBoolean(DataKeys.POKEMON_SHINY, true)
        }
        tag.detach()
        val snapshot = Snapshot("owner", encodeTag(tag))
        tag.putInt(DataKeys.POKEMON_LEVEL, 100)
        val decoded = snapshot.readTag()
        assertNotEquals(originalId, decoded.getUUID(DataKeys.POKEMON_UUID))
        assertFalse(decoded.contains(DataKeys.TETHERING_ID))
        assertFalse(decoded.getBoolean(DataKeys.POKEMON_TRADEABLE))
        assertTrue(decoded.getCompound(DataKeys.POKEMON_PERSISTENT_DATA).isEmpty)
        assertTrue(decoded.getBoolean(DataKeys.POKEMON_SHINY))
        assertEquals("regional", decoded.getString(DataKeys.POKEMON_FORM_ID))
        assertEquals(12, decoded.getInt(DataKeys.POKEMON_LEVEL))
    }

    @Test
    fun preservesAlphaSizeAspectsAndMarksThroughTheWire() = buffer { buf ->
        val tag = CompoundTag().apply {
            putBoolean(DataKeys.POKEMON_ALPHA, true)
            putBoolean(DataKeys.POKEMON_SHINY, true)
            putFloat(DataKeys.POKEMON_SCALE_MODIFIER, 1f)
            put(DataKeys.POKEMON_FORCED_ASPECTS, ListTag().apply {
                add(StringTag.valueOf("alpha"))
                add(StringTag.valueOf("alpha_eyes"))
            })
            put(DataKeys.POKEMON_MARKS, ListTag().apply { add(StringTag.valueOf("cobblemon:mark_alpha")) })
            putString(DataKeys.POKEMON_ACTIVE_MARK, "cobblemon:mark_alpha")
        }
        val original = tag.copy()
        tag.detach()
        val snapshot = Snapshot("owner", encodeTag(tag))
        tag.putBoolean(DataKeys.POKEMON_ALPHA, false)
        tag.remove(DataKeys.POKEMON_MARKS)
        SnapshotPayload(id, snapshot, false, 42).writeTo(buf)
        val decoded = SnapshotPayload.readFrom(buf).snapshot.readTag()
        for (key in original.allKeys) assertEquals(original[key], decoded[key], key)
    }

    @Test
    fun largeSizeAndAlphaMarkDoNotAddAlphaStatus() {
        val tag = CompoundTag().apply {
            putFloat(DataKeys.POKEMON_SCALE_MODIFIER, 1.5f)
            putString(DataKeys.POKEMON_ACTIVE_MARK, "cobblemon:mark_alpha")
        }
        tag.detach()
        val decoded = Snapshot("owner", encodeTag(tag)).readTag()
        assertFalse(decoded.getBoolean(DataKeys.POKEMON_ALPHA))
        assertEquals(1.5f, decoded.getFloat(DataKeys.POKEMON_SCALE_MODIFIER))
        assertEquals("cobblemon:mark_alpha", decoded.getString(DataKeys.POKEMON_ACTIVE_MARK))
    }

    @Test
    fun keepsItemAppearanceWithoutSharingContents() {
        val tag = CompoundTag()
        val components = CompoundTag().apply {
            putInt("minecraft:custom_model_data", 15)
            putString("minecraft:custom_data", "private")
            putString("minecraft:container", "inventory")
        }
        tag.put(DataKeys.HELD_ITEM, CompoundTag().apply { put("components", components) })
        tag.detach()
        val result = tag.getCompound(DataKeys.HELD_ITEM).getCompound("components")
        assertEquals(15, result.getInt("minecraft:custom_model_data"))
        assertFalse(result.contains("minecraft:custom_data"))
        assertFalse(result.contains("minecraft:container"))
    }

    @Test
    fun packetRoundTripAndDefensiveCopies() = buffer { buf ->
        val bytes = ByteArray(Snapshot.MAX_BYTES) { 7 }
        val snapshot = Snapshot("player", bytes)
        bytes.fill(0)
        snapshot.copyBytes().fill(0)
        SnapshotPayload(id, snapshot, true, 42).writeTo(buf)
        val result = SnapshotPayload.readFrom(buf)
        assertTrue(result.open)
        assertEquals(42, result.remaining)
        assertEquals(id, result.id)
        assertEquals("player", result.snapshot.owner)
        assertContentEquals(ByteArray(Snapshot.MAX_BYTES) { 7 }, result.snapshot.copyBytes())
    }

    @Test
    fun rejectsInvalidFlagsLifetimesSizesAndOwners() {
        for (bad in listOf("", "A".repeat(65), "foo\nbar")) invalid(owner = bad)
        invalid(flag = 2)
        invalid(lifetime = 0)
        invalid(lifetime = SHARE_LIFETIME + 1)
        invalid(length = -1)
        invalid(length = 0)
        invalid(length = Snapshot.MAX_BYTES + 1)
        invalid(length = 2) // truncated
        invalid(length = 1, trailing = true)
    }

    @Test
    fun rejectsMalformedNbtAndOversizedSnapshots() {
        assertFailsWith<RuntimeException> { Snapshot("A", byteArrayOf(10, 1)).readTag() }
        val encoded = encodeTag(CompoundTag())
        assertFailsWith<RuntimeException> { Snapshot("A", encoded + 0).readTag() }
        assertFailsWith<RuntimeException> { Snapshot("A", ByteArray(Snapshot.MAX_BYTES + 1)) }
        assertFailsWith<RuntimeException> {
            encodeTag(CompoundTag().apply { putByteArray("big", ByteArray(Snapshot.MAX_BYTES)) })
        }
    }

    private fun invalid(
        flag: Int = 0, lifetime: Long = 1, owner: String = "user", length: Int = 1, trailing: Boolean = false
    ) = buffer { buf ->
        buf.writeUUID(id)
        buf.writeByte(flag)
        buf.writeLong(lifetime)
        buf.writeUtf(owner)
        buf.writeVarInt(length)
        buf.writeByte(7)
        if (trailing) buf.writeByte(8)
        assertFailsWith<RuntimeException> { SnapshotPayload.readFrom(buf) }
    }

    private fun buffer(test: (FriendlyByteBuf) -> Unit) {
        val buf = FriendlyByteBuf(Unpooled.buffer())
        try {
            test(buf)
        } finally {
            buf.release()
        }
    }
}
