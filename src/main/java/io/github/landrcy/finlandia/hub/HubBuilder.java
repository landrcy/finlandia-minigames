package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds the grand v4.0.0 <b>• finlandia • Floating-Islands Sky Hub</b> inside {@code finlandia:void_arena}:
 * <ul>
 *   <li>A lush central circular sky island (radius 20) with a glowing central beacon plaza, trees, flower beds, and waterfalls</li>
 *   <li><b>12 connected themed floating islands</b> (11 Minigames + 1 Survival Overworld Portal) linked by arched wooden &amp; stone sky-bridges</li>
 *   <li>Each island features miniature world-themed architecture, a <b>walk-in shimmering portal arch</b>, an interactive <b>Villager NPC</b>, and a floating hologram label</li>
 * </ul>
 */
public final class HubBuilder {

    public static final String TARGET_SURVIVAL = "survival";
    public static final String NPC_TAG_PREFIX = "finlandia_hub_npc:";
    private static final String HUB_ENTITY_TAG = "finlandia_hub_entity";

    public static final int MAIN_RADIUS = 20;
    public static final int SATELLITE_DIST = 46;
    public static final int SATELLITE_RADIUS = 8;

    public record IslandPortal(
            String targetId,
            String title,
            ChatFormatting color,
            BlockPos islandCenter,
            BlockPos portalCenter,
            AABB triggerBox,
            ParticleOptions particle
    ) {}

    private record IslandTheme(
            String targetId,
            String title,
            String subtitle,
            ChatFormatting color,
            java.util.function.Supplier<Block> floorMain,
            java.util.function.Supplier<Block> floorTrim,
            java.util.function.Supplier<Block> archBlock,
            java.util.function.Supplier<ParticleOptions> particle
    ) {}

    private static final List<IslandTheme> ISLAND_THEMES = List.of(
            new IslandTheme("bedwars", "Bed Wars", "Small / Medium / Large", ChatFormatting.RED,
                    () -> Blocks.STONE_BRICKS, () -> Blocks.DYED_TERRACOTTA.red(), () -> Blocks.RED_NETHER_BRICKS, () -> ParticleTypes.FLAME),
            new IslandTheme("makerswars", "Makers Wars II", "MineMakers v2.4.0", ChatFormatting.GOLD,
                    () -> Blocks.POLISHED_ANDESITE, () -> Blocks.GOLD_BLOCK, () -> Blocks.DEEPSLATE_BRICKS, () -> ParticleTypes.LAVA),
            new IslandTheme("arbalist", "Dungeon of the Arbalist", "Roguelite Crossbow Dungeon", ChatFormatting.DARK_GREEN,
                    () -> Blocks.MOSSY_STONE_BRICKS, () -> Blocks.MOSSY_COBBLESTONE, () -> Blocks.CRACKED_STONE_BRICKS, () -> ParticleTypes.ENCHANT),
            new IslandTheme("islandfall", "Island Fall", "Realms Sky Battle", ChatFormatting.YELLOW,
                    () -> Blocks.GRASS_BLOCK, () -> Blocks.COBBLESTONE, () -> Blocks.CONCRETE.red(), () -> ParticleTypes.SMOKE),
            new IslandTheme("pillars", "Pillars of Fortune", "Random Item Void Pillars", ChatFormatting.LIGHT_PURPLE,
                    () -> Blocks.SMOOTH_STONE, () -> Blocks.OBSIDIAN, () -> Blocks.BEDROCK, () -> ParticleTypes.PORTAL),
            new IslandTheme("luckypillars", "Lucky Block Pillars", "Break ? Lucky Blocks!", ChatFormatting.GOLD,
                    () -> Blocks.CONCRETE.yellow(), () -> Blocks.OBSIDIAN, () -> Blocks.GOLD_BLOCK, () -> ParticleTypes.HAPPY_VILLAGER),
            new IslandTheme("spleef", "Ultimate Spleef", "16 Stages & 10 Kits", ChatFormatting.AQUA,
                    () -> Blocks.SNOW_BLOCK, () -> Blocks.PACKED_ICE, () -> Blocks.BLUE_ICE, () -> ParticleTypes.SNOWFLAKE),
            new IslandTheme("elytrarace", "Elytra Race", "3-Lap Ring Course", ChatFormatting.WHITE,
                    () -> Blocks.QUARTZ_BLOCK, () -> Blocks.CONCRETE.white(), () -> Blocks.GOLD_BLOCK, () -> ParticleTypes.CLOUD),
            new IslandTheme("mobhide", "Mob Hide & Seek", "Shape-Shift Into Mobs!", ChatFormatting.GREEN,
                    () -> Blocks.GRASS_BLOCK, () -> Blocks.OAK_PLANKS, () -> Blocks.OAK_LOG, () -> ParticleTypes.HEART),
            new IslandTheme("prophunt", "Prop Hunt", "Garry's Mod Block Disguise", ChatFormatting.BLUE,
                    () -> Blocks.OAK_PLANKS, () -> Blocks.STRIPPED_SPRUCE_LOG, () -> Blocks.BOOKSHELF, () -> ParticleTypes.NOTE),
            new IslandTheme("murdermystery", "Murder Mystery", "Backstabbed! Classic MM", ChatFormatting.DARK_RED,
                    () -> Blocks.DEEPSLATE_TILES, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.POLISHED_BLACKSTONE_BRICKS, () -> ParticleTypes.SOUL_FIRE_FLAME),
            new IslandTheme(TARGET_SURVIVAL, "Survival Overworld", "Return to Regular World", ChatFormatting.GREEN,
                    () -> Blocks.GRASS_BLOCK, () -> Blocks.MOSS_BLOCK, () -> Blocks.MOSSY_COBBLESTONE, () -> ParticleTypes.END_ROD)
    );

    private static boolean hubBuilt = false;
    private static List<IslandPortal> cachedPortals = List.of();

    private HubBuilder() {}

    public static List<IslandPortal> getPortals() {
        return cachedPortals;
    }

    public static int getIslandCount() {
        return ISLAND_THEMES.size();
    }

    public static void ensureHubBuilt(ServerLevel voidLevel) {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        // Re-verify marker block at beacon plaza so existing v3.0.2 hubs auto-upgrade cleanly to the v4.0.0 12-island hub!
        BlockPos v4Marker = c.offset(0, -1, 0);
        if (hubBuilt && !cachedPortals.isEmpty() && voidLevel.getBlockState(v4Marker).is(Blocks.DIAMOND_BLOCK)) {
            return;
        }
        hubBuilt = true;

        int cx = c.getX();
        int cy = c.getY();
        int cz = c.getZ();

        // Clear any previous hub entities (old v3 holograms, old hub NPCs)
        AABB wipeBox = new AABB(cx - 72, cy - 16, cz - 72, cx + 72, cy + 32, cz + 72);
        for (Entity e : voidLevel.getEntities((Entity) null, wipeBox,
                ent -> ent.entityTags().contains(HUB_ENTITY_TAG) || ent.entityTags().contains("finlandia_hub_holo"))) {
            e.discard();
        }

        // 1. Build Grand Central Sky Island (radius 20)
        buildCentralIsland(voidLevel, cx, cy, cz);

        // 2. Build 12 Connected Floating Islands + Arched Sky-Bridges + Walk-In Portals + NPCs + Holograms
        List<IslandPortal> builtPortals = new ArrayList<>();
        int count = ISLAND_THEMES.size();
        for (int i = 0; i < count; i++) {
            IslandTheme theme = ISLAND_THEMES.get(i);
            // Angle 0 = North (-Z), moving clockwise every 30 degrees
            double angleRad = Math.toRadians(i * (360.0 / count));
            double dirX = Math.sin(angleRad);
            double dirZ = -Math.cos(angleRad);

            int ix = cx + (int) Math.round(dirX * SATELLITE_DIST);
            int iz = cz + (int) Math.round(dirZ * SATELLITE_DIST);
            BlockPos islandCenter = new BlockPos(ix, cy, iz);

            buildArchedBridge(voidLevel, cx, cy, cz, dirX, dirZ, MAIN_RADIUS - 1, SATELLITE_DIST - SATELLITE_RADIUS + 1);
            buildSatelliteIsland(voidLevel, islandCenter, theme, dirX, dirZ);

            // Walk-in portal arch sits slightly back from the bridge entry facing the central hub
            int px = ix + (int) Math.round(dirX * 3.0);
            int pz = iz + (int) Math.round(dirZ * 3.0);
            BlockPos portalCenter = new BlockPos(px, cy + 1, pz);
            buildPortalArch(voidLevel, portalCenter, dirX, dirZ, theme);

            // Spawn Villager NPC slightly to the right of the bridge entry facing the player
            double perpX = -dirZ;
            double perpZ = dirX;
            double npcX = ix - dirX * 3.2 + perpX * 2.4 + 0.5;
            double npcZ = iz - dirZ * 3.2 + perpZ * 2.4 + 0.5;
            float faceCenterYaw = (float) Math.toDegrees(Math.atan2(-(cx - npcX), cz - npcZ));
            spawnIslandNpc(voidLevel, npcX, cy + 1.0, npcZ, faceCenterYaw, theme);

            // Floating Hologram above the portal arch
            spawnHologram(voidLevel, px + 0.5, cy + 6.1, pz + 0.5,
                    Component.literal("★ " + theme.title() + " ★").withStyle(theme.color(), ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal(theme.subtitle()).withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("\n"))
                            .append(Component.literal("Walk in Portal or Click NPC!").withStyle(ChatFormatting.YELLOW)));

            AABB triggerBox = new AABB(px - 1.3, cy + 0.8, pz - 1.3, px + 2.3, cy + 4.3, pz + 2.3);
            builtPortals.add(new IslandPortal(
                    theme.targetId(),
                    theme.title(),
                    theme.color(),
                    islandCenter,
                    portalCenter,
                    triggerBox,
                    theme.particle().get()
            ));
        }

        // 3. Central Welcome Hologram facing the player spawn
        spawnHologram(voidLevel, cx + 0.5, cy + 5.2, cz - 4.5,
                Component.literal("• " + FinlandiaMod.SERVER_NAME + " •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(" v" + FinlandiaMod.getModVersion()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Cross any Sky-Bridge or Right-Click ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("★ Game Selector").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

        cachedPortals = Collections.unmodifiableList(builtPortals);
        FinlandiaMod.LOGGER.info("Built • finlandia • v4.0.0 Grand Sky Hub with {} connected floating islands.", builtPortals.size());
    }

    private static void buildCentralIsland(ServerLevel level, int cx, int cy, int cz) {
        // Tapered rocky floating underside + circular stone/grass/quartz top plaza
        for (int dy = -9; dy <= 0; dy++) {
            double r = dy == 0 ? MAIN_RADIUS : Math.max(2.0, MAIN_RADIUS + dy * 1.9);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > r + 0.35) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                    Block block;
                    if (dy == 0) {
                        if (dist > MAIN_RADIUS - 1.25) {
                            block = Blocks.POLISHED_DEEPSLATE;
                        } else if (dist < 4.2) {
                            block = Blocks.QUARTZ_BLOCK;
                        } else if (dist < 6.2) {
                            block = Blocks.CHISELED_STONE_BRICKS;
                        } else if (isOnHubPath(dx, dz)) {
                            block = ((dx + dz) & 1) == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS;
                        } else if (dist < 14.5) {
                            block = Blocks.GRASS_BLOCK;
                        } else {
                            block = ((dx + dz) & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
                        }
                    } else if (dy == -1) {
                        block = (dx == 0 && dz == 0) ? Blocks.DIAMOND_BLOCK : (dist < 15.0 ? Blocks.DIRT : Blocks.STONE);
                    } else if (dy >= -3) {
                        block = ((dx + dz + dy) % 3 == 0) ? Blocks.COBBLESTONE : Blocks.STONE;
                    } else {
                        block = ((dx + dz + dy) % 2 == 0) ? Blocks.DEEPSLATE : Blocks.COBBLESTONE;
                    }
                    set(level, pos, block);
                }
            }
        }

        // Clear generous air dome above central island
        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -MAIN_RADIUS; dx <= MAIN_RADIUS; dx++) {
                for (int dz = -MAIN_RADIUS; dz <= MAIN_RADIUS; dz++) {
                    if (dx * dx + dz * dz <= MAIN_RADIUS * MAIN_RADIUS) {
                        set(level, new BlockPos(cx + dx, cy + dy, cz + dz), Blocks.AIR);
                    }
                }
            }
        }

        // Glowing central beacon pedestal (3x3 diamond base below, beacon at y+1, blue stained glass cap)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.DIAMOND_BLOCK);
                set(level, new BlockPos(cx + dx, cy, cz + dz),
                        (dx == 0 && dz == 0) ? Blocks.BEACON : Blocks.SEA_LANTERN);
            }
        }
        set(level, new BlockPos(cx, cy + 1, cz), Blocks.STAINED_GLASS.lightBlue());

        // 4 decorative lush oak trees + flower pockets in the grass quadrants
        int[][] treeSpots = {{9, 9}, {9, -9}, {-9, 9}, {-9, -9}};
        for (int[] off : treeSpots) {
            buildHubTree(level, cx + off[0], cy + 1, cz + off[1]);
        }

        // 8 warm lantern posts around the inner ring
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0 + 22.5);
            int lx = cx + (int) Math.round(Math.sin(ang) * 15.0);
            int lz = cz + (int) Math.round(-Math.cos(ang) * 15.0);
            set(level, new BlockPos(lx, cy + 1, lz), Blocks.STONE_BRICK_WALL);
            set(level, new BlockPos(lx, cy + 2, lz), Blocks.OAK_FENCE);
            set(level, new BlockPos(lx, cy + 3, lz), Blocks.LANTERN);
        }

        // 4 scenic waterfalls pouring from the rim into the void at the diagonals
        int[][] falls = {{14, 14}, {14, -14}, {-14, 14}, {-14, -14}};
        for (int[] f : falls) {
            set(level, new BlockPos(cx + f[0], cy, cz + f[1]), Blocks.WATER);
        }
    }

    private static boolean isOnHubPath(int dx, int dz) {
        double angle = Math.atan2(dx, -dz);
        if (angle < 0) angle += Math.PI * 2.0;
        double step = Math.PI / 6.0; // 30 degrees per island
        double nearest = Math.round(angle / step) * step;
        double distFromRay = Math.abs(Math.sin(angle - nearest)) * Math.sqrt(dx * dx + dz * dz);
        return distFromRay <= 1.75;
    }

    private static void buildHubTree(ServerLevel level, int tx, int ty, int tz) {
        for (int h = 0; h < 4; h++) {
            set(level, new BlockPos(tx, ty + h, tz), Blocks.OAK_LOG);
        }
        for (int dy = 2; dy <= 5; dy++) {
            int rad = dy <= 3 ? 2 : (dy == 4 ? 1 : 0);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    BlockPos p = new BlockPos(tx + dx, ty + dy, tz + dz);
                    if (level.getBlockState(p).isAir()) {
                        set(level, p, Blocks.OAK_LEAVES);
                    }
                }
            }
        }
    }

    private static void buildArchedBridge(
            ServerLevel level,
            int cx, int cy, int cz,
            double dirX, double dirZ,
            int startDist, int endDist
    ) {
        double perpX = -dirZ;
        double perpZ = dirX;
        int len = Math.max(1, endDist - startDist);
        for (double s = startDist; s <= endDist; s += 0.5) {
            double t = (s - startDist) / len;
            // Gentle graceful arch rising +2 blocks in the middle!
            int archY = cy + (int) Math.round(Math.sin(t * Math.PI) * 2.0);
            for (double w = -1.5; w <= 1.5; w += 0.5) {
                int bx = cx + (int) Math.round(dirX * s + perpX * w);
                int bz = cz + (int) Math.round(dirZ * s + perpZ * w);
                boolean edge = Math.abs(w) >= 1.25;
                set(level, new BlockPos(bx, archY, bz), edge ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS);
                set(level, new BlockPos(bx, archY - 1, bz), edge ? Blocks.SPRUCE_PLANKS : Blocks.OAK_SLAB);
                // Clear headroom above bridge
                for (int hy = 1; hy <= 4; hy++) {
                    set(level, new BlockPos(bx, archY + hy, bz), Blocks.AIR);
                }
                if (edge) {
                    set(level, new BlockPos(bx, archY + 1, bz), Blocks.OAK_FENCE);
                    if (Math.abs(s - (startDist + len * 0.5)) < 0.35) {
                        set(level, new BlockPos(bx, archY + 2, bz), Blocks.LANTERN);
                    }
                }
            }
        }
    }

    private static void buildSatelliteIsland(ServerLevel level, BlockPos center, IslandTheme theme, double dirX, double dirZ) {
        int ix = center.getX();
        int iy = center.getY();
        int iz = center.getZ();

        // Floating island deck + tapered rocky underside
        for (int dy = -6; dy <= 0; dy++) {
            double r = dy == 0 ? SATELLITE_RADIUS : Math.max(1.5, SATELLITE_RADIUS + dy * 1.15);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > r + 0.3) continue;
                    BlockPos p = new BlockPos(ix + dx, iy + dy, iz + dz);
                    Block b;
                    if (dy == 0) {
                        b = dist > SATELLITE_RADIUS - 1.3 ? theme.floorTrim().get() : theme.floorMain().get();
                    } else if (dy == -1) {
                        b = Blocks.STONE;
                    } else {
                        b = ((dx + dz + dy) & 1) == 0 ? Blocks.COBBLESTONE : Blocks.DEEPSLATE;
                    }
                    set(level, p, b);
                }
            }
        }
        // Clear headroom above island
        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -SATELLITE_RADIUS; dx <= SATELLITE_RADIUS; dx++) {
                for (int dz = -SATELLITE_RADIUS; dz <= SATELLITE_RADIUS; dz++) {
                    if (dx * dx + dz * dz <= SATELLITE_RADIUS * SATELLITE_RADIUS) {
                        set(level, new BlockPos(ix + dx, iy + dy, iz + dz), Blocks.AIR);
                    }
                }
            }
        }

        // Signature miniature thematic monument behind/around each island!
        int backX = ix + (int) Math.round(dirX * 5.0);
        int backZ = iz + (int) Math.round(dirZ * 5.0);
        double perpX = -dirZ;
        double perpZ = dirX;
        int leftX = ix + (int) Math.round(perpX * 5.0);
        int leftZ = iz + (int) Math.round(perpZ * 5.0);
        int rightX = ix - (int) Math.round(perpX * 5.0);
        int rightZ = iz - (int) Math.round(perpZ * 5.0);

        switch (theme.targetId()) {
            case "bedwars" -> {
                // Miniature red wool bed + emerald monument
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.WOOL.red());
                set(level, new BlockPos(leftX, iy + 2, leftZ), Blocks.WOOL.white());
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.EMERALD_BLOCK);
                set(level, new BlockPos(rightX, iy + 2, rightZ), Blocks.LANTERN);
            }
            case "makerswars" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.ANVIL);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.MAGMA_BLOCK);
                set(level, new BlockPos(rightX, iy + 2, rightZ), Blocks.GOLD_BLOCK);
            }
            case "arbalist" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.TARGET);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.MOSSY_STONE_BRICK_WALL);
                set(level, new BlockPos(rightX, iy + 2, rightZ), Blocks.SOUL_LANTERN);
            }
            case "islandfall" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.TNT);
                set(level, new BlockPos(leftX, iy + 2, leftZ), Blocks.TNT);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.TNT);
            }
            case "pillars" -> {
                for (int h = 1; h <= 6; h++) {
                    set(level, new BlockPos(leftX, iy + h, leftZ), Blocks.BEDROCK);
                    if (h <= 5) set(level, new BlockPos(rightX, iy + h, rightZ), Blocks.BEDROCK);
                }
                set(level, new BlockPos(leftX, iy + 7, leftZ), Blocks.SEA_LANTERN);
            }
            case "luckypillars" -> {
                Block lucky = FinlandiaBlocks.LUCKY_BLOCK != null ? FinlandiaBlocks.LUCKY_BLOCK : Blocks.GOLD_BLOCK;
                for (int h = 1; h <= 4; h++) {
                    set(level, new BlockPos(leftX, iy + h, leftZ), h >= 3 ? lucky : Blocks.OBSIDIAN);
                    set(level, new BlockPos(rightX, iy + h, rightZ), h >= 3 ? lucky : Blocks.OBSIDIAN);
                }
            }
            case "spleef" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.SNOW_BLOCK);
                set(level, new BlockPos(leftX, iy + 2, leftZ), Blocks.CARVED_PUMPKIN);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.DIAMOND_BLOCK);
            }
            case "elytrarace" -> {
                // Iconic glowing gold flight ring floating above the back of the island!
                for (int a = 0; a < 12; a++) {
                    double ra = Math.toRadians(a * 30.0);
                    int rx = backX + (int) Math.round(perpX * Math.cos(ra) * 3.0);
                    int ry = iy + 6 + (int) Math.round(Math.sin(ra) * 3.0);
                    int rz = backZ + (int) Math.round(perpZ * Math.cos(ra) * 3.0);
                    set(level, new BlockPos(rx, ry, rz), (a % 3 == 0) ? Blocks.GLOWSTONE : Blocks.GOLD_BLOCK);
                }
            }
            case "mobhide" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.HAY_BLOCK);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.JACK_O_LANTERN);
            }
            case "prophunt" -> {
                set(level, new BlockPos(leftX, iy + 1, leftZ), Blocks.BOOKSHELF);
                set(level, new BlockPos(leftX, iy + 2, leftZ), Blocks.JUKEBOX);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.BARREL);
                set(level, new BlockPos(rightX, iy + 2, rightZ), Blocks.CRAFTING_TABLE);
            }
            case "murdermystery" -> {
                for (int h = 1; h <= 5; h++) {
                    set(level, new BlockPos(leftX, iy + h, leftZ), Blocks.DEEPSLATE_BRICKS);
                    set(level, new BlockPos(rightX, iy + h, rightZ), Blocks.DEEPSLATE_BRICKS);
                }
                set(level, new BlockPos(leftX, iy + 6, leftZ), Blocks.SOUL_LANTERN);
                set(level, new BlockPos(rightX, iy + 6, rightZ), Blocks.SOUL_LANTERN);
            }
            case TARGET_SURVIVAL -> {
                buildHubTree(level, leftX, iy + 1, leftZ);
                set(level, new BlockPos(rightX, iy + 1, rightZ), Blocks.CRAFTING_TABLE);
                set(level, new BlockPos(rightX, iy + 2, rightZ), Blocks.LANTERN);
            }
        }
    }

    private static void buildPortalArch(ServerLevel level, BlockPos baseCenter, double dirX, double dirZ, IslandTheme theme) {
        // Choose axis perpendicular to the bridge so the arch faces the player walking across the bridge!
        boolean alongX = Math.abs(dirZ) >= Math.abs(dirX);
        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        for (int side = -2; side <= 2; side++) {
            int x = alongX ? bx + side : bx;
            int z = alongX ? bz : bz + side;
            // Glowing threshold under portal
            set(level, new BlockPos(x, by - 1, z), Math.abs(side) <= 1 ? Blocks.SEA_LANTERN : theme.archBlock().get());
            if (Math.abs(side) == 2) {
                for (int h = 0; h <= 3; h++) {
                    set(level, new BlockPos(x, by + h, z), theme.archBlock().get());
                }
            } else {
                // Open walk-through interior (filled with live particles during tick!)
                for (int h = 0; h <= 3; h++) {
                    set(level, new BlockPos(x, by + h, z), Blocks.AIR);
                }
            }
            // Arch top crown
            set(level, new BlockPos(x, by + 4, z), Math.abs(side) == 0 ? Blocks.GLOWSTONE : theme.archBlock().get());
        }
    }

    private static void spawnIslandNpc(ServerLevel level, double x, double y, double z, float yaw, IslandTheme theme) {
        Villager npc = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        if (npc == null) {
            return;
        }
        npc.setPos(x, y, z);
        npc.setYRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setNoAi(true);
        npc.setSilent(true);
        npc.setPermanentlyInvulnerable(true);
        npc.setPersistenceRequired();
        npc.setCustomName(Component.literal("★ " + theme.title()).withStyle(theme.color(), ChatFormatting.BOLD));
        npc.setCustomNameVisible(true);
        npc.addTag(HUB_ENTITY_TAG);
        npc.addTag(NPC_TAG_PREFIX + theme.targetId());
        level.addFreshEntity(npc);
    }

    private static void spawnHologram(ServerLevel level, double x, double y, double z, Component text) {
        Display.TextDisplay holo = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
        if (holo == null) {
            return;
        }
        holo.setPos(x, y, z);
        holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        holo.setNoGravity(true);
        holo.setPermanentlyInvulnerable(true);
        holo.addTag(HUB_ENTITY_TAG);
        holo.setText(text);
        level.addFreshEntity(holo);
    }

    public static void emitPortalParticles(ServerLevel voidLevel) {
        for (IslandPortal portal : cachedPortals) {
            BlockPos p = portal.portalCenter();
            voidLevel.sendParticles(
                    portal.particle(),
                    p.getX() + 0.5,
                    p.getY() + 1.8,
                    p.getZ() + 0.5,
                    4,
                    0.75,
                    1.15,
                    0.75,
                    0.02
            );
        }
    }

    public static String getNpcTarget(Entity entity) {
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(NPC_TAG_PREFIX)) {
                return tag.substring(NPC_TAG_PREFIX.length());
            }
        }
        return null;
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        BlockState bs = block.defaultBlockState();
        if (!level.getBlockState(pos).equals(bs)) {
            level.setBlock(pos, bs, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public static Vec3 getSpawnPos() {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        return new Vec3(c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 6.5);
    }

    public static void markNeedsRebuild() {
        hubBuilt = false;
        cachedPortals = List.of();
    }
}
