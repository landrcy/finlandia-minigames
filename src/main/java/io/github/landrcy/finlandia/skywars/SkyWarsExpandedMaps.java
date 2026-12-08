package io.github.landrcy.finlandia.skywars;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;

import static io.github.landrcy.finlandia.core.GalleryVoxelKit.*;

/**
 * Faithfully ported procedural MC 26.3 builders for the 5 expanded SkyWars maps from
 * {@code finlandia_skywars_maps.html}:
 * <ol>
 *   <li><b>Clockwork Observatory</b> (Mini · 4P, 34×34 Brass Astrolabe Mid)</li>
 *   <li><b>Sunken Aqueduct</b> (Small · 8P, 46×46 Flooded Cistern + 4 Viaducts + 4 Semi-Mids)</li>
 *   <li><b>Shattered Citadel</b> (Medium · 8P, 58×58 3-Level Fractured Fortress + Vault Crypt + 4 Outposts)</li>
 *   <li><b>Jade Pagoda Gorge</b> (Large · 12P, 68×68 Twin Gorge + Koi River + 3-Tier Open Pagoda + 4 Shrines)</li>
 *   <li><b>Aetherium Colossus</b> (Mega · 16P, 84×84 Multi-Deck Sky-Shipyard + Reactor Undercroft + 8 Sanctums)</li>
 * </ol>
 */
public final class SkyWarsExpandedMaps {

    private static final Block CUT_COPPER = Blocks.CUT_COPPER.waxed().unaffected();
    private static final Block OXIDIZED_COPPER = Blocks.CUT_COPPER.waxed().oxidized();
    private static final Block CUT_COPPER_SLAB = Blocks.CUT_COPPER_SLAB.waxed().unaffected();
    private static final Block CUT_COPPER_STAIRS = Blocks.CUT_COPPER_STAIRS.waxed().unaffected();
    private static final Block AMETHYST_GLASS = Blocks.STAINED_GLASS.purple();
    private static final Block CYAN_GLASS = Blocks.STAINED_GLASS.cyan();

    private SkyWarsExpandedMaps() {}

    // --- Deterministic 3D Hash & Value Noise (exact match to finlandia_skywars_maps.html) ---

    private static double hash3(int x, int y, int z, int seed) {
        int n = x * 374761393 + y * 668265263 + z * 2147483647 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        long unsigned = (n ^ (n >>> 16)) & 0xFFFFFFFFL;
        return unsigned / 4294967296.0;
    }

    private static double vnoise2(double x, double z, int seed) {
        return smoothNoise2(x, z, seed);
    }

    // --- Shared Architectural Primitives ---

    private static void fillBox(ServerLevel lvl, int x0, int y0, int z0, int x1, int y1, int z1, Block blk) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
        int ay = Math.min(y0, y1), by = Math.max(y0, y1);
        int az = Math.min(z0, z1), bz = Math.max(z0, z1);
        for (int y = ay; y <= by; y++) {
            for (int z = az; z <= bz; z++) {
                for (int x = ax; x <= bx; x++) {
                    setBlock(lvl, x, y, z, blk);
                }
            }
        }
    }

    private static void fillBoxState(ServerLevel lvl, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
        int ay = Math.min(y0, y1), by = Math.max(y0, y1);
        int az = Math.min(z0, z1), bz = Math.max(z0, z1);
        for (int y = ay; y <= by; y++) {
            for (int z = az; z <= bz; z++) {
                for (int x = ax; x <= bx; x++) {
                    setState(lvl, x, y, z, state);
                }
            }
        }
    }

    private static void fillCyl(ServerLevel lvl, int cx, int y0, int y1, int cz, double r, Block blk) {
        int ir = (int) Math.ceil(r);
        double r2 = r * r;
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                if (dx * dx + dz * dz <= r2) {
                    for (int y = y0; y <= y1; y++) {
                        setBlock(lvl, cx + dx, y, cz + dz, blk);
                    }
                }
            }
        }
    }

    private static void fillRing(ServerLevel lvl, int cx, int y, int cz, double rIn, double rOut, Block blk) {
        int ir = (int) Math.ceil(rOut);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.hypot(dx, dz);
                if (d >= rIn && d <= rOut) {
                    setBlock(lvl, cx + dx, y, cz + dz, blk);
                }
            }
        }
    }

    private static void buildPillar(ServerLevel lvl, int x, int y0, int y1, int z, Block mainBlk, Block capBlk) {
        for (int y = y0; y <= y1; y++) {
            setBlock(lvl, x, y, z, (y == y0 || y == y1) ? capBlk : mainBlk);
        }
    }

    private static void drawBridge(
            ServerLevel lvl,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            double halfW,
            BiFunction<Double, Double, Block> deckFn,
            Block railFence,
            double archDip
    ) {
        double dx = x1 - x0;
        double dz = z1 - z0;
        double len = Math.max(1.0, Math.hypot(dx, dz));
        int steps = Math.max(12, (int) Math.ceil(len * 1.8));
        double px = -dz / len;
        double pz = dx / len;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double bx = x0 + dx * t;
            double bz = z0 + dz * t;
            int by = (int) Math.round(y0 + (y1 - y0) * t + Math.sin(t * Math.PI) * archDip);
            for (double w = -halfW; w <= halfW + 1e-6; w += 0.5) {
                int wx = (int) Math.round(bx + px * w);
                int wz = (int) Math.round(bz + pz * w);
                setBlock(lvl, wx, by, wz, deckFn.apply(t, w));
                if (railFence != null && Math.abs(w) >= halfW - 0.1 && (i % 4 == 0)) {
                    setBlock(lvl, wx, by + 1, wz, railFence);
                }
            }
        }
    }

    private record IslandPalette(
            Block top,
            Block topAlt,
            Block sub,
            Block rock,
            Block rockAlt,
            Block deep,
            Block ore,
            double bluffDirX,
            double bluffDirZ,
            boolean hasBluff
    ) {}

    private static void buildSculptedIsland(
            ServerLevel lvl,
            int cx, int topY, int cz,
            double rad, int depth, int seed,
            IslandPalette pal
    ) {
        int ir = (int) Math.ceil(rad + 3);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double dist = Math.hypot(dx, dz);
                double ang = Math.atan2(dz, dx);
                double warp = (vnoise2(dx * 0.24 + seed, dz * 0.24 - seed, seed) - 0.5) * 2.8
                        + Math.sin(ang * 3.0 + seed) * 0.8;
                double effR = rad + warp;
                if (dist > effR) continue;
                double norm = dist / effR;
                int hCol = Math.max(1, (int) Math.round(
                        depth * Math.pow(Math.max(0.0, 1.0 - norm * norm), 0.72)
                                + (vnoise2(dx * 0.3, dz * 0.3, seed + 17) - 0.5) * 3.0
                ));
                double bluff = pal.hasBluff()
                        ? Math.max(0.0, (dx * pal.bluffDirX() + dz * pal.bluffDirZ()) / rad)
                        : 0.0;
                int surfY = topY + (bluff > 0.32 ? Math.min(3, (int) Math.round((bluff - 0.32) * 5.0)) : 0);
                for (int dy = 0; dy < hCol; dy++) {
                    int y = surfY - dy;
                    Block blk;
                    if (dy == 0) {
                        blk = (pal.topAlt() != null && hash2(cx + dx, cz + dz, seed + 2) < 0.22) ? pal.topAlt() : pal.top();
                    } else if (dy <= 2) {
                        blk = pal.sub();
                    } else if (dy > hCol * 0.65) {
                        blk = pal.deep();
                    } else {
                        blk = (hash3(cx + dx, y, cz + dz, seed + 9) < 0.26) ? pal.rockAlt() : pal.rock();
                    }
                    setBlock(lvl, cx + dx, y, cz + dz, blk);
                }
                if (pal.ore() != null && norm > 0.45 && norm < 0.78 && hash2(cx + dx, cz + dz, seed + 77) < 0.045) {
                    setBlock(lvl, cx + dx, surfY - 2, cz + dz, pal.ore());
                }
            }
        }
    }

    private static void buildTree(
            ServerLevel lvl, int bx, int by, int bz,
            Block logBlk, Block leafA, Block leafB, int h, int spread, int seed
    ) {
        for (int y = 0; y < h; y++) {
            setBlock(lvl, bx, by + y, bz, logBlk);
        }
        int top = by + h;
        for (int dy = -1; dy <= 2; dy++) {
            int r = Math.max(1, spread - Math.abs(dy));
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= r * r + 0.8 && !(dx == 0 && dz == 0 && dy < 0)) {
                        if (hash3(bx + dx, top + dy, bz + dz, seed) > 0.14) {
                            Block lf = hash3(bx + dx, top + dy, bz + dz, seed + 3) < 0.35 ? leafB : leafA;
                            setBlock(lvl, bx + dx, top + dy, bz + dz, lf);
                        }
                    }
                }
            }
        }
    }

    /**
     * Directional Minecraft grand staircase with solid masonry stringers and carved under-arches
     * (faithfully matching {@code buildGrandStairs} in {@code finlandia_skywars_maps.html}).
     */
    private static void buildGrandStairs(
            ServerLevel lvl,
            int x0, int y0, int z0,
            int dx, int dz,
            int steps,
            int wMin, int wMax,
            Block stepStairBlk,
            Block trimStairBlk,
            Block trimFullBlk,
            Integer baseY
    ) {
        int px = -dz;
        int pz = dx;
        Direction facing = dx > 0 ? Direction.EAST
                : (dx < 0 ? Direction.WEST : (dz > 0 ? Direction.SOUTH : Direction.NORTH));
        BlockState stepState = stair(stepStairBlk, facing);
        BlockState edgeState = stair(trimStairBlk, facing);

        for (int s = 0; s < steps; s++) {
            int sy = y0 + 1 + s;
            for (int w = wMin; w <= wMax; w++) {
                int wx = x0 + dx * s + px * w;
                int wz = z0 + dz * s + pz * w;
                boolean isEdge = (wMax - wMin >= 2) && (w == wMin || w == wMax);
                setState(lvl, wx, sy, wz, isEdge ? edgeState : stepState);
                if (baseY != null) {
                    for (int fy = baseY; fy < sy; fy++) {
                        boolean underArch = !isEdge && s >= 3 && s < steps - 1 && fy < sy - 1 && fy > baseY;
                        if (!underArch) {
                            setBlock(lvl, wx, fy, wz, trimFullBlk);
                        }
                    }
                } else {
                    setBlock(lvl, wx, sy - 1, wz, trimFullBlk);
                }
            }
        }
    }

    // =========================================================================
    // MAP 1: MINI (4 PLAYERS) — CLOCKWORK OBSERVATORY
    // =========================================================================
    public static void buildMiniClockwork(ServerLevel lvl) {
        int Y = SkyWarsArenaBuilder.MAIN_ISLAND_Y;

        // 1) Sculpted mechanical rock base beneath Mid
        buildSculptedIsland(lvl, 0, Y - 3, 0, 15.0, 16, 101, new IslandPalette(
                Blocks.DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE,
                Blocks.TUFF, Blocks.ANDESITE, Blocks.BLACKSTONE, null, 0, 0, false
        ));

        // 2) Lower Open Mechanical Gear Ring (r = 8..17, Y) — ZERO outer walls
        fillRing(lvl, 0, Y, 0, 8.2, 16.8, Blocks.DEEPSLATE_BRICKS);
        fillRing(lvl, 0, Y, 0, 15.2, 16.8, CUT_COPPER);
        fillRing(lvl, 0, Y, 0, 8.2, 9.4, Blocks.GOLD_BLOCK);
        for (int i = 0; i < 12; i++) {
            double a = (i / 12.0) * Math.PI * 2.0;
            int gx = (int) Math.round(Math.cos(a) * 17.5);
            int gz = (int) Math.round(Math.sin(a) * 17.5);
            fillBox(lvl, gx - 1, Y, gz - 1, gx + 1, Y, gz + 1, (i % 2 == 0) ? Blocks.GOLD_BLOCK : CUT_COPPER);
        }

        // 3) Sunken Central Enchanting Gear Pit (r = 0..8, Y-4..Y)
        fillCyl(lvl, 0, Y - 3, Y + 1, 0, 8.0, Blocks.AIR);
        fillCyl(lvl, 0, Y - 4, Y - 4, 0, 8.4, Blocks.DEEPSLATE_TILES);
        fillRing(lvl, 0, Y - 4, 0, 4.0, 5.2, Blocks.GOLD_BLOCK);
        fillCyl(lvl, 0, Y - 4, Y - 4, 0, 2.2, Blocks.SEA_LANTERN);
        setBlock(lvl, 0, Y - 3, 0, Blocks.ENCHANTING_TABLE);
        setBlock(lvl, 2, Y - 3, 0, Blocks.ANVIL);
        int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : cardinals) {
            buildGrandStairs(lvl, d[0] * 5, Y - 4, d[1] * 5, d[0], d[1], 4, -1, 1,
                    Blocks.SPRUCE_STAIRS, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICKS, Y - 4);
        }

        // 4) 4 Open Diagonal Docking Spurs facing the 4 Starter Islands
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int sx = (int) Math.round(Math.cos(a) * 18.5);
            int sz = (int) Math.round(Math.sin(a) * 18.5);
            fillCyl(lvl, sx, Y, Y, sz, 3.3, Blocks.SPRUCE_PLANKS);
            fillRing(lvl, sx, Y, sz, 2.6, 3.6, CUT_COPPER);
            setBlock(lvl, sx, Y, sz, Blocks.SEA_LANTERN);
        }

        // 5) Elevated Cross-Catwalks (Y + 5) spanning OVER the sunken pit
        BlockState copperTopSlab = slab(CUT_COPPER_SLAB, true);
        BlockState spruceTopSlab = slab(Blocks.SPRUCE_SLAB, true);
        for (int i = -12; i <= 12; i++) {
            for (int w = -1; w <= 1; w++) {
                BlockState st = (Math.abs(w) == 1) ? copperTopSlab : spruceTopSlab;
                setState(lvl, i, Y + 5, w, st);
                setState(lvl, w, Y + 5, i, st);
            }
        }
        fillCyl(lvl, 0, Y + 5, Y + 5, 0, 3.4, Blocks.GOLD_BLOCK);
        fillCyl(lvl, 0, Y + 5, Y + 5, 0, 2.2, Blocks.DEEPSLATE_TILES);
        setBlock(lvl, 0, Y + 6, 0, Blocks.ENDER_CHEST);

        // 4 Solid 3-Wide Grand Staircases climbing INWARD from Lower Ring (r=16) FLUSH onto Catwalks (r=12, Y+5)
        for (int[] d : cardinals) {
            buildPillar(lvl, d[0] * 11, Y + 1, Y + 5, d[1] * 11, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK);
            buildGrandStairs(lvl, d[0] * 16, Y, d[1] * 16, -d[0], -d[1], 5, -1, 1,
                    Blocks.SPRUCE_STAIRS, CUT_COPPER_STAIRS, CUT_COPPER, Y + 1);
        }

        // 6) Giant Open Celestial Armillary Rings soaring high overhead (Y + 7..Y + 23)
        for (int k = 0; k < 140; k++) {
            double th = (k / 140.0) * Math.PI * 2.0;
            double r = 13.5;
            double x1 = Math.cos(th) * r;
            double y1 = Math.sin(th) * r * 0.72 + (Y + 13);
            double z1 = Math.sin(th) * r * 0.68;
            if (y1 > Y + 6) {
                setBlock(lvl, (int) Math.round(x1), (int) Math.round(y1), (int) Math.round(z1),
                        (k % 9 == 0) ? Blocks.SEA_LANTERN : Blocks.GOLD_BLOCK);
            }
            double x2 = Math.sin(th) * r * 0.68;
            double y2 = Math.sin(th) * r * 0.72 + (Y + 13);
            double z2 = Math.cos(th) * r;
            if (y2 > Y + 6) {
                setBlock(lvl, (int) Math.round(x2), (int) Math.round(y2), (int) Math.round(z2),
                        (k % 9 == 0) ? Blocks.GLOWSTONE : CUT_COPPER);
            }
        }
        fillCyl(lvl, 0, Y + 14, Y + 15, 0, 1.5, Blocks.GLOWSTONE);

        // 7) 4 Sculpted Starter Islands (Mini 4P — d = 41)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int ix = (int) Math.round(Math.cos(a) * 41.0);
            int iz = (int) Math.round(Math.sin(a) * 41.0);
            double dirX = Math.cos(a);
            double dirZ = Math.sin(a);
            buildSculptedIsland(lvl, ix, Y + 1, iz, 7.2, 13, 120 + i * 7, new IslandPalette(
                    Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT,
                    Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.DEEPSLATE, Blocks.IRON_ORE,
                    dirX, dirZ, true
            ));
            int rx = ix + (int) Math.round(dirX * 3.0);
            int rz = iz + (int) Math.round(dirZ * 3.0);
            fillBox(lvl, rx - 1, Y + 4, rz - 1, rx + 1, Y + 4, rz + 1, Blocks.SPRUCE_PLANKS);
            setBlock(lvl, rx, Y + 5, rz, CUT_COPPER);
            setBlock(lvl, rx, Y + 6, rz, Blocks.LANTERN);
            int tx = ix - (int) Math.round(dirZ * 3.0);
            int tz = iz + (int) Math.round(dirX * 3.0);
            buildTree(lvl, tx, Y + 2, tz, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.OAK_LEAVES, 4, 2, 140 + i);
        }
    }

    // =========================================================================
    // MAP 2: SMALL (8 PLAYERS) — SUNKEN AQUEDUCT
    // =========================================================================
    public static void buildSmallAqueduct(ServerLevel lvl) {
        int Y = SkyWarsArenaBuilder.MAIN_ISLAND_Y;

        // 1) Massive sculpted limestone base for the 46x46 Mid Complex
        buildSculptedIsland(lvl, 0, Y - 1, 0, 22.5, 20, 201, new IslandPalette(
                Blocks.SMOOTH_SANDSTONE, Blocks.CALCITE, Blocks.SANDSTONE,
                Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, null, 0, 0, false
        ));

        // 2) Wide Open 46x46 Roman Plaza
        fillCyl(lvl, 0, Y, Y, 0, 22.5, Blocks.SMOOTH_SANDSTONE);
        fillRing(lvl, 0, Y, 0, 20.5, 22.8, Blocks.CALCITE);
        fillRing(lvl, 0, Y, 0, 12.5, 14.0, Blocks.PRISMARINE_BRICKS);

        // 3) 4 Shallow Glowing Water Canals radiating N/S/E/W + Sunken Central Cistern Pool
        fillCyl(lvl, 0, Y, Y, 0, 6.2, Blocks.WATER);
        fillCyl(lvl, 0, Y - 1, Y - 1, 0, 6.5, Blocks.PRISMARINE_BRICKS);
        fillCyl(lvl, 0, Y - 1, Y - 1, 0, 3.0, Blocks.SEA_LANTERN);
        int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        BlockState quartzBotSlab = slab(Blocks.SMOOTH_QUARTZ_SLAB, false);
        for (int[] d : cardinals) {
            int dx = d[0], dz = d[1];
            for (int k = 6; k <= 21; k++) {
                for (int w = -1; w <= 1; w++) {
                    setBlock(lvl, dx * k + dz * w, Y, dz * k + dx * w, Blocks.WATER);
                    setBlock(lvl, dx * k + dz * w, Y - 1, dz * k + dx * w,
                            (k % 4 == 0 && w == 0) ? Blocks.SEA_LANTERN : Blocks.PRISMARINE_BRICKS);
                }
            }
            // Low arched footbridge stepping over each canal at r = 13
            for (int w = -2; w <= 2; w++) {
                int bx = dx * 13 + dz * w;
                int bz = dz * 13 + dx * w;
                if (Math.abs(w) == 2) {
                    setState(lvl, bx, Y + 1, bz, quartzBotSlab);
                } else {
                    setBlock(lvl, bx, Y + 1, bz, Blocks.CALCITE);
                }
            }
        }

        // 4) Central Raised Altar Island + Open 8-Column Triumphal Rotunda Cupola
        fillCyl(lvl, 0, Y, Y + 1, 0, 3.2, Blocks.QUARTZ_BRICKS);
        setBlock(lvl, 0, Y + 2, 0, Blocks.ENCHANTING_TABLE);
        setBlock(lvl, 2, Y + 2, 0, Blocks.ENDER_CHEST);
        setBlock(lvl, -2, Y + 2, 0, Blocks.ANVIL);
        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0 + Math.PI / 8.0;
            int px = (int) Math.round(Math.cos(a) * 8.2);
            int pz = (int) Math.round(Math.sin(a) * 8.2);
            buildPillar(lvl, px, Y + 1, Y + 9, pz, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE);
        }
        fillRing(lvl, 0, Y + 10, 0, 7.2, 9.2, Blocks.CALCITE);
        for (int dy = 1; dy <= 5; dy++) {
            double r = Math.sqrt(Math.max(0.0, 68.0 - dy * dy * 2.2));
            fillRing(lvl, 0, Y + 10 + dy, 0, Math.max(0.0, r - 1.4), r,
                    (dy % 2 == 0) ? OXIDIZED_COPPER : Blocks.PRISMARINE_BRICKS);
        }
        setBlock(lvl, 0, Y + 16, 0, Blocks.GOLD_BLOCK);
        setBlock(lvl, 0, Y + 17, 0, Blocks.SEA_LANTERN);

        // 5) 4 Elevated Open Aqueduct Viaducts (Y + 6) + 3-Wide Roman Grand Staircases
        for (int q = 0; q < 4; q++) {
            double a = (q * Math.PI / 2.0) + Math.PI / 4.0;
            double dx = Math.cos(a);
            double dz = Math.sin(a);
            int sgnX = dx >= 0 ? 1 : -1;
            int sgnZ = dz >= 0 ? 1 : -1;
            double px = -dz;
            double pz = dx;
            for (int r = 9; r <= 17; r++) {
                int cx = (int) Math.round(dx * r);
                int cz = (int) Math.round(dz * r);
                for (int w = -1; w <= 1; w++) {
                    int wx = (int) Math.round(cx + px * w);
                    int wz = (int) Math.round(cz + pz * w);
                    boolean isWater = (w == 0 && r > 10 && r < 16 && r != 14);
                    setBlock(lvl, wx, Y + 6, wz, isWater ? Blocks.WATER : Blocks.SMOOTH_SANDSTONE);
                    setBlock(lvl, wx, Y + 5, wz, Blocks.SANDSTONE);
                }
                if (r == 10 || r == 14 || r == 17) {
                    buildPillar(lvl, cx, Y + 1, Y + 4, cz, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE);
                }
            }
            // Dry plinth under the r=14 viaduct chest so chest never sits over water!
            setBlock(lvl, (int) Math.round(dx * 14.0), Y + 6, (int) Math.round(dz * 14.0), Blocks.CHISELED_SANDSTONE);

            int lx = sgnX * 12;
            int lz = sgnZ * 12;
            fillBox(lvl, lx - 1, Y + 5, lz - 1, lx + 1, Y + 6, lz + 1, Blocks.SMOOTH_SANDSTONE);
            buildPillar(lvl, lx - sgnX, Y + 1, Y + 4, lz - sgnZ, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE);
            buildPillar(lvl, lx + sgnX, Y + 1, Y + 4, lz + sgnZ, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE);
            buildGrandStairs(lvl, sgnX * 18, Y, lz, -sgnX, 0, 6, -1, 1,
                    Blocks.QUARTZ_STAIRS, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE, Y + 1);
        }

        // 6) 4 Semi-Mid Ruin Stepping-Stones (d = 34)
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2.0;
            int sx = (int) Math.round(Math.cos(a) * 34.0);
            int sz = (int) Math.round(Math.sin(a) * 34.0);
            buildSculptedIsland(lvl, sx, Y + 1, sz, 4.5, 9, 230 + i, new IslandPalette(
                    Blocks.SMOOTH_SANDSTONE, Blocks.MOSS_BLOCK, Blocks.SANDSTONE,
                    Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF, null, 0, 0, false
            ));
            setBlock(lvl, sx + 2, Y + 2, sz, Blocks.QUARTZ_PILLAR);
            setBlock(lvl, sx + 2, Y + 3, sz, Blocks.LANTERN);
        }

        // 7) 8 Sculpted Mediterranean Starter Islands (Small 8P — d = 52)
        BlockState villaRoofSlab = slab(Blocks.RED_SANDSTONE_SLAB, false);
        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0 + Math.PI / 8.0;
            int ix = (int) Math.round(Math.cos(a) * 52.0);
            int iz = (int) Math.round(Math.sin(a) * 52.0);
            double dirX = Math.cos(a);
            double dirZ = Math.sin(a);
            buildSculptedIsland(lvl, ix, Y + 2, iz, 7.6, 14, 250 + i * 5, new IslandPalette(
                    Blocks.GRASS_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.DIRT,
                    Blocks.SANDSTONE, Blocks.STONE, Blocks.DEEPSLATE, Blocks.GOLD_ORE,
                    dirX, dirZ, true
            ));
            int vx = ix + (int) Math.round(dirX * 3.0);
            int vz = iz + (int) Math.round(dirZ * 3.0);
            fillBoxState(lvl, vx - 2, Y + 5, vz - 2, vx + 2, Y + 5, vz + 2, villaRoofSlab);
            buildPillar(lvl, vx - 1, Y + 3, Y + 4, vz - 1, Blocks.QUARTZ_PILLAR, Blocks.CALCITE);
            buildPillar(lvl, vx + 1, Y + 3, Y + 4, vz + 1, Blocks.QUARTZ_PILLAR, Blocks.CALCITE);
            int tx = ix - (int) Math.round(dirZ * 3.5);
            int tz = iz + (int) Math.round(dirX * 3.5);
            buildTree(lvl, tx, Y + 3, tz, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, 5, 2, 270 + i);
        }
    }

    // =========================================================================
    // MAP 3: MEDIUM (8 PLAYERS) — SHATTERED CITADEL
    // =========================================================================
    public static void buildMediumCitadel(ServerLevel lvl) {
        int Y = SkyWarsArenaBuilder.MAIN_ISLAND_Y;

        // 1) Central Keep Island (r = 14.5, Y + 2) + Underground Vault Crypt (Y - 5..Y)
        buildSculptedIsland(lvl, 0, Y + 2, 0, 14.5, 22, 301, new IslandPalette(
                Blocks.DEEPSLATE_BRICKS, Blocks.STONE_BRICKS, Blocks.COBBLED_DEEPSLATE,
                Blocks.DEEPSLATE, Blocks.POLISHED_BASALT, Blocks.BLACKSTONE, null, 0, 0, false
        ));
        fillCyl(lvl, 0, Y + 2, Y + 2, 0, 14.2, Blocks.DEEPSLATE_BRICKS);
        fillRing(lvl, 0, Y + 2, 0, 12.6, 14.4, Blocks.GILDED_BLACKSTONE);

        // Underground Vault Crypt
        fillCyl(lvl, 0, Y - 4, Y, 0, 8.2, Blocks.AIR);
        fillCyl(lvl, 0, Y - 5, Y - 5, 0, 9.0, Blocks.DEEPSLATE_TILES);
        fillRing(lvl, 0, Y - 5, 0, 3.0, 4.2, Blocks.GILDED_BLACKSTONE);
        setBlock(lvl, 0, Y - 4, 0, Blocks.ENCHANTING_TABLE);
        setBlock(lvl, 3, Y - 4, 0, Blocks.ANVIL);
        setBlock(lvl, -3, Y - 4, 0, Blocks.ENDER_CHEST);

        int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : cardinals) {
            int dx = d[0], dz = d[1];
            for (int s = 0; s < 6; s++) {
                int sx = dx * (9 - s);
                int sz = dz * (9 - s);
                int sy = Y + 2 - s;
                fillBox(lvl, sx - 1, sy, sz - 1, sx + 1, sy + 3, sz + 1, Blocks.AIR);
                setBlock(lvl, sx, sy - 1, sz, Blocks.STONE_BRICKS);
                setBlock(lvl, sx + dz, sy - 1, sz + dx, Blocks.STONE_BRICKS);
                setBlock(lvl, sx - dz, sy - 1, sz - dx, Blocks.STONE_BRICKS);
            }
            setBlock(lvl, dx * 5, Y - 1, dz * 5, Blocks.SOUL_LANTERN);
        }

        // 2) Open Shattered Gothic Cathedral Frame (Y + 3..Y + 26)
        int cornerOff = 8;
        for (int sx : new int[]{-cornerOff, cornerOff}) {
            for (int sz : new int[]{-cornerOff, cornerOff}) {
                int signX = sx > 0 ? 1 : -1;
                int signZ = sz > 0 ? 1 : -1;
                buildPillar(lvl, sx, Y + 3, Y + 18, sz, Blocks.DEEPSLATE_TILES, Blocks.GILDED_BLACKSTONE);
                buildPillar(lvl, sx + signX * 2, Y + 3, Y + 11, sz, Blocks.DEEPSLATE_BRICKS, Blocks.STONE_BRICKS);
                buildPillar(lvl, sx, Y + 3, Y + 11, sz + signZ * 2, Blocks.DEEPSLATE_BRICKS, Blocks.STONE_BRICKS);
                setBlock(lvl, sx, Y + 19, sz, Blocks.SOUL_LANTERN);
            }
        }
        for (int i = -8; i <= 8; i++) {
            int archY = Y + 17 + (int) Math.round((1.0 - (i * i) / 64.0) * 7.0);
            setBlock(lvl, i, archY, -8, Blocks.DEEPSLATE_TILES);
            setBlock(lvl, i, archY, 8, Blocks.DEEPSLATE_TILES);
            setBlock(lvl, -8, archY, i, Blocks.DEEPSLATE_TILES);
            setBlock(lvl, 8, archY, i, Blocks.DEEPSLATE_TILES);
            int dArchY = Y + 17 + (int) Math.round((1.0 - (i * i) / 64.0) * 9.0);
            setBlock(lvl, i, dArchY, i, Blocks.GILDED_BLACKSTONE);
            setBlock(lvl, i, dArchY, -i, Blocks.GILDED_BLACKSTONE);
        }
        // Elevated Belfry Overlook Platform at Y + 11
        fillRing(lvl, 0, Y + 11, 0, 3.0, 6.2, Blocks.SPRUCE_PLANKS);

        // 3) 4 Outer Fractured Citadel Bastion Islands (d = 25, r = 8.2)
        for (int[] d : cardinals) {
            int dx = d[0], dz = d[1];
            int bx = dx * 25, bz = dz * 25;
            int px = -dz, pz = dx;
            buildSculptedIsland(lvl, bx, Y, bz, 8.2, 14, 320 + dx * 9 + dz * 13, new IslandPalette(
                    Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.COBBLESTONE,
                    Blocks.DEEPSLATE, Blocks.ANDESITE, Blocks.BLACKSTONE, null, 0, 0, false
            ));
            fillCyl(lvl, bx, Y, Y, bz, 7.6, Blocks.STONE_BRICKS);
            fillRing(lvl, bx, Y, bz, 6.6, 7.8, Blocks.DEEPSLATE_BRICKS);

            // LOW ROUTE: Suspended Timber Drawbridge (Y -> Y + 2)
            drawBridge(lvl, bx - dx * 7, Y, bz - dz * 7, dx * 13, Y + 2, dz * 13, 1.5,
                    (t, w) -> Math.abs(w) > 1.0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS,
                    Blocks.DARK_OAK_FENCE, -0.8);

            // HIGH ROUTE: Pillared Sky-Arch Terrace (Y + 6) + Upper Stone Sky-Arch (Y + 6 -> Y + 11)
            int lx = bx - dx * 4;
            int lz = bz - dz * 4;
            fillBox(lvl, lx - 1, Y + 6, lz - 1, lx + 1, Y + 6, lz + 1, Blocks.DEEPSLATE_BRICKS);
            buildPillar(lvl, lx + px, Y + 1, Y + 5, lz + pz, Blocks.DEEPSLATE_TILES, Blocks.GILDED_BLACKSTONE);
            buildPillar(lvl, lx - px, Y + 1, Y + 5, lz - pz, Blocks.DEEPSLATE_TILES, Blocks.GILDED_BLACKSTONE);
            drawBridge(lvl, lx, Y + 6, lz, dx * 6, Y + 11, dz * 6, 1.0,
                    (t, w) -> (((int) Math.floor(t * 10.0)) % 2 == 0) ? Blocks.DEEPSLATE_BRICKS : Blocks.STONE_BRICKS,
                    null, 2.2);

            // Solid 3-Wide Grand Staircase climbing INWARD from Bastion rear (r=28) FLUSH onto Sky-Arch Terrace (r=22, Y+6)
            buildGrandStairs(lvl, bx + dx * 3, Y, bz + dz * 3, -dx, -dz, 6, -1, 1,
                    Blocks.SPRUCE_STAIRS, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICKS, Y + 1);
        }

        // 4) 4 Diagonal Watchtower Outpost Semi-Mids (d = 43)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int ox = (int) Math.round(Math.cos(a) * 43.0);
            int oz = (int) Math.round(Math.sin(a) * 43.0);
            buildSculptedIsland(lvl, ox, Y + 1, oz, 5.2, 11, 350 + i, new IslandPalette(
                    Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE,
                    Blocks.DEEPSLATE, Blocks.TUFF, Blocks.BLACKSTONE, null, 0, 0, false
            ));
            buildPillar(lvl, ox + 3, Y + 2, Y + 6, oz + 3, Blocks.SPRUCE_LOG, Blocks.SOUL_LANTERN);
        }

        // 5) 8 Sculpted Starter Crags (Medium 8P — d = 64)
        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0 + Math.PI / 8.0;
            int ix = (int) Math.round(Math.cos(a) * 64.0);
            int iz = (int) Math.round(Math.sin(a) * 64.0);
            double dirX = Math.cos(a);
            double dirZ = Math.sin(a);
            buildSculptedIsland(lvl, ix, Y + 2, iz, 8.2, 15, 370 + i * 7, new IslandPalette(
                    Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.DIRT,
                    Blocks.STONE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.DIAMOND_ORE,
                    dirX, dirZ, true
            ));
            int tx = ix + (int) Math.round(dirX * 3.5);
            int tz = iz + (int) Math.round(dirZ * 3.5);
            buildTree(lvl, tx, Y + 5, tz, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_LEAVES, 6, 2, 390 + i);
            int ax = ix - (int) Math.round(dirZ * 3.5);
            int az = iz + (int) Math.round(dirX * 3.5);
            buildPillar(lvl, ax, Y + 3, Y + 6, az, Blocks.STONE_BRICKS, Blocks.SOUL_LANTERN);
        }
    }

    // =========================================================================
    // MAP 4: LARGE (12 PLAYERS) — JADE PAGODA GORGE
    // =========================================================================
    public static void buildLargeJadeGorge(ServerLevel lvl) {
        int Y = SkyWarsArenaBuilder.MAIN_ISLAND_Y;

        // 1) Massive 68x68 Sculpted Gorge Landmass bisected by S-curve Koi River + Void Waterfalls
        for (int dx = -35; dx <= 35; dx++) {
            for (int dz = -35; dz <= 35; dz++) {
                double d = Math.hypot(dx, dz);
                double warp = (vnoise2(dx * 0.11, dz * 0.11, 401) - 0.5) * 4.5;
                double effR = 33.5 + warp;
                if (d > effR) continue;
                double norm = d / effR;
                int depth = Math.max(2, (int) Math.round(24.0 * Math.pow(Math.max(0.0, 1.0 - norm * norm), 0.68)));

                double riverCenter = Math.sin(dz * 0.085) * 4.5;
                double distRiver = Math.abs(dx - riverCenter);

                int surfY = Y;
                Block topBlk = (hash2(dx, dz, 405) < 0.35) ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;

                if (distRiver < 4.8 && d > 11.5) {
                    surfY = Y - 3;
                    int rDepth = Math.max(2, depth - 3);
                    for (int dy = 0; dy < rDepth; dy++) {
                        setBlock(lvl, dx, surfY - dy, dz, dy == 0 ? Blocks.PRISMARINE : (dy < 4 ? Blocks.STONE : Blocks.DEEPSLATE));
                    }
                    setBlock(lvl, dx, Y - 2, dz, Blocks.WATER);
                    if (Math.abs(dz) > 29) {
                        for (int wy = Y - 2; wy >= Y - 18; wy--) {
                            setBlock(lvl, dx, wy, dz, Blocks.WATER);
                        }
                    }
                    continue;
                }

                if (d > 14.0 && d < 27.0 && distRiver > 7.5) {
                    double ridge = Math.min(1.0, (distRiver - 7.5) / 6.0) * Math.min(1.0, (27.0 - d) / 5.0);
                    surfY = Y + (int) Math.round(ridge * 5.0);
                    if (surfY >= Y + 4) {
                        topBlk = (hash2(dx, dz, 411) < 0.25) ? Blocks.DARK_PRISMARINE : Blocks.GRASS_BLOCK;
                    }
                } else if (d <= 12.5) {
                    surfY = Y + 2;
                    topBlk = (d < 10.5) ? Blocks.SMOOTH_STONE : Blocks.DARK_PRISMARINE;
                } else if (d > 28.0) {
                    surfY = Y - 1;
                    topBlk = (hash2(dx, dz, 415) < 0.4) ? Blocks.STONE_BRICKS : Blocks.MOSS_BLOCK;
                }

                for (int dy = 0; dy < depth; dy++) {
                    int y = surfY - dy;
                    Block blk = dy == 0 ? topBlk : (dy <= 2 ? Blocks.DIRT : (dy > depth * 0.65 ? Blocks.DEEPSLATE : Blocks.STONE));
                    setBlock(lvl, dx, y, dz, blk);
                }
            }
        }

        // 2) Underground Jade Cavern Shrine cut right under the Central Pagoda (Y - 6..Y - 1)
        fillCyl(lvl, 0, Y - 5, Y - 1, 0, 8.5, Blocks.AIR);
        fillCyl(lvl, 0, Y - 6, Y - 6, 0, 9.2, Blocks.DARK_PRISMARINE);
        fillCyl(lvl, 0, Y - 6, Y - 6, 0, 3.0, Blocks.EMERALD_BLOCK);
        setBlock(lvl, 0, Y - 5, 0, Blocks.ENCHANTING_TABLE);
        setBlock(lvl, 3, Y - 5, 0, Blocks.ANVIL);
        setBlock(lvl, -3, Y - 5, 0, Blocks.ENDER_CHEST);
        for (int sgn : new int[]{-1, 1}) {
            fillBox(lvl, -2, Y - 5, sgn * 8, 2, Y - 1, sgn * 14, Blocks.AIR);
            setBlock(lvl, 0, Y - 2, sgn * 10, Blocks.LANTERN);
        }

        // 3) Sweeping Arched Crimson & Gold Bridges crossing the Gorge River (North & South)
        for (int zPos : new int[]{-19, 19}) {
            drawBridge(lvl, -13, Y + 1, zPos, 13, Y + 1, zPos, 2.0,
                    (t, w) -> Math.abs(w) > 1.4 ? Blocks.RED_NETHER_BRICKS : Blocks.CRIMSON_PLANKS,
                    Blocks.CRIMSON_FENCE, 3.5);
        }
        // East & West Stone Stairways linking Central Pagoda Plateau <-> Twin Highlands
        for (int sgn : new int[]{-1, 1}) {
            drawBridge(lvl, sgn * 11, Y + 2, 0, sgn * 20, Y + 5, 0, 2.0,
                    (t, w) -> Math.abs(w) > 1.4 ? Blocks.DARK_PRISMARINE : Blocks.STONE_BRICKS,
                    null, 0.5);
            // Solid plinth under the Twin Highland chest at (sgn * 21, Y + 6, 0)
            fillBox(lvl, sgn * 20, Y + 5, -1, sgn * 22, Y + 5, 1, Blocks.DARK_PRISMARINE);
            buildTree(lvl, sgn * 20, Y + 6, 10, Blocks.DARK_OAK_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 5, 3, 440 + sgn);
            buildTree(lvl, sgn * 20, Y + 6, -10, Blocks.BAMBOO_BLOCK, Blocks.AZALEA_LEAVES, Blocks.OAK_LEAVES, 6, 2, 450 + sgn);
        }

        // 4) Central 3-Tier Open-Air Jade Pagoda (Y + 2..Y + 30)
        int[][] tiers = {
                {Y + 2, 9, Y + 9, 12},
                {Y + 10, 6, Y + 16, 9},
                {Y + 17, 4, Y + 23, 6}
        };
        for (int ti = 0; ti < tiers.length; ti++) {
            int ty = tiers[ti][0];
            int tr = tiers[ti][1];
            int roofY = tiers[ti][2];
            int rr = tiers[ti][3];
            if (ti > 0) {
                fillBox(lvl, -tr, ty, -tr, tr, ty, tr, Blocks.SPRUCE_PLANKS);
            }
            int p = tr - 1;
            for (int sx : new int[]{-p, p}) {
                for (int sz : new int[]{-p, p}) {
                    buildPillar(lvl, sx, ty + 1, roofY, sz, Blocks.RED_NETHER_BRICKS, Blocks.GOLD_BLOCK);
                }
            }
            for (int dx = -rr; dx <= rr; dx++) {
                for (int dz = -rr; dz <= rr; dz++) {
                    int ch = Math.max(Math.abs(dx), Math.abs(dz));
                    if (ch > rr || (ti < 2 && ch < tr - 1)) continue;
                    boolean isCorner = Math.abs(dx) >= rr - 1 && Math.abs(dz) >= rr - 1;
                    int ry = roofY + (rr - ch > 2 ? 1 : 0) + (isCorner ? 1 : 0);
                    Block roofBlk = isCorner ? Blocks.GOLD_BLOCK : ((ch == rr) ? OXIDIZED_COPPER : Blocks.DARK_PRISMARINE);
                    setBlock(lvl, dx, ry, dz, roofBlk);
                }
            }
        }
        // Clean 2-wide directional Pagoda staircases with stairwell headroom openings between Tier 1 -> 2 -> 3
        fillBox(lvl, 3, Y + 10, -2, 4, Y + 10, 3, Blocks.AIR);
        buildGrandStairs(lvl, 4, Y + 2, -3, 0, 1, 8, 0, 1,
                Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, null);
        fillBox(lvl, -3, Y + 17, -2, -2, Y + 17, 1, Blocks.AIR);
        buildGrandStairs(lvl, -3, Y + 10, 3, 0, -1, 7, 0, 1,
                Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, null);
        buildPillar(lvl, 0, Y + 24, Y + 30, 0, Blocks.GOLD_BLOCK, Blocks.SEA_LANTERN);

        // 5) 4 Floating Lantern Shrine Semi-Mids (d = 50)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int sx = (int) Math.round(Math.cos(a) * 50.0);
            int sz = (int) Math.round(Math.sin(a) * 50.0);
            buildSculptedIsland(lvl, sx, Y + 2, sz, 5.5, 11, 460 + i, new IslandPalette(
                    Blocks.MOSS_BLOCK, Blocks.GRASS_BLOCK, Blocks.DIRT,
                    Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, null, 0, 0, false
            ));
            buildPillar(lvl, sx - 2, Y + 3, Y + 7, sz, Blocks.RED_NETHER_BRICKS, Blocks.GOLD_BLOCK);
            buildPillar(lvl, sx + 2, Y + 3, Y + 7, sz, Blocks.RED_NETHER_BRICKS, Blocks.GOLD_BLOCK);
            fillBox(lvl, sx - 3, Y + 8, sz, sx + 3, Y + 8, sz, Blocks.DARK_PRISMARINE);
            setState(lvl, sx, Y + 7, sz, hangingLantern(Blocks.LANTERN));
        }

        // 6) 12 Sculpted Starter Mountain Peaks (Large 12P — d = 76)
        for (int i = 0; i < 12; i++) {
            double a = (i / 12.0) * Math.PI * 2.0;
            int ix = (int) Math.round(Math.cos(a) * 76.0);
            int iz = (int) Math.round(Math.sin(a) * 76.0);
            double dirX = Math.cos(a);
            double dirZ = Math.sin(a);
            buildSculptedIsland(lvl, ix, Y + 2, iz, 7.8, 16, 480 + i * 5, new IslandPalette(
                    Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT,
                    Blocks.STONE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.EMERALD_ORE,
                    dirX, dirZ, true
            ));
            int tx = ix + (int) Math.round(dirX * 3.0);
            int tz = iz + (int) Math.round(dirZ * 3.0);
            buildTree(lvl, tx, Y + 5, tz, Blocks.DARK_OAK_LOG,
                    (i % 2 == 0) ? Blocks.CHERRY_LEAVES : Blocks.AZALEA_LEAVES, Blocks.OAK_LEAVES, 5, 2, 510 + i);
        }
    }

    // =========================================================================
    // MAP 5: MEGA (16 PLAYERS) — AETHERIUM COLOSSUS
    // =========================================================================
    public static void buildMegaAetherium(ServerLevel lvl) {
        int Y = SkyWarsArenaBuilder.MAIN_ISLAND_Y;

        // 1) Outer Octagonal Sky-Dock Ring (r = 28.5..41.8, Y)
        fillRing(lvl, 0, Y, 0, 28.5, 41.5, Blocks.QUARTZ_BRICKS);
        fillRing(lvl, 0, Y - 1, 0, 29.0, 41.0, Blocks.CALCITE);
        fillRing(lvl, 0, Y - 2, 0, 31.0, 39.0, Blocks.DEEPSLATE_BRICKS);
        fillRing(lvl, 0, Y, 0, 39.8, 41.8, Blocks.GOLD_BLOCK);
        fillRing(lvl, 0, Y, 0, 28.5, 30.2, Blocks.LAPIS_BLOCK);

        // 8 Open Sky-Docking Piers jutting outward toward the 8 Ring-Mid Sanctums
        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0;
            double dx = Math.cos(a);
            double dz = Math.sin(a);
            double px = -dz;
            double pz = dx;
            for (int r = 39; r <= 44; r++) {
                for (int w = -2; w <= 2; w++) {
                    int x = (int) Math.round(dx * r + px * w);
                    int z = (int) Math.round(dz * r + pz * w);
                    setBlock(lvl, x, Y, z, Math.abs(w) == 2 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_STONE);
                    setBlock(lvl, x, Y - 1, z, Blocks.DEEPSLATE_BRICKS);
                }
            }
            setBlock(lvl, (int) Math.round(dx * 43.0), Y, (int) Math.round(dz * 43.0), Blocks.SEA_LANTERN);
        }

        // 2) Central Core Combat Plaza (r = 0..17, Y + 2)
        buildSculptedIsland(lvl, 0, Y + 1, 0, 17.5, 16, 601, new IslandPalette(
                Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.QUARTZ_BLOCK,
                Blocks.DEEPSLATE_BRICKS, Blocks.STONE_BRICKS, Blocks.OBSIDIAN, null, 0, 0, false
        ));
        fillCyl(lvl, 0, Y + 2, Y + 2, 0, 17.0, Blocks.QUARTZ_BRICKS);
        fillRing(lvl, 0, Y + 2, 0, 15.2, 17.2, Blocks.GOLD_BLOCK);
        fillRing(lvl, 0, Y + 2, 0, 8.0, 9.6, Blocks.AMETHYST_BLOCK);
        fillCyl(lvl, 0, Y + 2, Y + 2, 0, 4.2, Blocks.SEA_LANTERN);

        // 4 Wide Main Bridges linking Outer Sky-Dock Ring (r=29, Y) <-> Central Plaza (r=17, Y+2)
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2.0;
            drawBridge(lvl, Math.cos(a) * 29.0, Y, Math.sin(a) * 29.0,
                    Math.cos(a) * 16.5, Y + 2, Math.sin(a) * 16.5, 2.5,
                    (t, w) -> Math.abs(w) > 2.0 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BRICKS,
                    null, 0.8);
        }

        // 3) Elevated Sanctuary Crown Ring (r = 17..22.6, Y + 9) + 4 Diagonal Sky-Ramps + 4 Obelisk Pylons
        fillRing(lvl, 0, Y + 9, 0, 17.0, 22.5, Blocks.QUARTZ_BLOCK);
        fillRing(lvl, 0, Y + 9, 0, 17.0, 18.2, Blocks.GOLD_BLOCK);
        fillRing(lvl, 0, Y + 9, 0, 21.4, 22.6, Blocks.LAPIS_BLOCK);
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            double dx = Math.cos(a);
            double dz = Math.sin(a);
            drawBridge(lvl, dx * 34.0, Y, dz * 34.0, dx * 21.0, Y + 9, dz * 21.0, 2.0,
                    (t, w) -> Math.abs(w) > 1.5 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_STONE,
                    null, 1.0);

            // Soaring Floating Aetherium Obelisk Pylon (Y + 15..Y + 30) + Energy Beam to Crystal Spire
            int ox = (int) Math.round(dx * 25.0);
            int oz = (int) Math.round(dz * 25.0);
            for (int py = 0; py < 16; py++) {
                double r = py < 3 ? py * 0.6 : (py > 12 ? (15 - py) * 0.6 : 1.8);
                Block obBlk = (py % 4 == 0) ? Blocks.GOLD_BLOCK : ((py % 2 == 0) ? Blocks.QUARTZ_BLOCK : Blocks.AMETHYST_BLOCK);
                fillCyl(lvl, ox, Y + 15 + py, Y + 15 + py, oz, r, obBlk);
            }
            for (int s = 0; s <= 20; s++) {
                double t = s / 20.0;
                setBlock(lvl, (int) Math.round(ox * (1.0 - t)), (int) Math.round((Y + 25) + t * 8.0),
                        (int) Math.round(oz * (1.0 - t)), AMETHYST_GLASS);
            }
        }

        // 4) Chain-Suspended Reactor Undercroft (r = 0..13, Y - 8) + 4 Walkable Tangential Grand Staircases
        fillCyl(lvl, 0, Y - 8, Y - 8, 0, 13.0, Blocks.DEEPSLATE_TILES);
        fillRing(lvl, 0, Y - 8, 0, 11.5, 13.2, Blocks.GOLD_BLOCK);
        fillRing(lvl, 0, Y - 8, 0, 4.5, 5.8, CYAN_GLASS);
        setBlock(lvl, 0, Y - 7, 0, Blocks.ENCHANTING_TABLE);
        setBlock(lvl, 3, Y - 7, 0, Blocks.ANVIL);
        setBlock(lvl, -3, Y - 7, 0, Blocks.ENDER_CHEST);
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int cx = (int) Math.round(Math.cos(a) * 11.0);
            int cz = (int) Math.round(Math.sin(a) * 11.0);
            for (int cy = Y - 7; cy <= Y + 1; cy++) {
                setBlock(lvl, cx, cy, cz, Blocks.IRON_CHAIN);
            }
        }
        int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : cardinals) {
            int dx = d[0], dz = d[1];
            int px = -dz, pz = dx;
            fillBox(lvl, dx * 11 + px * 4, Y - 8, dz * 11 + pz * 4,
                    dx * 15 + px * 6, Y - 8, dz * 15 + pz * 6, Blocks.QUARTZ_BRICKS);
            buildGrandStairs(lvl, dx * 14 + px * 4, Y - 8, dz * 14 + pz * 4, -px, -pz, 10, -1, 1,
                    Blocks.QUARTZ_STAIRS, Blocks.SMOOTH_QUARTZ_STAIRS, Blocks.GOLD_BLOCK, null);
        }

        // 5) Floating Hollow Aetherium Crystal Spire hovering above Central Plaza (Y + 8..Y + 36)
        for (int dy = -12; dy <= 16; dy++) {
            double r = dy < 0 ? Math.max(0.5, 4.8 * (1.0 + dy / 13.0)) : Math.max(0.5, 4.8 * (1.0 - dy / 17.0));
            Block crBlk = (Math.abs(dy) % 3 == 0) ? Blocks.AMETHYST_BLOCK
                    : ((Math.abs(dy) % 2 == 0) ? AMETHYST_GLASS : Blocks.DIAMOND_BLOCK);
            fillRing(lvl, 0, Y + 20 + dy, 0, Math.max(0.0, r - 1.2), r, crBlk);
        }
        fillCyl(lvl, 0, Y + 20, Y + 22, 0, 1.6, Blocks.SEA_LANTERN);

        // 6) 8 Ring-Mid Sanctum Islands (d = 63)
        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0;
            int sx = (int) Math.round(Math.cos(a) * 63.0);
            int sz = (int) Math.round(Math.sin(a) * 63.0);
            buildSculptedIsland(lvl, sx, Y + 1, sz, 6.0, 12, 630 + i * 5, new IslandPalette(
                    Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.SMOOTH_STONE,
                    Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.OBSIDIAN, null, 0, 0, false
            ));
            fillRing(lvl, sx, Y + 1, sz, 4.8, 6.0, Blocks.GOLD_BLOCK);
            setBlock(lvl, sx + 2, Y + 2, sz, Blocks.AMETHYST_BLOCK);
            setBlock(lvl, sx + 2, Y + 3, sz, Blocks.SEA_LANTERN);
        }

        // 7) 16 Sculpted Mega Starter Citadels (Mega 16P — d = 94)
        for (int i = 0; i < 16; i++) {
            double a = (i / 16.0) * Math.PI * 2.0 + Math.PI / 16.0;
            int ix = (int) Math.round(Math.cos(a) * 94.0);
            int iz = (int) Math.round(Math.sin(a) * 94.0);
            double dirX = Math.cos(a);
            double dirZ = Math.sin(a);
            buildSculptedIsland(lvl, ix, Y + 2, iz, 7.6, 15, 670 + i * 3, new IslandPalette(
                    Blocks.GRASS_BLOCK, Blocks.CALCITE, Blocks.DIRT,
                    Blocks.STONE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.DIAMOND_ORE,
                    dirX, dirZ, true
            ));
            int tx = ix + (int) Math.round(dirX * 3.0);
            int tz = iz + (int) Math.round(dirZ * 3.0);
            buildTree(lvl, tx, Y + 5, tz, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.OAK_LEAVES, 5, 2, 710 + i);
            int bx = ix - (int) Math.round(dirZ * 3.5);
            int bz = iz + (int) Math.round(dirX * 3.5);
            buildPillar(lvl, bx, Y + 3, Y + 6, bz, Blocks.QUARTZ_PILLAR, Blocks.AMETHYST_BLOCK);
        }
    }
}
