package dev.pokeshare.client;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.pc.PCGUI;
import com.cobblemon.mod.common.client.gui.summary.Summary;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.pokeshare.ExpiringCache;
import dev.pokeshare.PokeShare;
import dev.pokeshare.SnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import java.util.UUID;

public final class PokeShareClient implements ClientModInitializer {
    private static final ExpiringCache<UUID,SnapshotPayload> cache = new ExpiringCache<>(256, PokeShare.TTL, System::nanoTime);
    private static final HoverCard hover = new HoverCard();
    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SnapshotPayload.ID, (packet, context) -> context.client().execute(() -> {
            cache.put(packet.shareId(),packet);
            if (packet.open() && context.client().player != null) context.client().setScreen(new SharedPokemonScreen(packet));
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> { cache.clear(); hover.reset(); });
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client) -> { cache.clear(); hover.reset(); });
        ScreenEvents.AFTER_INIT.register((client,screen,width,height) -> {
            if (screen instanceof Summary || screen instanceof PCGUI) {
                if (!hasServerCommand(client)) return;
                if (screen instanceof Summary summary) {
                    var pos = summarySharePosition(summary, width, height);
                    var button = NativeUi.button(pos.x(), pos.y(), Text.translatable("pokeshare.share"),
                            b -> send(client, screen), () -> selected(screen) != null && hasServerCommand(client)
                                    && summarySharePosition(summary, screen.width, screen.height).fits());
                    Screens.getButtons(screen).add(button);
                    // The selected Pokémon and the evolution controller can change without init().
                    ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> {
                        var next = summarySharePosition(summary, s.width, s.height);
                        button.setPosFloat(next.x(), next.y());
                    });
                } else {
                    int x = Math.max(2, Math.min(width - 56, (width + PCGUI.BASE_WIDTH) / 2 - 54));
                    int y = Math.max(2, (height - PCGUI.BASE_HEIGHT) / 2 - 17);
                    Screens.getButtons(screen).add(NativeUi.button(x, y, Text.translatable("pokeshare.share"),
                            b -> send(client, screen), () -> selected(screen) != null && hasServerCommand(client)));
                }
            } else if (screen instanceof ChatScreen) {
                ScreenEvents.afterRender(screen).register((s,ctx,mx,my,delta) -> {
                    Style style = client.inGameHud.getChatHud().getTextStyleAt(mx,my);
                    String insertion = style == null ? null : style.getInsertion();
                    if (insertion == null || !insertion.startsWith(PokeShare.INSERTION_PREFIX)) { hover.reset(); return; }
                    try {
                        UUID id = UUID.fromString(insertion.substring(PokeShare.INSERTION_PREFIX.length()));
                        SnapshotPayload packet = cache.get(id);
                        if (packet != null) hover.render(ctx,client,s,packet,mx,my,delta);
                        else { hover.reset(); ctx.drawTooltip(client.textRenderer,Text.translatable("pokeshare.hover.missing"),mx,my); }
                    } catch (IllegalArgumentException ignored) { hover.reset(); }
                });
            }
        });
    }
    private record SharePosition(int x, int y, boolean fits) {}

    private static SharePosition summarySharePosition(Summary summary, int width, int height) {
        int left = (width - Summary.BASE_WIDTH) / 2;
        int top = (height - Summary.BASE_HEIGHT) / 2;
        int x = left + 12;
        Pokemon p = selected(summary);
        // Match the native SummaryButton render requirement (Cobblemon 1.8.4).
        boolean evolutionVisible = p != null && !p.getEvolutionProxy().client().isEmpty()
                && CobblemonClient.INSTANCE.getBattle() == null
                && p.getHeldItem$common().getItem() != CobblemonItems.EVERSTONE;
        int y = top + (evolutionVisible ? Summary.BASE_HEIGHT + 1 : 143);
        if (x >= 0 && x + 54 <= width && y >= 0 && y + 15 <= height) {
            return new SharePosition(x, y, true);
        }
        // At large GUI scales use a free position outside Summary, never the evolve slot.
        if (x >= 0 && x + 54 <= width && top >= 16) return new SharePosition(x, top - 16, true);
        if (left >= 56 && top >= 0 && top + 15 <= height) return new SharePosition(left - 56, top, true);
        int right = left + Summary.BASE_WIDTH + 2;
        if (right + 54 <= width && top >= 0 && top + 15 <= height) return new SharePosition(right, top, true);
        return new SharePosition(x, y, false);
    }

    private static Pokemon selected(Screen screen) {
        if (screen instanceof Summary summary) return summary.getSelectedPokemon$common();
        if (screen instanceof PCGUI pc) return pc.getPreviewPokemon$common();
        return null;
    }
    private static boolean hasServerCommand(MinecraftClient client) {
        return client.getNetworkHandler() != null && client.getNetworkHandler().getCommandDispatcher().getRoot().getChild("pokeshare") != null;
    }
    private static void send(MinecraftClient client,Screen screen) {
        Pokemon p = selected(screen);
        if (p != null && hasServerCommand(client)) client.getNetworkHandler().sendChatCommand("pokeshare share " + p.getUuid());
    }
}
