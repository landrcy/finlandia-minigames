package io.github.landrcy.finlandia.realmaps;

import com.mojang.authlib.GameProfile;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.FireballRules;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import io.github.landrcy.finlandia.hub.HubBuilder;
import io.github.landrcy.finlandia.pillars.PillarsArenaBuilder;
import io.github.landrcy.finlandia.pillars.PillarsLootPool;
import io.github.landrcy.finlandia.pillars.PillarsOfFortuneGame;
import io.github.landrcy.finlandia.skywars.SkyWarsArenaBuilder;
import io.github.landrcy.finlandia.skywars.SkyWarsChestTier;
import io.github.landrcy.finlandia.skywars.SkyWarsGame;
import io.github.landrcy.finlandia.skywars.SkyWarsLootTable;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.Connection;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Real-server simulated {@link ServerPlayer} audit harness (active ONLY during
 * {@code -Dfinlandia.verifyCommands=true}). Connects a genuine {@link ServerPlayer} via
 * {@code PlayerList#placeNewPlayer} over an in-memory capturing {@link Connection},
 * encodes every sent clientbound packet using MC 26.3's real {@code GameProtocols} codec,
 * and drives the player through the Sky Hub and ALL 4 active minigames + Vault + Survival Overworld.
 */
public final class SimulatedPlayerAudit {

    private static final class CapturingConnection extends Connection {
        final List<Packet<?>> captured = new ArrayList<>();
        final Set<ChunkPos> receivedChunks = new HashSet<>();
        int respawnCount = 0;
        int loadStartCount = 0;
        int chunkCenterCount = 0;
        int bossBarPackets = 0;
        int motionPackets = 0;
        int blockDestructionPackets = 0;
        int encodeErrors = 0;
        int lastTeleportId = -1;
        boolean sawBatchFinish = false;
        ProtocolInfo<ClientGamePacketListener> clientboundProtocol;

        CapturingConnection() {
            super(PacketFlow.SERVERBOUND);
        }

        void resetCounters() {
            captured.clear();
            receivedChunks.clear();
            respawnCount = 0;
            loadStartCount = 0;
            chunkCenterCount = 0;
            bossBarPackets = 0;
            motionPackets = 0;
            blockDestructionPackets = 0;
            encodeErrors = 0;
            lastTeleportId = -1;
            sawBatchFinish = false;
        }

        private void encodeSingle(Packet<?> packet) {
            if (clientboundProtocol == null) return;
            if (packet instanceof ClientboundBundlePacket bundle) {
                for (Packet<? super ClientGamePacketListener> sub : bundle.subPackets()) {
                    encodeSingle(sub);
                }
                return;
            }
            try {
                @SuppressWarnings("unchecked")
                Packet<? super ClientGamePacketListener> gp = (Packet<? super ClientGamePacketListener>) packet;
                var buf = Unpooled.buffer();
                try {
                    clientboundProtocol.codec().encode(buf, gp);
                } finally {
                    buf.release();
                }
            } catch (Throwable t) {
                encodeErrors++;
                if (encodeErrors <= 5) {
                    FinlandiaMod.LOGGER.error("[VERIFY-SIM-ENCODE-ERR] Failed to encode {}: {}",
                            packet.getClass().getSimpleName(), t.getMessage(), t);
                }
            }
        }

        @Override
        public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {
            captured.add(packet);
            if (packet instanceof ClientboundRespawnPacket) {
                respawnCount++;
            } else if (packet instanceof ClientboundGameEventPacket gep
                    && gep.getEvent() == ClientboundGameEventPacket.LEVEL_CHUNKS_LOAD_START) {
                loadStartCount++;
            } else if (packet instanceof ClientboundSetChunkCacheCenterPacket) {
                chunkCenterCount++;
            } else if (packet instanceof ClientboundLevelChunkWithLightPacket chunkPkt) {
                receivedChunks.add(new ChunkPos(chunkPkt.x(), chunkPkt.z()));
            } else if (packet instanceof ClientboundPlayerPositionPacket posPkt) {
                lastTeleportId = posPkt.id();
            } else if (packet instanceof ClientboundChunkBatchFinishedPacket) {
                sawBatchFinish = true;
            } else if (packet instanceof ClientboundBossEventPacket) {
                bossBarPackets++;
            } else if (packet instanceof ClientboundSetEntityMotionPacket) {
                motionPackets++;
            } else if (packet instanceof net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket) {
                blockDestructionPackets++;
            }
            encodeSingle(packet);
            if (listener != null) {
                try {
                    super.send(packet, listener, flush);
                } catch (Throwable ignored) {}
            }
        }

        @Override
        public boolean isMemoryConnection() {
            return true;
        }
    }

    private enum Stage {
        IDLE,
        CONNECT_HUB,
        HUB_LAUNCH_PAD_RIDE,
        HUB_RETURN_PAD_RIDE,
        HUB_ELYTRA_PAD_RIDE,
        ARBALIST_JOIN,
        ARBALIST_TREASURE_WAIT,
        MAKERS_WARS_JOIN,
        PILLARS_JOIN,
        PILLARS_SOLO_START,
        PILLARS_BRIDGE_EGG,
        SKYWARS_JOIN,
        SKYWARS_SOLO_ACTIVE,
        BEDWARS_JOIN,
        FFA_JOIN,
        THE_PIT_JOIN,
        ADV_HUNTERS_JOIN,
        MANHUNT_JOIN,
        MANHUNT_MATCH2,
        TNT_FALL_JOIN,
        ROUNDS_JOIN,
        KIT_EVOLUTION_JOIN,
        GUN_GAME_JOIN,
        SWING_JOIN,
        TESTING_GROUNDS_JOIN,
        SURVIVAL_JOIN,
        RETURN_HUB,
        DONE
    }

    private Stage stage = Stage.IDLE;
    private int stageTicks = 0;
    private int failedChecks = 0;
    private ServerPlayer simPlayer;
    private CapturingConnection conn;
    private EmbeddedChannel channel;
    private HubBuilder.LaunchPad testLaunchPad = null;
    private HubBuilder.ElytraLaunchPad testElytraPad = null;
    private boolean sawLaunchActive = false;
    private double launchPeakY = 0.0;
    private long manhuntSeed1 = 0L;

    public boolean isRunning() {
        return stage != Stage.IDLE && stage != Stage.DONE;
    }

    public int getFailedChecks() {
        return failedChecks;
    }

    public void start(MinecraftServer server) {
        try {
            this.conn = new CapturingConnection();
            this.conn.clientboundProtocol = GameProtocols.CLIENTBOUND_TEMPLATE.bind(
                    RegistryFriendlyByteBuf.decorator(server.registryAccess()));
            this.channel = new EmbeddedChannel();
            Connection.configureInMemoryPipeline(channel.pipeline(), PacketFlow.SERVERBOUND);
            conn.configurePacketHandler(channel.pipeline());
            channel.pipeline().fireChannelActive();
            conn.setupOutboundProtocol(this.conn.clientboundProtocol);

            GameProfile profile = new GameProfile(
                    UUID.nameUUIDFromBytes("OfflinePlayer:FinlandiaSimBot".getBytes()),
                    "FinlandiaSimBot"
            );
            ClientInformation info = ClientInformation.createDefault();
            this.simPlayer = new ServerPlayer(server, server.overworld(), profile, info);
            // Simulate a legacy save corrupted by Ultimate Spleef's block_break_speed = 999999!
            var bbsAttr = this.simPlayer.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
            if (bbsAttr != null) {
                bbsAttr.setBaseValue(999999.0);
            }
            // Also force a thunderstorm right before connect to verify no-weather auto-clearing!
            server.setWeatherParameters(0, 6000, true, true);
            CommonListenerCookie cookie = new CommonListenerCookie(profile, 0, info, false);
            // placeNewPlayer triggers Fabric's ServerPlayConnectionEvents.JOIN -> scheduleNextTick(onPlayerConnect)
            server.getPlayerList().placeNewPlayer(conn, simPlayer, cookie);

            this.stage = Stage.CONNECT_HUB;
            this.stageTicks = 0;
            FinlandiaMod.LOGGER.info("[VERIFY-SIM] Connected simulated ServerPlayer '{}' for full 9-game (Arbalist + Makers Wars II + Pillars + SkyWars + Bed Wars + FFA + The Pit + Advancement Hunters + Manhunt) + Hub + Survival audit.",
                    simPlayer.getPlainTextName());
        } catch (Throwable t) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Could not spawn simulated ServerPlayer: {}",
                    t.getMessage(), t);
            failedChecks++;
            stage = Stage.DONE;
        }
    }

    private void acknowledgeClientPackets() {
        if (simPlayer == null || simPlayer.connection == null) return;
        if (conn.lastTeleportId >= 0) {
            int tid = conn.lastTeleportId;
            conn.lastTeleportId = -1;
            simPlayer.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(
                    tid, simPlayer.getX(), simPlayer.getY(), simPlayer.getZ(), simPlayer.getYRot(), simPlayer.getXRot()));
        }
        if (conn.sawBatchFinish) {
            conn.sawBatchFinish = false;
            simPlayer.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(20.0f));
        }
        if (conn.loadStartCount > 0) {
            simPlayer.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        }
    }

    private static ChunkPos chunkOf(BlockPos p) {
        return new ChunkPos(p.getX() >> 4, p.getZ() >> 4);
    }

    private void checkChunkDelivery(String label, ServerLevel expectedLevel, ChunkPos spawnChunk) {
        boolean inDim = simPlayer.level() == expectedLevel;
        boolean gotRespawn = conn.respawnCount == 1;
        boolean gotLoadStart = conn.loadStartCount == 1;
        boolean gotSpawnChunk = conn.receivedChunks.contains(spawnChunk);
        FinlandiaMod.LOGGER.info(
                "[VERIFY-SIM] {} => dim={}, pos=({},{},{}), removed={}, respawns={}, loadStarts={}, chunkCenters={}, chunksSent={}, spawnChunk{}={}, encodeErrs={}",
                label,
                simPlayer.level().dimension().identifier(),
                String.format("%.1f", simPlayer.getX()),
                String.format("%.1f", simPlayer.getY()),
                String.format("%.1f", simPlayer.getZ()),
                simPlayer.isRemoved(),
                conn.respawnCount,
                conn.loadStartCount,
                conn.chunkCenterCount,
                conn.receivedChunks.size(),
                spawnChunk,
                gotSpawnChunk,
                conn.encodeErrors
        );
        if (simPlayer.isRemoved()) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] {} player became isRemoved()!", label);
            failedChecks++;
        }
        if (!inDim) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] {} wrong dimension! Got {}",
                    label, simPlayer.level().dimension().identifier());
            failedChecks++;
        }
        if (!gotRespawn || !gotLoadStart) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] {} expected exactly 1 respawn & 1 loadStart, got respawns={}, loadStarts={}!",
                    label, conn.respawnCount, conn.loadStartCount);
            failedChecks++;
        }
        if (!gotSpawnChunk) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] {} spawn chunk {} was NOT sent to client within {} ticks!",
                    label, spawnChunk, stageTicks);
            failedChecks++;
        }
        if (conn.encodeErrors > 0) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] {} had {} packet encode errors!",
                    label, conn.encodeErrors);
            failedChecks++;
        }
    }

    private void transition(Stage next) {
        this.stage = next;
        this.stageTicks = 0;
    }

    private void clickMenuSlot(MinecraftServer server, String label, int slot) {
        conn.resetCounters();
        FinlandiaArcadeManager arcade = FinlandiaMod.getArcadeManager();
        long t0 = System.currentTimeMillis();
        GameSelectorMenu.open(simPlayer, arcade);
        if (simPlayer.containerMenu instanceof GameSelectorMenu gsm) {
            gsm.clicked(slot, 0, ContainerInput.PICKUP, simPlayer);
        }
        long dt = System.currentTimeMillis() - t0;
        FinlandiaMod.LOGGER.info("[VERIFY-SIM] Clicked GameSelectorMenu slot {} for '{}' in {}ms", slot, label, dt);
    }

    public void tick(MinecraftServer server) {
        if (!isRunning()) return;
        stageTicks++;
        acknowledgeClientPackets();

        switch (stage) {
            case CONNECT_HUB -> {
                ServerLevel vl = FinlandiaWorlds.getVoidLevel(server);
                ChunkPos hubChunk = chunkOf(FinlandiaWorlds.HUB_CENTER);
                if (stageTicks >= 12 && (conn.receivedChunks.contains(hubChunk) || stageTicks >= 40)) {
                    boolean hasSpeed = simPlayer.hasEffect(MobEffects.SPEED)
                            && simPlayer.getEffect(MobEffects.SPEED).getAmplifier() >= 1;
                    boolean hasJump = simPlayer.hasEffect(MobEffects.JUMP_BOOST)
                            && simPlayer.getEffect(MobEffects.JUMP_BOOST).getAmplifier() >= 1;
                    // Verify poisoned Spleef block_break_speed=999999 was automatically cured to 1.0!
                    double bbs = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
                    boolean bbsCured = Math.abs(bbs - 1.0) < 0.01;
                    // Verify forced thunderstorm was automatically cleared & rain/thunder are false everywhere!
                    boolean clearWeather = !vl.isRaining() && !vl.isThundering()
                            && !server.overworld().isRaining() && !server.overworld().isThundering();
                    // Verify ALL 11 games are registered in the active roster!
                    var arcadeMgr = FinlandiaMod.getArcadeManager();
                    boolean arbalistRegistered = arcadeMgr.getGame("arbalist").isPresent();
                    boolean ffaRegistered = arcadeMgr.getGame("ffa").isPresent();
                    boolean pitRegistered = arcadeMgr.getGame("pit").isPresent();
                    boolean advHuntRegistered = arcadeMgr.getGame("advancementhunters").isPresent();
                    boolean manhuntRegistered = arcadeMgr.getGame("manhunt").isPresent();
                    boolean tntFallRegistered = arcadeMgr.getGame("tntfall").isPresent();
                    boolean roundsRegistered = arcadeMgr.getGame("rounds").isPresent();
                    boolean kitEvoRegistered = arcadeMgr.getGame("kitevolution").isPresent();
                    boolean gunGameRegistered = arcadeMgr.getGame("gungame").isPresent();
                    boolean swingRegistered = arcadeMgr.getGame("swing").isPresent();
                    boolean testingRegistered = arcadeMgr.getGame("testing").isPresent();
                    boolean fifteenGamesOk = arcadeMgr.getGames().size() == 15;
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] HUB => dim={}, pos=({},{},{}), chunksSent={}, hubChunk={}, speedII={}, jumpBoostII={}, instabreakCured(bbs={})={}, clearWeather={}, arbalistLive={}, ffaLive={}, pitLive={}, advHuntLive={}, manhuntLive={}, tntFallLive={}, roundsLive={}, kitEvoLive={}, gunGameLive={}, swingLive={}, testingLive={}, totalGames={}, encodeErrs={}",
                            simPlayer.level().dimension().identifier(),
                            String.format("%.1f", simPlayer.getX()),
                            String.format("%.1f", simPlayer.getY()),
                            String.format("%.1f", simPlayer.getZ()),
                            conn.receivedChunks.size(),
                            conn.receivedChunks.contains(hubChunk),
                            hasSpeed,
                            hasJump,
                            String.format("%.2f", bbs),
                            bbsCured,
                            clearWeather,
                            arbalistRegistered,
                            ffaRegistered,
                            pitRegistered,
                            advHuntRegistered,
                            manhuntRegistered,
                            tntFallRegistered,
                            roundsRegistered,
                            kitEvoRegistered,
                            gunGameRegistered,
                            swingRegistered,
                            testingRegistered,
                            arcadeMgr.getGames().size(),
                            conn.encodeErrors);
                    if (simPlayer.level() != vl || !hasSpeed || !hasJump || !bbsCured || !clearWeather
                            || !arbalistRegistered || !ffaRegistered || !pitRegistered
                            || !advHuntRegistered || !manhuntRegistered || !tntFallRegistered
                            || !roundsRegistered || !kitEvoRegistered || !gunGameRegistered
                            || !swingRegistered || !testingRegistered || !fifteenGamesOk
                            || !conn.receivedChunks.contains(hubChunk) || conn.encodeErrors > 0) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub check failed!");
                        failedChecks++;
                    }
                    testLaunchPad = HubBuilder.getLaunchPads().stream()
                            .filter(p -> "arbalist_out".equals(p.id()))
                            .findFirst()
                            .orElse(null);
                    sawLaunchActive = false;
                    launchPeakY = 0.0;
                    transition(Stage.HUB_LAUNCH_PAD_RIDE);
                }
            }
            case HUB_LAUNCH_PAD_RIDE -> {
                FinlandiaArcadeManager arcade = FinlandiaMod.getArcadeManager();
                if (testLaunchPad == null) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Missing arbalist_out Slime Launch Pad!");
                    failedChecks++;
                    clickMenuSlot(server, "arbalist", 29);
                    transition(Stage.ARBALIST_JOIN);
                } else {
                    // Wait 24 ticks so sendToHub's 30-tick post-join launch cooldown has cleanly expired, then step onto pad!
                    if (stageTicks == 24) {
                        BlockPos pc = testLaunchPad.padCenter();
                        simPlayer.setPos(pc.getX() + 0.5, pc.getY() + 1.0, pc.getZ() + 0.5);
                    }
                    if (arcade.isLaunching(simPlayer.getUUID())) {
                        sawLaunchActive = true;
                        launchPeakY = Math.max(launchPeakY, simPlayer.getY());
                    } else if (sawLaunchActive || stageTicks >= 95) {
                        double distToDest = simPlayer.position().distanceTo(testLaunchPad.destPos());
                        boolean arrivedOk = sawLaunchActive
                                && launchPeakY >= testLaunchPad.apexY() - 2.5
                                && distToDest <= 2.5
                                && !simPlayer.isNoGravity()
                                && simPlayer.getHealth() >= simPlayer.getMaxHealth() - 0.1f;
                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] HUB LAUNCH PAD LIVE => pad={}, launched={}, peakY={} (apex={}), distToDest={}, noGravity={}, hp={}, ok={}",
                                testLaunchPad.id(), sawLaunchActive,
                                String.format(java.util.Locale.ROOT, "%.1f", launchPeakY),
                                String.format(java.util.Locale.ROOT, "%.1f", testLaunchPad.apexY()),
                                String.format(java.util.Locale.ROOT, "%.2f", distToDest),
                                simPlayer.isNoGravity(),
                                String.format(java.util.Locale.ROOT, "%.1f", simPlayer.getHealth()),
                                arrivedOk);
                        if (!arrivedOk) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Slime Launch Pad ride check failed!");
                            failedChecks++;
                        }
                        testLaunchPad = HubBuilder.getLaunchPads().stream()
                                .filter(p -> "arbalist_ret".equals(p.id()))
                                .findFirst()
                                .orElse(null);
                        sawLaunchActive = false;
                        launchPeakY = 0.0;
                        transition(Stage.HUB_RETURN_PAD_RIDE);
                    }
                }
            }
            case HUB_RETURN_PAD_RIDE -> {
                FinlandiaArcadeManager arcade = FinlandiaMod.getArcadeManager();
                if (testLaunchPad == null) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Missing arbalist_ret Return Slime Launch Pad!");
                    failedChecks++;
                    testElytraPad = HubBuilder.getElytraLaunchPad();
                    sawLaunchActive = false;
                    launchPeakY = 0.0;
                    transition(Stage.HUB_ELYTRA_PAD_RIDE);
                } else {
                    if (stageTicks == 34) {
                        BlockPos pc = testLaunchPad.padCenter();
                        simPlayer.setPos(pc.getX() + 0.5, pc.getY() + 1.0, pc.getZ() + 0.5);
                    }
                    if (arcade.isLaunching(simPlayer.getUUID())) {
                        sawLaunchActive = true;
                        launchPeakY = Math.max(launchPeakY, simPlayer.getY());
                    } else if (sawLaunchActive || stageTicks >= 110) {
                        double distToDest = simPlayer.position().distanceTo(testLaunchPad.destPos());
                        boolean arrivedOk = sawLaunchActive
                                && launchPeakY >= testLaunchPad.apexY() - 2.5
                                && distToDest <= 2.5
                                && !simPlayer.isNoGravity()
                                && simPlayer.getHealth() >= simPlayer.getMaxHealth() - 0.1f;
                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] OUTER ISLAND RETURN PAD LIVE => pad={}, launched={}, peakY={} (apex={}), distToDest={}, hp={}, ok={}",
                                testLaunchPad.id(), sawLaunchActive,
                                String.format(java.util.Locale.ROOT, "%.1f", launchPeakY),
                                String.format(java.util.Locale.ROOT, "%.1f", testLaunchPad.apexY()),
                                String.format(java.util.Locale.ROOT, "%.2f", distToDest),
                                String.format(java.util.Locale.ROOT, "%.1f", simPlayer.getHealth()),
                                arrivedOk);
                        if (!arrivedOk) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Outer Island Return Slime Launch Pad check failed!");
                            failedChecks++;
                        }
                        testElytraPad = HubBuilder.getElytraLaunchPad();
                        sawLaunchActive = false;
                        launchPeakY = 0.0;
                        transition(Stage.HUB_ELYTRA_PAD_RIDE);
                    }
                }
            }
            case HUB_ELYTRA_PAD_RIDE -> {
                FinlandiaArcadeManager arcade = FinlandiaMod.getArcadeManager();
                if (testElytraPad == null) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Missing South Overlook Elytra Launch Pad!");
                    failedChecks++;
                    clickMenuSlot(server, "arbalist", 29);
                    transition(Stage.ARBALIST_JOIN);
                } else {
                    // Wait 34 ticks so the 30-tick post-Slime-Pad cooldown has cleanly expired, then step onto Elytra pad!
                    if (stageTicks == 34) {
                        BlockPos ep = testElytraPad.padCenter();
                        simPlayer.setPos(ep.getX() + 0.5, ep.getY() + 1.0, ep.getZ() + 0.5);
                    }
                    if (arcade.isLaunching(simPlayer.getUUID())) {
                        sawLaunchActive = true;
                        launchPeakY = Math.max(launchPeakY, simPlayer.getY());
                    } else if (sawLaunchActive || stageTicks >= 110) {
                        launchPeakY = Math.max(launchPeakY, simPlayer.getY());
                        ItemStack chest = simPlayer.getItemBySlot(EquipmentSlot.CHEST);
                        ItemStack slot0 = simPlayer.getInventory().getItem(0);
                        boolean hasHubElytra = io.github.landrcy.finlandia.hub.HubItems.ID_HUB_ELYTRA
                                .equals(io.github.landrcy.finlandia.hub.HubItems.getItemId(chest));
                        boolean hasHubRockets = io.github.landrcy.finlandia.hub.HubItems.ID_HUB_ROCKET
                                .equals(io.github.landrcy.finlandia.hub.HubItems.getItemId(slot0));
                        boolean gliding = simPlayer.isFallFlying();
                        boolean elytraOk = sawLaunchActive
                                && launchPeakY >= testElytraPad.peakY() - 2.5
                                && hasHubElytra
                                && hasHubRockets
                                && gliding
                                && !simPlayer.isNoGravity()
                                && simPlayer.getHealth() >= simPlayer.getMaxHealth() - 0.1f;
                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] HUB ELYTRA LAUNCH PAD LIVE => launched={}, peakY={} (target={}), hasElytra={}, hasRockets={}, gliding={}, noGravity={}, hp={}, ok={}",
                                sawLaunchActive,
                                String.format(java.util.Locale.ROOT, "%.1f", launchPeakY),
                                String.format(java.util.Locale.ROOT, "%.1f", testElytraPad.peakY()),
                                hasHubElytra,
                                hasHubRockets,
                                gliding,
                                simPlayer.isNoGravity(),
                                String.format(java.util.Locale.ROOT, "%.1f", simPlayer.getHealth()),
                                elytraOk);
                        if (!elytraOk) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub South Overlook Elytra Launch Pad check failed!");
                            failedChecks++;
                        }
                        clickMenuSlot(server, "arbalist", 29);
                        transition(Stage.ARBALIST_JOIN);
                    }
                }
            }
            case ARBALIST_JOIN -> {
                ServerLevel arb = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.ARBALIST.spawnPos()));
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Dungeon of the Arbalist", arb, sp);
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Arbalist!");
                        failedChecks++;
                    }
                    if (simPlayer.isFallFlying()
                            || io.github.landrcy.finlandia.hub.HubItems.ID_HUB_ELYTRA.equals(
                                    io.github.landrcy.finlandia.hub.HubItems.getItemId(simPlayer.getItemBySlot(EquipmentSlot.CHEST)))) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Elytra leaked into Arbalist!");
                        failedChecks++;
                    }
                    if (arb.isRaining() || arb.isThundering()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Weather active in Arbalist!");
                        failedChecks++;
                    }
                    runArbalistMechanicsAudit(server, arb);
                    runArbalistTreasureTestStart(server, arb);
                    transition(Stage.ARBALIST_TREASURE_WAIT);
                }
            }
            case ARBALIST_TREASURE_WAIT -> {
                ServerLevel arb = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
                if (stageTicks >= 5) {
                    verifyArbalistTreasureResult(server, arb);
                    // Intentionally set $game state = 1 right before leaving so we verify RealMapGame#leaveInternal
                    // automatically runs game:end when the last player exits mid-run!
                    var sb = server.getScoreboard();
                    Objective stateObj = sb.getObjective("state");
                    if (stateObj != null) {
                        sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).set(1);
                    }
                    clickMenuSlot(server, "makerswars", 12);
                    transition(Stage.MAKERS_WARS_JOIN);
                }
            }
            case MAKERS_WARS_JOIN -> {
                ServerLevel mw = server.getLevel(FinlandiaWorlds.MAKERS_WARS_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.MAKERS_WARS.spawnPos()));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Makers Wars II", mw, sp);
                    // Verify zero cross-game leakage from Arbalist (attack_speed=4.0, knockback_resistance=0.0, $game=0, no below_name)!
                    double atkSpd = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
                    double kbRes = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                    var sb = server.getScoreboard();
                    Objective stateObj = sb.getObjective("state");
                    int arbGameState = stateObj != null
                            ? sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).get()
                            : -1;
                    boolean noBelowName = sb.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.BELOW_NAME) == null;
                    boolean cleanTransition = Math.abs(atkSpd - 4.0) < 0.05 && Math.abs(kbRes) < 0.01
                            && arbGameState == 0 && noBelowName;
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Post-Arbalist isolation => atkSpd={}, kbRes={}, arbStateReset={}, noBelowNameLeak={}, ok={}",
                            String.format(java.util.Locale.ROOT, "%.2f", atkSpd),
                            String.format(java.util.Locale.ROOT, "%.2f", kbRes),
                            arbGameState == 0, noBelowName, cleanTransition);
                    if (!cleanTransition) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Arbalist leaked attributes/state/below_name into Makers Wars II!");
                        failedChecks++;
                    }
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Makers Wars II!");
                        failedChecks++;
                    }
                    if (mw.isRaining() || mw.isThundering()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Weather active in Makers Wars II!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "pillars", 14);
                    transition(Stage.PILLARS_JOIN);
                }
            }
            case PILLARS_JOIN -> {
                ServerLevel pof = server.getLevel(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(PillarsArenaBuilder.LOBBY_SPAWN));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Pillars of Fortune", pof, sp);
                    if (server.getWorldData().getDifficulty() == Difficulty.PEACEFUL) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars of Fortune switched global difficulty to PEACEFUL!");
                        failedChecks++;
                    }
                    // Verify all 8 Bedrock pillars exist (Y=55..95) + BossBar received + full-game item pool
                    int bedrockPillarsOk = 0;
                    for (int[] c : PillarsArenaBuilder.PILLAR_COORDS) {
                        if (pof.getBlockState(new BlockPos(c[0], PillarsArenaBuilder.PILLAR_TOP_Y, c[1])).is(Blocks.BEDROCK)
                                && pof.getBlockState(new BlockPos(c[0], PillarsArenaBuilder.PILLAR_BOTTOM_Y, c[1])).is(Blocks.BEDROCK)) {
                            bedrockPillarsOk++;
                        }
                    }
                    int normalItems = PillarsLootPool.getNormalItemCount();
                    int customItems = PillarsLootPool.getCustomItemCount();
                    boolean customPoolOk = customItems == 39
                            && PillarsLootPool.getCustomTotalWeight() == 39 * 3
                            && PillarsLootPool.getCustomItems().stream().allMatch(e -> !e.factory().apply(server.registryAccess()).isEmpty());
                    boolean bossBarSent = conn.bossBarPackets > 0;
                    boolean readyOk = FinlandiaMod.getArcadeManager().toggleReady(simPlayer, server);
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Pillars lobby: bedrockPillars={}/8, bossBarPackets={}, poolNormalItems={}, customItems3x={}({}), soloReady={}",
                            bedrockPillarsOk, conn.bossBarPackets, normalItems, customItems, customPoolOk, readyOk);
                    if (bedrockPillarsOk != 8 || !bossBarSent || normalItems < 1000 || !customPoolOk || !readyOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars lobby checks failed! pillars={}, bossBar={}, items={}, custom={}, ready={}",
                                bedrockPillarsOk, bossBarSent, normalItems, customPoolOk, readyOk);
                        failedChecks++;
                    }
                    transition(Stage.PILLARS_SOLO_START);
                }
            }
            case PILLARS_SOLO_START -> {
                ServerLevel pof = server.getLevel(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
                PillarsOfFortuneGame pillars = FinlandiaMod.getArcadeManager().getPillarsGame();
                if (pillars.getState() == PillarsOfFortuneGame.State.ACTIVE && stageTicks >= 5) {
                    boolean solo = pillars.isSoloMode();
                    int drops = pillars.getItemsDistributed();
                    int nextTicks = pillars.getTicksUntilNextItem();
                    int invItems = 0;
                    for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                        if (!simPlayer.getInventory().getItem(i).isEmpty()) invItems++;
                    }
                    // Test Fireball selective block destruction + damage to everyone + synced knockback!
                    BlockPos base = BlockPos.containing(simPlayer.position());
                    BlockPos woolPos = base.offset(1, 0, 0);
                    BlockPos plankPos = base.offset(1, 1, 0);
                    BlockPos cobblePos = base.offset(-1, 0, 0);
                    BlockPos endStonePos = base.offset(0, 0, 1);
                    BlockPos terraPos = base.offset(0, 0, -1);
                    BlockPos pillarTop = new BlockPos(base.getX(), PillarsArenaBuilder.PILLAR_TOP_Y, base.getZ());

                    pof.setBlock(woolPos, Blocks.WOOL.red().defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(plankPos, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(cobblePos, Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(endStonePos, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(terraPos, Blocks.TERRACOTTA.defaultBlockState(), Block.UPDATE_ALL);

                    float hpBefore = simPlayer.getHealth();
                    int motionBefore = conn.motionPackets;
                    pillars.detonatePillarsFireball(pof, Vec3.atCenterOf(woolPos), simPlayer);

                    boolean woolBroken = pof.getBlockState(woolPos).isAir();
                    boolean plankBroken = pof.getBlockState(plankPos).isAir();
                    boolean cobbleSafe = pof.getBlockState(cobblePos).is(Blocks.COBBLESTONE);
                    boolean endStoneSafe = pof.getBlockState(endStonePos).is(Blocks.END_STONE);
                    boolean terraSafe = pof.getBlockState(terraPos).is(Blocks.TERRACOTTA);
                    boolean bedrockSafe = pof.getBlockState(pillarTop).is(Blocks.BEDROCK);
                    boolean damagedSelf = simPlayer.getHealth() < hpBefore;
                    double kbMag = simPlayer.getDeltaMovement().length();
                    boolean kbSynced = conn.motionPackets > motionBefore && kbMag > 0.6;

                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Pillars Solo+Fireball => solo={}, drops={}, nextItemTicks={}, invItems={}, woolBroken={}, plankBroken={}, hardSafe=({}/{}/{}/{}), selfDmg={}, kbMag={}, motionPkts=+{}",
                            solo, drops, nextTicks, invItems, woolBroken, plankBroken,
                            cobbleSafe, endStoneSafe, terraSafe, bedrockSafe, damagedSelf,
                            String.format("%.2f", kbMag), (conn.motionPackets - motionBefore));

                    if (!solo || drops < 1 || nextTicks < 1 || nextTicks > 120 || invItems < 1
                            || !woolBroken || !plankBroken || !cobbleSafe || !endStoneSafe || !terraSafe || !bedrockSafe
                            || !damagedSelf || !kbSynced) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars Solo / Fireball test failed!");
                        failedChecks++;
                    }

                    // Clean test blocks & launch a Bridge Egg horizontally toward center!
                    pof.setBlock(cobblePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(endStonePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    pof.setBlock(terraPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    simPlayer.setHealth(simPlayer.getMaxHealth());
                    simPlayer.setDeltaMovement(Vec3.ZERO);
                    Vec3 p0 = PillarsArenaBuilder.getPillarSpawnPos(0);
                    simPlayer.teleportTo(pof, p0.x, p0.y, p0.z, Set.of(), 90.0f, 0.0f, true);
                    simPlayer.setYRot(90.0f);
                    simPlayer.setXRot(0.0f);
                    simPlayer.getInventory().setItem(0, PillarsLootPool.createBridgeEggItem());
                    simPlayer.getInventory().setSelectedSlot(0);
                    pillars.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                    transition(Stage.PILLARS_BRIDGE_EGG);
                } else if (stageTicks > 220) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars Solo Mode failed to enter ACTIVE state (state={})!",
                            pillars.getState());
                    failedChecks++;
                    clickMenuSlot(server, "skywars", 16);
                    transition(Stage.SKYWARS_JOIN);
                }
            }
            case PILLARS_BRIDGE_EGG -> {
                ServerLevel pof = server.getLevel(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
                PillarsOfFortuneGame pillars = FinlandiaMod.getArcadeManager().getPillarsGame();
                if (stageTicks >= 16) {
                    int woolBuilt = 0;
                    int minX = Integer.MAX_VALUE;
                    int maxX = Integer.MIN_VALUE;
                    java.util.Set<Integer> xsWithWool = new java.util.HashSet<>();
                    for (int x = -15; x <= 14; x++) {
                        for (int y = 85; y <= 98; y++) {
                            for (int z = -4; z <= 4; z++) {
                                if (Blocks.WOOL.asList().contains(pof.getBlockState(new BlockPos(x, y, z)).getBlock())) {
                                    woolBuilt++;
                                    xsWithWool.add(x);
                                    if (x < minX) minX = x;
                                    if (x > maxX) maxX = x;
                                }
                            }
                        }
                    }
                    int gaps = 0;
                    if (minX <= maxX) {
                        for (int x = minX; x <= maxX; x++) {
                            if (!xsWithWool.contains(x)) {
                                gaps++;
                            }
                        }
                    }
                    var flight = pillars.getBridgeEggs().getLastFlight();
                    boolean everyTickPlaced = flight != null
                            && flight.getTicksLived() >= 15
                            && flight.getTicksWithPlacement() == flight.getTicksLived();
                    boolean stillActiveSolo = pillars.getState() == PillarsOfFortuneGame.State.ACTIVE && pillars.isSoloMode();
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Pillars Bridge Egg => woolBlocksBuilt={}, ticks={}/{}, gaps={}, stillActiveSolo={}",
                            woolBuilt,
                            flight != null ? flight.getTicksWithPlacement() : 0,
                            flight != null ? flight.getTicksLived() : 0,
                            gaps,
                            stillActiveSolo);
                    if (woolBuilt < 30 || !everyTickPlaced || gaps != 0 || !stillActiveSolo) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars Bridge Egg failed! woolBuilt={}, everyTickPlaced={}, gaps={}, stillActiveSolo={}",
                                woolBuilt, everyTickPlaced, gaps, stillActiveSolo);
                        failedChecks++;
                    }
                    clickMenuSlot(server, "skywars", 16);
                    transition(Stage.SKYWARS_JOIN);
                }
            }
            case SKYWARS_JOIN -> {
                ServerLevel sw = server.getLevel(FinlandiaWorlds.SKYWARS_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(SkyWarsArenaBuilder.LOBBY_SPAWN));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("SkyWars", sw, sp);
                    var arcadeMgr = FinlandiaMod.getArcadeManager();
                    var skyWarsGame = arcadeMgr.getSkyWarsGame();
                    boolean all8SkyMapsOk = true;
                    BlockPos megaOuterIslandBlock = null;
                    for (var swSize : List.of(
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.MINI_CLOCKWORK,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.SMALL,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.SMALL_AQUEDUCT,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.MEDIUM_CITADEL,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.LARGE,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.LARGE_JADE,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.MEGA_AETHERIUM,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.SHATTERED_EARTH,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.HEAVEN_HELL,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.SOLAR_SYSTEM,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.VERITY,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.ISHOWSPEED,
                            io.github.landrcy.finlandia.skywars.SkyWarsMapSize.MEDIUM)) {
                        skyWarsGame.changeMapSize(simPlayer, swSize, server);
                        int expectedSt = swSize.getExpectedStarterChestCount();
                        int expectedMd = swSize.getMidChestCount();
                        int expectedPads = (swSize == io.github.landrcy.finlandia.skywars.SkyWarsMapSize.SHATTERED_EARTH) ? 18 : 0;
                        int actualPads = SkyWarsArenaBuilder.getLaunchPads(swSize).size();
                        int stCount = 0;
                        for (var anchor : SkyWarsArenaBuilder.getStarterChestAnchors(swSize)) {
                            if (sw.getBlockState(anchor.pos()).is(Blocks.CHEST)) stCount++;
                        }
                        int mdCount = 0;
                        for (var anchor : SkyWarsArenaBuilder.getMainChestAnchors(swSize)) {
                            if (sw.getBlockState(anchor.pos()).is(Blocks.CHEST)) mdCount++;
                        }
                        int solidIslands = 0;
                        for (int idx = 0; idx < swSize.getMaxPlayers(); idx++) {
                            Vec3 spPos = SkyWarsArenaBuilder.getStarterSpawnPos(swSize, idx);
                            int floorY = SkyWarsArenaBuilder.getStarterFloorY(swSize, idx);
                            BlockPos floorPos = new BlockPos((int) Math.floor(spPos.x), floorY, (int) Math.floor(spPos.z));
                            if (!sw.getBlockState(floorPos).isAir()) {
                                solidIslands++;
                            }
                            if (swSize == io.github.landrcy.finlandia.skywars.SkyWarsMapSize.MEGA_AETHERIUM && idx == 0) {
                                megaOuterIslandBlock = floorPos;
                            }
                        }
                        if (stCount != expectedSt || mdCount != expectedMd || solidIslands != swSize.getMaxPlayers()
                                || actualPads != expectedPads || skyWarsGame.getMapSize() != swSize) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SkyWars map '{}' ({}) failed: starter={}/{}, main={}/{}, solidIslands={}/{}, launchPads={}/{}!",
                                    swSize.getMapName(), swSize.getDisplayName(), stCount, expectedSt, mdCount, expectedMd, solidIslands, swSize.getMaxPlayers(), actualPads, expectedPads);
                            all8SkyMapsOk = false;
                        }
                    }
                    boolean megaWipeClean = megaOuterIslandBlock != null && sw.getBlockState(megaOuterIslandBlock).isAir();
                    if (!megaWipeClean) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Mega Aetherium outer island at {} was NOT wiped when switching back to Frostspire!", megaOuterIslandBlock);
                        all8SkyMapsOk = false;
                    }
                    int starterChestsPresent = 0;
                    for (var anchor : SkyWarsArenaBuilder.getStarterChestAnchors()) {
                        if (sw.getBlockState(anchor.pos()).is(Blocks.CHEST)) {
                            starterChestsPresent++;
                        }
                    }
                    int mainChestsPresent = 0;
                    for (var anchor : SkyWarsArenaBuilder.getMainChestAnchors()) {
                        if (sw.getBlockState(anchor.pos()).is(Blocks.CHEST)) {
                            mainChestsPresent++;
                        }
                    }
                    boolean bossBarSent = conn.bossBarPackets > 0;
                    // Regression test for v5.1.1: simulate right-clicking ★ Ready Up while aiming at the lobby floor,
                    // which fires UseBlockCallback IMMEDIATELY followed by UseItemCallback in the same tick!
                    simPlayer.getInventory().setSelectedSlot(0);
                    var floorHit = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(BlockPos.containing(simPlayer.position()).below()),
                            net.minecraft.core.Direction.UP,
                            BlockPos.containing(simPlayer.position()).below(),
                            false
                    );
                    arcadeMgr.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, floorHit);
                    arcadeMgr.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                    boolean stayedReadyAfterDoubleFire = skyWarsGame.getState() == SkyWarsGame.State.STARTING;
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] SkyWars lobby (ALL 8 maps Mini 4P -> Mega 16P ok={}, megaWipeClean={}): starterChests={}/24, mainChests={}/8, bossBarPackets={}, doubleFireStayedReady={}",
                            all8SkyMapsOk, megaWipeClean, starterChestsPresent, mainChestsPresent, conn.bossBarPackets, stayedReadyAfterDoubleFire);
                    if (!all8SkyMapsOk || starterChestsPresent != 24 || mainChestsPresent != 8 || !bossBarSent || !stayedReadyAfterDoubleFire) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SkyWars lobby checks failed (all8SkyMapsOk={}, megaWipeClean={}, doubleFireStayedReady={})!",
                                all8SkyMapsOk, megaWipeClean, stayedReadyAfterDoubleFire);
                        failedChecks++;
                    }
                    transition(Stage.SKYWARS_SOLO_ACTIVE);
                }
            }
            case SKYWARS_SOLO_ACTIVE -> {
                ServerLevel sw = server.getLevel(FinlandiaWorlds.SKYWARS_DIMENSION);
                SkyWarsGame skyWars = FinlandiaMod.getArcadeManager().getSkyWarsGame();
                if (skyWars.getState() == SkyWarsGame.State.ACTIVE && stageTicks >= 5) {
                    boolean solo = skyWars.isSoloMode();

                    // Verify v5.3.2 starter kit: Full Leather Armor + Stone Sword, Stone Pickaxe, Stone Shovel + 32 Stone Blocks (ZERO axes!)
                    boolean starterKitOk = simPlayer.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)
                            && simPlayer.getItemBySlot(EquipmentSlot.LEGS).is(Items.LEATHER_LEGGINGS)
                            && simPlayer.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS)
                            && simPlayer.getInventory().getItem(0).is(Items.STONE_SWORD)
                            && simPlayer.getInventory().getItem(1).is(Items.STONE_PICKAXE)
                            && simPlayer.getInventory().getItem(2).is(Items.STONE_SHOVEL)
                            && simPlayer.getInventory().getItem(3).is(Items.STONE)
                            && simPlayer.getInventory().getItem(3).getCount() == 32;
                    for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                        if (SkyWarsLootTable.isAxe(simPlayer.getInventory().getItem(i))) {
                            starterKitOk = false;
                        }
                    }

                    // Verify v5.2.1 Invisibility Hides Armor (players only — never non-player mobs!)
                    boolean invisVisibleBefore = !io.github.landrcy.finlandia.core.InvisibleArmorHelper.shouldHideArmor(simPlayer);
                    simPlayer.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 600, 0));
                    boolean invisHidesPlayerArmor = io.github.landrcy.finlandia.core.InvisibleArmorHelper.shouldHideArmor(simPlayer);
                    var rawEquipPkt = new net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket(
                            simPlayer.getId(),
                            List.of(
                                    com.mojang.datafixers.util.Pair.of(EquipmentSlot.HEAD, simPlayer.getItemBySlot(EquipmentSlot.HEAD).copy()),
                                    com.mojang.datafixers.util.Pair.of(EquipmentSlot.CHEST, simPlayer.getItemBySlot(EquipmentSlot.CHEST).copy()),
                                    com.mojang.datafixers.util.Pair.of(EquipmentSlot.LEGS, simPlayer.getItemBySlot(EquipmentSlot.LEGS).copy()),
                                    com.mojang.datafixers.util.Pair.of(EquipmentSlot.FEET, simPlayer.getItemBySlot(EquipmentSlot.FEET).copy()),
                                    com.mojang.datafixers.util.Pair.of(EquipmentSlot.MAINHAND, simPlayer.getItemBySlot(EquipmentSlot.MAINHAND).copy())
                            )
                    );
                    var maskedPkt = (net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket)
                            io.github.landrcy.finlandia.core.InvisibleArmorHelper.maskPairingPacket(simPlayer, rawEquipPkt);
                    boolean maskedAll4Armor = maskedPkt.getSlots().stream()
                            .filter(p -> io.github.landrcy.finlandia.core.InvisibleArmorHelper.isArmorSlot(p.getFirst()))
                            .allMatch(p -> p.getSecond().isEmpty());
                    boolean keptMainhand = maskedPkt.getSlots().stream()
                            .filter(p -> p.getFirst() == EquipmentSlot.MAINHAND)
                            .allMatch(p -> p.getSecond().is(Items.STONE_SWORD));
                    boolean realArmorStillWorn = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE);
                    var invisZombie = EntityTypes.ZOMBIE.create(sw, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    boolean nonPlayerMobUntouched = true;
                    if (invisZombie != null) {
                        invisZombie.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 600, 0));
                        nonPlayerMobUntouched = !io.github.landrcy.finlandia.core.InvisibleArmorHelper.shouldHideArmor(invisZombie);
                        invisZombie.discard();
                    }
                    simPlayer.removeEffect(MobEffects.INVISIBILITY);
                    boolean invisRestoresAfter = !io.github.landrcy.finlandia.core.InvisibleArmorHelper.shouldHideArmor(simPlayer)
                            && io.github.landrcy.finlandia.core.InvisibleArmorHelper.buildArmorSyncList(simPlayer, false)
                                    .stream().allMatch(p -> !p.getSecond().isEmpty());
                    boolean invisHidesArmorOk = invisVisibleBefore && invisHidesPlayerArmor && maskedAll4Armor
                            && keptMainhand && realArmorStillWorn && nonPlayerMobUntouched && invisRestoresAfter;

                    int populatedChests = 0;
                    int chestsWithBlocks = 0;
                    int plainVanillaTitles = 0;
                    int mainCommonViolations = 0;
                    int leakedLeatherArmor = 0;
                    int leakedAxes = 0;
                    var tiers = skyWars.getLockedChestTiers();
                    for (var anchor : SkyWarsArenaBuilder.getAllChestAnchors()) {
                        SkyWarsChestTier tier = tiers.get(anchor.pos());
                        if (anchor.isMainChest() && tier == SkyWarsChestTier.COMMON) {
                            mainCommonViolations++;
                        }
                        if (sw.getBlockEntity(anchor.pos()) instanceof ChestBlockEntity cbe) {
                            if (cbe.getCustomName() == null) {
                                plainVanillaTitles++;
                            }
                            boolean nonEmpty = false;
                            for (int i = 0; i < cbe.getContainerSize(); i++) {
                                ItemStack st = cbe.getItem(i);
                                if (!st.isEmpty()) {
                                    nonEmpty = true;
                                    if (SkyWarsLootTable.isLeatherArmor(st)) leakedLeatherArmor++;
                                    if (SkyWarsLootTable.isAxe(st)) leakedAxes++;
                                }
                            }
                            if (nonEmpty) populatedChests++;
                            if (SkyWarsLootTable.containsBuildingBlocks(cbe)) chestsWithBlocks++;
                        }
                    }
                    AABB holoBox = new AABB(-64, 50, -64, 64, 150, 64);
                    // Invisible tiers: ZERO holograms should exist before any chest is opened!
                    int holosBeforeOpen = sw.getEntities((net.minecraft.world.entity.Entity) null, holoBox,
                            e -> e.entityTags().contains(SkyWarsGame.CHEST_TIMER_HOLO_TAG)).size();

                    // Roll 60 live top-tier chests + all-tier samples to verify blocks, enchanted Netherite,
                    // Spears spawning, Mace, Fireworks, ZERO leather armor, ZERO axes, and ZERO rarity text!
                    int legSamples = 60;
                    int legWithBlocks = 0;
                    int legWithEnchantedNetherite = 0;
                    int legWithMace = 0;
                    int legWithFireworks = 0;
                    int spearsRolled = 0;
                    int leakedRarityNameItems = 0;
                    var rng = sw.getRandom();
                    for (SkyWarsChestTier t : SkyWarsChestTier.values()) {
                        for (int s = 0; s < 20; s++) {
                            for (ItemStack st : SkyWarsLootTable.generateLoot(t, rng, server.registryAccess())) {
                                if (SkyWarsLootTable.isSpear(st)) spearsRolled++;
                                if (SkyWarsLootTable.isLeatherArmor(st)) leakedLeatherArmor++;
                                if (SkyWarsLootTable.isAxe(st)) leakedAxes++;
                                String itemNameLower = st.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
                                if (itemNameLower.contains("legendary") || itemNameLower.contains("rarity")) {
                                    leakedRarityNameItems++;
                                }
                            }
                        }
                    }
                    for (int s = 0; s < legSamples; s++) {
                        List<ItemStack> legLoot = SkyWarsLootTable.generateLoot(
                                SkyWarsChestTier.LEGENDARY, rng, server.registryAccess());
                        boolean hasBlock = false;
                        boolean hasEnchNeth = false;
                        boolean hasMace = false;
                        boolean hasFireworks = false;
                        for (ItemStack st : legLoot) {
                            if (st.getItem() instanceof BlockItem) hasBlock = true;
                            if (SkyWarsLootTable.isSpear(st)) spearsRolled++;
                            if (SkyWarsLootTable.isLeatherArmor(st)) leakedLeatherArmor++;
                            if (SkyWarsLootTable.isAxe(st)) leakedAxes++;
                            if ((st.is(Items.NETHERITE_SWORD)
                                    || st.is(Items.NETHERITE_SPEAR)
                                    || st.is(Items.NETHERITE_HELMET) || st.is(Items.NETHERITE_CHESTPLATE)
                                    || st.is(Items.NETHERITE_LEGGINGS) || st.is(Items.NETHERITE_BOOTS))
                                    && !st.getEnchantments().isEmpty()) {
                                hasEnchNeth = true;
                            }
                            if (st.is(Items.MACE)) hasMace = true;
                            if (st.is(Items.FIREWORK_ROCKET) && st.has(DataComponents.FIREWORKS)) hasFireworks = true;
                            String itemNameLower = st.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
                            if (itemNameLower.contains("legendary") || itemNameLower.contains("rarity")) {
                                leakedRarityNameItems++;
                            }
                        }
                        if (hasBlock) legWithBlocks++;
                        if (hasEnchNeth) legWithEnchantedNetherite++;
                        if (hasMace) legWithMace++;
                        if (hasFireworks) legWithFireworks++;
                    }

                    // Test per-chest open-triggered timer: 1:00 -> restock (same locked tier!) -> 1:10 -> 1:20 -> 1:30 (no cap!)
                    BlockPos testChestPos = SkyWarsArenaBuilder.getStarterChestAnchors().get(0).pos();
                    SkyWarsChestTier lockedTierBefore = tiers.get(testChestPos);
                    var chestHit = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(testChestPos), net.minecraft.core.Direction.UP, testChestPos, false);

                    // 1st open -> 60s (1200 ticks) & exactly 1 floating timer hologram above that chest
                    simPlayer.setShiftKeyDown(false);
                    skyWars.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, chestHit);
                    int timer1Ticks = skyWars.getChestTimerTicksRemaining(testChestPos);
                    int holosAfterOpen1 = sw.getEntities((net.minecraft.world.entity.Entity) null, holoBox,
                            e -> e.entityTags().contains(SkyWarsGame.CHEST_TIMER_HOLO_TAG)).size();

                    // Break chest, fast-forward timer to 1 tick, tick once -> quiet respawn & restock (same locked tier!)
                    sw.setBlock(testChestPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    skyWars.fastForwardChestTimerForTest(testChestPos);
                    skyWars.tick(server);
                    boolean chestRespawned = sw.getBlockState(testChestPos).is(Blocks.CHEST)
                            && sw.getBlockEntity(testChestPos) instanceof ChestBlockEntity cbe
                            && cbe.getCustomName() == null
                            && SkyWarsLootTable.containsBuildingBlocks(cbe);
                    int holosAfterRestock1 = sw.getEntities((net.minecraft.world.entity.Entity) null, holoBox,
                            e -> e.entityTags().contains(SkyWarsGame.CHEST_TIMER_HOLO_TAG)).size();
                    boolean tierStayedLocked = skyWars.getLockedChestTiers().get(testChestPos) == lockedTierBefore;

                    // 2nd open -> 70s (1400 ticks), 3rd open -> 80s (1600 ticks), 4th open -> 90s (1800 ticks, no max!)
                    skyWars.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, chestHit);
                    int timer2Ticks = skyWars.getChestTimerTicksRemaining(testChestPos);
                    skyWars.fastForwardChestTimerForTest(testChestPos);
                    skyWars.tick(server);

                    skyWars.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, chestHit);
                    int timer3Ticks = skyWars.getChestTimerTicksRemaining(testChestPos);
                    skyWars.fastForwardChestTimerForTest(testChestPos);
                    skyWars.tick(server);

                    skyWars.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, chestHit);
                    int timer4Ticks = skyWars.getChestTimerTicksRemaining(testChestPos);
                    boolean dynamicTimersOk = timer1Ticks == 1200 && timer2Ticks == 1400
                            && timer3Ticks == 1600 && timer4Ticks == 1800
                            && skyWars.getChestRestockCount(testChestPos) == 3;

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] SkyWars LIVE => solo={}, starterKit(leather+stoneNoAxe)={}, invisHidesArmor(mobSafe={})={}, filled={}/32, blocks={}/32, plainTitles={}/32, mainCommon={}, leakedLeather={}, leakedAxes={}, holos(before={},afterOpen={},afterRestock={}), spears={}, leakedRarityNames={}, topTier(blocks={}/{}, enchNeth={}/{}, mace={}, fw={}), respawn={}, tierLocked={}, timers=({}/{}/{}/{}) ok={}",
                            solo, starterKitOk, nonPlayerMobUntouched, invisHidesArmorOk,
                            populatedChests, chestsWithBlocks, plainVanillaTitles, mainCommonViolations,
                            leakedLeatherArmor, leakedAxes,
                            holosBeforeOpen, holosAfterOpen1, holosAfterRestock1,
                            spearsRolled, leakedRarityNameItems,
                            legWithBlocks, legSamples, legWithEnchantedNetherite, legSamples, legWithMace, legWithFireworks,
                            chestRespawned, tierStayedLocked,
                            timer1Ticks / 20, timer2Ticks / 20, timer3Ticks / 20, timer4Ticks / 20, dynamicTimersOk);

                    if (!solo || !starterKitOk || !invisHidesArmorOk || populatedChests != 32 || chestsWithBlocks != 32
                            || plainVanillaTitles != 32 || mainCommonViolations != 0 || leakedLeatherArmor != 0
                            || leakedAxes != 0 || holosBeforeOpen != 0 || holosAfterOpen1 != 1
                            || holosAfterRestock1 != 0 || spearsRolled < 10 || leakedRarityNameItems != 0
                            || legWithBlocks != legSamples || legWithEnchantedNetherite != legSamples
                            || legWithMace < 1 || legWithFireworks < 1 || !chestRespawned
                            || !tierStayedLocked || !dynamicTimersOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SkyWars LIVE verification failed!");
                        failedChecks++;
                    }

                    clickMenuSlot(server, "bedwars", 10);
                    transition(Stage.BEDWARS_JOIN);
                } else if (stageTicks > 220) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SkyWars Solo Mode failed to enter ACTIVE state (state={})!",
                            skyWars.getState());
                    failedChecks++;
                    clickMenuSlot(server, "bedwars", 10);
                    transition(Stage.BEDWARS_JOIN);
                }
            }
            case BEDWARS_JOIN -> {
                ServerLevel vl = FinlandiaWorlds.getVoidLevel(server);
                BlockPos playerBlockPos = BlockPos.containing(simPlayer.position());
                ChunkPos sp = chunkOf(playerBlockPos);
                if (stageTicks >= 8 && ((conn.receivedChunks.contains(sp) && vl.isPositionEntityTicking(playerBlockPos)) || stageTicks >= 60)) {
                    checkChunkDelivery("Bed Wars", vl, sp);

                    // 1. Verify Permanent Daytime (ADVANCE_TIME == false & Overworld clock paused at sunny daytime!)
                    boolean advanceTimeOff = !Boolean.TRUE.equals(server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME));
                    var owClockHolder = server.registryAccess()
                            .lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                            .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
                    var owClockInst = server.clockManager().getInstance(owClockHolder);
                    long dayTick = Math.floorMod(owClockInst.totalTicks(), 24000L);
                    boolean permanentDayOk = advanceTimeOff && owClockInst.isPaused() && dayTick >= 1000L && dayTick <= 11000L;

                    // 2. Verify Bed Wars lobby, Ready toggle, & ★ Special Shop (ALL 22 custom items ONLY in Special, NOT Quick Buy!)
                    boolean nearBw = Math.abs(simPlayer.getX() - FinlandiaWorlds.BEDWARS_CENTER.getX()) < 150;
                    boolean toggled = FinlandiaMod.getArcadeManager().toggleReady(simPlayer, server);
                    var specialOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
                    var quickBuyOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY);
                    boolean specialOnlyOk = specialOffers.size() == 22
                            && specialOffers.stream().noneMatch(quickBuyOffers::contains);

                    boolean windChargeOk = BedWarsShopCatalog.WIND_CHARGE.amount() == 16
                            && BedWarsShopCatalog.WIND_CHARGE.cost() == 6
                            && BedWarsShopCatalog.WIND_CHARGE.currency() == BedWarsShopCatalog.Currency.GOLD
                            && specialOffers.contains(BedWarsShopCatalog.WIND_CHARGE);

                    ItemStack spear = BedWarsShopCatalog.createLungeSpear(simPlayer);
                    var enchReg = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    int lungeLvl = spear.getEnchantments().getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LUNGE));
                    int sharpLvl = spear.getEnchantments().getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
                    int maxDur = spear.getMaxDamage();
                    boolean spearOk = spear.is(Items.WOODEN_SPEAR) && maxDur == 3 && lungeLvl == 3 && sharpLvl == 3
                            && !spear.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.LUNGE_SPEAR.cost() == 10
                            && BedWarsShopCatalog.LUNGE_SPEAR.currency() == BedWarsShopCatalog.Currency.GOLD
                            && specialOffers.contains(BedWarsShopCatalog.LUNGE_SPEAR);

                    // Verify Fire Stick (renamed from Blaze Rod, Fire Aspect III, never says "Blaze Rod"!)
                    ItemStack fireStick = BedWarsShopCatalog.createFireBlazeRod(simPlayer);
                    int fireAspectLvl = fireStick.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT));
                    boolean fireStickOk = fireStick.is(Items.BLAZE_ROD)
                            && "Fire Stick".equals(fireStick.getHoverName().getString())
                            && "Fire Stick".equals(BedWarsShopCatalog.BLAZE_ROD.name())
                            && fireAspectLvl == 3
                            && specialOffers.contains(BedWarsShopCatalog.BLAZE_ROD);

                    // Verify 2 Banded Knockback Sticks (KB I = 40 Iron purple, KB II = 20 Gold yellow; KB III removed!)
                    ItemStack kb1 = BedWarsShopCatalog.createKnockbackStick(simPlayer, 1);
                    ItemStack kb2 = BedWarsShopCatalog.createKnockbackStick(simPlayer, 2);
                    var kbHolder = enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK);
                    var meleeOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.MELEE);
                    boolean kbSticksOk = kb1.getEnchantments().getLevel(kbHolder) == 1
                            && kb2.getEnchantments().getLevel(kbHolder) == 2
                            && Boolean.TRUE.equals(kb1.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))
                            && Boolean.TRUE.equals(kb2.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))
                            && FinlandiaMod.id("kb_stick_1").equals(kb1.get(DataComponents.ITEM_MODEL))
                            && FinlandiaMod.id("kb_stick_2").equals(kb2.get(DataComponents.ITEM_MODEL))
                            && BedWarsShopCatalog.KB_STICK.cost() == 40
                            && BedWarsShopCatalog.KB_STICK.currency() == BedWarsShopCatalog.Currency.IRON
                            && BedWarsShopCatalog.KB_STICK_2.cost() == 20
                            && BedWarsShopCatalog.KB_STICK_2.currency() == BedWarsShopCatalog.Currency.GOLD
                            && meleeOffers.stream().noneMatch(o -> "kb_stick_3".equals(o.id()))
                            && specialOffers.stream().noneMatch(o -> "kb_stick_3".equals(o.id()));

                    // Verify NO infinite saturation (saturation starts at 0.0f) AND Lunge III's 12.0 exhaustion causes ZERO hunger loss!
                    boolean noInfSatOnJoin = simPlayer.getFoodData().getSaturationLevel() <= 0.01f;
                    simPlayer.getFoodData().setFoodLevel(20);
                    simPlayer.getFoodData().setSaturation(0.0f);
                    simPlayer.causeFoodExhaustion(12.0f);
                    boolean zeroHungerOk = noInfSatOnJoin
                            && simPlayer.getFoodData().getFoodLevel() == 20
                            && simPlayer.getFoodData().getSaturationLevel() <= 0.01f;

                    // Verify Mace (2 Emeralds, 1 durability)
                    ItemStack mace = BedWarsShopCatalog.createMace();
                    boolean maceOk = mace.is(Items.MACE)
                            && mace.getMaxDamage() == 1
                            && mace.getDamageValue() == 0
                            && !mace.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.MACE.cost() == 2
                            && BedWarsShopCatalog.MACE.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.MACE);

                    // Verify Trident (6 Emeralds, Loyalty I) + corner cost badge metadata (green "6")
                    ItemStack trident = BedWarsShopCatalog.createLoyaltyTrident(simPlayer);
                    int loyaltyLvl = trident.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOYALTY));
                    ItemStack tridentDisplay = new ItemStack(Items.TRIDENT);
                    BedWarsShopCatalog.tagShopCostBadge(tridentDisplay, BedWarsShopCatalog.Currency.EMERALD, 6);
                    var tridentBadgeData = tridentDisplay.get(DataComponents.CUSTOM_DATA);
                    boolean badgeTagOk = tridentBadgeData != null
                            && tridentBadgeData.copyTag().getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0) == 6
                            && "emerald".equals(tridentBadgeData.copyTag().getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, ""));
                    boolean tridentOk = trident.is(Items.TRIDENT)
                            && loyaltyLvl == 1
                            && trident.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.TRIDENT.cost() == 6
                            && BedWarsShopCatalog.TRIDENT.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.TRIDENT)
                            && badgeTagOk;

                    // Verify Lightning Arrow (3 Spectral Arrows for 1 Emerald) + live lightning strike on block hit!
                    ItemStack lightningArrows = BedWarsShopCatalog.createLightningArrows(3);
                    boolean lightningItemOk = lightningArrows.is(Items.SPECTRAL_ARROW)
                            && lightningArrows.getCount() == 3
                            && "Lightning Arrow".equals(lightningArrows.getHoverName().getString())
                            && BedWarsShopCatalog.isLightningArrow(lightningArrows)
                            && BedWarsShopCatalog.LIGHTNING_ARROW.amount() == 3
                            && BedWarsShopCatalog.LIGHTNING_ARROW.cost() == 1
                            && BedWarsShopCatalog.LIGHTNING_ARROW.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.LIGHTNING_ARROW);

                    AABB boltBox = simPlayer.getBoundingBox().inflate(8.0);
                    int boltsBefore = vl.getEntities(EntityTypes.LIGHTNING_BOLT, boltBox, e -> true).size();
                    var testArrow = new net.minecraft.world.entity.projectile.arrow.SpectralArrow(
                            vl, simPlayer, lightningArrows.copyWithCount(1), new ItemStack(Items.BOW));
                    testArrow.setPos(simPlayer.getX(), simPlayer.getY() + 0.5, simPlayer.getZ());
                    testArrow.setDeltaMovement(0.0, -1.5, 0.0);
                    vl.addFreshEntity(testArrow);
                    testArrow.tick();
                    int boltsAfter = vl.getEntities(EntityTypes.LIGHTNING_BOLT, boltBox, e -> true).size();
                    boolean lightningStrikeOk = boltsAfter > boltsBefore && testArrow.isRemoved();

                    // Verify Berserk Potion (1 Emerald, golden-cork sprite): 5s Strength III + 5s Regen I + 5s Speed II + Instant Damage II!
                    ItemStack berserkPot = BedWarsShopCatalog.createPotionStack(BedWarsShopCatalog.SpecialKind.POTION_STRENGTH);
                    var potContents = berserkPot.get(DataComponents.POTION_CONTENTS);
                    boolean hasStr5s = potContents != null && potContents.customEffects().stream().anyMatch(e ->
                            e.getEffect().equals(MobEffects.STRENGTH) && e.getAmplifier() == 2 && e.getDuration() == 100);
                    boolean hasRegen5s = potContents != null && potContents.customEffects().stream().anyMatch(e ->
                            e.getEffect().equals(MobEffects.REGENERATION) && e.getAmplifier() == 0 && e.getDuration() == 100);
                    boolean hasSpeed2_5s = potContents != null && potContents.customEffects().stream().anyMatch(e ->
                            e.getEffect().equals(MobEffects.SPEED) && e.getAmplifier() == 1 && e.getDuration() == 100);
                    boolean hasInstDmg2 = potContents != null && potContents.customEffects().stream().anyMatch(e ->
                            e.getEffect().equals(MobEffects.INSTANT_DAMAGE) && e.getAmplifier() == 1);
                    var wrappedSonicLines = BedWarsShopCatalog.wrapDescription(BedWarsShopCatalog.SONIC_BOOM.description(), 34);
                    boolean tooltipWrapOk = wrappedSonicLines.size() >= 2
                            && wrappedSonicLines.stream().allMatch(l -> l.length() <= 34);
                    boolean strengthPotOk = "Berserk Potion".equals(BedWarsShopCatalog.STRENGTH_POT.name())
                            && potContents != null
                            && potContents.customEffects().size() == 4
                            && hasStr5s && hasRegen5s && hasSpeed2_5s && hasInstDmg2
                            && FinlandiaMod.id("strength_potion").equals(berserkPot.get(DataComponents.ITEM_MODEL))
                            && BedWarsShopCatalog.STRENGTH_POT.cost() == 1
                            && BedWarsShopCatalog.STRENGTH_POT.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && tooltipWrapOk;

                    // Verify Speed Pool (3 Diamonds) & Haste Pool (1 Diamond, stacks with Maniac Miner I/II via BLOCK_BREAK_SPEED ONLY — NEVER affects attack cooldowns!)
                    var testTeam = new io.github.landrcy.finlandia.bedwars.BedWarsTeamState(
                            io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.RED);
                    testTeam.setBaseSpeed(true);
                    testTeam.setBaseHaste(true);
                    double atkSpdBefore = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
                    simPlayer.removeEffect(MobEffects.HASTE);
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    double bbs1 = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
                    boolean hastePoolOnlyOk = Math.abs(bbs1 - 1.2) < 0.01 && !simPlayer.hasEffect(MobEffects.HASTE);
                    testTeam.setHasteLevel(1); // Maniac Miner I + Haste Pool = 1.4x block break speed
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    double bbs2 = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
                    boolean hasteStack1Ok = Math.abs(bbs2 - 1.4) < 0.01 && !simPlayer.hasEffect(MobEffects.HASTE);
                    testTeam.setHasteLevel(2); // Maniac Miner II + Haste Pool = 1.6x block break speed
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    double bbs3 = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
                    double atkSpdAfter = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
                    boolean hasteStack2Ok = Math.abs(bbs3 - 1.6) < 0.01 && !simPlayer.hasEffect(MobEffects.HASTE)
                            && Math.abs(atkSpdAfter - atkSpdBefore) < 0.001;
                    // Reset BLOCK_BREAK_SPEED cleanly back to 1.0
                    testTeam.setHasteLevel(0);
                    testTeam.setBaseHaste(false);
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, false);
                    // Verify Bed Wars axes deal 3 less damage (Diamond Axe 9.0 -> 6.0, Wooden Axe 7.0 -> 4.0)
                    ItemStack bwDiaAxe = new ItemStack(Items.DIAMOND_AXE);
                    BedWarsShopCatalog.applyAxeDamageReduction(bwDiaAxe);
                    double diaAxeDmg = bwDiaAxe.get(DataComponents.ATTRIBUTE_MODIFIERS)
                            .compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 1.0, EquipmentSlot.MAINHAND);
                    boolean axeNerfOk = Math.abs(diaAxeDmg - 6.0) < 0.01;
                    boolean baseUpgradesOk = testTeam.hasBaseSpeed()
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_SPEED_COST == 3
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_HASTE_COST == 1
                            && "Speed Pool".equals(io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.SPEED_POOL_NAME)
                            && "Haste Pool".equals(io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.HASTE_POOL_NAME)
                            && hastePoolOnlyOk && hasteStack1Ok && hasteStack2Ok && axeNerfOk;

                    // Verify 50% Faster Decay Grate (8 for 2 Gold): 13/26/39t oxidize -> 39..51t pause -> 52..73t cracks -> vanish 74t!
                    ItemStack decayGrates = BedWarsShopCatalog.createDecayGrates(8);
                    boolean decayItemOk = decayGrates.getCount() == 8
                            && "Decay Grate".equals(decayGrates.getHoverName().getString())
                            && BedWarsShopCatalog.isDecayGrate(decayGrates)
                            && BedWarsShopCatalog.DECAY_GRATE.amount() == 8
                            && BedWarsShopCatalog.DECAY_GRATE.cost() == 2
                            && BedWarsShopCatalog.DECAY_GRATE.currency() == BedWarsShopCatalog.Currency.GOLD;

                    BlockPos gratePos = BlockPos.containing(simPlayer.position()).offset(2, 1, 0);
                    var cg = Blocks.COPPER_GRATE.weathering();
                    var tracker = new io.github.landrcy.finlandia.bedwars.DecayGrateTracker();
                    int crackPktsBefore = conn.blockDestructionPackets;
                    vl.setBlock(gratePos, cg.unaffected().defaultBlockState(), Block.UPDATE_ALL);
                    tracker.trackPlacement(vl, gratePos, 0L);
                    tracker.tick(vl, null, 1L);
                    boolean dg0 = vl.getBlockState(gratePos).is(cg.unaffected());
                    tracker.tick(vl, null, 13L);
                    boolean dg1 = vl.getBlockState(gratePos).is(cg.exposed());
                    tracker.tick(vl, null, 26L);
                    boolean dg2 = vl.getBlockState(gratePos).is(cg.weathered());
                    tracker.tick(vl, null, 39L);
                    boolean dg3 = vl.getBlockState(gratePos).is(cg.oxidized());
                    // Pre-break pause check (ticks 39..51 must NOT emit crack packets yet!)
                    tracker.tick(vl, null, 45L);
                    boolean dgPauseOk = vl.getBlockState(gratePos).is(cg.oxidized())
                            && io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(45L) == -1
                            && conn.blockDestructionPackets == crackPktsBefore;
                    tracker.tick(vl, null, 52L);
                    tracker.tick(vl, null, 62L);
                    tracker.tick(vl, null, 72L);
                    tracker.tick(vl, null, 74L);
                    boolean dgVanished = vl.getBlockState(gratePos).isAir() && tracker.size() == 0;
                    int crackPktsDelta = conn.blockDestructionPackets - crackPktsBefore;
                    boolean decayLiveOk = dg0 && dg1 && dg2 && dg3 && dgPauseOk && dgVanished && crackPktsDelta >= 3;

                    // Verify Sonic Boom (Warden's Heart): 6 Emeralds, 1 use, 20s cooldown, 1s Slowness zoom charge, 20-block range,
                    // EXACT 7 hearts (14.0 HP) piercing FULL Diamond Armor, massive knockback, BLOCKED BY SOLID WALLS!
                    ItemStack sonicItem = BedWarsShopCatalog.createSonicBoom();
                    boolean sonicItemOk = sonicItem.getCount() == 1
                            && "Sonic Boom".equals(sonicItem.getHoverName().getString())
                            && BedWarsShopCatalog.isSonicBoom(sonicItem)
                            && FinlandiaMod.id("sonic_boom").equals(sonicItem.get(DataComponents.ITEM_MODEL))
                            && BedWarsShopCatalog.SONIC_BOOM.cost() == 6
                            && BedWarsShopCatalog.SONIC_BOOM.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.SONIC_BOOM);

                    // Aim straight South (+Z: yaw=0, pitch=0):
                    // - Full Diamond-armored target at z+4 (UNOBSTRUCTED -> HIT for 14.0 HP!)
                    // - 3x3 solid stone wall at z+7
                    // - Wall-shielded target at z+10 (BEHIND WALL, within 20 blocks -> SAFE, 0 damage!)
                    // - Out-of-range target at z+25 -> SAFE!
                    simPlayer.setYRot(0.0f);
                    simPlayer.setXRot(0.0f);
                    simPlayer.setYHeadRot(0.0f);
                    var nearTarget = EntityTypes.ZOMBIE.create(vl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    var wallTarget = EntityTypes.ZOMBIE.create(vl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    var farTarget = EntityTypes.ZOMBIE.create(vl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    boolean sonicLiveOk = false;
                    boolean sonicCooldownOk = false;
                    float nearDmgDealt = 0.0f;
                    double nearKbMag = 0.0;
                    boolean sonicZoomOk = false;
                    boolean sonicZoomCleared = false;
                    boolean sonicWallBlocked = false;
                    boolean sonicFarSafe = false;
                    List<BlockPos> wallBlocks = new ArrayList<>();
                    if (nearTarget != null && wallTarget != null && farTarget != null) {
                        BlockPos basePos = BlockPos.containing(simPlayer.position());
                        for (int wx = -1; wx <= 1; wx++) {
                            for (int wy = 0; wy <= 2; wy++) {
                                BlockPos wp = basePos.offset(wx, wy, 7);
                                wallBlocks.add(wp);
                                vl.setBlock(wp, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                            }
                        }

                        nearTarget.setNoAi(true);
                        nearTarget.setPos(simPlayer.getX(), simPlayer.getY(), simPlayer.getZ() + 4.0);
                        nearTarget.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                        nearTarget.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                        nearTarget.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                        nearTarget.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                        nearTarget.setHealth(nearTarget.getMaxHealth());
                        vl.addFreshEntity(nearTarget);

                        wallTarget.setNoAi(true);
                        wallTarget.setPos(simPlayer.getX(), simPlayer.getY(), simPlayer.getZ() + 10.0);
                        wallTarget.setHealth(wallTarget.getMaxHealth());
                        vl.addFreshEntity(wallTarget);

                        farTarget.setNoAi(true);
                        farTarget.setPos(simPlayer.getX(), simPlayer.getY(), simPlayer.getZ() + 25.0);
                        farTarget.setHealth(farTarget.getMaxHealth());
                        vl.addFreshEntity(farTarget);

                        float nearHpBefore = nearTarget.getHealth();
                        float wallHpBefore = wallTarget.getHealth();
                        float farHpBefore = farTarget.getHealth();

                        var sonicAbility = new io.github.landrcy.finlandia.bedwars.SonicBoomAbility();
                        boolean started = sonicAbility.startCharge(vl, simPlayer, 100L);
                        boolean duplicateBlocked = !sonicAbility.startCharge(vl, simPlayer, 101L);
                        var slowEffect = simPlayer.getEffect(MobEffects.SLOWNESS);
                        sonicZoomOk = started && duplicateBlocked && slowEffect != null
                                && slowEffect.getAmplifier() >= io.github.landrcy.finlandia.bedwars.SonicBoomAbility.CHARGE_SLOWNESS_AMPLIFIER;

                        // Mid-charge (tick 110 = 0.5s): still charging, target NOT hit yet!
                        sonicAbility.tick(vl, null, 110L);
                        boolean midUnfired = sonicAbility.isCharging(simPlayer.getUUID())
                                && Math.abs(nearTarget.getHealth() - nearHpBefore) < 0.01f;

                        // At 1.0s (tick 120): Slowness clears and Warden Sonic Boom fires (stopping at stone wall z+7)!
                        sonicAbility.tick(vl, null, 120L);
                        sonicZoomCleared = !sonicAbility.isCharging(simPlayer.getUUID())
                                && !simPlayer.hasEffect(MobEffects.SLOWNESS);
                        nearDmgDealt = nearHpBefore - nearTarget.getHealth();
                        nearKbMag = nearTarget.getDeltaMovement().length();
                        sonicWallBlocked = Math.abs(wallTarget.getHealth() - wallHpBefore) < 0.01f;
                        sonicFarSafe = Math.abs(farTarget.getHealth() - farHpBefore) < 0.01f;

                        // Verify 20-second (400-tick) Sonic Boom cooldown: blocked ticks 120..519, re-enabled at tick 520!
                        sonicCooldownOk = sonicAbility.isOnCooldown(simPlayer.getUUID(), 120L)
                                && sonicAbility.getRemainingCooldownTicks(simPlayer.getUUID(), 120L) == 400L
                                && !sonicAbility.startCharge(vl, simPlayer, 200L)
                                && sonicAbility.isOnCooldown(simPlayer.getUUID(), 519L)
                                && !sonicAbility.isOnCooldown(simPlayer.getUUID(), 520L)
                                && sonicAbility.startCharge(vl, simPlayer, 520L);
                        sonicAbility.clearAll(vl);

                        sonicLiveOk = sonicZoomOk && midUnfired && sonicZoomCleared && sonicCooldownOk
                                && Math.abs(nearDmgDealt - 14.0f) < 0.05f // EXACT 7 hearts piercing full Diamond Armor!
                                && nearKbMag >= 2.8
                                && sonicWallBlocked
                                && sonicFarSafe;

                        // Verify Slap Fish (6 Emeralds, 7 durability, Knockback IV, Weapon(1) consumes 1 durability on slap!)
                        ItemStack slapFish = BedWarsShopCatalog.createSlapFish(simPlayer);
                        simPlayer.setItemInHand(InteractionHand.MAIN_HAND, slapFish);
                        slapFish.postHurtEnemy(nearTarget, simPlayer);
                        boolean slapDurLost = slapFish.getDamageValue() == 1;
                        boolean slapFishOk = slapFish.is(Items.COD)
                                && "Slap Fish".equals(slapFish.getHoverName().getString())
                                && slapFish.getMaxStackSize() == 1
                                && slapFish.getMaxDamage() == 7
                                && slapFish.getEnchantments().getLevel(kbHolder) == 4
                                && !slapFish.has(DataComponents.FOOD)
                                && !slapFish.has(DataComponents.CONSUMABLE)
                                && slapFish.has(DataComponents.WEAPON)
                                && slapDurLost
                                && BedWarsShopCatalog.SLAP_FISH.cost() == 6
                                && BedWarsShopCatalog.SLAP_FISH.currency() == BedWarsShopCatalog.Currency.EMERALD
                                && specialOffers.contains(BedWarsShopCatalog.SLAP_FISH);
                        simPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

                        nearTarget.discard();
                        wallTarget.discard();
                        farTarget.discard();
                        for (BlockPos wp : wallBlocks) {
                            vl.setBlock(wp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }

                        // Verify Player Finder (3 Emeralds, ★ Special, Steve-infused compass, NEVER tracks self or teammates!)
                        ItemStack playerFinder = BedWarsShopCatalog.createPlayerFinder();
                        var pfTracker = new io.github.landrcy.finlandia.bedwars.PlayerFinderTracker();
                        boolean playerFinderItemOk = playerFinder.is(Items.COMPASS)
                                && "Player Finder".equals(playerFinder.getHoverName().getString())
                                && BedWarsShopCatalog.isPlayerFinder(playerFinder)
                                && FinlandiaMod.id("player_finder").equals(playerFinder.get(DataComponents.ITEM_MODEL))
                                && BedWarsShopCatalog.PLAYER_FINDER.cost() == 3
                                && BedWarsShopCatalog.PLAYER_FINDER.currency() == BedWarsShopCatalog.Currency.EMERALD
                                && specialOffers.contains(BedWarsShopCatalog.PLAYER_FINDER);

                        // Verify 8 Bed Wars Gamemodes + Ruins 2-team <-> Eastwood 4-team auto-sync + Player Finder enemy-only guard!
                        var bwMgr = FinlandiaMod.getArcadeManager().getBedWarsManager();
                        var bwSessOpt = bwMgr.getPlayerSession(simPlayer.getUUID());
                        boolean duel1v1Ok = false;
                        boolean gameModesOk = false;
                        boolean playerFinderLiveOk = false;
                        if (bwSessOpt.isPresent()) {
                            var bwSess = bwSessOpt.get();
                            // Player Finder must NEVER target self when solo in session
                            boolean noSelfTrack = pfTracker.getAliveEnemies(simPlayer, bwSess).isEmpty()
                                    && !pfTracker.cycleTarget(vl, simPlayer, playerFinder, bwSess)
                                    && !playerFinder.has(DataComponents.LODESTONE_TRACKER);
                            playerFinderLiveOk = playerFinderItemOk && noSelfTrack;

                            // Switching to 2v2 must auto-switch to 2-team Ruins; switching to 4v4v4v4 must switch back to 4-team map!
                            boolean mode2v2 = bwSess.changeGameMode(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsGameMode.MODE_2V2);
                            boolean mode2v2IsRuins = bwSess.getArena().getMapSize() == io.github.landrcy.finlandia.bedwars.BedWarsMapSize.DUEL
                                    && bwSess.getGameMode() == io.github.landrcy.finlandia.bedwars.BedWarsGameMode.MODE_2V2;
                            boolean mode4v4v4v4 = bwSess.changeGameMode(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsGameMode.MODE_4V4V4V4);
                            boolean mode4v4v4v4Is4Team = bwSess.getArena().getMapSize().getTeamCount() == 4
                                    && bwSess.getGameMode() == io.github.landrcy.finlandia.bedwars.BedWarsGameMode.MODE_4V4V4V4;
                            gameModesOk = mode2v2 && mode2v2IsRuins && mode4v4v4v4 && mode4v4v4v4Is4Team
                                    && io.github.landrcy.finlandia.bedwars.BedWarsGameMode.values().length == 8;

                            boolean switchedToDuel = bwSess.changeMapSize(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsMapSize.DUEL);
                            var duelArena = bwSess.getArena();
                            boolean rejectedGreen = !bwSess.selectPreferredTeam(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.GREEN);
                            boolean acceptedBlue = bwSess.selectPreferredTeam(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.BLUE);
                            bwSess.cyclePreferredTeam(simPlayer); // BLUE -> RED (never GREEN/YELLOW!)
                            var hudDuel = bwSess.buildHudPayload(simPlayer, 1);
                            boolean hudHasRuins = hudDuel.extraLines().stream().anyMatch(s -> s.contains("Ruins"));
                            boolean hudHasMode = hudDuel.extraLines().stream().anyMatch(s -> s.contains("Mode:"));
                            boolean hudHasRed = hudDuel.extraLines().stream().anyMatch(s -> s.contains("Red"));

                            // Also verify the 3 new v5.4.0 1v1 maps: Lighthouse, Temple, Sakura!
                            boolean new1v1MapsOk = true;
                            for (var newMap : List.of(
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.LIGHTHOUSE,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.TEMPLE,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.SAKURA)) {
                                boolean swOk = bwSess.changeMapSize(simPlayer, newMap);
                                var ma = bwSess.getArena();
                                var mHud = bwSess.buildHudPayload(simPlayer, 1);
                                boolean mHudName = mHud.extraLines().stream().anyMatch(s -> s.contains(newMap.getMapName()));
                                if (!swOk || ma.getMapSize() != newMap || ma.getBases().size() != 2
                                        || ma.getDiamondGenerators().size() != 2 || ma.getEmeraldGenerators().size() != 2 || !mHudName) {
                                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Bed Wars 1v1 map '{}' failed live switch!", newMap.getMapName());
                                    new1v1MapsOk = false;
                                }
                            }

                            // Also verify the 5 Crazy 4-Team maps (0 launch pads + full behind-bed defense room)!
                            boolean newCrazyMapsOk = true;
                            for (var crazyMap : List.of(
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.ORBITAL_CRUCIBLE,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.HEAVEN_HELL,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.SOLAR_SYSTEM,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.VERITY,
                                    io.github.landrcy.finlandia.bedwars.BedWarsMapSize.ISHOWSPEED)) {
                                boolean swOk = bwSess.changeMapSize(simPlayer, crazyMap);
                                var ma = bwSess.getArena();
                                var mHud = bwSess.buildHudPayload(simPlayer, 1);
                                boolean mHudName = mHud.extraLines().stream().anyMatch(s -> s.contains(crazyMap.getMapName()));
                                boolean allBedsDefendable = true;
                                for (var base : ma.getBases().values()) {
                                    var back = base.bedFacing().getOpposite();
                                    BlockPos behind1 = base.bedFootPos().relative(back);
                                    BlockPos behind2 = behind1.relative(back);
                                    if (ma.getPlacementDenialReason(behind1).isPresent()
                                            || ma.getPlacementDenialReason(behind2).isPresent()
                                            || ma.getPlacementDenialReason(base.bedFootPos().above()).isPresent()
                                            || ma.getPlacementDenialReason(base.bedHeadPos().above()).isPresent()) {
                                        allBedsDefendable = false;
                                    }
                                }
                                if (!swOk || ma.getMapSize() != crazyMap || ma.getBases().size() != 4
                                        || ma.getDiamondGenerators().size() != 4 || ma.getEmeraldGenerators().size() != 4
                                        || !ma.getLaunchPads().isEmpty() || !allBedsDefendable || !mHudName) {
                                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Bed Wars Crazy map '{}' failed live switch! bases={}, dia={}, em={}, pads={}, bedDef={}",
                                            crazyMap.getMapName(), ma.getBases().size(), ma.getDiamondGenerators().size(),
                                            ma.getEmeraldGenerators().size(), ma.getLaunchPads().size(), allBedsDefendable);
                                    newCrazyMapsOk = false;
                                }
                            }

                            duel1v1Ok = switchedToDuel && new1v1MapsOk && newCrazyMapsOk
                                    && duelArena.getMapSize() == io.github.landrcy.finlandia.bedwars.BedWarsMapSize.DUEL
                                    && duelArena.getBases().size() == 2
                                    && duelArena.getBase(io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.RED) != null
                                    && duelArena.getBase(io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.BLUE) != null
                                    && duelArena.getBase(io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.GREEN) == null
                                    && duelArena.getDiamondGenerators().size() == 2
                                    && duelArena.getEmeraldGenerators().size() == 2
                                    && rejectedGreen && acceptedBlue && hudHasRuins && hudHasMode && hudHasRed;
                            // Restore default Medium + 4v4v4v4 cleanly
                            bwSess.changeMapSize(simPlayer, io.github.landrcy.finlandia.bedwars.BedWarsMapSize.DEFAULT);
                        }

                        // Verify player-count-scaled generators + exact even splitting math
                        boolean genScaleSplitOk = io.github.landrcy.finlandia.bedwars.BedWarsGenerator.scaledForgeIronInterval(0, 4)
                                < io.github.landrcy.finlandia.bedwars.BedWarsGenerator.scaledForgeIronInterval(0, 1)
                                && io.github.landrcy.finlandia.bedwars.BedWarsGenerator.scaledTieredSeconds(
                                        io.github.landrcy.finlandia.bedwars.BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 1, 16)
                                < io.github.landrcy.finlandia.bedwars.BedWarsGenerator.scaledTieredSeconds(
                                        io.github.landrcy.finlandia.bedwars.BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 1, 2)
                                && io.github.landrcy.finlandia.bedwars.BedWarsGenerator.computeEvenSplit(5, 2, 0)[0] == 3
                                && io.github.landrcy.finlandia.bedwars.BedWarsGenerator.computeEvenSplit(5, 2, 0)[1] == 2;

                        // Verify /party leader lifecycle via live arcade PartyManager
                        var partyMgr = FinlandiaMod.getArcadeManager().getPartyManager();
                        var pLead = java.util.UUID.randomUUID();
                        var pMem = java.util.UUID.randomUUID();
                        partyMgr.createPartyDirect(pLead);
                        boolean partyOk = partyMgr.isLeader(pLead)
                                && partyMgr.addMemberDirect(pLead, pMem)
                                && partyMgr.promoteDirect(pLead, pMem)
                                && partyMgr.isLeader(pMem)
                                && partyMgr.removeMemberDirect(pMem)
                                && partyMgr.isLeader(pLead)
                                && partyMgr.removeMemberDirect(pLead)
                                && partyMgr.getParty(pLead) == null;

                        // Verify Bed Wars Void-Fall Drop Prevention (v5.3.0): cannot drop via Q OR inventory throw while falling into void!
                        Vec3 savedBwPos = simPlayer.position();
                        boolean savedOnGround = simPlayer.onGround();
                        simPlayer.setPos(FinlandiaWorlds.BEDWARS_CENTER.getX() + 95.5,
                                FinlandiaWorlds.BEDWARS_CENTER.getY() + 20.0,
                                FinlandiaWorlds.BEDWARS_CENTER.getZ() + 95.5);
                        simPlayer.setOnGround(false);
                        boolean voidDetectedHigh = bwMgr.isFallingIntoVoid(simPlayer);
                        simPlayer.getInventory().setItem(0, new ItemStack(Items.EMERALD, 5));
                        simPlayer.getInventory().setSelectedSlot(0);
                        AABB dropCheckBox = simPlayer.getBoundingBox().inflate(6.0);
                        int itemsBeforeVoidDrop = vl.getEntities(EntityTypes.ITEM, dropCheckBox, e -> true).size();
                        simPlayer.drop(false);
                        simPlayer.drop(true);
                        var invDropResult = simPlayer.drop(new ItemStack(Items.EMERALD, 3), false,
                                net.minecraft.util.Prediction.SERVER_ONLY);
                        int itemsAfterVoidDrop = vl.getEntities(EntityTypes.ITEM, dropCheckBox, e -> true).size();
                        int emeraldsAfterVoidDrop = 0;
                        for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                            ItemStack st = simPlayer.getInventory().getItem(i);
                            if (st.is(Items.EMERALD)) emeraldsAfterVoidDrop += st.getCount();
                        }
                        simPlayer.setPos(savedBwPos.x, savedBwPos.y, savedBwPos.z);
                        simPlayer.setOnGround(true);
                        boolean groundAllowsDrop = !bwMgr.isFallingIntoVoid(simPlayer);
                        simPlayer.setOnGround(savedOnGround);
                        simPlayer.getInventory().setItem(0, ItemStack.EMPTY);
                        boolean voidDropBlockedOk = voidDetectedHigh
                                && itemsAfterVoidDrop == itemsBeforeVoidDrop
                                && invDropResult == null
                                && emeraldsAfterVoidDrop >= 5
                                && groundAllowsDrop;

                        // Verify Bed Wars Bridge Egg (v5.5.3): 1 Emerald in Utility & Quick Buy, places team wool EVERY SINGLE TICK with ZERO gaps!
                        var utilityOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.UTILITY);
                        boolean bwBridgeOfferOk = BedWarsShopCatalog.BRIDGE_EGG.cost() == 1
                                && BedWarsShopCatalog.BRIDGE_EGG.currency() == BedWarsShopCatalog.Currency.EMERALD
                                && utilityOffers.contains(BedWarsShopCatalog.BRIDGE_EGG)
                                && quickBuyOffers.contains(BedWarsShopCatalog.BRIDGE_EGG)
                                && !specialOffers.contains(BedWarsShopCatalog.BRIDGE_EGG)
                                && BedWarsShopCatalog.isBridgeEgg(BedWarsShopCatalog.createBridgeEgg());
                        int bwBridgeBlocks = 0;
                        int bwBridgeTicksPlaced = 0;
                        int bwBridgeTicksLived = 0;
                        int bwBridgeGaps = -1;
                        boolean bwBridgeAllMarked = false;
                        boolean bwPopUpTowerOk = false;
                        boolean bwSpongeOk = false;
                        boolean bwMagicMilkOk = false;
                        boolean bwDreamDefenderOk = false;
                        boolean bwBedbugOk = false;
                        boolean bwTurretOk = false;
                        boolean bwVoidTotemOk = false;
                        boolean bwFrozenFireballOk = false;
                        boolean bwRidePearlOk = false;
                        boolean bwMasterToolOk = false;
                        if (bwSessOpt.isPresent() && bwSessOpt.get().forceStart()) {
                            var bwSess = bwSessOpt.get();
                            var bwArena = bwSess.getArena();
                            BlockPos bwC = bwArena.getCenter();
                            simPlayer.teleportTo(vl, bwC.getX() + 28.5, bwC.getY() + 18.0, bwC.getZ() + 28.5, Set.of(), 90.0f, 0.0f, true);
                            simPlayer.setYRot(90.0f);
                            simPlayer.setXRot(0.0f);
                            simPlayer.getInventory().setItem(0, BedWarsShopCatalog.createBridgeEgg());
                            simPlayer.getInventory().setSelectedSlot(0);
                            bwSess.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                            var bwFlight = bwSess.getBridgeEggs().getLastFlight();
                            var bwEggEnt = bwFlight != null ? vl.getEntity(bwFlight.getEntityUuid()) : null;
                            if (bwEggEnt != null) {
                                for (int t = 0; t < 18 && bwEggEnt.isAlive() && !bwEggEnt.isRemoved(); t++) {
                                    bwEggEnt.tick();
                                }
                            }
                            if (bwFlight != null) {
                                bwBridgeTicksLived = bwFlight.getTicksLived();
                                bwBridgeTicksPlaced = bwFlight.getTicksWithPlacement();
                                bwBridgeBlocks = bwFlight.getTotalBlocksPlaced();
                            }
                            int bwMinX = Integer.MAX_VALUE;
                            int bwMaxX = Integer.MIN_VALUE;
                            java.util.Set<Integer> bwXs = new java.util.HashSet<>();
                            boolean allMarked = true;
                            int foundWool = 0;
                            for (int x = bwC.getX(); x <= bwC.getX() + 30; x++) {
                                for (int y = bwC.getY() + 10; y <= bwC.getY() + 20; y++) {
                                    for (int z = bwC.getZ() + 24; z <= bwC.getZ() + 33; z++) {
                                        BlockPos bp = new BlockPos(x, y, z);
                                        if (Blocks.WOOL.asList().contains(vl.getBlockState(bp).getBlock())) {
                                            foundWool++;
                                            bwXs.add(x);
                                            if (x < bwMinX) bwMinX = x;
                                            if (x > bwMaxX) bwMaxX = x;
                                            if (!bwArena.isPlayerPlaced(bp)) {
                                                allMarked = false;
                                            }
                                        }
                                    }
                                }
                            }
                            bwBridgeGaps = 0;
                            if (bwMinX <= bwMaxX) {
                                for (int x = bwMinX; x <= bwMaxX; x++) {
                                    if (!bwXs.contains(x)) bwBridgeGaps++;
                                }
                            } else {
                                bwBridgeGaps = 99;
                            }
                            bwBridgeAllMarked = foundWool >= 36 && allMarked;
                            bwSess.getBridgeEggs().clearAll(vl);

                            // --- Verify ALL 8 NEW Bed Wars v5.5.4 Shop Items LIVE ---
                            int itemTestY = Math.min(bwC.getY() + 14, bwArena.getMaxBuildY() - 9);

                            // 1. Compact Pop-Up Tower (24 Iron): progressive team-wool tower + climbing ladder, all player-placed!
                            BlockPos towerBase = new BlockPos(bwC.getX() + 20, itemTestY - 1, bwC.getZ() - 20);
                            BlockPos towerOrigin = towerBase.above();
                            vl.setBlock(towerBase, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                            simPlayer.teleportTo(vl, towerOrigin.getX() + 0.5, towerOrigin.getY(), towerOrigin.getZ() + 2.5, Set.of(), 180.0f, 0.0f, true);
                            simPlayer.setYRot(180.0f);
                            simPlayer.getInventory().setItem(0, BedWarsShopCatalog.createPopUpTower());
                            simPlayer.getInventory().setSelectedSlot(0);
                            var towerHit = new net.minecraft.world.phys.BlockHitResult(
                                    Vec3.atCenterOf(towerBase), net.minecraft.core.Direction.UP, towerBase, false);
                            var towerRes = bwSess.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, towerHit);
                            for (int t = 0; t < 40; t++) {
                                bwSess.getPopUpTowers().tick(vl, bwArena);
                            }
                            int towerWoolCount = 0;
                            int towerLadderCount = 0;
                            boolean towerAllMarked = true;
                            for (int tx = towerOrigin.getX() - 4; tx <= towerOrigin.getX() + 4; tx++) {
                                for (int ty = towerOrigin.getY(); ty <= towerOrigin.getY() + 8; ty++) {
                                    for (int tz = towerOrigin.getZ() - 4; tz <= towerOrigin.getZ() + 4; tz++) {
                                        BlockPos tp = new BlockPos(tx, ty, tz);
                                        var st = vl.getBlockState(tp);
                                        if (Blocks.WOOL.asList().contains(st.getBlock())) {
                                            towerWoolCount++;
                                            if (!bwArena.isPlayerPlaced(tp)) towerAllMarked = false;
                                        } else if (st.is(Blocks.LADDER)) {
                                            towerLadderCount++;
                                            if (!bwArena.isPlayerPlaced(tp)) towerAllMarked = false;
                                        }
                                    }
                                }
                            }
                            bwPopUpTowerOk = towerRes == net.minecraft.world.InteractionResult.SUCCESS
                                    && towerWoolCount >= 55 && towerLadderCount >= 6 && towerAllMarked
                                    && BedWarsShopCatalog.POPUP_TOWER.cost() == 24
                                    && BedWarsShopCatalog.POPUP_TOWER.currency() == BedWarsShopCatalog.Currency.IRON
                                    && utilityOffers.contains(BedWarsShopCatalog.POPUP_TOWER);

                            // 2. Sponge x4 (3 Gold): instantly dries nearby enemy water & vanishes cleanly
                            BlockPos spongeFloor = new BlockPos(bwC.getX() - 20, itemTestY - 1, bwC.getZ() - 20);
                            BlockPos spongePlace = spongeFloor.above();
                            vl.setBlock(spongeFloor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                            BlockPos w1 = spongePlace.east(1);
                            BlockPos w2 = spongePlace.west(2);
                            BlockPos w3 = spongePlace.north(2);
                            vl.setBlock(w1, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                            vl.setBlock(w2, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                            vl.setBlock(w3, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                            simPlayer.getInventory().setItem(0, BedWarsShopCatalog.createSponges(4));
                            simPlayer.getInventory().setSelectedSlot(0);
                            var spongeHit = new net.minecraft.world.phys.BlockHitResult(
                                    Vec3.atCenterOf(spongeFloor), net.minecraft.core.Direction.UP, spongeFloor, false);
                            var spongeRes = bwSess.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, spongeHit);
                            bwSpongeOk = spongeRes == net.minecraft.world.InteractionResult.SUCCESS
                                    && vl.getBlockState(w1).isAir()
                                    && vl.getBlockState(w2).isAir()
                                    && vl.getBlockState(w3).isAir()
                                    && !vl.getBlockState(spongePlace).is(Blocks.SPONGE)
                                    && simPlayer.getInventory().getItem(0).getCount() == 3
                                    && BedWarsShopCatalog.SPONGE.amount() == 4
                                    && BedWarsShopCatalog.SPONGE.cost() == 3
                                    && BedWarsShopCatalog.SPONGE.currency() == BedWarsShopCatalog.Currency.GOLD
                                    && utilityOffers.contains(BedWarsShopCatalog.SPONGE);

                            // 3. Magic Milk (4 Gold): 30s trap immunity without clearing Speed/Jump/Invis or leaving bucket
                            ItemStack milkItem = BedWarsShopCatalog.createMagicMilk();
                            simPlayer.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SPEED, 200, 1));
                            bwSess.onDrinkMagicMilk(simPlayer);
                            var psMilk = bwSess.getPlayerGameState(simPlayer.getUUID());
                            bwMagicMilkOk = psMilk != null && psMilk.hasMagicMilk() && psMilk.getMagicMilkTicks() == 600
                                    && simPlayer.hasEffect(MobEffects.SPEED)
                                    && !milkItem.has(DataComponents.USE_REMAINDER)
                                    && BedWarsShopCatalog.MAGIC_MILK.cost() == 4
                                    && BedWarsShopCatalog.MAGIC_MILK.currency() == BedWarsShopCatalog.Currency.GOLD
                                    && utilityOffers.contains(BedWarsShopCatalog.MAGIC_MILK);

                            // 4. Dream Defender (120 Iron, auto-dies at 120s = 2400t)
                            var bwTeam = bwSess.getTeamOf(simPlayer.getUUID());
                            Vec3 mobSpot = new Vec3(bwC.getX() - 22.5, itemTestY, bwC.getZ() + 22.5);
                            var ddRec = bwSess.getMobs().spawnDreamDefender(vl, mobSpot, bwTeam, bwSess);
                            boolean ddAliveAtStart = vl.getEntity(ddRec.getEntityUuid()) != null;
                            for (int t = 0; t < 2399; t++) {
                                bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            }
                            boolean ddAliveAt2399 = vl.getEntity(ddRec.getEntityUuid()) != null;
                            bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            boolean ddDeadAt2400 = vl.getEntity(ddRec.getEntityUuid()) == null;
                            bwDreamDefenderOk = ddAliveAtStart && ddAliveAt2399 && ddDeadAt2400
                                    && BedWarsShopCatalog.DREAM_DEFENDER.cost() == 120
                                    && BedWarsShopCatalog.DREAM_DEFENDER.currency() == BedWarsShopCatalog.Currency.IRON
                                    && utilityOffers.contains(BedWarsShopCatalog.DREAM_DEFENDER);

                            // 5. Bedbug (40 Iron, auto-dies at 15s = 300t)
                            var bugRec = bwSess.getMobs().spawnBedbug(vl, mobSpot, bwTeam, bwSess);
                            boolean bugAliveAtStart = vl.getEntity(bugRec.getEntityUuid()) != null;
                            for (int t = 0; t < 299; t++) {
                                bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            }
                            boolean bugAliveAt299 = vl.getEntity(bugRec.getEntityUuid()) != null;
                            bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            boolean bugDeadAt300 = vl.getEntity(bugRec.getEntityUuid()) == null;
                            bwBedbugOk = bugAliveAtStart && bugAliveAt299 && bugDeadAt300
                                    && BedWarsShopCatalog.BEDBUG.cost() == 40
                                    && BedWarsShopCatalog.BEDBUG.currency() == BedWarsShopCatalog.Currency.IRON
                                    && utilityOffers.contains(BedWarsShopCatalog.BEDBUG);

                            // 6. Skeleton Turret (5 Gold, Iron Helmet, stationary, 2x slower 80t shots, auto-dies at 40s = 800t)
                            var turretRec = bwSess.getMobs().spawnTurret(vl, mobSpot, bwTeam);
                            var turretEnt = vl.getEntity(turretRec.getEntityUuid());
                            boolean turretGearOk = turretEnt instanceof net.minecraft.world.entity.monster.skeleton.Skeleton sk
                                    && sk.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                                    && sk.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.BOW);
                            if (turretEnt != null) {
                                turretEnt.setPos(mobSpot.x + 1.5, mobSpot.y, mobSpot.z - 1.5);
                            }
                            bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer)); // tick 1 -> snaps back to exact anchor!
                            boolean turretStationaryOk = turretEnt != null && turretEnt.position().distanceTo(mobSpot) < 0.05;
                            for (int t = 1; t < 799; t++) {
                                bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            }
                            boolean turretAliveAt799 = vl.getEntity(turretRec.getEntityUuid()) != null;
                            bwSess.getMobs().tick(vl, bwSess, List.of(simPlayer));
                            boolean turretDeadAt800 = vl.getEntity(turretRec.getEntityUuid()) == null;
                            bwTurretOk = turretGearOk && turretStationaryOk && turretAliveAt799 && turretDeadAt800
                                    && io.github.landrcy.finlandia.bedwars.BedWarsMobTracker.TURRET_SHOT_INTERVAL_TICKS == 80
                                    && BedWarsShopCatalog.TURRET.cost() == 5
                                    && BedWarsShopCatalog.TURRET.currency() == BedWarsShopCatalog.Currency.GOLD
                                    && specialOffers.contains(BedWarsShopCatalog.TURRET);

                            // 7. Void Totem (2 Emeralds): base TP + 1s Blindness + 3 Hearts (6.0 HP) + -1 heart container (-2.0 Max HP) per save for that life!
                            ItemStack voidTotemItem = BedWarsShopCatalog.createVoidTotem();
                            boolean voidTotemItemOk = !voidTotemItem.has(DataComponents.DEATH_PROTECTION)
                                    && BedWarsShopCatalog.isVoidTotem(voidTotemItem)
                                    && BedWarsShopCatalog.VOID_TOTEM.cost() == 2
                                    && BedWarsShopCatalog.VOID_TOTEM.currency() == BedWarsShopCatalog.Currency.EMERALD
                                    && "Saves you from the Void once, then vanishes.".equals(BedWarsShopCatalog.VOID_TOTEM.description())
                                    && specialOffers.contains(BedWarsShopCatalog.VOID_TOTEM);
                            simPlayer.getInventory().setItem(5, voidTotemItem);
                            simPlayer.getInventory().setItem(6, BedWarsShopCatalog.createVoidTotem());
                            simPlayer.setHealth(20.0f);
                            simPlayer.removeEffect(MobEffects.BLINDNESS);
                            simPlayer.teleportTo(vl, bwC.getX() + 0.5, bwC.getY() + 12.0, bwC.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
                            bwSess.handleNothingBlockTouch(simPlayer);
                            var bwTeamBase = bwArena.getBase(bwTeam);
                            var blindEff = simPlayer.getEffect(MobEffects.BLINDNESS);
                            var psVoid = bwSess.getPlayerGameState(simPlayer.getUUID());
                            boolean firstSaveOk = psVoid != null && !psVoid.isRespawning() && !psVoid.isPermanentlyEliminated()
                                    && simPlayer.getInventory().getItem(5).isEmpty()
                                    && bwTeamBase != null && simPlayer.position().distanceTo(bwTeamBase.spawnPos()) < 1.5
                                    && Math.abs(simPlayer.getHealth() - 6.0f) < 0.01f
                                    && Math.abs(simPlayer.getMaxHealth() - 16.0f) < 0.01f
                                    && psVoid.getVoidTotemHeartsLost() == 1
                                    && blindEff != null && blindEff.getDuration() > 0 && blindEff.getDuration() <= 20;
                            // Second Void Totem save in the SAME life -> loses 2 more heart containers (16.0 -> 12.0 Max HP)!
                            bwSess.handleNothingBlockTouch(simPlayer);
                            boolean secondSaveOk = psVoid != null && simPlayer.getInventory().getItem(6).isEmpty()
                                    && Math.abs(simPlayer.getMaxHealth() - 12.0f) < 0.01f
                                    && psVoid.getVoidTotemHeartsLost() == 2;
                            bwVoidTotemOk = voidTotemItemOk && firstSaveOk && secondSaveOk;

                            // Reset Max HP & Void Totem counter before next tests
                            var maxHpInst = simPlayer.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                            if (maxHpInst != null) {
                                maxHpInst.setBaseValue(20.0);
                            }
                            if (psVoid != null) {
                                psVoid.resetVoidTotemHeartsLost();
                            }

                            // 8. Frozen Fireball (1 Fireball + 6 Gold dual-cost): turns blocks to fragile walking-crack insta-mine ice + Slowness II 3s!
                            simPlayer.setHealth(20.0f);
                            simPlayer.removeEffect(MobEffects.BLINDNESS);
                            simPlayer.removeEffect(MobEffects.SLOWNESS);
                            if (psVoid != null) {
                                psVoid.setSpawnProtectTicks(0);
                            }
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.GOLD_INGOT, 6));
                            simPlayer.getInventory().setItem(2, BedWarsShopCatalog.createFrozenFireball());
                            boolean frozenRejectsSelfAsIngredient = !BedWarsShopCatalog.FROZEN_FIREBALL.canAfford(simPlayer);
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.FIRE_CHARGE, 1));
                            boolean frozenAcceptsDualCost = BedWarsShopCatalog.FROZEN_FIREBALL.canAfford(simPlayer);
                            boolean frozenConsumedOk = BedWarsShopCatalog.FROZEN_FIREBALL.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && !simPlayer.getInventory().getItem(2).isEmpty();
                            BlockPos icePos1 = new BlockPos(bwC.getX() - 16, itemTestY, bwC.getZ() + 20);
                            BlockPos icePos2 = new BlockPos(bwC.getX() - 15, itemTestY, bwC.getZ() + 20);
                            vl.setBlock(icePos1, Blocks.WOOL.white().defaultBlockState(), Block.UPDATE_ALL);
                            vl.setBlock(icePos2, Blocks.WOOL.white().defaultBlockState(), Block.UPDATE_ALL);
                            bwArena.markPlayerPlaced(icePos1);
                            bwArena.markPlayerPlaced(icePos2);
                            simPlayer.teleportTo(vl, icePos1.getX() + 0.5, icePos1.getY() + 1.0, icePos1.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
                            int frozenBlocks = bwSess.detonateFrozenFireballBlast(vl, Vec3.atCenterOf(icePos1), simPlayer);
                            boolean bothFrozenToIce = frozenBlocks >= 2
                                    && vl.getBlockState(icePos1).is(Blocks.ICE)
                                    && vl.getBlockState(icePos2).is(Blocks.ICE)
                                    && bwSess.getFrozenIce().isTracked(icePos1)
                                    && bwSess.getFrozenIce().isTracked(icePos2);
                            var slowEff = simPlayer.getEffect(MobEffects.SLOWNESS);
                            boolean frozenSlow2Ok = slowEff != null && slowEff.getAmplifier() == 1
                                    && slowEff.getDuration() > 0 && slowEff.getDuration() <= 60;
                            // Re-place simPlayer directly on top of icePos1 and walk-tick to verify crack stage progression & shatter
                            simPlayer.teleportTo(vl, icePos1.getX() + 0.5, icePos1.getY() + 1.0, icePos1.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
                            for (int t = 0; t < 6; t++) {
                                bwSess.getFrozenIce().tick(vl, bwArena, List.of(simPlayer));
                            }
                            int midCrackStage = bwSess.getFrozenIce().getCrackStage(icePos1);
                            for (int t = 0; t < 6; t++) {
                                bwSess.getFrozenIce().tick(vl, bwArena, List.of(simPlayer));
                            }
                            boolean walkCrackAndShatterOk = midCrackStage >= 4
                                    && vl.getBlockState(icePos1).isAir()
                                    && !bwSess.getFrozenIce().isTracked(icePos1);
                            var instaMineRes = bwSess.onAttackBlock(simPlayer, icePos2);
                            boolean frozenInstaMineOk = instaMineRes == net.minecraft.world.InteractionResult.SUCCESS
                                    && vl.getBlockState(icePos2).isAir()
                                    && !bwSess.getFrozenIce().isTracked(icePos2);
                            bwFrozenFireballOk = frozenRejectsSelfAsIngredient && frozenAcceptsDualCost && frozenConsumedOk
                                    && bothFrozenToIce && frozenSlow2Ok && walkCrackAndShatterOk && frozenInstaMineOk
                                    && specialOffers.contains(BedWarsShopCatalog.FROZEN_FIREBALL);

                            // 9. Ride Pearl (1 Ender Pearl + 3 Gold dual-cost): ride the pearl while flying & ZERO pearl damage on landing!
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.GOLD_INGOT, 3));
                            simPlayer.getInventory().setItem(2, BedWarsShopCatalog.createRidePearl());
                            boolean rpRejectsSelfAsIngredient = !BedWarsShopCatalog.RIDE_PEARL.canAfford(simPlayer);
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.ENDER_PEARL, 1));
                            boolean rpAcceptsDualCost = BedWarsShopCatalog.RIDE_PEARL.canAfford(simPlayer);
                            boolean rpConsumedOk = BedWarsShopCatalog.RIDE_PEARL.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && !simPlayer.getInventory().getItem(2).isEmpty();
                            int rpWallX = bwC.getX() + 22;
                            int rpStartX = bwC.getX() + 14;
                            int rpZ = bwC.getZ() + 14;
                            for (int wy = itemTestY - 1; wy <= itemTestY + 3; wy++) {
                                for (int wz = rpZ - 2; wz <= rpZ + 2; wz++) {
                                    vl.setBlock(new BlockPos(rpWallX, wy, wz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                                }
                            }
                            simPlayer.setHealth(20.0f);
                            simPlayer.teleportTo(vl, rpStartX + 0.5, itemTestY, rpZ + 0.5, Set.of(), -90.0f, 0.0f, true);
                            simPlayer.setYRot(-90.0f);
                            simPlayer.setXRot(0.0f);
                            simPlayer.getInventory().setItem(0, BedWarsShopCatalog.createRidePearl());
                            simPlayer.getInventory().setSelectedSlot(0);
                            var rpUseRes = bwSess.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                            var rpVehicle = simPlayer.getVehicle();
                            boolean rpMountedOnThrow = rpUseRes == net.minecraft.world.InteractionResult.SUCCESS
                                    && simPlayer.getInventory().getItem(0).isEmpty()
                                    && rpVehicle instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
                            boolean rpRodeInFlight = false;
                            if (rpVehicle != null) {
                                Vec3 rpOrigin = rpVehicle.position();
                                for (int t = 0; t < 30 && rpVehicle.isAlive() && !rpVehicle.isRemoved(); t++) {
                                    rpVehicle.tick();
                                    if (t == 1 && rpVehicle.isAlive() && simPlayer.getVehicle() == rpVehicle
                                            && rpVehicle.position().distanceTo(rpOrigin) > 0.8) {
                                        rpRodeInFlight = true;
                                    }
                                }
                            }
                            boolean rpLandedZeroDmg = rpVehicle != null && rpVehicle.isRemoved()
                                    && simPlayer.getVehicle() == null
                                    && simPlayer.getX() > rpStartX + 4.5
                                    && Math.abs(simPlayer.getHealth() - 20.0f) < 0.01f
                                    && simPlayer.fallDistance == 0.0;
                            // Verify dual-cost icon badge tags on Frozen Fireball (6g + 1 fire_charge) & Ride Pearl (3g + 1 ender_pearl)
                            ItemStack fbIconBadge = BedWarsShopCatalog.createFrozenFireballPreview();
                            BedWarsShopCatalog.tagShopCostBadge(fbIconBadge, BedWarsShopCatalog.FROZEN_FIREBALL);
                            var fbIconTag = fbIconBadge.get(DataComponents.CUSTOM_DATA).copyTag();
                            ItemStack rpIconBadge = BedWarsShopCatalog.createRidePearlPreview();
                            BedWarsShopCatalog.tagShopCostBadge(rpIconBadge, BedWarsShopCatalog.RIDE_PEARL);
                            var rpIconTag = rpIconBadge.get(DataComponents.CUSTOM_DATA).copyTag();
                            boolean dualCostIconTagsOk = fbIconTag.getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0) == 6
                                    && "gold".equals(fbIconTag.getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, ""))
                                    && fbIconTag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0) == 1
                                    && "minecraft:fire_charge".equals(fbIconTag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, ""))
                                    && rpIconTag.getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0) == 3
                                    && "gold".equals(rpIconTag.getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, ""))
                                    && rpIconTag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0) == 1
                                    && "minecraft:ender_pearl".equals(rpIconTag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, ""));
                            bwRidePearlOk = rpRejectsSelfAsIngredient && rpAcceptsDualCost && rpConsumedOk
                                    && rpMountedOnThrow && rpRodeInFlight && rpLandedZeroDmg && dualCostIconTagsOk
                                    && specialOffers.contains(BedWarsShopCatalog.RIDE_PEARL);

                            // 10. Rainbow Master Tool (5 Emeralds, in Tools & ★ Special): live Iron-level Pick+Axe+Shovel+Shears speeds & survives syncPlayerTools!
                            var toolsOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.TOOLS);
                            ItemStack mt = BedWarsShopCatalog.createMasterTool();
                            float mtStoneSpd = mt.getDestroySpeed(Blocks.STONE.defaultBlockState());
                            float mtWoodSpd = mt.getDestroySpeed(Blocks.OAK_PLANKS.defaultBlockState());
                            float mtDirtSpd = mt.getDestroySpeed(Blocks.DIRT.defaultBlockState());
                            float mtWoolSpd = mt.getDestroySpeed(Blocks.WOOL.white().defaultBlockState());
                            float mtLeafSpd = mt.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState());
                            float mtWebSpd = mt.getDestroySpeed(Blocks.COBWEB.defaultBlockState());
                            boolean mtTierOk = mt.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState())
                                    && !mt.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState());
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(0, mt);
                            if (psVoid != null) {
                                psVoid.setMasterTool(true);
                                psVoid.setPickaxeTier(2);
                                bwSess.syncPlayerTools(simPlayer, psVoid);
                            }
                            boolean mtSurvivesSync = BedWarsShopCatalog.isMasterTool(simPlayer.getInventory().getItem(0));
                            bwMasterToolOk = toolsOffers.contains(BedWarsShopCatalog.MASTER_TOOL)
                                    && specialOffers.contains(BedWarsShopCatalog.MASTER_TOOL)
                                    && BedWarsShopCatalog.MASTER_TOOL.cost() == 5
                                    && BedWarsShopCatalog.MASTER_TOOL.currency() == BedWarsShopCatalog.Currency.EMERALD
                                    && mtStoneSpd >= 5.9f && mtWoodSpd >= 5.9f && mtDirtSpd >= 5.9f
                                    && mtWoolSpd >= 4.9f && mtLeafSpd >= 14.9f && mtWebSpd >= 14.9f
                                    && mtTierOk && mtSurvivesSync;

                            // 3 Custom Defense Blocks (moved to ★ Special in v5.6.19): Electric Fence (3 for 9g+16i), Bramble Brick (4 for 4 Wood+8 Ladders), Aegis Block (12 for 4g+12 End Stone)
                            var blocksOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.BLOCKS);
                            boolean defOffersOk = blocksOffers.size() == 7
                                    && !blocksOffers.contains(BedWarsShopCatalog.ELECTRIC_FENCE)
                                    && !blocksOffers.contains(BedWarsShopCatalog.BRAMBLE_BRICK)
                                    && !blocksOffers.contains(BedWarsShopCatalog.AEGIS_BLOCK)
                                    && specialOffers.contains(BedWarsShopCatalog.ELECTRIC_FENCE)
                                    && specialOffers.contains(BedWarsShopCatalog.BRAMBLE_BRICK)
                                    && specialOffers.contains(BedWarsShopCatalog.AEGIS_BLOCK)
                                    && BedWarsShopCatalog.ELECTRIC_FENCE.amount() == 3
                                    && BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(0).amount() == 9
                                    && BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(1).amount() == 16
                                    && BedWarsShopCatalog.BRAMBLE_BRICK.amount() == 4
                                    && BedWarsShopCatalog.AEGIS_BLOCK.amount() == 12
                                    && io.github.landrcy.finlandia.block.FinlandiaBlocks.ELECTRIC_FENCE != null
                                    && io.github.landrcy.finlandia.block.FinlandiaBlocks.BRAMBLE_BRICK != null
                                    && io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK != null;
                            boolean defBlocksLiveOk = false;
                            if (defOffersOk) {
                                BlockPos defBase = bwArena.getCenter().offset(0, 6, 0);
                                BlockPos efPos = defBase;
                                BlockPos brPos = defBase.east(1);
                                BlockPos aePos = defBase.east(2);
                                var efState = io.github.landrcy.finlandia.block.FinlandiaBlocks.ELECTRIC_FENCE.defaultBlockState();
                                var brState = io.github.landrcy.finlandia.block.FinlandiaBlocks.BRAMBLE_BRICK.defaultBlockState();
                                var aeState = io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK.defaultBlockState();
                                vl.setBlock(efPos, efState, Block.UPDATE_ALL);
                                vl.setBlock(brPos, brState, Block.UPDATE_ALL);
                                vl.setBlock(aePos, aeState, Block.UPDATE_ALL);
                                bwArena.markPlayerPlaced(efPos);
                                bwArena.markPlayerPlaced(brPos);
                                bwArena.markPlayerPlaced(aePos);

                                // Electric Fence: glowing (light 11), fireball-immune, exact 2.0s iron tool break, 1-heart (2.0 HP) shock + tiny knockback to placer
                                simPlayer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                                simPlayer.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                                simPlayer.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                                simPlayer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                                simPlayer.removeAllEffects();
                                simPlayer.setHealth(20.0f);
                                simPlayer.setInvulnerableTime(0);
                                simPlayer.damageCooldownTime = 0;
                                simPlayer.hasChangedDimension();
                                if (psVoid != null) {
                                    psVoid.setSpawnProtectTicks(0);
                                }
                                for (int t = 0; t < 65; t++) {
                                    simPlayer.connection.tickClientLoadTimeout();
                                }
                                simPlayer.setDeltaMovement(Vec3.ZERO);
                                simPlayer.getInventory().setSelectedSlot(0);
                                simPlayer.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE));
                                float ironBreakProg = efState.getDestroyProgress(simPlayer, vl, efPos);
                                simPlayer.getInventory().setItem(0, new ItemStack(Items.IRON_AXE));
                                float ironAxeProg = efState.getDestroyProgress(simPlayer, vl, efPos);
                                simPlayer.getInventory().setItem(0, new ItemStack(Items.IRON_SHOVEL));
                                float ironShovelProg = efState.getDestroyProgress(simPlayer, vl, efPos);
                                io.github.landrcy.finlandia.block.ElectricFenceBlock.clearCooldownFor(simPlayer.getUUID());
                                float hpBeforeShock = simPlayer.getHealth();
                                boolean shocked = io.github.landrcy.finlandia.block.ElectricFenceBlock.shockEntity(vl, efPos, simPlayer);
                                float shockDelta = hpBeforeShock - simPlayer.getHealth();
                                double shockKb = simPlayer.getDeltaMovement().length();
                                boolean efOk = efState.getLightEmission() == 11
                                        && !FireballRules.isFireballDestructible(efState, true)
                                        && Math.abs(ironBreakProg - 0.025f) < 0.0001f
                                        && Math.abs(ironAxeProg - 0.025f) < 0.0001f
                                        && Math.abs(ironShovelProg - 0.025f) < 0.0001f
                                        && shocked && Math.abs(shockDelta - 2.0f) < 0.01f
                                        && shockKb >= 0.22 && shockKb <= 0.6;

                                // Bramble Brick: fireball-immune, Slowness II on touch, Mining Fatigue I on break
                                simPlayer.removeAllEffects();
                                io.github.landrcy.finlandia.block.BrambleBrickBlock.snareEntity(vl, brPos, simPlayer);
                                boolean brSlowOk = simPlayer.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)
                                        && simPlayer.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS).getAmplifier() == 1;
                                boolean brBreakAllowed = bwSess.onBeforeBlockBreak(simPlayer, brPos);
                                boolean brFatigueOk = simPlayer.hasEffect(net.minecraft.world.effect.MobEffects.MINING_FATIGUE);
                                boolean brOk = !FireballRules.isFireballDestructible(brState, true)
                                        && brSlowOk && brBreakAllowed && brFatigueOk;

                                // Aegis Block: starts shielded (light 9, ray attenuation 100), 1st break cracks to shielded=false (light 2), 2nd break succeeds
                                boolean aeInitShielded = io.github.landrcy.finlandia.block.AegisBlock.isShielded(aeState)
                                        && aeState.getLightEmission() == 9
                                        && io.github.landrcy.finlandia.bedwars.BedWarsSession.tntRayAttenuation(aeState) >= 50.0
                                        && !FireballRules.isFireballDestructible(aeState, true);
                                boolean aeFirstBreak = bwSess.onBeforeBlockBreak(simPlayer, aePos);
                                var aeAfterFirst = vl.getBlockState(aePos);
                                boolean aeCrackedNow = !aeFirstBreak
                                        && aeAfterFirst.is(io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK)
                                        && !io.github.landrcy.finlandia.block.AegisBlock.isShielded(aeAfterFirst)
                                        && aeAfterFirst.getLightEmission() == 2;
                                boolean aeSecondBreak = bwSess.onBeforeBlockBreak(simPlayer, aePos);
                                boolean aeOk = aeInitShielded && aeCrackedNow && aeSecondBreak;

                                // 1,352-ray Explosion Physics Audit (v5.6.18):
                                // 1) Fireball hits outside End Stone wall -> End Stone & inner Wool behind it BOTH survive!
                                // 2) TNT hits Bramble Brick, Electric Fence, Wood, End Stone -> outer layer takes damage while End Stone shields inner Wool!
                                // 3) TNT hits shielded Aegis -> 1st TNT cracks ward (shielding inner Wool), 2nd TNT explodes Aegis!
                                BlockPos rayBase = bwArena.getCenter().offset(12, 10, 12);
                                // Clear a 7x5x7 test cube
                                for (int rx = -3; rx <= 3; rx++) {
                                    for (int ry = -2; ry <= 2; ry++) {
                                        for (int rz = -3; rz <= 3; rz++) {
                                            vl.setBlock(rayBase.offset(rx, ry, rz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                        }
                                    }
                                }
                                // Test A: 3x3 End Stone wall at x=+1 with inner Wool at x=+2; Fireball at (0.6, 0.5, 0.5)
                                for (int ry = -1; ry <= 1; ry++) {
                                    for (int rz = -1; rz <= 1; rz++) {
                                        BlockPos oPos = rayBase.offset(1, ry, rz);
                                        BlockPos iPos = rayBase.offset(2, ry, rz);
                                        vl.setBlock(oPos, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_ALL);
                                        vl.setBlock(iPos, Blocks.WOOL.white().defaultBlockState(), Block.UPDATE_ALL);
                                        bwArena.markPlayerPlaced(oPos);
                                        bwArena.markPlayerPlaced(iPos);
                                    }
                                }
                                bwSess.detonateBedWarsBlast(vl, new Vec3(rayBase.getX() + 0.6, rayBase.getY() + 0.5, rayBase.getZ() + 0.5),
                                        simPlayer, 2.6, 0.0, 0.0, true);
                                boolean fbShieldedByEndStone = vl.getBlockState(rayBase.offset(1, 0, 0)).is(Blocks.END_STONE)
                                        && vl.getBlockState(rayBase.offset(2, 0, 0)).is(Blocks.WOOL.white());
                                // Now detonate TNT right outside End Stone wall -> outer End Stone breaks, inner Wool behind it SURVIVES!
                                bwSess.detonateBedWarsBlast(vl, new Vec3(rayBase.getX() + 0.5, rayBase.getY() + 0.5, rayBase.getZ() + 0.5),
                                        simPlayer, 3.8, 0.0, 0.0, false);
                                boolean tntDamagesEndStoneAndShieldsInner = vl.getBlockState(rayBase.offset(1, 0, 0)).isAir()
                                        && vl.getBlockState(rayBase.offset(2, 0, 0)).is(Blocks.WOOL.white());

                                // Test B: Bramble Brick, Electric Fence, Wood, and Aegis Block all take TNT blast damage!
                                BlockPos tBramble = rayBase.offset(-1, 0, 0);
                                BlockPos tFence = rayBase.offset(0, 0, -1);
                                BlockPos tWood = rayBase.offset(0, 1, 0);
                                BlockPos tAegis = rayBase.offset(0, 0, 1);
                                vl.setBlock(tBramble, brState, Block.UPDATE_ALL);
                                vl.setBlock(tFence, efState, Block.UPDATE_ALL);
                                vl.setBlock(tWood, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                                vl.setBlock(tAegis, aeState, Block.UPDATE_ALL);
                                bwArena.markPlayerPlaced(tBramble);
                                bwArena.markPlayerPlaced(tFence);
                                bwArena.markPlayerPlaced(tWood);
                                bwArena.markPlayerPlaced(tAegis);
                                Vec3 tntCenter = new Vec3(rayBase.getX() + 0.5, rayBase.getY() + 0.5, rayBase.getZ() + 0.5);
                                bwSess.detonateBedWarsBlast(vl, tntCenter, simPlayer, 3.8, 0.0, 0.0, false);
                                boolean tntBrokeBrambleFenceWood = vl.getBlockState(tBramble).isAir()
                                        && vl.getBlockState(tFence).isAir()
                                        && vl.getBlockState(tWood).isAir();
                                boolean tntCrackedAegis1 = vl.getBlockState(tAegis).is(io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK)
                                        && !io.github.landrcy.finlandia.block.AegisBlock.isShielded(vl.getBlockState(tAegis));
                                bwSess.detonateBedWarsBlast(vl, tntCenter, simPlayer, 3.8, 0.0, 0.0, false);
                                boolean tntExplodedAegis2 = vl.getBlockState(tAegis).isAir();
                                boolean rayBlastOk = fbShieldedByEndStone && tntDamagesEndStoneAndShieldsInner
                                        && tntBrokeBrambleFenceWood && tntCrackedAegis1 && tntExplodedAegis2;

                                // Clean up test cube
                                for (int rx = -3; rx <= 3; rx++) {
                                    for (int ry = -2; ry <= 2; ry++) {
                                        for (int rz = -3; rz <= 3; rz++) {
                                            BlockPos cp = rayBase.offset(rx, ry, rz);
                                            vl.setBlock(cp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                            bwArena.unmarkPlayerPlaced(cp);
                                        }
                                    }
                                }

                                defBlocksLiveOk = efOk && brOk && aeOk && rayBlastOk;
                                if (!defBlocksLiveOk) {
                                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Defense block detail: efOk={} (light={},fbImm={},p1={},p2={},p3={},shocked={},delta={},kb={}), brOk={} (fbImm={},slow={},brk={},fat={}), aeOk={} (init={},cracked={},brk2={}), rayBlastOk={} (fbEnd={},tntEnd={},tntBFW={},ae1={},ae2={})",
                                            efOk, efState.getLightEmission(), !FireballRules.isFireballDestructible(efState, true),
                                            ironBreakProg, ironAxeProg, ironShovelProg, shocked, shockDelta,
                                            String.format(java.util.Locale.ROOT, "%.2f", shockKb),
                                            brOk, !FireballRules.isFireballDestructible(brState, true), brSlowOk, brBreakAllowed, brFatigueOk,
                                            aeOk, aeInitShielded, aeCrackedNow, aeSecondBreak,
                                            rayBlastOk, fbShieldedByEndStone, tntDamagesEndStoneAndShieldsInner,
                                            tntBrokeBrambleFenceWood, tntCrackedAegis1, tntExplodedAegis2);
                                }
                                vl.setBlock(efPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                vl.setBlock(brPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                vl.setBlock(aePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                bwArena.unmarkPlayerPlaced(efPos);
                                bwArena.unmarkPlayerPlaced(brPos);
                                bwArena.unmarkPlayerPlaced(aePos);
                                simPlayer.removeAllEffects();
                                simPlayer.setHealth(20.0f);
                            }
                            if (!defOffersOk || !defBlocksLiveOk) {
                                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Defense blocks (Electric Fence / Bramble Brick / Aegis Block) failed! offers={}, live={}",
                                        defOffersOk, defBlocksLiveOk);
                                failedChecks++;
                            } else {
                                FinlandiaMod.LOGGER.info("[VERIFY-SIM] Bed Wars v5.6.19 Defense Blocks & 1352-Ray Blast Physics OK: ElectricFence(3x for 9g+16i,light11,2.0sIron,1heart+tinyKB), BrambleBrick(4x for 4Wood+8Ladders), AegisBlock(12x for 4g+12EndStone), Raycast(EndStone+Wood+Water shielding)");
                            }

                            // v5.6.19 Live Audit: Bouncy Ball (hand 3-bounce 0.5h + Bow faster 1h), Bouncy Bridge Egg (craft + ricochet bridge), Permanent Netherite Armor (6e+6d+6g+6i)
                            BlockPos bounceBox = bwArena.getCenter().offset(-14, 12, -14);
                            for (int bx = -3; bx <= 3; bx++) {
                                for (int by = -2; by <= 3; by++) {
                                    for (int bz = -3; bz <= 3; bz++) {
                                        boolean isWall = Math.abs(bx) == 3 || by == -2 || by == 3 || Math.abs(bz) == 3;
                                        vl.setBlock(bounceBox.offset(bx, by, bz),
                                                isWall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(),
                                                Block.UPDATE_ALL);
                                    }
                                }
                            }
                            simPlayer.teleportTo(vl, bounceBox.getX() + 0.5, bounceBox.getY() + 0.2, bounceBox.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
                            simPlayer.setYRot(0.0f);
                            simPlayer.setXRot(0.0f);
                            var handBall = io.github.landrcy.finlandia.core.BouncyBallHelper.launchHandThrown(vl, simPlayer, null, "finlandia_bw_entity");
                            double handSpeed = handBall.getDeltaMovement().length();
                            for (int t = 0; t < 80 && !handBall.isRemoved(); t++) {
                                handBall.tick();
                            }
                            boolean handBounceOk = handBall.getBounces() == 3 && handBall.isRemoved()
                                    && Math.abs(handBall.getConfiguredDamage() - 1.0f) < 0.01f
                                    && !handBall.isFromBow();

                            // Verify BouncyBallBowMixin: Bow detects Bouncy Ball as projectile, consumes 1, shoots faster 1-heart BouncyBallProjectile!
                            simPlayer.getInventory().clearContent();
                            ItemStack bowStack = new ItemStack(Items.BOW);
                            simPlayer.getInventory().setItem(0, bowStack);
                            simPlayer.getInventory().setItem(1, BedWarsShopCatalog.createBouncyBall(4));
                            simPlayer.getInventory().setSelectedSlot(0);
                            ItemStack foundAmmo = simPlayer.getProjectile(bowStack);
                            boolean bowDetectsBouncy = BedWarsShopCatalog.isBouncyBall(foundAmmo);
                            var bowBallDirect = io.github.landrcy.finlandia.core.BouncyBallHelper.launchBowShot(vl, simPlayer, 1.0f, null, "finlandia_bw_entity");
                            double bowSpeed = bowBallDirect.getDeltaMovement().length();
                            for (int t = 0; t < 80 && !bowBallDirect.isRemoved(); t++) {
                                bowBallDirect.tick();
                            }
                            boolean bowShootOk = bowDetectsBouncy
                                    && bowSpeed > handSpeed * 1.4
                                    && bowBallDirect.isFromBow()
                                    && Math.abs(bowBallDirect.getConfiguredDamage() - 2.0f) < 0.01f
                                    && bowBallDirect.getBounces() == 3
                                    && bowBallDirect.isRemoved();
                            // Also exercise actual BowItem#releaseUsing via BouncyBallBowMixin
                            bowStack.getItem().releaseUsing(bowStack, vl, simPlayer, bowStack.getUseDuration(simPlayer) - 20);
                            boolean bowMixinConsumed = simPlayer.getInventory().getItem(1).getCount() == 3;

                            // Verify Bouncy Bridge Egg crafting (2 Bridge Eggs + 2 Bouncy Balls) & bouncing wool trail via live onUseItem!
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, BedWarsShopCatalog.createBridgeEgg());
                            simPlayer.getInventory().setItem(2, BedWarsShopCatalog.createBridgeEgg());
                            simPlayer.getInventory().setItem(3, BedWarsShopCatalog.createBouncyBall(2));
                            boolean bbeCraftOk = BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.canAfford(simPlayer)
                                    && BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(2).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty();
                            // Verify Bouncy Bridge Egg phases cleanly through ANY wool color (white/red/blue wool wall) with 0 bounces on wool, then bounces off Stone behind it!
                            int woolWallZ = bounceBox.getZ() + 1;
                            for (int wy = -1; wy <= 2; wy++) {
                                for (int wx = -2; wx <= 2; wx++) {
                                    var wSt = (wx == 0) ? Blocks.WOOL.red().defaultBlockState()
                                            : (wx < 0 ? Blocks.WOOL.blue().defaultBlockState() : Blocks.WOOL.white().defaultBlockState());
                                    vl.setBlock(new BlockPos(bounceBox.getX() + wx, bounceBox.getY() + wy, woolWallZ), wSt, Block.UPDATE_ALL);
                                }
                            }
                            simPlayer.teleportTo(vl, bounceBox.getX() + 0.5, bounceBox.getY() + 0.2, bounceBox.getZ() - 1.0, Set.of(), 0.0f, 0.0f, true);
                            simPlayer.setYRot(0.0f);
                            simPlayer.setXRot(0.0f);
                            var bbeFlight = bwSess.getBridgeEggs().launchBouncy(
                                    vl, simPlayer, Blocks.WOOL.red().defaultBlockState(),
                                    (lvl, bp) -> lvl.getBlockState(bp).isAir(),
                                    bwArena::markPlayerPlaced, null, bounceBox.getY() - 5, "finlandia_bw_entity",
                                    BedWarsShopCatalog.createBouncyBridgeEgg(1));
                            var bbeEnt = bbeFlight != null ? vl.getEntity(bbeFlight.getEntityUuid()) : null;
                            boolean phasedThroughWool = false;
                            if (bbeEnt != null) {
                                for (int t = 0; t < 40 && bbeEnt.isAlive() && !bbeEnt.isRemoved(); t++) {
                                    bbeEnt.tick();
                                    if (!phasedThroughWool && bbeEnt.getZ() > woolWallZ + 1.0 && bbeFlight.getBounces() == 0) {
                                        phasedThroughWool = true;
                                    }
                                }
                            }
                            boolean bbeLiveOk = phasedThroughWool && bbeFlight != null && bbeFlight.getBounces() >= 1 && bbeFlight.getTotalBlocksPlaced() >= 1;
                            int bbeBounces = bbeFlight != null ? bbeFlight.getBounces() : -1;
                            int bbeBlocks = bbeFlight != null ? bbeFlight.getTotalBlocksPlaced() : -1;
                            bwSess.getBridgeEggs().clearAll(vl);

                            // Clean up bounce box
                            for (int bx = -3; bx <= 3; bx++) {
                                for (int by = -2; by <= 3; by++) {
                                    for (int bz = -3; bz <= 3; bz++) {
                                        BlockPos cp = bounceBox.offset(bx, by, bz);
                                        vl.setBlock(cp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                        bwArena.unmarkPlayerPlaced(cp);
                                    }
                                }
                            }

                            // Verify Permanent Netherite Armor (6e + 6d + 6g + 6i, unlocked after Diamond Armor, equips unbreakable Netherite leggings+boots)
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.EMERALD, 6));
                            simPlayer.getInventory().setItem(2, new ItemStack(Items.DIAMOND, 6));
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.GOLD_INGOT, 6));
                            simPlayer.getInventory().setItem(4, new ItemStack(Items.IRON_INGOT, 6));
                            boolean netheriteCostOk = BedWarsShopCatalog.NETHERITE_ARMOR.canAfford(simPlayer)
                                    && BedWarsShopCatalog.NETHERITE_ARMOR.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(2).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && simPlayer.getInventory().getItem(4).isEmpty();
                            boolean netheriteEquipOk = false;
                            if (psVoid != null) {
                                psVoid.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_NETHERITE);
                                var tState = new io.github.landrcy.finlandia.bedwars.BedWarsTeamState(psVoid.getTeam());
                                bwSess.equipTeamArmor(simPlayer, psVoid, tState);
                                ItemStack legs = simPlayer.getItemBySlot(EquipmentSlot.LEGS);
                                ItemStack feet = simPlayer.getItemBySlot(EquipmentSlot.FEET);
                                netheriteEquipOk = legs.is(Items.NETHERITE_LEGGINGS)
                                        && feet.is(Items.NETHERITE_BOOTS)
                                        && legs.has(DataComponents.UNBREAKABLE)
                                        && feet.has(DataComponents.UNBREAKABLE);
                            }

                            boolean v5619LiveOk = handBounceOk && bowShootOk && bowMixinConsumed
                                    && bbeCraftOk && bbeLiveOk && netheriteCostOk && netheriteEquipOk;
                            if (!v5619LiveOk) {
                                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] v5.6.19 Bouncy/Netherite live audit failed! handBounce={}, bowShoot={}, bowConsumed={}, bbeCraft={}, bbeLive={}(bounces={},blocks={}), nethCost={}, nethEquip={}",
                                        handBounceOk, bowShootOk, bowMixinConsumed, bbeCraftOk, bbeLiveOk,
                                        bbeBounces, bbeBlocks, netheriteCostOk, netheriteEquipOk);
                                failedChecks++;
                            } else {
                                FinlandiaMod.LOGGER.info("[VERIFY-SIM] Bed Wars v5.6.19 Bouncy/Netherite OK: BouncyBall(32x/1e,hand3bounces/0.5h,bowFaster/1h/3bounces), BouncyBridgeEgg(2Egg+2Ball,bounces={},blocks={}), NetheriteArmor(6e+6d+6g+6i,unbreakable)",
                                        bbeBounces, bbeBlocks);
                            }

                            // v5.6.20 Live Audit: Netherite Sword (2e+2d+2g+2i), Netherite Pickaxe & Axe (1e+2d+2g+2i), Team Chestplates (32 Diamonds, matches armor tier!)
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.EMERALD, 2));
                            simPlayer.getInventory().setItem(2, new ItemStack(Items.DIAMOND, 2));
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.GOLD_INGOT, 2));
                            simPlayer.getInventory().setItem(4, new ItemStack(Items.IRON_INGOT, 2));
                            boolean nethSwordCostOk = BedWarsShopCatalog.NETHERITE_SWORD.canAfford(simPlayer)
                                    && BedWarsShopCatalog.NETHERITE_SWORD.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(2).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && simPlayer.getInventory().getItem(4).isEmpty();

                            var nethPickSpec = BedWarsShopCatalog.nextPickaxeSpec(4).orElse(null);
                            var nethAxeSpec = BedWarsShopCatalog.nextAxeSpec(4).orElse(null);
                            simPlayer.getInventory().clearContent();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.EMERALD, 1));
                            simPlayer.getInventory().setItem(2, new ItemStack(Items.DIAMOND, 2));
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.GOLD_INGOT, 2));
                            simPlayer.getInventory().setItem(4, new ItemStack(Items.IRON_INGOT, 2));
                            boolean nethPickCostOk = nethPickSpec != null
                                    && nethPickSpec.canAfford(simPlayer)
                                    && nethPickSpec.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(2).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && simPlayer.getInventory().getItem(4).isEmpty();
                            simPlayer.getInventory().setItem(1, new ItemStack(Items.EMERALD, 1));
                            simPlayer.getInventory().setItem(2, new ItemStack(Items.DIAMOND, 2));
                            simPlayer.getInventory().setItem(3, new ItemStack(Items.GOLD_INGOT, 2));
                            simPlayer.getInventory().setItem(4, new ItemStack(Items.IRON_INGOT, 2));
                            boolean nethAxeCostOk = nethAxeSpec != null
                                    && nethAxeSpec.canAfford(simPlayer)
                                    && nethAxeSpec.consumeCost(simPlayer)
                                    && simPlayer.getInventory().getItem(1).isEmpty()
                                    && simPlayer.getInventory().getItem(2).isEmpty()
                                    && simPlayer.getInventory().getItem(3).isEmpty()
                                    && simPlayer.getInventory().getItem(4).isEmpty();

                            boolean nethToolsSyncOk = false;
                            boolean teamChestplatesOk = false;
                            if (psVoid != null) {
                                simPlayer.getInventory().clearContent();
                                psVoid.setPickaxeTier(5);
                                psVoid.setAxeTier(5);
                                bwSess.syncPlayerTools(simPlayer, psVoid);
                                boolean hasNethPick = false;
                                boolean hasNethAxe = false;
                                for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                                    ItemStack st = simPlayer.getInventory().getItem(i);
                                    if (st.is(Items.NETHERITE_PICKAXE) && st.has(DataComponents.UNBREAKABLE)) hasNethPick = true;
                                    if (st.is(Items.NETHERITE_AXE) && st.has(DataComponents.UNBREAKABLE)) hasNethAxe = true;
                                }
                                nethToolsSyncOk = hasNethPick && hasNethAxe;

                                // Verify Team Chestplates (32 Diamonds) equips matching chestplate for EVERY armor tier!
                                var chestTeam = new io.github.landrcy.finlandia.bedwars.BedWarsTeamState(psVoid.getTeam());
                                chestTeam.setProtectionLevel(2);
                                chestTeam.setTeamChestplates(false);
                                var psTest = new io.github.landrcy.finlandia.bedwars.BedWarsPlayerState(simPlayer.getUUID(), psVoid.getTeam());
                                psTest.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_DIAMOND);
                                bwSess.equipTeamArmor(simPlayer, psTest, chestTeam);
                                boolean leatherBefore = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE);

                                chestTeam.setTeamChestplates(true);
                                var psChain = new io.github.landrcy.finlandia.bedwars.BedWarsPlayerState(simPlayer.getUUID(), psVoid.getTeam());
                                psChain.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_CHAINMAIL);
                                bwSess.equipTeamArmor(simPlayer, psChain, chestTeam);
                                boolean chainChestOk = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.CHAINMAIL_CHESTPLATE);

                                var psIron = new io.github.landrcy.finlandia.bedwars.BedWarsPlayerState(simPlayer.getUUID(), psVoid.getTeam());
                                psIron.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_IRON);
                                bwSess.equipTeamArmor(simPlayer, psIron, chestTeam);
                                boolean ironChestOk = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE);

                                bwSess.equipTeamArmor(simPlayer, psTest, chestTeam);
                                boolean diaChestOk = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE);

                                var psNeth = new io.github.landrcy.finlandia.bedwars.BedWarsPlayerState(simPlayer.getUUID(), psVoid.getTeam());
                                psNeth.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_NETHERITE);
                                bwSess.equipTeamArmor(simPlayer, psNeth, chestTeam);
                                ItemStack nethChest = simPlayer.getItemBySlot(EquipmentSlot.CHEST);
                                boolean nethChestOk = nethChest.is(Items.NETHERITE_CHESTPLATE)
                                        && nethChest.has(DataComponents.UNBREAKABLE)
                                        && nethChest.getEnchantments().getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION)) == 2;

                                teamChestplatesOk = leatherBefore && chainChestOk && ironChestOk && diaChestOk && nethChestOk
                                        && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.TEAM_CHESTPLATES_COST == 32;
                            }

                            boolean v5620LiveOk = nethSwordCostOk && nethPickCostOk && nethAxeCostOk
                                    && nethToolsSyncOk && teamChestplatesOk;
                            if (!v5620LiveOk) {
                                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] v5.6.20 Netherite Sword/Tools & Team Chestplates audit failed! swordCost={}, pickCost={}, axeCost={}, toolsSync={}, teamChestplates={}",
                                        nethSwordCostOk, nethPickCostOk, nethAxeCostOk, nethToolsSyncOk, teamChestplatesOk);
                                failedChecks++;
                            } else {
                                FinlandiaMod.LOGGER.info("[VERIFY-SIM] Bed Wars v5.6.20 Netherite Sword/Tools & Team Chestplates OK: NethSword(2e+2d+2g+2i), NethPick/Axe(1e+2d+2g+2i,EffIV), TeamChestplates(32d,Chain/Iron/Dia/Neth+Prot)");
                            }

                            bwSess.getPopUpTowers().clearAll();
                            bwSess.getFrozenIce().clearAll(vl, bwArena);
                            bwSess.getMobs().clearAll(vl);
                        }
                        boolean bwBridgeEggOk = bwBridgeOfferOk
                                && bwBridgeTicksLived == 18
                                && bwBridgeTicksPlaced == 18
                                && bwBridgeBlocks >= 36
                                && bwBridgeGaps == 0
                                && bwBridgeAllMarked;

                        boolean bwFbRulesOk = FireballRules.isFireballDestructible(Blocks.WOOL.white().defaultBlockState(), true)
                                && FireballRules.isFireballDestructible(Blocks.OAK_PLANKS.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.END_STONE.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.TERRACOTTA.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.GLASS.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.OBSIDIAN.defaultBlockState(), true);
                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] Bed Wars v5.6.8 checks: permDay(tick={})={}, specialOnly(17)={}, util(11)={}, nearArena={}, readyToggled={}, modes8={}, duel1v1(Ruins+Lighthouse+Temple+Sakura)={}, genScaleSplit={}, party={}, playerFinder(3em,enemyOnly)={}, windCharge={}, lungeSpear={}, fireStick(fa={})={}, kbSticks12(80i/20g,noKB3)={}, noInfSatZeroHunger={}, mace={}, trident(badge={})={}, lightning(strike={})={}, berserkPot(instDmg2={},wrap={})={}, pools(speed3d,haste1d+stack)={}, decayGrate(74t,item={},live={},pause={},crackPkts=+{})={}, sonicBoom(4em,item={},zoom={},cleared={},cd20s={},dmg={},kb={},wallBlocked={},farSafe={},live={})={}, slapFish(kb4,dur7,used1={})={}, voidDropBlocked(high={},em={},groundOk={})={}, bridgeEgg(1em,ticks={}/{},blks={},gaps={},marked={})={}, popUpTower(24i)={}, sponge(4x3g)={}, magicMilk(4g,30s)={}, dreamDefender(120i,120s)={}, bedbug(40i,15s)={}, turret(5g,40s,helmet,80t)={}, voidTotem(2em,baseTP,-1heart/save)={}, frozenFb(1fb+2d,iceCrack+instaMine+slow2)={}, ridePearl(1ep+1d,ride+0dmg+iconTags)={}, masterTool(5em,pick+axe+shovel+shears)={}, fbRules={}",
                                dayTick, permanentDayOk, specialOnlyOk, (utilityOffers.size() == 11), nearBw, toggled, gameModesOk, duel1v1Ok,
                                genScaleSplitOk, partyOk, playerFinderLiveOk, windChargeOk, spearOk,
                                fireAspectLvl, fireStickOk, kbSticksOk, zeroHungerOk, maceOk, badgeTagOk, tridentOk,
                                lightningStrikeOk, (lightningItemOk && lightningStrikeOk),
                                hasInstDmg2, tooltipWrapOk, strengthPotOk, baseUpgradesOk,
                                decayItemOk, decayLiveOk, dgPauseOk, crackPktsDelta, (decayItemOk && decayLiveOk),
                                sonicItemOk, sonicZoomOk, sonicZoomCleared, sonicCooldownOk,
                                String.format(java.util.Locale.ROOT, "%.1f", nearDmgDealt),
                                String.format(java.util.Locale.ROOT, "%.2f", nearKbMag),
                                sonicWallBlocked, sonicFarSafe, sonicLiveOk, (sonicItemOk && sonicLiveOk),
                                slapDurLost, slapFishOk,
                                voidDetectedHigh, emeraldsAfterVoidDrop, groundAllowsDrop, voidDropBlockedOk,
                                bwBridgeTicksPlaced, bwBridgeTicksLived, bwBridgeBlocks, bwBridgeGaps, bwBridgeAllMarked, bwBridgeEggOk,
                                bwPopUpTowerOk, bwSpongeOk, bwMagicMilkOk, bwDreamDefenderOk, bwBedbugOk,
                                bwTurretOk, bwVoidTotemOk, bwFrozenFireballOk, bwRidePearlOk, bwMasterToolOk,
                                bwFbRulesOk);
                        if (!permanentDayOk || !specialOnlyOk || utilityOffers.size() != 11 || !nearBw || !toggled || !gameModesOk || !duel1v1Ok
                                || !genScaleSplitOk || !partyOk || !playerFinderLiveOk || !windChargeOk || !spearOk
                                || !fireStickOk || !kbSticksOk || !zeroHungerOk || !maceOk || !tridentOk || !lightningItemOk
                                || !lightningStrikeOk || !strengthPotOk || !baseUpgradesOk || !decayItemOk
                                || !decayLiveOk || !sonicItemOk || !sonicLiveOk || !slapFishOk || !voidDropBlockedOk
                                || !bwBridgeEggOk || !bwPopUpTowerOk || !bwSpongeOk || !bwMagicMilkOk
                                || !bwDreamDefenderOk || !bwBedbugOk || !bwTurretOk || !bwVoidTotemOk
                                || !bwFrozenFireballOk || !bwRidePearlOk || !bwMasterToolOk || !bwFbRulesOk) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Bed Wars v5.6.8 checks failed!");
                            failedChecks++;
                        }
                    } else {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Failed to spawn Sonic Boom/Slap Fish test targets!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "ffa", 31);
                    transition(Stage.FFA_JOIN);
                }
            }
            case FFA_JOIN -> {
                ServerLevel ffaLevel = server.getLevel(FinlandiaWorlds.FFA_DIMENSION);
                ChunkPos sp = chunkOf(io.github.landrcy.finlandia.ffa.FfaGame.LOBBY_CENTER);
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("FFA", ffaLevel, sp);
                    var ffa = FinlandiaMod.getArcadeManager().getFfaGame();
                    boolean inKitLobby = ffa.getPhase(simPlayer.getUUID()) == io.github.landrcy.finlandia.ffa.FfaGame.Phase.KIT_LOBBY
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
                    boolean bossBarSent = conn.bossBarPackets > 0;

                    // 1. Verify NO command / barrier / debug / spawn-egg / nested shulker items allowed in Creative Lobby!
                    ItemStack badShulker = new ItemStack(Items.SHULKER_BOX);
                    badShulker.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(
                            List.of(new ItemStack(Items.STRUCTURE_BLOCK))));
                    simPlayer.getInventory().setItem(10, new ItemStack(Items.COMMAND_BLOCK));
                    simPlayer.getInventory().setItem(11, new ItemStack(Items.BARRIER));
                    simPlayer.getInventory().setItem(12, new ItemStack(Items.DEBUG_STICK));
                    simPlayer.getInventory().setItem(13, new ItemStack(Items.ZOMBIE_SPAWN_EGG));
                    simPlayer.getInventory().setItem(14, badShulker);
                    int strippedCount = io.github.landrcy.finlandia.ffa.FfaKitSanitizer.sanitizePlayer(simPlayer, false);
                    boolean sanitizerOk = strippedCount == 5
                            && simPlayer.getInventory().getItem(10).isEmpty()
                            && simPlayer.getInventory().getItem(11).isEmpty()
                            && simPlayer.getInventory().getItem(12).isEmpty()
                            && simPlayer.getInventory().getItem(13).isEmpty()
                            && simPlayer.getInventory().getItem(14).isEmpty();

                    // 2. Verify non-OP /enchant, /ench, and /ffa enchant ALL work inside FFA Kit-Builder Lobby!
                    simPlayer.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
                    simPlayer.getInventory().setItem(5, new ItemStack(Items.WIND_CHARGE, 64));
                    simPlayer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                    simPlayer.getInventory().setSelectedSlot(0);
                    CommandSourceStack nonOpSrc = simPlayer.createCommandSourceStack();
                    server.getCommands().performPrefixedCommand(nonOpSrc, "enchant minecraft:sharpness 5");
                    server.getCommands().performPrefixedCommand(nonOpSrc, "ench minecraft:fire_aspect 2");
                    server.getCommands().performPrefixedCommand(nonOpSrc, "ffa enchant minecraft:unbreaking 3");
                    var enchReg = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    ItemStack enchantedSword = simPlayer.getInventory().getItem(0);
                    int sharpLvl = enchantedSword.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
                    int fireLvl = enchantedSword.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT));
                    int unbLvl = enchantedSword.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING));
                    boolean enchantCmdsOk = sharpLvl == 5 && fireLvl == 2 && unbLvl == 3;

                    // 3. Verify 16x16 (256-chunk = 256x256) pure-void Overworld cutout with PURE OPEN VOID immediately outside (NO walls)!
                    var arena1 = ffa.getCurrentArena();
                    boolean ffaVoidGenOk = ffaLevel != null
                            && ffaLevel.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource;
                    boolean arena256ChunksOk = arena1 != null
                            && arena1.getChunks().size() == 256
                            && io.github.landrcy.finlandia.ffa.FfaGame.ROTATION_INTERVAL_SECONDS == 600;
                    boolean interiorTerrainOk = false;
                    boolean pureOpenVoidEdgeOk = false;
                    int midSurfY = -64;
                    String midBlockName = "none";
                    if (arena1 != null && ffaLevel != null) {
                        int cxMid = (int) arena1.centerX();
                        int czMid = (int) arena1.centerZ();
                        var midChunk = ffaLevel.getChunk(cxMid >> 4, czMid >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                        int surfY = midChunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cxMid & 15, czMid & 15) + 1;
                        midSurfY = surfY;
                        var topSolid = midChunk.getBlockState(new BlockPos(cxMid, surfY - 1, czMid));
                        midBlockName = topSolid.getBlock().getName().getString();
                        interiorTerrainOk = surfY > ffaLevel.getMinY() + 10 && !topSolid.isAir();

                        // Immediately outside the 16x16 chunk cutout (minBlockX-1, maxBlockX+1, minBlockZ-1, maxBlockZ+1) MUST BE PURE AIR VOID (NO walls!)
                        int testY = Math.max(64, surfY);
                        boolean noWallsAtEdge = ffaLevel.getBlockState(new BlockPos(arena1.minBlockX() - 1, testY, czMid)).isAir()
                                && ffaLevel.getBlockState(new BlockPos(arena1.maxBlockX() + 1, testY, czMid)).isAir()
                                && ffaLevel.getBlockState(new BlockPos(cxMid, testY, arena1.minBlockZ() - 1)).isAir()
                                && ffaLevel.getBlockState(new BlockPos(cxMid, testY, arena1.maxBlockZ() + 1)).isAir();

                        boolean pureVoidOutside = true;
                        for (int vy : new int[]{-60, 0, 60, testY, 120}) {
                            if (!ffaLevel.getBlockState(new BlockPos(arena1.minBlockX() - 1, vy, czMid)).isAir()
                                    || !ffaLevel.getBlockState(new BlockPos(arena1.maxBlockX() + 1, vy, czMid)).isAir()
                                    || !ffaLevel.getBlockState(new BlockPos(cxMid, vy, arena1.minBlockZ() - 1)).isAir()
                                    || !ffaLevel.getBlockState(new BlockPos(cxMid, vy, arena1.maxBlockZ() + 1)).isAir()) {
                                pureVoidOutside = false;
                            }
                        }
                        var outerChunk = ffaLevel.getChunk(arena1.originChunkX() - 1, arena1.originChunkZ());
                        for (var sec : outerChunk.getSections()) {
                            if (sec != null && !sec.hasOnlyAir()) {
                                pureVoidOutside = false;
                            }
                        }
                        pureOpenVoidEdgeOk = noWallsAtEdge && pureVoidOutside;
                    }

                    // 4. Verify Elytra Sky-Drop: high in sky, Survival, Unbreakable Elytra equipped, empty mainhand, 100% INVINCIBLE in sky!
                    boolean dropped = ffa.dropIntoArena(simPlayer, server);
                    boolean skyPhaseOk = dropped
                            && ffa.getPhase(simPlayer.getUUID()) == io.github.landrcy.finlandia.ffa.FfaGame.Phase.SKY_DROPPING
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.UNBREAKABLE)
                            && simPlayer.getMainHandItem().isEmpty()
                            && arena1 != null && simPlayer.getY() >= arena1.maxSurfaceY() + 30;
                    boolean skyInvincibleOk = !ffa.onAllowDamage(simPlayer, ffaLevel.damageSources().fall(), 20.0f)
                            && !ffa.onAllowDamage(simPlayer, ffaLevel.damageSources().generic(), 20.0f);

                    // 5. Verify Landing equips saved UNBREAKABLE Custom Kit + Infinite Wind Charges + Kill-Only Totem Refresh!
                    boolean landed = ffa.completeSkyLandingForTest(simPlayer);
                    ItemStack landedSword = simPlayer.getInventory().getItem(0);
                    ItemStack landedChest = simPlayer.getItemBySlot(EquipmentSlot.CHEST);
                    ItemStack landedHelm = simPlayer.getItemBySlot(EquipmentSlot.HEAD);
                    ItemStack landedLegs = simPlayer.getItemBySlot(EquipmentSlot.LEGS);
                    ItemStack landedBoots = simPlayer.getItemBySlot(EquipmentSlot.FEET);
                    boolean unbreakableGearOk = landedSword.has(DataComponents.UNBREAKABLE)
                            && landedHelm.has(DataComponents.UNBREAKABLE)
                            && landedChest.has(DataComponents.UNBREAKABLE)
                            && landedLegs.has(DataComponents.UNBREAKABLE)
                            && landedBoots.has(DataComponents.UNBREAKABLE);
                    boolean landedKitOk = landed && unbreakableGearOk
                            && ffa.getPhase(simPlayer.getUUID()) == io.github.landrcy.finlandia.ffa.FfaGame.Phase.FIGHTING
                            && landedChest.is(Items.DIAMOND_CHESTPLATE)
                            && landedSword.is(Items.DIAMOND_SWORD)
                            && simPlayer.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.TOTEM_OF_UNDYING)
                            && landedSword.getEnchantments().getLevel(
                                    enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)) == 5
                            && landedSword.getEnchantments().getLevel(
                                    enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT)) == 2
                            && landedSword.getEnchantments().getLevel(
                                    enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)) == 3;

                    // 5b. Spend 10 Wind Charges & pop Offhand Totem -> Wind Charges auto-refill to 64, Totem stays EMPTY until kill!
                    simPlayer.getInventory().getItem(5).setCount(54);
                    simPlayer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    ffa.tick(server);
                    ffa.tick(server);
                    boolean windChargesRefilled = simPlayer.getInventory().getItem(5).is(Items.WIND_CHARGE)
                            && simPlayer.getInventory().getItem(5).getCount() == 64;
                    boolean totemStayedEmptyBeforeKill = simPlayer.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty();
                    int refreshedTotems = ffa.grantKillRewardForTest(simPlayer);
                    boolean totemRefreshedOnKill = refreshedTotems >= 1
                            && simPlayer.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.TOTEM_OF_UNDYING);
                    boolean infiniteStacksAndKillTotemOk = windChargesRefilled && totemStayedEmptyBeforeKill && totemRefreshedOnKill;

                    // 5c. Verify 50-block open-void buffer (safe at 25b out, Wither 2s = 40t at 55b out)!
                    boolean voidWitherZoneOk = false;
                    if (arena1 != null) {
                        double safeY = arena1.maxSurfaceY() + 12.0;
                        simPlayer.removeEffect(MobEffects.WITHER);
                        simPlayer.setPos(arena1.minBlockX() - 25.5, safeY, arena1.centerZ());
                        ffa.tick(server);
                        ffa.tick(server);
                        boolean safeAt25Out = !simPlayer.hasEffect(MobEffects.WITHER);

                        simPlayer.setPos(arena1.minBlockX() - 55.5, safeY, arena1.centerZ());
                        ffa.tick(server);
                        var witherEff = simPlayer.getEffect(MobEffects.WITHER);
                        boolean witherAt55Out = witherEff != null && witherEff.getDuration() >= 38 && witherEff.getDuration() <= 40;

                        simPlayer.setPos(arena1.centerX(), safeY, arena1.centerZ());
                        simPlayer.removeEffect(MobEffects.WITHER);
                        voidWitherZoneOk = safeAt25Out && witherAt55Out;
                    }

                    // 6. Verify 10-minute chunk rotation copies 256 BRAND-NEW random Overworld chunks into the void cutout & re-drops active fighters with Elytra!
                    var arena2 = ffa.rotateArenaSlice(ffaLevel, server, true);
                    boolean rotationOk = arena1 != null && arena2 != null
                            && arena2.rotationNumber() == arena1.rotationNumber() + 1
                            && arena2.getChunks().size() == 256
                            && (arena2.sourceOriginChunkX() != arena1.sourceOriginChunkX()
                                    || arena2.sourceOriginChunkZ() != arena1.sourceOriginChunkZ())
                            && ffa.getPhase(simPlayer.getUUID()) == io.github.landrcy.finlandia.ffa.FfaGame.Phase.SKY_DROPPING
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] FFA v5.4.0 LIVE => kitLobby(creative)={}, bossBar={}, sanitizer(stripped={})={}, enchantCmds(s={},fa={},u={})={}, voidGen={}, arena256Chunks={}, interiorTerrain(y={},blk={})={}, pureOpenVoidNoWalls={}, skyDrop(elytra,y={})={}, skyInvincible={}, landedUnbreakableKit={}, infWind+killTotem(wc={},noAutoTotem={},killTotem={})={}, void50bWither2s={}, rotate16x16(src1=({},{}),src2=({},{}))={}",
                            inKitLobby, bossBarSent, strippedCount, sanitizerOk,
                            sharpLvl, fireLvl, unbLvl, enchantCmdsOk,
                            ffaVoidGenOk, arena256ChunksOk, midSurfY, midBlockName, interiorTerrainOk, pureOpenVoidEdgeOk,
                            String.format(java.util.Locale.ROOT, "%.1f", simPlayer.getY()),
                            skyPhaseOk, skyInvincibleOk, landedKitOk,
                            windChargesRefilled, totemStayedEmptyBeforeKill, totemRefreshedOnKill, infiniteStacksAndKillTotemOk,
                            voidWitherZoneOk,
                            arena1 != null ? arena1.sourceOriginChunkX() : 0, arena1 != null ? arena1.sourceOriginChunkZ() : 0,
                            arena2 != null ? arena2.sourceOriginChunkX() : 0, arena2 != null ? arena2.sourceOriginChunkZ() : 0,
                            rotationOk);

                    if (!inKitLobby || !bossBarSent || !sanitizerOk || !enchantCmdsOk || !ffaVoidGenOk
                            || !arena256ChunksOk || !interiorTerrainOk || !pureOpenVoidEdgeOk
                            || !skyPhaseOk || !skyInvincibleOk || !landedKitOk || !infiniteStacksAndKillTotemOk
                            || !voidWitherZoneOk || !rotationOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] FFA v5.4.0 LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "pit", 33);
                    transition(Stage.THE_PIT_JOIN);
                }
            }
            case THE_PIT_JOIN -> {
                var pit = FinlandiaMod.getArcadeManager().getPitGame();
                ServerLevel pitLevel = pit.resolveLevel(server);
                BlockPos pc = pit.resolveCenter(pitLevel);
                ChunkPos sp = chunkOf(pc);
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("The Pit (Gladiator Ring)", pitLevel, sp);
                    UUID uid = simPlayer.getUUID();
                    boolean inSkyDome = pit.isInSkyDome(uid);
                    boolean skyDomeSafe = !pit.onAllowDamage(simPlayer, pitLevel.damageSources().generic(), 10.0f);
                    boolean starterUnbreakable = simPlayer.getInventory().getItem(0).is(Items.IRON_SWORD)
                            && simPlayer.getInventory().getItem(0).has(DataComponents.UNBREAKABLE)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.UNBREAKABLE);

                    // Verify all 3 Sky-Dome NPCs (Shop, Perks, Menu) exist & open their interactive GUIs!
                    AABB pitNpcBox = new AABB(pc.getX() - 25, pc.getY() + 25, pc.getZ() - 25,
                            pc.getX() + 25, pc.getY() + 55, pc.getZ() + 25);
                    var shopNpcs = pitLevel.getEntities((net.minecraft.world.entity.Entity) null, pitNpcBox,
                            e -> e.entityTags().contains(io.github.landrcy.finlandia.pit.PitArenaBuilder.NPC_SHOP_TAG));
                    var perkNpcs = pitLevel.getEntities((net.minecraft.world.entity.Entity) null, pitNpcBox,
                            e -> e.entityTags().contains(io.github.landrcy.finlandia.pit.PitArenaBuilder.NPC_PERKS_TAG));
                    var menuNpcs = pitLevel.getEntities((net.minecraft.world.entity.Entity) null, pitNpcBox,
                            e -> e.entityTags().contains(io.github.landrcy.finlandia.pit.PitArenaBuilder.NPC_MENU_TAG));
                    boolean npcsAliveOk = shopNpcs.size() == 1 && perkNpcs.size() == 1 && menuNpcs.size() == 1;
                    boolean npcClicksOk = false;
                    if (npcsAliveOk) {
                        pit.onUseEntity(simPlayer, shopNpcs.get(0));
                        boolean openedShop = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.pit.PitShopMenu;
                        simPlayer.closeContainer();
                        pit.onUseEntity(simPlayer, perkNpcs.get(0));
                        boolean openedPerks = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.pit.PitPerksMenu;
                        simPlayer.closeContainer();
                        npcClicksOk = openedShop && openedPerks;
                    }

                    // Drop through Central Oculus -> automatic Slow Falling!
                    int domeY = pc.getY() + io.github.landrcy.finlandia.pit.PitArenaBuilder.DOME_OFFSET_Y;
                    simPlayer.setPos(pc.getX() + 0.5, domeY - 2.0, pc.getZ() + 0.5);
                    simPlayer.setOnGround(false);
                    pit.tick(server);
                    boolean slowFallOnDrop = !pit.isInSkyDome(uid)
                            && pit.isSlowFallingDrop(uid)
                            && simPlayer.hasEffect(MobEffects.SLOW_FALLING);

                    // Touch down on Sandy Pit floor -> Slow Falling clears!
                    simPlayer.setPos(pc.getX() + 0.5, pc.getY() + 1.0, pc.getZ() + 0.5);
                    simPlayer.setOnGround(true);
                    pit.tick(server);
                    boolean landedInPit = !pit.isSlowFallingDrop(uid) && !simPlayer.hasEffect(MobEffects.SLOW_FALLING);

                    // Kill reward (+25g + 50g bounty = +75g) + Golden Heads perk INSTANTLY pops GHead on kill (no item drop)!
                    simPlayer.removeAllEffects();
                    int goldBefore = pit.getGold(uid);
                    pit.grantKillRewardForTest(simPlayer, 50);
                    boolean killGoldOk = pit.getGold(uid) == goldBefore + 75 && pit.getKillStreak(uid) == 1;
                    boolean gheadItemDropped = false;
                    for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                        if (io.github.landrcy.finlandia.pit.PitGame.isGoldenHead(simPlayer.getInventory().getItem(i))) {
                            gheadItemDropped = true;
                            break;
                        }
                    }
                    boolean gheadAutoPoppedOk = !gheadItemDropped
                            && simPlayer.hasEffect(MobEffects.REGENERATION)
                            && simPlayer.hasEffect(MobEffects.ABSORPTION)
                            && simPlayer.hasEffect(MobEffects.SPEED);
                    // Also verify shop-bought Golden Head still works on right-click!
                    simPlayer.removeAllEffects();
                    simPlayer.getInventory().setItem(4, io.github.landrcy.finlandia.pit.PitGame.createGoldenHead());
                    simPlayer.getInventory().setSelectedSlot(4);
                    pit.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                    boolean goldenHeadEatOk = gheadAutoPoppedOk
                            && simPlayer.getInventory().getItem(4).isEmpty()
                            && simPlayer.hasEffect(MobEffects.REGENERATION)
                            && simPlayer.hasEffect(MobEffects.ABSORPTION)
                            && simPlayer.hasEffect(MobEffects.SPEED);

                    // Pit Shop purchase (Golden Apple x2 = 40g) + Pit Perk unlock (Safety First = 120g)!
                    var gappleOffer = io.github.landrcy.finlandia.pit.PitShopMenu.OFFERS.stream()
                            .filter(o -> "gapple".equals(o.id())).findFirst().orElseThrow();
                    int goldBeforeShop = pit.getGold(uid);
                    boolean shopPurchaseOk = pit.purchaseShopOffer(simPlayer, gappleOffer)
                            && pit.getGold(uid) == goldBeforeShop - gappleOffer.goldCost();
                    boolean perkUnlockOk = pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.SAFETY_FIRST)
                            && pit.hasUnlockedPerk(uid, io.github.landrcy.finlandia.pit.PitPerk.SAFETY_FIRST)
                            && pit.hasActivePerk(uid, io.github.landrcy.finlandia.pit.PitPerk.SAFETY_FIRST);

                    // v5.6.10: Expanded Shop (26 offers) + 14 Perks + /pit spawn 10s stand-still warp keeping all gear!
                    boolean catalogExpandedOk = io.github.landrcy.finlandia.pit.PitPerk.values().length == 14
                            && io.github.landrcy.finlandia.pit.PitShopMenu.OFFERS.size() == 26;
                    pit.adminAddGold(simPlayer, 1500);
                    var sharpOffer = io.github.landrcy.finlandia.pit.PitShopMenu.OFFERS.stream()
                            .filter(o -> "sharp_diamond_sword".equals(o.id())).findFirst().orElseThrow();
                    var pearlOffer = io.github.landrcy.finlandia.pit.PitShopMenu.OFFERS.stream()
                            .filter(o -> "ender_pearl".equals(o.id())).findFirst().orElseThrow();
                    var speedPotOffer = io.github.landrcy.finlandia.pit.PitShopMenu.OFFERS.stream()
                            .filter(o -> "speed_pot".equals(o.id())).findFirst().orElseThrow();
                    var sharpReg = pitLevel.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    boolean newShopBuysOk = pit.purchaseShopOffer(simPlayer, sharpOffer)
                            && pit.purchaseShopOffer(simPlayer, pearlOffer)
                            && pit.purchaseShopOffer(simPlayer, speedPotOffer)
                            && simPlayer.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
                            && simPlayer.getInventory().getItem(0).getEnchantments().getLevel(
                                    sharpReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)) == 1;

                    // Test 1: /pit spawn cancels immediately on movement (> 0.35 blocks)
                    simPlayer.setPos(pc.getX() + 0.5, pc.getY() + 1.0, pc.getZ() + 0.5);
                    boolean startedSpawn1 = pit.respawnCommand(simPlayer, server) && pit.isSpawnChanneling(uid);
                    simPlayer.setPos(pc.getX() + 2.0, pc.getY() + 1.0, pc.getZ() + 0.5);
                    pit.tick(server);
                    boolean spawnCancelOnMoveOk = startedSpawn1 && !pit.isSpawnChanneling(uid) && !pit.isInSkyDome(uid);

                    // Test 2: /pit spawn cancels immediately when hit/damaged
                    boolean startedSpawn2 = pit.respawnCommand(simPlayer, server) && pit.isSpawnChanneling(uid);
                    pit.onAllowDamage(simPlayer, pitLevel.damageSources().generic(), 2.0f);
                    boolean spawnCancelOnHitOk = startedSpawn2 && !pit.isSpawnChanneling(uid) && !pit.isInSkyDome(uid);

                    // Test 3: /pit spawn succeeds after 200 stationary unhit ticks & KEEPS ALL PURCHASED GEAR!
                    boolean startedSpawn3 = pit.respawnCommand(simPlayer, server)
                            && pit.getSpawnChannelTicks(uid) == io.github.landrcy.finlandia.pit.PitGame.SPAWN_CHANNEL_TICKS;
                    for (int t = 0; t < io.github.landrcy.finlandia.pit.PitGame.SPAWN_CHANNEL_TICKS; t++) {
                        pit.tick(server);
                    }
                    boolean hasPearlsAfterSpawn = false;
                    for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
                        if (simPlayer.getInventory().getItem(i).is(Items.ENDER_PEARL)) {
                            hasPearlsAfterSpawn = true;
                            break;
                        }
                    }
                    boolean spawnKeepsGearOk = startedSpawn3
                            && pit.isInSkyDome(uid)
                            && !pit.isSpawnChanneling(uid)
                            && simPlayer.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
                            && simPlayer.getInventory().getItem(0).getEnchantments().getLevel(
                                    sharpReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)) == 1
                            && hasPearlsAfterSpawn;

                    // Test 4: New perks live effects (Juggernaut +4 Max HP, Fireproof Fire Resistance, Bounty Hunter + Dirty)
                    pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.GOLDEN_HEADS); // unequip 1
                    pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.SAFETY_FIRST); // unequip 2
                    boolean juggOk = pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.JUGGERNAUT)
                            && simPlayer.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) != null
                            && Math.abs(simPlayer.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getBaseValue() - 24.0) < 0.01;
                    boolean fireproofUnlock = pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.FIREPROOF);
                    boolean dirtyUnlock = pit.toggleOrUnlockPerk(simPlayer, io.github.landrcy.finlandia.pit.PitPerk.DIRTY);
                    for (int t = 0; t < 20; t++) {
                        pit.tick(server);
                    }
                    boolean fireproofOk = fireproofUnlock && simPlayer.hasEffect(MobEffects.FIRE_RESISTANCE);
                    pit.grantKillRewardForTest(simPlayer, 0);
                    boolean dirtyOk = dirtyUnlock && simPlayer.hasEffect(MobEffects.RESISTANCE);

                    // Test 5 (v5.6.23): Permanent Pit Gear Upgrades (Sword -> Netherite Sharp II, Chestplate -> Netherite Prot II, Axe -> Netherite, persisted on respawn!)
                    pit.adminAddGold(simPlayer, 10000);
                    boolean upgSwordAll = true;
                    for (int i = 0; i < io.github.landrcy.finlandia.pit.PitGearUpgrade.SWORD.getMaxTier(); i++) {
                        upgSwordAll &= pit.purchaseGearUpgrade(simPlayer, io.github.landrcy.finlandia.pit.PitGearUpgrade.SWORD);
                    }
                    boolean upgChestAll = true;
                    for (int i = 0; i < io.github.landrcy.finlandia.pit.PitGearUpgrade.CHESTPLATE.getMaxTier(); i++) {
                        upgChestAll &= pit.purchaseGearUpgrade(simPlayer, io.github.landrcy.finlandia.pit.PitGearUpgrade.CHESTPLATE);
                    }
                    boolean upgAxeAll = true;
                    for (int i = 0; i < io.github.landrcy.finlandia.pit.PitGearUpgrade.AXE.getMaxTier(); i++) {
                        upgAxeAll &= pit.purchaseGearUpgrade(simPlayer, io.github.landrcy.finlandia.pit.PitGearUpgrade.AXE);
                    }
                    boolean upgOpenMenuOk = false;
                    pit.openUpgrades(simPlayer);
                    upgOpenMenuOk = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.pit.PitShopMenu;
                    simPlayer.closeContainer();
                    // Respawn starter kit must keep ALL permanent Gear Upgrades!
                    pit.equipStarterPitGear(simPlayer);
                    ItemStack respawnSword = simPlayer.getInventory().getItem(0);
                    ItemStack respawnAxe = simPlayer.getInventory().getItem(2);
                    ItemStack respawnChest = simPlayer.getItemBySlot(EquipmentSlot.CHEST);
                    boolean gearUpgradesOk = upgSwordAll && upgChestAll && upgAxeAll && upgOpenMenuOk
                            && respawnSword.is(Items.NETHERITE_SWORD)
                            && respawnSword.getEnchantments().getLevel(
                                    sharpReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)) == 2
                            && respawnAxe.is(Items.NETHERITE_AXE)
                            && respawnChest.is(Items.NETHERITE_CHESTPLATE)
                            && respawnChest.getEnchantments().getLevel(
                                    sharpReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION)) == 2;

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] THE PIT (Gladiator Ring) LIVE => dim={}, skyDomeSafe={}, npcs(shop={},perks={},menu={},clicks={})={}, unbreakableStarter={}, slowFallDrop={}, landedPit={}, kill+bountyGold={}, goldenHeadAutoPop={}, shopBuy={}, perkUnlock={}, expanded14x26={}, newShopBuys={}, spawnMoveCancel={}, spawnHitCancel={}, spawnKeepGear={}, jugg24hp={}, fireproof={}, dirtyRes={}, gearUpgrades={}",
                            pitLevel.dimension().identifier(), (inSkyDome && skyDomeSafe),
                            shopNpcs.size(), perkNpcs.size(), menuNpcs.size(), npcClicksOk, (npcsAliveOk && npcClicksOk),
                            starterUnbreakable, slowFallOnDrop, landedInPit, killGoldOk, goldenHeadEatOk, shopPurchaseOk, perkUnlockOk,
                            catalogExpandedOk, newShopBuysOk, spawnCancelOnMoveOk, spawnCancelOnHitOk, spawnKeepsGearOk,
                            juggOk, fireproofOk, dirtyOk, gearUpgradesOk);

                    if (!inSkyDome || !skyDomeSafe || !npcsAliveOk || !npcClicksOk || !starterUnbreakable
                            || !slowFallOnDrop || !landedInPit || !killGoldOk || !goldenHeadEatOk
                            || !shopPurchaseOk || !perkUnlockOk || !catalogExpandedOk || !newShopBuysOk
                            || !spawnCancelOnMoveOk || !spawnCancelOnHitOk || !spawnKeepsGearOk
                            || !juggOk || !fireproofOk || !dirtyOk || !gearUpgradesOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] THE PIT LIVE verification failed!");
                        failedChecks++;
                    }

                    clickMenuSlot(server, "advancementhunters", 27);
                    transition(Stage.ADV_HUNTERS_JOIN);
                }
            }
            case ADV_HUNTERS_JOIN -> {
                ServerLevel vl = FinlandiaWorlds.getVoidLevel(server);
                ChunkPos sp = chunkOf(FinlandiaWorlds.ADV_LOBBY_CENTER);
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Advancement Hunters Lobby", vl, sp);
                    var adv = FinlandiaMod.getArcadeManager().getAdvancementHuntersGame();
                    boolean inLobby = adv.getState() == io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame.State.WAITING
                            && simPlayer.position().distanceTo(Vec3.atCenterOf(FinlandiaWorlds.ADV_LOBBY_CENTER)) <= 5.0;
                    adv.openLobbyConfig(simPlayer);
                    boolean configGuiOk = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.advancementhunt.AdvancementConfigMenu;
                    simPlayer.closeContainer();

                    // Verify live AdvancementPool filtering against MC 26.3's real vanilla advancement registry!
                    int easyOwCount = io.github.landrcy.finlandia.advancementhunt.AdvancementPool.buildFilteredPool(
                            server,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementDimensionFilter.OVERWORLD_ONLY,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementDifficultyFilter.EASY,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementCategoryFilter.ALL_TABS,
                            Set.of()).size();
                    int allCount = io.github.landrcy.finlandia.advancementhunt.AdvancementPool.buildFilteredPool(
                            server,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementDimensionFilter.ALL_DIMENSIONS,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementDifficultyFilter.ALL,
                            io.github.landrcy.finlandia.advancementhunt.AdvancementCategoryFilter.ALL_TABS,
                            Set.of()).size();
                    boolean poolsOk = easyOwCount >= 15 && allCount >= 100;

                    // Configure 2-point Easy Overworld match & start fresh random-seed world trio!
                    adv.setPointsToWin(2, simPlayer, server);
                    adv.setDimensionFilter(io.github.landrcy.finlandia.advancementhunt.AdvancementDimensionFilter.OVERWORLD_ONLY, simPlayer, server);
                    adv.setDifficultyFilter(io.github.landrcy.finlandia.advancementhunt.AdvancementDifficultyFilter.EASY, simPlayer, server);
                    adv.setCategoryFilter(io.github.landrcy.finlandia.advancementhunt.AdvancementCategoryFilter.ALL_TABS, simPlayer, server);
                    boolean started = adv.startMatch(server);

                    ServerLevel advOw = server.getLevel(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION);
                    ServerLevel advNether = server.getLevel(FinlandiaWorlds.ADV_NETHER_DIMENSION);
                    ServerLevel advEnd = server.getLevel(FinlandiaWorlds.ADV_END_DIMENSION);
                    boolean worldSpawnOk = started && advOw != null && advNether != null && advEnd != null
                            && adv.getActiveSeed() != 0L
                            && advOw.getSeed() == adv.getActiveSeed()
                            && simPlayer.level() == advOw
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                            && adv.getCurrentTarget() != null
                            && FinlandiaMod.getArcadeManager().shouldAllowNaturalDayNight();

                    // Verify Nether & End portals route strictly inside finlandia:adv_* (NEVER vanilla Survival!)
                    boolean portalRoutingOk = false;
                    if (advOw != null) {
                        var netherTrans = ((net.minecraft.world.level.block.NetherPortalBlock) Blocks.NETHER_PORTAL)
                                .getPortalDestination(advOw, simPlayer, adv.getMatchSpawnPos());
                        var endTrans = ((net.minecraft.world.level.block.EndPortalBlock) Blocks.END_PORTAL)
                                .getPortalDestination(advOw, simPlayer, adv.getMatchSpawnPos());
                        portalRoutingOk = netherTrans != null
                                && FinlandiaWorlds.ADV_NETHER_DIMENSION.equals(netherTrans.newLevel().dimension())
                                && endTrans != null
                                && FinlandiaWorlds.ADV_END_DIMENSION.equals(endTrans.newLevel().dimension());
                    }

                    // Complete Target #1 via real PlayerAdvancements.award -> assert instant +1 point & new target rolled!
                    var target1 = adv.getCurrentTarget();
                    boolean point1Ok = false;
                    if (target1 != null) {
                        var prog = simPlayer.getAdvancements().getOrStartProgress(target1);
                        for (String crit : new ArrayList<>(List.copyOf(java.util.stream.StreamSupport.stream(prog.getRemainingCriteria().spliterator(), false).toList()))) {
                            simPlayer.getAdvancements().award(target1, crit);
                        }
                        point1Ok = adv.getScore(simPlayer.getUUID()) == 1
                                && adv.getCurrentTarget() != null
                                && !adv.getCurrentTarget().id().equals(target1.id());
                    }

                    // Test /ah skip vote -> rolls a fresh distinct target!
                    var target2 = adv.getCurrentTarget();
                    boolean skipOk = adv.voteSkipTarget(simPlayer, server)
                            && adv.getCurrentTarget() != null
                            && target2 != null
                            && !adv.getCurrentTarget().id().equals(target2.id());

                    // Complete Target #3 -> reaches 2/2 points -> Match Victory (State.ENDING)!
                    var target3 = adv.getCurrentTarget();
                    boolean winOk = false;
                    if (target3 != null) {
                        var prog = simPlayer.getAdvancements().getOrStartProgress(target3);
                        for (String crit : new ArrayList<>(List.copyOf(java.util.stream.StreamSupport.stream(prog.getRemainingCriteria().spliterator(), false).toList()))) {
                            simPlayer.getAdvancements().award(target3, crit);
                        }
                        winOk = adv.getScore(simPlayer.getUUID()) == 2
                                && adv.getState() == io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame.State.ENDING;
                    }

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] ADVANCEMENT HUNTERS LIVE => lobby={}, configGui={}, pools(easyOw={},all={})={}, worldSpawn(seed={})={}, isolatedPortals={}, point1Award={}, skipVote={}, matchWin={}",
                            inLobby, configGuiOk, easyOwCount, allCount, poolsOk,
                            adv.getActiveSeed(), worldSpawnOk, portalRoutingOk, point1Ok, skipOk, winOk);
                    if (!inLobby || !configGuiOk || !poolsOk || !worldSpawnOk || !portalRoutingOk
                            || !point1Ok || !skipOk || !winOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] ADVANCEMENT HUNTERS LIVE verification failed!");
                        failedChecks++;
                    }

                    clickMenuSlot(server, "manhunt", 35);
                    transition(Stage.MANHUNT_JOIN);
                }
            }
            case MANHUNT_JOIN -> {
                ServerLevel vl = FinlandiaWorlds.getVoidLevel(server);
                ChunkPos sp = chunkOf(FinlandiaWorlds.MANHUNT_LOBBY_CENTER);
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Manhunt Lobby", vl, sp);
                    var mh = FinlandiaMod.getArcadeManager().getManhuntGame();
                    boolean inLobby = mh.getState() == io.github.landrcy.finlandia.manhunt.ManhuntGame.State.WAITING
                            && simPlayer.position().distanceTo(Vec3.atCenterOf(FinlandiaWorlds.MANHUNT_LOBBY_CENTER)) <= 5.0;
                    mh.openLobbyConfig(simPlayer);
                    boolean configGuiOk = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.manhunt.ManhuntConfigMenu;
                    simPlayer.closeContainer();

                    // Customize Runner Head Start (45s) & start Match #1 on random seed
                    mh.setHeadStartSeconds(45, simPlayer, server);
                    boolean headStartConfigOk = mh.getHeadStartSeconds() == 45;
                    mh.setPreferredRole(simPlayer, io.github.landrcy.finlandia.manhunt.ManhuntRole.RUNNER, server);
                    boolean started1 = mh.startMatch(server);
                    long seed1 = mh.getActiveSeed();

                    ServerLevel mhOw = server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
                    ServerLevel mhNether = server.getLevel(FinlandiaWorlds.MANHUNT_NETHER_DIMENSION);
                    ServerLevel mhEnd = server.getLevel(FinlandiaWorlds.MANHUNT_END_DIMENSION);
                    boolean worldAndDragonOk = started1 && mhOw != null && mhNether != null && mhEnd != null
                            && seed1 != 0L && mhOw.getSeed() == seed1
                            && mhEnd.getDragonFight() != null
                            && simPlayer.level() == mhOw
                            && mh.isAliveRunner(simPlayer.getUUID())
                            && FinlandiaMod.getArcadeManager().shouldAllowNaturalDayNight();

                    // Verify isolated Manhunt Nether/End portal routing + Runner portal tracking!
                    boolean portalAndRecordOk = false;
                    if (mhOw != null) {
                        BlockPos testPortalPos = mh.getMatchSpawnPos();
                        var netherTrans = ((net.minecraft.world.level.block.NetherPortalBlock) Blocks.NETHER_PORTAL)
                                .getPortalDestination(mhOw, simPlayer, testPortalPos);
                        var endTrans = ((net.minecraft.world.level.block.EndPortalBlock) Blocks.END_PORTAL)
                                .getPortalDestination(mhOw, simPlayer, testPortalPos);
                        BlockPos recorded = mh.getRecordedPortalPos(simPlayer.getUUID(), FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
                        portalAndRecordOk = netherTrans != null
                                && FinlandiaWorlds.MANHUNT_NETHER_DIMENSION.equals(netherTrans.newLevel().dimension())
                                && endTrans != null
                                && FinlandiaWorlds.MANHUNT_END_DIMENSION.equals(endTrans.newLevel().dimension())
                                && testPortalPos.equals(recorded);
                    }

                    // Verify Tracking Compass cross-dimension LodestoneTracker + ProtectedDropMixin drop block!
                    io.github.landrcy.finlandia.manhunt.ManhuntCompass.ensureHunterHasCompass(simPlayer);
                    BlockPos trackedPos = new BlockPos(12, 64, -34);
                    io.github.landrcy.finlandia.manhunt.ManhuntCompass.pointCompassTo(simPlayer, FinlandiaWorlds.MANHUNT_NETHER_DIMENSION, trackedPos);
                    int compassSlot = -1;
                    for (int i = 0; i < 9; i++) {
                        if (io.github.landrcy.finlandia.manhunt.ManhuntCompass.isTrackingCompass(simPlayer.getInventory().getItem(i))) {
                            compassSlot = i;
                            break;
                        }
                    }
                    boolean compassOk = false;
                    if (compassSlot >= 0) {
                        ItemStack cmp = simPlayer.getInventory().getItem(compassSlot);
                        var lt = cmp.get(DataComponents.LODESTONE_TRACKER);
                        boolean trackerOk = lt != null && !lt.tracked() && lt.target().isPresent()
                                && FinlandiaWorlds.MANHUNT_NETHER_DIMENSION.equals(lt.target().get().dimension())
                                && trackedPos.equals(lt.target().get().pos());
                        simPlayer.getInventory().setSelectedSlot(compassSlot);
                        simPlayer.drop(false);
                        boolean dropBlocked = io.github.landrcy.finlandia.manhunt.ManhuntCompass.isTrackingCompass(
                                simPlayer.getInventory().getItem(compassSlot));
                        compassOk = trackerOk && dropBlocked;
                    }

                    // Verify Ender Dragon kill triggers RUNNERS WIN!
                    boolean dragonWinOk = false;
                    if (mhEnd != null) {
                        var dragon = EntityTypes.ENDER_DRAGON.create(mhEnd, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                        if (dragon != null) {
                            mh.onLivingDeath(dragon, mhEnd.damageSources().generic(), server);
                            dragonWinOk = mh.getState() == io.github.landrcy.finlandia.manhunt.ManhuntGame.State.ENDING;
                            dragon.discard();
                        }
                    }

                    this.manhuntSeed1 = seed1;
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] MANHUNT LIVE (Match #1) => lobby={}, configGui={}, headStart45s={}, world+dragonFight(seed1={})={}, isolatedPortals+record={}, compass+noDrop={}, dragonRunnersWin={}",
                            inLobby, configGuiOk, headStartConfigOk, seed1, worldAndDragonOk,
                            portalAndRecordOk, compassOk, dragonWinOk);
                    if (!inLobby || !configGuiOk || !headStartConfigOk || !worldAndDragonOk
                            || !portalAndRecordOk || !compassOk || !dragonWinOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] MANHUNT LIVE Match #1 verification failed!");
                        failedChecks++;
                    }
                    transition(Stage.MANHUNT_MATCH2);
                }
            }
            case MANHUNT_MATCH2 -> {
                if (stageTicks >= 3) {
                    var mh = FinlandiaMod.getArcadeManager().getManhuntGame();
                    // Reset & start Match #2 -> verify brand-new distinct random seed + Runner elimination triggers HUNTERS WIN!
                    mh.adminResetMatch(server);
                    mh.setCustomSeed(java.util.OptionalLong.empty(), simPlayer, server);
                    boolean started2 = mh.startMatch(server);
                    long seed2 = mh.getActiveSeed();
                    boolean distinctRandomSeedOk = started2 && seed2 != 0L && seed2 != this.manhuntSeed1;
                    ServerLevel mhOw2 = server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
                    boolean hunterWinOk = false;
                    if (mhOw2 != null) {
                        mh.onAllowDeath(simPlayer, mhOw2.damageSources().generic(), 20.0f);
                        hunterWinOk = mh.isGhost(simPlayer.getUUID())
                                && mh.getState() == io.github.landrcy.finlandia.manhunt.ManhuntGame.State.ENDING;
                    }
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] MANHUNT LIVE (Match #2) => randomSeed2(seed1={}, seed2={})={}, elimHuntersWin={}",
                            this.manhuntSeed1, seed2, distinctRandomSeedOk, hunterWinOk);
                    if (!distinctRandomSeedOk || !hunterWinOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] MANHUNT LIVE Match #2 verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "tntfall", 22);
                    transition(Stage.TNT_FALL_JOIN);
                }
            }
            case TNT_FALL_JOIN -> {
                ServerLevel tfLvl = server.getLevel(FinlandiaWorlds.TNT_FALL_DIMENSION);
                ChunkPos sp = chunkOf(io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN);
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("TNT Fall", tfLvl, sp);
                    var tf = FinlandiaMod.getArcadeManager().getTntFallGame();

                    // 1. Cycle all 3 multi-layered gravity maps (Desert Dunes 4P -> Rainbow Powder 12P -> Volcanic Ash 8P)!
                    tf.selectMapSize(io.github.landrcy.finlandia.tntfall.TntFallMapSize.SMALL_DUNES, simPlayer, server);
                    boolean dunesOk = tf.getMapSize() == io.github.landrcy.finlandia.tntfall.TntFallMapSize.SMALL_DUNES
                            && tf.getBuiltArena() != null
                            && tf.getBuiltArena().cageSpawns().size() == 4
                            && tf.getBuiltArena().collapseOrderColumns().size() > 800
                            && tf.getBuiltArena().supportRatio() < 0.08;
                    tf.selectMapSize(io.github.landrcy.finlandia.tntfall.TntFallMapSize.MEGA_RAINBOW, simPlayer, server);
                    boolean rainbowOk = tf.getMapSize() == io.github.landrcy.finlandia.tntfall.TntFallMapSize.MEGA_RAINBOW
                            && tf.getBuiltArena() != null
                            && tf.getBuiltArena().cageSpawns().size() == 12
                            && tf.getBuiltArena().chests().size() >= 40
                            && tf.getBuiltArena().supportRatio() < 0.08;
                    tf.selectMapSize(io.github.landrcy.finlandia.tntfall.TntFallMapSize.CLASSIC_VOLCANIC, simPlayer, server);
                    boolean volcanicOk = tf.getMapSize() == io.github.landrcy.finlandia.tntfall.TntFallMapSize.CLASSIC_VOLCANIC
                            && tf.getBuiltArena() != null
                            && tf.getBuiltArena().cageSpawns().size() == 8
                            && tf.getBuiltArena().supportRatio() < 0.08;
                    boolean all3MapsOk = dunesOk && rainbowOk && volcanicOk;

                    // Verify >92% pure UNSUPPORTED floating gravity blocks over open air + minimal fragile chest/spawn pins!
                    BlockPos sampleCol = tf.getBuiltArena().collapseOrderColumns().getFirst();
                    BlockPos samplePin = tf.getBuiltArena().supportSet().iterator().next();
                    double supportPct = tf.getBuiltArena().supportRatio() * 100.0;
                    boolean gravityAndSupportOk = tfLvl.getBlockState(sampleCol.below()).isAir()
                            && io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.isGravityBlock(tfLvl.getBlockState(sampleCol))
                            && io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.isGravityBlock(tfLvl.getBlockState(sampleCol.above()))
                            && tfLvl.getBlockState(samplePin).is(Blocks.TINTED_GLASS)
                            && io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.isGravityBlock(tfLvl.getBlockState(samplePin.above()))
                            && tf.getBuiltArena().supportRatio() < 0.08;

                    // 2. Force-start match, drop cages -> verify ACTIVE + starter kit (64 Leaves, 2 Auto-Lit TNT, Pickaxe, Chestplate)!
                    tf.forceStartMatch(server);
                    for (int t = 0; t < 65; t++) {
                        tf.tick(server);
                    }
                    boolean activeStartedOk = tf.getState() == io.github.landrcy.finlandia.tntfall.TntFallGame.State.ACTIVE
                            && io.github.landrcy.finlandia.tntfall.TntFallItems.ID_LEAF_BRIDGE
                                    .equals(io.github.landrcy.finlandia.tntfall.TntFallItems.getItemId(simPlayer.getInventory().getItem(0)))
                            && simPlayer.getInventory().getItem(0).getCount() == 64
                            && io.github.landrcy.finlandia.tntfall.TntFallItems.ID_AUTO_TNT
                                    .equals(io.github.landrcy.finlandia.tntfall.TntFallItems.getItemId(simPlayer.getInventory().getItem(1)))
                            && simPlayer.getInventory().getItem(1).getCount() == 2
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE);

                    // Stand safely on Mid Deck 0 rim for live mechanics verification!
                    BlockPos midDeck = io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.offset(7, 2, 0);
                    simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 1.0, midDeck.getZ() + 0.5);
                    simPlayer.setHealth(simPlayer.getMaxHealth());

                    // 3. Leaf-only bridging + 8-10s decay with progressive block-crack packets!
                    BlockPos clickBase = midDeck.offset(2, 0, 0);
                    var hitUp = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(clickBase), net.minecraft.core.Direction.UP, clickBase, false);
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 4));
                    boolean nonLeafBlocked = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, hitUp)
                            == net.minecraft.world.InteractionResult.FAIL;

                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND,
                            io.github.landrcy.finlandia.tntfall.TntFallItems.createLeafBridge(Items.OAK_LEAVES, 16));
                    int cracksBefore = conn.blockDestructionPackets;
                    boolean leafPlaced = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, hitUp)
                            == net.minecraft.world.InteractionResult.SUCCESS
                            && tfLvl.getBlockState(clickBase.above()).is(Blocks.OAK_LEAVES)
                            && tf.getActiveLeafBridgeCount() >= 1;
                    for (int t = 0; t < 205; t++) {
                        tf.tick(server);
                    }
                    boolean leafDecayedOk = nonLeafBlocked && leafPlaced
                            && tfLvl.getBlockState(clickBase.above()).isAir()
                            && (conn.blockDestructionPackets - cracksBefore) >= 4;

                    // 4. Test Auto-Lit TNT + ALL 8 Custom Explosives live!
                    int expBefore = tf.getTotalExplosionsTriggered();
                    // 4a. Auto-Lit TNT on block (2.0s = 40t fuse)
                    BlockPos blastAnchor = io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.offset(-8, 2, 0);
                    var hitBlast = new net.minecraft.world.phys.BlockHitResult(
                            Vec3.atCenterOf(blastAnchor), net.minecraft.core.Direction.UP, blastAnchor, false);
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, io.github.landrcy.finlandia.tntfall.TntFallItems.createAutoTnt(2));
                    boolean autoLitSpawned = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, hitBlast)
                            == net.minecraft.world.InteractionResult.SUCCESS && tf.getActiveTntCount() >= 1;

                    // 4b. Throwable TNT
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, io.github.landrcy.finlandia.tntfall.TntFallItems.createThrowableTnt(2));
                    boolean throwableOk = tf.onUseItem(simPlayer, InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.SUCCESS;

                    // 4c. Cluster TNT (detonates & spawns 5 mini-TNTs -> +6 total explosions!)
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, io.github.landrcy.finlandia.tntfall.TntFallItems.createClusterTnt(2));
                    boolean clusterSpawned = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, hitBlast) == net.minecraft.world.InteractionResult.SUCCESS;

                    // 4d. Launch / Bouncy TNT (capped self-damage <= 1.5 HP + strong jump!)
                    simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 1.0, midDeck.getZ() + 0.5);
                    simPlayer.setHealth(simPlayer.getMaxHealth());
                    float hpBeforeLaunch = simPlayer.getHealth();
                    tf.detonateCustomExplosion(server, tfLvl, simPlayer.position(), simPlayer.getUUID(),
                            io.github.landrcy.finlandia.tntfall.TntFallGame.TntType.LAUNCH);
                    float launchSelfDmg = hpBeforeLaunch - simPlayer.getHealth();
                    boolean launchTntOk = launchSelfDmg <= io.github.landrcy.finlandia.tntfall.TntFallGame.LAUNCH_TNT_MAX_SELF_DAMAGE + 0.05f
                            && simPlayer.getDeltaMovement().y >= 1.15;

                    // 4e. TNT Bow arrow impact via TntFallArrowMixin
                    int expBeforeBow = tf.getTotalExplosionsTriggered();
                    var bowArrow = new net.minecraft.world.entity.projectile.arrow.Arrow(
                            tfLvl, simPlayer, new ItemStack(Items.ARROW), io.github.landrcy.finlandia.tntfall.TntFallItems.createTntBow());
                    bowArrow.setPos(blastAnchor.getX() + 0.5, blastAnchor.getY() + 2.0, blastAnchor.getZ() + 0.5);
                    bowArrow.setDeltaMovement(0.0, -2.5, 0.0);
                    tfLvl.addFreshEntity(bowArrow);
                    for (int t = 0; t < 4 && !bowArrow.isRemoved(); t++) {
                        bowArrow.tick();
                    }
                    boolean tntBowOk = tf.getTotalExplosionsTriggered() > expBeforeBow;

                    // 4f. Mega Nuke TNT + Black-Hole TNT + Landmine + Airstrike Beacon
                    simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 25.0, midDeck.getZ() + 0.5); // stay safe above blast!
                    simPlayer.setHealth(simPlayer.getMaxHealth());
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, io.github.landrcy.finlandia.tntfall.TntFallItems.createLandmine(2));
                    BlockPos mineBase = io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.offset(0, 2, 8);
                    boolean landminePlaced = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(mineBase), net.minecraft.core.Direction.UP, mineBase, false))
                            == net.minecraft.world.InteractionResult.SUCCESS && tf.getArmedLandmineCount() >= 1;

                    tf.detonateCustomExplosion(server, tfLvl,
                            new Vec3(io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getX() - 8.5,
                                    io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getY() + 2.0,
                                    io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getZ() + 0.5),
                            simPlayer.getUUID(), io.github.landrcy.finlandia.tntfall.TntFallGame.TntType.NUKE);
                    tf.detonateCustomExplosion(server, tfLvl,
                            new Vec3(io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getX() + 0.5,
                                    io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getY() + 2.0,
                                    io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN.getZ() - 8.5),
                            simPlayer.getUUID(), io.github.landrcy.finlandia.tntfall.TntFallGame.TntType.BLACK_HOLE);
                    for (int t = 0; t < 12; t++) {
                        simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 25.0, midDeck.getZ() + 0.5);
                        tf.tick(server);
                    }
                    simPlayer.setItemInHand(InteractionHand.MAIN_HAND, io.github.landrcy.finlandia.tntfall.TntFallItems.createAirstrikeBeacon(1));
                    boolean airstrikeFired = tf.onUseItem(simPlayer, InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.SUCCESS;

                    // Tick 70 ticks so Auto-Lit TNT, Throwable TNT, Cluster + 5 Mini-TNTs, and Airstrike bombs detonate!
                    for (int t = 0; t < 70; t++) {
                        simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 25.0, midDeck.getZ() + 0.5);
                        tf.tick(server);
                    }
                    int totalExp = tf.getTotalExplosionsTriggered() - expBefore;
                    boolean explosionsAndClusterOk = autoLitSpawned && throwableOk && clusterSpawned
                            && launchTntOk && tntBowOk && landminePlaced && airstrikeFired && totalExp >= 10;

                    // 4g. Live TNT Sword melee blast + Explosive Mace height-scaled smash & Ground Slam (ZERO self-damage!)
                    simPlayer.setPos(midDeck.getX() + 0.5, midDeck.getY() + 1.0, midDeck.getZ() + 0.5);
                    simPlayer.setHealth(simPlayer.getMaxHealth());
                    var dummyMob = EntityTypes.ZOMBIE.create(tfLvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    boolean tntSwordOk = false;
                    boolean explosiveMaceOk = false;
                    if (dummyMob != null) {
                        dummyMob.setNoAi(true);
                        dummyMob.setPos(midDeck.getX() + 2.0, midDeck.getY() + 1.0, midDeck.getZ() + 0.5);
                        tfLvl.addFreshEntity(dummyMob);

                        // TNT Sword hit
                        ItemStack swordStack = io.github.landrcy.finlandia.tntfall.TntFallItems.createTntSword();
                        simPlayer.setItemInHand(InteractionHand.MAIN_HAND, swordStack);
                        int expBeforeSword = tf.getTotalExplosionsTriggered();
                        float hpBeforeSword = simPlayer.getHealth();
                        tf.onAttackEntity(simPlayer, dummyMob);
                        tntSwordOk = tf.getTotalExplosionsTriggered() == expBeforeSword + 1
                                && simPlayer.getCooldowns().isOnCooldown(swordStack)
                                && Math.abs(simPlayer.getHealth() - hpBeforeSword) < 0.01f;

                        // Explosive Mace 10m smash hit
                        ItemStack maceStack = io.github.landrcy.finlandia.tntfall.TntFallItems.createExplosiveMace();
                        simPlayer.setItemInHand(InteractionHand.MAIN_HAND, maceStack);
                        simPlayer.fallDistance = 10.0;
                        int expBeforeMace = tf.getTotalExplosionsTriggered();
                        float hpBeforeMace = simPlayer.getHealth();
                        tf.onAttackEntity(simPlayer, dummyMob);
                        boolean maceSmashHit = tf.getTotalExplosionsTriggered() == expBeforeMace + 1
                                && simPlayer.getCooldowns().isOnCooldown(maceStack)
                                && simPlayer.fallDistance < 0.1
                                && Math.abs(simPlayer.getHealth() - hpBeforeMace) < 0.01f;

                        // Explosive Mace Ground Slam (after clearing cooldown with fresh item or ticking)
                        simPlayer.getCooldowns().removeCooldown(simPlayer.getCooldowns().getCooldownGroup(maceStack));
                        simPlayer.fallDistance = 8.0;
                        int expBeforeSlam = tf.getTotalExplosionsTriggered();
                        boolean groundSlam = tf.onUseBlock(simPlayer, InteractionHand.MAIN_HAND,
                                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(midDeck), net.minecraft.core.Direction.UP, midDeck, false))
                                == net.minecraft.world.InteractionResult.SUCCESS
                                && tf.getTotalExplosionsTriggered() == expBeforeSlam + 1
                                && simPlayer.fallDistance < 0.1;
                        explosiveMaceOk = maceSmashHit && groundSlam;
                        dummyMob.discard();
                    }

                    // 5. Verify Chest Refill, Island Collapse Wave & Real FallingBlockEntity Chaos!
                    int refilledChests = tf.refillAllSurvivingChests(server, tfLvl);
                    int collapsedColumns = tf.triggerCollapseWave(server, tfLvl, 16, false);
                    BlockPos ao = io.github.landrcy.finlandia.tntfall.TntFallArenaBuilder.ARENA_ORIGIN;
                    int fallingChaosEntities = tfLvl.getEntitiesOfClass(
                            net.minecraft.world.entity.item.FallingBlockEntity.class,
                            new AABB(ao.getX() - 80, ao.getY() - 50, ao.getZ() - 80, ao.getX() + 80, ao.getY() + 45, ao.getZ() + 80),
                            e -> !e.isRemoved()).size();
                    boolean refillAndCollapseOk = tf.isChestRefillDone() && refilledChests > 0
                            && collapsedColumns >= 16 && fallingChaosEntities >= 20;

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] TNT FALL LIVE => maps3(4P/8P/12P)={}, pureFloatingGravity(supportPct={}% )={}, active+starter={}, leafOnly+8_10sDecay={}, explosives8(totalExp={},launchDmg={},bow={},mine={},airstrike={})={}, melee(tntSword={},explosiveMace={})={}, refill({})&collapse({})&fallingEntities({})={}",
                            all3MapsOk, String.format(java.util.Locale.ROOT, "%.2f", supportPct), gravityAndSupportOk,
                            activeStartedOk, leafDecayedOk,
                            totalExp, String.format(java.util.Locale.ROOT, "%.2f", launchSelfDmg),
                            tntBowOk, landminePlaced, airstrikeFired, explosionsAndClusterOk,
                            tntSwordOk, explosiveMaceOk, (tntSwordOk && explosiveMaceOk),
                            refilledChests, collapsedColumns, fallingChaosEntities, refillAndCollapseOk);
                    if (!all3MapsOk || !gravityAndSupportOk || !activeStartedOk || !leafDecayedOk
                            || !explosionsAndClusterOk || !tntSwordOk || !explosiveMaceOk || !refillAndCollapseOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] TNT FALL LIVE verification failed!");
                        failedChecks++;
                    }
                    tf.adminResetMatch(server);
                    clickMenuSlot(server, "rounds", 40);
                    transition(Stage.ROUNDS_JOIN);
                }
            }
            case ROUNDS_JOIN -> {
                ServerLevel rLvl = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.ROUNDS_DIMENSION);
                var rg = FinlandiaMod.getArcadeManager().getRoundsGame();
                var initArena = rg.getBuiltArena();
                ChunkPos sp = chunkOf(initArena != null ? initArena.origin() : io.github.landrcy.finlandia.rounds.RoundsMap.SAKURA_TORII.getOrigin());
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("ROUNDS", rLvl, sp);
                    boolean dimAndArenaOk = simPlayer.level() == rLvl
                            && initArena != null
                            && rg.getState() == io.github.landrcy.finlandia.rounds.RoundsGame.State.LOBBY
                            && !rLvl.getBlockState(initArena.origin().above(io.github.landrcy.finlandia.rounds.RoundsArenaBuilder.LOBBY_OFFSET_Y)).isAir();

                    // 0. Build & verify ALL 24 custom ROUNDS arenas (18 2P + 6 larger FFA), spawns, Bounce Pads & ZERO fluid leaks!
                    boolean all6MapsBuiltOk = io.github.landrcy.finlandia.rounds.RoundsMap.values().length == 24;
                    for (var m : io.github.landrcy.finlandia.rounds.RoundsMap.values()) {
                        var built = rg.getOrBuildArena(rLvl, m);
                        int expectedSpawns = m.isMultiplayer() ? 4 : 2;
                        boolean solidSpawns = built.spawns().size() == expectedSpawns;
                        for (Vec3 spVec : built.spawns()) {
                            BlockPos spBelow = BlockPos.containing(spVec).below();
                            if (rLvl.getBlockState(spBelow).isAir()) {
                                solidSpawns = false;
                            }
                        }
                        int expectedPads = switch (m) {
                            case FOUNDRY_SPIRE, VOID_SANCTUM, CYBERPUNK_ROOFTOPS -> 4;
                            case GLACIAL_CANYON, SPORE_HOLLOW -> 2;
                            default -> 0;
                        };
                        // Verify ZERO water/lava leaks (no WATER/LAVA touching horizontal or below AIR!)
                        boolean zeroFluidLeaks = true;
                        BlockPos.MutableBlockPos scan = new BlockPos.MutableBlockPos();
                        BlockPos.MutableBlockPos adj = new BlockPos.MutableBlockPos();
                        for (int sx = built.minX(); sx <= built.maxX() && zeroFluidLeaks; sx++) {
                            for (int sz = built.minZ(); sz <= built.maxZ() && zeroFluidLeaks; sz++) {
                                for (int sy = built.minY(); sy <= built.maxY() && zeroFluidLeaks; sy++) {
                                    var bs = rLvl.getBlockState(scan.set(sx, sy, sz));
                                    if (bs.is(Blocks.WATER) || bs.is(Blocks.LAVA)) {
                                        if (rLvl.getBlockState(adj.set(sx + 1, sy, sz)).isAir()
                                                || rLvl.getBlockState(adj.set(sx - 1, sy, sz)).isAir()
                                                || rLvl.getBlockState(adj.set(sx, sy, sz + 1)).isAir()
                                                || rLvl.getBlockState(adj.set(sx, sy, sz - 1)).isAir()
                                                || rLvl.getBlockState(adj.set(sx, sy - 1, sz)).isAir()) {
                                            zeroFluidLeaks = false;
                                        }
                                    }
                                }
                            }
                        }
                        if (!solidSpawns || built.launchPads().size() != expectedPads || !zeroFluidLeaks) {
                            all6MapsBuiltOk = false;
                        }
                    }

                    // 1. Verify pre-game RoundsConfigMenu customization & reset (LOSER_ONLY + Unlimited defaults!)
                    boolean defaultsOk = rg.getSettings().getDraftMode() == io.github.landrcy.finlandia.rounds.RoundsSettings.DraftMode.LOSER_ONLY
                            && rg.getSettings().getDraftSeconds() == 0;
                    rg.openLobbyConfig(simPlayer);
                    boolean configOpened = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.rounds.RoundsConfigMenu;
                    boolean configWorks = false;
                    if (configOpened) {
                        simPlayer.containerMenu.clicked(10, 0, ContainerInput.PICKUP, simPlayer); // roundsToWin: 5 -> 7
                        simPlayer.containerMenu.clicked(19, 0, ContainerInput.PICKUP, simPlayer); // perkStrength: 100 -> 125
                        boolean cycled = rg.getSettings().getRoundsToWin() == 7
                                && rg.getSettings().getPerkStrengthPercent() == 125;
                        simPlayer.containerMenu.clicked(30, 0, ContainerInput.PICKUP, simPlayer); // Reset Defaults
                        configWorks = defaultsOk && cycled
                                && rg.getSettings().getRoundsToWin() == 5
                                && rg.getSettings().getPointsPerRound() == 2
                                && rg.getSettings().getPerkStrengthPercent() == 100
                                && rg.getSettings().getDraftMode() == io.github.landrcy.finlandia.rounds.RoundsSettings.DraftMode.LOSER_ONLY
                                && rg.getSettings().getDraftSeconds() == 0;
                        simPlayer.closeContainer();
                    }

                    // 2. Start match -> verify Opening Perk Draft opens on a random Round 1 map + Open Cards book in slot 0!
                    boolean started = rg.startFromLobby(simPlayer, server);
                    boolean openingDraftOk = started
                            && rg.getState() == io.github.landrcy.finlandia.rounds.RoundsGame.State.DRAFTING
                            && simPlayer.getInventory().getItem(0).is(Items.ENCHANTED_BOOK);
                    var round1Map = rg.getCurrentMap();

                    // 3. Pick Perks! (Opening Upgrade) -> verify plain Iron base kit (NO Sharpness, NO Bow/Arrows, 0 saturation!) + 1 Gapple + 8 Wind Charges!
                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.PERKS_PACK,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.OLD_FAITHFUL,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.SHARPENED_SWORDS
                    ));
                    boolean pickPerksPack = rg.handleCardPick(simPlayer, 0);
                    boolean noBowOrArrowsAtStart = !simPlayer.getInventory().contains(new ItemStack(Items.BOW))
                            && !simPlayer.getInventory().contains(new ItemStack(Items.ARROW));
                    boolean zeroSatOk = simPlayer.getFoodData().getSaturationLevel() <= 0.01f
                            && !simPlayer.isInvulnerable();
                    boolean baseKitOk = pickPerksPack
                            && simPlayer.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                            && simPlayer.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS)
                            && simPlayer.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)
                            && simPlayer.getInventory().getItem(0).is(Items.IRON_SWORD)
                            && simPlayer.getInventory().getItem(0).getEnchantments().isEmpty()
                            && noBowOrArrowsAtStart
                            && zeroSatOk;
                    boolean perksPackOk = simPlayer.getInventory().countItem(Items.GOLDEN_APPLE) == 1
                            && simPlayer.getInventory().countItem(Items.WIND_CHARGE) == 8;

                    // 3b. Verify explosive death VFX shatter shards execute cleanly without errors
                    rg.spawnShatterVfxShards(rLvl, simPlayer, 0);

                    // 4. Win Round 1 (2 points!) -> smooth 3s ROUND_PAUSE -> switches to a DIFFERENT random map -> pick Old Faithful (Loaded Crossbow)!
                    var duelist = rg.getDuelist(simPlayer.getUUID());
                    rg.awardPoint(duelist, duelist, server); // Point 1 of 2
                    boolean midRoundPointOk = duelist != null && duelist.pointWins == 1 && duelist.roundWins == 0;
                    rg.awardPoint(duelist, duelist, server); // Point 2 of 2 -> Round 1 Won -> Smooth 3s ROUND_PAUSE!
                    boolean enteredRoundPause = duelist != null && duelist.roundWins == 1
                            && rg.getState() == io.github.landrcy.finlandia.rounds.RoundsGame.State.ROUND_PAUSE
                            && rg.getCurrentMap() == round1Map;
                    for (int t = 0; t < io.github.landrcy.finlandia.rounds.RoundsGame.ROUND_PAUSE_TICKS; t++) {
                        rg.tick(server);
                    }
                    var round2Map = rg.getCurrentMap();
                    boolean round1DraftOk = enteredRoundPause
                            && rg.getState() == io.github.landrcy.finlandia.rounds.RoundsGame.State.DRAFTING
                            && round2Map != round1Map;

                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.OLD_FAITHFUL,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.SHARPENED_SWORDS,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.DASH
                    ));
                    boolean pickOldFaithful = rg.handleCardPick(simPlayer, 0);
                    ItemStack crossbowSlot = simPlayer.getInventory().getItem(1);
                    var chargedProj = crossbowSlot.get(DataComponents.CHARGED_PROJECTILES);
                    boolean ofInitOk = pickOldFaithful
                            && crossbowSlot.is(Items.CROSSBOW)
                            && io.github.landrcy.finlandia.rounds.RoundsGame.isOldFaithfulCrossbow(crossbowSlot)
                            && crossbowSlot.getMaxDamage() == 1
                            && chargedProj != null && !chargedProj.isEmpty();
                    // Live break cycle test: 1-dur Crossbow -> 1-dur Iron Axe -> 1-dur Pre-loaded Crossbow -> 1-dur Iron Axe!
                    int ofPrevSlot = simPlayer.getInventory().getSelectedSlot();
                    simPlayer.getInventory().setSelectedSlot(1);
                    crossbowSlot.hurtAndBreak(1, simPlayer, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                    ItemStack afterCrossbowBreak = simPlayer.getInventory().getItem(1);
                    boolean ofSwappedToAxe = afterCrossbowBreak.is(Items.IRON_AXE)
                            && io.github.landrcy.finlandia.rounds.RoundsGame.isOldFaithfulAxe(afterCrossbowBreak)
                            && afterCrossbowBreak.getMaxDamage() == 1;
                    afterCrossbowBreak.hurtAndBreak(2, simPlayer, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                    ItemStack afterAxeBreak = simPlayer.getInventory().getItem(1);
                    var reloadedProj = afterAxeBreak.get(DataComponents.CHARGED_PROJECTILES);
                    boolean ofSwappedBackToCrossbow = afterAxeBreak.is(Items.CROSSBOW)
                            && io.github.landrcy.finlandia.rounds.RoundsGame.isOldFaithfulCrossbow(afterAxeBreak)
                            && afterAxeBreak.getMaxDamage() == 1
                            && reloadedProj != null && !reloadedProj.isEmpty();
                    afterAxeBreak.hurtAndBreak(1, simPlayer, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                    ItemStack afterSecondCrossbowBreak = simPlayer.getInventory().getItem(1);
                    boolean ofLoopsForever = afterSecondCrossbowBreak.is(Items.IRON_AXE)
                            && io.github.landrcy.finlandia.rounds.RoundsGame.isOldFaithfulAxe(afterSecondCrossbowBreak)
                            && afterSecondCrossbowBreak.getMaxDamage() == 1;
                    simPlayer.getInventory().setSelectedSlot(ofPrevSlot);
                    boolean oldFaithfulOk = ofInitOk && ofSwappedToAxe && ofSwappedBackToCrossbow && ofLoopsForever;

                    // 5. Win Round 2 -> 3s ROUND_PAUSE -> Random Map #3 -> Pick Sharpened Swords -> Sharpness I Iron Sword!
                    rg.awardPoint(duelist, duelist, server);
                    rg.awardPoint(duelist, duelist, server);
                    for (int t = 0; t < io.github.landrcy.finlandia.rounds.RoundsGame.ROUND_PAUSE_TICKS; t++) {
                        rg.tick(server);
                    }
                    var round3Map = rg.getCurrentMap();
                    boolean randomMapEveryRoundOk = (round2Map != round1Map) && (round3Map != round2Map);
                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.SHARPENED_SWORDS,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.BEDWARS,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.DASH
                    ));
                    boolean pickSharp = rg.handleCardPick(simPlayer, 0);
                    var enchReg = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    int sharpLvl = simPlayer.getInventory().getItem(0).getEnchantments()
                            .getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
                    boolean sharpSwordsOk = pickSharp && sharpLvl == 1;

                    // 6. Win Round 3 -> Random Map #4 -> Pick Bedwars (32 Wool + 1 Fireball + Iron Legs/Boots ONLY, no Helmet/Chestplate!)
                    rg.awardPoint(duelist, duelist, server);
                    rg.awardPoint(duelist, duelist, server);
                    for (int t = 0; t < io.github.landrcy.finlandia.rounds.RoundsGame.ROUND_PAUSE_TICKS; t++) {
                        rg.tick(server);
                    }
                    var round4Map = rg.getCurrentMap();
                    if (round4Map == round3Map) randomMapEveryRoundOk = false;
                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.BEDWARS,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.DASH,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.PERKS_PACK
                    ));
                    boolean pickBedwars = rg.handleCardPick(simPlayer, 0);
                    boolean bedwarsUpgradeOk = pickBedwars
                            && simPlayer.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                            && simPlayer.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS)
                            && simPlayer.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)
                            && simPlayer.getInventory().countItem(Items.WOOL.cyan()) == 32
                            && simPlayer.getInventory().countItem(Items.FIRE_CHARGE) == 1;

                    // 7. Win Round 4 -> Random Map #5 -> Pick Dash (1-use Lunge III Netherite Spear + ZERO hunger on Lunge!)
                    rg.awardPoint(duelist, duelist, server);
                    rg.awardPoint(duelist, duelist, server);
                    for (int t = 0; t < io.github.landrcy.finlandia.rounds.RoundsGame.ROUND_PAUSE_TICKS; t++) {
                        rg.tick(server);
                    }
                    var round5Map = rg.getCurrentMap();
                    if (round5Map == round4Map) randomMapEveryRoundOk = false;
                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.DASH,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.PERKS_PACK,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.OLD_FAITHFUL
                    ));
                    // 7a. Live-verify always-available "Remove Upgrade" card (open -> Back -> open -> remove 1 stack)!
                    duelist.recordPerk(io.github.landrcy.finlandia.rounds.RoundsPerk.PEARLBOUND);
                    duelist.picksRemaining = 2;
                    boolean enteredRemoveMode = rg.handleCardPick(simPlayer, 3)
                            && duelist.removingUpgradeMode
                            && duelist.removalOptions.contains(io.github.landrcy.finlandia.rounds.RoundsPerk.PEARLBOUND);
                    boolean backedOutClean = rg.handleCardPick(simPlayer, duelist.removalOptions.size())
                            && !duelist.removingUpgradeMode
                            && duelist.picksRemaining == 2;
                    boolean reenteredRemove = rg.handleCardPick(simPlayer, 3) && duelist.removingUpgradeMode;
                    int pbIdx = duelist.removalOptions.indexOf(io.github.landrcy.finlandia.rounds.RoundsPerk.PEARLBOUND);
                    boolean removedPearlbound = pbIdx >= 0
                            && rg.handleCardPick(simPlayer, pbIdx)
                            && !duelist.removingUpgradeMode
                            && duelist.pickedPerks.getOrDefault(io.github.landrcy.finlandia.rounds.RoundsPerk.PEARLBOUND, 0) == 0
                            && duelist.picksRemaining == 1;
                    boolean removeUpgradeOk = enteredRemoveMode && backedOutClean && reenteredRemove && removedPearlbound;
                    rg.setCurrentOfferForTest(simPlayer.getUUID(), List.of(
                            io.github.landrcy.finlandia.rounds.RoundsPerk.DASH,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.PERKS_PACK,
                            io.github.landrcy.finlandia.rounds.RoundsPerk.OLD_FAITHFUL
                    ));
                    boolean pickDash = rg.handleCardPick(simPlayer, 0);
                    ItemStack dashSpear = ItemStack.EMPTY;
                    for (int sIdx = 0; sIdx < simPlayer.getInventory().getContainerSize(); sIdx++) {
                        ItemStack cand = simPlayer.getInventory().getItem(sIdx);
                        if (cand.is(Items.NETHERITE_SPEAR)) {
                            dashSpear = cand;
                            break;
                        }
                    }
                    int lungeLvl = dashSpear.getEnchantments()
                            .getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LUNGE));
                    simPlayer.getFoodData().setFoodLevel(20);
                    simPlayer.getFoodData().setSaturation(0.0f);
                    simPlayer.causeFoodExhaustion(12.0f);
                    boolean dashUpgradeOk = removeUpgradeOk && pickDash
                            && dashSpear.is(Items.NETHERITE_SPEAR)
                            && dashSpear.getMaxDamage() == 1
                            && dashSpear.getDamageValue() == 0
                            && lungeLvl == 3
                            && simPlayer.getFoodData().getFoodLevel() == 20
                            && simPlayer.getFoodData().getSaturationLevel() <= 0.01f;

                    // 7b. Live-verify ALL 9 new v5.8.2 upgrades (Randomizer, Phoenix, Hard to Kill Dwarf + FIXED SCALE,
                    //     Sharp Shooter, Protector, THE MACE, Spider wall-climb/web-pass, Birdy Elytra+ground poison, Level Up)!
                    var origPerksSnapshot = new java.util.LinkedHashMap<>(duelist.pickedPerks);
                    // Hard to Kill Dwarf: 0.80 scale (20% smaller) + shrunken hitbox (1.44m) + 15.0 HP!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.HARD_TO_KILL_DWARF, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean dwarfOk = Math.abs(simPlayer.getScale() - 0.80f) < 0.01f
                            && simPlayer.getBbHeight() < 1.55f
                            && Math.abs(simPlayer.getMaxHealth() - 15.0f) < 0.05f;

                    // Level Up: 28.0 HP (+4 hearts), 1.10 scale + taller hitbox, +10% move speed!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.LEVEL_UP, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean levelUpOk = Math.abs(simPlayer.getScale() - 1.10f) < 0.01f
                            && simPlayer.getBbHeight() > 1.90f
                            && Math.abs(simPlayer.getMaxHealth() - 28.0f) < 0.05f;

                    // Sharp Shooter (Bow + 2 Arrows) + Protector (3-dur Shield, 1 dur/hit) + THE MACE (2-dur Wind Burst I + 1 Wind Charge)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SHARP_SHOOTER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.PROTECTOR, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.THE_MACE, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    ItemStack protShield = simPlayer.getItemBySlot(EquipmentSlot.OFFHAND);
                    var blocksAtk = protShield.get(DataComponents.BLOCKS_ATTACKS);
                    ItemStack foundMace = ItemStack.EMPTY;
                    for (int sIdx = 0; sIdx < simPlayer.getInventory().getContainerSize(); sIdx++) {
                        ItemStack cand = simPlayer.getInventory().getItem(sIdx);
                        if (cand.is(Items.MACE)) {
                            foundMace = cand;
                            break;
                        }
                    }
                    int wbLvl = foundMace.getEnchantments()
                            .getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.WIND_BURST));
                    boolean sharpProtMaceOk = simPlayer.getInventory().countItem(Items.BOW) > 0
                            && simPlayer.getInventory().countItem(Items.ARROW) == 2
                            && protShield.is(Items.SHIELD) && protShield.getMaxDamage() == 3
                            && blocksAtk != null && blocksAtk.itemDamage().apply(10.0f) == 1
                            && foundMace.is(Items.MACE) && foundMace.getMaxDamage() == 2 && wbLvl == 1
                            && simPlayer.getInventory().countItem(Items.WIND_CHARGE) == 1;

                    // Spider (8 Cobwebs, 15 HP, wall climbing via onClimbable, zero cobweb slowdown!)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SPIDER, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    simPlayer.horizontalCollision = true;
                    boolean spiderClimbOk = simPlayer.onClimbable();
                    simPlayer.horizontalCollision = false;
                    boolean spiderOk = simPlayer.getInventory().countItem(Items.COBWEB) == 8
                            && Math.abs(simPlayer.getMaxHealth() - 15.0f) < 0.05f
                            && rg.hasActiveSpider(simPlayer.getUUID())
                            && spiderClimbOk;

                    // Birdy (Elytra + 5 Fireworks + 15 HP) + Randomizer + Phoenix rebirth (50% less HP after 30 ticks!)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.BIRDY, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.RANDOMIZER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.PHOENIX, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean birdyEquipOk = simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                            && simPlayer.getInventory().countItem(Items.FIREWORK_ROCKET) == 5
                            && Math.abs(simPlayer.getMaxHealth() - 15.0f) < 0.05f;
                    // Tick countdown into FIGHTING so Randomizer rolls effects + Phoenix revives at 50% less HP (15 -> 7.5 HP)!
                    for (int t = 0; t < 65; t++) {
                        rg.tick(server);
                    }
                    boolean randomizerRolledOk = duelist.activeRandomizerEffects.size() == 2
                            && simPlayer.getActiveEffects().size() >= 2;
                    simPlayer.setOnGround(true);
                    rg.tick(server);
                    boolean birdyGroundPoisonOk = simPlayer.hasEffect(MobEffects.POISON);
                    double maxHpBeforePhoenix = simPlayer.getMaxHealth();
                    rg.onAllowDeath(simPlayer, rLvl.damageSources().generic(), 99.0f);
                    boolean phoenixTriggered = duelist.phoenixRebirthing && duelist.phoenixRevivesRemaining == 0;
                    for (int t = 0; t < io.github.landrcy.finlandia.rounds.RoundsGame.PHOENIX_REBIRTH_TICKS; t++) {
                        rg.tick(server);
                    }
                    boolean phoenixRevivedHalfHp = phoenixTriggered
                            && !duelist.phoenixRebirthing
                            && !simPlayer.isInvisible()
                            && Math.abs(simPlayer.getMaxHealth() - (maxHpBeforePhoenix * 0.5)) < 0.1;

                    // 7c. Live-verify ALL 11 new v5.8.4 upgrades + stacked 1-heart (2.0 HP) min floor!
                    // Stacked HP downs -> exact 2.0 HP (1 full heart) floor!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.HARD_TO_KILL_DWARF, 5);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.CACTUS, 5);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean minOneHeartOk = Math.abs(simPlayer.getMaxHealth() - 2.0f) < 0.05f;

                    // Demolitionist (2 Instant TNT + Blast Prot IV Boots + breaks ALL blocks & restores cleanly!)
                    // + Giant Sword (2x item model + exact 3x slower wind-up modifier) + Bouncy (16 Pink Bouncy Balls + zero fall dmg!)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.DEMOLITIONIST, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GIANT_SWORD, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.BOUNCY, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    ItemStack giantSword = simPlayer.getInventory().getItem(0);
                    int blastProtLvl = simPlayer.getItemBySlot(EquipmentSlot.FEET).getEnchantments()
                            .getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.BLAST_PROTECTION));
                    double giantAtkSpeedMod = giantSword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,
                                    net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                            .modifiers().stream()
                            .filter(m -> m.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED))
                            .mapToDouble(m -> m.modifier().amount())
                            .findFirst().orElse(0.0);
                    boolean demoGiantBouncyOk = simPlayer.getInventory().countItem(Items.TNT) == 2
                            && blastProtLvl == 4
                            && FinlandiaMod.id("giant_iron_sword").equals(giantSword.get(DataComponents.ITEM_MODEL))
                            && Math.abs(giantAtkSpeedMod - (1.6 / 3.0 - 4.0)) < 0.02
                            && simPlayer.getInventory().countItem(Items.SLIME_BALL) == 16
                            && !rg.onAllowDamage(simPlayer, rLvl.damageSources().fall(), 8.0f);

                    // Witch's Brew (3 splash potions) + Ghost (Phantom Membrane) + Blink (2 Pearls, 0 pearl dmg!) + Swapper + Double Jump + Cactus + Berserker + Thor's
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.WITCHS_BREW, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GHOST, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.BLINK, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SWAPPER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.DOUBLE_JUMP, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.CACTUS, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.RAGE_BERSERKER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.THORS_HAMMER, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean blinkZeroPearlDmg = !rg.onAllowDamage(simPlayer, rLvl.damageSources().enderPearl(), 5.0f);
                    boolean witchGhostBlinkSwapOk = simPlayer.getInventory().countItem(Items.SPLASH_POTION) == 3
                            && simPlayer.getInventory().countItem(Items.PHANTOM_MEMBRANE) == 1
                            && simPlayer.getInventory().countItem(Items.ENDER_PEARL) == 2
                            && simPlayer.getInventory().countItem(Items.SNOWBALL) == 1
                            && blinkZeroPearlDmg;

                    // 7d. Live-verify merged v5.8.7 upgrades (Icy, Shrink Ray, Sniper, Vampire Bite, Lava Walker, Last Breath)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.ICY, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SHRINK_RAY, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SNIPER_SHOT, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.VAMPIRE_BITE, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.LAVA_WALKER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.LAST_BREATH, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean hasSniperBow = false;
                    for (int s = 0; s < simPlayer.getInventory().getContainerSize(); s++) {
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.isSniperBow(simPlayer.getInventory().getItem(s))) {
                            hasSniperBow = true;
                            break;
                        }
                    }
                    double shrinkScale = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                    boolean lavaImmuneOk = !rg.onAllowDamage(simPlayer, rLvl.damageSources().lava(), 4.0f);
                    boolean lastBreathSaved = !rg.onAllowDeath(simPlayer, rLvl.damageSources().generic(), 99.0f)
                            && Math.abs(simPlayer.getHealth() - 1.0f) < 0.05f
                            && duelist.lastBreathCooldownTicks == 120;
                    boolean merged10UpgradesOk = simPlayer.getInventory().countItem(Items.ICE) == 12
                            && rg.hasActiveIcy(simPlayer.getUUID())
                            && rg.hasShrinkKnockback(simPlayer.getUUID())
                            && Math.abs(shrinkScale - 0.50) < 0.02
                            && Math.abs(simPlayer.getMaxHealth() - 5.0f) < 0.05f
                            && hasSniperBow
                            && simPlayer.getInventory().countItem(Items.ARROW) == 3
                            && lavaImmuneOk
                            && lastBreathSaved;

                    // 7e. Live-verify ALL 10 Super Rare cursed perks (v5.8.8 -> v5.8.15 instant Pearlbound)!
                    // Pearlbound: 0 move speed, 0 jump, instant 0-CD Pearlbound Pearl, 0 pearl dmg
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.PEARLBOUND, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    int pbSlot = -1;
                    net.minecraft.world.item.ItemStack pbStack = net.minecraft.world.item.ItemStack.EMPTY;
                    for (int s = 0; s < simPlayer.getInventory().getContainerSize(); s++) {
                        net.minecraft.world.item.ItemStack st = simPlayer.getInventory().getItem(s);
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.isPearlboundPearl(st)) {
                            pbSlot = s;
                            pbStack = st;
                            break;
                        }
                    }
                    boolean pbInstantNoCd = false;
                    if (pbSlot >= 0 && !pbStack.has(net.minecraft.core.component.DataComponents.USE_COOLDOWN)) {
                        int prevSelected = simPlayer.getInventory().getSelectedSlot();
                        if (pbSlot < 9) {
                            simPlayer.getInventory().setSelectedSlot(pbSlot);
                        } else {
                            simPlayer.getInventory().setItem(0, pbStack);
                            simPlayer.getInventory().setSelectedSlot(0);
                        }
                        var pbThrow1 = rg.onUseItem(simPlayer, net.minecraft.world.InteractionHand.MAIN_HAND);
                        var pbThrow2 = rg.onUseItem(simPlayer, net.minecraft.world.InteractionHand.MAIN_HAND);
                        net.minecraft.world.item.ItemStack heldAfter = simPlayer.getMainHandItem();
                        pbInstantNoCd = pbThrow1 == net.minecraft.world.InteractionResult.SUCCESS
                                && pbThrow2 == net.minecraft.world.InteractionResult.SUCCESS
                                && io.github.landrcy.finlandia.rounds.RoundsGame.isPearlboundPearl(heldAfter)
                                && !simPlayer.getCooldowns().isOnCooldown(heldAfter);
                        simPlayer.getInventory().setSelectedSlot(prevSelected);
                    }
                    boolean pearlboundOk = pbSlot >= 0
                            && pbInstantNoCd
                            && simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < 0.001
                            && simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH) < 0.001
                            && !rg.onAllowDamage(simPlayer, rLvl.damageSources().enderPearl(), 5.0f);

                    // Glass Titan: 2x scale, 5.5 reach, 1.0 KB res, 4.0 HP max cap
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GLASS_TITAN, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean glassTitanOk = Math.abs(simPlayer.getMaxHealth() - 4.0f) < 0.05f
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) - 2.0) < 0.05
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE) - 5.5) < 0.05
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) - 1.0) < 0.05;

                    // Berserker's Debt: Sharp V Netherite Sword, Prot II Diamond Armor, heal blocked, swing costs 1.5 hearts (3 HP)
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.BERSERKERS_DEBT, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    ItemStack bdSword = simPlayer.getInventory().getItem(0);
                    int bdSharp = bdSword.getEnchantments().getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
                    float hpBeforeSwing = simPlayer.getHealth();
                    rg.onPlayerMissedSwing(simPlayer);
                    float hpAfterSwing = simPlayer.getHealth();
                    simPlayer.heal(4.0f); // Should be blocked by RoundsNoHealMixin!
                    boolean berserkersDebtOk = bdSword.is(Items.NETHERITE_SWORD)
                            && bdSharp == 5
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)
                            && rg.isHealingBlocked(simPlayer.getUUID())
                            && Math.abs((hpBeforeSwing - hpAfterSwing) - 3.0f) < 0.1f
                            && Math.abs(simPlayer.getHealth() - hpAfterSwing) < 0.05f;

                    // Juggernaut Turret: 60 HP, 0 jump, Machine Bow + Gravity Flip: 4x KB, 0 fall dmg, 0.02 gravity
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.JUGGERNAUT_TURRET, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean hasMachineBow = false;
                    for (int s = 0; s < simPlayer.getInventory().getContainerSize(); s++) {
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.isMachineBow(simPlayer.getInventory().getItem(s))) {
                            hasMachineBow = true;
                            break;
                        }
                    }
                    boolean juggernautOk = Math.abs(simPlayer.getMaxHealth() - 60.0f) < 0.1f
                            && simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH) < 0.001
                            && hasMachineBow;

                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GRAVITY_FLIP, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean gravityFlipOk = Math.abs(rg.getIncomingKnockbackMultiplier(simPlayer.getUUID()) - 4.0) < 0.01
                            && !rg.onAllowDamage(simPlayer, rLvl.damageSources().fall(), 10.0f)
                            && simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) < 0.025;

                    // Weeping Angel + Time Bomb + Blind Fury + Skybound
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.WEEPING_ANGEL, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.TIME_BOMB, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.BLIND_FURY, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SKYBOUND, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean angelBombBlindSkyOk = Math.abs(simPlayer.getMaxHealth() - 40.0f) < 0.1f
                            && simPlayer.hasEffect(MobEffects.INVISIBILITY)
                            && simPlayer.hasEffect(MobEffects.BLINDNESS)
                            && simPlayer.hasEffect(MobEffects.DARKNESS)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                            && simPlayer.getInventory().countItem(Items.WIND_CHARGE) == 4
                            && duelist.timeBombTicks == 400;

                    // One-Punch Man: empty hands (weapons locked out!), 12 HP, miss launches sky-high (vy > 2.0)!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.ONE_PUNCH_MAN, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean bareHandsAtSpawn = simPlayer.getInventory().getItem(0).isEmpty();
                    simPlayer.setDeltaMovement(0, 0, 0);
                    rg.onPlayerMissedSwing(simPlayer);
                    boolean onePunchOk = bareHandsAtSpawn
                            && Math.abs(simPlayer.getMaxHealth() - 12.0f) < 0.1f
                            && duelist.onePunchUsed
                            && simPlayer.getDeltaMovement().y > 2.0;

                    // 7f. Live-verify sword ATTACK_DAMAGE stays full 6.0 across consecutive points WITHOUT swapping slot 0!
                    duelist.pickedPerks.clear();
                    simPlayer.getInventory().setSelectedSlot(0);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    double atkPt1 = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                    // Re-equip identical Iron Sword into slot 0 without changing selected hotbar slot:
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    double atkPt2 = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                    boolean noSwapSwordDmgOk = atkPt1 >= 5.9 && atkPt2 >= 5.9;

                    // 7g. Live-verify v5.8.12 upgrades: Pyromancer (2x fire dmg, -1 heart, +2 fireballs), Gust Knocker (3-dur KB II stick, 15% KB res), Decoy Clone (Mirror Orb -> decoy ArmorStand + 1.5s invis), Gravity Well (+2 Vortex Charges)!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.PYROMANCER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GUST_KNOCKER, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.DECOY_CLONE, 1);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GRAVITY_WELL, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    float pyroFireScaled = rg.scaleIncomingDamage(simPlayer, rLvl.damageSources().onFire(), 2.0f);
                    boolean hasGustStick = false;
                    int decoySlot = -1;
                    int vortexCount = 0;
                    for (int s = 0; s < 36; s++) {
                        ItemStack st = simPlayer.getInventory().getItem(s);
                        String id = io.github.landrcy.finlandia.hub.HubItems.getItemId(st);
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.ITEM_GUST_KNOCKER.equals(id)
                                && st.getMaxDamage() == 3) {
                            hasGustStick = true;
                        }
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.ITEM_DECOY_ORB.equals(id)) {
                            decoySlot = s;
                        }
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.ITEM_GRAVITY_WELL.equals(id)) {
                            vortexCount += st.getCount();
                        }
                    }
                    boolean decoySpawnedOk = false;
                    if (decoySlot >= 0) {
                        simPlayer.getInventory().setSelectedSlot(decoySlot);
                        rg.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                        var decoyClones = rLvl.getEntitiesOfClass(
                                net.minecraft.world.entity.decoration.Mannequin.class,
                                simPlayer.getBoundingBox().inflate(6.0),
                                m -> m.entityTags().contains("rounds_decoy_clone")
                        );
                        decoySpawnedOk = simPlayer.hasEffect(MobEffects.INVISIBILITY)
                                && duelist.ghostTicksRemaining >= 25
                                && !decoyClones.isEmpty();
                    }
                    boolean pack4PerksOk = Math.abs(simPlayer.getMaxHealth() - 18.0f) < 0.1f
                            && Math.abs(pyroFireScaled - 4.0f) < 0.05f
                            && simPlayer.getInventory().countItem(Items.FIRE_CHARGE) == 2
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) - 0.15) < 0.02
                            && hasGustStick && decoySpawnedOk && vortexCount == 2;

                    // 7h. Live-verify v5.8.14 perk stacking: 2x Gust Knocker -> KB III (6 dur), 2x THE MACE -> Wind Burst II (4 dur), 2x Sharp Shooter -> Power I Bow, 2x Last Breath -> 4s (80t) & 2 HP!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.GUST_KNOCKER, 2);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.THE_MACE, 2);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SHARP_SHOOTER, 2);
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.LAST_BREATH, 2);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    var enchLookup = rLvl.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    int gustKbLvl = 0, gustDur = 0, maceWbLvl = 0, maceDur = 0, bowPowLvl = 0;
                    for (int s = 0; s < 36; s++) {
                        ItemStack st = simPlayer.getInventory().getItem(s);
                        String id = io.github.landrcy.finlandia.hub.HubItems.getItemId(st);
                        if (io.github.landrcy.finlandia.rounds.RoundsGame.ITEM_GUST_KNOCKER.equals(id)) {
                            gustDur = st.getMaxDamage();
                            gustKbLvl = enchLookup.get(net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK)
                                    .map(h -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(h, st)).orElse(0);
                        } else if (st.is(Items.MACE)) {
                            maceDur = st.getMaxDamage();
                            maceWbLvl = enchLookup.get(net.minecraft.world.item.enchantment.Enchantments.WIND_BURST)
                                    .map(h -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(h, st)).orElse(0);
                        } else if (st.is(Items.BOW)) {
                            bowPowLvl = enchLookup.get(net.minecraft.world.item.enchantment.Enchantments.POWER)
                                    .map(h -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(h, st)).orElse(0);
                        }
                    }
                    duelist.lastBreathCooldownTicks = 0;
                    boolean lb2xSaved = !rg.onAllowDeath(simPlayer, rLvl.damageSources().generic(), 99.0f)
                            && Math.abs(simPlayer.getHealth() - 2.0f) < 0.05f
                            && duelist.lastBreathCooldownTicks == 80;
                    // 7i. Live-verify v5.8.20 Shrink Ray (-50% HP + 0.5x scale) & Ant (3x smaller + 1 heart)!
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.SHRINK_RAY, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean shrinkHalfHpOk = Math.abs(simPlayer.getMaxHealth() - 10.0f) < 0.05f
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) - 0.50) < 0.01;
                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.put(io.github.landrcy.finlandia.rounds.RoundsPerk.ANT, 1);
                    rg.equipDuelistForPoint(simPlayer, duelist, rLvl);
                    boolean antOk = Math.abs(simPlayer.getMaxHealth() - 2.0f) < 0.05f
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) - (1.0 / 3.0)) < 0.01;
                    boolean perkStackingOk = gustKbLvl == 3 && gustDur == 6
                            && maceWbLvl == 2 && maceDur == 4
                            && bowPowLvl == 1
                            && lb2xSaved && shrinkHalfHpOk && antOk;

                    boolean superRares10Ok = pearlboundOk && glassTitanOk && berserkersDebtOk
                            && juggernautOk && gravityFlipOk && angelBombBlindSkyOk && onePunchOk && noSwapSwordDmgOk && pack4PerksOk && perkStackingOk;

                    duelist.pickedPerks.clear();
                    duelist.pickedPerks.putAll(origPerksSnapshot);

                    // 8. Win Round 5 -> verify MATCH_END reached cleanly at First-to-5!
                    rg.awardPoint(duelist, duelist, server);
                    rg.awardPoint(duelist, duelist, server);
                    boolean matchWonOk = rg.getState() == io.github.landrcy.finlandia.rounds.RoundsGame.State.MATCH_END
                            && duelist != null && duelist.roundWins == 5;

                    boolean all45UpgradesOk = perksPackOk && oldFaithfulOk && sharpSwordsOk && bedwarsUpgradeOk && dashUpgradeOk
                            && dwarfOk && levelUpOk && sharpProtMaceOk && spiderOk
                            && birdyEquipOk && birdyGroundPoisonOk && randomizerRolledOk && phoenixRevivedHalfHp
                            && minOneHeartOk && demoGiantBouncyOk && witchGhostBlinkSwapOk && merged10UpgradesOk && superRares10Ok;
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] ROUNDS LIVE => dimAndArena={}, all6CustomMaps+8Pads={}, randomMapPerRound({}->{}=>{})={}, configMenu(loserOnly+unlim)={}, openingDraft+book={}, baseKit(PlainIron+NoBow+ZeroSat)={}, 2ptRound(mid={},roundPause3s={},rd1Draft={}), upgrades49(Perks!={},OldFaithful={},Sharp={},Bedwars={},Dash+0H={},DwarfScale={},LevelUp={},Bow+Prot3+Mace={},Spider={},Birdy={},Rand5s={},PhoenixHalfHP={},Min1Heart={},Demo+Giant2x+Bouncy={},Witch+Ghost+Blink+Swap={},Merged10={},SuperRares10={},PyroGustDecoyVortex={})={}, matchFT5={}",
                            dimAndArenaOk, all6MapsBuiltOk,
                            round1Map.getId(), round2Map.getId(), round3Map.getId(), randomMapEveryRoundOk,
                            configWorks, openingDraftOk, baseKitOk,
                            midRoundPointOk, enteredRoundPause, round1DraftOk,
                            perksPackOk, oldFaithfulOk, sharpSwordsOk, bedwarsUpgradeOk, dashUpgradeOk,
                            dwarfOk, levelUpOk, sharpProtMaceOk, spiderOk, (birdyEquipOk && birdyGroundPoisonOk), randomizerRolledOk, phoenixRevivedHalfHp,
                            minOneHeartOk, demoGiantBouncyOk, witchGhostBlinkSwapOk, merged10UpgradesOk, superRares10Ok, pack4PerksOk,
                            all45UpgradesOk, matchWonOk);
                    if (!dimAndArenaOk || !all6MapsBuiltOk || !randomMapEveryRoundOk || !configWorks || !openingDraftOk || !baseKitOk
                            || !midRoundPointOk || !round1DraftOk || !all45UpgradesOk || !matchWonOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] ROUNDS LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "kitevolution", 20);
                    transition(Stage.KIT_EVOLUTION_JOIN);
                }
            }
            case KIT_EVOLUTION_JOIN -> {
                ServerLevel keLvl = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.KIT_EVOLUTION_DIMENSION);
                var ke = FinlandiaMod.getArcadeManager().getKitEvolutionGame();
                ChunkPos sp = chunkOf(new BlockPos(0, io.github.landrcy.finlandia.kitevolution.KitEvolutionArenaBuilder.BASE_Y, 0));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Kit Evolution FFA", keLvl, sp);
                    boolean dimAndBaseplateOk = simPlayer.level() == keLvl
                            && ke.getState() == io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.State.LOBBY
                            && keLvl.getBlockState(new BlockPos(5, io.github.landrcy.finlandia.kitevolution.KitEvolutionArenaBuilder.BASE_Y, 5)).is(Blocks.STONE)
                            && keLvl.getBlockState(new BlockPos(0, io.github.landrcy.finlandia.kitevolution.KitEvolutionArenaBuilder.BASE_Y, 0)).is(Blocks.CHISELED_STONE_BRICKS)
                            && !keLvl.getBlockState(new BlockPos(0, io.github.landrcy.finlandia.kitevolution.KitEvolutionArenaBuilder.LOBBY_Y, 0)).isAir();

                    // 1. Start Round 1 -> verify SURVIVAL + exact default kit (Full Leather + Stone Sword + Stone Axe)
                    boolean started = ke.startFromLobby(simPlayer, server);
                    boolean baseKitOk = started
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                            && simPlayer.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET)
                            && simPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)
                            && simPlayer.getItemBySlot(EquipmentSlot.LEGS).is(Items.LEATHER_LEGGINGS)
                            && simPlayer.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS)
                            && simPlayer.getInventory().getItem(0).is(Items.STONE_SWORD)
                            && simPlayer.getInventory().getItem(1).is(Items.STONE_AXE);

                    // 2. Win round -> 2.5s ROUND_PAUSE -> transitions into Creative KIT_EDITING!
                    ke.declareRoundWinner(simPlayer.getUUID(), server);
                    boolean enteredPause = ke.getState() == io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.State.ROUND_PAUSE;
                    for (int t = 0; t < io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.ROUND_PAUSE_TICKS; t++) {
                        ke.tick(server);
                    }
                    boolean enteredCreativeEdit = enteredPause
                            && ke.getState() == io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.State.KIT_EDITING
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.CREATIVE;

                    // 3. Test non-OP /enchant sharpness 5 on Stone Sword + add Mace in slot 2 + /durablity 1 (and /durability!)
                    simPlayer.getInventory().setSelectedSlot(0);
                    server.getCommands().performPrefixedCommand(simPlayer.createCommandSourceStack(), "enchant sharpness 5");
                    simPlayer.getInventory().setItem(2, new ItemStack(Items.MACE, 1));
                    simPlayer.getInventory().setSelectedSlot(2);
                    server.getCommands().performPrefixedCommand(simPlayer.createCommandSourceStack(), "durablity 1");
                    var enchReg = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    int sharpLvl = simPlayer.getInventory().getItem(0).getEnchantments()
                            .getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
                    ItemStack editedMace = simPlayer.getInventory().getItem(2);
                    boolean enchantAndDurabilityOk = sharpLvl == 5
                            && editedMace.is(Items.MACE)
                            && editedMace.getMaxDamage() == 1
                            && editedMace.getDamageValue() == 0;

                    // 4. Run /done -> saves Evolved Kit & launches Round 2 with Sharpness V Stone Sword + 1-dur Mace!
                    server.getCommands().performPrefixedCommand(simPlayer.createCommandSourceStack(), "done");
                    ItemStack r2Sword = simPlayer.getInventory().getItem(0);
                    ItemStack r2Mace = simPlayer.getInventory().getItem(2);
                    boolean evolvedRound2Ok = ke.getEvolutionCount() == 1
                            && ke.getState() == io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.State.COUNTDOWN
                            && simPlayer.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                            && r2Sword.getEnchantments().getLevel(enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)) == 5
                            && r2Mace.is(Items.MACE) && r2Mace.getMaxDamage() == 1;

                    // 5. Reset kit cleanly back to base for next match
                    ke.resetKitCommand(simPlayer, server);
                    boolean resetOk = ke.getEvolutionCount() == 0
                            && ke.getSharedKitCopy()[2].isEmpty()
                            && ke.getSharedKitCopy()[0].is(Items.STONE_SWORD);

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] KIT EVOLUTION FFA LIVE => baseplate={}, baseKit(Leather+StoneSword+Axe)={}, creativeEdit={}, nonOpEnchant+durablity1={}, evolvedRound2(Sharp5+1durMace)={}, reset={}",
                            dimAndBaseplateOk, baseKitOk, enteredCreativeEdit, enchantAndDurabilityOk, evolvedRound2Ok, resetOk);
                    if (!dimAndBaseplateOk || !baseKitOk || !enteredCreativeEdit || !enchantAndDurabilityOk || !evolvedRound2Ok || !resetOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] KIT EVOLUTION FFA LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "gungame", 24);
                    transition(Stage.GUN_GAME_JOIN);
                }
            }
            case GUN_GAME_JOIN -> {
                ServerLevel ggLvl = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.GUN_GAME_DIMENSION);
                var gg = FinlandiaMod.getArcadeManager().getGunGame();
                ChunkPos sp = chunkOf(new BlockPos(0, io.github.landrcy.finlandia.gungame.GunGameArenaBuilder.ORIGIN_Y + 20, 0));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Gun Game (Timberbasin Hollow)", ggLvl, sp);
                    int oy = io.github.landrcy.finlandia.gungame.GunGameArenaBuilder.ORIGIN_Y;
                    boolean arenaOk = simPlayer.level() == ggLvl
                            && gg.getState() == io.github.landrcy.finlandia.gungame.GunGame.State.LOBBY
                            && !ggLvl.getBlockState(new BlockPos(0, oy + 20, 0)).isAir()
                            && !ggLvl.getBlockState(new BlockPos(0, oy + 24, -7)).isAir()
                            && ggLvl.getBlockState(new BlockPos(0, oy + 20, -29)).is(Blocks.EMERALD_BLOCK);

                    // Start Randomized 10-Weapon Gun Game & tick 3s countdown -> PLAYING
                    boolean started = gg.startFromLobby(simPlayer, server);
                    for (int t = 0; t < 65; t++) {
                        gg.tick(server);
                    }
                    var activeLadder = gg.getActiveLadder();
                    ItemStack tier0Stack = simPlayer.getInventory().getItem(0);
                    boolean equippedOk = started
                            && gg.getState() == io.github.landrcy.finlandia.gungame.GunGame.State.PLAYING
                            && activeLadder.size() == 10
                            && tier0Stack.is(activeLadder.get(0));

                    // Verify randomized ladder covers all 10 unique weapons across tiers 0..9!
                    java.util.Set<net.minecraft.world.item.Item> seenTierWeapons = new java.util.HashSet<>();
                    for (int tier = 0; tier < activeLadder.size(); tier++) {
                        gg.promoteWeapon(simPlayer, tier, server);
                        ItemStack s = simPlayer.getInventory().getItem(0);
                        if (s.is(activeLadder.get(tier))) {
                            seenTierWeapons.add(s.getItem());
                        }
                    }
                    boolean allTenPromotedOk = seenTierWeapons.size() == 10;

                    // Live Physical Bullet Ballistics Audit: equip SA-35 9mm, fire actual FinlandiaBulletEntity rounds
                    // at a test zombie 5 blocks ahead, tick bullets in flight, verify rapid-fire + headshot kill + reload!
                    var sa35 = io.github.landrcy.finlandia.gungame.FinlandiaItems.SA35_PISTOL;
                    ItemStack pistol = sa35.createLoadedGunStack();
                    simPlayer.getInventory().setItem(0, pistol);
                    simPlayer.teleportTo(ggLvl, 0.5, oy + 21.02, -2.5, Set.of(), 0.0f, 0.0f, true);

                    var dummy = EntityTypes.ZOMBIE.create(ggLvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    boolean rapidFireOk = false;
                    boolean headshotKillOk = false;
                    boolean reloadOk = false;
                    boolean barrettOneTapOk = false;
                    boolean railgunOk = false;
                    if (dummy != null) {
                        dummy.setPos(0.5, oy + 21.0, 2.5);
                        dummy.setNoAi(true);
                        dummy.setHealth(20.0f);
                        ggLvl.addFreshEntity(dummy);

                        // Aim at torso (+0.85m above feet -> pitch ~ +8.8 deg) and fire physical 9mm bullets!
                        simPlayer.setYRot(0.0f);
                        simPlayer.setXRot(8.8f);
                        simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.SA35_PISTOL_ID);
                        sa35.performServerShot(ggLvl, simPlayer, pistol, InteractionHand.MAIN_HAND, true, 1.0f);
                        for (int bt = 0; bt < 5; bt++) {
                            for (var b : ggLvl.getEntities(io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET, e -> e.isAlive())) {
                                b.tick();
                            }
                        }
                        float hpAfter1 = dummy.getHealth();
                        simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.SA35_PISTOL_ID);
                        sa35.performServerShot(ggLvl, simPlayer, pistol, InteractionHand.MAIN_HAND, true, 1.0f);
                        for (int bt = 0; bt < 5; bt++) {
                            for (var b : ggLvl.getEntities(io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET, e -> e.isAlive())) {
                                b.tick();
                            }
                        }
                        float hpAfter2 = dummy.getHealth();
                        int ammoAfter2 = sa35.getAmmo(pistol);
                        rapidFireOk = (hpAfter1 <= 15.0f)
                                && (hpAfter2 <= 9.5f)
                                && (hpAfter2 < hpAfter1 - 4.0f)
                                && ammoAfter2 == 13
                                && io.github.landrcy.finlandia.gungame.FinlandiaGunItem.getShotSeq(pistol) == 2;

                        // Aim at head (-0.7 deg) -> physical 9mm headshot kills remaining HP!
                        simPlayer.setXRot(-0.7f);
                        simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.SA35_PISTOL_ID);
                        sa35.performServerShot(ggLvl, simPlayer, pistol, InteractionHand.MAIN_HAND, true, 1.0f);
                        for (int bt = 0; bt < 5; bt++) {
                            for (var b : ggLvl.getEntities(io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET, e -> e.isAlive())) {
                                b.tick();
                            }
                        }
                        headshotKillOk = !dummy.isAlive() && sa35.getAmmo(pistol) == 12;
                        if (dummy.isAlive()) {
                            dummy.discard();
                        }

                        // Tactical R-key reload restores 15/15 and increments reload_seq
                        simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.SA35_PISTOL_ID);
                        sa35.performReload(ggLvl, simPlayer, pistol);
                        reloadOk = sa35.getAmmo(pistol) == 15
                                && simPlayer.getCooldowns().isOnCooldown(pistol)
                                && io.github.landrcy.finlandia.gungame.FinlandiaGunItem.getReloadSeq(pistol) == 1;

                        // Live Barrett .50 BMG physical piercing bullet 1-tap headshot test!
                        var barrett = io.github.landrcy.finlandia.gungame.FinlandiaItems.BARRETT_M82A1;
                        ItemStack barrettStack = barrett.createLoadedGunStack();
                        simPlayer.getInventory().setItem(0, barrettStack);
                        var sniperTarget = EntityTypes.SKELETON.create(ggLvl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                        if (sniperTarget != null) {
                            sniperTarget.setPos(0.5, oy + 21.0, 4.5);
                            sniperTarget.setNoAi(true);
                            sniperTarget.setHealth(20.0f);
                            ggLvl.addFreshEntity(sniperTarget);
                            simPlayer.setYRot(0.0f);
                            simPlayer.setXRot(-0.8f);
                            simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.BARRETT_M82A1_ID);
                            barrett.performServerShot(ggLvl, simPlayer, barrettStack, InteractionHand.MAIN_HAND, true, 1.0f);
                            for (int bt = 0; bt < 4; bt++) {
                                for (var b : ggLvl.getEntities(io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET, e -> e.isAlive())) {
                                    b.tick();
                                }
                            }
                            barrettOneTapOk = !sniperTarget.isAlive() && barrett.getAmmo(barrettStack) == 4;
                            if (sniperTarget.isAlive()) {
                                sniperTarget.discard();
                            }
                        }

                        // Live Railgun physical electromagnetic bolt test + Gravity Hammer slam
                        var rail = io.github.landrcy.finlandia.gungame.FinlandiaItems.RAILGUN;
                        ItemStack railStack = rail.createLoadedGunStack();
                        simPlayer.getInventory().setItem(0, railStack);
                        simPlayer.getCooldowns().removeCooldown(io.github.landrcy.finlandia.gungame.FinlandiaItems.RAILGUN_ID);
                        rail.performServerShot(ggLvl, simPlayer, railStack, InteractionHand.MAIN_HAND, true, 1.0f);
                        railgunOk = rail.getAmmo(railStack) == 3;
                        for (int bt = 0; bt < 4; bt++) {
                            for (var b : ggLvl.getEntities(io.github.landrcy.finlandia.gungame.FinlandiaEntities.BULLET, e -> e.isAlive())) {
                                b.tick();
                            }
                        }
                        ItemStack hammerStack = io.github.landrcy.finlandia.gungame.FinlandiaItems.GRAVITY_HAMMER.createReadyStack();
                        simPlayer.getInventory().setItem(0, hammerStack);
                        hammerStack.getItem().use(ggLvl, simPlayer, InteractionHand.MAIN_HAND);

                        boolean allTenWeaponsOk = allTenPromotedOk && barrettOneTapOk && railgunOk
                                && io.github.landrcy.finlandia.gungame.FinlandiaSounds.isInitialized();

                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] GUN GAME LIVE (Timberbasin Hollow + Physical Bullets + 10 Randomized Weapons) => arena={}, equipped={}, rapidFirePhysBullets={}(hp1={},hp2={},ammo2={}), headshotKill={}, reload={}, arsenal10(all10={},barrett1Tap={},railgun={})={}",
                                arenaOk, equippedOk, rapidFireOk, String.format("%.2f", hpAfter1), String.format("%.2f", hpAfter2),
                                ammoAfter2, headshotKillOk, reloadOk, allTenPromotedOk, barrettOneTapOk, railgunOk, allTenWeaponsOk);
                        if (!allTenWeaponsOk) {
                            rapidFireOk = false;
                        }
                    }
                    if (!arenaOk || !equippedOk || !rapidFireOk || !headshotKillOk || !reloadOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] GUN GAME LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "swing", 38);
                    transition(Stage.SWING_JOIN);
                }
            }
            case SWING_JOIN -> {
                ServerLevel swLvl = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.SWING_DIMENSION);
                var swingGame = FinlandiaMod.getArcadeManager().getSwingGame();
                var engine = FinlandiaMod.getArcadeManager().getSwingEngine();
                ChunkPos sp = chunkOf(new BlockPos(0, io.github.landrcy.finlandia.swing.SwingArenaBuilder.ORIGIN_Y, 0));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Swing City Test Plaza", swLvl, sp);
                    int oy = io.github.landrcy.finlandia.swing.SwingArenaBuilder.ORIGIN_Y;
                    boolean plazaOk = simPlayer.level() == swLvl
                            && swingGame.isParticipant(simPlayer.getUUID())
                            && engine.isEnabled(simPlayer.getUUID())
                            && !swLvl.getBlockState(new BlockPos(0, oy + 18, 0)).isAir()
                            && !swLvl.getBlockState(new BlockPos(20, oy + 40, -34)).isAir()
                            && io.github.landrcy.finlandia.swing.SwingEngine.TOOL_ELASTIC_HANDS.equals(
                                    io.github.landrcy.finlandia.swing.SwingEngine.getSwingToolId(simPlayer.getInventory().getItem(0)));

                    // Test shooting Left Arm straight up at the central Y+18 overhead swing beam!
                    simPlayer.setXRot(-90.0f);
                    engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                            io.github.landrcy.finlandia.network.SwingActionPayload.LEFT_ARM_SHOOT, 1.0f));
                    var st = engine.getState(simPlayer.getUUID());
                    boolean leftAnchorOk = st != null && st.leftAnchored;

                    // Test Space Launch release + Stilt Legs growth + Balloon Torso + Tiny Mode + Reset!
                    engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                            io.github.landrcy.finlandia.network.SwingActionPayload.SWING_LAUNCH, 1.0f));
                    boolean launchReleasedOk = st != null && !st.leftAnchored;

                    for (int i = 0; i < 15; i++) {
                        engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                                io.github.landrcy.finlandia.network.SwingActionPayload.LEG_DELTA, 0.25f));
                        swingGame.tick(server);
                    }
                    double stepOnStilts = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT);
                    boolean stiltsOk = st != null && st.legScale > 2.5f && stepOnStilts > 1.2;

                    engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                            io.github.landrcy.finlandia.network.SwingActionPayload.TOGGLE_BALLOON, 1.0f));
                    engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                            io.github.landrcy.finlandia.network.SwingActionPayload.TOGGLE_TINY, 1.0f));
                    double tinyScale = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                    double balloonGrav = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
                    boolean morphsOk = st != null && st.balloonOn && st.tinyOn
                            && Math.abs(tinyScale - 0.35) < 0.02 && balloonGrav < 0.05;

                    engine.handleAction(simPlayer, new io.github.landrcy.finlandia.network.SwingActionPayload(
                            io.github.landrcy.finlandia.network.SwingActionPayload.RESET_BODY, 1.0f));
                    boolean resetOk = st != null && !st.balloonOn && !st.tinyOn
                            && Math.abs(simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) - 1.0) < 0.02;

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] SWING LIVE => plaza={}, leftArmAnchor={}, spaceLaunch={}, stilts(legScale={},step={})={}, morphs(tiny={},balloonGrav={})={}, reset={}",
                            plazaOk, leftAnchorOk, launchReleasedOk,
                            st != null ? String.format("%.2f", st.legScale) : "0",
                            String.format("%.2f", stepOnStilts), stiltsOk,
                            String.format("%.2f", tinyScale), String.format("%.3f", balloonGrav),
                            morphsOk, resetOk);
                    if (!plazaOk || !leftAnchorOk || !launchReleasedOk || !stiltsOk || !morphsOk || !resetOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SWING LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "testing", 42);
                    transition(Stage.TESTING_GROUNDS_JOIN);
                }
            }
            case TESTING_GROUNDS_JOIN -> {
                ServerLevel tgLvl = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION);
                var tg = FinlandiaMod.getArcadeManager().getTestingGroundsGame();
                var engine = FinlandiaMod.getArcadeManager().getSwingEngine();
                ChunkPos sp = chunkOf(new BlockPos(0, io.github.landrcy.finlandia.testing.TestingGroundsArenaBuilder.ORIGIN_Y, 0));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("All-Games Testing Grounds", tgLvl, sp);
                    int oy = io.github.landrcy.finlandia.testing.TestingGroundsArenaBuilder.ORIGIN_Y;
                    boolean arenaOk = simPlayer.level() == tgLvl
                            && tg.isParticipant(simPlayer.getUUID())
                            && engine.isEnabled(simPlayer.getUUID())
                            && !tgLvl.getBlockState(new BlockPos(0, oy, -108)).isAir()
                            && tgLvl.getBlockState(new BlockPos(-9, oy + 2, -32)).is(Blocks.GLASS_PANE)
                            && tgLvl.getBlockState(new BlockPos(-28, oy + 2, -2)).is(Blocks.END_STONE)
                            && !tgLvl.getBlockState(new BlockPos(44, oy + 36, -22)).isAir();

                    int dummyCount = tgLvl.getEntities(EntityTypes.MANNEQUIN, e -> e.isAlive()).size();
                    boolean dummiesOk = dummyCount >= 8;
                    boolean armoryStarOk = simPlayer.getInventory().getItem(7).is(Items.NETHER_STAR);

                    // Verify Armory Menu opens and Arena Reset executes cleanly
                    io.github.landrcy.finlandia.testing.TestingGroundsMenu.open(simPlayer, tg);
                    boolean menuOpenedOk = simPlayer.containerMenu instanceof io.github.landrcy.finlandia.testing.TestingGroundsMenu;
                    simPlayer.closeContainer();
                    tg.resetArenaAndDummies(tgLvl);

                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] TESTING GROUNDS LIVE => arena5Zones={}, dummies(count={})={}, armoryStar={}, armoryMenu={}, swingEnabled={}",
                            arenaOk, dummyCount, dummiesOk, armoryStarOk, menuOpenedOk, engine.isEnabled(simPlayer.getUUID()));
                    if (!arenaOk || !dummiesOk || !armoryStarOk || !menuOpenedOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] TESTING GROUNDS LIVE verification failed!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "survival", 47);
                    transition(Stage.SURVIVAL_JOIN);
                }
            }
            case SURVIVAL_JOIN -> {
                ServerLevel ow = server.overworld();
                ChunkPos sp = chunkOf(BlockPos.containing(simPlayer.position()));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Survival Overworld", ow, sp);
                    double bbs = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED);
                    double atkSpd = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
                    double kbRes = simPlayer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                    if (simPlayer.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Non-SURVIVAL mode leaked into Survival! mode={}",
                                simPlayer.gameMode.getGameModeForPlayer());
                        failedChecks++;
                    }
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Survival!");
                        failedChecks++;
                    }
                    if (Math.abs(bbs - 1.0) >= 0.01 || Math.abs(atkSpd - 4.0) >= 0.05 || Math.abs(kbRes) >= 0.01) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Leaked attributes in Survival! bbs={}, atkSpd={}, kbRes={}",
                                bbs, atkSpd, kbRes);
                        failedChecks++;
                    }
                    if (FinlandiaMod.getArcadeManager().shouldAllowNaturalDayNight()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Natural day/night flag leaked after leaving Manhunt/Advancement Hunters!");
                        failedChecks++;
                    }
                    if (ow.isRaining() || ow.isThundering()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Weather active in Survival Overworld!");
                        failedChecks++;
                    }
                    clickMenuSlot(server, "hub", 49);
                    transition(Stage.RETURN_HUB);
                }
            }
            case RETURN_HUB -> {
                ServerLevel vl = FinlandiaWorlds.getVoidLevel(server);
                ChunkPos sp = chunkOf(FinlandiaWorlds.HUB_CENTER);
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Return to Sky Hub", vl, sp);
                    boolean hasSpeed = simPlayer.hasEffect(MobEffects.SPEED)
                            && simPlayer.getEffect(MobEffects.SPEED).getAmplifier() >= 1;
                    boolean hasJump = simPlayer.hasEffect(MobEffects.JUMP_BOOST)
                            && simPlayer.getEffect(MobEffects.JUMP_BOOST).getAmplifier() >= 1;
                    if (!hasSpeed || !hasJump) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed II / Jump Boost II missing after return! speed={}, jump={}",
                                hasSpeed, hasJump);
                        failedChecks++;
                    }
                    boolean noAdminCmd = server.getCommands().getDispatcher().getRoot().getChild("fadmin") == null;
                    if (!noAdminCmd) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Unexpected admin command still registered!");
                        failedChecks++;
                    }
                    // Clean disconnect
                    FinlandiaMod.getArcadeManager().onPlayerDisconnect(simPlayer, server);
                    server.getPlayerList().remove(simPlayer);
                    if (channel != null) channel.close();
                    transition(Stage.DONE);
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Completed full 13-game (Arbalist + Makers Wars II + Pillars + SkyWars + Bed Wars + FFA + The Pit + Advancement Hunters + Manhunt + TNT Fall + ROUNDS + Kit Evolution FFA + Gun Game) + Hub + Survival simulated-player audit! failedChecks={}",
                            failedChecks);
                }
            }
            default -> {}
        }
    }

    private void runArbalistMechanicsAudit(MinecraftServer server, ServerLevel arb) {
        var sb = server.getScoreboard();
        var arbRules = arb.getGameRules();
        var owRules = server.overworld().getGameRules();

        // 1. Per-dimension GameRules isolation: authentic Arbalist rules without touching Overworld!
        boolean arbRulesOk = !Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION))
                && Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY))
                && Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.IMMEDIATE_RESPAWN))
                && !Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))
                && !Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS))
                && !Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS))
                && !Boolean.TRUE.equals(arbRules.get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS));
        boolean owRulesUntouched = Boolean.TRUE.equals(owRules.get(net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION))
                && !Boolean.TRUE.equals(owRules.get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY))
                && Boolean.TRUE.equals(owRules.get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))
                && Boolean.TRUE.equals(owRules.get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS));

        // 2. Undead sunburn immunity under open sky in finlandia:arbalist (ArbalistNoSunBurnMixin)
        boolean sunburnImmuneOk = false;
        var sunZombie = EntityTypes.ZOMBIE.create(arb, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (sunZombie != null) {
            sunZombie.setPos(simPlayer.getX(), 140.0, simPlayer.getZ());
            arb.addFreshEntity(sunZombie);
            for (int i = 0; i < 3; i++) sunZombie.tick();
            sunburnImmuneOk = !sunZombie.isOnFire();
            sunZombie.discard();
        }

        // 3. TNT fuse:1s safety killer fix (general:_dim/main kills PrimedTnt at fuse=1s in MC 26.3!)
        boolean tntKillerOk = false;
        var testTnt = EntityTypes.TNT.create(arb, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (testTnt != null) {
            testTnt.setPos(simPlayer.getX(), simPlayer.getY() + 2.0, simPlayer.getZ());
            testTnt.setFuse(1);
            arb.addFreshEntity(testTnt);
            CommandSourceStack dimSrc = server.getFunctions().getGameLoopSender()
                    .withLevel(arb).withPosition(simPlayer.position());
            server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("general", "_dim/main"))
                    .ifPresent(fn -> server.getFunctions().execute(fn, dimSrc));
            tntKillerOk = testTnt.isRemoved() || !testTnt.isAlive();
            if (!tntKillerOk) testTnt.discard();
        }

        // 4. Crossbow shooter-ID tagging (shoot_crossbow.mcfunction) + Enemy damage scaling + formatted CustomName indicator!
        boolean shootCrossbowIdOk = false;
        boolean enemyDamageOk = false;
        boolean damageIndicatorFmtOk = false;
        CommandSourceStack playerSrc = server.getFunctions().getGameLoopSender()
                .withLevel(arb).withEntity(simPlayer).withPosition(simPlayer.position());
        simPlayer.addTag("playing");
        simPlayer.addTag("mechanics");
        var gameTeam = sb.getPlayerTeam("game");
        if (gameTeam != null) sb.addPlayerToTeam(simPlayer.getScoreboardName(), gameTeam);
        Objective idObj = sb.getObjective("id");
        Objective quiverObj = sb.getObjective("quiver");
        Objective boostDmgObj = sb.getObjective("boost_damage");
        if (idObj != null) sb.getOrCreatePlayerScore(simPlayer, idObj, true).set(7);
        if (quiverObj != null) sb.getOrCreatePlayerScore(simPlayer, quiverObj, true).set(5);
        if (boostDmgObj != null) sb.getOrCreatePlayerScore(simPlayer, boostDmgObj, true).set(2);
        server.getCommands().performPrefixedCommand(playerSrc, "loot replace entity @s hotbar.0 loot game:crossbow/default");

        ItemStack tippedArrow = new ItemStack(Items.TIPPED_ARROW);
        tippedArrow.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(
                java.util.Optional.empty(),
                java.util.Optional.of(8224125),
                List.of(new net.minecraft.world.effect.MobEffectInstance(MobEffects.LUCK, 2, 27)),
                java.util.Optional.empty()
        ));
        var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(arb, simPlayer, tippedArrow, new ItemStack(Items.CROSSBOW));
        arrow.setPos(simPlayer.getX(), simPlayer.getY() + 1.5, simPlayer.getZ());
        arb.addFreshEntity(arrow);
        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "mechanics/shoot_crossbow"))
                .ifPresent(fn -> server.getFunctions().execute(fn, playerSrc));
        var arrowPot = arrow.getPickupItemStackOrigin().get(DataComponents.POTION_CONTENTS);
        if (arrowPot != null) {
            boolean hasDolphinId7 = arrowPot.customEffects().stream().anyMatch(e ->
                    e.getEffect().equals(MobEffects.DOLPHINS_GRACE) && e.getAmplifier() == 7);
            shootCrossbowIdOk = hasDolphinId7 && arrow.entityTags().contains("player_arrow");
        }
        arrow.discard();

        var enemy = EntityTypes.ZOMBIE.create(arb, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (enemy != null) {
            enemy.setPos(simPlayer.getX() + 2.0, simPlayer.getY(), simPlayer.getZ());
            enemy.addTag("enemy");
            var enemyTeam = sb.getPlayerTeam("enemy");
            if (enemyTeam != null) sb.addPlayerToTeam(enemy.getScoreboardName(), enemyTeam);
            arb.addFreshEntity(enemy);
            Objective ehObj = sb.getObjective("enemy_health");
            if (ehObj != null) sb.getOrCreatePlayerScore(enemy, ehObj, true).set(200);
            enemy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.LUCK, 20, 27));
            enemy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20, 7));
            CommandSourceStack enemySrc = server.getFunctions().getGameLoopSender()
                    .withLevel(arb).withEntity(enemy).withPosition(enemy.position());
            server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "enemy/take_damage"))
                    .ifPresent(fn -> server.getFunctions().execute(fn, enemySrc));
            int remainingHp = ehObj != null ? sb.getOrCreatePlayerScore(enemy, ehObj, true).get() : 200;
            enemyDamageOk = remainingHp < 200 && remainingHp > 0;
            var indicators = arb.getEntities(EntityTypes.ARMOR_STAND, enemy.getBoundingBox().inflate(4.0),
                    e -> e.entityTags().contains("damage_indicator"));
            if (!indicators.isEmpty() && indicators.get(0).getCustomName() != null) {
                String cname = indicators.get(0).getCustomName().getString();
                damageIndicatorFmtOk = !cname.isBlank() && !cname.startsWith("[{") && !cname.startsWith("{");
            }
            for (var ind : indicators) ind.discard();
            enemy.discard();
        }
        if (boostDmgObj != null) sb.getOrCreatePlayerScore(simPlayer, boostDmgObj, true).set(0);

        // 5. Shop purchase full-component preservation (purchase.mcfunction with BLOCK_DROPS=false)!
        boolean shopPurchaseOk = false;
        simPlayer.getInventory().clearContent();
        Objective treasObj = sb.getObjective("treasure");
        Objective priceObj = sb.getObjective("item_price");
        Objective qtyObj = sb.getObjective("item_quantity");
        if (treasObj != null) sb.getOrCreatePlayerScore(simPlayer, treasObj, true).set(50);
        ItemStack shopPot = new ItemStack(Items.POTION);
        shopPot.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Healing Tonic"));
        shopPot.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(
                List.of(net.minecraft.network.chat.Component.literal("Restores 4 Hearts"))));
        shopPot.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(
                net.minecraft.world.item.alchemy.Potions.HEALING));
        var shopTag = new net.minecraft.nbt.CompoundTag();
        shopTag.putInt("shop_test", 42);
        shopPot.set(DataComponents.CUSTOM_DATA, CustomData.of(shopTag));
        ItemEntity shopEntity = new ItemEntity(arb, simPlayer.getX(), simPlayer.getY(), simPlayer.getZ(), shopPot);
        shopEntity.setPickUpDelay(32767);
        shopEntity.addTag("shop_item");
        arb.addFreshEntity(shopEntity);
        if (priceObj != null) sb.getOrCreatePlayerScore(shopEntity, priceObj, true).set(10);
        if (qtyObj != null) sb.getOrCreatePlayerScore(shopEntity, qtyObj, true).set(1);
        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "shops/raycast/purchase"))
                .ifPresent(fn -> server.getFunctions().execute(fn, playerSrc));
        int treasAfter = treasObj != null ? sb.getOrCreatePlayerScore(simPlayer, treasObj, true).get() : -1;
        boolean gotIntactPotion = false;
        for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
            ItemStack st = simPlayer.getInventory().getItem(i);
            if (st.is(Items.POTION)) {
                var pc = st.get(DataComponents.POTION_CONTENTS);
                var cd = st.get(DataComponents.CUSTOM_DATA);
                if ("Healing Tonic".equals(st.getHoverName().getString())
                        && pc != null && pc.is(net.minecraft.world.item.alchemy.Potions.HEALING)
                        && cd != null && cd.copyTag().getIntOr("shop_test", 0) == 42) {
                    gotIntactPotion = true;
                }
            }
        }
        int strayShulkers = arb.getEntities(EntityTypes.ITEM, new AABB(-2, 0, -2, 2, 5, 2),
                ie -> ie.getItem().is(Items.SHULKER_BOX)).size();
        shopPurchaseOk = treasAfter == 40 && gotIntactPotion && strayShulkers == 0 && shopEntity.isRemoved();
        if (!shopEntity.isRemoved()) shopEntity.discard();

        // 6. Adventure Mode Compass fix (reads lodestone_tracker.target.pos[0..2] from slot 8!)
        ItemStack advCompass = new ItemStack(Items.COMPASS);
        advCompass.set(DataComponents.LODESTONE_TRACKER, new net.minecraft.world.item.component.LodestoneTracker(
                java.util.Optional.of(net.minecraft.core.GlobalPos.of(
                        FinlandiaWorlds.ARBALIST_DIMENSION, new BlockPos(123, 64, -45))), false));
        simPlayer.getInventory().setItem(8, advCompass);
        Objective calcObj = sb.getObjective("calculate");
        if (calcObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$calculate"), calcObj, true).set(0);
        server.getCommands().performPrefixedCommand(playerSrc,
                "execute store result score $calculate calculate run data get entity @s Inventory[{Slot:8b}].components.'minecraft:lodestone_tracker'.target.pos[0]");
        int compX = calcObj != null ? sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$calculate"), calcObj, true).get() : 0;
        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "adventure/compass/start"))
                .ifPresent(fn -> server.getFunctions().execute(fn, playerSrc));
        boolean advCompassOk = compX == 123;
        simPlayer.getInventory().setItem(8, ItemStack.EMPTY);

        // 7. Witch lingering potion entity split fix (summon minecraft:lingering_potion)
        AABB witchBox = simPlayer.getBoundingBox().inflate(6.0);
        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "enemy/witch/throw_potion"))
                .ifPresent(fn -> server.getFunctions().execute(fn, playerSrc));
        var lingPotions = arb.getEntities(EntityTypes.LINGERING_POTION, witchBox, e -> e.entityTags().contains("potion"));
        boolean witchLingeringOk = !lingPotions.isEmpty();
        for (var lp : lingPotions) lp.discard();

        // 8. No global below_name scoreboard leak + authentic zero saturation (no passive regen!)
        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "mechanics/change_below_name"))
                .ifPresent(fn -> server.getFunctions().execute(fn, playerSrc));
        boolean noBelowNameLeak = sb.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.BELOW_NAME) == null;
        boolean zeroSatOk = simPlayer.getFoodData().getSaturationLevel() <= 0.01f;

        // 9. Arbalist MC 26.3 Mob Hitboxes & Arrow Hit-Registration Fixes (v5.3.1):
        //    (a) ProjectileUtil.computeMargin == 0.3F at tickCount=0 in finlandia:arbalist (vs 0.0F in Overworld!)
        //    (b) Grazing shot (+0.45Z outside zombie's 0.30 half-width) connects cleanly during active i-frames
        //        (damageCooldownTime=20, Resistance 127) without bouncing off, AND applies Luck with full duration=2 ticks!
        var arbProbe = new net.minecraft.world.entity.projectile.arrow.Arrow(arb, simPlayer, tippedArrow.copy(), new ItemStack(Items.CROSSBOW));
        var owProbe = new net.minecraft.world.entity.projectile.arrow.Arrow(server.overworld(), simPlayer, tippedArrow.copy(), new ItemStack(Items.CROSSBOW));
        float arbMargin0 = net.minecraft.world.entity.projectile.ProjectileUtil.computeMargin(arbProbe);
        float owMargin0 = net.minecraft.world.entity.projectile.ProjectileUtil.computeMargin(owProbe);
        boolean marginIsolatedOk = Math.abs(arbMargin0 - 0.3F) < 0.001F && Math.abs(owMargin0) < 0.001F;

        boolean arbalistHitboxLiveOk = false;
        int luckAppliedDur = -1;
        var hitZombie = EntityTypes.ZOMBIE.create(arb, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (hitZombie != null) {
            hitZombie.setNoAi(true);
            hitZombie.setPos(simPlayer.getX() + 2.0, simPlayer.getY(), simPlayer.getZ());
            hitZombie.addTag("enemy");
            hitZombie.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.RESISTANCE, 200, 127, false, false));
            hitZombie.damageCooldownTime = 20; // Simulate active 10-tick i-frames from rapid crossbow fire!
            hitZombie.hurtTime = 10;
            arb.addFreshEntity(hitZombie);

            ItemStack scaledTipped = tippedArrow.copy();
            scaledTipped.set(DataComponents.POTION_DURATION_SCALE, 0.125F); // Vanilla MC 26.3 tipped-arrow 1/8th scale
            var hitArrow = new net.minecraft.world.entity.projectile.arrow.Arrow(arb, simPlayer, scaledTipped, new ItemStack(Items.CROSSBOW));
            hitArrow.setNoGravity(true);
            // Graze at Z+0.45 (outside zombie's 0.30 half-width, inside 0.30 + 0.30 = 0.60 Arbalist hitbox margin!)
            hitArrow.setPos(simPlayer.getX() + 0.5, simPlayer.getY() + 1.0, simPlayer.getZ() + 0.45);
            hitArrow.setDeltaMovement(2.0, 0.0, 0.0);
            arb.addFreshEntity(hitArrow);
            hitArrow.tick();

            var appliedLuck = hitZombie.getEffect(MobEffects.LUCK);
            luckAppliedDur = appliedLuck != null ? appliedLuck.getDuration() : -1;
            arbalistHitboxLiveOk = marginIsolatedOk
                    && hitArrow.isRemoved()
                    && appliedLuck != null
                    && appliedLuck.getAmplifier() == 27
                    && luckAppliedDur == 2;
            if (!hitArrow.isRemoved()) hitArrow.discard();
            hitZombie.discard();
        }

        simPlayer.getInventory().clearContent();
        FinlandiaMod.LOGGER.info(
                "[VERIFY-SIM] Arbalist LIVE Mechanics => rulesIsolated(arb={},ow={}), sunburnImmune={}, tntFuseKiller={}, shootCrossbowId={}, enemyDamage={}, dmgIndFmt={}, shopPurchase(fullComp,0shulker)={}, advCompass(x={})={}, witchLingering={}, noBelowNameLeak={}, zeroSat={}, mobHitboxFix(arbM={},owM={},luckDur={})={}",
                arbRulesOk, owRulesUntouched, sunburnImmuneOk, tntKillerOk, shootCrossbowIdOk,
                enemyDamageOk, damageIndicatorFmtOk, shopPurchaseOk, compX, advCompassOk,
                witchLingeringOk, noBelowNameLeak, zeroSatOk,
                String.format(java.util.Locale.ROOT, "%.2f", arbMargin0),
                String.format(java.util.Locale.ROOT, "%.2f", owMargin0),
                luckAppliedDur, arbalistHitboxLiveOk);
        if (!arbRulesOk || !owRulesUntouched || !sunburnImmuneOk || !tntKillerOk || !shootCrossbowIdOk
                || !enemyDamageOk || !damageIndicatorFmtOk || !shopPurchaseOk || !advCompassOk
                || !witchLingeringOk || !noBelowNameLeak || !zeroSatOk || !arbalistHitboxLiveOk) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Arbalist LIVE mechanics audit failed!");
            failedChecks++;
        }
    }

    private void runArbalistTreasureTestStart(MinecraftServer server, ServerLevel arb) {
        // Put simPlayer in active dungeon gameplay state ($game=1, $time=1000, $cutscene=0, tag=playing, tag=mechanics, loot_multiplier=100)
        simPlayer.setGameMode(GameType.ADVENTURE);
        simPlayer.addTag("playing");
        simPlayer.addTag("mechanics");
        var sb = server.getScoreboard();
        Objective mult = sb.getObjective("loot_multiplier");
        Objective treas = sb.getObjective("treasure");
        Objective stateObj = sb.getObjective("state");
        Objective gameObj = sb.getObjective("game");
        if (mult != null) sb.getOrCreatePlayerScore(simPlayer, mult, true).set(100);
        if (treas != null) sb.getOrCreatePlayerScore(simPlayer, treas, true).set(0);
        if (stateObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).set(1);
        if (gameObj != null) {
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$time"), gameObj, true).set(1000);
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$cutscene"), gameObj, true).set(0);
        }

        // 1. Verify killing equipped Arbalist zombies drops ZERO vanilla loot (rotten flesh/carrots/boots/buttons) or XP orbs!
        AABB box = simPlayer.getBoundingBox().inflate(5.0);
        for (ItemEntity stale : arb.getEntities(EntityTypes.ITEM, box, e -> true)) {
            stale.discard();
        }
        int xpBefore = arb.getEntities(EntityTypes.EXPERIENCE_ORB, box, e -> true).size();
        for (int i = 0; i < 10; i++) {
            var z = EntityTypes.ZOMBIE.create(arb, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (z != null) {
                z.setPos(simPlayer.getX() + 1.0, simPlayer.getY(), simPlayer.getZ());
                z.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
                z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
                z.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                arb.addFreshEntity(z);
                z.hurtServer(arb, arb.damageSources().playerAttack(simPlayer), 1000.0f);
            }
        }
        List<ItemEntity> vanillaDrops = arb.getEntities(EntityTypes.ITEM, box, e -> true);
        int xpAfter = arb.getEntities(EntityTypes.EXPERIENCE_ORB, box, e -> true).size();
        FinlandiaMod.LOGGER.info("[VERIFY-SIM] Arbalist 10 booted zombies killed => vanillaDrops={}, xpOrbsDelta={}",
                vanillaDrops.size(), (xpAfter - xpBefore));
        if (!vanillaDrops.isEmpty() || xpAfter > xpBefore) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Arbalist zombies leaked vanilla loot/boots/XP! drops={}, xp={}",
                    vanillaDrops.size(), (xpAfter - xpBefore));
            failedChecks++;
            for (ItemEntity bad : vanillaDrops) bad.discard();
        }

        // 2. Execute REAL Arbalist enemy_drops/default loot spawn right at simPlayer's feet!
        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                .withLevel(arb)
                .withPosition(simPlayer.position());
        server.getCommands().performPrefixedCommand(src, "loot spawn " + simPlayer.getX() + " " + simPlayer.getY()
                + " " + simPlayer.getZ() + " loot game:enemy_drops/default");

        // Inspect EXACT dropped ItemEntities (verify IntTag {treasure:1}, NOT ByteTag {treasure:1b}!) and simulate pickup
        List<ItemEntity> drops = arb.getEntities(EntityTypes.ITEM, box, e -> true);
        FinlandiaMod.LOGGER.info("[VERIFY-SIM] Arbalist loot spawn dropped {} ItemEntity(s):", drops.size());
        if (drops.isEmpty()) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Arbalist enemy_drops/default dropped 0 items!");
            failedChecks++;
        }
        for (ItemEntity ie : drops) {
            ItemStack st = ie.getItem();
            CustomData cd = st.get(DataComponents.CUSTOM_DATA);
            String cdStr = cd != null ? cd.copyTag().toString() : "NULL";
            FinlandiaMod.LOGGER.info("[VERIFY-SIM]   drop: {} x{} custom_data={}",
                    st.getItem(), st.getCount(), cdStr);
            if (!"{treasure:1}".equals(cdStr)) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Expected IntTag {treasure:1}, got {}!", cdStr);
                failedChecks++;
            }
            simPlayer.getInventory().add(st.copy());
            ie.discard();
        }
    }

    private void verifyArbalistTreasureResult(MinecraftServer server, ServerLevel arb) {
        var sb = server.getScoreboard();
        Objective treas = sb.getObjective("treasure");
        Objective stateObj = sb.getObjective("state");
        Objective gameObj = sb.getObjective("game");
        int score = treas != null ? sb.getOrCreatePlayerScore(simPlayer, treas, true).get() : -1;
        int remainingTreasureItems = 0;
        for (int i = 0; i < simPlayer.getInventory().getContainerSize(); i++) {
            ItemStack st = simPlayer.getInventory().getItem(i);
            if (!st.isEmpty() && (st.is(Items.GOLD_NUGGET) || st.is(Items.IRON_NUGGET) || st.is(Items.EMERALD))) {
                remainingTreasureItems += st.getCount();
            }
        }
        FinlandiaMod.LOGGER.info("[VERIFY-SIM] Arbalist Treasure Pickup Result => treasureScore={}, remainingTreasureItemsInInv={}",
                score, remainingTreasureItems);
        if (score <= 0 || remainingTreasureItems > 0) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Arbalist treasure conversion FAILED! score={}, leftInInv={}",
                    score, remainingTreasureItems);
            failedChecks++;
        }
        if (stateObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).set(0);
        if (gameObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$time"), gameObj, true).set(0);
        simPlayer.removeTag("playing");
        simPlayer.removeTag("mechanics");
    }
}
