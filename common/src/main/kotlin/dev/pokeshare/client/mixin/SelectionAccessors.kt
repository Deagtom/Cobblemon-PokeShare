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
