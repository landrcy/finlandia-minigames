package io.github.landrcy.finlandia.swing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Builds the <b>Swing City Testing Plaza</b> inside {@code finlandia:swing} so players can test
 * every elastic mechanic right away while waiting for the full custom city map:
 * <ul>
 *   <li><b>6 Skyscraper Towers</b> (heights 24–42 blocks) with glass facades, ledges &amp; rooftop helipads</li>
 *   <li><b>Overhead Steel Swing Gantries &amp; Arches</b> linking towers for effortless dual-arm Spider-Man chains</li>
 *   <li><b>Stilt-Walk Hurdle Course</b> (2b, 3b, 4b, 5b barriers to stride right over with {@code V} stilts!)</li>
 *   <li><b>Tiny-Mode 1-Block Crawl Vents</b> (1×1 glass-topped tunnels for {@code 0.35x} Mini-Steve)</li>
 *   <li><b>Balloon Bounce Alley</b> (parallel emerald/slime bounce walls to pinball up to the roof!)</li>
 *   <li><b>Giraffe Peek Wall</b> (4-block privacy wall with glowing target icons behind it to peek over!)</li>
 * </ul>
 */
public final class SwingArenaBuilder {

    public static final int ORIGIN_Y = 80;
    public static final int HALF_SIZE = 44;

    private static boolean built = false;

    private SwingArenaBuilder() {}

    public static Vec3 getSpawnPos() {
        return new Vec3(0.5, ORIGIN_Y + 1.0, 0.5);
    }

    public static void ensureBuilt(ServerLevel level) {
        if (built) return;
        build(level);
        built = true;
    }

    public static void forceRebuild(ServerLevel level) {
        built = false;
        build(level);
        built = true;
    }

    public static Map<BlockPos, BlockState> computeBlocks() {
        Map<BlockPos, BlockState> map = new HashMap<>(48_000);

        // 1. Clean City Plaza Floor (asphalt avenues + quartz crosswalks + cyan street borders)
        for (int x = -HALF_SIZE; x <= HALF_SIZE; x++) {
            for (int z = -HALF_SIZE; z <= HALF_SIZE; z++) {
                boolean border = Math.abs(x) == HALF_SIZE || Math.abs(z) == HALF_SIZE;
                boolean avenue = Math.abs(x) <= 5 || Math.abs(z) <= 5;
                boolean crosswalk = (avenue && ((Math.abs(x) == 0 && Math.abs(z) % 4 < 2) || (Math.abs(z) == 0 && Math.abs(x) % 4 < 2)));
                BlockState floor;
                if (border) {
                    floor = Blocks.SEA_LANTERN.defaultBlockState();
                } else if (crosswalk) {
                    floor = Blocks.CONCRETE.white().defaultBlockState();
                } else if (avenue) {
                    floor = Blocks.CONCRETE.gray().defaultBlockState();
                } else if ((Math.abs(x) + Math.abs(z)) % 8 == 0) {
                    floor = Blocks.SMOOTH_QUARTZ.defaultBlockState();
                } else {
                    floor = Blocks.CONCRETE.lightGray().defaultBlockState();
                }
                put(map, x, ORIGIN_Y, z, floor);
                put(map, x, ORIGIN_Y - 1, z, Blocks.STONE.defaultBlockState());
            }
        }

        // Spawn plaza centerpiece ring
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (x * x + z * z <= 18) {
                    put(map, x, ORIGIN_Y, z, (x * x + z * z >= 12)
                            ? Blocks.CONCRETE.cyan().defaultBlockState()
                            : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                }
            }
        }

        // 2. Six Skyscraper Towers around the plaza (heights 24..42 blocks!)
        buildSkyscraper(map, -32, -32, 12, 12, 36, Blocks.DYED_TERRACOTTA.cyan().defaultBlockState(), Blocks.STAINED_GLASS.lightBlue().defaultBlockState());
        buildSkyscraper(map, 20, -34, 13, 13, 42, Blocks.CONCRETE.blue().defaultBlockState(), Blocks.STAINED_GLASS.white().defaultBlockState());
        buildSkyscraper(map, -34, 20, 12, 12, 32, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.STAINED_GLASS.cyan().defaultBlockState());
        buildSkyscraper(map, 22, 20, 12, 12, 38, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.STAINED_GLASS.yellow().defaultBlockState());
        buildSkyscraper(map, -6, -38, 12, 10, 28, Blocks.QUARTZ_BRICKS.defaultBlockState(), Blocks.STAINED_GLASS.lightBlue().defaultBlockState());
        buildSkyscraper(map, -6, 28, 12, 10, 26, Blocks.DYED_TERRACOTTA.red().defaultBlockState(), Blocks.STAINED_GLASS.orange().defaultBlockState());

        // 3. Overhead Swing Gantries & High Steel Swing Beams (Y+16, Y+24, Y+30)
        buildSwingBeamX(map, -20, 20, -26, ORIGIN_Y + 22);
        buildSwingBeamX(map, -22, 22, 26, ORIGIN_Y + 20);
        buildSwingBeamZ(map, -26, 26, -26, ORIGIN_Y + 26);
        buildSwingBeamZ(map, -26, 26, 26, ORIGIN_Y + 24);
        // High central sky-arch right over spawn (Y+18) for immediate first-second swinging!
        buildSwingBeamX(map, -18, 18, 0, ORIGIN_Y + 18);
        buildSwingBeamZ(map, -18, 18, 0, ORIGIN_Y + 18);

        // 4. Stilt-Walk Hurdle Course (West Plaza: X = -18..-8, Z = -12..+12) — 2b, 3b, 4b, 5b barriers!
        buildHurdle(map, -14, -10, 2, Blocks.CONCRETE.lime().defaultBlockState());
        buildHurdle(map, -14, -3, 3, Blocks.CONCRETE.yellow().defaultBlockState());
        buildHurdle(map, -14, 4, 4, Blocks.CONCRETE.orange().defaultBlockState());
        buildHurdle(map, -14, 11, 5, Blocks.CONCRETE.red().defaultBlockState());

        // 5. Tiny-Mode 1-Block Crawl Vents (East Plaza: X = +10..+20, Z = -8..+8)
        for (int z = -7; z <= 7; z++) {
            for (int y = ORIGIN_Y + 1; y <= ORIGIN_Y + 4; y++) {
                put(map, 12, y, z, Blocks.IRON_BLOCK.defaultBlockState());
                put(map, 18, y, z, Blocks.IRON_BLOCK.defaultBlockState());
            }
            for (int x = 12; x <= 18; x++) {
                put(map, x, ORIGIN_Y + 2, z, Blocks.GLASS.defaultBlockState());
                put(map, x, ORIGIN_Y + 3, z, Blocks.IRON_BLOCK.defaultBlockState());
            }
            // Leave a clean 1-block tall crawl slot at ORIGIN_Y + 1 right down the center (X = 14..16)!
            for (int x = 13; x <= 17; x++) {
                put(map, x, ORIGIN_Y + 1, z, Blocks.AIR.defaultBlockState());
            }
        }
        // Entrance archway stripes for the 1-block crawl tunnel
        for (int x = 12; x <= 18; x++) {
            put(map, x, ORIGIN_Y + 2, -7, Blocks.CONCRETE.lime().defaultBlockState());
            put(map, x, ORIGIN_Y + 2, 7, Blocks.CONCRETE.lime().defaultBlockState());
        }

        // 6. Balloon Bounce Wall Alley (North-East corner: X = 8..16, Z = -20..-12)
        for (int y = ORIGIN_Y + 1; y <= ORIGIN_Y + 18; y++) {
            for (int z = -20; z <= -12; z++) {
                BlockState bWall = (y % 3 == 0) ? Blocks.SLIME_BLOCK.defaultBlockState() : Blocks.CONCRETE.magenta().defaultBlockState();
                put(map, 8, y, z, bWall);
                put(map, 16, y, z, bWall);
            }
        }

        // 7. Giraffe Neck Peek Wall (South-East corner: X = 8..16, Z = 13..18)
        for (int x = 8; x <= 16; x++) {
            for (int y = ORIGIN_Y + 1; y <= ORIGIN_Y + 4; y++) {
                put(map, x, y, 13, Blocks.CONCRETE.yellow().defaultBlockState());
            }
        }
        // Secret golden beacon statue behind the 4-block wall so Giraffe Neck lets you peek right over!
        put(map, 12, ORIGIN_Y + 1, 16, Blocks.GOLD_BLOCK.defaultBlockState());
        put(map, 12, ORIGIN_Y + 2, 16, Blocks.SEA_LANTERN.defaultBlockState());

        // 8. Speedboat Water Canal (West Lagoon: X = -33..-20, Z = -12..+14) for testing Auto-Boat Form!
        for (int x = -33; x <= -20; x++) {
            for (int z = -12; z <= 14; z++) {
                boolean rim = (x == -33 || x == -20 || z == -12 || z == 14);
                if (rim) {
                    put(map, x, ORIGIN_Y, z, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                } else {
                    put(map, x, ORIGIN_Y - 2, z, Blocks.PRISMARINE.defaultBlockState());
                    put(map, x, ORIGIN_Y - 1, z, Blocks.WATER.defaultBlockState());
                    put(map, x, ORIGIN_Y, z, Blocks.WATER.defaultBlockState());
                }
            }
        }

        return map;
    }

    private static void buildSkyscraper(Map<BlockPos, BlockState> map, int minX, int minZ, int width, int depth, int height, BlockState frame, BlockState glass) {
        int maxX = minX + width - 1;
        int maxZ = minZ + depth - 1;
        for (int dy = 1; dy <= height; dy++) {
            int y = ORIGIN_Y + dy;
            boolean floorBand = (dy % 5 == 0) || dy == height;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    boolean edgeX = (x == minX || x == maxX);
                    boolean edgeZ = (z == minZ || z == maxZ);
                    if (!edgeX && !edgeZ) {
                        if (dy == height) {
                            put(map, x, y, z, Blocks.SMOOTH_STONE.defaultBlockState());
                        }
                        continue;
                    }
                    boolean corner = edgeX && edgeZ;
                    if (corner || floorBand) {
                        put(map, x, y, z, frame);
                    } else if ((x + z) % 2 == 0) {
                        put(map, x, y, z, glass);
                    } else {
                        put(map, x, y, z, frame);
                    }
                }
            }
        }
        // Rooftop glowing beacon rim & swing-hook antenna
        int roofY = ORIGIN_Y + height + 1;
        put(map, minX, roofY, minZ, Blocks.SEA_LANTERN.defaultBlockState());
        put(map, maxX, roofY, minZ, Blocks.SEA_LANTERN.defaultBlockState());
        put(map, minX, roofY, maxZ, Blocks.SEA_LANTERN.defaultBlockState());
        put(map, maxX, roofY, maxZ, Blocks.SEA_LANTERN.defaultBlockState());
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        for (int a = 1; a <= 6; a++) {
            put(map, cx, ORIGIN_Y + height + a, cz, a == 6 ? Blocks.REDSTONE_LAMP.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private static void buildSwingBeamX(Map<BlockPos, BlockState> map, int x0, int x1, int z, int y) {
        for (int x = x0; x <= x1; x++) {
            BlockState bs = (Math.abs(x) % 4 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState();
            put(map, x, y, z, bs);
        }
    }

    private static void buildSwingBeamZ(Map<BlockPos, BlockState> map, int z0, int z1, int x, int y) {
        for (int z = z0; z <= z1; z++) {
            BlockState bs = (Math.abs(z) % 4 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState();
            put(map, x, y, z, bs);
        }
    }

    private static void buildHurdle(Map<BlockPos, BlockState> map, int centerX, int z, int height, BlockState wall) {
        for (int x = centerX - 4; x <= centerX + 4; x++) {
            for (int dy = 1; dy <= height; dy++) {
                put(map, x, ORIGIN_Y + dy, z, dy == height ? Blocks.CONCRETE.white().defaultBlockState() : wall);
            }
        }
    }

    private static void put(Map<BlockPos, BlockState> map, int x, int y, int z, BlockState state) {
        map.put(new BlockPos(x, y, z), state);
    }

    private static void build(ServerLevel level) {
        Map<BlockPos, BlockState> blocks = computeBlocks();
        int minCx = (-HALF_SIZE) >> 4;
        int maxCx = HALF_SIZE >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCx; cz <= maxCx; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            level.setBlock(entry.getKey(), entry.getValue(), flags);
        }
    }
}
