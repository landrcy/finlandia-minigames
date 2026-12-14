package io.github.landrcy.finlandia.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared builder for Finlandia's big floating glass pre-game waiting lobbies:
 * <ul>
 *   <li><b>33×33 Floating Glass Sky Platform</b> ({@code ±16} blocks) with crystal-clear glass floor,
 *       per-game colored accent glass ring, Smooth Quartz border trim, Sea Lantern lights, and central Spawn Medallion.</li>
 *   <li><b>Big Invisible Barrier Border</b>: {@link Blocks#BARRIER} walls around the full {@code ±16} perimeter
 *       rising {@code 48} blocks high into the sky + {@code BARRIER} sky ceiling so nobody can ever fall out
 *       while keeping the sky view 100% open.</li>
 *   <li><b>44-Jump Progressive Skyward Parkour Course</b> climbing <b>40 blocks up into the sky</b> across
 *       4 color-coded difficulty tiers:
 *       <ol>
 *         <li><b>Stage 1 — Easy</b> ({@code dy = 1..10}, Lime/Emerald {@code 2×2} pads → Checkpoint 1)</li>
 *         <li><b>Stage 2 — Medium</b> ({@code dy = 11..20}, Cyan/Light Blue {@code 1×1} blocks &amp; diagonals → Checkpoint 2)</li>
 *         <li><b>Stage 3 — Hard</b> ({@code dy = 21..30}, Orange/Gold + narrow Lightning Rod posts + Blue Ice sprint runway → Checkpoint 3)</li>
 *         <li><b>Stage 4 — Extreme</b> ({@code dy = 31..40}, Magenta/Amethyst + 1-block Amethyst Neo Wall-Wrap + End Rod posts + 4-block sky sprint jump → {@code 5×5} Golden &amp; Diamond Sky Summit Crown!)</li>
 *       </ol>
 *   </li>
 * </ul>
 */
public final class SkyParkourLobbyBuilder {

    /** Half-radius of the floating glass sky platform ({@code 33×33} total footprint). */
    public static final int HALF_SIZE = 16;

    /** Total height of the invisible barrier sky cage above floor Y ({@code dy = 0..48}). */
    public static final int HEIGHT = 48;

    private SkyParkourLobbyBuilder() {}

    /**
     * Builds the 33×33 floating glass platform, 48-block tall barrier border, and 44-jump progressive
     * skyward parkour tower centered at {@code (ox, ly, oz)}.
     */
    public static void build(ServerLevel level, int ox, int ly, int oz, Block accentGlass) {
        if (level == null) {
            return;
        }
        int r = HALF_SIZE;
        BlockState clearGlass = Blocks.GLASS.defaultBlockState();
        BlockState accent = (accentGlass != null ? accentGlass : Blocks.STAINED_GLASS.cyan()).defaultBlockState();
        BlockState whiteGlass = Blocks.STAINED_GLASS.white().defaultBlockState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // 1. Clear interior sky volume & stamp 33x33 floating glass floor + full 48-block barrier sky border!
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int ax = Math.abs(dx);
                int az = Math.abs(dz);
                boolean outerEdge = (ax == r || az == r);
                boolean corner = (ax == r && az == r);
                boolean accentRing = (ax == r - 1 || az == r - 1 || ax == r - 2 || az == r - 2) && !outerEdge;
                boolean centerMedallion = (ax <= 1 && az <= 1);

                BlockState floor;
                if (corner || (outerEdge && (dx % 4 == 0 && dz % 4 == 0 || (ax == r && dz % 8 == 0) || (az == r && dx % 8 == 0)))) {
                    floor = lantern;
                } else if (outerEdge) {
                    floor = quartz;
                } else if (dx == 0 && dz == 0) {
                    floor = lantern;
                } else if (centerMedallion) {
                    floor = (ax == 1 && az == 1) ? gold : quartz;
                } else if (accentRing) {
                    floor = ((dx + dz) & 1) == 0 ? accent : whiteGlass;
                } else {
                    floor = clearGlass;
                }
                setFast(level, pos.set(ox + dx, ly, oz + dz), floor);

                // Vertical column: outer edge = invisible BARRIER wall; interior = clean AIR; top = BARRIER sky roof
                for (int dy = 1; dy < HEIGHT; dy++) {
                    setFast(level, pos.set(ox + dx, ly + dy, oz + dz), outerEdge ? barrier : air);
                }
                setFast(level, pos.set(ox + dx, ly + HEIGHT, oz + dz), barrier);
            }
        }

        // 2. Build the 44-jump progressive skyward parkour course!
        buildProgressiveParkour(level, ox, ly, oz);
    }

    /**
     * Cleanly clears the entire 33×33×49 sky lobby volume (glass floor, parkour tower, and barrier border).
     */
    public static void clear(ServerLevel level, int ox, int ly, int oz) {
        if (level == null) {
            return;
        }
        int r = HALF_SIZE;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = 0; dy <= HEIGHT; dy++) {
                    pos.set(ox + dx, ly + dy, oz + dz);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    private static void buildProgressiveParkour(ServerLevel level, int ox, int ly, int oz) {
        BlockState emerald = Blocks.EMERALD_BLOCK.defaultBlockState();
        BlockState lime = Blocks.CONCRETE.lime().defaultBlockState();
        BlockState green = Blocks.CONCRETE.green().defaultBlockState();
        BlockState cyan = Blocks.CONCRETE.cyan().defaultBlockState();
        BlockState lightBlue = Blocks.CONCRETE.lightBlue().defaultBlockState();
        BlockState orange = Blocks.CONCRETE.orange().defaultBlockState();
        BlockState yellow = Blocks.CONCRETE.yellow().defaultBlockState();
        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState rodHard = Blocks.IRON_BARS.defaultBlockState(); // Exact 1.0-block height narrow precision post!
        BlockState magenta = Blocks.CONCRETE.magenta().defaultBlockState();
        BlockState purple = Blocks.CONCRETE.purple().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState(); // Exact 1.0-block height narrow post!
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState diamond = Blocks.DIAMOND_BLOCK.defaultBlockState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState beacon = Blocks.BEACON.defaultBlockState();

        // === START PAD on Glass Floor: 3x3 Glowing Emerald Start Pad at (-11, 0, -11) ===
        fillPlatform(level, ox - 12, ly, oz - 12, ox - 10, ly, oz - 10, lime);
        setBlock(level, ox - 11, ly, oz - 11, emerald);

        // === STAGE 1: EASY WARMUP (dy = 1..10, wide 2x2 lime/emerald platforms) ===
        fill2x2(level, ox - 12, ly + 1, oz - 8, lime);
        fill2x2(level, ox - 12, ly + 2, oz - 5, green);
        fill2x2(level, ox - 12, ly + 3, oz - 2, lime);
        fill2x2(level, ox - 12, ly + 4, oz + 2, green);
        fill2x2(level, ox - 12, ly + 5, oz + 6, lime);
        fill2x2(level, ox - 11, ly + 6, oz + 10, green);
        fill2x2(level, ox - 7,  ly + 7, oz + 11, lime);
        fill2x2(level, ox - 3,  ly + 8, oz + 11, green);
        fill2x2(level, ox + 1,  ly + 9, oz + 11, lime);

        // Checkpoint 1 (3x3 Lime & Sea Lantern Balcony at (+6, +10, +11))
        buildCheckpoint(level, ox + 6, ly + 10, oz + 11, lime, lantern);

        // === STAGE 2: MEDIUM ASCENT (dy = 11..20, 1x1 cyan/light-blue diagonals & 3-block jumps) ===
        setBlock(level, ox + 10, ly + 11, oz + 11, cyan);
        setBlock(level, ox + 12, ly + 12, oz + 8,  lightBlue);
        setBlock(level, ox + 12, ly + 13, oz + 5,  cyan);
        setBlock(level, ox + 11, ly + 14, oz + 2,  lightBlue);
        setBlock(level, ox + 12, ly + 15, oz - 1,  cyan);
        setBlock(level, ox + 11, ly + 16, oz - 4,  lightBlue);
        setBlock(level, ox + 10, ly + 17, oz - 7,  cyan);
        setBlock(level, ox + 8,  ly + 18, oz - 10, lightBlue);
        setBlock(level, ox + 5,  ly + 19, oz - 11, cyan);
        setBlock(level, ox + 1,  ly + 19, oz - 11, lightBlue); // Flat 3-block sky gap!

        // Checkpoint 2 (3x3 Cyan & Sea Lantern Sky Deck at (-3, +20, -11))
        buildCheckpoint(level, ox - 3, ly + 20, oz - 11, cyan, lantern);

        // === STAGE 3: HARD SKY GAUNTLET (dy = 21..30, narrow Lightning Rod posts + Blue Ice 4-block jump!) ===
        setBlock(level, ox - 7,  ly + 21, oz - 11, orange);
        setBlock(level, ox - 10, ly + 22, oz - 9,  rodHard);
        setBlock(level, ox - 12, ly + 23, oz - 6,  rodHard);
        setBlock(level, ox - 12, ly + 24, oz - 2,  yellow);
        // 3-block Blue Ice Sprint Runway (z = +2..+4) launching into a 4-block Ice Jump!
        setBlock(level, ox - 12, ly + 25, oz + 2,  blueIce);
        setBlock(level, ox - 12, ly + 25, oz + 3,  blueIce);
        setBlock(level, ox - 12, ly + 25, oz + 4,  blueIce);
        setBlock(level, ox - 12, ly + 25, oz + 9,  blueIce); // 4-block flat Ice momentum landing!
        setBlock(level, ox - 9,  ly + 26, oz + 11, orange);
        setBlock(level, ox - 5,  ly + 27, oz + 11, rodHard); // 3-block +1 onto narrow rod!
        setBlock(level, ox - 1,  ly + 28, oz + 11, yellow);
        setBlock(level, ox + 3,  ly + 29, oz + 10, rodHard); // Tight diagonal +1 onto rod!

        // Checkpoint 3 (3x3 Gold & Sea Lantern Sky Deck at (+7, +30, +10))
        buildCheckpoint(level, ox + 7, ly + 30, oz + 10, gold, lantern);

        // === STAGE 4: EXTREME CLOUD PEAK (dy = 31..40, Neo Wall-Wrap + End Rods + 4-block sky sprint jump!) ===
        setBlock(level, ox + 11, ly + 31, oz + 9,  magenta);
        // 1-Block Amethyst Neo Wall-Wrap: jump from (12, 32, 5..6) AROUND pillar at (12, 33..34, 4) to (12, 32, 2..3)!
        setBlock(level, ox + 12, ly + 32, oz + 6,  purple);
        setBlock(level, ox + 12, ly + 32, oz + 5,  purple);
        setBlock(level, ox + 12, ly + 33, oz + 4,  amethyst);
        setBlock(level, ox + 12, ly + 34, oz + 4,  amethyst);
        setBlock(level, ox + 12, ly + 32, oz + 3,  purple);
        setBlock(level, ox + 12, ly + 32, oz + 2,  purple);

        setBlock(level, ox + 11, ly + 33, oz - 1,  endRod);
        setBlock(level, ox + 9,  ly + 34, oz - 4,  magenta);
        setBlock(level, ox + 7,  ly + 35, oz - 7,  endRod);
        setBlock(level, ox + 4,  ly + 36, oz - 9,  purple);
        setBlock(level, ox - 1,  ly + 36, oz - 9,  amethyst); // True 4-block flat sky sprint jump!
        setBlock(level, ox - 4,  ly + 37, oz - 7,  endRod);
        setBlock(level, ox - 6,  ly + 38, oz - 4,  magenta);
        setBlock(level, ox - 5,  ly + 39, oz + 0,  purple);

        // === THE SKY SUMMIT CROWN (5x5 Gold, Diamond & Beacon Platform at (0, +40, 0)!) ===
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                BlockState b;
                if (dx == 0 && dz == 0) {
                    b = beacon;
                } else if (corner) {
                    b = lantern;
                } else if (rim) {
                    b = gold;
                } else if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                    b = diamond;
                } else {
                    b = quartz;
                }
                setBlock(level, ox + dx, ly + 40, oz + dz, b);
            }
        }
    }

    private static void buildCheckpoint(ServerLevel level, int cx, int y, int cz, BlockState primary, BlockState light) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, y, cz + dz, (dx == 0 && dz == 0) ? light : primary);
            }
        }
    }

    private static void fill2x2(ServerLevel level, int x0, int y, int z0, BlockState state) {
        setBlock(level, x0,     y, z0,     state);
        setBlock(level, x0 + 1, y, z0,     state);
        setBlock(level, x0,     y, z0 + 1, state);
        setBlock(level, x0 + 1, y, z0 + 1, state);
    }

    private static void fillPlatform(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    setFast(level, pos.set(x, y, z), state);
                }
            }
        }
    }

    private static void setBlock(ServerLevel level, int x, int y, int z, BlockState state) {
        setFast(level, new BlockPos(x, y, z), state);
    }

    private static void setFast(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
