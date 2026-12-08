package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.GalleryVoxelKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static io.github.landrcy.finlandia.core.GalleryVoxelKit.*;

/**
 * Procedural pro-builder generators for the 3 custom 1v1 / 2-Team Bed Wars maps faithfully
 * ported from {@code finlandia_map_gallery.html}:
 * <ul>
 *   <li><b>Lighthouse</b> — Coastal Harbor Duel, 26-block striped Lighthouse Mid &amp; Prismarine Reefs</li>
 *   <li><b>Temple</b> — 4-Tier Overgrown Sandstone Ziggurat Mid, Sun Brazier &amp; Jungle Temple Bases</li>
 *   <li><b>Sakura</b> — Fast-Rush Zen Garden Mid, Sunken Koi Stream, Torii Gates &amp; Pagoda Teahouses</li>
 * </ul>
 * All 3 maintain exact 180° rotational symmetry (Red South {@code +Z} vs Blue North {@code -Z}).
 */
final class BedWarsProceduralMaps {

    private BedWarsProceduralMaps() {}

    static void build(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        switch (size) {
            case LIGHTHOUSE -> buildLighthouse(level, center);
            case TEMPLE -> buildTemple(level, center);
            case SAKURA -> buildSakura(level, center);
            default -> throw new IllegalArgumentException("Not a procedural Bed Wars map: " + size);
        }
    }

    // -------------------------------------------------------------------------
    // 1v1 BED WARS #1: LIGHTHOUSE — Coastal Harbor & Towering Striped Beacon!
    // -------------------------------------------------------------------------
    private static void buildLighthouse(ServerLevel level, BlockPos center) {
        int ox = center.getX();
        int oy = center.getY();
        int oz = center.getZ();
        int baseD = 42;
        int diaD = 30;

        // Grand Mid Island
        sculptIsland(level, ox, oy, oz, 14.0, 16, 401,
                (wx, wy, wz, d, ef, hill) -> {
                    int rx = wx - ox;
                    int rz = wz - oz;
                    if (d < 5.5) return Blocks.COBBLESTONE;
                    if (Math.abs(rz) <= 2.8) return hash2(rx, rz, 15) < 0.35 ? Blocks.COBBLESTONE : Blocks.SANDSTONE;
                    if (hill >= 2) return hash2(rx, rz, 19) < 0.4 ? Blocks.COBBLESTONE : Blocks.MOSS_BLOCK;
                    return d < 9.0 && hill == 0 ? Blocks.SANDSTONE : (hash2(rx, rz, 9) < 0.35 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
                },
                GalleryVoxelKit::stdCliff,
                IslandOpts.builder()
                        .coastAmp(2.2)
                        .vines(true)
                        .elevFn((dx, dz, d, ef) -> (d >= 6.8 && d <= 9.8 && Math.abs(dx) > 4.2 && Math.abs(dz) > 4.2) ? 1.0 : 0.0)
                        .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                            if (hill >= 1 && hash2(Math.abs(dx), Math.abs(dz), 413) < 0.32) {
                                setBlock(lvl, wx, ty + 1, wz,
                                        hash2(Math.abs(dx), Math.abs(dz), 419) < 0.4 ? Blocks.BLUE_ORCHID : Blocks.SHORT_GRASS);
                            }
                        })
                        .build()
        );

        // Striped Lighthouse Tower (Y+1..Y+18)
        for (int h = 1; h <= 18; h++) {
            double r = h < 6 ? 3.8 : (h < 13 ? 3.1 : 2.6);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r + 0.25 || d < r - 1.1) continue;
                    Block stripe = (((h - 1) / 3) % 2 == 0) ? Blocks.WOOL.red() : Blocks.WOOL.white();
                    setBlock(level, ox + dx, oy + h, oz + dz, h <= 2 ? Blocks.STONE_BRICKS : stripe);
                }
            }
        }
        // Blazing Beacon Lantern Room & Oxidized Copper Dome
        Block copper = Blocks.CUT_COPPER.waxed().oxidized();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 3.4) setBlock(level, ox + dx, oy + 19, oz + dz, Blocks.DEEPSLATE_BRICKS);
                if (d <= 2.2) {
                    for (int h = 20; h <= 22; h++) {
                        setBlock(level, ox + dx, oy + h, oz + dz, d < 1.2 ? Blocks.GLOWSTONE : Blocks.STAINED_GLASS.lightBlue());
                    }
                }
                if (d <= 3.1) setBlock(level, ox + dx, oy + 23, oz + dz, copper);
                if (d <= 1.6) setBlock(level, ox + dx, oy + 24, oz + dz, copper);
            }
        }
        setBlock(level, ox, oy + 25, oz, Blocks.GOLD_BLOCK);
        setBlock(level, ox, oy + 26, oz, Blocks.SEA_LANTERN);

        // 2 Mid Emerald Generators (East & West of Lighthouse)
        placeGenPedestal(level, ox - 9, oy, oz, true);
        placeGenPedestal(level, ox + 9, oy, oz, true);

        // 2 Flanking Prismarine Diamond Reef Islands
        for (int side : new int[]{-1, 1}) {
            int dxOff = side * diaD;
            sculptIsland(level, ox + dxOff, oy, oz, 6.2, 10, 420,
                    (wx, wy, wz, d, ef, hill) -> hill >= 2 ? Blocks.DARK_PRISMARINE : (d < 3.0 ? Blocks.PRISMARINE_BRICKS : Blocks.SANDSTONE),
                    (wx, wy, wz, dTop, under) -> dTop < 3 ? Blocks.DARK_PRISMARINE : Blocks.STONE,
                    IslandOpts.builder()
                            .coastAmp(1.5)
                            .elevFn((lx, lz, d, ef) -> {
                                double out = lx * side;
                                if (out <= 1.8) return 0.0;
                                return out > 3.8 ? 2.0 : 1.0;
                            })
                            .build()
            );
            placeGenPedestal(level, ox + dxOff, oy, oz, false);
            int px = ox + dxOff + side * 3;
            int py = surfaceY(level, px, oz, oy);
            setBlock(level, px, py + 1, oz, Blocks.PRISMARINE_WALL);
            setBlock(level, px, py + 2, oz, Blocks.SEA_LANTERN);
        }

        // Red (South, +baseD) vs Blue (North, -baseD) Harbor Dock Bases (Exact 180° Symmetry)
        int[] signs = {1, -1};
        for (int sign : signs) {
            boolean isRed = sign > 0;
            int bz = oz + sign * baseD;
            Block teamWool = isRed ? Blocks.WOOL.red() : Blocks.WOOL.blue();
            Block teamTrim = isRed ? Blocks.RED_NETHER_BRICKS : Blocks.PRISMARINE_BRICKS;
            Block roofStair = isRed ? Blocks.RED_NETHER_BRICK_STAIRS : Blocks.PRISMARINE_BRICK_STAIRS;
            Block trimStair = Blocks.DARK_OAK_STAIRS;

            sculptIsland(level, ox, oy, bz, 10.5, 13, 450,
                    (wx, wy, wz, d, ef, hill) -> {
                        int rx = Math.abs(wx - ox);
                        int rz = Math.abs(wz - bz);
                        if (hill >= 2) return hash2(rx, rz, 455) < 0.45 ? Blocks.COBBLESTONE : Blocks.GRASS_BLOCK;
                        if (hill == 1) return hash2(rx, rz, 457) < 0.35 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                        return (rx <= 5 && rz <= 6) ? Blocks.OAK_PLANKS : Blocks.COBBLESTONE;
                    },
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(1.8)
                            .elevFn((dx, dz, d, ef) -> {
                                double rear = dz * sign;
                                if (rear < -1.5) return 0.0;
                                if (Math.abs(dx) <= 5.4 && rear <= 7.4) return 0.0;
                                if (Math.abs(dx) > 7.5 || rear > 8.6) return 2.0;
                                return 1.0;
                            })
                            .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                                if (hill >= 1 && hash2(Math.abs(dx), Math.abs(dz), 463) < 0.3) {
                                    setBlock(lvl, wx, ty + 1, wz,
                                            hash2(Math.abs(dx), Math.abs(dz), 467) < 0.3 ? Blocks.POPPY : Blocks.SHORT_GRASS);
                                }
                            })
                            .build()
            );

            // Coastal Harbor Cottage behind Forge
            int cz = bz + sign * 5;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 2;
                    if (!wall) continue;
                    boolean door = (dz == -sign * 2) && Math.abs(dx) <= 1;
                    for (int h = 1; h <= 4; h++) {
                        if (door && h <= 3) continue;
                        Block blk = (Math.abs(dx) == 4 && Math.abs(dz) == 2) ? Blocks.SPRUCE_LOG
                                : (h == 2 && Math.abs(dx) == 2 ? Blocks.OCHRE_FROGLIGHT : Blocks.CALCITE);
                        setBlock(level, ox + dx, oy + h, cz + dz, blk);
                    }
                }
            }
            for (int st = 0; st <= 3; st++) {
                for (int dx = -5; dx <= 5; dx++) {
                    boolean outerTrim = Math.abs(dx) == 5;
                    if (st == 3) {
                        setBlock(level, ox + dx, oy + 5 + st, cz, outerTrim ? Blocks.DARK_OAK_PLANKS : teamTrim);
                    } else {
                        Block sBlk = outerTrim ? trimStair : roofStair;
                        setState(level, ox + dx, oy + 5 + st, cz - (3 - st), stair(sBlk, Direction.SOUTH));
                        setState(level, ox + dx, oy + 5 + st, cz + (3 - st), stair(sBlk, Direction.NORTH));
                    }
                }
            }

            // Recessed Team Forge + Chest + Ender Chest + Barrels + Lanterns
            Direction towardMid = isRed ? Direction.NORTH : Direction.SOUTH;
            placeBwForge(level, ox, oy, bz + sign * 4, teamTrim, towardMid);
            setBlock(level, ox - 4, oy + 1, bz - sign * 3, Blocks.BARREL);
            setBlock(level, ox + 4, oy + 1, bz - sign * 3, Blocks.BARREL);
            setBlock(level, ox - 5, oy + 1, bz - sign * 6, Blocks.SPRUCE_LOG);
            setBlock(level, ox - 5, oy + 2, bz - sign * 6, Blocks.LANTERN);
            setBlock(level, ox + 5, oy + 1, bz - sign * 6, Blocks.SPRUCE_LOG);
            setBlock(level, ox + 5, oy + 2, bz - sign * 6, Blocks.LANTERN);
            setBlock(level, ox, oy + 9, cz, teamWool);
        }
    }

    // -------------------------------------------------------------------------
    // 1v1 BED WARS #2: TEMPLE — Overgrown Sandstone & Mossy Ziggurat Duel!
    // -------------------------------------------------------------------------
    private static void buildTemple(ServerLevel level, BlockPos center) {
        int ox = center.getX();
        int oy = center.getY();
        int oz = center.getZ();
        int baseD = 46;
        int diaD = 34;

        // Grand Mid Island
        sculptIsland(level, ox, oy, oz, 15.5, 18, 501,
                (wx, wy, wz, d, ef, hill) -> {
                    int rx = Math.abs(wx - ox);
                    int rz = Math.abs(wz - oz);
                    if (d < 10.2) return Blocks.SANDSTONE;
                    if (hill >= 2) return hash2(rx, rz, 53) < 0.5 ? Blocks.MOSSY_STONE_BRICKS : Blocks.CHISELED_SANDSTONE;
                    return hash2(rx, rz, 51) < 0.45 ? Blocks.MOSSY_STONE_BRICKS : Blocks.MOSS_BLOCK;
                },
                (wx, wy, wz, dTop, under) -> dTop < 3 ? Blocks.SANDSTONE : (dTop < 7 ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF),
                IslandOpts.builder()
                        .coastAmp(2.5)
                        .vines(true)
                        .glowBerries(true)
                        .elevFn((dx, dz, d, ef) -> (d >= 11.2 && d <= 13.0 && Math.abs(dx) > 7.4 && Math.abs(dz) > 7.4) ? 1.0 : 0.0)
                        .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                            if (hill >= 1 && d < 14.5 && hash2(Math.abs(dx), Math.abs(dz), 517) < 0.32) {
                                setBlock(lvl, wx, ty + 1, wz,
                                        hash2(Math.abs(dx), Math.abs(dz), 521) < 0.35 ? Blocks.POPPY : Blocks.SHORT_GRASS);
                            }
                        })
                        .build()
        );

        // 4-Tier Stepped Pyramid with Wide Grand Stairways & Glowing Golden Sun Brazier!
        for (int tier = 0; tier < 4; tier++) {
            int r = 10 - tier * 2;
            int y0 = oy + tier * 2 + 1;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean isStair = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                    for (int h = 0; h < 2; h++) {
                        if (isStair && h == 1 && (Math.abs(dx) == r || Math.abs(dz) == r)) continue;
                        Block blk = (Math.abs(dx) == r && Math.abs(dz) == r) ? Blocks.CHISELED_SANDSTONE
                                : (hash2(dx + tier, dz + h, 59) < 0.28 ? Blocks.MOSSY_STONE_BRICKS : Blocks.SANDSTONE);
                        setBlock(level, ox + dx, y0 + h, oz + dz, blk);
                    }
                }
            }
        }
        // Apex Pillars & Blazing Sun Brazier
        int[][] apexCorners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] c : apexCorners) {
            for (int h = 9; h <= 13; h++) {
                setBlock(level, ox + c[0], oy + h, oz + c[1], h == 13 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_SANDSTONE);
            }
        }
        setBlock(level, ox, oy + 9, oz, Blocks.GOLD_BLOCK);
        setBlock(level, ox, oy + 10, oz, Blocks.CAMPFIRE);

        // 2 Elevated Mid Emerald Generators on East & West Temple Terraces (Y+4)!
        placeGenPedestal(level, ox - 7, oy + 4, oz, true);
        placeGenPedestal(level, ox + 7, oy + 4, oz, true);

        // 2 Flanking Mossy Obelisk Diamond Islands (Y+1)
        for (int side : new int[]{-1, 1}) {
            int dxOff = side * diaD;
            sculptIsland(level, ox + dxOff, oy + 1, oz, 6.5, 11, 520,
                    (wx, wy, wz, d, ef, hill) -> hill >= 2 ? Blocks.MOSSY_STONE_BRICKS : (d < 3.2 ? Blocks.SANDSTONE : Blocks.MOSSY_STONE_BRICKS),
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(1.6)
                            .vines(true)
                            .glowBerries(true)
                            .elevFn((lx, lz, d, ef) -> {
                                double out = lx * side;
                                if (out <= 1.8) return 0.0;
                                return out > 3.6 ? 2.0 : 1.0;
                            })
                            .build()
            );
            placeGenPedestal(level, ox + dxOff, oy + 1, oz, false);
            int px = ox + dxOff + side * 3;
            int py = surfaceY(level, px, oz, oy + 1);
            for (int h = 1; h <= 8; h++) {
                setBlock(level, px, py + h, oz, h == 8 ? Blocks.GLOWSTONE : Blocks.CHISELED_SANDSTONE);
            }
        }

        // Red (South) vs Blue (North) Overgrown Sandstone Temple Bases
        Block oxidizedCopper = Blocks.CUT_COPPER.waxed().oxidized();
        for (int sign : new int[]{1, -1}) {
            boolean isRed = sign > 0;
            int bz = oz + sign * baseD;
            Block teamWool = isRed ? Blocks.WOOL.red() : Blocks.WOOL.blue();
            Block teamTrim = isRed ? Blocks.RED_NETHER_BRICKS : oxidizedCopper;

            sculptIsland(level, ox, oy, bz, 11.0, 14, 550,
                    (wx, wy, wz, d, ef, hill) -> {
                        int rx = Math.abs(wx - ox);
                        int rz = Math.abs(wz - bz);
                        if (hill >= 2) return hash2(rx, rz, 553) < 0.45 ? Blocks.MOSSY_STONE_BRICKS : Blocks.MOSS_BLOCK;
                        if (hill == 1) return Blocks.MOSS_BLOCK;
                        return (rx <= 5 && rz <= 6) ? Blocks.SANDSTONE : Blocks.MOSS_BLOCK;
                    },
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(2.0)
                            .vines(true)
                            .glowBerries(true)
                            .elevFn((dx, dz, d, ef) -> {
                                double rear = dz * sign;
                                if (rear < -2.2) return 0.0;
                                if (Math.abs(dx) <= 5.5 && rear <= 6.2) return 0.0;
                                if (Math.abs(dx) > 8.2 || rear > 8.6) return 3.0;
                                return (Math.abs(dx) > 6.8 || rear > 7.2) ? 2.0 : 1.0;
                            })
                            .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                                if (hill >= 1 && hash2(Math.abs(dx), Math.abs(dz), 563) < 0.32) {
                                    setBlock(lvl, wx, ty + 1, wz, Blocks.SHORT_GRASS);
                                }
                            })
                            .build()
            );

            // Carved Temple Sanctum Arch behind Forge
            int sz = bz + sign * 5;
            for (int dx = -5; dx <= 5; dx++) {
                for (int h = 1; h <= 6; h++) {
                    boolean open = Math.abs(dx) <= 2 && h <= 4;
                    if (!open) {
                        Block b = (h == 6 || Math.abs(dx) == 5) ? teamTrim
                                : (hash2(dx, h, 7) < 0.3 ? Blocks.MOSSY_STONE_BRICKS : Blocks.SANDSTONE);
                        setBlock(level, ox + dx, oy + h, sz, b);
                    }
                }
            }
            setBlock(level, ox, oy + 7, sz, teamWool);
            setBlock(level, ox - 5, oy + 7, sz, Blocks.LANTERN);
            setBlock(level, ox + 5, oy + 7, sz, Blocks.LANTERN);

            int tz = bz + sign * 3;
            buildCurvedTree(level, ox - 7, surfaceY(level, ox - 7, tz, oy) + 1, tz,
                    Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, 6, 3.0);
            buildCurvedTree(level, ox + 7, surfaceY(level, ox + 7, tz, oy) + 1, tz,
                    Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, 6, 3.0);

            Direction towardMid = isRed ? Direction.NORTH : Direction.SOUTH;
            placeBwForge(level, ox, oy, bz + sign * 3, teamTrim, towardMid);
        }
    }

    // -------------------------------------------------------------------------
    // 1v1 BED WARS #3: SAKURA — Ultra-Clean Fast-Rush Zen Cherry Blossom Duel!
    // -------------------------------------------------------------------------
    private static void buildSakura(ServerLevel level, BlockPos center) {
        int ox = center.getX();
        int oy = center.getY();
        int oz = center.getZ();
        int baseD = 38;
        int diaD = 28;

        // Grand Mid: Sunken Zen Koi Stream + Arched Footbridges + Mossy Zen Garden
        sculptIsland(level, ox, oy, oz, 13.5, 14, 601,
                (wx, wy, wz, d, ef, hill) -> {
                    int rx = wx - ox;
                    int rz = wz - oz;
                    if (Math.abs(rx) <= 2.2 && d > 3.8 && Math.abs(rz) > 2.0 && Math.abs(rz) < 8.5) return Blocks.WATER;
                    if (Math.abs(rz) <= 1.8) return Blocks.DARK_OAK_PLANKS;
                    if (d < 4.4 || hill >= 1) return hash2(Math.abs(rx), Math.abs(rz), 67) < 0.45 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                    return hash2(Math.abs(rx), Math.abs(rz), 63) < 0.45 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK;
                },
                GalleryVoxelKit::stdCliff,
                IslandOpts.builder()
                        .coastAmp(2.0)
                        .vines(true)
                        .glowBerries(true)
                        .elevFn((dx, dz, d, ef) -> {
                            if (Math.abs(dz) <= 2.2 || d < 4.4) return 0.0;
                            if (Math.abs(dx) <= 2.8 && Math.abs(dz) >= 8.5) return 0.0;
                            if (Math.abs(dx) <= 2.2 && Math.abs(dz) < 8.5) return -1.0;
                            return (d >= 5.6 && d <= 8.8 && Math.abs(dx) > 3.8 && Math.abs(dz) > 3.8) ? 1.0 : 0.0;
                        })
                        .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                            if (hill >= 1 && hash2(Math.abs(dx), Math.abs(dz), 619) < 0.34) {
                                double h = hash2(Math.abs(dx), Math.abs(dz), 623);
                                setBlock(lvl, wx, ty + 1, wz,
                                        h < 0.35 ? Blocks.POPPY : (h < 0.6 ? Blocks.BLUE_ORCHID : Blocks.SHORT_GRASS));
                            }
                        })
                        .build()
        );

        // Arched dark-oak Zen footbridges crossing North & South recessed koi streams
        for (int bz : new int[]{-6, 6}) {
            for (int bx = -2; bx <= 2; bx++) {
                setBlock(level, ox + bx, oy, oz + bz, Blocks.DARK_OAK_PLANKS);
                if (Math.abs(bx) <= 1) {
                    setState(level, ox + bx, oy + 1, oz + bz, slab(Blocks.DARK_OAK_SLAB, false));
                }
            }
        }
        // Giant Centerpiece Ancient Cherry Tree & Cardinal Torii Gates
        buildCurvedTree(level, ox, oy + 1, oz, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 9, 5.2);
        buildToriiGate(level, ox, oy, oz - 10, true, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        buildToriiGate(level, ox, oy, oz + 10, true, Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);

        // 2 Mid Emerald Generators
        placeGenPedestal(level, ox - 8, oy, oz, true);
        placeGenPedestal(level, ox + 8, oy, oz, true);

        // 2 Flanking Diamond Torii Pond Islands
        for (int side : new int[]{-1, 1}) {
            int dxOff = side * diaD;
            sculptIsland(level, ox + dxOff, oy, oz, 5.8, 9, 620,
                    (wx, wy, wz, d, ef, hill) -> hill >= 1 ? Blocks.MOSS_BLOCK : (d < 2.8 ? Blocks.GRAVEL : Blocks.MOSS_BLOCK),
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(1.4)
                            .vines(true)
                            .elevFn((lx, lz, d, ef) -> {
                                double out = lx * side;
                                if (out <= 2.4 && Math.abs(lz) <= 2.5) return 0.0;
                                return out > 2.6 ? 1.0 : 0.0;
                            })
                            .build()
            );
            placeGenPedestal(level, ox + dxOff, oy, oz, false);
            buildToriiGate(level, ox + dxOff + side * 2, oy, oz, false,
                    Blocks.RED_NETHER_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        }

        // Red (South) vs Blue (North) Japanese Pagoda Teahouse Bases
        for (int sign : new int[]{1, -1}) {
            boolean isRed = sign > 0;
            int bz = oz + sign * baseD;
            Block roofBlk = isRed ? Blocks.RED_NETHER_BRICKS : Blocks.PRISMARINE_BRICKS;

            sculptIsland(level, ox, oy, bz, 10.0, 12, 650,
                    (wx, wy, wz, d, ef, hill) -> {
                        int rx = Math.abs(wx - ox);
                        int rz = Math.abs(wz - bz);
                        if (hill >= 1) return hash2(rx, rz, 653) < 0.5 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                        return (rx <= 5 && rz <= 5) ? Blocks.GRAVEL : Blocks.GRASS_BLOCK;
                    },
                    GalleryVoxelKit::stdCliff,
                    IslandOpts.builder()
                            .coastAmp(1.7)
                            .vines(true)
                            .elevFn((dx, dz, d, ef) -> {
                                double rear = dz * sign;
                                if (rear < -1.8) return 0.0;
                                if (Math.abs(dx) <= 5.2 && rear <= 6.5) return 0.0;
                                if (Math.abs(dx) > 7.4 || rear > 8.0) return 2.0;
                                return 1.0;
                            })
                            .scatterFn((lvl, wx, ty, wz, dx, dz, d, ef, hill) -> {
                                if (hill >= 1 && hash2(Math.abs(dx), Math.abs(dz), 661) < 0.3) {
                                    setBlock(lvl, wx, ty + 1, wz,
                                            hash2(Math.abs(dx), Math.abs(dz), 667) < 0.45 ? Blocks.POPPY : Blocks.SHORT_GRASS);
                                }
                            })
                            .build()
            );

            // Sweeping Pagoda Teahouse behind Forge
            int tz = bz + sign * 4;
            int[][] posts = {{-4, -2}, {4, -2}, {-4, 2}, {4, 2}};
            for (int[] p : posts) {
                for (int h = 1; h <= 5; h++) {
                    setBlock(level, ox + p[0], oy + h, tz + p[1], Blocks.DARK_OAK_PLANKS);
                }
            }
            for (int dx = -4; dx <= 4; dx++) {
                for (int h = 1; h <= 4; h++) {
                    setBlock(level, ox + dx, oy + h, tz + sign * 2,
                            (Math.abs(dx) == 2 && h == 2) ? Blocks.SHROOMLIGHT : Blocks.CALCITE);
                }
            }
            for (int st = 0; st <= 3; st++) {
                int rx = 5 - st;
                int rz = 3 - (int) Math.floor(st * 0.7);
                for (int dx = -rx; dx <= rx; dx++) {
                    for (int dz = -rz; dz <= rz; dz++) {
                        if (Math.abs(dx) == rx || Math.abs(dz) == rz || st == 3) {
                            int up = (st == 0 && Math.abs(dx) == rx && Math.abs(dz) == rz) ? 1 : 0;
                            setBlock(level, ox + dx, oy + 5 + st + up, tz + dz,
                                    (Math.abs(dx) == rx && st == 0) ? Blocks.DARK_OAK_PLANKS : roofBlk);
                        }
                    }
                }
            }
            setBlock(level, ox, oy + 9, tz, Blocks.GOLD_BLOCK);
            setBlock(level, ox, oy + 10, tz, Blocks.LANTERN);

            int ctz = bz + sign;
            buildCurvedTree(level, ox - 6, surfaceY(level, ox - 6, ctz, oy) + 1, ctz,
                    Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 5, 2.8);
            buildCurvedTree(level, ox + 6, surfaceY(level, ox + 6, ctz, oy) + 1, ctz,
                    Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 5, 2.8);

            Direction towardMid = isRed ? Direction.NORTH : Direction.SOUTH;
            placeBwForge(level, ox, oy, bz + sign * 3, roofBlk, towardMid);
        }
    }
}
