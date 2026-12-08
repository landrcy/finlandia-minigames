package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client-to-server action payload sent when an authorized OP presses a button inside
 * the secret Finlandia Admin Panel ({@code P}). Always re-verified server-side against
 * {@code AdminPanelService.isAdmin(player, server)}.
 */
public record AdminPanelActionPayload(
        String scope,
        String action,
        String arg
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("admin_action");
    public static final Type<AdminPanelActionPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, AdminPanelActionPayload> CODEC = StreamCodec.of(
            AdminPanelActionPayload::write,
            AdminPanelActionPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, AdminPanelActionPayload payload) {
        buf.writeUtf(payload.scope() != null ? payload.scope() : "global", 32);
        buf.writeUtf(payload.action() != null ? payload.action() : "", 64);
        buf.writeUtf(payload.arg() != null ? payload.arg() : "", 64);
    }

    private static AdminPanelActionPayload read(RegistryFriendlyByteBuf buf) {
        String scope = buf.readUtf(32);
        String action = buf.readUtf(64);
        String arg = buf.readUtf(64);
        return new AdminPanelActionPayload(scope, action, arg);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
