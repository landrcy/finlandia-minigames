package io.github.landrcy.finlandia.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Shared procedural pro-builder voxel toolkit faithfully ported from the Finlandia Map Gallery
 * blueprints ({@code finlandia_map_gallery.html}) for:
 * <ul>
 *   <li>3 new 1v1 Bed Wars maps (<b>Lighthouse</b>, <b>Temple</b>, <b>Sakura</b>)</li>
 *   <li>3 new SkyWars size maps (<b>Cherry Shrine</b>, <b>Frostspire</b>, <b>Magma Forge</b>)</li>
 *   <li>The standalone <b>The Pit</b> Colosseum arena (<b>Gladiator Ring</b>)</li>
 * </ul>
 * Uses 100% vanilla-safe {@link ServerLevel#setBlock} placement so MC 26.3 lighting, heightmaps,
 * persistent leaves, stairs, slabs, walls, fences, and chests stay completely corruption-free.
 */
public final class GalleryVoxelKit {

    public static final int FAST_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final int CONNECT_FLAGS = Block.UPDATE_CLIENTS;

    @FunctionalInterface
    public interface TopBlockFn {
        Block resolve(int wx, int wy, int wz, double dist, double edgeF, int hill);
    }

    @FunctionalInterface
    public interface CliffBlockFn {
        Block resolve(int wx, int wy, int wz, int dTop, int under);
    }

    @FunctionalInterface
    public interface ElevFn {
        double evaluate(int dx, int dz, double dist, double edgeF);
    }

    @FunctionalInterface
    public interface ScatterFn {
        void scatter(ServerLevel level, int wx, int topY, int wz, int dx, int dz, double dist, double edgeF, int hill);
    }

    public record IslandOpts(
            double coastAmp,
            boolean vines,
            boolean glowBerries,
            boolean icicles,
            double hillAmp,
            double flatR,
            ElevFn elevFn,
            ScatterFn scatterFn
    ) {
        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {
            private double coastAmp = 3.2;
            private boolean vines = false;
            private boolean glowBerries = false;
            private boolean icicles = false;
            private double hillAmp = 0.0;
            private double flatR = 0.0;
            private ElevFn elevFn = null;
            private ScatterFn scatterFn = null;

            public Builder coastAmp(double v) { this.coastAmp = v; return this; }
            public Builder vines(boolean v) { this.vines = v; return this; }
            public Builder glowBerries(boolean v) { this.glowBerries = v; return this; }
            public Builder icicles(boolean v) { this.icicles = v; return this; }
            public Builder hillAmp(double v) { this.hillAmp = v; return this; }
            public Builder flatR(double v) { this.flatR = v; return this; }
            public Builder elevFn(ElevFn fn) { this.elevFn = fn; return this; }
            public Builder scatterFn(ScatterFn fn) { this.scatterFn = fn; return this; }

            public IslandOpts build() {
                return new IslandOpts(coastAmp, vines, glowBerries, icicles, hillAmp, flatR, elevFn, scatterFn);
            }
        }
    }

    private GalleryVoxelKit() {}

    // --- Deterministic Noise (Exact Match to Gallery JS) ---

    public static double hash2(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        long unsigned = (n ^ (n >>> 16)) & 0xFFFFFFFFL;
        return unsigned / 4294967296.0;
    }

    public static double smoothNoise2(double x, double y, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double xf = x - xi;
        double yf = y - yi;
        double u = xf * xf * (3.0 - 2.0 * xf);
        double v = yf * yf * (3.0 - 2.0 * yf);
        double a = hash2(xi, yi, seed);
        double b = hash2(xi + 1, yi, seed);
        double c = hash2(xi, yi + 1, seed);
        double d = hash2(xi + 1, yi + 1, seed);
        double ab = a + (b - a) * u;
        double cd = c + (d - c) * u;
        return ab + (cd - ab) * v;
    }

    public static double fbm2(double x, double y, int seed, int octaves) {
        double val = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            val += smoothNoise2(x * freq, y * freq, seed + i * 37) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.03;
        }
        return val / norm;
    }

    // --- Vanilla-Safe Block Placement ---

    public static BlockState toSafeState(Block block) {
        if (block == null) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState st = block.defaultBlockState();
        if (block instanceof LeavesBlock && st.hasProperty(LeavesBlock.PERSISTENT)) {
            st = st.setValue(LeavesBlock.PERSISTENT, true);
        }
        return st;
    }

    public static void setBlock(ServerLevel level, int x, int y, int z, Block block) {
        setState(level, x, y, z, toSafeState(block));
    }

    public static void setState(ServerLevel level, int x, int y, int z, BlockState state) {
        if (y < level.getMinY() + 1 || y >= level.getMaxY() - 1) {
            return;
        }
        Block blk = state.getBlock();
        int flags = (blk instanceof WallBlock
                || blk instanceof CrossCollisionBlock
                || blk instanceof FenceGateBlock
                || blk instanceof StairBlock
                || blk instanceof BedBlock
                || blk instanceof ChestBlock
                || blk instanceof LanternBlock
                || blk instanceof VineBlock)
                ? CONNECT_FLAGS
                : FAST_FLAGS;
        level.setBlock(new BlockPos(x, y, z), state, flags);
    }

    public static void setAirIfNeeded(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FAST_FLAGS);
        }
    }

    public static BlockState stair(Block stairBlock, Direction facing) {
        BlockState st = stairBlock.defaultBlockState();
        if (st.hasProperty(StairBlock.FACING)) {
            st = st.setValue(StairBlock.FACING, facing);
        }
        if (st.hasProperty(StairBlock.HALF)) {
            st = st.setValue(StairBlock.HALF, Half.BOTTOM);
        }
        return st;
    }

    public static BlockState stairTop(Block stairBlock, Direction facing) {
        BlockState st = stairBlock.defaultBlockState();
        if (st.hasProperty(StairBlock.FACING)) {
            st = st.setValue(StairBlock.FACING, facing);
        }
        if (st.hasProperty(StairBlock.HALF)) {
            st = st.setValue(StairBlock.HALF, Half.TOP);
        }
        return st;
    }

    public static BlockState slab(Block slabBlock, boolean top) {
        BlockState st = slabBlock.defaultBlockState();
        if (st.hasProperty(SlabBlock.TYPE)) {
            st = st.setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
        }
        return st;
    }

    public static BlockState hangingLantern(Block lanternBlock) {
        BlockState st = lanternBlock.defaultBlockState();
        if (st.hasProperty(LanternBlock.HANGING)) {
            st = st.setValue(LanternBlock.HANGING, true);
        }
        return st;
    }

    public static BlockState chest(Direction facing) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
    }

    /**
     * Scans downward from {@code fallbackY + 5} to find the highest solid ground block (ignoring
     * air, foliage, leaves, water, lava, glass cages), matching the gallery's {@code surfaceY}.
     */
    public static int surfaceY(ServerLevel level, int x, int z, int fallbackY) {
        int yMax = Math.min(level.getMaxY() - 2, fallbackY + 5);
        int yMin = Math.max(level.getMinY() + 1, fallbackY - 12);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = yMax; y >= yMin; y--) {
            BlockState st = level.getBlockState(m.set(x, y, z));
            if (st.isAir()) continue;
            Block b = st.getBlock();
            if (b instanceof LeavesBlock
                    || b == Blocks.WATER || b == Blocks.LAVA
                    || b == Blocks.SHORT_GRASS || b == Blocks.POPPY || b == Blocks.BLUE_ORCHID
                    || b == Blocks.VINE || b == Blocks.CAVE_VINES || b == Blocks.CAVE_VINES_PLANT
                    || b == Blocks.STAINED_GLASS.lightBlue() || b == Blocks.GLASS
                    || b == Blocks.IRON_CHAIN || b == Blocks.IRON_BARS) {
                continue;
            }
            return y;
        }
        return fallbackY;
    }

    // --- Shared Pro-Builder Sculptors ---

    public static Block stdCliff(int x, int y, int z, int dTop, int under) {
        double t = dTop / (double) Math.max(1, under);
        if (dTop <= 1) return Blocks.DIRT;
        if (t < 0.35) return hash2(x, y + z, 7) < 0.22 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
        if (t < 0.65) return hash2(x, y + z, 11) < 0.5 ? Blocks.ANDESITE : Blocks.COBBLESTONE;
        return hash2(x + y, z, 15) < 0.5 ? Blocks.TUFF : Blocks.DEEPSLATE;
    }

    public static void addBoulder(
            ServerLevel level, int cx, int cy, int cz,
            double rx, double ry, double rz, Block blkA, Block blkB, int seed
    ) {
        int mx = (int) Math.ceil(rx);
        int my = (int) Math.ceil(ry);
        int mz = (int) Math.ceil(rz);
        for (int dx = -mx; dx <= mx; dx++) {
            for (int dy = -1; dy <= my; dy++) {
                for (int dz = -mz; dz <= mz; dz++) {
                    double n = (hash2(cx + dx + dy * 3, cz + dz, seed) - 0.5) * 0.35;
                    double norm = Math.sqrt((dx / rx) * (dx / rx) + (dy / ry) * (dy / ry) + (dz / rz) * (dz / rz));
                    if (norm <= 1.0 + n) {
                        Block b = hash2(cx + dx, cz + dz + dy, seed + 5) < 0.35 ? blkB : blkA;
                        setBlock(level, cx + dx, cy + dy, cz + dz, b);
                    }
                }
            }
        }
    }

    public static void sculptIsland(
            ServerLevel level, int cx, int cy, int cz,
            double rad, int depth, int seed,
            TopBlockFn topFn, CliffBlockFn cliffFn, IslandOpts opts
    ) {
        int pad = (int) Math.ceil(rad * 1.35);
        for (int dx = -pad; dx <= pad; dx++) {
            for (int dz = -pad; dz <= pad; dz++) {
                double d = Math.hypot(dx, dz);
                double coast = (fbm2((cx + dx) * 0.12, (cz + dz) * 0.12, seed, 3) - 0.5) * opts.coastAmp();
                if (d > rad + coast) {
                    continue;
                }
                double edgeF = Math.min(1.0, (rad + coast - d) / Math.max(2.0, rad * 0.45));
                double spk = fbm2((cx + dx) * 0.15, (cz + dz) * 0.15, seed + 41, 3);
                int under = Math.max(2, (int) Math.round(depth * Math.pow(edgeF, 0.65) * (0.58 + spk * 0.68)));
                int hill = 0;
                if (opts.elevFn() != null) {
                    hill = (int) Math.round(opts.elevFn().evaluate(dx, dz, d, edgeF));
                } else if (opts.hillAmp() != 0.0) {
                    hill = (int) Math.round((fbm2((cx + dx) * 0.1, (cz + dz) * 0.1, seed + 19, 2) - 0.5)
                            * opts.hillAmp() * (d < opts.flatR() ? 0.0 : 1.0));
                }
                int topY = cy + hill;
                int botY = Math.max(level.getMinY() + 2, cy - under);
                int wx = cx + dx;
                int wz = cz + dz;
                for (int y = botY; y <= topY; y++) {
                    int dTop = topY - y;
                    Block blk = (dTop == 0)
                            ? topFn.resolve(wx, y, wz, d, edgeF, hill)
                            : cliffFn.resolve(wx, y, wz, dTop, under);
                    setBlock(level, wx, y, wz, blk);
                }
                if (opts.scatterFn() != null) {
                    opts.scatterFn().scatter(level, wx, topY, wz, dx, dz, d, edgeF, hill);
                }
                if (opts.vines() && edgeF < 0.25 && hash2(wx, wz, seed + 99) < 0.16) {
                    int vl = 2 + (int) Math.floor(hash2(wx, wz, seed + 103) * 4.0);
                    for (int v = 1; v <= vl; v++) {
                        boolean tip = (v == vl);
                        BlockState vineState = (tip && opts.glowBerries())
                                ? Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true)
                                : (opts.glowBerries()
                                    ? Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, (v & 1) == 0)
                                    : Blocks.CAVE_VINES_PLANT.defaultBlockState());
                        setState(level, wx, botY - v, wz, vineState);
                    }
                }
                if (opts.icicles() && edgeF < 0.3 && hash2(wx, wz, seed + 107) < 0.18) {
                    int il = 2 + (int) Math.floor(hash2(wx, wz, seed + 111) * 4.0);
                    for (int v = 1; v <= il; v++) {
                        setBlock(level, wx, botY - v, wz, v == 1 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE);
                    }
                }
            }
        }
    }

    public static void buildCurvedTree(
            ServerLevel level, int bx, int by, int bz,
            Block logBlk, Block leafA, Block leafB, int h, double spread
    ) {
        double lx = (hash2(bx, bz, 31) - 0.5) * 2.4;
        double lz = (hash2(bx, bz, 47) - 0.5) * 2.4;
        for (int i = 0; i <= h; i++) {
            double t = i / (double) Math.max(1, h);
            setBlock(level, (int) Math.round(bx + lx * t * t), by + i, (int) Math.round(bz + lz * t * t), logBlk);
        }
        double tx = bx + lx;
        int ty = by + h;
        double tz = bz + lz;
        int ir = (int) Math.ceil(spread);
        int dyMax = (int) Math.ceil(spread * 0.7);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= dyMax; dy++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.sqrt(dx * dx + (dy * 1.5) * (dy * 1.5) + dz * dz);
                    if (d <= spread + (hash2((int) Math.round(tx) + dx, (int) Math.round(tz) + dz + dy, 91) - 0.5) * 0.9) {
                        int x = (int) Math.round(tx + dx);
                        int y = ty + dy;
                        int z = (int) Math.round(tz + dz);
                        if (level.getBlockState(m.set(x, y, z)).isAir()) {
                            setBlock(level, x, y, z, hash2(x, y + z, 55) < 0.28 ? leafB : leafA);
                        }
                    }
                }
            }
        }
    }

    public static void buildPineTree(ServerLevel level, int bx, int by, int bz, int h) {
        for (int i = 0; i < h; i++) {
            setBlock(level, bx, by + i, bz, Blocks.SPRUCE_LOG);
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 2; y <= h + 1; y++) {
            int r = Math.max(0, (int) Math.round((h + 1 - y) * 0.45));
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= r + 1 && level.getBlockState(m.set(bx + dx, by + y, bz + dz)).isAir()) {
                        Block b = (y == h + 1 || (Math.abs(dx) + Math.abs(dz) == r + 1 && hash2(bx + dx, bz + dz, 7) < 0.45))
                                ? Blocks.SNOW_BLOCK : Blocks.SPRUCE_LEAVES;
                        setBlock(level, bx + dx, by + y, bz + dz, b);
                    }
                }
            }
        }
    }

    public static void buildToriiGate(
            ServerLevel level, int cx, int by, int cz, boolean alongX,
            Block mainBlk, Block roofBlk, Block roofSlab
    ) {
        for (int s : new int[]{-2, 2}) {
            int x = alongX ? cx + s : cx;
            int z = alongX ? cz : cz + s;
            setBlock(level, x, by + 1, z, Blocks.DEEPSLATE_BRICKS);
            for (int h = 2; h <= 6; h++) {
                setBlock(level, x, by + h, z, mainBlk);
            }
        }
        for (int s = -3; s <= 3; s++) {
            int x = alongX ? cx + s : cx;
            int z = alongX ? cz : cz + s;
            setBlock(level, x, by + 5, z, mainBlk);
            if (Math.abs(s) == 3) {
                setState(level, x, by + 7, z, slab(roofSlab, true));
                setState(level, x, by + 8, z, slab(roofSlab, false));
            } else {
                setBlock(level, x, by + 7, z, roofBlk);
            }
        }
        setBlock(level, cx, by + 6, cz, Blocks.SHROOMLIGHT);
    }

    public static void buildDropCage(ServerLevel level, int cx, int cy, int cz) {
        Block glass = Blocks.STAINED_GLASS.lightBlue();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, cy, cz + dz, glass);
                setBlock(level, cx + dx, cy + 4, cz + dz, glass);
                for (int h = 1; h <= 3; h++) {
                    if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
                        setBlock(level, cx + dx, cy + h, cz + dz, glass);
                    } else {
                        setAirIfNeeded(level, cx + dx, cy + h, cz + dz);
                    }
                }
            }
        }
    }

    public static void placeGenPedestal(ServerLevel level, int cx, int by, int cz, boolean isEmerald) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, by, cz + dz,
                        (dx == 0 && dz == 0) ? (isEmerald ? Blocks.EMERALD_BLOCK : Blocks.DIAMOND_BLOCK) : Blocks.QUARTZ_BRICKS);
            }
        }
    }

    public static void placeBwForge(ServerLevel level, int cx, int by, int cz, Block trimBlk, Direction chestFacing) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, by, cz + dz, (dx == 0 && dz == 0) ? Blocks.IRON_BLOCK : Blocks.SMOOTH_STONE);
                setBlock(level, cx + dx, by - 1, cz + dz, trimBlk);
            }
        }
        setState(level, cx - 2, by + 1, cz, chest(chestFacing));
        setState(level, cx + 2, by + 1, cz, Blocks.ENDER_CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.EnderChestBlock.FACING, chestFacing));
    }
}
