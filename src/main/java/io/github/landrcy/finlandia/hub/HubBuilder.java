package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Builds the monumental v5.4.1 <b>• finlandia • Grand Realms Sky Hub</b> inside
 * {@code finlandia:void_arena}, faithfully sculpted from the Grand Archipelago blueprint:
 * <ul>
 *   <li><b>Central Celestial Gothic Citadel Hub</b> ({@code r=24}, flush walkable plateau with zero
 *       exposed dirt, organic inverted-mountain underside with hanging glow-berries, flush Emerald Beacon
 *       medallion, 4 buttressed Gothic oxidized-copper spires cleanly placed on half-angles between
 *       walkways, 4 organic Cherry &amp; Ancient Oak trees, 4 cascading cliff waterfalls, and a colossal
 *       3D Royal Emerald &amp; Gold Crown hovering overhead)</li>
 *   <li><b>8 Closer Bespoke Satellite Realms</b> ({@code d=68}, {@code r=19}): Dungeon of the
 *       Arbalist Blackstone Boss Citadel, Bed Wars Dual-Fortress &amp; Giant Beds, SkyWars 5-Island
 *       Vertical Cluster, Pillars of Fortune 24-Block Amethyst Monoliths, Makers Wars II Roman
 *       Colosseum &amp; Sealed Volcano, FFA Twin Elytra Citadel &amp; Chunk Diorama, The Pit Gladiator
 *       Colosseum &amp; Sky-Dome, and Survival Overworld Snow Peak, Oriented Windmill &amp; Golden Wheat
 *       Farmhouse — every building cleanly zoned behind/flanking the open portal plaza!</li>
 *   <li><b>16 Grounded Slime Launch Pads</b> (8 outbound Hub → Realm + 8 return Realm → Hub) with
 *       snappy parabolic sky-arc particle trails for buttery-smooth zero-fall-damage flight</li>
 *   <li><b>Multi-Layered Ornate Gothic Portals</b> (9×9 sculpted arches with glowing thresholds,
 *       stair corbels, colored glass energy rims, and dual-layer swirling vortex particles) + interactive NPCs</li>
 * </ul>
 */
public final class HubBuilder {

    public static final String TARGET_SURVIVAL = "survival";
    public static final String NPC_TAG_PREFIX = "finlandia_hub_npc:";
    private static final String HUB_ENTITY_TAG = "finlandia_hub_entity";

    public static final int MAIN_RADIUS = AlpineSakuraHubCenter.HUB_RAD;
    public static final int SATELLITE_DIST = 88;
    public static final int SATELLITE_RADIUS = 17;
    public static final double HUB_RIM_PAD_RADIUS = 32.5;
    private static final int SKY_CLEAR_RADIUS = SATELLITE_DIST + SATELLITE_RADIUS + 34;
    // Always wipe the full historical radius (covers older v5.3.2/v5.4.0 d=92 & v5.5.0 d=72 islands!)
    private static final int LEGACY_WIPE_RADIUS = 160;

    private static final Set<Heightmap.Types> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE
    );

    public record IslandPortal(
            String targetId,
            String title,
            ChatFormatting color,
            BlockPos islandCenter,
            BlockPos portalCenter,
            AABB triggerBox,
            ParticleOptions particle,
            int vortexColorRgb,
            boolean alongX
    ) {}

    public record LaunchPad(
            String id,
            String targetLabel,
            ChatFormatting color,
            BlockPos padCenter,
            AABB triggerBox,
            Vec3 destPos,
            double apexY,
            boolean outbound,
            int arcColorRgb
    ) {}

    public record ElytraLaunchPad(
            BlockPos padCenter,
            AABB triggerBox,
            double peakY
    ) {}

    private record IslandTheme(
            String targetId,
            String title,
            String subtitle,
            ChatFormatting color,
            int yOffset,
            int rgb,
            Supplier<Block> archBlock,
            Supplier<Block> accentBlock,
            Supplier<Block> stairBlock,
            Supplier<Block> wallBlock,
            Supplier<Block> glowBlock,
            Supplier<Block> paneBlock,
            Supplier<Block> floorGlass,
            Supplier<Block> lanternBlock,
            Supplier<ParticleOptions> particle
    ) {}

    private static final List<IslandTheme> ISLAND_THEMES = List.of(
            new IslandTheme("arbalist", "Dungeon of the Arbalist", "Medieval Archery Keep • 150 Rooms • 64+ Crossbows",
                    ChatFormatting.AQUA, 3, 0x22D3EE,
                    () -> Blocks.STONE_BRICKS, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.STONE_BRICK_STAIRS, () -> Blocks.STONE_BRICK_WALL,
                    () -> Blocks.SEA_LANTERN, () -> Blocks.STAINED_GLASS_PANE.cyan(), () -> Blocks.STAINED_GLASS.cyan(),
                    () -> Blocks.LANTERN, () -> ParticleTypes.SOUL_FIRE_FLAME),
            new IslandTheme("bedwars", "Bed Wars", "Red vs Blue Forts • 7 Maps • 8 Modes",
                    ChatFormatting.RED, 1, 0xFF4538,
                    () -> Blocks.RED_NETHER_BRICKS, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.RED_NETHER_BRICK_STAIRS, () -> Blocks.RED_NETHER_BRICK_WALL,
                    () -> Blocks.GLOWSTONE, () -> Blocks.STAINED_GLASS_PANE.red(), () -> Blocks.STAINED_GLASS.red(),
                    () -> Blocks.LANTERN, () -> ParticleTypes.FLAME),
            new IslandTheme("skywars", "SkyWars", "Mid Shrine & 4 Loot Crags • 8 Maps (4P–16P)",
                    ChatFormatting.AQUA, 4, 0x38BDF8,
                    () -> Blocks.QUARTZ_BRICKS, () -> Blocks.DIAMOND_BLOCK,
                    () -> Blocks.QUARTZ_STAIRS, () -> Blocks.DEEPSLATE_TILE_WALL,
                    () -> Blocks.SEA_LANTERN, () -> Blocks.STAINED_GLASS_PANE.lightBlue(), () -> Blocks.STAINED_GLASS.lightBlue(),
                    () -> Blocks.SEA_LANTERN, () -> ParticleTypes.END_ROD),
            new IslandTheme("pillars", "Pillars of Fortune", "Bedrock Pillars • Random Drops Every 1–6s",
                    ChatFormatting.LIGHT_PURPLE, 0, 0xC084FC,
                    () -> Blocks.PURPUR_BLOCK, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.PURPUR_STAIRS, () -> Blocks.END_STONE_BRICK_WALL,
                    () -> Blocks.PEARLESCENT_FROGLIGHT, () -> Blocks.STAINED_GLASS_PANE.purple(), () -> Blocks.STAINED_GLASS.purple(),
                    () -> Blocks.PEARLESCENT_FROGLIGHT, () -> ParticleTypes.PORTAL),
            new IslandTheme("makerswars", "Makers Wars II", "Maker's Kit Workshop • 100+ Items • 8 Kits",
                    ChatFormatting.GOLD, 2, 0xFF9428,
                    () -> Blocks.DEEPSLATE_BRICKS, () -> Blocks.WOOL.orange(),
                    () -> Blocks.DEEPSLATE_BRICK_STAIRS, () -> Blocks.DEEPSLATE_TILE_WALL,
                    () -> Blocks.SHROOMLIGHT, () -> Blocks.STAINED_GLASS_PANE.orange(), () -> Blocks.STAINED_GLASS.orange(),
                    () -> Blocks.LANTERN, () -> ParticleTypes.LAVA),
            new IslandTheme("ffa", "FFA", "Twin Marble Drop Towers • 16×16 Open-Void PvP",
                    ChatFormatting.YELLOW, 4, 0xFACC15,
                    () -> Blocks.SMOOTH_QUARTZ, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.QUARTZ_STAIRS, () -> Blocks.DIORITE_WALL,
                    () -> Blocks.OCHRE_FROGLIGHT, () -> Blocks.STAINED_GLASS_PANE.yellow(), () -> Blocks.STAINED_GLASS.yellow(),
                    () -> Blocks.OCHRE_FROGLIGHT, () -> ParticleTypes.FIREWORK),
            new IslandTheme("pit", "The Pit", "Roman Gladiator Pit • Sky-Dome • Gold & Perks",
                    ChatFormatting.GOLD, 3, 0xF59E0B,
                    () -> Blocks.SANDSTONE, () -> Blocks.GOLD_BLOCK,
                    () -> Blocks.SANDSTONE_STAIRS, () -> Blocks.SANDSTONE_WALL,
                    () -> Blocks.GLOWSTONE, () -> Blocks.STAINED_GLASS_PANE.orange(), () -> Blocks.STAINED_GLASS.orange(),
                    () -> Blocks.LANTERN, () -> ParticleTypes.FLAME),
            new IslandTheme("advancementhunters", "Advancement Hunters", "Explorer Library • Overworld / Nether / End Race",
                    ChatFormatting.GREEN, 2, 0x10B981,
                    () -> Blocks.PRISMARINE_BRICKS, () -> Blocks.EMERALD_BLOCK,
                    () -> Blocks.PRISMARINE_BRICK_STAIRS, () -> Blocks.PRISMARINE_WALL,
                    () -> Blocks.VERDANT_FROGLIGHT, () -> Blocks.STAINED_GLASS_PANE.lime(), () -> Blocks.STAINED_GLASS.lime(),
                    () -> Blocks.VERDANT_FROGLIGHT, () -> ParticleTypes.ENCHANT),
            new IslandTheme("manhunt", "Manhunt", "Overworld • Nether • End Speedrun & Compass",
                    ChatFormatting.LIGHT_PURPLE, 3, 0xA78BFA,
                    () -> Blocks.POLISHED_BLACKSTONE_BRICKS, () -> Blocks.CRYING_OBSIDIAN,
                    () -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, () -> Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
                    () -> Blocks.SEA_LANTERN, () -> Blocks.STAINED_GLASS_PANE.cyan(), () -> Blocks.STAINED_GLASS.cyan(),
                    () -> Blocks.SOUL_LANTERN, () -> ParticleTypes.PORTAL),
            new IslandTheme(TARGET_SURVIVAL, "Survival Overworld", "Snow Peak • Windmill • Golden Wheat • Farmhouse",
                    ChatFormatting.GREEN, 2, 0x4ADE80,
                    () -> Blocks.STONE_BRICKS, () -> Blocks.EMERALD_BLOCK,
                    () -> Blocks.STONE_BRICK_STAIRS, () -> Blocks.STONE_BRICK_WALL,
                    () -> Blocks.VERDANT_FROGLIGHT, () -> Blocks.STAINED_GLASS_PANE.lime(), () -> Blocks.STAINED_GLASS.lime(),
                    () -> Blocks.LANTERN, () -> ParticleTypes.HAPPY_VILLAGER)
    );

    private static boolean hubBuilt = false;
    private static List<IslandPortal> cachedPortals = List.of();
    private static List<LaunchPad> cachedLaunchPads = List.of();
    private static ElytraLaunchPad cachedElytraLaunchPad = null;
    private static int arcAnimStep = 0;

    private HubBuilder() {}

    public static List<IslandPortal> getPortals() {
        return cachedPortals;
    }

    public static List<LaunchPad> getLaunchPads() {
        return cachedLaunchPads;
    }

    public static ElytraLaunchPad getElytraLaunchPad() {
        return cachedElytraLaunchPad;
    }

    public static int getIslandCount() {
        return ISLAND_THEMES.size();
    }

    /** Forces a full wipe & clean rebuild of the Alpine Sakura Sky Hub (used by Admin Panel & upgrades). */
    public static void forceRebuild(ServerLevel voidLevel) {
        if (voidLevel == null) return;
        markNeedsRebuild();
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        // Clear markers so ensureHubBuilt performs a full clean-slate wipe & rebuild
        setBlock(voidLevel, c.offset(0, -4, 0), Blocks.CHISELED_COPPER.waxed().oxidized());
        setBlock(voidLevel, c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -4, AlpineSakuraHubCenter.SPAWN_OFFSET_Z), Blocks.AIR);
        setBlock(voidLevel, c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -5, AlpineSakuraHubCenter.SPAWN_OFFSET_Z), Blocks.AIR);
        ensureHubBuilt(voidLevel);
    }

    public static void ensureHubBuilt(ServerLevel voidLevel) {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        // v5.6.3 Alpine Sakura Center + 9 Redesigned Outer Islands marker:
        // BEACON at (0, y-2, +4), CHERRY_WOOD at (0, y-4, +4), CHERRY_PLANKS at (0, y-5, +4), AIR at (0, y+1, +4).
        // Older hubs (v5.5.7-v5.6.2 CHERRY_WOOD without CHERRY_PLANKS, v5.5.0-v5.5.6 COPPER_GRATE, etc.) auto-upgrade & wipe cleanly!
        boolean hasCurrentHub = voidLevel.getBlockState(c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -2, AlpineSakuraHubCenter.SPAWN_OFFSET_Z)).is(Blocks.BEACON)
                && voidLevel.getBlockState(c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -4, AlpineSakuraHubCenter.SPAWN_OFFSET_Z)).is(Blocks.CHERRY_WOOD)
                && voidLevel.getBlockState(c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -5, AlpineSakuraHubCenter.SPAWN_OFFSET_Z)).is(Blocks.CHERRY_PLANKS)
                && voidLevel.getBlockState(c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, 1, AlpineSakuraHubCenter.SPAWN_OFFSET_Z)).isAir();
        if (hubBuilt && !cachedPortals.isEmpty() && !cachedLaunchPads.isEmpty() && cachedElytraLaunchPad != null && hasCurrentHub) {
            return;
        }
        hubBuilt = true;

        long t0 = System.currentTimeMillis();
        int cx = c.getX();
        int cy = c.getY();
        int cz = c.getZ();

        boolean isOverworldFallback = voidLevel.dimension().equals(Level.OVERWORLD);
        boolean isLegacyUpgrade = !hasCurrentHub
                && (voidLevel.getBlockState(c.offset(AlpineSakuraHubCenter.SPAWN_OFFSET_X, -4, AlpineSakuraHubCenter.SPAWN_OFFSET_Z)).is(Blocks.CHERRY_WOOD)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.COPPER_GRATE.waxed().oxidized())
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.CHISELED_COPPER.waxed().oxidized())
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.CUT_COPPER.waxed().oxidized())
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.COPPER_BLOCK.waxed().oxidized())
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.COPPER_BLOCK.waxed().unaffected())
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.REDSTONE_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.LAPIS_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.AMETHYST_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.NETHERITE_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -4, 0)).is(Blocks.GOLD_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -1, 0)).is(Blocks.DIAMOND_BLOCK)
                || voidLevel.getBlockState(c.offset(0, -1, 0)).is(Blocks.EMERALD_BLOCK)
                || voidLevel.getBlockState(c).is(Blocks.BEACON));

        // 0a. Clear any previous hub entities AND stray sky mobs across the full legacy volume!
        AABB wipeBox = new AABB(cx - LEGACY_WIPE_RADIUS, cy - 52, cz - LEGACY_WIPE_RADIUS,
                cx + LEGACY_WIPE_RADIUS, cy + 175, cz + LEGACY_WIPE_RADIUS);
        for (Entity e : voidLevel.getEntities((Entity) null, wipeBox,
                ent -> !(ent instanceof Player) && (
                        ent.entityTags().contains(HUB_ENTITY_TAG)
                                || ent.entityTags().contains("finlandia_hub_holo")
                                || ent instanceof Mob))) {
            e.discard();
        }

        // 0b. Fast chunk-section full-sky clear (skips empty void sections in O(1)!).
        // Always clears down to cy - 48 on legacy upgrade so zero old island tips/chains remain!
        int wipeRadius = isLegacyUpgrade ? LEGACY_WIPE_RADIUS : SKY_CLEAR_RADIUS;
        int minClearY = (isOverworldFallback || isLegacyUpgrade) ? (cy - 48) : (cy + 1);
        int maxClearY = Math.min(voidLevel.getMaxY() - 1, cy + 165);
        clearSkyCylinderFast(voidLevel, cx, cz, wipeRadius, minClearY, maxClearY);

        Set<Long> dirtyChunks = new HashSet<>();
        int count = ISLAND_THEMES.size();

        // Pre-compute the 10 half-step decagon (+18 deg) rim Launch Pad offsets around the r=37 Alpine Hub
        // so North (0 deg, Giant Sakura Tree) and South (180 deg, Open-Sky Elytra Pad) stay 100% clear!
        List<int[]> rimPadOffsets = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angleRad = Math.toRadians((i + 0.5) * (360.0 / count));
            int rx = (int) Math.round(Math.sin(angleRad) * HUB_RIM_PAD_RADIUS);
            int rz = (int) Math.round(-Math.cos(angleRad) * HUB_RIM_PAD_RADIUS);
            rimPadOffsets.add(new int[]{rx, rz});
        }

        // 1. Build Organic Alpine Sakura Sky-Hub Center Island + South Overlook Vertical Elytra Launch Pad!
        ElytraLaunchPad builtElytraPad = AlpineSakuraHubCenter.buildCenterIsland(
                voidLevel, cx, cy, cz, rimPadOffsets, dirtyChunks);

        // 2. Build ALL 9 Redesigned Outer Minigame Islands (OuterIslandsBuilder) + Survival Overworld + 20 Slime Launch Pads + Portals + NPCs!
        List<IslandPortal> builtPortals = new ArrayList<>();
        List<LaunchPad> builtPads = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            IslandTheme theme = ISLAND_THEMES.get(i);
            double angleRad = Math.toRadians((i + 0.5) * (360.0 / count));
            double dirX = Math.sin(angleRad);
            double dirZ = -Math.cos(angleRad);

            int ix = cx + (int) Math.round(dirX * SATELLITE_DIST);
            int iy = cy + theme.yOffset();
            int iz = cz + (int) Math.round(dirZ * SATELLITE_DIST);
            BlockPos islandCenter = new BlockPos(ix, iy, iz);

            // Outbound Hub Rim Launch Pad on the Alpine Sakura Center Island
            int rimOffX = rimPadOffsets.get(i)[0];
            int rimOffZ = rimPadOffsets.get(i)[1];
            int hubPadX = cx + rimOffX;
            int hubPadZ = cz + rimOffZ;
            int hubPadY = AlpineSakuraHubCenter.hubHeight(rimOffX, rimOffZ, cy);
            BlockPos hubPadPos = new BlockPos(hubPadX, hubPadY, hubPadZ);
            buildSingleLaunchPad(voidLevel, hubPadPos, dirX, dirZ, theme, dirtyChunks);

            int retLandRx = (int) Math.round(rimOffX - dirX * 4.5);
            int retLandRz = (int) Math.round(rimOffZ - dirZ * 4.5);
            int retLandY = AlpineSakuraHubCenter.hubHeight(retLandRx, retLandRz, cy);
            Vec3 returnDest = new Vec3(
                    cx + retLandRx + 0.5,
                    retLandY + 1.05,
                    cz + retLandRz + 0.5
            );
            double arcApexY = Math.max(hubPadY, iy) + 17.0;

            BlockPos islPadPos;
            Vec3 outboundDest;
            BlockPos portalBase;
            boolean alongX;
            AABB triggerBox;
            double npcX, npcY, npcZ;
            float facePadYaw;
            double portalHoloY;

            if (OuterIslandsBuilder.supports(theme.targetId())) {
                // Brand-new v5.6.3 Redesigned Outer Minigame Island (includes its own 5x5 Return Slime Pad,
                // 7-block flat arrival walkway, grounded 3x3 NPC podium & 9x9 Ornate Walk-In Portal Arch!)
                OuterIslandsBuilder.BuiltOuterIsland built = OuterIslandsBuilder.buildOuterIsland(
                        voidLevel, islandCenter, theme.targetId(), dirX, dirZ, dirtyChunks);
                islPadPos = built.returnPadPos();
                outboundDest = built.arrivalLandPos();
                portalBase = built.portalBasePos();
                alongX = built.portalAlongX();
                triggerBox = built.portalTriggerBox();
                npcX = built.npcX();
                npcY = built.npcY();
                npcZ = built.npcZ();
                facePadYaw = built.npcYaw();
                portalHoloY = built.portalHoloY();
            } else {
                // Survival Overworld (Realm 10 — kept intact on slot 9 / 342° NNW)
                portalBase = buildRealmIsland(voidLevel, islandCenter, theme, dirX, dirZ, dirtyChunks);

                double returnRimDist = 13.5;
                int islPadX = ix - (int) Math.round(dirX * returnRimDist);
                int islPadZ = iz - (int) Math.round(dirZ * returnRimDist);
                islPadPos = new BlockPos(islPadX, iy, islPadZ);
                buildSingleLaunchPad(voidLevel, islPadPos, -dirX, -dirZ, theme, dirtyChunks);
                buildArrivalApron(voidLevel, islPadPos, dirX, dirZ, 7.5, theme, dirtyChunks);

                outboundDest = new Vec3(
                        islPadX + 0.5 + dirX * 4.0,
                        iy + 1.05,
                        islPadZ + 0.5 + dirZ * 4.0
                );

                alongX = Math.abs(dirZ) >= Math.abs(dirX);
                buildOrnatePortalArch(voidLevel, portalBase, alongX, theme, dirtyChunks);

                double perpX = -dirZ;
                double perpZ = dirX;
                npcX = islPadX + 0.5 + dirX * 5.5 + perpX * 5.2;
                npcY = iy + 1.0;
                npcZ = islPadZ + 0.5 + dirZ * 5.5 + perpZ * 5.2;
                BlockPos podiumPos = BlockPos.containing(npcX, iy, npcZ);
                for (int pdx = -1; pdx <= 1; pdx++) {
                    for (int pdz = -1; pdz <= 1; pdz++) {
                        setBlock(voidLevel, podiumPos.offset(pdx, -1, pdz), theme.archBlock().get());
                        setBlock(voidLevel, podiumPos.offset(pdx, 0, pdz),
                                (pdx == 0 && pdz == 0) ? Blocks.CHISELED_STONE_BRICKS : theme.archBlock().get());
                        for (int h = 1; h <= 4; h++) {
                            setBlock(voidLevel, podiumPos.offset(pdx, h, pdz), Blocks.AIR);
                        }
                    }
                }
                facePadYaw = (float) Math.toDegrees(Math.atan2(-(islPadX + 0.5 - npcX), (islPadZ + 0.5) - npcZ));

                int px = portalBase.getX();
                int py = portalBase.getY();
                int pz = portalBase.getZ();
                portalHoloY = py + 9.2;
                triggerBox = alongX
                        ? new AABB(px - 2.3, py - 0.1, pz - 1.4, px + 3.3, py + 5.2, pz + 2.4)
                        : new AABB(px - 1.4, py - 0.1, pz - 2.3, px + 2.4, py + 5.2, pz + 3.3);
            }

            int islPadX = islPadPos.getX();
            int islPadY = islPadPos.getY();
            int islPadZ = islPadPos.getZ();

            builtPads.add(new LaunchPad(
                    theme.targetId() + "_out",
                    theme.title(),
                    theme.color(),
                    hubPadPos,
                    new AABB(hubPadX - 1.5, hubPadY + 0.4, hubPadZ - 1.5, hubPadX + 2.5, hubPadY + 2.5, hubPadZ + 2.5),
                    outboundDest,
                    arcApexY,
                    true,
                    theme.rgb()
            ));
            builtPads.add(new LaunchPad(
                    theme.targetId() + "_ret",
                    "Sky Hub",
                    ChatFormatting.GOLD,
                    islPadPos,
                    new AABB(islPadX - 1.5, islPadY + 0.4, islPadZ - 1.5, islPadX + 2.5, islPadY + 2.5, islPadZ + 2.5),
                    returnDest,
                    arcApexY,
                    false,
                    theme.rgb()
            ));

            // Floating Holograms above both Slime Launch Pads
            spawnHologram(voidLevel, hubPadX + 0.5, hubPadY + 3.6, hubPadZ + 0.5,
                    Component.literal("↗ " + theme.title()).withStyle(theme.color(), ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal("Step on Slime Pad to Launch!").withStyle(ChatFormatting.YELLOW)));
            spawnHologram(voidLevel, islPadX + 0.5, islPadY + 3.6, islPadZ + 0.5,
                    Component.literal("↩ Return to Sky Hub").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal("Step on Slime Pad to Fly Back!").withStyle(ChatFormatting.AQUA)));

            // Spawn Interactive Villager NPC on the grounded 3x3 podium
            spawnIslandNpc(voidLevel, npcX, npcY, npcZ, facePadYaw, theme);

            // Floating Hologram above the Ornate Portal Arch
            int px = portalBase.getX();
            int pz = portalBase.getZ();
            spawnHologram(voidLevel, px + 0.5, portalHoloY, pz + 0.5,
                    Component.literal("★ " + theme.title() + " ★").withStyle(theme.color(), ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal(theme.subtitle()).withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("\n"))
                            .append(Component.literal("Walk through Portal or Right-Click NPC!").withStyle(ChatFormatting.YELLOW)));

            builtPortals.add(new IslandPortal(
                    theme.targetId(),
                    theme.title(),
                    theme.color(),
                    islandCenter,
                    portalBase,
                    triggerBox,
                    theme.particle().get(),
                    theme.rgb(),
                    alongX
            ));
        }

        // 3. Flush Emerald Beacon under the Center Spawn Compass Plaza LAST so the sky beam activates cleanly!
        AlpineSakuraHubCenter.buildSpawnCompassBeacon(voidLevel, cx, cy, cz);

        // 4. Hub Holograms (Spawn Plaza Welcome + South Overlook Elytra Sky-Launch Pad + Giant Sakura Crown)
        spawnHologram(voidLevel, cx + 0.5, cy + 5.6, cz - 2.0,
                Component.literal("• " + FinlandiaMod.SERVER_NAME + " •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(" v" + FinlandiaMod.getModVersion()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Alpine Sakura Sky Hub • 9 Minigames + Survival").withStyle(ChatFormatting.LIGHT_PURPLE))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Step on any Slime Pad, South Elytra Pad, or ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("★ Game Selector").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

        BlockPos ep = builtElytraPad.padCenter();
        spawnHologram(voidLevel, ep.getX() + 0.5, ep.getY() + 4.8, ep.getZ() + 0.5,
                Component.literal("↑ ELYTRA SKY-LAUNCH PAD ↑").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                        .append(Component.literal("\n"))
                        .append(Component.literal("Step on Slime Pad to Soar & Glide!").withStyle(ChatFormatting.AQUA)));

        // 5. Prime heightmaps & schedule light updates across all modified fast-section chunks
        flushDirtyChunks(voidLevel, dirtyChunks);

        cachedPortals = Collections.unmodifiableList(builtPortals);
        cachedLaunchPads = Collections.unmodifiableList(builtPads);
        cachedElytraLaunchPad = builtElytraPad;
        long elapsedMs = System.currentTimeMillis() - t0;
        FinlandiaMod.LOGGER.info("Built • finlandia • v{} Alpine Sakura Sky Hub in {}ms (center r={}, Elytra Pad at {}, {} bespoke realms r={} at d={}, {} Slime Launch Pads).",
                FinlandiaMod.getModVersion(), elapsedMs, MAIN_RADIUS, ep.toShortString(), builtPortals.size(), SATELLITE_RADIUS, SATELLITE_DIST, builtPads.size());
    }

    // =========================================================================
    // CENTRAL CELESTIAL GOTHIC CITADEL HUB (REALM 0)
    // =========================================================================

    private static void buildCentralHub(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        // 100% level walkable plateau (flatR > MAIN_RADIUS, hillAmp = 0) with rich organic tapered cliff underside -> ZERO exposed dirt!
        sculptOrganicIsland(level, cx, cy, cz, MAIN_RADIUS, 21, 11, MAIN_RADIUS + 6.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 5.5) return Blocks.QUARTZ_BRICKS;
                    if (d < 8.5) return ((x + z) & 1) == 0 ? Blocks.CALCITE : Blocks.QUARTZ_BRICKS;
                    if (d < 9.8) return Blocks.GOLD_BLOCK;
                    if (ef < 0.14) return Blocks.MOSS_BLOCK;
                    return hash2(x, z, 5) < 0.22 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                },
                HubBuilder::standardCliff,
                false, true, 0.16, dirty);

        // 4 Grand Celestial Gothic Buttressed Spires cleanly placed on alternating HALF-ANGLES
        // (22.5°, 112.5°, 202.5°, 292.5°) so ZERO spires EVER intersect any of the 8 radial walkways!
        WallPalette hubWall = (x, y, z, by, bh) -> {
            double t = (y - by) / (double) Math.max(1, bh);
            return t < 0.25 ? Blocks.DEEPSLATE_BRICKS : (t < 0.58 ? Blocks.STONE_BRICKS : Blocks.CALCITE);
        };
        WallPalette copperRoof = (x, y, z, by, rh) -> {
            double t = (y - by) / (double) Math.max(1, rh);
            return t < 0.30 ? Blocks.DARK_PRISMARINE
                    : (t < 0.72 ? Blocks.CUT_COPPER.waxed().oxidized() : Blocks.CUT_COPPER.waxed().weathered());
        };
        int count = ISLAND_THEMES.size();
        for (int i = 0; i < count; i += 2) {
            double midAng = Math.toRadians((i + 0.5) * (360.0 / count));
            int sx = cx + (int) Math.round(Math.sin(midAng) * 15.5);
            int sz = cz + (int) Math.round(-Math.cos(midAng) * 15.5);
            buildGothicSpire(level, sx, cy, sz, 2.3, 11, 8,
                    hubWall, copperRoof, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS,
                    Blocks.DEEPSLATE_TILE_WALL, Blocks.OCHRE_FROGLIGHT, Blocks.LANTERN, dirty);
        }

        // 5 Organic Cherry & Ancient Oak Trees + Safe Flower Beds + Real Cascading Cliff Waterfalls
        // in the other 5 alternating half-angle wedges!
        int treeIdx = 0;
        for (int wedge = 1; wedge < count; wedge += 2) {
            double midAng = Math.toRadians((wedge + 0.5) * (360.0 / count));
            int tx = cx + (int) Math.round(Math.sin(midAng) * 15.5);
            int tz = cz + (int) Math.round(-Math.cos(midAng) * 15.5);
            if ((treeIdx & 1) == 0) {
                buildOrganicTree(level, tx, cy + 1, tz, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 7, 3.4, dirty);
            } else {
                buildOrganicTree(level, tx, cy + 1, tz, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, 7, 3.4, dirty);
            }
            // Safe flowers planted ONLY on lush grass/moss!
            int fx = cx + (int) Math.round(Math.sin(midAng) * 11.8);
            int fz = cz + (int) Math.round(-Math.cos(midAng) * 11.8);
            plantFlowerIfGrass(level, fx, cy, fz, (treeIdx & 1) == 0 ? Blocks.FLOWERING_AZALEA : Blocks.CORNFLOWER);
            plantFlowerIfGrass(level, fx + 1, cy, fz, Blocks.BLUE_ORCHID);
            plantFlowerIfGrass(level, fx, cy, fz + 1, Blocks.POPPY);

            // Real cascading 18-block cliff waterfall dropping cleanly off the outer Hub rim!
            int wx = cx + (int) Math.round(Math.sin(midAng) * 23.0);
            int wz = cz + (int) Math.round(-Math.cos(midAng) * 23.0);
            for (int wy = cy; wy >= cy - 18; wy--) {
                setSectionFast(level, wx, wy, wz, Blocks.WATER.defaultBlockState(), dirty);
            }
            treeIdx++;
        }

        // Colossal 3D Royal Finlandia Emerald & Gold Crown hovering majestically above the Hub!
        buildSkyIconCrown(level, cx, cy + 34, cz, dirty);
    }

    private static void plantFlowerIfGrass(ServerLevel level, int x, int groundY, int z, Block flower) {
        BlockPos ground = new BlockPos(x, groundY, z);
        BlockPos above = ground.above();
        BlockState g = level.getBlockState(ground);
        if ((g.is(Blocks.GRASS_BLOCK) || g.is(Blocks.MOSS_BLOCK)) && level.getBlockState(above).isAir()) {
            setBlock(level, above, flower);
        }
    }

    private static void buildCentralBeaconMedallion(ServerLevel level, int cx, int cy, int cz) {
        // v5.5.0 Closer 10-Realm Decagonal Grand Sky Hub marker at y - 4
        setBlock(level, new BlockPos(cx, cy - 4, cz), Blocks.COPPER_GRATE.waxed().oxidized());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean inner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                boolean center = (dx == 0 && dz == 0);
                if (inner) {
                    setBlock(level, new BlockPos(cx + dx, cy - 3, cz + dz), Blocks.EMERALD_BLOCK);
                    setBlock(level, new BlockPos(cx + dx, cy - 2, cz + dz), center ? Blocks.BEACON : Blocks.QUARTZ_BLOCK);
                    setBlock(level, new BlockPos(cx + dx, cy - 1, cz + dz), center ? Blocks.STAINED_GLASS.lightBlue() : Blocks.SMOOTH_QUARTZ);
                    setBlock(level, new BlockPos(cx + dx, cy, cz + dz), center ? Blocks.STAINED_GLASS.lightBlue() : Blocks.SEA_LANTERN);
                } else {
                    setBlock(level, new BlockPos(cx + dx, cy, cz + dz), Blocks.QUARTZ_BRICKS);
                }
                setBlock(level, new BlockPos(cx + dx, cy + 1, cz + dz), Blocks.AIR);
            }
        }
        // Guarantee unobstructed beacon sky shaft all the way through the floating Crown's hollow center!
        for (int dy = 1; dy <= 52; dy++) {
            BlockPos p = new BlockPos(cx, cy + dy, cz);
            if (!level.getBlockState(p).isAir() && !level.getBlockState(p).is(Blocks.STAINED_GLASS.lime())) {
                setBlock(level, p, Blocks.AIR);
            }
        }
    }

    private static void buildHubRadialWalkway(ServerLevel level, int cx, int cy, int cz,
                                              double dirX, double dirZ, double startD, double endD, Set<Long> dirty) {
        double perpX = -dirZ;
        double perpZ = dirX;
        for (double s = startD; s <= endD; s += 0.5) {
            for (double w = -1.6; w <= 1.6; w += 0.5) {
                int bx = cx + (int) Math.round(dirX * s + perpX * w);
                int bz = cz + (int) Math.round(dirZ * s + perpZ * w);
                Block b = Math.abs(w) >= 1.25 ? Blocks.QUARTZ_BRICKS : (((bx + bz) & 1) == 0 ? Blocks.CALCITE : Blocks.SMOOTH_QUARTZ);
                setSectionFast(level, bx, cy, bz, b.defaultBlockState(), dirty);
                for (int h = 1; h <= 5; h++) {
                    setSectionFast(level, bx, cy + h, bz, Blocks.AIR.defaultBlockState(), dirty);
                }
            }
        }
    }

    // =========================================================================
    // 8 BESPOKE SATELLITE REALMS (CLEANLY ZONED — ZERO BUILDING/PORTAL CLIPPING!)
    // =========================================================================

    /**
     * Builds the themed organic floating island, signature architecture, and colossal 3D voxel Sky Icon,
     * returning the base center {@link BlockPos} where the Ornate Portal Arch should be built.
     */
    private static BlockPos buildRealmIsland(ServerLevel level, BlockPos center, IslandTheme theme,
                                             double dirX, double dirZ, Set<Long> dirty) {
        return switch (theme.targetId()) {
            case "arbalist" -> buildArbalistRealm(level, center, dirX, dirZ, dirty);
            case "bedwars" -> buildBedWarsRealm(level, center, dirX, dirZ, dirty);
            case "skywars" -> buildSkyWarsRealm(level, center, dirX, dirZ, dirty);
            case "pillars" -> buildPillarsRealm(level, center, dirX, dirZ, dirty);
            case "makerswars" -> buildMakersWarsRealm(level, center, dirX, dirZ, dirty);
            case "ffa" -> buildFfaRealm(level, center, dirX, dirZ, dirty);
            case "pit" -> buildPitRealm(level, center, dirX, dirZ, dirty);
            case "advancementhunters" -> buildAdvancementHuntersRealm(level, center, dirX, dirZ, dirty);
            case "manhunt" -> buildManhuntRealm(level, center, dirX, dirZ, dirty);
            case TARGET_SURVIVAL -> buildSurvivalRealm(level, center, dirX, dirZ, dirty);
            default -> center.above();
        };
    }

    // --- REALM 1: DUNGEON OF THE ARBALIST — BLACKSTONE BOSS CITADEL ---
    private static BlockPos buildArbalistRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int aX = c.getX(), aY = c.getY(), aZ = c.getZ();
        sculptOrganicIsland(level, aX, aY, aZ, 19.5, 20, 211, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    double crack = Math.abs(Math.sin((x - aX) * 0.25 + (z - aZ) * 0.18));
                    if (crack < 0.08 && d < 14) return Blocks.SEA_LANTERN;
                    double h = hash2(x, z, 223);
                    if (h < 0.12) return Blocks.GILDED_BLACKSTONE;
                    if (h < 0.44) return Blocks.POLISHED_BLACKSTONE_BRICKS;
                    if (h < 0.70) return Blocks.DEEPSLATE_BRICKS;
                    return Blocks.MOSSY_STONE_BRICKS;
                },
                (x, y, z, dTop, under) -> {
                    if (hash2(x, y + z, 227) < 0.08) return Blocks.GILDED_BLACKSTONE;
                    return dTop < 4 ? Blocks.POLISHED_BLACKSTONE_BRICKS : (dTop < 10 ? Blocks.DEEPSLATE_TILES : Blocks.OBSIDIAN);
                },
                true, false, 0.14, dirty);

        // 1a. Towering Spiked Gatehouse flanking the arrival runway (h=1..11, wide 6-block open passage!)
        for (int side : new int[]{-1, 1}) {
            int gx = aX + side * 6;
            int gz = aZ + 9;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int h = 1; h <= 11; h++) {
                        boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                        Block b = corner ? Blocks.GILDED_BLACKSTONE
                                : (h % 4 == 0 ? Blocks.RED_NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
                        setSectionFast(level, gx + dx, aY + h, gz + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
            setBlock(level, new BlockPos(gx, aY + 12, gz), Blocks.SOUL_CAMPFIRE);
        }
        // High portcullis bridge overhead (h=8..10 so players glide & walk cleanly underneath!)
        for (int s = -4; s <= 4; s++) {
            setSectionFast(level, aX + s, aY + 9, aZ + 9, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), dirty);
            setSectionFast(level, aX + s, aY + 10, aZ + 9,
                    (Math.abs(s) % 2 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.RED_NETHER_BRICKS).defaultBlockState(), dirty);
            if (Math.abs(s) <= 3) {
                setBlock(level, new BlockPos(aX + s, aY + 8, aZ + 9), Blocks.IRON_BARS);
            }
        }

        // 1b. Grand Boss Sanctum Cathedral & Twin Spires framed cleanly BEHIND the open portal plaza!
        int bossZ = aZ - 9;
        WallPalette arbWall = (x, y, z, by, bh) -> {
            double t = (y - by) / (double) Math.max(1, bh);
            if (t < 0.25) return hash2(x, y + z, 7) < 0.22 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
            if (t < 0.65) return hash2(x, y + z, 8) < 0.25 ? Blocks.RED_NETHER_BRICKS : Blocks.DEEPSLATE_BRICKS;
            return Blocks.TUFF_BRICKS;
        };
        WallPalette arbRoof = (x, y, z, by, rh) -> ((y - by) % 3 == 0) ? Blocks.DARK_PRISMARINE : Blocks.DEEPSLATE_TILES;
        buildGothicSpire(level, aX - 10, aY, bossZ + 1, 2.8, 12, 8, arbWall, arbRoof,
                Blocks.GILDED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
                Blocks.SEA_LANTERN, Blocks.SOUL_LANTERN, dirty);
        buildGothicSpire(level, aX + 10, aY, bossZ + 1, 2.8, 12, 8, arbWall, arbRoof,
                Blocks.GILDED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
                Blocks.SEA_LANTERN, Blocks.SOUL_LANTERN, dirty);

        // Vaulted Boss Cathedral Nave (r=6.0 cleanly behind portal at z=aZ+1!)
        for (int h = 1; h <= 11; h++) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 5; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 6.2 || d < 5.0) continue;
                    if (dz > 3 && Math.abs(dx) <= 3 && h <= 7) continue;
                    boolean rib = (dx == 0 || dz == 0 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1);
                    boolean win = !rib && h >= 4 && h <= 8;
                    Block b = win ? Blocks.STAINED_GLASS.cyan() : (rib ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
                    setSectionFast(level, aX + dx, aY + h, bossZ + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        // Ribbed Gilded Dome Roof
        for (int h = 0; h <= 6; h++) {
            double dr = Math.sqrt(Math.max(0.0, 38.0 - h * h * 1.1));
            int idr = (int) Math.ceil(dr);
            for (int dx = -idr; dx <= idr; dx++) {
                for (int dz = -idr; dz <= idr; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= dr + 0.3 && d >= dr - 1.1) {
                        boolean rib = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                        setSectionFast(level, aX + dx, aY + 11 + h, bossZ + dz,
                                (rib ? Blocks.GILDED_BLACKSTONE : Blocks.DARK_PRISMARINE).defaultBlockState(), dirty);
                    }
                }
            }
        }
        setBlock(level, new BlockPos(aX, aY + 18, bossZ), Blocks.SEA_LANTERN);

        // 1c. Modular "Dungeon Cubes" + Archery Targets flanking East & West wings!
        for (int side : new int[]{-1, 1}) {
            int dcx = aX + side * 12;
            int dcz = aZ + 1;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int h = 1; h <= 5; h++) {
                        boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2 || h == 5;
                        if (!edge) continue;
                        boolean door = (side == -1 ? dx == 2 : dx == -2) && Math.abs(dz) <= 1 && h <= 3;
                        if (door) continue;
                        Block b = (Math.abs(dx) == 2 && Math.abs(dz) == 2) ? Blocks.GILDED_BLACKSTONE : Blocks.MOSSY_STONE_BRICKS;
                        setSectionFast(level, dcx + dx, aY + h, dcz + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
            setBlock(level, new BlockPos(dcx, aY + 1, dcz), Blocks.CHEST);
            setBlock(level, new BlockPos(dcx, aY + 6, dcz), Blocks.SOUL_LANTERN);
            setBlock(level, new BlockPos(dcx - side * 2, aY + 3, dcz + 1), Blocks.TARGET);
            setBlock(level, new BlockPos(dcx - side * 2, aY + 3, dcz - 1), Blocks.TARGET);
        }

        // Colossal 3D Loaded Enchanted Crossbow (Arbalest) Sky Icon!
        buildSkyIconCrossbow(level, aX, aY + 30, aZ - 2, dirty);
        return offsetLocal(aX, aY + 1, aZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 2: BED WARS — DUAL-FORTRESS, GIANT BEDS & HASTE/SPEED POOLS ---
    private static BlockPos buildBedWarsRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int bX = c.getX(), bY = c.getY(), bZ = c.getZ();
        double perpX = -dirZ, perpZ = dirX;
        sculptOrganicIsland(level, bX, bY, bZ, 19.0, 18, 311, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    double side = (x - bX) * perpX + (z - bZ) * perpZ;
                    if (Math.abs(side) < 3.0) return ((x + z) & 1) == 0 ? Blocks.QUARTZ_BRICKS : Blocks.STONE_BRICKS;
                    return hash2(x, z, 313) < 0.25 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                },
                HubBuilder::standardCliff,
                false, true, 0.14, dirty);

        // Twin Red & Blue Gothic Castle Keeps framing left & right rear wings!
        WallPalette redWall = (x, y, z, by, bh) -> (y - by) < 4 ? Blocks.RED_NETHER_BRICKS : Blocks.STONE_BRICKS;
        WallPalette blueWall = (x, y, z, by, bh) -> (y - by) < 4 ? Blocks.PRISMARINE_BRICKS : Blocks.QUARTZ_BRICKS;
        BlockPos redKeep = offsetLocal(bX, bY, bZ, dirX, dirZ, 6.5, -10.5);
        BlockPos blueKeep = offsetLocal(bX, bY, bZ, dirX, dirZ, 6.5, 10.5);
        buildGothicSpire(level, redKeep.getX(), bY, redKeep.getZ(), 2.8, 10, 7, redWall,
                (x, y, z, by, rh) -> Blocks.RED_NETHER_BRICKS, Blocks.WOOL.red(), Blocks.RED_NETHER_BRICK_STAIRS,
                Blocks.RED_NETHER_BRICK_WALL, Blocks.OCHRE_FROGLIGHT, Blocks.LANTERN, dirty);
        buildGothicSpire(level, blueKeep.getX(), bY, blueKeep.getZ(), 2.8, 10, 7, blueWall,
                (x, y, z, by, rh) -> Blocks.PRISMARINE_BRICKS, Blocks.WOOL.blue(), Blocks.QUARTZ_STAIRS,
                Blocks.STONE_BRICK_WALL, Blocks.SEA_LANTERN, Blocks.SEA_LANTERN, dirty);

        // Giant Sculpted Red & Blue Beds cleanly grounded on the flanking terraces!
        BlockPos redBed = offsetLocal(bX, bY, bZ, dirX, dirZ, -2.5, -10.5);
        BlockPos blueBed = offsetLocal(bX, bY, bZ, dirX, dirZ, -2.5, 10.5);
        for (int i = 0; i < 2; i++) {
            BlockPos bp = i == 0 ? redBed : blueBed;
            Block wool = i == 0 ? Blocks.WOOL.red() : Blocks.WOOL.blue();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    setSectionFast(level, bp.getX() + dx, bY, bp.getZ() + dz, Blocks.STONE_BRICKS.defaultBlockState(), dirty);
                    setSectionFast(level, bp.getX() + dx, bY + 1, bp.getZ() + dz, Blocks.OAK_PLANKS.defaultBlockState(), dirty);
                    setSectionFast(level, bp.getX() + dx, bY + 2, bp.getZ() + dz,
                            (dx == -2 ? Blocks.WOOL.white() : wool).defaultBlockState(), dirty);
                }
            }
        }

        // Rear Emerald & Diamond Generator Rotunda + Haste Pool (Gold) & Speed Pool (Diamond)!
        BlockPos genPos = offsetLocal(bX, bY, bZ, dirX, dirZ, 10.5, 0.0);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.hypot(dx, dz) <= 3.2) {
                    setSectionFast(level, genPos.getX() + dx, bY + 1, genPos.getZ() + dz,
                            (Math.hypot(dx, dz) > 2.2 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BRICKS).defaultBlockState(), dirty);
                }
            }
        }
        setBlock(level, genPos.above(2), Blocks.EMERALD_BLOCK);
        setBlock(level, genPos.above(3), Blocks.DIAMOND_BLOCK);
        setBlock(level, genPos.above(4), Blocks.SEA_LANTERN);

        BlockPos hastePool = offsetLocal(bX, bY, bZ, dirX, dirZ, 7.5, -5.5);
        setBlock(level, hastePool.above(1), Blocks.GOLD_BLOCK);
        setBlock(level, hastePool.above(2), Blocks.GLOWSTONE);
        BlockPos speedPool = offsetLocal(bX, bY, bZ, dirX, dirZ, 7.5, 5.5);
        setBlock(level, speedPool.above(1), Blocks.DIAMOND_BLOCK);
        setBlock(level, speedPool.above(2), Blocks.SEA_LANTERN);

        // Colossal 3D Red & White Bed Sky Icon!
        buildSkyIconBed(level, bX, bY + 30, bZ, dirty);
        return offsetLocal(bX, bY + 1, bZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 3: SKYWARS — 5-ISLAND VERTICAL FLOATING CLUSTER ---
    private static BlockPos buildSkyWarsRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int sX = c.getX(), sY = c.getY(), sZ = c.getZ();
        sculptOrganicIsland(level, sX, sY, sZ, 15.5, 16, 411, 20.0, 0.0,
                (x, y, z, d, ef) -> d < 6.5 ? Blocks.QUARTZ_BRICKS
                        : (d < 8.2 ? Blocks.GOLD_BLOCK : (hash2(x, z, 415) < 0.25 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK)),
                HubBuilder::standardCliff,
                false, true, 0.14, dirty);

        // Grand Quartz, Gold & Oxidized-Copper Open Mid Citadel Pavilion cleanly BEHIND portal!
        BlockPos pav = offsetLocal(sX, sY, sZ, dirX, dirZ, 7.5, 0.0);
        int pvX = pav.getX(), pvZ = pav.getZ();
        for (int[] co : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            for (int h = 1; h <= 9; h++) {
                setSectionFast(level, pvX + co[0], sY + h, pvZ + co[1],
                        (h == 9 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_PILLAR).defaultBlockState(), dirty);
            }
            setBlock(level, new BlockPos(pvX + co[0], sY + 10, pvZ + co[1]), Blocks.SEA_LANTERN);
        }
        for (int s = -4; s <= 4; s++) {
            int lift = (int) Math.round(Math.cos((s / 4.0) * Math.PI * 0.5) * 2.5);
            Block b = Math.abs(s) <= 1 ? Blocks.GOLD_BLOCK : Blocks.CUT_COPPER.waxed().oxidized();
            setSectionFast(level, pvX + s, sY + 9 + lift, pvZ - 4, b.defaultBlockState(), dirty);
            setSectionFast(level, pvX + s, sY + 9 + lift, pvZ + 4, b.defaultBlockState(), dirty);
            setSectionFast(level, pvX - 4, sY + 9 + lift, pvZ + s, b.defaultBlockState(), dirty);
            setSectionFast(level, pvX + 4, sY + 9 + lift, pvZ + s, b.defaultBlockState(), dirty);
        }
        setBlock(level, pav.above(1), Blocks.ENCHANTING_TABLE);
        setBlock(level, pav.offset(-2, 1, 0), Blocks.CHEST);
        setBlock(level, pav.offset(2, 1, 0), Blocks.CHEST);
        setBlock(level, pav.offset(0, 1, -2), Blocks.BOOKSHELF);
        setBlock(level, pav.offset(0, 1, 2), Blocks.BOOKSHELF);

        // 4 Compact Orbiting Starter Sky-Islets tucked safely in local (forward, right) coordinates -> ZERO neighbor overlap!
        int[][] starters = {
                {13, 5, -12}, {13, -3, 12},
                {-4, 6, -15}, {-4, -2, 15}
        };
        for (int i = 0; i < starters.length; i++) {
            BlockPos iso = offsetLocal(sX, sY + starters[i][1], sZ, dirX, dirZ, starters[i][0], starters[i][2]);
            int ox = iso.getX(), oy = iso.getY(), oz = iso.getZ();
            sculptOrganicIsland(level, ox, oy, oz, 4.8, 8, 430 + i * 17, 6.0, 0.0,
                    (x, y, z, d, ef) -> d < 1.8 ? Blocks.QUARTZ_BLOCK : Blocks.GRASS_BLOCK,
                    HubBuilder::standardCliff,
                    false, true, 0.14, dirty);
            buildOrganicTree(level, ox + 1, oy + 1, oz, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES, 5, 2.5, dirty);
            setBlock(level, new BlockPos(ox - 1, oy + 1, oz), Blocks.CHEST);
            setBlock(level, new BlockPos(ox, oy + 1, oz - 1), Blocks.CHEST);
            if (starters[i][1] > 0) {
                for (int wy = oy; wy >= oy - 12; wy--) {
                    setSectionFast(level, ox - 3, wy, oz, Blocks.WATER.defaultBlockState(), dirty);
                }
            }
        }

        // Colossal 3D Crossed Diamond Sword & Golden Spear Sky Icon!
        buildSkyIconSwordAndSpear(level, sX, sY + 29, sZ, dirty);
        return offsetLocal(sX, sY + 1, sZ, dirX, dirZ, -2.0, 0.0);
    }

    // --- REALM 4: PILLARS OF FORTUNE — VOID RIFT & 24-BLOCK AMETHYST MONOLITHS ---
    private static BlockPos buildPillarsRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int pX = c.getX(), pY = c.getY(), pZ = c.getZ();
        sculptOrganicIsland(level, pX, pY, pZ, 19.0, 19, 511, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 4.8) return Blocks.CRYING_OBSIDIAN;
                    if (d < 7.5) return hash2(x, z, 517) < 0.45 ? Blocks.AMETHYST_BLOCK : Blocks.OBSIDIAN;
                    return hash2(x, z, 521) < 0.35 ? Blocks.PURPUR_BLOCK
                            : (hash2(x, z, 523) < 0.5 ? Blocks.END_STONE_BRICKS : Blocks.DEEPSLATE_TILES);
                },
                (x, y, z, dTop, under) -> dTop < 3 ? Blocks.END_STONE_BRICKS
                        : (hash2(x, y + z, 529) < 0.14 ? Blocks.AMETHYST_BLOCK : Blocks.OBSIDIAN),
                true, false, 0.15, dirty);

        // Glowing Void Rift Core inlaid flush at rear-center behind portal
        BlockPos rift = offsetLocal(pX, pY, pZ, dirX, dirZ, 6.0, 0.0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz <= 5) {
                    setBlock(level, rift.offset(dx, -1, dz), Blocks.PEARLESCENT_FROGLIGHT);
                    setBlock(level, rift.offset(dx, 0, dz), Blocks.STAINED_GLASS.purple());
                }
            }
        }

        // 7 Soaring Staggered Bedrock, Obsidian & Amethyst Monolith Pillars around the perimeter (front launch path wide open!)
        Block[] crowns = {
                Blocks.DIAMOND_BLOCK, Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK, Blocks.AMETHYST_BLOCK,
                Blocks.SEA_LANTERN, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK
        };
        int[] heights = {14, 20, 16, 24, 17, 21, 15};
        int[][] pCoords = new int[7][3];
        double baseAngle = Math.atan2(dirX, -dirZ);
        for (int i = 0; i < 7; i++) {
            // Span -135° .. +135° behind/flanking the island so the front launch apron (-180°) is 100% open!
            double a = baseAngle + Math.toRadians(-135.0 + i * 45.0);
            int px2 = pX + (int) Math.round(Math.sin(a) * 13.5);
            int pz2 = pZ - (int) Math.round(Math.cos(a) * 13.5);
            int h = heights[i];
            pCoords[i] = new int[]{px2, pY + h, pz2};
            for (int y = 1; y <= h; y++) {
                Block blk = (y % 5 == 0) ? Blocks.AMETHYST_BLOCK : ((y % 2 == 0) ? Blocks.OBSIDIAN : Blocks.BEDROCK);
                setSectionFast(level, px2, pY + y, pz2, blk.defaultBlockState(), dirty);
                setSectionFast(level, px2 + 1, pY + y, pz2, (y % 3 == 0 ? Blocks.OBSIDIAN : Blocks.BEDROCK).defaultBlockState(), dirty);
                setSectionFast(level, px2, pY + y, pz2 + 1, (y % 4 == 0 ? Blocks.PURPUR_BLOCK : Blocks.OBSIDIAN).defaultBlockState(), dirty);
                setSectionFast(level, px2 + 1, pY + y, pz2 + 1, Blocks.BEDROCK.defaultBlockState(), dirty);
            }
            setBlock(level, new BlockPos(px2, pY + h + 1, pz2), crowns[i]);
            setBlock(level, new BlockPos(px2 + 1, pY + h + 1, pz2 + 1), Blocks.SEA_LANTERN);
        }
        // Aerial spruce-slab parkour bridges high between adjacent monoliths!
        BlockState topSlab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int i = 0; i < 6; i++) {
            int[] c1 = pCoords[i];
            int[] c2 = pCoords[i + 1];
            int bridgeY = Math.min(c1[1], c2[1]) - 2;
            for (int s = 1; s < 12; s++) {
                double t = s / 12.0;
                int bx = (int) Math.round(c1[0] + (c2[0] - c1[0]) * t);
                int bz = (int) Math.round(c1[2] + (c2[2] - c1[2]) * t);
                setSectionFast(level, bx, bridgeY, bz, topSlab, dirty);
            }
        }

        // Colossal 3D Glowing Golden Lucky Block Sky Icon!
        buildSkyIconLuckyBlock(level, pX, pY + 33, pZ, dirty);
        return offsetLocal(pX, pY + 1, pZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 5: MAKERS WARS II — SEALED VOLCANIC CRAG & 2-TIERED ROMAN COLOSSEUM ---
    private static BlockPos buildMakersWarsRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int mX = c.getX(), mY = c.getY(), mZ = c.getZ();
        sculptOrganicIsland(level, mX, mY, mZ, 19.5, 19, 611, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 8.5) return hash2(x, z, 613) < 0.45 ? Blocks.SANDSTONE : Blocks.COARSE_DIRT;
                    double h = hash2(x, z, 619);
                    return h < 0.16 ? Blocks.MAGMA_BLOCK : (h < 0.58 ? Blocks.BASALT : Blocks.POLISHED_BLACKSTONE_BRICKS);
                },
                (x, y, z, dTop, under) -> hash2(x, y + z, 625) < 0.08 ? Blocks.MAGMA_BLOCK
                        : (dTop < 5 ? Blocks.BASALT : Blocks.OBSIDIAN),
                true, false, 0.12, dirty);

        // Grand 2-Tiered Curved Roman Colosseum Backdrop cleanly BEHIND portal (forward >= +2.0)!
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 10.2 || d > 12.2) continue;
                double fwd = dx * dirX + dz * dirZ;
                if (fwd < 2.0) continue; // Keep entire front plaza & portal 100% unobstructed!
                double ang = Math.atan2(dz, dx);
                boolean arch = Math.abs(Math.sin(ang * 9.0)) > 0.48;
                for (int h = 1; h <= 11; h++) {
                    if (arch && ((h >= 2 && h <= 4) || (h >= 7 && h <= 9))) continue;
                    Block b = h == 11 ? Blocks.GOLD_BLOCK
                            : (h == 6 ? Blocks.CUT_SANDSTONE : ((h & 1) == 0 ? Blocks.DEEPSLATE_BRICKS : Blocks.TUFF_BRICKS));
                    setSectionFast(level, mX + dx, mY + h, mZ + dz, b.defaultBlockState(), dirty);
                }
                if (Math.abs(Math.sin(ang * 4.5)) < 0.15) {
                    setBlock(level, new BlockPos(mX + dx, mY + 12, mZ + dz), Blocks.CAMPFIRE);
                }
            }
        }

        // Sealed Volcanic Magma Crag rising 14 blocks at rear-left (100% basalt-contained lava crater -> ZERO spills!)
        BlockPos volc = offsetLocal(mX, mY, mZ, dirX, dirZ, 11.0, -7.5);
        int vX = volc.getX(), vZ = volc.getZ();
        for (int h = 0; h <= 14; h++) {
            double vr = Math.max(2.6, 7.6 - h * 0.34);
            int ivr = (int) Math.ceil(vr);
            for (int dx = -ivr; dx <= ivr; dx++) {
                for (int dz = -ivr; dz <= ivr; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > vr + 0.25) continue;
                    // Strictly sealed lava pool ONLY inside h = 11..13 & d <= 1.2 while rim continues to h = 14!
                    if (h >= 11 && h <= 13 && d <= 1.2) {
                        setSectionFast(level, vX + dx, mY + h, vZ + dz, Blocks.LAVA.defaultBlockState(), dirty);
                    } else if (h == 14 && d <= 1.4) {
                        continue; // Open glowing crater mouth above sealed lava!
                    } else {
                        Block b = hash2(dx + h, dz, 641) < 0.22 ? Blocks.MAGMA_BLOCK : Blocks.BASALT;
                        setSectionFast(level, vX + dx, mY + h, vZ + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
        }
        // Solid glowing Magma & Shroomlight lava vein down the front slope
        for (int h = 13; h >= 1; h--) {
            int lx = vX - (int) Math.round(dirX * (13 - h) * 0.40);
            int lz = vZ - (int) Math.round(dirZ * (13 - h) * 0.40);
            setBlock(level, new BlockPos(lx, mY + h, lz), h % 3 == 0 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK);
        }
        setBlock(level, offsetLocal(mX, mY + 1, mZ, dirX, dirZ, -5.5, -5.5), Blocks.ANVIL);
        setBlock(level, offsetLocal(mX, mY + 1, mZ, dirX, dirZ, 5.5, 6.0), Blocks.ANVIL);

        // Colossal 3D Blazing Volcanic War Hammer Sky Icon!
        buildSkyIconWarHammer(level, mX, mY + 30, mZ, dirty);
        return offsetLocal(mX, mY + 1, mZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 6: FFA — TWIN ELYTRA CITADEL, ENCHANTING FORGE & MINI 16×16 CHUNK DIORAMA ---
    private static BlockPos buildFfaRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int fX = c.getX(), fY = c.getY(), fZ = c.getZ();
        sculptOrganicIsland(level, fX, fY, fZ, 19.0, 18, 811, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 5.0) return Blocks.SMOOTH_QUARTZ;
                    if (d < 6.8) return Blocks.GOLD_BLOCK;
                    double wave = Math.abs(Math.sin((x - fX) * 0.28 - (z - fZ) * 0.28));
                    if (wave < 0.09 && d < 15.0) return Blocks.OCHRE_FROGLIGHT;
                    return hash2(x, z, 817) < 0.35 ? Blocks.CALCITE
                            : (hash2(x, z, 821) < 0.55 ? Blocks.QUARTZ_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
                },
                (x, y, z, dTop, under) -> dTop < 3 ? Blocks.POLISHED_BLACKSTONE_BRICKS
                        : (hash2(x, y + z, 829) < 0.10 ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE),
                true, true, 0.14, dirty);

        // Twin Soaring Quartz & Gold Elytra Launch Spires with Glowing Cyan Stained-Glass Wings!
        WallPalette ffaWall = (x, y, z, by, bh) -> {
            double t = (y - by) / (double) Math.max(1, bh);
            return t < 0.25 ? Blocks.POLISHED_BLACKSTONE_BRICKS : (t < 0.7 ? Blocks.QUARTZ_BRICKS : Blocks.GOLD_BLOCK);
        };
        WallPalette ffaRoof = (x, y, z, by, rh) -> ((y - by) % 2 == 0) ? Blocks.CUT_COPPER.waxed().oxidized() : Blocks.DARK_PRISMARINE;

        BlockPos leftSpire = offsetLocal(fX, fY, fZ, dirX, dirZ, 5.5, -10.5);
        BlockPos rightSpire = offsetLocal(fX, fY, fZ, dirX, dirZ, 5.5, 10.5);
        buildGothicSpire(level, leftSpire.getX(), fY, leftSpire.getZ(), 2.5, 11, 7, ffaWall, ffaRoof,
                Blocks.GOLD_BLOCK, Blocks.QUARTZ_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
                Blocks.SEA_LANTERN, Blocks.SEA_LANTERN, dirty);
        buildGothicSpire(level, rightSpire.getX(), fY, rightSpire.getZ(), 2.5, 11, 7, ffaWall, ffaRoof,
                Blocks.GOLD_BLOCK, Blocks.QUARTZ_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
                Blocks.SEA_LANTERN, Blocks.SEA_LANTERN, dirty);

        for (BlockPos sp : List.of(leftSpire, rightSpire)) {
            for (int w = 2; w <= 5; w++) {
                int wy = fY + 9 + (w - 2);
                setBlock(level, sp.offset(w, wy - fY, 0), w >= 4 ? Blocks.STAINED_GLASS.lightBlue() : Blocks.STAINED_GLASS.cyan());
                setBlock(level, sp.offset(-w, wy - fY, 0), w >= 4 ? Blocks.STAINED_GLASS.lightBlue() : Blocks.STAINED_GLASS.cyan());
            }
        }

        // Enchanting & Kit-Builder Forge Gazebo on Left-Front Terrace!
        BlockPos forge = offsetLocal(fX, fY, fZ, dirX, dirZ, -4.5, -9.0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                setSectionFast(level, forge.getX() + dx, fY, forge.getZ() + dz,
                        (rim ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState(), dirty);
            }
        }
        setBlock(level, forge.above(1), Blocks.ENCHANTING_TABLE);
        setBlock(level, forge.offset(-2, 1, 0), Blocks.BOOKSHELF);
        setBlock(level, forge.offset(2, 1, 0), Blocks.BOOKSHELF);
        setBlock(level, forge.offset(0, 1, -2), Blocks.ANVIL);
        setBlock(level, forge.offset(0, 1, 2), Blocks.GRINDSTONE);

        // Floating Miniature "16×16 World Chunk Cutout" Diorama hovering over the rear terrace!
        BlockPos diorama = offsetLocal(fX, fY, fZ, dirX, dirZ, 10.0, 0.0);
        for (int dy = 4; dy <= 9; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    Block b = dy == 9 ? Blocks.GRASS_BLOCK
                            : (dy == 8 ? Blocks.DIRT
                            : (dy >= 6 ? Blocks.STONE : Blocks.DEEPSLATE));
                    setSectionFast(level, diorama.getX() + dx, fY + dy, diorama.getZ() + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        for (int th = 10; th <= 13; th++) {
            setSectionFast(level, diorama.getX(), fY + th, diorama.getZ(), Blocks.OAK_LOG.defaultBlockState(), dirty);
        }
        BlockState oakLeaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 12; dy <= 14; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + (dy - 12) <= 3) {
                        setSectionFast(level, diorama.getX() + dx, fY + dy, diorama.getZ() + dz, oakLeaves, dirty);
                    }
                }
            }
        }
        setBlock(level, diorama.above(1), Blocks.SEA_LANTERN);

        // Colossal 3D Spread Enchanted Elytra Wings + PvP Sword Sky Icon!
        buildSkyIconElytraSword(level, fX, fY + 30, fZ, dirty);
        return offsetLocal(fX, fY + 1, fZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 7: SURVIVAL OVERWORLD — SNOW PEAK, ORIENTED WINDMILL, HYDRATED WHEAT & HOLLOW FARMHOUSE ---
    private static BlockPos buildSurvivalRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int uX = c.getX(), uY = c.getY(), uZ = c.getZ();
        double perpX = -dirZ, perpZ = dirX;
        sculptOrganicIsland(level, uX, uY, uZ, 20.0, 19, 711, 24.0, 0.0,
                (x, y, z, d, ef) -> hash2(x, z, 719) < 0.22 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK,
                HubBuilder::standardCliff,
                false, true, 0.18, dirty);

        // 7a. Snow-Capped Alpine Mountain Peak at rear-left + Cascading Stream into Emerald Pond!
        BlockPos peak = offsetLocal(uX, uY, uZ, dirX, dirZ, 9.5, -8.5);
        int pkX = peak.getX(), pkZ = peak.getZ();
        for (int h = 1; h <= 17; h++) {
            double mr = Math.max(1.0, 7.6 * Math.pow(1.0 - h / 18.0, 0.85));
            int imr = (int) Math.ceil(mr);
            for (int dx = -imr; dx <= imr; dx++) {
                for (int dz = -imr; dz <= imr; dz++) {
                    double wob = (fbm2((pkX + dx) * 0.2, (pkZ + dz + h) * 0.2, 733, 2) - 0.5) * 1.6;
                    if (Math.hypot(dx, dz) > mr + wob) continue;
                    Block b = h >= 12 ? (hash2(dx, dz + h, 739) < 0.22 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK)
                            : (h >= 7 ? Blocks.STONE : (hash2(dx, dz + h, 743) < 0.35 ? Blocks.ANDESITE : Blocks.COBBLESTONE));
                    setSectionFast(level, pkX + dx, uY + h, pkZ + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        // Alpine Pond cleanly nestled in front of the mountain + carved glacial stream flowing down the front slope!
        BlockPos pond = offsetLocal(uX, uY, uZ, dirX, dirZ, 2.5, -8.5);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) <= 2.4) {
                    setSectionFast(level, pond.getX() + dx, uY - 1, pond.getZ() + dz, Blocks.STONE.defaultBlockState(), dirty);
                    setSectionFast(level, pond.getX() + dx, uY, pond.getZ() + dz, Blocks.WATER.defaultBlockState(), dirty);
                }
            }
        }
        for (int step = 0; step <= 11; step++) {
            double t = step / 11.0;
            int sx = (int) Math.round(pkX + (pond.getX() - pkX) * t);
            int sz = (int) Math.round(pkZ + (pond.getZ() - pkZ) * t);
            int sy = uY + 11 - step;
            setSectionFast(level, sx, sy, sz, Blocks.WATER.defaultBlockState(), dirty);
        }

        // 7b. Pro-Built Medieval Windmill at rear-right with 4 Giant Timber & White Wool Sails FACING THE HUB!
        BlockPos wm = offsetLocal(uX, uY, uZ, dirX, dirZ, 9.5, 8.5);
        int wmX = wm.getX(), wmZ = wm.getZ();
        for (int h = 1; h <= 14; h++) {
            double wr = h < 5 ? 3.0 : (h < 10 ? 2.6 : 2.2);
            int iwr = (int) Math.ceil(wr);
            for (int dx = -iwr; dx <= iwr; dx++) {
                for (int dz = -iwr; dz <= iwr; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > wr + 0.25 || d < wr - 1.1) continue;
                    Block b = h < 5 ? Blocks.COBBLESTONE : (h < 11 ? Blocks.CALCITE : Blocks.SPRUCE_PLANKS);
                    setSectionFast(level, wmX + dx, uY + h, wmZ + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        for (int h = 0; h <= 4; h++) {
            double cr = Math.max(0.5, 2.8 - h * 0.6);
            int icr = (int) Math.ceil(cr);
            for (int dx = -icr; dx <= icr; dx++) {
                for (int dz = -icr; dz <= icr; dz++) {
                    if (Math.hypot(dx, dz) <= cr + 0.2) {
                        setSectionFast(level, wmX + dx, uY + 15 + h, wmZ + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
                    }
                }
            }
        }
        // Orient the 4 windmill sails along the island's local perpendicular plane facing toward Hub (-dirX, -dirZ)!
        int hubY = uY + 11;
        int sailBaseX = wmX - (int) Math.round(dirX * 3.4);
        int sailBaseZ = wmZ - (int) Math.round(dirZ * 3.4);
        setBlock(level, new BlockPos(wmX - (int) Math.round(dirX * 2.4), hubY, wmZ - (int) Math.round(dirZ * 2.4)), Blocks.SPRUCE_LOG);
        setBlock(level, new BlockPos(sailBaseX, hubY, sailBaseZ), Blocks.GOLD_BLOCK);
        for (int[] sxy : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int len = 1; len <= 6; len++) {
                int bx = sailBaseX + (int) Math.round(perpX * sxy[0] * len);
                int bz = sailBaseZ + (int) Math.round(perpZ * sxy[0] * len);
                setSectionFast(level, bx, hubY + sxy[1] * len, bz, Blocks.SPRUCE_LOG.defaultBlockState(), dirty);
                if (len >= 2) {
                    int bxPrev = sailBaseX + (int) Math.round(perpX * sxy[0] * (len - 1));
                    int bzPrev = sailBaseZ + (int) Math.round(perpZ * sxy[0] * (len - 1));
                    setSectionFast(level, bx, hubY + sxy[1] * (len - 1), bz, Blocks.WOOL.white().defaultBlockState(), dirty);
                    setSectionFast(level, bxPrev, hubY + sxy[1] * len, bzPrev, Blocks.WOOL.white().defaultBlockState(), dirty);
                }
            }
        }

        // 7c. Hydrated Golden Mature Wheat Field on front-right terrace (moisture=7, age=7 -> never dries or breaks!)
        BlockPos farmCenter = offsetLocal(uX, uY, uZ, dirX, dirZ, -2.5, 10.5);
        BlockState wetFarm = Blocks.FARMLAND.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE, 7);
        BlockState ripeWheat = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.hypot(dx, dz) <= 3.5) {
                    if (dx == 0) {
                        setSectionFast(level, farmCenter.getX() + dx, uY - 1, farmCenter.getZ() + dz, Blocks.STONE.defaultBlockState(), dirty);
                        setSectionFast(level, farmCenter.getX() + dx, uY, farmCenter.getZ() + dz, Blocks.WATER.defaultBlockState(), dirty);
                        setSectionFast(level, farmCenter.getX() + dx, uY + 1, farmCenter.getZ() + dz, Blocks.AIR.defaultBlockState(), dirty);
                    } else {
                        setSectionFast(level, farmCenter.getX() + dx, uY, farmCenter.getZ() + dz, wetFarm, dirty);
                        setSectionFast(level, farmCenter.getX() + dx, uY + 1, farmCenter.getZ() + dz, ripeWheat, dirty);
                    }
                }
            }
        }

        // Cozy Hollow Timber & Calcite Farmhouse on front-left terrace with real doorway & gable roof!
        BlockPos fh = offsetLocal(uX, uY, uZ, dirX, dirZ, -4.0, -10.5);
        int fhX = fh.getX(), fhZ = fh.getZ();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                setSectionFast(level, fhX + dx, uY, fhZ + dz,
                        (wall ? Blocks.COBBLESTONE : Blocks.OAK_PLANKS).defaultBlockState(), dirty);
                for (int h = 1; h <= 4; h++) {
                    if (!wall) {
                        setSectionFast(level, fhX + dx, uY + h, fhZ + dz, Blocks.AIR.defaultBlockState(), dirty);
                    } else {
                        boolean door = dx == 3 && dz == 0 && h <= 2;
                        if (door) {
                            setSectionFast(level, fhX + dx, uY + h, fhZ + dz, Blocks.AIR.defaultBlockState(), dirty);
                            continue;
                        }
                        boolean cn = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                        boolean win = !cn && h == 2 && (Math.abs(dx) == 1 || dz == 0);
                        Block b = cn ? Blocks.SPRUCE_LOG : (win ? Blocks.OCHRE_FROGLIGHT : (h >= 3 ? Blocks.CALCITE : Blocks.OAK_PLANKS));
                        setSectionFast(level, fhX + dx, uY + h, fhZ + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
        }
        BlockState roofN = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        BlockState roofS = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState trimN = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        BlockState trimS = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState capSlab = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int st = 0; st <= 4; st++) {
            int off = 4 - st;
            for (int dx = -4; dx <= 4; dx++) {
                boolean trim = Math.abs(dx) == 4;
                if (off == 0) {
                    setSectionFast(level, fhX + dx, uY + 5 + st, fhZ, capSlab, dirty);
                } else {
                    setSectionFast(level, fhX + dx, uY + 5 + st, fhZ - off, trim ? trimS : roofS, dirty);
                    setSectionFast(level, fhX + dx, uY + 5 + st, fhZ + off, trim ? trimN : roofN, dirty);
                }
            }
        }
        for (int h = 1; h <= 10; h++) {
            setSectionFast(level, fhX + 2, uY + h, fhZ - 2, Blocks.COBBLESTONE.defaultBlockState(), dirty);
        }
        setBlock(level, new BlockPos(fhX + 2, uY + 11, fhZ - 2), Blocks.CAMPFIRE);

        BlockPos cherryPos = offsetLocal(uX, uY, uZ, dirX, dirZ, 12.0, 0.5);
        buildOrganicTree(level, cherryPos.getX(), uY + 1, cherryPos.getZ(),
                Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_LEAVES, 7, 3.6, dirty);

        // Colossal 3D Grass Block + Diamond Pickaxe Sky Icon!
        buildSkyIconGrassPickaxe(level, uX, uY + 30, uZ, dirty);
        return offsetLocal(uX, uY + 1, uZ, dirX, dirZ, -1.5, 0.0);
    }

    // --- REALM 8: THE PIT — GLADIATOR RING COLOSSEUM & FLOATING GOLDEN SKY-DOME ---
    private static BlockPos buildPitRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int pX = c.getX(), pY = c.getY(), pZ = c.getZ();
        sculptOrganicIsland(level, pX, pY, pZ, 19.5, 19, 811, 24.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 4.0) return ((x + z) & 1) == 0 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_SANDSTONE;
                    // Use non-falling SMOOTH_SANDSTONE near the outer cliff rim so ZERO sand ever falls!
                    if (d < 10.5 && ef > 0.35) return hash2(x, z, 821) < 0.55 ? Blocks.SAND : Blocks.SMOOTH_SANDSTONE;
                    return hash2(x, z, 823) < 0.35 ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE;
                },
                (x, y, z, dTop, under) -> dTop < 3 ? Blocks.SANDSTONE
                        : (dTop < 7 ? Blocks.RED_SANDSTONE
                        : (hash2(x, y + z, 827) < 0.10 ? Blocks.MAGMA_BLOCK : Blocks.DEEPSLATE)),
                false, false, 0.0, dirty);

        // Mini Roman Colosseum Half-Amphitheater cleanly BEHIND portal (forward >= +2.0)!
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 11.5 || d > 15.8) continue;
                double forward = dx * dirX + dz * dirZ;
                if (forward < 2.0) continue; // Keep entire front launch apron & portal wide open!
                int wallH = d > 14.0 ? 10 : 5;
                double ang = Math.atan2(dz, dx);
                boolean archOpen = d > 14.0 && Math.abs(Math.sin(ang * 8.0)) > 0.44;
                for (int h = 1; h <= wallH; h++) {
                    if (archOpen && h >= 4 && h <= 7) continue;
                    Block blk = (h == wallH) ? Blocks.RED_SANDSTONE
                            : (h == 1 ? Blocks.DEEPSLATE_BRICKS
                            : (hash2(pX + dx, h + dz, 839) < 0.25 ? Blocks.CRACKED_STONE_BRICKS : Blocks.SANDSTONE));
                    setSectionFast(level, pX + dx, pY + h, pZ + dz, blk.defaultBlockState(), dirty);
                }
                if (d > 14.8 && Math.abs(Math.sin(ang * 4.0)) < 0.14) {
                    setBlock(level, new BlockPos(pX + dx, pY + wallH + 1, pZ + dz), Blocks.GOLD_BLOCK);
                    setBlock(level, new BlockPos(pX + dx, pY + wallH + 2, pZ + dz), Blocks.CAMPFIRE);
                }
            }
        }

        // Twin Sealed Molten Lava Fissure Accents flanking the rear plaza
        for (double side : new double[]{-7.5, 7.5}) {
            BlockPos pitPool = offsetLocal(pX, pY, pZ, dirX, dirZ, 4.5, side);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.hypot(dx, dz) <= 2.1) {
                        boolean rim = Math.hypot(dx, dz) > 1.25;
                        setBlock(level, pitPool.offset(dx, 0, dz), rim ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.LAVA);
                        if (!rim) {
                            setBlock(level, pitPool.offset(dx, -1, dz), Blocks.MAGMA_BLOCK);
                        }
                    }
                }
            }
        }

        // Miniature Floating Golden Sky-Dome Crown hovering cleanly above the rear amphitheater!
        BlockPos domeCenter = offsetLocal(pX, pY + 15, pZ, dirX, dirZ, 7.0, 0.0);
        int dcX = domeCenter.getX(), dcY = domeCenter.getY(), dcZ = domeCenter.getZ();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d >= 2.0 && d <= 4.3) {
                    setSectionFast(level, dcX + dx, dcY, dcZ + dz,
                            (d < 2.8 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BRICKS).defaultBlockState(), dirty);
                }
                for (int dy = 1; dy <= 4; dy++) {
                    double rAtH = Math.sqrt(Math.max(0.0, 18.0 - dy * dy));
                    if (Math.abs(d - rAtH) <= 0.7 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || dy == 4)) {
                        setSectionFast(level, dcX + dx, dcY + dy, dcZ + dz,
                                (dy == 4 || dy == 2 ? Blocks.GOLD_BLOCK : Blocks.RED_SANDSTONE).defaultBlockState(), dirty);
                    }
                }
            }
        }
        setBlock(level, new BlockPos(dcX, dcY + 5, dcZ), Blocks.GLOWSTONE);

        // Colossal 3D Crossed Golden Gladius Swords & Crimson Crest Sky Icon!
        buildSkyIconGladiator(level, pX, pY + 29, pZ, dirty);
        return offsetLocal(pX, pY + 1, pZ, dirX, dirZ, -1.5, 0.0);
    }

    private static void buildSkyIconGladiator(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        // Twin crossed Golden Gladiator Swords + Crimson & Gold Shield Medallion!
        for (int s : new int[]{-1, 1}) {
            for (int i = -7; i <= 7; i++) {
                int bx = cx + s * i;
                int by = cy + i;
                Block b = (i < -3) ? Blocks.DARK_OAK_PLANKS : (i == -3 ? Blocks.GOLD_BLOCK : Blocks.GOLD_BLOCK);
                if (i > -2) b = (Math.abs(i) % 2 == 0) ? Blocks.GOLD_BLOCK : Blocks.OCHRE_FROGLIGHT;
                setSectionFast(level, bx, by, cz, b.defaultBlockState(), dirty);
                setSectionFast(level, bx, by, cz + 1, b.defaultBlockState(), dirty);
            }
            // Crossguard
            for (int g = -2; g <= 2; g++) {
                setSectionFast(level, cx + s * (-3) + g, cy - 3 - s * g, cz, Blocks.RED_NETHER_BRICKS.defaultBlockState(), dirty);
            }
        }
        // Central Crimson & Gold Buckler Shield
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                double d = Math.hypot(dx, dy);
                if (d <= 3.3) {
                    Block b = d < 1.3 ? Blocks.GLOWSTONE : (d > 2.4 ? Blocks.GOLD_BLOCK : Blocks.RED_NETHER_BRICKS);
                    setSectionFast(level, cx + dx, cy + dy, cz - 1, b.defaultBlockState(), dirty);
                    setSectionFast(level, cx + dx, cy + dy, cz + 2, b.defaultBlockState(), dirty);
                }
            }
        }
    }

    // --- REALM 9: ADVANCEMENT HUNTERS — EMERALD TROPHY SANCTUARY & ENCHANTED LIBRARY ---
    private static BlockPos buildAdvancementHuntersRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int aX = c.getX(), aY = c.getY(), aZ = c.getZ();
        sculptOrganicIsland(level, aX, aY, aZ, 17.5, 18, 911, 22.0, 0.0,
                (x, y, z, d, ef) -> {
                    if (d < 4.5) return ((x + z) & 1) == 0 ? Blocks.EMERALD_BLOCK : Blocks.PRISMARINE_BRICKS;
                    if (ef < 0.16) return Blocks.MOSS_BLOCK;
                    return hash2(x, z, 919) < 0.25 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                },
                HubBuilder::standardCliff,
                false, true, 0.14, dirty);

        // Rear Enchanted Library Pavilion cleanly behind the portal!
        BlockPos lib = offsetLocal(aX, aY, aZ, dirX, dirZ, 9.5, 0.0);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                setSectionFast(level, lib.getX() + dx, aY, lib.getZ() + dz,
                        (rim ? Blocks.PRISMARINE_BRICKS : Blocks.SMOOTH_QUARTZ).defaultBlockState(), dirty);
                if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                    for (int h = 1; h <= 6; h++) {
                        setSectionFast(level, lib.getX() + dx, aY + h, lib.getZ() + dz, Blocks.DARK_PRISMARINE.defaultBlockState(), dirty);
                    }
                    setBlock(level, lib.offset(dx, 7, dz), Blocks.VERDANT_FROGLIGHT);
                }
                if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3 && (Math.abs(dx) == 3 || Math.abs(dz) == 3)) {
                    for (int h = 1; h <= 2; h++) {
                        setSectionFast(level, lib.getX() + dx, aY + h, lib.getZ() + dz, Blocks.BOOKSHELF.defaultBlockState(), dirty);
                    }
                }
            }
        }
        setBlock(level, lib.above(1), Blocks.ENCHANTING_TABLE);
        // Emerald Pedestals flanking the portal
        for (double side : new double[]{-8.0, 8.0}) {
            BlockPos ped = offsetLocal(aX, aY, aZ, dirX, dirZ, 3.0, side);
            for (int h = 1; h <= 3; h++) {
                setBlock(level, ped.above(h), h == 3 ? Blocks.GOLD_BLOCK : Blocks.EMERALD_BLOCK);
            }
            setBlock(level, ped.above(4), Blocks.VERDANT_FROGLIGHT);
        }

        // Colossal 3D Golden Advancement Trophy Cup Sky Icon!
        buildSkyIconTrophy(level, aX, aY + 28, aZ, dirty);
        return offsetLocal(aX, aY + 1, aZ, dirX, dirZ, -1.5, 0.0);
    }

    private static void buildSkyIconTrophy(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        // Pedestal base
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                setSectionFast(level, cx + dx, cy - 5, cz + dz, Blocks.EMERALD_BLOCK.defaultBlockState(), dirty);
            }
        }
        // Stem
        for (int y = -4; y <= -1; y++) {
            setSectionFast(level, cx, cy + y, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
            setSectionFast(level, cx + 1, cy + y, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
            setSectionFast(level, cx - 1, cy + y, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
        }
        // Golden chalice bowl + twin handles + glowing emerald gem
        for (int y = 0; y <= 6; y++) {
            int rad = y < 2 ? 2 : (y < 5 ? 3 : 4);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean shell = Math.abs(dx) == rad || Math.abs(dz) == 2 || y == 0;
                    if (shell) {
                        Block b = (y == 3 && dx == 0) ? Blocks.EMERALD_BLOCK : (y == 6 ? Blocks.OCHRE_FROGLIGHT : Blocks.GOLD_BLOCK);
                        setSectionFast(level, cx + dx, cy + y, cz + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
            if (y >= 2 && y <= 5) {
                setSectionFast(level, cx - (rad + 2), cy + y, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
                setSectionFast(level, cx + (rad + 2), cy + y, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
            }
        }
    }

    // --- REALM 10: MANHUNT — SPLIT OVERWORLD / NETHER / END SPEEDRUN CRAG ---
    private static BlockPos buildManhuntRealm(ServerLevel level, BlockPos c, double dirX, double dirZ, Set<Long> dirty) {
        int mX = c.getX(), mY = c.getY(), mZ = c.getZ();
        double perpX = -dirZ, perpZ = dirX;
        sculptOrganicIsland(level, mX, mY, mZ, 17.5, 18, 977, 22.0, 0.0,
                (x, y, z, d, ef) -> {
                    double side = (x - mX) * perpX + (z - mZ) * perpZ;
                    if (d < 4.5) return ((x + z) & 1) == 0 ? Blocks.LODESTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                    if (side < -1.5) return hash2(x, z, 983) < 0.25 ? Blocks.CRIMSON_NYLIUM : Blocks.NETHERRACK;
                    if (side > 1.5) return hash2(x, z, 991) < 0.30 ? Blocks.END_STONE_BRICKS : Blocks.END_STONE;
                    return Blocks.CRYING_OBSIDIAN;
                },
                (x, y, z, dTop, under) -> dTop < 4 ? Blocks.OBSIDIAN : Blocks.DEEPSLATE_TILES,
                true, false, 0.14, dirty);

        // Rear Miniature Ruined Nether Portal + End Portal Altar cleanly behind the portal!
        BlockPos shrine = offsetLocal(mX, mY, mZ, dirX, dirZ, 9.5, 0.0);
        for (int h = 1; h <= 6; h++) {
            setSectionFast(level, shrine.getX() - 2, mY + h, shrine.getZ(), Blocks.OBSIDIAN.defaultBlockState(), dirty);
            setSectionFast(level, shrine.getX() + 2, mY + h, shrine.getZ(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), dirty);
        }
        for (int dx = -2; dx <= 2; dx++) {
            setSectionFast(level, shrine.getX() + dx, mY + 6, shrine.getZ(), Blocks.OBSIDIAN.defaultBlockState(), dirty);
            if (Math.abs(dx) <= 1) {
                for (int h = 1; h <= 5; h++) {
                    setSectionFast(level, shrine.getX() + dx, mY + h, shrine.getZ(), Blocks.STAINED_GLASS_PANE.purple().defaultBlockState(), dirty);
                }
            }
        }
        // Twin Speedrun Pillars: Crimson Netherrack Torch (left) & End Crystal Pillar (right)
        BlockPos leftP = offsetLocal(mX, mY, mZ, dirX, dirZ, 3.0, -8.5);
        BlockPos rightP = offsetLocal(mX, mY, mZ, dirX, dirZ, 3.0, 8.5);
        for (int h = 1; h <= 5; h++) {
            setBlock(level, leftP.above(h), h == 5 ? Blocks.SHROOMLIGHT : Blocks.RED_NETHER_BRICKS);
            setBlock(level, rightP.above(h), h == 5 ? Blocks.SEA_LANTERN : Blocks.OBSIDIAN);
        }

        // Colossal 3D Hunter's Tracking Compass & Eye of Ender Sky Icon!
        buildSkyIconCompass(level, mX, mY + 28, mZ, dirty);
        return offsetLocal(mX, mY + 1, mZ, dirX, dirZ, -1.5, 0.0);
    }

    private static void buildSkyIconCompass(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        // Circular iron/obsidian compass bezel with blazing red tracking needle pointing North!
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                double d = Math.hypot(dx, dy);
                if (d > 6.3) continue;
                Block b;
                if (d >= 4.8) {
                    b = ((dx + dy) & 1) == 0 ? Blocks.IRON_BLOCK : Blocks.DEEPSLATE_TILES;
                } else if (dx == 0 && dy >= 0 && dy <= 4) {
                    b = Blocks.REDSTONE_BLOCK; // Glowing Red Hunter Needle!
                } else if (dx == 0 && dy < 0 && dy >= -4) {
                    b = Blocks.QUARTZ_BLOCK;
                } else if (Math.abs(dx) <= 1 && Math.abs(dy) <= 1) {
                    b = Blocks.SEA_LANTERN; // Glowing Eye of Ender center
                } else {
                    b = Blocks.POLISHED_BLACKSTONE_BRICKS;
                }
                setSectionFast(level, cx + dx, cy + dy, cz, b.defaultBlockState(), dirty);
                if (d >= 4.8) {
                    setSectionFast(level, cx + dx, cy + dy, cz + 1, b.defaultBlockState(), dirty);
                }
            }
        }
    }

    // =========================================================================
    // GROUNDED SLIME LAUNCH PADS + ARRIVAL APRON
    // =========================================================================

    private static void buildSingleLaunchPad(ServerLevel level, BlockPos center, double dirX, double dirZ,
                                             IslandTheme theme, Set<Long> dirty) {
        int px = center.getX();
        int py = center.getY();
        int pz = center.getZ();

        // Clear generous 7×7×10 launch sky headroom & ground solid 5×5 support pier so pad NEVER floats!
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int h = 1; h <= 10; h++) {
                    setSectionFast(level, px + dx, py + h, pz + dz, Blocks.AIR.defaultBlockState(), dirty);
                }
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    for (int dy = -6; dy <= -1; dy++) {
                        setSectionFast(level, px + dx, py + dy, pz + dz, theme.archBlock().get().defaultBlockState(), dirty);
                    }
                }
            }
        }

        // 5×5 Hypixel-style Grounded Slime Launch Pad with glowing Sea Lantern core & corner lantern pylons!
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int ax = Math.abs(dx);
                int az = Math.abs(dz);
                boolean corner = ax == 2 && az == 2;
                boolean rim = ax == 2 || az == 2;
                BlockPos pos = new BlockPos(px + dx, py, pz + dz);
                if (corner) {
                    setBlock(level, pos, theme.accentBlock().get());
                    setBlock(level, pos.above(1), theme.wallBlock().get());
                    setBlock(level, pos.above(2), theme.lanternBlock().get());
                } else if (rim) {
                    setBlock(level, pos, theme.archBlock().get());
                } else if (dx == 0 && dz == 0) {
                    setBlock(level, pos, Blocks.SEA_LANTERN);
                } else {
                    setBlock(level, pos, Blocks.SLIME_BLOCK);
                }
            }
        }

        // Forward directional Gold pointer nose on the launch edge!
        int fx = px + (int) Math.round(dirX * 3.0);
        int fz = pz + (int) Math.round(dirZ * 3.0);
        setBlock(level, new BlockPos(fx, py, fz), Blocks.GOLD_BLOCK);
        setBlock(level, new BlockPos(fx, py - 1, fz), theme.archBlock().get());
    }

    private static void buildArrivalApron(ServerLevel level, BlockPos padPos, double dirX, double dirZ,
                                          double apronLen, IslandTheme theme, Set<Long> dirty) {
        double perpX = -dirZ;
        double perpZ = dirX;
        int py = padPos.getY();
        for (double s = 2.5; s <= apronLen; s += 0.5) {
            for (double w = -2.0; w <= 2.0; w += 0.5) {
                int ax = padPos.getX() + (int) Math.round(dirX * s + perpX * w);
                int az = padPos.getZ() + (int) Math.round(dirZ * s + perpZ * w);
                Block b = Math.abs(w) >= 1.6 ? theme.archBlock().get() : Blocks.SMOOTH_STONE;
                setSectionFast(level, ax, py - 1, az, theme.archBlock().get().defaultBlockState(), dirty);
                setSectionFast(level, ax, py, az, b.defaultBlockState(), dirty);
                for (int h = 1; h <= 6; h++) {
                    setSectionFast(level, ax, py + h, az, Blocks.AIR.defaultBlockState(), dirty);
                }
            }
        }
    }

    // =========================================================================
    // COOLER MULTI-LAYERED ORNATE GOTHIC PORTAL ARCHES (9×9 SCULPTED VORTEX!)
    // =========================================================================

    private static void buildOrnatePortalArch(ServerLevel level, BlockPos baseCenter, boolean alongX,
                                              IslandTheme theme, Set<Long> dirty) {
        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();
        Block arch = theme.archBlock().get();
        Block accent = theme.accentBlock().get();
        Block glow = theme.glowBlock().get();
        Block wall = theme.wallBlock().get();
        Block stair = theme.stairBlock().get();
        Block pane = theme.paneBlock().get();
        Block glass = theme.floorGlass().get();
        Block lantern = theme.lanternBlock().get();

        // Clear generous 11×11×7 envelope around the portal so nothing clips the grand Gothic arch!
        for (int s = -5; s <= 5; s++) {
            for (int d = -2; d <= 2; d++) {
                int x = alongX ? bx + s : bx + d;
                int z = alongX ? bz + d : bz + s;
                for (int h = 0; h <= 10; h++) {
                    setSectionFast(level, x, by + h, z, Blocks.AIR.defaultBlockState(), dirty);
                }
            }
        }

        // 1. Multi-layered glowing threshold platform (3 blocks deep, flush at by - 1)
        for (int s = -4; s <= 4; s++) {
            for (int d = -1; d <= 1; d++) {
                int x = alongX ? bx + s : bx + d;
                int z = alongX ? bz + d : bz + s;
                boolean innerFloor = Math.abs(s) <= 2;
                setBlock(level, new BlockPos(x, by - 2, z), innerFloor ? glow : arch);
                setBlock(level, new BlockPos(x, by - 1, z),
                        innerFloor ? (d == 0 ? glow : glass) : (Math.abs(s) == 3 ? accent : arch));
            }
        }

        // 2. Sculpted 3D Buttress Pillars (outer side=±4, main columns side=±3, front/back depth ribs d=±1)
        for (int sign : new int[]{-1, 1}) {
            int sOut = sign * 4;
            int sMain = sign * 3;
            Direction inwardDir = alongX
                    ? (sign < 0 ? Direction.EAST : Direction.WEST)
                    : (sign < 0 ? Direction.SOUTH : Direction.NORTH);
            Direction outwardDir = inwardDir.getOpposite();

            // Outer sculpted buttress column (h = 0..4) + stair cap + hanging lantern
            int ox = alongX ? bx + sOut : bx;
            int oz = alongX ? bz : bz + sOut;
            for (int h = 0; h <= 4; h++) {
                setBlock(level, new BlockPos(ox, by + h, oz), h == 0 || h == 4 ? accent : arch);
            }
            BlockState outerCorbel = stair.defaultBlockState()
                    .setValue(StairBlock.FACING, inwardDir)
                    .setValue(StairBlock.HALF, Half.BOTTOM);
            setBlockState(level, new BlockPos(ox, by + 5, oz), outerCorbel);
            setBlock(level, new BlockPos(ox, by + 6, oz), wall);
            setBlock(level, new BlockPos(ox, by + 7, oz), lantern);

            // Main monumental column (h = 0..6) + Gold pinnacle finial
            int mx = alongX ? bx + sMain : bx;
            int mz = alongX ? bz : bz + sMain;
            for (int h = 0; h <= 6; h++) {
                setBlock(level, new BlockPos(mx, by + h, mz), (h == 0 || h == 3 || h == 6) ? accent : arch);
            }
            setBlock(level, new BlockPos(mx, by + 7, mz), Blocks.GOLD_BLOCK);
            setBlock(level, new BlockPos(mx, by + 8, mz), lantern);

            // Front & back 3D depth ribs + glowing Stained-Glass Pane energy fins!
            for (int d : new int[]{-1, 1}) {
                int rx = alongX ? bx + sMain : bx + d;
                int rz = alongX ? bz + d : bz + sMain;
                setBlock(level, new BlockPos(rx, by, rz), arch);
                setBlock(level, new BlockPos(rx, by + 1, rz), wall);
                setBlock(level, new BlockPos(rx, by + 2, rz), pane);
                setBlock(level, new BlockPos(rx, by + 3, rz), pane);
                setBlock(level, new BlockPos(rx, by + 4, rz), wall);
                setBlock(level, new BlockPos(rx, by + 5, rz), arch);
                // Hanging lantern right under the outer arch overhang!
                BlockState hangLantern = lantern.defaultBlockState();
                if (hangLantern.hasProperty(LanternBlock.HANGING)) {
                    hangLantern = hangLantern.setValue(LanternBlock.HANGING, true);
                }
                int lx = alongX ? bx + sOut : bx + d;
                int lz = alongX ? bz + d : bz + sOut;
                setBlock(level, new BlockPos(lx, by + 4, lz), arch);
                setBlockState(level, new BlockPos(lx, by + 3, lz), hangLantern);
            }

            // Upside-down Gothic arch corbel at upper inner corner (side=±2, h=5) — keeps h=0..4 100% open!
            int cx2 = alongX ? bx + sign * 2 : bx;
            int cz2 = alongX ? bz : bz + sign * 2;
            BlockState innerCorbel = stair.defaultBlockState()
                    .setValue(StairBlock.FACING, outwardDir)
                    .setValue(StairBlock.HALF, Half.TOP);
            setBlockState(level, new BlockPos(cx2, by + 5, cz2), innerCorbel);
        }

        // 3. Tiered Pointed Gothic Crown Arch (h = 6..8)
        for (int s = -2; s <= 2; s++) {
            int x = alongX ? bx + s : bx;
            int z = alongX ? bz : bz + s;
            setBlock(level, new BlockPos(x, by + 6, z), Math.abs(s) <= 1 ? glow : arch);
            setBlock(level, new BlockPos(x, by + 7, z), s == 0 ? Blocks.GOLD_BLOCK : (Math.abs(s) == 1 ? accent : arch));
            if (Math.abs(s) <= 1) {
                setBlock(level, new BlockPos(x, by + 8, z), s == 0 ? glow : Blocks.GOLD_BLOCK);
            }
        }
        setBlock(level, new BlockPos(bx, by + 9, bz), lantern);
    }

    // =========================================================================
    // COLOSSAL 3D VOXEL SKY ICONS (HOVERING OVER HUB + ALL 7 REALMS!)
    // =========================================================================

    private static void buildSkyIconCrown(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int a = 0; a < 24; a++) {
            double r = (a / 24.0) * Math.PI * 2.0;
            int x = cx + (int) Math.round(Math.cos(r) * 5.2);
            int z = cz + (int) Math.round(Math.sin(r) * 5.2);
            for (int y = 0; y <= 2; y++) {
                Block b = (y == 1 && a % 4 == 0) ? Blocks.EMERALD_BLOCK : Blocks.GOLD_BLOCK;
                setSectionFast(level, x, cy + y, z, b.defaultBlockState(), dirty);
            }
            if (a % 4 == 0) {
                for (int y = 3; y <= 6; y++) {
                    setSectionFast(level, x, cy + y, z, (y == 6 ? Blocks.DIAMOND_BLOCK : Blocks.GOLD_BLOCK).defaultBlockState(), dirty);
                }
            } else if (a % 4 == 2) {
                setSectionFast(level, x, cy + 3, z, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
                setSectionFast(level, x, cy + 4, z, Blocks.EMERALD_BLOCK.defaultBlockState(), dirty);
            }
        }
        // Hollow translucent Emerald Gem frame around central beacon shaft so beam shoots cleanly through!
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy - 3) + Math.abs(dz) <= 2) {
                        Block b = (dx == 0 && dz == 0) ? Blocks.STAINED_GLASS.lime() : Blocks.EMERALD_BLOCK;
                        setSectionFast(level, cx + dx, cy + dy, cz + dz, b.defaultBlockState(), dirty);
                    }
                }
            }
        }
    }

    private static void buildSkyIconCrossbow(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int z = -7; z <= 6; z++) {
            setSectionFast(level, cx, cy, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
            setSectionFast(level, cx, cy + 1, cz + z, Blocks.SPRUCE_PLANKS.defaultBlockState(), dirty);
            if (z <= -3) {
                setSectionFast(level, cx, cy - 1, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
                setSectionFast(level, cx, cy - 2, cz + z - 1, Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
            }
        }
        for (int x = -9; x <= 9; x++) {
            int ax = Math.abs(x);
            int bz = (int) Math.round(5.0 - ax * ax * 0.085);
            Block blk = ax >= 7 ? Blocks.GOLD_BLOCK : (ax % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.DEEPSLATE_BRICKS);
            setSectionFast(level, cx + x, cy + 1, cz + bz, blk.defaultBlockState(), dirty);
            setSectionFast(level, cx + x, cy + 2, cz + bz, blk.defaultBlockState(), dirty);
            if (ax <= 2) setSectionFast(level, cx + x, cy, cz + bz, Blocks.GILDED_BLACKSTONE.defaultBlockState(), dirty);
        }
        for (int i = 1; i <= 8; i++) {
            int sz = (int) Math.round(-2.0 - (i / 9.0) * 2.5);
            setSectionFast(level, cx - 9 + i, cy + 2, cz + sz, Blocks.WOOL.white().defaultBlockState(), dirty);
            setSectionFast(level, cx + 9 - i, cy + 2, cz + sz, Blocks.WOOL.white().defaultBlockState(), dirty);
        }
        for (int z = -4; z <= 10; z++) {
            setSectionFast(level, cx, cy + 2, cz + z, (z >= 7 ? Blocks.SEA_LANTERN : Blocks.DIAMOND_BLOCK).defaultBlockState(), dirty);
        }
        setSectionFast(level, cx - 1, cy + 2, cz + 8, Blocks.SEA_LANTERN.defaultBlockState(), dirty);
        setSectionFast(level, cx + 1, cy + 2, cz + 8, Blocks.SEA_LANTERN.defaultBlockState(), dirty);
        setSectionFast(level, cx, cy + 3, cz + 8, Blocks.SEA_LANTERN.defaultBlockState(), dirty);
        setSectionFast(level, cx, cy + 1, cz + 8, Blocks.SEA_LANTERN.defaultBlockState(), dirty);
    }

    private static void buildSkyIconBed(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int x = -7; x <= 7; x++) {
            for (int z = -3; z <= 3; z++) {
                setSectionFast(level, cx + x, cy, cz + z, Blocks.OAK_PLANKS.defaultBlockState(), dirty);
                Block top = x <= -3 ? Blocks.WOOL.white() : Blocks.WOOL.red();
                setSectionFast(level, cx + x, cy + 1, cz + z, top.defaultBlockState(), dirty);
                setSectionFast(level, cx + x, cy + 2, cz + z, top.defaultBlockState(), dirty);
                if (x <= -4 && Math.abs(z) <= 2) {
                    setSectionFast(level, cx + x, cy + 3, cz + z, Blocks.WOOL.white().defaultBlockState(), dirty);
                }
            }
        }
        for (int[] leg : new int[][]{{-7, -3}, {-7, 3}, {7, -3}, {7, 3}}) {
            setSectionFast(level, cx + leg[0], cy - 1, cz + leg[1], Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
            setSectionFast(level, cx + leg[0], cy - 2, cz + leg[1], Blocks.DARK_OAK_PLANKS.defaultBlockState(), dirty);
        }
    }

    private static void buildSkyIconSwordAndSpear(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        String[] sprite = {
                ".............DD.",
                "............DDD.",
                "...........DDD..",
                "..........DDD...",
                ".........DDD....",
                "........DDD.....",
                "..GG...DDD......",
                "...GG.DDD.......",
                "....GGDD........",
                "...GGGG.........",
                "..WGG..GG.......",
                ".WW.....GG......",
                "GG.............."
        };
        int h = sprite.length, w = sprite[0].length();
        for (int r = 0; r < h; r++) {
            for (int col = 0; col < w; col++) {
                char ch = sprite[r].charAt(col);
                Block b = switch (ch) {
                    case 'D' -> Blocks.DIAMOND_BLOCK;
                    case 'G' -> Blocks.GOLD_BLOCK;
                    case 'W' -> Blocks.DARK_OAK_PLANKS;
                    default -> null;
                };
                if (b == null) continue;
                int x = cx + col - w / 2;
                int y = cy + (h - 1 - r) - h / 2;
                setSectionFast(level, x, y, cz, b.defaultBlockState(), dirty);
                setSectionFast(level, x, y, cz + 1, b.defaultBlockState(), dirty);
            }
        }
        // Crossed Golden Spear along the opposite diagonal!
        for (int i = -7; i <= 7; i++) {
            Block b = i >= 4 ? Blocks.GOLD_BLOCK : Blocks.SPRUCE_PLANKS;
            setSectionFast(level, cx - i, cy + i, cz + 2, b.defaultBlockState(), dirty);
            if (i >= 5) {
                setSectionFast(level, cx - i + 1, cy + i, cz + 2, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
                setSectionFast(level, cx - i, cy + i - 1, cz + 2, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
            }
        }
    }

    private static void buildSkyIconLuckyBlock(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int x = -4; x <= 4; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -4; z <= 4; z++) {
                    boolean shell = Math.abs(x) == 4 || Math.abs(y) == 4 || Math.abs(z) == 4;
                    if (!shell) continue;
                    boolean edge = (Math.abs(x) == 4 && Math.abs(y) == 4)
                            || (Math.abs(y) == 4 && Math.abs(z) == 4)
                            || (Math.abs(x) == 4 && Math.abs(z) == 4);
                    // Sculpt crisp white Quartz '?' pixel motif on the 4 vertical faces!
                    int u = Math.abs(z) == 4 ? x : z;
                    boolean qMark = (Math.abs(y) < 4) && (
                            (y == 2 && u >= -1 && u <= 1)
                                    || (y == 1 && (u == -2 || u == 2))
                                    || (y == 0 && (u == 1 || u == 2))
                                    || (y == -1 && u == 0)
                                    || (y == -3 && u == 0));
                    Block b = edge ? Blocks.GOLD_BLOCK : (qMark ? Blocks.QUARTZ_BLOCK : Blocks.OCHRE_FROGLIGHT);
                    setSectionFast(level, cx + x, cy + y, cz + z, b.defaultBlockState(), dirty);
                }
            }
        }
    }

    private static void buildSkyIconWarHammer(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int y = -7; y <= 6; y++) {
            setSectionFast(level, cx, cy + y, cz, (y == -7 || y == 6 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS).defaultBlockState(), dirty);
            setSectionFast(level, cx + 1, cy + y, cz, (y == -7 || y == 6 ? Blocks.GOLD_BLOCK : Blocks.SPRUCE_PLANKS).defaultBlockState(), dirty);
        }
        for (int x = -5; x <= 6; x++) {
            for (int y = 2; y <= 6; y++) {
                for (int z = -2; z <= 2; z++) {
                    boolean cap = x == -5 || x == 6;
                    boolean band = x == -2 || x == 3;
                    boolean core = Math.abs(z) == 2 && y == 4 && x >= -1 && x <= 2;
                    Block b = core ? Blocks.SHROOMLIGHT : ((cap || band) ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS);
                    setSectionFast(level, cx + x, cy + y, cz + z, b.defaultBlockState(), dirty);
                }
            }
        }
    }

    private static void buildSkyIconElytraSword(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        // Sweeping Spread Enchanted Elytra Wings (X: -9..+9)
        for (int side : new int[]{-1, 1}) {
            for (int w = 1; w <= 9; w++) {
                int yTop = 4 - (w / 3);
                int yBot = -4 + (w / 2);
                int zCurve = w / 3;
                for (int y = yBot; y <= yTop; y++) {
                    boolean rim = (y == yTop || y == yBot || w == 9);
                    Block b = rim ? Blocks.GOLD_BLOCK
                            : ((w + y) % 3 == 0 ? Blocks.SEA_LANTERN : Blocks.STAINED_GLASS.cyan());
                    setSectionFast(level, cx + side * w, cy + y, cz + zCurve, b.defaultBlockState(), dirty);
                }
            }
        }
        // Heroic Vertical Diamond & Gold PvP Sword right down the center!
        for (int y = -6; y <= 8; y++) {
            Block b = y < -2 ? Blocks.DARK_OAK_PLANKS : (y == -2 ? Blocks.GOLD_BLOCK : Blocks.DIAMOND_BLOCK);
            setSectionFast(level, cx, cy + y, cz - 1, b.defaultBlockState(), dirty);
            setSectionFast(level, cx, cy + y, cz, b.defaultBlockState(), dirty);
        }
        for (int x = -3; x <= 3; x++) {
            setSectionFast(level, cx + x, cy - 2, cz - 1, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
            setSectionFast(level, cx + x, cy - 2, cz, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
        }
        setSectionFast(level, cx, cy - 7, cz - 1, Blocks.GOLD_BLOCK.defaultBlockState(), dirty);
    }

    private static void buildSkyIconGrassPickaxe(ServerLevel level, int cx, int cy, int cz, Set<Long> dirty) {
        for (int x = -4; x <= 4; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -4; z <= 4; z++) {
                    boolean shell = Math.abs(x) == 4 || Math.abs(y) == 4 || Math.abs(z) == 4;
                    if (!shell) continue;
                    setSectionFast(level, cx + x, cy + y, cz + z,
                            (y >= 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), dirty);
                }
            }
        }
        for (int i = 0; i <= 7; i++) {
            setSectionFast(level, cx + i - 3, cy + 5 + i, cz, Blocks.SPRUCE_PLANKS.defaultBlockState(), dirty);
        }
        int[][] head = {{0, 13}, {1, 13}, {2, 13}, {3, 13}, {4, 12}, {5, 11}, {5, 10}, {5, 9}, {4, 13}};
        for (int[] h : head) {
            setSectionFast(level, cx + h[0], cy + h[1], cz, Blocks.DIAMOND_BLOCK.defaultBlockState(), dirty);
            setSectionFast(level, cx + h[0], cy + h[1], cz + 1, Blocks.DIAMOND_BLOCK.defaultBlockState(), dirty);
        }
    }

    // =========================================================================
    // PRO-BUILDER SCULPTING HELPERS (ORGANIC ISLANDS, TREES, GOTHIC SPIRES)
    // =========================================================================

    @FunctionalInterface
    private interface TopBlockFn {
        Block get(int x, int y, int z, double distCenter, double edgeFactor);
    }

    @FunctionalInterface
    private interface CliffBlockFn {
        Block get(int x, int y, int z, int depthFromTop, int totalUnder);
    }

    @FunctionalInterface
    private interface WallPalette {
        Block get(int x, int y, int z, int baseY, int totalH);
    }

    private static void sculptOrganicIsland(
            ServerLevel level, int cx, int cy, int cz,
            double baseR, int depth, int seed, double flatR, double hillAmp,
            TopBlockFn topFn, CliffBlockFn cliffFn,
            boolean hangChains, boolean glowBerries, double vineChance,
            Set<Long> dirty
    ) {
        double lobeLift1 = hillAmp > 0.01 ? 1.5 : 0.0;
        double lobeLift2 = hillAmp > 0.01 ? 1.0 : 0.0;
        double[][] lobes = {
                {0.0, 0.0, baseR, 0.0},
                {baseR * 0.26, -baseR * 0.16, baseR * 0.52, lobeLift1},
                {-baseR * 0.24, baseR * 0.20, baseR * 0.50, lobeLift2}
        };
        int pad = (int) Math.ceil(baseR * 1.18);
        for (int dx = -pad; dx <= pad; dx++) {
            for (int dz = -pad; dz <= pad; dz++) {
                double field = 0.0;
                double wLift = 0.0;
                for (double[] lb : lobes) {
                    double d = Math.hypot(dx - lb[0], dz - lb[1]);
                    double nm = d / lb[2];
                    if (nm < 1.24) {
                        double inf = Math.pow(Math.max(0.0, 1.0 - nm / 1.24), 1.8);
                        field += inf;
                        wLift += lb[3] * inf;
                    }
                }
                double coast = (fbm2((cx + dx) * 0.08, (cz + dz) * 0.08, seed, 3) - 0.5) * 0.24;
                double dens = field + coast;
                if (dens < 0.24) continue;
                double edgeF = Math.min(1.0, (dens - 0.24) / 0.52);

                double dCenter = Math.hypot(dx, dz);
                int topY = cy;
                if (hillAmp > 0.01) {
                    double hill = (fbm2((cx + dx) * 0.07, (cz + dz) * 0.07, seed + 29, 3) - 0.5) * hillAmp;
                    topY = cy + (int) Math.round((wLift / Math.max(0.01, field)) + hill * edgeF);
                    if (flatR > 0.0 && dCenter < flatR) {
                        double bl = Math.max(0.0, 1.0 - dCenter / flatR);
                        topY = (int) Math.round(topY * (1.0 - bl) + cy * bl);
                    }
                }

                double spk = fbm2((cx + dx) * 0.11, (cz + dz) * 0.11, seed + 61, 3);
                int under = Math.max(3, (int) Math.round(depth * Math.pow(edgeF, 0.62) * (0.58 + spk * 0.72)));
                int botY = Math.max(level.getMinY() + 4, topY - under);

                for (int y = botY; y <= topY; y++) {
                    int dTop = topY - y;
                    Block blk = (dTop == 0)
                            ? topFn.get(cx + dx, y, cz + dz, dCenter, edgeF)
                            : cliffFn.get(cx + dx, y, cz + dz, dTop, under);
                    setSectionFast(level, cx + dx, y, cz + dz, blk.defaultBlockState(), dirty);
                }

                // Hanging chains or glowing cave-vines under the organic cliff rim!
                if (edgeF < 0.26 && hash2(cx + dx, cz + dz, seed + 97) < vineChance) {
                    int vLen = 3 + (int) Math.floor(hash2(cx + dx, cz + dz, seed + 101) * 5.0);
                    for (int v = 1; v <= vLen; v++) {
                        int vy = botY - v;
                        if (vy <= level.getMinY() + 2) break;
                        BlockState hangState;
                        if (hangChains) {
                            hangState = Blocks.IRON_CHAIN.defaultBlockState();
                        } else if (v == vLen) {
                            hangState = Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, glowBerries);
                        } else {
                            hangState = Blocks.CAVE_VINES_PLANT.defaultBlockState()
                                    .setValue(CaveVines.BERRIES, glowBerries && v % 2 == 0);
                        }
                        setSectionFast(level, cx + dx, vy, cz + dz, hangState, dirty);
                    }
                }
            }
        }
    }

    private static Block standardCliff(int x, int y, int z, int dTop, int under) {
        double t = dTop / (double) Math.max(1, under);
        if (dTop <= 1) return Blocks.DIRT;
        if (t < 0.30) return hash2(x, y + z, 9) < 0.25 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
        if (t < 0.54) return hash2(x, y + z, 13) < 0.50 ? Blocks.ANDESITE : Blocks.COBBLESTONE;
        if (t < 0.76) return hash2(x + y, z, 17) < 0.55 ? Blocks.TUFF : Blocks.COBBLED_DEEPSLATE;
        return Blocks.DEEPSLATE;
    }

    private static void buildOrganicTree(ServerLevel level, int bx, int by, int bz,
                                         Block log, Block leafA, Block leafB, int h, double spread, Set<Long> dirty) {
        double lx = (hash2(bx, bz, 31) - 0.5) * 2.6;
        double lz = (hash2(bx, bz, 47) - 0.5) * 2.6;
        BlockState logState = log.defaultBlockState();
        BlockState stateA = persistentLeaves(leafA);
        BlockState stateB = persistentLeaves(leafB);

        // Flared organic roots
        for (int r = 0; r < 4; r++) {
            double a = (r / 4.0) * Math.PI * 2.0 + 0.4;
            setSectionFast(level, bx + (int) Math.round(Math.cos(a) * 1.4), by, bz + (int) Math.round(Math.sin(a) * 1.4), logState, dirty);
        }
        // Sweeping curved trunk
        for (int i = 0; i <= h; i++) {
            double t = i / (double) h;
            int tx = bx + (int) Math.round(lx * t * t);
            int tz = bz + (int) Math.round(lz * t * t);
            setSectionFast(level, tx, by + i, tz, logState, dirty);
            if (i < h * 0.42) {
                setSectionFast(level, tx + 1, by + i, tz, logState, dirty);
            }
        }
        // Crown + 4 reaching organic boughs
        List<double[]> clusters = new ArrayList<>();
        clusters.add(new double[]{bx + lx, by + h + 1.0, bz + lz, spread * 0.72});
        for (int b = 0; b < 4; b++) {
            double a = (b / 4.0) * Math.PI * 2.0 + hash2(bx + b, bz, 71) * 0.8;
            double sh = h * (0.56 + (b % 2) * 0.15);
            double t0 = sh / h;
            double sx = bx + lx * t0 * t0;
            double sz = bz + lz * t0 * t0;
            double bl = spread * 0.80;
            for (int s = 0; s <= (int) Math.ceil(bl); s++) {
                double bt = s / Math.max(1.0, bl);
                setSectionFast(level,
                        (int) Math.round(sx + Math.cos(a) * bl * bt),
                        (int) Math.round(by + sh + Math.sin(bt * 2.2) * 2.2),
                        (int) Math.round(sz + Math.sin(a) * bl * bt),
                        logState, dirty);
            }
            clusters.add(new double[]{sx + Math.cos(a) * bl, by + sh + 2.3, sz + Math.sin(a) * bl, spread * 0.56});
        }
        for (double[] cl : clusters) {
            int ir = (int) Math.ceil(cl[3]);
            int maxDy = (int) Math.ceil(cl[3] * 0.62);
            for (int dy = -1; dy <= maxDy; dy++) {
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        double d = Math.sqrt(dx * dx + (dy * 1.5) * (dy * 1.5) + dz * dz);
                        int tx = (int) Math.round(cl[0] + dx);
                        int ty = (int) Math.round(cl[1] + dy);
                        int tz = (int) Math.round(cl[2] + dz);
                        if (d <= cl[3] + (hash2(tx, tz + dy, 131) - 0.5)) {
                            if (level.getBlockState(new BlockPos(tx, ty, tz)).isAir()) {
                                setSectionFast(level, tx, ty, tz, hash2(tx, ty + tz, 99) < 0.30 ? stateB : stateA, dirty);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void buildGothicSpire(
            ServerLevel level, int cx, int by, int cz,
            double r, int bodyH, int spireH,
            WallPalette wallFn, WallPalette roofFn,
            Block trimBlk, Block stairBlk, Block wallBlk, Block winBlk, Block lanternBlk,
            Set<Long> dirty
    ) {
        int ir = (int) Math.ceil(r) + 1;
        // Grounded plinth foundation
        for (int dy = -4; dy <= 0; dy++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    if (Math.hypot(dx, dz) <= r + 0.8) {
                        setSectionFast(level, cx + dx, by + dy, cz + dz, trimBlk.defaultBlockState(), dirty);
                    }
                }
            }
        }
        // Hollow tower shaft with glowing arched windows
        for (int h = 1; h <= bodyH; h++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r + 0.25 || d < r - 1.15) continue;
                    boolean card = (dx == 0 && Math.abs(dz) >= r - 0.8) || (dz == 0 && Math.abs(dx) >= r - 0.8);
                    boolean winH = (h >= (int) (bodyH * 0.44) && h <= (int) (bodyH * 0.58))
                            || (h >= (int) (bodyH * 0.72) && h <= (int) (bodyH * 0.84));
                    Block b = (card && winH) ? winBlk : wallFn.get(cx + dx, by + h, cz + dz, by, bodyH);
                    setSectionFast(level, cx + dx, by + h, cz + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        // Protruding Gothic Buttresses + Upside-down Stair Corbels
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Direction[] faceIn = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
        for (int i = 0; i < 4; i++) {
            int dx = dirs[i][0], dz = dirs[i][1];
            int bx = cx + (int) Math.round(dx * (r + 0.7));
            int bz = cz + (int) Math.round(dz * (r + 0.7));
            for (int h = 1; h <= bodyH - 2; h++) {
                BlockState st = (h == bodyH - 2)
                        ? stairBlk.defaultBlockState().setValue(StairBlock.FACING, faceIn[i]).setValue(StairBlock.HALF, Half.BOTTOM)
                        : wallFn.get(bx, by + h, bz, by, bodyH).defaultBlockState();
                setSectionFast(level, bx, by + h, bz, st, dirty);
            }
            BlockState corbel = stairBlk.defaultBlockState().setValue(StairBlock.FACING, faceIn[i]).setValue(StairBlock.HALF, Half.TOP);
            setSectionFast(level, cx + (int) Math.round(dx * (r + 1.0)), by + bodyH - 1, cz + (int) Math.round(dz * (r + 1.0)), corbel, dirty);
        }
        // Overhanging crenellated crown + corner hanging lanterns
        int topY = by + bodyH;
        double gr = r + 0.9;
        int igr = (int) Math.ceil(gr);
        for (int dx = -igr; dx <= igr; dx++) {
            for (int dz = -igr; dz <= igr; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= gr + 0.15) {
                    setSectionFast(level, cx + dx, topY, cz + dz,
                            (d > gr - 1.0 ? trimBlk : Blocks.DARK_OAK_PLANKS).defaultBlockState(), dirty);
                    if (d > gr - 0.95 && ((dx + dz) & 1) == 0) {
                        setBlock(level, new BlockPos(cx + dx, topY + 1, cz + dz), wallBlk);
                    }
                }
            }
        }
        BlockState hangLantern = lanternBlk.defaultBlockState();
        if (hangLantern.hasProperty(LanternBlock.HANGING)) {
            hangLantern = hangLantern.setValue(LanternBlock.HANGING, true);
        }
        for (int[] cor : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            setBlockState(level, new BlockPos(
                    cx + (int) Math.round(cor[0] * (r + 0.6)),
                    topY - 1,
                    cz + (int) Math.round(cor[1] * (r + 0.6))), hangLantern);
        }
        // Steep concave spire roof + Gold pinnacle finial
        int rb = topY + 1;
        for (int h = 0; h <= spireH; h++) {
            double t = h / (double) Math.max(1, spireH);
            double sr = Math.max(0.45, (r + 1.35) * Math.pow(1.0 - t, 1.3));
            int isr = (int) Math.ceil(sr);
            for (int dx = -isr; dx <= isr; dx++) {
                for (int dz = -isr; dz <= isr; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > sr + 0.25) continue;
                    Block b = (h == 0 && d > sr - 0.95) ? trimBlk : roofFn.get(cx + dx, rb + h, cz + dz, rb, spireH);
                    setSectionFast(level, cx + dx, rb + h, cz + dz, b.defaultBlockState(), dirty);
                }
            }
        }
        setBlock(level, new BlockPos(cx, rb + spireH + 1, cz), Blocks.GOLD_BLOCK);
        setBlock(level, new BlockPos(cx, rb + spireH + 2, cz), lanternBlk);
    }

    // =========================================================================
    // LIVE SWIRLING PORTAL PARTICLES & GLOWING PARABOLIC SKY-LAUNCH ARCS!
    // =========================================================================

    public static void emitPortalParticles(ServerLevel voidLevel) {
        double phase = (arcAnimStep * 0.45);
        for (IslandPortal portal : cachedPortals) {
            BlockPos p = portal.portalCenter();
            double cx = p.getX() + 0.5;
            double cy = p.getY() + 2.5;
            double cz = p.getZ() + 0.5;
            // Layer 1: Realm's signature particle swirling up from the glowing threshold
            voidLevel.sendParticles(portal.particle(), cx, cy, cz, 5, 1.25, 1.65, 1.25, 0.02);
            // Layer 2: Colored swirling vortex ring inside the open archway
            DustParticleOptions dust = new DustParticleOptions(portal.vortexColorRgb(), 1.35f);
            for (int k = 0; k < 4; k++) {
                double a = phase + k * (Math.PI * 0.5);
                double rad = 1.45;
                double ox = portal.alongX() ? Math.cos(a) * rad : 0.0;
                double oz = portal.alongX() ? 0.0 : Math.cos(a) * rad;
                double oy = Math.sin(a) * 1.85;
                voidLevel.sendParticles(dust, cx + ox, cy + oy, cz + oz, 1, 0.08, 0.08, 0.08, 0.0);
            }
        }
    }

    public static void emitLaunchArcParticles(ServerLevel voidLevel) {
        arcAnimStep++;
        double shift = (arcAnimStep % 12) / 12.0;
        for (LaunchPad pad : cachedLaunchPads) {
            // Emit animated glowing beads only on outbound pads (each pair shares the same parabolic sky ribbon!)
            if (!pad.outbound()) {
                // Subtle bounce sparkle on return pads
                voidLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        pad.padCenter().getX() + 0.5, pad.padCenter().getY() + 1.15, pad.padCenter().getZ() + 0.5,
                        2, 0.85, 0.25, 0.85, 0.01);
                continue;
            }
            Vec3 from = new Vec3(pad.padCenter().getX() + 0.5, pad.padCenter().getY() + 1.2, pad.padCenter().getZ() + 0.5);
            Vec3 to = pad.destPos();
            DustParticleOptions dust = new DustParticleOptions(pad.arcColorRgb(), 1.4f);
            voidLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, from.x, from.y, from.z, 2, 0.85, 0.25, 0.85, 0.01);
            // 7 animated glowing beads gliding along the parabolic sky ribbon toward the satellite realm!
            for (int i = 0; i < 7; i++) {
                double t = (i + shift) / 7.0;
                Vec3 pt = evalLaunchArc(from, to, pad.apexY(), t);
                voidLevel.sendParticles(dust, pt.x, pt.y, pt.z, 1, 0.06, 0.06, 0.06, 0.0);
            }
        }
        ElytraLaunchPad ep = cachedElytraLaunchPad;
        if (ep != null) {
            double ex = ep.padCenter().getX() + 0.5;
            double ey = ep.padCenter().getY() + 1.2;
            double ez = ep.padCenter().getZ() + 0.5;
            DustParticleOptions emeraldDust = new DustParticleOptions(0x10B981, 1.5f);
            DustParticleOptions pinkDust = new DustParticleOptions(0xF472B6, 1.3f);
            voidLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, ex, ey, ez, 4, 1.3, 0.3, 1.3, 0.02);
            double height = Math.max(12.0, ep.peakY() - ey);
            for (int k = 0; k < 8; k++) {
                double frac = ((k + shift) / 8.0);
                double y = ey + frac * Math.min(28.0, height);
                double ang = (arcAnimStep * 0.35) + frac * Math.PI * 4.0;
                double rad = 1.6 * (1.0 - frac * 0.45);
                voidLevel.sendParticles((k & 1) == 0 ? emeraldDust : pinkDust,
                        ex + Math.cos(ang) * rad, y, ez + Math.sin(ang) * rad,
                        1, 0.05, 0.05, 0.05, 0.0);
                if (k % 2 == 0) {
                    voidLevel.sendParticles(ParticleTypes.END_ROD,
                            ex - Math.cos(ang) * rad * 0.7, y, ez - Math.sin(ang) * rad * 0.7,
                            1, 0.02, 0.05, 0.02, 0.02);
                }
            }
        }
    }

    /** Evaluates a smooth quadratic-height parabolic launch arc from {@code from} to {@code to} peaking at {@code apexY}. */
    public static Vec3 evalLaunchArc(Vec3 from, Vec3 to, double apexY, double t) {
        double ct = Math.max(0.0, Math.min(1.0, t));
        double x = from.x + (to.x - from.x) * ct;
        double z = from.z + (to.z - from.z) * ct;
        double linearY = from.y + (to.y - from.y) * ct;
        double midY = 0.5 * (from.y + to.y);
        double lift = Math.max(4.0, apexY - midY);
        double y = linearY + 4.0 * ct * (1.0 - ct) * lift;
        return new Vec3(x, y, z);
    }

    // =========================================================================
    // SKY CLEAR, MOB SWEEP, NPCS, HOLOGRAMS & FAST BLOCK HELPERS
    // =========================================================================

    private static final BlockPos.MutableBlockPos FAST_CURSOR = new BlockPos.MutableBlockPos();

    private static void clearSkyCylinderFast(ServerLevel level, int cx, int cz, int radius, int minY, int maxY) {
        int minChunkX = (cx - radius) >> 4;
        int maxChunkX = (cx + radius) >> 4;
        int minChunkZ = (cz - radius) >> 4;
        int maxChunkZ = (cz + radius) >> 4;
        int radSq = radius * radius;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = chunkX << 4;
                int baseZ = chunkZ << 4;

                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection section = sections[si];
                    if (section == null || section.hasOnlyAir()) continue;
                    int secBaseY = chunkMinY + (si << 4);
                    if (secBaseY + 15 < minY || secBaseY > maxY) continue;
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

    public static void sweepStrayHubMobs(ServerLevel level) {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        AABB box = new AABB(
                c.getX() - 150, c.getY() - 40, c.getZ() - 150,
                c.getX() + 150, Math.min(level.getMaxY(), c.getY() + 175), c.getZ() + 150);
        for (Entity e : level.getEntities((Entity) null, box,
                ent -> ent instanceof Mob && !ent.entityTags().contains(HUB_ENTITY_TAG))) {
            e.discard();
        }
    }

    private static void spawnIslandNpc(ServerLevel level, double x, double y, double z, float yaw, IslandTheme theme) {
        Villager npc = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        if (npc == null) return;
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
        if (holo == null) return;
        holo.setPos(x, y, z);
        holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        holo.setNoGravity(true);
        holo.setPermanentlyInvulnerable(true);
        holo.addTag(HUB_ENTITY_TAG);
        holo.setText(text);
        level.addFreshEntity(holo);
    }

    public static String getNpcTarget(Entity entity) {
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(NPC_TAG_PREFIX)) {
                return tag.substring(NPC_TAG_PREFIX.length());
            }
        }
        return null;
    }

    private static BlockPos offsetLocal(int ix, int iy, int iz, double dirX, double dirZ, double forward, double right) {
        double perpX = -dirZ;
        double perpZ = dirX;
        int x = ix + (int) Math.round(dirX * forward + perpX * right);
        int z = iz + (int) Math.round(dirZ * forward + perpZ * right);
        return new BlockPos(x, iy, z);
    }

    private static BlockState persistentLeaves(Block leaves) {
        BlockState st = leaves.defaultBlockState();
        return st.hasProperty(LeavesBlock.PERSISTENT) ? st.setValue(LeavesBlock.PERSISTENT, true) : st;
    }

    private static void setSectionFast(ServerLevel level, int x, int y, int z, BlockState state, Set<Long> dirty) {
        if (y < level.getMinY() || y >= level.getMaxY()) return;
        FAST_CURSOR.set(x, y, z);
        if (!level.getBlockState(FAST_CURSOR).equals(state)) {
            level.setBlock(FAST_CURSOR, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void flushDirtyChunks(ServerLevel level, Set<Long> dirtyChunks) {
        // Vanilla level.setBlock already maintains light sections, heightmaps, and client updates safely!
    }

    private static void setBlock(ServerLevel level, BlockPos pos, Block block) {
        setBlockState(level, pos, block.defaultBlockState());
    }

    private static void setBlockState(ServerLevel level, BlockPos pos, BlockState bs) {
        Block block = bs.getBlock();
        int flags = (block instanceof CrossCollisionBlock || block instanceof WallBlock)
                ? Block.UPDATE_CLIENTS
                : (Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!level.getBlockState(pos).equals(bs) || flags == Block.UPDATE_CLIENTS) {
            level.setBlock(pos, bs, flags);
        }
    }

    // Smooth deterministic 2D noise matching finlandia_sky_island.html
    private static double hash2(int x, int z, int seed) {
        long h = x * 374761393L + z * 668265263L + seed * 1442695041L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 0xFFFFL) / 65536.0;
    }

    private static double valueNoise2(double x, double z, int seed) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uz = fz * fz * (3.0 - 2.0 * fz);
        double a = hash2(ix, iz, seed);
        double b = hash2(ix + 1, iz, seed);
        double c = hash2(ix, iz + 1, seed);
        double d = hash2(ix + 1, iz + 1, seed);
        return a + (b - a) * ux + (c - a) * uz + (a - b - c + d) * ux * uz;
    }

    private static double fbm2(double x, double z, int seed, int octaves) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += valueNoise2(x * freq, z * freq, seed + i * 19) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.0;
        }
        return sum / Math.max(1e-6, norm);
    }

    public static Vec3 getSpawnPos() {
        BlockPos c = FinlandiaWorlds.HUB_CENTER;
        return new Vec3(
                c.getX() + AlpineSakuraHubCenter.SPAWN_OFFSET_X + 0.5,
                c.getY() + 1.0,
                c.getZ() + AlpineSakuraHubCenter.SPAWN_OFFSET_Z + 0.5
        );
    }

    public static void markNeedsRebuild() {
        hubBuilt = false;
        cachedPortals = List.of();
        cachedLaunchPads = List.of();
        cachedElytraLaunchPad = null;
    }
}
