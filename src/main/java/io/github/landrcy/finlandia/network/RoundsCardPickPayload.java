package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client-to-server payload sent when a player clicks a Perk Card in {@code RoundsCardScreen}.
 */
public record RoundsCardPickPayload(int cardIndex) implements CustomPacketPayload {

    /** Special action index requesting a once-per-match full reroll of all offered cards. */
    public static final int ACTION_REROLL = -2;

    public static final Identifier ID = FinlandiaMod.id("rounds_pick");
    public static final Type<RoundsCardPickPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsCardPickPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.cardIndex()),
            buf -> new RoundsCardPickPayload(buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
