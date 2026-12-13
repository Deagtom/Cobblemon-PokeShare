/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import com.cobblemon.mod.common.pokemon.Pokemon
import com.cobblemon.mod.common.util.DataKeys
import io.netty.buffer.Unpooled
import net.minecraft.core.RegistryAccess
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import java.util.UUID

/** CLIENT_CODEC preserves synchronized species features and creates a client-side Pokémon on decode. */
internal fun Pokemon.capture(owner: String, registries: RegistryAccess): Snapshot {
    val ops = registries.createSerializationContext(NbtOps.INSTANCE)
    val tag = Pokemon.CLIENT_CODEC.encodeStart(ops, this).orThrow as CompoundTag
    tag.detach()
    return Snapshot(owner, encodeTag(tag))
}

internal fun CompoundTag.detach() {
    putUUID(DataKeys.POKEMON_UUID, UUID.randomUUID())
    remove(DataKeys.TETHERING_ID)
    remove(DataKeys.POKEMON_STATE)
    remove(DataKeys.POKEMON_EVOLUTIONS)
    put(DataKeys.POKEMON_PERSISTENT_DATA, CompoundTag())
    putBoolean(DataKeys.POKEMON_TRADEABLE, false)
    retainDisplayComponents(DataKeys.HELD_ITEM)
    retainDisplayComponents(DataKeys.POKEMON_COSMETIC_ITEM)
}

// ItemStack.CODEC also serializes containers, book pages, block entities and arbitrary mod data.
// Only retain components relevant to the icon or the item's display name.
private val visibleComponents = setOf(
    "minecraft:custom_name", "minecraft:item_name", "minecraft:custom_model_data",
    "minecraft:dyed_color", "minecraft:damage", "minecraft:max_damage", "minecraft:enchantment_glint_override",
    "minecraft:enchantments", "minecraft:stored_enchantments", "minecraft:trim", "minecraft:potion_contents"
)

private fun CompoundTag.retainDisplayComponents(key: String) {
    val item = get(key) as? CompoundTag ?: return
    val components = item.get("components") as? CompoundTag ?: return
    val display = CompoundTag()
    for (name in visibleComponents) components.get(name)?.let { display.put(name, it) }
    item.put("components", display)
}

internal fun encodeTag(tag: CompoundTag): ByteArray {
    val buf = FriendlyByteBuf(Unpooled.buffer(1024, Snapshot.MAX_BYTES))
    try {
        buf.writeNbt(tag)
        return ByteArray(buf.readableBytes()).also { buf.readBytes(it) }
    } finally {
        buf.release()
    }
}

internal fun Snapshot.readTag(): CompoundTag {
    val buf = FriendlyByteBuf(Unpooled.wrappedBuffer(copyBytes()))
    try {
        val tag = buf.readNbt(NbtAccounter.create(512 * 1024L))
        require(tag is CompoundTag && !buf.isReadable)
        return tag
    } finally {
        buf.release()
    }
}

internal val ALPHA_MARK = ResourceLocation.fromNamespaceAndPath("cobblemon", "mark_alpha")

internal fun Snapshot.restore(registries: RegistryAccess): Pokemon {
    val tag = readTag()
    val pokemon = Pokemon.CLIENT_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).orThrow
    if (pokemon.isAlpha) {
        // ClientPokemonP3 applies isAlpha last. Its setter grants and selects the Alpha Mark
        // even if the owner removed it, deselected it or selected another mark.
        val marks = tag.getList(DataKeys.POKEMON_MARKS, Tag.TAG_STRING.toInt())
        if (marks.none { it.asString == ALPHA_MARK.toString() }) {
            pokemon.marks.removeIf { it.identifier == ALPHA_MARK }
        }
        val selected = tag.getString(DataKeys.POKEMON_ACTIVE_MARK)
        if (pokemon.activeMark?.identifier.toString() != selected) {
            pokemon.activeMark = pokemon.marks.firstOrNull { it.identifier.toString() == selected }
        }
    }
    return pokemon
}
