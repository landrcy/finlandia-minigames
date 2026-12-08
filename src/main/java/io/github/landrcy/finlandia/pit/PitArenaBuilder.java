package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static io.github.landrcy.finlandia.core.GalleryVoxelKit.*;

/**
 * Procedural builder for standalone <b>The Pit — Gladiator Ring</b>, faithfully ported from
 * {@code finlandia_map_gallery.html}:
 * <ul>
 *   <li>Floating Desert Mesa ({@code outerR = 42}) with a {@code 60×60} ({@code pitR = 29.5})
 *       Sandy Gladiator Pit &amp; Roman Mosaic center</li>
 *   <li>4 Organic Molten Lava Ravines with Weathered Sandstone combat bridges</li>
 *   <li>5-Tier Open Roman Colosseum Amphitheater, 24 Arched Colonnades, 4 Iron-Bar Portcullis
 *       Gates with Campfire Braziers, 12 War Banners &amp; 12 Perimeter Braziers</li>
 *   <li><b>Floating Drop-In Sky-Dome ({@code Y + 35, domeR = 12, holeR = 4.5})</b> with open-air
 *       ribbed stone &amp; gold crown, Enchanting Tables, Anvils, interactive Shop &amp; Perks NPCs,
 *       and Central Drop Oculus for Slow-Falling entry into continuous Pit PvP!</li>
 * </ul>
 */
public final class PitArenaBuilder {

    public static final int OUTER_RADIUS = 42;
    public static final double PIT_RADIUS = 29.5;
    public static final int TOP_WALL_OFFSET_Y = 23;
    public static final int DOME_OFFSET_Y = 35;
    public static final int DOME_RADIUS = 12;
    public static final double DOME_HOLE_RADIUS = 4.5;

    public static final BlockPos PRIMARY_CENTER = new BlockPos(0, 96, 0);
    public static final BlockPos FALLBACK_CENTER = new BlockPos(0, 96, -4000);

    public static final String PIT_ENTITY_TAG = "finlandia_pit_entity";
    public static final String NPC_SHOP_TAG = "finlandia_pit_shop_npc";
    public static final String NPC_PERKS_TAG = "finlandia_pit_perks_npc";
    public static final String NPC_MENU_TAG = "finlandia_pit_menu_npc";

    private static final double[][][] RAVINES = {
            {{10, -11}, {15, -14}, {20, -11}, {25, -15}},  // NE fissure
            {{-10, -10}, {-15, -14}, {-21, -12}, {-25, -9}}, // NW fissure
            {{10, 10}, {16, 14}, {22, 11}, {25, 16}},       // SE fissure
            {{-11, 11}, {-17, 15}, {-23, 12}}               // SW fissure
    };

    private PitArenaBuilder() {}

    public static Vec3 getSkyDomeSpawn(BlockPos center) {
        return new Vec3(center.getX() + 0.5, center.getY() + DOME_OFFSET_Y + 1.0, center.getZ() + 8.5);
    }

    public static boolean isAlreadyBuilt(ServerLevel level, BlockPos center) {
        BlockPos crownMarker = center.offset(0, DOME_OFFSET_Y + DOME_RADIUS + 2, 0);
        BlockPos goldCenter = center.offset(0, 0, 0);
        level.getChunk(center.getX() >> 4, center.getZ() >> 4, ChunkStatus.FULL, true);
        return level.getBlockState(crownMarker).is(Blocks.GOLD_BLOCK)
                && level.getBlockState(goldCenter).is(Blocks.GOLD_BLOCK);
    }

    public static void ensureBuilt(ServerLevel level, BlockPos center) {
        if (level == null || center == null) {
            return;
        }
        int minCX = (center.getX() - OUTER_RADIUS - 4) >> 4;
        int maxCX = (center.getX() + OUTER_RADIUS + 4) >> 4;
        int minCZ = (center.getZ() - OUTER_RADIUS - 4) >> 4;
        int maxCZ = (center.getZ() + OUTER_RADIUS + 4) >> 4;
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
        if (!isAlreadyBuilt(level, center)) {
            buildGladiatorRing(level, center);
        } else {
            // Ensure Sky-Dome NPCs & hologram exist cleanly after restart
            ensureSkyDomeEntities(level, center);
        }
    }

    public static void buildGladiatorRing(ServerLevel level, BlockPos center) {
        long t0 = System.currentTimeMillis();
        int ox = center.getX();
        int oy = center.getY();
        int oz = center.getZ();

        // Remove any prior Pit NPCs / holograms
        AABB entityBox = new AABB(ox - 50, oy - 24, oz - 50, ox + 50, oy + 60, oz + 50);
        for (Entity e : level.getEntities((Entity) null, entityBox, ent -> ent.entityTags().contains(PIT_ENTITY_TAG))) {
            e.discard();
        }

        // 1. Floating Desert Mesa Base + Giant Sandy Fighting Pit + 4 Carved Molten Lava Ravines!
        for (int x = -OUTER_RADIUS - 3; x <= OUTER_RADIUS + 3; x++) {
            for (int z = -OUTER_RADIUS - 3; z <= OUTER_RADIUS + 3; z++) {
                double d = Math.hypot(x, z);
                double coast = (fbm2(x * 0.08, z * 0.08, 701, 3) - 0.5) * 3.0;
                if (d > OUTER_RADIUS + 1.5 + coast) {
                    continue;
                }

                double edgeF = Math.min(1.0, (OUTER_RADIUS + 1.5 + coast - d) / 14.0);
                double spk = fbm2(x * 0.12, z * 0.12, 719, 3);
                int under = Math.max(4, (int) Math.round(16.0 * Math.pow(edgeF, 0.7) * (0.62 + spk * 0.58)));
                int botY = Math.max(level.getMinY() + 2, oy - under);

                // Solid under-island desert strata
                for (int y = botY; y <= oy - 1; y++) {
                    int dTop = oy - y;
                    Block blk;
                    if (dTop <= 2) blk = Blocks.SANDSTONE;
                    else if (dTop <= 5) blk = hash2(x, y + z, 707) < 0.35 ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE;
                    else if (dTop <= 10) blk = hash2(x, y + z, 711) < 0.08 ? Blocks.MAGMA_BLOCK : (hash2(x, y, 713) < 0.5 ? Blocks.TUFF : Blocks.BASALT);
                    else blk = hash2(x + y, z, 715) < 0.45 ? Blocks.DEEPSLATE : Blocks.OBSIDIAN;
                    setBlock(level, ox + x, y, oz + z, blk);
                }

                if (d <= PIT_RADIUS) {
                    double nFloor = fbm2(x * 0.14, z * 0.14, 733, 2);
                    Block topBlk = nFloor < 0.62 ? Blocks.SAND : (nFloor < 0.84 ? Blocks.SANDSTONE : Blocks.COARSE_DIRT);
                    if (d < 1.8) topBlk = Blocks.GOLD_BLOCK;
                    else if (d < 5.8) topBlk = ((x + z) & 1) == 0 ? Blocks.SANDSTONE : Blocks.CHISELED_SANDSTONE;
                    else if (d < 7.2) topBlk = Blocks.RED_SANDSTONE;
                    else if (Math.abs(x) <= 2 || Math.abs(z) <= 2) topBlk = hash2(x, z, 739) < 0.65 ? Blocks.SAND : Blocks.SANDSTONE;

                    double rvNoise = (fbm2(x * 0.25, z * 0.25, 743, 2) - 0.5) * 0.9;
                    double rd = minRavineDist(x, z);
                    boolean inRavine = rd <= 1.35 + rvNoise * 0.45 && d > 8.8 && d < PIT_RADIUS - 1.5;
                    boolean onRavineRim = !inRavine && rd <= 2.3 + rvNoise * 0.45 && d > 8.2 && d < PIT_RADIUS - 1.0;

                    if (inRavine) {
                        setBlock(level, ox + x, oy - 4, oz + z, hash2(x, z, 751) < 0.35 ? Blocks.MAGMA_BLOCK : Blocks.OBSIDIAN);
                        setBlock(level, ox + x, oy - 3, oz + z, Blocks.LAVA);
                        setAirIfNeeded(level, ox + x, oy - 2, oz + z);
                        setAirIfNeeded(level, ox + x, oy - 1, oz + z);
                        setAirIfNeeded(level, ox + x, oy, oz + z);
                    } else {
                        if (onRavineRim) {
                            topBlk = hash2(x, z, 757) < 0.35 ? Blocks.BASALT
                                    : (hash2(x, z, 761) < 0.5 ? Blocks.RED_SANDSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
                            setBlock(level, ox + x, oy - 1, oz + z, hash2(x, z, 763) < 0.28 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS);
                            setBlock(level, ox + x, oy - 2, oz + z, hash2(x, z, 769) < 0.35 ? Blocks.MAGMA_BLOCK : Blocks.BASALT);
                        }
                        setBlock(level, ox + x, oy, oz + z, topBlk);
                        // Gentle +1 windblown sand drifts strictly hugging outer wall corners
                        if (!onRavineRim && d > 26.8 && Math.abs(x) > 5 && Math.abs(z) > 5 && nFloor > 0.52) {
                            setBlock(level, ox + x, oy + 1, oz + z, Blocks.SAND);
                        }
                    }
                } else {
                    setBlock(level, ox + x, oy, oz + z, Blocks.SANDSTONE);
                }
            }
        }

        // 2. 4 Weathered Sandstone Combat Bridges crossing each Lava Ravine!
        int[][] bridges = {{15, -14}, {-15, -14}, {16, 14}, {-17, 15}};
        for (int[] br : bridges) {
            for (int l = -3; l <= 3; l++) {
                for (int w = -1; w <= 1; w++) {
                    int bx = ox + br[0] + w;
                    int bz = oz + br[1] + l;
                    setBlock(level, bx, oy, bz, Math.abs(w) == 1 ? Blocks.RED_SANDSTONE : Blocks.STONE_BRICKS);
                    if (Math.abs(l) <= 1) {
                        setState(level, bx, oy + 1, bz, slab(Blocks.SANDSTONE_SLAB, false));
                    }
                }
            }
        }

        // 3. Sparse Arena Cover: 2 Fallen Weathered Sandstone Columns & 4 Supply Crates
        int[][] cols = {{-9, 2, 1}, {9, -2, -1}};
        for (int[] c : cols) {
            for (int i = 0; i < 4; i++) {
                setBlock(level, ox + c[0], oy + 1, oz + c[1] + i * c[2],
                        i == 0 ? Blocks.CHISELED_SANDSTONE : Blocks.SANDSTONE);
                if (i < 2) {
                    if (i == 1) setState(level, ox + c[0], oy + 2, oz + c[1] + i * c[2], slab(Blocks.SANDSTONE_SLAB, false));
                    else setBlock(level, ox + c[0], oy + 2, oz + c[1] + i * c[2], Blocks.SANDSTONE);
                }
            }
        }
        int[][] barrels = {{6, 22}, {-6, -22}, {22, -6}, {-22, 6}};
        for (int[] b : barrels) {
            setBlock(level, ox + b[0], oy + 1, oz + b[1], Blocks.BARREL);
            setState(level, ox + b[0] + 1, oy + 1, oz + b[1], slab(Blocks.SANDSTONE_SLAB, false));
        }

        // 4. Monumental Open Colosseum Amphitheater Wall, 5 Spectator Tiers & 24 Arched Colonnades!
        for (int x = -OUTER_RADIUS; x <= OUTER_RADIUS; x++) {
            for (int z = -OUTER_RADIUS; z <= OUTER_RADIUS; z++) {
                double d = Math.hypot(x, z);
                if (d < PIT_RADIUS || d > OUTER_RADIUS + 0.4) {
                    continue;
                }
                double ang = Math.atan2(z, x);
                double normAng = (ang + Math.PI) / (Math.PI * 2.0);
                boolean isCardinalGate = (Math.abs(x) <= 3 && Math.abs(z) >= PIT_RADIUS - 1.0 && Math.abs(z) <= 35.0)
                        || (Math.abs(z) <= 3 && Math.abs(x) >= PIT_RADIUS - 1.0 && Math.abs(x) <= 35.0);

                // A) Arena Retaining Wall (r = 29.5..31.5, Y+1..5)
                if (d <= 31.5) {
                    for (int y = 1; y <= 5; y++) {
                        if (isCardinalGate) continue;
                        Block blk = y == 5 ? Blocks.RED_SANDSTONE
                                : (y == 1 ? Blocks.DEEPSLATE_BRICKS
                                : (hash2(x, y + z, 773) < 0.25 ? Blocks.CRACKED_STONE_BRICKS : Blocks.SANDSTONE));
                        setBlock(level, ox + x, oy + y, oz + z, blk);
                    }
                }
                // B) 5 Open Stepped Spectator Seating Tiers (r = 31.5..39.0, Y+1..14)
                else if (d <= 39.0) {
                    int tier = (int) Math.floor((d - 31.5) / 1.5);
                    int seatH = 5 + tier * 2;
                    for (int y = 1; y <= seatH; y++) {
                        if (isCardinalGate && y <= 7) continue;
                        Block blk = (y == seatH) ? ((tier & 1) == 0 ? Blocks.SANDSTONE : Blocks.STONE_BRICKS) : Blocks.SANDSTONE;
                        setBlock(level, ox + x, oy + y, oz + z, blk);
                    }
                }
                // C) Towering Outer Arched Colosseum Facade (r = 39.0..42.4, Y+1..25)
                else {
                    double archSlot = (normAng * 24.0) % 1.0;
                    boolean isPillar = archSlot < 0.34 || archSlot > 0.88;
                    for (int y = 1; y <= TOP_WALL_OFFSET_Y + 2; y++) {
                        boolean lowerArchOpen = !isPillar && y >= 5 && y <= 11 && !(y == 11 && (archSlot < 0.44 || archSlot > 0.78));
                        boolean upperArchOpen = !isPillar && y >= 15 && y <= 21 && !(y == 21 && (archSlot < 0.44 || archSlot > 0.78));
                        if (lowerArchOpen || upperArchOpen) continue;
                        Block blk = hash2(x, y + z, 787) < 0.22 ? Blocks.CRACKED_STONE_BRICKS : Blocks.SANDSTONE;
                        if (y == 13 || y == TOP_WALL_OFFSET_Y + 1) blk = Blocks.RED_SANDSTONE;
                        else if (y == TOP_WALL_OFFSET_Y + 2) blk = isPillar ? Blocks.CHISELED_SANDSTONE : Blocks.SANDSTONE;
                        else if (isPillar && (y == 4 || y == 14 || y == TOP_WALL_OFFSET_Y)) blk = Blocks.CHISELED_SANDSTONE;
                        setBlock(level, ox + x, oy + y, oz + z, blk);
                    }
                }

                // D) Clean Upper Colosseum Rim Walkway (r = 37.2..39.5, Y+23)
                if (d >= 37.2 && d <= 39.5) {
                    setBlock(level, ox + x, oy + TOP_WALL_OFFSET_Y, oz + z, d < 38.2 ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE);
                    if (d < 38.0) {
                        setBlock(level, ox + x, oy + TOP_WALL_OFFSET_Y + 1, oz + z, Blocks.SANDSTONE_WALL);
                    }
                }
            }
        }

        // 5. 4 Monumental Gladiator Portcullis Gates (N/S/E/W) + Twin Campfire Braziers!
        int[][] gates = {{0, -31, 1}, {0, 31, 1}, {-31, 0, 0}, {31, 0, 0}};
        for (int[] g : gates) {
            boolean alongX = g[2] == 1;
            for (int s = -4; s <= 4; s++) {
                int gx = ox + (alongX ? g[0] + s : g[0]);
                int gz = oz + (alongX ? g[1] : g[1] + s);
                if (Math.abs(s) == 4) {
                    for (int y = 1; y <= 9; y++) {
                        setBlock(level, gx, oy + y, gz, y == 9 ? Blocks.GOLD_BLOCK : Blocks.RED_SANDSTONE);
                    }
                    setBlock(level, gx, oy + 10, gz, Blocks.CAMPFIRE);
                } else {
                    setBlock(level, gx, oy + 8, gz, Blocks.RED_SANDSTONE);
                    setBlock(level, gx, oy + 7, gz, Blocks.SANDSTONE);
                    setBlock(level, gx, oy + 6, gz, Blocks.IRON_BARS);
                    setBlock(level, gx, oy + 5, gz, Blocks.IRON_BARS);
                    if ((Math.abs(s) & 1) == 0) {
                        setBlock(level, gx, oy + 4, gz, Blocks.IRON_BARS);
                    } else {
                        setAirIfNeeded(level, gx, oy + 4, gz);
                    }
                }
            }
        }

        // 6. FLOATING SKY-DOME DROP-IN SANCTUARY (Y+35, domeR = 12, holeR = 4.5)!
        int domeY = oy + DOME_OFFSET_Y;
        for (int dx = -DOME_RADIUS; dx <= DOME_RADIUS; dx++) {
            for (int dz = -DOME_RADIUS; dz <= DOME_RADIUS; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > DOME_RADIUS + 0.35) {
                    continue;
                }

                // Floating sanctuary floor ring around the wide Central Drop Oculus (d >= holeR)
                if (d >= DOME_HOLE_RADIUS) {
                    if (d >= DOME_HOLE_RADIUS + 0.8 && d <= DOME_RADIUS - 0.8) {
                        setBlock(level, ox + dx, domeY - 1, oz + dz,
                                (d < DOME_HOLE_RADIUS + 2.0 || d > DOME_RADIUS - 2.0) ? Blocks.RED_SANDSTONE : Blocks.DEEPSLATE_BRICKS);
                    }
                    if (d >= DOME_HOLE_RADIUS + 2.2 && d <= DOME_RADIUS - 2.4) {
                        setBlock(level, ox + dx, domeY - 2, oz + dz,
                                ((dx + dz) & 3) == 0 ? Blocks.GLOWSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
                    }
                    Block flr = (d < DOME_HOLE_RADIUS + 1.1) ? Blocks.GOLD_BLOCK
                            : (d > DOME_RADIUS - 1.3 ? Blocks.RED_SANDSTONE
                            : (((dx + dz) & 1) == 0 ? Blocks.QUARTZ_BRICKS : Blocks.SANDSTONE));
                    setBlock(level, ox + dx, domeY, oz + dz, flr);
                }

                // Open-Air Ribbed Stone & Gold Crown Dome (zero glass!) with 4 open cardinal sky-arches
                for (int dy = 1; dy <= DOME_RADIUS; dy++) {
                    double rAtH = Math.sqrt(Math.max(0.0, DOME_RADIUS * DOME_RADIUS - dy * dy));
                    if (Math.abs(d - rAtH) > 0.72) continue;
                    double ang = Math.atan2(dz, dx);
                    boolean isCardinalOpen = dy <= 5 && (Math.abs(dx) <= 2.4 || Math.abs(dz) <= 2.4);
                    if (isCardinalOpen) continue;
                    double ribIdx = Math.abs(Math.sin(ang * 4.0));
                    boolean isRib = ribIdx < 0.16 || dy == 1 || dy == DOME_RADIUS;
                    if (!isRib) continue;
                    Block blk = (dy == DOME_RADIUS || dy % 3 == 0) ? Blocks.GOLD_BLOCK
                            : (dy < 5 ? Blocks.RED_SANDSTONE : Blocks.QUARTZ_BRICKS);
                    setBlock(level, ox + dx, domeY + dy, oz + dz, blk);
                }
            }
        }
        // Crown Beacon Finial atop Floating Sky-Dome
        setBlock(level, ox, domeY + DOME_RADIUS, oz, Blocks.GOLD_BLOCK);
        setBlock(level, ox, domeY + DOME_RADIUS + 1, oz, Blocks.GLOWSTONE);
        setBlock(level, ox, domeY + DOME_RADIUS + 2, oz, Blocks.GOLD_BLOCK);

        // Sky-Dome Prep Stations: Enchanting Tables, Anvils, Lanterns & Decor Crates
        int[][] diag = {{1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] dg : diag) {
            setBlock(level, ox + dg[0] * 6, domeY + 1, oz + dg[1] * 6, Blocks.BARREL);
            setBlock(level, ox + dg[0] * 4, domeY + 1, oz + dg[1] * 4, Blocks.LANTERN);
        }
        setBlock(level, ox - 2, domeY + 1, oz - 8, Blocks.ENCHANTING_TABLE);
        setBlock(level, ox + 2, domeY + 1, oz - 8, Blocks.ANVIL);
        setBlock(level, ox - 8, domeY + 1, oz - 2, Blocks.ENDER_CHEST);
        setBlock(level, ox + 8, domeY + 1, oz - 2, Blocks.ENDER_CHEST);

        // 7. 12 Blazing Perimeter Rim Braziers & 12 Hanging Crimson/Gold Gladiator Banners!
        for (int i = 0; i < 12; i++) {
            double a = (i / 12.0) * Math.PI * 2.0;
            int bx = ox + (int) Math.round(Math.cos(a) * 40.5);
            int bz = oz + (int) Math.round(Math.sin(a) * 40.5);
            setBlock(level, bx, oy + TOP_WALL_OFFSET_Y + 3, bz, Blocks.GOLD_BLOCK);
            setBlock(level, bx, oy + TOP_WALL_OFFSET_Y + 4, bz, Blocks.CAMPFIRE);

            int bnx = ox + (int) Math.round(Math.cos(a) * 38.2);
            int bnz = oz + (int) Math.round(Math.sin(a) * 38.2);
            Block bannerBlk = (i % 2 == 0) ? Blocks.WOOL.red() : Blocks.WOOL.yellow();
            for (int h = 0; h < 4; h++) {
                setBlock(level, bnx, oy + TOP_WALL_OFFSET_Y - 2 - h, bnz, h == 3 ? Blocks.GOLD_BLOCK : bannerBlk);
            }
        }

        ensureSkyDomeEntities(level, center);
        FinlandiaMod.LOGGER.info("Built The Pit (Gladiator Ring Colosseum + Floating Sky-Dome) at {} in {}ms.",
                center, System.currentTimeMillis() - t0);
    }

    public static void ensureSkyDomeEntities(ServerLevel level, BlockPos center) {
        int ox = center.getX();
        int domeY = center.getY() + DOME_OFFSET_Y;
        int oz = center.getZ();

        AABB box = new AABB(ox - 16, domeY - 2, oz - 16, ox + 16, domeY + 14, oz + 16);
        boolean hasShop = false;
        boolean hasPerks = false;
        boolean hasMenu = false;
        boolean hasHolo = false;
        for (Entity e : level.getEntities((Entity) null, box, ent -> ent.entityTags().contains(PIT_ENTITY_TAG))) {
            if (e.entityTags().contains(NPC_SHOP_TAG)) hasShop = true;
            if (e.entityTags().contains(NPC_PERKS_TAG)) hasPerks = true;
            if (e.entityTags().contains(NPC_MENU_TAG)) hasMenu = true;
            if (e instanceof Display.TextDisplay) hasHolo = true;
        }

        if (!hasShop) {
            spawnDomeNpc(level, ox + 0.5, domeY + 1.0, oz - 7.5, 0.0f,
                    Component.literal("⚔ PIT UPGRADE SHOP").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    NPC_SHOP_TAG);
        }
        if (!hasPerks) {
            spawnDomeNpc(level, ox + 7.5, domeY + 1.0, oz + 0.5, 90.0f,
                    Component.literal("✦ PIT PERKS").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    NPC_PERKS_TAG);
        }
        if (!hasMenu) {
            spawnDomeNpc(level, ox - 7.5, domeY + 1.0, oz + 0.5, -90.0f,
                    Component.literal("★ Game Selector / Hub").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                    NPC_MENU_TAG);
        }
        if (!hasHolo) {
            Display.TextDisplay holo = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
            if (holo != null) {
                holo.setPos(ox + 0.5, domeY + 4.8, oz + 0.5);
                holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
                holo.setNoGravity(true);
                holo.setPermanentlyInvulnerable(true);
                holo.addTag(PIT_ENTITY_TAG);
                holo.setText(Component.literal("⚔ THE PIT • GLADIATOR RING ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal("\n"))
                        .append(Component.literal("Jump through the Drop Oculus (Slow Falling) to fight!").withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Earn Gold & XP • Kill-Streak Bounties • /pit shop • /pit perks").withStyle(ChatFormatting.AQUA)));
                level.addFreshEntity(holo);
            }
        }
    }

    private static void spawnDomeNpc(ServerLevel level, double x, double y, double z, float yaw, Component name, String tag) {
        Villager npc = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        if (npc == null) return;
        npc.setPos(x, y, z);
        npc.setYRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setNoAi(true);
        npc.setSilent(true);
        npc.setPermanentlyInvulnerable(true);
        npc.setPersistenceRequired();
        npc.setCustomName(name);
        npc.setCustomNameVisible(true);
        npc.addTag(PIT_ENTITY_TAG);
        npc.addTag(tag);
        level.addFreshEntity(npc);
    }

    private static double minRavineDist(double x, double z) {
        double best = 1e9;
        for (double[][] rv : RAVINES) {
            double d = distToPolyline(x, z, rv);
            if (d < best) best = d;
        }
        return best;
    }

    private static double distToPolyline(double x, double z, double[][] pts) {
        double best = 1e9;
        for (int i = 0; i < pts.length - 1; i++) {
            double ax = pts[i][0], az = pts[i][1];
            double bx = pts[i + 1][0], bz = pts[i + 1][1];
            double vx = bx - ax, vz = bz - az;
            double l2 = vx * vx + vz * vz;
            if (l2 == 0.0) l2 = 1.0;
            double t = Math.max(0.0, Math.min(1.0, ((x - ax) * vx + (z - az) * vz) / l2));
            double d = Math.hypot(x - (ax + t * vx), z - (az + t * vz));
            if (d < best) best = d;
        }
        return best;
    }
}
