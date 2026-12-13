/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import java.util.UUID
import java.util.concurrent.TimeUnit

internal const val MAX_SHARES = 256
internal val SHARE_LIFETIME = TimeUnit.HOURS.toNanos(24)

/** FIFO, confined to its owning game thread. Reads never refresh an entry. */
internal class ExpiringCache<K, V : Any>(
    private val capacity: Int,
    private val ttl: Long,
    private val clock: () -> Long = System::nanoTime
) {
    private data class Entry<V>(val value: V, val created: Long, val lifetime: Long) {
        fun remaining(now: Long) = lifetime - (now - created)
    }

    private val entries = linkedMapOf<K, Entry<V>>()

    init {
        require(capacity > 0 && ttl > 0)
    }

    fun put(key: K, value: V, lifetime: Long = ttl) {
        require(lifetime in 1..ttl)
        if (entries.size >= capacity) prune()
        entries.remove(key)
        entries[key] = Entry(value, clock(), lifetime)
        if (entries.size > capacity) entries.pollFirstEntry()
    }

    operator fun get(key: K): V? {
        val entry = entries[key] ?: return null
        if (entry.remaining(clock()) > 0) return entry.value
        entries.remove(key)
        return null
    }

    fun remaining(key: K) = entries[key]?.remaining(clock())?.coerceAtLeast(0) ?: 0L

    fun prune() {
        val now = clock()
        entries.values.removeIf { it.remaining(now) <= 0 }
    }

    fun clear() = entries.clear()
}

/** Keys survive a quick reconnect, but contain no player or connection references. */
internal class Cooldown(interval: Long, clock: () -> Long = System::nanoTime) {
    private val active = ExpiringCache<UUID, Unit>(4096, interval, clock)

    fun acquire(player: UUID): Boolean {
        if (active[player] != null) return false
        active.put(player, Unit)
        return true
    }

    fun prune() = active.prune()
    fun clear() = active.clear()
}
