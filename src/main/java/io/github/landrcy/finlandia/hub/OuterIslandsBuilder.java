package io.github.landrcy.finlandia.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Faithfully builds all 9 redesigned <b>Finlandia Sky Hub Outer Minigame Islands</b>
 * from {@code finlandia_outer_islands.html} inside {@code finlandia:void_arena}:
 * <ol>
 *   <li><b>Dungeon of the Arbalist</b> — Medieval Archery Keep, 3-lane Hay/Target Range,
 *       Solid-Roof Watchtowers &amp; Giant Mounted Crossbow</li>
 *   <li><b>Bed Wars</b> — Red vs Blue Dual Fortresses, Broken War-Bridge, Diamond/Emerald Forges,
 *       Giant Iconic Red Bed &amp; Crossed Diamond Swords</li>
 *   <li><b>SkyWars</b> — Quartz/Deepslate Mid Loot Shrine, 4 Orbiting Floating Loot Crags w/ Solid Bridges,
 *       &amp; Glowing Winged Sky-Chest Icon</li>
 *   <li><b>Pillars of Fortune</b> — Playful Grassy Hills &amp; 7 Grounded 3×3 Bedrock Pillars w/ Voxel Players
 *       &amp; Random Chaos Drops</li>
 *   <li><b>Makers Wars II</b> — Custom Kit Workshop, Blue Engineer Redstone TNT Cannon Bunker,
 *       Orange Builder Fort w/ Tamer Creeper &amp; Giant Crafting Table</li>
 *   <li><b>FFA</b> — Twin Marble Elytra Drop Towers, Recessed Miniature 16×16 Chunk Battlefield Diorama,
 *       &amp; Giant Wings + Diamond Sword Icon</li>
 *   <li><b>The Pit</b> — Sunlit Roman Sandstone Colosseum, Sunken Gladiator Pit, 3-Tier Spectator Seating,
 *       Banners, Braziers &amp; Floating Golden Sky-Dome Ring</li>
 *   <li><b>Advancement Hunters</b> — Grand Explorer Prismarine Library, Arched Bookshelf Alcoves,
 *       Vaulted Ribs, Lectern Balconies &amp; Floating Golden Trophy + Compass</li>
 *   <li><b>Manhunt</b> — Tri-Dimensional Overworld Meadow + Fiery Nether Fortress + End Dragon Pillar,
 *       Central Stronghold 5×5 End Portal Room &amp; Giant Tracking Compass</li>
 * </ol>
 * Every island is built on an exact local voxel grid ({@code +Z} = Front Rim facing Hub) and flushed
 * through a lossless 90° cardinal rotation ({@code 0°, 90°, 180°, 270°}) so every stair, roof, wall,
 * portal arch, launch pad, and NPC podium aligns cleanly with zero voxel aliasing holes.
 */
public final class OuterIslandsBuilder {

    public static final int BASE_Y = 30;

    private static final int MIN_X = -28, MAX_X = 28;
    private static final int MIN_Y = 0, MAX_Y = 85;
    private static final int MIN_Z = -28, MAX_Z = 24;
    private static final int SIZE_X = MAX_X - MIN_X + 1;
    private static final int SIZE_Y = MAX_Y - MIN_Y + 1;
    private static final int SIZE_Z = MAX_Z - MIN_Z + 1;

    private static final Set<String> SUPPORTED = Set.of(
            "arbalist", "bedwars", "skywars", "pillars", "makerswars",
            "ffa", "pit", "advancementhunters", "manhunt"
    );

    /** Metadata returned to {@link HubBuilder} for registering launch pads, portal triggers, holograms &amp; NPCs. */
    public record BuiltOuterIsland(
            BlockPos returnPadPos,
            Vec3 arrivalLandPos,
            BlockPos portalBasePos,
            boolean portalAlongX,
            AABB portalTriggerBox,
            double npcX,
            double npcY,
            double npcZ,
            float npcYaw,
            double portalHoloY
    ) {}

    // Architectural shapes matching SH.* in finlandia_outer_islands.html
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

    // Logical block IDs matching B.* in finlandia_outer_islands.html
    private static final int AIR = 0;
    private static final int DEEPSLATE = 1;
    private static final int DEEPSLATE_BRICKS = 3;
    private static final int DEEPSLATE_TILES = 4;
    private static final int BLACKSTONE = 5;
    private static final int POLISHED_BLACKSTONE = 6;
    private static final int OBSIDIAN = 9;
    private static final int CRYING_OBSIDIAN = 10;
    private static final int BEDROCK = 11;
    private static final int MAGMA = 12;
    private static final int TUFF = 13;
    private static final int COBBLE = 14;
    private static final int MOSSY_COBBLE = 15;
    private static final int ANDESITE = 16;
    private static final int STONE = 17;
    private static final int STONE_BRICKS = 18;
    private static final int MOSSY_STONE_BRICKS = 19;
    private static final int CRACKED_STONE_BRICKS = 20;
    private static final int CALCITE = 21;
    private static final int SMOOTH_QUARTZ = 22;
    private static final int QUARTZ_BRICKS = 23;
    private static final int QUARTZ_PILLAR = 24;
    private static final int SANDSTONE = 25;
    private static final int SMOOTH_SANDSTONE = 26;
    private static final int CHISELED_SANDSTONE = 27;
    private static final int TERRACOTTA = 28;
    private static final int DIRT = 29;
    private static final int COARSE_DIRT = 30;
    private static final int GRASS = 32;
    private static final int MOSS = 33;
    private static final int OAK_WOOD = 34;
    private static final int DARK_OAK_WOOD = 35;
    private static final int OAK_PLANKS = 37;
    private static final int SPRUCE_PLANKS = 38;
    private static final int DARK_OAK_PLANKS = 39;
    private static final int OAK_LEAVES = 40;
    private static final int AZALEA_LEAVES = 41;
    private static final int TALL_GRASS = 43;
    private static final int FLOWER_GOLD = 44;
    private static final int RED_NETHER_BRICKS = 45;
    private static final int NETHERRACK = 46;
    private static final int END_STONE = 47;
    private static final int END_STONE_BRICKS = 48;
    private static final int PURPUR_BLOCK = 49;
    private static final int PRISMARINE = 51;
    private static final int PRISMARINE_BRICKS = 52;
    private static final int DARK_PRISMARINE = 53;
    private static final int BOOKSHELF = 54;
    private static final int LECTERN = 55;
    private static final int ENCHANT_TABLE = 56;
    private static final int END_PORTAL_FRAME = 57;
    private static final int WHITE_WOOL = 58;
    private static final int RED_WOOL = 59;
    private static final int BLUE_WOOL = 60;
    private static final int ORANGE_WOOL = 61;
    private static final int CYAN_WOOL = 62;
    private static final int GOLD = 63;
    private static final int IRON = 64;
    private static final int DIAMOND = 65;
    private static final int EMERALD = 66;
    private static final int REDSTONE_BLOCK = 69;
    private static final int SEA_LANTERN = 70;
    private static final int GLOWSTONE = 71;
    private static final int SHROOMLIGHT = 72;
    private static final int OCHRE_FROGLIGHT = 73;
    private static final int VERDANT_FROGLIGHT = 74;
    private static final int PEARLESCENT_FROGLIGHT = 75;
    private static final int LANTERN = 76;
    private static final int SOUL_LANTERN = 77;
    private static final int SOUL_FIRE = 78;
    private static final int IRON_BARS = 80;
    private static final int SLIME = 81;
    private static final int LAUNCH_CORE = 82;
    private static final int BEACON_CORE = 83;
    private static final int CHEST = 84;
    private static final int BARREL = 85;
    private static final int ANVIL = 86;
    private static final int PORTAL_CYAN = 90;
    private static final int PORTAL_RED = 91;
    private static final int PORTAL_AQUA = 92;
    private static final int PORTAL_PURPLE = 93;
    private static final int PORTAL_ORANGE = 94;
    private static final int PORTAL_GOLD = 95;
    private static final int PORTAL_AMBER = 96;
    private static final int PORTAL_EMERALD = 97;
    private static final int PORTAL_ENDER = 98;
    private static final int CYAN_GLASS = 99;
    private static final int GOLD_GLASS = 100;
    private static final int TARGET_BLOCK = 102;
    private static final int HAY_BALE = 103;
    private static final int TNT = 104;
    private static final int CRAFTING_TABLE = 105;
    private static final int PISTON = 106;
    private static final int DISPENSER = 107;
    private static final int PUMPKIN = 108;
    private static final int MELON = 109;
    private static final int CAKE = 110;
    private static final int CREEPER_BODY = 111;
    private static final int CREEPER_FACE = 112;
    private static final int PLAYER_STEVE = 113;
    private static final int PLAYER_ALEX = 114;
    private static final int PLAYER_KNIGHT = 115;
    private static final int PLAYER_GOLD = 116;
    private static final int PLAYER_HEAD = 117;
    // Safe non-powering crimson visual block for cannon power core next to Piston/TNT
    private static final int SAFE_REDSTONE_DECOR = 118;
    // Decorative glass portal curtain (for non-walkable background dioramas like Manhunt's mini Nether Portal & Stronghold pit)
    private static final int DECOR_NETHER_GLASS = 119;
    private static final int DECOR_END_FLOOR = 120;
    // Soul soil base to keep Manhunt soul fire lit forever
    private static final int SOUL_SOIL = 121;

    private OuterIslandsBuilder() {}

    public static boolean supports(String targetId) {
        return targetId != null && SUPPORTED.contains(targetId);
    }

    /**
     * Picks the lossless 90° cardinal rotation ({@code 0=Front South, 1=Front West, 2=Front North, 3=Front East})
     * whose Front Rim ({@code +Z_local}) points most closely back toward the Sky Hub ({@code -dirX, -dirZ}).
     */
    public static int cardinalRotation(double dirX, double dirZ) {
        if (Math.abs(dirZ) >= Math.abs(dirX)) {
            return dirZ < 0.0 ? 0 : 2;
        }
        return dirX > 0.0 ? 1 : 3;
    }

    /**
     * Builds the requested outer island centered at {@code islandCenter} facing back toward the Sky Hub
     * and returns all exact world-space anchors for pads, portals, holograms, and interactive Villager NPCs.
     */
    public static BuiltOuterIsland buildOuterIsland(
            ServerLevel level,
            BlockPos islandCenter,
            String targetId,
            double dirX,
            double dirZ,
            Set<Long> dirty
    ) {
        int rot = cardinalRotation(dirX, dirZ);
        IslandCanvas c = new IslandCanvas();

        switch (targetId) {
            case "arbalist" -> buildArbalist(c);
            case "bedwars" -> buildBedWars(c);
            case "skywars" -> buildSkyWars(c);
            case "pillars" -> buildPillars(c);
            case "makerswars" -> buildMakersWars(c);
            case "ffa" -> buildFfa(c);
            case "pit" -> buildPit(c);
            case "advancementhunters" -> buildAdvancementHunters(c);
            case "manhunt" -> buildManhunt(c);
            default -> throw new IllegalArgumentException("Unsupported outer island: " + targetId);
        }

        c.flush(level, islandCenter, rot, dirty);

        BlockPos returnPadPos = transform(islandCenter, 0, 0, 15, rot);
        BlockPos landBlock = transform(islandCenter, 0, 1, 11, rot);
        Vec3 arrivalLandPos = new Vec3(landBlock.getX() + 0.5, landBlock.getY() + 0.05, landBlock.getZ() + 0.5);

        BlockPos portalBasePos = transform(islandCenter, 0, 1, 0, rot);
        boolean portalAlongX = (rot == 0 || rot == 2);
        int px = portalBasePos.getX();
        int py = portalBasePos.getY();
        int pz = portalBasePos.getZ();
        AABB portalTriggerBox = portalAlongX
                ? new AABB(px - 2.3, py - 0.1, pz - 1.4, px + 3.3, py + 6.2, pz + 2.4)
                : new AABB(px - 1.4, py - 0.1, pz - 2.3, px + 2.4, py + 6.2, pz + 3.3);

        BlockPos npcPos = transform(islandCenter, 5, 1, 9, rot);
        double npcX = npcPos.getX() + 0.5;
        double npcY = npcPos.getY();
        double npcZ = npcPos.getZ() + 0.5;
        // Face straight toward the arrival walkway / Return Pad
        float npcYaw = (float) Math.toDegrees(Math.atan2(-(returnPadPos.getX() + 0.5 - npcX), (returnPadPos.getZ() + 0.5) - npcZ));

        return new BuiltOuterIsland(
                returnPadPos,
                arrivalLandPos,
                portalBasePos,
                portalAlongX,
                portalTriggerBox,
                npcX,
                npcY,
                npcZ,
                npcYaw,
                py + 11.4
        );
    }

    // =========================================================================
    // COORDINATE & DIRECTION ROTATION (DETERMINANT +1, 100% LOSSLESS!)
    // =========================================================================

    private static BlockPos transform(BlockPos center, int lx, int dy, int lz, int rot) {
        int wx, wz;
        switch (rot) {
            case 0 -> { wx = lx; wz = lz; }
            case 1 -> { wx = -lz; wz = lx; }
            case 2 -> { wx = -lx; wz = -lz; }
            default -> { wx = lz; wz = -lx; }
        }
        return new BlockPos(center.getX() + wx, center.getY() + dy, center.getZ() + wz);
    }

    private static Direction rotateDir(Direction dir, int rot) {
        return switch (rot) {
            case 0 -> dir;
            case 1 -> dir.getClockWise();
            case 2 -> dir.getOpposite();
            default -> dir.getCounterClockWise();
        };
    }

    // =========================================================================
    // SHARED SCULPTED ISLAND BASE & REQUIRED FRONT ZONE
    // =========================================================================

    @FunctionalInterface
    private interface HillFn {
        double eval(int x, int z, double d, double norm);
    }

    @FunctionalInterface
    private interface HeightLookup {
        int get(int x, int z);
    }

    private record BaseCfg(
            int rad, int depth, int seed,
            int top, int topAlt, int sub,
            int rock, int rockAlt, int deep, int deepAlt,
            int crystal, HillFn hillFn
    ) {}

    private record FrontPalette(
            int rim, int trim, int walkA, int walkB,
            int frame, int portalBlk, int lantern, int npcAccent
    ) {}

    private static HeightLookup buildSculptedIslandBase(IslandCanvas c, BaseCfg cfg) {
        int ir = cfg.rad + 4;
        Map<Long, Integer> surfMap = new HashMap<>();

        for (int x = -ir; x <= ir; x++) {
            for (int z = -ir; z <= ir; z++) {
                double d = Math.hypot(x, z);
                double ang = Math.atan2(z, x);
                double frontBoost = (z > 8 && Math.abs(x) < 6) ? 2.4 * Math.exp(-(x * x) / 18.0) : 0.0;
                double rimNoise = (fbm2(x * 0.14 + cfg.seed, z * 0.14 - cfg.seed, cfg.seed, 2) - 0.5) * 3.8
                        + Math.sin(ang * 5.0 + cfg.seed) * 1.1;
                double effR = cfg.rad + rimNoise + frontBoost;
                if (d > effR) continue;
                double norm = d / effR;

                double spire = Math.pow(vnoise2(x * 0.22, z * 0.22, cfg.seed + 41), 1.38);
                int colDepth = Math.max(3, (int) Math.round(cfg.depth * Math.pow(Math.max(0.0, 1.0 - norm * norm), 0.68) * (0.68 + spire * 0.68)));

                boolean inFrontPad = Math.hypot(x, z - 15) <= 4.2;
                boolean inWalkway = Math.abs(x) <= 3.6 && z >= 4 && z <= 14;
                boolean inPlaza = Math.abs(x) <= 6.2 && z >= -2 && z <= 5;
                boolean inNpc = Math.hypot(x - 5, z - 9) <= 2.5;
                double flatW;
                if (inFrontPad || inWalkway || inPlaza || inNpc) {
                    flatW = 1.0;
                } else {
                    double dPad = Math.max(0.0, Math.hypot(x, z - 15) - 4.2);
                    double dWalk = Math.max(0.0, Math.hypot(Math.max(0.0, Math.abs(x) - 3.6), Math.max(0.0, Math.max(4 - z, z - 14))));
                    double dPlaza = Math.max(0.0, Math.hypot(Math.max(0.0, Math.abs(x) - 6.2), Math.max(0.0, Math.max(-2 - z, z - 5))));
                    double dNpc = Math.max(0.0, Math.hypot(x - 5, z - 9) - 2.5);
                    double dZone = Math.min(Math.min(dPad, dWalk), Math.min(dPlaza, dNpc));
                    flatW = Math.exp(-(dZone * dZone) / 14.0);
                }

                double fbmHill = (fbm2(x * 0.09 + cfg.seed * 0.3, z * 0.09 - cfg.seed * 0.2, cfg.seed + 13, 3) - 0.5) * 4.8;
                double customRelief = cfg.hillFn != null ? cfg.hillFn.eval(x, z, d, norm) : 0.0;
                int surfY = BASE_Y + (int) Math.round((fbmHill + customRelief) * (1.0 - flatW));
                surfMap.put(packXZ(x, z), surfY);

                for (int dy = 0; dy < colDepth; dy++) {
                    int y = surfY - dy;
                    int blk;
                    if (dy == 0) {
                        blk = (cfg.topAlt != AIR && hash2(x, z, cfg.seed + 3) < 0.28) ? cfg.topAlt : cfg.top;
                    } else if (dy <= 2) {
                        blk = cfg.sub;
                    } else if (dy > colDepth * 0.62) {
                        blk = (hash3(x, y, z, cfg.seed + 19) < 0.28) ? cfg.deepAlt : cfg.deep;
                    } else {
                        blk = (hash3(x, y, z, cfg.seed + 11) < 0.32) ? cfg.rockAlt : cfg.rock;
                    }
                    if (cfg.crystal != AIR && dy > 3 && dy < colDepth - 2 && norm > 0.58 && hash3(x, y, z, cfg.seed + 71) < 0.036) {
                        blk = cfg.crystal;
                    }
                    c.setB(x, y, z, blk);
                }
            }
        }
        return (x, z) -> surfMap.getOrDefault(packXZ(x, z), BASE_Y);
    }

    private static void buildRequiredFrontZone(IslandCanvas c, FrontPalette pal) {
        // 1) 5x5 Return Slime Launch Pad flush on Front Rim (0, BASE_Y, +15)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                int px = dx;
                int pz = 15 + dz;
                for (int fy = BASE_Y - 6; fy < BASE_Y; fy++) {
                    c.setB(px, fy, pz, fy < BASE_Y - 2 ? DEEPSLATE_BRICKS : pal.rim);
                }
                int ch = Math.max(Math.abs(dx), Math.abs(dz));
                if (ch <= 1) {
                    c.setB(px, BASE_Y - 1, pz, (dx == 0 && dz == 0) ? SEA_LANTERN : LAUNCH_CORE);
                    c.setB(px, BASE_Y, pz, SLIME);
                } else if (ch == 2) {
                    c.setB(px, BASE_Y, pz, (Math.abs(dx) == 2 && Math.abs(dz) == 2) ? pal.trim : pal.rim);
                } else {
                    c.setB(px, BASE_Y, pz, pal.rim, SH_SLAB_BOT);
                }
            }
        }
        c.setB(0, BASE_Y - 1, 15, SEA_LANTERN);
        c.setB(0, BASE_Y, 15, SEA_LANTERN); // Center Sea Lantern surrounded by 8 Slime Blocks
        c.fillBox(-2, BASE_Y + 1, 13, 2, BASE_Y + 6, 17, AIR);
        for (int sx : new int[]{-2, 2}) {
            for (int sz : new int[]{13, 17}) {
                c.setB(sx, BASE_Y + 1, sz, pal.rim, SH_WALL);
                c.setB(sx, BASE_Y + 2, sz, pal.lantern);
            }
        }

        // 2) Open 7-block flat arrival walkway (z = +6..+12, x = -2..+2)
        for (int z = 6; z <= 12; z++) {
            for (int x = -2; x <= 2; x++) {
                for (int fy = BASE_Y - 4; fy < BASE_Y; fy++) c.setB(x, fy, z, pal.rim);
                boolean isEdge = Math.abs(x) == 2;
                boolean isCenter = x == 0 && z % 2 == 0;
                c.setB(x, BASE_Y, z, isEdge ? pal.rim : (isCenter ? pal.trim : (((x + z) & 1) == 0 ? pal.walkA : pal.walkB)));
                c.fillBox(x, BASE_Y + 1, z, x, BASE_Y + 7, z, AIR);
            }
            if (z == 9) {
                c.setB(-3, BASE_Y, z, pal.rim);
                c.setB(-3, BASE_Y + 1, z, pal.rim, SH_WALL);
                c.setB(-3, BASE_Y + 2, z, pal.lantern);
            }
        }

        // 3) Grounded 3x3 Villager NPC Podium on right of walkway (x = 5, z = 9)
        //    (Keep (5, BASE_Y+1..6, 9) AIR for the live interactive Villager NPC!)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int px = 5 + dx;
                int pz = 9 + dz;
                for (int fy = BASE_Y - 5; fy <= BASE_Y; fy++) {
                    c.setB(px, fy, pz, fy == BASE_Y ? (dx == 0 && dz == 0 ? pal.npcAccent : pal.rim) : DEEPSLATE_BRICKS);
                }
                c.fillBox(px, BASE_Y + 1, pz, px, BASE_Y + 6, pz, AIR);
            }
        }
        c.setB(3, BASE_Y, 9, pal.rim, SH_SLAB_BOT);
        c.setB(6, BASE_Y + 1, 8, pal.rim, SH_WALL);
        c.setB(6, BASE_Y + 2, 8, pal.lantern);
        c.setB(4, BASE_Y + 1, 9, pal.trim, SH_SLAB_BOT);

        // 4) Open Front-Center Portal Plaza (x = -5..+5, z = +1..+5)
        for (int z = 1; z <= 5; z++) {
            for (int x = -5; x <= 5; x++) {
                if (Math.hypot(x, z - 3) > 5.8) continue;
                for (int fy = BASE_Y - 4; fy < BASE_Y; fy++) c.setB(x, fy, z, pal.rim);
                boolean onRing = Math.hypot(x, z - 3) > 4.4;
                boolean onDiag = Math.abs(x) == Math.abs(z - 3);
                c.setB(x, BASE_Y, z, onRing ? pal.rim : (onDiag ? pal.trim : (((x + z) & 1) == 0 ? pal.walkA : pal.walkB)));
                c.fillBox(x, BASE_Y + 1, z, x, BASE_Y + 9, z, AIR);
            }
        }

        // 5) 9x9 Ornate Walk-In Portal Arch at (0, BASE_Y, 0) facing +Z
        //    Walk-in opening (x=-2..+2, y=BASE_Y+1..archY-1, z=0) stays 100% AIR so players walk straight in,
        //    lit from below by glowing theme Stained Glass over Sea Lantern + live swirling particles!
        for (int x = -4; x <= 4; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int fy = BASE_Y - 4; fy <= BASE_Y; fy++) {
                    if (Math.abs(x) <= 2 && dz == 0 && fy == BASE_Y) {
                        c.setB(x, fy, dz, pal.portalBlk); // Glowing colored threshold glass!
                    } else if (Math.abs(x) <= 2 && dz == 0 && fy == BASE_Y - 1) {
                        c.setB(x, fy, dz, SEA_LANTERN); // Radiant light under threshold!
                    } else {
                        c.setB(x, fy, dz, Math.abs(x) >= 3 ? pal.trim : pal.frame);
                    }
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            int pxOuter = side * 4;
            int pxInner = side * 3;
            for (int h = 1; h <= 8; h++) {
                c.setB(pxOuter, BASE_Y + h, 0, (h % 3 == 0) ? pal.trim : pal.frame);
                if (h <= 7) {
                    c.setB(pxOuter, BASE_Y + h, 1, (h == 1 || h == 7) ? pal.trim : pal.frame, (h >= 2 && h <= 6) ? SH_WALL : SH_FULL);
                    c.setB(pxOuter, BASE_Y + h, -1, (h == 1 || h == 7) ? pal.trim : pal.frame, (h >= 2 && h <= 6) ? SH_WALL : SH_FULL);
                }
                if (h <= 6) {
                    c.setB(pxInner, BASE_Y + h, 0, (h == 1 || h == 6) ? pal.trim : pal.frame);
                }
            }
            c.setB(pxOuter, BASE_Y + 1, 1, pal.trim, SH_STAIR_N);
            c.setB(pxOuter, BASE_Y + 1, -1, pal.trim, SH_STAIR_S);
            c.setB(pxOuter, BASE_Y + 9, 0, pal.trim);
            c.setB(pxOuter, BASE_Y + 10, 0, pal.lantern);
            c.setB(side * 2, BASE_Y + 6, 0, pal.trim, side < 0 ? SH_USTAIR_W : SH_USTAIR_E);
        }
        for (int x = -3; x <= 3; x++) {
            int archY = BASE_Y + 7 + (Math.abs(x) <= 2 ? 1 : 0) + (Math.abs(x) <= 1 ? 1 : 0);
            c.setB(x, archY, 0, Math.abs(x) <= 1 ? pal.trim : pal.frame);
            c.setB(x, archY, 1, pal.trim, SH_SLAB_TOP);
            c.setB(x, archY, -1, pal.trim, SH_SLAB_TOP);
            if (Math.abs(x) == 2) {
                c.setB(x, archY - 1, 0, pal.frame);
            }
            if (Math.abs(x) <= 2) {
                // Keep walk-in arch interior 100% clear AIR (leaving corbels at (±2, BASE_Y+6, 0) intact!)
                for (int y = BASE_Y + 1; y < archY; y++) {
                    if (Math.abs(x) == 2 && y == BASE_Y + 6) continue;
                    c.setB(x, y, 0, AIR);
                }
            }
        }
        c.setB(0, BASE_Y + 10, 0, pal.trim);
        c.setB(0, BASE_Y + 11, 0, pal.lantern);
        c.fillBox(-2, BASE_Y + 1, 1, 2, BASE_Y + 6, 2, AIR);
    }

    // =========================================================================
    // 1. DUNGEON OF THE ARBALIST — MEDIEVAL ARCHERY KEEP & SHOOTING RANGE
    // =========================================================================

    private static void buildArbalist(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 17, 111, GRASS, MOSS, DIRT, STONE_BRICKS, COBBLE, DEEPSLATE, TUFF, IRON,
                (x, z, d, norm) -> {
                    double backBerm = 4.6 * Math.exp(-(x * x) / 110.0 - ((z + 15) * (z + 15)) / 28.0);
                    double leftHill = 3.2 * Math.exp(-((x + 12) * (x + 12) + (z + 6) * (z + 6)) / 34.0);
                    double rightHill = 3.2 * Math.exp(-((x - 12) * (x - 12) + (z + 6) * (z + 6)) / 34.0);
                    return backBerm + leftHill + rightHill;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                STONE_BRICKS, DARK_OAK_WOOD, STONE_BRICKS, MOSSY_COBBLE,
                STONE_BRICKS, PORTAL_CYAN, LANTERN, GOLD
        ));

        // 1) Medieval Timber Archery Shooting Pavilion (x = -5..+5, z = -6..-3)
        int py = BASE_Y;
        c.fillBox(-6, py - 3, -6, 6, py, -3, STONE_BRICKS);
        c.fillBox(-5, py, -5, 5, py, -3, OAK_PLANKS);
        for (int px : new int[]{-5, 0, 5}) {
            for (int pz : new int[]{-6, -3}) {
                for (int h = 1; h <= 4; h++) c.setB(px, py + h, pz, DARK_OAK_WOOD);
            }
        }
        for (int x = -4; x <= 4; x++) {
            if (x == 0) continue;
            int blk = (Math.abs(x) == 2) ? CRAFTING_TABLE : (Math.abs(x) == 4 ? BARREL : OAK_PLANKS);
            int shp = (Math.abs(x) == 1 || Math.abs(x) == 3) ? SH_SLAB_TOP : SH_FULL;
            c.setB(x, py + 1, -6, blk, shp);
        }
        for (int x = -6; x <= 6; x++) {
            boolean isTrim = Math.abs(x) == 6 || x == 0;
            int blk = isTrim ? DARK_OAK_PLANKS : SPRUCE_PLANKS;
            c.setB(x, py + 5, -7, blk, SH_STAIR_S);
            c.setB(x, py + 5, -6, blk);
            c.setB(x, py + 5, -5, blk);
            c.setB(x, py + 5, -4, blk);
            c.setB(x, py + 5, -3, blk);
            c.setB(x, py + 5, -2, blk, SH_STAIR_N);
            c.setB(x, py + 6, -6, blk, SH_STAIR_S);
            c.setB(x, py + 6, -5, blk);
            c.setB(x, py + 6, -4, blk);
            c.setB(x, py + 6, -3, blk, SH_STAIR_N);
            c.setB(x, py + 7, -5, isTrim ? DARK_OAK_WOOD : RED_WOOL, SH_SLAB_BOT);
            c.setB(x, py + 7, -4, isTrim ? DARK_OAK_WOOD : RED_WOOL, SH_SLAB_BOT);
        }
        c.setB(-4, py + 4, -5, LANTERN);
        c.setB(4, py + 4, -5, LANTERN);

        // 2) 3-Lane Medieval Shooting Range with Hay Bales & Bullseye Target Blocks
        int[][] targets = {{-5, -11, 2}, {0, -14, 3}, {5, -11, 2}};
        c.fillBox(-6, py, -13, 6, py, -7, COARSE_DIRT);
        for (int[] t : targets) {
            int tx = t[0], tz = t[1], th = t[2];
            int gy = Math.max(py, getH.get(tx, tz));
            for (int dx = -1; dx <= 1; dx++) {
                c.setB(tx + dx, gy, tz - 1, HAY_BALE);
                c.setB(tx + dx, gy + 1, tz - 1, HAY_BALE);
                if (dx == 0) c.setB(tx, gy + 2, tz - 1, HAY_BALE);
            }
            for (int k = 0; k < th; k++) c.setB(tx, gy + k, tz, OAK_WOOD, SH_FENCE);
            c.setB(tx, gy + th, tz, TARGET_BLOCK);
            c.setB(tx - 1, gy + th, tz, OAK_PLANKS, SH_SLAB_BOT);
            c.setB(tx + 1, gy + th, tz, OAK_PLANKS, SH_SLAB_BOT);
            c.setB(tx, gy + th + 1, tz, LANTERN);
        }
        for (int x = -7; x <= 7; x++) {
            int gy = getH.get(x, -16);
            for (int h = -2; h <= 3; h++) {
                c.setB(x, gy + h, -16, h == 3 ? STONE_BRICKS : (((x + h) & 1) == 0 ? MOSSY_STONE_BRICKS : COBBLE));
            }
            if (x % 3 == 0) c.setB(x, gy + 4, -16, LANTERN);
        }

        // 3) Flanking Medieval Stone & Timber Watchtowers (-12, -7) & (+12, -7)
        for (int sx : new int[]{-12, 12}) {
            int ty = Math.max(BASE_Y + 2, getH.get(sx, -7));
            for (int h = -4; h <= 10; h++) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        boolean onWall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        if (!onWall && h > 0 && h < 10) continue;
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        if (onWall && !corner && h >= 5 && h <= 7 && (dx == 0 || dz == 0)) {
                            c.setB(sx + dx, ty + h, -7 + dz, h == 6 ? LANTERN : OAK_WOOD, h == 6 ? SH_FULL : SH_FENCE);
                            continue;
                        }
                        int blk = corner ? DARK_OAK_WOOD : (h >= 7 ? CALCITE : ((dx + dz + h) % 3 == 0 ? MOSSY_STONE_BRICKS : STONE_BRICKS));
                        c.setB(sx + dx, ty + h, -7 + dz, blk);
                    }
                }
            }
            buildSolidPyramidRoof(c, sx, -7, ty + 11, 3, 3, SPRUCE_PLANKS, DARK_OAK_WOOD, DARK_OAK_PLANKS);
            for (int k = 1; k <= 3; k++) c.setB(sx, ty + 14 + k, -7, DARK_OAK_WOOD, SH_FENCE);
            int flagBlk = sx < 0 ? RED_WOOL : CYAN_WOOL;
            c.setB(sx + (sx < 0 ? 1 : -1), ty + 17, -7, flagBlk);
            c.setB(sx + (sx < 0 ? 2 : -2), ty + 17, -7, flagBlk);
        }

        // 4) Grounded Giant Medieval Crossbow Trophy atop Rear Berm (0, z = -14)
        int cy = Math.max(BASE_Y + 7, getH.get(0, -15) + 4);
        int cz = -14;
        for (int y = BASE_Y; y <= cy; y++) {
            c.setB(-2, y, cz - 1, DARK_OAK_WOOD);
            c.setB(2, y, cz - 1, DARK_OAK_WOOD);
            if (y <= cy - 1) c.setB(0, y, cz - 2, STONE_BRICKS);
        }
        c.fillBox(-2, cy, cz - 2, 2, cy, cz, OAK_PLANKS);
        c.drawLine3D(0, cy + 1, cz - 3, 0, cy + 3, cz + 3, 0.75, DARK_OAK_WOOD);
        c.drawTube(0, cy + 2.5, cz + 2, -4.5, cy + 3, cz + 1, -8, cy + 2, cz - 2, 0.78, 0.45, GOLD, 16);
        c.drawTube(0, cy + 2.5, cz + 2, 4.5, cy + 3, cz + 1, 8, cy + 2, cz - 2, 0.78, 0.45, GOLD, 16);
        c.drawLine3D(-8, cy + 2, cz - 2, 0, cy + 1, cz - 3, 0.45, WHITE_WOOL);
        c.drawLine3D(8, cy + 2, cz - 2, 0, cy + 1, cz - 3, 0.45, WHITE_WOOL);
        c.drawLine3D(0, cy + 2, cz - 3, 0, cy + 4.2, cz + 5.5, 0.48, SEA_LANTERN);
        c.setB(0, cy + 4, cz + 6, DIAMOND);

        buildTree(c, -12, getH.get(-12, 3) + 1, 3, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 5, 2.5, 131);
        buildTree(c, 12, getH.get(12, 3) + 1, 3, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 5, 2.5, 141);
    }

    // =========================================================================
    // 2. BED WARS — RED VS BLUE DUAL FORTRESSES, FORGES, GIANT BED & SWORDS
    // =========================================================================

    private static void buildBedWars(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 16, 222, GRASS, MOSSY_STONE_BRICKS, DIRT, STONE_BRICKS, COBBLE, DEEPSLATE, BLACKSTONE, GOLD,
                (x, z, d, norm) -> {
                    double redBluff = 4.6 * Math.exp(-((x + 10) * (x + 10) + (z + 8) * (z + 8)) / 36.0);
                    double blueBluff = 4.6 * Math.exp(-((x - 10) * (x - 10) + (z + 8) * (z + 8)) / 36.0);
                    double rearStep = 5.2 * Math.exp(-(x * x + (z + 13) * (z + 13)) / 34.0);
                    double chasm = -2.4 * Math.exp(-(x * x + (z + 6) * (z + 6)) / 14.0);
                    return redBluff + blueBluff + rearStep + chasm;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                RED_NETHER_BRICKS, GOLD, STONE_BRICKS, MOSSY_STONE_BRICKS,
                RED_NETHER_BRICKS, PORTAL_RED, LANTERN, GOLD
        ));

        int[][] forts = {{-10, RED_WOOL, RED_NETHER_BRICKS}, {10, BLUE_WOOL, DIAMOND}};
        for (int[] f : forts) {
            int sx = f[0], wool = f[1], accent = f[2];
            int fy = Math.max(BASE_Y + 3, getH.get(sx, -8));
            for (int h = -4; h <= 9; h++) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        boolean onWall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                        if (!onWall && h > 0 && h < 8) continue;
                        boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                        int blk = corner ? accent : (h == 4 ? wool : ((dx + h) % 3 == 0 ? CRACKED_STONE_BRICKS : STONE_BRICKS));
                        c.setB(sx + dx, fy + h, -8 + dz, blk);
                    }
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if ((Math.abs(dx) == 3 || Math.abs(dz) == 3) && ((dx + dz) & 1) == 0) {
                        c.setB(sx + dx, fy + 10, -8 + dz, wool);
                    }
                }
            }
            for (int h = 9; h <= 14; h++) c.setB(sx, fy + h, -8, DARK_OAK_WOOD, SH_FENCE);
            c.fillBox(sx + (sx < 0 ? 1 : -2), fy + 12, -8, sx + (sx < 0 ? 3 : -1), fy + 14, -8, wool);
            c.setB(sx, fy + 15, -8, LANTERN);
        }

        // Broken Arched Stone War-Bridge spanning between Red & Blue keeps
        for (int x = -6; x <= 6; x++) {
            int archY = BASE_Y + 4 + (int) Math.round(Math.cos((x / 6.0) * Math.PI * 0.5) * 2.0);
            if (x == 0) continue;
            for (int z = -9; z <= -7; z++) {
                c.setB(x, archY, z, ((x + z) & 1) == 0 ? STONE_BRICKS : MOSSY_STONE_BRICKS, SH_SLAB_TOP);
            }
        }

        // Diamond & Emerald Forge Pillars flanking the portal plaza
        for (int[] forge : new int[][]{{-8, 3, DIAMOND}, {8, 3, EMERALD}}) {
            int fx = forge[0], fz = forge[1], gem = forge[2];
            int gy = getH.get(fx, fz);
            c.fillBox(fx - 1, gy - 2, fz - 1, fx + 1, gy + 1, fz + 1, STONE_BRICKS);
            c.setB(fx, gy + 2, fz, GOLD);
            c.setB(fx, gy + 3, fz, gem);
            c.setB(fx, gy + 4, fz, gem);
            c.setB(fx, gy + 5, fz, SEA_LANTERN);
        }

        // Giant Iconic Red Bed + Crossed Diamond & Gold Swords Diorama
        int by = BASE_Y + 6;
        c.fillCyl(0, by - 4, by, -13, 4.8, RED_NETHER_BRICKS);
        c.fillRing(0, by, -13, 3.8, 4.9, GOLD);
        for (int lx : new int[]{-3, 3}) {
            for (int lz : new int[]{-15, -11}) c.setB(lx, by + 1, lz, DARK_OAK_WOOD);
        }
        c.fillBox(-3, by + 2, -15, 3, by + 2, -11, OAK_PLANKS);
        c.fillBox(-3, by + 3, -15, 1, by + 3, -11, RED_WOOL);
        c.fillBox(2, by + 3, -15, 3, by + 3, -11, WHITE_WOOL);
        c.fillBox(-3, by + 4, -15, -3, by + 4, -11, DARK_OAK_PLANKS, SH_SLAB_BOT);

        int sy = BASE_Y + 18, sz = -13;
        c.drawLine3D(-7, sy - 6, sz, 7, sy + 8, sz, 0.72, DIAMOND);
        c.drawLine3D(7, sy - 6, sz, -7, sy + 8, sz, 0.72, DIAMOND);
        c.drawLine3D(-7, sy - 3, sz, -4, sy - 6, sz, 0.65, GOLD);
        c.drawLine3D(7, sy - 3, sz, 4, sy - 6, sz, 0.65, GOLD);
        c.setB(-7, sy - 6, sz, DARK_OAK_WOOD);
        c.setB(7, sy - 6, sz, DARK_OAK_WOOD);
    }

    // =========================================================================
    // 3. SKYWARS — MID LOOT SHRINE, 4 SATELLITE CRAGS & WINGED SKY-CHEST
    // =========================================================================

    private static void buildSkyWars(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                17, 16, 333, GRASS, MOSS, DIRT, QUARTZ_BRICKS, DEEPSLATE_TILES, DEEPSLATE, TUFF, DIAMOND,
                (x, z, d, norm) -> 4.2 * Math.exp(-(x * x + (z + 10) * (z + 10)) / 42.0) + (Math.abs(x) > 9 ? 1.8 : 0.0)
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                QUARTZ_BRICKS, DIAMOND, SMOOTH_QUARTZ, DEEPSLATE_TILES,
                QUARTZ_PILLAR, PORTAL_AQUA, SEA_LANTERN, DIAMOND
        ));

        int my = BASE_Y + 4;
        c.fillCyl(0, my - 4, my, -10, 5.2, DEEPSLATE_TILES);
        c.fillRing(0, my, -10, 4.2, 5.3, QUARTZ_BRICKS);
        c.fillRing(0, my, -10, 2.0, 3.0, DIAMOND);
        for (int[] ch : new int[][]{{-2, -10}, {2, -10}, {0, -12}, {0, -8}}) c.setB(ch[0], my + 1, ch[1], CHEST);
        c.setB(0, my + 1, -10, ENCHANT_TABLE);
        for (int px : new int[]{-4, 4}) {
            for (int pz : new int[]{-14, -6}) {
                for (int h = 1; h <= 7; h++) c.setB(px, my + h, pz, h == 7 ? SEA_LANTERN : QUARTZ_PILLAR);
            }
        }
        buildSolidPyramidRoof(c, 0, -10, my + 8, 5, 5, DEEPSLATE_TILES, QUARTZ_BRICKS, QUARTZ_BRICKS);
        c.setB(0, my + 14, -10, DIAMOND);

        // 4 Orbiting Satellite Floating Loot Crags + Solid Continuous Arched Bridges
        double[][] sats = {
                {-19, BASE_Y + 3, -4, 4.5, 9, -11, -4},
                {19, BASE_Y + 4, -4, 4.5, 9, 11, -4},
                {-14, BASE_Y + 5, -18, 4.2, 8, -7, -13},
                {14, BASE_Y + 2, -18, 4.2, 8, 7, -13}
        };
        for (int si = 0; si < sats.length; si++) {
            int sx = (int) sats[si][0], sy = (int) sats[si][1], sz = (int) sats[si][2];
            double sr = sats[si][3];
            int sd = (int) sats[si][4];
            int bx = (int) sats[si][5], bz = (int) sats[si][6];
            int ir = (int) Math.ceil(sr + 1.0);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dist = Math.hypot(dx, dz);
                    if (dist > sr + (hash2(sx + dx, sz + dz, 341 + si) - 0.5) * 1.4) continue;
                    double n = Math.min(1.0, dist / (sr + 0.8));
                    int col = Math.max(2, (int) Math.round(sd * Math.pow(Math.max(0.0, 1.0 - n * n), 0.72)));
                    for (int dy = 0; dy < col; dy++) {
                        c.setB(sx + dx, sy - dy, sz + dz,
                                dy == 0 ? GRASS : (dy == 1 ? DIRT : (dy > col * 0.6 ? DEEPSLATE : STONE)));
                    }
                }
            }
            c.setB(sx, sy + 1, sz, CHEST);
            c.setB(sx + 1, sy + 1, sz, DIAMOND, SH_SLAB_BOT);
            buildTree(c, sx + ((si & 1) == 0 ? -2 : 2), sy + 1, sz - 1, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 4, 2.2, 350 + si * 7);

            int sy0 = getH.get(bx, bz);
            int steps = 28;
            int prevY = sy0;
            for (int t = 0; t <= steps; t++) {
                double u = t / (double) steps;
                int px = (int) Math.round(bx + (sx - bx) * u);
                int pz = (int) Math.round(bz + (sz - bz) * u);
                int py = (int) Math.round(sy0 + (sy - sy0) * u + Math.sin(u * Math.PI) * 1.2);
                int blk = (t % 3 == 0) ? QUARTZ_BRICKS : OAK_PLANKS;
                int yMin = Math.min(prevY, py), yMax = Math.max(prevY, py);
                for (int y = yMin; y <= yMax; y++) {
                    c.setB(px, y, pz, blk);
                    c.setB(px, y, pz + 1, blk);
                }
                prevY = py;
            }
        }

        // Glowing 3D Winged Sky-Chest Icon hovering above Shrine
        int iy = BASE_Y + 24, iz = -10;
        c.fillBox(-2, iy - 1, iz - 2, 2, iy + 2, iz + 2, GOLD);
        c.fillBox(-2, iy, iz - 2, 2, iy, iz + 2, DARK_OAK_WOOD);
        c.setB(0, iy, iz + 2, SEA_LANTERN);
        for (int side : new int[]{-1, 1}) {
            c.drawTube(side * 2.5, iy + 1, iz, side * 6.5, iy + 4.5, iz - 1, side * 10.5, iy + 3.0, iz - 2, 1.0, 0.45, SMOOTH_QUARTZ, 16);
            c.drawTube(side * 3.0, iy, iz, side * 6.0, iy + 2.2, iz - 1, side * 9.0, iy + 0.5, iz - 2, 0.75, 0.35, CYAN_GLASS, 14);
        }
    }

    // =========================================================================
    // 4. PILLARS OF FORTUNE — PLAYFUL BEDROCK PILLARS, PLAYERS & RANDOM CHAOS
    // =========================================================================

    private static void buildPillars(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 17, 444, GRASS, MOSS, DIRT, STONE, ANDESITE, DEEPSLATE, BEDROCK, GOLD,
                (x, z, d, norm) -> {
                    double dr = Math.hypot(x, z + 9) - 9.0;
                    double backHills = z < -1 ? 2.8 * Math.exp(-(dr * dr) / 28.0) : 0.0;
                    double centerDip = -1.8 * Math.exp(-(x * x + (z + 8) * (z + 8)) / 26.0);
                    return backHills + centerDip;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                PURPUR_BLOCK, GOLD, STONE_BRICKS, SMOOTH_QUARTZ,
                BEDROCK, PORTAL_PURPLE, PEARLESCENT_FROGLIGHT, GOLD
        ));

        c.fillCyl(0, BASE_Y - 3, BASE_Y - 1, -8, 3.6, BEDROCK);
        c.fillRing(0, BASE_Y - 1, -8, 2.4, 3.6, GOLD);
        c.setB(0, BASE_Y, -8, SLIME);
        c.setB(-1, BASE_Y, -8, TNT);
        c.setB(1, BASE_Y, -8, CAKE);

        int[][] pillars = {
                {-11, -2, 10, PLAYER_STEVE, 0},
                {11, -2, 11, PLAYER_ALEX, 1},
                {-12, -10, 14, PLAYER_KNIGHT, 2},
                {12, -10, 13, PLAYER_GOLD, 3},
                {-5, -14, 16, PLAYER_STEVE, 4},
                {5, -14, 15, PLAYER_ALEX, 5},
                {0, -16, 18, PLAYER_GOLD, 6}
        };
        for (int[] p : pillars) {
            int px = p[0], pz = p[1], ph = p[2], torso = p[3], kind = p[4];
            int gy = getH.get(px, pz);
            int topY = gy + ph;
            for (int y = -4; y <= ph; y++) {
                c.setB(px, gy + y, pz, BEDROCK);
                c.setB(px - 1, gy + y, pz, BEDROCK);
                c.setB(px + 1, gy + y, pz, BEDROCK);
                c.setB(px, gy + y, pz - 1, BEDROCK);
                c.setB(px, gy + y, pz + 1, BEDROCK);
                if (y == ph) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) c.setB(px + dx, topY, pz + dz, BEDROCK);
                    }
                }
            }
            // Voxel Player standing on pillar top
            c.setB(px, topY + 1, pz, torso);
            c.setB(px, topY + 2, pz, PLAYER_HEAD);

            switch (kind) {
                case 0 -> {
                    c.setB(px + 1, topY + 1, pz + 1, TNT);
                    c.setB(px - 1, topY + 1, pz, SLIME);
                    c.setB(px + 1, topY + 1, pz - 1, REDSTONE_BLOCK);
                }
                case 1 -> {
                    c.setB(px - 1, topY + 1, pz + 1, CAKE);
                    c.setB(px + 1, topY + 1, pz, PUMPKIN);
                    c.setB(px - 1, topY + 1, pz - 1, HAY_BALE);
                }
                case 2 -> {
                    c.setB(px - 1, topY + 1, pz - 1, CHEST);
                    c.setB(px + 1, topY + 1, pz, CRAFTING_TABLE);
                    for (int k = 2; k <= 5; k++) c.setB(px + k, topY, pz, OAK_PLANKS);
                }
                case 3 -> {
                    c.setB(px - 1, topY + 1, pz + 1, MELON);
                    c.setB(px + 1, topY + 1, pz - 1, ANVIL);
                    c.setB(px - 1, topY + 1, pz - 1, HAY_BALE);
                }
                case 4 -> {
                    c.setB(px - 1, topY + 1, pz - 1, GRASS);
                    buildTree(c, px - 1, topY + 2, pz - 1, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 2, 1.5, 451);
                    c.setB(px + 1, topY + 1, pz + 1, TNT);
                }
                case 5 -> {
                    c.setB(px + 1, topY + 1, pz - 1, BOOKSHELF);
                    c.setB(px + 1, topY + 2, pz - 1, PUMPKIN);
                    c.setB(px - 1, topY + 1, pz + 1, DISPENSER);
                    c.setB(px - 1, topY + 1, pz - 1, TARGET_BLOCK);
                }
                default -> {
                    c.setB(px - 1, topY + 1, pz, GOLD);
                    c.setB(px + 1, topY + 1, pz, DIAMOND);
                    c.setB(px, topY + 1, pz - 1, ENCHANT_TABLE);
                }
            }
        }
    }

    // =========================================================================
    // 5. MAKERS WARS II — CUSTOM KIT WORKSHOP, TNT CANNON & BUILDER FORT
    // =========================================================================

    private static void buildMakersWars(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 16, 555, GRASS, MOSSY_COBBLE, DIRT, STONE_BRICKS, ANDESITE, DEEPSLATE, BLACKSTONE, REDSTONE_BLOCK,
                (x, z, d, norm) -> {
                    double blueBluff = 4.2 * Math.exp(-((x + 11) * (x + 11) + (z + 7) * (z + 7)) / 34.0);
                    double orangeBluff = 4.2 * Math.exp(-((x - 11) * (x - 11) + (z + 7) * (z + 7)) / 34.0);
                    double shopTerrace = 3.5 * Math.exp(-(x * x + (z + 13) * (z + 13)) / 36.0);
                    return blueBluff + orangeBluff + shopTerrace;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                STONE_BRICKS, ORANGE_WOOL, OAK_PLANKS, STONE_BRICKS,
                DEEPSLATE_BRICKS, PORTAL_ORANGE, LANTERN, CRAFTING_TABLE
        ));

        // 1) West Bluff (-11, -7): Engineer & Trolleur Kit Fort + Safe-Redstone TNT Cannon
        int wy = Math.max(BASE_Y + 3, getH.get(-11, -7));
        c.fillBox(-14, wy - 4, -10, -8, wy, -4, STONE_BRICKS);
        for (int h = 1; h <= 3; h++) {
            for (int x = -14; x <= -8; x++) {
                c.setB(x, wy + h, -10, h == 3 ? BLUE_WOOL : DEEPSLATE_BRICKS);
                if (x == -14 || x == -8) c.setB(x, wy + h, -4, IRON);
            }
            for (int z = -10; z <= -4; z++) c.setB(-14, wy + h, z, h == 3 ? BLUE_WOOL : STONE_BRICKS);
        }
        c.fillBox(-13, wy + 1, -8, -8, wy + 1, -6, POLISHED_BLACKSTONE);
        // Use safe non-powering crimson decor block next to Piston so TNT can NEVER accidentally ignite!
        c.setB(-13, wy + 2, -7, SAFE_REDSTONE_DECOR);
        c.setB(-12, wy + 2, -7, PISTON);
        c.setB(-11, wy + 2, -7, TNT);
        c.setB(-10, wy + 2, -7, TNT);
        c.setB(-9, wy + 2, -7, DISPENSER);
        c.setB(-12, wy + 1, -5, TNT);
        c.setB(-11, wy + 1, -5, SLIME);
        c.setB(-14, wy + 4, -10, REDSTONE_BLOCK);
        c.setB(-14, wy + 4, -4, LANTERN);

        // 2) East Bluff (+11, -7): Builder & Tamer Kit Fort + Voxel Creeper Bodyguard
        int ey = Math.max(BASE_Y + 3, getH.get(11, -7));
        c.fillBox(8, ey - 4, -10, 14, ey, -4, STONE_BRICKS);
        for (int h = 1; h <= 5; h++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean onWall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (!onWall && h > 0 && h < 5) continue;
                    if (dx == -3 && Math.abs(dz) <= 1 && h >= 1 && h <= 3) continue;
                    int blk = (Math.abs(dx) == 3 && Math.abs(dz) == 3) ? OAK_WOOD
                            : (h == 4 ? ORANGE_WOOL : (((dx + h) & 1) == 0 ? OAK_PLANKS : STONE_BRICKS));
                    c.setB(11 + dx, ey + h, -7 + dz, blk);
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if ((Math.abs(dx) == 3 || Math.abs(dz) == 3) && ((dx + dz) & 1) == 0) {
                    c.setB(11 + dx, ey + 6, -7 + dz, ORANGE_WOOL);
                }
            }
        }
        c.setB(12, ey + 1, -8, CHEST);
        c.setB(12, ey + 1, -6, ANVIL);
        c.setB(11, ey + 6, -7, LANTERN);
        c.setB(7, ey + 1, -5, CREEPER_BODY);
        c.setB(7, ey + 2, -5, CREEPER_FACE);

        // 3) Center Rear (0, -12): Maker's Kit Workshop + Giant 3D Crafting Table Monument
        int sy = BASE_Y + 3;
        c.fillBox(-5, sy - 4, -16, 5, sy, -8, DEEPSLATE_BRICKS);
        c.fillBox(-4, sy, -15, 4, sy, -9, OAK_PLANKS);
        for (int s = 0; s < 3; s++) {
            c.fillBox(-2, BASE_Y + 1 + s, -5 - s, 2, BASE_Y + 1 + s, -5 - s, OAK_PLANKS, SH_STAIR_N);
        }
        for (int px : new int[]{-4, 4}) {
            for (int pz : new int[]{-15, -9}) {
                for (int h = 1; h <= 5; h++) c.setB(px, sy + h, pz, DARK_OAK_WOOD);
            }
        }
        c.setB(-3, sy + 1, -14, CRAFTING_TABLE);
        c.setB(-2, sy + 1, -14, ANVIL);
        c.setB(0, sy + 1, -14, ENCHANT_TABLE);
        c.setB(2, sy + 1, -14, CHEST);
        c.setB(3, sy + 1, -14, DISPENSER);
        c.setB(-3, sy + 1, -12, TNT);
        c.setB(3, sy + 1, -12, PISTON);
        buildSolidPyramidRoof(c, 0, -12, sy + 6, 5, 4, SPRUCE_PLANKS, GOLD, OAK_PLANKS);

        int cy = sy + 11, cz = -12;
        c.fillBox(-2, cy, cz - 2, 2, cy + 4, cz + 2, OAK_PLANKS);
        for (int x = -2; x <= 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                boolean onRim = Math.abs(x) == 2 || Math.abs(z - cz) == 2;
                boolean onGrid = !onRim && (x == 0 || z == cz);
                c.setB(x, cy + 4, z, onRim ? DARK_OAK_WOOD : (onGrid ? GOLD : CRAFTING_TABLE));
                if (onRim) c.setB(x, cy, z, DARK_OAK_WOOD);
            }
        }
        for (int px : new int[]{-2, 2}) {
            for (int pz : new int[]{cz - 2, cz + 2}) {
                for (int y = cy; y <= cy + 4; y++) c.setB(px, y, pz, DARK_OAK_WOOD);
            }
        }
        c.setB(0, cy + 2, cz + 2, CRAFTING_TABLE);
        c.setB(0, cy + 5, cz, GOLD);
        c.setB(0, cy + 6, cz, SHROOMLIGHT);
    }

    // =========================================================================
    // 6. FFA — TWIN MARBLE DROP TOWERS, 16×16 CHUNK DIORAMA & WINGS + SWORD
    // =========================================================================

    private static void buildFfa(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 16, 666, CALCITE, SMOOTH_QUARTZ, QUARTZ_BRICKS, QUARTZ_BRICKS, ANDESITE, STONE, DEEPSLATE, GOLD,
                (x, z, d, norm) -> {
                    double westCliff = 4.2 * Math.exp(-((x + 12) * (x + 12) + (z + 6) * (z + 6)) / 36.0);
                    double eastCliff = 4.2 * Math.exp(-((x - 12) * (x - 12) + (z + 6) * (z + 6)) / 36.0);
                    double backShelf = 2.4 * Math.exp(-(x * x + (z + 14) * (z + 14)) / 48.0);
                    return westCliff + eastCliff + backShelf;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                SMOOTH_QUARTZ, GOLD, QUARTZ_BRICKS, CALCITE,
                QUARTZ_PILLAR, PORTAL_GOLD, OCHRE_FROGLIGHT, GOLD
        ));

        int dy = BASE_Y + 1;
        c.fillBox(-7, dy - 3, -15, 7, dy, -3, DEEPSLATE_TILES);
        c.fillBox(-6, dy, -14, 6, dy, -4, SMOOTH_QUARTZ);
        for (int x = -6; x <= 6; x++) {
            c.setB(x, dy, -14, GOLD);
            c.setB(x, dy, -4, GOLD);
        }
        for (int z = -14; z <= -4; z++) {
            c.setB(-6, dy, z, GOLD);
            c.setB(6, dy, z, GOLD);
        }
        c.fillRing(0, dy, -9, 2.2, 3.3, DIAMOND);
        c.setB(0, dy, -9, OCHRE_FROGLIGHT);
        for (int[] p : new int[][]{{-4, -12}, {4, -12}, {-4, -6}, {4, -6}}) {
            c.setB(p[0], dy + 1, p[1], QUARTZ_PILLAR);
            c.setB(p[0], dy + 2, p[1], QUARTZ_PILLAR);
            c.setB(p[0], dy + 3, p[1], GOLD, SH_SLAB_BOT);
        }
        c.setB(-2, dy, -9, SLIME);
        c.setB(2, dy, -9, SLIME);

        // Twin Marble Elytra Drop Towers (-12, -7) & (+12, -7)
        for (int sx : new int[]{-12, 12}) {
            int ty = Math.max(BASE_Y + 3, getH.get(sx, -7));
            for (int h = -4; h <= 16; h++) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                        boolean onEdge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        if (!onEdge && h > 0 && h < 15) continue;
                        int blk = (h % 5 == 0) ? GOLD : (((h & 1) == 0) ? QUARTZ_PILLAR : SMOOTH_QUARTZ);
                        c.setB(sx + dx, ty + h, -7 + dz, blk);
                    }
                }
            }
            c.fillRing(sx, ty + 15, -7, 2.2, 3.6, SMOOTH_QUARTZ, SH_SLAB_TOP);
            c.setB(sx, ty + 16, -7, OCHRE_FROGLIGHT);
            for (int k = 1; k <= 4; k++) c.setB(sx, ty + 16 + k, -7, k == 4 ? DIAMOND : GOLD);
        }

        // Giant Glowing Wings + Upright Diamond Sword Sky Icon
        int iy = BASE_Y + 24, iz = -10;
        for (int h = -5; h <= 8; h++) {
            c.setB(0, iy + h, iz, h < -2 ? DARK_OAK_WOOD : DIAMOND);
            if (h >= -1 && h <= 6) {
                c.setB(-1, iy + h, iz, CYAN_GLASS);
                c.setB(1, iy + h, iz, CYAN_GLASS);
            }
        }
        c.fillBox(-3, iy - 2, iz, 3, iy - 2, iz, GOLD);
        c.setB(0, iy - 2, iz, OCHRE_FROGLIGHT);
        for (int side : new int[]{-1, 1}) {
            c.drawTube(side * 1.8, iy + 1, iz - 1, side * 6.5, iy + 5.5, iz - 2, side * 12.0, iy + 3.5, iz - 3, 1.05, 0.45, SMOOTH_QUARTZ, 18);
            c.drawTube(side * 2.2, iy - 0.5, iz - 1, side * 6.2, iy + 3.2, iz - 2, side * 10.5, iy + 1.0, iz - 3, 0.80, 0.35, GOLD, 16);
        }
    }

    // =========================================================================
    // 7. THE PIT — SUNLIT ROMAN COLOSSEUM, SUNKEN PIT, BANNERS & SKY-DOME
    // =========================================================================

    private static void buildPit(IslandCanvas c) {
        buildSculptedIslandBase(c, new BaseCfg(
                18, 17, 777, SANDSTONE, SMOOTH_SANDSTONE, SANDSTONE, TERRACOTTA, SANDSTONE, DEEPSLATE, STONE, GOLD,
                (x, z, d, norm) -> {
                    double dp = Math.hypot(x, z + 9);
                    double bowlRim = z < 1 ? Math.max(0.0, (dp - 5.5) * 0.58) : 0.0;
                    double pitDrop = -3.6 * Math.exp(-(dp * dp) / 24.0);
                    return bowlRim + pitDrop;
                }
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                CHISELED_SANDSTONE, GOLD, SMOOTH_SANDSTONE, SANDSTONE,
                SANDSTONE, PORTAL_AMBER, LANTERN, GOLD
        ));

        int pitY = BASE_Y - 3;
        c.fillCyl(0, pitY - 3, pitY, -8, 5.4, SMOOTH_SANDSTONE);
        c.fillBox(-4, pitY + 1, -12, 4, pitY + 8, -4, AIR);
        c.fillRing(0, pitY, -8, 3.8, 4.9, TERRACOTTA);
        c.fillRing(0, pitY, -8, 1.6, 2.6, GOLD);
        c.setB(0, pitY + 1, -8, CHISELED_SANDSTONE);
        c.setB(0, pitY + 2, -8, GOLD);
        c.setB(0, pitY + 3, -8, GLOWSTONE);

        // 3-Tier Semicircular Terraced Spectator Seating
        for (int tier = 0; tier < 3; tier++) {
            double rIn = 5.4 + tier * 2.0;
            double rOut = rIn + 1.9;
            int ty = BASE_Y + tier * 2;
            for (int deg = 175; deg <= 365; deg += 4) {
                double a = Math.toRadians(deg);
                for (double r = rIn; r <= rOut; r += 0.85) {
                    int px = (int) Math.round(Math.cos(a) * r);
                    int pz = (int) Math.round(-8.0 + Math.sin(a) * r);
                    if (pz > -1 || Math.hypot(px, pz) > 17.5) continue;
                    for (int fy = ty - 4; fy < ty; fy++) c.setB(px, fy, pz, SANDSTONE);
                    c.setB(px, ty, pz, (tier & 1) == 0 ? SMOOTH_SANDSTONE : CHISELED_SANDSTONE);
                    if (r < rIn + 0.9) {
                        int st = Math.abs(px) > Math.abs(pz + 8) ? (px < 0 ? SH_STAIR_W : SH_STAIR_E) : SH_STAIR_N;
                        c.setB(px, ty + 1, pz, SANDSTONE, st);
                    }
                }
            }
        }

        // 7 Tall Colosseum Perimeter Pillars, Banners & Braziers
        for (int i = 0; i < 7; i++) {
            double a = Math.toRadians(188.0 + i * 27.3);
            int px = (int) Math.round(Math.cos(a) * 11.4);
            int pz = (int) Math.round(-8.0 + Math.sin(a) * 11.4);
            int gy = BASE_Y + 5;
            for (int h = -5; h <= 6; h++) {
                c.setB(px, gy + h, pz, (h == 0 || h == 5) ? GOLD : CHISELED_SANDSTONE);
            }
            c.setB(px, gy + 7, pz, MAGMA);
            c.setB(px, gy + 8, pz, GLOWSTONE);
            int bx = (int) Math.round(Math.cos(a) * 10.2);
            int bz = (int) Math.round(-8.0 + Math.sin(a) * 10.2);
            for (int k = 1; k <= 4; k++) {
                c.setB(bx, gy + 5 - k, bz, ((i + k) & 1) == 0 ? RED_WOOL : ORANGE_WOOL);
            }
        }

        // Sky-Dome Golden Drop Ring hovering high over the Pit
        int dy = BASE_Y + 19;
        c.fillRing(0, dy, -8, 4.5, 5.6, GOLD);
        c.fillRing(0, dy, -8, 3.6, 4.5, GOLD_GLASS);
    }

    // =========================================================================
    // 8. ADVANCEMENT HUNTERS — EXPLORER LIBRARY & FLOATING GOLDEN TROPHY
    // =========================================================================

    private static void buildAdvancementHunters(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 16, 888, GRASS, MOSS, DIRT, PRISMARINE, STONE_BRICKS, DARK_PRISMARINE, DEEPSLATE, EMERALD,
                (x, z, d, norm) -> 3.8 * Math.exp(-(x * x + (z + 10) * (z + 10)) / 56.0) + (Math.abs(x) > 9 && z < 3 ? 2.6 : 0.0)
        ));
        buildRequiredFrontZone(c, new FrontPalette(
                PRISMARINE_BRICKS, EMERALD, PRISMARINE_BRICKS, SMOOTH_QUARTZ,
                DARK_PRISMARINE, PORTAL_EMERALD, VERDANT_FROGLIGHT, EMERALD
        ));

        int ly = BASE_Y + 3, lz = -10;
        c.fillCyl(0, ly - 4, ly, lz, 7.6, DARK_PRISMARINE);
        c.fillCyl(0, ly, ly, lz, 6.8, OAK_PLANKS);
        c.fillRing(0, ly, lz, 5.0, 6.8, PRISMARINE_BRICKS);
        c.fillRing(0, ly, lz, 2.0, 3.0, EMERALD);
        for (int s = 0; s < 3; s++) {
            c.fillBox(-2, BASE_Y + 1 + s, -2 - s, 2, BASE_Y + 1 + s, -2 - s, PRISMARINE_BRICKS, SH_STAIR_N);
        }

        for (int deg = 185; deg <= 355; deg += 17) {
            double a = Math.toRadians(deg);
            int bx = (int) Math.round(Math.cos(a) * 7.2);
            int bz = (int) Math.round(lz + Math.sin(a) * 7.2);
            boolean isCol = (deg % 34 == 15);
            for (int h = 1; h <= 7; h++) {
                int blk = isCol ? (h == 7 ? VERDANT_FROGLIGHT : PRISMARINE_BRICKS)
                        : (h == 1 || h == 7 ? DARK_PRISMARINE : BOOKSHELF);
                c.setB(bx, ly + h, bz, blk);
            }
        }
        for (int side : new int[]{-1, 1}) {
            c.drawTube(side * 7.2, ly + 7, lz, side * 4.2, ly + 12.5, lz, 0, ly + 14.0, lz, 0.8, 0.65, DARK_PRISMARINE, 16);
        }
        c.drawTube(0, ly + 7, lz - 7.2, 0, ly + 12.5, lz - 3.6, 0, ly + 14.0, lz, 0.8, 0.65, PRISMARINE_BRICKS, 16);
        c.setB(0, ly + 15, lz, VERDANT_FROGLIGHT);

        c.setB(0, ly + 1, lz, ENCHANT_TABLE);
        for (int sx : new int[]{-4, 4}) {
            c.fillBox(sx - 1, ly + 1, lz - 2, sx + 1, ly + 1, lz + 2, OAK_PLANKS, SH_SLAB_BOT);
            c.setB(sx, ly + 2, lz, LECTERN);
            c.setB(sx, ly + 1, lz - 2, BOOKSHELF);
            c.setB(sx, ly + 2, lz - 2, BOOKSHELF);
            c.setB(sx, ly + 3, lz - 2, LANTERN);
        }
        buildTree(c, -12, getH.get(-12, 0) + 1, 0, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 6, 3.0, 811);
        buildTree(c, 12, getH.get(12, 0) + 1, 0, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 6, 3.0, 822);

        // Floating Giant Golden Trophy Chalice & Spinning Compass Needle Ring
        int ty = BASE_Y + 23, tz = lz;
        c.fillCyl(0, ty - 3, ty - 2, tz, 2.2, GOLD);
        c.fillBox(0, ty - 1, tz, 0, ty + 1, tz, GOLD);
        c.fillRing(0, ty + 2, tz, 0.5, 2.5, GOLD);
        c.fillRing(0, ty + 3, tz, 1.5, 3.2, GOLD);
        c.fillRing(0, ty + 4, tz, 2.0, 3.6, GOLD);
        c.fillRing(0, ty + 5, tz, 2.2, 3.7, EMERALD);
        c.setB(0, ty + 4, tz, VERDANT_FROGLIGHT);
        for (int side : new int[]{-1, 1}) {
            c.drawTube(side * 3.4, ty + 4.5, tz, side * 5.6, ty + 3.5, tz, side * 2.5, ty + 1.2, tz, 0.55, 0.45, GOLD, 12);
        }
        c.drawLine3D(0, ty + 8, tz - 3.5, 0, ty + 8, tz + 3.5, 0.5, REDSTONE_BLOCK);
        c.drawLine3D(-3.5, ty + 8, tz, 3.5, ty + 8, tz, 0.45, DIAMOND);
    }

    // =========================================================================
    // 9. MANHUNT — TRI-DIMENSIONAL OVERWORLD + NETHER + END STRONGHOLD
    // =========================================================================

    private static void buildManhunt(IslandCanvas c) {
        HeightLookup getH = buildSculptedIslandBase(c, new BaseCfg(
                18, 17, 999, GRASS, MOSS, DIRT, STONE, STONE_BRICKS, DEEPSLATE, OBSIDIAN, CRYING_OBSIDIAN,
                (x, z, d, norm) -> {
                    double netherSpire = 5.0 * Math.exp(-((x + 11) * (x + 11) + (z + 9) * (z + 9)) / 36.0);
                    double endSpire = 5.0 * Math.exp(-((x - 11) * (x - 11) + (z + 9) * (z + 9)) / 36.0);
                    double overworldHillL = 2.8 * Math.exp(-((x + 11) * (x + 11) + (z - 5) * (z - 5)) / 30.0);
                    double overworldHillR = 2.6 * Math.exp(-((x - 11) * (x - 11) + (z - 5) * (z - 5)) / 30.0);
                    double dais = 3.0 * Math.exp(-(x * x + (z + 10) * (z + 10)) / 36.0);
                    return netherSpire + endSpire + overworldHillL + overworldHillR + dais;
                }
        ));

        // Paint all 3 dimensions across terrain
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 16; z++) {
                if (Math.hypot(x, z) > 18.0 || (Math.abs(x) <= 5 && z >= -2)) continue;
                int gy = getH.get(x, z);
                if (z < -2 && x < -2) {
                    int top = hash2(x, z, 901) < 0.50 ? NETHERRACK : (hash2(x, z, 903) < 0.22 ? MAGMA : POLISHED_BLACKSTONE);
                    c.setB(x, gy, z, top);
                    c.setB(x, gy - 1, z, NETHERRACK);
                } else if (z < -2 && x > 2) {
                    c.setB(x, gy, z, hash2(x, z, 902) < 0.55 ? END_STONE : END_STONE_BRICKS);
                    c.setB(x, gy - 1, z, END_STONE);
                } else if (z >= -2 && Math.hypot(x, z - 8) > 6.0) {
                    int b = c.getB(x, gy, z);
                    if ((b == GRASS || b == MOSS) && hash2(x, z, 904) < 0.14) {
                        c.setB(x, gy + 1, z, hash2(x, z, 905) < 0.65 ? TALL_GRASS : FLOWER_GOLD);
                    }
                }
            }
        }

        buildRequiredFrontZone(c, new FrontPalette(
                STONE_BRICKS, CRYING_OBSIDIAN, STONE_BRICKS, MOSSY_STONE_BRICKS,
                POLISHED_BLACKSTONE, PORTAL_ENDER, SOUL_LANTERN, CRYING_OBSIDIAN
        ));
        for (int h = 1; h <= 8; h++) {
            c.setB(-4, BASE_Y + h, 0, h <= 2 ? MOSSY_STONE_BRICKS : (((h & 1) == 0) ? CRYING_OBSIDIAN : RED_NETHER_BRICKS));
            c.setB(4, BASE_Y + h, 0, h <= 2 ? MOSSY_STONE_BRICKS : (((h & 1) == 0) ? END_STONE_BRICKS : OBSIDIAN));
        }

        // Dimension 1 (Front Flanks): Overworld Speedrun Start + Ruined Nether Portal
        int owL = getH.get(-11, 5);
        buildTree(c, -12, owL + 1, 5, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 5, 2.4, 915);
        c.setB(-9, getH.get(-9, 6) + 1, 6, CRAFTING_TABLE);
        c.setB(-8, getH.get(-8, 6) + 1, 6, CHEST);
        c.setB(-9, getH.get(-9, 5) + 1, 5, LANTERN);

        int owR = getH.get(11, 4);
        buildTree(c, 13, getH.get(13, 6) + 1, 6, OAK_WOOD, OAK_LEAVES, AZALEA_LEAVES, 4, 2.1, 925);
        for (int dx = -1; dx <= 2; dx++) c.setB(10 + dx, owR, 3, OBSIDIAN);
        for (int h = 1; h <= 4; h++) {
            c.setB(9, owR + h, 3, h == 3 ? CRYING_OBSIDIAN : OBSIDIAN);
            c.setB(12, owR + h, 3, OBSIDIAN);
            if (h <= 3) {
                // Safe glowing purple stained glass (NEVER real Nether Portal block!)
                c.setB(10, owR + h, 3, DECOR_NETHER_GLASS);
                c.setB(11, owR + h, 3, DECOR_NETHER_GLASS);
            }
        }
        c.setB(10, owR + 4, 3, OBSIDIAN);
        c.setB(11, owR + 4, 3, CRYING_OBSIDIAN);
        c.setB(10, owR + 1, 4, GOLD);

        // Central Rear: Stronghold End Portal Room (0, BASE_Y + 3, -10)
        int ey = BASE_Y + 3;
        c.fillBox(-5, ey - 4, -15, 5, ey, -5, STONE_BRICKS);
        for (int s = 0; s < 3; s++) {
            c.fillBox(-2, BASE_Y + 1 + s, -2 - s, 2, BASE_Y + 1 + s, -2 - s, MOSSY_STONE_BRICKS, SH_STAIR_N);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean onEdge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean isCorner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (isCorner) continue;
                if (onEdge) {
                    c.setB(dx, ey + 1, -10 + dz, END_PORTAL_FRAME);
                } else {
                    // Safe glowing dark-cyan glass over Sea Lantern (NEVER real End Portal block!)
                    c.setB(dx, ey, -10 + dz, SEA_LANTERN);
                    c.setB(dx, ey + 1, -10 + dz, DECOR_END_FLOOR);
                }
            }
        }
        for (int sx : new int[]{-5, 5}) {
            for (int h = 1; h <= 9; h++) {
                c.setB(sx, ey + h, -14, h % 3 == 0 ? CRACKED_STONE_BRICKS : MOSSY_STONE_BRICKS);
            }
        }
        c.drawTube(-5, ey + 9, -14, 0, ey + 13.5, -14, 5, ey + 9, -14, 0.85, 0.85, STONE_BRICKS, 16);

        // Dimension 2 (Back-Left -11, -9): Nether Fortress Blaze Turret & Eternal Soul Fire
        int ny = Math.max(BASE_Y + 4, getH.get(-11, -9));
        for (int h = -4; h <= 10; h++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) == 2 || Math.abs(dz) == 2 || h <= 0 || h == 9) {
                        c.setB(-11 + dx, ny + h, -9 + dz, h == 5 ? CRYING_OBSIDIAN : RED_NETHER_BRICKS);
                    }
                }
            }
        }
        c.setB(-11, ny + 10, -9, MAGMA);
        c.setB(-11, ny + 11, -9, SHROOMLIGHT);
        c.setB(-9, ny, -7, SOUL_SOIL);
        c.setB(-9, ny + 1, -7, SOUL_FIRE);

        // Dimension 3 (Back-Right +11, -9): End Obsidian Dragon Pillar & Crystal Cage
        int dy = Math.max(BASE_Y + 4, getH.get(11, -9));
        c.fillCyl(11, dy - 4, dy + 13, -9, 2.2, OBSIDIAN);
        c.setB(11, dy + 14, -9, BEDROCK);
        c.setB(11, dy + 15, -9, PEARLESCENT_FROGLIGHT);
        for (int[] bar : new int[][]{{9, -9}, {13, -9}, {11, -7}, {11, -11}}) {
            for (int h = 14; h <= 17; h++) c.setB(bar[0], dy + h, bar[1], IRON_BARS);
        }

        // Giant Grounded Tracking Compass Beacon atop Stronghold Arch (0, ey + 17, -14)
        int cy = ey + 17, cz = -14;
        c.setB(0, ey + 12, cz, IRON);
        c.setB(0, ey + 13, cz, IRON);
        for (int deg = 0; deg < 360; deg += 12) {
            double a = Math.toRadians(deg);
            int px = (int) Math.round(Math.cos(a) * 4.2);
            int py = (int) Math.round(cy + Math.sin(a) * 4.2);
            c.setB(px, py, cz, deg % 90 == 0 ? GOLD : IRON);
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy2 = -3; dy2 <= 3; dy2++) {
                if (Math.hypot(dx, dy2) <= 3.3) c.setB(dx, cy + dy2, cz - 1, POLISHED_BLACKSTONE);
            }
        }
        c.drawLine3D(-2, cy - 2, cz, 2.5, cy + 2.5, cz, 0.58, REDSTONE_BLOCK);
        c.setB(0, cy, cz + 1, BEACON_CORE);
    }

    // =========================================================================
    // SHARED ARCHITECTURAL BUILDERS (TREES & SOLID PYRAMID ROOFS)
    // =========================================================================

    private static void buildTree(IslandCanvas c, int bx, int by, int bz,
                                  int woodBlk, int leafA, int leafB, int h, double spread, int seed) {
        c.setB(bx, by - 1, bz, woodBlk);
        for (int[] r : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (hash2(bx + r[0], bz + r[1], seed) < 0.72) {
                c.setB(bx + r[0], by, bz + r[1], woodBlk);
                c.setB(bx + r[0], by - 1, bz + r[1], woodBlk);
            }
        }
        for (int y = 0; y <= h; y++) c.setB(bx, by + y, bz, woodBlk);

        int[] dys = {-1, 0, 1, 2};
        double[] rads = {Math.max(1.8, spread * 0.92), Math.max(2.0, spread), Math.max(1.5, spread * 0.76), Math.max(1.0, spread * 0.45)};
        for (int i = 0; i < dys.length; i++) {
            int dy = dys[i];
            double r = rads[i];
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    double trim = (Math.abs(dx) == ir && Math.abs(dz) == ir && hash3(bx + dx, by + h + dy, bz + dz, seed) < 0.55) ? 0.55 : 0.0;
                    if (d + trim <= r + 0.12) {
                        int wx = bx + dx, wy = by + h + dy, wz = bz + dz;
                        if (c.getB(wx, wy, wz) == AIR) {
                            c.setB(wx, wy, wz, hash3(wx, wy, wz, seed + 7) < 0.36 ? leafB : leafA);
                        }
                    }
                }
            }
        }
    }

    private static void buildSolidPyramidRoof(IslandCanvas c, int cx, int cz, int yBase,
                                              int halfW, int halfD, int stairBlk, int trimBlk, int coreBlk) {
        int steps = Math.min(halfW, halfD);
        for (int s = 0; s <= steps; s++) {
            int y = yBase + s;
            int x0 = cx - (halfW - s), x1 = cx + (halfW - s);
            int z0 = cz - (halfD - s), z1 = cz + (halfD - s);
            if (x0 + 1 <= x1 - 1 && z0 + 1 <= z1 - 1) {
                c.fillBox(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, coreBlk);
            }
            for (int x = x0; x <= x1; x++) {
                boolean corner = (x == x0 || x == x1);
                c.setB(x, y, z0, corner ? trimBlk : stairBlk, corner ? SH_FULL : SH_STAIR_S);
                c.setB(x, y, z1, corner ? trimBlk : stairBlk, corner ? SH_FULL : SH_STAIR_N);
            }
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                c.setB(x0, y, z, stairBlk, SH_STAIR_E);
                c.setB(x1, y, z, stairBlk, SH_STAIR_W);
            }
        }
        int topY = yBase + steps + 1;
        int rx0 = cx - (halfW - steps), rx1 = cx + (halfW - steps);
        int rz0 = cz - (halfD - steps), rz1 = cz + (halfD - steps);
        c.fillBox(rx0, topY, rz0, rx1, topY, rz1, trimBlk, SH_SLAB_BOT);
    }

    // =========================================================================
    // LOCAL VOXEL CANVAS + LOSSLESS 90° FLUSH TO MINECRAFT 26.3 SERVERLEVEL
    // =========================================================================

    private static final class IslandCanvas {
        private final int[] data = new int[SIZE_X * SIZE_Y * SIZE_Z];

        private static int idx(int x, int y, int z) {
            return ((y - MIN_Y) * SIZE_Z + (z - MIN_Z)) * SIZE_X + (x - MIN_X);
        }

        private static boolean inBounds(int x, int y, int z) {
            return x >= MIN_X && x <= MAX_X && y >= MIN_Y && y <= MAX_Y && z >= MIN_Z && z <= MAX_Z;
        }

        void setB(int x, int y, int z, int blk) {
            setB(x, y, z, blk, SH_FULL);
        }

        void setB(int x, int y, int z, int blk, int shp) {
            if (!inBounds(x, y, z)) return;
            data[idx(x, y, z)] = (blk == AIR) ? 0 : ((shp << 8) | blk);
        }

        int getB(int x, int y, int z) {
            if (!inBounds(x, y, z)) return AIR;
            return data[idx(x, y, z)] & 0xFF;
        }

        void fillBox(int x0, int y0, int z0, int x1, int y1, int z1, int blk) {
            fillBox(x0, y0, z0, x1, y1, z1, blk, SH_FULL);
        }

        void fillBox(int x0, int y0, int z0, int x1, int y1, int z1, int blk, int shp) {
            int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
            int ay = Math.min(y0, y1), by = Math.max(y0, y1);
            int az = Math.min(z0, z1), bz = Math.max(z0, z1);
            for (int y = ay; y <= by; y++) {
                for (int z = az; z <= bz; z++) {
                    for (int x = ax; x <= bx; x++) {
                        setB(x, y, z, blk, shp);
                    }
                }
            }
        }

        void fillCyl(int cx, int y0, int y1, int cz, double r, int blk) {
            int ir = (int) Math.ceil(r);
            double lim = r * r + 0.25;
            for (int y = y0; y <= y1; y++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    for (int dx = -ir; dx <= ir; dx++) {
                        if (dx * dx + dz * dz <= lim) setB(cx + dx, y, cz + dz, blk);
                    }
                }
            }
        }

        void fillRing(int cx, int y, int cz, double rIn, double rOut, int blk) {
            fillRing(cx, y, cz, rIn, rOut, blk, SH_FULL);
        }

        void fillRing(int cx, int y, int cz, double rIn, double rOut, int blk, int shp) {
            int ir = (int) Math.ceil(rOut);
            for (int dz = -ir; dz <= ir; dz++) {
                for (int dx = -ir; dx <= ir; dx++) {
                    double d = Math.hypot(dx, dz);
                    if (d >= rIn && d <= rOut) setB(cx + dx, y, cz + dz, blk, shp);
                }
            }
        }

        void drawTube(double x0, double y0, double z0, double cx, double cy, double cz,
                      double x1, double y1, double z1, double r0, double r1, int blk, int steps) {
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double u = 1.0 - t;
                double px = u * u * x0 + 2 * u * t * cx + t * t * x1;
                double py = u * u * y0 + 2 * u * t * cy + t * t * y1;
                double pz = u * u * z0 + 2 * u * t * cz + t * t * z1;
                double rad = r0 + (r1 - r0) * t;
                int ir = (int) Math.ceil(rad);
                double lim = rad * rad + 0.22;
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dy = -ir; dy <= ir; dy++) {
                        for (int dz = -ir; dz <= ir; dz++) {
                            if (dx * dx + dy * dy + dz * dz <= lim) {
                                setB((int) Math.round(px + dx), (int) Math.round(py + dy), (int) Math.round(pz + dz), blk);
                            }
                        }
                    }
                }
            }
        }

        void drawLine3D(double x0, double y0, double z0, double x1, double y1, double z1, double r, int blk) {
            int steps = Math.max(4, (int) Math.ceil(Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)) * 2.2));
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double px = x0 + (x1 - x0) * t;
                double py = y0 + (y1 - y0) * t;
                double pz = z0 + (z1 - z0) * t;
                if (r <= 0.55) {
                    setB((int) Math.round(px), (int) Math.round(py), (int) Math.round(pz), blk);
                } else {
                    int ir = (int) Math.ceil(r);
                    double lim = r * r + 0.2;
                    for (int dx = -ir; dx <= ir; dx++) {
                        for (int dy = -ir; dy <= ir; dy++) {
                            for (int dz = -ir; dz <= ir; dz++) {
                                if (dx * dx + dy * dy + dz * dz <= lim) {
                                    setB((int) Math.round(px + dx), (int) Math.round(py + dy), (int) Math.round(pz + dz), blk);
                                }
                            }
                        }
                    }
                }
            }
        }

        void flush(ServerLevel level, BlockPos center, int rot, Set<Long> dirty) {
            List<BlockPos> shapeUpdatePositions = new ArrayList<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            // Pass 1: Place every non-air block cleanly with UPDATE_KNOWN_SHAPE (zero physics/redstone storms!)
            for (int y = MIN_Y; y <= MAX_Y; y++) {
                int dy = y - BASE_Y;
                int wy = center.getY() + dy;
                if (wy < level.getMinY() || wy >= level.getMaxY()) continue;
                for (int z = MIN_Z; z <= MAX_Z; z++) {
                    for (int x = MIN_X; x <= MAX_X; x++) {
                        int raw = data[idx(x, y, z)];
                        if (raw == 0) continue;
                        int blk = raw & 0xFF;
                        int shp = raw >>> 8;
                        int wxOff, wzOff;
                        switch (rot) {
                            case 0 -> { wxOff = x; wzOff = z; }
                            case 1 -> { wxOff = -z; wzOff = x; }
                            case 2 -> { wxOff = -x; wzOff = -z; }
                            default -> { wxOff = z; wzOff = -x; }
                        }
                        cursor.set(center.getX() + wxOff, wy, center.getZ() + wzOff);
                        BlockState state = resolveState(blk, shp, rot, x, y, z);
                        if (!level.getBlockState(cursor).equals(state)) {
                            level.setBlock(cursor, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                        Block b = state.getBlock();
                        if (b instanceof WallBlock || b instanceof FenceBlock || b instanceof IronBarsBlock
                                || b instanceof CrossCollisionBlock || b instanceof StairBlock || b instanceof ChestBlock) {
                            shapeUpdatePositions.add(cursor.immutable());
                        }
                    }
                }
            }

            // Pass 2: Snap neighbor shapes (walls, fences, iron bars, corner stairs, chests) without firing redstone!
            for (BlockPos pos : shapeUpdatePositions) {
                BlockState cur = level.getBlockState(pos);
                BlockState updated = Block.updateFromNeighbourShapes(cur, level, pos);
                if (!updated.equals(cur)) {
                    level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }

        private BlockState resolveState(int blk, int shp, int rot, int lx, int ly, int lz) {
            if (shp == SH_SLAB_BOT || shp == SH_SLAB_TOP) {
                Block slab = toSlab(blk);
                BlockState st = slab.defaultBlockState();
                if (st.hasProperty(SlabBlock.TYPE)) {
                    st = st.setValue(SlabBlock.TYPE, shp == SH_SLAB_TOP ? SlabType.TOP : SlabType.BOTTOM);
                }
                return st;
            }
            if (shp >= SH_STAIR_N && shp <= SH_USTAIR_W) {
                Block stair = toStair(blk);
                boolean top = shp >= SH_USTAIR_N;
                Direction localDir = switch (top ? shp - 4 : shp) {
                    case SH_STAIR_N -> Direction.NORTH;
                    case SH_STAIR_S -> Direction.SOUTH;
                    case SH_STAIR_E -> Direction.EAST;
                    default -> Direction.WEST;
                };
                BlockState st = stair.defaultBlockState();
                if (st.hasProperty(StairBlock.FACING)) {
                    st = st.setValue(StairBlock.FACING, rotateDir(localDir, rot));
                }
                if (st.hasProperty(StairBlock.HALF)) {
                    st = st.setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
                }
                return st;
            }
            if (shp == SH_WALL) {
                return toWall(blk).defaultBlockState();
            }
            if (shp == SH_FENCE) {
                return toFence(blk).defaultBlockState();
            }

            // Full / special decorative blocks
            BlockState st = toFullBlock(blk).defaultBlockState();
            if (st.hasProperty(LeavesBlock.PERSISTENT)) {
                st = st.setValue(LeavesBlock.PERSISTENT, true);
            }
            if (st.hasProperty(LanternBlock.HANGING)) {
                boolean belowAir = getB(lx, ly - 1, lz) == AIR;
                boolean aboveSolid = getB(lx, ly + 1, lz) != AIR;
                st = st.setValue(LanternBlock.HANGING, belowAir && aboveSolid);
            }
            if (blk == END_PORTAL_FRAME && st.hasProperty(EndPortalFrameBlock.HAS_EYE)) {
                st = st.setValue(EndPortalFrameBlock.HAS_EYE, true);
                if (st.hasProperty(EndPortalFrameBlock.FACING)) {
                    Direction inward = (Math.abs(lx) > Math.abs(lz + 10))
                            ? (lx < 0 ? Direction.EAST : Direction.WEST)
                            : (lz < -10 ? Direction.SOUTH : Direction.NORTH);
                    st = st.setValue(EndPortalFrameBlock.FACING, rotateDir(inward, rot));
                }
            }
            if ((blk == PLAYER_HEAD || blk == CREEPER_FACE) && st.hasProperty(SkullBlock.ROTATION)) {
                // SkullBlock rotation: 0=South (+Z), 4=West (-X), 8=North (-Z), 12=East (+X)
                int skullRot = (rot * 4) & 15;
                st = st.setValue(SkullBlock.ROTATION, skullRot);
            }
            if ((blk == PISTON || blk == DISPENSER) && st.hasProperty(DirectionalBlock.FACING)) {
                st = st.setValue(DirectionalBlock.FACING, rotateDir(Direction.EAST, rot));
            }
            if ((blk == PUMPKIN || blk == LECTERN) && st.hasProperty(HorizontalDirectionalBlock.FACING)) {
                st = st.setValue(HorizontalDirectionalBlock.FACING, rotateDir(Direction.SOUTH, rot));
            }
            return st;
        }
    }

    // =========================================================================
    // COMPLETE BLOCK & ARCHITECTURAL VARIANT MAPPING (MC 26.3)
    // =========================================================================

    private static Block toFullBlock(int blk) {
        return switch (blk) {
            case DEEPSLATE -> Blocks.DEEPSLATE;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICKS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILES;
            case BLACKSTONE -> Blocks.BLACKSTONE;
            case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            case OBSIDIAN -> Blocks.OBSIDIAN;
            case CRYING_OBSIDIAN -> Blocks.CRYING_OBSIDIAN;
            case BEDROCK -> Blocks.BEDROCK;
            case MAGMA -> Blocks.MAGMA_BLOCK;
            case TUFF -> Blocks.TUFF;
            case COBBLE -> Blocks.COBBLESTONE;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE;
            case ANDESITE -> Blocks.ANDESITE;
            case STONE -> Blocks.STONE;
            case STONE_BRICKS -> Blocks.STONE_BRICKS;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICKS;
            case CRACKED_STONE_BRICKS -> Blocks.CRACKED_STONE_BRICKS;
            case CALCITE -> Blocks.CALCITE;
            case SMOOTH_QUARTZ -> Blocks.SMOOTH_QUARTZ;
            case QUARTZ_BRICKS -> Blocks.QUARTZ_BRICKS;
            case QUARTZ_PILLAR -> Blocks.QUARTZ_PILLAR;
            case SANDSTONE -> Blocks.SANDSTONE;
            case SMOOTH_SANDSTONE -> Blocks.SMOOTH_SANDSTONE;
            case CHISELED_SANDSTONE -> Blocks.CHISELED_SANDSTONE;
            case TERRACOTTA -> Blocks.TERRACOTTA;
            case DIRT -> Blocks.DIRT;
            case COARSE_DIRT -> Blocks.COARSE_DIRT;
            case GRASS -> Blocks.GRASS_BLOCK;
            case MOSS -> Blocks.MOSS_BLOCK;
            case OAK_WOOD -> Blocks.OAK_WOOD;
            case DARK_OAK_WOOD -> Blocks.DARK_OAK_WOOD;
            case OAK_PLANKS -> Blocks.OAK_PLANKS;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_PLANKS;
            case DARK_OAK_PLANKS -> Blocks.DARK_OAK_PLANKS;
            case OAK_LEAVES -> Blocks.OAK_LEAVES;
            case AZALEA_LEAVES -> Blocks.AZALEA_LEAVES;
            case TALL_GRASS -> Blocks.SHORT_GRASS;
            case FLOWER_GOLD -> Blocks.DANDELION;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICKS;
            case NETHERRACK -> Blocks.NETHERRACK;
            case END_STONE -> Blocks.END_STONE;
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICKS;
            case PURPUR_BLOCK -> Blocks.PURPUR_BLOCK;
            case PRISMARINE -> Blocks.PRISMARINE;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICKS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE;
            case BOOKSHELF -> Blocks.BOOKSHELF;
            case LECTERN -> Blocks.LECTERN;
            case ENCHANT_TABLE -> Blocks.ENCHANTING_TABLE;
            case END_PORTAL_FRAME -> Blocks.END_PORTAL_FRAME;
            case WHITE_WOOL -> Blocks.WOOL.white();
            case RED_WOOL -> Blocks.WOOL.red();
            case BLUE_WOOL -> Blocks.WOOL.blue();
            case ORANGE_WOOL -> Blocks.WOOL.orange();
            case CYAN_WOOL -> Blocks.WOOL.cyan();
            case GOLD -> Blocks.GOLD_BLOCK;
            case IRON -> Blocks.IRON_BLOCK;
            case DIAMOND -> Blocks.DIAMOND_BLOCK;
            case EMERALD -> Blocks.EMERALD_BLOCK;
            case REDSTONE_BLOCK -> Blocks.REDSTONE_BLOCK;
            case SAFE_REDSTONE_DECOR -> Blocks.NETHER_WART_BLOCK;
            case SEA_LANTERN, LAUNCH_CORE, BEACON_CORE -> Blocks.SEA_LANTERN;
            case GLOWSTONE -> Blocks.GLOWSTONE;
            case SHROOMLIGHT -> Blocks.SHROOMLIGHT;
            case OCHRE_FROGLIGHT -> Blocks.OCHRE_FROGLIGHT;
            case VERDANT_FROGLIGHT -> Blocks.VERDANT_FROGLIGHT;
            case PEARLESCENT_FROGLIGHT -> Blocks.PEARLESCENT_FROGLIGHT;
            case LANTERN -> Blocks.LANTERN;
            case SOUL_LANTERN -> Blocks.SOUL_LANTERN;
            case SOUL_FIRE -> Blocks.SOUL_FIRE;
            case SOUL_SOIL -> Blocks.SOUL_SOIL;
            case IRON_BARS -> Blocks.IRON_BARS;
            case SLIME -> Blocks.SLIME_BLOCK;
            case CHEST -> Blocks.CHEST;
            case BARREL -> Blocks.BARREL;
            case ANVIL -> Blocks.ANVIL;
            // Glowing Portal Threshold Glass (walk-in interior above stays open AIR!)
            case PORTAL_CYAN, CYAN_GLASS -> Blocks.STAINED_GLASS.cyan();
            case PORTAL_RED -> Blocks.STAINED_GLASS.red();
            case PORTAL_AQUA -> Blocks.STAINED_GLASS.lightBlue();
            case PORTAL_PURPLE, DECOR_NETHER_GLASS -> Blocks.STAINED_GLASS.purple();
            case PORTAL_ORANGE, PORTAL_AMBER -> Blocks.STAINED_GLASS.orange();
            case PORTAL_GOLD, GOLD_GLASS -> Blocks.STAINED_GLASS.yellow();
            case PORTAL_EMERALD -> Blocks.STAINED_GLASS.lime();
            case PORTAL_ENDER, DECOR_END_FLOOR -> Blocks.STAINED_GLASS.cyan();
            case TARGET_BLOCK -> Blocks.TARGET;
            case HAY_BALE -> Blocks.HAY_BLOCK;
            case TNT -> Blocks.TNT;
            case CRAFTING_TABLE -> Blocks.CRAFTING_TABLE;
            case PISTON -> Blocks.PISTON;
            case DISPENSER -> Blocks.DISPENSER;
            case PUMPKIN -> Blocks.JACK_O_LANTERN;
            case MELON -> Blocks.MELON;
            case CAKE -> Blocks.CAKE;
            case CREEPER_BODY -> Blocks.CONCRETE.lime();
            case CREEPER_FACE -> Blocks.CREEPER_HEAD;
            case PLAYER_STEVE -> Blocks.CONCRETE.cyan();
            case PLAYER_ALEX -> Blocks.WOOL.lime();
            case PLAYER_KNIGHT -> Blocks.CONCRETE.red();
            case PLAYER_GOLD -> Blocks.GOLD_BLOCK;
            case PLAYER_HEAD -> Blocks.PLAYER_HEAD;
            default -> Blocks.STONE_BRICKS;
        };
    }

    private static Block toSlab(int blk) {
        return switch (blk) {
            case STONE_BRICKS -> Blocks.STONE_BRICK_SLAB;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICK_SLAB;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_SLAB;
            case QUARTZ_BRICKS, SMOOTH_QUARTZ, QUARTZ_PILLAR -> Blocks.SMOOTH_QUARTZ_SLAB;
            case PURPUR_BLOCK -> Blocks.PURPUR_SLAB;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_SLAB;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_SLAB;
            case SANDSTONE, CHISELED_SANDSTONE -> Blocks.SANDSTONE_SLAB;
            case SMOOTH_SANDSTONE -> Blocks.SMOOTH_SANDSTONE_SLAB;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_SLAB;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_SLAB;
            case POLISHED_BLACKSTONE, CRYING_OBSIDIAN -> Blocks.POLISHED_BLACKSTONE_BRICK_SLAB;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_SLAB;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_SLAB;
            case DARK_OAK_PLANKS, DARK_OAK_WOOD -> Blocks.DARK_OAK_SLAB;
            case RED_WOOL -> Blocks.WOOL_SLAB.red();
            case ORANGE_WOOL -> Blocks.WOOL_SLAB.orange();
            case GOLD -> Blocks.SMOOTH_SANDSTONE_SLAB;
            case DIAMOND -> Blocks.PRISMARINE_BRICK_SLAB;
            case EMERALD -> Blocks.WARPED_SLAB;
            default -> Blocks.STONE_BRICK_SLAB;
        };
    }

    private static Block toStair(int blk) {
        return switch (blk) {
            case STONE_BRICKS -> Blocks.STONE_BRICK_STAIRS;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICK_STAIRS;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_STAIRS;
            case QUARTZ_BRICKS, SMOOTH_QUARTZ, QUARTZ_PILLAR -> Blocks.SMOOTH_QUARTZ_STAIRS;
            case PURPUR_BLOCK -> Blocks.PURPUR_STAIRS;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_STAIRS;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_STAIRS;
            case SANDSTONE, CHISELED_SANDSTONE -> Blocks.SANDSTONE_STAIRS;
            case SMOOTH_SANDSTONE -> Blocks.SMOOTH_SANDSTONE_STAIRS;
            case PRISMARINE_BRICKS -> Blocks.PRISMARINE_BRICK_STAIRS;
            case DARK_PRISMARINE -> Blocks.DARK_PRISMARINE_STAIRS;
            case POLISHED_BLACKSTONE, CRYING_OBSIDIAN -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS;
            case OAK_PLANKS, OAK_WOOD -> Blocks.OAK_STAIRS;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_STAIRS;
            case DARK_OAK_PLANKS, DARK_OAK_WOOD -> Blocks.DARK_OAK_STAIRS;
            case ORANGE_WOOL -> Blocks.WOOL_STAIRS.orange();
            case GOLD -> Blocks.SMOOTH_SANDSTONE_STAIRS;
            case DIAMOND -> Blocks.PRISMARINE_BRICK_STAIRS;
            case EMERALD -> Blocks.WARPED_STAIRS;
            default -> Blocks.STONE_BRICK_STAIRS;
        };
    }

    private static Block toWall(int blk) {
        return switch (blk) {
            case STONE_BRICKS -> Blocks.STONE_BRICK_WALL;
            case MOSSY_STONE_BRICKS -> Blocks.MOSSY_STONE_BRICK_WALL;
            case RED_NETHER_BRICKS -> Blocks.RED_NETHER_BRICK_WALL;
            case QUARTZ_BRICKS, SMOOTH_QUARTZ, QUARTZ_PILLAR -> Blocks.DIORITE_WALL;
            case PURPUR_BLOCK -> Blocks.END_STONE_BRICK_WALL;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICK_WALL;
            case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILE_WALL;
            case SANDSTONE, CHISELED_SANDSTONE, SMOOTH_SANDSTONE -> Blocks.SANDSTONE_WALL;
            case PRISMARINE, PRISMARINE_BRICKS, DARK_PRISMARINE -> Blocks.PRISMARINE_WALL;
            case POLISHED_BLACKSTONE, BEDROCK, CRYING_OBSIDIAN -> Blocks.POLISHED_BLACKSTONE_BRICK_WALL;
            default -> Blocks.STONE_BRICK_WALL;
        };
    }

    private static Block toFence(int blk) {
        return switch (blk) {
            case DARK_OAK_WOOD, DARK_OAK_PLANKS -> Blocks.DARK_OAK_FENCE;
            default -> Blocks.OAK_FENCE;
        };
    }

    // =========================================================================
    // DETERMINISTIC HASH & FBM NOISE (MATCHING finlandia_outer_islands.html)
    // =========================================================================

    private static long packXZ(int x, int z) {
        return (((long) x) << 32) | (z & 0xFFFFFFFFL);
    }

    private static double hash2(int x, int z, int s) {
        int h = (x * 374761393) ^ (z * 668265263) ^ (s * 1442695041);
        h = (h ^ (h >>> 13)) * 1274126177;
        return Integer.toUnsignedLong(h ^ (h >>> 16)) / 4294967296.0;
    }

    private static double hash3(int x, int y, int z, int s) {
        int h = (x * 374761393) ^ (y * 668265263) ^ (z * 2147483647) ^ (s * 1442695041);
        h = (h ^ (h >>> 13)) * 1274126177;
        return Integer.toUnsignedLong(h ^ (h >>> 16)) / 4294967296.0;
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
        double val = 0.0, amp = 0.5, freq = 1.0, norm = 0.0;
        for (int i = 0; i < oct; i++) {
            val += vnoise2(x * freq, z * freq, s + i * 19) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.02;
        }
        return val / norm;
    }
}
