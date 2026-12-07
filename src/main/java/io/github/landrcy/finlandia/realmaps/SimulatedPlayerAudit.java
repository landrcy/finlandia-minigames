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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * and drives the player through the Sky Hub and ALL 7 minigames + Survival Overworld.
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
        ARBALIST_JOIN,
        ARBALIST_TREASURE,
        MAKERS_WARS_JOIN,
        ISLAND_FALL_JOIN,
        PILLARS_JOIN,
        PILLARS_SOLO_START,
        PILLARS_BRIDGE_EGG,
        SPLEEF_JOIN,
        ELYTRA_JOIN,
        ELYTRA_FIREWORK,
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
    private FireworkRocketEntity testFirework;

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
            CommonListenerCookie cookie = new CommonListenerCookie(profile, 0, info, false);
            // placeNewPlayer triggers Fabric's ServerPlayConnectionEvents.JOIN -> server.execute(onPlayerConnect)
            server.getPlayerList().placeNewPlayer(conn, simPlayer, cookie);

            this.stage = Stage.CONNECT_HUB;
            this.stageTicks = 0;
            FinlandiaMod.LOGGER.info("[VERIFY-SIM] Connected simulated ServerPlayer '{}' for full 7-game + Hub + Survival audit.",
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
                if (stageTicks >= 10 && (conn.receivedChunks.contains(hubChunk) || stageTicks >= 40)) {
                    boolean hasSpeed = simPlayer.hasEffect(MobEffects.SPEED)
                            && simPlayer.getEffect(MobEffects.SPEED).getAmplifier() >= 1;
                    boolean hasJump = simPlayer.hasEffect(MobEffects.JUMP_BOOST)
                            && simPlayer.getEffect(MobEffects.JUMP_BOOST).getAmplifier() >= 1;
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] HUB => dim={}, pos=({},{},{}), chunksSent={}, hubChunk={}, speedII={}, jumpBoostII={}, encodeErrs={}",
                            simPlayer.level().dimension().identifier(),
                            String.format("%.1f", simPlayer.getX()),
                            String.format("%.1f", simPlayer.getY()),
                            String.format("%.1f", simPlayer.getZ()),
                            conn.receivedChunks.size(),
                            conn.receivedChunks.contains(hubChunk),
                            hasSpeed,
                            hasJump,
                            conn.encodeErrors);
                    if (simPlayer.level() != vl || !hasSpeed || !hasJump || !conn.receivedChunks.contains(hubChunk) || conn.encodeErrors > 0) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub check failed (dim={}, speedII={}, jumpBoostII={}, chunk={}, encodeErrs={})!",
                                simPlayer.level().dimension().identifier(), hasSpeed, hasJump, conn.receivedChunks.contains(hubChunk), conn.encodeErrors);
                        failedChecks++;
                    }
                    clickMenuSlot(server, "arbalist", 14);
                    transition(Stage.ARBALIST_JOIN);
                }
            }
            case ARBALIST_JOIN -> {
                ServerLevel arb = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.ARBALIST.spawnPos()));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Dungeon of the Arbalist", arb, sp);
                    // Verify Hub Speed/Jump buffs cleared cleanly
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Arbalist!");
                        failedChecks++;
                    }
                    if (server.getWorldData().getDifficulty() == Difficulty.PEACEFUL) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Server difficulty is PEACEFUL in Arbalist!");
                        failedChecks++;
                    }
                    // Test Arbalist enemy_drops/default loot roll + treasure pickup!
                    runArbalistTreasureTestStart(server, arb);
                    transition(Stage.ARBALIST_TREASURE);
                }
            }
            case ARBALIST_TREASURE -> {
                if (stageTicks == 15) {
                    ServerLevel arb = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
                    verifyArbalistTreasureResult(server, arb);
                    clickMenuSlot(server, "makerswars", 12);
                    transition(Stage.MAKERS_WARS_JOIN);
                }
            }
            case MAKERS_WARS_JOIN -> {
                ServerLevel mw = server.getLevel(FinlandiaWorlds.MAKERS_WARS_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.MAKERS_WARS.spawnPos()));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Makers Wars II", mw, sp);
                    clickMenuSlot(server, "islandfall", 16);
                    transition(Stage.ISLAND_FALL_JOIN);
                }
            }
            case ISLAND_FALL_JOIN -> {
                ServerLevel isl = server.getLevel(FinlandiaWorlds.ISLAND_FALL_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(simPlayer.position()));
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Island Fall", isl, sp);
                    clickMenuSlot(server, "pillars", 29);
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
                    clickMenuSlot(server, "spleef", 31);
                    transition(Stage.SPLEEF_JOIN);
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
                    clickMenuSlot(server, "spleef", 31);
                    transition(Stage.SPLEEF_JOIN);
                }
            }
            case SPLEEF_JOIN -> {
                ServerLevel spl = server.getLevel(FinlandiaWorlds.SPLEEF_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.SPLEEF.spawnPos()));
                if (stageTicks >= 5 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Ultimate Spleef", spl, sp);
                    clickMenuSlot(server, "elytrarace", 33);
                    transition(Stage.ELYTRA_JOIN);
                }
            }
            case ELYTRA_JOIN -> {
                ServerLevel er = server.getLevel(FinlandiaWorlds.ELYTRA_RACE_DIMENSION);
                ChunkPos sp = chunkOf(BlockPos.containing(RealMapSpec.ELYTRA_RACE.spawnPos()));
                if (stageTicks >= 8 && (conn.receivedChunks.contains(sp) || stageTicks >= 60)) {
                    checkChunkDelivery("Elytra Race", er, sp);
                    // Verify Elytra was auto-equipped by (-207, 1, -294)
                    ItemStack chest = simPlayer.getItemBySlot(EquipmentSlot.CHEST);
                    boolean hasElytra = chest.is(Items.ELYTRA);
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Elytra Race chest slot={}, unbreakable={}",
                            chest.getItem(), chest.has(DataComponents.UNBREAKABLE));
                    if (!hasElytra) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Elytra Race did not equip Elytra!");
                        failedChecks++;
                    }
                    // Simulate gliding on the race track & boosting with a firework rocket!
                    simPlayer.addTag("inGame");
                    simPlayer.teleportTo(er, -233.5, 25.0, -305.5, Set.of(), 180.0f, 0.0f, true);
                    ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
                    rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
                    this.testFirework = new FireworkRocketEntity(er, rocket, simPlayer);
                    er.addFreshEntity(this.testFirework);
                    transition(Stage.ELYTRA_FIREWORK);
                }
            }
            case ELYTRA_FIREWORK -> {
                if (stageTicks >= 12) {
                    boolean alive = testFirework != null && testFirework.isAlive() && !testFirework.isRemoved();
                    int tc = testFirework != null ? testFirework.tickCount : -1;
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Elytra Race Firework after 12 ticks: alive={}, tickCount={}",
                            alive, tc);
                    if (!alive || tc < 10) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Elytra Race firework rocket failed! alive={}, tickCount={}",
                                alive, tc);
                        failedChecks++;
                    }
                    if (testFirework != null) testFirework.discard();
                    simPlayer.removeTag("inGame");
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

                    // 2. Verify Bed Wars lobby, Ready toggle, & ★ Special Shop (ALL 8 custom items ONLY in Special, NOT Quick Buy!)
                    boolean nearBw = Math.abs(simPlayer.getX() - FinlandiaWorlds.BEDWARS_CENTER.getX()) < 150;
                    boolean toggled = FinlandiaMod.getArcadeManager().toggleReady(simPlayer, server);
                    var specialOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
                    var quickBuyOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY);
                    boolean specialOnlyOk = specialOffers.size() == 8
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

                    // Verify Blaze Rod (Fire Aspect III)
                    ItemStack blazeRod = BedWarsShopCatalog.createFireBlazeRod(simPlayer);
                    int fireAspectLvl = blazeRod.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT));
                    boolean blazeRodOk = blazeRod.is(Items.BLAZE_ROD)
                            && fireAspectLvl == 3
                            && specialOffers.contains(BedWarsShopCatalog.BLAZE_ROD);

                    // Verify Lunge III's 12.0 exhaustion causes ZERO hunger/saturation drain in Bed Wars!
                    simPlayer.getFoodData().setFoodLevel(20);
                    simPlayer.getFoodData().setSaturation(20.0f);
                    simPlayer.causeFoodExhaustion(12.0f);
                    boolean zeroHungerOk = simPlayer.getFoodData().getFoodLevel() == 20
                            && simPlayer.getFoodData().getSaturationLevel() >= 19.9f;

                    // Verify Mace (1 Emerald, 1 durability)
                    ItemStack mace = BedWarsShopCatalog.createMace();
                    boolean maceOk = mace.is(Items.MACE)
                            && mace.getMaxDamage() == 1
                            && mace.getDamageValue() == 0
                            && !mace.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.MACE.cost() == 1
                            && BedWarsShopCatalog.MACE.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.MACE);

                    // Verify Trident (6 Emeralds, Loyalty I)
                    ItemStack trident = BedWarsShopCatalog.createLoyaltyTrident(simPlayer);
                    int loyaltyLvl = trident.getEnchantments().getLevel(
                            enchReg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOYALTY));
                    boolean tridentOk = trident.is(Items.TRIDENT)
                            && loyaltyLvl == 1
                            && trident.has(DataComponents.UNBREAKABLE)
                            && BedWarsShopCatalog.TRIDENT.cost() == 6
                            && BedWarsShopCatalog.TRIDENT.currency() == BedWarsShopCatalog.Currency.EMERALD
                            && specialOffers.contains(BedWarsShopCatalog.TRIDENT);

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

                    // Verify Strength III Potion (10s = 200t, amp 2) for 1 Emerald
                    ItemStack strengthPot = BedWarsShopCatalog.createPotionStack(BedWarsShopCatalog.SpecialKind.POTION_STRENGTH);
                    var potContents = strengthPot.get(DataComponents.POTION_CONTENTS);
                    boolean strengthPotOk = potContents != null
                            && potContents.customEffects().size() == 1
                            && potContents.customEffects().get(0).getEffect().equals(MobEffects.STRENGTH)
                            && potContents.customEffects().get(0).getAmplifier() == 2
                            && potContents.customEffects().get(0).getDuration() == 200
                            && BedWarsShopCatalog.STRENGTH_POT.cost() == 1
                            && BedWarsShopCatalog.STRENGTH_POT.currency() == BedWarsShopCatalog.Currency.EMERALD;

                    // Verify Base Speed I (6 Diamonds) & Base Haste I (5 Diamonds) team upgrades
                    var testTeam = new io.github.landrcy.finlandia.bedwars.BedWarsTeamState(
                            io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.RED);
                    testTeam.setBaseSpeed(true);
                    testTeam.setBaseHaste(true);
                    boolean baseUpgradesOk = testTeam.hasBaseSpeed() && testTeam.hasBaseHaste()
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_SPEED_COST == 6
                            && io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_HASTE_COST == 5;

                    // Verify Decay Grate (8 for 2 Gold, NOT named Copper Grate) + LIVE 20s oxidation -> cracking -> vanish!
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
                    tracker.tick(vl, null, 100L);
                    boolean dg5s = vl.getBlockState(gratePos).is(cg.exposed());
                    tracker.tick(vl, null, 200L);
                    boolean dg10s = vl.getBlockState(gratePos).is(cg.weathered());
                    tracker.tick(vl, null, 300L);
                    boolean dg15s = vl.getBlockState(gratePos).is(cg.oxidized());
                    tracker.tick(vl, null, 350L);
                    tracker.tick(vl, null, 390L);
                    tracker.tick(vl, null, 400L);
                    boolean dg20sVanished = vl.getBlockState(gratePos).isAir() && tracker.size() == 0;
                    int crackPktsDelta = conn.blockDestructionPackets - crackPktsBefore;
                    boolean decayLiveOk = dg0 && dg5s && dg10s && dg15s && dg20sVanished && crackPktsDelta >= 3;

                    boolean bwFbRulesOk = FireballRules.isFireballDestructible(Blocks.WOOL.white().defaultBlockState(), true)
                            && FireballRules.isFireballDestructible(Blocks.OAK_PLANKS.defaultBlockState(), true)
                            && !FireballRules.isFireballDestructible(Blocks.END_STONE.defaultBlockState(), true)
                            && !FireballRules.isFireballDestructible(Blocks.TERRACOTTA.defaultBlockState(), true)
                            && !FireballRules.isFireballDestructible(Blocks.GLASS.defaultBlockState(), true)
                            && !FireballRules.isFireballDestructible(Blocks.OBSIDIAN.defaultBlockState(), true);
                    FinlandiaMod.LOGGER.info(
                            "[VERIFY-SIM] Bed Wars v5.0.9 checks: permDay(tick={})={}, specialOnly(8)={}, nearArena={}, readyToggled={}, windCharge={}, lungeSpear={}, blazeRod(fa={})={}, zeroHunger={}, mace={}, trident={}, lightning(strike={})={}, strIII10s={}, baseUpgrades={}, decayGrate(item={},live={},crackPkts=+{})={}, fbRules={}",
                            dayTick, permanentDayOk, specialOnlyOk, nearBw, toggled, windChargeOk, spearOk,
                            fireAspectLvl, blazeRodOk, zeroHungerOk, maceOk, tridentOk,
                            lightningStrikeOk, (lightningItemOk && lightningStrikeOk),
                            strengthPotOk, baseUpgradesOk,
                            decayItemOk, decayLiveOk, crackPktsDelta, (decayItemOk && decayLiveOk),
                            bwFbRulesOk);
                    if (!permanentDayOk || !specialOnlyOk || !nearBw || !toggled || !windChargeOk || !spearOk
                            || !blazeRodOk || !zeroHungerOk || !maceOk || !tridentOk || !lightningItemOk
                            || !lightningStrikeOk || !strengthPotOk || !baseUpgradesOk || !decayItemOk
                            || !decayLiveOk || !bwFbRulesOk) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Bed Wars v5.0.9 checks failed!");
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
                    if (simPlayer.hasEffect(MobEffects.SPEED) || simPlayer.hasEffect(MobEffects.JUMP_BOOST)) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] [VERIFY-SIM] Hub Speed/Jump leaked into Survival!");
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
                    FinlandiaMod.LOGGER.info("[VERIFY-SIM] Completed full 7-game + Hub + Survival simulated-player audit! failedChecks={}",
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
