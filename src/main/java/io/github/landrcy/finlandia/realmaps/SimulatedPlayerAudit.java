package io.github.landrcy.finlandia.realmaps;

import com.mojang.authlib.GameProfile;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.FireballRules;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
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
        MAKERS_WARS_JOIN,
        PILLARS_JOIN,
        PILLARS_SOLO_START,
        PILLARS_BRIDGE_EGG,
        SKYWARS_JOIN,
        SKYWARS_SOLO_ACTIVE,
        BEDWARS_JOIN,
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
            FinlandiaMod.LOGGER.info("[VERIFY-SIM] Connected simulated ServerPlayer '{}' for full 4-game (incl. SkyWars) + Vault + Hub + Survival audit.",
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
                    // Verify Vaulted Arbalist slot 31 refuses warp cleanly!
                    boolean arbalistBlocked = !FinlandiaMod.getArcadeManager().joinGame(simPlayer, "arbalist", server);
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] HUB => dim={}, pos=({},{},{}), chunksSent={}, hubChunk={}, speedII={}, jumpBoostII={}, instabreakCured(bbs={})={}, clearWeather={}, arbalistVaulted={}, encodeErrs={}",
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
                            arbalistBlocked,
                            conn.encodeErrors);
                    if (simPlayer.level() != vl || !hasSpeed || !hasJump || !bbsCured || !clearWeather
                            || !arbalistBlocked || !conn.receivedChunks.contains(hubChunk) || conn.encodeErrors > 0) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub check failed!");
                        failedChecks++;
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
                    boolean bossBarSent = conn.bossBarPackets > 0;
                    boolean readyOk = FinlandiaMod.getArcadeManager().toggleReady(simPlayer, server);
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Pillars lobby: bedrockPillars={}/8, bossBarPackets={}, poolNormalItems={}, 3xWeights=({}/{}), soloReady={}",
                            bedrockPillarsOk, conn.bossBarPackets, normalItems,
                            PillarsLootPool.FIREBALL_WEIGHT, PillarsLootPool.BRIDGE_EGG_WEIGHT, readyOk);
                    if (bedrockPillarsOk != 8 || !bossBarSent || normalItems < 1000 || !readyOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars lobby checks failed! pillars={}, bossBar={}, items={}, ready={}",
                                bedrockPillarsOk, bossBarSent, normalItems, readyOk);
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

                    if (!solo || drops < 1 || nextTicks < 180 || nextTicks > 300 || invItems < 1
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
                    for (int x = -5; x <= 13; x++) {
                        for (int y = 88; y <= 98; y++) {
                            for (int z = -4; z <= 4; z++) {
                                if (Blocks.WOOL.asList().contains(pof.getBlockState(new BlockPos(x, y, z)).getBlock())) {
                                    woolBuilt++;
                                }
                            }
                        }
                    }
                    boolean stillActiveSolo = pillars.getState() == PillarsOfFortuneGame.State.ACTIVE && pillars.isSoloMode();
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Pillars Bridge Egg => woolBlocksBuilt={}, stillActiveSolo={}",
                            woolBuilt, stillActiveSolo);
                    if (woolBuilt < 4 || !stillActiveSolo) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Pillars Bridge Egg failed! woolBuilt={}, stillActiveSolo={}",
                                woolBuilt, stillActiveSolo);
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
                    var arcadeMgr = FinlandiaMod.getArcadeManager();
                    arcadeMgr.onUseBlock(simPlayer, InteractionHand.MAIN_HAND, floorHit);
                    arcadeMgr.onUseItem(simPlayer, InteractionHand.MAIN_HAND);
                    boolean stayedReadyAfterDoubleFire = arcadeMgr.getSkyWarsGame().getState() == SkyWarsGame.State.STARTING;
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] SkyWars lobby: starterChests={}/24, mainChests={}/8, bossBarPackets={}, doubleFireStayedReady={}",
                            starterChestsPresent, mainChestsPresent, conn.bossBarPackets, stayedReadyAfterDoubleFire);
                    if (starterChestsPresent != 24 || mainChestsPresent != 8 || !bossBarSent || !stayedReadyAfterDoubleFire) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] SkyWars lobby checks failed (doubleFireStayedReady={})!",
                                stayedReadyAfterDoubleFire);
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
                    int populatedChests = 0;
                    int chestsWithBlocks = 0;
                    int plainVanillaTitles = 0;
                    int mainCommonViolations = 0;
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
                                if (!cbe.getItem(i).isEmpty()) {
                                    nonEmpty = true;
                                    break;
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
                    // Spears spawning, Mace, Fireworks, and ZERO "legendary"/"rarity" text on any item!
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
                            if ((st.is(Items.NETHERITE_SWORD) || st.is(Items.NETHERITE_AXE)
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
                            "[VERIFY-SIM] SkyWars LIVE => solo={}, filled={}/32, blocks={}/32, plainTitles={}/32, mainCommon={}, holos(before={},afterOpen={},afterRestock={}), spears={}, leakedRarityNames={}, topTier(blocks={}/{}, enchNeth={}/{}, mace={}, fw={}), respawn={}, tierLocked={}, timers=({}/{}/{}/{}) ok={}",
                            solo, populatedChests, chestsWithBlocks, plainVanillaTitles, mainCommonViolations,
                            holosBeforeOpen, holosAfterOpen1, holosAfterRestock1,
                            spearsRolled, leakedRarityNameItems,
                            legWithBlocks, legSamples, legWithEnchantedNetherite, legSamples, legWithMace, legWithFireworks,
                            chestRespawned, tierStayedLocked,
                            timer1Ticks / 20, timer2Ticks / 20, timer3Ticks / 20, timer4Ticks / 20, dynamicTimersOk);

                    if (!solo || populatedChests != 32 || chestsWithBlocks != 32 || plainVanillaTitles != 32
                            || mainCommonViolations != 0 || holosBeforeOpen != 0 || holosAfterOpen1 != 1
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
                ChunkPos sp = chunkOf(BlockPos.containing(simPlayer.position()));
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Bed Wars", vl, sp);

                    // 1. Verify Permanent Daytime (ADVANCE_TIME == false & Overworld clock paused at sunny daytime!)
                    boolean advanceTimeOff = !Boolean.TRUE.equals(server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME));
                    var owClockHolder = server.registryAccess()
                            .lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                            .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
                    var owClockInst = server.clockManager().getInstance(owClockHolder);
                    long dayTick = Math.floorMod(owClockInst.totalTicks(), 24000L);
                    boolean permanentDayOk = advanceTimeOff && owClockInst.isPaused() && dayTick >= 1000L && dayTick <= 11000L;

                    // 2. Verify Bed Wars lobby, Ready toggle, & ★ Special Shop (ALL 12 custom items ONLY in Special, NOT Quick Buy!)
                    boolean nearBw = Math.abs(simPlayer.getX() - FinlandiaWorlds.BEDWARS_CENTER.getX()) < 150;
                    boolean toggled = FinlandiaMod.getArcadeManager().toggleReady(simPlayer, server);
                    var specialOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
                    var quickBuyOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY);
                    boolean specialOnlyOk = specialOffers.size() == 12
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

                    // Verify 2 Banded Knockback Sticks (KB I = 40 Iron purple, KB II = 10 Gold yellow; KB III removed!)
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
                            && BedWarsShopCatalog.KB_STICK_2.cost() == 10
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

                    // Verify Mace (1 Emerald, 1 durability)
                    ItemStack mace = BedWarsShopCatalog.createMace();
                    boolean maceOk = mace.is(Items.MACE)
                            && mace.getMaxDamage() == 1
                            && mace.getDamageValue() == 0
                            && !mace.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.MACE.cost() == 1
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
                    boolean tooltipWrapOk = wrappedSonicLines.size() >= 3
                            && wrappedSonicLines.stream().allMatch(l -> l.length() <= 34);
                    boolean strengthPotOk = "Berserk Potion".equals(BedWarsShopCatalog.STRENGTH_POT.name())
                            && potContents != null
                            && potContents.customEffects().size() == 4
                            && hasStr5s && hasRegen5s && hasSpeed2_5s && hasInstDmg2
                            && FinlandiaMod.id("strength_potion").equals(berserkPot.get(DataComponents.ITEM_MODEL))
                            && BedWarsShopCatalog.STRENGTH_POT.cost() == 1
                            && BedWarsShopCatalog.STRENGTH_POT.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && tooltipWrapOk;

                    // Verify Speed Pool (3 Diamonds) & Haste Pool (1 Diamond, stacks with Maniac Miner I/II -> Haste II/III!)
                    var testTeam = new io.github.landrcy.finlandia.bedwars.BedWarsTeamState(
                            io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.RED);
                    testTeam.setBaseSpeed(true);
                    testTeam.setBaseHaste(true);
                    simPlayer.removeEffect(MobEffects.HASTE);
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    var h1 = simPlayer.getEffect(MobEffects.HASTE);
                    boolean hastePoolOnlyOk = h1 != null && h1.getAmplifier() == 0;
                    testTeam.setHasteLevel(1); // Maniac Miner I + Haste Pool = Haste II (amp 1)
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    var h2 = simPlayer.getEffect(MobEffects.HASTE);
                    boolean hasteStack1Ok = h2 != null && h2.getAmplifier() == 1;
                    testTeam.setHasteLevel(2); // Maniac Miner II + Haste Pool = Haste III (amp 2)
                    io.github.landrcy.finlandia.bedwars.BedWarsSession.applyHasteEffect(simPlayer, testTeam, true);
                    var h3 = simPlayer.getEffect(MobEffects.HASTE);
                    boolean hasteStack2Ok = h3 != null && h3.getAmplifier() == 2;
                    simPlayer.removeEffect(MobEffects.HASTE);
                    boolean baseUpgradesOk = testTeam.hasBaseSpeed() && testTeam.hasBaseHaste()
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_SPEED_COST == 3
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_HASTE_COST == 1
                            && "Speed Pool".equals(io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.SPEED_POOL_NAME)
                            && "Haste Pool".equals(io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.HASTE_POOL_NAME)
                            && hastePoolOnlyOk && hasteStack1Ok && hasteStack2Ok;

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

                    // Verify Sonic Boom (Warden's Heart): 2 Emeralds, 1 use, 1s Slowness zoom charge, 20-block range,
                    // EXACT 7 hearts (14.0 HP) piercing FULL Diamond Armor, massive knockback, BLOCKED BY SOLID WALLS!
                    ItemStack sonicItem = BedWarsShopCatalog.createSonicBoom();
                    boolean sonicItemOk = sonicItem.getCount() == 1
                            && "Sonic Boom".equals(sonicItem.getHoverName().getString())
                            && BedWarsShopCatalog.isSonicBoom(sonicItem)
                            && FinlandiaMod.id("sonic_boom").equals(sonicItem.get(DataComponents.ITEM_MODEL))
                            && BedWarsShopCatalog.SONIC_BOOM.cost() == 2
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

                        sonicLiveOk = sonicZoomOk && midUnfired && sonicZoomCleared
                                && Math.abs(nearDmgDealt - 14.0f) < 0.05f // EXACT 7 hearts piercing full Diamond Armor!
                                && nearKbMag >= 2.8
                                && sonicWallBlocked
                                && sonicFarSafe;

                        // Verify Slap Fish (3 Emeralds, 7 durability, Knockback IV, Weapon(1) consumes 1 durability on slap!)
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
                                && BedWarsShopCatalog.SLAP_FISH.cost() == 3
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
                            duel1v1Ok = switchedToDuel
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

                        boolean bwFbRulesOk = FireballRules.isFireballDestructible(Blocks.WOOL.white().defaultBlockState(), true)
                                && FireballRules.isFireballDestructible(Blocks.OAK_PLANKS.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.END_STONE.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.TERRACOTTA.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.GLASS.defaultBlockState(), true)
                                && !FireballRules.isFireballDestructible(Blocks.OBSIDIAN.defaultBlockState(), true);
                        FinlandiaMod.LOGGER.info(
                                "[VERIFY-SIM] Bed Wars v5.1.11 checks: permDay(tick={})={}, specialOnly(12)={}, nearArena={}, readyToggled={}, modes8={}, duel1v1(Ruins)={}, genScaleSplit={}, party={}, playerFinder(3em,enemyOnly)={}, windCharge={}, lungeSpear={}, fireStick(fa={})={}, kbSticks12(40i/10g,noKB3)={}, noInfSatZeroHunger={}, mace={}, trident(badge={})={}, lightning(strike={})={}, berserkPot(instDmg2={},wrap={})={}, pools(speed3d,haste1d+stack)={}, decayGrate(74t,item={},live={},pause={},crackPkts=+{})={}, sonicBoom(item={},zoom={},cleared={},dmg={},kb={},wallBlocked={},farSafe={},live={})={}, slapFish(kb4,dur7,used1={})={}, fbRules={}",
                                dayTick, permanentDayOk, specialOnlyOk, nearBw, toggled, gameModesOk, duel1v1Ok,
                                genScaleSplitOk, partyOk, playerFinderLiveOk, windChargeOk, spearOk,
                                fireAspectLvl, fireStickOk, kbSticksOk, zeroHungerOk, maceOk, badgeTagOk, tridentOk,
                                lightningStrikeOk, (lightningItemOk && lightningStrikeOk),
                                hasInstDmg2, tooltipWrapOk, strengthPotOk, baseUpgradesOk,
                                decayItemOk, decayLiveOk, dgPauseOk, crackPktsDelta, (decayItemOk && decayLiveOk),
                                sonicItemOk, sonicZoomOk, sonicZoomCleared,
                                String.format(java.util.Locale.ROOT, "%.1f", nearDmgDealt),
                                String.format(java.util.Locale.ROOT, "%.2f", nearKbMag),
                                sonicWallBlocked, sonicFarSafe, sonicLiveOk, (sonicItemOk && sonicLiveOk),
                                slapDurLost, slapFishOk,
                                bwFbRulesOk);
                        if (!permanentDayOk || !specialOnlyOk || !nearBw || !toggled || !gameModesOk || !duel1v1Ok
                                || !genScaleSplitOk || !partyOk || !playerFinderLiveOk || !windChargeOk || !spearOk
                                || !fireStickOk || !kbSticksOk || !zeroHungerOk || !maceOk || !tridentOk || !lightningItemOk
                                || !lightningStrikeOk || !strengthPotOk || !baseUpgradesOk || !decayItemOk
                                || !decayLiveOk || !sonicItemOk || !sonicLiveOk || !slapFishOk || !bwFbRulesOk) {
                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Bed Wars v5.1.11 checks failed!");
                            failedChecks++;
                        }
                    } else {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Failed to spawn Sonic Boom/Slap Fish test targets!");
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
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Survival!");
                        failedChecks++;
                    }
                    if (Math.abs(bbs - 1.0) >= 0.01) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Leaked block_break_speed={} in Survival!", bbs);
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
                    // Clean disconnect
                    FinlandiaMod.getArcadeManager().onPlayerDisconnect(simPlayer, server);
                    server.getPlayerList().remove(simPlayer);
                    if (channel != null) channel.close();
                    transition(Stage.DONE);
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Completed full 4-game (incl. SkyWars) + Vault + Hub + Survival simulated-player audit! failedChecks={}",
                            failedChecks);
                }
            }
            default -> {}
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
