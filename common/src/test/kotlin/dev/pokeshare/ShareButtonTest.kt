/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import dev.pokeshare.client.summaryPosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShareButtonTest {
    @Test
    fun usesNativeEvolveSlotWhenEvolutionIsUnavailable() {
        assertEquals(12 to 145, summaryPosition(331, 161, false))
        assertEquals(46 to 184, summaryPosition(400, 240, false))
    }

    @Test
    fun followsSelectionChangesWithoutReopeningSummary() {
        val positions = listOf(false, true, false).map { summaryPosition(427, 240, it) }
        assertEquals(listOf(60 to 184, 60 to 201, 60 to 184), positions)
    }

    @Test
    fun keepsTwoPixelGapAtDifferentGuiScales() {
        for (scale in 1..4) {
            // Minecraft rounds scaled screen dimensions up, then centres the 331 × 161 Summary.
            val width = (1919 + scale - 1) / scale
            val height = (1079 + scale - 1) / scale
            val x = (width - 331) / 2 + 12
            val y = (height - 161) / 2 + 145
            assertEquals(x to y, summaryPosition(width, height, false))
            assertEquals(x to (y + 15 + 2), summaryPosition(width, height, true))
        }
        assertEquals(7 to 201, summaryPosition(320, 240, true))
    }

    @Test
    fun neverOverlapsEvolutionOrClipsAtTheBottom() {
        assertEquals(12 to 178, summaryPosition(331, 193, true))
        assertNull(summaryPosition(331, 191, true))
        assertNull(summaryPosition(500, 170, true))
        assertNull(summaryPosition(331, 161, true))
        assertNull(summaryPosition(200, 120, false))
    }
}
