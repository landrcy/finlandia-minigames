package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server-to-client synchronization payload for the <b>ROUNDS Shrinking Storm Circle</b>
 * (activates 1 minute into each point and smoothly shrinks into a tight center brawl ring!).
 */
public record RoundsStormSyncPayload(
        boolean active,
        double centerX,
        double centerZ,
        double minY,
        double maxY,
        double radius,
        int secondsUntilStorm
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("rounds_storm");
    public static final Type<RoundsStormSyncPayload> TYPE = new Type<>(ID);

    public static RoundsStormSyncPayload inactive() {
        return new RoundsStormSyncPayload(false, 0.0, 0.0, 0.0, 0.0, 0.0, -1);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsStormSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.active());
                buf.writeDouble(p.centerX());
                buf.writeDouble(p.centerZ());
                buf.writeDouble(p.minY());
                buf.writeDouble(p.maxY());
                buf.writeDouble(p.radius());
                buf.writeVarInt(p.secondsUntilStorm());
            },
            buf -> new RoundsStormSyncPayload(
                    buf.readBoolean(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
