package io.github.landrcy.finlandia.testing;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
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
 * Builds the massive all-in-one <b>Finlandia Testing Grounds</b> sandbox complex inside
 * {@code finlandia:testing_grounds}:
 * <ul>
 *   <li><b>Center Spawn Plaza</b> ({@code X:-12..12, Z:-12..12}) with color-coded directional walkways</li>
 *   <li><b>North Wing — Gun Game Shooting Range</b> ({@code Z:-14..-112}): 10m, 25m, 45m, 70m &amp; 100m lanes,
 *       shatterable glass panes, sniper deck, and EMP target cluster</li>
 *   <li><b>East Wing — Swing &amp; Elastic Parkour Towers</b> ({@code X:16..56}): 32–40b skyscraper towers,
 *       overhead steel swing beams, 2–5b stilt hurdles, 1-block Tiny crawl vent, Balloon bounce walls &amp; Giraffe peek wall</li>
 *   <li><b>West Wing — Bed Wars &amp; Explosives Blast Pit</b> ({@code X:-56..-16}): live test walls of Wool,
 *       Oak Planks, End Stone, Electric Fence, Bramble Bricks &amp; Aegis Blocks + open bridge-egg void pit</li>
 *   <li><b>South Wing — ROUNDS / Pit / Melee Combat Ring</b> ({@code Z:16..52}): open sparring colosseum with
 *       pillars, water pool &amp; respawning dummies</li>
 * </ul>
 */
public final class TestingGroundsArenaBuilder {

    public static final int ORIGIN_Y = 80;

    public static final int MIN_X = -58;
    public static final int MAX_X = 58;
    public static final int MIN_Z = -114;
    public static final int MAX_Z = 56;

    // West Blast Pit editable box (players may place & explode test defenses here!)
    public static final int BLAST_MIN_X = -55;
    public static final int BLAST_MAX_X = -17;
    public static final int BLAST_MIN_Z = -20;
    public static final int BLAST_MAX_Z = 20;

    private static boolean built = false;

    private TestingGroundsArenaBuilder() {}

    public static Vec3 getCenterSpawn() {
        return new Vec3(0.5, ORIGIN_Y + 1.0, 0.5);
    }

    public static Vec3 getGunRangeSpawn() {
        return new Vec3(0.5, ORIGIN_Y + 1.0, -14.5);
    }

    public static Vec3 getSwingZoneSpawn() {
        return new Vec3(22.5, ORIGIN_Y + 1.0, 0.5);
    }

    public static Vec3 getBlastPitSpawn() {
        return new Vec3(-20.5, ORIGIN_Y + 1.0, 0.5);
    }

    public static Vec3 getCombatRingSpawn() {
        return new Vec3(0.5, ORIGIN_Y + 1.0, 22.5);
    }

    public static boolean isInBlastPit(BlockPos pos) {
        return pos.getX() >= BLAST_MIN_X && pos.getX() <= BLAST_MAX_X
                && pos.getZ() >= BLAST_MIN_Z && pos.getZ() <= BLAST_MAX_Z
                && pos.getY() >= ORIGIN_Y + 1 && pos.getY() <= ORIGIN_Y + 26;
    }

    public static void ensureBuilt(ServerLevel level) {
        if (built) return;
        build(level, false);
        built = true;
    }

    public static void resetArena(ServerLevel level) {
        build(level, true);
        built = true;
    }

    public static Map<BlockPos, BlockState> computeBlocks() {
        Map<BlockPos, BlockState> map = new HashMap<>(85_000);

        // 1. Center Spawn Plaza (-14..14, -14..14)
        fillFloor(map, -14, 14, -14, 14, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.CONCRETE.gray().defaultBlockState());
        // Color-coded directional arrows from center
        for (int i = 3; i <= 14; i++) {
            put(map, 0, ORIGIN_Y, -i, Blocks.CONCRETE.red().defaultBlockState());       // North -> Gun Range
            put(map, i, ORIGIN_Y, 0, Blocks.CONCRETE.cyan().defaultBlockState());       // East -> Swing Towers
            put(map, -i, ORIGIN_Y, 0, Blocks.GOLD_BLOCK.defaultBlockState());           // West -> Bed Wars Blast Pit
            put(map, 0, ORIGIN_Y, i, Blocks.CONCRETE.purple().defaultBlockState());     // South -> Combat Ring
        }
        put(map, 0, ORIGIN_Y, 0, Blocks.SEA_LANTERN.defaultBlockState());

        // 2. NORTH WING: Gun Game Shooting Range (X: -14..14, Z: -14..-112 -> full 100m range!)
        for (int x = -14; x <= 14; x++) {
            for (int z = -112; z <= -15; z++) {
                int distFromLine = -14 - z; // 10m at z=-24, 25m at z=-39, 45m at z=-59, 70m at z=-84, 100m at z=-114
                boolean border = Math.abs(x) == 14 || z == -112;
                boolean distStripe = (distFromLine == 10 || distFromLine == 25 || distFromLine == 45 || distFromLine == 70 || distFromLine == 96);
                boolean laneLine = (x == -6 || x == 6);
                BlockState floor;
                if (border) floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                else if (distStripe) floor = Blocks.CONCRETE.red().defaultBlockState();
                else if (laneLine) floor = Blocks.CONCRETE.yellow().defaultBlockState();
                else floor = ((x + z) & 1) == 0 ? Blocks.CONCRETE.gray().defaultBlockState() : Blocks.CONCRETE.lightGray().defaultBlockState();
                put(map, x, ORIGIN_Y, z, floor);
                put(map, x, ORIGIN_Y - 1, z, Blocks.STONE.defaultBlockState());
            }
        }
        // Shooting Range side safety walls + backstop berm
        for (int z = -112; z <= -15; z++) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockState wall = dy == 4 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                if (dy == 4 && Math.abs(z) % 8 != 0) wall = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
                put(map, -14, ORIGIN_Y + dy, z, wall);
                put(map, 14, ORIGIN_Y + dy, z, wall);
            }
        }
        for (int x = -14; x <= 14; x++) {
            for (int dy = 1; dy <= 8; dy++) {
                put(map, x, ORIGIN_Y + dy, -112, dy == 8 ? Blocks.CONCRETE.red().defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        // Firing bench counter at Z = -16
        for (int x = -10; x <= 10; x++) {
            if (Math.abs(x) <= 1) continue;
            put(map, x, ORIGIN_Y + 1, -16, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        // Shatterable Glass Pane test walls at 18m (z=-32) and 38m (z=-52) for Barrett .50 / Railgun / Deagle tests!
        for (int x = -11; x <= -7; x++) {
            for (int dy = 1; dy <= 3; dy++) {
                put(map, x, ORIGIN_Y + dy, -32, Blocks.GLASS_PANE.defaultBlockState());
                put(map, x, ORIGIN_Y + dy, -52, Blocks.STAINED_GLASS_PANE.lightBlue().defaultBlockState());
            }
        }
        // Target blocks mounted on range posts (10m, 25m, 45m, 70m, 95m)
        int[] rangeZ = {-24, -39, -59, -84, -109};
        for (int rz : rangeZ) {
            put(map, 10, ORIGIN_Y + 1, rz, Blocks.OAK_FENCE.defaultBlockState());
            put(map, 10, ORIGIN_Y + 2, rz, Blocks.TARGET.defaultBlockState());
            put(map, -10, ORIGIN_Y + 1, rz, Blocks.OAK_FENCE.defaultBlockState());
            put(map, -10, ORIGIN_Y + 2, rz, Blocks.TARGET.defaultBlockState());
        }

        // 3. EAST WING: Swing & Elastic Parkour Zone (X: 15..56, Z: -24..24)
        fillFloor(map, 15, 56, -24, 24, Blocks.CONCRETE.lightGray().defaultBlockState(), Blocks.CONCRETE.cyan().defaultBlockState());
        // 4 Tall Skyscraper Towers (heights 30..38!)
        buildSkyscraper(map, 26, -22, 10, 10, 34, Blocks.DYED_TERRACOTTA.cyan().defaultBlockState(), Blocks.STAINED_GLASS.lightBlue().defaultBlockState());
        buildSkyscraper(map, 44, -22, 10, 10, 38, Blocks.CONCRETE.blue().defaultBlockState(), Blocks.STAINED_GLASS.white().defaultBlockState());
        buildSkyscraper(map, 26, 12, 10, 10, 32, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.STAINED_GLASS.cyan().defaultBlockState());
        buildSkyscraper(map, 44, 12, 10, 10, 36, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.STAINED_GLASS.yellow().defaultBlockState());
        // Overhead Steel Swing Gantries
        for (int x = 22; x <= 52; x++) {
            put(map, x, ORIGIN_Y + 20, 0, (x % 4 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState());
        }
        for (int z = -14; z <= 14; z++) {
            put(map, 38, ORIGIN_Y + 24, z, (Math.abs(z) % 4 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState());
        }
        // Stilt Hurdles (2b, 3b, 4b, 5b) along Z=-4..-1
        buildHurdleX(map, 22, -6, 2, Blocks.CONCRETE.lime().defaultBlockState());
        buildHurdleX(map, 27, -6, 3, Blocks.CONCRETE.yellow().defaultBlockState());
        buildHurdleX(map, 32, -6, 4, Blocks.CONCRETE.orange().defaultBlockState());
        buildHurdleX(map, 37, -6, 5, Blocks.CONCRETE.red().defaultBlockState());
        // Tiny-Mode 1-block Crawl Tunnel (X=24..34, Z=4..8)
        for (int x = 24; x <= 34; x++) {
            for (int dy = 1; dy <= 3; dy++) {
                put(map, x, ORIGIN_Y + dy, 4, Blocks.IRON_BLOCK.defaultBlockState());
                put(map, x, ORIGIN_Y + dy, 8, Blocks.IRON_BLOCK.defaultBlockState());
            }
            for (int z = 5; z <= 7; z++) {
                put(map, x, ORIGIN_Y + 2, z, Blocks.GLASS.defaultBlockState());
                put(map, x, ORIGIN_Y + 3, z, Blocks.IRON_BLOCK.defaultBlockState());
                put(map, x, ORIGIN_Y + 1, z, Blocks.AIR.defaultBlockState());
            }
        }
        // Balloon Bounce Walls (X=46..54, Z=-6..6)
        for (int dy = 1; dy <= 16; dy++) {
            for (int x = 46; x <= 54; x++) {
                BlockState bw = (dy % 3 == 0) ? Blocks.SLIME_BLOCK.defaultBlockState() : Blocks.CONCRETE.magenta().defaultBlockState();
                put(map, x, ORIGIN_Y + dy, -6, bw);
                put(map, x, ORIGIN_Y + dy, 6, bw);
            }
        }

        // 4. WEST WING: Bed Wars & Explosives Blast Pit (X: -56..-15, Z: -22..22)
        // Solid obsidian/deepslate blast-proof floor from X=-44..-15, leaving X=-56..-45 open void for Bridge Eggs & Void Totem!
        fillFloor(map, -44, -15, -22, 22, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState());
        // Bridge-Egg target island across the void gap at X=-56..-52!
        fillFloor(map, -56, -52, -6, 6, Blocks.SANDSTONE.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState());

        // Live Bed Wars Defense Test Walls (resettable anytime via ★ Armory -> Reset Arena!)
        BlockState fence = FinlandiaBlocks.ELECTRIC_FENCE != null ? FinlandiaBlocks.ELECTRIC_FENCE.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState();
        BlockState bramble = FinlandiaBlocks.BRAMBLE_BRICK != null ? FinlandiaBlocks.BRAMBLE_BRICK.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState aegis = FinlandiaBlocks.AEGIS_BLOCK != null ? FinlandiaBlocks.AEGIS_BLOCK.defaultBlockState() : Blocks.AMETHYST_BLOCK.defaultBlockState();

        buildDefenseSampleWall(map, -28, -16, Blocks.WOOL.red().defaultBlockState());
        buildDefenseSampleWall(map, -28, -9, Blocks.OAK_PLANKS.defaultBlockState());
        buildDefenseSampleWall(map, -28, -2, Blocks.END_STONE.defaultBlockState());
        buildDefenseSampleWall(map, -28, 5, fence);
        buildDefenseSampleWall(map, -28, 12, bramble);
        buildDefenseSampleWall(map, -36, -2, aegis);
        // Mock Bed Defense Bunker (Wool + Wood + End Stone shell around a gold block core) at X=-38, Z=12!
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    int dist = Math.abs(dx) + Math.abs(dz) + dy;
                    if (dx == 0 && dz == 0 && dy == 1) {
                        put(map, -38 + dx, ORIGIN_Y + dy, 12 + dz, Blocks.GOLD_BLOCK.defaultBlockState());
                    } else if (dist <= 2) {
                        put(map, -38 + dx, ORIGIN_Y + dy, 12 + dz, Blocks.END_STONE.defaultBlockState());
                    } else if (dist == 3) {
                        put(map, -38 + dx, ORIGIN_Y + dy, 12 + dz, Blocks.OAK_PLANKS.defaultBlockState());
                    } else if (dist == 4 && dy <= 2) {
                        put(map, -38 + dx, ORIGIN_Y + dy, 12 + dz, Blocks.WOOL.white().defaultBlockState());
                    }
                }
            }
        }

        // 5. SOUTH WING: ROUNDS / The Pit / Melee Combat Ring (X: -20..20, Z: 15..54)
        fillFloor(map, -20, 20, 15, 54, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.CONCRETE.purple().defaultBlockState());
        // Circular gladiator ring border walls (radius 16 centered at 0, 34)
        for (int x = -18; x <= 18; x++) {
            for (int z = 16; z <= 52; z++) {
                int dz = z - 34;
                int r2 = x * x + dz * dz;
                if (r2 >= 240 && r2 <= 289) {
                    boolean doorway = Math.abs(x) <= 3 && z < 22;
                    if (!doorway) {
                        for (int dy = 1; dy <= 4; dy++) {
                            put(map, x, ORIGIN_Y + dy, z, dy == 4 ? Blocks.CONCRETE.purple().defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                        }
                    }
                }
            }
        }
        // 4 Sparring Cover Pillars inside the Combat Ring
        int[][] pillars = {{-7, 27}, {7, 27}, {-7, 41}, {7, 41}};
        for (int[] p : pillars) {
            for (int dy = 1; dy <= 5; dy++) {
                put(map, p[0], ORIGIN_Y + dy, p[1], dy == 5 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }

        return map;
    }

    private static void fillFloor(Map<BlockPos, BlockState> map, int x0, int x1, int z0, int z1, BlockState base, BlockState rim) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean isRim = (x == x0 || x == x1 || z == z0 || z == z1);
                put(map, x, ORIGIN_Y, z, isRim ? rim : base);
                put(map, x, ORIGIN_Y - 1, z, Blocks.BEDROCK.defaultBlockState());
            }
        }
    }

    private static void buildDefenseSampleWall(Map<BlockPos, BlockState> map, int x, int centerZ, BlockState state) {
        for (int dz = -2; dz <= 2; dz++) {
            for (int dy = 1; dy <= 3; dy++) {
                put(map, x, ORIGIN_Y + dy, centerZ + dz, state);
            }
        }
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
                        if (dy == height) put(map, x, y, z, Blocks.SMOOTH_STONE.defaultBlockState());
                        continue;
                    }
                    if ((edgeX && edgeZ) || floorBand) {
                        put(map, x, y, z, frame);
                    } else {
                        put(map, x, y, z, ((x + z) % 2 == 0) ? glass : frame);
                    }
                }
            }
        }
        put(map, minX, ORIGIN_Y + height + 1, minZ, Blocks.SEA_LANTERN.defaultBlockState());
        put(map, maxX, ORIGIN_Y + height + 1, maxZ, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void buildHurdleX(Map<BlockPos, BlockState> map, int x, int centerZ, int height, BlockState state) {
        for (int z = centerZ - 3; z <= centerZ + 3; z++) {
            for (int dy = 1; dy <= height; dy++) {
                put(map, x, ORIGIN_Y + dy, z, dy == height ? Blocks.CONCRETE.white().defaultBlockState() : state);
            }
        }
    }

    private static void put(Map<BlockPos, BlockState> map, int x, int y, int z, BlockState state) {
        map.put(new BlockPos(x, y, z), state);
    }

    private static void build(ServerLevel level, boolean clearBlastPitFirst) {
        int minCx = MIN_X >> 4;
        int maxCx = MAX_X >> 4;
        int minCz = MIN_Z >> 4;
        int maxCz = MAX_Z >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (clearBlastPitFirst) {
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = BLAST_MIN_X; x <= BLAST_MAX_X; x++) {
                for (int z = BLAST_MIN_Z; z <= BLAST_MAX_Z; z++) {
                    for (int y = ORIGIN_Y + 1; y <= ORIGIN_Y + 18; y++) {
                        cursor.set(x, y, z);
                        if (!level.getBlockState(cursor).isAir()) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), flags);
                        }
                    }
                }
            }
        }
        Map<BlockPos, BlockState> blocks = computeBlocks();
        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            level.setBlock(entry.getKey(), entry.getValue(), flags);
        }
    }
}
