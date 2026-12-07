package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Procedurally constructs spacious geometric stone BedWars arenas in {@link BedWarsMapSize#SMALL},
 * {@link BedWarsMapSize#MEDIUM}, or {@link BedWarsMapSize#LARGE} scale suspended inside a
 * hollow {@link io.github.landrcy.finlandia.block.NothingBlock} border shell in strict 3-step order:
 * <ol>
 *     <li>Remove ALL blocks strictly inside the Nothing Block boundary</li>
 *     <li>Place the 6-sided hollow Nothing Block border surrounding the arena</li>
 *     <li>Construct the BedWars map (Mid, 4 Diamond Islands, 4 Team Islands, Beds &amp; Waiting Lobby)</li>
 * </ol>
 */
public final class BedWarsMapBuilder {

    private static final int FAST_PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private BedWarsMapBuilder() {}

    /**
     * Builds a default-sized ({@link BedWarsMapSize#MEDIUM}) BedWars arena at {@code center}.
     */
    public static BedWarsArena buildArena(ServerLevel level, String name, BlockPos center) {
        return buildArena(level, name, center, BedWarsMapSize.DEFAULT);
    }

    /**
     * Builds the full stone-shape BedWars arena at {@code center} for the given {@link BedWarsMapSize}
     * using the strict 3-step sequence: clear interior -> place Nothing Block border shell -> build map.
     */
    public static BedWarsArena buildArena(ServerLevel level, String name, BlockPos center, BedWarsMapSize size) {
        BedWarsMapSize mapSize = size == null ? BedWarsMapSize.DEFAULT : size;

        // STEP 1: Remove ALL blocks inside of the Nothing Block box first!
        clearInteriorInsideBorder(level, center, mapSize);

        // STEP 2: Add the complete hollow Nothing Block border shell surrounding the BedWars map!
        buildNothingBlockBorder(level, center, mapSize);

        // STEP 3: Build the BedWars map (Mid Island, 4 Diamond Islands, 4 Team Islands, Waiting Lobby)!
        List<BlockPos> emeraldGens = buildMidIsland(level, center, mapSize);
        List<BlockPos> diamondGens = buildDiamondIslands(level, center, mapSize);

        Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases = new EnumMap<>(BedWarsTeamColor.class);
        for (BedWarsTeamColor team : BedWarsTeamColor.values()) {
            BedWarsArena.TeamBase base = buildTeamIsland(level, center, team, mapSize);
            bases.put(team, base);
        }

        buildWaitingLobby(level, center, mapSize);

        Vec3 lobbySpawn = new Vec3(
                center.getX() + 0.5,
                center.getY() + mapSize.getLobbyOffsetY() + 1.0,
                center.getZ() + 0.5
        );

        return new BedWarsArena(
                name,
                level.dimension(),
                mapSize,
                center,
                lobbySpawn,
                bases,
                diamondGens,
                emeraldGens
        );
    }

    /**
     * Clears an entire previous arena volume INCLUDING its old Nothing Block border shell,
     * used when resizing an arena in-place (e.g. Large -> Small) so no old shell blocks remain outside.
     */
    public static void clearFullArenaBox(ServerLevel level, BedWarsArena oldArena) {
        clearBox(
                level,
                oldArena.getBorderMinX(),
                oldArena.getBorderMinY(),
                oldArena.getBorderMinZ(),
                oldArena.getBorderMaxX(),
                oldArena.getBorderMaxY(),
                oldArena.getBorderMaxZ()
        );
    }

    public static void buildWaitingLobby(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int baseY = center.getY() + size.getLobbyOffsetY();
        int radius = size.getLobbyRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean border = Math.abs(dx) == radius || Math.abs(dz) == radius;
                BlockPos floorPos = new BlockPos(center.getX() + dx, baseY, center.getZ() + dz);
                level.setBlock(
                        floorPos,
                        (border ? Blocks.SMOOTH_STONE : Blocks.STAINED_GLASS.white()).defaultBlockState(),
                        Block.UPDATE_CLIENTS
                );
                if (border) {
                    for (int dy = 1; dy <= 3; dy++) {
                        level.setBlock(
                                floorPos.above(dy),
                                (dy == 1 ? Blocks.STONE_BRICKS : Blocks.STAINED_GLASS.lightGray()).defaultBlockState(),
                                Block.UPDATE_CLIENTS
                        );
                    }
                } else {
                    for (int dy = 1; dy <= 4; dy++) {
                        level.setBlock(floorPos.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void clearWaitingLobby(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int baseY = center.getY() + size.getLobbyOffsetY();
        int radius = size.getLobbyRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(
                            new BlockPos(center.getX() + dx, baseY + dy, center.getZ() + dz),
                            Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS
                    );
                }
            }
        }
    }

    /**
     * Removes all blocks placed by players during the match, restores all 4 team beds,
     * and rebuilds the Waiting Lobby.
     */
    public static void resetArenaBlocks(ServerLevel level, BedWarsArena arena) {
        for (BlockPos pos : arena.getPlayerPlacedBlocks()) {
            if (!arena.isOnNothingBorder(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        arena.clearPlayerPlacedTracking();
        restoreBeds(level, arena);
        buildWaitingLobby(level, arena.getCenter(), arena.getMapSize());
    }

    public static void restoreBeds(ServerLevel level, BedWarsArena arena) {
        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            placeBed(level, base.bedFootPos(), base.bedHeadPos(), base.bedFacing(), base.color().getBedBlock());
        }
    }

    /**
     * STEP 1: Removes every non-air block strictly inside the Nothing Block boundary box.
     */
    private static void clearInteriorInsideBorder(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int r = size.getBorderRadius();
        int minX = center.getX() - r + 1;
        int maxX = center.getX() + r - 1;
        int minY = center.getY() + size.getBorderMinYOffset() + 1;
        int maxY = center.getY() + size.getBorderMaxYOffset() - 1;
        int minZ = center.getZ() - r + 1;
        int maxZ = center.getZ() + r - 1;
        clearBox(level, minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * STEP 2: Places the 6-sided hollow {@link io.github.landrcy.finlandia.block.NothingBlock} shell
     * surrounding the entire BedWars map (bottom void floor, 4 side walls, top ceiling).
     */
    public static void buildNothingBlockBorder(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        if (FinlandiaBlocks.NOTHING_BLOCK == null) {
            return;
        }
        BlockState nothing = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        int r = size.getBorderRadius();
        int minX = center.getX() - r;
        int maxX = center.getX() + r;
        int minY = center.getY() + size.getBorderMinYOffset();
        int maxY = center.getY() + size.getBorderMaxYOffset();
        int minZ = center.getZ() - r;
        int maxZ = center.getZ() + r;

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // Bottom floor (y = minY) & Top ceiling (y = maxY)
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                m.set(x, minY, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(x, maxY, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                } else if (level.getBrightness(LightLayer.SKY, m.below()) < 15) {
                    // Auto-repair stale SkyLight=0 chunks & ChunkSkyLightSources left over from v3.0.1 worlds!
                    level.setBlock(m, air, FAST_PLACE_FLAGS);
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }

        // North wall (z = minZ) & South wall (z = maxZ)
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                m.set(x, y, minZ);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(x, y, maxZ);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }

        // West wall (x = minX) & East wall (x = maxX)
        for (int z = minZ + 1; z <= maxZ - 1; z++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                m.set(minX, y, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(maxX, y, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }
    }

    /**
     * Chunk-section accelerated box clear: skips 16x16x16 sections containing only air in O(1)
     * so clearing even Large (249x85x249) arenas in pure void takes milliseconds.
     */
    private static void clearBox(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int minChunkX = x1 >> 4;
        int maxChunkX = x2 >> 4;
        int minChunkZ = z1 >> 4;
        int maxChunkZ = z2 >> 4;
        int minSecY = y1 >> 4;
        int maxSecY = y2 >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int bx1 = Math.max(x1, cx << 4);
            int bx2 = Math.min(x2, (cx << 4) + 15);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int bz1 = Math.max(z1, cz << 4);
                int bz2 = Math.min(z2, (cz << 4) + 15);
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int sy = minSecY; sy <= maxSecY; sy++) {
                    int secIdx = chunk.getSectionIndexFromSectionY(sy);
                    if (secIdx < 0 || secIdx >= sections.length) {
                        continue;
                    }
                    LevelChunkSection sec = sections[secIdx];
                    if (sec == null || sec.hasOnlyAir()) {
                        continue;
                    }
                    int by1 = Math.max(y1, sy << 4);
                    int by2 = Math.min(y2, (sy << 4) + 15);
                    for (int x = bx1; x <= bx2; x++) {
                        for (int z = bz1; z <= bz2; z++) {
                            for (int y = by1; y <= by2; y++) {
                                m.set(x, y, z);
                                if (!level.getBlockState(m).isAir()) {
                                    level.setBlock(m, air, FAST_PLACE_FLAGS);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Builds the spacious octagonal stone Mid Island with geometric monument, PvP cover pillars,
     * and 2 (Small) or 4 (Medium/Large) Emerald Generator pedestals.
     */
    private static List<BlockPos> buildMidIsland(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        int topR = size.getMidRadius();
        int depth = size.getMidUndersideDepth();
        int innerRingR = Math.max(3, topR / 4);

        // Tapered geometric underside (y-depth..y-1) + top octagon deck (y)
        for (int dy = -depth; dy <= 0; dy++) {
            int radius = Math.max(4, topR + dy * 2);
            int chamfer = Math.max(3, radius / 2 + 1);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int ax = Math.abs(dx);
                    int az = Math.abs(dz);
                    if (ax + az > radius + chamfer) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                    Block block;
                    if (dy == 0) {
                        boolean edge = ax == radius || az == radius || (ax + az) == radius + chamfer;
                        boolean innerRing = ax <= innerRingR && az <= innerRingR;
                        boolean crossPath = ax <= 1 || az <= 1;
                        if (edge) {
                            block = Blocks.POLISHED_DEEPSLATE;
                        } else if (innerRing) {
                            block = Blocks.SMOOTH_STONE;
                        } else if (crossPath) {
                            block = Blocks.POLISHED_ANDESITE;
                        } else if ((dx + dz) % 2 == 0) {
                            block = Blocks.STONE_BRICKS;
                        } else {
                            block = Blocks.SMOOTH_STONE;
                        }
                    } else if (dy == -1) {
                        block = Blocks.STONE;
                    } else {
                        block = (dy % 2 == 0) ? Blocks.COBBLESTONE : Blocks.DEEPSLATE_BRICKS;
                    }
                    level.setBlock(pos, block.defaultBlockState(), FAST_PLACE_FLAGS);
                }
            }
        }

        // Raised geometric stone center monument (scales with map size)
        int monR = size == BedWarsMapSize.LARGE ? 3 : 2;
        for (int dx = -monR; dx <= monR; dx++) {
            for (int dz = -monR; dz <= monR; dz++) {
                if (Math.abs(dx) == monR && Math.abs(dz) == monR) {
                    continue;
                }
                level.setBlock(
                        new BlockPos(cx + dx, cy + 1, cz + dz),
                        Blocks.SMOOTH_STONE_SLAB.defaultBlockState(),
                        FAST_PLACE_FLAGS
                );
            }
        }
        level.setBlock(new BlockPos(cx, cy + 1, cz), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
        if (size != BedWarsMapSize.SMALL) {
            level.setBlock(new BlockPos(cx, cy + 2, cz), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
            level.setBlock(new BlockPos(cx, cy + 3, cz), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
            if (size == BedWarsMapSize.LARGE) {
                level.setBlock(new BlockPos(cx, cy + 4, cz), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), FAST_PLACE_FLAGS);
            }
        }

        // 4 geometric stone PvP cover pillars
        int pillarOff = Math.max(6, (topR * 3) / 5);
        int pillarH = size == BedWarsMapSize.LARGE ? 5 : 4;
        int[][] pillarOffsets = {{pillarOff, pillarOff}, {pillarOff, -pillarOff}, {-pillarOff, pillarOff}, {-pillarOff, -pillarOff}};
        for (int[] off : pillarOffsets) {
            BlockPos base = new BlockPos(cx + off[0], cy + 1, cz + off[1]);
            level.setBlock(base, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
            for (int h = 1; h < pillarH - 1; h++) {
                level.setBlock(base.above(h), Blocks.STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
            }
            level.setBlock(base.above(pillarH - 1), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
        }

        // Extra low cover walls on Large Mid so open PvP fights have great positioning
        if (size == BedWarsMapSize.LARGE) {
            int wallOff = topR - 4;
            int[][] wallCenters = {{wallOff, 0, 0, 1}, {-wallOff, 0, 0, 1}, {0, wallOff, 1, 0}, {0, -wallOff, 1, 0}};
            for (int[] w : wallCenters) {
                for (int s = -2; s <= 2; s++) {
                    int wx = cx + w[0] + w[2] * s;
                    int wz = cz + w[1] + w[3] * s;
                    level.setBlock(new BlockPos(wx, cy + 1, wz), Blocks.STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
                    if (Math.abs(s) == 2) {
                        level.setBlock(new BlockPos(wx, cy + 2, wz), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
                        level.setBlock(new BlockPos(wx, cy + 3, wz), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
                    }
                }
            }
        }

        // Emerald Generator pedestals (2 on Small, 4 on Medium & Large)
        int emOff = Math.max(6, (topR * 5) / 9);
        List<BlockPos> emeralds = new ArrayList<>();
        BlockPos northEm = new BlockPos(cx, cy, cz - emOff);
        BlockPos southEm = new BlockPos(cx, cy, cz + emOff);
        placeGeneratorPedestal(level, northEm, Blocks.EMERALD_BLOCK);
        placeGeneratorPedestal(level, southEm, Blocks.EMERALD_BLOCK);
        emeralds.add(northEm);
        emeralds.add(southEm);

        if (size.hasFourEmeraldGenerators()) {
            BlockPos eastEm = new BlockPos(cx + emOff, cy, cz);
            BlockPos westEm = new BlockPos(cx - emOff, cy, cz);
            placeGeneratorPedestal(level, eastEm, Blocks.EMERALD_BLOCK);
            placeGeneratorPedestal(level, westEm, Blocks.EMERALD_BLOCK);
            emeralds.add(eastEm);
            emeralds.add(westEm);
        }

        return emeralds;
    }

    /**
     * Builds the 4 spacious diagonal stone Diamond Islands with Diamond Block pedestals.
     */
    private static List<BlockPos> buildDiamondIslands(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        List<BlockPos> gens = new ArrayList<>(4);
        int dd = size.getDiamondDistance();
        int topR = size.getDiamondRadius();
        int depth = size.getDiamondUndersideDepth();
        int[][] offsets = {{dd, -dd}, {dd, dd}, {-dd, dd}, {-dd, -dd}};

        for (int[] off : offsets) {
            BlockPos islandCenter = center.offset(off[0], 0, off[1]);
            int ix = islandCenter.getX();
            int iy = islandCenter.getY();
            int iz = islandCenter.getZ();

            for (int dy = -depth; dy <= 0; dy++) {
                int r = Math.max(2, topR + dy);
                int chamfer = Math.max(2, r / 2 + 1);
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > r + chamfer) {
                            continue;
                        }
                        Block block;
                        if (dy == 0) {
                            boolean edge = Math.abs(dx) == r || Math.abs(dz) == r || (Math.abs(dx) + Math.abs(dz)) == r + chamfer;
                            boolean checker = (dx + dz) % 2 == 0;
                            block = edge ? Blocks.POLISHED_DEEPSLATE : (checker ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                        } else if (dy == -1) {
                            block = Blocks.STONE;
                        } else {
                            block = (dy % 2 == 0) ? Blocks.COBBLESTONE : Blocks.DEEPSLATE_BRICKS;
                        }
                        level.setBlock(new BlockPos(ix + dx, iy + dy, iz + dz), block.defaultBlockState(), FAST_PLACE_FLAGS);
                    }
                }
            }

            // 4 symmetrical stone corner pillars for clean silhouette & cover
            int postOff = Math.max(3, topR - 2);
            int postH = size == BedWarsMapSize.LARGE ? 3 : 2;
            int[][] posts = {{postOff, 0}, {-postOff, 0}, {0, postOff}, {0, -postOff}};
            for (int[] p : posts) {
                for (int h = 1; h <= postH; h++) {
                    Block b = (h == postH) ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS;
                    level.setBlock(islandCenter.offset(p[0], h, p[1]), b.defaultBlockState(), FAST_PLACE_FLAGS);
                }
            }

            placeGeneratorPedestal(level, islandCenter, Blocks.DIAMOND_BLOCK);
            gens.add(islandCenter);
        }
        return gens;
    }

    private static void placeGeneratorPedestal(ServerLevel level, BlockPos pos, Block coreBlock) {
        level.setBlock(pos, coreBlock.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(pos.north(), Blocks.SMOOTH_STONE.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(pos.south(), Blocks.SMOOTH_STONE.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(pos.east(), Blocks.SMOOTH_STONE.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(pos.west(), Blocks.SMOOTH_STONE.defaultBlockState(), FAST_PLACE_FLAGS);
    }

    /**
     * Builds a roomy, symmetrical geometric stone Team Base Island scaled to {@link BedWarsMapSize}
     * and oriented toward the arena center.
     * Local coordinate frame:
     * <ul>
     *     <li>{@code forward}: direction pointing toward arena center</li>
     *     <li>{@code right}: perpendicular right direction when facing arena center</li>
     * </ul>
     */
    private static BedWarsArena.TeamBase buildTeamIsland(
            ServerLevel level,
            BlockPos center,
            BedWarsTeamColor team,
            BedWarsMapSize size
    ) {
        Direction outward = team.getIslandDirection();
        Direction forward = outward.getOpposite(); // Points toward Mid
        Direction right = forward.getClockWise();

        int halfW = size.getTeamHalfWidth();
        int halfL = size.getTeamHalfLength();
        int depth = size.getTeamUndersideDepth();

        BlockPos islandCenter = center.offset(
                outward.getStepX() * size.getIslandDistance(),
                0,
                outward.getStepZ() * size.getIslandDistance()
        );

        // Spacious tapered geometric stone island platform
        for (int dy = -depth; dy <= 0; dy++) {
            int curW = Math.max(3, halfW + dy);
            int curL = Math.max(3, halfL + dy);
            for (int r = -curW; r <= curW; r++) {
                for (int f = -curL; f <= curL; f++) {
                    // Clean chamfered corners (2x2 chamfer on larger islands)
                    int cornerDist = (curW - Math.abs(r)) + (curL - Math.abs(f));
                    if (cornerDist == 0 || (dy == 0 && halfW >= 10 && cornerDist == 1)) {
                        continue;
                    }
                    BlockPos pos = localPos(islandCenter, forward, right, r, dy, f);
                    Block block;
                    if (dy == 0) {
                        boolean border = Math.abs(r) == curW || Math.abs(f) == curL
                                || (halfW >= 10 && cornerDist == 2);
                        boolean centerLane = Math.abs(r) <= 1 && f >= -halfL + 3 && f <= halfL - 2;
                        if (border) {
                            block = Blocks.POLISHED_DEEPSLATE;
                        } else if (centerLane) {
                            block = Blocks.POLISHED_ANDESITE;
                        } else if ((r + f) % 2 == 0) {
                            block = Blocks.STONE_BRICKS;
                        } else {
                            block = Blocks.SMOOTH_STONE;
                        }
                    } else if (dy == -1) {
                        block = Blocks.STONE;
                    } else {
                        block = (dy % 2 == 0) ? Blocks.COBBLESTONE : Blocks.DEEPSLATE_BRICKS;
                    }
                    level.setBlock(pos, block.defaultBlockState(), FAST_PLACE_FLAGS);
                }
            }
        }

        // Back stone shelter wall (f = -halfL, r = -(halfW-3)..(halfW-3), height 4..5)
        int wallHalfR = Math.max(3, halfW - 3);
        int wallHeight = size == BedWarsMapSize.LARGE ? 5 : 4;
        for (int r = -wallHalfR; r <= wallHalfR; r++) {
            for (int dy = 1; dy <= wallHeight; dy++) {
                Block wallBlock = (dy == 1 || Math.abs(r) == wallHalfR)
                        ? Blocks.STONE_BRICKS
                        : (dy == wallHeight ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
                level.setBlock(localPos(islandCenter, forward, right, r, dy, -halfL), wallBlock.defaultBlockState(), FAST_PLACE_FLAGS);
            }
        }
        // Team color wool banner overhang along top of back wall
        for (int r = -(wallHalfR - 1); r <= (wallHalfR - 1); r++) {
            level.setBlock(localPos(islandCenter, forward, right, r, wallHeight, -halfL + 1), team.getWoolBlock().defaultBlockState(), FAST_PLACE_FLAGS);
        }

        // Forge Pit recessed frame (f = -halfL + 2, r = 0)
        int forgeF = -halfL + 2;
        BlockPos forgeBlock = localPos(islandCenter, forward, right, 0, 0, forgeF);
        level.setBlock(forgeBlock, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, -1, 0, forgeF), Blocks.IRON_BLOCK.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, 1, 0, forgeF), Blocks.GOLD_BLOCK.defaultBlockState(), FAST_PLACE_FLAGS);
        // Side stone pillars framing the forge pit
        for (int side : new int[]{-2, 2}) {
            level.setBlock(localPos(islandCenter, forward, right, side, 1, forgeF), Blocks.STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
            level.setBlock(localPos(islandCenter, forward, right, side, 2, forgeF), Blocks.STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
            level.setBlock(localPos(islandCenter, forward, right, side, 3, forgeF), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
        }

        // Two Shop Villager Alcoves positioned cleanly along the wider left & right flanks
        int alcoveSideR = halfW - 1;
        int shopF = -1;
        buildShopAlcove(level, islandCenter, forward, right, -alcoveSideR, shopF, team.getWoolBlock());
        buildShopAlcove(level, islandCenter, forward, right, alcoveSideR, shopF, Blocks.DIAMOND_BLOCK);

        // Front Bed Pedestal (plenty of surrounding room for multi-layer bed defenses!)
        int bedFootF = halfL - 4;
        int bedHeadF = halfL - 3;
        BlockPos bedFootPos = localPos(islandCenter, forward, right, 0, 1, bedFootF);
        BlockPos bedHeadPos = localPos(islandCenter, forward, right, 0, 1, bedHeadF);
        level.setBlock(bedFootPos.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(bedHeadPos.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, -1, 0, bedFootF), team.getWoolBlock().defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, 1, 0, bedFootF), team.getWoolBlock().defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, -1, 0, bedHeadF), team.getWoolBlock().defaultBlockState(), FAST_PLACE_FLAGS);
        level.setBlock(localPos(islandCenter, forward, right, 1, 0, bedHeadF), team.getWoolBlock().defaultBlockState(), FAST_PLACE_FLAGS);
        placeBed(level, bedFootPos, bedHeadPos, forward, team.getBedBlock());

        // Front stone corner mini-towers for clean geometric silhouette
        int cornerR = halfW - 2;
        int cornerF = halfL - 1;
        for (int side : new int[]{-cornerR, cornerR}) {
            level.setBlock(localPos(islandCenter, forward, right, side, 1, cornerF), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FAST_PLACE_FLAGS);
            level.setBlock(localPos(islandCenter, forward, right, side, 2, cornerF), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), FAST_PLACE_FLAGS);
        }

        // Compute exact entity positions & yaw angles
        int spawnF = -halfL + 5;
        BlockPos spawnBlock = localPos(islandCenter, forward, right, 0, 1, spawnF);
        Vec3 spawnPos = new Vec3(spawnBlock.getX() + 0.5, spawnBlock.getY(), spawnBlock.getZ() + 0.5);
        float spawnYaw = directionToYaw(forward);

        Vec3 forgePos = new Vec3(forgeBlock.getX() + 0.5, forgeBlock.getY() + 1.15, forgeBlock.getZ() + 0.5);

        int villagerR = halfW - 2;
        BlockPos itemShopBlock = localPos(islandCenter, forward, right, -villagerR, 1, shopF);
        Vec3 itemShopPos = new Vec3(itemShopBlock.getX() + 0.5, itemShopBlock.getY(), itemShopBlock.getZ() + 0.5);
        float itemShopYaw = directionToYaw(right);

        BlockPos upgradeShopBlock = localPos(islandCenter, forward, right, villagerR, 1, shopF);
        Vec3 upgradeShopPos = new Vec3(upgradeShopBlock.getX() + 0.5, upgradeShopBlock.getY(), upgradeShopBlock.getZ() + 0.5);
        float upgradeShopYaw = directionToYaw(right.getOpposite());

        return new BedWarsArena.TeamBase(
                team,
                islandCenter,
                spawnPos,
                spawnYaw,
                forgePos,
                bedFootPos,
                bedHeadPos,
                forward,
                itemShopPos,
                itemShopYaw,
                upgradeShopPos,
                upgradeShopYaw
        );
    }

    private static void buildShopAlcove(
            ServerLevel level,
            BlockPos islandCenter,
            Direction forward,
            Direction right,
            int sideR,
            int centerF,
            Block accentBlock
    ) {
        int outerR = sideR > 0 ? sideR + 1 : sideR - 1;
        for (int df = -1; df <= 1; df++) {
            for (int dy = 1; dy <= 3; dy++) {
                Block block = (dy == 3 && df == 0) ? accentBlock : Blocks.STONE_BRICKS;
                level.setBlock(
                        localPos(islandCenter, forward, right, outerR, dy, centerF + df),
                        block.defaultBlockState(),
                        FAST_PLACE_FLAGS
                );
            }
            level.setBlock(
                    localPos(islandCenter, forward, right, sideR, 3, centerF + df),
                    Blocks.SMOOTH_STONE_SLAB.defaultBlockState(),
                    FAST_PLACE_FLAGS
            );
        }
        level.setBlock(
                localPos(islandCenter, forward, right, sideR, 0, centerF),
                Blocks.CHISELED_STONE_BRICKS.defaultBlockState(),
                FAST_PLACE_FLAGS
        );
    }

    private static void placeBed(
            ServerLevel level,
            BlockPos footPos,
            BlockPos headPos,
            Direction facing,
            Block bedBlock
    ) {
        BlockState footState = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, facing)
                .setValue(BedBlock.PART, BedPart.FOOT)
                .setValue(BedBlock.OCCUPIED, false);
        BlockState headState = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, facing)
                .setValue(BedBlock.PART, BedPart.HEAD)
                .setValue(BedBlock.OCCUPIED, false);
        level.setBlock(footPos, footState, FAST_PLACE_FLAGS);
        level.setBlock(headPos, headState, FAST_PLACE_FLAGS);
    }

    private static BlockPos localPos(BlockPos origin, Direction forward, Direction right, int r, int y, int f) {
        return origin.offset(
                forward.getStepX() * f + right.getStepX() * r,
                y,
                forward.getStepZ() * f + right.getStepZ() * r
        );
    }

    private static float directionToYaw(Direction dir) {
        return switch (dir) {
            case SOUTH -> 0.0f;
            case WEST -> 90.0f;
            case NORTH -> 180.0f;
            case EAST -> -90.0f;
            default -> 0.0f;
        };
    }
}
