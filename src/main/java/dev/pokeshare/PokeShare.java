package dev.pokeshare;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.*;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class PokeShare implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("PokeShare");
    public static final long TTL = TimeUnit.HOURS.toNanos(24);
    public static final String INSERTION_PREFIX = "pokeshare:";
    private record Share(String owner, Pokemon pokemon) {}
    // All accesses are on the server thread. Never add snapshots to a Pokemon store.
    private final ExpiringCache<UUID,Share> shares = new ExpiringCache<>(256, TTL, System::nanoTime);
    private final ExpiringCache<UUID,Boolean> publishCooldown = new ExpiringCache<>(4096, TimeUnit.SECONDS.toNanos(3), System::nanoTime);
    private final ExpiringCache<UUID,Boolean> openCooldown = new ExpiringCache<>(4096, TimeUnit.MILLISECONDS.toNanos(350), System::nanoTime);

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SnapshotPayload.ID, SnapshotPayload.CODEC);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
            literal("pokeshare")
                .then(literal("share").then(argument("pokemon", StringArgumentType.word())
                    .executes(ctx -> publish(ctx.getSource(), StringArgumentType.getString(ctx,"pokemon")))))
                .then(literal("open").then(argument("id", StringArgumentType.word())
                    .executes(ctx -> open(ctx.getSource(), StringArgumentType.getString(ctx,"id")))))
        ));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { shares.clear(); publishCooldown.clear(); openCooldown.clear(); });
        LOG.info("PokeShare initialized");
    }
    private int fail(ServerCommandSource source, String key) {
        source.sendError(Text.translatable(key)); return 0;
    }
    private static UUID parseUuid(String value) {
        try { UUID id = UUID.fromString(value); return id.toString().equalsIgnoreCase(value) ? id : null; }
        catch (IllegalArgumentException ex) { return null; }
    }
    private int publish(ServerCommandSource source, String raw) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        UUID uuid = parseUuid(raw);
        if (uuid == null) return fail(source, "pokeshare.error.invalid");
        if (publishCooldown.get(player.getUuid()) != null) return fail(source,"pokeshare.error.cooldown");
        publishCooldown.put(player.getUuid(), true);
        try {
            var storage = Cobblemon.INSTANCE.getStorage();
            Pokemon owned = storage.getParty(player).get(uuid);
            if (owned == null) owned = storage.getPC(player).get(uuid);
            if (owned == null) return fail(source,"pokeshare.error.not_owned");
            Pokemon copy = owned.clone(true, source.getServer().getRegistryManager());
            UUID id = UUID.randomUUID();
            String owner = player.getGameProfile().getName();
            Share share = new Share(owner, copy);
            shares.put(id,share);
            for (ServerPlayerEntity recipient : source.getServer().getPlayerManager().getPlayerList()) {
                boolean capable = ServerPlayNetworking.canSend(recipient, SnapshotPayload.ID);
                if (capable) {
                    try { ServerPlayNetworking.send(recipient, new SnapshotPayload(id, owner, false, copy)); }
                    catch (RuntimeException ex) { LOG.warn("Snapshot preview delivery failed for {}", recipient.getUuid(), ex); capable = false; }
                }
                // No custom hover event on capable clients: the client draws a richer card.
                Style linkStyle = Style.EMPTY.withColor(copy.getShiny() ? Formatting.GOLD : Formatting.AQUA)
                        .withUnderline(true).withInsertion(INSERTION_PREFIX + id)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/pokeshare open " + id));
                if (!capable) linkStyle = linkStyle.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, fallback(copy)));
                // Use a clean species translation; do not copy arbitrary nickname click/hover styles.
                MutableText label = Text.literal("[").append(copy.getSpecies().getTranslatedName())
                        .append(copy.getShiny() ? " ★" : "").append(" ")
                        .append(capable ? Text.translatable("pokeshare.level", copy.getLevel())
                                : Text.literal("Lv. " + copy.getLevel()))
                        .append("]").setStyle(linkStyle);
                recipient.sendMessage(Text.literal(owner + ": ").append(label), false);
            }
            return 1;
        } catch (RuntimeException ex) {
            LOG.error("Failed to share Pokemon", ex); return fail(source,"pokeshare.error.internal");
        }
    }
    private int open(ServerCommandSource source, String raw) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity viewer = source.getPlayerOrThrow();
        UUID id = parseUuid(raw);
        if (id == null) return fail(source,"pokeshare.error.invalid");
        if (openCooldown.get(viewer.getUuid()) != null) return 0;
        openCooldown.put(viewer.getUuid(),true);
        Share share = shares.get(id);
        if (share == null) return fail(source,"pokeshare.error.expired");
        if (!ServerPlayNetworking.canSend(viewer,SnapshotPayload.ID)) return fail(source,"pokeshare.error.client");
        try {
            ServerPlayNetworking.send(viewer,new SnapshotPayload(id,share.owner(),true,share.pokemon()));
            return 1;
        } catch (RuntimeException ex) {
            LOG.error("Failed to open snapshot",ex); return fail(source,"pokeshare.error.internal");
        }
    }
    private static Text fallback(Pokemon p) {
        MutableText text = Text.empty().append(p.getSpecies().getTranslatedName()).append(" Lv. " + p.getLevel())
                .append("\nIV: " + p.getIvs().total() + "/186  EV: " + p.getEvs().total() + "/510");
        for (Stats stat : new Stats[]{Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPECIAL_ATTACK,Stats.SPECIAL_DEFENCE,Stats.SPEED}) {
            text.append("\n").append(stat.getDisplayName()).append(": " + p.getIvs().getOrDefault(stat) + " / " + p.getEvs().getOrDefault(stat));
        }
        return text;
    }
}
