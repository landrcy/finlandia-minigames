package io.github.landrcy.finlandia.pillars;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

/**
 * Procedural builder &amp; fast resetter for Finlandia's custom 8-pillar void arena in
 * {@code finlandia:pillars_of_fortune}.
 *
 * <p>Builds 8 tall indestructible Bedrock pillars (Y=55..95) arranged in a clean radius-14
 * octagon over the void, plus an elevated glass-floor Sky Viewing Lobby at Y=145 so waiting
 * players can look straight down onto the pillars below.</p>
 */
public final class PillarsArenaBuilder {

    public static final int MAX_PLAYERS = 8;

    public static final int PILLAR_BOTTOM_Y = 55;
    public static final int PILLAR_TOP_Y = 95;
    public static final int VOID_Y = 48;
    public static final int BUILD_MIN_Y = 52;
    public static final int BUILD_MAX_Y = 162;
    public static final int ARENA_HORIZONTAL_LIMIT = 78;

    public static final int LOBBY_Y = 145;
    public static final int LOBBY_HALF_SIZE = 7;

    /** Regular radius-14 octagon around (0, 0): ~10.8 blocks between neighboring pillars. */
    public static final int[][] PILLAR_COORDS = {
            { 14,   0}, // 0 - East (Red)
            { 10,  10}, // 1 - South-East (Orange)
            {  0,  14}, // 2 - South (Yellow)
            {-10,  10}, // 3 - South-West (Lime)
            {-14,   0}, // 4 - West (Cyan)
            {-10, -10}, // 5 - North-West (Blue)
            {  0, -14}, // 6 - North (Purple)
            { 10, -10}  // 7 - North-East (Magenta)
    };

    /** Maximally spaced assignment order so 2 players spawn opposite each other, 4 at cardinal points, etc. */
    public static final int[] SPAWN_ASSIGNMENT_ORDER = {0, 4, 2, 6, 1, 5, 3, 7};

    public static final DyeColor[] PILLAR_COLORS = {
            DyeColor.RED,
            DyeColor.ORANGE,
            DyeColor.YELLOW,
            DyeColor.LIME,
            DyeColor.CYAN,
            DyeColor.BLUE,
            DyeColor.PURPLE,
            DyeColor.MAGENTA
    };

    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, LOBBY_Y + 1.0, 0.5);

    private PillarsArenaBuilder() {}

    public static Vec3 getPillarSpawnPos(int pillarIndex) {
        int idx = Math.floorMod(pillarIndex, MAX_PLAYERS);
        return new Vec3(PILLAR_COORDS[idx][0] + 0.5, PILLAR_TOP_Y + 1.0, PILLAR_COORDS[idx][1] + 0.5);
    }

    public static float getPillarSpawnYaw(int pillarIndex) {
        int idx = Math.floorMod(pillarIndex, MAX_PLAYERS);
        double dx = -PILLAR_COORDS[idx][0];
        double dz = -PILLAR_COORDS[idx][1];
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    public static DyeColor getPillarColor(int pillarIndex) {
        return PILLAR_COLORS[Math.floorMod(pillarIndex, MAX_PLAYERS)];
    }

    public static boolean isProtectedPillarBlock(BlockPos pos) {
        int y = pos.getY();
        if (y < PILLAR_BOTTOM_Y - 1 || y > PILLAR_TOP_Y) {
            return false;
        }
        int x = pos.getX();
        int z = pos.getZ();
        for (int[] c : PILLAR_COORDS) {
            if (c[0] == x && c[1] == z) {
                return true;
            }
        }
        return false;
    }

    public static boolean isWithinBuildBounds(BlockPos pos) {
        return Math.abs(pos.getX()) <= ARENA_HORIZONTAL_LIMIT
                && Math.abs(pos.getZ()) <= ARENA_HORIZONTAL_LIMIT
                && pos.getY() >= BUILD_MIN_Y
                && pos.getY() <= BUILD_MAX_Y;
    }

    /**
     * Force-loads and pre-warms the 3x3 chunk area covering the entire octagon &amp; Sky Lobby,
     * and constructs all 8 bedrock pillars and the viewing lobby.
     */
    public static void ensureLobbyAndPillarsBuilt(ServerLevel level) {
        if (level == null) {
            return;
        }
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        buildPillars(level);
        buildWaitingLobby(level);
    }

    public static void buildPillars(ServerLevel level) {
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        for (int i = 0; i < MAX_PLAYERS; i++) {
            int px = PILLAR_COORDS[i][0];
            int pz = PILLAR_COORDS[i][1];
            // Dramatic colored glass tip at very bottom + 41-block tall solid Bedrock column (Y=55..95)
            level.setBlock(new BlockPos(px, PILLAR_BOTTOM_Y - 1, pz),
                    Blocks.STAINED_GLASS.pick(PILLAR_COLORS[i]).defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int y = PILLAR_BOTTOM_Y; y <= PILLAR_TOP_Y; y++) {
                level.setBlock(new BlockPos(px, y, pz), bedrock, Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void buildStartCage(ServerLevel level, int pillarIndex) {
        int idx = Math.floorMod(pillarIndex, MAX_PLAYERS);
        int px = PILLAR_COORDS[idx][0];
        int pz = PILLAR_COORDS[idx][1];
        BlockState glass = Blocks.STAINED_GLASS.pick(PILLAR_COLORS[idx]).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos bp = new BlockPos(px + dx, PILLAR_TOP_Y + dy, pz + dz);
                    boolean isWall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    boolean isRoof = dy == 3 && dx == 0 && dz == 0;
                    if ((isWall && dy <= 2) || isRoof) {
                        level.setBlock(bp, glass, Block.UPDATE_CLIENTS);
                    } else if (dx == 0 && dz == 0 && dy <= 2) {
                        level.setBlock(bp, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void clearStartCage(ServerLevel level, int pillarIndex) {
        int idx = Math.floorMod(pillarIndex, MAX_PLAYERS);
        int px = PILLAR_COORDS[idx][0];
        int pz = PILLAR_COORDS[idx][1];
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlock(new BlockPos(px + dx, PILLAR_TOP_Y + dy, pz + dz), air, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static void buildWaitingLobby(ServerLevel level) {
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState purpleGlass = Blocks.STAINED_GLASS.purple().defaultBlockState();
        BlockState lightGlass = Blocks.TINTED_GLASS.defaultBlockState();
        BlockState clearGlass = Blocks.GLASS.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState rail = Blocks.STAINED_GLASS_PANE.magenta().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -LOBBY_HALF_SIZE; dx <= LOBBY_HALF_SIZE; dx++) {
            for (int dz = -LOBBY_HALF_SIZE; dz <= LOBBY_HALF_SIZE; dz++) {
                boolean border = Math.abs(dx) == LOBBY_HALF_SIZE || Math.abs(dz) == LOBBY_HALF_SIZE;
                boolean innerRing = Math.abs(dx) == LOBBY_HALF_SIZE - 1 || Math.abs(dz) == LOBBY_HALF_SIZE - 1;
                boolean corner = Math.abs(dx) == LOBBY_HALF_SIZE && Math.abs(dz) == LOBBY_HALF_SIZE;

                BlockState floor;
                if (corner) {
                    floor = seaLantern;
                } else if (border) {
                    floor = quartz;
                } else if (innerRing) {
                    floor = ((dx + dz) & 1) == 0 ? purpleGlass : lightGlass;
                } else {
                    floor = clearGlass;
                }
                level.setBlock(new BlockPos(dx, LOBBY_Y, dz), floor, Block.UPDATE_CLIENTS);

                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos pos = new BlockPos(dx, LOBBY_Y + dy, dz);
                    if (corner && dy <= 3) {
                        level.setBlock(pos, dy == 3 ? seaLantern : quartz, Block.UPDATE_CLIENTS);
                    } else if (border && dy == 1) {
                        level.setBlock(pos, rail, Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void clearWaitingLobby(ServerLevel level) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -LOBBY_HALF_SIZE - 1; dx <= LOBBY_HALF_SIZE + 1; dx++) {
            for (int dz = -LOBBY_HALF_SIZE - 1; dz <= LOBBY_HALF_SIZE + 1; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos pos = new BlockPos(dx, LOBBY_Y + dy, dz);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /**
     * Sweeps all player builds, bridge-egg wool, flowing liquids, spawned mobs, projectiles, and
     * dropped items from the Pillars arena, then restores all 8 Bedrock pillars and Sky Lobby.
     */
    public static void resetArena(ServerLevel level, Collection<BlockPos> trackedBlocks) {
        if (level == null) {
            return;
        }
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Clear all explicitly tracked blocks first
        for (BlockPos bp : trackedBlocks) {
            if (!isProtectedPillarBlock(bp) && !level.getBlockState(bp).isAir()) {
                level.setBlock(bp, air, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Ultra-fast chunk-section sweep (catches flowing water/lava, falling sand, fire, snow, pistons, etc.)
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int r = ARENA_HORIZONTAL_LIMIT + 4;
        int minY = VOID_Y - 4;
        int maxY = BUILD_MAX_Y + 2;
        int minChunk = (-r) >> 4;
        int maxChunk = r >> 4;
        for (int cx = minChunk; cx <= maxChunk; cx++) {
            for (int cz = minChunk; cz <= maxChunk; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection section = sections[si];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }
                    int secBaseY = chunkMinY + (si << 4);
                    if (secBaseY + 15 < minY || secBaseY > maxY) {
                        continue;
                    }
                    int lyStart = Math.max(0, minY - secBaseY);
                    int lyEnd = Math.min(15, maxY - secBaseY);
                    for (int ly = lyStart; ly <= lyEnd; ly++) {
                        int wy = secBaseY + ly;
                        for (int lx = 0; lx < 16; lx++) {
                            int wx = baseX + lx;
                            if (Math.abs(wx) > r) continue;
                            for (int lz = 0; lz < 16; lz++) {
                                int wz = baseZ + lz;
                                if (Math.abs(wz) > r) continue;
                                cursor.set(wx, wy, wz);
                                if (isProtectedPillarBlock(cursor)) continue;
                                if (!section.getBlockState(lx, ly, lz).isAir()) {
                                    level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Discard all non-player entities (mobs from spawn eggs, dropped items, arrows, TNT, boats, etc.)
        AABB sweepBox = new AABB(-r - 12, VOID_Y - 20, -r - 12, r + 12, LOBBY_Y + 30, r + 12);
        for (Entity e : level.getEntities((Entity) null, sweepBox, ent -> !(ent instanceof Player))) {
            e.discard();
        }

        // 4. Restore pristine 8 bedrock pillars & viewing lobby
        buildPillars(level);
        buildWaitingLobby(level);
    }
}
