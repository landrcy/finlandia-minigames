package io.github.landrcy.finlandia.skywars;

import io.github.landrcy.finlandia.core.GalleryVoxelKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static io.github.landrcy.finlandia.core.GalleryVoxelKit.*;

/**
 * Procedural builder &amp; fast resetter for Finlandia's 8 custom <b>SkyWars</b> maps across 5 scales
 * (Mini 4P → Small 8P → Medium 8P → Large 12P → Mega 16P) inside {@code finlandia:skywars}:
 * <ul>
 *   <li><b>Mini · 4P — Clockwork Observatory</b>: 34×34 Brass Astrolabe Mid, sunken Enchanting Pit &amp; overhead Armillary Rings</li>
 *   <li><b>Small · 8P — Cherry Shrine</b>: Fast-rush Pagoda Mid, Koi Moat, 4 Torii Gates &amp; 8 Cherry islets</li>
 *   <li><b>Small · 8P — Sunken Aqueduct</b>: 46×46 Roman Cistern, Triumphal Rotunda, 4 elevated Viaducts &amp; 4 Semi-Mid Ruins</li>
 *   <li><b>Medium · 8P — Frostspire</b> (default): Blue-Ice Glacier Mid, 4 curved ice spires &amp; 8 Snow Pine crags</li>
 *   <li><b>Medium · 8P — Shattered Citadel</b>: 58×58 3-Level Fractured Fortress, Vault Crypt, Sky-Arches &amp; 4 Outposts</li>
 *   <li><b>Large · 8P — Magma Forge</b>: Arched Foundry Dome, sunken lava caldera, 4 sub-islands &amp; 8 Volcanic crags</li>
 *   <li><b>Large · 12P — Jade Pagoda Gorge</b>: 68×68 Twin Gorge, Koi River, 3-Tier Open Jade Pagoda &amp; 4 Lantern Shrines</li>
 *   <li><b>Mega · 16P — Aetherium Colossus</b>: 84×84 Multi-Deck Sky-Shipyard, Reactor Undercroft &amp; 8 Ring Sanctums</li>
 * </ul>
 */
public final class SkyWarsArenaBuilder {

    public static final int MAX_PLAYERS = 16;
    public static final int CHESTS_PER_STARTER_ISLAND = 3;
    public static final int MAIN_ISLAND_CHEST_COUNT = 8;

    public static final int MAIN_ISLAND_Y = 94;
    public static final int STARTER_ISLAND_Y = MAIN_ISLAND_Y + SkyWarsMapSize.DEFAULT.getStarterYOffset();
    public static final int CAGE_FLOOR_Y = SkyWarsMapSize.DEFAULT.getCageFloorY();

    public static final int VOID_Y = 52;
    public static final int BUILD_MIN_Y = 58;
    public static final int BUILD_MAX_Y = 164;
    public static final int ARENA_HORIZONTAL_LIMIT = 120;

    public static final int LOBBY_Y = 148;
    public static final int LOBBY_HALF_SIZE = 7;

    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, LOBBY_Y + 1.0, 0.5);

    /** Default 8-player maximally spaced assignment order (kept for backward compatibility). */
    public static final int[] SPAWN_ASSIGNMENT_ORDER = {0, 4, 2, 6, 1, 5, 3, 7};
    private static final int[] SPAWN_ORDER_4 = {0, 2, 1, 3};
    private static final int[] SPAWN_ORDER_8 = {0, 4, 2, 6, 1, 5, 3, 7};
    private static final int[] SPAWN_ORDER_12 = {0, 6, 3, 9, 1, 7, 4, 10, 2, 8, 5, 11};
    private static final int[] SPAWN_ORDER_16 = {0, 8, 4, 12, 2, 10, 6, 14, 1, 9, 5, 13, 3, 11, 7, 15};

    public static final DyeColor[] ISLAND_COLORS = {
            DyeColor.RED,
            DyeColor.ORANGE,
            DyeColor.YELLOW,
            DyeColor.LIME,
            DyeColor.CYAN,
            DyeColor.BLUE,
            DyeColor.PURPLE,
            DyeColor.MAGENTA,
            DyeColor.PINK,
            DyeColor.LIGHT_BLUE,
            DyeColor.GREEN,
            DyeColor.WHITE,
            DyeColor.LIGHT_GRAY,
            DyeColor.BROWN,
            DyeColor.GRAY,
            DyeColor.BLACK
    };

    public record ChestAnchor(BlockPos pos, Direction facing, boolean isMainChest, int islandIndex) {}

    private static final Map<SkyWarsMapSize, int[][]> STARTER_COORDS_BY_SIZE = computeAllStarterCoords();
    private static final Map<SkyWarsMapSize, int[]> STARTER_FLOOR_YS_BY_SIZE = computeAllStarterFloorYs();
    private static final Map<SkyWarsMapSize, List<ChestAnchor>> CHEST_ANCHORS_BY_SIZE = computeAllChestAnchorsBySize();
    private static int lastBuiltHorizontalExtent = ARENA_HORIZONTAL_LIMIT;

    private SkyWarsArenaBuilder() {}

    public static int[] getSpawnAssignmentOrder(SkyWarsMapSize size) {
        int cap = size != null ? size.getMaxPlayers() : SkyWarsMapSize.DEFAULT.getMaxPlayers();
        return switch (cap) {
            case 4 -> SPAWN_ORDER_4;
            case 12 -> SPAWN_ORDER_12;
            case 16 -> SPAWN_ORDER_16;
            default -> SPAWN_ORDER_8;
        };
    }

    private static Map<SkyWarsMapSize, int[][]> computeAllStarterCoords() {
        Map<SkyWarsMapSize, int[][]> map = new EnumMap<>(SkyWarsMapSize.class);
        for (SkyWarsMapSize size : SkyWarsMapSize.values()) {
            var crazy = size.getCrazyTheme();
            if (crazy != null) {
                map.put(size, io.github.landrcy.finlandia.core.CrazyArenaMaps.getSkyWarsLayout(crazy).starterCoords());
                continue;
            }
            int n = size.getMaxPlayers();
            int[][] coords = new int[n][2];
            int dist = size.getStarterDist();
            double off = size.getStarterAngleOffset();
            for (int i = 0; i < n; i++) {
                double a = (i / (double) n) * Math.PI * 2.0 + off;
                if (size.isExpandedPack()) {
                    coords[i][0] = (int) Math.round(Math.cos(a) * dist);
                    coords[i][1] = (int) Math.round(Math.sin(a) * dist);
                } else {
                    coords[i][0] = (int) Math.round(Math.sin(a) * dist);
                    coords[i][1] = (int) Math.round(-Math.cos(a) * dist);
                }
            }
            map.put(size, coords);
        }
        return map;
    }

    private static Map<SkyWarsMapSize, int[]> computeAllStarterFloorYs() {
        Map<SkyWarsMapSize, int[]> map = new EnumMap<>(SkyWarsMapSize.class);
        for (SkyWarsMapSize size : SkyWarsMapSize.values()) {
            var crazy = size.getCrazyTheme();
            if (crazy != null) {
                map.put(size, io.github.landrcy.finlandia.core.CrazyArenaMaps.getSkyWarsLayout(crazy).starterTopYs());
            } else {
                int[] ys = new int[size.getMaxPlayers()];
                java.util.Arrays.fill(ys, size.getStarterY());
                map.put(size, ys);
            }
        }
        return map;
    }

    private static Map<SkyWarsMapSize, List<ChestAnchor>> computeAllChestAnchorsBySize() {
        Map<SkyWarsMapSize, List<ChestAnchor>> map = new EnumMap<>(SkyWarsMapSize.class);
        for (SkyWarsMapSize size : SkyWarsMapSize.values()) {
            var crazy = size.getCrazyTheme();
            if (crazy != null) {
                map.put(size, io.github.landrcy.finlandia.core.CrazyArenaMaps.getSkyWarsLayout(crazy).chestAnchors());
                continue;
            }
            int n = size.getMaxPlayers();
            List<ChestAnchor> anchors = new ArrayList<>(size.getExpectedTotalChestCount());
            int[][] coords = STARTER_COORDS_BY_SIZE.get(size);
            int sy = size.getStarterY();

            // 1. Starter Island Chests (EXACTLY 3 per starter island!)
            if (size.isExpandedPack()) {
                double off = size.getStarterAngleOffset();
                double frontOff = (size == SkyWarsMapSize.MINI_CLOCKWORK) ? 2.0 : 2.5;
                double sideOff = (size == SkyWarsMapSize.SMALL_AQUEDUCT || size == SkyWarsMapSize.MEGA_AETHERIUM) ? 2.5 : 3.0;
                for (int i = 0; i < n; i++) {
                    double a = (i / (double) n) * Math.PI * 2.0 + off;
                    int ix = coords[i][0];
                    int iz = coords[i][1];
                    double dirOutX = Math.cos(a);
                    double dirOutZ = Math.sin(a);
                    Direction towardMid = facingTowardOrigin(ix, iz);
                    Direction perp = towardMid.getClockWise();

                    BlockPos c1 = new BlockPos(ix - (int) Math.round(dirOutX * frontOff), sy + 1, iz - (int) Math.round(dirOutZ * frontOff));
                    BlockPos c2 = new BlockPos(ix + (int) Math.round(dirOutZ * sideOff), sy + 1, iz - (int) Math.round(dirOutX * sideOff));
                    BlockPos c3 = new BlockPos(ix, sy + 1, iz);
                    anchors.add(new ChestAnchor(c1, towardMid.getOpposite(), false, i));
                    anchors.add(new ChestAnchor(c2, perp, false, i));
                    anchors.add(new ChestAnchor(c3, towardMid, false, i));
                }
            } else {
                double sideOff = switch (size) {
                    case SMALL -> 2.2;
                    case MEDIUM -> 2.6;
                    default -> 3.0;
                };
                double frontOff = switch (size) {
                    case SMALL -> 2.0;
                    case MEDIUM -> 2.8;
                    default -> 3.0;
                };
                for (int i = 0; i < n; i++) {
                    double a = (i / (double) n) * Math.PI * 2.0;
                    int sx = coords[i][0];
                    int sz = coords[i][1];
                    double dirX = -Math.sin(a);
                    double dirZ = Math.cos(a);
                    double px = -dirZ;
                    double pz = dirX;
                    Direction towardMid = facingTowardOrigin(sx, sz);
                    Direction perp = towardMid.getClockWise();

                    BlockPos c1 = new BlockPos(sx + (int) Math.round(px * sideOff), sy + 1, sz + (int) Math.round(pz * sideOff));
                    BlockPos c2 = new BlockPos(sx - (int) Math.round(px * sideOff), sy + 1, sz - (int) Math.round(pz * sideOff));
                    BlockPos c3 = new BlockPos(sx + (int) Math.round(dirX * frontOff), sy + 1, sz + (int) Math.round(dirZ * frontOff));
                    anchors.add(new ChestAnchor(c1, perp.getOpposite(), false, i));
                    anchors.add(new ChestAnchor(c2, perp, false, i));
                    anchors.add(new ChestAnchor(c3, towardMid.getOpposite(), false, i));
                }
            }

            // 2. Main (Mid) & Semi-Mid Chests tailored to each of the 8 maps!
            int Y = MAIN_ISLAND_Y;
            switch (size) {
                case MINI_CLOCKWORK -> {
                    // 4 Elevated Catwalk Chests + 4 Lower Gear Ring Quadrant Chests = 8 Mid Chests
                    for (int sx : new int[]{-2, 2}) {
                        for (int sz : new int[]{-2, 2}) {
                            anchors.add(new ChestAnchor(new BlockPos(sx, Y + 6, sz), facingTowardOrigin(sx, sz), true, -1));
                        }
                    }
                    for (int sx : new int[]{-9, 9}) {
                        for (int sz : new int[]{-9, 9}) {
                            anchors.add(new ChestAnchor(new BlockPos(sx, Y + 1, sz), facingTowardOrigin(sx, sz), true, -1));
                        }
                    }
                }
                case SMALL -> {
                    int[][] inner = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
                    for (int[] c : inner) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 1, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                    int[][] outer = {{0, -8}, {0, 8}, {-8, 0}, {8, 0}};
                    for (int[] c : outer) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 1, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                }
                case SMALL_AQUEDUCT -> {
                    // 4 Elevated Aqueduct Viaducts + 4 Courtyard Fountain + 4 Semi-Mid Ruins = 12 Mid Chests
                    for (int q = 0; q < 4; q++) {
                        double a = (q * Math.PI / 2.0) + Math.PI / 4.0;
                        int vx = (int) Math.round(Math.cos(a) * 14.0);
                        int vz = (int) Math.round(Math.sin(a) * 14.0);
                        anchors.add(new ChestAnchor(new BlockPos(vx, Y + 7, vz), facingTowardOrigin(vx, vz), true, -1));
                        int gx = (int) Math.round(Math.cos(a) * 10.0);
                        int gz = (int) Math.round(Math.sin(a) * 10.0);
                        anchors.add(new ChestAnchor(new BlockPos(gx, Y + 1, gz), facingTowardOrigin(gx, gz), true, -1));
                    }
                    for (int i = 0; i < 4; i++) {
                        double a = i * Math.PI / 2.0;
                        int rx = (int) Math.round(Math.cos(a) * 34.0);
                        int rz = (int) Math.round(Math.sin(a) * 34.0);
                        anchors.add(new ChestAnchor(new BlockPos(rx, Y + 2, rz), facingTowardOrigin(rx, rz), true, -1));
                    }
                }
                case MEDIUM -> {
                    int[][] midChests = {{-3, 0}, {3, 0}, {0, -3}, {0, 3}, {-10, 0}, {10, 0}, {0, -10}, {0, 10}};
                    for (int[] c : midChests) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 1, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                }
                case MEDIUM_CITADEL -> {
                    // 2 Crypt + 2 Belfry + 4 Outer Bastions + 4 Diagonal Watchtower Outposts = 12 Mid Chests
                    anchors.add(new ChestAnchor(new BlockPos(0, Y - 4, 3), Direction.NORTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y - 4, -3), Direction.SOUTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(4, Y + 12, 0), Direction.WEST, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(-4, Y + 12, 0), Direction.EAST, true, -1));
                    int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] d : cardinals) {
                        int bx = d[0] * 25 + (-d[1]) * 4;
                        int bz = d[1] * 25 + d[0] * 4;
                        anchors.add(new ChestAnchor(new BlockPos(bx, Y + 1, bz), facingTowardOrigin(bx, bz), true, -1));
                    }
                    for (int i = 0; i < 4; i++) {
                        double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
                        int ox = (int) Math.round(Math.cos(a) * 43.0);
                        int oz = (int) Math.round(Math.sin(a) * 43.0);
                        anchors.add(new ChestAnchor(new BlockPos(ox, Y + 2, oz), facingTowardOrigin(ox, oz), true, -1));
                    }
                }
                case LARGE -> {
                    int[][] deckChests = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
                    for (int[] c : deckChests) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 4, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                    int[][] outerChests = {{-13, 0}, {13, 0}, {0, -13}, {0, 13}};
                    for (int[] c : outerChests) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 1, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                }
                case LARGE_JADE -> {
                    // 2 Arched Crimson Bridges + 2 Twin Highlands + 6 across 3-Tier Jade Pagoda + 4 Lantern Shrines = 14 Mid Chests
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 6, -19), Direction.SOUTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 6, 19), Direction.NORTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(-21, Y + 6, 0), Direction.EAST, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(21, Y + 6, 0), Direction.WEST, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 3, 4), Direction.NORTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 3, -4), Direction.SOUTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(4, Y + 3, 0), Direction.WEST, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(-4, Y + 3, 0), Direction.EAST, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 11, 0), Direction.SOUTH, true, -1));
                    anchors.add(new ChestAnchor(new BlockPos(0, Y + 18, 0), Direction.SOUTH, true, -1));
                    for (int i = 0; i < 4; i++) {
                        double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
                        int sx = (int) Math.round(Math.cos(a) * 50.0);
                        int sz = (int) Math.round(Math.sin(a) * 50.0);
                        anchors.add(new ChestAnchor(new BlockPos(sx, Y + 3, sz), facingTowardOrigin(sx, sz), true, -1));
                    }
                }
                case MEGA_AETHERIUM -> {
                    // 8 Outer Sky-Dock + 4 Sanctuary Crown + 4 Reactor Undercroft + 4 Central Plaza + 8 Ring Sanctums = 28 Mid Chests
                    for (int i = 0; i < 8; i++) {
                        double a = (i / 8.0) * Math.PI * 2.0;
                        int dx = (int) Math.round(Math.cos(a) * 35.0);
                        int dz = (int) Math.round(Math.sin(a) * 35.0);
                        anchors.add(new ChestAnchor(new BlockPos(dx, Y + 1, dz), facingTowardOrigin(dx, dz), true, -1));
                        int sx = (int) Math.round(Math.cos(a) * 63.0);
                        int sz = (int) Math.round(Math.sin(a) * 63.0);
                        anchors.add(new ChestAnchor(new BlockPos(sx, Y + 2, sz), facingTowardOrigin(sx, sz), true, -1));
                    }
                    for (int i = 0; i < 4; i++) {
                        double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
                        int cx = (int) Math.round(Math.cos(a) * 19.5);
                        int cz = (int) Math.round(Math.sin(a) * 19.5);
                        anchors.add(new ChestAnchor(new BlockPos(cx, Y + 10, cz), facingTowardOrigin(cx, cz), true, -1));
                        int ux = (int) Math.round(Math.cos(a) * 7.0);
                        int uz = (int) Math.round(Math.sin(a) * 7.0);
                        anchors.add(new ChestAnchor(new BlockPos(ux, Y - 7, uz), facingTowardOrigin(ux, uz), true, -1));
                    }
                    int[][] plaza = {{6, 0}, {-6, 0}, {0, 6}, {0, -6}};
                    for (int[] c : plaza) {
                        anchors.add(new ChestAnchor(new BlockPos(c[0], Y + 3, c[1]), facingTowardOrigin(c[0], c[1]), true, -1));
                    }
                }
                default -> {}
            }
            map.put(size, Collections.unmodifiableList(anchors));
        }
        return map;
    }

    private static Direction facingTowardOrigin(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.WEST : Direction.EAST;
        }
        return z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    public static List<ChestAnchor> getAllChestAnchors() {
        return getAllChestAnchors(SkyWarsMapSize.DEFAULT);
    }

    public static List<ChestAnchor> getAllChestAnchors(SkyWarsMapSize size) {
        return CHEST_ANCHORS_BY_SIZE.get(size == null ? SkyWarsMapSize.DEFAULT : size);
    }

    public static List<ChestAnchor> getStarterChestAnchors() {
        return getStarterChestAnchors(SkyWarsMapSize.DEFAULT);
    }

    public static List<ChestAnchor> getStarterChestAnchors(SkyWarsMapSize size) {
        return getAllChestAnchors(size).stream().filter(a -> !a.isMainChest()).toList();
    }

    public static List<ChestAnchor> getMainChestAnchors() {
        return getMainChestAnchors(SkyWarsMapSize.DEFAULT);
    }

    public static List<ChestAnchor> getMainChestAnchors(SkyWarsMapSize size) {
        return getAllChestAnchors(size).stream().filter(ChestAnchor::isMainChest).toList();
    }

    public static int getStarterFloorY(SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int[] ys = STARTER_FLOOR_YS_BY_SIZE.get(effective);
        if (ys == null || ys.length == 0) {
            return effective.getStarterY();
        }
        return ys[Math.floorMod(islandIndex, ys.length)];
    }

    public static int getCageFloorY(SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        if (effective.getCrazyTheme() != null) {
            return getStarterFloorY(effective, islandIndex) + 7;
        }
        return effective.getCageFloorY();
    }

    public static List<io.github.landrcy.finlandia.core.ArenaLaunchPad> getLaunchPads(SkyWarsMapSize size) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        var crazy = effective.getCrazyTheme();
        return crazy != null
                ? io.github.landrcy.finlandia.core.CrazyArenaMaps.getSkyWarsLayout(crazy).launchPads()
                : List.of();
    }

    public static Vec3 getStarterSpawnPos(int islandIndex) {
        return getStarterSpawnPos(SkyWarsMapSize.DEFAULT, islandIndex);
    }

    public static Vec3 getStarterSpawnPos(SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int[][] coords = STARTER_COORDS_BY_SIZE.get(effective);
        int idx = Math.floorMod(islandIndex, coords.length);
        return new Vec3(coords[idx][0] + 0.5, getCageFloorY(effective, idx) + 1.0, coords[idx][1] + 0.5);
    }

    public static float getStarterSpawnYaw(int islandIndex) {
        return getStarterSpawnYaw(SkyWarsMapSize.DEFAULT, islandIndex);
    }

    public static float getStarterSpawnYaw(SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int[][] coords = STARTER_COORDS_BY_SIZE.get(effective);
        int idx = Math.floorMod(islandIndex, coords.length);
        double dx = -coords[idx][0];
        double dz = -coords[idx][1];
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    public static DyeColor getIslandColor(int islandIndex) {
        return ISLAND_COLORS[Math.floorMod(islandIndex, ISLAND_COLORS.length)];
    }

    public static boolean isWithinBuildBounds(BlockPos pos) {
        return Math.abs(pos.getX()) <= ARENA_HORIZONTAL_LIMIT
                && Math.abs(pos.getZ()) <= ARENA_HORIZONTAL_LIMIT
                && pos.getY() >= BUILD_MIN_Y
                && pos.getY() <= BUILD_MAX_Y;
    }

    /** Force-loads chunks covering the active SkyWars scale and builds the active archipelago + lobby. */
    public static void ensureArenaAndLobbyBuilt(ServerLevel level) {
        ensureArenaAndLobbyBuilt(level, SkyWarsMapSize.DEFAULT);
    }

    public static void ensureArenaAndLobbyBuilt(ServerLevel level, SkyWarsMapSize size) {
        if (level == null) {
            return;
        }
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int extent = Math.max(64, effective.getArenaHalfSpan() + 8);
        int minChunk = (-extent) >> 4;
        int maxChunk = extent >> 4;
        for (int cx = minChunk; cx <= maxChunk; cx++) {
            for (int cz = minChunk; cz <= maxChunk; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        buildAllIslandsAndChests(level, effective);
        buildWaitingLobby(level);
        lastBuiltHorizontalExtent = Math.max(lastBuiltHorizontalExtent, effective.getArenaHalfSpan());
    }

    public static void buildAllIslandsAndChests(ServerLevel level) {
        buildAllIslandsAndChests(level, SkyWarsMapSize.DEFAULT);
    }

    public static void buildAllIslandsAndChests(ServerLevel level, SkyWarsMapSize size) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        var crazy = effective.getCrazyTheme();
        if (crazy != null) {
            io.github.landrcy.finlandia.core.CrazyArenaMaps.buildSkyWars(level, crazy);
        } else {
            switch (effective) {
                case MINI_CLOCKWORK -> SkyWarsExpandedMaps.buildMiniClockwork(level);
                case SMALL -> buildCherryShrine(level);
                case SMALL_AQUEDUCT -> SkyWarsExpandedMaps.buildSmallAqueduct(level);
                case MEDIUM -> buildFrostspire(level);
                case MEDIUM_CITADEL -> SkyWarsExpandedMaps.buildMediumCitadel(level);
                case LARGE -> buildMagmaForge(level);
                case LARGE_JADE -> SkyWarsExpandedMaps.buildLargeJadeGorge(level);
                case MEGA_AETHERIUM -> SkyWarsExpandedMaps.buildMegaAetherium(level);
                default -> {}
            }
        }
        placeAllChestBlocks(level, effective);
    }

    public static void placeAllChestBlocks(ServerLevel level) {
        placeAllChestBlocks(level, SkyWarsMapSize.DEFAULT);
    }

    public static void placeAllChestBlocks(ServerLevel level, SkyWarsMapSize size) {
        for (ChestAnchor anchor : getAllChestAnchors(size)) {
            BlockPos below = anchor.pos().below();
            if (level.getBlockState(below).isAir()) {
                level.setBlock(below, Blocks.STONE_BRICKS.defaultBlockState(), FAST_FLAGS);
            }
            BlockState chestState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, anchor.facing());
            level.setBlock(anchor.pos(), chestState, Block.UPDATE_ALL);
            level.setBlock(anchor.pos().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(anchor.pos().above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void ensureChestPlaced(ServerLevel level, ChestAnchor anchor) {
        if (!level.getBlockState(anchor.pos()).is(Blocks.CHEST)) {
            BlockState chestState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, anchor.facing());
            level.setBlock(anchor.pos(), chestState, Block.UPDATE_ALL);
        }
        level.setBlock(anchor.pos().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(anchor.pos().above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    // =========================================================================
    // SKYWARS #1 (SMALL): CHERRY SHRINE — Fast-Rush 24-block Octagon!
    // =========================================================================
    private static void buildCherryShrine(ServerLevel level) {
        int oy = MAIN_ISLAND_Y;
        int dist = SkyWarsMapSize.SMALL.getStarterDist();
        int midR = SkyWarsMapSize.SMALL.getMidRadius();

        // Mid Island: Pagoda + Koi Moat + 4 Cardinal Torii Gates
        sculptIsland(level, 0, oy, 0, midR, 14, 101,
                (wx, wy, wz, d, ef, hill) -> {
                    if (d < 4.6) return ((wx + wz) & 1) == 0 ? Blocks.CALCITE : Blocks.QUARTZ_BRICKS;
                    if (d >= 5.2 && d <= 7.4 && Math.abs(wx) > 1.8 && Math.abs(wz) > 1.8) return Blocks.WATER;
                    if (Math.abs(wx) <= 1.8 || Math.abs(wz) <= 1.8) {
                        return (d > 4.6 && d < 8.0) ? Blocks.SPRUCE_PLANKS
                                : (hash2(wx, wz, 13) < 0.35 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK);
                    }
                    if (hill >= 2) return hash2(wx, wz, 19) < 0.4 ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSS_BLOCK;
                    return hash2(wx, wz, 11) < 0.35 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                },
                GalleryVoxelKit::stdCliff,
                IslandOpts.builder()
                        .coastAmp(2.0)
                        .vines(true)
                        .glowBerries(true)
                        .elevFn((dx, dz, d, ef) -> {
                            if (Math.abs(dx) <= 2.4 || Math.abs(dz) <= 2.4 || d < 5.0) return 0.0;
                            if (d <= 7.2) return -1.0;
                            return (d >= 7.8 && d <= 9.2 && Math.abs(dx) > 3.6 && Math.abs(dz) > 3.6) ? 1.0 : 0.0;
                        })
                        .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                            if (hill >= 1 && Math.abs(dx) > 3.2 && Math.abs(dz) > 3.2 && d < 9.5) {
                                double h = hash2(wx, wz, 141);
                                if (h < 0.18) setBlock(lvl, wx, ty + 1, wz, Blocks.POPPY);
                                else if (h < 0.30) setBlock(lvl, wx, ty + 1, wz, Blocks.BLUE_ORCHID);
                                else if (h < 0.48) setBlock(lvl, wx, ty + 1, wz, Blocks.SHORT_GRASS);
                            }
                        })
                        .build()
        );

        // Smooth slab bridge decks over the Koi Moat
        int[][] bridges = {{0, -6}, {0, 6}, {-6, 0}, {6, 0}};
        for (int[] br : bridges) {
            for (int s = -1; s <= 1; s++) {
                if (br[0] == 0) setState(level, s, oy + 1, br[1], slab(Blocks.SPRUCE_SLAB, false));
                else setState(level, br[0], oy + 1, s, slab(Blocks.SPRUCE_SLAB, false));
            }
        }

        // Central Sweeping Pagoda Pavilion Roof + Enchanting Altar + Anvil
        int[][] pillars = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] p : pillars) {
            for (int h = 1; h <= 7; h++) {
                setBlock(level, p[0], oy + h, p[1], h == 1 ? Blocks.DEEPSLATE_BRICKS : Blocks.RED_NETHER_BRICKS);
            }
        }
        for (int tier = 0; tier <= 4; tier++) {
            int r = 6 - tier;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r || Math.abs(dz) == r || tier == 4) {
                        int lift = (Math.abs(dx) == r && Math.abs(dz) == r && tier == 0) ? 1 : 0;
                        setBlock(level, dx, oy + 7 + tier + lift, dz,
                                (Math.abs(dx) == r || Math.abs(dz) == r) ? Blocks.DARK_OAK_PLANKS : Blocks.RED_NETHER_BRICKS);
                    }
                }
            }
        }
        setBlock(level, 0, oy + 12, 0, Blocks.GOLD_BLOCK);
        setBlock(level, 0, oy + 13, 0, Blocks.LANTERN);
        setBlock(level, 0, oy + 1, 0, Blocks.ENCHANTING_TABLE);
        setBlock(level, 2, oy + 1, 0, Blocks.ANVIL);

        // 4 Cardinal Torii Gates
        buildToriiGate(level, 0, oy, -9, true, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        buildToriiGate(level, 0, oy, 9, true, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        buildToriiGate(level, -9, oy, 0, false, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        buildToriiGate(level, 9, oy, 0, false, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);

        // 8 Starter Floating Cherry Islands
        int sy = SkyWarsMapSize.SMALL.getStarterY();
        int[][] coords = STARTER_COORDS_BY_SIZE.get(SkyWarsMapSize.SMALL);
        for (int i = 0; i < coords.length; i++) {
            final int idx = i;
            double a = (i / (double) coords.length) * Math.PI * 2.0;
            int sx = coords[i][0];
            int sz = coords[i][1];
            double dirX = -Math.sin(a);
            double dirZ = Math.cos(a);

            sculptIsland(level, sx, sy, sz, 4.8, 8, 120 + i * 11,
                    (wx, wy, wz, d, ef, hill) -> hill >= 2 ? Blocks.MOSSY_COBBLESTONE
                            : (d < 1.8 ? Blocks.GRAVEL : (hash2(wx, wz, idx) < 0.35 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK)),
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(1.4)
                            .vines(true)
                            .glowBerries(true)
                            .elevFn((dx, dz, d, ef) -> {
                                double proj = dx * dirX + dz * dirZ;
                                if (proj >= -1.2) return 0.0;
                                return proj < -3.0 ? 2.0 : 1.0;
                            })
                            .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                                if (hill >= 1 && hash2(wx, wz, 170 + idx) < 0.28) {
                                    setBlock(lvl, wx, ty + 1, wz, hash2(wx, wz, 199) < 0.45 ? Blocks.POPPY : Blocks.SHORT_GRASS);
                                }
                            })
                            .build()
            );
            int tx = (int) Math.round(sx - dirX * 2.2);
            int tz = (int) Math.round(sz - dirZ * 2.2);
            buildCurvedTree(level, tx, surfaceY(level, tx, tz, sy) + 1, tz,
                    Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 5, 2.8);
            int lx = sx + (int) Math.round(dirX * 3.2);
            int lz = sz + (int) Math.round(dirZ * 3.2);
            setBlock(level, lx, surfaceY(level, lx, lz, sy) + 1, lz, Blocks.LANTERN);
        }
    }

    // =========================================================================
    // SKYWARS #2 (MEDIUM): FROSTSPIRE — Balanced 35-block Glacier Citadel!
    // =========================================================================
    private static void buildFrostspire(ServerLevel level) {
        int oy = MAIN_ISLAND_Y;
        int midR = SkyWarsMapSize.MEDIUM.getMidRadius();

        sculptIsland(level, 0, oy, 0, midR, 19, 201,
                (wx, wy, wz, d, ef, hill) -> {
                    if (d < 4.8) return Blocks.BLUE_ICE;
                    if (d < 7.6 && (Math.abs(wx) <= 2.8 || Math.abs(wz) <= 2.8)) {
                        return ((wx + wz) & 1) == 0 ? Blocks.PACKED_ICE : Blocks.QUARTZ_BRICKS;
                    }
                    if (hill >= 2) return hash2(wx, wz, 27) < 0.45 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
                    return hash2(wx, wz, 21) < 0.25 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
                },
                (wx, wy, wz, dTop, under) -> dTop < 2 ? Blocks.PACKED_ICE
                        : (dTop < 5 ? Blocks.BLUE_ICE : (dTop < 10 ? Blocks.STONE : Blocks.DEEPSLATE)),
                IslandOpts.builder()
                        .coastAmp(2.6)
                        .icicles(true)
                        .elevFn((dx, dz, d, ef) -> {
                            if (d < 2.6) return 0.0;
                            if (d < 4.8 && Math.abs(dx) > 1.5 && Math.abs(dz) > 1.5) return -1.0;
                            double distSpire = Math.hypot(Math.abs(dx) - 9.6, Math.abs(dz) - 9.6);
                            return distSpire < 2.8 ? 1.0 : 0.0;
                        })
                        .build()
        );

        // 4 Soaring Curved Blue-Ice & Quartz Glacier Spires leaning over the Mid Enchanting Altar
        int[][] spireDirs = {{1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] sd : spireDirs) {
            for (int h = 1; h <= 17; h++) {
                int cx = (int) Math.round(sd[0] * (10.0 - h * 0.30));
                int cz = (int) Math.round(sd[1] * (10.0 - h * 0.30));
                int rad = h < 6 ? 2 : (h < 12 ? 1 : 0);
                for (int dx = -rad; dx <= rad; dx++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) <= rad + 1) {
                            Block b = (h % 4 == 0) ? Blocks.SEA_LANTERN : (h < 7 ? Blocks.QUARTZ_BRICKS : Blocks.BLUE_ICE);
                            setBlock(level, cx + dx, oy + h, cz + dz, b);
                        }
                    }
                }
            }
        }

        // 4 Frozen Void Waterfalls pouring off Mid Glacier (contained via Packed Ice lip + Blue Ice cascade)
        int[][] falls = {{0, -14}, {0, 14}, {-14, 0}, {14, 0}};
        for (int[] f : falls) {
            for (int wy = 0; wy >= -18; wy--) {
                setBlock(level, f[0], oy + wy, f[1], Blocks.WATER);
            }
        }
        setBlock(level, 0, oy, 0, Blocks.SEA_LANTERN);
        setBlock(level, 0, oy + 1, 0, Blocks.ENCHANTING_TABLE);
        setBlock(level, 2, oy + 1, 0, Blocks.ANVIL);

        // 8 Starter Snow & Pine Crags
        int sy = SkyWarsMapSize.MEDIUM.getStarterY();
        int[][] coords = STARTER_COORDS_BY_SIZE.get(SkyWarsMapSize.MEDIUM);
        for (int i = 0; i < coords.length; i++) {
            final int idx = i;
            double a = (i / (double) coords.length) * Math.PI * 2.0;
            int sx = coords[i][0];
            int sz = coords[i][1];
            double dirX = -Math.sin(a);
            double dirZ = Math.cos(a);

            sculptIsland(level, sx, sy, sz, 6.0, 11, 220 + i * 13,
                    (wx, wy, wz, d, ef, hill) -> hill >= 2
                            ? (hash2(wx, wz, idx) < 0.45 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE)
                            : (d < 2.2 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK),
                    (wx, wy, wz, dTop, under) -> dTop < 2 ? Blocks.PACKED_ICE : (dTop < 5 ? Blocks.STONE : Blocks.DEEPSLATE),
                    IslandOpts.builder()
                            .coastAmp(1.8)
                            .icicles(true)
                            .elevFn((dx, dz, d, ef) -> {
                                double proj = dx * dirX + dz * dirZ;
                                if (proj >= -1.5) return 0.0;
                                if (proj < -4.2) return 3.0;
                                return proj < -2.8 ? 2.0 : 1.0;
                            })
                            .build()
            );
            int tx = (int) Math.round(sx - dirX * 2.5);
            int tz = (int) Math.round(sz - dirZ * 2.5);
            buildPineTree(level, tx, surfaceY(level, tx, tz, sy) + 1, tz, 7);
            int lx = sx + (int) Math.round(dirX * 3.8);
            int lz = sz + (int) Math.round(dirZ * 3.8);
            setBlock(level, lx, surfaceY(level, lx, lz, sy) + 1, lz, Blocks.SOUL_LANTERN);
        }
    }

    // =========================================================================
    // SKYWARS #3 (LARGE): MAGMA FORGE — Epic 46-block Volcanic Citadel + 4 Sub-Islands!
    // =========================================================================
    private static void buildMagmaForge(ServerLevel level) {
        int oy = MAIN_ISLAND_Y;
        int midR = SkyWarsMapSize.LARGE.getMidRadius();

        sculptIsland(level, 0, oy, 0, midR, 22, 301,
                (wx, wy, wz, d, ef, hill) -> {
                    if (d < 4.8) return Blocks.LAVA;
                    if (d < 6.8) return Blocks.GILDED_BLACKSTONE;
                    if (hill >= 2) return hash2(wx, wz, 35) < 0.3 ? Blocks.OBSIDIAN : Blocks.BASALT;
                    if (d < 12.0) return hash2(wx, wz, 31) < 0.2 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS;
                    return hash2(wx, wz, 33) < 0.3 ? Blocks.BASALT : Blocks.DEEPSLATE_BRICKS;
                },
                (wx, wy, wz, dTop, under) -> hash2(wx, wy + wz, 37) < 0.08 ? Blocks.MAGMA_BLOCK
                        : (dTop < 6 ? Blocks.BASALT : Blocks.OBSIDIAN),
                IslandOpts.builder()
                        .coastAmp(3.0)
                        .elevFn((dx, dz, d, ef) -> {
                            if (d < 4.8) return -2.0;
                            double distArch = Math.hypot(Math.abs(dx) - 9.9, Math.abs(dz) - 9.9);
                            return distArch < 2.8 ? 1.0 : 0.0;
                        })
                        .build()
        );

        // Towering Arched Crucible Foundry Dome
        for (int a = 0; a < 4; a++) {
            double ang = Math.toRadians(a * 90 + 45);
            double ax = Math.sin(ang);
            double az = -Math.cos(ang);
            for (int s = 14; s >= 2; s--) {
                int h = (int) Math.round(Math.sin(((14 - s) / 14.0) * Math.PI * 0.55) * 19.0);
                for (int w = -1; w <= 1; w++) {
                    int bx = (int) Math.round(ax * s - az * w);
                    int bz = (int) Math.round(az * s + ax * w);
                    setBlock(level, bx, oy + h, bz, w == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
                    setBlock(level, bx, oy + h + 1, bz, Blocks.DEEPSLATE_BRICKS);
                }
            }
        }

        // Suspended Forge Deck at Y+3 over the Lava Pit + 4 Stepped Bridges + Iron Chains
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 4) {
                    setBlock(level, dx, oy + 3, dz,
                            (Math.abs(dx) == 3 || Math.abs(dz) == 3) ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE_TILES);
                }
            }
        }
        int[][] bridgeDirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] bd : bridgeDirs) {
            setState(level, bd[0] * 6, oy + 1, bd[1] * 6, slab(Blocks.DEEPSLATE_BRICK_SLAB, false));
            setBlock(level, bd[0] * 5, oy + 1, bd[1] * 5, Blocks.DEEPSLATE_BRICKS);
            setBlock(level, bd[0] * 4, oy + 2, bd[1] * 4, Blocks.GILDED_BLACKSTONE);
        }
        int[][] chainCorners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] cc : chainCorners) {
            for (int y = 4; y <= 14; y++) {
                setBlock(level, cc[0], oy + y, cc[1], Blocks.IRON_CHAIN);
            }
        }

        // 4 Cascading Molten Lava Falls off Mid
        int[][] lavaFalls = {{0, -18}, {0, 18}, {-18, 0}, {18, 0}};
        for (int[] lf : lavaFalls) {
            for (int wy = 0; wy >= -16; wy--) {
                setBlock(level, lf[0], oy + wy, lf[1], Blocks.LAVA);
            }
        }
        setBlock(level, 0, oy + 4, 0, Blocks.ENCHANTING_TABLE);
        setBlock(level, 1, oy + 4, 1, Blocks.ANVIL);

        // 4 Inner-Ring Tactical Sub-Islands
        for (int i = 0; i < 4; i++) {
            double ang = Math.toRadians(i * 90 + 45);
            int rx = (int) Math.round(Math.sin(ang) * 29.0);
            int rz = (int) Math.round(-Math.cos(ang) * 29.0);
            sculptIsland(level, rx, oy + 2, rz, 4.5, 8, 350 + i * 7,
                    (wx, wy, wz, d, ef, hill) -> hill >= 1 ? Blocks.BASALT
                            : (d < 1.5 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS),
                    (wx, wy, wz, dTop, under) -> dTop < 3 ? Blocks.BASALT : Blocks.OBSIDIAN,
                    IslandOpts.builder()
                            .coastAmp(1.2)
                            .elevFn((dx, dz, d, ef) -> (d > 3.1 && hash2(dx + rx, dz + rz, 359) > 0.55) ? 1.0 : 0.0)
                            .build()
            );
            setBlock(level, rx, oy + 3, rz, Blocks.LANTERN);
        }

        // 8 Large Volcanic Starter Crags
        int sy = SkyWarsMapSize.LARGE.getStarterY();
        int[][] coords = STARTER_COORDS_BY_SIZE.get(SkyWarsMapSize.LARGE);
        for (int i = 0; i < coords.length; i++) {
            final int idx = i;
            double a = (i / (double) coords.length) * Math.PI * 2.0;
            int sx = coords[i][0];
            int sz = coords[i][1];
            double dirX = -Math.sin(a);
            double dirZ = Math.cos(a);

            sculptIsland(level, sx, sy, sz, 6.8, 12, 370 + i * 17,
                    (wx, wy, wz, d, ef, hill) -> hill >= 2 ? Blocks.OBSIDIAN
                            : (d < 2.0 ? Blocks.GILDED_BLACKSTONE
                            : (hash2(wx, wz, idx) < 0.18 ? Blocks.MAGMA_BLOCK : Blocks.BASALT)),
                    (wx, wy, wz, dTop, under) -> dTop < 4 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.OBSIDIAN,
                    IslandOpts.builder()
                            .coastAmp(2.0)
                            .elevFn((dx, dz, d, ef) -> {
                                double proj = dx * dirX + dz * dirZ;
                                if (proj >= -1.8) return 0.0;
                                if (proj < -4.8) return 3.0;
                                return proj < -3.2 ? 2.0 : 1.0;
                            })
                            .build()
            );
            int spx = sx - (int) Math.round(dirX * 3.0);
            int spz = sz - (int) Math.round(dirZ * 3.0);
            int spBase = surfaceY(level, spx, spz, sy);
            for (int h = 1; h <= 5; h++) {
                setBlock(level, spx, spBase + h, spz, h == 5 ? Blocks.LANTERN : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
        }
    }

    // --- Drop Cages, Waiting Lobby & Fast Arena Reset ---

    public static void buildStartCage(ServerLevel level, int islandIndex) {
        buildStartCage(level, SkyWarsMapSize.DEFAULT, islandIndex);
    }

    public static void buildStartCage(ServerLevel level, SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int[][] coords = STARTER_COORDS_BY_SIZE.get(effective);
        int idx = Math.floorMod(islandIndex, coords.length);
        int ix = coords[idx][0];
        int iz = coords[idx][1];
        int cageFloorY = getCageFloorY(effective, idx);
        BlockState glass = Blocks.STAINED_GLASS.pick(ISLAND_COLORS[Math.floorMod(idx, ISLAND_COLORS.length)]).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos bp = new BlockPos(ix + dx, cageFloorY + dy, iz + dz);
                    boolean isFloor = dy == 0;
                    boolean isWall = dy >= 1 && dy <= 2 && (Math.abs(dx) == 1 || Math.abs(dz) == 1);
                    boolean isRoof = dy == 3 && dx == 0 && dz == 0;
                    if (isFloor || isWall || isRoof) {
                        level.setBlock(bp, glass, Block.UPDATE_CLIENTS);
                    } else if (dx == 0 && dz == 0 && dy >= 1 && dy <= 2) {
                        level.setBlock(bp, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void removeStartCage(ServerLevel level, int islandIndex) {
        removeStartCage(level, SkyWarsMapSize.DEFAULT, islandIndex);
    }

    public static void removeStartCage(ServerLevel level, SkyWarsMapSize size, int islandIndex) {
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int[][] coords = STARTER_COORDS_BY_SIZE.get(effective);
        int idx = Math.floorMod(islandIndex, coords.length);
        int ix = coords[idx][0];
        int iz = coords[idx][1];
        int cageFloorY = getCageFloorY(effective, idx);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlock(new BlockPos(ix + dx, cageFloorY + dy, iz + dz), air, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static void buildWaitingLobby(ServerLevel level) {
        int r = LOBBY_HALF_SIZE;
        BlockState floorGlass = Blocks.STAINED_GLASS.lightBlue().defaultBlockState();
        BlockState trim = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState wallGlass = Blocks.STAINED_GLASS_PANE.white().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                boolean border = Math.abs(x) == r || Math.abs(z) == r;
                boolean corner = Math.abs(x) == r && Math.abs(z) == r;
                BlockState floor = corner ? lantern : (border ? trim : floorGlass);
                level.setBlock(new BlockPos(x, LOBBY_Y, z), floor, Block.UPDATE_CLIENTS);

                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos bp = new BlockPos(x, LOBBY_Y + dy, z);
                    if (border && dy <= 3) {
                        level.setBlock(bp, corner ? trim : wallGlass, Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(bp, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        level.setBlock(new BlockPos(0, LOBBY_Y, 0), Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    public static void clearWaitingLobby(ServerLevel level) {
        int r = LOBBY_HALF_SIZE;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(new BlockPos(x, LOBBY_Y + dy, z), air, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public static void resetArena(ServerLevel level) {
        resetArena(level, SkyWarsMapSize.DEFAULT);
    }

    /**
     * Fast full arena reset: wipes all blocks in the play volume (Y=50..146) across both the previous
     * and newly selected map extents, discards non-player entities, and rebuilds the chosen
     * {@link SkyWarsMapSize} archipelago, all chests, and the Sky Lobby cleanly.
     */
    public static void resetArena(ServerLevel level, SkyWarsMapSize size) {
        if (level == null) {
            return;
        }
        SkyWarsMapSize effective = size == null ? SkyWarsMapSize.DEFAULT : size;
        int wipeExtent = Math.min(ARENA_HORIZONTAL_LIMIT + 4, Math.max(lastBuiltHorizontalExtent, effective.getArenaHalfSpan()) + 8);
        AABB box = new AABB(-wipeExtent - 4, VOID_Y - 10, -wipeExtent - 4,
                wipeExtent + 4, LOBBY_Y + 12, wipeExtent + 4);
        for (Entity e : level.getEntities((Entity) null, box, ent -> !(ent instanceof Player))) {
            e.discard();
        }

        int minChunk = (-wipeExtent) >> 4;
        int maxChunk = wipeExtent >> 4;
        int keepExtent = Math.max(64, effective.getArenaHalfSpan() + 8);
        int keepMinChunk = (-keepExtent) >> 4;
        int keepMaxChunk = keepExtent >> 4;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int cx = minChunk; cx <= maxChunk; cx++) {
            for (int cz = minChunk; cz <= maxChunk; cz++) {
                if (cx >= keepMinChunk && cx <= keepMaxChunk && cz >= keepMinChunk && cz <= keepMaxChunk) {
                    level.setChunkForced(cx, cz, true);
                }
                LevelChunk chunk = (LevelChunk) level.getChunk(cx, cz, ChunkStatus.FULL, true);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec == null || sec.hasOnlyAir()) {
                        continue;
                    }
                    int secBaseY = chunkMinY + (si << 4);
                    if (secBaseY + 15 < VOID_Y - 2 || secBaseY > LOBBY_Y - 2) {
                        continue;
                    }
                    int lyStart = Math.max(0, (VOID_Y - 2) - secBaseY);
                    int lyEnd = Math.min(15, (LOBBY_Y - 2) - secBaseY);
                    for (int ly = lyStart; ly <= lyEnd; ly++) {
                        int wy = secBaseY + ly;
                        for (int lx = 0; lx < 16; lx++) {
                            for (int lz = 0; lz < 16; lz++) {
                                if (!sec.getBlockState(lx, ly, lz).isAir()) {
                                    cursor.set(baseX + lx, wy, baseZ + lz);
                                    level.setBlock(cursor, air, FAST_FLAGS);
                                }
                            }
                        }
                    }
                }
            }
        }

        buildAllIslandsAndChests(level, effective);
        buildWaitingLobby(level);
        lastBuiltHorizontalExtent = effective.getArenaHalfSpan();
    }
}
