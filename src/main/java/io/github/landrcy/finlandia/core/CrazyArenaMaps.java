package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.bedwars.BedWarsArena;
import io.github.landrcy.finlandia.bedwars.BedWarsTeamColor;
import io.github.landrcy.finlandia.skywars.SkyWarsArenaBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Faithful procedural MC 26.3 voxel builder for all <b>10 Crazy Arena Maps</b>
 * (5 Themes × 2 Modes: <b>Bed Wars 4-Team</b> &amp; <b>SkyWars 12-Player</b>) ported 1:1 from
 * {@code finlandia_crazy_arena_maps.html}:
 * <ol>
 *   <li><b>Shattered Earth</b> (SkyWars 12P) / <b>Orbital Crucible</b> (Bed Wars 4T) — Jagged Split Earth,
 *       Floating Molten Core, 10 Planet Shards, Split Slanted Stair Rings &amp; 18 Working Slime Launch Pads</li>
 *   <li><b>Heaven &amp; Hell</b> (BW &amp; SW) — Level Split Mid (West Angel Wing Arch vs East Horned Demon Gate),
 *       Heaven Cloud &amp; Hell Obsidian Bases, Pure Bridging (0 Launch Pads)</li>
 *   <li><b>The Solar System</b> (BW &amp; SW) — Radiant Sun Mid with 4 Looping Solar Flares &amp; All Real Planets
 *       (Mercury, Venus, Earth+Moon, Mars, Jupiter+Red Spot+Io, Saturn+Cassini Rings, Uranus+Tilted Ice Ring, Neptune+Triton)</li>
 *   <li><b>Verity</b> (BW &amp; SW) — Giant Gaunt Mustard-Yellow Verity Monster Grabbing Onto the Big Smiley Mid
 *       + Surrounding Smiley Face Islands (Classic, Wink &amp; Verity Grins)</li>
 *   <li><b>IShowSpeed Arena</b> (BW &amp; SW) — Striped Soccer Pitch Mid, Colossal 3D Portugal #7 IShowSpeed Statue,
 *       CR7 #7 Shrine, Giant Soccer Ball, Luffy's Straw Hat, RGB Desk &amp; Mini Speed / Backflip Bases</li>
 * </ol>
 */
public final class CrazyArenaMaps {

    public enum Theme {
        SHATTERED_EARTH,
        HEAVEN_HELL,
        SOLAR_SYSTEM,
        VERITY,
        ISHOWSPEED
    }

    public record BuiltBedWarsLayout(
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens,
            List<ArenaLaunchPad> launchPads
    ) {}

    public record BuiltSkyWarsLayout(
            int[][] starterCoords,
            int[] starterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> chestAnchors,
            List<ArenaLaunchPad> launchPads
    ) {}

    private static final int FAST_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    // Shape constants matching finlandia_crazy_arena_maps.html
    private static final int SH_FULL = 0;
    private static final int SH_STAIR_N = 3;
    private static final int SH_STAIR_S = 4;
    private static final int SH_STAIR_E = 5;
    private static final int SH_STAIR_W = 6;

    // Block IDs matching finlandia_crazy_arena_maps.html
    private static final int AIR = 0;
    private static final int DEEPSLATE = 1;
    private static final int DEEPSLATE_BRICKS = 2;
    private static final int DEEPSLATE_TILES = 3;
    private static final int BLACKSTONE = 4;
    private static final int POLISHED_BLACKSTONE = 5;
    private static final int GILDED_BLACKSTONE = 6;
    private static final int BASALT = 7;
    private static final int OBSIDIAN = 8;
    private static final int STONE = 10;
    private static final int COBBLE = 11;
    private static final int ANDESITE = 13;
    private static final int STONE_BRICKS = 14;
    private static final int MOSSY_STONE_BRICKS = 15;
    private static final int CALCITE = 17;
    private static final int SMOOTH_QUARTZ = 18;
    private static final int QUARTZ_BRICKS = 19;
    private static final int QUARTZ_PILLAR = 20;
    private static final int SANDSTONE = 21;
    private static final int PRISMARINE_BRICKS = 23;
    private static final int DIRT = 25;
    private static final int GRASS = 26;
    private static final int MOSS = 27;
    private static final int SNOW = 28;
    private static final int CLOUD_BLOCK = 29;
    private static final int OCEAN_DEEP = 30;
    private static final int OCEAN_SHALLOW = 31;
    private static final int BONE_BLOCK = 39;
    private static final int CRIMSON_GLOW = 41;
    private static final int GOLD_PILLAR = 42;
    private static final int DARK_OAK_WOOD = 44;
    private static final int OAK_PLANKS = 45;
    private static final int SPRUCE_PLANKS = 46;
    private static final int RED_NETHER_BRICKS = 49;
    private static final int NETHERRACK = 50;
    private static final int WHITE_WOOL = 53;
    private static final int RED_WOOL = 54;
    private static final int BLUE_WOOL = 55;
    private static final int GREEN_WOOL = 56;
    private static final int YELLOW_WOOL = 57;
    private static final int PURPLE_WOOL = 58;
    private static final int GOLD = 59;
    private static final int IRON = 60;
    private static final int DIAMOND = 61;
    private static final int EMERALD = 62;
    private static final int AMETHYST = 63;
    private static final int LAVA = 65;
    private static final int MAGMA = 66;
    private static final int TNT = 67;
    private static final int COBWEB = 68;
    private static final int BLUE_ICE = 69;
    private static final int PACKED_ICE = 70;
    private static final int DISPENSER = 72;
    private static final int SLIME = 73;
    private static final int LAUNCH_CORE = 74;
    private static final int SEA_LANTERN = 75;
    private static final int GLOWSTONE = 76;
    private static final int SHROOMLIGHT = 77;
    private static final int SOUL_LANTERN = 79;
    private static final int CHEST_DECOR = 80;
    private static final int ENCHANT_TABLE = 81;
    private static final int ANVIL = 82;
    private static final int IRON_BARS = 83;
    private static final int BEACON_CORE = 84;
    private static final int CHAIN = 85;
    private static final int CYAN_GLASS = 86;
    private static final int ORANGE_GLASS = 87;
    private static final int GOLD_GLASS = 88;
    private static final int RED_TERRACOTTA = 90;
    private static final int ORANGE_TERRACOTTA = 91;
    private static final int CREAM_TERRACOTTA = 92;
    private static final int ICE_CYAN = 93;
    private static final int DEEP_COBALT = 94;
    private static final int SUN_PLASMA = 95;
    private static final int VERITY_SKIN = 96;
    private static final int VERITY_SHADOW = 97;
    private static final int SMILEY_YELLOW = 98;
    private static final int SPEED_SKIN = 99;
    private static final int SPEED_SKIN_DARK = 100;
    private static final int AFRO_BLACK = 101;

    private static final Map<Theme, BuiltSkyWarsLayout> SKYWARS_LAYOUT_CACHE = new EnumMap<>(Theme.class);

    private CrazyArenaMaps() {}

    // =========================================================================
    // PUBLIC API — BED WARS & SKYWARS
    // =========================================================================

    /**
     * Builds one of the 5 crazy 4-Team Bed Wars maps at {@code center} and returns all exact verified
     * team bases, generator anchors, and working launch pads (18 on Orbital Crucible, 0 on classic maps).
     */
    public static BuiltBedWarsLayout buildBedWars(ServerLevel level, BlockPos center, Theme theme) {
        int baseYOffset = (theme == Theme.SHATTERED_EARTH) ? 50 : 34;
        VoxelCanvas c = new VoxelCanvas(center.getX(), center.getY() - baseYOffset, center.getZ());
        Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases = new EnumMap<>(BedWarsTeamColor.class);
        List<BlockPos> diamondGens = new ArrayList<>(4);
        List<BlockPos> emeraldGens = new ArrayList<>(4);

        switch (theme) {
            case SHATTERED_EARTH -> buildOrbitalCrucibleBW(c, bases, diamondGens, emeraldGens);
            case HEAVEN_HELL -> buildHeavenAndHell(c, false, bases, diamondGens, emeraldGens, null, null, null);
            case SOLAR_SYSTEM -> buildSolarSystem(c, false, bases, diamondGens, emeraldGens, null, null, null);
            case VERITY -> buildVerity(c, false, bases, diamondGens, emeraldGens, null, null, null);
            case ISHOWSPEED -> buildIShowSpeed(c, false, bases, diamondGens, emeraldGens, null, null, null);
        }

        if (level != null) {
            c.flush(level);
        }
        return new BuiltBedWarsLayout(
                Collections.unmodifiableMap(bases),
                Collections.unmodifiableList(diamondGens),
                Collections.unmodifiableList(emeraldGens),
                Collections.unmodifiableList(c.launchPads)
        );
    }

    /**
     * Computes deterministic SkyWars starter island coords, top Ys, chest anchors, and launch pads
     * for any of the 5 crazy 12P SkyWars themes (cached for fast access at boot &amp; in unit tests).
     */
    public static BuiltSkyWarsLayout getSkyWarsLayout(Theme theme) {
        return SKYWARS_LAYOUT_CACHE.computeIfAbsent(theme, t -> buildSkyWarsInternal(null, t));
    }

    /**
     * Builds one of the 5 crazy 12-Player SkyWars maps centered at {@code (0, MAIN_ISLAND_Y, 0)} in
     * {@code finlandia:skywars} and returns its layout (including working launch pads on Shattered Earth).
     */
    public static BuiltSkyWarsLayout buildSkyWars(ServerLevel level, Theme theme) {
        BuiltSkyWarsLayout layout = buildSkyWarsInternal(level, theme);
        SKYWARS_LAYOUT_CACHE.put(theme, layout);
        return layout;
    }

    private static BuiltSkyWarsLayout buildSkyWarsInternal(ServerLevel level, Theme theme) {
        int baseY = switch (theme) {
            case SHATTERED_EARTH -> SkyWarsArenaBuilder.MAIN_ISLAND_Y - 50; // CY=50 -> Y=94
            case VERITY -> (SkyWarsArenaBuilder.MAIN_ISLAND_Y - 6) - 34;    // Y0=34 -> Y=88, monster top Y=140 (< LOBBY_Y 148!)
            case ISHOWSPEED -> (SkyWarsArenaBuilder.MAIN_ISLAND_Y - 4) - 34;// Y0=34 -> Y=90, statue afro Y=136 (< LOBBY_Y 148!)
            default -> SkyWarsArenaBuilder.MAIN_ISLAND_Y - 34;              // Y0=34 -> Y=94
        };
        VoxelCanvas c = new VoxelCanvas(0, baseY, 0);
        int[][] starterCoords = new int[12][2];
        int[] starterTopYs = new int[12];
        List<SkyWarsArenaBuilder.ChestAnchor> chests = new ArrayList<>(56);

        switch (theme) {
            case SHATTERED_EARTH -> buildShatteredEarthSW(c, starterCoords, starterTopYs, chests);
            case HEAVEN_HELL -> buildHeavenAndHell(c, true, null, null, null, starterCoords, starterTopYs, chests);
            case SOLAR_SYSTEM -> buildSolarSystem(c, true, null, null, null, starterCoords, starterTopYs, chests);
            case VERITY -> buildVerity(c, true, null, null, null, starterCoords, starterTopYs, chests);
            case ISHOWSPEED -> buildIShowSpeed(c, true, null, null, null, starterCoords, starterTopYs, chests);
        }

        if (level != null) {
            c.flush(level);
        }
        return new BuiltSkyWarsLayout(
                starterCoords,
                starterTopYs,
                Collections.unmodifiableList(chests),
                Collections.unmodifiableList(c.launchPads)
        );
    }

    // =========================================================================
    // THEME 1: SHATTERED EARTH (SKYWARS 12P) & ORBITAL CRUCIBLE (BED WARS 4T)
    // =========================================================================

    private static double evalRingY(int cy, double tiltX, double tiltZ, double x, double z) {
        return cy + tiltX * x + tiltZ * z;
    }

    private static void buildEarthShard(VoxelCanvas c, int cx, int cy, int cz, double rx, double ry, double rz, int seed) {
        int ix = (int) Math.ceil(rx + 1), iy = (int) Math.ceil(ry + 1), iz = (int) Math.ceil(rz + 1);
        int topDy = (int) Math.floor(ry * 0.42);
        for (int dx = -ix; dx <= ix; dx++) {
            for (int dy = -iy; dy <= iy; dy++) {
                for (int dz = -iz; dz <= iz; dz++) {
                    double nd = Math.hypot(Math.hypot(dx / rx, dy / ry), dz / rz);
                    double jag = (hash3(cx + dx, cy + dy, cz + dz, seed) - 0.5) * 0.48;
                    if (nd + jag <= 1.0) {
                        if (dy > ry * 0.42) continue;
                        boolean isTop = (dy == topDy);
                        boolean towardCore = (cx * dx + cz * dz) < 0;
                        int blk;
                        if (isTop) {
                            blk = hash2(cx + dx, cz + dz, seed + 3) < 0.45 ? GRASS
                                    : (hash2(cx + dx, cz + dz, seed + 5) < 0.55 ? OCEAN_DEEP : STONE);
                        } else if (towardCore && dy < 0) {
                            blk = hash3(cx + dx, cy + dy, cz + dz, seed + 9) < 0.45 ? MAGMA : BLACKSTONE;
                        } else {
                            blk = hash3(cx + dx, cy + dy, cz + dz, seed + 11) < 0.4 ? DEEPSLATE_BRICKS : BASALT;
                        }
                        c.setB(cx + dx, cy + dy, cz + dz, blk);
                    }
                }
            }
        }
    }

    private static void buildJaggedShatteredEarthCore(
            VoxelCanvas c,
            boolean isBedWars,
            double splitAngle,
            double ringTiltX,
            double ringTiltZ,
            int ringGaps,
            List<BlockPos> emeraldGens,
            List<SkyWarsArenaBuilder.ChestAnchor> swChests
    ) {
        final int CY = 50;
        final double R = 21.5;
        final double HALF_SHIFT = 10.5;
        double cosA = Math.cos(splitAngle), sinA = Math.sin(splitAngle);

        // 1) TWO DISCONNECTED BROKEN EARTH HALVES (Jagged Seismic Tear)
        for (int side : new int[]{-1, 1}) {
            double shiftX = side * HALF_SHIFT * cosA;
            double shiftZ = side * HALF_SHIFT * sinA;
            double shiftY = side * 3.2;
            int ir = (int) Math.ceil(R + 2);
            for (int lx = -ir; lx <= ir; lx++) {
                for (int ly = -ir; ly <= ir; ly++) {
                    for (int lz = -ir; lz <= ir; lz++) {
                        double d = Math.hypot(Math.hypot(lx, ly), lz);
                        if (d > R + 0.35) continue;
                        double alongSplit = lx * cosA + lz * sinA;
                        double perpSplit = -lx * sinA + lz * cosA;
                        double jag = Math.sin(ly * 0.26 + side) * 4.2
                                + Math.cos(perpSplit * 0.22) * 3.4
                                + (fbm2(ly * 0.14 + 3, perpSplit * 0.14 - 2, 707 + side, 2) - 0.5) * 6.5;
                        if (side < 0 && alongSplit > -1.5 + jag) continue;
                        if (side > 0 && alongSplit < 1.5 + jag) continue;

                        double distFromTear = Math.abs(alongSplit - (side * 1.5 + jag));
                        boolean nearTear = distFromTear < 3.4;
                        if (d < R - 2.4 && !nearTear) continue;

                        int wx = (int) Math.round(lx + shiftX);
                        int wy = (int) Math.round(ly + CY + shiftY);
                        int wz = (int) Math.round(lz + shiftZ);
                        if (Math.hypot(Math.hypot(wx, wy - CY), wz) < 10.2) continue;

                        int blk;
                        if (nearTear && d < R - 1.1) {
                            if (d < 8.5) blk = hash3(wx, wy, wz, 11) < 0.62 ? MAGMA : SHROOMLIGHT;
                            else if (d < 14.5) blk = hash3(wx, wy, wz, 13) < 0.56 ? MAGMA : NETHERRACK;
                            else if (d < 18.2) blk = hash3(wx, wy, wz, 15) < 0.45 ? BASALT : BLACKSTONE;
                            else blk = DEEPSLATE_BRICKS;
                        } else {
                            double lat = Math.abs(ly) / R;
                            double cont = fbm2(lx * 0.088 + 2.1, lz * 0.088 - 1.4 + ly * 0.04, 303 + (isBedWars ? 50 : 0), 3);
                            if (lat > 0.78 + (cont - 0.5) * 0.24) {
                                blk = hash3(wx, wy, wz, 21) < 0.35 ? PACKED_ICE : SNOW;
                            } else if (cont > 0.52) {
                                blk = (lat < 0.24 && cont > 0.65) ? SANDSTONE
                                        : (cont > 0.72 ? (hash3(wx, wy, wz, 23) < 0.4 ? STONE : MOSS)
                                        : (hash3(wx, wy, wz, 25) < 0.3 ? MOSS : GRASS));
                            } else if (cont > 0.46) {
                                blk = OCEAN_SHALLOW;
                            } else {
                                blk = OCEAN_DEEP;
                            }
                        }
                        c.setB(wx, wy, wz, blk);
                    }
                }
            }
            // Battle Terrace atop each drifted Earth half
            int topX = (int) Math.round(shiftX + side * 6 * cosA);
            int topZ = (int) Math.round(shiftZ + side * 6 * sinA);
            int topY = (int) Math.round(CY + shiftY + R - 2);
            c.fillCyl(topX, topY - 2, topY, topZ, 4.8, STONE_BRICKS);
            c.setB(topX + 2, topY + 1, topZ, TNT);
            c.setB(topX - 2, topY + 1, topZ, COBWEB);
            if (!isBedWars && swChests != null) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(topX, topY + 1, topZ + 1), Direction.NORTH, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(topX, topY + 1, topZ - 1), Direction.SOUTH, true, -1));
            } else {
                c.setB(topX, topY + 1, topZ, DIAMOND);
                c.setB(topX, topY + 2, topZ, SEA_LANTERN);
            }
        }

        // 2) FLOATING MOLTEN CORE suspended in the open center chasm at (0, CY, 0)
        final double CORE_R = 5.4;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double d = Math.hypot(Math.hypot(dx, dy), dz);
                    if (d > CORE_R || dy > 2) continue;
                    int blk;
                    if (dy == 2) {
                        double r2 = Math.hypot(dx, dz);
                        blk = r2 < 2.1 ? GOLD : (r2 < 3.6 ? (((dx + dz) & 1) == 0 ? GILDED_BLACKSTONE : OBSIDIAN) : MAGMA);
                    } else {
                        blk = (d > 4.2 && hash3(dx, dy, dz, 88) < 0.55) ? SHROOMLIGHT
                                : (hash3(dx, dy, dz, 89) < 0.48 ? MAGMA : GLOWSTONE);
                    }
                    c.setB(dx, CY + dy, dz, blk);
                }
            }
        }
        // Glowing Energy Halo Ring orbiting the inner Core
        for (int k = 0; k < 16; k++) {
            double a = (k / 16.0) * Math.PI * 2.0;
            c.setB((int) Math.round(Math.cos(a) * 7.2), CY + (int) Math.round(Math.sin(a) * 2.5),
                    (int) Math.round(Math.sin(a) * 7.2), (k % 2 == 0) ? ORANGE_GLASS : GOLD);
        }
        if (isBedWars) {
            int[][] emCoords = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
            for (int[] ec : emCoords) {
                c.setB(ec[0], CY + 2, ec[1], EMERALD);
                if (emeraldGens != null) {
                    emeraldGens.add(c.toWorld(ec[0], CY + 3, ec[1]));
                }
            }
            c.setB(0, CY + 2, 0, GOLD);
            c.setB(0, CY + 3, 0, BEACON_CORE);
        } else if (swChests != null) {
            int[][] coreChests = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
            for (int[] cc : coreChests) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(cc[0], CY + 3, cc[1]), facingTowardOrigin(cc[0], cc[1]), true, -1));
            }
            c.setB(0, CY + 2, 0, DIAMOND);
            c.setB(0, CY + 3, 0, ENCHANT_TABLE);
            c.setB(1, CY + 3, 1, ANVIL);
        }

        // 3) 10 FLOATING PLANET SHARDS bursting around the chasm
        double[][] shards = {
                {0, CY + 13, 15, 4.2, 3.0, 3.6}, {0, CY - 11, -15, 4.4, 3.2, 3.8},
                {-4, CY + 15, -16, 3.8, 2.8, 3.4}, {4, CY - 12, 16, 4.0, 2.8, 3.6},
                {-11, CY + 17, 17, 3.6, 2.6, 3.2}, {11, CY - 14, -17, 3.6, 2.6, 3.2},
                {14, CY + 14, 19, 3.8, 2.6, 3.4}, {-14, CY - 13, -19, 3.8, 2.6, 3.4},
                {-3, CY + 2, 21, 4.6, 3.0, 4.0}, {3, CY + 1, -21, 4.6, 3.0, 4.0}
        };
        for (int si = 0; si < shards.length; si++) {
            double[] s = shards[si];
            int sx = (int) Math.round(s[0] * cosA - s[2] * sinA);
            int sy = (int) Math.round(s[1]);
            int sz = (int) Math.round(s[0] * sinA + s[2] * cosA);
            buildEarthShard(c, sx, sy, sz, s[3], s[4], s[5], 600 + si * 19);
            int topY = sy + (int) Math.floor(s[4] * 0.42);
            if (!isBedWars && swChests != null && si < 6) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(sx, topY + 1, sz), facingTowardOrigin(sx, sz), true, -1));
            } else if (si % 2 == 0) {
                c.setB(sx, topY + 1, sz, TNT);
            } else {
                c.setB(sx, topY + 1, sz, COBWEB);
            }
        }

        // 4) SPLIT & SHATTERED SLANTED STAIR PLANETARY RINGS
        final double RING_IN = 34.0, RING_OUT = 40.5;
        for (int x = -43; x <= 43; x++) {
            for (int z = -43; z <= 43; z++) {
                double d = Math.hypot(x, z);
                if (d < RING_IN || d > RING_OUT) continue;
                double ang = (Math.atan2(z, x) + Math.PI * 2.0) % (Math.PI * 2.0);
                double sector = (ang / (Math.PI * 2.0)) * ringGaps;
                double distFromGapCenter = Math.abs((sector - Math.floor(sector)) - 0.5);
                double gapNoise = (vnoise2(x * 0.25, z * 0.25, 811) - 0.5) * 0.03;
                if (distFromGapCenter < 0.095 + gapNoise) continue;

                double ryF = evalRingY(CY, ringTiltX, ringTiltZ, x, z);
                int ry = (int) Math.round(ryF);
                double frac = ryF - Math.floor(ryF);
                boolean onEdge = (d < RING_IN + 1.0 || d > RING_OUT - 1.0);
                int blk = onEdge ? QUARTZ_BRICKS
                        : ((Math.abs(x + z) % 5 == 0) ? AMETHYST
                        : (hash2(x, z, 512) < 0.35 ? DEEPSLATE_TILES : STONE_BRICKS));
                c.setB(x, ry - 1, z, DEEPSLATE_BRICKS);
                c.setB(x, ry, z, blk);
                if (!onEdge && frac > 0.35 && frac < 0.85) {
                    int stairDir = (Math.abs(Math.sin(ang)) > Math.abs(Math.cos(ang))) ? SH_STAIR_E : SH_STAIR_S;
                    c.setB(x, ry + 1, z, (Math.abs(x) % 4 == 0) ? SMOOTH_QUARTZ : STONE_BRICKS, stairDir);
                }
            }
        }

        // 5) 2 Core Escape Launch Pads + 4 Ring-to-Core Launch Pads (SkyWars ONLY — Bed Wars uses pure bridging!)
        if (!isBedWars) {
            int pNx = (int) Math.round(-sinA * 37.0), pNz = (int) Math.round(-cosA * 37.0);
            int pNy = (int) Math.round(evalRingY(CY, ringTiltX, ringTiltZ, pNx, pNz)) + 1;
            int pSx = (int) Math.round(sinA * 37.0), pSz = (int) Math.round(cosA * 37.0);
            int pSy = (int) Math.round(evalRingY(CY, ringTiltX, ringTiltZ, pSx, pSz)) + 1;
            c.buildLaunchPad((int) Math.round(-sinA * 6.8), CY + 2, (int) Math.round(-cosA * 6.8),
                    OBSIDIAN, GOLD, pNx, pNy + 1, pNz, Math.max(CY + 2, pNy) + 14, "Orbital Ring", ChatFormatting.GOLD);
            c.buildLaunchPad((int) Math.round(sinA * 6.8), CY + 2, (int) Math.round(cosA * 6.8),
                    OBSIDIAN, GOLD, pSx, pSy + 1, pSz, Math.max(CY + 2, pSy) + 14, "Orbital Ring", ChatFormatting.GOLD);

            for (int i = 0; i < 4; i++) {
                double a = (i * Math.PI / 2.0);
                int rx = (int) Math.round(Math.cos(a) * 37.0);
                int rz = (int) Math.round(Math.sin(a) * 37.0);
                int ry = (int) Math.round(evalRingY(CY, ringTiltX, ringTiltZ, rx, rz));
                c.buildLaunchPad(rx, ry + 1, rz, QUARTZ_BRICKS, DIAMOND,
                        0, CY + 4, 0, Math.max(ry, CY) + 14, "Molten Core", ChatFormatting.AQUA);
            }
        }
    }

    private static void buildShatteredEarthSW(
            VoxelCanvas c,
            int[][] starterCoords,
            int[] starterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> chests
    ) {
        final int CY = 50;
        final double tiltX = 0.28, tiltZ = 0.24;

        // 12 Outer Spawn Asteroids launching onto the solid segments of the split slanted rings
        for (int i = 0; i < 12; i++) {
            double a = (i / 12.0) * Math.PI * 2.0;
            int ax = (int) Math.round(Math.cos(a) * 65.0);
            int az = (int) Math.round(Math.sin(a) * 65.0);
            int ay = (int) Math.round(CY + Math.sin(a * 2.0 + 0.5) * 14.0 + ((i % 3) - 1) * 5.0);
            boolean isIce = (i % 4 == 2), isLava = (i % 4 == 3);
            int ty = c.buildAsteroid(ax, ay, az, 6.2, 5.2, 6.2, 100 + i * 17,
                    isIce ? PACKED_ICE : (isLava ? BLACKSTONE : DEEPSLATE),
                    isIce ? BLUE_ICE : (isLava ? BASALT : COBBLE),
                    isIce ? SNOW : (isLava ? POLISHED_BLACKSTONE : ANDESITE),
                    isIce ? BLUE_ICE : (isLava ? MAGMA : STONE_BRICKS),
                    isIce ? DIAMOND : (isLava ? MAGMA : AMETHYST));
            c.fillCyl(ax, ty, ty, az, 3.0, isIce ? SNOW : (isLava ? POLISHED_BLACKSTONE : STONE_BRICKS));
            c.setB(ax, ty, az, SEA_LANTERN);
            c.clearHeadroom(ax, ty, az, 5);
            starterCoords[i][0] = ax;
            starterCoords[i][1] = az;
            starterTopYs[i] = c.originY + ty;

            // 3 starter chests per asteroid!
            chests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ax + 2, ty + 1, az), Direction.WEST, false, i));
            chests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ax - 2, ty + 1, az), Direction.EAST, false, i));
            chests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ax, ty + 1, az + 2), Direction.NORTH, false, i));

            if (isLava) c.setB(ax, ty, az - 2, MAGMA);
            else if (isIce) c.setB(ax, ty + 1, az - 2, COBWEB);
            else c.setB(ax, ty + 1, az - 2, TNT);

            int rx = (int) Math.round(Math.cos(a) * 37.0);
            int rz = (int) Math.round(Math.sin(a) * 37.0);
            int ry = (int) Math.round(evalRingY(CY, tiltX, tiltZ, rx, rz));
            int padX = (int) Math.round(ax - Math.cos(a) * 4.2);
            int padZ = (int) Math.round(az - Math.sin(a) * 4.2);
            c.buildLaunchPad(padX, ty, padZ, DEEPSLATE_BRICKS, isIce ? DIAMOND : GOLD,
                    rx, ry + 2, rz, Math.max(ty, ry) + 14, "Orbital Ring", isIce ? ChatFormatting.AQUA : ChatFormatting.GREEN);
        }

        // Core, Earth Halves, 10 Shards, Rings & 6 Core/Ring Launch Pads
        buildJaggedShatteredEarthCore(c, false, 0.0, tiltX, tiltZ, 4, null, chests);

        // 4 High/Low Hazard Meteor Rocks (4 Mid Chests)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 8.0;
            int mx = (int) Math.round(Math.cos(a) * 51.0);
            int mz = (int) Math.round(Math.sin(a) * 51.0);
            int my = (i % 2 == 0) ? 28 : 70;
            int ty = c.buildAsteroid(mx, my, mz, 5.0, 4.4, 5.0, 260 + i * 13,
                    OBSIDIAN, BLACKSTONE, MAGMA, POLISHED_BLACKSTONE, MAGMA);
            chests.add(new SkyWarsArenaBuilder.ChestAnchor(
                    c.toWorld(mx, ty + 1, mz), facingTowardOrigin(mx, mz), true, -1));
            c.setB(mx + 2, ty + 1, mz, TNT);
            c.setB(mx - 2, ty + 1, mz, DISPENSER);
        }
    }

    private static void buildOrbitalCrucibleBW(
            VoxelCanvas c,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens
    ) {
        final int CY = 50;
        final double tiltX = -0.26, tiltZ = 0.26;
        buildJaggedShatteredEarthCore(c, true, Math.PI / 4.0, tiltX, tiltZ, 8, emeraldGens, null);

        // 4 OPEN-AIR ORBITAL BASTION TEAM BASES (Pure Bridging — Zero Launch Pads!)
        BedWarsTeamColor[] teams = {BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW};
        double[] angles = {Math.PI / 2.0, -Math.PI / 2.0, 0.0, Math.PI};
        int[] baseYs = {42, 56, 44, 54};
        int[] wools = {RED_WOOL, BLUE_WOOL, GREEN_WOOL, YELLOW_WOOL};
        int[] trims = {RED_NETHER_BRICKS, PRISMARINE_BRICKS, MOSSY_STONE_BRICKS, SANDSTONE};

        for (int ti = 0; ti < 4; ti++) {
            double ang = angles[ti];
            int bx = (int) Math.round(Math.cos(ang) * 63.0);
            int bz = (int) Math.round(Math.sin(ang) * 63.0);
            double inX = -Math.cos(ang), inZ = -Math.sin(ang);
            double rtX = -inZ, rtZ = inX;

            int by = c.buildAsteroid(bx, baseYs[ti], bz, 11.0, 7.6, 11.0, 320 + ti * 19,
                    DEEPSLATE, BLACKSTONE, POLISHED_BLACKSTONE, STONE_BRICKS, GOLD);
            c.fillCyl(bx, by, by, bz, 8.2, DEEPSLATE_TILES);
            c.fillRing(bx, by, bz, 7.0, 8.2, wools[ti]);
            c.clearBox(bx - 7, by + 1, bz - 7, bx + 7, by + 6, bz + 7);

            // Open-air curved orbital blast-wall behind the forge
            for (int k = -5; k <= 5; k++) {
                double backOff = 7.4 - Math.abs(k) * 0.25;
                int wx = (int) Math.round(bx - inX * backOff + rtX * k);
                int wz = (int) Math.round(bz - inZ * backOff + rtZ * k);
                int wallH = 6 - (int) Math.floor(Math.abs(k) * 0.6);
                for (int h = 1; h <= wallH; h++) {
                    c.setB(wx, by + h, wz, h == wallH ? wools[ti] : (h % 2 == 0 ? DEEPSLATE_BRICKS : trims[ti]));
                }
                if (Math.abs(k) == 3 || k == 0) {
                    c.setB(wx, by + wallH + 1, wz, SEA_LANTERN);
                }
            }
            // Twin sweeping orbital antenna ribs
            double pLx = bx - inX * 6.5 - rtX * 5, pLz = bz - inZ * 6.5 - rtZ * 5;
            double pRx = bx - inX * 6.5 + rtX * 5, pRz = bz - inZ * 6.5 + rtZ * 5;
            double pTx = bx - inX * 5, pTz = bz - inZ * 5;
            c.drawTube(pLx, by + 3, pLz, (pLx + pTx) * 0.5, by + 9, (pLz + pTz) * 0.5, pTx, by + 11, pTz, 0.85, 0.55, (x, y, z, t) -> IRON, 14);
            c.drawTube(pRx, by + 3, pRz, (pRx + pTx) * 0.5, by + 9, (pRz + pTz) * 0.5, pTx, by + 11, pTz, 0.85, 0.55, (x, y, z, t) -> IRON, 14);
            c.setB((int) Math.round(pTx), by + 12, (int) Math.round(pTz), BEACON_CORE);

            // Guaranteed solid Team Base anchors with generous behind-bed defense room!
            int fx = (int) Math.round(bx - inX * 5.0), fz = (int) Math.round(bz - inZ * 5.0);
            c.fillBox(fx - 1, by, fz - 1, fx + 1, by, fz + 1, GOLD);
            c.setB(fx, by, fz, GLOWSTONE);

            int sx = (int) Math.round(bx - inX * 4.0), sz = (int) Math.round(bz - inZ * 4.0);
            int bedX = (int) Math.round(bx + inX * 4.0), bedZ = (int) Math.round(bz + inZ * 4.0);
            int shopX = (int) Math.round(bx - inX * 2.5 - rtX * 5.0), shopZ = (int) Math.round(bz - inZ * 2.5 - rtZ * 5.0);
            int upgX = (int) Math.round(bx - inX * 2.5 + rtX * 5.0), upgZ = (int) Math.round(bz - inZ * 2.5 + rtZ * 5.0);

            registerTeamBase(c, bases, teams[ti], bx, by, bz, sx, sz, fx, fz, bedX, bedZ, shopX, shopZ, upgX, upgZ);
        }

        // 4 Orbiting Diamond Ice-Comet Islands (Pure Bridging — Zero Launch Pads!)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int dx = (int) Math.round(Math.cos(a) * 51.0);
            int dz = (int) Math.round(Math.sin(a) * 51.0);
            int dy = (int) Math.round(evalRingY(CY, tiltX, tiltZ, dx * 0.7, dz * 0.7)) + 4;
            int ty = c.buildAsteroid(dx, dy, dz, 6.2, 5.2, 6.2, 410 + i * 17,
                    BLUE_ICE, PACKED_ICE, SMOOTH_QUARTZ, BLUE_ICE, DIAMOND);
            c.fillRing(dx, ty, dz, 1.8, 2.8, DIAMOND);
            c.setB(dx, ty, dz, DIAMOND);
            c.clearHeadroom(dx, ty, dz, 4);
            diamondGens.add(c.toWorld(dx, ty + 1, dz));
            c.setB(dx + 3, ty + 1, dz, TNT);
            c.setB(dx - 3, ty + 1, dz, COBWEB);
        }
    }

    // =========================================================================
    // THEME 2: HEAVEN & HELL (NORMAL BRIDGEABLE — ZERO LAUNCH PADS!)
    // =========================================================================

    private static void buildHeavenAndHell(
            VoxelCanvas c,
            boolean isSW,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens,
            int[][] swStarterCoords,
            int[] swStarterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> swChests
    ) {
        final int Y0 = 34;

        // A) UNIFIED LEVEL MID ISLAND (Y = 34, radius 18.5 — ZERO cliff shelf!)
        c.buildIsland(0, Y0, 0, 18.5, 15, 1101,
                SMOOTH_QUARTZ, CALCITE, QUARTZ_BRICKS, QUARTZ_BRICKS, DEEPSLATE_BRICKS, OBSIDIAN, GOLD);
        for (int x = -21; x <= 21; x++) {
            for (int z = -21; z <= 21; z++) {
                double sx = Math.sin(z * 0.22) * 3.6 + Math.cos(z * 0.44) * 1.2;
                double distSeam = x - sx;
                for (int y = 16; y <= Y0 + 1; y++) {
                    if (c.getB(x, y, z) == AIR) continue;
                    if (Math.abs(distSeam) <= 1.25) {
                        c.setB(x, y, z, y == Y0 ? (((x + z) % 3 == 0) ? GOLD : (hash2(x, z, 111) < 0.45 ? MAGMA : GILDED_BLACKSTONE)) : OBSIDIAN);
                    } else if (distSeam < 0) {
                        if (y == Y0) c.setB(x, y, z, (Math.abs(x) % 5 == 0 || Math.abs(z) % 5 == 0) ? QUARTZ_BRICKS : (hash2(x, z, 112) < 0.22 ? CALCITE : SMOOTH_QUARTZ));
                        else if (y < Y0 - 5) c.setB(x, y, z, hash3(x, y, z, 113) < 0.55 ? CLOUD_BLOCK : CALCITE);
                        else c.setB(x, y, z, hash3(x, y, z, 114) < 0.22 ? GOLD : QUARTZ_BRICKS);
                    } else {
                        if (y == Y0) c.setB(x, y, z, (Math.abs(x) % 5 == 0 || Math.abs(z) % 5 == 0) ? RED_NETHER_BRICKS : (hash2(x, z, 115) < 0.14 ? MAGMA : POLISHED_BLACKSTONE));
                        else if (y < Y0 - 5) c.setB(x, y, z, hash3(x, y, z, 116) < 0.35 ? OBSIDIAN : BLACKSTONE);
                        else c.setB(x, y, z, hash3(x, y, z, 117) < 0.28 ? RED_NETHER_BRICKS : BLACKSTONE);
                    }
                }
            }
        }
        c.buildCloudPuff(-14, Y0 - 5, -9, 5.2, 2.8, 5.2, 1121);
        c.buildCloudPuff(-14, Y0 - 5, 9, 5.2, 2.8, 5.2, 1122);
        for (int lz : new int[]{-8, 8}) {
            for (int y = Y0 - 10; y <= Y0 - 1; y++) {
                c.setB(17, y, lz, MAGMA);
            }
        }

        // WEST HEAVEN LANDMARK: Celestial Marble Arch + Sweeping Angel Wings & Halo
        for (int pz : new int[]{-6, 6}) {
            for (int h = 1; h <= 9; h++) c.setB(-14, Y0 + h, pz, (h % 3 == 0) ? GOLD_PILLAR : QUARTZ_PILLAR);
            c.setB(-14, Y0 + 10, pz, GOLD);
        }
        c.drawTube(-14, Y0 + 9, -6, -14, Y0 + 14, 0, -14, Y0 + 9, 6, 1.15, 1.15, (x, y, z, t) -> Math.abs(t - 0.5) < 0.15 ? GOLD : SMOOTH_QUARTZ, 16);
        c.drawTube(-15, Y0 + 9, -2, -19, Y0 + 16, -7, -21, Y0 + 21, -11, 1.5, 0.55, (x, y, z, t) -> t < 0.25 ? GOLD : SMOOTH_QUARTZ, 16);
        c.drawTube(-15, Y0 + 9, 2, -19, Y0 + 16, 7, -21, Y0 + 21, 11, 1.5, 0.55, (x, y, z, t) -> t < 0.25 ? GOLD : SMOOTH_QUARTZ, 16);
        c.fillRing(-14, Y0 + 19, 0, 2.6, 3.6, GOLD);
        for (int z = -4; z <= 4; z++) c.setB(-12, Y0 + 1, z, SMOOTH_QUARTZ, SH_STAIR_W);
        c.fillBox(-15, Y0 + 1, -4, -13, Y0 + 1, 4, QUARTZ_BRICKS);
        c.setB(-14, Y0 + 2, 0, BEACON_CORE);

        // EAST HELL LANDMARK: Infernal Obsidian Arch + Twin Curved Demon Horns
        for (int pz : new int[]{-6, 6}) {
            for (int h = 1; h <= 9; h++) c.setB(14, Y0 + h, pz, (h % 3 == 0) ? GILDED_BLACKSTONE : OBSIDIAN);
            c.setB(14, Y0 + 10, pz, CRIMSON_GLOW);
        }
        c.drawTube(14, Y0 + 9, -6, 14, Y0 + 14, 0, 14, Y0 + 9, 6, 1.15, 1.15, (x, y, z, t) -> Math.abs(t - 0.5) < 0.15 ? CRIMSON_GLOW : RED_NETHER_BRICKS, 16);
        c.drawTube(15, Y0 + 9, -4, 19, Y0 + 16, -9, 17, Y0 + 22, -7, 1.6, 0.45, (x, y, z, t) -> t > 0.72 ? CRIMSON_GLOW : OBSIDIAN, 16);
        c.drawTube(15, Y0 + 9, 4, 19, Y0 + 16, 9, 17, Y0 + 22, 7, 1.6, 0.45, (x, y, z, t) -> t > 0.72 ? CRIMSON_GLOW : OBSIDIAN, 16);
        for (int y = Y0 + 8; y <= Y0 + 12; y++) c.setB(14, y, 0, CHAIN);
        c.setB(14, Y0 + 7, 0, SOUL_LANTERN);
        for (int z = -4; z <= 4; z++) c.setB(12, Y0 + 1, z, POLISHED_BLACKSTONE, SH_STAIR_E);
        c.fillBox(13, Y0 + 1, -4, 15, Y0 + 1, 4, RED_NETHER_BRICKS);
        c.setB(14, Y0 + 2, 0, SHROOMLIGHT);

        if (!isSW) {
            int[][] ems = {{-7, -7, 1}, {-7, 7, 1}, {7, -7, 0}, {7, 7, 0}};
            for (int[] e : ems) {
                c.fillBox(e[0] - 1, Y0, e[1] - 1, e[0] + 1, Y0, e[1] + 1, e[2] == 1 ? GOLD : GILDED_BLACKSTONE);
                c.setB(e[0], Y0, e[1], EMERALD);
                if (emeraldGens != null) emeraldGens.add(c.toWorld(e[0], Y0 + 1, e[1]));
            }
            // 4 TEAM BASES (d = 50, Y = 34)
            BedWarsTeamColor[] teams = {BedWarsTeamColor.BLUE, BedWarsTeamColor.YELLOW, BedWarsTeamColor.RED, BedWarsTeamColor.GREEN};
            double[] angles = {Math.PI * 0.75, -Math.PI * 0.75, Math.PI * 0.25, -Math.PI * 0.25};
            boolean[] isHeav = {true, true, false, false};
            int[] wools = {BLUE_WOOL, YELLOW_WOOL, RED_WOOL, GREEN_WOOL};

            for (int ti = 0; ti < 4; ti++) {
                double ang = angles[ti];
                int bx = (int) Math.round(Math.cos(ang) * 50.0);
                int bz = (int) Math.round(Math.sin(ang) * 50.0);
                double inX = -Math.cos(ang), inZ = -Math.sin(ang);
                double rtX = -inZ, rtZ = inX;

                if (isHeav[ti]) {
                    c.buildIsland(bx, Y0, bz, 10.8, 13, 1200 + ti * 17,
                            SMOOTH_QUARTZ, CALCITE, QUARTZ_BRICKS, QUARTZ_BRICKS, CLOUD_BLOCK, CLOUD_BLOCK, GOLD);
                    c.buildCloudPuff(bx, Y0 - 5, bz, 8.8, 3.4, 8.8, 1210 + ti * 17);
                    c.fillCyl(bx, Y0, Y0, bz, 7.6, SMOOTH_QUARTZ);
                    c.fillRing(bx, Y0, bz, 6.4, 7.6, wools[ti]);
                    int pcx = (int) Math.round(bx - inX * 5.6), pcz = (int) Math.round(bz - inZ * 5.6);
                    for (double sIn : new double[]{-1.8, 1.8}) {
                        for (double sRt : new double[]{-3.2, 3.2}) {
                            int px = (int) Math.round(pcx + inX * sIn + rtX * sRt);
                            int pz = (int) Math.round(pcz + inZ * sIn + rtZ * sRt);
                            for (int h = 1; h <= 6; h++) c.setB(px, Y0 + h, pz, h == 6 ? GOLD : QUARTZ_PILLAR);
                            c.setB(px, Y0 + 7, pz, GLOWSTONE);
                        }
                    }
                    c.fillRing(pcx, Y0 + 7, pcz, 2.2, 3.6, GOLD);
                    c.setB(pcx, Y0, pcz, GOLD);
                } else {
                    c.buildIsland(bx, Y0, bz, 10.8, 13, 1300 + ti * 17,
                            POLISHED_BLACKSTONE, BLACKSTONE, RED_NETHER_BRICKS, OBSIDIAN, RED_NETHER_BRICKS, OBSIDIAN, MAGMA);
                    c.fillCyl(bx, Y0, Y0, bz, 7.6, POLISHED_BLACKSTONE);
                    c.fillRing(bx, Y0, bz, 6.4, 7.6, wools[ti]);
                    int pcx = (int) Math.round(bx - inX * 5.6), pcz = (int) Math.round(bz - inZ * 5.6);
                    for (double sIn : new double[]{-1.8, 1.8}) {
                        for (double sRt : new double[]{-3.2, 3.2}) {
                            int px = (int) Math.round(pcx + inX * sIn + rtX * sRt);
                            int pz = (int) Math.round(pcz + inZ * sIn + rtZ * sRt);
                            for (int h = 1; h <= 6; h++) c.setB(px, Y0 + h, pz, h == 6 ? GILDED_BLACKSTONE : OBSIDIAN);
                            c.setB(px, Y0 + 7, pz, SOUL_LANTERN);
                        }
                    }
                    c.drawTube(pcx - rtX * 3.5, Y0 + 6, pcz - rtZ * 3.5, pcx - rtX * 5, Y0 + 10, pcz - rtZ * 5,
                            pcx - rtX * 2.5, Y0 + 13, pcz - rtZ * 2.5, 1.0, 0.4, (x, y, z, t) -> t > 0.7 ? CRIMSON_GLOW : OBSIDIAN, 12);
                    c.drawTube(pcx + rtX * 3.5, Y0 + 6, pcz + rtZ * 3.5, pcx + rtX * 5, Y0 + 10, pcz + rtZ * 5,
                            pcx + rtX * 2.5, Y0 + 13, pcz + rtZ * 2.5, 1.0, 0.4, (x, y, z, t) -> t > 0.7 ? CRIMSON_GLOW : OBSIDIAN, 12);
                    c.setB(pcx, Y0, pcz, MAGMA);
                }

                int fx = (int) Math.round(bx - inX * 5.6), fz = (int) Math.round(bz - inZ * 5.6);
                int sx = (int) Math.round(bx - inX * 3.6), sz = (int) Math.round(bz - inZ * 3.6);
                int bedX = (int) Math.round(bx + inX * 4.5), bedZ = (int) Math.round(bz + inZ * 4.5);
                int shopX = (int) Math.round(bx - inX * 2.5 - rtX * 5.0), shopZ = (int) Math.round(bz - inZ * 2.5 - rtZ * 5.0);
                int upgX = (int) Math.round(bx - inX * 2.5 + rtX * 5.0), upgZ = (int) Math.round(bz - inZ * 2.5 + rtZ * 5.0);
                registerTeamBase(c, bases, teams[ti], bx, Y0, bz, sx, sz, fx, fz, bedX, bedZ, shopX, shopZ, upgX, upgZ);
            }

            // 4 DIAMOND ISLANDS (d = 32, Y = 34)
            c.buildIsland(-32, Y0, 0, 6.2, 10, 1401, SMOOTH_QUARTZ, CALCITE, QUARTZ_BRICKS, CLOUD_BLOCK, QUARTZ_BRICKS, CLOUD_BLOCK, GOLD);
            c.fillRing(-32, Y0, 0, 1.8, 2.8, DIAMOND);
            c.setB(-32, Y0, 0, DIAMOND);
            diamondGens.add(c.toWorld(-32, Y0 + 1, 0));

            c.buildIsland(32, Y0, 0, 6.2, 10, 1402, POLISHED_BLACKSTONE, RED_NETHER_BRICKS, OBSIDIAN, OBSIDIAN, BLACKSTONE, OBSIDIAN, MAGMA);
            c.fillRing(32, Y0, 0, 1.8, 2.8, DIAMOND);
            c.setB(32, Y0, 0, DIAMOND);
            diamondGens.add(c.toWorld(32, Y0 + 1, 0));

            for (int sz : new int[]{-32, 32}) {
                c.buildIsland(0, Y0, sz, 6.0, 10, 1410 + sz, SMOOTH_QUARTZ, BLACKSTONE, DEEPSLATE, QUARTZ_BRICKS, OBSIDIAN, OBSIDIAN, GOLD);
                for (int dx = -6; dx <= 6; dx++) {
                    for (int dz = -6; dz <= 6; dz++) {
                        if (c.getB(dx, Y0, sz + dz) != AIR) {
                            c.setB(dx, Y0, sz + dz, dx < 0 ? SMOOTH_QUARTZ : (dx > 0 ? POLISHED_BLACKSTONE : GOLD));
                        }
                    }
                }
                c.fillRing(0, Y0, sz, 1.6, 2.5, DIAMOND);
                c.setB(0, Y0, sz, DIAMOND);
                diamondGens.add(c.toWorld(0, Y0 + 1, sz));
            }
        } else if (swChests != null) {
            // SKYWARS MID: 6 Mid Chests + Central Enchanting Table & Anvil
            int[][] midC = {{-7, -7}, {-7, 7}, {7, -7}, {7, 7}, {-5, 0}, {5, 0}};
            for (int[] mc : midC) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(mc[0], Y0 + 1, mc[1]), facingTowardOrigin(mc[0], mc[1]), true, -1));
            }
            c.setB(0, Y0, 0, DIAMOND);
            c.setB(0, Y0 + 1, 0, ENCHANT_TABLE);
            c.setB(0, Y0 + 1, 2, ANVIL);

            // 4 Sub-Mid Tier-2 Loot Shrines (d = 29, 2 chests each = 8 Mid Chests)
            int[][] shrines = {{-29, 0, 0}, {29, 0, 1}, {0, -29, 2}, {0, 29, 2}};
            for (int[] sh : shrines) {
                int sx = sh[0], sz = sh[1], mode = sh[2];
                if (mode == 0) {
                    c.buildIsland(sx, Y0 + 1, sz, 5.2, 8, 1421, SMOOTH_QUARTZ, CALCITE, QUARTZ_BRICKS, CLOUD_BLOCK, GOLD, CLOUD_BLOCK, GOLD);
                } else if (mode == 1) {
                    c.buildIsland(sx, Y0 + 1, sz, 5.2, 8, 1422, POLISHED_BLACKSTONE, RED_NETHER_BRICKS, OBSIDIAN, OBSIDIAN, MAGMA, OBSIDIAN, MAGMA);
                } else {
                    c.buildIsland(sx, Y0 + 1, sz, 5.2, 8, 1423 + sz, SMOOTH_QUARTZ, BLACKSTONE, DEEPSLATE, QUARTZ_BRICKS, OBSIDIAN, OBSIDIAN, GOLD);
                    for (int dx = -5; dx <= 5; dx++) {
                        for (int dz = -5; dz <= 5; dz++) {
                            if (c.getB(sx + dx, Y0 + 1, sz + dz) != AIR) {
                                c.setB(sx + dx, Y0 + 1, sz + dz, dx < 0 ? SMOOTH_QUARTZ : (dx > 0 ? POLISHED_BLACKSTONE : GOLD));
                            }
                        }
                    }
                }
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx - 2, Y0 + 2, sz), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx + 2, Y0 + 2, sz), Direction.WEST, true, -1));
            }

            // 12 SPLIT SKYWARS SOLO SPAWN ISLANDS (d = 43: 6 West Heaven + 6 East Hell)
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2.0 + Math.PI / 12.0;
                int sx = (int) Math.round(Math.cos(a) * 43.0);
                int sz = (int) Math.round(Math.sin(a) * 43.0);
                int sy = Y0 + (i % 3);
                if (sx < 0) {
                    c.buildIsland(sx, sy, sz, 5.6, 9, 1450 + i * 7, SMOOTH_QUARTZ, CALCITE, QUARTZ_BRICKS, CLOUD_BLOCK, QUARTZ_BRICKS, CLOUD_BLOCK, GOLD);
                    c.setB(sx, sy, sz, GOLD);
                    c.setB(sx, sy + 1, sz - 3, QUARTZ_PILLAR);
                    c.setB(sx, sy + 2, sz - 3, GLOWSTONE);
                } else {
                    c.buildIsland(sx, sy, sz, 5.6, 9, 1470 + i * 7, POLISHED_BLACKSTONE, RED_NETHER_BRICKS, OBSIDIAN, OBSIDIAN, BLACKSTONE, OBSIDIAN, MAGMA);
                    c.setB(sx, sy, sz, GILDED_BLACKSTONE);
                    c.setB(sx, sy + 1, sz - 3, OBSIDIAN);
                    c.setB(sx, sy + 2, sz - 3, SOUL_LANTERN);
                }
                c.clearHeadroom(sx, sy, sz, 5);
                swStarterCoords[i][0] = sx;
                swStarterCoords[i][1] = sz;
                swStarterTopYs[i] = c.originY + sy;
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx + 2, sy + 1, sz), Direction.WEST, false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx - 2, sy + 1, sz), Direction.EAST, false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx, sy + 1, sz + 2), Direction.NORTH, false, i));
            }
        }
    }

    // =========================================================================
    // THEME 3: THE SOLAR SYSTEM (NORMAL BRIDGEABLE — ZERO LAUNCH PADS!)
    // =========================================================================

    private static void buildSolarSystem(
            VoxelCanvas c,
            boolean isSW,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens,
            int[][] swStarterCoords,
            int[] swStarterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> swChests
    ) {
        final int Y0 = 34;

        // A) THE SUN IN THE MIDDLE (0, Y0, 0) — Sphere R = 15.2
        c.buildPlanetSphere(0, Y0, 0, 15.2, 0.48, (dx, dy, dz, d, isTop, wx, wy, wz) -> {
            double gran = fbm2(wx * 0.18 + 3.1, wz * 0.18 - 1.7 + dy * 0.12, 2001, 3);
            if (isTop) {
                double r2 = Math.hypot(dx, dz);
                if (r2 < 2.2) return GOLD;
                if (gran > 0.64) return SUN_PLASMA;
                if (gran > 0.50) return GLOWSTONE;
                if (gran > 0.38) return SHROOMLIGHT;
                return hash2(wx, wz, 2002) < 0.35 ? MAGMA : ORANGE_TERRACOTTA;
            }
            if (gran > 0.62) return SUN_PLASMA;
            if (gran > 0.48) return SHROOMLIGHT;
            if (gran > 0.34) return ORANGE_TERRACOTTA;
            return hash3(wx, wy, wz, 2003) < 0.45 ? GLOWSTONE : MAGMA;
        });
        // 4 Dramatic Looping Solar Flare Prominences
        for (int i = 0; i < 4; i++) {
            double a0 = (i * Math.PI / 2.0) + 0.18, a1 = a0 + 0.72, am = (a0 + a1) * 0.5;
            double rEdge = 13.0;
            c.drawTube(
                    Math.cos(a0) * rEdge, Y0, Math.sin(a0) * rEdge,
                    Math.cos(am) * (rEdge + 5.5), Y0 + 13, Math.sin(am) * (rEdge + 5.5),
                    Math.cos(a1) * rEdge, Y0, Math.sin(a1) * rEdge,
                    1.35, 0.95, (x, y, z, t) -> (t > 0.35 && t < 0.65) ? ORANGE_GLASS
                            : ((((int) Math.round(x + y + z)) & 1) == 0 ? SUN_PLASMA : GOLD), 18);
        }

        if (isSW && swChests != null) {
            // SKYWARS SUN MID: 8 Solar Chests + Enchanting Table & Anvil
            int[][] sunChests = {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}, {0, -8}, {0, 8}, {-8, 0}, {8, 0}};
            for (int[] sc : sunChests) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(sc[0], Y0 + 1, sc[1]), facingTowardOrigin(sc[0], sc[1]), true, -1));
            }
            c.setB(0, Y0, 0, DIAMOND);
            c.setB(0, Y0 + 1, 0, ENCHANT_TABLE);
            c.setB(2, Y0 + 1, 0, ANVIL);

            // 4 Sub-Mid Asteroid Belt Rocks (8 Mid Chests)
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
                int ax = (int) Math.round(Math.cos(a) * 27.0);
                int az = (int) Math.round(Math.sin(a) * 27.0);
                c.buildPlanetSphere(ax, Y0 + 1, az, 4.4, 0.45,
                        (dx, dy, dz, d, isTop, wx, wy, wz) -> hash3(wx, wy, wz, 2901 + idx) < 0.35 ? DEEPSLATE : STONE);
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ax - 1, Y0 + 2, az), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ax + 1, Y0 + 2, az), Direction.WEST, true, -1));
            }

            // 12 UNIQUE PLANETS & MOONS SPAWNS (d = 45)
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2.0;
                int px = (int) Math.round(Math.cos(a) * 45.0);
                int pz = (int) Math.round(Math.sin(a) * 45.0);
                int py = Y0 + (i % 3);
                final int worldIdx = i;
                c.buildPlanetSphere(px, py, pz, 6.0, 0.45, (dx, dy, dz, d, t, wx, wy, wz) -> switch (worldIdx) {
                    case 0 -> fbm2(wx * 0.3, wz * 0.3, 2101, 2) < 0.42 ? DEEPSLATE : (hash3(wx, wy, wz, 2102) < 0.5 ? STONE : ANDESITE); // Mercury
                    case 1 -> Math.sin(dy * 0.7 + wx * 0.2) > 0.2 ? CREAM_TERRACOTTA : (Math.sin(dy * 0.7) > -0.3 ? SANDSTONE : ORANGE_TERRACOTTA); // Venus
                    case 2 -> dy < -4.2 ? SNOW : (fbm2(dx * 0.28 + 1, dz * 0.28 - 1, 2301, 2) > 0.52 ? GRASS : OCEAN_DEEP); // Earth
                    case 3 -> hash3(wx, wy, wz, 2355) < 0.35 ? CALCITE : (hash3(wx, wy, wz, 2356) < 0.5 ? ANDESITE : COBBLE); // Moon
                    case 4 -> dy < -4.2 ? SNOW : (fbm2(wx * 0.25, wz * 0.25, 2401, 2) > 0.52 ? ORANGE_TERRACOTTA : RED_TERRACOTTA); // Mars
                    case 5 -> (!t && Math.hypot(dy + 1.5, dz) < 2.0) ? RED_WOOL : (Math.sin(dy * 0.9) > 0.2 ? CREAM_TERRACOTTA : ORANGE_TERRACOTTA); // Jupiter
                    case 6 -> hash3(wx, wy, wz, 2555) < 0.25 ? MAGMA : (hash3(wx, wy, wz, 2556) < 0.5 ? YELLOW_WOOL : ORANGE_TERRACOTTA); // Io
                    case 7 -> Math.sin(dy * 0.9) > 0.1 ? CREAM_TERRACOTTA : SANDSTONE; // Saturn
                    case 8 -> hash3(wx, wy, wz, 2655) < 0.4 ? GOLD : ORANGE_TERRACOTTA; // Titan
                    case 9 -> Math.sin(dy * 0.7) > 0.3 ? SNOW : ICE_CYAN; // Uranus
                    case 10 -> Math.sin(dy * 0.8) > 0.6 ? SNOW : (Math.sin(dy * 0.8) > -0.2 ? DEEP_COBALT : BLUE_WOOL); // Neptune
                    default -> (dx + dz > 0) ? SNOW : RED_TERRACOTTA; // Pluto
                });
                if (i == 7) { // Saturn Flat Rings
                    for (int rx = -9; rx <= 9; rx++) {
                        for (int rz = -9; rz <= 9; rz++) {
                            double rd = Math.hypot(rx, rz);
                            if (rd >= 6.8 && rd <= 9.2 && !(rd > 7.8 && rd < 8.2)) {
                                c.setB(px + rx, py - 1, pz + rz, rd < 7.8 ? CREAM_TERRACOTTA : GOLD_GLASS);
                            }
                        }
                    }
                } else if (i == 9) { // Uranus Tilted Ice Ring
                    for (int k = 0; k < 40; k++) {
                        double ra = (k / 40.0) * Math.PI * 2.0;
                        c.setB(px + (int) Math.round(Math.sin(ra) * 1.5),
                                py - 2 + (int) Math.round(Math.sin(ra) * 7.5),
                                pz + (int) Math.round(Math.cos(ra) * 7.5),
                                (k % 2 == 0) ? SNOW : CYAN_GLASS);
                    }
                }
                c.clearHeadroom(px, py, pz, 5);
                swStarterCoords[i][0] = px;
                swStarterCoords[i][1] = pz;
                swStarterTopYs[i] = c.originY + py;
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(px + 2, py + 1, pz), Direction.WEST, false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(px - 2, py + 1, pz), Direction.EAST, false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(px, py + 1, pz + 2), Direction.NORTH, false, i));
            }
            return;
        }

        // BED WARS SUN MID: 4 Central Solar Emerald Generators
        c.setB(0, Y0 + 1, 0, GOLD);
        c.setB(0, Y0 + 2, 0, BEACON_CORE);
        for (int[] ec : new int[][]{{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            c.fillBox(ec[0] - 1, Y0, ec[1] - 1, ec[0] + 1, Y0, ec[1] + 1, GILDED_BLACKSTONE);
            c.setB(ec[0], Y0, ec[1], EMERALD);
            if (emeraldGens != null) emeraldGens.add(c.toWorld(ec[0], Y0 + 1, ec[1]));
        }

        // B) INNER RING — 4 TERRESTRIAL DIAMOND PLANETS (d = 32, Y = 34, R = 7.4)
        final int INNER_R = 32;
        // 1. Mercury (45°)
        int mx = (int) Math.round(Math.cos(Math.PI * 0.25) * INNER_R), mz = (int) Math.round(Math.sin(Math.PI * 0.25) * INNER_R);
        c.buildPlanetSphere(mx, Y0, mz, 7.4, 0.45, (dx, dy, dz, d, t, wx, wy, wz) -> {
            double cr = fbm2(wx * 0.30, wz * 0.30 + dy * 0.2, 2101, 2);
            if (cr < 0.36) return DEEPSLATE;
            if (cr < 0.50) return COBBLE;
            return hash3(wx, wy, wz, 2102) < 0.5 ? STONE : ANDESITE;
        });
        c.fillRing(mx, Y0, mz, 1.5, 2.5, DIAMOND);
        c.setB(mx, Y0, mz, DIAMOND);
        diamondGens.add(c.toWorld(mx, Y0 + 1, mz));

        // 2. Venus (135°)
        int vx = (int) Math.round(Math.cos(Math.PI * 0.75) * INNER_R), vz = (int) Math.round(Math.sin(Math.PI * 0.75) * INNER_R);
        c.buildPlanetSphere(vx, Y0, vz, 7.4, 0.45, (dx, dy, dz, d, t, wx, wy, wz) -> {
            double sw = Math.sin(dy * 0.65 + fbm2(wx * 0.22, wz * 0.22, 2201, 2) * 3.5);
            if (sw > 0.45) return CREAM_TERRACOTTA;
            if (sw > 0.0) return SANDSTONE;
            if (sw > -0.45) return ORANGE_TERRACOTTA;
            return YELLOW_WOOL;
        });
        c.fillRing(vx, Y0, vz, 1.5, 2.5, DIAMOND);
        c.setB(vx, Y0, vz, DIAMOND);
        diamondGens.add(c.toWorld(vx, Y0 + 1, vz));

        // 3. Earth + orbiting Moon (225°)
        int ex = (int) Math.round(Math.cos(Math.PI * 1.25) * INNER_R), ez = (int) Math.round(Math.sin(Math.PI * 1.25) * INNER_R);
        c.buildPlanetSphere(ex, Y0, ez, 7.4, 0.45, (dx, dy, dz, d, t, wx, wy, wz) -> {
            if (dy < -5.2) return SNOW;
            double cont = fbm2(dx * 0.24 + 1.8, dz * 0.24 - 1.2 + dy * 0.1, 2301, 3);
            if (cont > 0.54) return hash3(wx, wy, wz, 2302) < 0.35 ? MOSS : GRASS;
            if (cont > 0.47) return OCEAN_SHALLOW;
            return OCEAN_DEEP;
        });
        c.buildPlanetSphere(ex - 9, Y0 + 6, ez - 6, 2.6, 0.95, (dx, dy, dz, d, t, wx, wy, wz) -> hash3(wx, wy, wz, 2309) < 0.35 ? CALCITE : ANDESITE);
        c.fillRing(ex, Y0, ez, 1.5, 2.5, DIAMOND);
        c.setB(ex, Y0, ez, DIAMOND);
        diamondGens.add(c.toWorld(ex, Y0 + 1, ez));

        // 4. Mars (315°)
        int rx = (int) Math.round(Math.cos(Math.PI * 1.75) * INNER_R), rz = (int) Math.round(Math.sin(Math.PI * 1.75) * INNER_R);
        c.buildPlanetSphere(rx, Y0, rz, 7.4, 0.45, (dx, dy, dz, d, t, wx, wy, wz) -> {
            if (dy < -5.4) return SNOW;
            double n = fbm2(wx * 0.25, wz * 0.25 + dy * 0.15, 2401, 2);
            if (n > 0.62) return ORANGE_TERRACOTTA;
            if (n > 0.38) return RED_TERRACOTTA;
            return RED_NETHER_BRICKS;
        });
        c.fillRing(rx, Y0, rz, 1.5, 2.5, DIAMOND);
        c.setB(rx, Y0, rz, DIAMOND);
        diamondGens.add(c.toWorld(rx, Y0 + 1, rz));

        // C) OUTER RING — 4 GIANT PLANET TEAM BASES (d = 53, Y = 34)
        final int OUTER_R = 53;
        // 5. Jupiter (East — RED)
        {
            int jx = OUTER_R, jz = 0;
            c.buildPlanetSphere(jx, Y0, jz, 10.6, 0.46, (dx, dy, dz, d, isTop, wx, wy, wz) -> {
                if (!isTop && dx < -3 && Math.hypot((dy + 2.5) / 2.6, (dz - 2.0) / 3.8) < 1.0) {
                    return Math.hypot((dy + 2.5) / 1.4, (dz - 2.0) / 2.2) < 1.0 ? RED_WOOL : RED_TERRACOTTA;
                }
                double band = Math.sin(dy * 0.85 + Math.sin(dz * 0.25) * 0.7);
                if (isTop) return Math.hypot(dx, dz) < 5.2 ? CREAM_TERRACOTTA : (band > 0 ? ORANGE_TERRACOTTA : SANDSTONE);
                if (band > 0.52) return SMOOTH_QUARTZ;
                if (band > 0.12) return CREAM_TERRACOTTA;
                if (band > -0.35) return ORANGE_TERRACOTTA;
                return RED_TERRACOTTA;
            });
            c.buildPlanetSphere(jx + 11, Y0 + 7, jz - 9, 2.5, 0.95, (dx, dy, dz, d, t, wx, wy, wz) -> hash3(wx, wy, wz, 2505) < 0.35 ? ORANGE_TERRACOTTA : YELLOW_WOOL);
            decoratePlanetBase(c, bases, BedWarsTeamColor.RED, jx, Y0, jz, 0.0, RED_WOOL, RED_TERRACOTTA, SHROOMLIGHT);
        }
        // 6. Saturn (South — YELLOW) with walkable Cassini Rings!
        {
            int sx = 0, sz = OUTER_R;
            c.buildPlanetSphere(sx, Y0, sz, 10.4, 0.46, (dx, dy, dz, d, isTop, wx, wy, wz) -> {
                double band = Math.sin(dy * 0.95 + Math.cos(dx * 0.2) * 0.4);
                if (isTop) return Math.hypot(dx, dz) < 5.2 ? CREAM_TERRACOTTA : SANDSTONE;
                if (band > 0.45) return CREAM_TERRACOTTA;
                if (band > -0.15) return SANDSTONE;
                if (band > -0.60) return GOLD;
                return ORANGE_TERRACOTTA;
            });
            for (int rrx = -17; rrx <= 17; rrx++) {
                for (int rrz = -17; rrz <= 17; rrz++) {
                    double rd = Math.hypot(rrx, rrz);
                    if (rd < 12.2 || rd > 16.6) continue;
                    if (rd > 14.3 && rd < 14.9) continue;
                    int ry = Y0 - 2 + (int) Math.round(rrx * 0.08);
                    int blk = rd < 13.3 ? CREAM_TERRACOTTA : (rd < 14.3 ? SANDSTONE : (rd < 15.8 ? SMOOTH_QUARTZ : GOLD_GLASS));
                    c.setB(sx + rrx, ry, sz + rrz, blk);
                }
            }
            decoratePlanetBase(c, bases, BedWarsTeamColor.YELLOW, sx, Y0, sz, Math.PI / 2.0, YELLOW_WOOL, GOLD, GLOWSTONE);
        }
        // 7. Uranus (West — BLUE) with Tilted Vertical Ice Ring!
        {
            int ux = -OUTER_R, uz = 0;
            c.buildPlanetSphere(ux, Y0, uz, 10.4, 0.46, (dx, dy, dz, d, isTop, wx, wy, wz) -> {
                double band = Math.sin(dy * 0.6 + dz * 0.15);
                if (isTop) return Math.hypot(dx, dz) < 5.2 ? ICE_CYAN : PACKED_ICE;
                if (band > 0.45) return SNOW;
                if (band > -0.15) return ICE_CYAN;
                return PACKED_ICE;
            });
            for (int k = 0; k < 64; k++) {
                double a = (k / 64.0) * Math.PI * 2.0;
                double ringR = 13.0;
                int ry = (int) Math.round(Y0 - 4 + Math.sin(a) * ringR);
                int rrz = (int) Math.round(Math.cos(a) * ringR);
                int rrx = (int) Math.round(Math.sin(a) * 2.5);
                if (ry >= 18) c.setB(ux + rrx, ry, uz + rrz, (k % 3 == 0) ? SNOW : CYAN_GLASS);
            }
            decoratePlanetBase(c, bases, BedWarsTeamColor.BLUE, ux, Y0, uz, Math.PI, BLUE_WOOL, BLUE_ICE, SEA_LANTERN);
        }
        // 8. Neptune (North — GREEN) with Great Dark Spot & Triton!
        {
            int nx = 0, nz = -OUTER_R;
            c.buildPlanetSphere(nx, Y0, nz, 10.4, 0.46, (dx, dy, dz, d, isTop, wx, wy, wz) -> {
                if (!isTop && dz > 3 && Math.hypot((dy + 2) / 2.4, (dx - 2) / 3.4) < 1.0) return OBSIDIAN;
                double band = Math.sin(dy * 0.8 + Math.cos(dx * 0.22) * 0.6);
                if (isTop) return Math.hypot(dx, dz) < 5.2 ? DEEP_COBALT : BLUE_WOOL;
                if (band > 0.72) return SNOW;
                if (band > 0.15) return DEEP_COBALT;
                if (band > -0.40) return OCEAN_DEEP;
                return BLUE_WOOL;
            });
            c.buildPlanetSphere(nx - 11, Y0 + 7, nz - 8, 2.5, 0.95, (dx, dy, dz, d, t, wx, wy, wz) -> hash3(wx, wy, wz, 2805) < 0.4 ? SNOW : ICE_CYAN);
            decoratePlanetBase(c, bases, BedWarsTeamColor.GREEN, nx, Y0, nz, -Math.PI / 2.0, GREEN_WOOL, DEEP_COBALT, BEACON_CORE);
        }
    }

    private static void decoratePlanetBase(
            VoxelCanvas c,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            BedWarsTeamColor team,
            int bx, int Y0, int bz, double ang, int wool, int trimBlk, int lightBlk
    ) {
        double inX = -Math.cos(ang), inZ = -Math.sin(ang);
        double rtX = -inZ, rtZ = inX;
        c.fillRing(bx, Y0, bz, 5.2, 6.2, wool);
        // Sculptural Planetary Observatory Arch behind the Forge
        double pLx = bx - inX * 5.8 - rtX * 4.5, pLz = bz - inZ * 5.8 - rtZ * 4.5;
        double pRx = bx - inX * 5.8 + rtX * 4.5, pRz = bz - inZ * 5.8 + rtZ * 4.5;
        double pTx = bx - inX * 6.2, pTz = bz - inZ * 6.2;
        c.drawTube(pLx, Y0, pLz, (pLx + pTx) * 0.5, Y0 + 7.5, (pLz + pTz) * 0.5, pTx, Y0 + 8.5, pTz, 0.9, 0.6, (x, y, z, t) -> trimBlk, 12);
        c.drawTube(pRx, Y0, pRz, (pRx + pTx) * 0.5, Y0 + 7.5, (pRz + pTz) * 0.5, pTx, Y0 + 8.5, pTz, 0.9, 0.6, (x, y, z, t) -> trimBlk, 12);
        c.setB((int) Math.round(pTx), Y0 + 10, (int) Math.round(pTz), lightBlk);

        int fx = (int) Math.round(bx - inX * 5.2), fz = (int) Math.round(bz - inZ * 5.2);
        c.fillBox(fx - 1, Y0, fz - 1, fx + 1, Y0, fz + 1, IRON);
        c.setB(fx, Y0, fz, GOLD);

        int sx = (int) Math.round(bx - inX * 3.8), sz = (int) Math.round(bz - inZ * 3.8);
        int bedX = (int) Math.round(bx + inX * 4.0), bedZ = (int) Math.round(bz + inZ * 4.0);
        int shopX = (int) Math.round(bx - inX * 2.4 - rtX * 4.8), shopZ = (int) Math.round(bz - inZ * 2.4 - rtZ * 4.8);
        int upgX = (int) Math.round(bx - inX * 2.4 + rtX * 4.8), upgZ = (int) Math.round(bz - inZ * 2.4 + rtZ * 4.8);
        registerTeamBase(c, bases, team, bx, Y0, bz, sx, sz, fx, fz, bedX, bedZ, shopX, shopZ, upgX, upgZ);
    }

    // =========================================================================
    // THEME 4: VERITY (SMILEY ARENA + GIANT MONSTER GRABBING ONTO MID!)
    // =========================================================================

    private static void buildSmileyIsland(VoxelCanvas c, int cx, int Y0, int cz, double r, int style, int rimBlk) {
        // style: 0 = classic, 1 = wink, 2 = verity toothy grin
        int ir = (int) Math.ceil(r + 1);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r + 0.25) continue;
                int depth = Math.max(2, (int) Math.round(7.0 * Math.sqrt(Math.max(0.0, 1.0 - (d / (r + 0.5)) * (d / (r + 0.5))))));
                boolean onOuterRim = (d > r - 1.15);
                for (int dy = -depth; dy <= 0; dy++) {
                    int blk;
                    if (dy == 0) blk = onOuterRim ? rimBlk : SMILEY_YELLOW;
                    else if (dy >= -2) blk = onOuterRim ? OBSIDIAN : VERITY_SKIN;
                    else blk = hash3(cx + dx, Y0 + dy, cz + dz, 3101) < 0.4 ? DEEPSLATE : VERITY_SHADOW;
                    c.setB(cx + dx, Y0 + dy, cz + dz, blk);
                }
                if (!onOuterRim) {
                    double nx = dx / r, nz = dz / r;
                    boolean eyeL = Math.hypot((nx + 0.32) / 0.14, (nz + 0.28) / 0.22) < 1.0;
                    boolean eyeR = (style == 1)
                            ? (Math.abs(nz + 0.26) < 0.09 && nx > 0.14 && nx < 0.50)
                            : (Math.hypot((nx - 0.32) / 0.14, (nz + 0.28) / 0.22) < 1.0);
                    double md = Math.hypot(nx, nz - 0.06);
                    boolean inSmile = (nz > 0.14 && md > 0.44 && md < 0.62 && Math.abs(nx) < 0.60);
                    boolean inVerityMouth = (style == 2 && nz > 0.10 && md > 0.34 && md < 0.66 && Math.abs(nx) < 0.68);
                    if (eyeL || eyeR) {
                        c.setB(cx + dx, Y0, cz + dz, OBSIDIAN);
                    } else if (inVerityMouth) {
                        boolean isTooth = (md > 0.44 && md < 0.56 && (Math.abs(dx) % 2 == 0));
                        c.setB(cx + dx, Y0, cz + dz, isTooth ? BONE_BLOCK : OBSIDIAN);
                    } else if (inSmile) {
                        c.setB(cx + dx, Y0, cz + dz, OBSIDIAN);
                    }
                }
            }
        }
    }

    private static void buildVerity(
            VoxelCanvas c,
            boolean isSW,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens,
            int[][] swStarterCoords,
            int[] swStarterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> swChests
    ) {
        final int Y0 = 34;

        // A) BIG CENTRAL VERITY SMILEY PLATFORM (R = 17.5)
        buildSmileyIsland(c, 0, Y0, 0, 17.5, 2, OBSIDIAN);
        if (!isSW) {
            for (int[] ec : new int[][]{{-11, -7}, {11, -7}, {-11, 8}, {11, 8}}) {
                c.fillBox(ec[0] - 1, Y0, ec[1] - 1, ec[0] + 1, Y0, ec[1] + 1, GILDED_BLACKSTONE);
                c.setB(ec[0], Y0, ec[1], EMERALD);
                if (emeraldGens != null) emeraldGens.add(c.toWorld(ec[0], Y0 + 1, ec[1]));
            }
        } else if (swChests != null) {
            int[][] midC = {{-11, -6}, {11, -6}, {-11, 7}, {11, 7}, {-6, -2}, {6, -2}, {-5, 9}, {5, 9}};
            for (int[] mc : midC) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(mc[0], Y0 + 1, mc[1]), facingTowardOrigin(mc[0], mc[1]), true, -1));
            }
            c.setB(0, Y0, 1, DIAMOND);
            c.setB(0, Y0 + 1, 1, ENCHANT_TABLE);
            c.setB(0, Y0 + 1, 3, ANVIL);
        }

        // B) THE GAUNT MUSTARD-YELLOW VERITY MONSTER LOOMING ABOVE MID & GRABBING ONTO ITS RIM!
        // 1. Ribbed Torso leaning forward over the North rim (Y = 40..64)
        for (int y = 40; y <= 64; y++) {
            double t = (y - 40) / 24.0;
            double rx = 4.6 + Math.sin(t * Math.PI * 0.92) * 3.8 + (t > 0.8 ? 1.8 : 0.0);
            double rz = 3.2 + Math.sin(t * Math.PI * 0.85) * 1.4;
            double cz = -18.0 + t * 5.2;
            for (int dx = -11; dx <= 11; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double d = Math.hypot(dx / rx, dz / rz);
                    if (d > 1.0) continue;
                    boolean isRibZone = (y >= 47 && y <= 60 && dz > 0 && d > 0.62);
                    boolean isRibGroove = isRibZone && (y % 2 == 0) && Math.abs(dx) > 1.2 && Math.abs(dx) < rx - 0.8;
                    boolean isSternum = (y >= 48 && y <= 61 && dz > 0 && Math.abs(dx) <= 1.2);
                    boolean isCollarHollow = (y >= 61 && y <= 63 && dz > 0 && Math.abs(dx) > 1.5 && Math.abs(dx) < 5.2);
                    if (isRibGroove && d > 0.86) continue;
                    int blk = VERITY_SKIN;
                    if (isRibGroove || isCollarHollow || (d < 0.78 && dz < -1)) blk = VERITY_SHADOW;
                    else if (isSternum || (isRibZone && y % 2 == 1 && d > 0.84)) {
                        blk = hash3(dx, y, dz, 3201) < 0.25 ? CREAM_TERRACOTTA : VERITY_SKIN;
                    }
                    c.setB(dx, y, (int) Math.round(cz + dz), blk);
                }
            }
        }
        // Gaunt lower legs trailing down behind the North rim
        c.drawTube(-3.2, 40, -18, -4.2, 31, -20, -4.5, 22, -21, 2.2, 1.4, (x, y, z, t) -> VERITY_SKIN, 14);
        c.drawTube(3.2, 40, -18, 4.2, 31, -20, 4.5, 22, -21, 2.2, 1.4, (x, y, z, t) -> VERITY_SKIN, 14);

        // 2. LONG LANKY ARMS & 4 CLAWED FINGERS GRABBING ONTO THE BIG MID PLATFORM!
        for (int side : new int[]{-1, 1}) {
            c.drawTube(side * 8.5, 62, -13, side * 15.5, 53, -15, side * 14.0, 44, -13, 2.1, 1.6,
                    (x, y, z, t) -> t > 0.5 && (((int) Math.round(y)) % 3 == 0) ? VERITY_SHADOW : VERITY_SKIN, 16);
            c.drawTube(side * 14.0, 44, -13, side * 13.5, 39, -12, side * 11.5, 35.5, -12.0, 1.65, 1.45,
                    (x, y, z, t) -> VERITY_SKIN, 14);
            c.fillBox(side * 10, Y0 + 1, -14, side * 13, Y0 + 2, -11, VERITY_SKIN);
            for (int fi = 0; fi < 4; fi++) {
                double fx0 = side * (10.0 + fi * 1.15);
                double fz0 = -11.5 + (fi == 0 ? 1.5 : 0.0);
                c.drawTube(fx0, Y0 + 2, fz0 - 1, fx0 - side * 0.6, Y0 + 2.4, fz0 + 2.2,
                        fx0 - side * 1.0, Y0 + 1.0, fz0 + 4.4, 0.58, 0.42,
                        (x, y, z, t) -> t > 0.72 ? VERITY_SHADOW : VERITY_SKIN, 10);
            }
            c.drawTube(side * 12.5, Y0 + 1, -13, side * 14.2, Y0 - 0.5, -12, side * 13.0, Y0 - 2.5, -11,
                    0.6, 0.42, (x, y, z, t) -> VERITY_SHADOW, 8);
        }

        // 3. LONG STRETCHED NECK
        c.drawTube(0, 63, -13, 0, 67, -11, 0, 71, -9, 2.3, 1.85,
                (x, y, z, t) -> Math.abs(Math.round(x)) == 1 && z > -10 ? VERITY_SHADOW : VERITY_SKIN, 12);

        // 4. OVERSIZED CREEPY HEAD (0, 78, -8) — HOLLOW BLACK EYES & MASSIVE TOOTHY GRIN!
        final int hx = 0, hy = 78, hz = -8;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = -7; dy <= 8; dy++) {
                for (int dz = -7; dz <= 7; dz++) {
                    double d = Math.hypot(Math.hypot(dx / 6.0, (dy - 0.4) / 7.2), dz / 6.0);
                    if (d > 1.0) continue;
                    boolean inEyeL = dz > 1 && Math.hypot((dx + 2.4) / 1.55, (dy - 1.3) / 1.75) < 1.0;
                    boolean inEyeR = dz > 1 && Math.hypot((dx - 2.4) / 1.55, (dy - 1.3) / 1.75) < 1.0;
                    if ((inEyeL || inEyeR) && dz > 3.2) continue;
                    double smileY = -3.4 + (dx * dx) * 0.085;
                    boolean inMouth = dz > 1.5 && Math.abs(dx) <= 4.6 && dy >= smileY - 1.35 && dy <= smileY + 1.45;
                    int blk = VERITY_SKIN;
                    if (inEyeL || inEyeR) {
                        blk = OBSIDIAN;
                    } else if (inMouth) {
                        boolean isGumEdge = (dy > smileY + 0.95 || dy < smileY - 0.95 || Math.abs(dx) >= 4.2);
                        if (isGumEdge) blk = OBSIDIAN;
                        else if (dz >= 3.5) {
                            boolean isMidSplit = Math.abs(dy - smileY) < 0.28;
                            blk = isMidSplit ? VERITY_SHADOW : (((dx + 10) % 2 == 0) ? BONE_BLOCK : CALCITE);
                        } else {
                            blk = RED_TERRACOTTA;
                        }
                    } else {
                        boolean nearEyeRim = dz > 2 && (Math.hypot((dx + 2.4) / 2.2, (dy - 1.3) / 2.4) < 1.0
                                || Math.hypot((dx - 2.4) / 2.2, (dy - 1.3) / 2.4) < 1.0);
                        if (nearEyeRim || (dy < -4.2 && dz > 1)) blk = VERITY_SHADOW;
                    }
                    c.setB(hx + dx, hy + dy, hz + dz, blk);
                }
            }
        }

        if (isSW && swChests != null) {
            // 4 Sub-Mid Mini Smiley Loot Coins (8 Mid Chests)
            for (int i = 0; i < 4; i++) {
                double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
                int sx = (int) Math.round(Math.cos(a) * 28.0);
                int sz = (int) Math.round(Math.sin(a) * 28.0);
                buildSmileyIsland(c, sx, Y0, sz, 4.6, i % 2 == 0 ? 0 : 1, OBSIDIAN);
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx - 2, Y0 + 1, sz), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(sx + 2, Y0 + 1, sz), Direction.WEST, true, -1));
            }
            // 12 Smiley Face Solo Spawns (d = 43, R = 6.2)
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2.0;
                int sx = (int) Math.round(Math.cos(a) * 43.0);
                int sz = (int) Math.round(Math.sin(a) * 43.0);
                buildSmileyIsland(c, sx, Y0, sz, 6.2, i % 3, OBSIDIAN);
                double outX = Math.cos(a), outZ = Math.sin(a), rtX = -outZ, rtZ = outX;
                c.clearHeadroom(sx, Y0, sz, 5);
                swStarterCoords[i][0] = sx;
                swStarterCoords[i][1] = sz;
                swStarterTopYs[i] = c.originY + Y0;
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx + outX * 3.5), Y0 + 1, (int) Math.round(sz + outZ * 3.5)), facingTowardOrigin(sx, sz), false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx + outX * 2.5 + rtX * 2.5), Y0 + 1, (int) Math.round(sz + outZ * 2.5 + rtZ * 2.5)), facingTowardOrigin(sx, sz), false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx + outX * 2.5 - rtX * 2.5), Y0 + 1, (int) Math.round(sz + outZ * 2.5 - rtZ * 2.5)), facingTowardOrigin(sx, sz), false, i));
            }
            return;
        }

        // C) 4 INNER DIAMOND SMILEY ISLANDS (d = 32)
        for (int i = 0; i < 4; i++) {
            double a = (i * Math.PI / 2.0) + Math.PI / 4.0;
            int dx = (int) Math.round(Math.cos(a) * 32.0);
            int dz = (int) Math.round(Math.sin(a) * 32.0);
            buildSmileyIsland(c, dx, Y0, dz, 6.6, i % 2, OBSIDIAN);
            c.setB(dx, Y0, dz, DIAMOND);
            diamondGens.add(c.toWorld(dx, Y0 + 1, dz));
        }

        // D) 4 OUTER TEAM BASE SMILEY ISLANDS (d = 50)
        BedWarsTeamColor[] teams = {BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW};
        double[] angles = {0.0, Math.PI / 2.0, Math.PI, -Math.PI / 2.0};
        int[] wools = {RED_WOOL, BLUE_WOOL, GREEN_WOOL, YELLOW_WOOL};
        int[] styles = {0, 1, 2, 0};

        for (int ti = 0; ti < 4; ti++) {
            double ang = angles[ti];
            int bx = (int) Math.round(Math.cos(ang) * 50.0);
            int bz = (int) Math.round(Math.sin(ang) * 50.0);
            double inX = -Math.cos(ang), inZ = -Math.sin(ang);
            double rtX = -inZ, rtZ = inX;

            buildSmileyIsland(c, bx, Y0, bz, 10.6, styles[ti], wools[ti]);
            double pLx = bx - inX * 7.5 - rtX * 4, pLz = bz - inZ * 7.5 - rtZ * 4;
            double pRx = bx - inX * 7.5 + rtX * 4, pRz = bz - inZ * 7.5 + rtZ * 4;
            double pTx = bx - inX * 8.0, pTz = bz - inZ * 8.0;
            c.drawTube(pLx, Y0, pLz, (pLx + pTx) * 0.5, Y0 + 7.5, (pLz + pTz) * 0.5, pTx, Y0 + 8.5, pTz, 0.85, 0.55, (x, y, z, t) -> OBSIDIAN, 12);
            c.drawTube(pRx, Y0, pRz, (pRx + pTx) * 0.5, Y0 + 7.5, (pRz + pTz) * 0.5, pTx, Y0 + 8.5, pTz, 0.85, 0.55, (x, y, z, t) -> OBSIDIAN, 12);
            c.setB((int) Math.round(pTx), Y0 + 10, (int) Math.round(pTz), GLOWSTONE);

            int fx = (int) Math.round(bx - inX * 6.0), fz = (int) Math.round(bz - inZ * 6.0);
            c.fillBox(fx - 1, Y0, fz - 1, fx + 1, Y0, fz + 1, GOLD);

            int sx = (int) Math.round(bx - inX * 4.0), sz = (int) Math.round(bz - inZ * 4.0);
            int bedX = (int) Math.round(bx + inX * 4.0), bedZ = (int) Math.round(bz + inZ * 4.0);
            int shopX = (int) Math.round(bx - inX * 2.5 - rtX * 5.0), shopZ = (int) Math.round(bz - inZ * 2.5 - rtZ * 5.0);
            int upgX = (int) Math.round(bx - inX * 2.5 + rtX * 5.0), upgZ = (int) Math.round(bz - inZ * 2.5 + rtZ * 5.0);
            registerTeamBase(c, bases, teams[ti], bx, Y0, bz, sx, sz, fx, fz, bedX, bedZ, shopX, shopZ, upgX, upgZ);
        }
    }

    // =========================================================================
    // THEME 5: ISHOWSPEED ARENA (SOCCER PITCH + COLOSSAL STATUE + MINI FIGURES!)
    // =========================================================================

    private static void buildMiniSpeedFigure(VoxelCanvas c, int cx, int y0, int cz, double facingAng, int jerseyBlk, boolean backflip) {
        double fX = Math.cos(facingAng), fZ = Math.sin(facingAng);
        double rX = -fZ, rZ = fX;
        java.util.function.BiConsumer<int[], Integer> put = (p, blk) -> {
            int lx = p[0], ly = p[1], lz = p[2];
            int fy = backflip ? (13 - ly) : ly;
            int wx = (int) Math.round(cx + rX * lx + fX * lz);
            int wz = (int) Math.round(cz + rZ * lx + fZ * lz);
            c.setB(wx, y0 + fy + (backflip ? 3 : 0), wz, blk);
        };
        for (int sx : new int[]{-1, 1}) {
            put.accept(new int[]{sx, 1, 0}, RED_WOOL);
            put.accept(new int[]{sx, 2, 0}, SPEED_SKIN);
            put.accept(new int[]{sx, 3, 0}, SPEED_SKIN);
            put.accept(new int[]{sx, 4, 0}, OBSIDIAN);
            put.accept(new int[]{sx, 5, 0}, OBSIDIAN);
        }
        for (int lx = -2; lx <= 2; lx++) {
            for (int ly = 6; ly <= 9; ly++) {
                for (int lz = -1; lz <= 1; lz++) {
                    int blk = jerseyBlk;
                    if (ly == 6 && jerseyBlk == RED_WOOL) blk = GREEN_WOOL;
                    if (lz == 1 && ly == 9 && Math.abs(lx) <= 1) blk = DIAMOND;
                    if (lz == 1 && ((ly == 8 && lx >= 0 && lx <= 1) || (ly == 7 && lx == 0))) blk = GOLD;
                    put.accept(new int[]{lx, ly, lz}, blk);
                }
            }
        }
        for (int sx : new int[]{-3, 3}) {
            put.accept(new int[]{sx, 9, 0}, jerseyBlk);
            put.accept(new int[]{sx, 10, 0}, SPEED_SKIN);
            put.accept(new int[]{sx, 11, 1}, SPEED_SKIN);
        }
        for (int lx = -2; lx <= 2; lx++) {
            for (int ly = 10; ly <= 13; ly++) {
                for (int lz = -1; lz <= 1; lz++) {
                    int blk = SPEED_SKIN;
                    if (lz == 1 && ly == 11 && Math.abs(lx) <= 1) blk = SMOOTH_QUARTZ;
                    if (lz == 1 && ly == 12 && Math.abs(lx) == 1) blk = OBSIDIAN;
                    if (lz == 0 && ly == 11 && Math.abs(lx) == 2) blk = DIAMOND;
                    put.accept(new int[]{lx, ly, lz}, blk);
                }
            }
        }
        for (int lx = -3; lx <= 3; lx++) {
            for (int ly = 13; ly <= 15; ly++) {
                for (int lz = -2; lz <= 2; lz++) {
                    if (ly == 13 && lz >= 1 && Math.abs(lx) <= 2) continue;
                    if (Math.hypot(Math.hypot(lx / 3.2, (ly - 13.5) / 2.2), lz / 2.4) <= 1.0) {
                        put.accept(new int[]{lx, ly, lz}, AFRO_BLACK);
                    }
                }
            }
        }
    }

    private static void buildIShowSpeed(
            VoxelCanvas c,
            boolean isSW,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens,
            int[][] swStarterCoords,
            int[] swStarterTopYs,
            List<SkyWarsArenaBuilder.ChestAnchor> swChests
    ) {
        final int Y0 = 34;

        // A) GIANT GREEN STRIPED SOCCER PITCH MID (36×26)
        for (int x = -18; x <= 18; x++) {
            for (int z = -13; z <= 13; z++) {
                double ed = Math.max(Math.abs(x) / 18.0, Math.abs(z) / 13.0);
                int depth = Math.max(2, (int) Math.round(9.0 * (1.0 - ed * 0.72)));
                for (int dy = -depth; dy <= 0; dy++) {
                    if (dy == 0) {
                        boolean isOuterLine = (Math.abs(x) == 16 && Math.abs(z) <= 11) || (Math.abs(z) == 11 && Math.abs(x) <= 16);
                        boolean isHalfLine = (x == 0 && Math.abs(z) <= 11);
                        boolean isCircle = (Math.abs(Math.hypot(x, z) - 4.5) < 0.65);
                        boolean isPenBox = (Math.abs(x) == 12 && Math.abs(z) <= 5) || (Math.abs(z) == 5 && Math.abs(x) >= 12 && Math.abs(x) <= 16);
                        if (isOuterLine || isHalfLine || isCircle || isPenBox) c.setB(x, Y0, z, SMOOTH_QUARTZ);
                        else if (Math.abs(x) > 16 || Math.abs(z) > 11) c.setB(x, Y0, z, STONE_BRICKS);
                        else c.setB(x, Y0, z, (((x + 18) / 3) % 2 == 0) ? GRASS : MOSS);
                    } else {
                        c.setB(x, Y0 + dy, z, dy > -3 ? DIRT : (hash3(x, Y0 + dy, z, 4001) < 0.4 ? DEEPSLATE_BRICKS : STONE));
                    }
                }
            }
        }
        // Twin Playable Soccer Goals
        for (int gx : new int[]{-16, 16}) {
            for (int h = 1; h <= 5; h++) {
                c.setB(gx, Y0 + h, -4, SMOOTH_QUARTZ);
                c.setB(gx, Y0 + h, 4, SMOOTH_QUARTZ);
            }
            for (int z = -4; z <= 4; z++) c.setB(gx, Y0 + 5, z, SMOOTH_QUARTZ);
            int backX = gx + Integer.signum(gx) * 2;
            for (int h = 1; h <= 4; h++) {
                for (int z = -3; z <= 3; z++) c.setB(backX, Y0 + h, z, IRON_BARS);
            }
        }
        if (!isSW) {
            for (int[] ec : new int[][]{{-14, -9}, {14, -9}, {-14, 9}, {14, 9}}) {
                c.fillBox(ec[0] - 1, Y0, ec[1] - 1, ec[0] + 1, Y0, ec[1] + 1, GOLD);
                c.setB(ec[0], Y0, ec[1], EMERALD);
                if (emeraldGens != null) emeraldGens.add(c.toWorld(ec[0], Y0 + 1, ec[1]));
            }
        } else if (swChests != null) {
            int[][] midC = {{-15, 0}, {15, 0}, {-10, -6}, {10, -6}, {-10, 6}, {10, 6}, {0, -7}, {0, 7}};
            for (int[] mc : midC) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld(mc[0], Y0 + 1, mc[1]), facingTowardOrigin(mc[0], mc[1]), true, -1));
            }
            c.setB(0, Y0, 0, DIAMOND);
            c.setB(0, Y0 + 1, 0, ENCHANT_TABLE);
            c.setB(2, Y0 + 1, 0, ANVIL);
        }

        // B) COLOSSAL 3D ISHOWSPEED CENTERPIECE STATUE BEHIND NORTH TOUCHLINE (0, Y0..Y0+46, -14)
        final int sx = 0, sz = -14;
        c.fillBox(-9, Y0 - 4, sz - 6, 9, Y0, sz + 4, POLISHED_BLACKSTONE);
        c.fillBox(-8, Y0, sz - 5, 8, Y0, sz + 3, RED_NETHER_BRICKS);
        for (int side : new int[]{-1, 1}) {
            c.fillBox(side * 4 - 2, Y0 + 1, sz - 2, side * 4 + 2, Y0 + 2, sz + 3, RED_WOOL);
            c.fillBox(side * 4 - 2, Y0 + 1, sz + 2, side * 4 + 2, Y0 + 1, sz + 3, GOLD);
            c.drawTube(side * 4.5, Y0 + 3, sz, side * 4.2, Y0 + 8, sz, side * 3.2, Y0 + 14, sz, 2.0, 2.2,
                    (x, y, z, t) -> y < Y0 + 7 ? GREEN_WOOL : (y < Y0 + 10 ? SPEED_SKIN : OBSIDIAN), 12);
        }
        c.fillBox(-6, Y0 + 12, sz - 3, 6, Y0 + 15, sz + 3, OBSIDIAN);
        // Torso: Portugal #7 Red & Green Jersey + Gold 7 + Iced-Out Diamond Chain
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = 16; dy <= 29; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean isGreenDiag = (dy < 21 + dx * 0.25);
                    int blk = isGreenDiag ? GREEN_WOOL : RED_WOOL;
                    if (Math.abs(dx) == 6 && dy >= 26) blk = GOLD;
                    if (dz == 3) {
                        boolean is7 = (dy == 26 && dx >= -2 && dx <= 2) || (dy == 25 && dx == 2) || (dy == 24 && dx == 1)
                                || (dy == 23 && dx == 0) || (dy == 22 && dx == 0) || (dy == 21 && dx == -1);
                        if (is7) blk = GOLD;
                        boolean isChain = (dy == 29 && Math.abs(dx) <= 3) || (dy == 28 && Math.abs(dx) == 2) || (dy == 27 && Math.abs(dx) <= 1);
                        if (isChain) blk = (dx == 0 && dy == 27) ? GOLD : DIAMOND;
                    }
                    c.setB(sx + dx, Y0 + dy, sz + dz, blk);
                }
            }
        }
        // Raised Arms + Giant Checkered Soccer Ball held aloft!
        c.drawTube(6, Y0 + 27, sz, 11, Y0 + 31, sz + 2, 13, Y0 + 38, sz + 3, 2.0, 1.6,
                (x, y, z, t) -> y < Y0 + 30 ? RED_WOOL : SPEED_SKIN, 14);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (Math.hypot(Math.hypot(dx, dy), dz) <= 4.1) {
                        boolean patch = ((Math.abs(dx) + Math.abs(dy) + Math.abs(dz)) % 4 == 0)
                                || (Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && dz > 2);
                        c.setB(14 + dx, Y0 + 43 + dy, sz + 3 + dz, patch ? OBSIDIAN : WHITE_WOOL);
                    }
                }
            }
        }
        c.drawTube(-6, Y0 + 27, sz, -11, Y0 + 29, sz + 3, -13, Y0 + 35, sz + 5, 2.0, 1.6,
                (x, y, z, t) -> y < Y0 + 29 ? RED_WOOL : SPEED_SKIN, 14);
        // Sculpted Head + Diamond Stud Earrings + Huge Curly Black Afro!
        c.fillBox(-2, Y0 + 29, sz - 2, 2, Y0 + 31, sz + 2, SPEED_SKIN);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 31; dy <= 40; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (Math.hypot(Math.hypot(dx / 5.4, (dy - 35.5) / 5.0), dz / 4.6) > 1.0) continue;
                    int blk = (Math.abs(dx) >= 4 || dy == 31) ? SPEED_SKIN_DARK : SPEED_SKIN;
                    if (dz >= 3) {
                        if (dy == 38 && Math.abs(dx) >= 1 && Math.abs(dx) <= 3) blk = AFRO_BLACK;
                        else if (dy == 36 && (dx == -3 || dx == 3)) blk = WHITE_WOOL;
                        else if (dy == 36 && (dx == -2 || dx == 2)) blk = OBSIDIAN;
                        else if (dy == 34 && Math.abs(dx) <= 2) blk = SPEED_SKIN_DARK;
                        else if (dy == 33 && Math.abs(dx) <= 2) blk = SMOOTH_QUARTZ;
                        else if (dy == 32 && Math.abs(dx) <= 2) blk = RED_TERRACOTTA;
                    }
                    c.setB(sx + dx, Y0 + dy, sz + dz, blk);
                }
            }
        }
        c.setB(sx - 5, Y0 + 34, sz, DIAMOND);
        c.setB(sx + 5, Y0 + 34, sz, DIAMOND);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 37; dy <= 46; dy++) {
                for (int dz = -6; dz <= 5; dz++) {
                    if (dy <= 40 && dz >= 2 && Math.abs(dx) <= 4) continue;
                    double n = (hash3(dx, dy, dz, 4040) - 0.5) * 0.24;
                    if (Math.hypot(Math.hypot(dx / 7.2, (dy - 40.5) / 5.4), (dz + 0.5) / 5.8) + n <= 1.0) {
                        c.setB(sx + dx, Y0 + dy, sz + dz, AFRO_BLACK);
                    }
                }
            }
        }

        // C) 4 INNER FAN-FAVORITE ISLANDS (BW Diamond Gens / SW Tier-2 Chests)
        // 1. CR7 Golden #7 Shrine (23, 23)
        {
            int ix = 23, iz = 23;
            c.buildIsland(ix, Y0, iz, 6.8, 10, 4101, RED_WOOL, GREEN_WOOL, RED_NETHER_BRICKS, OBSIDIAN, GOLD, OBSIDIAN, RED_NETHER_BRICKS);
            for (int dx = -2; dx <= 2; dx++) c.setB(ix + dx, Y0 + 9, iz - 2, GOLD);
            c.setB(ix + 2, Y0 + 8, iz - 2, GOLD); c.setB(ix + 1, Y0 + 7, iz - 2, GOLD); c.setB(ix + 1, Y0 + 6, iz - 2, GOLD);
            c.setB(ix, Y0 + 5, iz - 2, GOLD); c.setB(ix, Y0 + 4, iz - 2, GOLD); c.setB(ix - 1, Y0 + 3, iz - 2, GOLD);
            c.setB(ix - 1, Y0 + 2, iz - 2, GOLD); c.setB(ix - 1, Y0 + 1, iz - 2, GOLD);
            if (!isSW) {
                c.fillRing(ix, Y0, iz + 1, 1.5, 2.4, DIAMOND);
                c.setB(ix, Y0, iz + 1, DIAMOND);
                diamondGens.add(c.toWorld(ix, Y0 + 1, iz + 1));
            } else if (swChests != null) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix - 2, Y0 + 1, iz + 2), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix + 2, Y0 + 1, iz + 2), Direction.WEST, true, -1));
            }
        }
        // 2. Giant 3D Checkered Soccer Ball (-23, 23)
        {
            int ix = -23, iz = 23, cy = Y0 - 3;
            for (int dx = -7; dx <= 7; dx++) {
                for (int dy = -7; dy <= 7; dy++) {
                    for (int dz = -7; dz <= 7; dz++) {
                        if (cy + dy > Y0 || Math.hypot(Math.hypot(dx, dy), dz) > 7.2) continue;
                        boolean isPent = ((Math.abs(dx) + Math.abs(dy) + Math.abs(dz)) % 5 == 0) || (Math.hypot(dx, dz) < 2.2 && cy + dy == Y0);
                        c.setB(ix + dx, cy + dy, iz + dz, isPent ? OBSIDIAN : WHITE_WOOL);
                    }
                }
            }
            if (!isSW) {
                c.setB(ix, Y0, iz, DIAMOND);
                diamondGens.add(c.toWorld(ix, Y0 + 1, iz));
            } else if (swChests != null) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix - 2, Y0 + 1, iz), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix + 2, Y0 + 1, iz), Direction.WEST, true, -1));
            }
        }
        // 3. One Piece — Luffy's Giant Straw Hat (-23, -23)
        {
            int ix = -23, iz = -23;
            c.fillCyl(ix, Y0 - 1, Y0, iz, 7.4, YELLOW_WOOL);
            c.fillRing(ix, Y0, iz, 4.6, 5.6, RED_WOOL);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dy = 1; dy <= 4; dy++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        if (Math.hypot(Math.hypot(dx / 4.8, dy / 4.2), dz / 4.8) <= 1.0) {
                            c.setB(ix + dx, Y0 + dy, iz + dz, dy == 1 ? RED_WOOL : ((((dx + dz) & 1) == 0) ? YELLOW_WOOL : SANDSTONE));
                        }
                    }
                }
            }
            c.fillCyl(ix, Y0 - 4, Y0 - 2, iz, 4.8, OAK_PLANKS);
            c.fillCyl(ix, Y0 - 6, Y0 - 5, iz, 2.5, SPRUCE_PLANKS);
            if (!isSW) {
                c.setB(ix, Y0 + 4, iz, DIAMOND);
                diamondGens.add(c.toWorld(ix, Y0 + 5, iz));
            } else if (swChests != null) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix - 6, Y0 + 1, iz), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix + 6, Y0 + 1, iz), Direction.WEST, true, -1));
            }
        }
        // 4. RGB Streaming Setup (23, -23)
        {
            int ix = 23, iz = -23;
            c.buildIsland(ix, Y0, iz, 6.8, 10, 4104, POLISHED_BLACKSTONE, DEEPSLATE_TILES, OBSIDIAN, OBSIDIAN, PURPLE_WOOL, OBSIDIAN, CYAN_GLASS);
            c.fillBox(ix - 3, Y0 + 1, iz - 3, ix + 3, Y0 + 1, iz - 2, DARK_OAK_WOOD);
            c.fillBox(ix - 3, Y0 + 2, iz - 3, ix + 3, Y0 + 6, iz - 3, OBSIDIAN);
            c.fillBox(ix - 2, Y0 + 3, iz - 2, ix + 2, Y0 + 5, iz - 2, CYAN_GLASS);
            c.setB(ix - 4, Y0 + 2, iz - 2, RED_WOOL);
            c.setB(ix + 4, Y0 + 2, iz - 2, PURPLE_WOOL);
            if (!isSW) {
                c.setB(ix, Y0, iz + 2, DIAMOND);
                diamondGens.add(c.toWorld(ix, Y0 + 1, iz + 2));
            } else if (swChests != null) {
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix - 2, Y0 + 1, iz + 2), Direction.EAST, true, -1));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(c.toWorld(ix + 2, Y0 + 1, iz + 2), Direction.WEST, true, -1));
            }
        }

        if (isSW && swChests != null) {
            int[] jerseys = {RED_WOOL, YELLOW_WOOL, BLUE_WOOL, GREEN_WOOL};
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2.0;
                int sx2 = (int) Math.round(Math.cos(a) * 48.0);
                int sz2 = (int) Math.round(Math.sin(a) * 48.0);
                int sy2 = Y0 + (i % 3);
                double inX = -Math.cos(a), inZ = -Math.sin(a), rtX = -inZ, rtZ = inX;
                int kind = i % 4;
                c.buildIsland(sx2, sy2, sz2, 6.2, 9, 4300 + i * 11,
                        kind == 0 ? GRASS : (kind == 1 ? POLISHED_BLACKSTONE : STONE_BRICKS),
                        kind == 0 ? MOSS : SMOOTH_QUARTZ,
                        DEEPSLATE_BRICKS, OBSIDIAN, RED_NETHER_BRICKS, OBSIDIAN, GOLD);

                int px = (int) Math.round(sx2 - inX * 3.5), pz = (int) Math.round(sz2 - inZ * 3.5);
                if (i % 3 == 0) {
                    buildMiniSpeedFigure(c, px, sy2, pz, a + Math.PI, jerseys[i / 3], i == 9);
                } else if (kind == 1) {
                    for (int k = -2; k <= 2; k++) {
                        for (int h = 1; h <= 3; h++) {
                            c.setB((int) Math.round(px + rtX * k), sy2 + h, (int) Math.round(pz + rtZ * k),
                                    (h == 2 && Math.abs(k) <= 1) ? SMOOTH_QUARTZ : RED_WOOL);
                        }
                    }
                } else if (kind == 2) {
                    c.setB(px, sy2 + 1, pz, GOLD);
                    c.setB(px, sy2 + 2, pz, GLOWSTONE);
                    c.setB((int) Math.round(px + rtX * 2), sy2 + 1, (int) Math.round(pz + rtZ * 2), TNT);
                } else {
                    for (int h = 1; h <= 4; h++) c.setB(px, sy2 + h, pz, (h % 2 == 0) ? RED_WOOL : GREEN_WOOL);
                    c.setB(px, sy2 + 5, pz, GOLD);
                }
                c.clearHeadroom(sx2, sy2, sz2, 5);
                swStarterCoords[i][0] = sx2;
                swStarterCoords[i][1] = sz2;
                swStarterTopYs[i] = c.originY + sy2;
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx2 + inX * 2.5), sy2 + 1, (int) Math.round(sz2 + inZ * 2.5)), facingTowardOrigin(sx2, sz2), false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx2 + rtX * 3.0), sy2 + 1, (int) Math.round(sz2 + rtZ * 3.0)), facingTowardOrigin(sx2, sz2), false, i));
                swChests.add(new SkyWarsArenaBuilder.ChestAnchor(
                        c.toWorld((int) Math.round(sx2 - rtX * 3.0), sy2 + 1, (int) Math.round(sz2 - rtZ * 3.0)), facingTowardOrigin(sx2, sz2), false, i));
            }
            return;
        }

        // D) 4 OUTER TEAM BASE ISLANDS (d = 52)
        BedWarsTeamColor[] teams = {BedWarsTeamColor.RED, BedWarsTeamColor.YELLOW, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN};
        double[] angles = {0.0, Math.PI / 2.0, Math.PI, -Math.PI / 2.0};
        int[] wools = {RED_WOOL, YELLOW_WOOL, BLUE_WOOL, GREEN_WOOL};
        String[] props = {"cr7", "car", "youtube", "backflip"};

        for (int ti = 0; ti < 4; ti++) {
            double ang = angles[ti];
            int bx = (int) Math.round(Math.cos(ang) * 52.0);
            int bz = (int) Math.round(Math.sin(ang) * 52.0);
            double inX = -Math.cos(ang), inZ = -Math.sin(ang);
            double rtX = -inZ, rtZ = inX;
            boolean isPitch = "backflip".equals(props[ti]);

            c.buildIsland(bx, Y0, bz, 11.4, 13, 4200 + ti * 19,
                    isPitch ? GRASS : STONE_BRICKS, isPitch ? MOSS : SMOOTH_QUARTZ,
                    DEEPSLATE_BRICKS, OBSIDIAN, POLISHED_BLACKSTONE, OBSIDIAN, GOLD);
            c.fillCyl(bx, Y0, Y0, bz, 6.8, POLISHED_BLACKSTONE);
            c.fillRing(bx, Y0, bz, 5.8, 6.8, wools[ti]);

            // Mini IShowSpeed Figure (standing or mid-backflip!)
            int figX = (int) Math.round(bx - inX * 6.0 - rtX * 4.2);
            int figZ = (int) Math.round(bz - inZ * 6.0 - rtZ * 4.2);
            buildMiniSpeedFigure(c, figX, Y0, figZ, ang + Math.PI, wools[ti], isPitch);

            // Signature Base Prop
            int px = (int) Math.round(bx - inX * 6.0 + rtX * 4.2);
            int pz = (int) Math.round(bz - inZ * 6.0 + rtZ * 4.2);
            switch (props[ti]) {
                case "youtube" -> {
                    for (int k = -3; k <= 3; k++) {
                        for (int h = 1; h <= 5; h++) {
                            boolean isTri = (h == 3 && k >= -1 && k <= 1) || ((h == 2 || h == 4) && k == -1);
                            c.setB((int) Math.round(px + rtX * k), Y0 + h, (int) Math.round(pz + rtZ * k), isTri ? SMOOTH_QUARTZ : RED_WOOL);
                        }
                    }
                }
                case "car" -> {
                    c.fillBox(px - 2, Y0 + 1, pz - 3, px + 2, Y0 + 2, pz + 3, RED_WOOL);
                    c.fillBox(px - 1, Y0 + 3, pz - 1, px + 1, Y0 + 3, pz + 1, CYAN_GLASS);
                    c.setB(px - 2, Y0 + 1, pz - 2, OBSIDIAN); c.setB(px + 2, Y0 + 1, pz - 2, OBSIDIAN);
                    c.setB(px - 2, Y0 + 1, pz + 2, OBSIDIAN); c.setB(px + 2, Y0 + 1, pz + 2, OBSIDIAN);
                    c.setB(px - 1, Y0 + 2, pz - 3, GLOWSTONE); c.setB(px + 1, Y0 + 2, pz - 3, GLOWSTONE);
                }
                case "cr7" -> {
                    for (int h = 1; h <= 6; h++) {
                        c.setB(px, Y0 + h, pz - 2, RED_WOOL);
                        c.setB(px, Y0 + h, pz + 2, GREEN_WOOL);
                    }
                    for (int z = -2; z <= 2; z++) c.setB(px, Y0 + 6, pz + z, GOLD);
                    c.setB(px, Y0 + 1, pz, GOLD);
                    c.setB(px, Y0 + 2, pz, GLOWSTONE);
                }
                default -> {
                    for (int h = 1; h <= 4; h++) {
                        c.setB(px - 2, Y0 + h, pz, SMOOTH_QUARTZ);
                        c.setB(px + 2, Y0 + h, pz, SMOOTH_QUARTZ);
                    }
                    for (int x = -2; x <= 2; x++) c.setB(px + x, Y0 + 4, pz, SMOOTH_QUARTZ);
                }
            }

            int fx = (int) Math.round(bx - inX * 5.5), fz = (int) Math.round(bz - inZ * 5.5);
            c.fillBox(fx - 1, Y0, fz - 1, fx + 1, Y0, fz + 1, GOLD);
            int spX = (int) Math.round(bx - inX * 4.0), spZ = (int) Math.round(bz - inZ * 4.0);
            int bedX = (int) Math.round(bx + inX * 4.0), bedZ = (int) Math.round(bz + inZ * 4.0);
            int shopX = (int) Math.round(bx - inX * 2.5 - rtX * 5.0), shopZ = (int) Math.round(bz - inZ * 2.5 - rtZ * 5.0);
            int upgX = (int) Math.round(bx - inX * 2.5 + rtX * 5.0), upgZ = (int) Math.round(bz - inZ * 2.5 + rtZ * 5.0);
            registerTeamBase(c, bases, teams[ti], bx, Y0, bz, spX, spZ, fx, fz, bedX, bedZ, shopX, shopZ, upgX, upgZ);
        }
    }

    // =========================================================================
    // BED WARS TEAM BASE REGISTRATION (GUARANTEED FLOOR, HEADROOM & CARDINAL BED)
    // =========================================================================

    private static void registerTeamBase(
            VoxelCanvas c,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            BedWarsTeamColor team,
            int islandX, int baseY, int islandZ,
            int spawnX, int spawnZ,
            int forgeX, int forgeZ,
            int bedFootX, int bedFootZ,
            int shopX, int shopZ,
            int upgX, int upgZ
    ) {
        Direction bedFacing = facingTowardOrigin(bedFootX, bedFootZ);
        int bedHeadX = bedFootX + bedFacing.getStepX();
        int bedHeadZ = bedFootZ + bedFacing.getStepZ();

        int floorFallback = c.getB(bedFootX, baseY, bedFootZ);
        if (floorFallback == AIR) {
            floorFallback = STONE_BRICKS;
        }

        // Guarantee solid floor & clean 3-block headroom for Spawn, Forge, Bed & both Shop Villagers!
        for (int[] pt : new int[][]{{spawnX, spawnZ}, {forgeX, forgeZ}, {bedFootX, bedFootZ}, {bedHeadX, bedHeadZ}, {shopX, shopZ}, {upgX, upgZ}}) {
            if (c.getB(pt[0], baseY, pt[1]) == AIR) {
                c.setB(pt[0], baseY, pt[1], floorFallback);
            }
            c.clearHeadroom(pt[0], baseY, pt[1], 3);
        }

        // Guarantee solid walkable floor & unobstructed 3-block headroom across the entire 1-block
        // bed-defense ring around BOTH bedFoot and bedHead (behind, left, right & front)!
        for (int[] bedCell : new int[][]{{bedFootX, bedFootZ}, {bedHeadX, bedHeadZ}}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int bx2 = bedCell[0] + dx;
                    int bz2 = bedCell[1] + dz;
                    if (c.getB(bx2, baseY, bz2) == AIR) {
                        c.setB(bx2, baseY, bz2, floorFallback);
                    }
                    c.clearHeadroom(bx2, baseY, bz2, 3);
                }
            }
        }

        // Place a real Team Chest (beside Item Shop) & Ender Chest (beside Upgrade Shop) facing inward!
        double fLen = Math.max(0.001, Math.hypot(bedFootX - spawnX, bedFootZ - spawnZ));
        double fwdX = (bedFootX - spawnX) / fLen;
        double fwdZ = (bedFootZ - spawnZ) / fLen;
        int chestX = (int) Math.round(shopX + fwdX * 2.0);
        int chestZ = (int) Math.round(shopZ + fwdZ * 2.0);
        int echestX = (int) Math.round(upgX + fwdX * 2.0);
        int echestZ = (int) Math.round(upgZ + fwdZ * 2.0);
        for (int[] cPt : new int[][]{{chestX, chestZ}, {echestX, echestZ}}) {
            if (c.getB(cPt[0], baseY, cPt[1]) == AIR) {
                c.setB(cPt[0], baseY, cPt[1], floorFallback);
            }
            c.clearHeadroom(cPt[0], baseY, cPt[1], 3);
        }
        c.addChest(c.toWorld(chestX, baseY + 1, chestZ), false, facingTowardPoint(chestX, chestZ, islandX, islandZ));
        c.addChest(c.toWorld(echestX, baseY + 1, echestZ), true, facingTowardPoint(echestX, echestZ, islandX, islandZ));

        BlockPos islandCenter = c.toWorld(islandX, baseY, islandZ);
        BlockPos bedFoot = c.toWorld(bedFootX, baseY + 1, bedFootZ);
        BlockPos bedHead = c.toWorld(bedHeadX, baseY + 1, bedHeadZ);
        BlockPos spawnBlk = c.toWorld(spawnX, baseY + 1, spawnZ);
        BlockPos forgeBlk = c.toWorld(forgeX, baseY + 1, forgeZ);
        BlockPos itemShopBlk = c.toWorld(shopX, baseY + 1, shopZ);
        BlockPos upgradeShopBlk = c.toWorld(upgX, baseY + 1, upgZ);

        Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY() + 0.05, spawnBlk.getZ() + 0.5);
        Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.35, forgeBlk.getZ() + 0.5);
        Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
        Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

        float spawnYaw = yawToward(spawnPos.x, spawnPos.z, c.originX + 0.5, c.originZ + 0.5);
        float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
        float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

        bases.put(team, new BedWarsArena.TeamBase(
                team, islandCenter, spawnPos, spawnYaw, forgePos,
                bedFoot, bedHead, bedFacing, itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
        ));
    }

    private static Direction facingTowardPoint(int fromX, int fromZ, int toX, int toZ) {
        int dx = toX - fromX;
        int dz = toZ - fromZ;
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static Direction facingTowardOrigin(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.WEST : Direction.EAST;
        }
        return z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    private static float yawToward(double fromX, double fromZ, double toX, double toZ) {
        return (float) Math.toDegrees(Math.atan2(-(toX - fromX), toZ - fromZ));
    }

    // =========================================================================
    // DETERMINISTIC HASH / NOISE PRIMITIVES (EXACT MATCH WITH HTML)
    // =========================================================================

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

    private static double vnoise2(double x, double z, int s) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        double ux = fx * fx * (3.0 - 2.0 * fx), uz = fz * fz * (3.0 - 2.0 * fz);
        double a = hash2(ix, iz, s), b = hash2(ix + 1, iz, s);
        double c = hash2(ix, iz + 1, s), d = hash2(ix + 1, iz + 1, s);
        return a + (b - a) * ux + (c - a) * uz + (a - b - c + d) * ux * uz;
    }

    private static double fbm2(double x, double z, int s, int oct) {
        double v = 0.0, amp = 0.5, f = 1.0, n = 0.0;
        for (int i = 0; i < oct; i++) {
            v += vnoise2(x * f, z * f, s + i * 19) * amp;
            n += amp;
            amp *= 0.5;
            f *= 2.02;
        }
        return v / n;
    }

    // =========================================================================
    // LIGHTWEIGHT IN-MEMORY VOXEL CANVAS + MC 26.3 BLOCK STATE FLUSHER
    // =========================================================================

    @FunctionalInterface
    private interface TubeBlockFn {
        int pick(double x, double y, double z, double t);
    }

    @FunctionalInterface
    private interface PlanetBlockFn {
        int pick(int dx, int dy, int dz, double d, boolean isTop, int wx, int wy, int wz);
    }

    private record ChestPlacement(BlockPos pos, boolean enderChest, Direction facing) {}

    private static final class VoxelCanvas {
        final int originX, originY, originZ;
        final Map<Long, Integer> voxels = new HashMap<>(65536);
        final List<ArenaLaunchPad> launchPads = new ArrayList<>();
        final List<ChestPlacement> baseChests = new ArrayList<>();

        VoxelCanvas(int originX, int originY, int originZ) {
            this.originX = originX;
            this.originY = originY;
            this.originZ = originZ;
        }

        void addChest(BlockPos pos, boolean enderChest, Direction facing) {
            baseChests.add(new ChestPlacement(pos, enderChest, facing));
        }

        private static long pack(int x, int y, int z) {
            return (((long) (x + 2048) & 0xFFFFFL) << 40)
                    | (((long) (y + 2048) & 0xFFFFFL) << 20)
                    | ((long) (z + 2048) & 0xFFFFFL);
        }

        BlockPos toWorld(int lx, int ly, int lz) {
            return new BlockPos(originX + lx, originY + ly, originZ + lz);
        }

        void setB(int x, int y, int z, int blk) {
            setB(x, y, z, blk, SH_FULL);
        }

        void setB(int x, int y, int z, int blk, int shp) {
            if (y < 1 || y > 140) return;
            long k = pack(x, y, z);
            if (blk == AIR) {
                voxels.remove(k);
            } else {
                voxels.put(k, (shp << 8) | blk);
            }
        }

        int getB(int x, int y, int z) {
            Integer raw = voxels.get(pack(x, y, z));
            return raw == null ? AIR : (raw & 0xFF);
        }

        void clearHeadroom(int x, int floorY, int z, int height) {
            for (int dy = 1; dy <= height; dy++) {
                setB(x, floorY + dy, z, AIR);
            }
        }

        void clearBox(int x0, int y0, int z0, int x1, int y1, int z1) {
            fillBox(x0, y0, z0, x1, y1, z1, AIR);
        }

        void fillBox(int x0, int y0, int z0, int x1, int y1, int z1, int blk) {
            int a = Math.min(x0, x1), b = Math.max(x0, x1);
            int c = Math.min(y0, y1), d = Math.max(y0, y1);
            int e = Math.min(z0, z1), f = Math.max(z0, z1);
            for (int y = c; y <= d; y++) {
                for (int z = e; z <= f; z++) {
                    for (int x = a; x <= b; x++) {
                        setB(x, y, z, blk);
                    }
                }
            }
        }

        void fillCyl(int cx, int y0, int y1, int cz, double r, int blk) {
            int ir = (int) Math.ceil(r);
            double r2 = r * r + 0.25;
            for (int y = y0; y <= y1; y++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    for (int dx = -ir; dx <= ir; dx++) {
                        if (dx * dx + dz * dz <= r2) setB(cx + dx, y, cz + dz, blk);
                    }
                }
            }
        }

        void fillRing(int cx, int y, int cz, double rIn, double rOut, int blk) {
            int ir = (int) Math.ceil(rOut);
            for (int dz = -ir; dz <= ir; dz++) {
                for (int dx = -ir; dx <= ir; dx++) {
                    double d = Math.hypot(dx, dz);
                    if (d >= rIn && d <= rOut) setB(cx + dx, y, cz + dz, blk);
                }
            }
        }

        void drawTube(double x0, double y0, double z0, double cx, double cy, double cz,
                      double x1, double y1, double z1, double r0, double r1, TubeBlockFn blkFn, int steps) {
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps, u = 1.0 - t;
                double px = u * u * x0 + 2 * u * t * cx + t * t * x1;
                double py = u * u * y0 + 2 * u * t * cy + t * t * y1;
                double pz = u * u * z0 + 2 * u * t * cz + t * t * z1;
                double rad = r0 + (r1 - r0) * t;
                int ir = (int) Math.ceil(rad);
                double rr = rad * rad + 0.24;
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dy = -ir; dy <= ir; dy++) {
                        for (int dz = -ir; dz <= ir; dz++) {
                            if (dx * dx + dy * dy + dz * dz <= rr) {
                                int bx = (int) Math.round(px + dx);
                                int by = (int) Math.round(py + dy);
                                int bz = (int) Math.round(pz + dz);
                                setB(bx, by, bz, blkFn.pick(bx, by, bz, t));
                            }
                        }
                    }
                }
            }
        }

        int buildAsteroid(int cx, int cy, int cz, double rx, double ry, double rz, int seed,
                          int base, int alt, int top, int topAlt, int vein) {
            int ix = (int) Math.ceil(rx + 2), iy = (int) Math.ceil(ry + 2), iz = (int) Math.ceil(rz + 2);
            int maxDy = (int) Math.floor(ry * 0.45);
            int centerTop = cy + maxDy;
            boolean foundCenter = false;
            for (int dx = -ix; dx <= ix; dx++) {
                for (int dy = -iy; dy <= iy; dy++) {
                    for (int dz = -iz; dz <= iz; dz++) {
                        double nd = Math.hypot(Math.hypot(dx / rx, dy / ry), dz / rz);
                        double n = (vnoise2((cx + dx) * 0.22 + seed, (cz + dz) * 0.22 - seed, seed + dy) - 0.5) * 0.44;
                        if (nd + n <= 1.0) {
                            if (dy > ry * 0.45) continue;
                            int wy = cy + dy;
                            boolean isTop = (dy == maxDy);
                            int blk;
                            if (isTop && top != AIR) {
                                blk = hash2(cx + dx, cz + dz, seed + 5) < 0.35 && topAlt != AIR ? topAlt : top;
                            } else if (vein != AIR && nd > 0.72 && hash3(cx + dx, wy, cz + dz, seed + 19) < 0.08) {
                                blk = vein;
                            } else {
                                blk = hash3(cx + dx, wy, cz + dz, seed + 7) < 0.38 ? alt : base;
                            }
                            setB(cx + dx, wy, cz + dz, blk);
                            if (dx == 0 && dz == 0 && (!foundCenter || wy > centerTop)) {
                                centerTop = wy;
                                foundCenter = true;
                            }
                        }
                    }
                }
            }
            return centerTop;
        }

        void buildIsland(int cx, int topY, int cz, double rad, int depth, int seed,
                         int top, int topAlt, int sub, int rock, int rockAlt, int deep, int deepAlt) {
            int ir = (int) Math.ceil(rad + 3);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz), ang = Math.atan2(dz, dx);
                    double effR = rad + (vnoise2((cx + dx) * 0.16 + seed, (cz + dz) * 0.16 - seed, seed) - 0.5) * 3.0
                            + Math.sin(ang * 5.0 + seed) * 0.8;
                    if (d > effR) continue;
                    double norm = d / effR;
                    double spire = Math.pow(vnoise2((cx + dx) * 0.24, (cz + dz) * 0.24, seed + 41), 1.35);
                    int colH = Math.max(2, (int) Math.round(depth * Math.pow(1.0 - norm * norm, 0.72) * (0.65 + spire * 0.7)));
                    for (int dy = 0; dy < colH; dy++) {
                        int y = topY - dy;
                        int blk;
                        if (dy == 0) blk = (hash2(cx + dx, cz + dz, seed + 3) < 0.28 && topAlt != AIR) ? topAlt : top;
                        else if (dy <= 1) blk = sub != AIR ? sub : rock;
                        else if (dy > colH * 0.62) blk = (hash3(cx + dx, y, cz + dz, seed + 19) < 0.3 && deepAlt != AIR) ? deepAlt : deep;
                        else blk = (hash3(cx + dx, y, cz + dz, seed + 11) < 0.3 && rockAlt != AIR) ? rockAlt : rock;
                        setB(cx + dx, y, cz + dz, blk);
                    }
                }
            }
        }

        void buildCloudPuff(int cx, int cy, int cz, double rx, double ry, double rz, int seed) {
            int ix = (int) Math.ceil(rx + 1), iy = (int) Math.ceil(ry + 1), iz = (int) Math.ceil(rz + 1);
            for (int dx = -ix; dx <= ix; dx++) {
                for (int dy = -iy; dy <= iy; dy++) {
                    for (int dz = -iz; dz <= iz; dz++) {
                        if (Math.hypot(Math.hypot(dx / rx, dy / ry), dz / rz) + (hash3(cx + dx, cy + dy, cz + dz, seed) - 0.5) * 0.28 <= 1.0) {
                            setB(cx + dx, cy + dy, cz + dz, dy >= 0 ? CLOUD_BLOCK : CALCITE);
                        }
                    }
                }
            }
        }

        void buildPlanetSphere(int cx, int topY, int cz, double r, double flatFrac, PlanetBlockFn blkFn) {
            int cy = topY - (int) Math.round(r * flatFrac);
            int ir = (int) Math.ceil(r + 1);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dy = -ir; dy <= ir; dy++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        int wy = cy + dy;
                        if (wy > topY) continue;
                        double d = Math.hypot(Math.hypot(dx, dy), dz);
                        if (d > r + 0.25) continue;
                        if (wy < topY - 1 && d < r - 2.2) continue;
                        setB(cx + dx, wy, cz + dz, blkFn.pick(dx, dy, dz, d, wy == topY, cx + dx, wy, cz + dz));
                    }
                }
            }
        }

        void buildLaunchPad(int ix, int iy, int iz, int rimBlk, int accentBlk,
                            int tx, int ty, int tz, int peakY, String targetLabel, ChatFormatting color) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int fy = iy - 3; fy < iy; fy++) setB(ix + dx, fy, iz + dz, DEEPSLATE_BRICKS);
                    int ch = Math.max(Math.abs(dx), Math.abs(dz));
                    if (ch <= 1) {
                        setB(ix + dx, iy - 1, iz + dz, (dx == 0 && dz == 0) ? BEACON_CORE : LAUNCH_CORE);
                        setB(ix + dx, iy, iz + dz, SLIME);
                    } else {
                        setB(ix + dx, iy, iz + dz, (Math.abs(dx) == 2 && Math.abs(dz) == 2) ? accentBlk : rimBlk);
                    }
                    clearBox(ix + dx, iy + 1, iz + dz, ix + dx, iy + 5, iz + dz);
                }
            }
            for (int sx : new int[]{-2, 2}) {
                for (int sz : new int[]{-2, 2}) {
                    setB(ix + sx, iy + 1, iz + sz, SEA_LANTERN);
                }
            }
            BlockPos worldPad = toWorld(ix, iy, iz);
            Vec3 worldDest = new Vec3(originX + tx + 0.5, originY + ty + 0.2, originZ + tz + 0.5);
            launchPads.add(ArenaLaunchPad.of(worldPad, worldDest, originY + peakY, targetLabel, color));
        }

        void flush(ServerLevel level) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            List<BlockPos> connectable = new ArrayList<>();
            for (Map.Entry<Long, Integer> e : voxels.entrySet()) {
                long k = e.getKey();
                int lx = (int) ((k >>> 40) & 0xFFFFFL) - 2048;
                int ly = (int) ((k >>> 20) & 0xFFFFFL) - 2048;
                int lz = (int) (k & 0xFFFFFL) - 2048;
                int raw = e.getValue();
                int blk = raw & 0xFF;
                int shp = raw >>> 8;
                BlockState state = toBlockState(blk, shp);
                if (state == null || state.isAir()) continue;
                m.set(originX + lx, originY + ly, originZ + lz);
                level.setBlock(m, state, FAST_FLAGS);
                Block b = state.getBlock();
                if (b instanceof CrossCollisionBlock || b instanceof WallBlock) {
                    connectable.add(m.immutable());
                }
            }
            if (!connectable.isEmpty()) {
                var rng = level.getRandom();
                Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
                for (BlockPos pos : connectable) {
                    BlockState orig = level.getBlockState(pos);
                    BlockState updated = orig;
                    for (Direction dir : dirs) {
                        BlockPos np = pos.relative(dir);
                        updated = updated.updateShape(level, level, pos, dir, np, level.getBlockState(np), rng);
                    }
                    if (!updated.equals(orig)) {
                        level.setBlock(pos, updated, FAST_FLAGS);
                    }
                }
            }
            for (ChestPlacement cp : baseChests) {
                BlockState state = cp.enderChest()
                        ? Blocks.ENDER_CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.EnderChestBlock.FACING, cp.facing())
                        : Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, cp.facing());
                level.setBlock(cp.pos().above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(cp.pos(), state, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static BlockState toBlockState(int blk, int shp) {
        if (shp >= SH_STAIR_N && shp <= SH_STAIR_W) {
            Block stair = switch (blk) {
                case SMOOTH_QUARTZ, QUARTZ_BRICKS -> Blocks.SMOOTH_QUARTZ_STAIRS;
                case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS;
                default -> Blocks.STONE_BRICK_STAIRS;
            };
            Direction dir = switch (shp) {
                case SH_STAIR_N -> Direction.NORTH;
                case SH_STAIR_S -> Direction.SOUTH;
                case SH_STAIR_E -> Direction.EAST;
                default -> Direction.WEST;
            };
            return stair.defaultBlockState()
                    .setValue(StairBlock.FACING, dir)
                    .setValue(StairBlock.HALF, Half.BOTTOM);
        }
        return toBlock(blk).defaultBlockState();
    }

    private static Block toBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE -> Blocks.DEEPSLATE;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICKS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILES;
            case BLACKSTONE -> Blocks.BLACKSTONE;
            case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            case GILDED_BLACKSTONE -> Blocks.GILDED_BLACKSTONE;
            case BASALT -> Blocks.BASALT;
            case OBSIDIAN -> Blocks.OBSIDIAN;
            case STONE -> Blocks.STONE;
            case COBBLE -> Blocks.COBBLESTONE;
            case ANDESITE -> Blocks.ANDESITE;
            case STONE_BRICKS -> Blocks.STONE_BRICKS;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICKS;
            case CALCITE -> Blocks.CALCITE;
            case SMOOTH_QUARTZ -> Blocks.SMOOTH_QUARTZ;
            case QUARTZ_BRICKS -> Blocks.QUARTZ_BRICKS;
            case QUARTZ_PILLAR -> Blocks.QUARTZ_PILLAR;
            case SANDSTONE -> Blocks.SANDSTONE;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICKS;
            case DIRT -> Blocks.DIRT;
            case GRASS -> Blocks.GRASS_BLOCK;
            case MOSS -> Blocks.MOSS_BLOCK;
            case SNOW -> Blocks.SNOW_BLOCK;
            case CLOUD_BLOCK -> Blocks.WOOL.white();
            case OCEAN_DEEP -> Blocks.CONCRETE.blue();
            case OCEAN_SHALLOW -> Blocks.CONCRETE.lightBlue();
            case BONE_BLOCK -> Blocks.BONE_BLOCK;
            case CRIMSON_GLOW -> Blocks.REDSTONE_BLOCK;
            case GOLD_PILLAR, GOLD -> Blocks.GOLD_BLOCK;
            case DARK_OAK_WOOD -> Blocks.DARK_OAK_WOOD;
            case OAK_PLANKS -> Blocks.OAK_PLANKS;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_PLANKS;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICKS;
            case NETHERRACK -> Blocks.NETHERRACK;
            case WHITE_WOOL -> Blocks.WOOL.white();
            case RED_WOOL -> Blocks.WOOL.red();
            case BLUE_WOOL -> Blocks.WOOL.blue();
            case GREEN_WOOL -> Blocks.WOOL.green();
            case YELLOW_WOOL -> Blocks.WOOL.yellow();
            case PURPLE_WOOL -> Blocks.WOOL.purple();
            case IRON -> Blocks.IRON_BLOCK;
            case DIAMOND -> Blocks.DIAMOND_BLOCK;
            case EMERALD -> Blocks.EMERALD_BLOCK;
            case AMETHYST -> Blocks.AMETHYST_BLOCK;
            case LAVA, MAGMA -> Blocks.MAGMA_BLOCK;
            case TNT -> Blocks.TNT;
            case COBWEB -> Blocks.COBWEB;
            case BLUE_ICE -> Blocks.BLUE_ICE;
            case PACKED_ICE -> Blocks.PACKED_ICE;
            case DISPENSER -> Blocks.DISPENSER;
            case SLIME -> Blocks.SLIME_BLOCK;
            case LAUNCH_CORE -> Blocks.EMERALD_BLOCK;
            case SEA_LANTERN, BEACON_CORE -> Blocks.SEA_LANTERN;
            case GLOWSTONE -> Blocks.GLOWSTONE;
            case SHROOMLIGHT -> Blocks.SHROOMLIGHT;
            case SOUL_LANTERN -> Blocks.SOUL_LANTERN;
            case CHEST_DECOR -> Blocks.CHEST;
            case ENCHANT_TABLE -> Blocks.ENCHANTING_TABLE;
            case ANVIL -> Blocks.ANVIL;
            case IRON_BARS -> Blocks.IRON_BARS;
            case CHAIN -> Blocks.IRON_CHAIN;
            case CYAN_GLASS -> Blocks.STAINED_GLASS.cyan();
            case ORANGE_GLASS -> Blocks.STAINED_GLASS.orange();
            case GOLD_GLASS -> Blocks.STAINED_GLASS.yellow();
            case RED_TERRACOTTA -> Blocks.DYED_TERRACOTTA.red();
            case ORANGE_TERRACOTTA -> Blocks.DYED_TERRACOTTA.orange();
            case CREAM_TERRACOTTA -> Blocks.SMOOTH_SANDSTONE;
            case ICE_CYAN -> Blocks.CONCRETE.lightBlue();
            case DEEP_COBALT -> Blocks.CONCRETE.blue();
            case SUN_PLASMA -> Blocks.OCHRE_FROGLIGHT;
            case VERITY_SKIN -> Blocks.DYED_TERRACOTTA.yellow();
            case VERITY_SHADOW -> Blocks.DYED_TERRACOTTA.brown();
            case SMILEY_YELLOW -> Blocks.CONCRETE.yellow();
            case SPEED_SKIN -> Blocks.CONCRETE.brown();
            case SPEED_SKIN_DARK -> Blocks.DYED_TERRACOTTA.brown();
            case AFRO_BLACK -> Blocks.WOOL.black();
            default -> Blocks.STONE_BRICKS;
        };
    }
}
