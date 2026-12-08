package io.github.landrcy.finlandia.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Set;

/**
 * Faithfully builds the redesigned v5.5.7 <b>Organic Alpine Sakura Sky-Hub Center Island</b>
 * from {@code finlandia_hub_redesign.html}:
 * <ul>
 *     <li><b>78×78 Rolling Organic Alpine Island</b> ({@code r=37}, craggy stalactite cliff underside
 *         with Amethyst veins, exposed mossy stone cliff faces, lush grass/moss hills, wildflowers, ZERO water)</li>
 *     <li><b>Center Spawn Compass Plaza</b> at {@code (0, cy, +4)} with live Emerald Beacon underneath,
 *         Calcite/Stone/Mossy/Emerald/Gold compass rings, N/S/E/W golden pointers &amp; 4 lantern pillars</li>
 *     <li><b>South Overlook Open-Sky 5×5 Vertical Elytra Slime Launch Pad</b> at {@code (0, EY_PAD, +21)}
 *         with guaranteed 72-block clear sky column straight up so players rocket above the Sakura canopy &amp; glide</li>
 *     <li><b>Colossal Balanced Twisting Pure-Pink Sakura World-Tree</b> on the Northern Alpine Ridge
 *         {@code (0, TY, -18)}: helical fluted S-curve 6-sided seamless bark trunk, 7 gnarled buttress roots +
 *         rootlets, Mossy Enchanting Shrine at {@code (0, SY, -10)}, 4 Mossy Boulders with tilted Amethyst Spires,
 *         3 asymmetric Leader Trunks &rarr; 16 sweeping boughs &rarr; 32 drooping secondary branches &rarr;
 *         pure-pink 3-shade Sakura parasol canopy, hanging glowing End-Rod blossom tendrils, golden chain lanterns,
 *         and fallen {@code PINK_PETALS} carpeting the hills</li>
 *     <li><b>West Guild Gazebo</b> {@code (-23, WY, +2)}, <b>East Champions Victory Podiums</b> {@code (+23, EY, +2)},
 *         4 southern pure-pink Cherry accent trees, warm path lantern posts, and winding cobblestone footpaths to
 *         all 10 outer rim Launch Pads</li>
 * </ul>
 */
public final class AlpineSakuraHubCenter {

    public static final int HUB_RAD = 37;
    public static final int SPAWN_OFFSET_X = 0;
    public static final int SPAWN_OFFSET_Z = 4;
    public static final int ELYTRA_OFFSET_X = 0;
    public static final int ELYTRA_OFFSET_Z = 21;
    public static final double ELYTRA_CLEAR_R = 4.0;
    public static final int TREE_OFFSET_X = 0;
    public static final int TREE_OFFSET_Z = -18;
    public static final int ELYTRA_LAUNCH_LIFT = 50;

    private static final Direction[] HORIZONTAL_DIRS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private AlpineSakuraHubCenter() {}

    /**
     * Exact continuous multi-octave FBM alpine heightfield matching {@code finlandia_hub_redesign.html}.
     * Coordinates {@code (rx, rz)} are relative to {@code (cx, cz)}; returns absolute world Y.
     */
    public static int hubHeight(int rx, int rz, int baseY) {
        double hills = (fbm2(rx * 0.045 + 3.1, rz * 0.045 - 1.7, 77, 3) - 0.5) * 6.8;
        double northHill = 6.2 * Math.exp(-(rx * rx + (rz + 18.0) * (rz + 18.0)) / (15.5 * 15.5));
        double westHill = 4.6 * Math.exp(-((rx + 23.0) * (rx + 23.0) + (rz - 2.0) * (rz - 2.0)) / (11.5 * 11.5));
        double eastHill = 4.6 * Math.exp(-((rx - 23.0) * (rx - 23.0) + (rz - 2.0) * (rz - 2.0)) / (11.5 * 11.5));

        double clearDist = Math.hypot(rx, rz - 4.0);
        double clearFlatten = Math.exp(-(clearDist * clearDist) / (9.5 * 9.5));
        double southDist = Math.hypot(rx, rz - 21.0);
        double southFlatten = Math.exp(-(southDist * southDist) / (8.2 * 8.2));

        double rawY = baseY + hills + northHill + westHill + eastHill;
        double wFlat = Math.min(1.0, clearFlatten + southFlatten);
        double flatTarget = (baseY * clearFlatten + (baseY + 1.0) * southFlatten)
                / Math.max(1e-5, clearFlatten + southFlatten);
        return (int) Math.round(rawY * (1.0 - wFlat) + flatTarget * wFlat);
    }

    /**
     * Builds the complete Organic Alpine Sakura Sky-Hub center island around {@code (cx, cy, cz)},
     * paints winding footpaths to all 10 rim launch pads, and returns the live South Overlook
     * {@link HubBuilder.ElytraLaunchPad}.
     */
    public static HubBuilder.ElytraLaunchPad buildCenterIsland(
            ServerLevel level,
            int cx,
            int cy,
            int cz,
            List<int[]> rimPadOffsets,
            Set<Long> dirty
    ) {
        final int eyPad = hubHeight(ELYTRA_OFFSET_X, ELYTRA_OFFSET_Z, cy);

        // 1. 78x78 Organic Rolling Alpine Terrain + Craggy Stalactite Underside (ZERO water!)
        for (int rx = -42; rx <= 42; rx++) {
            for (int rz = -42; rz <= 42; rz++) {
                double d = Math.hypot(rx, rz);
                double ang = Math.atan2(rz, rx);
                double rimNoise = (fbm2(rx * 0.08 + 5.0, rz * 0.08 - 3.0, 202, 2) - 0.5) * 6.5
                        + Math.sin(ang * 4.0 + 0.8) * 2.2;
                double effR = HUB_RAD + rimNoise;
                if (d > effR) continue;

                double norm = d / effR;
                int surfY = hubHeight(rx, rz, cy);
                double spire = Math.pow(vnoise2(rx * 0.16, rz * 0.16, 211), 1.4);
                int depth = Math.max(3, (int) Math.round(35.0 * Math.pow(Math.max(0.0, 1.0 - norm * norm), 0.7) * (0.65 + spire * 0.72)));

                int slope = Math.max(
                        Math.abs(hubHeight(rx + 1, rz, cy) - surfY),
                        Math.abs(hubHeight(rx, rz + 1, cy) - surfY)
                );
                for (int dy = 0; dy < depth; dy++) {
                    int y = surfY - dy;
                    Block blk;
                    if (dy == 0) {
                        if (slope >= 2 || norm > 0.90) {
                            blk = hash2(rx, rz, 219) < 0.40 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE;
                        } else {
                            blk = hash2(rx, rz, 221) < 0.25 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                        }
                    } else if (dy <= 2) {
                        blk = (slope >= 2) ? Blocks.STONE : Blocks.DIRT;
                    } else if (dy > depth * 0.6) {
                        blk = hash3(rx, y, rz, 225) < 0.30 ? Blocks.TUFF : Blocks.DEEPSLATE;
                    } else {
                        blk = hash3(rx, y, rz, 229) < 0.28 ? Blocks.ANDESITE : Blocks.STONE;
                    }
                    if (dy > 6 && dy < depth - 3 && norm > 0.65 && hash3(rx, y, rz, 233) < 0.022) {
                        blk = Blocks.AMETHYST_BLOCK;
                    }
                    put(level, cx + rx, y, cz + rz, blk.defaultBlockState(), dirty);
                }

                // Natural wildflowers & short grass on open grassy slopes
                if (slope <= 1 && norm < 0.86 && d > 11.0 && rz > -10 && hash2(rx, rz, 241) < 0.09) {
                    BlockState surf = level.getBlockState(new BlockPos(cx + rx, surfY, cz + rz));
                    if (surf.is(Blocks.GRASS_BLOCK) || surf.is(Blocks.MOSS_BLOCK)) {
                        double fh = hash2(rx, rz, 247);
                        Block plant = fh < 0.62 ? Blocks.SHORT_GRASS : (fh < 0.82 ? Blocks.DANDELION : Blocks.PINK_TULIP);
                        put(level, cx + rx, surfY + 1, cz + rz, plant.defaultBlockState(), dirty);
                    }
                }
            }
        }

        // 2. Winding Cobblestone & Andesite Hillside Footpaths from Center Spawn to landmarks & ALL 10 rim Launch Pads!
        paintWindingPath(level, cx, cy, cz, new int[][]{{0, 4}, {0, -3}, {0, -10}}, 2.0, 301, dirty);      // -> North Sakura Shrine
        paintWindingPath(level, cx, cy, cz, new int[][]{{0, 4}, {0, 12}, {0, 17}}, 2.1, 309, dirty);      // -> South Elytra Pad
        paintWindingPath(level, cx, cy, cz, new int[][]{{0, 4}, {-11, 3}, {-22, 2}}, 1.8, 303, dirty);    // -> West Gazebo
        paintWindingPath(level, cx, cy, cz, new int[][]{{0, 4}, {11, 3}, {22, 2}}, 1.8, 304, dirty);      // -> East Champions Ridge
        for (int i = 0; i < rimPadOffsets.size(); i++) {
            int[] pad = rimPadOffsets.get(i);
            int px = pad[0], pz = pad[1];
            // Route northern pads smoothly around the Sakura trunk so paths never slice through the roots!
            if (pz < -22) {
                int sideX = px >= 0 ? 15 : -15;
                paintWindingPath(level, cx, cy, cz,
                        new int[][]{{0, 4}, {sideX, -4}, {sideX + (px >= 0 ? 4 : -4), -17}, {px, pz}},
                        1.6, 320 + i * 7, dirty);
            } else {
                int midX = (int) Math.round(px * 0.55);
                int midZ = (int) Math.round(4 + (pz - 4) * 0.55);
                paintWindingPath(level, cx, cy, cz, new int[][]{{0, 4}, {midX, midZ}, {px, pz}}, 1.6, 320 + i * 7, dirty);
            }
        }

        // 3. Center Spawn Compass Plaza at (0, cy, +4)
        int sx = cx + SPAWN_OFFSET_X;
        int sz = cz + SPAWN_OFFSET_Z;
        fillCyl(level, sx, cy - 2, cy - 1, sz, 6.4, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), dirty);
        fillCyl(level, sx, cy, cy, sz, 6.3, Blocks.CALCITE.defaultBlockState(), dirty);
        fillRing(level, sx, cy, sz, 5.3, 6.5, Blocks.STONE_BRICKS.defaultBlockState(), dirty);
        fillRing(level, sx, cy, sz, 3.3, 4.3, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), dirty);
        fillRing(level, sx, cy, sz, 2.0, 3.0, Blocks.EMERALD_BLOCK.defaultBlockState(), dirty);
        fillCyl(level, sx, cy, cy, sz, 1.4, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
        for (int[] dir : new int[][]{{0, -1}, {0, 1}, {1, 0}, {-1, 0}}) {
            for (int k = 2; k <= 5; k++) {
                put(level, sx + dir[0] * k, cy, sz + dir[1] * k,
                        (k == 5 ? Blocks.GOLD_BLOCK : Blocks.STONE_BRICKS).defaultBlockState(), dirty);
            }
        }
        fillCyl(level, sx, cy + 1, cy + 8, sz, 6.4, Blocks.AIR.defaultBlockState(), dirty);
        for (int[] co : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            setWall(level, new BlockPos(sx + co[0], cy + 1, sz + co[1]), Blocks.STONE_BRICK_WALL);
            setBlock(level, new BlockPos(sx + co[0], cy + 2, sz + co[1]), Blocks.LANTERN.defaultBlockState());
        }

        // 4. South Overlook Open-Sky 5x5 Vertical Elytra Slime Launch Pad at (0, eyPad, +21)
        int ex = cx + ELYTRA_OFFSET_X;
        int ez = cz + ELYTRA_OFFSET_Z;
        fillCyl(level, ex, eyPad - 5, eyPad - 1, ez, 5.2, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), dirty);
        fillCyl(level, ex, eyPad, eyPad, ez, 5.2, Blocks.STONE_BRICKS.defaultBlockState(), dirty);
        fillRing(level, ex, eyPad, ez, 4.3, 5.4, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), dirty);
        fillRing(level, ex, eyPad, ez, 3.1, 4.1, Blocks.EMERALD_BLOCK.defaultBlockState(), dirty);
        fillRing(level, ex, eyPad, ez, 2.3, 3.2, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) <= 2.45) {
                    put(level, ex + dx, eyPad - 1, ez + dz,
                            (dx == 0 && dz == 0 ? Blocks.SEA_LANTERN : Blocks.EMERALD_BLOCK).defaultBlockState(), dirty);
                    put(level, ex + dx, eyPad, ez + dz, Blocks.SLIME_BLOCK.defaultBlockState(), dirty);
                }
            }
        }
        fillCyl(level, ex, eyPad + 1, eyPad + 66, ez, ELYTRA_CLEAR_R + 1.2, Blocks.AIR.defaultBlockState(), dirty);
        for (int[] co : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            setWall(level, new BlockPos(ex + co[0], eyPad + 1, ez + co[1]), Blocks.STONE_BRICK_WALL);
            setBlock(level, new BlockPos(ex + co[0], eyPad + 2, ez + co[1]), Blocks.GOLD_BLOCK.defaultBlockState());
            setBlock(level, new BlockPos(ex + co[0], eyPad + 3, ez + co[1]), Blocks.SEA_LANTERN.defaultBlockState());
        }

        // 5. Colossal Balanced Twisting Pure-Pink Sakura World-Tree on North Alpine Ridge (0, ty, -18)
        buildGiantSakuraWorldTree(level, cx, cy, cz, eyPad, dirty);

        // 6. West Guild Gazebo (-23, WY, +2) — 100% 6-sided Dark Oak Wood posts & striped Red/White awning!
        int wy = hubHeight(-23, 2, cy);
        for (int gx : new int[]{-25, -20}) {
            for (int gz : new int[]{0, 5}) {
                int py = hubHeight(gx, gz, cy);
                for (int y = py - 2; y <= wy + 5; y++) {
                    put(level, cx + gx, y, cz + gz,
                            (y <= wy ? Blocks.STONE_BRICKS : Blocks.DARK_OAK_WOOD).defaultBlockState(), dirty);
                }
            }
        }
        fillBox(level, cx - 25, wy, cz, cx - 20, wy, cz + 5, Blocks.SPRUCE_PLANKS.defaultBlockState(), dirty);
        fillBox(level, cx - 24, wy + 1, cz + 1, cx - 21, wy + 4, cz + 4, Blocks.AIR.defaultBlockState(), dirty);
        BlockState darkOakBotSlab = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int gz = -1; gz <= 6; gz++) {
            put(level, cx - 26, wy + 5, cz + gz, Blocks.WOOL.red().defaultBlockState(), dirty);
            put(level, cx - 19, wy + 5, cz + gz, Blocks.WOOL.red().defaultBlockState(), dirty);
            put(level, cx - 25, wy + 6, cz + gz, Blocks.WOOL.white().defaultBlockState(), dirty);
            put(level, cx - 20, wy + 6, cz + gz, Blocks.WOOL.white().defaultBlockState(), dirty);
            fillBox(level, cx - 24, wy + 7, cz + gz, cx - 21, wy + 7, cz + gz, darkOakBotSlab, dirty);
        }
        setBlock(level, new BlockPos(cx - 23, wy + 1, cz + 2), Blocks.BARREL.defaultBlockState());
        setBlock(level, new BlockPos(cx - 22, wy + 1, cz + 2), Blocks.CHEST.defaultBlockState());
        setBlock(level, new BlockPos(cx - 23, wy + 1, cz + 4), Blocks.ANVIL.defaultBlockState());
        setBlock(level, new BlockPos(cx - 22, wy + 6, cz + 3),
                Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 7. East Champions Rocky Ridge (+23, EY, +2) — 1st Gold, 2nd Iron, 3rd Copper Victory Podiums!
        int ey = hubHeight(23, 2, cy);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int ty = hubHeight(23 + dx, 2 + dz, cy);
                for (int y = Math.min(ty - 1, ey - 3); y <= ey; y++) {
                    put(level, cx + 23 + dx, y, cz + 2 + dz,
                            (y == ey ? Blocks.QUARTZ_BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), dirty);
                }
                for (int h = 1; h <= 5; h++) {
                    put(level, cx + 23 + dx, ey + h, cz + 2 + dz, Blocks.AIR.defaultBlockState(), dirty);
                }
            }
        }
        fillBox(level, cx + 22, ey + 1, cz + 1, cx + 24, ey + 3, cz + 3, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
        setBlock(level, new BlockPos(cx + 23, ey + 4, cz + 2), Blocks.SEA_LANTERN.defaultBlockState());
        fillBox(level, cx + 22, ey + 1, cz - 2, cx + 24, ey + 2, cz, Blocks.IRON_BLOCK.defaultBlockState(), dirty);
        setBlock(level, new BlockPos(cx + 23, ey + 3, cz - 1), Blocks.LANTERN.defaultBlockState());
        fillBox(level, cx + 22, ey + 1, cz + 4, cx + 24, ey + 1, cz + 6,
                Blocks.CUT_COPPER.waxed().unaffected().defaultBlockState(), dirty);
        setBlock(level, new BlockPos(cx + 23, ey + 2, cz + 5), Blocks.LANTERN.defaultBlockState());

        // 8. 4 Smaller Pure-Pink Cherry Accent Trees framing the Southern Overlook cleanly clear of all rim Launch Pads!
        buildCherryAccentTree(level, cx - 15, hubHeight(-15, 20, cy) + 1, cz + 20, 6, 3.1, 151, dirty);
        buildCherryAccentTree(level, cx + 15, hubHeight(15, 20, cy) + 1, cz + 20, 6, 3.1, 161, dirty);
        buildCherryAccentTree(level, cx - 11, hubHeight(-11, 13, cy) + 1, cz + 13, 5, 2.7, 171, dirty);
        buildCherryAccentTree(level, cx + 11, hubHeight(11, 13, cy) + 1, cz + 13, 5, 2.7, 181, dirty);

        // 9. Warm Path Lantern Posts along the rolling hills (6-sided Dark Oak Bark fence post)
        for (int[] lp : new int[][]{{-5, 13}, {5, 13}, {-14, 9}, {14, 9}, {-13, -4}, {13, -4}}) {
            int ly = hubHeight(lp[0], lp[1], cy);
            setWall(level, new BlockPos(cx + lp[0], ly + 1, cz + lp[1]), Blocks.STONE_BRICK_WALL);
            setBlock(level, new BlockPos(cx + lp[0], ly + 2, cz + lp[1]), Blocks.DARK_OAK_FENCE.defaultBlockState());
            setBlock(level, new BlockPos(cx + lp[0], ly + 3, cz + lp[1]), Blocks.LANTERN.defaultBlockState());
        }

        // 10. Final hard guarantee: South Overlook Open-Sky Elytra Launch Column is 100% open to sky!
        fillCyl(level, ex, eyPad + 1, eyPad + 72, ez, ELYTRA_CLEAR_R - 0.1, Blocks.AIR.defaultBlockState(), dirty);

        BlockPos elytraCenter = new BlockPos(ex, eyPad, ez);
        AABB elytraTrigger = new AABB(ex - 2.3, eyPad + 0.4, ez - 2.3, ex + 3.3, eyPad + 2.6, ez + 3.3);
        return new HubBuilder.ElytraLaunchPad(elytraCenter, elytraTrigger, eyPad + ELYTRA_LAUNCH_LIFT);
    }

    /**
     * Builds the flush live Emerald Beacon medallion + v5.5.7 {@code CHERRY_WOOD} upgrade marker
     * directly beneath the Center Spawn Compass Plaza at {@code (cx, cy, cz + 4)}.
     */
    public static void buildSpawnCompassBeacon(ServerLevel level, int cx, int cy, int cz) {
        int sx = cx + SPAWN_OFFSET_X;
        int sz = cz + SPAWN_OFFSET_Z;
        // v5.5.7 Alpine Sakura center marker at cy-4 + v5.6.3 Redesigned Outer Islands marker at cy-5
        setBlock(level, new BlockPos(sx, cy - 5, sz), Blocks.CHERRY_PLANKS.defaultBlockState());
        setBlock(level, new BlockPos(sx, cy - 4, sz), Blocks.CHERRY_WOOD.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean center = (dx == 0 && dz == 0);
                setBlock(level, new BlockPos(sx + dx, cy - 3, sz + dz), Blocks.EMERALD_BLOCK.defaultBlockState());
                setBlock(level, new BlockPos(sx + dx, cy - 2, sz + dz),
                        (center ? Blocks.BEACON : Blocks.QUARTZ_BLOCK).defaultBlockState());
                setBlock(level, new BlockPos(sx + dx, cy - 1, sz + dz),
                        (center ? Blocks.STAINED_GLASS.lightBlue() : Blocks.SMOOTH_QUARTZ).defaultBlockState());
                if (center) {
                    setBlock(level, new BlockPos(sx, cy, sz), Blocks.STAINED_GLASS.lightBlue().defaultBlockState());
                }
            }
        }
        // Guarantee unobstructed beacon sky shaft straight up from the Spawn Compass Plaza
        for (int dy = 1; dy <= 72; dy++) {
            BlockPos p = new BlockPos(sx, cy + dy, sz);
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && !st.is(Blocks.STAINED_GLASS.pink())) {
                setBlock(level, p, (dy <= 12) ? Blocks.AIR.defaultBlockState() : Blocks.STAINED_GLASS.pink().defaultBlockState());
            }
        }
    }

    // =========================================================================
    // COLOSSAL BALANCED TWISTING PURE-PINK SAKURA WORLD-TREE
    // =========================================================================

    private static boolean inElytraSky(int cx, int cz, int eyPad, double wx, double wy, double wz) {
        return wy > eyPad && Math.hypot(wx - (cx + ELYTRA_OFFSET_X), wz - (cz + ELYTRA_OFFSET_Z)) <= ELYTRA_CLEAR_R;
    }

    private record BoughSpec(double t, double ang, double len, double rise, double droop, double padR) {}

    private record LeaderSpec(
            double sx, double sy, double sz,
            double cx, double cy, double cz,
            double ex, double ey, double ez,
            double r0, double r1,
            double padR, double padH,
            int seed,
            List<BoughSpec> boughs
    ) {}

    private static void buildGiantSakuraWorldTree(
            ServerLevel level, int cx, int cy, int cz, int eyPad, Set<Long> dirty
    ) {
        final int tx = cx + TREE_OFFSET_X;
        final int tz = cz + TREE_OFFSET_Z;
        final int ty = hubHeight(TREE_OFFSET_X, TREE_OFFSET_Z, cy);

        // 1. Sculpted Mossy Boulders & Faceted Tilted Amethyst Spires framing the Northern Ridge (safely clear of NNE/NNW pads!)
        double[][] spireSpecs = {
                {-12, -4, -4.2, -2.2},
                { 12, -4,  4.2, -2.2},
                { -3, -8, -1.6, -3.2},
                {  3, -8,  1.6, -3.2}
        };
        for (double[] sp : spireSpecs) {
            int bx = tx + (int) sp[0];
            int bz = tz + (int) sp[1];
            int by = hubHeight(bx - cx, bz - cz, cy);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dy = -2; dy <= 3; dy++) {
                        if (Math.hypot(dx / 3.2, Math.hypot(dy / 2.8, dz / 3.2))
                                + (hash3(bx + dx, by + dy, bz + dz, 701) - 0.5) * 0.25 <= 1.0) {
                            Block b = dy >= 2 ? Blocks.MOSS_BLOCK
                                    : (hash3(bx + dx, by + dy, bz + dz, 703) < 0.42 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE);
                            put(level, bx + dx, by + dy, bz + dz, b.defaultBlockState(), dirty);
                        }
                    }
                }
            }
            drawOrganicTube(level, cx, cz, eyPad,
                    bx, by, bz,
                    bx + sp[2] * 0.5, by + 5.2, bz + sp[3] * 0.5,
                    bx + sp[2], by + 10.2, bz + sp[3],
                    1.35, 0.35, 18, false,
                    (wx, wy, wz, t) -> (t > 0.84 ? Blocks.SEA_LANTERN : Blocks.AMETHYST_BLOCK).defaultBlockState(),
                    dirty);
        }

        // 2. Graceful Tapered Helical Fluted 3D S-Curve Main Trunk (100% 6-sided seamless bark!)
        final int trunkSteps = 54;
        for (int i = 0; i <= trunkSteps; i++) {
            double t = i / (double) trunkSteps;
            double px = tx + Math.sin(t * Math.PI * 1.45) * 3.8 - t * 1.1;
            double py = ty - 2.0 + t * 23.5;
            double pz = tz + Math.sin(t * Math.PI * 1.15 + 0.7) * 2.6 - Math.sin(t * Math.PI) * 1.2;
            double r = 3.55 * Math.pow(1.0 - t, 1.8) + 1.85 + Math.max(0.0, t - 0.75) * 1.8;
            int ir = (int) Math.ceil(r + 1.2);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        double d = Math.hypot(dx, dz);
                        double ang = Math.atan2(dz, dx);
                        double twistWave = Math.sin(ang * 5.0 + t * Math.PI * 3.6);
                        double fluteR = r * (1.0 + 0.17 * twistWave);
                        if (Math.hypot(d, dy * 1.4) > fluteR) continue;
                        int bx = (int) Math.round(px + dx);
                        int by = (int) Math.round(py + dy);
                        int bz = (int) Math.round(pz + dz);
                        boolean isDeepCrease = (twistWave < -0.22) || (t < 0.20 && dz < 0);
                        boolean isMoss = t < 0.14 && d > fluteR - 1.1 && hash3(bx, by, bz, 721) < 0.26;
                        Block blk = isMoss ? Blocks.MOSS_BLOCK
                                : (isDeepCrease ? Blocks.DARK_OAK_WOOD : Blocks.CHERRY_WOOD);
                        put(level, bx, by, bz, blk.defaultBlockState(), dirty);
                    }
                }
            }
        }
        double forkX = tx + Math.sin(Math.PI * 1.45) * 3.8 - 1.1;
        double forkY = ty - 2.0 + 23.5;
        double forkZ = tz + Math.sin(Math.PI * 1.15 + 0.7) * 2.6;

        // 3. 7 Long Gnarled Buttress Roots + Forking Rootlets gripping the Northern Ridge!
        double[] rootAngles = {-2.65, -1.95, -1.15, -0.35, 0.42, 1.08, 2.08};
        for (int i = 0; i < rootAngles.length; i++) {
            double a = rootAngles[i];
            double len = 10.0 + (i % 3) * 2.2;
            double rx1 = tx + Math.cos(a) * len;
            double rz1 = tz + Math.sin(a) * len;
            double ry1 = hubHeight((int) Math.round(rx1 - cx), (int) Math.round(rz1 - cz), cy) - 1.0;
            double twistA = a + ((i & 1) == 0 ? 0.24 : -0.24);
            double rcx = tx + Math.cos(twistA) * (len * 0.48);
            double rcz = tz + Math.sin(twistA) * (len * 0.48);
            double rcy = Math.max(ty + 2.2, ry1 + 4.8);
            drawOrganicTube(level, cx, cz, eyPad,
                    tx + Math.cos(a) * 2.2, ty + 5.8, tz + Math.sin(a) * 2.2,
                    rcx, rcy, rcz,
                    rx1, ry1, rz1,
                    1.45, 0.52, 26, true,
                    (wx, wy, wz, t) -> (t < 0.36 || wy < ty + 1.5 ? Blocks.DARK_OAK_WOOD : Blocks.CHERRY_WOOD).defaultBlockState(),
                    dirty);

            double a2 = a + ((i & 1) == 0 ? -0.36 : 0.36);
            double rx2 = tx + Math.cos(a2) * (len + 2.4);
            double rz2 = tz + Math.sin(a2) * (len + 2.4);
            double ry2 = hubHeight((int) Math.round(rx2 - cx), (int) Math.round(rz2 - cz), cy) - 1.0;
            drawOrganicTube(level, cx, cz, eyPad,
                    rcx, rcy - 1.0, rcz,
                    (rcx + rx2) * 0.5, Math.max(ry2 + 1.8, rcy - 2.0), (rcz + rz2) * 0.5,
                    rx2, ry2, rz2,
                    0.82, 0.38, 16, true,
                    (wx, wy, wz, t) -> Blocks.DARK_OAK_WOOD.defaultBlockState(),
                    dirty);
        }

        // Mossy Enchanting Shrine nestled between the south-facing roots at (0, sy, -10)
        int shrineY = hubHeight(0, -10, cy);
        fillCyl(level, cx, shrineY, shrineY, cz - 10, 3.2, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), dirty);
        fillRing(level, cx, shrineY, cz - 10, 2.3, 3.3, Blocks.STONE_BRICKS.defaultBlockState(), dirty);
        fillCyl(level, cx, shrineY + 1, shrineY + 4, cz - 10, 2.6, Blocks.AIR.defaultBlockState(), dirty);
        setBlock(level, new BlockPos(cx, shrineY + 1, cz - 10), Blocks.ENCHANTING_TABLE.defaultBlockState());
        setBlock(level, new BlockPos(cx - 2, shrineY + 1, cz - 11), Blocks.LANTERN.defaultBlockState());
        setBlock(level, new BlockPos(cx + 2, shrineY + 1, cz - 11), Blocks.LANTERN.defaultBlockState());

        // 4. 3 Massive Asymmetric Twisting Leader Trunks -> 16 Sweeping Boughs -> 32 Drooping Secondary Forks!
        List<LeaderSpec> leaders = List.of(
                // Leader 0: Towering East-Northeast Sunlit Crown Leader
                new LeaderSpec(
                        forkX + 0.5, forkY - 2.0, forkZ,
                        tx + 9.0, ty + 29.5, tz - 1.5,
                        tx + 10.5, ty + 38.0, tz - 3.5,
                        1.75, 0.72, 8.6, 3.1, 810,
                        List.of(
                                new BoughSpec(0.24,  0.42, 12.6, 0.8, 2.8, 6.8),
                                new BoughSpec(0.40, -0.05, 13.8, 4.2, 2.2, 7.4),
                                new BoughSpec(0.52,  0.94, 11.8, 3.0, 2.4, 6.8),
                                new BoughSpec(0.66, -0.58, 13.0, 5.8, 1.8, 7.4),
                                new BoughSpec(0.82,  0.48, 10.5, 6.4, 1.5, 6.8),
                                new BoughSpec(0.94, -1.15,  9.5, 6.8, 1.2, 6.8)
                        )
                ),
                // Leader 1: Sweeping West-Southwest Cascading Leader
                new LeaderSpec(
                        forkX - 0.6, forkY - 3.2, forkZ + 0.6,
                        tx - 10.5, ty + 25.5, tz + 3.5,
                        tx - 14.5, ty + 32.0, tz + 5.2,
                        1.65, 0.68, 8.2, 2.9, 840,
                        List.of(
                                new BoughSpec(0.34,  2.85, 12.5, 2.8, 2.4, 7.2),
                                new BoughSpec(0.50,  2.15, 11.8, 2.2, 2.5, 6.8),
                                new BoughSpec(0.66, -2.42, 12.5, 5.2, 2.0, 7.2),
                                new BoughSpec(0.82,  1.45,  9.8, 4.2, 2.0, 6.4),
                                new BoughSpec(0.94, -3.02,  9.5, 5.4, 1.6, 6.6)
                        )
                ),
                // Leader 2: Sculpted North-Central Twisting Crown & Southern Framing Leader
                new LeaderSpec(
                        forkX, forkY - 1.5, forkZ - 0.6,
                        tx - 2.5, ty + 29.0, tz - 8.5,
                        tx + 1.8, ty + 36.0, tz - 11.0,
                        1.55, 0.65, 8.0, 2.9, 870,
                        List.of(
                                new BoughSpec(0.35, -1.65, 12.8, 4.2, 2.0, 7.2),
                                new BoughSpec(0.52, -2.18, 12.0, 4.8, 2.0, 6.8),
                                new BoughSpec(0.68, -0.92, 11.8, 5.4, 1.8, 6.8),
                                new BoughSpec(0.45,  1.28, 11.2, 2.4, 2.2, 6.4),
                                new BoughSpec(0.88,  1.88,  9.2, 5.8, 1.4, 6.6)
                        )
                )
        );

        BlockState hangingLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState ironChain = Blocks.IRON_CHAIN.defaultBlockState();
        BlockState cherryFence = Blocks.CHERRY_FENCE.defaultBlockState();

        for (LeaderSpec l : leaders) {
            drawOrganicTube(level, cx, cz, eyPad,
                    l.sx(), l.sy(), l.sz(), l.cx(), l.cy(), l.cz(), l.ex(), l.ey(), l.ez(),
                    l.r0(), l.r1(), 28, true,
                    (wx, wy, wz, t) -> (t < 0.28 ? Blocks.DARK_OAK_WOOD : Blocks.CHERRY_WOOD).defaultBlockState(),
                    dirty);
            buildPinkSakuraPad(level, cx, cz, eyPad, l.ex(), l.ey() + 2.2, l.ez(), l.padR(), l.padH(), l.padR(), l.seed(), true, dirty);

            for (int bi = 0; bi < l.boughs().size(); bi++) {
                BoughSpec bs = l.boughs().get(bi);
                double t = bs.t(), u = 1.0 - t;
                double bx0 = u * u * l.sx() + 2.0 * u * t * l.cx() + t * t * l.ex();
                double by0 = u * u * l.sy() + 2.0 * u * t * l.cy() + t * t * l.ey();
                double bz0 = u * u * l.sz() + 2.0 * u * t * l.cz() + t * t * l.ez();

                double midAng = bs.ang() + ((bi & 1) == 0 ? 0.16 : -0.16);
                double midX = bx0 + Math.cos(midAng) * (bs.len() * 0.56);
                double midY = by0 + bs.rise() + 2.4;
                double midZ = bz0 + Math.sin(midAng) * (bs.len() * 0.56);
                double bx1 = bx0 + Math.cos(bs.ang()) * bs.len();
                double by1 = by0 + bs.rise() - bs.droop();
                double bz1 = bz0 + Math.sin(bs.ang()) * bs.len();

                drawOrganicTube(level, cx, cz, eyPad,
                        bx0, by0, bz0, midX, midY, midZ, bx1, by1, bz1,
                        1.05, 0.45, 20, true,
                        (wx, wy, wz, kt) -> (kt < 0.30 ? Blocks.DARK_OAK_WOOD : Blocks.CHERRY_WOOD).defaultBlockState(),
                        dirty);

                buildPinkSakuraPad(level, cx, cz, eyPad, bx1, by1 + 1.8, bz1,
                        bs.padR(), 2.55, bs.padR(), l.seed() + bi * 23 + 5, true, dirty);

                for (int side : new int[]{-1, 1}) {
                    double fAng = bs.ang() + side * (0.46 + (bi & 1) * 0.08);
                    double fLen = 5.4 + (side > 0 ? 1.5 : 0.2);
                    double fx1 = midX + Math.cos(fAng) * fLen;
                    double fz1 = midZ + Math.sin(fAng) * fLen;
                    double fyPeak = midY + 2.2 + (side > 0 ? 0.9 : 0.0);
                    double fy1 = midY + 0.2 + (side > 0 ? 0.5 : -0.8);
                    drawOrganicTube(level, cx, cz, eyPad,
                            midX, midY - 0.6, midZ,
                            (midX + fx1) * 0.5, fyPeak, (midZ + fz1) * 0.5,
                            fx1, fy1, fz1,
                            0.62, 0.36, 12, false,
                            (wx, wy, wz, kt) -> Blocks.CHERRY_WOOD.defaultBlockState(),
                            dirty);
                    if (!inElytraSky(cx, cz, eyPad, fx1, fy1 - 1.0, fz1)) {
                        put(level, (int) Math.round(fx1), (int) Math.round(fy1 - 1.0), (int) Math.round(fz1), cherryFence, dirty);
                    }
                    buildPinkSakuraPad(level, cx, cz, eyPad, fx1, fy1 + 1.7, fz1,
                            bs.padR() * 0.80, 2.25, bs.padR() * 0.80,
                            l.seed() + bi * 29 + (side > 0 ? 11 : 3), true, dirty);
                }

                // Warm golden chain lanterns suspended gracefully beneath select sweeping mid-boughs
                if ((bi & 1) == 0 && !inElytraSky(cx, cz, eyPad, midX, midY - 3.0, midZ)) {
                    int lx = (int) Math.round(midX);
                    int lz = (int) Math.round(midZ);
                    int lyTop = (int) Math.round(midY - 1.0);
                    for (int k = 0; k < 3; k++) {
                        setBlock(level, new BlockPos(lx, lyTop - k, lz), ironChain);
                    }
                    setBlock(level, new BlockPos(lx, lyTop - 3, lz), hangingLantern);
                }
            }
        }

        // Lofted Sunlit Asymmetric Summit Crown Clouds bridging the 3 Leaders
        buildPinkSakuraPad(level, cx, cz, eyPad, tx + 4.5, ty + 42.5, tz - 5.5, 9.2, 3.2, 8.6, 951, false, dirty);
        buildPinkSakuraPad(level, cx, cz, eyPad, tx - 4.0, ty + 39.5, tz - 2.0, 8.4, 2.9, 8.0, 963, false, dirty);
        buildPinkSakuraPad(level, cx, cz, eyPad, tx + 1.0, ty + 44.2, tz - 4.0, 6.8, 2.6, 6.5, 977, false, dirty);

        // 5. Fallen Pink Sakura Petal Carpets scattered organically on lush grass/moss beneath the canopy!
        for (int rx = TREE_OFFSET_X - 26; rx <= TREE_OFFSET_X + 26; rx++) {
            for (int rz = TREE_OFFSET_Z - 24; rz <= TREE_OFFSET_Z + 24; rz++) {
                double d = Math.hypot(rx - TREE_OFFSET_X, rz - TREE_OFFSET_Z);
                if (d < 4.5 || d > 25.5) continue;
                if (Math.hypot(rx - SPAWN_OFFSET_X, rz - SPAWN_OFFSET_Z) < 6.8) continue;
                double density = d < 17.0 ? 0.25 : 0.12;
                if (hash2(rx, rz, 911) > density) continue;
                int gy = hubHeight(rx, rz, cy);
                BlockPos ground = new BlockPos(cx + rx, gy, cz + rz);
                BlockPos above = ground.above();
                BlockState surf = level.getBlockState(ground);
                if ((surf.is(Blocks.GRASS_BLOCK) || surf.is(Blocks.MOSS_BLOCK)) && level.getBlockState(above).isAir()) {
                    int amt = 1 + (int) Math.floor(hash2(rx, rz, 917) * 4.0);
                    Direction facing = HORIZONTAL_DIRS[(int) Math.floor(hash2(rx, rz, 919) * 4.0) & 3];
                    BlockState petals = Blocks.PINK_PETALS.defaultBlockState()
                            .setValue(FlowerBedBlock.AMOUNT, Math.min(4, Math.max(1, amt)))
                            .setValue(FlowerBedBlock.FACING, facing);
                    put(level, cx + rx, gy + 1, cz + rz, petals, dirty);
                }
            }
        }
    }

    @FunctionalInterface
    private interface TubeBlockFn {
        BlockState stateAt(int wx, int wy, int wz, double t);
    }

    private static void drawOrganicTube(
            ServerLevel level, int cx, int cz, int eyPad,
            double x0, double y0, double z0,
            double ctrlX, double ctrlY, double ctrlZ,
            double x1, double y1, double z1,
            double r0, double r1,
            int steps, boolean smoothTop,
            TubeBlockFn blkFn,
            Set<Long> dirty
    ) {
        BlockState cherrySlab = Blocks.CHERRY_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState darkOakSlab = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double u = 1.0 - t;
            double px = u * u * x0 + 2.0 * u * t * ctrlX + t * t * x1;
            double py = u * u * y0 + 2.0 * u * t * ctrlY + t * t * y1;
            double pz = u * u * z0 + 2.0 * u * t * ctrlZ + t * t * z1;
            double rad = r0 + (r1 - r0) * t;
            int ir = (int) Math.ceil(rad);
            double radSq = rad * rad + 0.24;
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dy = -ir; dy <= ir; dy++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= radSq) {
                            int bx = (int) Math.round(px + dx);
                            int by = (int) Math.round(py + dy);
                            int bz = (int) Math.round(pz + dz);
                            if (inElytraSky(cx, cz, eyPad, bx, by, bz)) continue;
                            put(level, bx, by, bz, blkFn.stateAt(bx, by, bz, t), dirty);
                        }
                    }
                }
            }
            if (smoothTop && i > 2 && i < steps - 1 && (i % 3 == 0)) {
                int topY = (int) Math.round(py + rad + 0.35);
                int sx = (int) Math.round(px);
                int sz = (int) Math.round(pz);
                if (!inElytraSky(cx, cz, eyPad, sx, topY, sz)
                        && level.getBlockState(new BlockPos(sx, topY, sz)).isAir()
                        && !level.getBlockState(new BlockPos(sx, topY - 1, sz)).isAir()) {
                    BlockState base = blkFn.stateAt(sx, topY, sz, t);
                    put(level, sx, topY, sz, base.is(Blocks.DARK_OAK_WOOD) ? darkOakSlab : cherrySlab, dirty);
                }
            }
        }
    }

    private static void buildPinkSakuraPad(
            ServerLevel level, int cx, int cz, int eyPad,
            double padX, double padY, double padZ,
            double rx, double ry, double rz,
            int seed, boolean addTips,
            Set<Long> dirty
    ) {
        BlockState cherryLeaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState pinkGlass = Blocks.STAINED_GLASS.pink().defaultBlockState();
        BlockState magentaGlass = Blocks.STAINED_GLASS.magenta().defaultBlockState();
        BlockState endRodDown = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN);

        int ix = (int) Math.ceil(rx + 1.0);
        int iy = (int) Math.ceil(ry + 1.0);
        int iz = (int) Math.ceil(rz + 1.0);
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int dx = -ix; dx <= ix; dx++) {
            for (int dy = -iy; dy <= iy; dy++) {
                for (int dz = -iz; dz <= iz; dz++) {
                    double yStretch = dy < 0 ? ry * 0.68 : ry;
                    double nd = Math.sqrt((dx / rx) * (dx / rx) + (dy / yStretch) * (dy / yStretch) + (dz / rz) * (dz / rz));
                    int x = (int) Math.round(padX + dx);
                    int y = (int) Math.round(padY + dy);
                    int z = (int) Math.round(padZ + dz);
                    double fuzz = (hash3(x, y, z, seed) - 0.5) * 0.34;
                    if (nd + fuzz <= 1.0) {
                        if (inElytraSky(cx, cz, eyPad, x, y, z)) continue;
                        if (level.getBlockState(probe.set(x, y, z)).isAir()) {
                            double ny = dy / Math.max(0.8, yStretch);
                            double n = (hash3(x, y, z, seed + 17) - 0.5) * 0.36;
                            double v = ny + n;
                            BlockState chosen = cherryLeaves;
                            if (v < -0.22 && hash3(x, y, z, seed + 31) < 0.22) {
                                chosen = magentaGlass;
                            } else if (v > 0.30 && hash3(x, y, z, seed + 37) < 0.20) {
                                chosen = pinkGlass;
                            }
                            put(level, x, y, z, chosen, dirty);
                        }
                    }
                }
            }
        }

        if (addTips) {
            for (int i = 0; i < 6; i++) {
                double a = hash2(i, seed, 51) * Math.PI * 2.0;
                double r = (0.58 + hash2(i, seed, 53) * 0.36) * rx;
                int vx = (int) Math.round(padX + Math.cos(a) * r);
                int vz = (int) Math.round(padZ + Math.sin(a) * r);
                if (inElytraSky(cx, cz, eyPad, vx, padY, vz)) continue;
                int len = 1 + (int) Math.floor(hash2(i, seed, 59) * 4.0);
                for (int k = 0; k < len; k++) {
                    int vy = (int) Math.round(padY - ry * 0.45 - k);
                    if (level.getBlockState(probe.set(vx, vy, vz)).isAir()) {
                        boolean isTip = (k == len - 1);
                        put(level, vx, vy, vz, (isTip && (i % 3 == 0)) ? pinkGlass : cherryLeaves, dirty);
                    }
                }
            }
            if ((seed & 1) == 0) {
                double ra = hash2(seed, 19, 67) * Math.PI * 2.0;
                int rxp = (int) Math.round(padX + Math.cos(ra) * rx * 0.72);
                int rzp = (int) Math.round(padZ + Math.sin(ra) * rz * 0.72);
                if (!inElytraSky(cx, cz, eyPad, rxp, padY, rzp)) {
                    int rodLen = 2 + (Math.abs(seed) % 3);
                    for (int k = 1; k <= rodLen; k++) {
                        int ry2 = (int) Math.round(padY - ry * 0.45 - k);
                        if (level.getBlockState(probe.set(rxp, ry2, rzp)).isAir()) {
                            put(level, rxp, ry2, rzp, k == rodLen ? endRodDown : pinkGlass, dirty);
                        }
                    }
                }
            }
        }
    }

    private static void buildCherryAccentTree(
            ServerLevel level, int bx, int by, int bz, int h, double spread, int seed, Set<Long> dirty
    ) {
        BlockState wood = Blocks.CHERRY_WOOD.defaultBlockState();
        BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState pinkGlass = Blocks.STAINED_GLASS.pink().defaultBlockState();

        for (int[] ro : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            put(level, bx + ro[0], by, bz + ro[1], wood, dirty);
            put(level, bx + ro[0], by - 1, bz + ro[1], wood, dirty);
            put(level, bx + ro[0], by - 2, bz + ro[1], wood, dirty);
        }
        int tx = bx, tz = bz;
        for (int y = 0; y < h; y++) {
            put(level, tx, by + y, tz, wood, dirty);
            if (y < h / 2) put(level, tx + 1, by + y, tz, wood, dirty);
            if (y == (int) Math.floor(h * 0.45)) tx += (hash2(bx, bz, seed + 2) > 0.5 ? 1 : -1);
            if (y == (int) Math.floor(h * 0.70)) tz += (hash2(bx, bz, seed + 5) > 0.5 ? 1 : -1);
        }
        double[][] clusters = {
                {tx, by + h, tz, spread},
                {tx + 2, by + h - 1, tz + 1, spread - 0.9},
                {tx - 2, by + h - 1, tz - 1, spread - 0.9},
                {tx, by + h + 2, tz, Math.max(2.0, spread - 1.4)}
        };
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (double[] cl : clusters) {
            int cx2 = (int) cl[0], cy2 = (int) cl[1], cz2 = (int) cl[2];
            double cr = cl[3];
            int ir = (int) Math.ceil(cr);
            int dyMin = -(int) Math.ceil(cr * 0.6);
            int dyMax = (int) Math.ceil(cr * 0.7);
            for (int dy = dyMin; dy <= dyMax; dy++) {
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        double dist = Math.sqrt(dx * dx + (dy * 1.35) * (dy * 1.35) + dz * dz);
                        if (dist <= cr + (hash3(cx2 + dx, cy2 + dy, cz2 + dz, seed) - 0.5) * 0.8) {
                            if (level.getBlockState(probe.set(cx2 + dx, cy2 + dy, cz2 + dz)).isAir()) {
                                BlockState b = hash3(cx2 + dx, cy2 + dy, cz2 + dz, seed + 9) < 0.16 ? pinkGlass : leaves;
                                put(level, cx2 + dx, cy2 + dy, cz2 + dz, b, dirty);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void paintWindingPath(
            ServerLevel level, int cx, int cy, int cz,
            int[][] pts, double halfW, int seed, Set<Long> dirty
    ) {
        int iHalf = (int) Math.ceil(halfW);
        double maxSq = halfW * halfW + 0.5;
        for (int i = 0; i < pts.length - 1; i++) {
            double x0 = pts[i][0], z0 = pts[i][1];
            double x1 = pts[i + 1][0], z1 = pts[i + 1][1];
            double len = Math.hypot(x1 - x0, z1 - z0);
            int steps = Math.max(1, (int) Math.ceil(len * 2.5));
            for (int s = 0; s <= steps; s++) {
                double t = s / (double) steps;
                double px = x0 + (x1 - x0) * t;
                double pz = z0 + (z1 - z0) * t;
                for (int dx = -iHalf; dx <= iHalf; dx++) {
                    for (int dz = -iHalf; dz <= iHalf; dz++) {
                        if (dx * dx + dz * dz > maxSq) continue;
                        int rx = (int) Math.round(px + dx);
                        int rz = (int) Math.round(pz + dz);
                        int py = hubHeight(rx, rz, cy);
                        double h = hash2(rx, rz, seed);
                        Block blk = h < 0.34 ? Blocks.STONE_BRICKS
                                : (h < 0.58 ? Blocks.ANDESITE : (h < 0.78 ? Blocks.GRAVEL : Blocks.MOSSY_COBBLESTONE));
                        put(level, cx + rx, py, cz + rz, blk.defaultBlockState(), dirty);
                        put(level, cx + rx, py + 1, cz + rz, Blocks.AIR.defaultBlockState(), dirty);
                        put(level, cx + rx, py + 2, cz + rz, Blocks.AIR.defaultBlockState(), dirty);
                    }
                }
            }
        }
    }

    // =========================================================================
    // PRIMITIVE HELPERS & DETERMINISTIC NOISE (MATCHING HTML BLUEPRINT!)
    // =========================================================================

    private static void fillBox(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state, Set<Long> dirty) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
        int ay = Math.min(y0, y1), by = Math.max(y0, y1);
        int az = Math.min(z0, z1), bz = Math.max(z0, z1);
        for (int y = ay; y <= by; y++) {
            for (int z = az; z <= bz; z++) {
                for (int x = ax; x <= bx; x++) {
                    put(level, x, y, z, state, dirty);
                }
            }
        }
    }

    private static void fillCyl(ServerLevel level, int cx, int y0, int y1, int cz, double r, BlockState state, Set<Long> dirty) {
        int ir = (int) Math.ceil(r);
        double rSq = r * r;
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                if (dx * dx + dz * dz <= rSq) {
                    for (int y = y0; y <= y1; y++) {
                        put(level, cx + dx, y, cz + dz, state, dirty);
                    }
                }
            }
        }
    }

    private static void fillRing(ServerLevel level, int cx, int y, int cz, double rIn, double rOut, BlockState state, Set<Long> dirty) {
        int ir = (int) Math.ceil(rOut);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.hypot(dx, dz);
                if (d >= rIn && d <= rOut) {
                    put(level, cx + dx, y, cz + dz, state, dirty);
                }
            }
        }
    }

    private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();

    private static void put(ServerLevel level, int x, int y, int z, BlockState state, Set<Long> dirty) {
        if (y < level.getMinY() || y >= level.getMaxY()) return;
        CURSOR.set(x, y, z);
        if (!level.getBlockState(CURSOR).equals(state)) {
            level.setBlock(CURSOR, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void setBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() < level.getMinY() || pos.getY() >= level.getMaxY()) return;
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void setWall(ServerLevel level, BlockPos pos, Block wallBlock) {
        if (pos.getY() < level.getMinY() || pos.getY() >= level.getMaxY()) return;
        level.setBlock(pos, wallBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static double hash2(int x, int y, int s) {
        int n = x * 374761393 + y * 668265263 + s * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        return Integer.toUnsignedLong(n ^ (n >>> 16)) / 4294967296.0;
    }

    private static double hash3(int x, int y, int z, int s) {
        int n = x * 374761393 + y * 668265263 + z * 2147483647 + s * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        return Integer.toUnsignedLong(n ^ (n >>> 16)) / 4294967296.0;
    }

    private static double vnoise2(double x, double z, int s) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uz = fz * fz * (3.0 - 2.0 * fz);
        double a = hash2(ix, iz, s);
        double b = hash2(ix + 1, iz, s);
        double c = hash2(ix, iz + 1, s);
        double d = hash2(ix + 1, iz + 1, s);
        return a + (b - a) * ux + (c - a) * uz + (a - b - c + d) * ux * uz;
    }

    private static double fbm2(double x, double z, int s, int oct) {
        double v = 0.0, amp = 0.5, freq = 1.0, tot = 0.0;
        for (int i = 0; i < oct; i++) {
            v += vnoise2(x * freq, z * freq, s + i * 31) * amp;
            tot += amp;
            amp *= 0.5;
            freq *= 2.02;
        }
        return v / tot;
    }
}
