package io.github.landrcy.finlandia.skywars;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Procedural builder &amp; fast resetter for Finlandia's custom 8-player <b>SkyWars</b>
 * floating archipelago inside {@code finlandia:skywars}:
 * <ul>
 *   <li><b>8 Starter Floating Sky Islands</b> arranged in a radius-36 ring around mid, each with
 *       <b>exactly 3 Starter Chests</b> (24 total starter chests!), a cozy oak tree, rocky underside,
 *       and color-matched drop cage above spawn.</li>
 *   <li><b>1 Grand Main (Mid) Sky Citadel</b> at (0, 94, 0) with <b>8 Main Chests</b> (4 inner pedestal
 *       chests + 4 outer battlement chests), enchanting table, anvil, and glowing crystal spire.</li>
 *   <li><b>Elevated Glass Sky Viewing Lobby</b> at Y=148 overlooking the entire archipelago.</li>
 * </ul>
 */
public final class SkyWarsArenaBuilder {

    public static final int MAX_PLAYERS = 8;
    public static final int CHESTS_PER_STARTER_ISLAND = 3;
    public static final int MAIN_ISLAND_CHEST_COUNT = 8;

    public static final int STARTER_ISLAND_DIST = 36;
    public static final int STARTER_ISLAND_RADIUS = 6;
    public static final int STARTER_ISLAND_Y = 96;
    public static final int CAGE_FLOOR_Y = STARTER_ISLAND_Y + 6;

    public static final int MAIN_ISLAND_RADIUS = 15;
    public static final int MAIN_ISLAND_Y = 94;

    public static final int VOID_Y = 52;
    public static final int BUILD_MIN_Y = 58;
    public static final int BUILD_MAX_Y = 164;
    public static final int ARENA_HORIZONTAL_LIMIT = 86;

    public static final int LOBBY_Y = 148;
    public static final int LOBBY_HALF_SIZE = 7;

    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, LOBBY_Y + 1.0, 0.5);

    /** Maximally spaced assignment order: 2 players spawn opposite, 4 at cardinals, up to 8 around the ring. */
    public static final int[] SPAWN_ASSIGNMENT_ORDER = {0, 4, 2, 6, 1, 5, 3, 7};

    public static final DyeColor[] ISLAND_COLORS = {
            DyeColor.RED,
            DyeColor.ORANGE,
            DyeColor.YELLOW,
            DyeColor.LIME,
            DyeColor.CYAN,
            DyeColor.BLUE,
            DyeColor.PURPLE,
            DyeColor.MAGENTA
    };

    /** Radius-36 octagon centers around (0, 0). */
    public static final int[][] STARTER_ISLAND_COORDS = {
            { 36,   0}, // 0 - East
            { 25,  25}, // 1 - South-East
            {  0,  36}, // 2 - South
            {-25,  25}, // 3 - South-West
            {-36,   0}, // 4 - West
            {-25, -25}, // 5 - North-West
            {  0, -36}, // 6 - North
            { 25, -25}  // 7 - North-East
    };

    public record ChestAnchor(BlockPos pos, Direction facing, boolean isMainChest, int islandIndex) {}

    private static final List<ChestAnchor> ALL_CHEST_ANCHORS = computeAllChestAnchors();

    private SkyWarsArenaBuilder() {}

    private static List<ChestAnchor> computeAllChestAnchors() {
        List<ChestAnchor> anchors = new ArrayList<>();

        // 1. Starter island chests: EXACTLY 3 per starter island (24 total)
        for (int i = 0; i < MAX_PLAYERS; i++) {
            int ix = STARTER_ISLAND_COORDS[i][0];
            int iz = STARTER_ISLAND_COORDS[i][1];
            Direction towardMid = facingTowardOrigin(ix, iz);
            Direction perp = towardMid.getClockWise();

            // Chest 1: Top deck left of center
            BlockPos c1 = new BlockPos(ix + perp.getStepX() * 3, STARTER_ISLAND_Y + 1, iz + perp.getStepZ() * 3);
            anchors.add(new ChestAnchor(c1, perp.getOpposite(), false, i));

            // Chest 2: Top deck right of center
            BlockPos c2 = new BlockPos(ix - perp.getStepX() * 3, STARTER_ISLAND_Y + 1, iz - perp.getStepZ() * 3);
            anchors.add(new ChestAnchor(c2, perp, false, i));

            // Chest 3: Back deck / tree cove facing mid
            BlockPos c3 = new BlockPos(ix - towardMid.getStepX() * 3, STARTER_ISLAND_Y + 1, iz - towardMid.getStepZ() * 3);
            anchors.add(new ChestAnchor(c3, towardMid, false, i));
        }

        // 2. Main (Mid) island chests: 8 total (4 inner pedestal chests + 4 outer battlement chests)
        int[][] innerOffsets = {{4, 0}, {-4, 0}, {0, 4}, {0, -4}};
        Direction[] innerFacings = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
        for (int i = 0; i < innerOffsets.length; i++) {
            anchors.add(new ChestAnchor(
                    new BlockPos(innerOffsets[i][0], MAIN_ISLAND_Y + 2, innerOffsets[i][1]),
                    innerFacings[i], true, -1));
        }

        int[][] outerOffsets = {{8, 8}, {-8, 8}, {-8, -8}, {8, -8}};
        Direction[] outerFacings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < outerOffsets.length; i++) {
            anchors.add(new ChestAnchor(
                    new BlockPos(outerOffsets[i][0], MAIN_ISLAND_Y + 1, outerOffsets[i][1]),
                    outerFacings[i], true, -1));
        }

        return Collections.unmodifiableList(anchors);
    }

    private static Direction facingTowardOrigin(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.WEST : Direction.EAST;
        }
        return z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    public static List<ChestAnchor> getAllChestAnchors() {
        return ALL_CHEST_ANCHORS;
    }

    public static List<ChestAnchor> getStarterChestAnchors() {
        return ALL_CHEST_ANCHORS.stream().filter(a -> !a.isMainChest()).toList();
    }

    public static List<ChestAnchor> getMainChestAnchors() {
        return ALL_CHEST_ANCHORS.stream().filter(ChestAnchor::isMainChest).toList();
    }

    public static Vec3 getStarterSpawnPos(int islandIndex) {
        int idx = Math.floorMod(islandIndex, MAX_PLAYERS);
        return new Vec3(STARTER_ISLAND_COORDS[idx][0] + 0.5, CAGE_FLOOR_Y + 1.0, STARTER_ISLAND_COORDS[idx][1] + 0.5);
    }

    public static float getStarterSpawnYaw(int islandIndex) {
        int idx = Math.floorMod(islandIndex, MAX_PLAYERS);
        double dx = -STARTER_ISLAND_COORDS[idx][0];
        double dz = -STARTER_ISLAND_COORDS[idx][1];
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    public static DyeColor getIslandColor(int islandIndex) {
        return ISLAND_COLORS[Math.floorMod(islandIndex, MAX_PLAYERS)];
    }

    public static boolean isWithinBuildBounds(BlockPos pos) {
        return Math.abs(pos.getX()) <= ARENA_HORIZONTAL_LIMIT
                && Math.abs(pos.getZ()) <= ARENA_HORIZONTAL_LIMIT
                && pos.getY() >= BUILD_MIN_Y
                && pos.getY() <= BUILD_MAX_Y;
    }

    /**
     * Force-loads and pre-warms the full 7x7 chunk grid covering all 8 starter islands,
     * the grand Main island, and the Sky Lobby so warping never stalls on "Loading terrain...".
     */
    public static void ensureArenaAndLobbyBuilt(ServerLevel level) {
        if (level == null) {
            return;
        }
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        buildAllIslandsAndChests(level);
        buildWaitingLobby(level);
    }

    public static void buildAllIslandsAndChests(ServerLevel level) {
        buildMainIsland(level);
        for (int i = 0; i < MAX_PLAYERS; i++) {
            buildStarterIsland(level, i);
        }
        placeAllChestBlocks(level);
    }

    public static void placeAllChestBlocks(ServerLevel level) {
        for (ChestAnchor anchor : ALL_CHEST_ANCHORS) {
            BlockState chestState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, anchor.facing());
            level.setBlock(anchor.pos(), chestState, Block.UPDATE_ALL);
            // Clear 2 blocks of headroom above every chest so it always opens smoothly!
            level.setBlock(anchor.pos().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(anchor.pos().above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Ensures a single chest anchor has a valid {@link Blocks#CHEST} block and clear headroom above it
     * (without replacing the block unnecessarily if the chest is already intact).
     */
    public static void ensureChestPlaced(ServerLevel level, ChestAnchor anchor) {
        if (!level.getBlockState(anchor.pos()).is(Blocks.CHEST)) {
            BlockState chestState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, anchor.facing());
            level.setBlock(anchor.pos(), chestState, Block.UPDATE_ALL);
        }
        level.setBlock(anchor.pos().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(anchor.pos().above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void buildStarterIsland(ServerLevel level, int index) {
        int ix = STARTER_ISLAND_COORDS[index][0];
        int iz = STARTER_ISLAND_COORDS[index][1];
        DyeColor color = ISLAND_COLORS[index];
        BlockState accentGlass = Blocks.STAINED_GLASS.pick(color).defaultBlockState();
        BlockState woolAccent = Blocks.WOOL.pick(color).defaultBlockState();

        // Tapered rocky floating sky island (Y = 86..96)
        for (int dy = -9; dy <= 0; dy++) {
            double layerRatio = (dy + 9.0) / 9.0; // 0 at bottom tip -> 1 at top surface
            double r = Math.max(0.8, STARTER_ISLAND_RADIUS * Math.pow(layerRatio, 0.58));
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > r + 0.15) {
                        continue;
                    }
                    BlockPos p = new BlockPos(ix + dx, STARTER_ISLAND_Y + dy, iz + dz);
                    BlockState bs;
                    if (dy == 0) {
                        if (dist <= 1.6) {
                            bs = Blocks.SMOOTH_STONE.defaultBlockState();
                        } else if (dist >= r - 0.85) {
                            bs = ((dx + dz) & 1) == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : woolAccent;
                        } else {
                            bs = Blocks.GRASS_BLOCK.defaultBlockState();
                        }
                    } else if (dy == -1) {
                        bs = Blocks.DIRT.defaultBlockState();
                    } else if (dy >= -4) {
                        bs = ((dx + dy + dz) & 3) == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    } else if (dy == -9) {
                        bs = accentGlass;
                    } else {
                        bs = Blocks.DEEPSLATE.defaultBlockState();
                    }
                    level.setBlock(p, bs, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Cute persistent miniature oak tree on the outer edge (clear of the 3 chests!)
        Direction towardMid = facingTowardOrigin(ix, iz);
        Direction perp = towardMid.getClockWise();
        int tx = ix - towardMid.getStepX() * 4 + perp.getStepX() * 2;
        int tz = iz - towardMid.getStepZ() * 4 + perp.getStepZ() * 2;
        for (int y = 1; y <= 4; y++) {
            level.setBlock(new BlockPos(tx, STARTER_ISLAND_Y + y, tz), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState persistentLeaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int lx = -1; lx <= 1; lx++) {
            for (int lz = -1; lz <= 1; lz++) {
                for (int ly = 3; ly <= 5; ly++) {
                    if (ly == 5 && (Math.abs(lx) + Math.abs(lz) > 1)) {
                        continue;
                    }
                    BlockPos lp = new BlockPos(tx + lx, STARTER_ISLAND_Y + ly, tz + lz);
                    if (level.getBlockState(lp).isAir()) {
                        level.setBlock(lp, persistentLeaves, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // Sea lantern centerpiece flush in center deck
        level.setBlock(new BlockPos(ix, STARTER_ISLAND_Y, iz), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void buildMainIsland(ServerLevel level) {
        // Grand floating stone-brick & quartz citadel at (0, MAIN_ISLAND_Y, 0), radius 15
        for (int dy = -13; dy <= 0; dy++) {
            double layerRatio = (dy + 13.0) / 13.0;
            double r = Math.max(1.2, MAIN_ISLAND_RADIUS * Math.pow(layerRatio, 0.52));
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > r + 0.15) {
                        continue;
                    }
                    BlockPos p = new BlockPos(dx, MAIN_ISLAND_Y + dy, dz);
                    BlockState bs;
                    if (dy == 0) {
                        if (dist <= 6.2) {
                            bs = ((dx + dz) & 1) == 0
                                    ? Blocks.SMOOTH_QUARTZ.defaultBlockState()
                                    : Blocks.POLISHED_ANDESITE.defaultBlockState();
                        } else if (dist >= r - 1.1) {
                            bs = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        } else if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                            bs = Blocks.QUARTZ_BRICKS.defaultBlockState();
                        } else {
                            bs = Blocks.STONE_BRICKS.defaultBlockState();
                        }
                    } else if (dy >= -3) {
                        bs = Blocks.STONE.defaultBlockState();
                    } else if (dy == -13) {
                        bs = Blocks.SEA_LANTERN.defaultBlockState();
                    } else {
                        bs = Blocks.DEEPSLATE.defaultBlockState();
                    }
                    level.setBlock(p, bs, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Raised inner diamond/gold pedestal (radius 5 at MAIN_ISLAND_Y + 1)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= 5.2) {
                    BlockState bs = dist <= 1.6
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : (dist >= 4.3 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    level.setBlock(new BlockPos(dx, MAIN_ISLAND_Y + 1, dz), bs, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Central crystal spire (Y+2..Y+9) + Enchanting Table & Anvil!
        for (int dy = 2; dy <= 7; dy++) {
            BlockState col = (dy % 2 == 0) ? Blocks.QUARTZ_PILLAR.defaultBlockState() : Blocks.SEA_LANTERN.defaultBlockState();
            level.setBlock(new BlockPos(0, MAIN_ISLAND_Y + dy, 0), col, Block.UPDATE_CLIENTS);
        }
        level.setBlock(new BlockPos(0, MAIN_ISLAND_Y + 8, 0), Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(0, MAIN_ISLAND_Y + 9, 0), Blocks.END_ROD.defaultBlockState(), Block.UPDATE_CLIENTS);

        // Helpful SkyWars mid crafting utilities
        level.setBlock(new BlockPos(2, MAIN_ISLAND_Y + 2, 2), Blocks.ENCHANTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(-2, MAIN_ISLAND_Y + 2, -2), Blocks.ANVIL.defaultBlockState(), Block.UPDATE_CLIENTS);

        // 4 corner stone battlements framing the outer mid chests
        int[][] pillars = {{11, 11}, {-11, 11}, {-11, -11}, {11, -11}};
        for (int[] c : pillars) {
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(new BlockPos(c[0], MAIN_ISLAND_Y + dy, c[1]),
                        dy == 4 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void buildStartCage(ServerLevel level, int islandIndex) {
        int idx = Math.floorMod(islandIndex, MAX_PLAYERS);
        int ix = STARTER_ISLAND_COORDS[idx][0];
        int iz = STARTER_ISLAND_COORDS[idx][1];
        BlockState glass = Blocks.STAINED_GLASS.pick(ISLAND_COLORS[idx]).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos bp = new BlockPos(ix + dx, CAGE_FLOOR_Y + dy, iz + dz);
                    boolean isFloor = dy == 0;
                    boolean isWall = dy >= 1 && dy <= 2 && (Math.abs(dx) == 1 || Math.abs(dz) == 1);
                    boolean isRoof = dy == 3 && dx == 0 && dz == 0;
                    if (isFloor || isWall || isRoof) {
                        level.setBlock(bp, glass, Block.UPDATE_CLIENTS);
                    } else if (dx == 0 && dz == 0 && dy >= 1 && dy <= 2) {
                        level.setBlock(bp, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void removeStartCage(ServerLevel level, int islandIndex) {
        int idx = Math.floorMod(islandIndex, MAX_PLAYERS);
        int ix = STARTER_ISLAND_COORDS[idx][0];
        int iz = STARTER_ISLAND_COORDS[idx][1];
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlock(new BlockPos(ix + dx, CAGE_FLOOR_Y + dy, iz + dz), air, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static void buildWaitingLobby(ServerLevel level) {
        int r = LOBBY_HALF_SIZE;
        BlockState floorGlass = Blocks.STAINED_GLASS.lightBlue().defaultBlockState();
        BlockState trim = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState wallGlass = Blocks.STAINED_GLASS_PANE.white().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                boolean border = Math.abs(x) == r || Math.abs(z) == r;
                boolean corner = Math.abs(x) == r && Math.abs(z) == r;
                BlockState floor = corner ? lantern : (border ? trim : floorGlass);
                level.setBlock(new BlockPos(x, LOBBY_Y, z), floor, Block.UPDATE_CLIENTS);

                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos bp = new BlockPos(x, LOBBY_Y + dy, z);
                    if (border && dy <= 3) {
                        level.setBlock(bp, corner ? trim : wallGlass, Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(bp, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        level.setBlock(new BlockPos(0, LOBBY_Y, 0), Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    public static void clearWaitingLobby(ServerLevel level) {
        int r = LOBBY_HALF_SIZE;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(new BlockPos(x, LOBBY_Y + dy, z), air, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * Fast full arena reset: wipes all blocks in the play volume (Y=54..143), discards all
     * non-player entities (items, holograms, arrows, TNT), and rebuilds all 8 starter islands,
     * the Main island, all 32 chests, and the Sky Lobby cleanly.
     */
    public static void resetArena(ServerLevel level) {
        if (level == null) {
            return;
        }
        AABB box = new AABB(-ARENA_HORIZONTAL_LIMIT - 8, VOID_Y - 10, -ARENA_HORIZONTAL_LIMIT - 8,
                ARENA_HORIZONTAL_LIMIT + 8, LOBBY_Y + 12, ARENA_HORIZONTAL_LIMIT + 8);
        for (Entity e : level.getEntities((Entity) null, box, ent -> !(ent instanceof Player))) {
            e.discard();
        }

        int minChunk = (-ARENA_HORIZONTAL_LIMIT - 4) >> 4;
        int maxChunk = (ARENA_HORIZONTAL_LIMIT + 4) >> 4;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int cx = minChunk; cx <= maxChunk; cx++) {
            for (int cz = minChunk; cz <= maxChunk; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec == null || sec.hasOnlyAir()) {
                        continue;
                    }
                    int secBaseY = chunkMinY + (si << 4);
                    if (secBaseY + 15 < VOID_Y - 2 || secBaseY > LOBBY_Y - 2) {
                        continue;
                    }
                    int lyStart = Math.max(0, (VOID_Y - 2) - secBaseY);
                    int lyEnd = Math.min(15, (LOBBY_Y - 2) - secBaseY);
                    for (int ly = lyStart; ly <= lyEnd; ly++) {
                        int wy = secBaseY + ly;
                        for (int lx = 0; lx < 16; lx++) {
                            for (int lz = 0; lz < 16; lz++) {
                                if (!sec.getBlockState(lx, ly, lz).isAir()) {
                                    cursor.set(baseX + lx, wy, baseZ + lz);
                                    level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                                }
                            }
                        }
                    }
                }
            }
        }

        buildAllIslandsAndChests(level);
        buildWaitingLobby(level);
    }
}
