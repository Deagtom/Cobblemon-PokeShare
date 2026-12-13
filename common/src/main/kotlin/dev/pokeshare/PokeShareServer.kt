/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.pokemon.Pokemon
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands.argument
import net.minecraft.commands.Commands.literal
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.Style
import net.minecraft.server.level.ServerPlayer
import org.slf4j.LoggerFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

internal const val INSERTION_PREFIX = "pokeshare:"
internal val log = LoggerFactory.getLogger("PokeShare")

internal fun parseId(value: String): UUID? {
    if (value.length != 36) return null
    return try {
        UUID.fromString(value).takeIf { it.toString().equals(value, ignoreCase = true) }
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** All calls, including maintenance, are on the logical server thread. */
class PokeShareServer(
    private val canSend: (ServerPlayer) -> Boolean,
    private val send: (ServerPlayer, SnapshotPayload) -> Unit
) {
    private val shares = ExpiringCache<UUID, Snapshot>(MAX_SHARES, SHARE_LIFETIME)
    private val publishCooldown = Cooldown(TimeUnit.SECONDS.toNanos(3))
    private val openCooldown = Cooldown(TimeUnit.MILLISECONDS.toNanos(350))

    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(literal("pokeshare")
            .then(literal("share").then(argument("pokemon", StringArgumentType.word()).executes {
                publish(it.source, StringArgumentType.getString(it, "pokemon"))
            }))
            .then(literal("open").then(argument("id", StringArgumentType.word()).executes {
                open(it.source, StringArgumentType.getString(it, "id"))
            })))
    }

    fun tick(tickCount: Int) {
        if (tickCount % 20 != 0) return
        shares.prune()
        publishCooldown.prune()
        openCooldown.prune()
    }

    fun stop() {
        shares.clear()
        publishCooldown.clear()
        openCooldown.clear()
    }

    private fun CommandSourceStack.fail(key: String, fallback: String): Int {
        sendFailure(Component.translatableWithFallback("pokeshare.error.$key", fallback))
        return 0
    }

    private fun publish(source: CommandSourceStack, raw: String): Int {
        val player = source.playerOrException
        if (!publishCooldown.acquire(player.uuid)) return source.fail("cooldown", "Wait 3 seconds before sharing again.")
        val uuid = parseId(raw) ?: return source.fail("invalid", "Invalid Pokémon ID.")
        try {
            // Resolve against personal storage only. A linked PC or party shown by another mod is not authority.
            val storage = Cobblemon.storage
            val pokemon = (storage.getParty(player)[uuid] ?: storage.getPC(player)[uuid])
                ?.takeIf { it.uuid == uuid && it.getOwnerUUID() == player.uuid }
                ?: return source.fail("not_owned", "This Pokémon is not in your party or personal PC.")

            val snapshot = pokemon.capture(player.gameProfile.name, source.registryAccess())
            val id = UUID.randomUUID()
            shares.put(id, snapshot)
            val packet = SnapshotPayload(id, snapshot, false, SHARE_LIFETIME)
            val link = pokemon.message(snapshot.owner, id, true)
            val fallback by lazy { pokemon.message(snapshot.owner, id, false) }
            for (recipient in source.server.playerList.players) {
                val delivered = try {
                    if (canSend(recipient)) {
                        send(recipient, packet)
                        true
                    } else false
                } catch (ex: RuntimeException) {
                    log.warn("Preview delivery failed for {}", recipient.uuid, ex)
                    false
                }
                recipient.sendSystemMessage(if (delivered) link else fallback)
            }
            return 1
        } catch (ex: RuntimeException) {
            log.error("Could not share Pokémon for {}", player.uuid, ex)
            return source.fail("internal", "Could not share Pokémon.")
        }
    }

    private fun open(source: CommandSourceStack, raw: String): Int {
        val viewer = source.playerOrException
        if (!openCooldown.acquire(viewer.uuid)) return 0
        val id = parseId(raw) ?: return source.fail("invalid", "Invalid link.")
        val snapshot = shares[id]
        val remaining = shares.remaining(id)
        if (snapshot == null || remaining == 0L) return source.fail("expired", "This PokeShare link has expired.")
        if (!canSend(viewer)) return source.fail("client", "Install a compatible version of PokeShare to open this link.")
        return try {
            send(viewer, SnapshotPayload(id, snapshot, true, remaining))
            1
        } catch (ex: RuntimeException) {
            log.error("Could not deliver Pokémon snapshot to {}", viewer.uuid, ex)
            source.fail("internal", "Could not open snapshot.")
        }
    }
}

private fun Pokemon.message(owner: String, id: UUID, interactive: Boolean): Component {
    val label = shareLabel(species.translatedName, level, shiny, isAlpha, id, if (interactive) null else fallback())
    return Component.literal("$owner: ").append(label)
}

internal fun shareLabel(
    species: Component, level: Int, shiny: Boolean, alpha: Boolean, id: UUID, tooltip: Component?
): Component {
    val color = Style.EMPTY.withColor(when {
        shiny -> ChatFormatting.GOLD
        alpha -> ChatFormatting.RED
        else -> ChatFormatting.AQUA
    })
    val style = if (tooltip == null) {
        color.withUnderlined(true).withInsertion("$INSERTION_PREFIX$id")
            .withClickEvent(ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pokeshare open $id"))
    } else {
        color.withHoverEvent(HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip))
    }
    // Both spans inherit the same server-generated action or fallback tooltip.
    val label = Component.empty().setStyle(style)
    if (alpha && shiny) label.append(Component.literal("α ").withStyle(ChatFormatting.RED))
    return label.append("[").append(species)
        .append(if (shiny) " ★ " else " ")
        .append(Component.translatableWithFallback("pokeshare.level", "Lv. %s", level))
        .append("]")
}

private fun Pokemon.fallback(): Component {
    val result = Component.empty().append(species.translatedName).append(" Lv. $level")
        .append("\nIV: ${ivs.total()}/186  EV: ${evs.total()}/510")
    for (stat in listOf(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)) {
        result.append("\n").append(stat.displayName).append(": ${ivs.getOrDefault(stat)} / ${evs.getOrDefault(stat)}")
    }
    return result
}
