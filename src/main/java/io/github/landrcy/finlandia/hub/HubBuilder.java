package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.FinlandiaMod;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds the monumental v5.0.1 <b>• finlandia • Grand Floating-Islands Sky Hub</b> inside
 * {@code finlandia:void_arena}:
 * <ul>
 *   <li>A lush central circular sky island (<b>radius 26</b>, 53x53 blocks) with a sleek underground
 *       emerald beacon shooting cleanly through a flush glowing quartz &amp; sea-lantern plaza medallion,
 *       4 persistent custom trees, flower beds, lantern posts, and cascading void waterfalls</li>
 *   <li><b>8 spacious themed mega floating islands</b> (<b>radius 17</b>, 35x35 blocks — 4.5x larger surface
 *       area than v4.0.0!) spaced cleanly every 45° for all 7 Minigames + Survival Overworld</li>
 *   <li>Wide 5-block arched stone &amp; oak sky-bridges, grand 7x6 walk-in shimmering portal arches,
 *       rich world-themed landmark architecture on every island, interactive Villager NPCs, and holograms</li>
 * </ul>
 */
public final class HubBuilder {

    public static final String TARGET_SURVIVAL = "survival";
    public static final String NPC_TAG_PREFIX = "finlandia_hub_npc:";
    private static final String HUB_ENTITY_TAG = "finlandia_hub_entity";

    public static final int MAIN_RADIUS = 26;
    public static final int SATELLITE_DIST = 74;
    public static final int SATELLITE_RADIUS = 17;
    private static final int SKY_CLEAR_RADIUS = SATELLITE_DIST + SATELLITE_RADIUS + 20;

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
            java.util.function.Supplier<Block> floorAccent,
            java.util.function.Supplier<Block> floorTrim,
            java.util.function.Supplier<Block> archBlock,
            java.util.function.Supplier<ParticleOptions> particle
    ) {}

    private static final List<IslandTheme> ISLAND_THEMES = List.of(
            new IslandTheme("bedwars", "Bed Wars", "Real Hypixel Maps: Ruins • Dreamgrove • Eastwood • Aquarium", ChatFormatting.RED,
                    () -> Blocks.STONE_BRICKS, () -> Blocks.SMOOTH_STONE, () -> Blocks.DYED_TERRACOTTA.red(),
                    () -> Blocks.RED_NETHER_BRICKS, () -> ParticleTypes.FLAME),
            new IslandTheme("makerswars", "Makers Wars II", "MineMakers v2.4.0 • 9 Arenas", ChatFormatting.GOLD,
                    () -> Blocks.POLISHED_ANDESITE, () -> Blocks.STONE_BRICKS, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.DEEPSLATE_BRICKS, () -> ParticleTypes.LAVA),
            new IslandTheme("pillars", "Pillars of Fortune", "8 Bedrock Pillars • Random Item / 1-6s • Solo+", ChatFormatting.LIGHT_PURPLE,
                    () -> Blocks.SMOOTH_STONE, () -> Blocks.POLISHED_DEEPSLATE, () -> Blocks.OBSIDIAN,
                    () -> Blocks.BEDROCK, () -> ParticleTypes.PORTAL),
            new IslandTheme("skywars", "SkyWars", "8 Floating Islands + Mid Citadel • Swords, Spears & Sky PvP!", ChatFormatting.AQUA,
                    () -> Blocks.GRASS_BLOCK, () -> Blocks.SMOOTH_QUARTZ, () -> Blocks.DIAMOND_BLOCK,
                    () -> Blocks.QUARTZ_BRICKS, () -> ParticleTypes.END_ROD),
            new IslandTheme("arbalist", "Dungeon of the Arbalist", "Command Realm v1.1.4 • 64+ Crossbows & Bosses!", ChatFormatting.DARK_PURPLE,
                    () -> Blocks.DEEPSLATE_BRICKS, () -> Blocks.CRACKED_DEEPSLATE_BRICKS, () -> Blocks.POLISHED_BLACKSTONE,
                    () -> Blocks.DEEPSLATE_TILES, () -> ParticleTypes.SOUL_FIRE_FLAME),
            new IslandTheme("ffa", "FFA", "16-Chunk Rotating World • Creative Kits & Elytra Sky-Drop!", ChatFormatting.YELLOW,
                    () -> Blocks.SMOOTH_QUARTZ, () -> Blocks.POLISHED_BLACKSTONE, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.QUARTZ_PILLAR, () -> ParticleTypes.FIREWORK),
            new IslandTheme(TARGET_SURVIVAL, "Survival Overworld", "Warp to Regular Survival World", ChatFormatting.GREEN,
                    () -> Blocks.GRASS_BLOCK, () -> Blocks.MOSS_BLOCK, () -> Blocks.OAK_LOG,
                    () -> Blocks.MOSSY_COBBLESTONE, () -> ParticleTypes.HAPPY_VILLAGER)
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
        // v5.3.0 underground beacon + 7-island heptagonal hub marker: BEACON at y-2, COPPER_BLOCK at y-4, AIR at y+1.
        // Older hubs (including 6-island REDSTONE_BLOCK & 5-island LAPIS_BLOCK) auto-refresh cleanly!
        boolean hasCurrentHub = voidLevel.getBlockState(c.offset(0, -2, 0)).is(Blocks.BEACON)
                && voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.COPPER_BLOCK.waxed().unaffected())
                && voidLevel.getBlockState(c.offset(0, 1, 0)).isAir();
        if (hubBuilt && !cachedPortals.isEmpty() && hasCurrentHub) {
            return;
        }
        hubBuilt = true;

        int cx = c.getX();
        int cy = c.getY();
        int cz = c.getZ();

        boolean isOverworldFallback = voidLevel.dimension().equals(Level.OVERWORLD);
        boolean isLegacyUpgrade = !hasCurrentHub
                && (voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.REDSTONE_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.LAPIS_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.AMETHYST_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.NETHERITE_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.GOLD_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -1, 0)).is(Blocks.DIAMOND_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -1, 0)).is(Blocks.EMERALD_BLOCK)
                || voidLevel.getBlockState(c).is(Blocks.BEACON));

        // 0a. Clear any previous hub entities AND any stray sky animals/mobs/items in the Hub volume!
        AABB wipeBox = new AABB(cx - 130, cy - 35, cz - 130, cx + 130, cy + 170, cz + 130);
        for (Entity e : voidLevel.getEntities((Entity) null, wipeBox,
                ent -> !(ent instanceof Player) && (
                        ent.entityTags().contains(HUB_ENTITY_TAG)
                                || ent.entityTags().contains("finlandia_hub_holo")
                                || ent instanceof Mob))) {
            e.discard();
        }

        // 0b. Fast chunk-section full-sky clear (skips empty void sections in O(1)!):
        // wipes ALL floating tree leaves, dirt peaks, or old Hub layout debris cleanly!
        int minClearY = (isOverworldFallback || isLegacyUpgrade) ? (cy - 18) : (cy + 1);
        int maxClearY = Math.min(voidLevel.getMaxY(), cy + 160);
        clearSkyCylinderFast(voidLevel, cx, cz, SKY_CLEAR_RADIUS, minClearY, maxClearY);

        // 1. Build Grand Central Sky Island (radius 26) with underground beacon
        buildCentralIsland(voidLevel, cx, cy, cz);

        // 2. Build 7 Massive Heptagonal Floating Islands + Wide Arched Sky-Bridges + Portals + NPCs + Landmarks
        List<IslandPortal> builtPortals = new ArrayList<>();
        int count = ISLAND_THEMES.size();
        for (int i = 0; i < count; i++) {
            IslandTheme theme = ISLAND_THEMES.get(i);
            // Angle 0 = North (-Z), moving clockwise evenly across all 7 islands
            double angleRad = Math.toRadians(i * (360.0 / count));
            double dirX = Math.sin(angleRad);
            double dirZ = -Math.cos(angleRad);

            int ix = cx + (int) Math.round(dirX * SATELLITE_DIST);
            int iz = cz + (int) Math.round(dirZ * SATELLITE_DIST);
            BlockPos islandCenter = new BlockPos(ix, cy, iz);

            buildArchedBridge(voidLevel, cx, cy, cz, dirX, dirZ, MAIN_RADIUS - 1, SATELLITE_DIST - SATELLITE_RADIUS + 2);
            buildSatelliteIsland(voidLevel, islandCenter, theme, dirX, dirZ);

            // Grand walk-in portal arch sits slightly back of center facing the approaching sky-bridge
            int px = ix + (int) Math.round(dirX * 3.0);
            int pz = iz + (int) Math.round(dirZ * 3.0);
            BlockPos portalCenter = new BlockPos(px, cy + 1, pz);
            buildPortalArch(voidLevel, portalCenter, dirX, dirZ, theme);

            // Spawn Villager NPC on a welcoming podium to the right of the bridge entrance
            double perpX = -dirZ;
            double perpZ = dirX;
            double npcX = ix - dirX * 7.5 + perpX * 4.5 + 0.5;
            double npcZ = iz - dirZ * 7.5 + perpZ * 4.5 + 0.5;
            BlockPos podiumPos = BlockPos.containing(npcX, cy, npcZ);
            set(voidLevel, podiumPos, Blocks.CHISELED_STONE_BRICKS);
            set(voidLevel, podiumPos.above(), Blocks.AIR);
            set(voidLevel, podiumPos.above(2), Blocks.AIR);
            float faceCenterYaw = (float) Math.toDegrees(Math.atan2(-(cx - npcX), cz - npcZ));
            spawnIslandNpc(voidLevel, npcX, cy + 1.0, npcZ, faceCenterYaw, theme);

            // Floating Hologram above the grand portal arch
            spawnHologram(voidLevel, px + 0.5, cy + 7.4, pz + 0.5,
                    Component.literal("★ " + theme.title() + " ★").withStyle(theme.color(), ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal(theme.subtitle()).withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("\n"))
                            .append(Component.literal("Walk through Portal or Right-Click NPC!").withStyle(ChatFormatting.YELLOW)));

            AABB triggerBox = new AABB(px - 1.8, cy + 0.8, pz - 1.8, px + 2.8, cy + 5.2, pz + 2.8);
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
        spawnHologram(voidLevel, cx + 0.5, cy + 6.0, cz - 5.5,
                Component.literal("• " + FinlandiaMod.SERVER_NAME + " •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(" v" + FinlandiaMod.getModVersion()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal("\n"))
                        .append(Component.literal("6 Authentic Minigames + Survival Overworld").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Cross any Grand Sky-Bridge or Right-Click ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("★ Game Selector").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

        cachedPortals = Collections.unmodifiableList(builtPortals);
        FinlandiaMod.LOGGER.info("Built • finlandia • v{} Grand Sky Hub (center r={}, {} mega islands r={} at d={}, underground beacon).",
                FinlandiaMod.getModVersion(), MAIN_RADIUS, builtPortals.size(), SATELLITE_RADIUS, SATELLITE_DIST);
    }

    /**
     * Ultra-fast chunk-section cylinder clear: skips empty void sections in O(1) via {@link LevelChunkSection#hasOnlyAir()},
     * while vaporizing any floating Overworld tree leaves, dirt peaks, or old Hub debris across the entire sky!
     */
    private static void clearSkyCylinderFast(ServerLevel level, int cx, int cz, int radius, int minY, int maxY) {
        int minChunkX = (cx - radius) >> 4;
        int maxChunkX = (cx + radius) >> 4;
        int minChunkZ = (cz - radius) >> 4;
        int maxChunkZ = (cz + radius) >> 4;
        int radSq = radius * radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = chunkX << 4;
                int baseZ = chunkZ << 4;

                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection section = sections[si];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }
                    int secBaseY = chunkMinY + (si << 4);
                    if (secBaseY + 15 < minY || secBaseY > maxY) {
                        continue;
                    }
                    int lyStart = Math.max(0, minY - secBaseY);
                    int lyEnd = Math.min(15, maxY - secBaseY);
                    for (int ly = lyStart; ly <= lyEnd; ly++) {
                        int wy = secBaseY + ly;
                        for (int lx = 0; lx < 16; lx++) {
                            int dx = (baseX + lx) - cx;
                            int dxSq = dx * dx;
                            if (dxSq > radSq) continue;
                            for (int lz = 0; lz < 16; lz++) {
                                int dz = (baseZ + lz) - cz;
                                if (dxSq + dz * dz > radSq) continue;
                                if (!section.getBlockState(lx, ly, lz).isAir()) {
                                    level.setBlock(cursor.set(baseX + lx, wy, baseZ + lz),
                                            air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Sweeps any stray non-hub animals/mobs (sheep, cows, wolves, monsters) from the Hub sky volume.
     */
    public static void sweepStrayHubMobs(ServerLevel level) {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        AABB box = new AABB(
                c.getX() - 125, c.getY() - 30, c.getZ() - 125,
                c.getX() + 125, Math.min(level.getMaxY(), c.getY() + 170), c.getZ() + 125);
        for (Entity e : level.getEntities((Entity) null, box,
                ent -> ent instanceof Mob && !ent.entityTags().contains(HUB_ENTITY_TAG))) {
            e.discard();
        }
    }

    private static void buildCentralIsland(ServerLevel level, int cx, int cy, int cz) {
        // Organic tapered rocky floating underside + grand 53x53 multi-ring plaza
        for (int dy = -13; dy <= 0; dy++) {
            double r = dy == 0 ? MAIN_RADIUS : Math.max(2.5, MAIN_RADIUS + dy * 1.85);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    // Organic underside taper wobble for dramatic natural sky-island cliff shape
                    double wobble = dy < -1 ? Math.sin(dx * 0.45) * Math.cos(dz * 0.45) * 1.15 : 0.0;
                    if (dist > r + 0.35 + wobble) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                    Block block;
                    if (dy == 0) {
                        if (dist > MAIN_RADIUS - 1.4) {
                            block = Blocks.POLISHED_DEEPSLATE;
                        } else if (dist < 4.5) {
                            block = Blocks.QUARTZ_BLOCK;
                        } else if (dist < 7.0) {
                            block = ((dx + dz) & 1) == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.SMOOTH_QUARTZ;
                        } else if (isOnHubPath(dx, dz)) {
                            block = ((dx + dz) & 1) == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS;
                        } else if (dist < 19.5) {
                            block = ((dx * 7 + dz * 13) % 9 == 0) ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                        } else {
                            block = ((dx + dz) & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
                        }
                    } else if (dy == -1) {
                        block = (dist < 20.0 ? Blocks.DIRT : Blocks.STONE);
                    } else if (dy >= -4) {
                        block = ((dx + dz + dy) % 3 == 0) ? Blocks.COBBLESTONE : Blocks.STONE;
                    } else if (dy >= -8) {
                        block = ((dx + dz + dy) % 2 == 0) ? Blocks.DEEPSLATE : Blocks.COBBLESTONE;
                    } else {
                        block = Blocks.DEEPSLATE;
                    }
                    set(level, pos, block);
                }
            }
        }

        // Clear generous air dome above central island
        for (int dy = 1; dy <= 14; dy++) {
            for (int dx = -MAIN_RADIUS; dx <= MAIN_RADIUS; dx++) {
                for (int dz = -MAIN_RADIUS; dz <= MAIN_RADIUS; dz++) {
                    if (dx * dx + dz * dz <= MAIN_RADIUS * MAIN_RADIUS) {
                        set(level, new BlockPos(cx + dx, cy + dy, cz + dz), Blocks.AIR);
                    }
                }
            }
        }

        // Sleek UNDERGROUND emerald beacon monument — buried below the plaza floor so ONLY
        // the flush glowing cyan glass tile & beacon beam rise seamlessly out of the center!
        set(level, new BlockPos(cx, cy - 4, cz), Blocks.COPPER_BLOCK.waxed().unaffected()); // v5.3.0 7-island heptagonal hub marker
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCenter = (dx == 0 && dz == 0);
                set(level, new BlockPos(cx + dx, cy - 3, cz + dz), Blocks.EMERALD_BLOCK);
                set(level, new BlockPos(cx + dx, cy - 2, cz + dz), isCenter ? Blocks.BEACON : Blocks.QUARTZ_BLOCK);
                set(level, new BlockPos(cx + dx, cy - 1, cz + dz), isCenter ? Blocks.STAINED_GLASS.lightBlue() : Blocks.SMOOTH_QUARTZ);
                set(level, new BlockPos(cx + dx, cy, cz + dz), isCenter ? Blocks.STAINED_GLASS.lightBlue() : Blocks.SEA_LANTERN);
                set(level, new BlockPos(cx + dx, cy + 1, cz + dz), Blocks.AIR);
            }
        }

        // 4 decorative tall custom trees + flower gardens placed nicely between the radial avenues!
        for (int i = 0; i < 4; i++) {
            double ang = Math.toRadians(i * 90.0 + 22.5);
            int tx = cx + (int) Math.round(Math.sin(ang) * 14.5);
            int tz = cz + (int) Math.round(-Math.cos(ang) * 14.5);
            buildTallTree(level, tx, cy + 1, tz, i % 2 == 0 ? Blocks.OAK_LOG : Blocks.BIRCH_LOG,
                    i % 2 == 0 ? Blocks.OAK_LEAVES : Blocks.BIRCH_LEAVES);

            // Complementary flower & bush cluster in the opposite half-sector
            double fang = Math.toRadians(i * 90.0 + 67.5);
            int fx = cx + (int) Math.round(Math.sin(fang) * 14.0);
            int fz = cz + (int) Math.round(-Math.cos(fang) * 14.0);
            set(level, new BlockPos(fx, cy + 1, fz), Blocks.FLOWERING_AZALEA);
            set(level, new BlockPos(fx + 1, cy + 1, fz), Blocks.CORNFLOWER);
            set(level, new BlockPos(fx - 1, cy + 1, fz), Blocks.POPPY);
            set(level, new BlockPos(fx, cy + 1, fz + 1), Blocks.BLUE_ORCHID);
            set(level, new BlockPos(fx, cy + 1, fz - 1), Blocks.OXEYE_DAISY);
        }

        // 8 elegant stone lantern posts framing the outer plaza promenade
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0 + 22.5);
            int lx = cx + (int) Math.round(Math.sin(ang) * 21.0);
            int lz = cz + (int) Math.round(-Math.cos(ang) * 21.0);
            set(level, new BlockPos(lx, cy + 1, lz), Blocks.POLISHED_DEEPSLATE_WALL);
            set(level, new BlockPos(lx, cy + 2, lz), Blocks.STONE_BRICK_WALL);
            set(level, new BlockPos(lx, cy + 3, lz), Blocks.OAK_FENCE);
            set(level, new BlockPos(lx, cy + 4, lz), Blocks.LANTERN);
        }

        // 4 scenic waterfalls cascading off the outer edge into the void
        for (int i = 0; i < 4; i++) {
            double ang = Math.toRadians(i * 90.0 + 22.5);
            int wx = cx + (int) Math.round(Math.sin(ang) * (MAIN_RADIUS - 1.5));
            int wz = cz + (int) Math.round(-Math.cos(ang) * (MAIN_RADIUS - 1.5));
            set(level, new BlockPos(wx, cy, wz), Blocks.WATER);
        }
    }

    private static boolean isOnHubPath(int dx, int dz) {
        double angle = Math.atan2(dx, -dz);
        if (angle < 0) angle += Math.PI * 2.0;
        double step = (Math.PI * 2.0) / ISLAND_THEMES.size();
        double nearest = Math.round(angle / step) * step;
        double distFromRay = Math.abs(Math.sin(angle - nearest)) * Math.sqrt(dx * dx + dz * dz);
        return distFromRay <= 2.35;
    }

    private static void buildTallTree(ServerLevel level, int tx, int ty, int tz, Block log, Block leaves) {
        for (int h = 0; h < 6; h++) {
            set(level, new BlockPos(tx, ty + h, tz), log);
        }
        BlockState leafState = leaves.defaultBlockState();
        if (leafState.hasProperty(LeavesBlock.PERSISTENT)) {
            leafState = leafState.setValue(LeavesBlock.PERSISTENT, true);
        }
        for (int dy = 3; dy <= 7; dy++) {
            int rad = (dy == 3 || dy == 4) ? 2 : (dy <= 6 ? 1 : 0);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (rad == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    BlockPos p = new BlockPos(tx + dx, ty + dy, tz + dz);
                    if (level.getBlockState(p).isAir()) {
                        level.setBlock(p, leafState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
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
        for (double s = startDist; s <= endDist; s += 0.45) {
            double t = (s - startDist) / len;
            // Graceful rising stone & oak arch (+3 blocks at the apex)
            int archY = cy + (int) Math.round(Math.sin(t * Math.PI) * 3.0);
            for (double w = -2.0; w <= 2.0; w += 0.5) {
                int bx = cx + (int) Math.round(dirX * s + perpX * w);
                int bz = cz + (int) Math.round(dirZ * s + perpZ * w);
                boolean edge = Math.abs(w) >= 1.75;
                boolean centerStripe = Math.abs(w) <= 0.25;
                Block deck = edge ? Blocks.STONE_BRICKS : (centerStripe ? Blocks.SMOOTH_STONE : Blocks.OAK_PLANKS);
                set(level, new BlockPos(bx, archY, bz), deck);
                set(level, new BlockPos(bx, archY - 1, bz), edge ? Blocks.POLISHED_DEEPSLATE : Blocks.SPRUCE_PLANKS);
                for (int hy = 1; hy <= 5; hy++) {
                    set(level, new BlockPos(bx, archY + hy, bz), Blocks.AIR);
                }
                if (edge) {
                    set(level, new BlockPos(bx, archY + 1, bz), Blocks.OAK_FENCE);
                    if (Math.abs(t - 0.5) < 0.035 || Math.abs(t - 0.25) < 0.03 || Math.abs(t - 0.75) < 0.03) {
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

        // Massive 35x35 floating island deck + sculpted organic rocky underside (dy = -11..0)
        for (int dy = -11; dy <= 0; dy++) {
            double r = dy == 0 ? SATELLITE_RADIUS : Math.max(2.0, SATELLITE_RADIUS + dy * 1.35);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double wobble = dy < -1 ? Math.sin(dx * 0.5 + dz * 0.35) * 1.1 : 0.0;
                    if (dist > r + 0.35 + wobble) continue;
                    BlockPos p = new BlockPos(ix + dx, iy + dy, iz + dz);
                    Block b;
                    if (dy == 0) {
                        if (dist > SATELLITE_RADIUS - 1.5) {
                            b = theme.floorTrim().get();
                        } else if (dist > SATELLITE_RADIUS - 3.0) {
                            b = theme.floorAccent().get();
                        } else if (((dx + dz) & 3) == 0 && theme.floorAccent().get() != Blocks.POWDER_SNOW) {
                            b = theme.floorAccent().get();
                        } else {
                            b = theme.floorMain().get();
                        }
                    } else if (dy == -1) {
                        b = (theme.floorMain().get() == Blocks.GRASS_BLOCK) ? Blocks.DIRT : Blocks.STONE;
                    } else if (dy >= -4) {
                        b = ((dx + dz + dy) % 3 == 0) ? Blocks.COBBLESTONE : Blocks.STONE;
                    } else {
                        b = ((dx + dz + dy) & 1) == 0 ? Blocks.COBBLESTONE : Blocks.DEEPSLATE;
                    }
                    set(level, p, b);
                }
            }
        }

        // Clear generous 16-block headroom above the entire mega island
        for (int dy = 1; dy <= 16; dy++) {
            for (int dx = -SATELLITE_RADIUS; dx <= SATELLITE_RADIUS; dx++) {
                for (int dz = -SATELLITE_RADIUS; dz <= SATELLITE_RADIUS; dz++) {
                    if (dx * dx + dz * dz <= SATELLITE_RADIUS * SATELLITE_RADIUS) {
                        set(level, new BlockPos(ix + dx, iy + dy, iz + dz), Blocks.AIR);
                    }
                }
            }
        }

        // Paved central welcoming avenue from bridge entry to portal arch
        double perpX = -dirZ;
        double perpZ = dirX;
        for (double f = -SATELLITE_RADIUS + 1; f <= 3.0; f += 0.5) {
            for (double w = -2.0; w <= 2.0; w += 0.5) {
                int ax = ix + (int) Math.round(dirX * f + perpX * w);
                int az = iz + (int) Math.round(dirZ * f + perpZ * w);
                set(level, new BlockPos(ax, iy, az),
                        Math.abs(w) >= 1.6 ? theme.floorTrim().get() : Blocks.SMOOTH_STONE);
            }
        }

        // Landmark coordinates on the spacious left, right, and rear wings!
        BlockPos leftWing = offsetLocal(ix, iy, iz, dirX, dirZ, 1.0, 10.0);
        BlockPos rightWing = offsetLocal(ix, iy, iz, dirX, dirZ, 1.0, -10.0);
        BlockPos backFocal = offsetLocal(ix, iy, iz, dirX, dirZ, 11.5, 0.0);
        BlockPos frontLeft = offsetLocal(ix, iy, iz, dirX, dirZ, -8.0, 9.0);
        BlockPos frontRight = offsetLocal(ix, iy, iz, dirX, dirZ, -8.0, -9.0);

        // Warm perimeter lantern posts on every mega island
        for (BlockPos lp : List.of(frontLeft, frontRight)) {
            set(level, lp.above(1), Blocks.STONE_BRICK_WALL);
            set(level, lp.above(2), Blocks.OAK_FENCE);
            set(level, lp.above(3), Blocks.LANTERN);
        }

        // Signature grand landmark builds unique to each mega island!
        switch (theme.targetId()) {
            case "bedwars" -> buildBedWarsLandmarks(level, leftWing, rightWing, backFocal);
            case "makerswars" -> buildMakersWarsLandmarks(level, leftWing, rightWing, backFocal);
            case "arbalist" -> buildArbalistLandmarks(level, leftWing, rightWing, backFocal);
            case "islandfall" -> buildIslandFallLandmarks(level, leftWing, rightWing, backFocal);
            case "pillars" -> buildPillarsLandmarks(level, leftWing, rightWing, backFocal);
            case "skywars" -> buildSkyWarsLandmarks(level, leftWing, rightWing, backFocal);
            case "ffa" -> buildFfaLandmarks(level, leftWing, rightWing, backFocal);
            case "spleef" -> buildSpleefLandmarks(level, leftWing, rightWing, backFocal);
            case "elytrarace" -> buildElytraLandmarks(level, backFocal, leftWing, rightWing, perpX, perpZ);
            case TARGET_SURVIVAL -> buildSurvivalLandmarks(level, leftWing, rightWing, backFocal);
            default -> {}
        }
    }

    private static void buildBedWarsLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Left: Red fortress watchtower with wool banners & mini bed shrine
        buildMiniTower(level, left, Blocks.RED_NETHER_BRICKS, Blocks.STONE_BRICKS, Blocks.WOOL.red(), 7);
        // Right: Blue fortress watchtower with diamond pedestal
        buildMiniTower(level, right, Blocks.PRISMARINE_BRICKS, Blocks.STONE_BRICKS, Blocks.WOOL.blue(), 7);
        // Rear: Grand Emerald & Diamond Forge Pavilion
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, back.offset(dx, 0, dz), (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
            }
        }
        set(level, back.above(1), Blocks.EMERALD_BLOCK);
        set(level, back.above(2), Blocks.DIAMOND_BLOCK);
        set(level, back.above(3), Blocks.SEA_LANTERN);
        for (int[] c : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            for (int h = 1; h <= 4; h++) {
                set(level, back.offset(c[0], h, c[1]), h == 4 ? Blocks.LANTERN : Blocks.STONE_BRICKS);
            }
        }
    }

    private static void buildMakersWarsLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Twin magma-lit forge pillars + blacksmith anvils
        buildMiniTower(level, left, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.GOLD_BLOCK, 6);
        buildMiniTower(level, right, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.GOLD_BLOCK, 6);
        set(level, left.offset(0, 1, 2), Blocks.ANVIL);
        set(level, right.offset(0, 1, -2), Blocks.BLAST_FURNACE);
        // Rear colosseum crest
        for (int dx = -3; dx <= 3; dx++) {
            for (int h = 1; h <= (Math.abs(dx) <= 1 ? 5 : 3); h++) {
                Block b = h == 1 ? Blocks.DEEPSLATE_BRICKS : (dx == 0 && h == 3 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_ANDESITE);
                set(level, back.offset(dx, h, 0), b);
            }
        }
        set(level, back.above(6), Blocks.GOLD_BLOCK);
        set(level, back.above(7), Blocks.LANTERN);
    }

    private static void buildArbalistLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Ancient mossy dungeon watchtower & archery target gallery
        buildMiniTower(level, left, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.SOUL_LANTERN, 8);
        buildMiniTower(level, right, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.SOUL_LANTERN, 6);
        // Target practice wall at rear
        for (int dx = -3; dx <= 3; dx++) {
            for (int h = 1; h <= 4; h++) {
                Block b = (h == 2 && (dx == -2 || dx == 0 || dx == 2)) ? Blocks.TARGET : Blocks.MOSSY_STONE_BRICKS;
                set(level, back.offset(dx, h, 0), b);
            }
            set(level, back.offset(dx, 5, 0), (dx % 2 == 0) ? Blocks.MOSSY_STONE_BRICK_WALL : Blocks.SOUL_LANTERN);
        }
    }

    private static void buildIslandFallLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Giant TNT pyramids + floating mini sky-islets
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, left.offset(dx, 1, dz), Blocks.TNT);
            }
        }
        set(level, left.above(2), Blocks.TNT);
        set(level, left.above(3), Blocks.REDSTONE_BLOCK);
        buildTallTree(level, right.getX(), right.getY() + 1, right.getZ(), Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        // Dramatic floating mini rock hovering 6 blocks above the rear!
        for (int dy = 5; dy <= 7; dy++) {
            int rad = dy == 7 ? 2 : (dy == 6 ? 1 : 0);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    set(level, back.offset(dx, dy, dz), dy == 7 ? Blocks.GRASS_BLOCK : Blocks.COBBLESTONE);
                }
            }
        }
        set(level, back.above(8), Blocks.TNT);
        set(level, back.above(9), Blocks.LANTERN);
    }

    private static void buildPillarsLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Cluster of iconic bedrock & obsidian Pillars of Fortune crowned with treasure blocks!
        int[][] pillars = {
                {left.getX(), left.getZ(), 9},
                {left.getX() + 3, left.getZ() - 2, 6},
                {right.getX(), right.getZ(), 8},
                {right.getX() - 3, right.getZ() + 2, 6},
                {back.getX(), back.getZ(), 11},
                {back.getX() - 3, back.getZ(), 7},
                {back.getX() + 3, back.getZ(), 7}
        };
        Block[] crowns = {Blocks.DIAMOND_BLOCK, Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK,
                Blocks.AMETHYST_BLOCK, Blocks.SEA_LANTERN, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK};
        for (int i = 0; i < pillars.length; i++) {
            int px = pillars[i][0], pz = pillars[i][1], h = pillars[i][2];
            for (int y = 1; y <= h; y++) {
                set(level, new BlockPos(px, back.getY() + y, pz), (y % 3 == 0) ? Blocks.OBSIDIAN : Blocks.BEDROCK);
            }
            set(level, new BlockPos(px, back.getY() + h + 1, pz), crowns[i]);
        }
    }

    private static void buildSkyWarsLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Twin sky-citadel watchtowers with gold & diamond beacons
        buildMiniTower(level, left, Blocks.QUARTZ_PILLAR, Blocks.SMOOTH_QUARTZ, Blocks.DIAMOND_BLOCK, 7);
        buildMiniTower(level, right, Blocks.QUARTZ_PILLAR, Blocks.SMOOTH_QUARTZ, Blocks.GOLD_BLOCK, 7);
        // Hovering miniature SkyWars floating island crowned with a Legendary Chest shrine & oak tree!
        for (int dy = 4; dy <= 7; dy++) {
            int rad = dy == 7 ? 3 : (dy == 6 ? 2 : (dy == 5 ? 1 : 0));
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 1) continue;
                    Block b = dy == 7 ? ((Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? Blocks.GOLD_BLOCK : Blocks.GRASS_BLOCK)
                            : (dy == 6 ? Blocks.DIRT : Blocks.STONE);
                    set(level, back.offset(dx, dy, dz), b);
                }
            }
        }
        set(level, back.above(8), Blocks.CHEST);
        set(level, back.offset(-2, 8, 0), Blocks.CHEST);
        set(level, back.offset(2, 8, 0), Blocks.CHEST);
        set(level, back.above(9), Blocks.AIR);
        set(level, back.offset(0, 8, 2), Blocks.ENCHANTING_TABLE);
        set(level, back.offset(0, 1, 0), Blocks.SEA_LANTERN);
    }

    private static void buildFfaLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Twin Quartz & Gold Elytra Sky-Drop launch spires with cyan stained-glass wing crests
        buildMiniTower(level, left, Blocks.QUARTZ_PILLAR, Blocks.GOLD_BLOCK, Blocks.SEA_LANTERN, 8);
        buildMiniTower(level, right, Blocks.QUARTZ_PILLAR, Blocks.GOLD_BLOCK, Blocks.SEA_LANTERN, 8);
        for (int s : new int[]{-2, 2}) {
            set(level, left.offset(s, 7, 0), Blocks.STAINED_GLASS.cyan());
            set(level, left.offset(s, 8, 0), Blocks.STAINED_GLASS.lightBlue());
            set(level, right.offset(s, 7, 0), Blocks.STAINED_GLASS.cyan());
            set(level, right.offset(s, 8, 0), Blocks.STAINED_GLASS.lightBlue());
        }
        // Rear Kit-Builder Forge Pavilion: Enchanting Table, Bookshelves, Anvil & soaring Gold/Diamond crest
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                set(level, back.offset(dx, 0, dz), rim ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_QUARTZ);
            }
        }
        set(level, back.above(1), Blocks.ENCHANTING_TABLE);
        set(level, back.offset(-2, 1, 0), Blocks.BOOKSHELF);
        set(level, back.offset(2, 1, 0), Blocks.BOOKSHELF);
        set(level, back.offset(0, 1, 2), Blocks.ANVIL);
        for (int[] c : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            for (int h = 1; h <= 4; h++) {
                set(level, back.offset(c[0], h, c[1]), h == 4 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_PILLAR);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            set(level, back.offset(dx, 5, 0), dx == 0 ? Blocks.DIAMOND_BLOCK : Blocks.GOLD_BLOCK);
        }
    }

    private static void buildSpleefLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Frosted ice crystal spires & snow-golem guardians
        buildMiniTower(level, left, Blocks.BLUE_ICE, Blocks.PACKED_ICE, Blocks.SEA_LANTERN, 7);
        buildMiniTower(level, right, Blocks.BLUE_ICE, Blocks.PACKED_ICE, Blocks.SEA_LANTERN, 7);
        // Rear icy stadium arch & snowmen
        for (int dx = -3; dx <= 3; dx++) {
            int archH = 5 - Math.abs(dx) / 2;
            set(level, back.offset(dx, archH, 0), Math.abs(dx) <= 1 ? Blocks.SEA_LANTERN : Blocks.BLUE_ICE);
            if (Math.abs(dx) == 3) {
                for (int y = 1; y < archH; y++) {
                    set(level, back.offset(dx, y, 0), Blocks.PACKED_ICE);
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            set(level, back.offset(side * 2, 1, 0), Blocks.SNOW_BLOCK);
            set(level, back.offset(side * 2, 2, 0), Blocks.SNOW_BLOCK);
            set(level, back.offset(side * 2, 3, 0), Blocks.PUMPKIN);
        }
    }

    private static void buildElytraLandmarks(ServerLevel level, BlockPos back, BlockPos left, BlockPos right, double perpX, double perpZ) {
        // Massive golden aerial boost ring + twin flanking quartz/gold checkpoint rings!
        buildFloatingRing(level, back.above(8), perpX, perpZ, 4.5, Blocks.GOLD_BLOCK, Blocks.GLOWSTONE);
        buildFloatingRing(level, left.above(6), perpX, perpZ, 3.0, Blocks.QUARTZ_BLOCK, Blocks.SEA_LANTERN);
        buildFloatingRing(level, right.above(6), perpX, perpZ, 3.0, Blocks.QUARTZ_BLOCK, Blocks.SEA_LANTERN);
    }

    private static void buildFloatingRing(ServerLevel level, BlockPos center, double perpX, double perpZ, double radius, Block primary, Block glow) {
        int steps = 20;
        for (int a = 0; a < steps; a++) {
            double ra = Math.toRadians(a * (360.0 / steps));
            int rx = center.getX() + (int) Math.round(perpX * Math.cos(ra) * radius);
            int ry = center.getY() + (int) Math.round(Math.sin(ra) * radius);
            int rz = center.getZ() + (int) Math.round(perpZ * Math.cos(ra) * radius);
            set(level, new BlockPos(rx, ry, rz), (a % 4 == 0) ? glow : primary);
        }
    }

    private static void buildSurvivalLandmarks(ServerLevel level, BlockPos left, BlockPos right, BlockPos back) {
        // Lush grove on left, cozy survival cabin on right, campfire & pond in rear
        buildTallTree(level, left.getX(), left.getY() + 1, left.getZ(), Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        buildTallTree(level, back.getX() - 2, back.getY() + 1, back.getZ(), Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
        // Cozy 5x5 wooden survival cottage on the right wing
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                set(level, right.offset(dx, 0, dz), Blocks.COBBLESTONE);
                if (wall) {
                    for (int h = 1; h <= 3; h++) {
                        boolean door = (dx == 0 && dz == -2 && h <= 2);
                        boolean win = (!corner && h == 2 && (dx == 0 || dz == 0) && !door);
                        Block b = door ? Blocks.AIR : (corner ? Blocks.OAK_LOG : (win ? Blocks.GLASS : Blocks.OAK_PLANKS));
                        set(level, right.offset(dx, h, dz), b);
                    }
                }
                set(level, right.offset(dx, 4, dz), Blocks.SPRUCE_PLANKS);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, right.offset(dx, 5, dz), Blocks.SPRUCE_SLAB);
            }
        }
        set(level, right.offset(0, 1, 0), Blocks.CRAFTING_TABLE);
        set(level, right.offset(1, 1, 0), Blocks.FURNACE);
        set(level, back.above(1), Blocks.CAMPFIRE);
        set(level, back.offset(2, 0, 0), Blocks.WATER);
        set(level, back.offset(3, 0, 0), Blocks.WATER);
    }

    private static void buildMiniTower(ServerLevel level, BlockPos base, Block pillar, Block body, Block crown, int height) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                for (int h = 1; h <= height; h++) {
                    if (h == height && !corner && !(dx == 0 && dz == 0)) continue;
                    Block b;
                    if (h == height && dx == 0 && dz == 0) {
                        b = crown;
                    } else if (corner) {
                        b = pillar;
                    } else if (dx == 0 && dz == 0 && h < height - 1) {
                        b = Blocks.AIR;
                    } else {
                        b = (h == 1 || h == height - 1) ? pillar : body;
                    }
                    set(level, base.offset(dx, h, dz), b);
                }
            }
        }
    }

    private static BlockPos offsetLocal(int ix, int iy, int iz, double dirX, double dirZ, double forward, double right) {
        double perpX = -dirZ;
        double perpZ = dirX;
        int x = ix + (int) Math.round(dirX * forward + perpX * right);
        int z = iz + (int) Math.round(dirZ * forward + perpZ * right);
        return new BlockPos(x, iy, z);
    }

    private static void buildPortalArch(ServerLevel level, BlockPos baseCenter, double dirX, double dirZ, IslandTheme theme) {
        boolean alongX = Math.abs(dirZ) >= Math.abs(dirX);
        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        // Grand 7-wide x 6-tall walk-in portal arch with glowing threshold
        for (int side = -3; side <= 3; side++) {
            int x = alongX ? bx + side : bx;
            int z = alongX ? bz : bz + side;
            set(level, new BlockPos(x, by - 1, z), Math.abs(side) <= 2 ? Blocks.SEA_LANTERN : theme.archBlock().get());
            if (Math.abs(side) == 3) {
                for (int h = 0; h <= 4; h++) {
                    set(level, new BlockPos(x, by + h, z), theme.archBlock().get());
                }
            } else {
                for (int h = 0; h <= 4; h++) {
                    set(level, new BlockPos(x, by + h, z), Blocks.AIR);
                }
            }
            set(level, new BlockPos(x, by + 5, z), Math.abs(side) <= 1 ? Blocks.GLOWSTONE : theme.archBlock().get());
        }
        // Decorative spire finials atop arch pillars
        for (int side : new int[]{-3, 3}) {
            int x = alongX ? bx + side : bx;
            int z = alongX ? bz : bz + side;
            set(level, new BlockPos(x, by + 6, z), Blocks.LANTERN);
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
                    p.getY() + 2.2,
                    p.getZ() + 0.5,
                    6,
                    1.05,
                    1.55,
                    1.05,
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
        int flags = (block instanceof net.minecraft.world.level.block.CrossCollisionBlock
                || block instanceof net.minecraft.world.level.block.WallBlock)
                ? Block.UPDATE_CLIENTS
                : (Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!level.getBlockState(pos).equals(bs) || flags == Block.UPDATE_CLIENTS) {
            level.setBlock(pos, bs, flags);
        }
    }

    public static Vec3 getSpawnPos() {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        return new Vec3(c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 7.5);
    }

    public static void markNeedsRebuild() {
        hubBuilt = false;
        cachedPortals = List.of();
    }
}
