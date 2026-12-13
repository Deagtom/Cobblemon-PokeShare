/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CacheTest {
    private var now = 0L
    private val cache = ExpiringCache<String, String>(2, 10) { now }

    @Test
    fun fifoReadsDoNotExtendLifeOrChangeOrder() {
        assertNull(cache["unknown"])
        cache.put("a", "one")
        now = 2
        cache.put("b", "two")
        assertEquals("one", cache["a"])
        cache.put("c", "three")
        assertNull(cache["a"])
        assertEquals("two", cache["b"])
        now = 11
        assertEquals("three", cache["c"])
        now = 12
        assertNull(cache["b"])
        assertNull(cache["c"])
    }

    @Test
    fun replacementAndShutdown() {
        cache.put("a", "old")
        now = 7
        cache.put("a", "new")
        now = 13
        assertEquals("new", cache["a"])
        cache.clear()
        assertNull(cache["a"])
    }

    @Test
    fun openingAnOldSnapshotDoesNotRenewItsLifetime() {
        val client = ExpiringCache<String, String>(2, 10) { now }
        cache.put("old", "snapshot")
        now = 8
        client.put("recent", "unrelated")
        client.put("old", "snapshot", cache.remaining("old"))
        now = 10
        client.prune()
        client.put("latest", "third")
        assertEquals("unrelated", client["recent"])
        assertNull(client["old"])
        assertNull(cache["old"])
        assertEquals(0, cache.remaining("old"))
    }

    @Test
    fun invalidBoundsAreRejected() {
        assertFailsWith<IllegalArgumentException> { ExpiringCache<Int, Int>(0, 5) }
        assertFailsWith<IllegalArgumentException> { ExpiringCache<Int, Int>(9, 0) }
        assertFailsWith<IllegalArgumentException> { cache.put("id", "invalid", 11) }
        assertFailsWith<IllegalArgumentException> { cache.put("id", "invalid", 0) }
    }

    @Test
    fun independentCooldownsByActionAndPlayer() {
        val share = Cooldown(3000) { now }
        val open = Cooldown(350) { now }
        val a = UUID.randomUUID()
        assertTrue(share.acquire(a))
        assertTrue(open.acquire(a))
        assertTrue(share.acquire(UUID.randomUUID()))
        now = 349
        assertFalse(open.acquire(a))
        now = 350
        assertTrue(open.acquire(a))
        now = 2999
        assertFalse(share.acquire(a))
        now++
        share.prune()
        assertTrue(share.acquire(a))
        assertFalse(share.acquire(a))
        share.clear()
        assertTrue(share.acquire(a))
    }

    @Test
    fun monotonicClockCanWrap() {
        now = Long.MAX_VALUE - 4
        cache.put("a", "one")
        now += 9
        assertEquals(1, cache.remaining("a"))
        now++
        assertNull(cache["a"])
    }
}
