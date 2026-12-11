package dev.pokeshare;

import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import java.util.UUID;

/** Server -> client only. One detached Pokemon, using Cobblemon's existing client codec. */
public record SnapshotPayload(UUID shareId, String owner, boolean open, Pokemon pokemon) implements CustomPayload {
    public static final Id<SnapshotPayload> ID = new Id<>(Identifier.of("pokeshare", "snapshot"));
    public static final PacketCodec<RegistryByteBuf, SnapshotPayload> CODEC = new PacketCodec<>() {
        @Override public SnapshotPayload decode(RegistryByteBuf buf) {
            UUID id = buf.readUuid();
            String owner = buf.readString(64);
            boolean open = buf.readBoolean();
            Pokemon pokemon = Pokemon.Companion.getS2C_CODEC().decode(buf);
            return new SnapshotPayload(id, owner, open, pokemon);
        }
        @Override public void encode(RegistryByteBuf buf, SnapshotPayload packet) {
            buf.writeUuid(packet.shareId());
            buf.writeString(packet.owner(), 64);
            buf.writeBoolean(packet.open());
            Pokemon.Companion.getS2C_CODEC().encode(buf, packet.pokemon());
        }
    };
    @Override public Id<SnapshotPayload> getId() { return ID; }
}
