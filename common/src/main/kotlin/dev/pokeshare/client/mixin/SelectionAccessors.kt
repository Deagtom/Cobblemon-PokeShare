/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package dev.pokeshare.client.mixin

import com.cobblemon.mod.common.client.gui.pc.PCGUI
import com.cobblemon.mod.common.client.gui.summary.Summary
import com.cobblemon.mod.common.pokemon.Pokemon
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor

// Cobblemon 1.8.4 has no public selection API. Both fields are Kotlin internal.
@Mixin(Summary::class, remap = false)
internal interface SummarySelection {
    @Accessor("selectedPokemon")
    fun pokeshareSelected(): Pokemon
}

@Mixin(PCGUI::class, remap = false)
internal interface PcSelection {
    @Accessor("previewPokemon")
    fun pokesharePreview(): Pokemon?
}
