package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.core.ArenaLaunchPad;
import io.github.landrcy.finlandia.core.GalleryVoxelKit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Faithful native Java MC 26.3 builder for all <b>24 custom ROUNDS Arenas</b>:
 * <ul>
 *   <li><b>6 Classic Compact 1v1 Duel Arenas</b> ({@code finlandia_roguelike_1v1_maps.html}):
 *       Sakura Torii, Obsidian Cathedral, Sky-Archipelago Bridges, Amethyst Cavern, Foundry Spire, Void Sanctum.</li>
 *   <li><b>6 Pack 2 Compact 1v1 Duel Arenas</b> ({@code finlandia_roguelike_1v1_pack2.html}):
 *       Pharaoh's Sunken Tomb, Overgrown Mayan Ziggurat, Bioluminescent Spore Hollow, Red-Rock Canyon Trestle,
 *       Twin Pirate Galleons, Grandmaster's Chessboard Hall.</li>
 *   <li><b>6 Pack 3 Open-Void Knockback 1v1 Arenas</b> ({@code finlandia_roguelike_1v1_pack3_void.html}):
 *       Clockwork Sky-Gears, Frozen Leviathan Ribcage, Honeybee Sky-Comb, Skyline Steel Girders,
 *       Celestial Lotus Pads, Sky-Windmill Crag.</li>
 *   <li><b>6 Larger Multi-Player FFA Arenas (3+ Players)</b> ({@code finlandia_roguelike_2v2_maps.html}):
 *       Orbital Space Station, The Matrix Construct, Neon Cyberpunk Rooftops, Sunken Atlantis Sanctum,
 *       Steampunk Airship Dock, Boreal Glacial Canyon.</li>
 * </ul>
 */
public final class RoundsArenaBuilder {

    public static final int LOBBY_OFFSET_Y = 50; // World Y=130 (safely above all 24 maps' tallest domes & masts!)

    private static final int SH_FULL = 0;
    private static final int SH_SLAB_BOT = 1;
    private static final int SH_SLAB_TOP = 2;
    private static final int SH_STAIR_N = 3;
    private static final int SH_STAIR_S = 4;
    private static final int SH_STAIR_E = 5;
    private static final int SH_STAIR_W = 6;
    private static final int SH_USTAIR_N = 7;
    private static final int SH_USTAIR_S = 8;
    private static final int SH_USTAIR_E = 9;
    private static final int SH_USTAIR_W = 10;
    private static final int SH_WALL = 11;
    private static final int SH_FENCE = 12;

    // Exact block palette IDs matching Classic 1v1, Pack 2 1v1, Pack 3 Open-Void 1v1, and Larger FFA HTML packs
    private static final int AIR = 0;
    private static final int DEEPSLATE = 1, DEEPSLATE_BRICKS = 2, DEEPSLATE_TILES = 3;
    private static final int STONE = 4, COBBLE = 5, MOSSY_COBBLE = 6, ANDESITE = 7;
    private static final int STONE_BRICKS = 8, MOSSY_STONE_BRICKS = 9, CRACKED_STONE_BRICKS = 10;
    private static final int TUFF_BRICKS = 11, CALCITE = 12;
    private static final int DIRT = 13, GRASS = 14, MOSS = 15, GRAVEL = 16;
    private static final int OAK_LEAVES = 17, CHERRY_LEAVES = 18, CHERRY_LEAVES_LIGHT = 19, LILY_PAD = 20;
    private static final int OAK_WOOD = 21, SPRUCE_WOOD = 22, DARK_OAK_WOOD = 23, CHERRY_WOOD = 24;
    private static final int OAK_PLANKS = 25, SPRUCE_PLANKS = 26, DARK_OAK_PLANKS = 27;
    private static final int CRIMSON_LACQUER = 28, CRIMSON_TRIM = 29, BOOKSHELF = 30, CRATE = 31;
    private static final int QUARTZ = 32, QUARTZ_PILLAR = 33, QUARTZ_BRICKS = 34;
    private static final int GOLD_BLOCK = 35, PRISMARINE_BRICKS = 36, DARK_PRISMARINE = 37;
    private static final int TERRACOTTA_WHITE = 38, TERRACOTTA_CYAN = 39, WATER = 40;
    private static final int BLACKSTONE = 41, POLISHED_BLACKSTONE = 42, GILDED_BLACKSTONE = 43;
    private static final int BASALT = 44, OBSIDIAN = 45, CRYING_OBSIDIAN = 46;
    private static final int RED_NETHER_BRICKS = 47, MAGMA = 48, LAVA = 49;
    private static final int IRON_BLOCK = 50, ANVIL = 51, COPPER_BLOCK = 52, OXIDIZED_COPPER = 53;
    private static final int AMETHYST_BLOCK = 54, BUDDING_AMETHYST = 55, AMETHYST_GLOW = 56;
    private static final int PURPUR_BLOCK = 57, PURPUR_PILLAR = 58, END_STONE_BRICKS = 59, END_STONE = 60;
    private static final int LANTERN = 61, SOUL_LANTERN = 62, GLOWSTONE = 63, SHROOMLIGHT = 64, SEA_LANTERN = 65;
    private static final int IRON_BARS = 66, CHAIN = 67, SLIME_BLOCK = 68;
    private static final int GLASS_AMBER = 69, GLASS_CYAN = 70, GLASS_PURPLE = 71, GLASS_ROSE = 72;
    private static final int SPAWN_P1 = 73, SPAWN_P2 = 74, RELIC_CORE = 75, WOOL_RED = 76, WOOL_GOLD = 77;
    // Extended vanilla MC 26.3 blocks for the 6 Larger FFA Arenas
    private static final int SMOOTH_QUARTZ = 78, DIORITE = 79, LODESTONE = 80, SMOOTH_STONE = 81;
    private static final int LAPIS_BLOCK = 82, BEACON = 83, COBBLED_DEEPSLATE = 84, POLISHED_DEEPSLATE = 85;
    private static final int CRACKED_DEEPSLATE_BRICKS = 86, TUFF = 87, CHISELED_TUFF_BRICKS = 88;
    private static final int POLISHED_BLACKSTONE_BRICKS = 89, CRACKED_POLISHED_BLACKSTONE_BRICKS = 90;
    private static final int SCULK = 91, SCULK_CATALYST = 92, EMERALD_BLOCK = 93, OBSERVER = 94;
    private static final int BLAST_FURNACE = 95, DIAMOND_BLOCK = 96, REDSTONE_BLOCK = 97;
    private static final int BLACK_CONCRETE = 98, GRAY_CONCRETE = 99, GRAY_CONCRETE_POWDER = 100, LIGHT_GRAY_CONCRETE = 101;
    private static final int CYAN_CONCRETE = 102, MAGENTA_CONCRETE = 103, YELLOW_CONCRETE = 104, RED_CONCRETE = 105;
    private static final int LIGHT_BLUE_CONCRETE = 106, WHITE_WOOL = 107, RED_TERRACOTTA = 108, SMOOTH_SANDSTONE = 109;
    private static final int PRISMARINE = 110, BRAIN_CORAL_BLOCK = 111, TUBE_CORAL_BLOCK = 112, HORN_CORAL_BLOCK = 113;
    private static final int CUT_COPPER = 114, EXPOSED_COPPER = 115, WEATHERED_COPPER = 116, OXIDIZED_CUT_COPPER = 117;
    private static final int COPPER_GRATE = 118, COPPER_BULB = 119, RAW_GOLD_BLOCK = 120, BRICKS = 121;
    private static final int SNOW_BLOCK = 122, PACKED_ICE = 123, BLUE_ICE = 124, SPRUCE_LEAVES = 125;
    private static final int VERDANT_FROGLIGHT = 126, PEARLESCENT_FROGLIGHT = 127, OCHRE_FROGLIGHT = 128;
    private static final int GLASS_LIGHT_BLUE = 129, GLASS_LIME = 130, GLASS_GREEN = 131, GLASS_GRAY = 132, GLASS_MAGENTA = 133;
    // Extended vanilla MC 26.3 blocks for the 6 Pack 2 1v1 Duel Arenas
    private static final int SANDSTONE = 134, CUT_SANDSTONE = 135, CHISELED_SANDSTONE = 136, SAND = 137;
    private static final int RED_SAND = 138, RED_SANDSTONE = 139, CUT_RED_SANDSTONE = 140;
    private static final int TERRACOTTA = 141, ORANGE_TERRACOTTA = 142, BROWN_TERRACOTTA = 143, YELLOW_TERRACOTTA = 144;
    private static final int BONE_BLOCK = 145, COARSE_DIRT = 146, PODZOL = 147, MYCELIUM = 148, CRIMSON_NYLIUM = 149;
    private static final int PACKED_MUD = 150, MUD_BRICKS = 151, JUNGLE_WOOD = 152, JUNGLE_LEAVES = 153;
    private static final int STRIPPED_OAK_WOOD = 154, WARPED_HYPHAE = 155, WARPED_WART_BLOCK = 156;
    private static final int MUSHROOM_STEM = 157, RED_MUSHROOM_BLOCK = 158, BROWN_MUSHROOM_BLOCK = 159;
    private static final int HAY_BLOCK = 160, CACTUS = 161, CACTUS_FLOWER = 162, BLACK_WOOL = 163;
    private static final int GLASS_YELLOW = 164, GLASS_WHITE = 165;
    // Extended vanilla MC 26.3 blocks for the 6 Pack 3 Open-Void 1v1 Arenas
    private static final int HONEYCOMB_BLOCK = 166, HONEY_BLOCK = 167, BEE_NEST = 168, BIRCH_PLANKS = 169;
    private static final int RAW_IRON_BLOCK = 170, GREEN_TERRACOTTA = 171, LIME_TERRACOTTA = 172;
    private static final int BAMBOO_PLANKS = 173, BAMBOO_MOSAIC = 174;
    private static final int PINK_WOOL = 175, MAGENTA_WOOL = 176, PINK_TERRACOTTA = 177;
    // Extended vanilla MC 26.3 blocks for the 3 TITAN Boss Arenas
    private static final int CHISELED_STONE_BRICKS = 178, DRIPSTONE_BLOCK = 179, STRIPPED_SPRUCE_WOOD = 180;
    private static final int AZALEA_LEAVES = 181, GLASS_RED = 182, END_ROD = 183;

    public record BuiltArena(
            RoundsMap map,
            BlockPos origin,
            Vec3 spawnA,
            float yawA,
            Vec3 spawnB,
            float yawB,
            List<Vec3> spawns,
            List<Float> spawnYaws,
            Vec3 lobbySpawn,
            List<ArenaLaunchPad> launchPads,
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ,
            double voidDeathY
    ) {
        public String mapName() {
            return map.getDisplayName();
        }

        public AABB arenaBounds() {
            return new AABB(minX - 6, minY - 6, minZ - 6, maxX + 7, maxY + 14, maxZ + 7);
        }

        /** Returns the exact spawn position for fighter index {@code idx} (supports 1..N players!). */
        public Vec3 spawnForIndex(int idx) {
            if (spawns == null || spawns.isEmpty()) {
                return (idx % 2 == 0) ? spawnA : spawnB;
            }
            int baseIdx = Math.floorMod(idx, spawns.size());
            Vec3 base = spawns.get(baseIdx);
            int lap = idx / spawns.size();
            if (lap <= 0) {
                return base;
            }
            // Subtle offset within the 3×3 spawn plinth when more fighters than spawn pads join (5+ players!)
            double ang = (lap * 1.57079632679) + (baseIdx * 0.78539816339);
            return base.add(Math.cos(ang) * 0.75, 0.0, Math.sin(ang) * 0.75);
        }

        /** Returns the exact facing yaw for fighter index {@code idx}. */
        public float yawForIndex(int idx) {
            if (spawnYaws == null || spawnYaws.isEmpty()) {
                return (idx % 2 == 0) ? yawA : yawB;
            }
            return spawnYaws.get(Math.floorMod(idx, spawnYaws.size()));
        }
    }

    @FunctionalInterface
    private interface HeightFn {
        double eval(int x, int z);
    }

    @FunctionalInterface
    private interface TopFn {
        int eval(int x, int y, int z, double dist);
    }

    @FunctionalInterface
    private interface SubFn {
        int eval(int x, int y, int z);
    }

    private record TunnelPal(int floor, int floorAlt, int wall, int ceil, int rib, int light) {}

    /**
     * In-memory voxel canvas matching the exact blueprint coordinates (X, Y=1..46, Z),
     * then flushed cleanly in a single pass with proper MC 26.3 states, fluid containment &amp; hanging lanterns!
     */
    static final class Canvas {
        final BlockPos origin;
        final Map<Long, Integer> voxels = new HashMap<>(49_152);
        final List<ArenaLaunchPad> pads = new ArrayList<>();
        final List<Vec3> spawns = new ArrayList<>();
        final List<Float> spawnYaws = new ArrayList<>();
        /** Recorded stair headroom points [x, stepY, z] verified to have 3-block open headroom (stepY+1..stepY+3). */
        final List<int[]> stairClearances = new ArrayList<>();
        /** Recorded underground tunnel floor points [x, floorY, z] verified to have 2-block open headroom (floorY+1..floorY+2). */
        final List<int[]> tunnelClearances = new ArrayList<>();
        /** Recorded top stair step coordinates [x, topStepY, z, expectedStairShape] verified to be a real stair block! */
        final List<int[]> topStepChecks = new ArrayList<>();
        Vec3 spawnA = Vec3.ZERO;
        Vec3 spawnB = Vec3.ZERO;
        float yawA = -90.0f;
        float yawB = 90.0f;

        Canvas(BlockPos origin) {
            this.origin = origin;
        }

        private static long pack(int x, int y, int z) {
            return (((long) (x + 256) & 0xFFFFL) << 32)
                    | (((long) (y + 256) & 0xFFFFL) << 16)
                    | ((long) (z + 256) & 0xFFFFL);
        }

        void setB(int x, int y, int z, int blk) {
            setB(x, y, z, blk, SH_FULL);
        }

        void setB(int x, int y, int z, int blk, int shp) {
            if (y < 1 || y > 60) return;
            long key = pack(x, y, z);
            if (blk == AIR) {
                voxels.remove(key);
            } else {
                voxels.put(key, (shp << 8) | blk);
            }
        }

        int getB(int x, int y, int z) {
            return voxels.getOrDefault(pack(x, y, z), 0) & 0xFF;
        }

        int getShape(int x, int y, int z) {
            return (voxels.getOrDefault(pack(x, y, z), 0) >>> 8) & 0xFF;
        }

        void fillBox(int x0, int y0, int z0, int x1, int y1, int z1, int blk) {
            fillBox(x0, y0, z0, x1, y1, z1, blk, SH_FULL);
        }

        void fillBox(int x0, int y0, int z0, int x1, int y1, int z1, int blk, int shp) {
            int a = Math.min(x0, x1), b = Math.max(x0, x1);
            int c = Math.min(y0, y1), d = Math.max(y0, y1);
            int e = Math.min(z0, z1), f = Math.max(z0, z1);
            for (int y = c; y <= d; y++) {
                for (int z = e; z <= f; z++) {
                    for (int x = a; x <= b; x++) {
                        setB(x, y, z, blk, shp);
                    }
                }
            }
        }

        int pickTex(int x, int y, int z, int seed, int[] arr) {
            return arr[Math.min(arr.length - 1, (int) (hash3(x, y, z, seed) * arr.length))];
        }

        void buildFloatingIsland(int cx, int topY, int cz, double rad, int depth, TopFn topFn, SubFn subFn, SubFn deepFn, int seed) {
            int rInt = (int) Math.ceil(rad + 1.0);
            for (int dx = -rInt; dx <= rInt; dx++) {
                for (int dz = -rInt; dz <= rInt; dz++) {
                    double ang = Math.atan2(dz, dx);
                    double rimWarp = 1.0 + 0.08 * Math.sin(ang * 3 + seed) + 0.06 * Math.cos(ang * 5 - seed);
                    double dist = Math.hypot(dx, dz) / (rad * rimWarp);
                    if (dist > 1.0) continue;
                    double t = Math.max(0.0, 1.0 - dist * dist);
                    int colD = Math.max(2, (int) Math.round(depth * Math.pow(t, 0.72) + (hash2(cx + dx, cz + dz, seed) - 0.5) * 2.5));
                    for (int dy = 0; dy <= colD; dy++) {
                        int wy = topY - dy;
                        int blk;
                        if (dy == 0) blk = topFn.eval(cx + dx, wy, cz + dz, dist);
                        else if (dy <= 2) blk = subFn.eval(cx + dx, wy, cz + dz);
                        else blk = deepFn.eval(cx + dx, wy, cz + dz);
                        setB(cx + dx, wy, cz + dz, blk);
                    }
                }
            }
        }

        Map<Long, Integer> buildCompactSlab(int rx, int rz, HeightFn heightFn, TopFn topFn, SubFn subFn, SubFn deepFn, double chamfer) {
            Map<Long, Integer> topMap = new HashMap<>();
            for (int x = -rx; x <= rx; x++) {
                for (int z = -rz; z <= rz; z++) {
                    if (Math.abs(x) / (double) rx + Math.abs(z) / (double) rz > chamfer) continue;
                    int h = (int) Math.round(heightFn.eval(x, z));
                    topMap.put(pack(x, 0, z), h);
                    double edge = Math.max(Math.abs(x) / (double) rx, Math.abs(z) / (double) rz);
                    int bot = edge > 0.92 ? 13 : (edge > 0.80 ? 11 : 10);
                    for (int y = bot; y <= h; y++) {
                        int blk = y == h ? topFn.eval(x, y, z, edge) : (y >= h - 2 ? subFn.eval(x, y, z) : deepFn.eval(x, y, z));
                        setB(x, y, z, blk);
                    }
                }
            }
            return topMap;
        }

        int getH(Map<Long, Integer> topMap, int x, int z) {
            return topMap.getOrDefault(pack(x, 0, z), 19);
        }

        void carveTunnel(int x0, int z0, int x1, int z1, int floorY, TunnelPal pal) {
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            for (int i = 0; i <= steps; i++) {
                double t = steps > 0 ? i / (double) steps : 0.0;
                int cx = (int) Math.round(x0 + (x1 - x0) * t);
                int cz = (int) Math.round(z0 + (z1 - z0) * t);
                boolean horizX = Math.abs(x1 - x0) >= Math.abs(z1 - z0);
                for (int w = -1; w <= 1; w++) {
                    int tx = horizX ? cx : cx + w;
                    int tz = horizX ? cz + w : cz;
                    setB(tx, floorY, tz, (w == 0 && i % 2 == 0) ? pal.floorAlt : pal.floor);
                    if (getB(tx, floorY - 1, tz) == AIR) setB(tx, floorY - 1, tz, pal.wall);
                    if (getB(tx, floorY + 4, tz) == AIR) setB(tx, floorY + 4, tz, pal.ceil);
                    for (int h = 1; h <= 3; h++) setB(tx, floorY + h, tz, AIR);
                    tunnelClearances.add(new int[]{tx, floorY, tz});
                    if (i % 5 == 2) {
                        if (Math.abs(w) == 1) setB(tx, floorY + 3, tz, pal.rib, SH_SLAB_TOP);
                        else setB(tx, floorY + 3, tz, pal.light);
                    }
                }
            }
        }

        void carveTunnelStair(int sx, int sz, int dirX, int dirZ, int topY, int floorY, int stairBlk, int wallBlk) {
            int steps = Math.max(1, topY - floorY);
            int stShape = dirX > 0 ? SH_STAIR_W : (dirX < 0 ? SH_STAIR_E : (dirZ > 0 ? SH_STAIR_N : SH_STAIR_S));
            int rtX = -dirZ, rtZ = dirX;
            // Clear entrance approach threshold (1 block outside the top step) so nothing blocks walking in!
            for (int w = -1; w <= 1; w++) {
                int ax = sx - dirX + rtX * w;
                int az = sz - dirZ + rtZ * w;
                for (int h = 1; h <= 4; h++) setB(ax, topY + h, az, AIR);
                stairClearances.add(new int[]{ax, topY, az});
            }
            for (int i = 0; i <= steps; i++) {
                int cx = sx + dirX * i, cz = sz + dirZ * i, stepY = topY - i;
                for (int w = -1; w <= 1; w++) {
                    int bx = cx + rtX * w, bz = cz + rtZ * w;
                    for (int h = 1; h <= 4; h++) setB(bx, stepY + h, bz, AIR);
                    setB(bx, stepY - 1, bz, wallBlk);
                    // Top step (i == 0) MUST be a real stair flush with the surface; only bottom floor (i == steps) is full!
                    int shape = (i == steps) ? SH_FULL : stShape;
                    setB(bx, stepY, bz, stairBlk, shape);
                    stairClearances.add(new int[]{bx, stepY, bz});
                    if (i == 0) {
                        topStepChecks.add(new int[]{bx, stepY, bz, stShape});
                    }
                }
            }
        }

        void buildStairRamp(int x0, int z0, int dirX, int dirZ, int y0, int y1, int halfW, int stairBlk, int sideBlk) {
            int steps = Math.abs(y1 - y0);
            int up = y1 > y0 ? 1 : -1;
            int upDirX = up > 0 ? dirX : -dirX;
            int upDirZ = up > 0 ? dirZ : -dirZ;
            int stShape = up > 0
                    ? (dirX > 0 ? SH_STAIR_E : (dirX < 0 ? SH_STAIR_W : (dirZ > 0 ? SH_STAIR_S : SH_STAIR_N)))
                    : (dirX > 0 ? SH_STAIR_W : (dirX < 0 ? SH_STAIR_E : (dirZ > 0 ? SH_STAIR_N : SH_STAIR_S)));
            int rtX = -dirZ, rtZ = dirX;
            for (int i = 0; i <= steps; i++) {
                int cx = x0 + dirX * i, cz = z0 + dirZ * i, sy = y0 + up * i;
                boolean isBottomLanding = (up > 0) ? (i == 0) : (i == steps);
                boolean isTopStep = (up > 0) ? (i == steps) : (i == 0);
                for (int w = -halfW; w <= halfW; w++) {
                    int bx = cx + rtX * w, bz = cz + rtZ * w;
                    fillBox(bx, Math.min(y0, sy) - 1, bz, bx, sy - 1, bz, sideBlk);
                    // Every step above the bottom floor — INCLUDING the final top level — is a real stair block!
                    // If the bottom landing sits 1 block above surrounding ground, make it a stair too so no jump is needed!
                    boolean bottomNeedsStep = isBottomLanding
                            && getB(bx - upDirX, sy, bz - upDirZ) == AIR
                            && getB(bx - upDirX, sy - 1, bz - upDirZ) != AIR;
                    setB(bx, sy, bz, stairBlk, (isBottomLanding && !bottomNeedsStep) ? SH_FULL : stShape);
                    for (int h = 1; h <= 3; h++) setB(bx, sy + h, bz, AIR);
                    stairClearances.add(new int[]{bx, sy, bz});
                    if (isTopStep && steps > 0) {
                        topStepChecks.add(new int[]{bx, sy, bz, stShape});
                        for (int h = 1; h <= 3; h++) setB(bx + upDirX, sy + h, bz + upDirZ, AIR);
                    }
                }
            }
        }

        void buildSuspendedStair(int x0, int z0, int dirX, int dirZ, int topY, int lowY, int halfW, int stairBlk, int supportBlk) {
            int steps = Math.max(1, topY - lowY);
            int stShape = dirX > 0 ? SH_STAIR_W : (dirX < 0 ? SH_STAIR_E : (dirZ > 0 ? SH_STAIR_N : SH_STAIR_S));
            int rtX = -dirZ, rtZ = dirX;
            // Clear entrance approach threshold (1 block outside top step) so nothing blocks walking in
            for (int w = -halfW; w <= halfW; w++) {
                int ax = x0 - dirX + rtX * w, az = z0 - dirZ + rtZ * w;
                for (int h = 1; h <= 3; h++) setB(ax, topY + h, az, AIR);
                stairClearances.add(new int[]{ax, topY, az});
            }
            for (int i = 0; i <= steps; i++) {
                int cx = x0 + dirX * i, cz = z0 + dirZ * i, sy = topY - i;
                for (int w = -halfW; w <= halfW; w++) {
                    int bx = cx + rtX * w, bz = cz + rtZ * w;
                    setB(bx, sy - 1, bz, supportBlk);
                    // Top step (i == 0) MUST be a real stair block flush with topY; only bottom landing (i == steps) is full!
                    int shape = (i == steps) ? SH_FULL : stShape;
                    setB(bx, sy, bz, stairBlk, shape);
                    for (int h = 1; h <= 4; h++) setB(bx, sy + h, bz, AIR);
                    stairClearances.add(new int[]{bx, sy, bz});
                    if (i == 0) {
                        topStepChecks.add(new int[]{bx, sy, bz, stShape});
                    }
                }
            }
        }

        void buildArchedBridge(int x0, int y0, int z0, int x1, int y1, int z1, double halfW, double archH,
                               int deckBlk, int trimBlk, int railBlk, int lightBlk) {
            double dist = Math.hypot(x1 - x0, z1 - z0);
            int steps = Math.max(10, (int) Math.ceil(dist * 2.6));
            double dx = (x1 - x0) / (dist == 0.0 ? 1.0 : dist);
            double dz = (z1 - z0) / (dist == 0.0 ? 1.0 : dist);
            double rx = -dz, rz = dx;
            int hw = Math.max(1, (int) Math.round(halfW));
            int prevY = y0;
            java.util.Set<Long> deckTiles = new java.util.HashSet<>();
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double bx = x0 + (x1 - x0) * t;
                double bz = z0 + (z1 - z0) * t;
                int by = (int) Math.round(y0 + (y1 - y0) * t + Math.sin(t * Math.PI) * archH);
                for (int w = -hw; w <= hw; w++) {
                    int wx = (int) Math.round(bx + rx * w);
                    int wz = (int) Math.round(bz + rz * w);
                    boolean isEdge = Math.abs(w) == hw;
                    setB(wx, by, wz, isEdge ? trimBlk : deckBlk);
                    deckTiles.add(pack(wx, by, wz));
                    for (int h = 1; h <= 3; h++) {
                        if (!deckTiles.contains(pack(wx, by + h, wz))) {
                            setB(wx, by + h, wz, AIR);
                        }
                    }
                    if (by != prevY) {
                        int lowerY = Math.min(by, prevY);
                        if (!deckTiles.contains(pack(wx, lowerY, wz))) {
                            setB(wx, lowerY, wz, trimBlk);
                        }
                    }
                    if ((isEdge || i % 4 == 0) && !deckTiles.contains(pack(wx, by - 1, wz))) {
                        setB(wx, by - 1, wz, trimBlk, SH_SLAB_TOP);
                    }
                }
                if (railBlk != AIR && hw >= 2 && i > 2 && i < steps - 2 && i % 4 == 0) {
                    boolean isLight = lightBlk != AIR && Math.abs(i - Math.round(steps * 0.5)) <= 2;
                    for (int s : new int[]{-1, 1}) {
                        int wx = (int) Math.round(bx + rx * s * hw);
                        int wz = (int) Math.round(bz + rz * s * hw);
                        setB(wx, by + 1, wz, isLight ? trimBlk : railBlk, SH_FENCE);
                        if (isLight) setB(wx, by + 2, wz, lightBlk);
                    }
                }
                prevY = by;
            }
        }

        void buildCrystalSpike(double x0, double y0, double z0, double vx, double vy, double vz,
                               double len, double rad0, int mainBlk, int tipBlk) {
            int steps = Math.max(8, (int) Math.ceil(len * 3.2));
            int px0 = (int) Math.round(x0), py0 = (int) Math.round(y0), pz0 = (int) Math.round(z0);
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int ix = (int) Math.round(x0 + vx * len * t);
                int iy = (int) Math.round(y0 + vy * len * t);
                int iz = (int) Math.round(z0 + vz * len * t);
                int blk = t > 0.72 ? tipBlk : mainBlk;
                if (ix != px0) setB(ix, py0, pz0, blk);
                if (iy != py0) setB(ix, iy, pz0, blk);
                setB(ix, iy, iz, blk);
                px0 = ix;
                py0 = iy;
                pz0 = iz;
                double r = Math.max(0.55, rad0 * (1.0 - t * 0.76));
                int ri = (int) Math.ceil(r);
                for (int dx = -ri; dx <= ri; dx++) {
                    for (int dy = -ri; dy <= ri; dy++) {
                        for (int dz = -ri; dz <= ri; dz++) {
                            if (Math.sqrt(dx * dx + dy * dy + dz * dz) <= r) {
                                setB(ix + dx, iy + dy, iz + dz, blk);
                            }
                        }
                    }
                }
            }
        }

        void buildSakuraTree(int cx, int baseY, int cz, int leanX, int leanZ, int h) {
            int tx = cx, tz = cz;
            for (int y = 1; y <= h; y++) {
                if (y == 3) { setB(tx, baseY + y, tz, CHERRY_WOOD); tx += leanX; }
                if (y == 4) { setB(tx, baseY + y, tz, CHERRY_WOOD); tz += leanZ; }
                setB(tx, baseY + y, tz, CHERRY_WOOD);
                if (y == 1) {
                    setB(cx - leanX, baseY + 1, cz, CHERRY_WOOD);
                    setB(cx, baseY + 1, cz - leanZ, CHERRY_WOOD);
                }
                if (y == h) {
                    setB(tx + leanX, baseY + y, tz, CHERRY_WOOD);
                    setB(tx, baseY + y, tz + leanZ, CHERRY_WOOD);
                }
            }
            double[][] puffs = {
                    {0, 0, 0, 2.7},
                    {leanX * 1.4, 0, leanZ * 1.4, 2.2},
                    {-leanX, 1, -leanZ, 1.9},
                    {0, 2, 0, 1.8}
            };
            for (double[] p : puffs) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dy = -1; dy <= 2; dy++) {
                        for (int dz = -3; dz <= 3; dz++) {
                            double d = Math.sqrt(dx * dx + (dy * 1.35) * (dy * 1.35) + dz * dz);
                            if (d <= p[3]) {
                                int wx = (int) Math.round(tx + p[0] + dx);
                                int wy = (int) Math.round(baseY + h + p[1] + dy);
                                int wz = (int) Math.round(tz + p[2] + dz);
                                if (getB(wx, wy, wz) == AIR) {
                                    setB(wx, wy, wz, hash3(wx, wy, wz, 71) < 0.45 ? CHERRY_LEAVES_LIGHT : CHERRY_LEAVES);
                                }
                            }
                        }
                    }
                }
            }
        }

        void buildSnowPine(int cx, int baseY, int cz, int h) {
            for (int y = 1; y <= h; y++) setB(cx, baseY + y, cz, SPRUCE_WOOD);
            for (int dy = 0; dy <= 5; dy++) {
                double r = dy >= 4 ? 0.6 : (dy >= 2 ? 1.6 : 2.3);
                int wy = baseY + h - 3 + dy;
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.hypot(dx, dz) <= r && getB(cx + dx, wy, cz + dz) == AIR) {
                            setB(cx + dx, wy, cz + dz, SPRUCE_LEAVES);
                            if (dy >= 3 && getB(cx + dx, wy + 1, cz + dz) == AIR && (Math.abs(dx) + Math.abs(dz) <= 1)) {
                                setB(cx + dx, wy + 1, cz + dz, SNOW_BLOCK, SH_SLAB_BOT);
                            }
                        }
                    }
                }
            }
            setB(cx, baseY + h + 3, cz, SPRUCE_LEAVES);
        }

        void buildJungleTree(int cx, int baseY, int cz, int leanX, int leanZ, int h) {
            int tx = cx, tz = cz;
            for (int y = 1; y <= h; y++) {
                if (y == 3) { setB(tx, baseY + y, tz, JUNGLE_WOOD); tx += leanX; }
                if (y == 5) { setB(tx, baseY + y, tz, JUNGLE_WOOD); tz += leanZ; }
                setB(tx, baseY + y, tz, JUNGLE_WOOD);
                if (y == 1) {
                    setB(cx - leanX, baseY + 1, cz, JUNGLE_WOOD);
                    setB(cx, baseY + 1, cz - leanZ, JUNGLE_WOOD);
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dy = -1; dy <= 2; dy++) {
                        double r = dy == 2 ? 1.5 : (dy == 1 ? 2.6 : 3.2);
                        if (Math.hypot(dx, dz) <= r) {
                            int wx = tx + dx, wy = baseY + h + dy, wz = tz + dz;
                            if (getB(wx, wy, wz) == AIR) setB(wx, wy, wz, JUNGLE_LEAVES);
                        }
                    }
                }
            }
        }

        void buildGiantMushroom(int cx, int baseY, int cz, int h, double capR,
                                int stalkBlk, int capBlk, int gillBlk, int leanX, int leanZ) {
            int sx = cx, sz = cz;
            for (int y = 1; y <= h; y++) {
                if (y == (h / 2) && (leanX != 0 || leanZ != 0)) {
                    setB(sx, baseY + y, sz, stalkBlk);
                    if (leanX != 0) { sx += leanX; setB(sx, baseY + y, sz, stalkBlk); }
                    if (leanZ != 0) { sz += leanZ; setB(sx, baseY + y, sz, stalkBlk); }
                }
                setB(sx, baseY + y, sz, stalkBlk);
                if (y <= 2) {
                    setB(cx + 1, baseY + y, cz, stalkBlk); setB(cx - 1, baseY + y, cz, stalkBlk);
                    setB(cx, baseY + y, cz + 1, stalkBlk); setB(cx, baseY + y, cz - 1, stalkBlk);
                }
            }
            int capY = baseY + h;
            int ri = (int) Math.ceil(capR);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > capR + 0.2) continue;
                    if (d < capR - 0.6) {
                        setB(sx + dx, capY - 1, sz + dz, ((dx + dz) & 1) == 0 ? gillBlk : stalkBlk);
                    }
                    int rimDrop = d > capR - 0.8 ? 1 : 0;
                    setB(sx + dx, capY - rimDrop, sz + dz, capBlk);
                    if (rimDrop == 0) setB(sx + dx, capY, sz + dz, capBlk);
                    if (d <= capR - 1.5) setB(sx + dx, capY + 1, sz + dz, capBlk, SH_SLAB_BOT);
                }
            }
        }

        void placeSlimeBouncePad(int x, int y, int z, int destX, int destY, int destZ, int arcPeak,
                                 int rimBlk, String label, ChatFormatting col) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean edge = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    setB(x + dx, y, z + dz, edge ? rimBlk : SLIME_BLOCK);
                    setB(x + dx, y - 1, z + dz, rimBlk);
                }
            }
            setB(x, y - 1, z, SEA_LANTERN);
            BlockPos worldPad = origin.offset(x, y, z);
            Vec3 worldDest = new Vec3(origin.getX() + destX + 0.5, origin.getY() + destY + 0.1, origin.getZ() + destZ + 0.5);
            pads.add(ArenaLaunchPad.of(worldPad, worldDest, origin.getY() + arcPeak, label, col));
        }

        void placeDuelSpawns(int x1, int y1, int z1, int x2, int y2, int z2, int trimBlk) {
            for (int[] sp : new int[][]{{x1, y1, z1, SPAWN_P1}, {x2, y2, z2, SPAWN_P2}}) {
                int sx = sp[0], sy = sp[1], sz = sp[2], blk = sp[3];
                fillBox(sx - 1, sy, sz - 1, sx + 1, sy, sz + 1, trimBlk);
                setB(sx, sy, sz, blk);
                fillBox(sx - 1, sy + 1, sz - 1, sx + 1, sy + 3, sz + 1, AIR);
            }
            this.spawnA = new Vec3(origin.getX() + x1 + 0.5, origin.getY() + y1 + 1.0, origin.getZ() + z1 + 0.5);
            this.spawnB = new Vec3(origin.getX() + x2 + 0.5, origin.getY() + y2 + 1.0, origin.getZ() + z2 + 0.5);
            this.yawA = faceYaw(x1, z1, x2, z2);
            this.yawB = faceYaw(x2, z2, x1, z1);
            this.spawns.clear();
            this.spawnYaws.clear();
            this.spawns.add(spawnA);
            this.spawns.add(spawnB);
            this.spawnYaws.add(yawA);
            this.spawnYaws.add(yawB);
        }

        void placeFFASpawns(int[][] pts, int trimBlk) {
            int[] centerBlocks = {
                    DIAMOND_BLOCK, REDSTONE_BLOCK, EMERALD_BLOCK, GOLD_BLOCK,
                    LAPIS_BLOCK, AMETHYST_BLOCK, COPPER_BLOCK, QUARTZ_BRICKS
            };
            this.spawns.clear();
            this.spawnYaws.clear();
            for (int i = 0; i < pts.length; i++) {
                int sx = pts[i][0], sy = pts[i][1], sz = pts[i][2];
                fillBox(sx - 1, sy, sz - 1, sx + 1, sy, sz + 1, trimBlk);
                setB(sx, sy, sz, centerBlocks[i % centerBlocks.length]);
                fillBox(sx - 1, sy + 1, sz - 1, sx + 1, sy + 3, sz + 1, AIR);
                Vec3 pos = new Vec3(origin.getX() + sx + 0.5, origin.getY() + sy + 1.0, origin.getZ() + sz + 0.5);
                float yaw = faceYaw(sx, sz, 0, 0);
                this.spawns.add(pos);
                this.spawnYaws.add(yaw);
            }
            if (!spawns.isEmpty()) {
                this.spawnA = spawns.get(0);
                this.yawA = spawnYaws.get(0);
                this.spawnB = spawns.size() > 1 ? spawns.get(1) : spawnA;
                this.yawB = spawnYaws.size() > 1 ? spawnYaws.get(1) : yawA;
            }
        }

        /**
         * Global watertight containment pass: ensures NO {@code WATER} or {@code LAVA} voxel is ever
         * horizontally adjacent to or directly above {@code AIR} or a non-full leaky shape!
         */
        void sealFluidLeaks(int wallSealBlock) {
            List<int[]> fluids = new ArrayList<>();
            for (var entry : voxels.entrySet()) {
                int blk = entry.getValue() & 0xFF;
                if (blk == WATER || blk == LAVA) {
                    long packed = entry.getKey();
                    int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
                    int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
                    int rz = (int) (packed & 0xFFFFL) - 256;
                    fluids.add(new int[]{rx, ry, rz});
                }
            }
            int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
            for (int[] f : fluids) {
                for (int[] d : dirs) {
                    int nx = f[0] + d[0], ny = f[1] + d[1], nz = f[2] + d[2];
                    int nb = getB(nx, ny, nz);
                    int nshp = getShape(nx, ny, nz);
                    boolean leaky = (nb == AIR)
                            || (nb != WATER && nb != LAVA && (nshp != SH_FULL
                                || nb == LILY_PAD || nb == LANTERN || nb == SOUL_LANTERN
                                || nb == IRON_BARS || nb == CHAIN || nb == COPPER_GRATE));
                    if (leaky) {
                        setB(nx, ny, nz, wallSealBlock, SH_FULL);
                    }
                }
            }
        }

        /**
         * Ensures no gravity-affected {@code SAND} or {@code RED_SAND} block sits over {@code AIR}
         * (e.g. above a carved tunnel ceiling), converting unsupported sand to sandstone so terrain never collapses.
         */
        void sealFallingSand() {
            List<int[]> unsupported = new ArrayList<>();
            for (var entry : voxels.entrySet()) {
                int blk = entry.getValue() & 0xFF;
                if (blk == SAND || blk == RED_SAND || blk == GRAVEL) {
                    long packed = entry.getKey();
                    int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
                    int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
                    int rz = (int) (packed & 0xFFFFL) - 256;
                    if (getB(rx, ry - 1, rz) == AIR) {
                        unsupported.add(new int[]{rx, ry, rz, blk});
                    }
                }
            }
            for (int[] s : unsupported) {
                int solid = s[3] == RED_SAND ? RED_SANDSTONE : (s[3] == GRAVEL ? COBBLE : SANDSTONE);
                setB(s[0], s[1], s[2], solid);
            }
        }

        private static float faceYaw(int fx, int fz, int tx, int tz) {
            double dx = tx - fx;
            double dz = tz - fz;
            return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        }
    }

    private RoundsArenaBuilder() {}

    static Canvas buildCanvas(RoundsMap map) {
        Canvas c = new Canvas(map.getOrigin());
        switch (map) {
            case SAKURA_TORII -> buildSakuraTorii(c);
            case GOTHIC_CATHEDRAL -> buildGothicCathedral(c);
            case SKY_BRIDGES -> buildSkyBridges(c);
            case AMETHYST_CAVERN -> buildAmethystCavern(c);
            case FOUNDRY_SPIRE -> buildFoundrySpire(c);
            case VOID_SANCTUM -> buildVoidSanctum(c);
            case PHARAOH_TOMB -> buildPharaohTomb(c);
            case MAYAN_ZIGGURAT -> buildMayanZiggurat(c);
            case SPORE_HOLLOW -> buildSporeHollow(c);
            case CANYON_TRESTLE -> buildCanyonTrestle(c);
            case PIRATE_GALLEONS -> buildPirateGalleons(c);
            case CHESS_HALL -> buildChessHall(c);
            case CLOCKWORK_GEARS -> buildClockworkGears(c);
            case LEVIATHAN_RIBS -> buildLeviathanRibs(c);
            case HONEY_SKYCOMB -> buildHoneySkycomb(c);
            case SKY_GIRDERS -> buildSkyGirders(c);
            case LOTUS_PADS -> buildLotusPads(c);
            case SKY_WINDMILL -> buildSkyWindmill(c);
            case SPACE_STATION -> buildSpaceStation(c);
            case MATRIX_CONSTRUCT -> buildMatrixConstruct(c);
            case CYBERPUNK_ROOFTOPS -> buildCyberpunkRooftops(c);
            case ATLANTIS_SANCTUM -> buildAtlantisSanctum(c);
            case STEAMPUNK_AIRSHIP -> buildSteampunkAirship(c);
            case GLACIAL_CANYON -> buildGlacialCanyon(c);
            case SUNKEN_COLOSSEUM -> buildSunkenColosseum(c);
            case BLACKHEART_CAVERN -> buildBlackheartCavern(c);
            case AETHERIA_CITADEL -> buildAetheriaCitadel(c);
        }
        int sealBlk = switch (map) {
            case AMETHYST_CAVERN -> CALCITE;
            case FOUNDRY_SPIRE, BLACKHEART_CAVERN -> OBSIDIAN;
            case ATLANTIS_SANCTUM, AETHERIA_CITADEL -> DARK_PRISMARINE;
            case MAYAN_ZIGGURAT -> MOSSY_STONE_BRICKS;
            default -> STONE_BRICKS;
        };
        c.sealFluidLeaks(sealBlk);
        c.sealFallingSand();
        return c;
    }

    public static BuiltArena buildMap(ServerLevel level, RoundsMap map) {
        BlockPos origin = map.getOrigin();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        int chunkR = map.isTitanOnly() ? 40 : (map.isMultiplayer() ? 34 : 24);
        int clearR = map.isTitanOnly() ? 36 : (map.isMultiplayer() ? 31 : 22);

        // Force-load chunks covering the full arena + spectator deck
        for (int cx = (ox - chunkR) >> 4; cx <= (ox + chunkR) >> 4; cx++) {
            for (int cz = (oz - chunkR) >> 4; cz <= (oz + chunkR) >> 4; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }

        // Clear any old blocks in this map's box
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = ox - clearR; x <= ox + clearR; x++) {
            for (int z = oz - clearR; z <= oz + clearR; z++) {
                for (int y = oy + 1; y < oy + LOBBY_OFFSET_Y; y++) {
                    if (!level.getBlockState(cursor.set(x, y, z)).isAir()) {
                        level.setBlock(cursor, air, GalleryVoxelKit.FAST_FLAGS);
                    }
                }
            }
        }

        Canvas c = buildCanvas(map);

        // Flush canvas voxels to ServerLevel (pass 1: solid/non-dependent blocks, pass 2: lanterns/lily pads/cacti bottom-to-top!)
        List<long[]> deferred = new ArrayList<>();
        int minX = ox - 20, maxX = ox + 20, minY = oy + 8, maxY = oy + 42, minZ = oz - 20, maxZ = oz + 20;

        for (var entry : c.voxels.entrySet()) {
            long packed = entry.getKey();
            int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
            int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
            int rz = (int) (packed & 0xFFFFL) - 256;
            int wx = ox + rx, wy = oy + ry, wz = oz + rz;
            if (wx < minX) minX = wx;
            if (wx > maxX) maxX = wx;
            if (wy < minY) minY = wy;
            if (wy > maxY) maxY = wy;
            if (wz < minZ) minZ = wz;
            if (wz > maxZ) maxZ = wz;

            int val = entry.getValue();
            int blk = val & 0xFF;
            int shp = (val >>> 8) & 0xFF;

            if (blk == LANTERN || blk == SOUL_LANTERN || blk == LILY_PAD || blk == CACTUS || blk == CACTUS_FLOWER) {
                deferred.add(new long[]{rx, ry, rz, blk, shp});
                continue;
            }
            BlockState state = resolveState(blk, shp, false);
            GalleryVoxelKit.setState(level, wx, wy, wz, state);
        }

        // Sort deferred blocks ascending by Y so multi-block cactus stalks & cactus flowers always have support beneath them
        deferred.sort(java.util.Comparator.comparingLong(a -> a[1]));
        for (long[] d : deferred) {
            int rx = (int) d[0], ry = (int) d[1], rz = (int) d[2];
            int blk = (int) d[3], shp = (int) d[4];
            boolean hanging = (blk == LANTERN || blk == SOUL_LANTERN)
                    && c.getB(rx, ry - 1, rz) == AIR
                    && c.getB(rx, ry + 1, rz) != AIR;
            BlockState state = resolveState(blk, shp, hanging);
            GalleryVoxelKit.setState(level, ox + rx, oy + ry, oz + rz, state);
        }

        // Pass 3: Connect fences, walls, iron bars, glass panes, and stair corners cleanly!
        for (var entry : c.voxels.entrySet()) {
            long packed = entry.getKey();
            int val = entry.getValue();
            int blk = val & 0xFF;
            int shp = (val >>> 8) & 0xFF;
            if (shp == SH_WALL || shp == SH_FENCE || (shp >= SH_STAIR_N && shp <= SH_USTAIR_W) || blk == IRON_BARS) {
                int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
                int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
                int rz = (int) (packed & 0xFFFFL) - 256;
                cursor.set(ox + rx, oy + ry, oz + rz);
                BlockState cur = level.getBlockState(cursor);
                BlockState updated = Block.updateFromNeighbourShapes(cur, level, cursor);
                if (!updated.equals(cur)) {
                    level.setBlock(cursor, updated, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Build elevated Glass Lobby & Spectator Observation Deck cleanly overhead (world Y = oy + LOBBY_OFFSET_Y)
        buildGlassSpectatorDeck(level, ox, oy + LOBBY_OFFSET_Y, oz);

        Vec3 lobbySpawn = new Vec3(ox + 0.5, oy + LOBBY_OFFSET_Y + 1.0, oz + 0.5);
        double voidDeathY = oy + 5.0; // World Y=85 (below all floating islands & tunnels)
        BuiltArena built = new BuiltArena(
                map,
                origin,
                c.spawnA, c.yawA,
                c.spawnB, c.yawB,
                List.copyOf(c.spawns),
                List.copyOf(c.spawnYaws),
                lobbySpawn,
                List.copyOf(c.pads),
                minX, maxX, minY, maxY, minZ, maxZ,
                voidDeathY
        );
        clearArenaEntities(level, built);
        return built;
    }

    private static void buildGlassSpectatorDeck(ServerLevel level, int ox, int ly, int oz) {
        io.github.landrcy.finlandia.hub.SkyParkourLobbyBuilder.build(
                level, ox, ly, oz, Blocks.STAINED_GLASS.cyan());
    }

    // =========================================================================
    // MAP 1: SAKURA TORII COURTYARD (33×33 Clean Open + Koi Pond + Culvert)
    // =========================================================================
    private static void buildSakuraTorii(Canvas c) {
        int R = 16;
        var topMap = c.buildCompactSlab(R, R, (x, z) -> {
            if (Math.abs(x) > 10) return 20;
            return 19;
        }, (x, y, z, d) -> {
            double pondDist = Math.abs(x - Math.sin(z * 0.22) * 1.6);
            if (pondDist < 2.4 && Math.abs(z) < 13) return WATER;
            if (Math.abs(z) <= 2 && Math.abs(x) <= 13) return hash2(x, z, 11) < 0.55 ? STONE_BRICKS : ANDESITE;
            double n = hash2(x, z, 12);
            if (Math.abs(x) > 10 && Math.abs(z) < 6) return n < 0.65 ? STONE_BRICKS : ANDESITE;
            return n < 0.52 ? GRASS : (n < 0.78 ? MOSS : MOSSY_STONE_BRICKS);
        }, (x, y, z) -> hash3(x, y, z, 13) < 0.5 ? COBBLE : STONE,
           (x, y, z) -> hash3(x, y, z, 14) < 0.5 ? DEEPSLATE_BRICKS : STONE_BRICKS, 1.80);

        // Glowing sea-lantern pebbles & lily pads in flush Y=19 Koi Pond (zero sunken water traps!)
        for (int[] pt : new int[][]{{0, -6}, {1, -9}, {-1, 6}, {0, 9}, {1, -4}, {-1, 4}}) {
            c.setB(pt[0], 18, pt[1], SEA_LANTERN);
            if (Math.abs(pt[1]) >= 6) c.setB(pt[0], 20, pt[1], LILY_PAD);
        }

        // Sub-Pond Stone Culvert Tunnels (Y=13..16, safely below Y=18 Koi Pond with watertight Y=17 ceiling!)
        TunnelPal tunPal = new TunnelPal(STONE_BRICKS, MOSSY_COBBLE, DEEPSLATE_BRICKS, STONE_BRICKS, DARK_OAK_PLANKS, LANTERN);
        c.carveTunnel(-8, -9, 8, -9, 13, tunPal);
        c.carveTunnel(-8,  9, 8,  9, 13, tunPal);
        c.carveTunnelStair(-13, -9,  1, 0, 19, 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair( 13, -9, -1, 0, 19, 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair(-13,  9,  1, 0, 19, 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair( 13,  9, -1, 0, 19, 13, STONE_BRICKS, DEEPSLATE_BRICKS);

        // Arched Japanese Timber & Crimson Footbridge across Mid
        for (int x = -4; x <= 4; x++) {
            int lift = Math.abs(x) <= 1 ? 2 : (Math.abs(x) <= 3 ? 1 : 0);
            int py = 19 + lift;
            for (int z = -2; z <= 2; z++) {
                c.setB(x, py, z, Math.abs(z) == 2 ? CRIMSON_LACQUER : SPRUCE_PLANKS);
                if (Math.abs(x) == 4) c.setB(x, py, z, SPRUCE_PLANKS, x < 0 ? SH_STAIR_E : SH_STAIR_W);
                if (Math.abs(x) == 2) c.setB(x, py + 1, z, SPRUCE_PLANKS, x < 0 ? SH_STAIR_E : SH_STAIR_W);
            }
            if (Math.abs(x) <= 3) {
                c.setB(x, py + 1, -2, CRIMSON_LACQUER, SH_FENCE);
                c.setB(x, py + 1,  2, CRIMSON_LACQUER, SH_FENCE);
                if (Math.abs(x) == 3) {
                    c.setB(x, py + 2, -2, LANTERN);
                    c.setB(x, py + 2,  2, LANTERN);
                }
            }
        }

        // Grand Sculpted Japanese Torii Gate framing Mid
        for (int pz : new int[]{-5, 5}) {
            c.fillBox(-1, 19, pz - 1, 1, 20, pz + 1, POLISHED_BLACKSTONE);
            for (int y = 21; y <= 28; y++) c.setB(0, y, pz, CRIMSON_LACQUER);
            c.setB(0, 26, pz - Integer.signum(pz), CRIMSON_TRIM, pz > 0 ? SH_USTAIR_S : SH_USTAIR_N);
        }
        for (int z = -7; z <= 7; z++) c.setB(0, 26, z, CRIMSON_LACQUER);
        c.setB(0, 27, 0, GOLD_BLOCK);
        c.setB(0, 28, 0, POLISHED_BLACKSTONE);
        for (int z = -8; z <= 8; z++) {
            int upturned = Math.abs(z) >= 7 ? 1 : 0;
            c.setB(0, 28 + upturned, z, CRIMSON_LACQUER);
            c.setB(-1, 29 + upturned, z, POLISHED_BLACKSTONE, SH_STAIR_E);
            c.setB( 0, 29 + upturned, z, POLISHED_BLACKSTONE);
            c.setB( 1, 29 + upturned, z, POLISHED_BLACKSTONE, SH_STAIR_W);
        }
        c.setB(0, 25, -3, LANTERN);
        c.setB(0, 25,  3, LANTERN);

        // Low Zen Garden Cover: Toro Lanterns & Flank Peek Blocks
        for (int[] pt : new int[][]{{-7, -4}, {7, 4}, {-7, 4}, {7, -4}}) {
            int cx = pt[0], cz = pt[1], h = c.getH(topMap, cx, cz);
            c.setB(cx, h + 1, cz, MOSSY_STONE_BRICKS);
            c.setB(cx, h + 2, cz, STONE_BRICKS, SH_WALL);
            c.setB(cx, h + 3, cz, LANTERN);
            c.setB(cx, h + 4, cz, POLISHED_BLACKSTONE, SH_SLAB_BOT);
            c.setB(cx, h + 1, cz + Integer.signum(cz), TUFF_BRICKS);
            c.setB(cx, h + 2, cz + Integer.signum(cz), TUFF_BRICKS, SH_SLAB_BOT);
        }

        // 4 Lush Winding Sakura Trees (clear of Z=±9 tunnel stair entrances!)
        c.buildSakuraTree(-13, c.getH(topMap, -13, -13), -13,  1,  1, 5);
        c.buildSakuraTree( 13, c.getH(topMap,  13,  13),  13, -1, -1, 5);
        c.buildSakuraTree(-13, c.getH(topMap, -13,  13),  13,  1, -1, 4);
        c.buildSakuraTree( 13, c.getH(topMap,  13, -13), -13, -1,  1, 4);

        c.placeDuelSpawns(-13, c.getH(topMap, -13, 0), 0, 13, c.getH(topMap, 13, 0), 0, POLISHED_BLACKSTONE);
    }

    // =========================================================================
    // MAP 2: OBSIDIAN VAULTED CATHEDRAL (31×35 100% Enclosed Gothic Interior)
    // =========================================================================
    private static void buildGothicCathedral(Canvas c) {
        int RX = 15, RZ = 17;
        c.buildCompactSlab(RX, RZ, (x, z) -> 18, (x, y, z, d) -> {
            if (Math.abs(x) <= 2 && Math.abs(z) <= 13) return ((x + z) & 1) == 0 ? WOOL_RED : RED_NETHER_BRICKS;
            if (Math.abs(x) <= 5) return ((x + z) & 1) == 0 ? CALCITE : DEEPSLATE_TILES;
            return hash2(x, z, 21) < 0.55 ? DEEPSLATE_BRICKS : POLISHED_BLACKSTONE;
        }, (x, y, z) -> DEEPSLATE, (x, y, z) -> BLACKSTONE, 2.05);

        // Under-Nave Crypt Cross Tunnel (entrances cleanly clear of spawns at z=±14!)
        TunnelPal tunPal = new TunnelPal(DEEPSLATE_TILES, POLISHED_BLACKSTONE, OBSIDIAN, DEEPSLATE_BRICKS, GILDED_BLACKSTONE, SOUL_LANTERN);
        c.carveTunnel(-8, 0, 8, 0, 13, tunPal);
        c.carveTunnel(0, -8, 0, 8, 13, tunPal);
        c.carveTunnelStair(-12, 0,  1, 0, 18, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair( 12, 0, -1, 0, 18, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0, -11, 0,  1, 18, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0,  11, 0, -1, 18, 13, DEEPSLATE_BRICKS, OBSIDIAN);

        // Full Enclosed Gothic Outer Walls + Stained Glass Rose & Lancet Windows
        for (int y = 19; y <= 28; y++) {
            for (int z = -16; z <= 16; z++) {
                for (int sx : new int[]{-14, 14}) {
                    boolean isButtress = Math.abs(z) % 4 == 0;
                    boolean isLancet = !isButtress && Math.abs(z) % 4 == 2 && y >= 21 && y <= 26 && Math.abs(z) <= 12;
                    if (isLancet) {
                        c.setB(sx, y, z, (y % 2 == 0) ? GLASS_CYAN : GLASS_PURPLE);
                    } else {
                        c.setB(sx, y, z, isButtress ? POLISHED_BLACKSTONE : (y == 19 || y == 28 ? GILDED_BLACKSTONE : DEEPSLATE_BRICKS));
                    }
                    if (isButtress && y <= 27) {
                        c.setB(sx + Integer.signum(sx), y, z, y == 27 ? GILDED_BLACKSTONE : DEEPSLATE_TILES);
                    }
                }
            }
            for (int x = -14; x <= 14; x++) {
                for (int sz : new int[]{-16, 16}) {
                    double dRose = Math.hypot(x, y - 24);
                    if (dRose <= 3.6) {
                        int col = dRose < 1.3 ? GLASS_AMBER : (dRose < 2.5 ? GLASS_ROSE : GLASS_PURPLE);
                        c.setB(x, y, sz, (x == 0 || y == 24) && dRose > 1.3 ? DEEPSLATE_TILES : col);
                    } else {
                        boolean isCol = (Math.abs(x) == 14 || Math.abs(x) == 6);
                        c.setB(x, y, sz, isCol ? POLISHED_BLACKSTONE : DEEPSLATE_BRICKS);
                    }
                }
            }
        }

        // 100% Enclosed Pointed Gothic Ribbed Vaulted Roof
        for (int step = 0; step <= 7; step++) {
            int y = 28 + step;
            int xL = -14 + step * 2, xR = 14 - step * 2;
            for (int z = -16; z <= 16; z++) {
                boolean isRib = Math.abs(z) % 4 == 0;
                int blk = isRib ? GILDED_BLACKSTONE : DEEPSLATE_TILES;
                for (int k = 0; k < 2; k++) {
                    if (xL + k <= xR - k) {
                        c.setB(xL + k, y, z, blk);
                        c.setB(xR - k, y, z, blk);
                        if (step < 7 && k == 0) {
                            c.setB(xL + k, y + 1, z, isRib ? POLISHED_BLACKSTONE : DEEPSLATE_TILES, SH_STAIR_E);
                            c.setB(xR - k, y + 1, z, isRib ? POLISHED_BLACKSTONE : DEEPSLATE_TILES, SH_STAIR_W);
                        }
                    }
                }
                if (isRib && step > 0 && step < 7) {
                    c.setB(xL, y - 1, z, POLISHED_BLACKSTONE, SH_USTAIR_W);
                    c.setB(xR, y - 1, z, POLISHED_BLACKSTONE, SH_USTAIR_E);
                }
            }
            for (int x = xL; x <= xR; x++) {
                c.setB(x, y, -16, Math.abs(x) <= 1 ? GLASS_AMBER : DEEPSLATE_BRICKS);
                c.setB(x, y,  16, Math.abs(x) <= 1 ? GLASS_AMBER : DEEPSLATE_BRICKS);
            }
        }
        for (int z = -16; z <= 16; z++) c.setB(0, 35, z, z % 4 == 0 ? GILDED_BLACKSTONE : POLISHED_BLACKSTONE);

        // Elevated East & West Cloister Balconies + Stairways + Bookshelf Alcoves
        for (int sx : new int[]{-1, 1}) {
            c.fillBox(sx * 9, 23, -10, sx * 13, 23, 10, DEEPSLATE_TILES);
            for (int z = -12; z <= 12; z += 4) {
                int yStart = (z == 0) ? 23 : 19; // Keep East/West crypt tunnel entrances (z=-1..1) 100% open!
                for (int y = yStart; y <= 28; y++) c.setB(sx * 9, y, z, y == 23 ? GILDED_BLACKSTONE : POLISHED_BLACKSTONE);
                if (z < 12) {
                    if (z != 0) c.setB(sx * 9, 22, z + 1, DEEPSLATE_BRICKS, SH_USTAIR_N);
                    if (z + 4 != 0) c.setB(sx * 9, 22, z + 3, DEEPSLATE_BRICKS, SH_USTAIR_S);
                }
            }
            // Twin flanking pillars at z=±2 cleanly frame both East & West tunnel stair archways
            for (int fz : new int[]{-2, 2}) {
                for (int y = 19; y <= 22; y++) c.setB(sx * 9, y, fz, POLISHED_BLACKSTONE);
            }
            for (int z = -10; z <= 10; z++) {
                if (Math.abs(z) % 4 != 0) c.setB(sx * 9, 24, z, DEEPSLATE_BRICKS, SH_WALL);
                if (Math.abs(z) % 8 == 4) c.setB(sx * 9, 25, z, SOUL_LANTERN);
            }
            for (int sz : new int[]{-1, 1}) {
                for (int step = 0; step < 5; step++) {
                    int wz = sz * (15 - step);
                    c.fillBox(sx * 10, 19, wz, sx * 12, 19 + step, wz, DEEPSLATE_BRICKS);
                    for (int wx = 10; wx <= 12; wx++) {
                        c.setB(sx * wx, 19 + step, wz, STONE_BRICKS, sz > 0 ? SH_STAIR_N : SH_STAIR_S);
                    }
                }
            }
            for (int bz : new int[]{-6, 6}) {
                c.fillBox(sx * 13, 19, bz - 1, sx * 13, 21, bz + 1, BOOKSHELF);
            }
        }

        // Hanging Chained Gothic Chandeliers + Oak Pew Cover + Central Altar
        for (int cz : new int[]{-8, 0, 8}) {
            for (int y = 27; y <= 34; y++) c.setB(0, y, cz, CHAIN);
            c.setB(0, 26, cz, GILDED_BLACKSTONE);
            for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                c.setB(d[0], 26, cz + d[1], IRON_BARS);
                c.setB(d[0], 27, cz + d[1], cz == 0 ? LANTERN : SOUL_LANTERN);
            }
        }
        for (int pz : new int[]{-6, -2, 2, 6}) {
            for (int sx : new int[]{-1, 1}) {
                for (int dx = 4; dx <= 6; dx++) {
                    c.setB(sx * dx, 19, pz, DARK_OAK_PLANKS, pz > 0 ? SH_STAIR_N : SH_STAIR_S);
                }
                c.setB(sx * 3, 19, pz, POLISHED_BLACKSTONE, SH_SLAB_BOT);
            }
        }
        c.fillBox(-1, 19, -1, 1, 19, 1, GILDED_BLACKSTONE, SH_SLAB_BOT);
        c.setB(0, 19, 0, RELIC_CORE);

        c.placeDuelSpawns(0, 18, -14, 0, 18, 14, GILDED_BLACKSTONE);
    }

    // =========================================================================
    // MAP 3: SKY-ARCHIPELAGO BRIDGES (5 Floating Islands + 6 Arched Bridges)
    // =========================================================================
    private static void buildSkyBridges(Canvas c) {
        TopFn islTop = (x, y, z, d) -> {
            if (d < 0.45) return ((x + z) & 1) == 0 ? QUARTZ_BRICKS : QUARTZ;
            if (d < 0.72) return hash2(x, z, 31) < 0.5 ? GRASS : MOSS;
            return hash2(x, z, 32) < 0.5 ? PRISMARINE_BRICKS : STONE_BRICKS;
        };
        SubFn islSub = (x, y, z) -> hash3(x, y, z, 33) < 0.5 ? STONE : COBBLE;
        SubFn islDeep = (x, y, z) -> hash3(x, y, z, 34) < 0.5 ? ANDESITE : DEEPSLATE;

        c.buildFloatingIsland(-15, 20, 0, 5.6, 10, islTop, islSub, islDeep, 11);
        c.buildFloatingIsland( 15, 20, 0, 5.6, 10, islTop, islSub, islDeep, 22);
        c.buildFloatingIsland(0, 22, 0, 6.6, 13, (x, y, z, d) -> {
            double r = Math.hypot(x, z);
            if (r < 1.6) return GOLD_BLOCK;
            if (x == 0 || z == 0) return PRISMARINE_BRICKS;
            if (r < 4.4) return ((x + z) & 1) == 0 ? QUARTZ : QUARTZ_BRICKS;
            return d < 0.85 ? GRASS : STONE_BRICKS;
        }, islSub, islDeep, 33);
        c.buildFloatingIsland(0, 18, -14, 4.6, 9, islTop, islSub, islDeep, 44);
        c.buildFloatingIsland(0, 18,  14, 4.6, 9, islTop, islSub, islDeep, 55);

        // Arched Bridges connecting all 5 islands
        c.buildArchedBridge(-10, 20, 0, -5, 22, 0, 1.5, 1.2, QUARTZ_BRICKS, PRISMARINE_BRICKS, QUARTZ, SEA_LANTERN);
        c.buildArchedBridge( 10, 20, 0,  5, 22, 0, 1.5, 1.2, QUARTZ_BRICKS, PRISMARINE_BRICKS, QUARTZ, SEA_LANTERN);
        c.buildArchedBridge(-13, 20, -4, -3, 18, -13, 1.0, 1.3, OAK_PLANKS, SPRUCE_WOOD, OAK_WOOD, LANTERN);
        c.buildArchedBridge( 13, 20, -4,  3, 18, -13, 1.0, 1.3, OAK_PLANKS, SPRUCE_WOOD, OAK_WOOD, LANTERN);
        c.buildArchedBridge(-13, 20,  4, -3, 18,  13, 1.0, 1.3, OAK_PLANKS, SPRUCE_WOOD, OAK_WOOD, LANTERN);
        c.buildArchedBridge( 13, 20,  4,  3, 18,  13, 1.0, 1.3, OAK_PLANKS, SPRUCE_WOOD, OAK_WOOD, LANTERN);
        c.buildArchedBridge(0, 18, -10, 0, 22, -6, 1.0, 0.8, STONE_BRICKS, PRISMARINE_BRICKS, AIR, AIR);
        c.buildArchedBridge(0, 18,  10, 0, 22,  6, 1.0, 0.8, STONE_BRICKS, PRISMARINE_BRICKS, AIR, AIR);

        // Sculpted Marble Sun-Arches on Spawn Islands
        for (int sx : new int[]{-1, 1}) {
            int ax = sx * 17;
            for (int dz : new int[]{-3, 3}) {
                for (int y = 21; y <= 26; y++) c.setB(ax, y, dz, (y == 21 || y == 26) ? GOLD_BLOCK : QUARTZ_PILLAR);
            }
            c.setB(ax, 26, -2, QUARTZ_BRICKS, SH_USTAIR_N);
            c.setB(ax, 26,  2, QUARTZ_BRICKS, SH_USTAIR_S);
            for (int z = -2; z <= 2; z++) c.setB(ax, 27, z, z == 0 ? GOLD_BLOCK : QUARTZ_BRICKS);
            c.setB(ax, 28, -1, PRISMARINE_BRICKS, SH_STAIR_S);
            c.setB(ax, 28,  1, PRISMARINE_BRICKS, SH_STAIR_N);
            c.setB(ax, 28,  0, SEA_LANTERN);
            for (int dz : new int[]{-2, 2}) {
                c.setB(sx * 12, 21, dz, QUARTZ_BRICKS);
                c.setB(sx * 12, 22, dz, PRISMARINE_BRICKS, SH_SLAB_BOT);
            }
        }

        // Central Sun-Dial Shrine Columns & Floating Gold Ring Canopy
        for (int[] p : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            int cx = p[0], cz = p[1];
            for (int y = 23; y <= 27; y++) c.setB(cx, y, cz, y == 27 ? GOLD_BLOCK : QUARTZ_PILLAR);
            c.setB(cx, 28, cz, SEA_LANTERN);
            c.setB(cx - Integer.signum(cx), 23, cz, QUARTZ_BRICKS, SH_SLAB_BOT);
        }
        for (int k = -2; k <= 2; k++) {
            c.setB(k, 27, -3, QUARTZ_BRICKS, SH_SLAB_TOP);
            c.setB(k, 27,  3, QUARTZ_BRICKS, SH_SLAB_TOP);
            c.setB(-3, 27, k, QUARTZ_BRICKS, SH_SLAB_TOP);
            c.setB( 3, 27, k, QUARTZ_BRICKS, SH_SLAB_TOP);
        }

        // Watch-Rock Islet Weathered Arches
        for (int sz : new int[]{-1, 1}) {
            int iz = sz * 15;
            for (int dx : new int[]{-2, 2}) {
                for (int y = 19; y <= 22; y++) c.setB(dx, y, iz, PRISMARINE_BRICKS);
            }
            for (int x = -2; x <= 2; x++) c.setB(x, 23, iz, x == 0 ? SEA_LANTERN : QUARTZ_BRICKS);
            c.setB(-1, 22, iz, QUARTZ, SH_USTAIR_W);
            c.setB( 1, 22, iz, QUARTZ, SH_USTAIR_E);
        }

        c.placeDuelSpawns(-15, 20, 0, 15, 20, 0, GOLD_BLOCK);
    }

    // =========================================================================
    // MAP 4: AMETHYST CRYSTAL CAVERN (33×33 100% Enclosed Natural Geode Dome)
    // =========================================================================
    private static void buildAmethystCavern(Canvas c) {
        int R = 16, CY = 21;
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double distXZ = Math.hypot(x, z);
                if (distXZ > R + 0.4) continue;
                int floorY = distXZ < 9.5 ? 19 : (distXZ < 12.8 ? 20 : 21);
                for (int y = 10; y <= 34; y++) {
                    double warp = 0.7 * Math.sin(x * 0.28 + z * 0.22) + 0.5 * Math.cos(y * 0.35 - x * 0.2);
                    double dy = (y - CY) * 1.18;
                    double d3 = Math.sqrt(x * x + dy * dy + z * z) + warp;
                    if (y <= floorY && distXZ <= R - 0.5) {
                        int blk;
                        if (y == floorY) {
                            if (distXZ < 3.6) blk = WATER;
                            else if (hash2(x, z, 41) < 0.26) blk = AMETHYST_BLOCK;
                            else if (hash2(x, z, 42) < 0.45) blk = CALCITE;
                            else blk = DEEPSLATE_TILES;
                        } else {
                            blk = y >= floorY - 2 ? DEEPSLATE : BLACKSTONE;
                        }
                        c.setB(x, y, z, blk);
                    } else if (y > floorY && d3 >= 12.8 && d3 <= 15.8) {
                        int blk;
                        if (d3 > 14.8) blk = hash3(x, y, z, 43) < 0.65 ? OBSIDIAN : DEEPSLATE;
                        else if (d3 > 13.8) blk = CALCITE;
                        else blk = hash3(x, y, z, 44) < 0.14 ? AMETHYST_GLOW : (hash3(x, y, z, 45) < 0.45 ? BUDDING_AMETHYST : AMETHYST_BLOCK);
                        c.setB(x, y, z, blk);
                    }
                }
            }
        }
        // Deep Crystal Fissure Cross-Tunnel (floorY=13, headroom Y=14..16, solid Y=17 ceiling; stairs start at ±12 Y=20!)
        TunnelPal tunPal = new TunnelPal(OBSIDIAN, AMETHYST_BLOCK, DEEPSLATE, CALCITE, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.carveTunnel(-5, 0, 5, 0, 13, tunPal);
        c.carveTunnel(0, -5, 0, 5, 13, tunPal);
        c.carveTunnelStair(-12, 0,  1, 0, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair( 12, 0, -1, 0, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0, -12, 0,  1, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0,  12, 0, -1, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);

        // Central flush glowing crystal pool at Y=19 + center stepping stone (zero sunken water traps!)
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= 3.6) {
                    c.setB(dx, 18, dz, ((Math.abs(dx) + Math.abs(dz)) & 1) == 0 ? SEA_LANTERN : AMETHYST_GLOW);
                    c.setB(dx, 19, dz, WATER);
                } else if (dist <= 4.6) {
                    c.setB(dx, 18, dz, DEEPSLATE);
                    c.setB(dx, 19, dz, CALCITE);
                }
            }
        }
        c.fillBox(-1, 19, -1, 1, 19, 1, CALCITE);
        c.setB(0, 19, 0, AMETHYST_GLOW);

        // Diagonal 3D Amethyst Crystal Spikes + Hanging Stalactites
        c.buildCrystalSpike(-6, 19, -5,  0.42, 0.85,  0.32, 6.2, 1.35, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 6, 19,  5, -0.42, 0.85, -0.32, 6.2, 1.35, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike(-5, 19,  6,  0.35, 0.88, -0.32, 5.4, 1.20, BUDDING_AMETHYST, AMETHYST_GLOW);
        c.buildCrystalSpike( 5, 19, -6, -0.35, 0.88,  0.32, 5.4, 1.20, BUDDING_AMETHYST, AMETHYST_GLOW);
        c.buildCrystalSpike(-11, 25, -4,  0.75, 0.45,  0.20, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 11, 25,  4, -0.75, 0.45, -0.20, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( -4, 25, 11,  0.20, 0.45, -0.75, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike(  4, 25,-11, -0.20, 0.45,  0.75, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 0, 32,  0,  0.00,-1.00,  0.00, 5.0, 1.15, BUDDING_AMETHYST, AMETHYST_GLOW);
        c.buildCrystalSpike(-5, 31,  3,  0.18,-0.95, -0.10, 4.2, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 5, 31, -3, -0.18,-0.95,  0.10, 4.2, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);

        // Two Natural Carved Rock Flank Archways
        for (int sz : new int[]{-1, 1}) {
            for (int dx : new int[]{-3, 3}) {
                c.setB(dx, 20, sz * 8, CALCITE);
                c.setB(dx, 21, sz * 8, DEEPSLATE_BRICKS);
            }
            for (int x = -3; x <= 3; x++) {
                c.setB(x, 22, sz * 8, Math.abs(x) == 3 ? DEEPSLATE_BRICKS : CALCITE, Math.abs(x) == 3 ? SH_FULL : SH_SLAB_TOP);
            }
            c.setB(0, 22, sz * 8, AMETHYST_GLOW);
        }

        // Clean spawns with guaranteed 3x3x4 open headroom inside the cavern!
        c.placeDuelSpawns(-8, 20, -6, 8, 20, 6, CALCITE);
    }

    // =========================================================================
    // MAP 5: INFERNAL FOUNDRY SPIRE (35×35 3-Tier Vertical + 4 Bounce Pads)
    // =========================================================================
    private static void buildFoundrySpire(Canvas c) {
        int R = 17;
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.4) continue;
                int bot = d > R - 2 ? 12 : 10;
                int topH = 19;
                if (d < 4.2) topH = 20;
                else if (d < 10.2) topH = 16;
                for (int y = bot; y <= topH; y++) {
                    int blk;
                    if (y == topH) {
                        if (d >= 4.2 && d < 10.2) blk = (d < 5.0 || d > 9.4) ? MAGMA : LAVA;
                        else if (d < 4.2) blk = d < 1.8 ? GILDED_BLACKSTONE : POLISHED_BLACKSTONE;
                        else blk = hash2(x, z, 51) < 0.45 ? POLISHED_BLACKSTONE : (hash2(x, z, 52) < 0.78 ? DEEPSLATE_BRICKS : BASALT);
                    } else {
                        blk = y >= topH - 2 ? BLACKSTONE : OBSIDIAN;
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }

        // Tier 1: Sub-Floor Smelter Ring Tunnel at ±12 (strictly outside the d < 10.2 Lava Crucible — zero lava leaks!)
        TunnelPal tunPal = new TunnelPal(POLISHED_BLACKSTONE, GILDED_BLACKSTONE, OBSIDIAN, DEEPSLATE_BRICKS, RED_NETHER_BRICKS, SHROOMLIGHT);
        c.carveTunnel(-12, -12, 12, -12, 12, tunPal);
        c.carveTunnel(-12,  12, 12,  12, 12, tunPal);
        c.carveTunnel(-12, -12, -12, 12, 12, tunPal);
        c.carveTunnel( 12, -12,  12, 12, 12, tunPal);
        // Tangential North & South stairs along z=±12 (X=-9..-2 and X=9..2: 100% clear of Lava, Bridges & Bounce Pads!)
        c.carveTunnelStair(-9, -12,  1, 0, 19, 12, DEEPSLATE_BRICKS, BLACKSTONE);
        c.carveTunnelStair( 9,  12, -1, 0, 19, 12, DEEPSLATE_BRICKS, BLACKSTONE);

        // Tier 2: 4 Radial Iron-Grate & Gilded Bridges spanning Lava Crucible
        for (int k = -11; k <= 11; k++) {
            if (Math.abs(k) < 4) continue;
            for (int w = -1; w <= 1; w++) {
                c.setB(k, 19, w, Math.abs(w) == 1 ? GILDED_BLACKSTONE : IRON_BLOCK);
                c.setB(w, 19, k, Math.abs(w) == 1 ? GILDED_BLACKSTONE : IRON_BLOCK);
                if (Math.abs(k) == 4) {
                    c.setB(k, 20, w, POLISHED_BLACKSTONE, k < 0 ? SH_STAIR_E : SH_STAIR_W);
                    c.setB(w, 20, k, POLISHED_BLACKSTONE, k < 0 ? SH_STAIR_S : SH_STAIR_N);
                }
            }
        }
        c.setB(0, 21, 0, ANVIL);
        for (int[] p : new int[][]{{-13, -3}, {13, 3}, {-13, 3}, {13, -3}}) {
            int ax = p[0], az = p[1];
            c.setB(ax, 20, az, BASALT);
            c.setB(ax, 21, az, POLISHED_BLACKSTONE, SH_WALL);
            c.setB(ax - Integer.signum(ax), 20, az, ANVIL);
        }

        // Tier 3: Suspended Gilded-Blackstone & Oxidized-Copper Catwalk Ring (Y=25)
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x, z);
                if (d < 9.2 || d > 12.6) continue;
                boolean inner = d < 10.1, outer = d > 11.7;
                c.setB(x, 25, z, inner ? OXIDIZED_COPPER : (outer ? GILDED_BLACKSTONE : DEEPSLATE_TILES));
                if (inner && ((x + z) & 1) == 0) c.setB(x, 26, z, IRON_BARS);
                if (outer && Math.abs(x + z) % 3 == 0) c.setB(x, 26, z, POLISHED_BLACKSTONE, SH_WALL);
            }
        }

        // 4 Towering Foundry Iron Crane Pillars + Hanging Crucible Lanterns
        for (int[] s : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            int sx = s[0], sz = s[1], px = sx * 8, pz = sz * 8;
            for (int y = 16; y <= 31; y++) {
                c.setB(px, y, pz, y % 3 == 0 ? COPPER_BLOCK : POLISHED_BLACKSTONE);
                c.setB(px + sx, y, pz, y <= 25 ? RED_NETHER_BRICKS : DEEPSLATE_BRICKS);
                c.setB(px, y, pz + sz, y <= 25 ? RED_NETHER_BRICKS : DEEPSLATE_BRICKS);
            }
            for (int k = 1; k <= 4; k++) {
                int armY = 31 + (k >= 3 ? 1 : 0);
                int blk = k % 2 == 0 ? IRON_BLOCK : GILDED_BLACKSTONE;
                c.setB(px - sx * (k - 1), armY, pz - sz * (k - 1), blk);
                c.setB(px - sx * k, armY, pz - sz * (k - 1), blk);
                c.setB(px - sx * k, armY, pz - sz * k, blk);
            }
            int lx = px - sx * 4, lz = pz - sz * 4;
            for (int y = 27; y <= 31; y++) c.setB(lx, y, lz, CHAIN);
            c.setB(lx, 26, lz, SHROOMLIGHT);
        }

        // 4 Glowing Slime Updraft Bounce Pads (Tier 2 -> Tier 3 Sky Catwalk!)
        c.placeSlimeBouncePad(-14, 19, -7, -11, 26, -3, 31, GOLD_BLOCK, "Tier 3 Sky Catwalk", ChatFormatting.GREEN);
        c.placeSlimeBouncePad( 14, 19,  7,  11, 26,  3, 31, GOLD_BLOCK, "Tier 3 Sky Catwalk", ChatFormatting.GREEN);
        c.placeSlimeBouncePad( -7, 19, 14,  -3, 26, 11, 31, GOLD_BLOCK, "Tier 3 Sky Catwalk", ChatFormatting.GREEN);
        c.placeSlimeBouncePad(  7, 19,-14,   3, 26,-11, 31, GOLD_BLOCK, "Tier 3 Sky Catwalk", ChatFormatting.GREEN);

        c.placeDuelSpawns(-14, 19, 0, 14, 19, 0, GILDED_BLACKSTONE);
    }

    // =========================================================================
    // MAP 6: SHATTERED VOID SANCTUM (37×37 Split Ruins + 4 Void-Jump Pads)
    // =========================================================================
    private static void buildVoidSanctum(Canvas c) {
        TopFn voidTop = (x, y, z, d) -> {
            if (d < 0.40) return ((x + z) & 1) == 0 ? PURPUR_BLOCK : END_STONE_BRICKS;
            if (d < 0.78) return hash2(x, z, 61) < 0.55 ? END_STONE_BRICKS : END_STONE;
            return hash2(x, z, 62) < 0.45 ? CRYING_OBSIDIAN : OBSIDIAN;
        };
        SubFn voidSub = (x, y, z) -> hash3(x, y, z, 63) < 0.5 ? OBSIDIAN : DEEPSLATE;
        SubFn voidDeep = (x, y, z) -> hash3(x, y, z, 64) < 0.25 ? CRYING_OBSIDIAN : BLACKSTONE;

        c.buildFloatingIsland(0, 21, 0, 6.2, 13, (x, y, z, d) -> {
            double r = Math.hypot(x, z);
            if (r < 1.5) return RELIC_CORE;
            if (r < 3.4) return ((x + z) & 1) == 0 ? CRYING_OBSIDIAN : OBSIDIAN;
            return d < 0.75 ? PURPUR_BLOCK : END_STONE_BRICKS;
        }, voidSub, voidDeep, 71);
        c.buildFloatingIsland(-12, 20, -12, 6.2, 11, voidTop, voidSub, voidDeep, 72);
        c.buildFloatingIsland( 12, 20,  12, 6.2, 11, voidTop, voidSub, voidDeep, 73);
        c.buildFloatingIsland( 13, 24, -13, 4.8, 12, voidTop, voidSub, voidDeep, 74);
        c.buildFloatingIsland(-13, 24,  13, 4.8, 12, voidTop, voidSub, voidDeep, 75);

        // Cracked Arched Purpur & End-Stone Bridges + Spire Drop-Down Walkways
        c.buildArchedBridge(-8, 20, -8, -4, 21, -4, 1.5, 1.0, END_STONE_BRICKS, PURPUR_BLOCK, PURPUR_PILLAR, AMETHYST_GLOW);
        c.buildArchedBridge( 8, 20,  8,  4, 21,  4, 1.5, 1.0, END_STONE_BRICKS, PURPUR_BLOCK, PURPUR_PILLAR, AMETHYST_GLOW);
        c.buildArchedBridge( 10, 24, -10,  4, 21, -4, 1.0, 0.5, PURPUR_BLOCK, OBSIDIAN, AIR, AIR);
        c.buildArchedBridge(-10, 24,  10, -4, 21,  4, 1.0, 0.5, PURPUR_BLOCK, OBSIDIAN, AIR, AIR);

        // Central Shattered Crying-Obsidian & Amethyst Void Monolith Gate
        for (int[] p : new int[][]{{-3, 3}, {3, -3}}) {
            int px = p[0], pz = p[1], sx = Integer.signum(px), sz = Integer.signum(pz);
            for (int y = 22; y <= 30; y++) {
                c.setB(px, y, pz, y % 3 == 0 ? CRYING_OBSIDIAN : OBSIDIAN);
            }
            c.setB(px - sx, 30, pz, OBSIDIAN);
            c.setB(px - sx, 30, pz - sz, PURPUR_BLOCK, px < 0 ? SH_USTAIR_W : SH_USTAIR_E);
            c.setB(px - sx, 31, pz - sz, CRYING_OBSIDIAN);
            c.setB(px - sx * 2, 31, pz - sz, PURPUR_BLOCK);
            c.setB(px - sx * 2, 31, pz - sz * 2, CRYING_OBSIDIAN);
            c.setB(px - sx * 2, 32, pz - sz * 2, AMETHYST_GLOW);
            c.buildCrystalSpike(px, 22, pz, -sx * 0.4, 0.85, sz * 0.3, 3.6, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        }
        for (int y = 22; y <= 29; y++) {
            c.setB(-2, y,  2, GLASS_PURPLE);
            c.setB( 2, y, -2, GLASS_PURPLE);
        }

        // Sculpted Broken Ruin Arches on Spawn Quarters & High Y=24 Sniper Spires
        for (int s : new int[]{-1, 1}) {
            int ox = s * 15, oz = s * 15;
            for (int y = 21; y <= 27; y++) {
                c.setB(ox, y, oz - s * 3, y == 27 ? AMETHYST_GLOW : PURPUR_PILLAR);
                c.setB(ox - s * 3, y, oz, y == 27 ? AMETHYST_GLOW : PURPUR_PILLAR);
            }
            for (int k = 0; k <= 3; k++) {
                int ax = ox - s * k, az = oz - s * (3 - k);
                c.setB(ax, 27, az, (k == 1 || k == 2) ? CRYING_OBSIDIAN : PURPUR_BLOCK);
                if (k > 0) c.setB(ax, 27, az - s, PURPUR_BLOCK);
            }
            c.setB(s * 10, 21, s * 14, END_STONE_BRICKS);
            c.setB(s * 11, 21, s * 14, PURPUR_BLOCK, SH_SLAB_BOT);
            c.setB(s * 14, 21, s * 10, END_STONE_BRICKS);
            c.setB(s * 14, 21, s * 11, PURPUR_BLOCK, SH_SLAB_BOT);

            int hx = s * 13, hz = -s * 13;
            for (int y = 25; y <= 29; y++) c.setB(hx + s * 2, y, hz - s * 2, y == 29 ? AMETHYST_GLOW : CRYING_OBSIDIAN);
            for (int k = -2; k <= 2; k++) {
                c.setB(hx - s * 2, 25, hz + k, PURPUR_BLOCK, SH_WALL);
                c.setB(hx + k, 25, hz + s * 2, PURPUR_BLOCK, SH_WALL);
            }
            c.setB(hx - s * 2, 25, hz, AIR);
            c.setB(hx, 25, hz + s * 2, AIR);
        }

        // 4 Slime Void-Jump Pads solidly planted on Spawn Islands, landing cleanly in the center of the Sniper Spires!
        c.placeSlimeBouncePad( -8, 20, -13,  13, 25, -13, 32, PURPUR_BLOCK, "NE Sniper Spire", ChatFormatting.LIGHT_PURPLE);
        c.placeSlimeBouncePad(-13, 20,  -8, -13, 25,  13, 32, PURPUR_BLOCK, "SW Sniper Spire", ChatFormatting.LIGHT_PURPLE);
        c.placeSlimeBouncePad(  8, 20,  13, -13, 25,  13, 32, PURPUR_BLOCK, "SW Sniper Spire", ChatFormatting.LIGHT_PURPLE);
        c.placeSlimeBouncePad( 13, 20,   8,  13, 25, -13, 32, PURPUR_BLOCK, "NE Sniper Spire", ChatFormatting.LIGHT_PURPLE);

        c.placeDuelSpawns(-12, 20, -12, 12, 20, 12, CRYING_OBSIDIAN);
    }

    // =========================================================================
    // MAP 7 (FFA 1): ORBITAL SPACE STATION (51×55 Larger FFA • 0 Pads)
    // =========================================================================
    private static void buildSpaceStation(Canvas c) {
        int R = 25;
        int[] deckMix = {POLISHED_DEEPSLATE, DEEPSLATE_TILES, DEEPSLATE_BRICKS, TUFF_BRICKS, CRACKED_DEEPSLATE_BRICKS};
        int[] pathMix = {SMOOTH_QUARTZ, QUARTZ_BRICKS, CALCITE, IRON_BLOCK, LODESTONE};
        int[] hullSub = {DEEPSLATE, DEEPSLATE_BRICKS, TUFF};
        int[] wallMix = {POLISHED_DEEPSLATE, DEEPSLATE_BRICKS, CHISELED_TUFF_BRICKS};
        int[] catMix = {POLISHED_DEEPSLATE, DEEPSLATE_TILES, SMOOTH_STONE};

        // 1) Multi-Tier Textured Octagonal Hull Deck (4-Way Symmetrical Raised FFA Spawn Bays Y=19 + Sunken Coolant Grates)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (Math.abs(x) + Math.abs(z) > 37) continue;
                double d = Math.hypot(x, z);
                int edge = Math.max(Math.abs(x), Math.abs(z));
                int bot = edge > 22 ? 15 : (edge > 18 ? 13 : 11);
                boolean raised = (d < 7.2) || (Math.abs(x) >= 20 && Math.abs(z) <= 6) || (Math.abs(z) >= 20 && Math.abs(x) <= 6);
                int topY = raised ? 19 : 18;
                boolean isGrate = !raised && ((Math.abs(z) == 3 && Math.abs(x) >= 7 && Math.abs(x) <= 18)
                        || (Math.abs(x) == 3 && Math.abs(z) >= 7 && Math.abs(z) <= 11));
                for (int y = bot; y <= topY; y++) {
                    int blk;
                    if (y == topY) {
                        if (d < 3.6) blk = ((Math.abs(x) + Math.abs(z)) & 1) == 0 ? BEACON : SEA_LANTERN;
                        else if (d < 5.2) blk = CHISELED_TUFF_BRICKS;
                        else if (isGrate) blk = ((x + z) & 1) == 0 ? COPPER_GRATE : GLASS_LIGHT_BLUE;
                        else if (Math.abs(z) <= 2 || Math.abs(x) <= 2) blk = c.pickTex(x, y, z, 11, pathMix);
                        else if (Math.abs(x) % 5 == 0 || Math.abs(z) % 5 == 0) blk = LODESTONE;
                        else blk = c.pickTex(x, y, z, 12, deckMix);
                    } else if (isGrate && y == topY - 1) {
                        blk = SEA_LANTERN;
                    } else {
                        blk = y == bot ? POLISHED_DEEPSLATE : c.pickTex(x, y, z, 13, hullSub);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        for (int k = -2; k <= 2; k++) {
            c.setB(-7, 19, k, QUARTZ_BRICKS, SH_STAIR_E); c.setB(7, 19, k, QUARTZ_BRICKS, SH_STAIR_W);
            c.setB(k, 19, -7, QUARTZ_BRICKS, SH_STAIR_S); c.setB(k, 19, 7, QUARTZ_BRICKS, SH_STAIR_N);
        }
        for (int k : new int[]{-5, -4, -3, -2, 2, 3, 4, 5}) {
            c.setB(-19, 19, k, QUARTZ_BRICKS, SH_STAIR_W); c.setB(19, 19, k, QUARTZ_BRICKS, SH_STAIR_E);
            c.setB(k, 19, -19, QUARTZ_BRICKS, SH_STAIR_N); c.setB(k, 19, 19, QUARTZ_BRICKS, SH_STAIR_S);
        }

        // 2) Sub-Deck Jefferies Maintenance Tunnels (Y=13..16, flush with Y=19 raised bays at ±20!)
        TunnelPal tunPal = new TunnelPal(DEEPSLATE_TILES, LODESTONE, POLISHED_DEEPSLATE, IRON_BLOCK, QUARTZ_BRICKS, SEA_LANTERN);
        c.carveTunnel(-14, 0, 14, 0, 13, tunPal);
        c.carveTunnel(0, -14, 0, 14, 13, tunPal);
        c.carveTunnelStair(-20, 0,  1, 0, 19, 13, QUARTZ_BRICKS, POLISHED_DEEPSLATE);
        c.carveTunnelStair( 20, 0, -1, 0, 19, 13, QUARTZ_BRICKS, POLISHED_DEEPSLATE);
        c.carveTunnelStair(0, -20, 0,  1, 19, 13, QUARTZ_BRICKS, POLISHED_DEEPSLATE);
        c.carveTunnelStair(0,  20, 0, -1, 19, 13, QUARTZ_BRICKS, POLISHED_DEEPSLATE);

        // 3) Central Reactor Core Column with Containment Rings (Y=20..33)
        for (int y = 20; y <= 33; y++) {
            boolean isRing = (y == 21 || y == 26 || y == 31);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1) continue;
                    c.setB(dx, y, dz, (dx == 0 && dz == 0) ? ((y & 1) == 0 ? BEACON : SEA_LANTERN) : (isRing ? LODESTONE : GLASS_CYAN));
                }
            }
            if (isRing) {
                c.setB(-2, y, 0, QUARTZ_BRICKS, SH_USTAIR_E); c.setB(2, y, 0, QUARTZ_BRICKS, SH_USTAIR_W);
                c.setB(0, y, -2, QUARTZ_BRICKS, SH_USTAIR_S); c.setB(0, y, 2, QUARTZ_BRICKS, SH_USTAIR_N);
            }
        }
        for (int[] p : new int[][]{{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            int cx = p[0], cz = p[1];
            c.setB(cx - 1, 19, cz, BLAST_FURNACE); c.setB(cx, 19, cz, CHISELED_TUFF_BRICKS); c.setB(cx + 1, 19, cz, BLAST_FURNACE);
            c.setB(cx - 1, 20, cz, DEEPSLATE_BRICKS, SH_STAIR_E); c.setB(cx, 20, cz, GLASS_LIGHT_BLUE); c.setB(cx + 1, 20, cz, DEEPSLATE_BRICKS, SH_STAIR_W);
            c.setB(cx, 19, cz + Integer.signum(cz), CRATE);
        }

        // 4) Elevated North & South Bridge Control Catwalks (Y=23)
        for (int sz : new int[]{-1, 1}) {
            for (int x = -10; x <= 10; x++) {
                for (int z = 12; z <= 16; z++) {
                    int wz = sz * z;
                    c.setB(x, 23, wz, z == 12 ? LODESTONE : (z == 14 && (x & 1) == 0 ? COPPER_GRATE : c.pickTex(x, 23, wz, 15, catMix)));
                }
                c.setB(x, 24, sz * 12, Math.abs(x) % 3 == 0 ? QUARTZ_PILLAR : GLASS_LIGHT_BLUE, Math.abs(x) % 3 == 0 ? SH_WALL : SH_FULL);
                if (Math.abs(x) % 6 == 0) c.setB(x, 25, sz * 12, COPPER_BULB);
            }
            for (int px : new int[]{-9, -3, 3, 9}) {
                for (int y = 19; y <= 22; y++) c.setB(px, y, sz * 13, (y == 19 || y == 22) ? CHISELED_TUFF_BRICKS : QUARTZ_PILLAR);
                c.setB(px, 22, sz * 12, POLISHED_DEEPSLATE, sz > 0 ? SH_USTAIR_S : SH_USTAIR_N);
            }
            c.buildStairRamp(-15, sz * 14,  1, 0, 18, 23, 1, QUARTZ_BRICKS, POLISHED_DEEPSLATE);
            c.buildStairRamp( 15, sz * 14, -1, 0, 18, 23, 1, QUARTZ_BRICKS, POLISHED_DEEPSLATE);
        }

        // 5) Parked Vanilla Starfighters + Cargo Pallets in Hangar Bays
        for (int sx : new int[]{-1, 1}) {
            int fx = sx * 15;
            for (int sz : new int[]{-1, 1}) {
                int fz = sz * 8;
                c.setB(fx, 19, fz, DEEPSLATE_BRICKS, SH_WALL); c.setB(fx + sx * 2, 19, fz, DEEPSLATE_BRICKS, SH_WALL);
                for (int k = -2; k <= 3; k++) {
                    c.setB(fx - sx * k, 20, fz, k == -2 ? SEA_LANTERN : (k == 3 ? IRON_BLOCK : ((k & 1) == 0 ? SMOOTH_QUARTZ : QUARTZ_BRICKS)));
                }
                for (int dz = -2; dz <= 2; dz++) {
                    if (dz == 0) continue;
                    c.setB(fx + sx, 20, fz + dz, Math.abs(dz) == 2 ? (sx < 0 ? LIGHT_BLUE_CONCRETE : RED_CONCRETE) : IRON_BLOCK, Math.abs(dz) == 2 ? SH_SLAB_BOT : SH_FULL);
                }
                c.setB(fx - sx, 21, fz, GLASS_CYAN); c.setB(fx, 21, fz, POLISHED_DEEPSLATE, sx < 0 ? SH_STAIR_W : SH_STAIR_E);
                c.setB(fx + sx * 3, 19, fz - sz * 2, CRATE); c.setB(fx + sx * 3, 20, fz - sz * 2, COPPER_GRATE);
                c.setB(fx + sx * 4, 19, fz - sz * 2, OBSERVER);
            }
        }

        // 6) 100% Enclosed Ribbed Orbital Biodome
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (Math.abs(x) + Math.abs(z) > 37) continue;
                boolean onOuter = (Math.abs(x) == R || Math.abs(z) == R || Math.abs(x) + Math.abs(z) == 37);
                if (onOuter) {
                    boolean isRibCol = (Math.abs(x) % 4 == 0 || Math.abs(z) % 4 == 0);
                    for (int y = 19; y <= 24; y++) {
                        boolean win = !isRibCol && y >= 20 && y <= 22;
                        c.setB(x, y, z, win ? GLASS_LIGHT_BLUE : (y == 24 ? QUARTZ_BRICKS : (isRibCol ? QUARTZ_PILLAR : c.pickTex(x, y, z, 18, wallMix))));
                    }
                }
                int ry = spaceDomeY(x, z);
                int lowN = Math.min(ry, Math.min(Math.min(spaceDomeY(x + 1, z), spaceDomeY(x - 1, z)),
                        Math.min(spaceDomeY(x, z + 1), spaceDomeY(x, z - 1))));
                boolean isRib = (Math.abs(x) <= 1 || Math.abs(z) <= 1 || Math.abs(Math.abs(x) - Math.abs(z)) <= 1);
                for (int y = Math.max(24, lowN); y <= ry; y++) {
                    c.setB(x, y, z, isRib ? (y == ry ? QUARTZ_BRICKS : POLISHED_DEEPSLATE) : (Math.floorMod(x + z, 3) == 0 ? GLASS_CYAN : GLASS_LIGHT_BLUE));
                }
            }
        }

        // 7) Twin External Lapis-and-Iron Solar Panel Wings
        for (int sz : new int[]{-1, 1}) {
            for (int x = -12; x <= 12; x++) {
                c.setB(x, 21, sz * 25, Math.floorMod(x, 4) == 0 ? IRON_BLOCK : POLISHED_DEEPSLATE);
                c.setB(x, 21, sz * 26, Math.floorMod(x, 4) == 0 ? IRON_BLOCK : LAPIS_BLOCK);
                c.setB(x, 21, sz * 27, Math.floorMod(x, 4) == 0 ? IRON_BLOCK : LAPIS_BLOCK);
            }
        }

        c.placeFFASpawns(new int[][]{
                {-22, 19, 0}, {22, 19, 0}, {0, 19, -22}, {0, 19, 22},
                {-10, 19, -18}, {10, 19, 18}, {10, 19, -18}, {-10, 19, 18}
        }, QUARTZ_BRICKS);
    }

    private static int spaceDomeY(int x, int z) {
        double dn = Math.min(1.0, Math.hypot(x, z) / 26.2);
        return (int) Math.round(24.0 + 12.0 * Math.sqrt(Math.max(0.0, 1.0 - dn * dn)));
    }

    // =========================================================================
    // MAP 8 (FFA 2): THE MATRIX CONSTRUCT (49×49 Larger FFA • 0 Pads)
    // =========================================================================
    private static void buildMatrixConstruct(Canvas c) {
        int R = 24;
        int[] darkMix = {OBSIDIAN, BLACK_CONCRETE, POLISHED_BLACKSTONE_BRICKS, CRACKED_POLISHED_BLACKSTONE_BRICKS, DEEPSLATE_TILES, SCULK};
        int[] subMix = {OBSIDIAN, DEEPSLATE, BLACK_CONCRETE};
        int[] rackMix = {POLISHED_BLACKSTONE_BRICKS, SCULK, OBSIDIAN};

        // 1) Textured Obsidian/Sculk/Blackstone Cyber-Grid Floor with Sunken Lit Data Channels
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                int bot = edge > 21 ? 14 : 11;
                boolean onTrace = (Math.abs(x) % 6 == 0 || Math.abs(z) % 6 == 0);
                boolean onNode = (Math.abs(x) % 6 == 0 && Math.abs(z) % 6 == 0);
                boolean raisedBase = (Math.abs(x) >= 18 && Math.abs(z) <= 9);
                int topY = raisedBase ? 19 : 18;
                for (int y = bot; y <= topY; y++) {
                    int blk;
                    if (y == topY) {
                        if (onNode) blk = EMERALD_BLOCK;
                        else if (onTrace) blk = ((x + z) & 1) == 0 ? GLASS_LIME : GLASS_GREEN;
                        else blk = c.pickTex(x, y, z, 21, darkMix);
                    } else if (onTrace && !onNode && y == topY - 1) {
                        blk = Math.floorMod(x + z, 3) == 0 ? VERDANT_FROGLIGHT : SCULK_CATALYST;
                    } else {
                        blk = c.pickTex(x, y, z, 22, subMix);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        for (int z = -8; z <= 8; z++) {
            c.setB(-17, 19, z, POLISHED_BLACKSTONE_BRICKS, SH_STAIR_W);
            c.setB( 17, 19, z, POLISHED_BLACKSTONE_BRICKS, SH_STAIR_E);
        }

        // 2) Under-Grid Fiber-Optic Tunnel Network (Y=13..16)
        TunnelPal tunPal = new TunnelPal(POLISHED_BLACKSTONE_BRICKS, EMERALD_BLOCK, OBSIDIAN, DEEPSLATE_TILES, SCULK, VERDANT_FROGLIGHT);
        c.carveTunnel(-14, 0, 14, 0, 13, tunPal);
        c.carveTunnel(0, -14, 0, 14, 13, tunPal);
        c.carveTunnelStair(-19, 0,  1, 0, 19, 13, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.carveTunnelStair( 19, 0, -1, 0, 19, 13, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0, -19, 0,  1, 18, 13, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0,  19, 0, -1, 18, 13, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);

        // 3) Central Elevated Mainframe Pavilion (Y=23) + 4 Grand Stairs
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean rim = (Math.abs(x) == 5 || Math.abs(z) == 5);
                boolean cross = (x == 0 || z == 0);
                c.setB(x, 23, z, rim ? (((x + z) & 1) == 0 ? EMERALD_BLOCK : POLISHED_BLACKSTONE_BRICKS)
                        : (cross ? VERDANT_FROGLIGHT : (((x + z) & 1) == 0 ? GLASS_LIME : GLASS_GREEN)));
            }
        }
        for (int[] p : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            int px = p[0], pz = p[1];
            for (int y = 19; y <= 33; y++) {
                c.setB(px, y, pz, y % 4 == 0 ? VERDANT_FROGLIGHT : ((y & 1) == 0 ? EMERALD_BLOCK : GLASS_GREEN));
            }
            c.setB(px - Integer.signum(px), 22, pz, POLISHED_BLACKSTONE_BRICKS, px < 0 ? SH_USTAIR_W : SH_USTAIR_E);
            c.setB(px, 22, pz - Integer.signum(pz), POLISHED_BLACKSTONE_BRICKS, pz < 0 ? SH_USTAIR_N : SH_USTAIR_S);
        }
        c.buildStairRamp(-10, 0,  1, 0, 18, 23, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.buildStairRamp( 10, 0, -1, 0, 18, 23, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.buildStairRamp(0, -10, 0,  1, 18, 23, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.buildStairRamp(0,  10, 0, -1, 18, 23, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        c.setB(0, 24, 0, BEACON);
        c.setB(0, 25, 0, GLASS_LIME);

        // 4) Four Observer & Blast-Furnace Server-Rack Monolith Decks + Skywalks
        for (int[] s : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            int sx = s[0], sz = s[1], bx = sx * 13, bz = sz * 12;
            for (int[] o : new int[][]{{-3, -3}, {2, -3}, {-3, 2}, {2, 2}}) {
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        for (int y = 19; y <= 22; y++) {
                            c.setB(bx + o[0] + dx, y, bz + o[1] + dz, y == 20 ? OBSERVER : (y == 21 ? BLAST_FURNACE : POLISHED_BLACKSTONE_BRICKS));
                        }
                    }
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean e = (Math.abs(dx) == 3 || Math.abs(dz) == 3);
                    c.setB(bx + dx, 23, bz + dz, e ? DEEPSLATE_TILES : (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 ? GLASS_LIME : c.pickTex(bx + dx, 23, bz + dz, 24, rackMix)));
                }
            }
            c.setB(bx - sx * 2, 24, bz, OBSERVER); c.setB(bx - sx * 2, 24, bz + 1, BLAST_FURNACE);
            c.setB(bx, 24, bz - sz * 2, OBSERVER); c.setB(bx + 1, 24, bz - sz * 2, DEEPSLATE_BRICKS, SH_SLAB_BOT);
            c.buildStairRamp(bx, bz + sz * 8, 0, -sz, 18, 23, 1, DEEPSLATE_BRICKS, OBSIDIAN);
            if (sx < 0) {
                for (int x = -10; x <= 10; x++) {
                    c.setB(x, 23, bz, Math.floorMod(x, 3) == 0 ? VERDANT_FROGLIGHT : GLASS_LIME);
                    c.setB(x, 23, bz - 1, (x & 1) == 0 ? POLISHED_BLACKSTONE_BRICKS : DEEPSLATE_TILES);
                    c.setB(x, 23, bz + 1, (x & 1) == 0 ? POLISHED_BLACKSTONE_BRICKS : DEEPSLATE_TILES);
                }
            }
        }

        // 5) 12 Matrix Code-Rain Pillars + Overhead Wireframe Truss (Y=33)
        int[][] rainPts = {{-22,-22},{0,-22},{22,-22},{-22,0},{22,0},{-22,22},{0,22},{22,22},{-12,-22},{12,-22},{-12,22},{12,22}};
        for (int[] rp : rainPts) {
            for (int y = 19; y <= 33; y++) {
                int b = (y % 5 == 0) ? VERDANT_FROGLIGHT : ((y % 3 == 0) ? EMERALD_BLOCK : (((y & 1) == 0) ? GLASS_LIME : GLASS_GREEN));
                c.setB(rp[0], y, rp[1], b);
            }
        }
        for (int k = -22; k <= 22; k++) {
            int b1 = Math.abs(k) % 4 == 0 ? EMERALD_BLOCK : POLISHED_BLACKSTONE_BRICKS;
            c.setB(k, 33, -22, b1); c.setB(k, 33, 22, b1); c.setB(-22, 33, k, b1); c.setB(22, 33, k, b1);
            c.setB(k, 33, -5, DEEPSLATE_TILES); c.setB(k, 33, 5, DEEPSLATE_TILES);
            c.setB(-5, 33, k, DEEPSLATE_TILES); c.setB(5, 33, k, DEEPSLATE_TILES);
        }

        // 6) Sculpted Blue-Pill & Red-Pill Archways + Perimeter Cyber Parapet
        int[][] pills = {{-1, DIAMOND_BLOCK, LIGHT_BLUE_CONCRETE}, {1, REDSTONE_BLOCK, RED_CONCRETE}};
        for (int[] pl : pills) {
            int sx = pl[0], pillCore = pl[1], pillShell = pl[2], ax = sx * 22;
            for (int dz : new int[]{-4, 4}) {
                for (int y = 20; y <= 26; y++) c.setB(ax, y, dz, y == 23 ? pillCore : POLISHED_BLACKSTONE_BRICKS);
                c.setB(ax, 25, dz - Integer.signum(dz), DEEPSLATE_BRICKS, dz > 0 ? SH_USTAIR_S : SH_USTAIR_N);
            }
            for (int z = -4; z <= 4; z++) {
                c.setB(ax, 26, z, Math.abs(z) <= 1 ? pillCore : (Math.abs(z) <= 2 ? pillShell : EMERALD_BLOCK));
            }
        }
        for (int k = -R; k <= R; k++) {
            for (int s : new int[]{-R, R}) {
                boolean p = Math.abs(k) % 4 == 0;
                c.setB(k, 19, s, p ? SCULK_CATALYST : POLISHED_BLACKSTONE_BRICKS, p ? SH_FULL : SH_WALL);
                if (p) c.setB(k, 20, s, VERDANT_FROGLIGHT, SH_SLAB_BOT);
                c.setB(s, 19, k, p ? SCULK_CATALYST : POLISHED_BLACKSTONE_BRICKS, p ? SH_FULL : SH_WALL);
                if (p) c.setB(s, 20, k, VERDANT_FROGLIGHT, SH_SLAB_BOT);
            }
        }

        c.placeFFASpawns(new int[][]{
                {-19, 18, -19}, {19, 18, 19}, {19, 18, -19}, {-19, 18, 19},
                {-19, 18, -9}, {19, 18, 9}, {19, 18, -9}, {-19, 18, 9}
        }, EMERALD_BLOCK);
    }

    // =========================================================================
    // MAP 9 (FFA 3): NEON CYBERPUNK ROOFTOPS (51×49 Larger FFA • 4 Boost Pads)
    // =========================================================================
    private static void buildCyberpunkRooftops(Canvas c) {
        int[] roofMix = {GRAY_CONCRETE, GRAY_CONCRETE_POWDER, TUFF, COBBLED_DEEPSLATE, DEEPSLATE_TILES};
        int[] wallMix = {DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS, TUFF_BRICKS, GRAY_CONCRETE};

        // 1) Five 3D-Textured Skyscraper Rooftops
        buildCyberSkyscraper(c, -25, -14, -12, 14, 20, CYAN_CONCRETE, SEA_LANTERN, GLASS_CYAN, roofMix, wallMix);
        buildCyberSkyscraper(c,  12, -14,  25, 14, 20, MAGENTA_CONCRETE, PEARLESCENT_FROGLIGHT, GLASS_MAGENTA, roofMix, wallMix);
        buildCyberSkyscraper(c,  -8, -10,   8, 10, 22, YELLOW_CONCRETE, OCHRE_FROGLIGHT, GLASS_GRAY, roofMix, wallMix);
        buildCyberSkyscraper(c,  -7, -24,   7,-15, 26, CYAN_CONCRETE, SEA_LANTERN, GLASS_CYAN, roofMix, wallMix);
        buildCyberSkyscraper(c,  -7,  15,   7, 24, 26, MAGENTA_CONCRETE, PEARLESCENT_FROGLIGHT, GLASS_MAGENTA, roofMix, wallMix);

        // 2) Wide Neon Skybridges & Fire-Escape Stairs
        for (int sx : new int[]{-1, 1}) {
            int xStart = sx < 0 ? -12 : 12;
            c.buildStairRamp(xStart, 0, -sx, 0, 20, 22, 3, DEEPSLATE_BRICKS, BASALT);
            for (int x = Math.min(sx * 12, sx * 8); x <= Math.max(sx * 12, sx * 8); x++) {
                c.setB(x, 22, -4, sx < 0 ? SEA_LANTERN : PEARLESCENT_FROGLIGHT);
                c.setB(x, 22,  4, sx < 0 ? SEA_LANTERN : PEARLESCENT_FROGLIGHT);
                c.setB(x, 23, -4, sx < 0 ? GLASS_CYAN : GLASS_MAGENTA);
                c.setB(x, 23,  4, sx < 0 ? GLASS_CYAN : GLASS_MAGENTA);
            }
        }
        c.buildStairRamp(0, -15, 0,  1, 26, 22, 2, POLISHED_DEEPSLATE, BASALT);
        c.buildStairRamp(0,  15, 0, -1, 26, 22, 2, POLISHED_DEEPSLATE, BASALT);

        // 3) Central Atrium Curved Glass Canopy + Ramen-Bar Cover
        for (int[] p : new int[][]{{-5, -6}, {5, -6}, {-5, 6}, {5, 6}}) {
            int cx = p[0], cz = p[1];
            for (int y = 23; y <= 28; y++) c.setB(cx, y, cz, y == 28 ? OCHRE_FROGLIGHT : BASALT);
            c.setB(cx - Integer.signum(cx), 27, cz, DEEPSLATE_BRICKS, cx < 0 ? SH_USTAIR_W : SH_USTAIR_E);
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -6; z <= 6; z++) {
                int lift = Math.abs(x) <= 2 ? 1 : 0;
                boolean rib = (Math.abs(z) == 6 || z == 0 || Math.abs(x) == 5);
                c.setB(x, 28 + lift, z, rib ? POLISHED_DEEPSLATE : (((x + z) & 1) == 0 ? GLASS_GRAY : GLASS_CYAN));
                if (Math.abs(x) == 2) c.setB(x, 28, z, BASALT);
            }
        }
        for (int z = -4; z <= 4; z++) {
            c.setB(0, 21, z, OCHRE_FROGLIGHT);
            c.setB(0, 22, z, (z & 1) == 0 ? COPPER_GRATE : GLASS_GRAY);
        }
        for (int sx : new int[]{-1, 1}) {
            c.setB(sx * 3, 23, -2, CRATE); c.setB(sx * 3, 23, -1, BLAST_FURNACE);
            c.setB(sx * 3, 23,  0, sx < 0 ? CYAN_CONCRETE : MAGENTA_CONCRETE);
            c.setB(sx * 3, 23,  1, BLAST_FURNACE); c.setB(sx * 3, 23,  2, CRATE);
            c.setB(sx * 3, 24,  0, sx < 0 ? SEA_LANTERN : PEARLESCENT_FROGLIGHT);
            c.setB(sx * 3, 24, -1, DEEPSLATE_TILES, SH_SLAB_BOT); c.setB(sx * 3, 24, 1, DEEPSLATE_TILES, SH_SLAB_BOT);
        }

        // 4) Rooftop Props: Neon Billboards, HVAC Duct Banks & Radio Antennas
        int[][] sides = {{-1, CYAN_CONCRETE, SEA_LANTERN}, {1, MAGENTA_CONCRETE, PEARLESCENT_FROGLIGHT}};
        for (int[] sd : sides) {
            int sx = sd[0], conc = sd[1], light = sd[2], bx = sx * 24;
            for (int dz : new int[]{-5, 5}) for (int y = 21; y <= 29; y++) c.setB(bx, y, dz, BASALT);
            for (int y = 25; y <= 29; y++) {
                for (int z = -4; z <= 4; z++) {
                    boolean border = (y == 25 || y == 29 || Math.abs(z) == 4);
                    c.setB(bx, y, z, border ? light : ((y == 27 && Math.abs(z) <= 2) ? OCHRE_FROGLIGHT : conc));
                }
            }
            for (int dz : new int[]{-9, 9}) {
                for (int x = 16; x <= 18; x++) {
                    for (int z = dz - 1; z <= dz + 1; z++) {
                        c.setB(sx * x, 21, z, x == 17 ? BLAST_FURNACE : IRON_BLOCK);
                        c.setB(sx * x, 22, z, z == dz ? COPPER_GRATE : SMOOTH_STONE, z == dz ? SH_FULL : SH_SLAB_BOT);
                    }
                }
                c.setB(sx * 19, 21, dz, CRATE);
            }
            c.fillBox(sx * 16, 21, -2, sx * 18, 21, 2, GLASS_GRAY);
            c.setB(sx * 17, 20, 0, light);
        }
        int[][] antSides = {{-1, SEA_LANTERN}, {1, PEARLESCENT_FROGLIGHT}};
        for (int[] as : antSides) {
            int sz = as[0], light = as[1], az = sz * 22;
            for (int y = 27; y <= 34; y++) c.setB(0, y, az, y == 34 ? light : (y < 30 ? BASALT : IRON_BARS));
            for (int dx = -2; dx <= 2; dx++) c.setB(dx, 30, az, IRON_BLOCK);
            c.setB(-4, 27, sz * 19, BLAST_FURNACE); c.setB(-4, 28, sz * 19, COPPER_GRATE);
            c.setB( 4, 27, sz * 19, BLAST_FURNACE); c.setB( 4, 28, sz * 19, COPPER_GRATE);
        }

        // 5) 4 Slime Boost Pads (West/East -> North/South Y=26 Sniper Roofs!)
        c.placeSlimeBouncePad(-14, 20, -12, -5, 27, -18, 31, CYAN_CONCRETE, "North Sniper Roof", ChatFormatting.AQUA);
        c.placeSlimeBouncePad(-14, 20,  12, -5, 27,  18, 31, CYAN_CONCRETE, "South Sniper Roof", ChatFormatting.LIGHT_PURPLE);
        c.placeSlimeBouncePad( 14, 20, -12,  5, 27, -18, 31, MAGENTA_CONCRETE, "North Sniper Roof", ChatFormatting.AQUA);
        c.placeSlimeBouncePad( 14, 20,  12,  5, 27,  18, 31, MAGENTA_CONCRETE, "South Sniper Roof", ChatFormatting.LIGHT_PURPLE);

        c.placeFFASpawns(new int[][]{
                {-21, 20, -10}, {21, 20, 10}, {21, 20, -10}, {-21, 20, 10},
                {-21, 20, 0}, {21, 20, 0}, {0, 26, -18}, {0, 26, 18}
        }, IRON_BLOCK);
    }

    private static void buildCyberSkyscraper(
            Canvas c, int x0, int z0, int x1, int z1, int topY,
            int neonConc, int neonLight, int neonGlass, int[] roofMix, int[] wallMix
    ) {
        int midX = (int) Math.round((x0 + x1) / 2.0);
        int midZ = (int) Math.round((z0 + z1) / 2.0);
        for (int y = 8; y <= topY; y++) {
            boolean isCornice = (y == topY - 1 || y == topY - 5 || y == topY - 9);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    boolean onWall = (x == x0 || x == x1 || z == z0 || z == z1);
                    if (y < topY - 1 && !onWall) continue;
                    int blk;
                    if (y == topY) {
                        boolean stripe = !onWall && (x == midX || z == midZ);
                        blk = onWall ? CHISELED_TUFF_BRICKS : (stripe ? LIGHT_GRAY_CONCRETE : c.pickTex(x, y, z, 31, roofMix));
                    } else if (y == topY - 1) {
                        blk = onWall ? (Math.floorMod(x + z, 3) == 0 ? neonLight : neonConc) : POLISHED_DEEPSLATE;
                    } else {
                        boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                        boolean pilaster = (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0);
                        boolean winBand = !pilaster && (Math.floorMod(y, 4) == 1 || Math.floorMod(y, 4) == 2);
                        if (corner || pilaster) blk = BASALT;
                        else if (isCornice) blk = TUFF_BRICKS;
                        else if (winBand) blk = hash3(x, y, z, 32) < 0.24 ? neonLight : (hash3(x, y, z, 33) < 0.5 ? neonGlass : GLASS_GRAY);
                        else blk = c.pickTex(x, y, z, 34, wallMix);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean onWall = (x == x0 || x == x1 || z == z0 || z == z1);
                if (!onWall) continue;
                boolean isDoorGap = (Math.abs(z) <= 4 && (x == x0 || x == x1)) || (Math.abs(x) <= 3 && (z == z0 || z == z1));
                if (isDoorGap) continue;
                if (Math.floorMod(x + z, 3) != 0) {
                    c.setB(x, topY + 1, z, ((x + z) & 1) == 0 ? TUFF_BRICKS : POLISHED_DEEPSLATE, SH_WALL);
                }
            }
        }
    }

    // =========================================================================
    // MAP 10 (FFA 4): SUNKEN ATLANTIS SANCTUM (49×49 Larger FFA • 0 Pads • 0 Leaks)
    // =========================================================================
    private static void buildAtlantisSanctum(Canvas c) {
        int R = 24;
        int[] floorMix = {PRISMARINE_BRICKS, PRISMARINE, OXIDIZED_CUT_COPPER, WEATHERED_COPPER, MOSSY_STONE_BRICKS};
        int[] pathMix = {QUARTZ_BRICKS, SMOOTH_QUARTZ, CALCITE, PRISMARINE_BRICKS};
        int[] poolSub = {DARK_PRISMARINE, PRISMARINE_BRICKS};
        int[] deepSub = {DEEPSLATE_BRICKS, DARK_PRISMARINE};
        int[] galMix = {PRISMARINE_BRICKS, OXIDIZED_CUT_COPPER, DARK_PRISMARINE};

        // 1) Circular Temple Floor (Y=19/20) with 4 Flush Walk-Out Water Basins (Y=19 water on Y=18 glowing bed!)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.2) continue;
                boolean isPool = (d > 4.4 && d < 9.4 && Math.abs(x) > 2 && Math.abs(z) > 2);
                boolean raisedOuter = !isPool && d > 17.5;
                int topY = raisedOuter ? 20 : 19;
                int bot = d > R - 2 ? 13 : 10;
                for (int y = bot; y <= topY; y++) {
                    int blk;
                    if (isPool && y == 19) blk = WATER;
                    else if (isPool && y == 18) blk = Math.floorMod(x + z, 3) == 0 ? SEA_LANTERN : c.pickTex(x, y, z, 40, poolSub);
                    else if (y == topY) {
                        if (d < 2.2) blk = ((x + z) & 1) == 0 ? GOLD_BLOCK : RAW_GOLD_BLOCK;
                        else if (Math.abs(x) <= 2 || Math.abs(z) <= 2) blk = c.pickTex(x, y, z, 41, pathMix);
                        else if (d < 10.6) blk = ((x + z) & 1) == 0 ? GOLD_BLOCK : RAW_GOLD_BLOCK;
                        else blk = c.pickTex(x, y, z, 42, floorMix);
                    } else {
                        blk = y >= 17 ? DARK_PRISMARINE : c.pickTex(x, y, z, 43, deepSub);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        for (int k = -2; k <= 2; k++) {
            c.setB(-17, 20, k, QUARTZ_BRICKS, SH_STAIR_W); c.setB(17, 20, k, QUARTZ_BRICKS, SH_STAIR_E);
            c.setB(k, 20, -17, QUARTZ_BRICKS, SH_STAIR_N); c.setB(k, 20, 17, QUARTZ_BRICKS, SH_STAIR_S);
        }

        // 2) Dry Sunken Vault Underpass Tunnel (Y=13..16 — safely below Y=17 pool floor!)
        TunnelPal tunPal = new TunnelPal(PRISMARINE_BRICKS, OXIDIZED_CUT_COPPER, DARK_PRISMARINE, DARK_PRISMARINE, QUARTZ_BRICKS, SEA_LANTERN);
        c.carveTunnel(-13, 0, 13, 0, 13, tunPal);
        c.carveTunnel(0, -13, 0, 13, 13, tunPal);
        c.carveTunnelStair(-18, 0,  1, 0, 20, 13, PRISMARINE_BRICKS, DARK_PRISMARINE);
        c.carveTunnelStair( 18, 0, -1, 0, 20, 13, PRISMARINE_BRICKS, DARK_PRISMARINE);
        c.carveTunnelStair(0, -18, 0,  1, 20, 13, PRISMARINE_BRICKS, DARK_PRISMARINE);
        c.carveTunnelStair(0,  18, 0, -1, 20, 13, PRISMARINE_BRICKS, DARK_PRISMARINE);

        // 3) Giant Sculpted Golden Trident Monument at Mid (Y=20..31)
        c.fillBox(-2, 20, -2, 2, 20, 2, PRISMARINE_BRICKS);
        c.setB(-2, 20, 0, QUARTZ_BRICKS, SH_STAIR_E); c.setB(2, 20, 0, QUARTZ_BRICKS, SH_STAIR_W);
        c.setB(0, 20, -2, QUARTZ_BRICKS, SH_STAIR_S); c.setB(0, 20, 2, QUARTZ_BRICKS, SH_STAIR_N);
        for (int y = 21; y <= 27; y++) c.setB(0, y, 0, (y & 1) == 0 ? GOLD_BLOCK : RAW_GOLD_BLOCK);
        for (int z = -3; z <= 3; z++) c.setB(0, 26, z, Math.abs(z) == 1 ? RAW_GOLD_BLOCK : GOLD_BLOCK);
        for (int y = 27; y <= 31; y++) c.setB(0, y, 0, y == 31 ? SEA_LANTERN : GOLD_BLOCK);
        for (int pz : new int[]{-3, 3}) {
            for (int y = 27; y <= 30; y++) c.setB(0, y, pz, y == 30 ? SEA_LANTERN : GOLD_BLOCK);
        }

        // 4) Elevated Ring Colonnade Gallery (Y=24) + Live Coral Reef Cover (hidden sealed water under coral keeps it vibrant!)
        for (int x = -19; x <= 19; x++) {
            for (int z = -19; z <= 19; z++) {
                double d = Math.hypot(x, z);
                if (d < 14.2 || d > 18.6) continue;
                if ((Math.abs(x) <= 2 && Math.abs(z) > 13) || (Math.abs(z) <= 2 && Math.abs(x) > 13)) continue;
                c.setB(x, 24, z, d < 15.2 ? (((x + z) & 1) == 0 ? GOLD_BLOCK : RAW_GOLD_BLOCK) : c.pickTex(x, 24, z, 45, galMix));
                if (d < 15.0 && ((x + z) & 1) == 0) c.setB(x, 25, z, QUARTZ_BRICKS, SH_WALL);
            }
        }
        for (int sz : new int[]{-1, 1}) {
            c.buildStairRamp(-9, sz * 15,  1, 0, 19, 24, 1, QUARTZ_BRICKS, PRISMARINE_BRICKS);
            c.buildStairRamp( 9, sz * 15, -1, 0, 19, 24, 1, QUARTZ_BRICKS, PRISMARINE_BRICKS);
        }
        int[] corals = {BRAIN_CORAL_BLOCK, TUBE_CORAL_BLOCK, HORN_CORAL_BLOCK};
        int[] coralTops = {MAGENTA_CONCRETE, LIGHT_BLUE_CONCRETE, YELLOW_CONCRETE};
        for (int a = 0; a < 8; a++) {
            double ang = (a + 0.5) * Math.PI / 4.0;
            int px = (int) Math.round(Math.cos(ang) * 18.5), pz = (int) Math.round(Math.sin(ang) * 18.5);
            for (int y = 20; y <= 28; y++) c.setB(px, y, pz, (y == 20 || y == 24 || y == 28) ? GOLD_BLOCK : QUARTZ_PILLAR);
            c.setB(px, 29, pz, SEA_LANTERN);
            int cx = (int) Math.round(Math.cos(ang) * 12.0), cz = (int) Math.round(Math.sin(ang) * 12.0);
            int c1 = corals[a % 3], c2 = corals[(a + 1) % 3], cTop = coralTops[(a + 1) % 3];
            // Sealed under-floor water pocket directly below coral blocks keeps them 100% vibrantly alive with 0 leaks!
            c.setB(cx, 19, cz, WATER);
            c.setB(cx + 1, 19, cz, WATER);
            c.setB(cx, 20, cz, c1);
            c.setB(cx, 21, cz, cTop);
            c.setB(cx + 1, 20, cz, c2);
            c.setB(cx, 20, cz + 1, PRISMARINE, SH_SLAB_BOT);
        }

        // 5) 100% Enclosed Shimmering Oceanic Glass Dome
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.2) continue;
                if (d >= R - 1.1) {
                    for (int y = 20; y <= 24; y++) {
                        c.setB(x, y, z, y == 24 ? GOLD_BLOCK : ((Math.abs(x) + Math.abs(z)) % 4 == 0 ? PRISMARINE_BRICKS : GLASS_CYAN));
                    }
                }
                int ry = atlantisDomeY(x, z, R);
                int lowN = Math.min(ry, Math.min(Math.min(atlantisDomeY(x + 1, z, R), atlantisDomeY(x - 1, z, R)),
                        Math.min(atlantisDomeY(x, z + 1, R), atlantisDomeY(x, z - 1, R))));
                boolean isRib = (Math.abs(x) <= 1 || Math.abs(z) <= 1 || Math.abs(Math.abs(x) - Math.abs(z)) <= 1);
                for (int y = Math.max(24, lowN); y <= ry; y++) {
                    c.setB(x, y, z, isRib ? (y == ry ? OXIDIZED_CUT_COPPER : DARK_PRISMARINE) : (((x + z) & 1) == 0 ? GLASS_CYAN : GLASS_LIGHT_BLUE));
                }
            }
        }

        c.placeFFASpawns(new int[][]{
                {-20, 20, 0}, {20, 20, 0}, {0, 20, -20}, {0, 20, 20},
                {-11, 19, -11}, {11, 19, 11}, {11, 19, -11}, {-11, 19, 11}
        }, GOLD_BLOCK);
    }

    private static int atlantisDomeY(int x, int z, int R) {
        double dn = Math.min(1.0, Math.hypot(x, z) / (R + 0.3));
        return (int) Math.round(24.0 + 13.0 * Math.sqrt(Math.max(0.0, 1.0 - dn * dn)));
    }

    // =========================================================================
    // MAP 11 (FFA 5): STEAMPUNK AIRSHIP DOCK (55×37 Larger FFA • 0 Pads)
    // =========================================================================
    private static void buildSteampunkAirship(Canvas c) {
        int[] woodMix = {SPRUCE_PLANKS, OAK_PLANKS, DARK_OAK_PLANKS, SPRUCE_PLANKS};
        int[] copMix = {COPPER_BLOCK, CUT_COPPER, EXPOSED_COPPER, WEATHERED_COPPER};
        int[] gearCop = {COPPER_BLOCK, CUT_COPPER, EXPOSED_COPPER};
        int[] hullStone = {STONE_BRICKS, CRACKED_STONE_BRICKS, DEEPSLATE_BRICKS, BRICKS};
        int[] deepMix = {DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS, TUFF_BRICKS};
        int[] deckWood = {OAK_PLANKS, SPRUCE_PLANKS, OAK_PLANKS};
        int[] trussCop = {OXIDIZED_CUT_COPPER, WEATHERED_COPPER};
        int[] stripeMix = {WOOL_RED, RED_TERRACOTTA};
        int[] bagMix = {WHITE_WOOL, SMOOTH_SANDSTONE, WHITE_WOOL};

        // 1) Twin Textured Floating Sky-Piers (West & East, Y=20)
        for (int sx : new int[]{-1, 1}) {
            int xMin = sx < 0 ? -27 : 14, xMax = sx < 0 ? -14 : 27;
            for (int x = xMin; x <= xMax; x++) {
                for (int z = -18; z <= 18; z++) {
                    int distEdge = Math.min(Math.min(x - xMin, xMax - x), 18 - Math.abs(z));
                    int bot = Math.max(12, 18 - distEdge * 2);
                    boolean isVent = (Math.abs(x) == 20 && Math.abs(z) <= 12 && Math.floorMod(z, 3) != 0);
                    for (int y = bot; y <= 20; y++) {
                        int blk;
                        if (y == 20) {
                            boolean rim = (x == xMin || x == xMax || Math.abs(z) == 18);
                            if (rim) blk = c.pickTex(x, y, z, 51, copMix);
                            else if (isVent) blk = COPPER_GRATE;
                            else blk = c.pickTex(x, y, z, 52, woodMix);
                        } else if (isVent && y == 19) {
                            blk = COPPER_BULB;
                        } else {
                            blk = y >= 18 ? c.pickTex(x, y, z, 53, hullStone) : c.pickTex(x, y, z, 54, deepMix);
                        }
                        c.setB(x, y, z, blk);
                    }
                }
            }
            for (int z = -18; z <= 18; z++) {
                int px = sx < 0 ? -27 : 27;
                c.setB(px, 21, z, Math.floorMod(z, 4) == 0 ? CUT_COPPER : SPRUCE_WOOD, Math.floorMod(z, 4) == 0 ? SH_FULL : SH_FENCE);
                if (Math.floorMod(z, 8) == 0) c.setB(px, 22, z, LANTERN);
            }
            // Giant Sculpted 3D Copper & Gold Clockwork Gears
            for (int sz : new int[]{-1, 1}) {
                int gx = sx < 0 ? -27 : 27, gz = sz * 11, gy = 25;
                c.fillBox(gx - sx, 21, gz - 1, gx - sx, 25, gz + 1, CUT_COPPER);
                for (int dy = -4; dy <= 4; dy++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        double d = Math.hypot(dy, dz);
                        boolean cardinalTooth = (Math.abs(dy) == 4 && Math.abs(dz) <= 1) || (Math.abs(dz) == 4 && Math.abs(dy) <= 1);
                        if ((d >= 1.5 && d <= 3.5) || cardinalTooth || (dy == 0 && Math.abs(dz) <= 3) || (dz == 0 && Math.abs(dy) <= 3)) {
                            c.setB(gx, gy + dy, gz + dz, d < 1.8 ? GOLD_BLOCK : c.pickTex(gx, gy + dy, gz + dz, 55, gearCop));
                        }
                    }
                }
            }
            // Steampunk Boiler + Stacked Barrel Cargo Cover
            for (int dz : new int[]{-8, 8}) {
                c.setB(sx * 18, 21, dz - 1, CRATE); c.setB(sx * 18, 21, dz, BLAST_FURNACE); c.setB(sx * 18, 21, dz + 1, CRATE);
                c.setB(sx * 19, 21, dz, BRICKS); c.setB(sx * 19, 22, dz, OXIDIZED_CUT_COPPER); c.setB(sx * 19, 23, dz, COPPER_GRATE);
                c.setB(sx * 18, 22, dz, CUT_COPPER, SH_SLAB_BOT);
            }
        }

        // 2) Central Docked Steampunk Airship (Wood/Copper Hull + Raised Bridge Helm)
        for (int x = -11; x <= 11; x++) {
            int halfZ = Math.max(1, (int) Math.round(5.6 * Math.sqrt(Math.max(0.0, 1.0 - (x / 11.8) * (x / 11.8)))));
            for (int z = -halfZ; z <= halfZ; z++) {
                double zRatio = z / (halfZ + 0.6);
                int keelDepth = Math.max(1, (int) Math.round(4.5 * Math.sqrt(Math.max(0.0, 1.0 - zRatio * zRatio)) * (1.0 - Math.abs(x) / 14.0)));
                for (int y = 21 - keelDepth; y <= 21; y++) {
                    int blk;
                    if (y == 21) blk = Math.abs(z) == halfZ ? GOLD_BLOCK : c.pickTex(x, y, z, 56, deckWood);
                    else blk = (y == 20 || Math.abs(z) == halfZ) ? DARK_OAK_PLANKS : c.pickTex(x, y, z, 57, copMix);
                    c.setB(x, y, z, blk);
                }
                if (Math.abs(z) == halfZ && Math.abs(x) <= 9) {
                    c.setB(x, 22, z, Math.floorMod(x, 3) == 0 ? CUT_COPPER : SPRUCE_WOOD, Math.floorMod(x, 3) == 0 ? SH_FULL : SH_FENCE);
                    if (Math.floorMod(x, 6) == 0) c.setB(x, 23, z, LANTERN);
                }
            }
        }
        c.fillBox(-3, 22, -2, 3, 23, 2, DARK_OAK_PLANKS);
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                c.setB(x, 23, z, (x == 0 && z == 0) ? COPPER_BULB : RAW_GOLD_BLOCK);
            }
        }
        c.buildStairRamp(-5, 0,  1, 0, 21, 23, 1, OAK_PLANKS, DARK_OAK_PLANKS);
        c.buildStairRamp( 5, 0, -1, 0, 21, 23, 1, OAK_PLANKS, DARK_OAK_PLANKS);

        // 3) Boarding Gangplanks + Flanking Weathered-Copper Truss Sky-Bridges
        for (int sx : new int[]{-1, 1}) {
            for (int x = Math.min(sx * 14, sx * 10); x <= Math.max(sx * 14, sx * 10); x++) {
                for (int z = -2; z <= 2; z++) {
                    c.setB(x, 21, z, Math.abs(z) == 2 ? CUT_COPPER : (z == 0 ? COPPER_GRATE : OAK_PLANKS));
                    c.setB(x, 20, z, DARK_OAK_PLANKS);
                }
            }
        }
        for (int sz : new int[]{-1, 1}) {
            int bz = sz * 14;
            for (int x = -14; x <= 14; x++) {
                int arch = Math.abs(x) <= 5 ? 1 : 0;
                int py = 20 + arch;
                for (int dz = -2; dz <= 2; dz++) {
                    c.setB(x, py, bz + dz, Math.abs(dz) == 2 ? c.pickTex(x, py, bz + dz, 58, trussCop) : (dz == 0 && (x & 1) == 0 ? COPPER_GRATE : SPRUCE_PLANKS));
                    if (Math.abs(x) == 5) c.setB(x, 20, bz + dz, DARK_OAK_PLANKS);
                }
                if (Math.abs(x) % 4 == 0) {
                    c.setB(x, py + 1, bz - 2, COPPER_BLOCK, SH_FENCE); c.setB(x, py + 1, bz + 2, COPPER_BLOCK, SH_FENCE);
                    if (x == 0) { c.setB(x, py + 2, bz - 2, LANTERN); c.setB(x, py + 2, bz + 2, LANTERN); }
                }
            }
        }

        // 4) Sculpted Wool & Terracotta Dirigible Gasbag Suspended on Copper Masts (Y=22..39)
        for (int[] m : new int[][]{{-7, -3}, {-7, 3}, {7, -3}, {7, 3}}) {
            for (int y = 22; y <= 31; y++) c.setB(m[0], y, m[1], (y & 1) == 0 ? CUT_COPPER : GOLD_BLOCK);
        }
        for (int x = -13; x <= 13; x++) {
            for (int y = 30; y <= 38; y++) {
                for (int z = -5; z <= 5; z++) {
                    double ell = (x / 13.4) * (x / 13.4) + ((y - 34.0) / 4.2) * ((y - 34.0) / 4.2) + (z / 5.0) * (z / 5.0);
                    if (ell <= 1.0 && ell >= 0.56) {
                        boolean stripe = (Math.abs(x) % 6 == 0 || y == 34);
                        c.setB(x, y, z, stripe ? c.pickTex(x, y, z, 59, stripeMix) : c.pickTex(x, y, z, 60, bagMix));
                    }
                }
            }
        }
        c.setB(-14, 34, 0, GOLD_BLOCK); c.setB(14, 34, 0, GOLD_BLOCK);
        for (int x = 9; x <= 12; x++) {
            for (int z = 3; z <= 6; z++) { c.setB(x, 34, -z, CUT_COPPER); c.setB(x, 34, z, CUT_COPPER); }
            c.setB(x, 38, 0, CUT_COPPER); c.setB(x, 39, 0, GOLD_BLOCK);
        }

        c.placeFFASpawns(new int[][]{
                {-23, 20, -14}, {23, 20, 14}, {23, 20, -14}, {-23, 20, 14},
                {-23, 20, 0}, {23, 20, 0}, {-8, 21, 0}, {8, 21, 0}
        }, GOLD_BLOCK);
    }

    // =========================================================================
    // MAP 12 (FFA 6): BOREAL GLACIAL CANYON (51×51 Larger FFA • 2 Geyser Pads)
    // =========================================================================
    private static void buildGlacialCanyon(Canvas c) {
        int R = 25;
        int[] snowMix = {SNOW_BLOCK, SNOW_BLOCK, CALCITE, DIORITE};
        int[] rockMix = {STONE, ANDESITE, COBBLE, STONE_BRICKS, CRACKED_STONE_BRICKS};
        int[] cliffMix = {PACKED_ICE, BLUE_ICE, STONE_BRICKS, COBBLE};
        int[] subIce = {PACKED_ICE, STONE, ANDESITE};
        int[] deepRock = {DEEPSLATE, DEEPSLATE_BRICKS};
        int[] bridgeEdge = {STONE_BRICKS, CRACKED_STONE_BRICKS, MOSSY_STONE_BRICKS};
        int[] bridgeWood = {SPRUCE_PLANKS, OAK_PLANKS, DARK_OAK_PLANKS};
        int[] sideBridgeWood = {SPRUCE_PLANKS, OAK_PLANKS};

        // 1) Organic Contoured Snowdrift Massif split by a Walkable Frozen Blue-Ice Chasm (Y=16, 0 open water!)
        Map<Long, Integer> topMap = new HashMap<>();
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (Math.abs(x) + Math.abs(z) > 39) continue;
                double chasmDist = Math.abs(x - Math.sin(z * 0.14) * 1.8);
                int drift = (int) Math.round(Math.sin(x * 0.22) * Math.cos(z * 0.22) * 1.3 + Math.cos((x - z) * 0.16) * 0.8);
                int h = 21 + Math.max(-1, Math.min(2, drift));
                if (chasmDist < 5.2) h = 16;
                else if (chasmDist < 7.2) h = 18 + (hash2(x, z, 60) < 0.4 ? 1 : 0);
                else if (Math.abs(x) >= 18 && Math.abs(x) <= 22 && Math.abs(z) >= 7 && Math.abs(z) <= 11) h = 21;
                else if (Math.abs(x) > 20 || Math.abs(z) > 20) h = 23 + (Math.abs(drift) > 0 ? 1 : 0);
                topMap.put(Canvas.pack(x, 0, z), h);

                int bot = Math.max(Math.abs(x), Math.abs(z)) > 22 ? 13 : 10;
                for (int y = bot; y <= h; y++) {
                    int blk;
                    if (y == h) {
                        if (chasmDist < 5.2) blk = hash2(x, z, 61) < 0.55 ? BLUE_ICE : PACKED_ICE;
                        else if (chasmDist < 7.4) blk = c.pickTex(x, y, z, 62, cliffMix);
                        else if (Math.abs(z) <= 3 && Math.abs(x) <= 18) blk = c.pickTex(x, y, z, 63, rockMix);
                        else blk = c.pickTex(x, y, z, 64, snowMix);
                    } else {
                        blk = y >= h - 2 ? c.pickTex(x, y, z, 65, subIce) : c.pickTex(x, y, z, 66, deepRock);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Under-Glacier Ice-Cave Flank Tunnels (Y=12..15)
        TunnelPal tunPal = new TunnelPal(STONE_BRICKS, PACKED_ICE, DEEPSLATE_BRICKS, BLUE_ICE, SPRUCE_WOOD, SOUL_LANTERN);
        c.carveTunnel(-16, -12, -16, 12, 12, tunPal);
        c.carveTunnel( 16, -12,  16, 12, 12, tunPal);
        c.carveTunnel(-16, 0, -4, 0, 12, tunPal);
        c.carveTunnel(  4, 0, 16, 0, 12, tunPal);
        c.carveTunnelStair(-16, -16, 0,  1, c.getH(topMap, -16, -16), 12, SPRUCE_PLANKS, STONE_BRICKS);
        c.carveTunnelStair(-16,  16, 0, -1, c.getH(topMap, -16,  16), 12, SPRUCE_PLANKS, STONE_BRICKS);
        c.carveTunnelStair( 16, -16, 0,  1, c.getH(topMap,  16, -16), 12, SPRUCE_PLANKS, STONE_BRICKS);
        c.carveTunnelStair( 16,  16, 0, -1, c.getH(topMap,  16,  16), 12, SPRUCE_PLANKS, STONE_BRICKS);

        // 3) Three Nordic Bridges spanning the Frozen Chasm + Overhead Arch Ribs
        for (int x = -9; x <= 9; x++) {
            int lift = Math.abs(x) <= 4 ? 1 : 0;
            int py = 21 + lift;
            for (int z = -3; z <= 3; z++) {
                c.setB(x, py, z, Math.abs(z) == 3 ? c.pickTex(x, py, z, 67, bridgeEdge) : c.pickTex(x, py, z, 68, bridgeWood));
                if (Math.abs(x) == 4) c.setB(x, 21, z, STONE_BRICKS);
                if (Math.abs(z) == 3 && Math.abs(x) % 3 == 0) {
                    c.setB(x, py + 1, z, SPRUCE_WOOD, SH_FENCE);
                    if (x == 0) c.setB(x, py + 2, z, SOUL_LANTERN);
                }
            }
        }
        for (int sz : new int[]{-3, 3}) {
            int prevAy = 22;
            for (int x = -5; x <= 5; x++) {
                int ay = (int) Math.round(23.0 + 5.0 * Math.cos((x / 5.5) * Math.PI * 0.5));
                int blk = Math.abs(x) <= 1 ? (x == 0 ? SEA_LANTERN : BLUE_ICE) : SPRUCE_WOOD;
                for (int y = Math.min(prevAy, ay); y <= Math.max(prevAy, ay); y++) c.setB(x, y, sz, blk);
                if (Math.abs(x) == 5) for (int y = 22; y <= ay; y++) c.setB(x, y, sz, SPRUCE_WOOD);
                prevAy = ay;
            }
            c.setB(0, 27, sz, CHAIN); c.setB(0, 26, sz, SOUL_LANTERN);
        }
        for (int sz : new int[]{-1, 1}) {
            int bz = sz * 14;
            for (int x = -9; x <= 9; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    c.setB(x, 21, bz + dz, Math.abs(dz) == 1 ? STONE_BRICKS : c.pickTex(x, 21, bz + dz, 69, sideBridgeWood));
                    if (Math.abs(x) >= 7) c.setB(x, 20, bz + dz, STONE_BRICKS);
                }
                if (Math.abs(x) % 4 == 0) {
                    c.setB(x, 22, bz - 1, SPRUCE_WOOD, SH_FENCE);
                    c.setB(x, 22, bz + 1, SPRUCE_WOOD, SH_FENCE);
                }
            }
        }

        // 4) Carved Canyon Stairways (all the way up to Y=22 rim!) + 2 Ice Geyser Slime Pads in the Chasm!
        c.buildStairRamp(-10, -8,  1, 0, 22, 16, 1, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.buildStairRamp( 10,  8, -1, 0, 22, 16, 1, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.placeSlimeBouncePad(0, 16, -10, 0, 23, -3, 28, BLUE_ICE, "Nordic Bridge Launch", ChatFormatting.AQUA);
        c.placeSlimeBouncePad(0, 16,  10, 0, 23,  3, 28, BLUE_ICE, "Nordic Bridge Launch", ChatFormatting.AQUA);

        // 5) Blue-Ice Glacial Spires, Rocky Outcrops, Snow Pines & Perimeter Rim Posts
        c.buildCrystalSpike(-14, 21, -11,  0.35, 0.90,  0.25, 6.0, 1.25, BLUE_ICE, SEA_LANTERN);
        c.buildCrystalSpike( 14, 21,  11, -0.35, 0.90, -0.25, 6.0, 1.25, BLUE_ICE, SEA_LANTERN);
        c.buildCrystalSpike(-11, 21,  10,  0.35, 0.90, -0.25, 5.5, 1.15, PACKED_ICE, BLUE_ICE);
        c.buildCrystalSpike( 11, 21, -10, -0.35, 0.90,  0.25, 5.5, 1.15, PACKED_ICE, BLUE_ICE);
        for (int[] o : new int[][]{{-12, 0}, {12, 0}, {-14, -6}, {14, 6}, {-14, 6}, {14, -6}}) {
            int cx = o[0], cz = o[1], h = c.getH(topMap, cx, cz);
            c.setB(cx, h + 1, cz, CRACKED_STONE_BRICKS); c.setB(cx, h + 2, cz, STONE_BRICKS, SH_WALL);
            c.setB(cx, h + 1, cz + 1, CRATE); c.setB(cx + Integer.signum(cx), h + 1, cz, COBBLE, SH_SLAB_BOT);
        }
        for (int[] t : new int[][]{{-20, -14}, {-20, 14}, {20, -14}, {20, 14}, {-12, -20}, {12, 20}}) {
            c.buildSnowPine(t[0], c.getH(topMap, t[0], t[1]), t[1], 5);
        }
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean onEdge = (Math.abs(x) == R || Math.abs(z) == R || Math.abs(x) + Math.abs(z) == 39);
                if (!onEdge || Math.abs(x) + Math.abs(z) > 39) continue;
                int h = c.getH(topMap, x, z);
                boolean post = (Math.abs(x) + Math.abs(z)) % 6 == 0;
                c.setB(x, h + 1, z, post ? SPRUCE_WOOD : STONE_BRICKS, post ? SH_FULL : SH_WALL);
                if (post) c.setB(x, h + 2, z, SOUL_LANTERN);
            }
        }

        c.placeFFASpawns(new int[][]{
                {-20, 21, -9}, {20, 21, 9}, {20, 21, -9}, {-20, 21, 9},
                {-20, 21, 0}, {20, 21, 0}, {-12, 21, -18}, {12, 21, 18}
        }, PACKED_ICE);
    }

    // =========================================================================
    // MAP 13 (PACK 2 — 1v1 #7): PHARAOH'S SUNKEN TOMB (35×35 Enclosed Pyramid • 0 Pads)
    // =========================================================================
    private static void buildPharaohTomb(Canvas c) {
        int R = 17;
        int[] floorMix = {SANDSTONE, CUT_SANDSTONE, SMOOTH_SANDSTONE, SAND, CHISELED_SANDSTONE};
        int[] subMix = {TERRACOTTA, BROWN_TERRACOTTA, SANDSTONE};
        int[] wallMix = {SANDSTONE, CUT_SANDSTONE, CHISELED_SANDSTONE};
        int[] roofMix = {SANDSTONE, CUT_SANDSTONE, SMOOTH_SANDSTONE};

        // 1) Textured Pyramid Chamber Floor (Y = 10..18) + Stepped Central Sarcophagus Dais (Y = 19)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean raisedMid = (Math.abs(x) <= 4 && Math.abs(z) <= 4);
                int topY = raisedMid ? 19 : 18;
                for (int y = 10; y <= topY; y++) {
                    int blk;
                    if (y == topY) {
                        if (raisedMid && Math.abs(x) <= 1 && Math.abs(z) <= 2) {
                            blk = (((x + z) & 1) == 0) ? GOLD_BLOCK : RAW_GOLD_BLOCK;
                        } else if (raisedMid && (Math.abs(x) == 4 || Math.abs(z) == 4)) {
                            blk = LAPIS_BLOCK;
                        } else if (Math.abs(z) <= 1 || Math.abs(x) <= 1) {
                            blk = (((x + z) & 1) == 0) ? ORANGE_TERRACOTTA : CHISELED_SANDSTONE;
                        } else {
                            blk = c.pickTex(x, y, z, 101, floorMix);
                        }
                    } else {
                        blk = y >= 16 ? SANDSTONE : c.pickTex(x, y, z, 102, subMix);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        // Step-up sandstone stairs around the Central Sarcophagus Dais
        for (int k = -2; k <= 2; k++) {
            c.setB(-5, 19, k, CUT_SANDSTONE, SH_STAIR_E); c.setB(5, 19, k, CUT_SANDSTONE, SH_STAIR_W);
            c.setB(k, 19, -5, CUT_SANDSTONE, SH_STAIR_S); c.setB(k, 19, 5, CUT_SANDSTONE, SH_STAIR_N);
        }
        // Golden Sarcophagus Cover Chest + Glowing Ochre Froglight Pedestal on Dais
        c.fillBox(-1, 20, -2, 1, 20, 2, GILDED_BLACKSTONE);
        c.fillBox(-1, 21, -1, 1, 21, 1, GOLD_BLOCK, SH_SLAB_BOT);
        c.setB(0, 20, 0, OCHRE_FROGLIGHT);

        // 2) Sub-Tomb Sand Catacomb Tunnel (Y = 13..16)
        TunnelPal tunPal = new TunnelPal(CUT_SANDSTONE, LAPIS_BLOCK, SANDSTONE, SMOOTH_SANDSTONE, ORANGE_TERRACOTTA, OCHRE_FROGLIGHT);
        c.carveTunnel(-10, 0, 10, 0, 13, tunPal);
        c.carveTunnel(0, -10, 0, 10, 13, tunPal);
        c.carveTunnelStair(-14, 0,  1, 0, 18, 13, CUT_SANDSTONE, SANDSTONE);
        c.carveTunnelStair( 14, 0, -1, 0, 18, 13, CUT_SANDSTONE, SANDSTONE);
        c.carveTunnelStair(0, -14, 0,  1, 18, 13, CUT_SANDSTONE, SANDSTONE);
        c.carveTunnelStair(0,  14, 0, -1, 18, 13, CUT_SANDSTONE, SANDSTONE);

        // 3) 4 Towering Lapis & Gold Lotus Columns + Twin Gilded Anubis Sentinel Statues
        for (int[] col : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            int cx = col[0], cz = col[1];
            for (int y = 19; y <= 27; y++) {
                int blk = (y == 19 || y == 27) ? GOLD_BLOCK
                        : (y == 20 || y == 26 ? LAPIS_BLOCK : ((y & 1) == 0 ? CHISELED_SANDSTONE : BONE_BLOCK));
                c.setB(cx, y, cz, blk);
            }
            c.setB(cx - 1, 26, cz, CUT_SANDSTONE, SH_USTAIR_E); c.setB(cx + 1, 26, cz, CUT_SANDSTONE, SH_USTAIR_W);
            c.setB(cx, 26, cz - 1, CUT_SANDSTONE, SH_USTAIR_S); c.setB(cx, 26, cz + 1, CUT_SANDSTONE, SH_USTAIR_N);
        }
        for (int sz : new int[]{-1, 1}) {
            int az = sz * 8;
            c.fillBox(-1, 19, az, 1, 20, az, GILDED_BLACKSTONE);
            c.setB(0, 21, az, POLISHED_BLACKSTONE);
            c.setB(-1, 21, az, GOLD_BLOCK, SH_WALL); c.setB(1, 21, az, GOLD_BLOCK, SH_WALL);
            c.setB(0, 22, az, LAPIS_BLOCK); c.setB(0, 23, az, GILDED_BLACKSTONE);
            c.setB(-1, 23, az, GOLD_BLOCK); c.setB(1, 23, az, GOLD_BLOCK);
            c.setB(-1, 24, az, POLISHED_BLACKSTONE, SH_WALL); c.setB(1, 24, az, POLISHED_BLACKSTONE, SH_WALL);
            c.setB(0, 23, az - sz, OCHRE_FROGLIGHT);
        }

        // 4) Elevated North & South Hieroglyphic Balconies (Y = 23) + Sandstone Stairs
        for (int sz : new int[]{-1, 1}) {
            c.fillBox(-7, 23, sz * 11, 7, 23, sz * 13, CUT_SANDSTONE);
            for (int x = -4; x <= 4; x++) {
                boolean goldPost = (Math.abs(x) % 3 == 0);
                c.setB(x, 24, sz * 11, goldPost ? GOLD_BLOCK : CHISELED_SANDSTONE, goldPost ? SH_FULL : SH_WALL);
                if (Math.abs(x) == 3) c.setB(x, 25, sz * 11, LANTERN);
            }
            for (int px : new int[]{-6, -2, 2, 6}) c.fillBox(px, 19, sz * 12, px, 22, sz * 12, CHISELED_SANDSTONE);
            c.buildStairRamp(-11, sz * 12,  1, 0, 18, 23, 1, CUT_SANDSTONE, SANDSTONE);
            c.buildStairRamp( 11, sz * 12, -1, 0, 18, 23, 1, CUT_SANDSTONE, SANDSTONE);
        }

        // 5) 100% Enclosed Stepped Egyptian Pyramid Vault & Golden Capstone (Y = 19..36)
        for (int y = 19; y <= 24; y++) {
            for (int k = -R; k <= R; k++) {
                int band = (y == 21) ? ORANGE_TERRACOTTA : (y == 23 ? LAPIS_BLOCK : c.pickTex(k, y, R, 105, wallMix));
                for (int s : new int[]{-R, R}) {
                    c.setB(k, y, s, band);
                    c.setB(s, y, k, band);
                }
            }
        }
        for (int step = 0; step <= 11; step++) {
            int y = 24 + step;
            int rOut = R - step, rIn = Math.max(0, R - step - 1);
            for (int x = -rOut; x <= rOut; x++) {
                for (int z = -rOut; z <= rOut; z++) {
                    int m = Math.max(Math.abs(x), Math.abs(z));
                    if (m < rIn && step < 11) continue;
                    boolean isCap = (step >= 9);
                    int blk = isCap
                            ? ((((x + z + y) & 1) == 0) ? GOLD_BLOCK : RAW_GOLD_BLOCK)
                            : c.pickTex(x, y, z, 108, roofMix);
                    c.setB(x, y, z, blk);
                }
            }
        }
        c.setB(0, 36, 0, GOLD_BLOCK);

        c.placeDuelSpawns(-13, 18, -9, 13, 18, 9, LAPIS_BLOCK);
    }

    // =========================================================================
    // MAP 14 (PACK 2 — 1v1 #8): OVERGROWN MAYAN ZIGGURAT (35×35 Jungle Ruin • 0 Pads)
    // =========================================================================
    private static void buildMayanZiggurat(Canvas c) {
        int R = 17;
        int[] jungleFloor = {MOSS, GRASS, COARSE_DIRT, MOSSY_COBBLE, PACKED_MUD};
        int[] ruinMix = {MOSSY_STONE_BRICKS, STONE_BRICKS, CRACKED_STONE_BRICKS, TUFF_BRICKS, MUD_BRICKS};
        int[] subMix = {COBBLE, MOSSY_COBBLE, DEEPSLATE};
        int[] trimMix = {CHISELED_TUFF_BRICKS, OXIDIZED_CUT_COPPER, MUD_BRICKS};
        int[] borderMix = {MOSSY_STONE_BRICKS, MUD_BRICKS};

        // 1) Textured Rainforest Floor (Y = 12..18) + 2 Strictly Sealed Jade Cenote Pools (0 leaks!)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (Math.abs(x) + Math.abs(z) > 30) continue;
                boolean isCenote = (Math.abs(x) >= 10 && Math.abs(x) <= 13 && Math.abs(z) <= 2);
                int bot = Math.max(Math.abs(x), Math.abs(z)) > 15 ? 14 : 12;
                for (int y = bot; y <= 18; y++) {
                    if (isCenote && y == 18) { c.setB(x, y, z, WATER); continue; }
                    if (isCenote && y == 17) { c.setB(x, y, z, (((x + z) & 1) == 0) ? SEA_LANTERN : OXIDIZED_CUT_COPPER); continue; }
                    int blk;
                    if (y == 18) {
                        boolean isRim = (Math.abs(x) >= 9 && Math.abs(x) <= 14 && Math.abs(z) <= 3);
                        blk = isRim ? c.pickTex(x, y, z, 201, ruinMix) : c.pickTex(x, y, z, 202, jungleFloor);
                    } else {
                        blk = c.pickTex(x, y, z, 203, subMix);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Central 3-Tier Stepped Mayan Ziggurat (Y = 19..25) with Hollow Walkable Inner Chamber
        int[][] tiers = {{7, 19, 20}, {5, 21, 22}, {3, 23, 25}};
        for (int[] t : tiers) {
            int rad = t[0], y0 = t[1], y1 = t[2];
            for (int y = y0; y <= y1; y++) {
                for (int x = -rad; x <= rad; x++) {
                    for (int z = -rad; z <= rad; z++) {
                        boolean onEdge = (Math.abs(x) == rad || Math.abs(z) == rad);
                        boolean trim = (y == y1 && onEdge);
                        int blk = trim ? c.pickTex(x, y, z, 205, trimMix) : c.pickTex(x, y, z, 206, ruinMix);
                        if (rad == 3 && y == 25 && Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                            blk = (((x + z) & 1) == 0) ? GOLD_BLOCK : RAW_GOLD_BLOCK;
                        }
                        c.setB(x, y, z, blk);
                    }
                }
            }
        }
        // Hollow Inner Temple Chamber (Y = 19..21)
        c.fillBox(-3, 19, -3, 3, 21, 3, AIR);
        c.fillBox(-7, 19, -1, 7, 21, 1, AIR);
        c.fillBox(-1, 19, -7, 1, 21, 7, AIR);
        c.setB(0, 18, 0, SEA_LANTERN);
        c.setB(0, 21, 0, LANTERN);
        // 4 Grand Mayan Staircases climbing smoothly up all 4 faces to the Y=25 Sun-Altar Summit
        c.buildStairRamp(-9, 0,  1, 0, 18, 25, 1, STONE_BRICKS, MOSSY_STONE_BRICKS);
        c.buildStairRamp( 9, 0, -1, 0, 18, 25, 1, STONE_BRICKS, MOSSY_STONE_BRICKS);
        c.buildStairRamp(0, -9, 0,  1, 18, 25, 1, STONE_BRICKS, MOSSY_STONE_BRICKS);
        c.buildStairRamp(0,  9, 0, -1, 18, 25, 1, STONE_BRICKS, MOSSY_STONE_BRICKS);
        // Re-open 4 cleanly connected side temple archways straight into the hollow (-3..3) inner chamber without touching stairs!
        c.fillBox(-7, 19,  2, -2, 21,  4, AIR);
        c.fillBox( 2, 19, -4,  7, 21, -2, AIR);
        c.fillBox( 2, 19,  2,  4, 21,  7, AIR);
        c.fillBox(-4, 19, -7, -2, 21, -2, AIR);
        // Open-Air Golden Sun-Altar Pillars on Y=25 Summit
        for (int[] a : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            c.setB(a[0], 26, a[1], CHISELED_TUFF_BRICKS);
            c.setB(a[0], 27, a[1], OXIDIZED_CUT_COPPER);
            c.setB(a[0], 28, a[1], LANTERN);
        }

        // 3) Crumbling Jungle Ruins, Moss Cover & 4 Gnarled Jungle Trees
        for (int[] tr : new int[][]{{-11, -11}, {11, 11}, {-11, 11}, {11, -11}}) {
            c.buildJungleTree(tr[0], 18, tr[1], -Integer.signum(tr[0]), -Integer.signum(tr[1]), 5);
        }
        for (int[] cr : new int[][]{{-12, -5}, {12, 5}, {-5, 12}, {5, -12}}) {
            int cx = cr[0], cz = cr[1];
            c.setB(cx, 19, cz, MUD_BRICKS);
            c.setB(cx, 20, cz, MOSSY_STONE_BRICKS, SH_WALL);
            c.setB(cx + Integer.signum(cx), 19, cz, MOSS);
            c.setB(cx + Integer.signum(cx), 20, cz, MOSSY_COBBLE, SH_SLAB_BOT);
        }
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean onEdge = (Math.abs(x) == R || Math.abs(z) == R || Math.abs(x) + Math.abs(z) == 30);
                if (!onEdge || Math.abs(x) + Math.abs(z) > 30) continue;
                boolean post = ((Math.abs(x) + Math.abs(z)) % 6 == 0);
                c.setB(x, 19, z, post ? CHISELED_TUFF_BRICKS : c.pickTex(x, 19, z, 209, borderMix), post ? SH_FULL : SH_WALL);
                if (post) {
                    c.setB(x, 20, z, OXIDIZED_CUT_COPPER, SH_WALL);
                    c.setB(x, 21, z, LANTERN);
                }
            }
        }

        c.placeDuelSpawns(-14, 18, -6, 14, 18, 6, OXIDIZED_CUT_COPPER);
    }

    // =========================================================================
    // MAP 15 (PACK 2 — 1v1 #9): BIOLUMINESCENT SPORE HOLLOW (35×35 • 2 Spore Pads)
    // =========================================================================
    private static void buildSporeHollow(Canvas c) {
        int R = 17;
        int[] floorMix = {MYCELIUM, MOSS, PODZOL, COARSE_DIRT, CRIMSON_NYLIUM};
        int[] subMix = {DEEPSLATE, PACKED_MUD, COARSE_DIRT};
        Map<Long, Integer> topMap = new HashMap<>();

        // 1) Contoured Mycelium & Bioluminescent Spore Floor (Y = 18..20)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.3) continue;
                int h = d < 6.5 ? 18 : (d < 12.5 ? 19 : 20);
                topMap.put(Canvas.pack(x, 0, z), h);
                int bot = d > R - 2 ? 12 : 10;
                boolean vein = (Math.abs(x - z) <= 1 || Math.abs(x + z) <= 1) && d > 3.5 && d < 12.0;
                for (int y = bot; y <= h; y++) {
                    int blk;
                    if (y == h) {
                        blk = vein ? ((((x + z) & 1) == 0) ? GLASS_PURPLE : GLASS_MAGENTA) : c.pickTex(x, y, z, 301, floorMix);
                    } else if (vein && y == h - 1) {
                        blk = Math.floorMod(x + z, 3) == 0 ? PEARLESCENT_FROGLIGHT : SHROOMLIGHT;
                    } else {
                        blk = c.pickTex(x, y, z, 302, subMix);
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Under-Grove Mycelium Root Tunnel (Y = 13..16)
        TunnelPal tunPal = new TunnelPal(MUD_BRICKS, AMETHYST_BLOCK, DEEPSLATE, PACKED_MUD, CRIMSON_LACQUER, SHROOMLIGHT);
        c.carveTunnel(-10, 0, 10, 0, 13, tunPal);
        c.carveTunnel(0, -10, 0, 10, 13, tunPal);
        c.carveTunnelStair(-13, 0,  1, 0, c.getH(topMap, -13, 0), 13, MUD_BRICKS, DEEPSLATE);
        c.carveTunnelStair( 13, 0, -1, 0, c.getH(topMap,  13, 0), 13, MUD_BRICKS, DEEPSLATE);
        c.carveTunnelStair(0, -13, 0,  1, c.getH(topMap, 0, -13), 13, MUD_BRICKS, DEEPSLATE);
        c.carveTunnelStair(0,  13, 0, -1, c.getH(topMap, 0,  13), 13, MUD_BRICKS, DEEPSLATE);

        // 3) Five Sculpted Giant Playable Fantasy Mushrooms
        c.buildGiantMushroom(0, 18, 0, 7, 4.4, WARPED_HYPHAE, WARPED_WART_BLOCK, VERDANT_FROGLIGHT, 0, 0);
        c.buildGiantMushroom(-8, 19, -7, 6, 3.6, MUSHROOM_STEM, RED_MUSHROOM_BLOCK, SHROOMLIGHT,  1,  1);
        c.buildGiantMushroom( 8, 19,  7, 6, 3.6, MUSHROOM_STEM, RED_MUSHROOM_BLOCK, SHROOMLIGHT, -1, -1);
        c.buildGiantMushroom( 9, 19, -7, 4, 2.8, MUSHROOM_STEM, BROWN_MUSHROOM_BLOCK, PEARLESCENT_FROGLIGHT, -1, 0);
        c.buildGiantMushroom(-9, 19,  7, 4, 2.8, MUSHROOM_STEM, BROWN_MUSHROOM_BLOCK, PEARLESCENT_FROGLIGHT,  1, 0);

        // Organic Twisted Fungus Canopy Bridges connecting the 3 high Y=25 Mushroom Caps
        for (int i = 0; i <= 14; i++) {
            double t = i / 14.0;
            for (int s : new int[]{-1, 1}) {
                int bx = (int) Math.round(s * 7.0 * t), bz = (int) Math.round(s * 6.0 * t);
                c.fillBox(bx - 1, 25, bz - 1, bx + 1, 25, bz + 1, (i % 3 == 0) ? CRIMSON_LACQUER : WARPED_HYPHAE);
            }
        }

        // 4) Two Sparing Spore-Cap Bounce Pads (Ground -> Giant Mushroom Canopies!)
        c.placeSlimeBouncePad(-10, 19, -3, -7, 26, -6, 30, AMETHYST_BLOCK, "Spore Canopy Pad", ChatFormatting.LIGHT_PURPLE);
        c.placeSlimeBouncePad( 10, 19,  3,  7, 26,  6, 30, AMETHYST_BLOCK, "Spore Canopy Pad", ChatFormatting.LIGHT_PURPLE);

        // Glowing Amethyst & Mini Shroomlight Clusters around the clearing perimeter (rotated clear of cardinal tunnel entrances!)
        for (int a = 0; a < 12; a++) {
            double ang = (a + 0.5) * Math.PI / 6.0;
            int px = (int) Math.round(Math.cos(ang) * 15.0), pz = (int) Math.round(Math.sin(ang) * 15.0);
            int h = c.getH(topMap, px, pz);
            c.setB(px, h + 1, pz, (a & 1) == 0 ? AMETHYST_BLOCK : CRIMSON_LACQUER);
            c.setB(px, h + 2, pz, a % 3 == 0 ? PEARLESCENT_FROGLIGHT : ((a & 1) == 0 ? RED_MUSHROOM_BLOCK : WARPED_WART_BLOCK));
        }

        c.placeDuelSpawns(-12, c.getH(topMap, -12, 8), 8, 12, c.getH(topMap, 12, -8), -8, AMETHYST_BLOCK);
    }

    // =========================================================================
    // MAP 16 (PACK 2 — 1v1 #10): RED-ROCK CANYON TRESTLE (37×35 Wild West Mesa • 0 Pads)
    // =========================================================================
    private static void buildCanyonTrestle(Canvas c) {
        int RX = 18, RZ = 17;
        int[] strata = {BROWN_TERRACOTTA, RED_TERRACOTTA, ORANGE_TERRACOTTA, TERRACOTTA, YELLOW_TERRACOTTA, TERRACOTTA_WHITE, RED_SANDSTONE, ORANGE_TERRACOTTA};
        int[] gulchMix = {RED_SAND, RED_SANDSTONE, CUT_RED_SANDSTONE, COARSE_DIRT, ORANGE_TERRACOTTA};
        int[] mesaTopMix = {RED_SAND, ORANGE_TERRACOTTA, TERRACOTTA, RED_SANDSTONE};
        int[] landingMix = {RED_SANDSTONE, CUT_RED_SANDSTONE, ORANGE_TERRACOTTA};
        Map<Long, Integer> topMap = new HashMap<>();

        // 1) Authentic Horizontal-Strata Banded Mesa Cliffs flanking a Walkable Canyon Gulch (Y=18)
        for (int x = -RX; x <= RX; x++) {
            for (int z = -RZ; z <= RZ; z++) {
                if (Math.abs(x) / (double) RX + Math.abs(z) / (double) RZ > 1.85) continue;
                double gulchDist = Math.abs(x - Math.sin(z * 0.20) * 1.8);
                int h = 18;
                if (gulchDist >= 11.5) h = 23 + (Math.abs(z) > 10 ? 1 : 0);
                else if (gulchDist >= 8.2) h = 21;
                else if (gulchDist >= 6.4) h = 19;
                topMap.put(Canvas.pack(x, 0, z), h);

                int bot = Math.max(Math.abs(x) / (double) RX, Math.abs(z) / (double) RZ) > 0.9 ? 13 : 10;
                for (int y = bot; y <= h; y++) {
                    int blk;
                    if (y == h && gulchDist < 6.4) blk = c.pickTex(x, y, z, 401, gulchMix);
                    else if (y == h && h >= 21) blk = c.pickTex(x, y, z, 402, mesaTopMix);
                    else blk = strata[(y + (int) Math.floor(hash2(x, z, 403) * 1.4)) % strata.length];
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Timber-Shored Gold Mine Tunnels (Y = 13..16)
        TunnelPal tunPal = new TunnelPal(PACKED_MUD, RAW_GOLD_BLOCK, RED_SANDSTONE, BROWN_TERRACOTTA, DARK_OAK_WOOD, LANTERN);
        c.carveTunnel(-8, -4, 8, -4, 13, tunPal);
        c.carveTunnel(-8,  4, 8,  4, 13, tunPal);
        c.carveTunnel(-8, -4, -8, 4, 13, tunPal);
        c.carveTunnel( 8, -4,  8, 4, 13, tunPal);
        c.carveTunnel(0, -8, 0, 8, 13, tunPal);
        c.carveTunnelStair(0, -13, 0,  1, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);
        c.carveTunnelStair(0,  13, 0, -1, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);
        for (int mz : new int[]{-13, 13}) {
            for (int y = 19; y <= 21; y++) { c.setB(-2, y, mz, DARK_OAK_WOOD); c.setB(2, y, mz, DARK_OAK_WOOD); }
            for (int x = -2; x <= 2; x++) c.setB(x, 22, mz, DARK_OAK_WOOD);
            c.setB(-2, 23, mz, LANTERN); c.setB(2, 23, mz, LANTERN);
        }

        // 3) Soaring Wooden Railroad Trestle Bridge spanning across the Canyon (X = -14..14, Y = 23..24)
        for (int x = -14; x <= 14; x++) {
            int py = 23;
            for (int z = -2; z <= 2; z++) {
                boolean isTie = (Math.abs(z) <= 1 && (x & 1) == 0);
                boolean isRail = (Math.abs(z) == 1);
                c.setB(x, py, z, Math.abs(z) == 2 ? DARK_OAK_WOOD : (isRail ? POLISHED_DEEPSLATE : (isTie ? OAK_PLANKS : SPRUCE_PLANKS)));
            }
            if (Math.abs(x) == 4 || Math.abs(x) == 10) {
                for (int pz : new int[]{-2, 2}) {
                    for (int y = c.getH(topMap, x, pz); y <= 23; y++) c.setB(x, y, pz, SPRUCE_WOOD);
                }
                for (int z = -1; z <= 1; z++) {
                    c.setB(x, 22, z, DARK_OAK_PLANKS);
                    c.setB(x, 20, z, SPRUCE_WOOD, SH_FENCE);
                }
            }
            if (Math.abs(x) % 4 == 0 && Math.abs(x) <= 12) {
                c.setB(x, 24, -2, SPRUCE_WOOD, SH_FENCE); c.setB(x, 24, 2, SPRUCE_WOOD, SH_FENCE);
                if (x == 0) { c.setB(x, 25, -2, LANTERN); c.setB(x, 25, 2, LANTERN); }
            }
        }
        // Parked Wooden Gold-Ore Minecart on Center Trestle
        c.fillBox(-1, 24, -1, 1, 24, 1, DARK_OAK_PLANKS);
        c.setB(0, 24, 0, RAW_GOLD_BLOCK); c.setB(-1, 25, 0, IRON_BARS); c.setB(1, 25, 0, IRON_BARS);

        // Solid Badlands Mesa Landing Decks (Y=23) + Timber Canyon Stairs
        int[][] decks = {{-14, -11, -10, -8}, {11, 14, 8, 10}};
        for (int[] dk : decks) {
            for (int x = dk[0]; x <= dk[1]; x++) {
                for (int z = dk[2]; z <= dk[3]; z++) {
                    for (int y = 18; y <= 23; y++) {
                        int blk = (y == 23) ? c.pickTex(x, y, z, 408, landingMix) : strata[y % strata.length];
                        c.setB(x, y, z, blk);
                    }
                    topMap.put(Canvas.pack(x, 0, z), 23);
                }
            }
        }
        c.buildStairRamp(-6, -9, -1, 0, 18, 23, 1, SPRUCE_PLANKS, DARK_OAK_WOOD);
        c.buildStairRamp( 6,  9,  1, 0, 18, 23, 1, SPRUCE_PLANKS, DARK_OAK_WOOD);

        // 4) Western Gulch Cover: Hay Bales, Barrels & Survival-Valid Cacti + Pink Cactus Flowers
        for (int[] hb : new int[][]{{-4, 5}, {4, -5}, {-4, -12}, {4, 12}}) {
            int cx = hb[0], cz = hb[1];
            int h = c.getH(topMap, cx, cz);
            c.setB(cx, h + 1, cz, HAY_BLOCK);
            c.setB(cx + 1, h + 1, cz, CRATE);
            c.setB(cx, h + 2, cz, HAY_BLOCK, SH_SLAB_BOT);
        }
        int[][] cacti = {
                {-15,  11, 3, 1}, { 15, -11, 3, 1},
                {-15, -12, 4, 1}, { 15,  12, 4, 1},
                {-16,   4, 3, 0}, { 16,  -4, 3, 0},
                { -5,  11, 2, 0}, {  5, -11, 2, 0},
                { -5,  -5, 3, 1}, {  5,   5, 3, 1}
        };
        int[][] hDirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] kt : cacti) {
            int kx = kt[0], kz = kt[1], ch = kt[2];
            boolean withFlower = kt[3] == 1;
            Integer hObj = topMap.get(Canvas.pack(kx, 0, kz));
            if (hObj == null) continue;
            int h = hObj;
            boolean blocked = false;
            for (int y = 1; y <= ch && !blocked; y++) {
                for (int[] d : hDirs) {
                    if (c.getB(kx + d[0], h + y, kz + d[1]) != AIR) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (blocked) continue;
            c.setB(kx, h, kz, RED_SAND);
            for (int y = 1; y <= ch; y++) c.setB(kx, h + y, kz, CACTUS);
            if (withFlower) c.setB(kx, h + ch + 1, kz, CACTUS_FLOWER);
        }

        c.placeDuelSpawns(-14, c.getH(topMap, -14, 7), 7, 14, c.getH(topMap, 14, -7), -7, RED_SANDSTONE);
    }

    // =========================================================================
    // MAP 17 (PACK 2 — 1v1 #11): TWIN PIRATE GALLEONS (39×33 Broadside • Void • 0 Pads)
    // =========================================================================
    private static void buildPirateGalleons(Canvas c) {
        buildPirateShip(c, -10, WHITE_WOOL, WOOL_RED,  1); // North Crimson-Striped Galleon
        buildPirateShip(c,  10, BLACK_WOOL, WHITE_WOOL, -1); // South Black-Sail Corsair

        int[] plankMix = {OAK_PLANKS, SPRUCE_PLANKS};
        // Wide Central Grappling Gangplank (X = -2..2, Z = -6..6, Y = 20..21)
        for (int z = -6; z <= 6; z++) {
            int lift = Math.abs(z) <= 2 ? 1 : 0;
            for (int x = -2; x <= 2; x++) {
                c.setB(x, 20 + lift, z, Math.abs(x) == 2 ? DARK_OAK_PLANKS : c.pickTex(x, 20, z, 505, plankMix));
                if (Math.abs(z) == 2) c.setB(x, 20, z, DARK_OAK_PLANKS);
            }
            if (Math.abs(z) == 4) { c.setB(-2, 21, z, LANTERN); c.setB(2, 21, z, LANTERN); }
        }
        // 2 Flanking Forecastle & Quarterdeck Boarding Planks (X = ±10, Z = -7..7, Y = 22)
        for (int bx : new int[]{-10, 10}) {
            for (int z = -7; z <= 7; z++) {
                for (int dx = -1; dx <= 1; dx++) c.setB(bx + dx, 22, z, Math.abs(dx) == 1 ? SPRUCE_WOOD : OAK_PLANKS);
                if (Math.floorMod(z, 4) == 0) {
                    c.setB(bx - 1, 23, z, OAK_WOOD, SH_FENCE);
                    c.setB(bx + 1, 23, z, OAK_WOOD, SH_FENCE);
                }
            }
        }

        c.placeDuelSpawns(-12, 22, -10, 12, 22, 10, GOLD_BLOCK);
    }

    private static void buildPirateShip(Canvas c, int cz, int sailMain, int sailAccent, int facingDir) {
        int[] deckMix = {OAK_PLANKS, SPRUCE_PLANKS, STRIPPED_OAK_WOOD};
        int[] hullMix = {DARK_OAK_PLANKS, SPRUCE_PLANKS};
        for (int x = -15; x <= 15; x++) {
            int halfZ = Math.max(1, (int) Math.round(4.6 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(x / 15.6, 2)))));
            boolean isDeckRaised = (Math.abs(x) >= 9);
            int deckY = isDeckRaised ? 22 : 20;
            for (int z = -halfZ; z <= halfZ; z++) {
                int keelD = Math.max(1, (int) Math.round(4.8 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(z / (halfZ + 0.7), 2))) * (1.0 - Math.abs(x) / 18.0)));
                for (int y = 20 - keelD; y <= deckY; y++) {
                    int blk;
                    if (y == deckY) blk = (Math.abs(z) == halfZ) ? DARK_OAK_WOOD : c.pickTex(x, y, cz + z, 501, deckMix);
                    else if (y == 20 && Math.abs(z) == halfZ) blk = GOLD_BLOCK;
                    else blk = (Math.abs(z) == halfZ) ? c.pickTex(x, y, cz + z, 502, hullMix) : SPRUCE_WOOD;
                    c.setB(x, y, cz + z, blk);
                }
                boolean gap = (Math.abs(x) <= 2 || Math.abs(Math.abs(x) - 10) <= 1) && (z == facingDir * halfZ);
                if (Math.abs(z) == halfZ && !gap && Math.abs(x) <= 13) {
                    boolean post = (Math.floorMod(x, 3) == 0);
                    c.setB(x, deckY + 1, cz + z, post ? DARK_OAK_WOOD : SPRUCE_PLANKS, post ? SH_FULL : SH_FENCE);
                    if (Math.abs(x) == 13 && Math.abs(z) <= 2) c.setB(x, deckY + 2, cz + z, LANTERN);
                }
            }
        }
        // Curved Wooden Bowsprit jib spar
        for (int k = 1; k <= 4; k++) {
            int sy = 22 + (k / 2);
            c.setB(-15 - k, sy, cz, SPRUCE_WOOD);
            if ((k & 1) == 0) c.setB(-15 - k + 1, sy, cz, SPRUCE_WOOD);
        }
        // Deck Stairs climbing from Main Deck (Y=20) up to Forecastle & Quarterdeck (Y=22)
        c.buildStairRamp(-7, cz, -1, 0, 20, 22, 1, OAK_PLANKS, DARK_OAK_PLANKS);
        c.buildStairRamp( 7, cz,  1, 0, 20, 22, 1, OAK_PLANKS, DARK_OAK_PLANKS);
        // Broadside Cannons & Powder-Keg Barrels
        for (int cx : new int[]{-5, 5}) {
            c.setB(cx, 21, cz + facingDir * 3, POLISHED_BLACKSTONE);
            c.setB(cx, 21, cz + facingDir * 2, DARK_OAK_PLANKS, SH_SLAB_BOT);
            c.setB(cx - 1, 21, cz - facingDir * 2, CRATE);
            c.setB(cx, 21, cz - facingDir * 2, CRATE);
        }
        // Towering Ship Mast (Y = 21..35) + Cross-Yardarm + Billowing Curved Wool Sail + Crow's Nest
        for (int y = 21; y <= 35; y++) c.setB(0, y, cz, y == 27 ? GOLD_BLOCK : DARK_OAK_WOOD);
        for (int x = -6; x <= 6; x++) c.setB(x, 32, cz, SPRUCE_WOOD);
        for (int y = 25; y <= 31; y++) {
            int bulge = (int) Math.round(Math.sin(((y - 24) / 8.0) * Math.PI) * 1.4) * facingDir;
            int halfW = y == 25 ? 4 : 5;
            for (int x = -halfW; x <= halfW; x++) {
                boolean stripe = (y == 28 || x == 0);
                c.setB(x, y, cz + bulge, stripe ? sailAccent : sailMain);
                if (y == 31 && bulge != 0) c.setB(x, 32, cz + bulge, SPRUCE_WOOD);
            }
        }
        c.fillBox(-1, 26, cz - 1, 1, 26, cz + 1, OAK_PLANKS);
    }

    // =========================================================================
    // MAP 18 (PACK 2 — 1v1 #12): GRANDMASTER'S CHESSBOARD HALL (33×33 Royal • 0 Pads)
    // =========================================================================
    private static void buildChessHall(Canvas c) {
        int R = 16;
        int[] whiteSq = {SMOOTH_QUARTZ, QUARTZ_BRICKS, CALCITE, DIORITE};
        int[] blackSq = {OBSIDIAN, POLISHED_BLACKSTONE_BRICKS, DEEPSLATE_TILES, POLISHED_BLACKSTONE};
        int[] borderMix = {DARK_OAK_PLANKS, SPRUCE_PLANKS, WOOL_RED};

        // 1) Giant Textured 8×8 Chessboard Floor (X,Z = -12..11 -> 3×3 blocks per square) + Royal Wood Border
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean onBoard = (x >= -12 && x <= 11 && z >= -12 && z <= 11);
                boolean onGoldTrim = (!onBoard && x >= -13 && x <= 12 && z >= -13 && z <= 12);
                for (int y = 10; y <= 18; y++) {
                    int blk;
                    if (y == 18) {
                        if (onBoard) {
                            int sqX = Math.floorDiv(x + 12, 3), sqZ = Math.floorDiv(z + 12, 3);
                            boolean isWhite = (((sqX + sqZ) & 1) == 0);
                            blk = c.pickTex(x, y, z, 601, isWhite ? whiteSq : blackSq);
                        } else if (onGoldTrim) {
                            blk = (((x + z) & 1) == 0) ? GOLD_BLOCK : RAW_GOLD_BLOCK;
                        } else {
                            blk = c.pickTex(x, y, z, 602, borderMix);
                        }
                    } else {
                        blk = y >= 16 ? DEEPSLATE_BRICKS : POLISHED_BLACKSTONE;
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Under-Board Secret Passage (Y = 13..16)
        TunnelPal tunPal = new TunnelPal(DARK_OAK_PLANKS, GOLD_BLOCK, POLISHED_BLACKSTONE_BRICKS, DEEPSLATE_BRICKS, SPRUCE_WOOD, LANTERN);
        c.carveTunnel(-10, 0, 10, 0, 13, tunPal);
        c.carveTunnel(0, -10, 0, 10, 13, tunPal);
        c.carveTunnelStair(-14, 0,  1, 0, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);
        c.carveTunnelStair( 14, 0, -1, 0, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);
        c.carveTunnelStair(0, -14, 0,  1, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);
        c.carveTunnelStair(0,  14, 0, -1, 18, 13, SPRUCE_PLANKS, DARK_OAK_WOOD);

        // 3) Towering Sculpted 3D Chess Pieces on the Board
        buildChessRook(c, -5, -5, QUARTZ_BRICKS, QUARTZ_PILLAR, -1);
        buildChessRook(c,  4,  4, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, 1);
        buildChessRoyalty(c,  4, -5, QUARTZ_PILLAR, QUARTZ_BRICKS, true);
        buildChessRoyalty(c, -5,  4, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, false);
        buildChessPawn(c, -2,  1, QUARTZ_BRICKS, CALCITE);
        buildChessPawn(c,  1, -2, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);
        buildChessPawn(c, -8,  1, QUARTZ_BRICKS, CALCITE);
        buildChessPawn(c,  7, -2, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN);

        // 4) 100% Enclosed Royal Bookshelf Library Walls, Arched Stained-Glass Windows & Coffered Ceiling
        for (int y = 19; y <= 28; y++) {
            for (int k = -R; k <= R; k++) {
                boolean isCol = (Math.abs(k) % 4 == 0);
                boolean isWin = (!isCol && Math.abs(k) <= 10 && y >= 22 && y <= 26);
                boolean isBook = (!isCol && y >= 19 && y <= 21);
                int blk = isCol ? DARK_OAK_WOOD
                        : (isWin ? ((((y + k) & 1) == 0) ? GLASS_YELLOW : GLASS_WHITE)
                        : (isBook ? BOOKSHELF : (y == 28 ? GOLD_BLOCK : SPRUCE_PLANKS)));
                for (int s : new int[]{-R, R}) {
                    c.setB(k, y, s, blk);
                    c.setB(s, y, k, blk);
                }
            }
        }
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean beam = (Math.abs(x) % 4 == 0 || Math.abs(z) % 4 == 0);
                c.setB(x, 29, z, beam ? DARK_OAK_WOOD : SPRUCE_PLANKS);
                if (beam) c.setB(x, 28, z, (Math.abs(x) % 8 == 0 && Math.abs(z) % 8 == 0) ? GOLD_BLOCK : DARK_OAK_PLANKS);
            }
        }
        // Grand Hanging Golden Chandelier over Center Board
        for (int y = 26; y <= 28; y++) c.setB(0, y, 0, CHAIN);
        c.setB(0, 25, 0, GOLD_BLOCK);
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            c.setB(d[0], 25, d[1], IRON_BARS);
            c.setB(d[0], 26, d[1], LANTERN);
        }

        c.placeDuelSpawns(-10, 18, -10, 9, 18, 9, GOLD_BLOCK);
    }

    private static void buildChessRook(Canvas c, int cx, int cz, int mainBlk, int trimBlk, int stairDirX) {
        c.fillBox(cx - 1, 19, cz - 1, cx + 1, 22, cz + 1, mainBlk);
        for (int[] cr : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            c.setB(cx + cr[0], 19, cz + cr[1], trimBlk);
            c.setB(cx + cr[0], 23, cz + cr[1], trimBlk);
        }
        c.setB(cx, 22, cz, GOLD_BLOCK);
        for (int step = 0; step < 4; step++) {
            int sx = cx + stairDirX * 2, sz = cz - 3 + step;
            c.fillBox(sx, 19, sz, sx, 19 + step, sz, trimBlk);
            c.setB(sx, 19 + step, sz, mainBlk, SH_STAIR_S);
        }
    }

    private static void buildChessRoyalty(Canvas c, int cx, int cz, int mainBlk, int trimBlk, boolean isKing) {
        c.fillBox(cx - 1, 19, cz - 1, cx + 1, 19, cz + 1, trimBlk);
        c.setB(cx, 20, cz, mainBlk);
        c.setB(cx - 1, 20, cz, mainBlk, SH_STAIR_E); c.setB(cx + 1, 20, cz, mainBlk, SH_STAIR_W);
        c.setB(cx, 20, cz - 1, mainBlk, SH_STAIR_S); c.setB(cx, 20, cz + 1, mainBlk, SH_STAIR_N);
        for (int y = 21; y <= 24; y++) c.setB(cx, y, cz, y == 23 ? GOLD_BLOCK : mainBlk);
        c.setB(cx, 25, cz, GOLD_BLOCK);
        if (isKing) {
            c.setB(cx - 1, 25, cz, GOLD_BLOCK);
            c.setB(cx + 1, 25, cz, GOLD_BLOCK);
            c.setB(cx, 26, cz, OCHRE_FROGLIGHT);
        } else {
            c.setB(cx, 26, cz, GOLD_BLOCK);
        }
    }

    private static void buildChessPawn(Canvas c, int cx, int cz, int mainBlk, int trimBlk) {
        c.setB(cx, 19, cz, trimBlk);
        c.setB(cx, 20, cz, mainBlk, SH_WALL);
        c.setB(cx, 21, cz, mainBlk);
    }

    // =========================================================================
    // PACK 3 — 6 OPEN-VOID KNOCKBACK 1v1 ARENAS (0 WALLS • 0 BOUNCE PADS)
    // =========================================================================

    // =========================================================================
    // 19. CLOCKWORK SKY-GEARS (3 Interlocking Floating Copper & Gold Cogwheels)
    // =========================================================================
    private static void buildClockworkGears(Canvas c) {
        // 1) Central Master Brass Cogwheel (Y = 19, radius 9.2, 12 teeth)
        buildCogwheel(c, 0, 0, 19, 9.2, 12, 2.2,
                new int[]{COPPER_BLOCK, CUT_COPPER, EXPOSED_COPPER, DEEPSLATE_TILES},
                new int[]{CUT_COPPER, GOLD_BLOCK, COPPER_BLOCK}, GOLD_BLOCK);

        // 2) Two Interlocking Side Oxidized Cogwheels (Y = 21, radius 6.0, 8 teeth, ZERO walls)
        buildCogwheel(c, -13, -3, 21, 6.0, 8, 1.9,
                new int[]{OXIDIZED_COPPER, OXIDIZED_CUT_COPPER, WEATHERED_COPPER, TUFF_BRICKS},
                new int[]{OXIDIZED_CUT_COPPER, CUT_COPPER, GOLD_BLOCK}, GOLD_BLOCK);
        buildCogwheel(c, 13, 3, 21, 6.0, 8, 1.9,
                new int[]{OXIDIZED_COPPER, OXIDIZED_CUT_COPPER, WEATHERED_COPPER, TUFF_BRICKS},
                new int[]{OXIDIZED_CUT_COPPER, CUT_COPPER, GOLD_BLOCK}, GOLD_BLOCK);

        // Smooth Gear-Mesh Stair Bridges connecting Master Gear (Y=19) up to West & East Side Gears (Y=21)
        c.buildStairRamp(-7, -3, -1, 0, 19, 21, 1, CUT_COPPER, POLISHED_DEEPSLATE);
        c.buildStairRamp( 7,  3,  1, 0, 19, 21, 1, CUT_COPPER, POLISHED_DEEPSLATE);

        // 3) Central Watchmaker Spindle & Open Clock-Dial Vantage (Y = 24, ZERO walls)
        for (int y = 13; y <= 24; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = (Math.abs(dx) == 1 && Math.abs(dz) == 1);
                    if (corner && y < 23) continue;
                    c.setB(dx, y, dz, y % 3 == 0 ? GOLD_BLOCK : POLISHED_DEEPSLATE);
                }
            }
        }
        int[] dialMix = {SMOOTH_QUARTZ, CALCITE, TERRACOTTA_WHITE};
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean isRim = (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                boolean isHand = (dx == 0 && dz <= 0) || (dz == 0 && dx >= 0);
                c.setB(dx, 24, dz, isHand ? DARK_OAK_PLANKS : (isRim ? GOLD_BLOCK : c.pickTex(dx, 24, dz, 108, dialMix)));
                c.setB(dx, 23, dz, DEEPSLATE_BRICKS);
            }
        }
        c.setB(0, 24, 0, OCHRE_FROGLIGHT);
        // Symmetrical North & South Brass Stairways climbing from Master Gear (Y=19) up to Clock Dial (Y=24)
        c.buildStairRamp(0, -7, 0,  1, 19, 24, 1, CUT_COPPER, DEEPSLATE_BRICKS);
        c.buildStairRamp(0,  7, 0, -1, 19, 24, 1, CUT_COPPER, DEEPSLATE_BRICKS);

        // 4) Hanging Under-Gear Axle Catwalk (Y = 14) + Exterior Open-Air Flank Stairs
        for (int x = -7; x <= 7; x++) {
            for (int z = -1; z <= 1; z++) {
                c.setB(x, 14, z, Math.abs(z) == 1 ? DEEPSLATE_TILES : (Math.floorMod(x, 2) == 0 ? CUT_COPPER : DARK_OAK_PLANKS));
            }
        }
        for (int z = 1; z <= 5; z++) {
            for (int x = -8; x <= -6; x++) c.setB(x, 14, z, x == -7 ? CUT_COPPER : DEEPSLATE_TILES);
        }
        for (int z = -5; z <= -1; z++) {
            for (int x = 6; x <= 8; x++) c.setB(x, 14, z, x == 7 ? CUT_COPPER : DEEPSLATE_TILES);
        }
        c.buildSuspendedStair(-7, 0, 0,  1, 19, 14, 1, COPPER_BLOCK, POLISHED_DEEPSLATE);
        c.buildSuspendedStair( 7, 0, 0, -1, 19, 14, 1, COPPER_BLOCK, POLISHED_DEEPSLATE);

        // Small cover cog-pillars on Master Gear flanks (partial peek cover, zero edge walls)
        for (int[] p : new int[][]{{-5, 4}, {5, -4}}) {
            c.setB(p[0], 20, p[1], TUFF_BRICKS);
            c.setB(p[0], 21, p[1], COPPER_BLOCK);
            c.setB(p[0], 22, p[1], LANTERN);
        }

        c.placeDuelSpawns(-13, 21, -3, 13, 21, 3, GOLD_BLOCK);
    }

    private static void buildCogwheel(Canvas c, int cx, int cz, int topY, double rDisk, int toothCount, double toothLen,
                                      int[] mainMix, int[] rimMix, int accentBlk) {
        int[] underMix = {DEEPSLATE_TILES, POLISHED_DEEPSLATE, DEEPSLATE_BRICKS};
        int rMax = (int) Math.ceil(rDisk + toothLen + 1.0);
        for (int dx = -rMax; dx <= rMax; dx++) {
            for (int dz = -rMax; dz <= rMax; dz++) {
                double d = Math.hypot(dx, dz);
                double ang = Math.atan2(dz, dx);
                double toothWave = Math.cos(ang * toothCount);
                boolean onTooth = (d > rDisk - 0.3 && d <= rDisk + toothLen && toothWave > 0.38);
                boolean onDisk = (d <= rDisk);
                if (!onDisk && !onTooth) continue;
                boolean isRim = (d > rDisk - 1.5 && d <= rDisk);
                boolean isInnerRing = (d > rDisk * 0.42 && d < rDisk * 0.56);
                boolean isGlassWindow = (!onTooth && d > rDisk * 0.56 && d < rDisk - 1.6 && Math.abs(Math.sin(ang * 4.0)) > 0.65);
                for (int y = topY - 2; y <= topY; y++) {
                    int blk;
                    if (y == topY) {
                        if (onTooth) blk = c.pickTex(cx + dx, y, cz + dz, 101, rimMix);
                        else if (isGlassWindow) blk = GLASS_YELLOW;
                        else if (isRim || isInnerRing) blk = (Math.floorMod(dx + dz, 2) == 0) ? accentBlk : c.pickTex(cx + dx, y, cz + dz, 102, rimMix);
                        else blk = c.pickTex(cx + dx, y, cz + dz, 103, mainMix);
                    } else if (y == topY - 1 && isGlassWindow) {
                        blk = OCHRE_FROGLIGHT;
                    } else {
                        blk = c.pickTex(cx + dx, y, cz + dz, 104, underMix);
                    }
                    c.setB(cx + dx, y, cz + dz, blk);
                }
            }
        }
    }

    // =========================================================================
    // 20. FROZEN LEVIATHAN RIBCAGE (Giant Sea-Dragon Skeleton · 0 Walls · 0 Pads)
    // =========================================================================
    private static int leviathanSpineZ(int x) {
        return (int) Math.round(Math.sin(x * 0.14) * 1.4);
    }

    private static void buildLeviathanRibs(Canvas c) {
        int[] boneMix = {BONE_BLOCK, SMOOTH_QUARTZ, CALCITE, DIORITE};
        int[] frostMix = {PACKED_ICE, BLUE_ICE, CALCITE, BONE_BLOCK};
        int[] underMix = {DEEPSLATE_BRICKS, TUFF_BRICKS, CALCITE};
        int[] ribMix = {BONE_BLOCK, CALCITE, SMOOTH_QUARTZ};

        // 1) Curved Fossilized Spine Walkway (X = -12..12, width ±3, Y = 19, ZERO side walls)
        for (int x = -12; x <= 12; x++) {
            int cz = leviathanSpineZ(x);
            boolean isVertebra = (Math.floorMod(x, 4) == 0);
            for (int dz = -3; dz <= 3; dz++) {
                boolean edge = Math.abs(dz) == 3;
                int keel = Math.max(1, 3 - Math.abs(dz));
                for (int y = 19 - keel; y <= 19; y++) {
                    int blk;
                    if (y == 19) {
                        if (dz == 0) blk = isVertebra ? BLUE_ICE : SMOOTH_QUARTZ;
                        else if (edge) blk = c.pickTex(x, y, cz + dz, 201, frostMix);
                        else blk = c.pickTex(x, y, cz + dz, 202, boneMix);
                    } else {
                        blk = c.pickTex(x, y, cz + dz, 203, underMix);
                    }
                    c.setB(x, y, cz + dz, blk);
                }
            }
        }

        // 2) Five Pairs of Soaring Curved Ivory Ribs (Wide 3-block open-void knock-off gaps between ribs)
        for (int rx : new int[]{-8, -4, 0, 4, 8}) {
            int cz = leviathanSpineZ(rx);
            int hPeak = 26 - (int) Math.floor(Math.abs(rx) * 0.25);
            for (int side : new int[]{-1, 1}) {
                int[][] pts = {
                        {side * 3, 20}, {side * 4, 20}, {side * 4, 21}, {side * 5, 21},
                        {side * 5, 22}, {side * 5, 23}, {side * 5, 24},
                        {side * 4, 24}, {side * 4, 25}, {side * 3, 25}
                };
                for (int[] pt : pts) {
                    c.setB(rx, pt[1], cz + pt[0], c.pickTex(rx, pt[1], cz + pt[0], 204, ribMix));
                }
                if (hPeak >= 26) {
                    c.setB(rx, 26, cz + side * 3, c.pickTex(rx, 26, cz + side * 3, 204, ribMix));
                    c.setB(rx, 26, cz + side * 2, c.pickTex(rx, 26, cz + side * 2, 204, ribMix));
                }
                if (rx == 0 || Math.abs(rx) == 8) {
                    c.setB(rx, 24, cz + side * 3, SOUL_LANTERN);
                    c.setB(rx, 25, cz + side * 3, BONE_BLOCK);
                }
            }
        }
        // Low Dorsal Spine Fin Cover at Mid (X = 0, Y = 20..21)
        c.setB(0, 20, leviathanSpineZ(0), BONE_BLOCK);
        c.setB(0, 21, leviathanSpineZ(0), PACKED_ICE);

        // 3) West Raised Horned Dragon Skull Platform (X = -18..-12, Y = 22)
        int scz = leviathanSpineZ(-13);
        for (int x = -18; x <= -12; x++) {
            int hw = x <= -16 ? 3 : 4;
            for (int dz = -hw; dz <= hw; dz++) {
                int keel = Math.max(1, 3 - (int) Math.floor(Math.abs(dz) * 0.6));
                for (int y = 22 - keel; y <= 22; y++) {
                    boolean isEye = (y == 22 && x == -16 && Math.abs(dz) == 2);
                    c.setB(x, y, scz + dz, isEye ? SEA_LANTERN : (y == 22 ? c.pickTex(x, y, scz + dz, 206, boneMix) : DEEPSLATE_BRICKS));
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            int hz = scz + side * 4;
            c.setB(-13, 23, hz, BONE_BLOCK); c.setB(-14, 23, hz, BONE_BLOCK);
            c.setB(-14, 24, hz, CALCITE);    c.setB(-15, 24, hz, BONE_BLOCK);
            c.setB(-15, 25, hz, BONE_BLOCK); c.setB(-16, 25, hz, PACKED_ICE);
            c.setB(-16, 26, hz, BLUE_ICE);
        }

        // 4) East Raised Forked Tail-Fluke Platform (X = 12..18, Y = 22)
        int tcz = leviathanSpineZ(13);
        for (int x = 12; x <= 18; x++) {
            int hw = x >= 16 ? 5 : 4;
            for (int dz = -hw; dz <= hw; dz++) {
                if (x >= 17 && Math.abs(dz) <= 1) continue; // Forked tail-fin V-notch
                int keel = Math.max(1, 3 - (int) Math.floor(Math.abs(dz) * 0.5));
                for (int y = 22 - keel; y <= 22; y++) {
                    c.setB(x, y, tcz + dz, y == 22 ? c.pickTex(x, y, tcz + dz, 208, Math.abs(dz) >= 4 ? frostMix : boneMix) : DEEPSLATE_BRICKS);
                }
            }
        }

        // Smooth Bone Stair Ramps climbing from Spine (Y=19) up to Skull (Y=22) and Tail Fluke (Y=22)
        c.buildStairRamp(-9, scz, -1, 0, 19, 22, 1, SMOOTH_QUARTZ, BONE_BLOCK);
        c.buildStairRamp( 9, tcz,  1, 0, 19, 22, 1, SMOOTH_QUARTZ, BONE_BLOCK);

        // 5) Under-Spine Sternum Belly Bridge (X = -7..7, Y = 15) + Open-Air Side Flank Stairs
        for (int x = -7; x <= 7; x++) {
            int cz = leviathanSpineZ(x);
            for (int dz = -1; dz <= 1; dz++) {
                c.setB(x, 15, cz + dz, dz == 0 ? PACKED_ICE : BONE_BLOCK);
                c.setB(x, 14, cz + dz, DEEPSLATE_BRICKS);
            }
        }
        int czW = leviathanSpineZ(-6), czE = leviathanSpineZ(6);
        for (int dz = -6; dz <= -2; dz++) {
            c.setB(-6, 15, czW + dz, BONE_BLOCK); c.setB(-7, 15, czW + dz, BONE_BLOCK); c.setB(-5, 15, czW + dz, BONE_BLOCK);
        }
        for (int dz = 2; dz <= 6; dz++) {
            c.setB( 6, 15, czE + dz, BONE_BLOCK); c.setB( 7, 15, czE + dz, BONE_BLOCK); c.setB( 5, 15, czE + dz, BONE_BLOCK);
        }
        c.buildStairRamp(-6, czW - 6, 0,  1, 15, 19, 1, BONE_BLOCK, DEEPSLATE_BRICKS);
        c.buildStairRamp( 6, czE + 6, 0, -1, 15, 19, 1, BONE_BLOCK, DEEPSLATE_BRICKS);

        c.placeDuelSpawns(-15, 22, scz, 15, 22, tcz, PACKED_ICE);
    }

    // =========================================================================
    // 21. HONEYBEE SKY-COMB (5 Floating Hexagonal Beehives & Honey Bridges)
    // =========================================================================
    private static void buildHoneySkycomb(Canvas c) {
        int[] combTop = {HONEYCOMB_BLOCK, YELLOW_TERRACOTTA, GOLD_BLOCK, RAW_GOLD_BLOCK, BEE_NEST};
        int[] combSide = {HONEYCOMB_BLOCK, ORANGE_TERRACOTTA, STRIPPED_OAK_WOOD, YELLOW_TERRACOTTA};

        // 1) Five Interlocking Hexagonal Honeycomb Islands (All open-edged)
        buildHoneyHex(c,   0, 20,   0, 6.8, 6, combTop, combSide); // Center Royal Comb Hex
        buildHoneyHex(c, -13, 20,  -4, 4.8, 5, combTop, combSide); // West Spawn Hex
        buildHoneyHex(c,  13, 20,   4, 4.8, 5, combTop, combSide); // East Spawn Hex
        buildHoneyHex(c,   3, 22, -12, 4.4, 5, combTop, combSide); // North Sunflower Hex
        buildHoneyHex(c,  -3, 22,  12, 4.4, 5, combTop, combSide); // South Sunflower Hex

        // 2) Central Stepped Queen's Comb Dais (Y = 22) + 4 clean 2-step oak-plank stairs
        buildHoneyHex(c, 0, 22, 0, 2.5, 2, combTop, combSide);
        c.setB(0, 22, 0, OCHRE_FROGLIGHT);
        c.buildStairRamp(-4, 0,  1, 0, 20, 22, 0, OAK_PLANKS, HONEYCOMB_BLOCK);
        c.buildStairRamp( 4, 0, -1, 0, 20, 22, 0, OAK_PLANKS, HONEYCOMB_BLOCK);
        c.buildStairRamp(0, -4, 0,  1, 20, 22, 0, OAK_PLANKS, HONEYCOMB_BLOCK);
        c.buildStairRamp(0,  4, 0, -1, 20, 22, 0, OAK_PLANKS, HONEYCOMB_BLOCK);

        // 3) Narrow Open-Void Honey & Oak Bridges linking Spawn Hexes to Center Hex
        for (int[] seg : new int[][]{{-9, -3, -5, -1}, {5, 1, 9, 3}}) {
            int steps = 10;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int bx = (int) Math.round(seg[0] + (seg[2] - seg[0]) * t);
                int bz = (int) Math.round(seg[1] + (seg[3] - seg[1]) * t);
                for (int dw = -1; dw <= 1; dw++) {
                    c.setB(bx, 20, bz + dw, dw == 0 ? (i % 2 == 0 ? HONEYCOMB_BLOCK : BIRCH_PLANKS) : OAK_PLANKS);
                    c.setB(bx, 19, bz + dw, (i % 3 == 0 && dw == 0) ? HONEY_BLOCK : STRIPPED_OAK_WOOD);
                }
            }
        }
        // Place upper/lower landing strips BEFORE buildStairRamp so final top steps stay real stairs!
        c.fillBox( 1, 19,  -9,  3, 20, -6, OAK_PLANKS);
        c.fillBox(-3, 19,   6, -1, 20,  9, OAK_PLANKS);
        c.fillBox( 1, 21, -10,  3, 22, -9, HONEYCOMB_BLOCK);
        c.fillBox(-3, 21,   9, -1, 22, 10, HONEYCOMB_BLOCK);
        c.buildStairRamp( 2, -6, 0, -1, 20, 22, 1, OAK_PLANKS, STRIPPED_OAK_WOOD);
        c.buildStairRamp(-2,  6, 0,  1, 20, 22, 1, OAK_PLANKS, STRIPPED_OAK_WOOD);

        // 4) Twin Giant Sculpted Sunflowers + Perched Vanilla Honeybees
        for (int[] sf : new int[][]{{4, -14, 1}, {-4, 14, -1}}) {
            int sx = sf[0], sz = sf[1], dirZ = sf[2];
            for (int y = 23; y <= 26; y++) c.setB(sx, y, sz, MOSS);
            c.setB(sx - 1, 24, sz, OAK_LEAVES);
            c.setB(sx + 1, 25, sz, OAK_LEAVES);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    c.setB(sx + dx, 27 + dy, sz + dirZ, (dx == 0 && dy == 0) ? BROWN_TERRACOTTA : WOOL_GOLD);
                }
            }
            c.setB(sx, 27, sz, MOSS);
            c.setB(sx, 29, sz + dirZ, WOOL_GOLD);
            c.setB(sx, 29, sz, BLACK_WOOL);
            c.setB(sx, 29, sz - dirZ, WOOL_GOLD);
            c.setB(sx - 1, 29, sz, GLASS_WHITE);
            c.setB(sx + 1, 29, sz, GLASS_WHITE);
        }

        // 5) Hanging Under-Comb Wax Catwalk (Y = 15) + Open Exterior Flank Stairs (offset cleanly to X=±5)
        for (int x = -7; x <= 7; x++) {
            for (int z = -1; z <= 1; z++) {
                c.setB(x, 15, z, z == 0 ? HONEYCOMB_BLOCK : OAK_PLANKS);
                c.setB(x, 14, z, STRIPPED_OAK_WOOD);
            }
        }
        for (int z = 1; z <= 6; z++) c.fillBox(-6, 14, z, -4, 15, z, OAK_PLANKS);
        for (int z = -6; z <= -1; z++) c.fillBox(4, 14, z, 6, 15, z, OAK_PLANKS);
        c.buildSuspendedStair(-5,  1, 0,  1, 20, 15, 1, BIRCH_PLANKS, STRIPPED_OAK_WOOD);
        c.buildSuspendedStair( 5, -1, 0, -1, 20, 15, 1, BIRCH_PLANKS, STRIPPED_OAK_WOOD);

        c.placeDuelSpawns(-13, 20, -4, 13, 20, 4, GOLD_BLOCK);
    }

    private static void buildHoneyHex(Canvas c, int cx, int topY, int cz, double r, int depth, int[] combTop, int[] combSide) {
        int ri = (int) Math.ceil(r + 1.0);
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                double hd = Math.max(Math.abs(dx), Math.abs(dx) * 0.5 + Math.abs(dz) * 0.866);
                if (hd > r) continue;
                boolean edge = (hd > r - 1.1);
                int drip = (int) Math.round(depth * Math.max(0.25, 1.0 - (hd / (r + 0.5)) * 0.85) + hash2(cx + dx, cz + dz, 301) * 1.8);
                for (int y = topY - drip; y <= topY; y++) {
                    int blk;
                    if (y == topY) {
                        blk = edge ? (Math.floorMod(dx + dz, 2) == 0 ? STRIPPED_OAK_WOOD : HONEYCOMB_BLOCK)
                                : c.pickTex(cx + dx, y, cz + dz, 302, combTop);
                    } else if (y == topY - drip && hash2(cx + dx, cz + dz, 303) < 0.35) {
                        blk = HONEY_BLOCK;
                    } else {
                        blk = c.pickTex(cx + dx, y, cz + dz, 304, combSide);
                    }
                    c.setB(cx + dx, y, cz + dz, blk);
                }
            }
        }
    }

    // =========================================================================
    // 22. SKYLINE STEEL GIRDERS (High-Altitude Skyscraper Beams & Tower Crane)
    // =========================================================================
    private static void buildSkyGirders(Canvas c) {
        int[] slabMix = {LIGHT_GRAY_CONCRETE, GRAY_CONCRETE, STONE_BRICKS, POLISHED_DEEPSLATE};
        int[] rustMix = {COPPER_BLOCK, RAW_IRON_BLOCK, POLISHED_DEEPSLATE, IRON_BLOCK};
        int[] flangeMix = {POLISHED_DEEPSLATE, IRON_BLOCK, COPPER_BLOCK};
        int[] deckMix = {OAK_PLANKS, SPRUCE_PLANKS, IRON_BLOCK};

        // 1) West & East Reinforced Concrete Floor Slabs (X = -16..-10 & 10..16, Z = -8..8, Y = 19)
        for (int side : new int[]{-1, 1}) {
            int x0 = side < 0 ? -16 : 10, x1 = side < 0 ? -10 : 16;
            for (int x = x0; x <= x1; x++) {
                for (int z = -8; z <= 8; z++) {
                    boolean isHazard = (Math.abs(z) == 8 || x == (side < 0 ? -10 : 10));
                    for (int y = 17; y <= 19; y++) {
                        int blk;
                        if (y == 19) blk = isHazard ? (Math.floorMod(x + z, 2) == 0 ? YELLOW_CONCRETE : BLACK_CONCRETE) : c.pickTex(x, y, z, 401, slabMix);
                        else blk = y == 18 ? GRAY_CONCRETE : POLISHED_DEEPSLATE;
                        c.setB(x, y, z, blk);
                    }
                }
            }
            // Tactical Cover: Red-Brick Pallets & Tool Barrels
            int cx = side * 12;
            c.fillBox(cx, 20, -5, cx + side, 20, -4, OAK_PLANKS);
            c.setB(cx, 21, -5, BRICKS); c.setB(cx + side, 21, -5, BRICKS); c.setB(cx, 21, -4, RED_TERRACOTTA);
            c.setB(cx, 20,  4, CRATE);  c.setB(cx, 20, 5, CRATE);          c.setB(cx, 21, 4, OAK_PLANKS, SH_SLAB_BOT);
        }

        // 2) Three Exposed Open-Air Steel I-Beam Girders Spanning the Void (X = -10..10, Y = 19)
        for (int gz : new int[]{-6, 0, 6}) {
            for (int x = -10; x <= 10; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean isFlange = (Math.abs(dz) == 1);
                    int topBlk = isFlange
                            ? c.pickTex(x, 19, gz + dz, 403, flangeMix)
                            : (Math.floorMod(x, 2) == 0 ? OAK_PLANKS : c.pickTex(x, 19, gz, 404, rustMix));
                    c.setB(x, 19, gz + dz, topBlk);
                }
                c.setB(x, 18, gz, POLISHED_DEEPSLATE);
                c.setB(x, 17, gz - 1, DEEPSLATE_TILES);
                c.setB(x, 17, gz, IRON_BLOCK);
                c.setB(x, 17, gz + 1, DEEPSLATE_TILES);
            }
        }
        // Open Steel Cross-Strut Connectors at X = ±5 (100% clear of the X = -10..-6 & 6..10 maintenance stairs!)
        for (int sx : new int[]{-5, 5}) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(z) <= 1) continue;
                c.setB(sx, 19, z, Math.floorMod(z, 2) == 0 ? OAK_PLANKS : IRON_BLOCK);
                c.setB(sx, 18, z, POLISHED_DEEPSLATE);
            }
        }

        // 3) Central Yellow Tower Crane Mast, Elevated Deck (Y = 24) & Overhead Jib Boom (Y = 29)
        for (int y = 15; y <= 24; y++) {
            for (int[] cr : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                c.setB(cr[0], y, cr[1], y % 2 == 0 ? YELLOW_CONCRETE : BLACK_CONCRETE);
            }
            if (y % 2 == 0) {
                c.setB(0, y, -1, IRON_BARS); c.setB(0, y, 1, IRON_BARS);
                c.setB(-1, y, 0, IRON_BARS); c.setB(1, y, 0, IRON_BARS);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                c.setB(dx, 24, dz, rim ? (Math.floorMod(dx + dz, 2) == 0 ? YELLOW_CONCRETE : BLACK_CONCRETE) : c.pickTex(dx, 24, dz, 407, deckMix));
                c.setB(dx, 23, dz, POLISHED_DEEPSLATE);
            }
        }
        for (int y = 25; y <= 31; y++) {
            c.setB(0, y, -2, y % 2 == 0 ? YELLOW_CONCRETE : BLACK_CONCRETE);
            if (y >= 28 && y <= 30) { c.setB(-1, y, -2, YELLOW_CONCRETE); c.setB(1, y, -2, YELLOW_CONCRETE); }
        }
        for (int x = -11; x <= 11; x++) {
            c.setB(x, 29, -2, Math.floorMod(x, 2) == 0 ? YELLOW_CONCRETE : IRON_BLOCK);
            if (Math.abs(x) <= 8 && Math.floorMod(x, 2) == 0) c.setB(x, 30, -2, YELLOW_CONCRETE);
        }
        c.fillBox(9, 28, -3, 11, 30, -1, GRAY_CONCRETE);
        for (int y = 26; y <= 28; y++) c.setB(-9, y, -2, CHAIN);
        c.setB(-9, 25, -2, OAK_PLANKS);
        c.setB(-9, 24, -2, LANTERN);

        // Symmetrical West & East Timber Scaffold Stairs climbing from Center Girder (Y=19) up to Crane Deck (Y=24)
        c.buildStairRamp(-7, 0,  1, 0, 19, 24, 1, OAK_PLANKS, POLISHED_DEEPSLATE);
        c.buildStairRamp( 7, 0, -1, 0, 19, 24, 1, OAK_PLANKS, POLISHED_DEEPSLATE);

        // 4) Under-Girder Steel Maintenance Catwalk (Y = 15) + Open Access Stairs
        for (int x = -7; x <= 7; x++) {
            c.setB(x, 15, -3, IRON_BLOCK); c.setB(x, 15, -4, POLISHED_DEEPSLATE);
            c.setB(x, 15,  3, IRON_BLOCK); c.setB(x, 15,  4, POLISHED_DEEPSLATE);
        }
        for (int z = -3; z <= 3; z++) {
            c.setB(0, 15, z, IRON_BLOCK); c.setB(-1, 15, z, POLISHED_DEEPSLATE); c.setB(1, 15, z, POLISHED_DEEPSLATE);
        }
        c.buildSuspendedStair(-10, -3,  1, 0, 19, 15, 1, POLISHED_DEEPSLATE, GRAY_CONCRETE);
        c.buildSuspendedStair( 10,  3, -1, 0, 19, 15, 1, POLISHED_DEEPSLATE, GRAY_CONCRETE);

        c.placeDuelSpawns(-14, 19, 0, 14, 19, 0, YELLOW_CONCRETE);
    }

    // =========================================================================
    // 23. CELESTIAL LOTUS PADS (Giant Floating Jade Lily-Pads & Blooming Lotus)
    // =========================================================================
    private static void buildLotusPads(Canvas c) {
        int[] padMix = {MOSS, GREEN_TERRACOTTA, LIME_TERRACOTTA, GRASS};
        int[] underMix = {DARK_OAK_WOOD, GREEN_TERRACOTTA, MOSS};
        int[] petalMix = {PINK_WOOL, MAGENTA_WOOL, PINK_TERRACOTTA};

        // 1) Five Floating Jade Lily-Pads (All 100% open-edged)
        buildLilyPad(c,   0, 19,   0, 8.2, Math.PI * 0.5, padMix, underMix);
        buildLilyPad(c, -13, 19,  -5, 4.9, 0.2, padMix, underMix);
        buildLilyPad(c,  13, 19,   5, 4.9, Math.PI + 0.2, padMix, underMix);
        buildLilyPad(c,   4, 21, -13, 4.5, -Math.PI * 0.5, padMix, underMix);
        buildLilyPad(c,  -4, 21,  13, 4.5,  Math.PI * 0.5, padMix, underMix);

        // 2) Central Blooming Pink-and-Gold Lotus (6 Sculpted Open Petals)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) <= 2.1) {
                    c.setB(dx, 20, dz, (dx == 0 && dz == 0) ? OCHRE_FROGLIGHT : (Math.floorMod(dx + dz, 2) == 0 ? GOLD_BLOCK : WOOL_GOLD));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double ang = (i * Math.PI) / 3.0;
            int px = (int) Math.round(Math.cos(ang) * 4.6), pz = (int) Math.round(Math.sin(ang) * 4.6);
            int ox = (int) Math.round(Math.cos(ang) * 5.8), oz = (int) Math.round(Math.sin(ang) * 5.8);
            c.setB(px, 20, pz, MAGENTA_WOOL); c.setB(px, 21, pz, PINK_WOOL);
            c.setB(ox, 20, oz, PINK_TERRACOTTA); c.setB(ox, 21, oz, MAGENTA_WOOL);
            c.setB(ox, 22, oz, c.pickTex(ox, 22, oz, 504, petalMix));
            c.setB(ox, 23, oz, WHITE_WOOL);
            c.setB(px, 20, oz, PINK_WOOL);
        }

        // 3) Curved Bamboo-Mosaic Bridges linking Spawn Pads to Center Lotus
        for (int[] seg : new int[][]{{-10, -4, -6, -2}, {6, 2, 10, 4}}) {
            int steps = 10;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int bx = (int) Math.round(seg[0] + (seg[2] - seg[0]) * t);
                int bz = (int) Math.round(seg[1] + (seg[3] - seg[1]) * t);
                for (int dw = -1; dw <= 1; dw++) {
                    c.setB(bx, 19, bz + dw, dw == 0 ? BAMBOO_MOSAIC : BAMBOO_PLANKS);
                    c.setB(bx, 18, bz + dw, OAK_WOOD);
                }
            }
        }
        // Place landing extensions BEFORE buildStairRamp so top steps stay real stairs!
        c.fillBox( 1, 18, -10,  3, 19, -7, BAMBOO_PLANKS);
        c.fillBox(-3, 18,   7, -1, 19, 10, BAMBOO_PLANKS);
        c.fillBox( 1, 20, -11,  3, 21, -10, BAMBOO_MOSAIC);
        c.fillBox(-3, 20,  10, -1, 21,  11, BAMBOO_MOSAIC);
        c.buildStairRamp( 2, -7, 0, -1, 19, 21, 1, BAMBOO_PLANKS, DARK_OAK_WOOD);
        c.buildStairRamp(-2,  7, 0,  1, 19, 21, 1, BAMBOO_PLANKS, DARK_OAK_WOOD);

        for (int[] b : new int[][]{{5, -15}, {-5, 15}}) {
            c.setB(b[0], 22, b[1], MAGENTA_WOOL);
            c.setB(b[0], 23, b[1], PEARLESCENT_FROGLIGHT);
        }

        // 4) Hanging Root-Stem Underpass (Y = 15) + Open Bamboo Access Stairs
        for (int x = -7; x <= 7; x++) {
            for (int z = -1; z <= 1; z++) {
                c.setB(x, 15, z, z == 0 ? BAMBOO_MOSAIC : MOSS);
                c.setB(x, 14, z, DARK_OAK_WOOD);
            }
        }
        for (int z = 1; z <= 7; z++) c.fillBox(-7, 14, z, -5, 15, z, DARK_OAK_WOOD);
        for (int z = -7; z <= -1; z++) c.fillBox(5, 14, z, 7, 15, z, DARK_OAK_WOOD);
        c.buildSuspendedStair(-6,  3, 0,  1, 19, 15, 1, BAMBOO_PLANKS, DARK_OAK_WOOD);
        c.buildSuspendedStair( 6, -3, 0, -1, 19, 15, 1, BAMBOO_PLANKS, DARK_OAK_WOOD);

        c.placeDuelSpawns(-13, 19, -5, 13, 19, 5, BAMBOO_MOSAIC);
    }

    private static void buildLilyPad(Canvas c, int cx, int topY, int cz, double r, double notchAng, int[] padMix, int[] underMix) {
        int ri = (int) Math.ceil(r + 1.0);
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r) continue;
                double ang = Math.atan2(dz, dx);
                double diff = Math.abs(ang - notchAng);
                if (diff > Math.PI) diff = Math.PI * 2.0 - diff;
                if (d > r * 0.45 && diff < 0.24) continue;
                boolean isVein = (Math.abs(Math.sin((ang - notchAng) * 4.0)) < 0.14 && d > 1.5);
                double frac = d / (r + 1.0);
                int depth = Math.max(1, (int) Math.round((1.0 - frac * frac) * 3.5));
                for (int y = topY - depth; y <= topY; y++) {
                    int blk;
                    if (y == topY) blk = isVein ? ((d % 2.0 < 1.0) ? LIME_TERRACOTTA : VERDANT_FROGLIGHT) : c.pickTex(cx + dx, y, cz + dz, 501, padMix);
                    else blk = c.pickTex(cx + dx, y, cz + dz, 502, underMix);
                    c.setB(cx + dx, y, cz + dz, blk);
                }
            }
        }
    }

    // =========================================================================
    // 24. SKY-WINDMILL CRAG (Open Harvest Island, Grain Docks & Dutch Mill)
    // =========================================================================
    private static void buildSkyWindmill(Canvas c) {
        int[] grassMix = {GRASS, MOSS, COARSE_DIRT, PACKED_MUD};
        int[] pathMix = {COBBLE, MOSSY_COBBLE, STONE_BRICKS, PACKED_MUD};
        int[] plasterMix = {CALCITE, TERRACOTTA_WHITE, DIORITE, SMOOTH_QUARTZ};
        int[] subMix = {COARSE_DIRT, PACKED_MUD, COBBLE};
        int[] deepMix = {STONE, COBBLE, DEEPSLATE};
        int[] dockMix = {OAK_PLANKS, SPRUCE_PLANKS, STRIPPED_OAK_WOOD};
        int[] stoneMix = {STONE_BRICKS, COBBLE, MOSSY_COBBLE};
        int[] balcMix = {OAK_PLANKS, SPRUCE_PLANKS};
        int[] roofMix = {RED_TERRACOTTA, BRICKS, COPPER_BLOCK};

        // 1) Open-Edged Terraced Floating Harvest Crag (RX = 13, RZ = 12, Y = 19, ZERO side walls)
        for (int x = -13; x <= 13; x++) {
            for (int z = -12; z <= 12; z++) {
                double d = Math.hypot(x / 13.2, z / 11.8);
                if (d > 1.0) continue;
                int depth = Math.max(2, (int) Math.round((1.0 - d * d) * 8.5 + hash2(x, z, 601) * 1.5));
                boolean onPath = (Math.abs(z) <= 1 || Math.abs(x) <= 1);
                for (int y = 19 - depth; y <= 19; y++) {
                    int blk;
                    if (y == 19) blk = onPath ? c.pickTex(x, y, z, 602, pathMix) : c.pickTex(x, y, z, 603, grassMix);
                    else if (y >= 17) blk = c.pickTex(x, y, z, 604, subMix);
                    else blk = c.pickTex(x, y, z, 605, deepMix);
                    c.setB(x, y, z, blk);
                }
            }
        }

        // 2) Twin Open Timber Grain-Loading Docks jutting over the Void (X = -18..-11 & 11..18, Z = -3..3)
        for (int side : new int[]{-1, 1}) {
            int x0 = side < 0 ? -18 : 11, x1 = side < 0 ? -11 : 18;
            for (int x = x0; x <= x1; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean beam = (Math.abs(z) == 3 || x == (side < 0 ? -18 : 18));
                    c.setB(x, 19, z, beam ? DARK_OAK_WOOD : c.pickTex(x, 19, z, 606, dockMix));
                    c.setB(x, 18, z, Math.abs(z) == 2 ? SPRUCE_WOOD : DARK_OAK_PLANKS);
                }
            }
            int hx = side * 14;
            c.setB(hx, 20, -2, HAY_BLOCK); c.setB(hx + side, 20, -2, HAY_BLOCK); c.setB(hx, 21, -2, HAY_BLOCK, SH_SLAB_BOT);
            c.setB(hx, 20,  2, CRATE);     c.setB(hx + side, 20,  2, CRATE);
        }

        // 3) Carved Cellar Millstone Underpass (Y = 14) running under the Windmill
        TunnelPal tunPal = new TunnelPal(COBBLE, OAK_PLANKS, STONE_BRICKS, SPRUCE_PLANKS, DARK_OAK_WOOD, LANTERN);
        c.carveTunnel(-8, 0, 8, 0, 14, tunPal);
        c.buildSuspendedStair(-11, 0,  1, 0, 19, 14, 1, COBBLE, STONE_BRICKS);
        c.buildSuspendedStair( 11, 0, -1, 0, 19, 14, 1, COBBLE, STONE_BRICKS);

        // 4) Centerpiece Classic Dutch Sky-Windmill (Walk-Through Archway + Open Y=24 Balcony + 4 Giant Sails)
        for (int y = 20; y <= 23; y++) {
            for (int[] cr : new int[][]{{-3,-3},{-3,-2},{-2,-3}, {3,-3},{3,-2},{2,-3}, {-3,3},{-3,2},{-2,3}, {3,3},{3,2},{2,3}}) {
                c.setB(cr[0], y, cr[1], c.pickTex(cr[0], y, cr[1], 608, stoneMix));
            }
        }
        // Open Unguarded Circular Mill Balcony (Y = 24, radius 5.4, ZERO railings)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 5.4) continue;
                c.setB(dx, 24, dz, d > 4.4 ? DARK_OAK_WOOD : c.pickTex(dx, 24, dz, 609, balcMix));
                if (d <= 3.6) c.setB(dx, 23, dz, SPRUCE_PLANKS);
            }
        }
        // Upper White-Plaster & Timber Octagonal Mill Tower (Y = 25..30)
        for (int y = 25; y <= 30; y++) {
            double r = y >= 29 ? 2.4 : 2.9;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r || d < r - 1.1) continue;
                    boolean isBeam = (Math.abs(dx) == 2 && Math.abs(dz) == 2) || y == 28;
                    c.setB(dx, y, dz, isBeam ? DARK_OAK_WOOD : c.pickTex(dx, y, dz, 610, plasterMix));
                }
            }
        }
        // Tapered Copper & Red-Terracotta Mill Dome Roof (Y = 31..34)
        for (int step = 0; step <= 3; step++) {
            int y = 31 + step;
            double r = 2.8 - step * 0.7;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.hypot(dx, dz) <= r) {
                        c.setB(dx, y, dz, step >= 2 ? COPPER_BLOCK : c.pickTex(dx, y, dz, 611, roofMix));
                    }
                }
            }
        }
        c.setB(0, 35, 0, GOLD_BLOCK);

        // Giant 4-Blade Timber & White-Wool Windmill Sails (right blade fans upward so SE balcony stairs have full headroom!)
        c.setB(0, 28, 3, DARK_OAK_WOOD);
        c.setB(0, 28, 4, GOLD_BLOCK);
        for (int k = 1; k <= 7; k++) {
            c.setB(0, 28 + k, 4, DARK_OAK_WOOD);
            if (k >= 2) { c.setB(-1, 28 + k, 4, WHITE_WOOL); c.setB(-2, 28 + k, 4, k % 2 == 0 ? OAK_PLANKS : WHITE_WOOL); }
            if (k <= 6) {
                c.setB(0, 28 - k, 4, DARK_OAK_WOOD);
                if (k >= 2) { c.setB(1, 28 - k, 4, WHITE_WOOL); c.setB(2, 28 - k, 4, k % 2 == 0 ? OAK_PLANKS : WHITE_WOOL); }
            }
            c.setB( k, 28, 4, DARK_OAK_WOOD);
            if (k >= 2) { c.setB( k, 29, 4, WHITE_WOOL); c.setB( k, 30, 4, k % 2 == 0 ? OAK_PLANKS : WHITE_WOOL); }
            c.setB(-k, 28, 4, DARK_OAK_WOOD);
            if (k >= 2) { c.setB(-k, 27, 4, WHITE_WOOL); c.setB(-k, 26, 4, k % 2 == 0 ? OAK_PLANKS : WHITE_WOOL); }
        }

        // Symmetrical Exterior Open-Air Oak Stairways climbing from NW & SE terraces (Y=19) up onto the Y=24 Mill Balcony
        c.fillBox(-5, 24, -5, -3, 24, -3, OAK_PLANKS);
        c.fillBox( 3, 24,  3,  5, 24,  5, OAK_PLANKS);
        c.buildStairRamp(-9, -4,  1, 0, 19, 24, 1, OAK_PLANKS, SPRUCE_WOOD);
        c.buildStairRamp( 9,  4, -1, 0, 19, 24, 1, OAK_PLANKS, SPRUCE_WOOD);

        for (int[] l : new int[][]{{-5, 0}, {5, 0}, {0, -5}}) c.setB(l[0], 25, l[1], LANTERN);

        c.placeDuelSpawns(-16, 19, 0, 16, 19, 0, GOLD_BLOCK);
    }

    // =========================================================================
    // EXCLUSIVE TITAN RAID BOSS ARENAS (3 High-Detail 1v5 Boss Arenas)
    // Shifted +8 in Y so underground Y=4 tunnels sit cleanly at Y=12 (above voidDeathY=5)
    // and tallest dome roofs (Y=34 -> Y=42) stay cleanly below LOBBY_OFFSET_Y=50!
    // =========================================================================

    private static final int TITAN_Y_OFF = 8;

    private static double titanHash2(double x, double z) {
        double n = Math.sin(x * 127.1 + z * 311.7) * 43758.5453;
        return n - Math.floor(n);
    }

    private static int titanPickTex(int x, int z, int[] list) {
        int idx = (int) Math.floor(titanHash2(x, z) * list.length);
        return list[Math.floorMod(idx, list.length)];
    }

    private static void titanStairFlight(
            Canvas c, int xStart, int zStart, int dirX, int dirZ,
            int yLow, int yHigh, int halfW, int stairBlk, int supportBlk, int headH
    ) {
        int steps = yHigh - yLow;
        if (steps <= 0) return;
        int stShape = dirX > 0 ? SH_STAIR_E : (dirX < 0 ? SH_STAIR_W : (dirZ > 0 ? SH_STAIR_S : SH_STAIR_N));
        int rtX = -dirZ, rtZ = dirX;
        int yl = yLow + TITAN_Y_OFF;
        int yh = yHigh + TITAN_Y_OFF;
        // Lower flush entry landing
        for (int w = -halfW; w <= halfW; w++) {
            int bx = xStart + rtX * w, bz = zStart + rtZ * w;
            if (c.getB(bx, yl, bz) == AIR) c.setB(bx, yl, bz, supportBlk);
            for (int h = 1; h <= headH; h++) c.setB(bx, yl + h, bz, AIR);
        }
        c.stairClearances.add(new int[]{xStart, yl, zStart});
        // Every climbing step (INCLUDING final top step!) = real stair block with guaranteed headroom!
        for (int i = 1; i <= steps; i++) {
            int cx = xStart + dirX * i, cz = zStart + dirZ * i, sy = yl + i;
            for (int w = -halfW; w <= halfW; w++) {
                int bx = cx + rtX * w, bz = cz + rtZ * w;
                for (int y = yl; y < sy; y++) c.setB(bx, y, bz, supportBlk);
                c.setB(bx, sy, bz, stairBlk, stShape);
                for (int h = 1; h <= headH; h++) c.setB(bx, sy + h, bz, AIR);
            }
            c.stairClearances.add(new int[]{cx, sy, cz});
            if (i == steps) {
                c.topStepChecks.add(new int[]{cx, sy, cz, stShape});
            }
        }
        // Upper flush exit landing
        int ex = xStart + dirX * (steps + 1), ez = zStart + dirZ * (steps + 1);
        for (int w = -halfW; w <= halfW; w++) {
            int bx = ex + rtX * w, bz = ez + rtZ * w;
            for (int y = yl; y <= yh; y++) if (c.getB(bx, y, bz) == AIR) c.setB(bx, y, bz, supportBlk);
            c.setB(bx, yh, bz, supportBlk, SH_FULL);
            for (int h = 1; h <= headH; h++) c.setB(bx, yh + h, bz, AIR);
        }
        c.stairClearances.add(new int[]{ex, yh, ez});
    }

    private static void titanCarveTunnelNetwork(Canvas c, int[][] segments) {
        // Pass 1: Exterior casing walls/floor/roof
        for (int[] seg : segments) {
            int x0 = seg[0], z0 = seg[1], x1 = seg[2], z1 = seg[3];
            int floorY = seg[4] + TITAN_Y_OFF, halfW = seg[5], wallB = seg[7], ribB = seg[8];
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            for (int s = 0; s <= steps; s++) {
                double t = steps > 0 ? s / (double) steps : 0.0;
                int cx = (int) Math.round(x0 + (x1 - x0) * t);
                int cz = (int) Math.round(z0 + (z1 - z0) * t);
                boolean isRib = (s % 5 == 0);
                for (int ox = -halfW - 1; ox <= halfW + 1; ox++) {
                    for (int oz = -halfW - 1; oz <= halfW + 1; oz++) {
                        int x = cx + ox, z = cz + oz;
                        for (int y = floorY - 1; y <= floorY + 4; y++) {
                            if (c.getB(x, y, z) == AIR) c.setB(x, y, z, isRib ? ribB : wallB);
                        }
                    }
                }
            }
        }
        // Pass 2: Carve clean 3-block-tall interiors, textured floor, and glowing ceiling ribs
        for (int[] seg : segments) {
            int x0 = seg[0], z0 = seg[1], x1 = seg[2], z1 = seg[3];
            int floorY = seg[4] + TITAN_Y_OFF, halfW = seg[5];
            int floorB = seg[6], wallB = seg[7], ribB = seg[8], lightB = seg[9];
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            for (int s = 0; s <= steps; s++) {
                double t = steps > 0 ? s / (double) steps : 0.0;
                int cx = (int) Math.round(x0 + (x1 - x0) * t);
                int cz = (int) Math.round(z0 + (z1 - z0) * t);
                boolean isRib = (s % 5 == 0);
                for (int ox = -halfW; ox <= halfW; ox++) {
                    for (int oz = -halfW; oz <= halfW; oz++) {
                        int x = cx + ox, z = cz + oz;
                        c.setB(x, floorY, z, floorB);
                        for (int h = 1; h <= 3; h++) c.setB(x, floorY + h, z, AIR);
                        c.setB(x, floorY + 4, z, isRib ? ribB : wallB);
                    }
                }
                if (isRib && s > 1 && s < steps - 1) c.setB(cx, floorY + 4, cz, lightB);
                c.tunnelClearances.add(new int[]{cx, floorY, cz});
            }
        }
    }

    private static void titanBuildTree(Canvas c, int tx, int tyRaw, int tz, int h, int leafB) {
        int ty = tyRaw + TITAN_Y_OFF;
        for (int y = 0; y < h; y++) c.setB(tx, ty + y, tz, STRIPPED_SPRUCE_WOOD);
        for (int dy = -1; dy <= 2; dy++) {
            double rr = dy == 2 ? 1.2 : (dy == 1 ? 2.1 : 2.6);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= rr && (d < rr - 0.3 || titanHash2(tx + dx + dy * 7, tz + dz) > 0.3)) {
                        if (dx == 0 && dz == 0 && dy < 0) continue;
                        c.setB(tx + dx, ty + h + dy, tz + dz, leafB);
                    }
                }
            }
        }
        c.setB(tx, ty + h, tz, leafB);
    }

    private static void titanRegisterSpawns(Canvas c, int[] titanPos, int[][] hunterPositions) {
        int ox = c.origin.getX(), oy = c.origin.getY(), oz = c.origin.getZ();
        Vec3 titanSpawn = new Vec3(ox + titanPos[0] + 0.5, oy + titanPos[1] + TITAN_Y_OFF + 1.0, oz + titanPos[2] + 0.5);
        c.spawns.clear();
        c.spawnYaws.clear();
        // Index 0 = Dedicated TITAN Boss Throne Spawn (facing South toward Hunters!)
        c.spawns.add(titanSpawn);
        c.spawnYaws.add(0.0f);
        // Indices 1..5 = 5 Allied Hunter Spawns (facing North toward the TITAN!)
        for (int[] hp : hunterPositions) {
            c.spawns.add(new Vec3(ox + hp[0] + 0.5, oy + hp[1] + TITAN_Y_OFF + 1.0, oz + hp[2] + 0.5));
            c.spawnYaws.add(180.0f);
        }
        c.spawnA = titanSpawn;
        c.yawA = 0.0f;
        c.spawnB = c.spawns.size() > 3 ? c.spawns.get(3) : c.spawns.get(1);
        c.yawB = 180.0f;
    }

    // -------------------------------------------------------------------------
    // TITAN MAP 1: THE SUNKEN COLOSSEUM (Circular Enclosed Domed Amphitheater + Catacombs!)
    // -------------------------------------------------------------------------
    private static void buildSunkenColosseum(Canvas c) {
        final int R = 33;
        final int YO = TITAN_Y_OFF;
        int[] trackPal = {CUT_SANDSTONE, STONE_BRICKS};
        int[] sandPal = {SAND, SMOOTH_SANDSTONE, SANDSTONE, SAND};
        int[] outerPal = {STONE_BRICKS, CRACKED_STONE_BRICKS, CUT_SANDSTONE};
        int[] wallPal = {SANDSTONE, CUT_SANDSTONE, STONE_BRICKS};
        int[] colPal = {SANDSTONE, CUT_SANDSTONE, SMOOTH_SANDSTONE, STONE_BRICKS};
        int[] domePal = {CUT_SANDSTONE, TERRACOTTA, ORANGE_TERRACOTTA};
        int[] thronePal = {CUT_SANDSTONE, DEEPSLATE_TILES, SMOOTH_SANDSTONE};

        // 1) Solid Circular Foundation (Y=2..9) & Multi-Textured Sand/Travertine Arena Floor (Y=10)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.4) continue;
                for (int y = 2; y <= 9; y++) {
                    c.setB(x, y + YO, z, y <= 4 ? DEEPSLATE_BRICKS : STONE_BRICKS);
                }
                boolean onCenterRing = (d > 7.4 && d < 8.6);
                boolean onOuterTrack = (d > 19.5 && d < 21.0);
                int topB = onCenterRing ? RED_SANDSTONE
                        : (onOuterTrack ? titanPickTex(x, z, trackPal)
                        : (d < 19.5 ? titanPickTex(x, z, sandPal) : titanPickTex(x, z, outerPal)));
                c.setB(x, 10 + YO, z, topB);
            }
        }

        // 2) Circular Tiered Amphitheater Walls (r=25..33, Y=11..25) + 360° Elevated Spectator Ring (Y=16)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.4 || d < 25.0) continue;
                double ang = Math.atan2(z, x);
                boolean isArchCol = Math.abs(Math.sin(ang * 12)) < 0.16;
                if (d >= 25.2 && d <= 29.8) {
                    for (int y = 11; y <= 15; y++) {
                        if (d >= 26.2 && d <= 28.8 && y <= 14 && !isArchCol) continue;
                        c.setB(x, y + YO, z, y <= 12 ? DEEPSLATE_BRICKS : titanPickTex(x, y + z, wallPal));
                    }
                    c.setB(x, 16 + YO, z, d < 26.2 ? RED_SANDSTONE : titanPickTex(x, z, outerPal));
                    if (d < 26.1 && Math.abs(x) > 5 && Math.abs(z) > 4 && isArchCol) {
                        c.setB(x, 17 + YO, z, CUT_SANDSTONE);
                    }
                }
                if (d >= 29.8) {
                    for (int y = 11; y <= 25; y++) {
                        boolean isWindow = (d > 30.5 && y >= 19 && y <= 22 && !isArchCol);
                        if (isWindow) { c.setB(x, y + YO, z, IRON_BARS); continue; }
                        int b = (y == 17 || y == 24) ? RED_TERRACOTTA
                                : (isArchCol ? QUARTZ_PILLAR : titanPickTex(x, y * 3 + z, colPal));
                        c.setB(x, y + YO, z, b);
                    }
                }
            }
        }

        // 3) Enclosed Coffered Circular Dome Roof (Y=26..34) with Skylight Oculus!
        for (int y = 26; y <= 34; y++) {
            double u = (y - 25) / 9.5;
            double rHere = 32.5 * Math.cos(u * Math.PI * 0.44);
            double rPrev = 32.5 * Math.cos(Math.max(0.0, u - 0.11) * Math.PI * 0.44);
            double rMin = Math.max(9.5, rHere - 1.0), rMax = Math.max(rHere + 0.8, rPrev);
            int lim = (int) Math.ceil(rMax + 1);
            for (int x = -lim; x <= lim; x++) {
                for (int z = -lim; z <= lim; z++) {
                    double d = Math.hypot(x, z);
                    if (y == 34) {
                        if (d <= 12.5) {
                            boolean onSpoke = (Math.abs(x) <= 1 || Math.abs(z) <= 1 || Math.abs(Math.abs(x) - Math.abs(z)) <= 1);
                            c.setB(x, y + YO, z, d > 10.8 ? GOLD_BLOCK : (onSpoke ? SMOOTH_SANDSTONE : GLASS_LIGHT_BLUE));
                        }
                        continue;
                    }
                    if (d < rMin || d > rMax) continue;
                    double ang = Math.atan2(z, x);
                    boolean isRib = Math.abs(Math.sin(ang * 8)) < 0.12;
                    c.setB(x, y + YO, z, isRib ? (y % 3 == 0 ? OCHRE_FROGLIGHT : RED_SANDSTONE) : titanPickTex(x, z + y, domePal));
                }
            }
        }

        // 4) Underground Catacomb Tunnel Labyrinth (Y=4..7 -> Y=12..15)
        titanCarveTunnelNetwork(c, new int[][]{
                {-16, -12, -16, 12, 4, 1, MOSSY_STONE_BRICKS, DEEPSLATE_BRICKS, CHISELED_STONE_BRICKS, LANTERN},
                { 16, -12,  16, 12, 4, 1, MOSSY_STONE_BRICKS, DEEPSLATE_BRICKS, CHISELED_STONE_BRICKS, LANTERN},
                {-16,  12,  16, 12, 4, 1, MOSSY_STONE_BRICKS, DEEPSLATE_BRICKS, CHISELED_STONE_BRICKS, LANTERN},
                {-16, -12,  16,-12, 4, 1, MOSSY_STONE_BRICKS, DEEPSLATE_BRICKS, CHISELED_STONE_BRICKS, LANTERN},
                {  0, -12,   0, 12, 4, 1, STONE_BRICKS,       DEEPSLATE_BRICKS, RED_SANDSTONE,         SOUL_LANTERN}
        });
        c.fillBox(-3, 5 + YO, -3, 3, 7 + YO, 3, AIR);
        c.fillBox(-3, 4 + YO, -3, 3, 4 + YO, 3, POLISHED_DEEPSLATE);
        c.setB(0, 4 + YO, 0, SEA_LANTERN);
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                c.setB(ox, 8 + YO, oz, AIR);
                c.setB(ox, 9 + YO, oz, AIR);
                c.setB(ox, 10 + YO, oz, GLASS_AMBER);
            }
        }

        // 5) North: Giant Titan Imperial Boss Gate & Elevated Throne (Y=13)
        for (int x = -7; x <= 7; x++) {
            for (int z = -27; z <= -18; z++) {
                if (Math.hypot(x, z) > 29.8) continue;
                for (int y = 10; y <= 13; y++) {
                    boolean isRim = (Math.abs(x) == 7 || z == -18);
                    boolean isSigil = (Math.hypot(x, z + 22) <= 3.5 && y == 13);
                    int b = isSigil ? ((Math.abs(x) + Math.abs(z)) % 2 == 0 ? REDSTONE_BLOCK : GOLD_BLOCK)
                            : (isRim ? RED_SANDSTONE : titanPickTex(x, z, thronePal));
                    c.setB(x, y + YO, z, b);
                }
                for (int h = 1; h <= 9; h++) c.setB(x, 13 + h + YO, z, AIR);
            }
        }
        for (int sx : new int[]{-8, 8}) {
            c.fillBox(sx, 11 + YO, -19, sx, 22 + YO, -17, RED_SANDSTONE);
            c.setB(sx, 23 + YO, -18, SHROOMLIGHT);
            for (int by = 16; by <= 21; by++) c.setB(sx, by + YO, -16, by % 2 == 0 ? RED_TERRACOTTA : GOLD_BLOCK);
        }
        for (int x = -7; x <= 7; x++) {
            c.setB(x, 22 + YO, -18, DEEPSLATE_BRICKS);
            if (Math.abs(x) % 2 == 0) c.setB(x, 21 + YO, -18, IRON_BARS);
        }

        // 6) South: 7-Hunter Gladiator Staging Gallery (Y=10)
        int[][] hunters = {{-9, 10, 19}, {-7, 10, 21}, {-3, 10, 23}, {0, 10, 24}, {3, 10, 23}, {7, 10, 21}, {9, 10, 19}};
        for (int[] hp : hunters) {
            c.setB(hp[0], hp[1] + YO, hp[2], SEA_LANTERN);
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                c.setB(hp[0] + o[0], hp[1] + YO, hp[2] + o[1], PRISMARINE_BRICKS);
            }
        }
        for (int sx : new int[]{-11, 11}) {
            c.fillBox(sx, 11 + YO, 21, sx, 14 + YO, 21, QUARTZ_PILLAR);
            c.setB(sx, 15 + YO, 21, GOLD_BLOCK);
            c.setB(sx, 16 + YO, 21, OCHRE_FROGLIGHT);
        }
        for (int sx : new int[]{-5, 5}) {
            c.fillBox(sx - 1, 11 + YO, 18, sx + 1, 12 + YO, 18, CUT_SANDSTONE);
            c.setB(sx, 13 + YO, 18, RED_SANDSTONE, SH_SLAB_BOT);
        }

        // 7) Arena Props: Cover Pillars, Toppled Marble Column, Wrecked War-Chariot
        for (int[] p : new int[][]{{-9, -6}, {9, -6}, {-9, 7}, {9, 7}}) {
            int px = p[0], pz = p[1];
            c.fillBox(px, 11 + YO, pz, px, 17 + YO, pz, QUARTZ_PILLAR);
            c.setB(px, 11 + YO, pz + (pz > 0 ? 1 : -1), CUT_SANDSTONE);
            c.setB(px + (px > 0 ? 1 : -1), 11 + YO, pz, CUT_SANDSTONE);
            c.setB(px, 18 + YO, pz, GOLD_BLOCK);
            c.setB(px, 19 + YO, pz, SHROOMLIGHT);
        }
        for (int i = 0; i < 6; i++) {
            c.setB(-12 + i, 11 + YO, (int) Math.floor(i * 0.5), QUARTZ_PILLAR);
            c.setB(-12 + i, 12 + YO, (int) Math.floor(i * 0.5), i % 2 == 0 ? QUARTZ_BRICKS : SANDSTONE, SH_SLAB_BOT);
        }
        c.fillBox(10, 11 + YO, -1, 13, 11 + YO, 2, SPRUCE_PLANKS);
        c.setB(10, 11 + YO, -1, DARK_OAK_PLANKS); c.setB(13, 11 + YO, -1, DARK_OAK_PLANKS);
        c.setB(10, 11 + YO,  2, DARK_OAK_PLANKS); c.setB(13, 11 + YO,  2, DARK_OAK_PLANKS);
        c.setB(11, 12 + YO, 0, GOLD_BLOCK); c.setB(12, 12 + YO, 1, HAY_BLOCK); c.setB(12, 12 + YO, 0, CRATE);

        // 8) All Zero-Bug Staircases (built LAST!)
        titanStairFlight(c, 0, -14, 0, -1, 10, 13, 3, CUT_SANDSTONE, RED_SANDSTONE, 7);
        titanStairFlight(c, -16,  12, 0,  1, 4, 10, 1, STONE_BRICKS, DEEPSLATE_BRICKS, 4);
        titanStairFlight(c,  16,  12, 0,  1, 4, 10, 1, STONE_BRICKS, DEEPSLATE_BRICKS, 4);
        titanStairFlight(c, -16, -12, 0, -1, 4, 10, 1, STONE_BRICKS, DEEPSLATE_BRICKS, 4);
        titanStairFlight(c,  16, -12, 0, -1, 4, 10, 1, STONE_BRICKS, DEEPSLATE_BRICKS, 4);
        titanStairFlight(c, -19, 0, -1, 0, 10, 16, 1, CUT_SANDSTONE, SANDSTONE, 4);
        titanStairFlight(c,  19, 0,  1, 0, 10, 16, 1, CUT_SANDSTONE, SANDSTONE, 4);

        titanRegisterSpawns(c, new int[]{0, 13, -22}, hunters);
    }

    // -------------------------------------------------------------------------
    // TITAN MAP 2: BLACKHEART CAVERN (Organic Enclosed Stalactite Volcanic Cave + Mine Tunnels!)
    // -------------------------------------------------------------------------
    private static void buildBlackheartCavern(Canvas c) {
        final int R = 33;
        final int YO = TITAN_Y_OFF;
        int[] floorPal = {BLACKSTONE, BASALT, DEEPSLATE, COBBLED_DEEPSLATE, TUFF};
        int[] wallPal = {BLACKSTONE, DEEPSLATE, BASALT, DRIPSTONE_BLOCK, OBSIDIAN};
        int[] ceilPal = {DRIPSTONE_BLOCK, BLACKSTONE, DEEPSLATE, BASALT};
        int[] bridgePal = {POLISHED_BLACKSTONE_BRICKS, DEEPSLATE_TILES, BLACKSTONE};
        int[] ledgePal = {POLISHED_BLACKSTONE_BRICKS, DEEPSLATE_TILES, BASALT};
        int[] thronePal = {OBSIDIAN, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE};

        // 1) Organic Asymmetric Noise-Sculpted Volcanic Cavern Shell
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double ang = Math.atan2(z, x);
                double warp = Math.sin(ang * 3 + 0.6) * 2.8 + Math.cos(ang * 5 - 0.4) * 1.6;
                double maxR = 29.5 + warp;
                double d = Math.hypot(x, z);
                if (d > maxR + 3.2) continue;

                double n1 = Math.sin(x * 0.14 + z * 0.09) * 1.8 + Math.cos(x * 0.11 - z * 0.15) * 1.4;
                for (int y = 2; y <= 9; y++) c.setB(x, y + YO, z, y <= 4 ? OBSIDIAN : DEEPSLATE);

                double chasmZ = Math.sin(x * 0.13) * 3.2;
                boolean inChasm = (d < 23 && Math.abs(z - chasmZ) < 2.6 && Math.abs(x) > 4 && Math.abs(Math.abs(x) - 16) > 2);
                if (inChasm) {
                    c.setB(x, 8 + YO, z, MAGMA);
                    c.setB(x, 9 + YO, z, GLASS_AMBER);
                    c.setB(x, 10 + YO, z, AIR);
                } else {
                    c.setB(x, 10 + YO, z, titanPickTex(x, z, floorPal));
                }

                if (d >= maxR - 2.0) {
                    int wallTop = (int) Math.round(24 + Math.max(0.0, (maxR + 3 - d) * 1.2) + n1);
                    for (int y = 11; y <= Math.min(30, wallTop); y++) {
                        boolean isOre = (y >= 13 && y <= 19 && titanHash2(x * 3 + y, z * 5) > 0.94);
                        int b = isOre ? (titanHash2(x, y) > 0.5 ? GILDED_BLACKSTONE : AMETHYST_BLOCK)
                                : titanPickTex(x, y * 5 + z, wallPal);
                        c.setB(x, y + YO, z, b);
                    }
                } else {
                    double domeU = Math.min(1.0, d / maxR);
                    int ceilY = (int) Math.round(29 - domeU * domeU * 7 + n1 * 0.7);
                    for (int y = ceilY; y <= ceilY + 2; y++) {
                        c.setB(x, y + YO, z, y == ceilY ? titanPickTex(x, z, ceilPal) : DEEPSLATE);
                    }
                    double stHash = titanHash2(x * 1.7, z * 1.7);
                    if (stHash > 0.945 && ceilY >= 24 && Math.abs(x) > 4) {
                        int drop = Math.min(3, ceilY - 21);
                        for (int s = 1; s <= drop; s++) {
                            c.setB(x, ceilY - s + YO, z, (s == drop && stHash > 0.975) ? SHROOMLIGHT : DRIPSTONE_BLOCK);
                        }
                    }
                }
            }
        }

        // 2) Central 7-Wide Reinforced Boss Bridge Over Magma Chasm
        for (int x = -4; x <= 4; x++) {
            for (int z = -7; z <= 7; z++) {
                boolean edge = Math.abs(x) == 4;
                c.setB(x, 10 + YO, z, edge ? GILDED_BLACKSTONE : titanPickTex(x, z, bridgePal));
                if (edge && Math.abs(z) % 3 == 0) {
                    c.setB(x, 11 + YO, z, OBSIDIAN);
                    c.setB(x, 12 + YO, z, SHROOMLIGHT);
                }
            }
        }

        // 3) Subterranean Dwarven Mine-Shaft Tunnel Network (Y=4..7 -> Y=12..15)
        titanCarveTunnelNetwork(c, new int[][]{
                {-16, -12, -16, 12, 4, 1, POLISHED_DEEPSLATE, BLACKSTONE, DARK_OAK_PLANKS,   LANTERN},
                { 16, -12,  16, 12, 4, 1, POLISHED_DEEPSLATE, BLACKSTONE, DARK_OAK_PLANKS,   LANTERN},
                {-16,  11,  16, 11, 4, 1, POLISHED_DEEPSLATE, BLACKSTONE, DARK_OAK_PLANKS,   SOUL_LANTERN},
                {-16, -11,  16,-11, 4, 1, POLISHED_DEEPSLATE, BLACKSTONE, DARK_OAK_PLANKS,   SOUL_LANTERN},
                {  0, -11,   0, 11, 4, 1, GILDED_BLACKSTONE,  OBSIDIAN,   RED_NETHER_BRICKS, SHROOMLIGHT}
        });

        // 4) Elevated Dwarven Forge Ledges (Y=15) + Suspended Sky-Bridge (Z=5..7, Y=15)
        for (int sx : new int[]{-1, 1}) {
            for (int z = -9; z <= 9; z++) {
                for (int dx = 18; dx <= 24; dx++) {
                    int x = sx * dx;
                    if (Math.hypot(x, z) > 26.5) continue;
                    c.setB(x, 14 + YO, z, RED_NETHER_BRICKS);
                    c.setB(x, 15 + YO, z, dx == 18 ? GILDED_BLACKSTONE : titanPickTex(x, z, ledgePal));
                }
                if (Math.abs(z) % 6 == 0) {
                    c.fillBox(sx * 18, 11 + YO, z, sx * 18, 14 + YO, z, OBSIDIAN);
                    c.setB(sx * 18, 13 + YO, z + (z < 6 ? 1 : -1), LANTERN);
                }
                if (z == 0) {
                    c.fillBox(sx * 23, 16 + YO, -2, sx * 24, 18 + YO, 2, DEEPSLATE_BRICKS);
                    c.setB(sx * 23, 16 + YO, 0, MAGMA);
                    c.setB(sx * 23, 17 + YO, 0, IRON_BARS);
                }
            }
        }
        for (int x = -17; x <= 17; x++) {
            for (int z = 5; z <= 7; z++) {
                boolean edge = (z == 5 || z == 7);
                c.setB(x, 15 + YO, z, edge ? GILDED_BLACKSTONE : DARK_OAK_PLANKS);
                if (edge && Math.abs(x) % 4 == 0) {
                    c.setB(x, 16 + YO, z, IRON_BARS);
                    for (int y = 17; y <= 25; y++) if (c.getB(x, y + YO, z) == AIR) c.setB(x, y + YO, z, IRON_BARS);
                }
            }
        }

        // 5) North: Giant Titan Volcanic Anvil Throne (Y=13) + Crying-Obsidian Horn Arches
        for (int x = -7; x <= 7; x++) {
            for (int z = -26; z <= -18; z++) {
                for (int y = 10; y <= 13; y++) {
                    boolean isRim = (Math.abs(x) == 7 || z == -18);
                    boolean isCore = (Math.hypot(x, z + 22) <= 3.6 && y == 13);
                    int b = isCore ? ((Math.abs(x) + Math.abs(z)) % 2 == 0 ? GOLD_BLOCK : MAGMA)
                            : (isRim ? GILDED_BLACKSTONE : titanPickTex(x, z, thronePal));
                    c.setB(x, y + YO, z, b);
                }
                for (int h = 1; h <= 9; h++) c.setB(x, 13 + h + YO, z, AIR);
            }
        }
        for (int sx : new int[]{-9, 9}) {
            for (int s = 0; s <= 11; s++) {
                int hx = (int) Math.round(sx - (sx > 0 ? 1 : -1) * Math.max(0, s - 6) * 0.6);
                c.fillBox(hx - 1, 11 + s + YO, -23, hx + 1, 11 + s + YO, -21, s % 3 == 0 ? CRYING_OBSIDIAN : OBSIDIAN);
            }
        }

        // 6) South: 7-Hunter Dwarven Outpost Camp (Y=10) + Amethyst Crystal Spires
        int[][] hunters = {{-9, 10, 19}, {-7, 10, 21}, {-3, 10, 23}, {0, 10, 24}, {3, 10, 23}, {7, 10, 21}, {9, 10, 19}};
        for (int[] hp : hunters) {
            c.setB(hp[0], hp[1] + YO, hp[2], SOUL_LANTERN);
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                c.setB(hp[0] + o[0], hp[1] + YO, hp[2] + o[1], DIAMOND_BLOCK);
            }
        }
        for (int sx : new int[]{-6, 6}) {
            c.fillBox(sx - 1, 11 + YO, 18, sx + 1, 12 + YO, 18, POLISHED_BLACKSTONE_BRICKS);
            c.setB(sx, 11 + YO, 19, CRATE);
            c.setB(sx, 13 + YO, 18, GILDED_BLACKSTONE, SH_SLAB_BOT);
        }
        for (int[] cr : new int[][]{{-10, -6}, {10, -6}, {-10, 12}, {10, 12}}) {
            int cx = cr[0], cz = cr[1];
            c.fillBox(cx, 11 + YO, cz, cx, 16 + YO, cz, AMETHYST_BLOCK);
            c.setB(cx + 1, 11 + YO, cz, OBSIDIAN); c.setB(cx + 1, 12 + YO, cz, AMETHYST_BLOCK);
            c.setB(cx - 1, 11 + YO, cz, CRYING_OBSIDIAN); c.setB(cx, 17 + YO, cz, SOUL_LANTERN);
        }

        // 7) All Zero-Bug Staircases (built LAST!)
        titanStairFlight(c, 0, -14, 0, -1, 10, 13, 3, POLISHED_BLACKSTONE_BRICKS, GILDED_BLACKSTONE, 7);
        titanStairFlight(c, -16,  12, 0,  1, 4, 10, 1, DEEPSLATE_BRICKS, BLACKSTONE, 4);
        titanStairFlight(c,  16,  12, 0,  1, 4, 10, 1, DEEPSLATE_BRICKS, BLACKSTONE, 4);
        titanStairFlight(c, -16, -12, 0, -1, 4, 10, 1, DEEPSLATE_BRICKS, BLACKSTONE, 4);
        titanStairFlight(c,  16, -12, 0, -1, 4, 10, 1, DEEPSLATE_BRICKS, BLACKSTONE, 4);
        titanStairFlight(c, -20,  15, 0, -1, 10, 15, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, 4);
        titanStairFlight(c,  20,  15, 0, -1, 10, 15, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, 4);
        titanStairFlight(c, -20, -15, 0,  1, 10, 15, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, 4);
        titanStairFlight(c,  20, -15, 0,  1, 10, 15, 1, POLISHED_BLACKSTONE_BRICKS, OBSIDIAN, 4);

        titanRegisterSpawns(c, new int[]{0, 13, -22}, hunters);
    }

    // -------------------------------------------------------------------------
    // TITAN MAP 3: AETHERIA CITADEL (5-Island Floating Sky-Archipelago + Under-Island Crypt!)
    // -------------------------------------------------------------------------
    private static void makeAetheriaIsland(Canvas c, int cx, int cz, double rx, double rz, int topYRaw, int depth, int[] topPal, int rimB) {
        final int YO = TITAN_Y_OFF;
        int[] rockPal = {STONE, DIORITE, ANDESITE};
        int limX = (int) Math.ceil(rx + 2), limZ = (int) Math.ceil(rz + 2);
        for (int dx = -limX; dx <= limX; dx++) {
            for (int dz = -limZ; dz <= limZ; dz++) {
                double ang = Math.atan2(dz, dx);
                double wobble = 1.0 + Math.sin(ang * 3 + cx) * 0.08 + Math.cos(ang * 5 - cz) * 0.05;
                double nd = Math.hypot(dx / (rx * wobble), dz / (rz * wobble));
                if (nd > 1.0) continue;
                int x = cx + dx, z = cz + dz;
                int crag = (int) Math.round(depth * Math.pow(1.0 - nd, 0.78) + Math.sin(x * 0.45) * Math.cos(z * 0.45) * 1.6);
                int botY = Math.max(1, topYRaw - Math.max(2, crag));
                for (int y = botY; y < topYRaw; y++) {
                    int b = (y == topYRaw - 1) ? CALCITE : (y < botY + 2 ? DEEPSLATE : titanPickTex(x, y + z, rockPal));
                    c.setB(x, y + YO, z, b);
                }
                boolean isRim = nd > 0.87;
                c.setB(x, topYRaw + YO, z, isRim ? rimB : titanPickTex(x, z, topPal));
            }
        }
    }

    private static void buildAetheriaCitadel(Canvas c) {
        final int YO = TITAN_Y_OFF;

        // 1) Five Sculpted Floating Sky-Islands
        makeAetheriaIsland(c, 0, 0, 13.5, 12.5, 10, 10, new int[]{QUARTZ_BRICKS, SMOOTH_QUARTZ, CALCITE, DIORITE}, OXIDIZED_COPPER);
        makeAetheriaIsland(c, 0, -23, 12.5, 10.5, 14, 12, new int[]{SMOOTH_QUARTZ, QUARTZ_BRICKS, CALCITE}, GOLD_BLOCK);
        makeAetheriaIsland(c, 0, 23, 12.0, 9.5, 10, 9, new int[]{STONE_BRICKS, QUARTZ_BRICKS, CALCITE, GRASS}, CUT_COPPER);
        makeAetheriaIsland(c, -23, 0, 8.5, 9.5, 13, 10, new int[]{SMOOTH_QUARTZ, GRASS, MOSS, CALCITE}, OXIDIZED_COPPER);
        makeAetheriaIsland(c,  23, 0, 8.5, 9.5, 13, 10, new int[]{SMOOTH_QUARTZ, GRASS, MOSS, CALCITE}, OXIDIZED_COPPER);

        // 2) Bridges Linking All 5 Islands
        c.fillBox(-4, 9 + YO, -14, 4, 9 + YO, -10, QUARTZ_BRICKS);
        c.fillBox(-4, 10 + YO, -14, 4, 10 + YO, -10, SMOOTH_QUARTZ);
        for (int z = 11; z <= 15; z++) {
            for (int x = -3; x <= 3; x++) {
                boolean edge = Math.abs(x) == 3;
                c.setB(x, 9 + YO, z, QUARTZ_BRICKS);
                c.setB(x, 10 + YO, z, edge ? GOLD_BLOCK : (x == 0 ? GLASS_LIGHT_BLUE : SMOOTH_QUARTZ));
                if (edge && z % 2 == 1) {
                    c.setB(x, 11 + YO, z, QUARTZ_PILLAR);
                    c.setB(x, 12 + YO, z, OCHRE_FROGLIGHT);
                }
            }
        }
        for (int sx : new int[]{-1, 1}) {
            for (int s = 0; s <= 18; s++) {
                double u = s / 18.0;
                int bx = (int) Math.round(sx * (10 + u * 12)), bz = (int) Math.round(19 - u * 7);
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oz = -1; oz <= 1; oz++) {
                        c.setB(bx + ox, 9 + YO, bz + oz, QUARTZ_BRICKS);
                        c.setB(bx + ox, 10 + YO, bz + oz, (ox == 0 && oz == 0) ? OAK_PLANKS : SPRUCE_PLANKS);
                    }
                }
            }
            for (int s = 0; s <= 16; s++) {
                double u = s / 16.0;
                int bx = (int) Math.round(sx * (10 + u * 12)), bz = (int) Math.round(-19 + u * 7);
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oz = -1; oz <= 1; oz++) {
                        c.setB(bx + ox, 12 + YO, bz + oz, PRISMARINE_BRICKS);
                        c.setB(bx + ox, 13 + YO, bz + oz, (ox == 0 && oz == 0) ? GOLD_BLOCK : SMOOTH_QUARTZ);
                    }
                }
            }
            for (int dx = 11; dx <= 16; dx++) {
                for (int z = -2; z <= 2; z++) {
                    c.setB(sx * dx, 9 + YO, z, PRISMARINE_BRICKS);
                    c.setB(sx * dx, 10 + YO, z, Math.abs(z) == 2 ? OXIDIZED_COPPER : SMOOTH_QUARTZ);
                }
            }
        }

        // 3) Under-Island Vaulted Crypt Tunnel (Y=5..8 -> Y=13..16) + Celestial Astrolabe Floor
        titanCarveTunnelNetwork(c, new int[][]{
                { 0, -8, 0, 8, 5, 1, PRISMARINE_BRICKS, QUARTZ_BRICKS, OXIDIZED_COPPER, SEA_LANTERN},
                {-8,  0, 8, 0, 5, 1, PRISMARINE_BRICKS, QUARTZ_BRICKS, OXIDIZED_COPPER, SEA_LANTERN}
        });
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                double d = Math.hypot(x, z);
                if (d > 4.4) continue;
                if (d <= 2.4) {
                    c.setB(x, 9 + YO, z, AIR);
                    c.setB(x, 10 + YO, z, d <= 1.1 ? GOLD_BLOCK : GLASS_LIGHT_BLUE);
                } else if (d > 3.2 && Math.abs(x) > 1 && Math.abs(z) > 1) {
                    c.setB(x, 9 + YO, z, PRISMARINE_BRICKS);
                    c.setB(x, 10 + YO, z, WATER);
                } else {
                    c.setB(x, 10 + YO, z, SMOOTH_QUARTZ);
                }
            }
        }

        // 4) North: Titan's Broken Gothic Sky-Cathedral & Rose-Window Wall (Y=14)
        for (int x = -4; x <= 4; x++) {
            for (int z = -27; z <= -19; z++) {
                if (Math.hypot(x, z + 23) <= 3.8) {
                    c.setB(x, 14 + YO, z, (Math.abs(x) + Math.abs(z)) % 2 == 0 ? GOLD_BLOCK : OCHRE_FROGLIGHT);
                }
                for (int h = 1; h <= 9; h++) c.setB(x, 14 + h + YO, z, AIR);
            }
        }
        for (int[] bp : new int[][]{{-8, -26}, {8, -26}, {-8, -19}, {8, -19}}) {
            int bx = bp[0], bz = bp[1];
            c.fillBox(bx, 15 + YO, bz, bx, 23 + YO, bz, QUARTZ_PILLAR);
            c.setB(bx, 24 + YO, bz, OXIDIZED_COPPER);
            c.setB(bx, 25 + YO, bz, SEA_LANTERN);
            int dirX = bx > 0 ? -1 : 1;
            for (int s = 1; s <= 4; s++) {
                c.setB(bx + dirX * s, 23 + (int) Math.floor(s * 0.7) + YO, bz, s % 2 == 0 ? GOLD_BLOCK : SMOOTH_QUARTZ);
            }
        }
        for (int x = -7; x <= 7; x++) {
            for (int y = 15; y <= 24; y++) {
                if (Math.hypot(x, y - 20) <= 3.2) { c.setB(x, y + YO, -31, GLASS_AMBER); continue; }
                if (y > 22 && Math.abs(x) < 3) continue;
                c.setB(x, y + YO, -31, (y % 3 == 0) ? OXIDIZED_COPPER : QUARTZ_BRICKS);
            }
        }

        // 5) East & West Twin Ruined Bell-Spire Towers + Sculpted Sky-Trees
        for (int sx : new int[]{-1, 1}) {
            int tx = sx * 24, tz = 0;
            for (int[] o : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
                c.fillBox(tx + o[0], 14 + YO, tz + o[1], tx + o[0], 20 + YO, tz + o[1], QUARTZ_PILLAR);
                c.setB(tx + o[0], 21 + YO, tz + o[1], OXIDIZED_COPPER);
            }
            for (int ox = -3; ox <= 3; ox++) {
                for (int oz = -3; oz <= 3; oz++) {
                    if (Math.abs(ox) == 3 || Math.abs(oz) == 3) c.setB(tx + ox, 21 + YO, tz + oz, CUT_COPPER);
                    else if (Math.abs(ox) <= 2 && Math.abs(oz) <= 2) c.setB(tx + ox, 22 + YO, tz + oz, OXIDIZED_COPPER);
                }
            }
            c.setB(tx, 23 + YO, tz, GOLD_BLOCK);
            c.setB(tx, 24 + YO, tz, SEA_LANTERN);
            titanBuildTree(c, sx * 21, 14, -6, 4, AZALEA_LEAVES);
            titanBuildTree(c, sx * 21, 14,  6, 4, OAK_LEAVES);
        }

        // 6) South: 7-Hunter Sky-Dock Harbor + Docked Timber Air-Skiff
        int[][] hunters = {{-4, 10, 20}, {-6, 10, 22}, {-3, 10, 24}, {0, 10, 25}, {3, 10, 24}, {6, 10, 22}, {4, 10, 20}};
        for (int[] hp : hunters) {
            c.setB(hp[0], hp[1] + YO, hp[2], SEA_LANTERN);
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                c.setB(hp[0] + o[0], hp[1] + YO, hp[2] + o[1], OXIDIZED_COPPER);
            }
        }
        c.fillBox(-2, 10 + YO, 27, 2, 10 + YO, 29, OAK_PLANKS);
        for (int x = -5; x <= 5; x++) {
            c.setB(x, 10 + YO, 30, SPRUCE_PLANKS);
            if (Math.abs(x) <= 3) c.setB(x, 11 + YO, 31, DARK_OAK_PLANKS);
            if (Math.abs(x) == 4) c.setB(x, 11 + YO, 30, CUT_COPPER);
        }
        c.fillBox(0, 11 + YO, 30, 0, 16 + YO, 30, STRIPPED_SPRUCE_WOOD);
        c.setB(0, 17 + YO, 30, GOLD_BLOCK);
        for (int x = -3; x <= 3; x++) {
            for (int y = 13; y <= 15; y++) c.setB(x, y + YO, 29, GLASS_LIGHT_BLUE);
        }
        c.setB(-8, 11 + YO, 21, CRATE); c.setB(-8, 12 + YO, 21, LANTERN);
        c.setB( 8, 11 + YO, 21, CRATE); c.setB( 8, 12 + YO, 21, LANTERN);
        titanBuildTree(c, -9, 11, 25, 4, AZALEA_LEAVES);
        titanBuildTree(c,  9, 11, 25, 4, AZALEA_LEAVES);

        for (int[] p : new int[][]{{-7, -5}, {7, -5}, {-7, 5}, {7, 5}}) {
            c.fillBox(p[0], 11 + YO, p[1], p[0], 15 + YO, p[1], QUARTZ_PILLAR);
            c.setB(p[0], 16 + YO, p[1], GOLD_BLOCK);
            c.setB(p[0], 17 + YO, p[1], OCHRE_FROGLIGHT);
        }

        // 7) All Zero-Bug Staircases (built LAST!)
        titanStairFlight(c, 0, -12, 0, -1, 10, 14, 3, SMOOTH_QUARTZ, QUARTZ_BRICKS, 7);
        titanStairFlight(c, -13, 0, -1, 0, 10, 13, 1, SMOOTH_QUARTZ, PRISMARINE_BRICKS, 4);
        titanStairFlight(c,  13, 0,  1, 0, 10, 13, 1, SMOOTH_QUARTZ, PRISMARINE_BRICKS, 4);
        titanStairFlight(c, -22, 12, 0, -1, 10, 13, 1, OAK_PLANKS, QUARTZ_BRICKS, 4);
        titanStairFlight(c,  22, 12, 0, -1, 10, 13, 1, OAK_PLANKS, QUARTZ_BRICKS, 4);
        titanStairFlight(c, -11, -19, 1, 0, 13, 14, 1, SMOOTH_QUARTZ, GOLD_BLOCK, 4);
        titanStairFlight(c,  11, -19,-1, 0, 13, 14, 1, SMOOTH_QUARTZ, GOLD_BLOCK, 4);
        titanStairFlight(c, -5, 0, -1, 0, 5, 10, 1, PRISMARINE_BRICKS, QUARTZ_BRICKS, 4);
        titanStairFlight(c,  5, 0,  1, 0, 5, 10, 1, PRISMARINE_BRICKS, QUARTZ_BRICKS, 4);

        titanRegisterSpawns(c, new int[]{0, 14, -23}, hunters);
    }

    // =========================================================================
    // MC 26.3 BLOCK + SHAPE RESOLVER (Full / Slabs / Stairs / Walls / Fences)
    // =========================================================================

    private static BlockState resolveState(int blk, int shp, boolean hangingLantern) {
        if (blk == AIR) return Blocks.AIR.defaultBlockState();
        if (shp == SH_SLAB_BOT || shp == SH_SLAB_TOP) {
            Block slab = resolveSlabBlock(blk);
            BlockState st = slab.defaultBlockState();
            if (st.hasProperty(SlabBlock.TYPE)) {
                st = st.setValue(SlabBlock.TYPE, shp == SH_SLAB_TOP ? SlabType.TOP : SlabType.BOTTOM);
            }
            return st;
        }
        if (shp >= SH_STAIR_N && shp <= SH_USTAIR_W) {
            Block stair = resolveStairBlock(blk);
            BlockState st = stair.defaultBlockState();
            if (st.hasProperty(StairBlock.FACING) && st.hasProperty(StairBlock.HALF)) {
                boolean top = shp >= SH_USTAIR_N;
                Direction dir = switch (shp) {
                    case SH_STAIR_N, SH_USTAIR_N -> Direction.NORTH;
                    case SH_STAIR_S, SH_USTAIR_S -> Direction.SOUTH;
                    case SH_STAIR_E, SH_USTAIR_E -> Direction.EAST;
                    default -> Direction.WEST;
                };
                st = st.setValue(StairBlock.FACING, dir).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
            }
            return st;
        }
        if (shp == SH_WALL) {
            return resolveWallBlock(blk).defaultBlockState();
        }
        if (shp == SH_FENCE) {
            return resolveFenceBlock(blk).defaultBlockState();
        }
        Block full = resolveFullBlock(blk);
        BlockState st = full.defaultBlockState();
        if (full instanceof LeavesBlock && st.hasProperty(LeavesBlock.PERSISTENT)) {
            st = st.setValue(LeavesBlock.PERSISTENT, true);
        }
        if (full instanceof LanternBlock && st.hasProperty(LanternBlock.HANGING)) {
            st = st.setValue(LanternBlock.HANGING, hangingLantern);
        }
        if (blk == COPPER_BULB && st.hasProperty(CopperBulbBlock.LIT)) {
            st = st.setValue(CopperBulbBlock.LIT, true);
        }
        return st;
    }

    private static Block resolveFullBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE -> Blocks.DEEPSLATE;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICKS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILES;
            case COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE;
            case POLISHED_DEEPSLATE -> Blocks.POLISHED_DEEPSLATE;
            case CRACKED_DEEPSLATE_BRICKS -> Blocks.CRACKED_DEEPSLATE_BRICKS;
            case STONE -> Blocks.STONE;
            case COBBLE -> Blocks.COBBLESTONE;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE;
            case ANDESITE -> Blocks.POLISHED_ANDESITE;
            case STONE_BRICKS -> Blocks.STONE_BRICKS;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICKS;
            case CRACKED_STONE_BRICKS -> Blocks.CRACKED_STONE_BRICKS;
            case TUFF -> Blocks.TUFF;
            case TUFF_BRICKS -> Blocks.TUFF_BRICKS;
            case CHISELED_TUFF_BRICKS -> Blocks.CHISELED_TUFF_BRICKS;
            case CALCITE -> Blocks.CALCITE;
            case DIORITE -> Blocks.DIORITE;
            case DIRT -> Blocks.DIRT;
            case GRASS -> Blocks.GRASS_BLOCK;
            case MOSS -> Blocks.MOSS_BLOCK;
            case GRAVEL -> Blocks.GRAVEL;
            case OAK_LEAVES -> Blocks.OAK_LEAVES;
            case SPRUCE_LEAVES -> Blocks.SPRUCE_LEAVES;
            case CHERRY_LEAVES, CHERRY_LEAVES_LIGHT -> Blocks.CHERRY_LEAVES;
            case LILY_PAD -> Blocks.LILY_PAD;
            case OAK_WOOD -> Blocks.OAK_WOOD;
            case SPRUCE_WOOD -> Blocks.SPRUCE_WOOD;
            case DARK_OAK_WOOD -> Blocks.DARK_OAK_WOOD;
            case CHERRY_WOOD -> Blocks.CHERRY_WOOD;
            case OAK_PLANKS -> Blocks.OAK_PLANKS;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_PLANKS;
            case DARK_OAK_PLANKS -> Blocks.DARK_OAK_PLANKS;
            case CRIMSON_LACQUER -> Blocks.CRIMSON_HYPHAE;
            case CRIMSON_TRIM -> Blocks.CRIMSON_PLANKS;
            case BOOKSHELF -> Blocks.BOOKSHELF;
            case CRATE -> Blocks.BARREL;
            case QUARTZ -> Blocks.QUARTZ_BLOCK;
            case SMOOTH_QUARTZ -> Blocks.SMOOTH_QUARTZ;
            case QUARTZ_PILLAR -> Blocks.QUARTZ_PILLAR;
            case QUARTZ_BRICKS -> Blocks.QUARTZ_BRICKS;
            case SMOOTH_STONE -> Blocks.SMOOTH_STONE;
            case SMOOTH_SANDSTONE -> Blocks.SMOOTH_SANDSTONE;
            case LODESTONE -> Blocks.LODESTONE;
            case LAPIS_BLOCK -> Blocks.LAPIS_BLOCK;
            case BEACON, RELIC_CORE -> Blocks.BEACON;
            case GOLD_BLOCK -> Blocks.GOLD_BLOCK;
            case RAW_GOLD_BLOCK -> Blocks.RAW_GOLD_BLOCK;
            case BRICKS -> Blocks.BRICKS;
            case PRISMARINE -> Blocks.PRISMARINE;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICKS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE;
            case BRAIN_CORAL_BLOCK -> Blocks.BRAIN_CORAL_BLOCK;
            case TUBE_CORAL_BLOCK -> Blocks.TUBE_CORAL_BLOCK;
            case HORN_CORAL_BLOCK -> Blocks.HORN_CORAL_BLOCK;
            case TERRACOTTA_WHITE -> Blocks.DYED_TERRACOTTA.white();
            case TERRACOTTA_CYAN -> Blocks.DYED_TERRACOTTA.cyan();
            case RED_TERRACOTTA -> Blocks.DYED_TERRACOTTA.red();
            case WATER -> Blocks.WATER;
            case BLACKSTONE -> Blocks.BLACKSTONE;
            case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE;
            case POLISHED_BLACKSTONE_BRICKS -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            case CRACKED_POLISHED_BLACKSTONE_BRICKS -> Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS;
            case GILDED_BLACKSTONE -> Blocks.GILDED_BLACKSTONE;
            case BASALT -> Blocks.POLISHED_BASALT;
            case OBSIDIAN -> Blocks.OBSIDIAN;
            case CRYING_OBSIDIAN -> Blocks.CRYING_OBSIDIAN;
            case SCULK -> Blocks.SCULK;
            case SCULK_CATALYST -> Blocks.SCULK_CATALYST;
            case EMERALD_BLOCK -> Blocks.EMERALD_BLOCK;
            case DIAMOND_BLOCK -> Blocks.DIAMOND_BLOCK;
            case REDSTONE_BLOCK -> Blocks.REDSTONE_BLOCK;
            case OBSERVER -> Blocks.OBSERVER;
            case BLAST_FURNACE -> Blocks.BLAST_FURNACE;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICKS;
            case MAGMA -> Blocks.MAGMA_BLOCK;
            case LAVA -> Blocks.LAVA;
            case IRON_BLOCK -> Blocks.IRON_BLOCK;
            case ANVIL -> Blocks.ANVIL;
            case COPPER_BLOCK -> Blocks.COPPER_BLOCK.waxed().unaffected();
            case CUT_COPPER -> Blocks.CUT_COPPER.waxed().unaffected();
            case EXPOSED_COPPER -> Blocks.COPPER_BLOCK.waxed().exposed();
            case WEATHERED_COPPER -> Blocks.COPPER_BLOCK.waxed().weathered();
            case OXIDIZED_COPPER -> Blocks.COPPER_BLOCK.waxed().oxidized();
            case OXIDIZED_CUT_COPPER -> Blocks.CUT_COPPER.waxed().oxidized();
            case COPPER_GRATE -> Blocks.COPPER_GRATE.waxed().unaffected();
            case COPPER_BULB -> Blocks.COPPER_BULB.waxed().unaffected();
            case AMETHYST_BLOCK -> Blocks.AMETHYST_BLOCK;
            case BUDDING_AMETHYST -> Blocks.BUDDING_AMETHYST;
            case AMETHYST_GLOW, PEARLESCENT_FROGLIGHT -> Blocks.PEARLESCENT_FROGLIGHT;
            case VERDANT_FROGLIGHT -> Blocks.VERDANT_FROGLIGHT;
            case OCHRE_FROGLIGHT -> Blocks.OCHRE_FROGLIGHT;
            case PURPUR_BLOCK -> Blocks.PURPUR_BLOCK;
            case PURPUR_PILLAR -> Blocks.PURPUR_PILLAR;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICKS;
            case END_STONE -> Blocks.END_STONE;
            case SNOW_BLOCK -> Blocks.SNOW_BLOCK;
            case PACKED_ICE -> Blocks.PACKED_ICE;
            case BLUE_ICE -> Blocks.BLUE_ICE;
            case BLACK_CONCRETE -> Blocks.CONCRETE.black();
            case GRAY_CONCRETE -> Blocks.CONCRETE.gray();
            case GRAY_CONCRETE_POWDER -> Blocks.CONCRETE_POWDER.gray();
            case LIGHT_GRAY_CONCRETE -> Blocks.CONCRETE.lightGray();
            case CYAN_CONCRETE -> Blocks.CONCRETE.cyan();
            case MAGENTA_CONCRETE -> Blocks.CONCRETE.magenta();
            case YELLOW_CONCRETE -> Blocks.CONCRETE.yellow();
            case RED_CONCRETE -> Blocks.CONCRETE.red();
            case LIGHT_BLUE_CONCRETE -> Blocks.CONCRETE.lightBlue();
            case WHITE_WOOL -> Blocks.WOOL.white();
            case BLACK_WOOL -> Blocks.WOOL.black();
            case SANDSTONE -> Blocks.SANDSTONE;
            case CUT_SANDSTONE -> Blocks.CUT_SANDSTONE;
            case CHISELED_SANDSTONE -> Blocks.CHISELED_SANDSTONE;
            case SAND -> Blocks.SAND;
            case RED_SAND -> Blocks.RED_SAND;
            case RED_SANDSTONE -> Blocks.RED_SANDSTONE;
            case CUT_RED_SANDSTONE -> Blocks.CUT_RED_SANDSTONE;
            case TERRACOTTA -> Blocks.TERRACOTTA;
            case ORANGE_TERRACOTTA -> Blocks.DYED_TERRACOTTA.orange();
            case BROWN_TERRACOTTA -> Blocks.DYED_TERRACOTTA.brown();
            case YELLOW_TERRACOTTA -> Blocks.DYED_TERRACOTTA.yellow();
            case BONE_BLOCK -> Blocks.BONE_BLOCK;
            case COARSE_DIRT -> Blocks.COARSE_DIRT;
            case PODZOL -> Blocks.PODZOL;
            case MYCELIUM -> Blocks.MYCELIUM;
            case CRIMSON_NYLIUM -> Blocks.CRIMSON_NYLIUM;
            case PACKED_MUD -> Blocks.PACKED_MUD;
            case MUD_BRICKS -> Blocks.MUD_BRICKS;
            case JUNGLE_WOOD -> Blocks.JUNGLE_WOOD;
            case JUNGLE_LEAVES -> Blocks.JUNGLE_LEAVES;
            case STRIPPED_OAK_WOOD -> Blocks.STRIPPED_OAK_WOOD;
            case WARPED_HYPHAE -> Blocks.WARPED_HYPHAE;
            case WARPED_WART_BLOCK -> Blocks.WARPED_WART_BLOCK;
            case MUSHROOM_STEM -> Blocks.MUSHROOM_STEM;
            case RED_MUSHROOM_BLOCK -> Blocks.RED_MUSHROOM_BLOCK;
            case BROWN_MUSHROOM_BLOCK -> Blocks.BROWN_MUSHROOM_BLOCK;
            case HAY_BLOCK -> Blocks.HAY_BLOCK;
            case CACTUS -> Blocks.CACTUS;
            case CACTUS_FLOWER -> Blocks.CACTUS_FLOWER;
            case LANTERN -> Blocks.LANTERN;
            case SOUL_LANTERN -> Blocks.SOUL_LANTERN;
            case GLOWSTONE -> Blocks.GLOWSTONE;
            case SHROOMLIGHT -> Blocks.SHROOMLIGHT;
            case SEA_LANTERN -> Blocks.SEA_LANTERN;
            case IRON_BARS -> Blocks.IRON_BARS;
            case CHAIN -> Blocks.IRON_CHAIN;
            case SLIME_BLOCK -> Blocks.SLIME_BLOCK;
            case GLASS_AMBER -> Blocks.STAINED_GLASS.orange();
            case GLASS_CYAN -> Blocks.STAINED_GLASS.cyan();
            case GLASS_LIGHT_BLUE -> Blocks.STAINED_GLASS.lightBlue();
            case GLASS_LIME -> Blocks.STAINED_GLASS.lime();
            case GLASS_GREEN -> Blocks.STAINED_GLASS.green();
            case GLASS_GRAY -> Blocks.STAINED_GLASS.gray();
            case GLASS_MAGENTA -> Blocks.STAINED_GLASS.magenta();
            case GLASS_PURPLE -> Blocks.STAINED_GLASS.purple();
            case GLASS_ROSE -> Blocks.STAINED_GLASS.pink();
            case GLASS_YELLOW -> Blocks.STAINED_GLASS.yellow();
            case GLASS_WHITE -> Blocks.STAINED_GLASS.white();
            case SPAWN_P1 -> Blocks.SEA_LANTERN;
            case SPAWN_P2 -> Blocks.SHROOMLIGHT;
            case WOOL_RED -> Blocks.WOOL.red();
            case WOOL_GOLD -> Blocks.WOOL.yellow();
            case HONEYCOMB_BLOCK -> Blocks.HONEYCOMB_BLOCK;
            case HONEY_BLOCK -> Blocks.HONEY_BLOCK;
            case BEE_NEST -> Blocks.BEE_NEST;
            case BIRCH_PLANKS -> Blocks.BIRCH_PLANKS;
            case RAW_IRON_BLOCK -> Blocks.RAW_IRON_BLOCK;
            case GREEN_TERRACOTTA -> Blocks.DYED_TERRACOTTA.green();
            case LIME_TERRACOTTA -> Blocks.DYED_TERRACOTTA.lime();
            case BAMBOO_PLANKS -> Blocks.BAMBOO_PLANKS;
            case BAMBOO_MOSAIC -> Blocks.BAMBOO_MOSAIC;
            case PINK_WOOL -> Blocks.WOOL.pink();
            case MAGENTA_WOOL -> Blocks.WOOL.magenta();
            case PINK_TERRACOTTA -> Blocks.DYED_TERRACOTTA.pink();
            case CHISELED_STONE_BRICKS -> Blocks.CHISELED_STONE_BRICKS;
            case DRIPSTONE_BLOCK -> Blocks.DRIPSTONE_BLOCK;
            case STRIPPED_SPRUCE_WOOD -> Blocks.STRIPPED_SPRUCE_WOOD;
            case AZALEA_LEAVES -> Blocks.FLOWERING_AZALEA_LEAVES;
            case GLASS_RED -> Blocks.STAINED_GLASS.red();
            case END_ROD -> Blocks.END_ROD;
            default -> Blocks.STONE_BRICKS;
        };
    }

    private static Block resolveSlabBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_SLAB;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_SLAB;
            case POLISHED_DEEPSLATE -> Blocks.POLISHED_DEEPSLATE_SLAB;
            case COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE_SLAB;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_SLAB;
            case POLISHED_BLACKSTONE_BRICKS, CRACKED_POLISHED_BLACKSTONE_BRICKS -> Blocks.POLISHED_BLACKSTONE_BRICK_SLAB;
            case BLACKSTONE -> Blocks.BLACKSTONE_SLAB;
            case TUFF -> Blocks.TUFF_SLAB;
            case TUFF_BRICKS, CHISELED_TUFF_BRICKS -> Blocks.TUFF_BRICK_SLAB;
            case PRISMARINE -> Blocks.PRISMARINE_SLAB;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_SLAB;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_SLAB;
            case QUARTZ, SMOOTH_QUARTZ, QUARTZ_BRICKS, CALCITE, SNOW_BLOCK, BONE_BLOCK -> Blocks.SMOOTH_QUARTZ_SLAB;
            case SMOOTH_STONE -> Blocks.SMOOTH_STONE_SLAB;
            case SMOOTH_SANDSTONE, SANDSTONE, CHISELED_SANDSTONE -> Blocks.SMOOTH_SANDSTONE_SLAB;
            case CUT_SANDSTONE, GOLD_BLOCK -> Blocks.CUT_SANDSTONE_SLAB;
            case RED_SANDSTONE, CUT_RED_SANDSTONE, ORANGE_TERRACOTTA -> Blocks.RED_SANDSTONE_SLAB;
            case MUD_BRICKS -> Blocks.MUD_BRICK_SLAB;
            case COBBLE -> Blocks.COBBLESTONE_SLAB;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE_SLAB;
            case CUT_COPPER, COPPER_BLOCK -> Blocks.CUT_COPPER_SLAB.waxed().unaffected();
            case OXIDIZED_CUT_COPPER, OXIDIZED_COPPER -> Blocks.CUT_COPPER_SLAB.waxed().oxidized();
            case LIGHT_BLUE_CONCRETE -> Blocks.CONCRETE_SLAB.lightBlue();
            case RED_CONCRETE -> Blocks.CONCRETE_SLAB.red();
            case PURPUR_BLOCK, PURPUR_PILLAR -> Blocks.PURPUR_SLAB;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICK_SLAB;
            case RED_NETHER_BRICKS, RED_MUSHROOM_BLOCK -> Blocks.RED_NETHER_BRICK_SLAB;
            case DARK_OAK_PLANKS, DARK_OAK_WOOD, BROWN_MUSHROOM_BLOCK -> Blocks.DARK_OAK_SLAB;
            case SPRUCE_PLANKS, SPRUCE_WOOD -> Blocks.SPRUCE_SLAB;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_SLAB;
            case BIRCH_PLANKS -> Blocks.BIRCH_SLAB;
            case BAMBOO_PLANKS, HAY_BLOCK -> Blocks.BAMBOO_SLAB;
            case BAMBOO_MOSAIC -> Blocks.BAMBOO_MOSAIC_SLAB;
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_SLAB;
            case WARPED_HYPHAE, WARPED_WART_BLOCK -> Blocks.WARPED_SLAB;
            case VERDANT_FROGLIGHT -> Blocks.POLISHED_BLACKSTONE_BRICK_SLAB;
            default -> Blocks.STONE_BRICK_SLAB;
        };
    }

    private static Block resolveStairBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_STAIRS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_STAIRS;
            case POLISHED_DEEPSLATE -> Blocks.POLISHED_DEEPSLATE_STAIRS;
            case COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE_STAIRS;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_STAIRS;
            case POLISHED_BLACKSTONE_BRICKS, CRACKED_POLISHED_BLACKSTONE_BRICKS -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS;
            case BLACKSTONE -> Blocks.BLACKSTONE_STAIRS;
            case TUFF_BRICKS -> Blocks.TUFF_BRICK_STAIRS;
            case COBBLE -> Blocks.COBBLESTONE_STAIRS;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE_STAIRS;
            case PRISMARINE -> Blocks.PRISMARINE_STAIRS;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_STAIRS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_STAIRS;
            case QUARTZ, SMOOTH_QUARTZ, QUARTZ_BRICKS, QUARTZ_PILLAR, BONE_BLOCK -> Blocks.SMOOTH_QUARTZ_STAIRS;
            case SANDSTONE, CUT_SANDSTONE, SMOOTH_SANDSTONE, CHISELED_SANDSTONE -> Blocks.SANDSTONE_STAIRS;
            case MUD_BRICKS -> Blocks.MUD_BRICK_STAIRS;
            case CUT_COPPER, COPPER_BLOCK -> Blocks.CUT_COPPER_STAIRS.waxed().unaffected();
            case PURPUR_BLOCK, PURPUR_PILLAR -> Blocks.PURPUR_STAIRS;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICK_STAIRS;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_STAIRS;
            case DARK_OAK_PLANKS, DARK_OAK_WOOD -> Blocks.DARK_OAK_STAIRS;
            case SPRUCE_PLANKS, SPRUCE_WOOD -> Blocks.SPRUCE_STAIRS;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_STAIRS;
            case BIRCH_PLANKS -> Blocks.BIRCH_STAIRS;
            case BAMBOO_PLANKS -> Blocks.BAMBOO_STAIRS;
            case BAMBOO_MOSAIC -> Blocks.BAMBOO_MOSAIC_STAIRS;
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_STAIRS;
            default -> Blocks.STONE_BRICK_STAIRS;
        };
    }

    private static Block resolveWallBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_WALL;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_WALL;
            case POLISHED_DEEPSLATE -> Blocks.POLISHED_DEEPSLATE_WALL;
            case COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE_WALL;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_WALL;
            case POLISHED_BLACKSTONE_BRICKS, CRACKED_POLISHED_BLACKSTONE_BRICKS -> Blocks.POLISHED_BLACKSTONE_BRICK_WALL;
            case BLACKSTONE -> Blocks.BLACKSTONE_WALL;
            case TUFF_BRICKS, CHISELED_TUFF_BRICKS -> Blocks.TUFF_BRICK_WALL;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICK_WALL;
            case MUD_BRICKS -> Blocks.MUD_BRICK_WALL;
            case SANDSTONE, CUT_SANDSTONE, SMOOTH_SANDSTONE, CHISELED_SANDSTONE, GOLD_BLOCK -> Blocks.SANDSTONE_WALL;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_WALL;
            case PRISMARINE, PRISMARINE_BRICKS, DARK_PRISMARINE, OXIDIZED_CUT_COPPER, OXIDIZED_COPPER -> Blocks.PRISMARINE_WALL;
            case END_STONE_BRICKS, PURPUR_BLOCK -> Blocks.END_STONE_BRICK_WALL;
            case TERRACOTTA_WHITE, QUARTZ_PILLAR, QUARTZ_BRICKS -> Blocks.DIORITE_WALL;
            default -> Blocks.STONE_BRICK_WALL;
        };
    }

    private static Block resolveFenceBlock(int blk) {
        return switch (blk) {
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_FENCE;
            case SPRUCE_WOOD, SPRUCE_PLANKS -> Blocks.SPRUCE_FENCE;
            case DARK_OAK_WOOD, DARK_OAK_PLANKS -> Blocks.DARK_OAK_FENCE;
            case BIRCH_PLANKS -> Blocks.BIRCH_FENCE;
            case BAMBOO_PLANKS, BAMBOO_MOSAIC -> Blocks.BAMBOO_FENCE;
            case QUARTZ, QUARTZ_BRICKS, PRISMARINE_BRICKS -> Blocks.PRISMARINE_WALL;
            case PURPUR_PILLAR, PURPUR_BLOCK -> Blocks.END_STONE_BRICK_WALL;
            case COPPER_BLOCK, CUT_COPPER -> Blocks.COPPER_BARS.waxed().unaffected();
            default -> Blocks.OAK_FENCE;
        };
    }

    private static double hash2(int x, int z, int s) {
        int h = (x * 374761393) ^ (z * 668265263) ^ (s * 1442695041);
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFFFFL) / 4294967296.0;
    }

    private static double hash3(int x, int y, int z, int s) {
        int h = (x * 374761393) ^ (y * 668265263) ^ (z * 2147483647) ^ (s * 1442695041);
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFFFFL) / 4294967296.0;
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
