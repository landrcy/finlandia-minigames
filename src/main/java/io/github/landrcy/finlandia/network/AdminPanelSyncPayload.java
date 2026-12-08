package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server-to-client sync packet telling modded clients whether the player is authorized
 * to access the secret Finlandia Admin Panel ({@code P} key), which game scope they are
 * currently in, and optionally whether to open the panel immediately (e.g. from {@code /fadmin}).
 */
public record AdminPanelSyncPayload(
        boolean isAdmin,
        String currentScope,
        boolean openNow
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("admin_sync");
    public static final Type<AdminPanelSyncPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, AdminPanelSyncPayload> CODEC = StreamCodec.of(
            AdminPanelSyncPayload::write,
            AdminPanelSyncPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, AdminPanelSyncPayload payload) {
        buf.writeBoolean(payload.isAdmin());
        buf.writeUtf(payload.currentScope() != null ? payload.currentScope() : "global", 32);
        buf.writeBoolean(payload.openNow());
    }

    private static AdminPanelSyncPayload read(RegistryFriendlyByteBuf buf) {
        boolean isAdmin = buf.readBoolean();
        String currentScope = buf.readUtf(32);
        boolean openNow = buf.readBoolean();
        return new AdminPanelSyncPayload(isAdmin, currentScope, openNow);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
