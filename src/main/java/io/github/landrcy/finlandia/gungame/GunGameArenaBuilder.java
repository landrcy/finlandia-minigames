package io.github.landrcy.finlandia.gungame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1:1 procedural builder for <b>Timberbasin Hollow</b> — the 75×75 circular natural mountain valley
 * FFA Gun Game map ({@code R = 37}, 100% vanilla blocks, 0 water leaks, 0 launch pads, 8 equidistant FFA spawns).
 *
 * <p>Map-local Y coordinates (valley floor {@code Y=19}, creek {@code Y=17}, mine cavern {@code Y=12..15},
 * watchtower deck {@code Y=24}, roof {@code Y=28..32}) are offset by {@link #ORIGIN_Y} ({@code 80}) in
 * {@code finlandia:gun_game} so world Y spans {@code 89..114}.
 */
public final class GunGameArenaBuilder {

    public static final int ORIGIN_Y = 80;
    public static final int RADIUS = 37;
    public static final int LOBBY_Y = 148;
    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, LOBBY_Y + 1.0, 0.5);

    public static void buildWaitingLobby(ServerLevel level) {
        io.github.landrcy.finlandia.hub.SkyParkourLobbyBuilder.build(
                level, 0, LOBBY_Y, 0, Blocks.STAINED_GLASS.yellow());
    }

    public static void clearWaitingLobby(ServerLevel level) {
        io.github.landrcy.finlandia.hub.SkyParkourLobbyBuilder.clear(level, 0, LOBBY_Y, 0);
    }

    public record SpawnPoint(int index, String label, int localX, int localY, int localZ) {
        public Vec3 worldPos() {
            return new Vec3(localX + 0.5, ORIGIN_Y + localY + 1.02, localZ + 0.5);
        }

        public float facingCenterYaw() {
            double dx = -localX;
            double dz = -localZ;
            return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        }
    }

    public static final class Blueprint {
        private final Map<Long, BlockState> blocks = new HashMap<>(131072);
        private final List<SpawnPoint> spawns = new ArrayList<>(8);

        private static long pack(int x, int y, int z) {
            return (((long) (x & 0x3FFFFF)) << 42) | (((long) (z & 0x3FFFFF)) << 20) | ((long) (y & 0xFFFFF));
        }

        public void set(int x, int y, int z, BlockState state) {
            if (state == null || state.isAir()) {
                blocks.remove(pack(x, y, z));
            } else {
                blocks.put(pack(x, y, z), state);
            }
        }

        public void set(int x, int y, int z, Block block) {
            set(x, y, z, block == null ? Blocks.AIR.defaultBlockState() : block.defaultBlockState());
        }

        public BlockState get(int x, int y, int z) {
            return blocks.getOrDefault(pack(x, y, z), Blocks.AIR.defaultBlockState());
        }

        public boolean isAir(int x, int y, int z) {
            return !blocks.containsKey(pack(x, y, z));
        }

        public Map<Long, BlockState> rawBlocks() {
            return blocks;
        }

        public List<SpawnPoint> spawns() {
            return spawns;
        }

        public static int unpackX(long key) {
            int v = (int) ((key >>> 42) & 0x3FFFFFL);
            return (v & 0x200000) != 0 ? (v | ~0x3FFFFF) : v;
        }

        public static int unpackZ(long key) {
            int v = (int) ((key >>> 20) & 0x3FFFFFL);
            return (v & 0x200000) != 0 ? (v | ~0x3FFFFF) : v;
        }

        public static int unpackY(long key) {
            int v = (int) (key & 0xFFFFFL);
            return (v & 0x80000) != 0 ? (v | ~0xFFFFF) : v;
        }
    }

    private static Blueprint cachedBlueprint = null;

    private GunGameArenaBuilder() {}

    public static synchronized Blueprint getBlueprint() {
        if (cachedBlueprint == null) {
            cachedBlueprint = buildTimberbasinHollowBlueprint();
        }
        return cachedBlueprint;
    }

    public static List<SpawnPoint> getSpawns() {
        return getBlueprint().spawns();
    }

    /**
     * Stamps the complete Timberbasin Hollow arena into {@code level} at {@code Y + ORIGIN_Y}.
     */
    public static void buildInLevel(ServerLevel level) {
        Blueprint bp = getBlueprint();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        int fastFlags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

        // Fast-drain any previously leaked water inside the underground mine tunnel volume (Y=12..16) on existing worlds!
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                for (int y = 12; y <= 16; y++) {
                    if (bp.isAir(x, y, z)) {
                        cursor.set(x, ORIGIN_Y + y, z);
                        if (!level.getBlockState(cursor).isAir()) {
                            level.setBlock(cursor, air, fastFlags);
                        }
                    }
                }
            }
        }

        // Stamp all blueprint blocks cleanly with fastFlags (zero neighbor-update cascade lag!)
        for (Map.Entry<Long, BlockState> entry : bp.rawBlocks().entrySet()) {
            long k = entry.getKey();
            int x = Blueprint.unpackX(k);
            int y = Blueprint.unpackY(k);
            int z = Blueprint.unpackZ(k);
            cursor.set(x, ORIGIN_Y + y, z);
            level.setBlock(cursor, entry.getValue(), fastFlags);
        }
    }

    // -------------------------------------------------------------------------
    // 1:1 Port of buildTimberbasinHollow() from finlandia_gungame_ffa_map.html
    // -------------------------------------------------------------------------

    private static double hash2(int x, int z, int seed) {
        int h = (x ^ (seed * 374761393)) * 668265263 ^ (z ^ (seed * 1274126177)) * (int) 2246822519L;
        h = (h ^ (h >>> 13)) * 1274126177;
        long unsigned = (h ^ (h >>> 16)) & 0xFFFFFFFFL;
        return unsigned / 4294967296.0;
    }

    private static Block pickTex(int x, int y, int z, int seed, Block[] arr) {
        double h = hash2(x * 3 + y * 7, z * 5 - y * 11, seed);
        return arr[(int) (h * arr.length) % arr.length];
    }

    private static BlockState persistentLeaves(Block leafBlock) {
        return leafBlock.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState stair(Block stairBlock, Direction facing) {
        return stairBlock.defaultBlockState()
                .setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, Half.BOTTOM);
    }

    private static BlockState lantern(boolean hanging) {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    private static void fillBox(Blueprint bp, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        int xa = Math.min(x0, x1), xb = Math.max(x0, x1);
        int ya = Math.min(y0, y1), yb = Math.max(y0, y1);
        int za = Math.min(z0, z1), zb = Math.max(z0, z1);
        for (int x = xa; x <= xb; x++) {
            for (int y = ya; y <= yb; y++) {
                for (int z = za; z <= zb; z++) {
                    bp.set(x, y, z, state);
                }
            }
        }
    }

    private static void fillBox(Blueprint bp, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fillBox(bp, x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    private static void carveTunnel(
            Blueprint bp, int x0, int z0, int x1, int z1, int floorY,
            Block floor, Block floorAlt, Block wall, Block ceil, Block rib
    ) {
        boolean horizX = Math.abs(x1 - x0) >= Math.abs(z1 - z0);
        int len = horizX ? Math.abs(x1 - x0) : Math.abs(z1 - z0);
        int dx = horizX ? Integer.signum(x1 - x0) : 0;
        int dz = horizX ? 0 : Integer.signum(z1 - z0);

        for (int i = 0; i <= len; i++) {
            int cx = x0 + dx * i;
            int cz = z0 + dz * i;
            for (int w = -1; w <= 1; w++) {
                int tx = horizX ? cx : cx + w;
                int tz = horizX ? cz + w : cz;
                bp.set(tx, floorY, tz, (w == 0 && i % 2 == 0) ? floorAlt : floor);
                if (bp.isAir(tx, floorY - 1, tz)) {
                    bp.set(tx, floorY - 1, tz, wall);
                }
                BlockState ceilState = bp.get(tx, floorY + 4, tz);
                if (ceilState.isAir() || ceilState.is(Blocks.WATER) || ceilState.getBlock() instanceof FallingBlock) {
                    bp.set(tx, floorY + 4, tz, ceil);
                }
                for (int h = 1; h <= 3; h++) {
                    bp.set(tx, floorY + h, tz, Blocks.AIR);
                }
                if (i % 5 == 2) {
                    if (Math.abs(w) == 1) {
                        bp.set(tx, floorY + 3, tz, rib);
                    } else {
                        bp.set(tx, floorY + 3, tz, lantern(true));
                    }
                }
            }
        }
    }

    private static Direction facingForDownhill(int dirX, int dirZ) {
        // Uphill direction is opposite (dirX, dirZ)
        if (dirX > 0) return Direction.WEST;
        if (dirX < 0) return Direction.EAST;
        if (dirZ > 0) return Direction.NORTH;
        return Direction.SOUTH;
    }

    private static Direction facingForRamp(int dirX, int dirZ, boolean goingUp) {
        int ux = goingUp ? dirX : -dirX;
        int uz = goingUp ? dirZ : -dirZ;
        if (ux > 0) return Direction.EAST;
        if (ux < 0) return Direction.WEST;
        if (uz > 0) return Direction.SOUTH;
        return Direction.NORTH;
    }

    private static void carveTunnelStair(
            Blueprint bp, int sx, int sz, int dirX, int dirZ, int topY, int floorY,
            Block fullBlock, Block stairBlock, Block wallBlock
    ) {
        int steps = Math.max(1, topY - floorY);
        Direction stairFacing = facingForDownhill(dirX, dirZ);
        int rtX = -dirZ;
        int rtZ = dirX;
        // Clear 1-block top approach threshold outside topY so exiting the mine stair is 100% unobstructed
        for (int w = -1; w <= 1; w++) {
            int ax = sx - dirX + rtX * w;
            int az = sz - dirZ + rtZ * w;
            for (int h = 1; h <= 4; h++) {
                bp.set(ax, topY + h, az, Blocks.AIR);
            }
        }
        for (int i = 0; i <= steps; i++) {
            int cx = sx + dirX * i;
            int cz = sz + dirZ * i;
            int stepY = topY - i;
            for (int w = -1; w <= 1; w++) {
                int bx = cx + rtX * w;
                int bz = cz + rtZ * w;
                for (int h = 1; h <= 4; h++) {
                    bp.set(bx, stepY + h, bz, Blocks.AIR);
                }
                bp.set(bx, stepY - 1, bz, wallBlock);
                // Top step (i == 0) MUST be a real stair block flush with topY; only the bottom tunnel floor (i == steps) is full!
                if (i == steps) {
                    bp.set(bx, stepY, bz, fullBlock);
                } else {
                    bp.set(bx, stepY, bz, stair(stairBlock, stairFacing));
                }
            }
        }
    }

    private static void buildStairRamp(
            Blueprint bp, int x0, int z0, int dirX, int dirZ, int y0, int y1, int halfW,
            Block fullBlock, Block stairBlock, Block sideBlock, boolean fullBase
    ) {
        int steps = Math.abs(y1 - y0);
        int up = y1 > y0 ? 1 : -1;
        Direction stairFacing = facingForRamp(dirX, dirZ, up > 0);
        int upDirX = up > 0 ? dirX : -dirX;
        int upDirZ = up > 0 ? dirZ : -dirZ;
        int rtX = -dirZ;
        int rtZ = dirX;
        for (int i = 0; i <= steps; i++) {
            int cx = x0 + dirX * i;
            int cz = z0 + dirZ * i;
            int sy = y0 + up * i;
            boolean isBottomLanding = (up > 0) ? (i == 0) : (i == steps);
            boolean isTopStep = (up > 0) ? (i == steps) : (i == 0);
            for (int w = -halfW; w <= halfW; w++) {
                int bx = cx + rtX * w;
                int bz = cz + rtZ * w;
                if (fullBase) {
                    fillBox(bp, bx, Math.min(y0, sy) - 1, bz, bx, sy - 1, bz, sideBlock);
                } else {
                    bp.set(bx, sy - 1, bz, sideBlock);
                    if (i > 0 && i < steps) {
                        bp.set(bx, sy - 2, bz, sideBlock);
                    }
                }
                // Every step above the bottom floor — INCLUDING the top step flush with the deck — MUST be a real stair!
                // And if the bottom landing sits 1 block above the surrounding ground, make it a stair too so no jump is needed!
                boolean bottomNeedsStep = isBottomLanding
                        && bp.isAir(bx - upDirX, sy, bz - upDirZ)
                        && !bp.isAir(bx - upDirX, sy - 1, bz - upDirZ);
                if (isBottomLanding && !bottomNeedsStep) {
                    bp.set(bx, sy, bz, fullBlock);
                } else {
                    bp.set(bx, sy, bz, stair(stairBlock, stairFacing));
                }
                for (int h = 1; h <= 3; h++) {
                    bp.set(bx, sy + h, bz, Blocks.AIR);
                }
                if (isTopStep && steps > 0) {
                    for (int h = 1; h <= 3; h++) {
                        bp.set(bx + upDirX, sy + h, bz + upDirZ, Blocks.AIR);
                    }
                }
            }
        }
    }

    private static void buildPineTree(Blueprint bp, int cx, int baseY, int cz, int h) {
        for (int y = 0; y <= h; y++) {
            bp.set(cx, baseY + y, cz, Blocks.SPRUCE_WOOD);
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            if (!bp.isAir(cx + d[0], baseY, cz + d[1])
                    && bp.isAir(cx + d[0], baseY + 1, cz + d[1])
                    && hash2(cx + d[0], cz + d[1], 91) < 0.6) {
                bp.set(cx + d[0], baseY + 1, cz + d[1], Blocks.SPRUCE_WOOD);
            }
        }
        BlockState leaves = persistentLeaves(Blocks.SPRUCE_LEAVES);
        for (int ly = 3; ly <= h + 2; ly++) {
            double frac = (double) (ly - 3) / (h - 1);
            double rad = frac < 0.35 ? 2.4 : (frac < 0.68 ? 1.8 : (frac < 0.92 ? 1.2 : 0.4));
            if (ly % 2 == 0 && ly < h) {
                rad += 0.5;
            }
            int ri = (int) Math.ceil(rad);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (Math.hypot(dx, dz) <= rad) {
                        int wy = baseY + ly;
                        if (bp.isAir(cx + dx, wy, cz + dz)) {
                            bp.set(cx + dx, wy, cz + dz, leaves);
                        }
                    }
                }
            }
        }
    }

    private static void buildOakTree(Blueprint bp, int cx, int baseY, int cz, int h) {
        for (int y = 0; y <= h; y++) {
            bp.set(cx, baseY + y, cz, Blocks.OAK_WOOD);
        }
        BlockState oakLeaves = persistentLeaves(Blocks.OAK_LEAVES);
        BlockState azaleaLeaves = persistentLeaves(Blocks.AZALEA_LEAVES);
        for (int dy = -1; dy <= 2; dy++) {
            double r = dy == 2 ? 1.4 : (dy == 1 ? 2.5 : (dy == 0 ? 3.1 : 2.3));
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (Math.hypot(dx, dz) <= r) {
                        int wy = baseY + h + dy;
                        if (bp.isAir(cx + dx, wy, cz + dz)) {
                            bp.set(cx + dx, wy, cz + dz, ((dx + dz + dy) % 5 == 0) ? azaleaLeaves : oakLeaves);
                        }
                    }
                }
            }
        }
    }

    private static void buildBoulder(Blueprint bp, int cx, int baseY, int cz, int rx, int ry, int rz, int seed) {
        Block[] rockMix = {Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF};
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                for (int dy = 0; dy <= ry; dy++) {
                    double d = Math.pow(dx / (rx + 0.3), 2)
                            + Math.pow(dz / (rz + 0.3), 2)
                            + Math.pow(dy / (ry + 0.4), 2);
                    if (d <= 1.0 + (hash2(cx + dx, cz + dz, seed + dy) - 0.5) * 0.25) {
                        boolean top = (dy == ry || d > 0.78);
                        Block blk = (top && hash2(cx + dx, cz + dz, seed + 9) < 0.48)
                                ? Blocks.MOSS_BLOCK
                                : pickTex(cx + dx, baseY + dy, cz + dz, seed, rockMix);
                        bp.set(cx + dx, baseY + dy, cz + dz, blk);
                    }
                }
            }
        }
    }

    private static void buildTent(Blueprint bp, int x0, int z0, int x1, int z1, int baseY, Block canvasBlk) {
        int midX = Math.round((x0 + x1) / 2.0f);
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                bp.set(x, baseY, z, Blocks.OAK_PLANKS);
                int dx = Math.abs(x - midX);
                int roofY = baseY + 3 - (int) Math.floor(dx * 0.9);
                if (dx == Math.abs(x0 - midX)) {
                    bp.set(x, baseY + 1, z, canvasBlk);
                } else {
                    for (int y = baseY + 1; y < roofY; y++) {
                        bp.set(x, y, z, Blocks.AIR);
                    }
                }
                bp.set(x, roofY, z, (x == midX) ? Blocks.OAK_WOOD : canvasBlk);
            }
        }
        bp.set(midX, baseY + 1, z0, Blocks.OAK_WOOD);
        bp.set(midX, baseY + 2, z0, Blocks.OAK_WOOD);
        bp.set(midX, baseY + 1, z1, Blocks.OAK_WOOD);
        bp.set(midX, baseY + 2, z1, Blocks.OAK_WOOD);
    }

    private static double creekZ(int x) {
        return Math.sin(x * 0.095) * 5.0;
    }

    private static Blueprint buildTimberbasinHollowBlueprint() {
        Blueprint bp = new Blueprint();
        final int R = RADIUS;

        Block[] meadowMix = {Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT};
        Block[] trailMix = {Blocks.PACKED_MUD, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE};
        Block[] cliffMix = {Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF, Blocks.DEEPSLATE};
        Block[] bedMix = {Blocks.GRAVEL, Blocks.SAND, Blocks.CLAY, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE};
        Block[] rimTopMix = {Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.PODZOL};
        Block[] bankMix = {Blocks.GRAVEL, Blocks.SAND, Blocks.MOSS_BLOCK, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT};
        Block[] deepMix = {Blocks.DEEPSLATE, Blocks.STONE, Blocks.TUFF};
        Block[] bridgeEdgeMix = {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS};
        Block[] plankMix = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.MOSSY_COBBLESTONE};
        Block[] deckMix = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS};
        Block[] cabinWallMix = {Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_WOOD};
        Block[] chimneyMix = {Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS};
        Block[] redwoodTopMix = {Blocks.SPRUCE_WOOD, Blocks.DARK_OAK_WOOD, Blocks.MOSS_BLOCK};
        Block[] redwoodSideMix = {Blocks.SPRUCE_WOOD, Blocks.DARK_OAK_WOOD};
        Block[] ruinFloorMix = {Blocks.MOSSY_STONE_BRICKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS};
        Block[] ruinWallMix = {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE};
        Block[] ruinDeckMix = {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSS_BLOCK};

        Map<Long, Integer> topMap = new HashMap<>(8192);
        java.util.function.BiFunction<Integer, Integer, Long> xzKey = (x, z) -> (((long) x) << 32) | (z & 0xFFFFFFFFL);
        java.util.function.BiFunction<Integer, Integer, Integer> getH = (x, z) -> topMap.getOrDefault(xzKey.apply(x, z), 19);

        // 1) CIRCULAR ORGANIC MOUNTAIN BASIN TERRAIN + SEALED SHALLOW MOUNTAIN BROOK (R = 37)
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double r = Math.hypot(x, z);
                double ang = Math.atan2(z, x);
                double edgeWobble = Math.sin(ang * 5.0) * 0.8 + Math.cos(ang * 3.0) * 0.6;
                if (r > R + edgeWobble) {
                    continue;
                }

                double dCreek = Math.abs(z - creekZ(x));
                boolean inValley = (r < 31.2 + edgeWobble * 0.6);
                int h;
                boolean isWater = false;

                if (!inValley) {
                    double rimT = Math.min(1.0, (r - (31.0 + edgeWobble * 0.6)) / 5.5);
                    double ridgeWave = Math.sin(ang * 6.0 + 0.5) * 1.4 + Math.cos(ang * 4.0) * 1.2 + hash2(x, z, 11) * 1.1;
                    h = (int) Math.round(21.5 + rimT * 6.5 + ridgeWave);
                } else if (dCreek <= 2.15 && Math.abs(x) <= 30) {
                    h = 16;
                    isWater = true;
                } else if (dCreek <= 4.3 && Math.abs(x) <= 31) {
                    h = 18;
                } else if (r >= 22.5) {
                    h = 20;
                } else {
                    h = 19;
                }

                topMap.put(xzKey.apply(x, z), isWater ? 17 : h);
                int bot = r > 33 ? 13 : 9;
                boolean onRingTrail = (inValley && !isWater && Math.abs(r - 17.5) <= 1.6);
                boolean onCrossTrail = (inValley && !isWater && Math.abs(x) <= 2.2 && Math.abs(z) <= 26);

                for (int y = bot; y <= h; y++) {
                    Block blk;
                    if (y == h) {
                        if (isWater) {
                            blk = pickTex(x, y, z, 101, bedMix);
                        } else if (!inValley) {
                            blk = (y >= 26 || hash2(x, z, 102) < 0.62)
                                    ? pickTex(x, y, z, 103, rimTopMix)
                                    : pickTex(x, y, z, 104, cliffMix);
                        } else if (dCreek <= 4.3 && Math.abs(x) <= 31) {
                            blk = pickTex(x, y, z, 105, bankMix);
                        } else if (onRingTrail || onCrossTrail) {
                            blk = pickTex(x, y, z, 106, trailMix);
                        } else {
                            blk = pickTex(x, y, z, 107, meadowMix);
                        }
                    } else if (y >= h - 1 && inValley && !isWater) {
                        blk = Blocks.DIRT;
                    } else {
                        blk = pickTex(x, y, z, 108, y < 14 ? deepMix : cliffMix);
                    }
                    bp.set(x, y, z, blk);
                }
                if (isWater) {
                    bp.set(x, 17, z, Blocks.WATER);
                }
            }
        }

        // Guarantee 0 water leaks: seal every riverbank & creek-bed block touching water at Y = 17!
        int[][] card = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int x = -32; x <= 32; x++) {
            for (int z = -12; z <= 12; z++) {
                if (bp.get(x, 17, z).is(Blocks.WATER)) {
                    if (bp.isAir(x, 16, z)) {
                        bp.set(x, 16, z, Blocks.GRAVEL);
                    }
                    for (int[] d : card) {
                        if (bp.isAir(x + d[0], 17, z + d[1])) {
                            bp.set(x + d[0], 17, z + d[1], Blocks.MOSSY_COBBLESTONE);
                            bp.set(x + d[0], 16, z + d[1], Blocks.STONE);
                        }
                    }
                }
            }
        }

        // 2) UNDERGROUND NATURAL MINE-CAVERN TUNNEL (Y = 12..15 — Safely 4 blocks below creek bed!)
        carveTunnel(bp, 0, -10, 0, 10, 12, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.OAK_WOOD);
        carveTunnel(bp, -10, 0, 10, 0, 12, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.OAK_WOOD);
        carveTunnel(bp, -10, 0, -10, 9, 12, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.OAK_WOOD);
        carveTunnel(bp, 10, 0, 10, -9, 12, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.OAK_WOOD);

        // 4 Natural Timber-Shored Cavern Stair Entrances surfacing safely on Y = 19 meadow clearings!
        carveTunnelStair(bp, 0, -16, 0, 1, 19, 12, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.STONE);
        carveTunnelStair(bp, 0, 16, 0, -1, 19, 12, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.STONE);
        carveTunnelStair(bp, -16, 9, 1, 0, 19, 12, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.STONE);
        carveTunnelStair(bp, 16, -9, -1, 0, 19, 12, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.STONE);

        // Rustic Timber Mine-Mouth Archways framing the 4 tunnel entrances (full 3-block headroom!)
        int[][] mineMouths = {{0, -16, 0}, {0, 16, 0}, {-16, 9, 1}, {16, -9, 1}};
        for (int[] m : mineMouths) {
            int mx = m[0], mz = m[1];
            boolean horiz = m[2] == 1;
            for (int y = 20; y <= 22; y++) {
                if (horiz) {
                    bp.set(mx, y, mz - 2, Blocks.SPRUCE_WOOD);
                    bp.set(mx, y, mz + 2, Blocks.SPRUCE_WOOD);
                } else {
                    bp.set(mx - 2, y, mz, Blocks.SPRUCE_WOOD);
                    bp.set(mx + 2, y, mz, Blocks.SPRUCE_WOOD);
                }
            }
            for (int w = -2; w <= 2; w++) {
                if (horiz) {
                    bp.set(mx, 23, mz + w, Blocks.DARK_OAK_WOOD);
                } else {
                    bp.set(mx + w, 23, mz, Blocks.DARK_OAK_WOOD);
                }
            }
            if (horiz) {
                bp.set(mx, 24, mz - 2, lantern(false));
                bp.set(mx, 24, mz + 2, lantern(false));
            } else {
                bp.set(mx - 2, 24, mz, lantern(false));
                bp.set(mx + 2, 24, mz, lantern(false));
            }
        }

        // 3) CENTERPIECE: MOSSY-STONE ARCH BRIDGE + CLIMBABLE TIMBER RANGER WATCHTOWER (Y = 24)!
        for (int z = -5; z <= 5; z++) {
            int py = Math.abs(z) <= 3 ? 20 : 19;
            for (int x = -3; x <= 3; x++) {
                boolean edge = Math.abs(x) == 3;
                bp.set(x, py, z, edge
                        ? pickTex(x, py, z, 201, bridgeEdgeMix)
                        : pickTex(x, py, z, 202, plankMix));
                if (Math.abs(z) == 3 || Math.abs(z) == 4) {
                    for (int y = 16; y < py; y++) {
                        if (edge || Math.abs(z) == 4) {
                            bp.set(x, y, z, Blocks.MOSSY_STONE_BRICKS);
                        }
                    }
                }
                if (edge && Math.abs(z) <= 3) {
                    bp.set(x, py + 1, z, Math.abs(z) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.SPRUCE_FENCE);
                }
            }
        }
        bp.set(-3, 22, 0, lantern(false));
        bp.set(3, 22, 0, lantern(false));

        // Central Timber & Mossy-Stone Ranger Watchtower (X = -3..3, Z = -10..-5)
        int[][] wtPosts = {{-3, -10}, {3, -10}, {-3, -5}, {3, -5}};
        for (int[] p : wtPosts) {
            for (int y = 19; y <= 28; y++) {
                bp.set(p[0], y, p[1], y <= 21 ? Blocks.MOSSY_STONE_BRICKS : Blocks.SPRUCE_WOOD);
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -10; z <= -5; z++) {
                boolean rim = (Math.abs(x) == 3 || z == -10 || z == -5);
                bp.set(x, 24, z, rim ? Blocks.DARK_OAK_WOOD : pickTex(x, 24, z, 205, deckMix));
                if (rim && !(x == -3 && z >= -8 && z <= -6) && !(Math.abs(x) == 3 && (z == -10 || z == -5))) {
                    bp.set(x, 25, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
        bp.set(2, 25, -9, Blocks.BARREL);
        bp.set(2, 25, -8, Blocks.OAK_PLANKS);

        // Pitched Rustic Spruce & Dark-Oak Roof Pyramid (Y = 28..31)
        for (int step = 0; step <= 3; step++) {
            int y = 28 + step;
            for (int x = -4 + step; x <= 4 - step; x++) {
                for (int z = -11 + step; z <= -4 - step; z++) {
                    boolean edge = (x == -4 + step || x == 4 - step || z == -11 + step || z == -4 - step);
                    bp.set(x, y, z, edge ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                }
            }
        }
        bp.set(0, 32, -7, Blocks.OCHRE_FROGLIGHT);

        // Wooden Stairway climbing from West Meadow (-8, 19, -7) East up onto Watchtower Deck (-3, 24, -7)
        buildStairRamp(bp, -8, -7, 1, 0, 19, 24, 1, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.SPRUCE_WOOD, true);

        // 4) TWO FLANKING RUSTIC FOOTBRIDGES AT X = -20 AND X = +20
        for (int bx : new int[]{-20, 20}) {
            int cz = (int) Math.round(creekZ(bx));
            for (int dz = -4; dz <= 4; dz++) {
                int py = Math.abs(dz) <= 2 ? 19 : 18;
                for (int dx = -2; dx <= 2; dx++) {
                    boolean edge = Math.abs(dx) == 2;
                    bp.set(bx + dx, py, cz + dz, edge ? Blocks.DARK_OAK_WOOD : pickTex(bx + dx, py, cz + dz, 210, deckMix));
                    if (Math.abs(dz) == 3 && edge) {
                        for (int y = 16; y < py; y++) {
                            bp.set(bx + dx, y, cz + dz, Blocks.SPRUCE_WOOD);
                        }
                    }
                }
                if (dz == 0) {
                    bp.set(bx - 2, 20, cz, lantern(false));
                    bp.set(bx + 2, 20, cz, lantern(false));
                }
            }
        }

        // 5) NORTH ZONE: WALK-THROUGH RANGER LOG CABIN & EXTERIOR SNIPER BALCONY
        for (int x = -5; x <= 5; x++) {
            for (int z = -27; z <= -21; z++) {
                boolean onX = (x == -5 || x == 5);
                boolean onZ = (z == -27 || z == -21);
                bp.set(x, 20, z, pickTex(x, 20, z, 301, deckMix));
                bp.set(x, 24, z, (onX || onZ) ? Blocks.DARK_OAK_WOOD : Blocks.SPRUCE_PLANKS);
                if (!onX && !onZ) {
                    for (int y = 21; y <= 23; y++) {
                        bp.set(x, y, z, Blocks.AIR);
                    }
                    continue;
                }
                boolean doorS = (z == -21 && Math.abs(x) <= 1);
                boolean doorW = (x == -5 && z == -24);
                boolean doorE = (x == 5 && z == -24);
                boolean winN = (z == -27 && Math.abs(x) == 2);
                boolean winS = (z == -21 && Math.abs(x) == 3);
                for (int y = 21; y <= 23; y++) {
                    if ((doorS || doorW || doorE) && y <= 22) {
                        bp.set(x, y, z, Blocks.AIR);
                        continue;
                    }
                    if ((winN || winS) && y == 22) {
                        bp.set(x, y, z, Blocks.AIR);
                        continue;
                    }
                    boolean corner = onX && onZ;
                    bp.set(x, y, z, corner
                            ? Blocks.SPRUCE_WOOD
                            : (y == 21 ? Blocks.MOSSY_COBBLESTONE : pickTex(x, y, z, 302, cabinWallMix)));
                }
            }
        }
        // Solid Pitched A-Frame Cabin Roof (Y = 25..28) + Timber Gable Ends + Stone Chimney
        for (int step = 0; step <= 3; step++) {
            int zN = -28 + step;
            int zS = -20 - step;
            int ry = 25 + step;
            for (int x = -6; x <= 6; x++) {
                Block roofBlk = (step == 0 || Math.abs(x) == 6) ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS;
                bp.set(x, ry, zN, roofBlk);
                bp.set(x, ry, zS, roofBlk);
                if (step < 3) {
                    bp.set(x, ry, zN + 1, Blocks.SPRUCE_PLANKS);
                    bp.set(x, ry, zS - 1, Blocks.SPRUCE_PLANKS);
                }
            }
            for (int z = zN + 1; z <= zS - 1; z++) {
                bp.set(-5, ry, z, Blocks.STRIPPED_SPRUCE_WOOD);
                bp.set(5, ry, z, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        for (int y = 21; y <= 29; y++) {
            bp.set(4, y, -26, pickTex(4, y, -26, 304, chimneyMix));
        }
        bp.set(0, 23, -24, lantern(true));

        // South Exterior Sniper Balcony (X = -5..5, Z = -20..-18, Y = 24) + West Stair Ramp
        for (int x = -5; x <= 5; x++) {
            for (int z = -20; z <= -18; z++) {
                bp.set(x, 24, z, z == -18 ? Blocks.DARK_OAK_WOOD : Blocks.OAK_PLANKS);
                if (z == -18 && Math.abs(x) % 2 == 1) {
                    bp.set(x, 25, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
        for (int px : new int[]{-5, 5}) {
            for (int y = 20; y <= 23; y++) {
                bp.set(px, y, -18, Blocks.SPRUCE_WOOD);
            }
        }
        buildStairRamp(bp, -9, -19, 1, 0, 20, 24, 0, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.SPRUCE_WOOD, true);

        // Stacked Cut Spruce Log Piles flanking the Cabin
        int[][] logPiles = {{8, -23}, {-9, -25}};
        for (int[] lp : logPiles) {
            int lx = lp[0], lz = lp[1];
            int lh = getH.apply(lx, lz);
            for (int k = 0; k <= 2; k++) {
                bp.set(lx + k, lh + 1, lz, Blocks.SPRUCE_WOOD);
                bp.set(lx + k, lh + 1, lz + 1, Blocks.STRIPPED_SPRUCE_WOOD);
                bp.set(lx + k, lh + 2, lz, Blocks.SPRUCE_WOOD);
            }
        }

        // 6) WEST ZONE: WALK-THROUGH HOLLOW FALLEN GIANT REDWOOD TRUNK & HUNTER'S BLIND
        for (int x = -26; x <= -15; x++) {
            int bh = getH.apply(x, -10);
            for (int z = -12; z <= -8; z++) {
                boolean edge = (z == -12 || z == -8);
                bp.set(x, bh, z, Blocks.STRIPPED_SPRUCE_WOOD);
                bp.set(x, bh + 4, z, edge ? Blocks.MOSS_BLOCK : pickTex(x, bh + 4, z, 401, redwoodTopMix));
                if (edge) {
                    for (int y = bh + 1; y <= bh + 3; y++) {
                        bp.set(x, y, z, pickTex(x, y, z, 402, redwoodSideMix));
                    }
                } else {
                    for (int y = bh + 1; y <= bh + 3; y++) {
                        bp.set(x, y, z, Blocks.AIR);
                    }
                }
            }
        }
        bp.set(-20, getH.apply(-20, -10) + 3, -10, lantern(true));

        // Elevated Woodland Hunter's Blind (X = -26..-22, Z = 10..14, Y = 23) + Timber Stair
        fillBox(bp, -26, 23, 10, -22, 23, 14, Blocks.OAK_PLANKS);
        int[][] blindPosts = {{-26, 10}, {-22, 10}, {-26, 14}, {-22, 14}};
        for (int[] p : blindPosts) {
            for (int y = getH.apply(p[0], p[1]); y <= 26; y++) {
                bp.set(p[0], y, p[1], Blocks.SPRUCE_WOOD);
            }
        }
        fillBox(bp, -26, 27, 10, -22, 27, 14, persistentLeaves(Blocks.SPRUCE_LEAVES));
        for (int z = 11; z <= 13; z++) {
            bp.set(-26, 24, z, Blocks.SPRUCE_FENCE);
        }
        buildStairRamp(bp, -19, 12, -1, 0, 20, 23, 0, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.SPRUCE_WOOD, true);

        // 7) EAST ZONE: MOSSY STONE RUIN OUTPOST (X = 18..26, Z = -18..-11, Y = 20..24)
        for (int x = 18; x <= 26; x++) {
            for (int z = -18; z <= -11; z++) {
                boolean onX = (x == 18 || x == 26);
                boolean onZ = (z == -18 || z == -11);
                int fh = 20;
                bp.set(x, fh, z, pickTex(x, fh, z, 501, ruinFloorMix));
                bp.set(x, fh - 1, z, Blocks.STONE);
                if (!onX && !onZ) {
                    for (int y = fh + 1; y <= fh + 3; y++) {
                        bp.set(x, y, z, Blocks.AIR);
                    }
                    continue;
                }
                boolean breachW = (x == 18 && z >= -15 && z <= -13);
                boolean breachS = (z == -11 && x >= 21 && x <= 23);
                boolean winN = (z == -18 && (x == 21 || x == 23));
                for (int y = fh + 1; y <= fh + 3; y++) {
                    if ((breachW || breachS) && y <= fh + 2) {
                        bp.set(x, y, z, Blocks.AIR);
                        continue;
                    }
                    if (winN && y == fh + 2) {
                        bp.set(x, y, z, Blocks.AIR);
                        continue;
                    }
                    bp.set(x, y, z, pickTex(x, y, z, 502, ruinWallMix));
                }
            }
        }
        for (int x = 22; x <= 26; x++) {
            for (int z = -18; z <= -11; z++) {
                bp.set(x, 24, z, pickTex(x, 24, z, 503, ruinDeckMix));
            }
        }
        for (int z = -18; z <= -11; z += 2) {
            bp.set(22, 25, z, Blocks.MOSSY_STONE_BRICKS);
        }
        buildStairRamp(bp, 24, -7, 0, -1, 20, 24, 0, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_COBBLESTONE, true);

        // 8) SOUTH ZONE: WOODLAND RANGER TENT CAMP & CAMPFIRE RING
        buildTent(bp, -12, 19, -8, 24, 20, Blocks.WOOL.green());
        buildTent(bp, 8, 19, 12, 24, 20, Blocks.WOOL.white());
        bp.set(0, 20, 22, Blocks.MAGMA_BLOCK);
        for (int[] d : card) {
            bp.set(d[0], 20, 22 + d[1], Blocks.COBBLESTONE);
        }
        int[][] crates = {{-5, 22}, {5, 22}, {-4, 15}, {4, 15}};
        for (int[] c : crates) {
            int ch = getH.apply(c[0], c[1]);
            bp.set(c[0], ch + 1, c[1], Blocks.HAY_BLOCK);
            bp.set(c[0] + 1, ch + 1, c[1], Blocks.BARREL);
        }

        // 9) SCULPTED MOSSY GRANITE BOULDERS FOR NATURAL GUNFIGHT COVER
        int[][] boulders = {
                {-11, -13, 2, 2, 2, 601}, {11, -14, 2, 2, 2, 602},
                {-12, 12, 2, 2, 2, 603}, {12, 12, 2, 2, 2, 604},
                {-22, 5, 2, 2, 2, 605}, {22, 14, 3, 2, 2, 606},
                {8, -3, 2, 1, 2, 607}, {-9, 5, 2, 1, 2, 608},
                {14, 5, 2, 2, 2, 609}, {-14, -20, 2, 2, 2, 610}
        };
        for (int[] b : boulders) {
            buildBoulder(bp, b[0], getH.apply(b[0], b[1]), b[1], b[2], b[3], b[4], b[5]);
        }

        // 10) LUSH ALPINE PINES & BROAD MEADOW OAKS FRAMING THE CLIFF RIM & VALLEY
        for (int i = 0; i < 18; i++) {
            double ang = (i * Math.PI * 2.0) / 18.0 + 0.12;
            double rad = 33.5 + (i % 2) * 1.4;
            int tx = (int) Math.round(Math.cos(ang) * rad);
            int tz = (int) Math.round(Math.sin(ang) * rad);
            if (!topMap.containsKey(xzKey.apply(tx, tz))) {
                continue;
            }
            int ty = getH.apply(tx, tz);
            if (i % 3 == 0) {
                buildOakTree(bp, tx, ty, tz, 6);
            } else {
                buildPineTree(bp, tx, ty, tz, 8 + (i % 3));
            }
        }
        int[][] valleyTrees = {
                {-27, -18, 0, 8}, {27, -20, 0, 9},
                {-28, 3, 1, 6}, {28, 3, 1, 6},
                {-20, 22, 0, 8}, {20, 22, 0, 8}
        };
        for (int[] vt : valleyTrees) {
            buildPineTree(bp, vt[0], getH.apply(vt[0], vt[1]), vt[1], vt[2] == 1 ? 7 : vt[3]);
        }

        // Wildflowers, Tall Ferns & Grass Tufts dotting the meadow
        for (int x = -29; x <= 29; x += 2) {
            for (int z = -29; z <= 29; z += 2) {
                if (Math.hypot(x, z) > 29.5) {
                    continue;
                }
                int h = getH.apply(x, z);
                BlockState topState = bp.get(x, h, z);
                if ((topState.is(Blocks.GRASS_BLOCK) || topState.is(Blocks.MOSS_BLOCK))
                        && bp.isAir(x, h + 1, z)
                        && hash2(x, z, 777) < 0.24) {
                    double fl = hash2(x, z, 778);
                    Block plant = fl < 0.45 ? Blocks.SHORT_GRASS
                            : (fl < 0.75 ? Blocks.FERN : (fl < 0.88 ? Blocks.POPPY : Blocks.DANDELION));
                    bp.set(x, h + 1, z, plant);
                }
            }
        }

        // 11) 8 EQUIDISTANT, NATURAL-COVER FFA GUN GAME SPAWNS (S1..S8)
        Object[][] ffaSpawns = {
                {0, -29, "S1 · North Pines"},
                {20, -21, "S2 · NE Ridge"},
                {28, -4, "S3 · East Ruin Creek"},
                {20, 19, "S4 · SE Boulders"},
                {0, 28, "S5 · South Camp"},
                {-19, 19, "S6 · SW Hunter Blind"},
                {-28, -3, "S7 · West Redwood"},
                {-20, -20, "S8 · NW Lumber Yard"}
        };
        for (int i = 0; i < ffaSpawns.length; i++) {
            int sx = (int) ffaSpawns[i][0];
            int sz = (int) ffaSpawns[i][1];
            String lbl = (String) ffaSpawns[i][2];
            int sy = Math.max(18, getH.apply(sx, sz));
            fillBox(bp, sx - 1, sy, sz - 1, sx + 1, sy, sz + 1, Blocks.MOSSY_STONE_BRICKS);
            bp.set(sx, sy, sz, Blocks.EMERALD_BLOCK);
            fillBox(bp, sx - 1, sy + 1, sz - 1, sx + 1, sy + 3, sz + 1, Blocks.AIR);
            bp.spawns().add(new SpawnPoint(i + 1, lbl, sx, sy, sz));
        }

        // 12) FINAL ANTI-COLLAPSE & WATER-CONTAINMENT SEAL PASS
        // Guarantee ZERO sand/gravel blocks ever sit over hollow air (which would fall into tunnels and breach the creek!),
        // and guarantee EVERY water block sits on a solid non-falling bed with fully sealed walls.
        boolean changed;
        do {
            changed = false;
            List<int[]> unsupportedFalling = new ArrayList<>();
            for (Map.Entry<Long, BlockState> entry : bp.rawBlocks().entrySet()) {
                if (!(entry.getValue().getBlock() instanceof FallingBlock)) {
                    continue;
                }
                long k = entry.getKey();
                int x = Blueprint.unpackX(k);
                int y = Blueprint.unpackY(k);
                int z = Blueprint.unpackZ(k);
                BlockState below = bp.get(x, y - 1, z);
                if (below.isAir() || below.is(Blocks.WATER)) {
                    unsupportedFalling.add(new int[]{x, y, z});
                }
            }
            for (int[] p : unsupportedFalling) {
                bp.set(p[0], p[1], p[2], Blocks.MOSSY_COBBLESTONE);
                changed = true;
            }
        } while (changed);

        List<int[]> waterCells = new ArrayList<>();
        for (Map.Entry<Long, BlockState> entry : bp.rawBlocks().entrySet()) {
            if (entry.getValue().is(Blocks.WATER)) {
                long k = entry.getKey();
                waterCells.add(new int[]{Blueprint.unpackX(k), Blueprint.unpackY(k), Blueprint.unpackZ(k)});
            }
        }
        for (int[] w : waterCells) {
            int wx = w[0], wy = w[1], wz = w[2];
            BlockState floor = bp.get(wx, wy - 1, wz);
            if (floor.isAir() || floor.getBlock() instanceof FallingBlock) {
                bp.set(wx, wy - 1, wz, Blocks.MOSSY_COBBLESTONE);
            }
            for (int[] d : card) {
                int nx = wx + d[0], nz = wz + d[1];
                BlockState adj = bp.get(nx, wy, nz);
                if (adj.isAir()) {
                    bp.set(nx, wy, nz, Blocks.MOSSY_COBBLESTONE);
                    if (bp.isAir(nx, wy - 1, nz) || bp.get(nx, wy - 1, nz).getBlock() instanceof FallingBlock) {
                        bp.set(nx, wy - 1, nz, Blocks.STONE);
                    }
                }
            }
        }

        return bp;
    }
}
