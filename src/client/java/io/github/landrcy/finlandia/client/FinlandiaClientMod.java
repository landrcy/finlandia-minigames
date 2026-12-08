package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.network.AdminPanelSyncPayload;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/**
 * Client entrypoint registering the Finlandia right-side HUD overlay, server sync receiver,
 * secret P-key Admin Panel sync receiver, and 5-block proximity renderer for Nothing Blocks.
 */
public final class FinlandiaClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FinlandiaMod.LOGGER.info("Initializing • {} • Client HUD v{}", FinlandiaMod.SERVER_NAME, FinlandiaMod.getModVersion());

        ClientPlayNetworking.registerGlobalReceiver(ServerHudSyncPayload.TYPE, (payload, context) ->
                ClientHudState.update(payload));

        ClientPlayNetworking.registerGlobalReceiver(AdminPanelSyncPayload.TYPE, (payload, context) -> {
            ClientAdminState.update(payload);
            if (payload.isAdmin() && payload.openNow()) {
                context.client().execute(() -> {
                    if (ClientAdminState.isAdmin() && context.client().player != null) {
                        context.client().gui.setScreen(new AdminPanelScreen(ClientAdminState.getCurrentScope()));
                    }
                });
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientHudState.reset();
            ClientAdminState.reset();
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                FinlandiaMod.id("right_server_panel"),
                FinlandiaHudRenderer::render
        );

        LevelRenderEvents.COLLECT_SUBMITS.register(NothingBlockClientRenderer::collect);
    }
}
