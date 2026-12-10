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
 * Faithful native Java MC 26.3 builder for all <b>6 custom ROUNDS 1v1 Arenas</b> from
 * {@code finlandia_roguelike_1v1_maps.html}:
 * <ol>
 *   <li><b>Sakura Torii Courtyard</b> — Clean open Japanese Zen courtyard, Koi Pond, Grand Torii Gate, Sub-Pond Culvert</li>
 *   <li><b>Obsidian Vaulted Cathedral</b> — 100% enclosed Gothic cathedral with stained-glass rose windows, balconies &amp; Under-Nave Crypt</li>
 *   <li><b>Sky-Archipelago Bridges</b> — 5 floating marble/timber islands linked by 6 arched bridges over the open void</li>
 *   <li><b>Amethyst Crystal Cavern</b> — 100% enclosed 3-layer Obsidian/Calcite/Amethyst geode dome with diagonal crystal spikes</li>
 *   <li><b>Infernal Foundry Spire</b> — 3-tier vertical volcanic foundry with Lava Crucible, Sky Catwalk Ring &amp; 4 Slime Updraft Pads</li>
 *   <li><b>Shattered Void Sanctum</b> — 5 fractured End/Purpur void islands, central Monolith Gate &amp; 4 Slime Void-Jump Pads</li>
 * </ol>
 */
public final class RoundsArenaBuilder {

    public static final int LOBBY_OFFSET_Y = 48; // World Y=128 (safely above all 6 maps' tallest roofs/spires!)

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

    // Exact block palette IDs matching finlandia_roguelike_1v1_maps.html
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

    public record BuiltArena(
            RoundsMap map,
            BlockPos origin,
            Vec3 spawnA,
            float yawA,
            Vec3 spawnB,
            float yawB,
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
     * In-memory voxel canvas matching the exact blueprint coordinates (X, Y=1..42, Z),
     * then flushed cleanly in a single pass with proper MC 26.3 states &amp; hanging lanterns!
     */
    private static final class Canvas {
        final BlockPos origin;
        final Map<Long, Integer> voxels = new HashMap<>(24_576);
        final List<ArenaLaunchPad> pads = new ArrayList<>();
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
            for (int i = 0; i <= steps; i++) {
                int cx = sx + dirX * i, cz = sz + dirZ * i, stepY = topY - i;
                for (int w = -1; w <= 1; w++) {
                    int bx = cx + rtX * w, bz = cz + rtZ * w;
                    for (int h = 1; h <= 4; h++) setB(bx, stepY + h, bz, AIR);
                    setB(bx, stepY - 1, bz, wallBlk);
                    setB(bx, stepY, bz, stairBlk, (i == 0 || i == steps) ? SH_FULL : stShape);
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
                    // Guarantee 3 blocks of clean headroom above every bridge tile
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
        }

        private static float faceYaw(int fx, int fz, int tx, int tz) {
            double dx = tx - fx;
            double dz = tz - fz;
            return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        }
    }

    private RoundsArenaBuilder() {}

    public static BuiltArena buildMap(ServerLevel level, RoundsMap map) {
        BlockPos origin = map.getOrigin();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        // Force-load chunks covering the full arena + spectator deck
        for (int cx = (ox - 24) >> 4; cx <= (ox + 24) >> 4; cx++) {
            for (int cz = (oz - 24) >> 4; cz <= (oz + 24) >> 4; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }

        // Clear any old blocks in this map's box
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = ox - 22; x <= ox + 22; x++) {
            for (int z = oz - 22; z <= oz + 22; z++) {
                for (int y = oy + 4; y <= oy + LOBBY_OFFSET_Y + 6; y++) {
                    if (!level.getBlockState(cursor.set(x, y, z)).isAir()) {
                        level.setBlock(cursor, air, GalleryVoxelKit.FAST_FLAGS);
                    }
                }
            }
        }

        Canvas c = new Canvas(origin);
        switch (map) {
            case SAKURA_TORII -> buildSakuraTorii(c);
            case GOTHIC_CATHEDRAL -> buildGothicCathedral(c);
            case SKY_BRIDGES -> buildSkyBridges(c);
            case AMETHYST_CAVERN -> buildAmethystCavern(c);
            case FOUNDRY_SPIRE -> buildFoundrySpire(c);
            case VOID_SANCTUM -> buildVoidSanctum(c);
        }

        // Flush canvas voxels to ServerLevel (pass 1: solid/non-lantern blocks, pass 2: lanterns/lily pads so support exists!)
        List<long[]> deferred = new ArrayList<>();
        int minX = ox - 20, maxX = ox + 20, minY = oy + 8, maxY = oy + 42, minZ = oz - 20, maxZ = oz + 20;

        for (var entry : c.voxels.entrySet()) {
            long packed = entry.getKey();
            int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
            int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
            int rz = (int) (packed & 0xFFFFL) - 256;
            int val = entry.getValue();
            int blk = val & 0xFF;
            int shp = (val >>> 8) & 0xFF;

            if (blk == LANTERN || blk == SOUL_LANTERN || blk == LILY_PAD) {
                deferred.add(new long[]{rx, ry, rz, blk, shp});
                continue;
            }
            BlockState state = resolveState(blk, shp, false);
            GalleryVoxelKit.setState(level, ox + rx, oy + ry, oz + rz, state);
        }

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
                lobbySpawn,
                List.copyOf(c.pads),
                minX, maxX, minY, maxY, minZ, maxZ,
                voidDeathY
        );
        clearArenaEntities(level, built);
        return built;
    }

    private static void buildGlassSpectatorDeck(ServerLevel level, int ox, int ly, int oz) {
        int lobHalfX = 6;
        int lobHalfZ = 4;
        BlockState rimBlock = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState glassFloor = Blocks.STAINED_GLASS.white().defaultBlockState();
        BlockState glassWall = Blocks.STAINED_GLASS_PANE.lightGray().defaultBlockState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState smoothSlab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();

        for (int x = ox - lobHalfX; x <= ox + lobHalfX; x++) {
            for (int z = oz - lobHalfZ; z <= oz + lobHalfZ; z++) {
                boolean rim = (x == ox - lobHalfX || x == ox + lobHalfX || z == oz - lobHalfZ || z == oz + lobHalfZ);
                boolean corner = (x == ox - lobHalfX || x == ox + lobHalfX) && (z == oz - lobHalfZ || z == oz + lobHalfZ);
                GalleryVoxelKit.setState(level, x, ly, z, rim ? rimBlock : glassFloor);
                if (rim) {
                    if (corner) {
                        GalleryVoxelKit.setState(level, x, ly + 1, z, stoneBricks);
                        GalleryVoxelKit.setState(level, x, ly + 2, z, seaLantern);
                        GalleryVoxelKit.setState(level, x, ly + 3, z, smoothSlab);
                    } else {
                        GalleryVoxelKit.setState(level, x, ly + 1, z, glassWall);
                        GalleryVoxelKit.setState(level, x, ly + 2, z, glassWall);
                    }
                }
            }
        }
    }

    // =========================================================================
    // MAP 1: SAKURA TORII COURTYARD (33×33 Clean Open + Koi Pond + Culvert)
    // =========================================================================
    private static void buildSakuraTorii(Canvas c) {
        int R = 16;
        var topMap = c.buildCompactSlab(R, R, (x, z) -> {
            double pondDist = Math.abs(x - Math.sin(z * 0.22) * 1.6);
            if (pondDist < 2.6 && Math.abs(z) < 13) return 18;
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

        // Glowing sea-lantern pebbles & lily pads in Koi Pond
        for (int[] pt : new int[][]{{0, -6}, {1, -9}, {-1, 6}, {0, 9}, {1, -4}, {-1, 4}}) {
            c.setB(pt[0], 17, pt[1], SEA_LANTERN);
            if (Math.abs(pt[1]) >= 6) c.setB(pt[0], 19, pt[1], LILY_PAD);
        }

        // Sub-Pond Stone Culvert Tunnels (Y=13..16)
        TunnelPal tunPal = new TunnelPal(STONE_BRICKS, MOSSY_COBBLE, DEEPSLATE_BRICKS, STONE_BRICKS, DARK_OAK_PLANKS, LANTERN);
        c.carveTunnel(-8, -9, 8, -9, 13, tunPal);
        c.carveTunnel(-8,  9, 8,  9, 13, tunPal);
        c.carveTunnelStair(-12, -9,  1, 0, c.getH(topMap, -12, -9), 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair( 12, -9, -1, 0, c.getH(topMap,  12, -9), 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair(-12,  9,  1, 0, c.getH(topMap, -12,  9), 13, STONE_BRICKS, DEEPSLATE_BRICKS);
        c.carveTunnelStair( 12,  9, -1, 0, c.getH(topMap,  12,  9), 13, STONE_BRICKS, DEEPSLATE_BRICKS);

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

        // 4 Lush Winding Sakura Trees (open borderless courtyard!)
        c.buildSakuraTree(-12, c.getH(topMap, -12, -11), -11,  1,  1, 5);
        c.buildSakuraTree( 12, c.getH(topMap,  12,  11),  11, -1, -1, 5);
        c.buildSakuraTree(-12, c.getH(topMap, -12,  11),  11,  1, -1, 4);
        c.buildSakuraTree( 12, c.getH(topMap,  12, -11), -11, -1,  1, 4);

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
                for (int y = 19; y <= 28; y++) c.setB(sx * 9, y, z, y == 23 ? GILDED_BLACKSTONE : POLISHED_BLACKSTONE);
                if (z < 12) {
                    c.setB(sx * 9, 22, z + 1, DEEPSLATE_BRICKS, SH_USTAIR_N);
                    c.setB(sx * 9, 22, z + 3, DEEPSLATE_BRICKS, SH_USTAIR_S);
                }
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
                int floorY = distXZ < 4.2 ? 18 : (distXZ < 9.5 ? 19 : (distXZ < 12.8 ? 20 : 21));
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
        // Central subterranean glowing crystal pool + center stepping stone (watertight floor at Y=17!)
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= 3.6) {
                    c.setB(dx, 17, dz, ((Math.abs(dx) + Math.abs(dz)) & 1) == 0 ? SEA_LANTERN : AMETHYST_GLOW);
                } else if (dist <= 4.4) {
                    c.setB(dx, 18, dz, CALCITE);
                }
            }
        }
        c.fillBox(-1, 18, -1, 1, 18, 1, CALCITE);
        c.setB(0, 18, 0, AMETHYST_GLOW);

        // Deep Crystal Fissure Cross-Tunnel (cleanly enters inside the open cavern at ±10, never blocked by dome wall!)
        TunnelPal tunPal = new TunnelPal(OBSIDIAN, AMETHYST_BLOCK, DEEPSLATE, CALCITE, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.carveTunnel(-6, 0, 6, 0, 13, tunPal);
        c.carveTunnel(0, -6, 0, 6, 13, tunPal);
        c.carveTunnelStair(-10, 0,  1, 0, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair( 10, 0, -1, 0, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0, -10, 0,  1, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);
        c.carveTunnelStair(0,  10, 0, -1, 20, 13, DEEPSLATE_BRICKS, OBSIDIAN);

        // Diagonal 3D Amethyst Crystal Spikes + Hanging Stalactites
        c.buildCrystalSpike(-6, 19, -5,  0.42, 0.85,  0.32, 6.2, 1.35, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 6, 19,  5, -0.42, 0.85, -0.32, 6.2, 1.35, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike(-5, 19,  6,  0.35, 0.88, -0.32, 5.4, 1.20, BUDDING_AMETHYST, AMETHYST_GLOW);
        c.buildCrystalSpike( 5, 19, -6, -0.35, 0.88,  0.32, 5.4, 1.20, BUDDING_AMETHYST, AMETHYST_GLOW);
        c.buildCrystalSpike(-11, 23, -3,  0.75, 0.45,  0.20, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( 11, 23,  3, -0.75, 0.45, -0.20, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike( -3, 23, 11,  0.20, 0.45, -0.75, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
        c.buildCrystalSpike(  3, 23,-11, -0.20, 0.45,  0.75, 4.0, 0.95, AMETHYST_BLOCK, AMETHYST_GLOW);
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

        // Tier 1: Sub-Floor Smelter Ring Tunnel (strictly inside R=17 at ±10 with sealed Obsidian walls — zero void leaks!)
        TunnelPal tunPal = new TunnelPal(POLISHED_BLACKSTONE, GILDED_BLACKSTONE, OBSIDIAN, DEEPSLATE_BRICKS, RED_NETHER_BRICKS, SHROOMLIGHT);
        c.carveTunnel(-10, -10, 10, -10, 12, tunPal);
        c.carveTunnel(-10,  10, 10,  10, 12, tunPal);
        c.carveTunnel(-10, -10, -10, 10, 12, tunPal);
        c.carveTunnel( 10, -10,  10, 10, 12, tunPal);
        // Clean North & South stairs safely clear of all 4 Slime Bounce Pads and the Lava Crucible!
        c.carveTunnelStair(0, -15, 0,  1, 19, 12, DEEPSLATE_BRICKS, BLACKSTONE);
        c.carveTunnelStair(0,  15, 0, -1, 19, 12, DEEPSLATE_BRICKS, BLACKSTONE);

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
        for (int[] p : new int[][]{{-13, -3}, {13, 3}, {-3, 13}, {3, -13}}) {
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
        return st;
    }

    private static Block resolveFullBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE -> Blocks.DEEPSLATE;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICKS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILES;
            case STONE -> Blocks.STONE;
            case COBBLE -> Blocks.COBBLESTONE;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE;
            case ANDESITE -> Blocks.POLISHED_ANDESITE;
            case STONE_BRICKS -> Blocks.STONE_BRICKS;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICKS;
            case CRACKED_STONE_BRICKS -> Blocks.CRACKED_STONE_BRICKS;
            case TUFF_BRICKS -> Blocks.TUFF_BRICKS;
            case CALCITE -> Blocks.CALCITE;
            case DIRT -> Blocks.DIRT;
            case GRASS -> Blocks.GRASS_BLOCK;
            case MOSS -> Blocks.MOSS_BLOCK;
            case GRAVEL -> Blocks.GRAVEL;
            case OAK_LEAVES -> Blocks.OAK_LEAVES;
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
            case QUARTZ_PILLAR -> Blocks.QUARTZ_PILLAR;
            case QUARTZ_BRICKS -> Blocks.QUARTZ_BRICKS;
            case GOLD_BLOCK -> Blocks.GOLD_BLOCK;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICKS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE;
            case TERRACOTTA_WHITE -> Blocks.DYED_TERRACOTTA.white();
            case TERRACOTTA_CYAN -> Blocks.DYED_TERRACOTTA.cyan();
            case WATER -> Blocks.WATER;
            case BLACKSTONE -> Blocks.BLACKSTONE;
            case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE;
            case GILDED_BLACKSTONE -> Blocks.GILDED_BLACKSTONE;
            case BASALT -> Blocks.POLISHED_BASALT;
            case OBSIDIAN -> Blocks.OBSIDIAN;
            case CRYING_OBSIDIAN -> Blocks.CRYING_OBSIDIAN;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICKS;
            case MAGMA -> Blocks.MAGMA_BLOCK;
            case LAVA -> Blocks.LAVA;
            case IRON_BLOCK -> Blocks.IRON_BLOCK;
            case ANVIL -> Blocks.ANVIL;
            case COPPER_BLOCK -> Blocks.COPPER_BLOCK.waxed().unaffected();
            case OXIDIZED_COPPER -> Blocks.COPPER_BLOCK.waxed().oxidized();
            case AMETHYST_BLOCK -> Blocks.AMETHYST_BLOCK;
            case BUDDING_AMETHYST -> Blocks.BUDDING_AMETHYST;
            case AMETHYST_GLOW -> Blocks.PEARLESCENT_FROGLIGHT;
            case PURPUR_BLOCK -> Blocks.PURPUR_BLOCK;
            case PURPUR_PILLAR -> Blocks.PURPUR_PILLAR;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICKS;
            case END_STONE -> Blocks.END_STONE;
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
            case GLASS_PURPLE -> Blocks.STAINED_GLASS.purple();
            case GLASS_ROSE -> Blocks.STAINED_GLASS.pink();
            case SPAWN_P1 -> Blocks.SEA_LANTERN;
            case SPAWN_P2 -> Blocks.SHROOMLIGHT;
            case RELIC_CORE -> Blocks.BEACON;
            case WOOL_RED -> Blocks.WOOL.red();
            case WOOL_GOLD -> Blocks.WOOL.yellow();
            default -> Blocks.STONE_BRICKS;
        };
    }

    private static Block resolveSlabBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_SLAB;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_SLAB;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_SLAB;
            case BLACKSTONE -> Blocks.BLACKSTONE_SLAB;
            case TUFF_BRICKS -> Blocks.TUFF_BRICK_SLAB;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_SLAB;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_SLAB;
            case QUARTZ, QUARTZ_BRICKS, CALCITE -> Blocks.SMOOTH_QUARTZ_SLAB;
            case PURPUR_BLOCK, PURPUR_PILLAR -> Blocks.PURPUR_SLAB;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICK_SLAB;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_SLAB;
            case DARK_OAK_PLANKS -> Blocks.DARK_OAK_SLAB;
            case SPRUCE_PLANKS, SPRUCE_WOOD -> Blocks.SPRUCE_SLAB;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_SLAB;
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_SLAB;
            default -> Blocks.STONE_BRICK_SLAB;
        };
    }

    private static Block resolveStairBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_STAIRS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_STAIRS;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_STAIRS;
            case BLACKSTONE -> Blocks.BLACKSTONE_STAIRS;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_STAIRS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_STAIRS;
            case QUARTZ, QUARTZ_BRICKS -> Blocks.SMOOTH_QUARTZ_STAIRS;
            case PURPUR_BLOCK, PURPUR_PILLAR -> Blocks.PURPUR_STAIRS;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICK_STAIRS;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_STAIRS;
            case DARK_OAK_PLANKS -> Blocks.DARK_OAK_STAIRS;
            case SPRUCE_PLANKS, SPRUCE_WOOD -> Blocks.SPRUCE_STAIRS;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_STAIRS;
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_STAIRS;
            default -> Blocks.STONE_BRICK_STAIRS;
        };
    }

    private static Block resolveWallBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_WALL;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_WALL;
            case POLISHED_BLACKSTONE, GILDED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_WALL;
            case BLACKSTONE -> Blocks.BLACKSTONE_WALL;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_WALL;
            case PRISMARINE_BRICKS, DARK_PRISMARINE -> Blocks.PRISMARINE_WALL;
            case END_STONE_BRICKS, PURPUR_BLOCK -> Blocks.END_STONE_BRICK_WALL;
            case TERRACOTTA_WHITE -> Blocks.DIORITE_WALL;
            default -> Blocks.STONE_BRICK_WALL;
        };
    }

    private static Block resolveFenceBlock(int blk) {
        return switch (blk) {
            case CRIMSON_LACQUER, CRIMSON_TRIM -> Blocks.CRIMSON_FENCE;
            case SPRUCE_WOOD, SPRUCE_PLANKS -> Blocks.SPRUCE_FENCE;
            case DARK_OAK_WOOD, DARK_OAK_PLANKS -> Blocks.DARK_OAK_FENCE;
            case QUARTZ, QUARTZ_BRICKS, PRISMARINE_BRICKS -> Blocks.PRISMARINE_WALL;
            case PURPUR_PILLAR, PURPUR_BLOCK -> Blocks.END_STONE_BRICK_WALL;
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
