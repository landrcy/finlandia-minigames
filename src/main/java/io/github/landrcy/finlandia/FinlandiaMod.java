package io.github.landrcy.finlandia;

import io.github.landrcy.finlandia.admin.AdminPanelService;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.command.FinlandiaCommands;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.network.AdminPanelActionPayload;
import io.github.landrcy.finlandia.network.AdminPanelSyncPayload;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import io.github.landrcy.finlandia.realmaps.RealMapInstaller;
import io.github.landrcy.finlandia.realmaps.RealMapVerifier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common/Server entrypoint for • finlandia • Minigames v5.6.10 (Minecraft 26.3 Fabric).
 */
public final class FinlandiaMod implements ModInitializer {

    public static final String MOD_ID = "finlandia";
    public static final String SERVER_NAME = "finlandia";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final FinlandiaArcadeManager ARCADE = new FinlandiaArcadeManager();

    public static String getModVersion() {
        return FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("5.6.10");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static FinlandiaArcadeManager getArcadeManager() {
        return ARCADE;
    }

    /**
     * Always schedules {@code action} onto the NEXT server tick (never synchronously inline like
     * {@link MinecraftServer#execute(Runnable)}, which runs immediately on the server thread!).
     * Essential for cross-dimension teleports triggered from {@code ServerPlayConnectionEvents.JOIN},
     * container clicks, entity interactions, and post-respawn join functions.
     */
    public static void scheduleNextTick(MinecraftServer server, Runnable action) {
        if (server != null) {
            server.schedule(new TickTask(server.getTickCount() + 1, action));
        }
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing • {} • Minigames v{} ({} games)",
                SERVER_NAME, getModVersion(), ARCADE.getGames().size());

        // 0. Register Custom Blocks & Items (Nothing Block border + Lucky Block)
        FinlandiaBlocks.register();

        // 1. Register Server <-> Client Networking Payloads (HUD Sync + Secret Admin Panel)
        PayloadTypeRegistry.clientboundPlay().register(ServerHudSyncPayload.TYPE, ServerHudSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AdminPanelSyncPayload.TYPE, AdminPanelSyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AdminPanelActionPayload.TYPE, AdminPanelActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AdminPanelActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> AdminPanelService.executeAction(
                        context.player(),
                        context.server(),
                        ARCADE,
                        payload.scope(),
                        payload.action(),
                        payload.arg()
                )));

        // 2. Register Brigadier Commands (/hub, /lobby, /survival, /menu, /play, /leave, /bw, /ffa, /ench, /finlandia)
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                FinlandiaCommands.register(dispatcher, registryAccess, ARCADE));

        // 3. Build Grand Sky Hub, Seed Real-Map Scoreboards, Init Maps & Optional Startup Verification
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            io.github.landrcy.finlandia.hub.HubBuilder.ensureHubBuilt(
                    io.github.landrcy.finlandia.core.FinlandiaWorlds.getVoidLevel(server));
            RealMapInstaller.seedScoreboardsAndInit(server);
            if (RealMapInstaller.getLastStorageSource() != null) {
                RealMapVerifier.verifyIfRequested(server, RealMapInstaller.getLastStorageSource());
            }
        });

        // 4. Central Tick Loop & Clean Server Shutdown
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ARCADE.tickServer(server);
            RealMapVerifier.tickIfActive(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(ARCADE::shutdownAll);

        // 4. Connection Events -> Defer Hub warp to the NEXT tick AFTER placeNewPlayer finishes addNewPlayer!
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                scheduleNextTick(server, () -> {
                    ServerPlayer sp = handler.player;
                    if (!sp.hasDisconnected() && !sp.isRemoved()) {
                        ARCADE.onPlayerConnect(sp, server);
                    }
                }));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ARCADE.onPlayerDisconnect(handler.player, server);
            scheduleNextTick(server, () -> ARCADE.syncHudToAll(server));
        });

        // 5. Villager Shop & NPC Interception
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp) || hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            return ARCADE.onUseEntity(sp, entity);
        });

        // 6. Protect Villagers, Holograms & Block Ghost Attacks
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return ARCADE.onAttackEntity(sp, entity);
        });

        // 7. Block Placement Protection, Fireball Block-Click Intercept, Dungeon Doors & TNT Auto-Ignite
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return ARCADE.onUseBlock(sp, hand, hitResult);
        });

        // 8. Nether Star Selector, Lobby Start Star, and Bed Wars Fireballs
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return ARCADE.onUseItem(sp, hand);
        });

        // 9. Bed Destruction, Frozen Ice Insta-Mine & Arena Protection
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return ARCADE.onAttackBlock(sp, pos);
        });

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return true;
            }
            return ARCADE.onBeforeBlockBreak(sp, pos);
        });

        // 10. Combat, Friendly Fire & Post-Armor Lethal Death Interception
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer sp)) {
                return true;
            }
            return ARCADE.onAllowDamage(sp, source, amount);
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damageAmount) -> {
            if (!(entity instanceof ServerPlayer sp)) {
                return true;
            }
            return ARCADE.onAllowDeath(sp, source, damageAmount);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (newPlayer.level().getServer() != null) {
                ARCADE.onAfterRespawn(oldPlayer, newPlayer, alive, newPlayer.level().getServer());
            }
        });

        // 11. PvE Mob & Boss Kills (Dungeon of the Arbalist)
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.level().getServer() != null) {
                ARCADE.onLivingDeath(entity, source, entity.level().getServer());
            }
        });
    }
}
