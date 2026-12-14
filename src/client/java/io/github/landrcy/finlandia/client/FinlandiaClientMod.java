package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/**
 * Client entrypoint registering the Finlandia right-side HUD overlay, server sync receiver,
 * and 5-block proximity renderer for Nothing Blocks.
 */
public final class FinlandiaClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FinlandiaMod.LOGGER.info("Initializing • {} • Client HUD v{}", FinlandiaMod.SERVER_NAME, FinlandiaMod.getModVersion());

        ClientPlayNetworking.registerGlobalReceiver(ServerHudSyncPayload.TYPE, (payload, context) ->
                ClientHudState.update(payload));

        ClientPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.RoundsCardOfferPayload.TYPE,
                (payload, context) -> context.client().execute(() ->
                        RoundsCardScreen.handleOffer(context.client(), payload))
        );

        ClientPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.RoundsScoreHudPayload.TYPE,
                (payload, context) -> {
                    RoundsScoreHudRenderer.update(payload);
                    var player = context.player();
                    io.github.landrcy.finlandia.rounds.RoundsSpiderState.setClientLocalSpider(
                            player != null ? player.getUUID() : null,
                            payload.active() && payload.viewerHasSpider()
                    );
                    io.github.landrcy.finlandia.rounds.RoundsSpiderState.setClientLocalIcy(
                            player != null ? player.getUUID() : null,
                            payload.active() && payload.viewerHasIcy()
                    );
                }
        );

        ClientPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.RoundsStormSyncPayload.TYPE,
                (payload, context) -> context.client().execute(() ->
                        RoundsStormRenderer.update(payload))
        );

        ClientPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.SwingStateSyncPayload.TYPE,
                (payload, context) -> context.client().execute(() ->
                        SwingClientState.applySync(payload))
        );

        // Wire true FPS gun controls + Swing elastic limb controls + Online World Host + 3D bullet renderer!
        GunClientControls.register();
        SwingClientControls.register();
        FinlandiaOnlineHost.register();
        io.github.landrcy.finlandia.gungame.FinlandiaGunItem.registerClientAnimationHooks(
                GunClientState::triggerLocalShot,
                GunClientState::triggerLocalReload
        );
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            GunClientControls.tick(mc);
            GunClientState.tick(mc);
            SwingClientControls.tick(mc);
            SwingClientState.tick(mc);
            RoundsStormRenderer.tick(mc);
            FinlandiaOnlineHost.tick(mc);
        });
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET,
                FinlandiaBulletRenderer::new
        );
        GunCustomParticles.register();

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientHudState.reset();
            RoundsScoreHudRenderer.reset();
            RoundsStormRenderer.reset();
            GunClientState.reset();
            SwingClientState.reset();
            SwingClientControls.releaseAllHolds();
            FinlandiaOnlineHost.reset();
            io.github.landrcy.finlandia.rounds.RoundsSpiderState.clearClient();
            client.execute(() -> RoundsCardScreen.closeIfOpen(client));
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                FinlandiaMod.id("gun_scope_overlay"),
                GunScopeHudRenderer::render
        );

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                FinlandiaMod.id("rounds_storm_hud"),
                RoundsStormRenderer::renderHud
        );

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                FinlandiaMod.id("right_server_panel"),
                FinlandiaHudRenderer::render
        );

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                FinlandiaMod.id("left_rounds_scoreboard"),
                RoundsScoreHudRenderer::render
        );

        LevelRenderEvents.COLLECT_SUBMITS.register(NothingBlockClientRenderer::collect);
        LevelRenderEvents.COLLECT_SUBMITS.register(SwingLimbWorldRenderer::collect);
        LevelRenderEvents.COLLECT_SUBMITS.register(RoundsStormRenderer::collectWorld);
    }
}
