package io.github.landrcy.finlandia.core;

import com.google.common.collect.ImmutableList;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.mixin.MinecraftServerLevelsAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

/**
 * Runtime generator &amp; lifecycle manager for isolated, fresh <b>Random-Seed</b> Minecraft
 * Overworld + Nether + End dimension trios (used by <i>Advancement Hunters</i> and <i>Manhunt</i>).
 *
 * <p>Recreates the 3 isolated {@link ServerLevel} instances cleanly on every match start with a brand-new
 * random {@code long} seed (and brand-new {@code EnderDragonFight} + Strongholds + Fortresses + Bastions),
 * deletes only the isolated minigame region folders on disk, and NEVER touches vanilla Survival
 * ({@code minecraft:overworld}, {@code minecraft:the_nether}, {@code minecraft:the_end})!</p>
 */
public final class DynamicRandomWorldManager {

    public record FreshWorldTrio(
            long seed,
            ServerLevel overworld,
            ServerLevel nether,
            ServerLevel end,
            BlockPos spawnPos
    ) {}

    private static final Map<ResourceKey<Level>, Long> SEED_OVERRIDES = new ConcurrentHashMap<>();
    private static final ThreadLocal<Long> ACTIVE_BUILD_SEED = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> DISPOSING_OLD_WORLD = new ThreadLocal<>();

    private DynamicRandomWorldManager() {}

    public static Long getSeedOverride(ResourceKey<Level> dimension) {
        return dimension != null ? SEED_OVERRIDES.get(dimension) : null;
    }

    public static Long getActiveBuildSeed() {
        return ACTIVE_BUILD_SEED.get();
    }

    public static boolean isDisposingOldWorld() {
        return Boolean.TRUE.equals(DISPOSING_OLD_WORLD.get());
    }

    public static void clearOverrides() {
        SEED_OVERRIDES.clear();
        ACTIVE_BUILD_SEED.remove();
        DISPOSING_OLD_WORLD.remove();
    }

    /**
     * Closes any existing match worlds for {@code (overworldKey, netherKey, endKey)}, wipes ONLY their
     * isolated disk directories, and spins up a pristine brand-new Overworld + Nether + End trio on a
     * fresh random (or custom) {@code long} seed!
     */
    public static FreshWorldTrio recreateRandomSeedTrio(
            MinecraftServer server,
            ResourceKey<Level> overworldKey,
            ResourceKey<Level> netherKey,
            ResourceKey<Level> endKey,
            OptionalLong customSeed
    ) {
        if (server == null) {
            return null;
        }
        long seed = (customSeed != null && customSeed.isPresent())
                ? customSeed.getAsLong()
                : ThreadLocalRandom.current().nextLong();
        if (seed == 0L) {
            seed = 0x5F1A9D1AL;
        }

        MinecraftServerLevelsAccessor accessor = (MinecraftServerLevelsAccessor) server;
        Map<ResourceKey<Level>, ServerLevel> levelsMap = accessor.finlandia$getLevels();
        LevelStorageSource.LevelStorageAccess storage = accessor.finlandia$getStorageSource();

        // 1. Evacuate any stray players from the old trio into the safe Hub before closing!
        ServerLevel safeFallback = FinlandiaWorlds.getVoidLevel(server);
        Vec3 safePos = io.github.landrcy.finlandia.hub.HubBuilder.getSpawnPos();
        for (ResourceKey<Level> key : List.of(overworldKey, netherKey, endKey)) {
            ServerLevel old = levelsMap.get(key);
            if (old != null) {
                for (ServerPlayer stray : List.copyOf(old.players())) {
                    stray.teleportTo(safeFallback, safePos.x, safePos.y, safePos.z, Set.of(), 0.0f, 0.0f, true);
                }
            }
        }

        // 2. Close old ServerLevels (skipping redundant blocking chunk-save!) & delete ONLY their isolated disk directories
        DISPOSING_OLD_WORLD.set(Boolean.TRUE);
        try {
            for (ResourceKey<Level> key : List.of(overworldKey, netherKey, endKey)) {
                ServerLevel old = levelsMap.remove(key);
                if (old != null) {
                    try {
                        old.close();
                    } catch (IOException ex) {
                        FinlandiaMod.LOGGER.warn("Failed closing previous minigame level {}: {}", key.identifier(), ex.getMessage());
                    }
                }
                deleteDirectoryQuietly(storage.getDimensionPath(key));
            }
        } finally {
            DISPOSING_OLD_WORLD.remove();
        }

        // 3. Register per-dimension seed override & construct 3 pristine ServerLevels
        SEED_OVERRIDES.put(overworldKey, seed);
        SEED_OVERRIDES.put(netherKey, seed);
        SEED_OVERRIDES.put(endKey, seed);

        Registry<LevelStem> stems = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM);
        LevelStem owStem = resolveStem(stems, overworldKey, LevelStem.OVERWORLD);
        LevelStem netherStem = resolveStem(stems, netherKey, LevelStem.NETHER);
        LevelStem endStem = resolveStem(stems, endKey, LevelStem.END);

        long biomeZoomSeed = BiomeManager.obfuscateSeed(seed);
        var overworldData = server.getWorldData().overworldData();

        ACTIVE_BUILD_SEED.set(seed);
        ServerLevel freshOw;
        ServerLevel freshNether;
        ServerLevel freshEnd;
        try {
            freshOw = buildFreshLevel(server, accessor, storage, overworldData, overworldKey, owStem, biomeZoomSeed);
            freshNether = buildFreshLevel(server, accessor, storage, overworldData, netherKey, netherStem, biomeZoomSeed);
            freshEnd = buildFreshLevel(server, accessor, storage, overworldData, endKey, endStem, biomeZoomSeed);
        } finally {
            ACTIVE_BUILD_SEED.remove();
        }

        levelsMap.put(overworldKey, freshOw);
        levelsMap.put(netherKey, freshNether);
        levelsMap.put(endKey, freshEnd);

        // 4. Find a guaranteed dry, solid, non-ocean Overworld spawn in milliseconds (zero-chunk noise scan!)
        long t0 = System.currentTimeMillis();
        BlockPos spawnPos = findSafeLandSpawn(freshOw);
        long dt = System.currentTimeMillis() - t0;

        FinlandiaMod.LOGGER.info("Created fresh random-seed world trio ({}, {}, {}) seed={} spawn=({}, {}, {}) in {}ms",
                overworldKey.identifier(), netherKey.identifier(), endKey.identifier(),
                seed, spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), dt);
        return new FreshWorldTrio(seed, freshOw, freshNether, freshEnd, spawnPos);
    }

    /**
     * Evacuates any stray players, closes the isolated world trio without saving, clears seed overrides,
     * and permanently deletes ONLY their isolated disk directories (never touching vanilla Survival!).
     */
    public static void disposeWorldTrio(
            MinecraftServer server,
            ResourceKey<Level> overworldKey,
            ResourceKey<Level> netherKey,
            ResourceKey<Level> endKey
    ) {
        if (server == null) {
            return;
        }
        MinecraftServerLevelsAccessor accessor = (MinecraftServerLevelsAccessor) server;
        Map<ResourceKey<Level>, ServerLevel> levelsMap = accessor.finlandia$getLevels();
        LevelStorageSource.LevelStorageAccess storage = accessor.finlandia$getStorageSource();

        ServerLevel safeFallback = FinlandiaWorlds.getVoidLevel(server);
        Vec3 safePos = io.github.landrcy.finlandia.hub.HubBuilder.getSpawnPos();
        for (ResourceKey<Level> key : List.of(overworldKey, netherKey, endKey)) {
            ServerLevel old = levelsMap.get(key);
            if (old != null) {
                for (ServerPlayer stray : List.copyOf(old.players())) {
                    stray.teleportTo(safeFallback, safePos.x, safePos.y, safePos.z, Set.of(), 0.0f, 0.0f, true);
                }
            }
        }

        DISPOSING_OLD_WORLD.set(Boolean.TRUE);
        try {
            for (ResourceKey<Level> key : List.of(overworldKey, netherKey, endKey)) {
                SEED_OVERRIDES.remove(key);
                ServerLevel old = levelsMap.remove(key);
                if (old != null) {
                    try {
                        old.close();
                    } catch (IOException ex) {
                        FinlandiaMod.LOGGER.warn("Failed closing minigame level {}: {}", key.identifier(), ex.getMessage());
                    }
                }
                deleteDirectoryQuietly(storage.getDimensionPath(key));
            }
        } finally {
            DISPOSING_OLD_WORLD.remove();
        }
        FinlandiaMod.LOGGER.info("Disposed & deleted world progress for ({}, {}, {})",
                overworldKey.identifier(), netherKey.identifier(), endKey.identifier());
    }

    private static LevelStem resolveStem(
            Registry<LevelStem> stems,
            ResourceKey<Level> customKey,
            ResourceKey<LevelStem> vanillaFallback
    ) {
        ResourceKey<LevelStem> customStemKey = ResourceKey.create(Registries.LEVEL_STEM, customKey.identifier());
        LevelStem stem = stems.getValue(customStemKey);
        if (stem != null) {
            return stem;
        }
        return stems.getValueOrThrow(vanillaFallback);
    }

    private static ServerLevel buildFreshLevel(
            MinecraftServer server,
            MinecraftServerLevelsAccessor accessor,
            LevelStorageSource.LevelStorageAccess storage,
            net.minecraft.world.level.storage.ServerLevelData overworldData,
            ResourceKey<Level> dimKey,
            LevelStem stem,
            long biomeZoomSeed
    ) {
        DerivedLevelData derived = new DerivedLevelData(server.getWorldData(), overworldData);
        ServerLevel level = new ServerLevel(
                server,
                accessor.finlandia$getExecutor(),
                storage,
                derived,
                dimKey,
                stem,
                false,
                biomeZoomSeed,
                ImmutableList.of(),
                false
        );
        level.getWorldBorder().setAbsoluteMaxSize(server.getAbsoluteMaxWorldSize());
        return level;
    }

    /**
     * Spirals outward from (0, 0) using zero-chunk mathematical noise sampling ({@code ChunkGenerator#getFirstOccupiedHeight}
     * and {@code getBaseColumn}) to locate dry mainland in milliseconds without generating a single chunk,
     * then generates ONLY the winning spawn chunk and picks an interior dry block ({@code local 4..11}) so
     * spawn platforms &amp; Manhunt's 5×5 sky cage sit completely inside that single loaded chunk!
     */
    public static BlockPos findSafeLandSpawn(ServerLevel level) {
        var chunkSource = level.getChunkSource();
        var generator = chunkSource.getGenerator();
        var randomState = chunkSource.randomState();
        int seaLevel = generator.getSeaLevel();

        int chosenChunkX = 0;
        int chosenChunkZ = 0;
        boolean foundMainland = false;

        int[] radii = {0, 2, 4, 6, 8, 12, 16, 24, 32, 48, 64};
        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};

        searchLoop:
        for (int r : radii) {
            if (r == 0) {
                if (isDryMainlandNoise(generator, level, randomState, seaLevel, 8, 8)) {
                    chosenChunkX = 0;
                    chosenChunkZ = 0;
                    foundMainland = true;
                    break;
                }
                continue;
            }
            for (int[] d : dirs) {
                int cx = d[0] * r;
                int cz = d[1] * r;
                int bx = (cx << 4) + 8;
                int bz = (cz << 4) + 8;
                if (isDryMainlandNoise(generator, level, randomState, seaLevel, bx, bz)) {
                    chosenChunkX = cx;
                    chosenChunkZ = cz;
                    foundMainland = true;
                    break searchLoop;
                }
            }
        }

        // Generate ONLY the single chosen spawn chunk to FULL status!
        LevelChunk chunk = (LevelChunk) level.getChunk(chosenChunkX, chosenChunkZ, ChunkStatus.FULL, true);
        int baseX = chosenChunkX << 4;
        int baseZ = chosenChunkZ << 4;

        // Pick a safe dry solid block near chunk interior (local 4..11) so 5x5 cages never cross chunk boundaries
        for (int lx = 8; lx <= 11; lx++) {
            for (int lz = 8; lz <= 11; lz++) {
                BlockPos candidate = checkSafeColumnInChunk(level, chunk, baseX + lx, baseZ + lz);
                if (candidate != null) return candidate;
            }
        }
        for (int lx = 4; lx <= 11; lx++) {
            for (int lz = 4; lz <= 11; lz++) {
                BlockPos candidate = checkSafeColumnInChunk(level, chunk, baseX + lx, baseZ + lz);
                if (candidate != null) return candidate;
            }
        }

        // Fallback: safe dry 5x5 grass platform right at chunk interior (baseX+8, surface, baseZ+8)
        int sx = baseX + 8;
        int sz = baseZ + 8;
        int y = Math.max(seaLevel + 2, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8));
        BlockPos safe = new BlockPos(sx, y, sz);
        if (!foundMainland || !isSafeGround(level.getBlockState(safe.below()))) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(safe.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                    level.setBlock(safe.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(safe.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        return safe;
    }

    private static boolean isDryMainlandNoise(
            net.minecraft.world.level.chunk.ChunkGenerator generator,
            ServerLevel level,
            net.minecraft.world.level.levelgen.RandomState randomState,
            int seaLevel,
            int bx,
            int bz
    ) {
        int h = generator.getFirstOccupiedHeight(bx, bz, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
        if (h < seaLevel + 2 || h > 140) {
            return false;
        }
        var col = generator.getBaseColumn(bx, bz, level, randomState);
        if (!isSafeGround(col.getBlock(h)) || !col.getBlock(h + 1).getFluidState().isEmpty()) {
            return false;
        }
        // Confirm at least 2 of 4 surrounding points (+-16) are also above sea level (real mainland, not tiny rock)
        int dryNeighbors = 0;
        if (generator.getFirstOccupiedHeight(bx + 16, bz, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState) >= seaLevel + 1) dryNeighbors++;
        if (generator.getFirstOccupiedHeight(bx - 16, bz, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState) >= seaLevel + 1) dryNeighbors++;
        if (generator.getFirstOccupiedHeight(bx, bz + 16, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState) >= seaLevel + 1) dryNeighbors++;
        if (generator.getFirstOccupiedHeight(bx, bz - 16, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState) >= seaLevel + 1) dryNeighbors++;
        return dryNeighbors >= 2;
    }

    private static BlockPos checkSafeColumnInChunk(ServerLevel level, LevelChunk chunk, int bx, int bz) {
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx & 15, bz & 15);
        if (y < 62 || y > 160) {
            return null;
        }
        BlockPos ground = new BlockPos(bx, y - 1, bz);
        BlockState gs = level.getBlockState(ground);
        BlockState feet = level.getBlockState(ground.above());
        BlockState head = level.getBlockState(ground.above(2));
        if (isSafeGround(gs) && feet.getFluidState().isEmpty() && head.isAir()) {
            return ground.above();
        }
        return null;
    }

    private static boolean isSafeGround(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        return !state.is(Blocks.WATER)
                && !state.is(Blocks.LAVA)
                && !state.is(Blocks.POWDER_SNOW)
                && !state.is(Blocks.CACTUS)
                && !state.is(Blocks.MAGMA_BLOCK)
                && !state.is(Blocks.SWEET_BERRY_BUSH)
                && !state.is(Blocks.FIRE);
    }

    private static void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {}
            });
        } catch (IOException ex) {
            FinlandiaMod.LOGGER.warn("Could not clean old minigame world folder {}: {}", dir, ex.getMessage());
        }
    }
}
