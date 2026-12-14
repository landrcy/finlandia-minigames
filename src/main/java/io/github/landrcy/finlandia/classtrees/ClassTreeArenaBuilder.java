package io.github.landrcy.finlandia.classtrees;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Procedural builder for <b>Class Trees</b> ({@code finlandia:class_trees}):
 * <ul>
 *   <li><b>Floating 5-Wing Colored Pentagonal Sky Hall ({@code Y = 92})</b> directly above the battleground,
 *       with a glass-rimmed open central drop-shaft so players jump straight down to fight!</li>
 *   <li><b>5 Color-Themed Class Wings</b> (Crimson Sword, Emerald Archer, Amber Axe, Arcane Purple Magic,
 *       Electric Cyan Brawler) each featuring a Class Master podium AND a glowing 3D branching tree wall mural!</li>
 *   <li><b>South 1v1 Duel Pad Balcony</b> + dedicated fenced <b>1v1 Duel Pit</b> at {@code (76, 64, 0)}!</li>
 *   <li><b>Multi-Zone Drop-In FFA Battleground ({@code Y = 64}, radius 42)</b> with a Stone/Quartz Center Coliseum,
 *       5 themed outer biome sectors mirroring the 5 classes overhead, sniper perches, and 5 perimeter launch pads!</li>
 * </ul>
 */
public final class ClassTreeArenaBuilder {

    public static final int ARENA_Y = 64;
    public static final int LOBBY_Y = 92;
    public static final int ARENA_RADIUS = 42;
    public static final int LOBBY_RADIUS = 23;
    public static final int DROP_HOLE_RADIUS = 5;

    public static final int DUEL_CENTER_X = 78;
    public static final int DUEL_CENTER_Z = 0;
    public static final int DUEL_HALF = 12;

    private static volatile boolean built = false;

    private ClassTreeArenaBuilder() {}

    public static void ensureBuilt(ServerLevel level) {
        if (built && !level.getBlockState(new BlockPos(0, ARENA_Y, 0)).isAir()
                && !level.getBlockState(new BlockPos(0, LOBBY_Y, 10)).isAir()) {
            return;
        }
        Map<BlockPos, BlockState> blocks = computeBlocks();
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS);
        }
        built = true;
    }

    public static void resetBuiltFlag() {
        built = false;
    }

    public static Vec3 getLobbySpawn() {
        return new Vec3(0.5, LOBBY_Y + 1.0, 9.5);
    }

    public static Vec3 getDuelPadCenter() {
        return new Vec3(0.5, LOBBY_Y + 1.0, 19.5);
    }

    public static Vec3 getDuelSpawnA() {
        return new Vec3(DUEL_CENTER_X - 7.5, ARENA_Y + 1.0, DUEL_CENTER_Z + 0.5);
    }

    public static Vec3 getDuelSpawnB() {
        return new Vec3(DUEL_CENTER_X + 8.5, ARENA_Y + 1.0, DUEL_CENTER_Z + 0.5);
    }

    public static Vec3 getWingNpcPos(ClassBranch branch) {
        double rad = Math.toRadians(branch.wingAngleDeg);
        // 0° = North (-Z), 72° = ENE, 144° = SSE, 216° = SSW, 288° = WNW
        double r = 15.5;
        double x = Math.sin(rad) * r;
        double z = -Math.cos(rad) * r;
        return new Vec3(x + 0.5, LOBBY_Y + 1.0, z + 0.5);
    }

    public static boolean isInSkyHall(Vec3 pos) {
        return pos.y >= LOBBY_Y - 4.0 && Math.hypot(pos.x, pos.z) <= LOBBY_RADIUS + 8.0;
    }

    public static boolean isOnDuelPad(Vec3 pos) {
        Vec3 pad = getDuelPadCenter();
        return Math.abs(pos.y - pad.y) <= 2.2
                && Math.abs(pos.x - pad.x) <= 2.8
                && Math.abs(pos.z - pad.z) <= 2.8;
    }

    public static boolean isInDuelPit(Vec3 pos) {
        return Math.abs(pos.x - DUEL_CENTER_X) <= DUEL_HALF + 2.0
                && Math.abs(pos.z - DUEL_CENTER_Z) <= DUEL_HALF + 2.0;
    }

    public static Vec3[] getLaunchPadCenters() {
        Vec3[] pads = new Vec3[5];
        for (int i = 0; i < 5; i++) {
            double rad = Math.toRadians(i * 72.0 + 36.0);
            pads[i] = new Vec3(Math.sin(rad) * 32.0 + 0.5, ARENA_Y + 1.0, -Math.cos(rad) * 32.0 + 0.5);
        }
        return pads;
    }

    public static Map<BlockPos, BlockState> computeBlocks() {
        Map<BlockPos, BlockState> map = new LinkedHashMap<>(45_000);

        buildFfaBattleground(map);
        buildFiveWingSkyHall(map);
        buildOneVsOneDuelPit(map);

        return map;
    }

    private static void buildFfaBattleground(Map<BlockPos, BlockState> map) {
        int r = ARENA_RADIUS;
        for (int x = -r - 2; x <= r + 2; x++) {
            for (int z = -r - 2; z <= r + 2; z++) {
                double dist = Math.hypot(x, z);
                if (dist > r + 1.5) continue;

                // Solid bedrock-style deep base under floor
                map.put(new BlockPos(x, ARENA_Y - 1, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState());

                if (dist > r - 1.2) {
                    // Perimeter castle battlement wall (3-4 blocks high so nobody gets knocked off into void)
                    map.put(new BlockPos(x, ARENA_Y, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    int wallH = ((x + z) & 1) == 0 ? 4 : 3;
                    for (int dy = 1; dy <= wallH; dy++) {
                        map.put(new BlockPos(x, ARENA_Y + dy, z),
                                dy == wallH ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    }
                    continue;
                }

                // Determine sector (0..4) matching the 5 classes overhead!
                ClassBranch sector = sectorFor(x, z);

                if (dist <= 6.5) {
                    // Center Drop Landing Ring — soft quartz & glowing beacon ring
                    BlockState floor = (dist > 5.2)
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : (((x + z) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                    map.put(new BlockPos(x, ARENA_Y, z), floor);
                } else if (dist <= 16.5) {
                    // Inner Coliseum Combat Floor (crisp smooth stone bricks & polished andesite)
                    BlockState floor = (Math.abs(dist - 16.0) < 0.8)
                            ? sector.primaryBlock().defaultBlockState()
                            : (((x ^ z) & 3) == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    map.put(new BlockPos(x, ARENA_Y, z), floor);
                } else {
                    // 5 Outer Biome-Themed Class Sectors!
                    BlockState floor = switch (sector) {
                        case SWORD -> (((x + z) & 3) == 0 ? Blocks.NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
                        case ARCHER -> (((x * 3 + z) & 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
                        case AXE -> (((x + z) & 2) == 0 ? Blocks.COARSE_DIRT : Blocks.SPRUCE_PLANKS).defaultBlockState();
                        case MAGIC -> (((x + z) & 3) == 0 ? Blocks.AMETHYST_BLOCK : Blocks.DEEPSLATE_TILES).defaultBlockState();
                        case BRAWLER -> (((x + z) & 2) == 0 ? Blocks.PRISMARINE_BRICKS : Blocks.CONCRETE.lightGray()).defaultBlockState();
                    };
                    map.put(new BlockPos(x, ARENA_Y, z), floor);
                }
            }
        }

        // 4 Inner Coliseum Cover Pillars (clean sightlines for melee & bows)
        int[][] pillars = {{11, 11}, {-11, 11}, {11, -11}, {-11, -11}};
        for (int[] p : pillars) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int dy = 1; dy <= 5; dy++) {
                        map.put(new BlockPos(p[0] + dx, ARENA_Y + dy, p[1] + dz),
                                dy == 5 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
                    }
                }
            }
        }

        // 5 Themed Sector Landmarks (radius ~27)
        for (ClassBranch b : ClassBranch.values()) {
            double rad = Math.toRadians(b.wingAngleDeg);
            int cx = (int) Math.round(Math.sin(rad) * 27.0);
            int cz = (int) Math.round(-Math.cos(rad) * 27.0);
            switch (b) {
                case SWORD -> {
                    // Crimson Keep Ruin Archway
                    for (int dy = 1; dy <= 6; dy++) {
                        map.put(new BlockPos(cx - 3, ARENA_Y + dy, cz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                        map.put(new BlockPos(cx + 3, ARENA_Y + dy, cz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                    }
                    for (int dx = -3; dx <= 3; dx++) {
                        map.put(new BlockPos(cx + dx, ARENA_Y + 6, cz), Blocks.CONCRETE.red().defaultBlockState());
                    }
                    map.put(new BlockPos(cx, ARENA_Y + 7, cz), Blocks.GLOWSTONE.defaultBlockState());
                }
                case ARCHER -> {
                    // Elevated Wooden Sniper Perch with accessible stair steps!
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            map.put(new BlockPos(cx + dx, ARENA_Y + 4, cz + dz), Blocks.OAK_PLANKS.defaultBlockState());
                        }
                    }
                    for (int dy = 1; dy <= 4; dy++) {
                        map.put(new BlockPos(cx - 2, ARENA_Y + dy, cz - 2), Blocks.OAK_LOG.defaultBlockState());
                        map.put(new BlockPos(cx + 2, ARENA_Y + dy, cz - 2), Blocks.OAK_LOG.defaultBlockState());
                        map.put(new BlockPos(cx - 2, ARENA_Y + dy, cz + 2), Blocks.OAK_LOG.defaultBlockState());
                        map.put(new BlockPos(cx + 2, ARENA_Y + dy, cz + 2), Blocks.OAK_LOG.defaultBlockState());
                    }
                    // Full continuous stair ramp all the way up to Y+4!
                    for (int step = 1; step <= 4; step++) {
                        map.put(new BlockPos(cx - 2 - (4 - step), ARENA_Y + step, cz), Blocks.OAK_PLANKS.defaultBlockState());
                    }
                    map.put(new BlockPos(cx, ARENA_Y + 5, cz + 2), Blocks.TARGET.defaultBlockState());
                }
                case AXE -> {
                    // Viking Timber Arena Log Stack + Anvil Forge
                    for (int dx = -3; dx <= 3; dx++) {
                        map.put(new BlockPos(cx + dx, ARENA_Y + 1, cz - 2), Blocks.SPRUCE_LOG.defaultBlockState());
                        map.put(new BlockPos(cx + dx, ARENA_Y + 2, cz - 2), Blocks.SPRUCE_LOG.defaultBlockState());
                    }
                    map.put(new BlockPos(cx, ARENA_Y + 1, cz + 1), Blocks.ANVIL.defaultBlockState());
                    map.put(new BlockPos(cx - 2, ARENA_Y + 1, cz + 1), Blocks.CAMPFIRE.defaultBlockState());
                }
                case MAGIC -> {
                    // Glowing Amethyst Arcane Spire Cluster
                    for (int dy = 1; dy <= 7; dy++) {
                        map.put(new BlockPos(cx, ARENA_Y + dy, cz),
                                dy == 7 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.AMETHYST_BLOCK.defaultBlockState());
                    }
                    for (int[] off : new int[][]{{2, 1}, {-2, 1}, {0, -2}}) {
                        for (int dy = 1; dy <= 4; dy++) {
                            map.put(new BlockPos(cx + off[0], ARENA_Y + dy, cz + off[1]), Blocks.CONCRETE.purple().defaultBlockState());
                        }
                    }
                }
                case BRAWLER -> {
                    // Mini Cyan Boxing Ring inside the Brawler Sector!
                    for (int dx = -4; dx <= 4; dx++) {
                        for (int dz = -4; dz <= 4; dz++) {
                            if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                                map.put(new BlockPos(cx + dx, ARENA_Y + 1, cz + dz), Blocks.CONCRETE.cyan().defaultBlockState());
                                map.put(new BlockPos(cx + dx, ARENA_Y + 2, cz + dz), Blocks.CONCRETE.cyan().defaultBlockState());
                                map.put(new BlockPos(cx + dx, ARENA_Y + 3, cz + dz), Blocks.SEA_LANTERN.defaultBlockState());
                            } else if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) {
                                map.put(new BlockPos(cx + dx, ARENA_Y, cz + dz),
                                        (Math.abs(dx) <= 1 && Math.abs(dz) <= 1)
                                                ? Blocks.WOOL.cyan().defaultBlockState()
                                                : Blocks.CONCRETE.white().defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        // 5 Perimeter Launch Pads (Slime + Emerald Border)
        for (Vec3 pad : getLaunchPadCenters()) {
            int px = (int) Math.floor(pad.x);
            int pz = (int) Math.floor(pad.z);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    map.put(new BlockPos(px + dx, ARENA_Y, pz + dz),
                            (dx == 0 && dz == 0) ? Blocks.SLIME_BLOCK.defaultBlockState() : Blocks.EMERALD_BLOCK.defaultBlockState());
                }
            }
        }
    }

    private static void buildFiveWingSkyHall(Map<BlockPos, BlockState> map) {
        int r = LOBBY_RADIUS;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double dist = Math.hypot(x, z);
                if (dist > r) continue;

                // Open Central Drop Shaft right down to the arena below!
                if (dist < DROP_HOLE_RADIUS) {
                    continue;
                }

                // Transparent Glass Viewing Ring around the Drop Hole!
                if (dist < DROP_HOLE_RADIUS + 2.5) {
                    map.put(new BlockPos(x, LOBBY_Y, z),
                            dist < DROP_HOLE_RADIUS + 1.0
                                    ? Blocks.SEA_LANTERN.defaultBlockState()
                                    : Blocks.STAINED_GLASS.lightBlue().defaultBlockState());
                    continue;
                }

                ClassBranch wing = sectorFor(x, z);
                // Main Sky Hall Floor: sleek quartz & colored wing inlay!
                BlockState floor;
                if (dist > r - 1.3) {
                    floor = wing.primaryBlock().defaultBlockState();
                    // Glass safety balustrade around outer sky-hall rim
                    map.put(new BlockPos(x, LOBBY_Y + 1, z), Blocks.STAINED_GLASS_PANE.white().defaultBlockState());
                } else if (dist > 11.5) {
                    floor = (((x + z) & 2) == 0) ? wing.accentBlock().defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
                } else {
                    floor = (((x + z) & 1) == 0) ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState();
                }
                map.put(new BlockPos(x, LOBBY_Y, z), floor);
            }
        }

        // 5 Colored Class Wings: Runway Carpet, Podium & Glowing 3D Branching Skill-Tree Wall Mural!
        for (ClassBranch branch : ClassBranch.values()) {
            double rad = Math.toRadians(branch.wingAngleDeg);
            double sin = Math.sin(rad);
            double cos = -Math.cos(rad);
            double perpX = -cos;
            double perpZ = sin;

            // Colored Wing Runway Carpet from center ring out to Class Master Podium
            for (double d = 8.0; d <= 19.0; d += 0.65) {
                for (double w = -1.2; w <= 1.2; w += 0.65) {
                    int bx = (int) Math.round(sin * d + perpX * w);
                    int bz = (int) Math.round(cos * d + perpZ * w);
                    map.put(new BlockPos(bx, LOBBY_Y, bz),
                            Math.abs(w) < 0.7 ? branch.primaryBlock().defaultBlockState() : branch.trimBlock().defaultBlockState());
                }
            }

            // Class Master Podium at r=15.5
            Vec3 npc = getWingNpcPos(branch);
            int nx = (int) Math.floor(npc.x);
            int nz = (int) Math.floor(npc.z);
            map.put(new BlockPos(nx, LOBBY_Y, nz), Blocks.GOLD_BLOCK.defaultBlockState());

            // Glowing 3D Branching Evolution Tree Wall Backdrop at r=20.5 behind each Class Master!
            double wallD = 20.5;
            for (int w = -4; w <= 4; w++) {
                int wx = (int) Math.round(sin * wallD + perpX * w);
                int wz = (int) Math.round(cos * wallD + perpZ * w);
                for (int dy = 1; dy <= 6; dy++) {
                    // Draw a visual glowing branching tree silhouette on the backdrop wall!
                    boolean isNode = (dy == 2 && w == 0)                       // Tier 1 Starter node
                            || (dy == 4 && (w == -2 || w == 2))                // Tier 2 Branch nodes
                            || (dy == 6 && (w == -3 || w == -1 || w == 1 || w == 3)); // Tier 3 Apex nodes
                    boolean isBranch = (dy == 3 && Math.abs(w) <= 2)
                            || (dy == 5 && (Math.abs(w) == 1 || Math.abs(w) == 2 || Math.abs(w) == 3));
                    BlockState wallState = isNode
                            ? Blocks.SEA_LANTERN.defaultBlockState()
                            : (isBranch ? branch.primaryBlock().defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    map.put(new BlockPos(wx, LOBBY_Y + dy, wz), wallState);
                }
            }
        }

        // Dedicated South 1v1 Duel Pad Balcony at (0, LOBBY_Y, 19.5)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = 16; dz <= 23; dz++) {
                boolean rim = (Math.abs(dx) == 3 || dz == 23);
                boolean padCore = (Math.abs(dx) <= 1 && dz >= 18 && dz <= 20);
                BlockState st = padCore
                        ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : (rim ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.CONCRETE.yellow().defaultBlockState());
                map.put(new BlockPos(dx, LOBBY_Y, dz), st);
                if (rim) {
                    map.put(new BlockPos(dx, LOBBY_Y + 1, dz), Blocks.GOLD_BLOCK.defaultBlockState());
                }
            }
        }
        // Overhead glowing Duel Arch
        for (int dy = 1; dy <= 4; dy++) {
            map.put(new BlockPos(-2, LOBBY_Y + dy, 22), Blocks.QUARTZ_PILLAR.defaultBlockState());
            map.put(new BlockPos(2, LOBBY_Y + dy, 22), Blocks.QUARTZ_PILLAR.defaultBlockState());
        }
        for (int dx = -2; dx <= 2; dx++) {
            map.put(new BlockPos(dx, LOBBY_Y + 4, 22),
                    dx == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState());
        }
    }

    private static void buildOneVsOneDuelPit(Map<BlockPos, BlockState> map) {
        for (int dx = -DUEL_HALF; dx <= DUEL_HALF; dx++) {
            for (int dz = -DUEL_HALF; dz <= DUEL_HALF; dz++) {
                int x = DUEL_CENTER_X + dx;
                int z = DUEL_CENTER_Z + dz;
                boolean edge = (Math.abs(dx) == DUEL_HALF || Math.abs(dz) == DUEL_HALF);
                map.put(new BlockPos(x, ARENA_Y - 1, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                if (edge) {
                    map.put(new BlockPos(x, ARENA_Y, z), Blocks.GOLD_BLOCK.defaultBlockState());
                    for (int dy = 1; dy <= 5; dy++) {
                        map.put(new BlockPos(x, ARENA_Y + dy, z),
                                dy == 5 ? Blocks.SEA_LANTERN.defaultBlockState()
                                        : ((Math.abs(dx) == DUEL_HALF && Math.abs(dz) == DUEL_HALF)
                                        ? Blocks.QUARTZ_PILLAR.defaultBlockState()
                                        : Blocks.STAINED_GLASS.white().defaultBlockState()));
                    }
                } else {
                    BlockState floor = (dx == 0)
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : (((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    map.put(new BlockPos(x, ARENA_Y, z), floor);
                }
            }
        }
    }

    private static ClassBranch sectorFor(int x, int z) {
        double deg = Math.toDegrees(Math.atan2(x, -z));
        if (deg < 0) deg += 360.0;
        int idx = (int) Math.floor(((deg + 36.0) % 360.0) / 72.0);
        ClassBranch[] all = ClassBranch.values();
        return all[Math.floorMod(idx, all.length)];
    }
}
