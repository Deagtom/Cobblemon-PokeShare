/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare

import net.minecraft.SharedConstants
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.Style
import net.minecraft.server.Bootstrap
import java.util.Optional
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShareLabelTest {
    private val id = UUID.randomUUID()

    @Test
    fun regular() = checkLink(false, false, "[Pikachu Lv. 25]", 0x55FFFF)

    @Test
    fun shiny() = checkLink(true, false, "[Pikachu ★ Lv. 25]", 0xFFAA00)

    @Test
    fun alpha() = checkLink(false, true, "[Pikachu Lv. 25]", 0xFF5555)

    @Test
    fun shinyAlphaHasOneActionAcrossBothColors() = checkLink(true, true, "α [Pikachu ★ Lv. 25]", 0xFFAA00)

    private fun checkLink(shiny: Boolean, alpha: Boolean, text: String, color: Int) {
        val label = shareLabel(Component.literal("Pikachu"), 25, shiny, alpha, id, null)
        assertEquals(text, label.string)
        label.visit({ style, part ->
            assertEquals(if (part.startsWith("α")) 0xFF5555 else color, style.color?.value)
            assertTrue(style.isUnderlined)
            assertEquals("pokeshare:$id", style.insertion)
            assertEquals(ClickEvent.Action.RUN_COMMAND, style.clickEvent?.action)
            assertEquals("/pokeshare open $id", style.clickEvent?.value)
            assertNull(style.hoverEvent)
            Optional.empty<Unit>()
        }, Style.EMPTY)
    }

    @Test
    fun fallbackPreservesTheTooltipAcrossBothColorsWithoutActions() {
        // Initializing HoverEvent also loads Minecraft's item stack codec.
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val tooltip = Component.literal("IVs and EVs")
        val label = shareLabel(Component.literal("Pikachu"), 25, true, true, id, tooltip)
        assertEquals("α [Pikachu ★ Lv. 25]", label.string)
        label.visit({ style, part ->
            assertEquals(if (part.startsWith("α")) 0xFF5555 else 0xFFAA00, style.color?.value)
            assertEquals(tooltip, style.hoverEvent?.getValue(HoverEvent.Action.SHOW_TEXT))
            assertFalse(style.isUnderlined)
            assertNull(style.clickEvent)
            assertNull(style.insertion)
            Optional.empty<Unit>()
        }, Style.EMPTY)
    }
}
