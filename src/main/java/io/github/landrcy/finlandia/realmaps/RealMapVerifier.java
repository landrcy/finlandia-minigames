package io.github.landrcy.finlandia.realmaps;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.hub.HubBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Optional startup verification harness activated ONLY when {@code -Dfinlandia.verifyCommands=true}
 * or {@code FINLANDIA_VERIFY_COMMANDS=true}.
 * Verifies ALL 10 imported real-map dimensions, EVERY command block via MC 26.3 Brigadier,
 * custom map artworks across all offset ranges, Grand Sky Hub 12 floating islands, LuckyBlock,
 * and NothingBlock skylight transmission!
 */
public final class RealMapVerifier {

    private static final Pattern MCA_NAME = Pattern.compile("^r\\.(-?\\d+)\\.(-?\\d+)\\.mca$");

    private RealMapVerifier() {}

    public static void verifyIfRequested(MinecraftServer server, LevelStorageSource.LevelStorageAccess storageSource) {
        if (!Boolean.getBoolean("finlandia.verifyCommands")
                && !"true".equalsIgnoreCase(System.getenv("FINLANDIA_VERIFY_COMMANDS"))) {
            return;
        }
        FinlandiaMod.LOGGER.info("========== FINLANDIA REAL-MAP 26.3 VERIFICATION START ==========");
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        int totalChecked = 0;
        int totalFailed = 0;

        for (RealMapSpec spec : RealMapSpec.ALL) {
            ServerLevel level = server.getLevel(spec.dimension());
            if (level == null) {
                FinlandiaMod.LOGGER.error("[VERIFY] MISSING DIMENSION: {}", spec.dimension().identifier());
                totalFailed++;
                continue;
            }

            // 1. Verify spawn area has actual imported/generated blocks (not empty void)
            BlockPos sp = BlockPos.containing(spec.spawnPos());
            int solidNearSpawn = 0;
            for (int dx = -8; dx <= 8; dx++) {
                for (int dy = -6; dy <= 6; dy++) {
                    for (int dz = -8; dz <= 8; dz++) {
                        if (!level.getBlockState(sp.offset(dx, dy, dz)).isAir()) {
                            solidNearSpawn++;
                        }
                    }
                }
            }
            FinlandiaMod.LOGGER.info("[VERIFY] {} spawn {} has {} non-air blocks in 17x13x17 cube.",
                    spec.displayName(), sp, solidNearSpawn);
            if (solidNearSpawn == 0 && !"pillars".equals(spec.id())) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} spawn {} is completely empty air!", spec.id(), sp);
                totalFailed++;
            }

            // 2. Verify init/tick/join functions resolve cleanly in MC 26.3 ServerFunctionManager
            for (var fnId : List.of(
                    spec.initFunction() != null ? spec.initFunction() : "",
                    spec.tickFunction() != null ? spec.tickFunction() : "",
                    spec.joinFunction() != null ? spec.joinFunction() : ""
            )) {
                if (fnId instanceof net.minecraft.resources.Identifier id) {
                    if (server.getFunctions().get(id).isEmpty()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} missing required function: {}", spec.id(), id);
                        totalFailed++;
                    }
                }
            }

            // 3. Parse EVERY command block in this dimension's region/*.mca via real MC 26.3 Brigadier!
            Path regionDir = storageSource.getDimensionPath(spec.dimension()).resolve("region");
            if (!Files.isDirectory(regionDir)) {
                if ("pillars".equals(spec.id())) {
                    FinlandiaMod.LOGGER.info("[VERIFY] {} is pure-datapack procedural (0 bundled region files).", spec.displayName());
                    continue;
                }
                FinlandiaMod.LOGGER.error("[VERIFY] No region dir at {}", regionDir);
                totalFailed++;
                continue;
            }
            CommandSourceStack source = server.getFunctions().getGameLoopSender()
                    .withLevel(level)
                    .withPosition(spec.spawnPos());

            int mapChecked = 0;
            int mapFailed = 0;
            RegionStorageInfo info = new RegionStorageInfo("verify", spec.dimension(), "chunk");
            try (Stream<Path> stream = Files.list(regionDir)) {
                List<Path> mcas = stream.filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches()).sorted().toList();
                for (Path mca : mcas) {
                    Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
                    m.matches();
                    int rx = Integer.parseInt(m.group(1));
                    int rz = Integer.parseInt(m.group(2));
                    try (RegionFile rf = new RegionFile(info, mca, regionDir, false)) {
                        for (int lx = 0; lx < 32; lx++) {
                            for (int lz = 0; lz < 32; lz++) {
                                ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                                if (!rf.hasChunk(cp)) {
                                    continue;
                                }
                                CompoundTag chunk;
                                try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                                    if (in == null) {
                                        continue;
                                    }
                                    chunk = NbtIo.read(in);
                                }
                                ListTag bes = chunk.getListOrEmpty("block_entities");
                                for (int i = 0; i < bes.size(); i++) {
                                    CompoundTag be = bes.getCompoundOrEmpty(i);
                                    if (!"minecraft:command_block".equals(be.getStringOr("id", ""))) {
                                        continue;
                                    }
                                    String cmd = be.getStringOr("Command", "").trim();
                                    if (cmd.isEmpty() || cmd.startsWith("#")) {
                                        continue;
                                    }
                                    if (cmd.startsWith("/")) {
                                        cmd = cmd.substring(1).trim();
                                    }
                                    mapChecked++;
                                    totalChecked++;
                                    ParseResults<CommandSourceStack> parsed = dispatcher.parse(cmd, source);
                                    CommandSyntaxException err = null;
                                    if (!parsed.getExceptions().isEmpty()) {
                                        err = parsed.getExceptions().values().iterator().next();
                                    } else if (parsed.getReader().canRead()) {
                                        err = CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument()
                                                .createWithContext(parsed.getReader());
                                    } else if (parsed.getContext().getCommand() == null && parsed.getContext().getChild() == null) {
                                        err = CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()
                                                .createWithContext(parsed.getReader());
                                    }
                                    if (err != null) {
                                        mapFailed++;
                                        totalFailed++;
                                        if (mapFailed <= 40) {
                                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} ({},{},{}) CMD=[{}] ERR=[{}]",
                                                    spec.id(), be.getIntOr("x", 0), be.getIntOr("y", 0), be.getIntOr("z", 0),
                                                    cmd.length() > 180 ? cmd.substring(0, 180) + "..." : cmd,
                                                    err.getMessage());
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                FinlandiaMod.LOGGER.error("[VERIFY] Error reading regions for {}: {}", spec.id(), ex.getMessage(), ex);
                totalFailed++;
            }
            FinlandiaMod.LOGGER.info("[VERIFY] {} command blocks checked: {}, failed: {}",
                    spec.displayName(), mapChecked, mapFailed);
        }

        // 4. Verify Lucky Block Pillars actually contains native finlandia:lucky_block towers!
        ServerLevel lpLevel = server.getLevel(FinlandiaWorlds.LUCKY_PILLARS_DIMENSION);
        if (lpLevel != null) {
            int luckyFound = 0;
            for (int y = 45; y <= 64; y++) {
                if (lpLevel.getBlockState(new BlockPos(0, y, 0)).is(FinlandiaBlocks.LUCKY_BLOCK)) {
                    luckyFound++;
                }
            }
            if (luckyFound != 20) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Lucky Block Pillars center tower has {}/20 finlandia:lucky_block!", luckyFound);
                totalFailed++;
            } else {
                FinlandiaMod.LOGGER.info("[VERIFY] Lucky Block Pillars native finlandia:lucky_block center tower verified: {}/20!", luckyFound);
            }
        }

        // 5. Verify custom map artworks across all offset bands (Arbalist 0..56, Island Fall 1000..1305, HnS 2000+, Backstabbed 4000+)
        Path mapsDir = storageSource.getLevelDirectory().path().resolve("data/minecraft/maps");
        int totalMapFiles = 0;
        if (Files.isDirectory(mapsDir)) {
            try (Stream<Path> s = Files.list(mapsDir)) {
                totalMapFiles = (int) s.filter(p -> p.getFileName().toString().endsWith(".dat")).count();
            } catch (Exception ignored) {}
        }
        int[] sampleMapIds = {0, 34, 1000, 1001, 1305, 4021, 9020};
        int mapsLoaded = 0;
        for (int mapId : sampleMapIds) {
            MapItemSavedData data = server.overworld().getMapData(new MapId(mapId));
            int nonZeroPixels = 0;
            if (data != null && data.colors != null) {
                for (byte c : data.colors) {
                    if (c != 0) nonZeroPixels++;
                }
            }
            if (data == null || nonZeroPixels == 0) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] MapId {} failed to load or is blank!", mapId);
                totalFailed++;
            } else {
                mapsLoaded++;
            }
        }
        FinlandiaMod.LOGGER.info("[VERIFY] Custom map artworks: {} total .dat files installed, {}/{} base samples non-blank.",
                totalMapFiles, mapsLoaded, sampleMapIds.length);

        // 6. Verify Grand Sky Hub built all 12 floating island portals cleanly!
        int hubPortals = HubBuilder.getPortals().size();
        if (hubPortals != 12) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Grand Sky Hub has {} portals (expected 12)!", hubPortals);
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] Grand Sky Hub verified: {} floating island portals + NPCs active.", hubPortals);
        }

        // 7. Verify NothingBlock skylight transmission
        var nothingState = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        if (!nothingState.propagatesSkylightDown() || nothingState.getLightDampening() != 0) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] NothingBlock blocks skylight!");
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] NothingBlock skylight check passed: propagatesSkylightDown=true, lightDampening=0.");
        }

        FinlandiaMod.LOGGER.info("========== FINLANDIA REAL-MAP 26.3 VERIFICATION END: checked={}, failed={} ==========",
                totalChecked, totalFailed);
    }
}
