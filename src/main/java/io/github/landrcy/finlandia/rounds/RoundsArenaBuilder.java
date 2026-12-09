package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Procedural arena builder for <b>ROUNDS</b> in {@code finlandia:rounds}.
 * <p>
 * Ships with a clean, symmetrical <b>Stone Courtyard</b> 1v1 arena (plus an elevated glass
 * Lobby &amp; Spectator observation deck overhead), structured behind {@link BuiltArena} so
 * custom user-provided maps can plug straight in later.
 */
public final class RoundsArenaBuilder {

    public static final BlockPos ARENA_ORIGIN = new BlockPos(0, 100, 0);
    public static final int HALF_X = 15; // 31 blocks wide (X: -15..+15)
    public static final int HALF_Z = 11; // 23 blocks deep (Z: -11..+11)
    public static final int WALL_HEIGHT = 5;
    public static final int CEILING_OFFSET_Y = 13;
    public static final int LOBBY_OFFSET_Y = 14;

    public record BuiltArena(
            String mapName,
            BlockPos origin,
            Vec3 spawnA,
            float yawA,
            Vec3 spawnB,
            float yawB,
            Vec3 lobbySpawn,
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ
    ) {
        public AABB arenaBounds() {
            return new AABB(minX - 2, minY - 4, minZ - 2, maxX + 3, maxY + 10, maxZ + 3);
        }

        public boolean isInsideArenaFloor(Vec3 pos) {
            return pos.x >= minX && pos.x <= maxX + 1
                    && pos.z >= minZ && pos.z <= maxZ + 1
                    && pos.y >= minY && pos.y <= origin.getY() + CEILING_OFFSET_Y;
        }
    }

    private RoundsArenaBuilder() {}

    public static BuiltArena buildStoneCourtyard(ServerLevel level) {
        int ox = ARENA_ORIGIN.getX();
        int oy = ARENA_ORIGIN.getY();
        int oz = ARENA_ORIGIN.getZ();

        int minX = ox - HALF_X;
        int maxX = ox + HALF_X;
        int minZ = oz - HALF_Z;
        int maxZ = oz + HALF_Z;

        // Force-load all arena chunks first
        for (int cx = (minX - 4) >> 4; cx <= (maxX + 4) >> 4; cx++) {
            for (int cz = (minZ - 4) >> 4; cz <= (maxZ + 4) >> 4; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState crackedBricks = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState chiseledBricks = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState polishedAndesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState smoothSlab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState nothingBorder = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        BlockState glassFloor = Blocks.STAINED_GLASS.white().defaultBlockState();
        BlockState glassWall = Blocks.STAINED_GLASS_PANE.lightGray().defaultBlockState();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 1. Clear entire arena + lobby volume cleanly
        for (int x = minX - 2; x <= maxX + 2; x++) {
            for (int z = minZ - 2; z <= maxZ + 2; z++) {
                for (int y = oy - 2; y <= oy + LOBBY_OFFSET_Y + 6; y++) {
                    level.setBlock(cursor.set(x, y, z), air, 2);
                }
            }
        }

        // 2. Foundation + patterned Stone Courtyard floor
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) {
                int dx = x - ox;
                int dz = z - oz;
                boolean isBorder = (x == minX - 1 || x == maxX + 1 || z == minZ - 1 || z == maxZ + 1);

                // Solid sub-floor at oy - 1
                level.setBlock(cursor.set(x, oy - 1, z), cobble, 2);

                // Surface at oy
                BlockState floorState;
                if (isBorder) {
                    floorState = stoneBricks;
                } else if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    floorState = (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? chiseledBricks : polishedAndesite;
                } else if (dx == 0 || dz == 0) {
                    floorState = smoothStone;
                } else if ((Math.abs(dx) == 12 && Math.abs(dz) <= 1)) {
                    // Duelist spawn pad markers
                    floorState = (dx < 0) ? Blocks.CONCRETE.red().defaultBlockState() : Blocks.CONCRETE.blue().defaultBlockState();
                } else if (((x + z) & 1) == 0) {
                    floorState = stone;
                } else {
                    floorState = ((x * 7 + z * 13) % 9 == 0) ? stoneBricks : polishedAndesite;
                }
                level.setBlock(cursor.set(x, oy, z), floorState, 2);
            }
        }

        // Embedded floor lighting in the courtyard corners & center ring
        int[][] floorLights = {
                {0, 0}, {-8, 0}, {8, 0}, {0, -6}, {0, 6},
                {-11, -7}, {11, -7}, {-11, 7}, {11, 7}
        };
        for (int[] pt : floorLights) {
            level.setBlock(cursor.set(ox + pt[0], oy, oz + pt[1]), seaLantern, 2);
        }

        // 3. Perimeter Stone Brick Walls (5 blocks tall) + Invisible NothingBlock containment to ceiling
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) {
                boolean isWall = (x == minX - 1 || x == maxX + 1 || z == minZ - 1 || z == maxZ + 1);
                if (!isWall) continue;

                boolean isCorner = (x == minX - 1 || x == maxX + 1) && (z == minZ - 1 || z == maxZ + 1);
                boolean isAccent = ((x - ox) % 6 == 0) || ((z - oz) % 6 == 0);

                for (int dy = 1; dy <= WALL_HEIGHT; dy++) {
                    BlockState wallState;
                    if (isCorner || (dy == WALL_HEIGHT)) {
                        wallState = chiseledBricks;
                    } else if (isAccent && dy == 3) {
                        wallState = seaLantern;
                    } else if (((x + z + dy) % 7) == 0) {
                        wallState = crackedBricks;
                    } else {
                        wallState = stoneBricks;
                    }
                    level.setBlock(cursor.set(x, oy + dy, z), wallState, 2);
                }
                level.setBlock(cursor.set(x, oy + WALL_HEIGHT + 1, z), smoothSlab, 2);

                // Invisible upper wall from oy + WALL_HEIGHT + 2 up to ceiling
                for (int dy = WALL_HEIGHT + 2; dy <= CEILING_OFFSET_Y; dy++) {
                    level.setBlock(cursor.set(x, oy + dy, z), nothingBorder, 2);
                }
            }
        }

        // 4. Invisible ceiling over the arena so Moon Boots / Wind Charges never escape
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                level.setBlock(cursor.set(x, oy + CEILING_OFFSET_Y, z), nothingBorder, 2);
            }
        }

        // 5. Symmetrical Stone Cover Pillars (4 × 2x3x2 pillars for tactical peeking & bow duels)
        int[][] pillarOrigins = {{-7, -6}, {6, -6}, {-7, 5}, {6, 5}};
        for (int[] p : pillarOrigins) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    level.setBlock(cursor.set(ox + p[0] + dx, oy + 1, oz + p[1] + dz), stoneBricks, 2);
                    level.setBlock(cursor.set(ox + p[0] + dx, oy + 2, oz + p[1] + dz), polishedAndesite, 2);
                    level.setBlock(cursor.set(ox + p[0] + dx, oy + 3, oz + p[1] + dz), chiseledBricks, 2);
                    level.setBlock(cursor.set(ox + p[0] + dx, oy + 4, oz + p[1] + dz), smoothSlab, 2);
                }
            }
        }

        // 6. Low center-side cover barriers (1.5 blocks tall) at north & south flanks
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(cursor.set(ox + dx, oy + 1, oz - 7), stoneBricks, 2);
            level.setBlock(cursor.set(ox + dx, oy + 1, oz + 7), stoneBricks, 2);
            if (Math.abs(dx) <= 1) {
                level.setBlock(cursor.set(ox + dx, oy + 2, oz - 7), smoothSlab, 2);
                level.setBlock(cursor.set(ox + dx, oy + 2, oz + 7), smoothSlab, 2);
            }
        }

        // 7. Elevated Glass Lobby & Spectator Observation Deck at oy + LOBBY_OFFSET_Y (overlooking the arena!)
        int ly = oy + LOBBY_OFFSET_Y;
        int lobHalfX = 6;
        int lobHalfZ = 4;
        for (int x = ox - lobHalfX; x <= ox + lobHalfX; x++) {
            for (int z = oz - lobHalfZ; z <= oz + lobHalfZ; z++) {
                boolean rim = (x == ox - lobHalfX || x == ox + lobHalfX || z == oz - lobHalfZ || z == oz + lobHalfZ);
                boolean corner = (x == ox - lobHalfX || x == ox + lobHalfX) && (z == oz - lobHalfZ || z == oz + lobHalfZ);
                level.setBlock(cursor.set(x, ly, z), rim ? smoothStone : glassFloor, 2);
                if (rim) {
                    if (corner) {
                        level.setBlock(cursor.set(x, ly + 1, z), stoneBricks, 2);
                        level.setBlock(cursor.set(x, ly + 2, z), seaLantern, 2);
                        level.setBlock(cursor.set(x, ly + 3, z), smoothSlab, 2);
                    } else {
                        level.setBlock(cursor.set(x, ly + 1, z), glassWall, 2);
                        level.setBlock(cursor.set(x, ly + 2, z), glassWall, 2);
                    }
                }
            }
        }

        BuiltArena built = new BuiltArena(
                "Stone Courtyard",
                ARENA_ORIGIN,
                new Vec3(ox - 11.5, oy + 1.0, oz + 0.5),
                -90.0f,
                new Vec3(ox + 12.5, oy + 1.0, oz + 0.5),
                90.0f,
                new Vec3(ox + 0.5, ly + 1.0, oz + 0.5),
                minX, maxX, oy, oy + CEILING_OFFSET_Y, minZ, maxZ
        );
        clearArenaEntities(level, built);
        return built;
    }

    /**
     * Clears leftover arrows, projectiles, and dropped items inside the arena between points.
     */
    public static void clearArenaEntities(ServerLevel level, BuiltArena arena) {
        if (level == null || arena == null) return;
        List<Entity> stale = level.getEntitiesOfClass(
                Entity.class,
                arena.arenaBounds(),
                e -> e instanceof Projectile || e instanceof ItemEntity
        );
        for (Entity e : stale) {
            e.discard();
        }
    }
}
