package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server packet carrying true FPS firearm controls:
 * <ul>
 *   <li>{@link #ACTION_SHOOT} — Left-Click press / hold (full-auto on M16A2!)</li>
 *   <li>{@link #ACTION_RELOAD} — {@code R} key reload</li>
 *   <li>{@link #ACTION_ADS_START} / {@link #ACTION_ADS_STOP} — Right-Click Hold Aim Down Sights</li>
 * </ul>
 */
public record GunActionPayload(int action, boolean adsActive, float charge) implements CustomPacketPayload {

    public static final int ACTION_SHOOT = 0;
    public static final int ACTION_RELOAD = 1;
    public static final int ACTION_ADS_START = 2;
    public static final int ACTION_ADS_STOP = 3;
    public static final int ACTION_KATANA_TOGGLE_SHEATH = 4;
    public static final int ACTION_KATANA_IAIDO_SLASH = 5;

    public static final Type<GunActionPayload> TYPE =
            new Type<>(FinlandiaMod.id("gun_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GunActionPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.action());
                        buf.writeBoolean(p.adsActive());
                        buf.writeFloat(p.charge());
                    },
                    buf -> new GunActionPayload(buf.readVarInt(), buf.readBoolean(), buf.readFloat())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
