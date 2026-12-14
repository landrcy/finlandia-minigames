package io.github.landrcy.finlandia;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.command.FinlandiaCommands;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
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
 * Common/Server entrypoint for • finlandia • Minigames v5.9.5 (Minecraft 26.3 Fabric).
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
                .orElse("5.11.3");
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

        // 0. Register Custom Blocks, Items, Particles & Physical Ballistic Entities
        FinlandiaBlocks.register();
        io.github.landrcy.finlandia.gungame.FinlandiaParticles.register();
        io.github.landrcy.finlandia.gungame.FinlandiaItems.register();
        io.github.landrcy.finlandia.gungame.FinlandiaEntities.register();

        // 1. Register Server <-> Client Networking Payloads (HUD Sync, ROUNDS Cards/Storm, FPS Guns, Swing Elastic Physics)
        PayloadTypeRegistry.clientboundPlay().register(ServerHudSyncPayload.TYPE, ServerHudSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(
                io.github.landrcy.finlandia.network.RoundsCardOfferPayload.TYPE,
                io.github.landrcy.finlandia.network.RoundsCardOfferPayload.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                io.github.landrcy.finlandia.network.RoundsScoreHudPayload.TYPE,
                io.github.landrcy.finlandia.network.RoundsScoreHudPayload.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                io.github.landrcy.finlandia.network.RoundsStormSyncPayload.TYPE,
                io.github.landrcy.finlandia.network.RoundsStormSyncPayload.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                io.github.landrcy.finlandia.network.SwingStateSyncPayload.TYPE,
                io.github.landrcy.finlandia.network.SwingStateSyncPayload.CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                io.github.landrcy.finlandia.network.RoundsCardPickPayload.TYPE,
                io.github.landrcy.finlandia.network.RoundsCardPickPayload.CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                io.github.landrcy.finlandia.network.GunActionPayload.TYPE,
                io.github.landrcy.finlandia.network.GunActionPayload.CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                io.github.landrcy.finlandia.network.SwingActionPayload.TYPE,
                io.github.landrcy.finlandia.network.SwingActionPayload.CODEC
        );
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.RoundsCardPickPayload.TYPE,
                (payload, context) -> context.server().execute(() ->
                        ARCADE.getRoundsGame().handleCardPick(context.player(), payload.cardIndex()))
        );
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.SwingActionPayload.TYPE,
                (payload, context) -> context.server().execute(() ->
                        ARCADE.getSwingEngine().handleAction(context.player(), payload))
        );
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
                io.github.landrcy.finlandia.network.GunActionPayload.TYPE,
                (payload, context) -> context.server().execute(() -> {
                    ServerPlayer sp = context.player();
                    if (sp == null || sp.isRemoved() || !sp.isAlive() || sp.isSpectator()) {
                        return;
                    }
                    if (!(sp.level() instanceof net.minecraft.server.level.ServerLevel sl)) {
                        return;
                    }
                    net.minecraft.world.item.ItemStack held = sp.getMainHandItem();
                    if (payload.action() == io.github.landrcy.finlandia.network.GunActionPayload.ACTION_KATANA_TOGGLE_SHEATH) {
                        if (io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatana(held)) {
                            io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.toggleKatanaSheath(sl, sp, held);
                        }
                        return;
                    }
                    if (payload.action() == io.github.landrcy.finlandia.network.GunActionPayload.ACTION_KATANA_IAIDO_SLASH) {
                        if (held.getItem() instanceof io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem melee
                                && melee.getStyle() == io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.Style.KATANA
                                && !io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatanaDrawn(held)) {
                            melee.performKatanaIaidoQuickSlash(sl, sp, held);
                        }
                        return;
                    }
                    if (!(held.getItem() instanceof io.github.landrcy.finlandia.gungame.FinlandiaGunItem gun)) {
                        return;
                    }
                    if (payload.action() == io.github.landrcy.finlandia.network.GunActionPayload.ACTION_SHOOT) {
                        gun.performServerShot(sl, sp, held, net.minecraft.world.InteractionHand.MAIN_HAND,
                                payload.adsActive(), payload.charge());
                    } else if (payload.action() == io.github.landrcy.finlandia.network.GunActionPayload.ACTION_RELOAD) {
                        gun.performReload(sl, sp, held);
                    }
                })
        );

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

        // 6. Protect Villagers, Holograms, Own Swarm Clones & Block Ghost Attacks
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (io.github.landrcy.finlandia.swing.SwingSwarmManager.isOwnClone(sp, entity)) {
                return InteractionResult.FAIL;
            }
            return ARCADE.onAttackEntity(sp, entity);
        });

        // 7. Block Placement Protection, Fireball Block-Click Intercept, Dungeon Doors & TNT Auto-Ignite
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                if (level.isClientSide() && io.github.landrcy.finlandia.rounds.RoundsGame.isPearlboundPearl(player.getItemInHand(hand))) {
                    return InteractionResult.SUCCESS;
                }
                if (level.isClientSide()
                        && io.github.landrcy.finlandia.gungame.FinlandiaGunItem.isGun(player.getItemInHand(hand))
                        && level.getBlockState(hitResult.getBlockPos()).is(net.minecraft.world.level.block.Blocks.BARREL)) {
                    return player.getItemInHand(hand).getItem().use(level, player, hand);
                }
                return InteractionResult.PASS;
            }
            return ARCADE.onUseBlock(sp, hand, hitResult);
        });

        // 8. Nether Star Selector, Lobby Start Star, Bed Wars Fireballs, and Bouncy Balls
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
                if (level.isClientSide() && io.github.landrcy.finlandia.rounds.RoundsGame.isPearlboundPearl(player.getItemInHand(hand))) {
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            InteractionResult res = ARCADE.onUseItem(sp, hand);
            if (res == InteractionResult.PASS
                    && level instanceof net.minecraft.server.level.ServerLevel sl
                    && io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog.isBouncyBall(sp.getItemInHand(hand))) {
                if (!sp.isCreative()) {
                    sp.getItemInHand(hand).shrink(1);
                    sp.containerMenu.broadcastChanges();
                }
                io.github.landrcy.finlandia.core.BouncyBallHelper.launchHandThrown(sl, sp, null, null);
                return InteractionResult.SUCCESS;
            }
            return res;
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
            if (!ARCADE.onBeforeBlockBreak(sp, pos)) {
                return false;
            }
            if (level instanceof net.minecraft.server.level.ServerLevel sl
                    && !(ARCADE.resolveGameFor(sp.getUUID()) instanceof io.github.landrcy.finlandia.bedwars.BedWarsArcadeAdapter)) {
                net.minecraft.world.level.block.state.BlockState liveState = sl.getBlockState(pos);
                if (io.github.landrcy.finlandia.block.AegisBlock.tryAbsorbBreak(sl, pos, liveState)) {
                    return false;
                }
                if (liveState.getBlock() instanceof io.github.landrcy.finlandia.block.BrambleBrickBlock) {
                    io.github.landrcy.finlandia.block.BrambleBrickBlock.applyBreakFatigue(sl, pos, sp);
                }
            }
            return true;
        });

        // 10. Combat, Swarm Friendly-Fire Immunity, Sky Hall NPC Protection, Katana Samurai Parry, Friendly Fire & Post-Armor Lethal Death Interception
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity.entityTags().contains("finlandia_ct_npc")) {
                return false;
            }
            if (io.github.landrcy.finlandia.swing.SwingSwarmManager.isFriendlySwarmDamage(entity, source)) {
                return false;
            }
            if (!(entity instanceof ServerPlayer sp)) {
                ARCADE.onLivingDamage(entity, source, amount);
                return true;
            }
            if (io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.tryConsumeKatanaParry(sp, source, amount)) {
                return false;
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
