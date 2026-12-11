package dev.pokeshare.client;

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
import net.minecraft.client.gui.widget.ButtonWidget;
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
                ButtonWidget button = ButtonWidget.builder(Text.translatable("pokeshare.share"), b -> send(client,screen))
                        .dimensions(Math.max(2,width-104),2,102,18).build();
                button.active = selected(screen) != null;
                Screens.getButtons(screen).add(button);
                ScreenEvents.beforeRender(screen).register((s,ctx,mx,my,delta) -> button.active = selected(s) != null && hasServerCommand(client));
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
