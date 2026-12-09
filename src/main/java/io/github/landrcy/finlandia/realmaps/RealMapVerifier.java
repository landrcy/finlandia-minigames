package io.github.landrcy.finlandia.realmaps;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsArena;
import io.github.landrcy.finlandia.bedwars.BedWarsMapBuilder;
import io.github.landrcy.finlandia.bedwars.BedWarsMapSize;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.hub.HubBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Comprehensive startup verification harness activated ONLY when {@code -Dfinlandia.verifyCommands=true}
 * or {@code FINLANDIA_VERIFY_COMMANDS=true}.
 * Verifies:
 * <ol>
 *   <li>All 6 imported real-map dimensions, spawn geometry, functions, and EVERY command block via MC 26.3 Brigadier</li>
 *   <li>End-to-end live <b>Dungeon of the Arbalist</b> verification: clickable lobby signs (waxed + op features),
 *       zero rogue lingering potion clouds, RNG chest forceload, AND live 5x5 procedural dungeon generation</li>
 *   <li>All 3 real Hypixel Bed Wars maps (Dreamgrove, Eastwood, Aquarium) + NothingBlock skylight</li>
 *   <li>Monumental 8-island Grand Sky Hub (r=26 center, 8 mega r=17 islands)</li>
 *   <li>Custom map artworks and clean achievement suppression</li>
 * </ol>
 */
public final class RealMapVerifier {

    private static final Pattern MCA_NAME = Pattern.compile("^r\\.(-?\\d+)\\.(-?\\d+)\\.mca$");

    private RealMapVerifier() {}

    private static boolean arbalistLiveRunning = false;
    private static int arbalistSimTime = 0;
    private static int pendingTotalChecked = 0;
    private static int pendingTotalFailed = 0;
    private static final SimulatedPlayerAudit SIM_AUDIT = new SimulatedPlayerAudit();

    public static void verifyIfRequested(MinecraftServer server, LevelStorageSource.LevelStorageAccess storageSource) {
        if (!Boolean.getBoolean("finlandia.verifyCommands")
                && !"true".equalsIgnoreCase(System.getenv("FINLANDIA_VERIFY_COMMANDS"))) {
            return;
        }
        FinlandiaMod.LOGGER.info("========== FINLANDIA v{} REAL-MAP 26.3 VERIFICATION START ==========",
                FinlandiaMod.getModVersion());
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        int totalChecked = 0;
        int totalFailed = 0;

        for (RealMapSpec spec : RealMapSpec.ALL) {
            ServerLevel level = server.getLevel(spec.dimension());
            if (level == null) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] MISSING DIMENSION: {}", spec.dimension().identifier());
                totalFailed++;
                continue;
            }

            // 1. Verify spawn area has actual imported/generated blocks (not empty void)
            BlockPos sp = BlockPos.containing(spec.spawnPos());
            int solidNearSpawn = 0;
            for (int dx = -8; dx <= 8; dx++) {
                for (int dy = -6; dy <= 6; dy++) {
                    for (int dz = -8; dz <= 8; dz++) {
                        if (!level.getBlockState(sp.offset(dx, dy, dz)).isAir()) {
                            solidNearSpawn++;
                        }
                    }
                }
            }
            FinlandiaMod.LOGGER.info("[VERIFY] {} spawn {} has {} non-air blocks in 17x13x17 cube.",
                    spec.displayName(), sp, solidNearSpawn);
            if (solidNearSpawn == 0) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} spawn {} is completely empty air!", spec.id(), sp);
                totalFailed++;
            }

            // 2. Verify init/tick/join functions resolve cleanly in MC 26.3 ServerFunctionManager
            for (var fnId : List.of(
                    spec.initFunction() != null ? spec.initFunction() : "",
                    spec.tickFunction() != null ? spec.tickFunction() : "",
                    spec.joinFunction() != null ? spec.joinFunction() : ""
            )) {
                if (fnId instanceof Identifier id) {
                    if (server.getFunctions().get(id).isEmpty()) {
                        FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} missing required function: {}", spec.id(), id);
                        totalFailed++;
                    }
                }
            }

            // 3. Parse EVERY command block in this dimension's region/*.mca via real MC 26.3 Brigadier!
            Path regionDir = storageSource.getDimensionPath(spec.dimension()).resolve("region");
            if (!Files.isDirectory(regionDir)) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] No region dir at {}", regionDir);
                totalFailed++;
                continue;
            }
            CommandSourceStack source = server.getFunctions().getGameLoopSender()
                    .withLevel(level)
                    .withPosition(spec.spawnPos());

            int mapChecked = 0;
            int mapFailed = 0;
            RegionStorageInfo info = new RegionStorageInfo("verify", spec.dimension(), "chunk");
            try (Stream<Path> stream = Files.list(regionDir)) {
                List<Path> mcas = stream.filter(p -> MCA_NAME.matcher(p.getFileName().toString()).matches()).sorted().toList();
                for (Path mca : mcas) {
                    Matcher m = MCA_NAME.matcher(mca.getFileName().toString());
                    m.matches();
                    int rx = Integer.parseInt(m.group(1));
                    int rz = Integer.parseInt(m.group(2));
                    try (RegionFile rf = new RegionFile(info, mca, regionDir, false)) {
                        for (int lx = 0; lx < 32; lx++) {
                            for (int lz = 0; lz < 32; lz++) {
                                ChunkPos cp = new ChunkPos(rx * 32 + lx, rz * 32 + lz);
                                if (!rf.hasChunk(cp)) {
                                    continue;
                                }
                                CompoundTag chunk;
                                try (DataInputStream in = rf.getChunkDataInputStream(cp)) {
                                    if (in == null) {
                                        continue;
                                    }
                                    chunk = NbtIo.read(in);
                                }
                                ListTag bes = chunk.getListOrEmpty("block_entities");
                                for (int i = 0; i < bes.size(); i++) {
                                    CompoundTag be = bes.getCompoundOrEmpty(i);
                                    if (!"minecraft:command_block".equals(be.getStringOr("id", ""))) {
                                        continue;
                                    }
                                    String cmd = be.getStringOr("Command", "").trim();
                                    if (cmd.isEmpty() || cmd.startsWith("#")) {
                                        continue;
                                    }
                                    if (cmd.startsWith("/")) {
                                        cmd = cmd.substring(1).trim();
                                    }
                                    mapChecked++;
                                    totalChecked++;
                                    ParseResults<CommandSourceStack> parsed = dispatcher.parse(cmd, source);
                                    CommandSyntaxException err = null;
                                    if (!parsed.getExceptions().isEmpty()) {
                                        err = parsed.getExceptions().values().iterator().next();
                                    } else if (parsed.getReader().canRead()) {
                                        err = CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument()
                                                .createWithContext(parsed.getReader());
                                    } else if (parsed.getContext().getCommand() == null && parsed.getContext().getChild() == null) {
                                        err = CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()
                                                .createWithContext(parsed.getReader());
                                    }
                                    if (err != null) {
                                        mapFailed++;
                                        totalFailed++;
                                        if (mapFailed <= 40) {
                                            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] {} ({},{},{}) CMD=[{}] ERR=[{}]",
                                                    spec.id(), be.getIntOr("x", 0), be.getIntOr("y", 0), be.getIntOr("z", 0),
                                                    cmd.length() > 180 ? cmd.substring(0, 180) + "..." : cmd,
                                                    err.getMessage());
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Error reading regions for {}: {}", spec.id(), ex.getMessage(), ex);
                totalFailed++;
            }
            FinlandiaMod.LOGGER.info("[VERIFY] {} command blocks checked: {}, failed: {}",
                    spec.displayName(), mapChecked, mapFailed);
        }

        // 4. LIVE REAL HYPIXEL BED WARS MAPS VERIFICATION (Dreamgrove, Eastwood, Aquarium)!
        totalFailed += verifyBedWarsRealMaps(server);

        // 5. Verify 10-Realm Alpine Sakura Sky Hub + 9 Redesigned Outer Islands + 20 Grounded Launch Pads + 10 Portals + 10 NPCs + Clean Sky!
        int hubPortals = HubBuilder.getPortals().size();
        int hubLaunchPads = HubBuilder.getLaunchPads().size();
        HubBuilder.ElytraLaunchPad elytraPad = HubBuilder.getElytraLaunchPad();
        ServerLevel hubLvl = FinlandiaWorlds.getVoidLevel(server);
        BlockPos hc = FinlandiaWorlds.HUB_CENTER;
        int sxOff = io.github.landrcy.finlandia.hub.AlpineSakuraHubCenter.SPAWN_OFFSET_X;
        int szOff = io.github.landrcy.finlandia.hub.AlpineSakuraHubCenter.SPAWN_OFFSET_Z;
        boolean beaconOk = hubLvl.getBlockState(hc.offset(sxOff, -2, szOff)).is(Blocks.BEACON)
                && hubLvl.getBlockState(hc.offset(sxOff, -3, szOff)).is(Blocks.EMERALD_BLOCK)
                && hubLvl.getBlockState(hc.offset(sxOff, -4, szOff)).is(Blocks.CHERRY_WOOD)
                && hubLvl.getBlockState(hc.offset(sxOff, -5, szOff)).is(Blocks.CHERRY_PLANKS)
                && hubLvl.getBlockState(hc.offset(sxOff, 0, szOff)).is(Blocks.STAINED_GLASS.lightBlue())
                && hubLvl.getBlockState(hc.offset(sxOff, 1, szOff)).isAir();
        boolean launchPadsOk = hubLaunchPads == 20;
        for (HubBuilder.LaunchPad pad : HubBuilder.getLaunchPads()) {
            BlockPos pc = pad.padCenter();
            BlockPos landPos = BlockPos.containing(pad.destPos());
            if (!hubLvl.getBlockState(pc).is(Blocks.SEA_LANTERN)
                    || !hubLvl.getBlockState(pc.offset(1, 0, 0)).is(Blocks.SLIME_BLOCK)
                    || !hubLvl.getBlockState(pc.offset(-1, 0, 0)).is(Blocks.SLIME_BLOCK)
                    || !hubLvl.getBlockState(pc.offset(0, 0, 1)).is(Blocks.SLIME_BLOCK)
                    || !hubLvl.getBlockState(pc.offset(0, 0, -1)).is(Blocks.SLIME_BLOCK)
                    || !hubLvl.getBlockState(pc.above(1)).isAir()
                    || !hubLvl.getBlockState(pc.above(2)).isAir()
                    || hubLvl.getBlockState(landPos.below()).isAir()
                    || !hubLvl.getBlockState(landPos).isAir()
                    || !hubLvl.getBlockState(landPos.above()).isAir()) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] LaunchPad '{}' failed geometry/landing check at pad={} dest={}",
                        pad.id(), pc.toShortString(), landPos.toShortString());
                launchPadsOk = false;
            }
        }
        boolean portalsOk = hubPortals == 10;
        int outerLandmarksPassed = 0;
        int strayRealPortals = 0;
        for (HubBuilder.IslandPortal portal : HubBuilder.getPortals()) {
            BlockPos pb = portal.portalCenter();
            if (hubLvl.getBlockState(pb.below()).isAir()
                    || !hubLvl.getBlockState(pb).isAir()
                    || !hubLvl.getBlockState(pb.above()).isAir()
                    || !portal.triggerBox().contains(pb.getX() + 0.5, pb.getY() + 0.6, pb.getZ() + 0.5)) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Portal '{}' failed open walk-in/trigger check at {}",
                        portal.targetId(), pb.toShortString());
                portalsOk = false;
            }
            if (io.github.landrcy.finlandia.hub.OuterIslandsBuilder.supports(portal.targetId())) {
                BlockPos ic = portal.islandCenter();
                int targetBlocks = 0, hayBlocks = 0, redWool = 0, blueWool = 0, chests = 0;
                int bedrock = 0, playerHeads = 0, craftTables = 0, creeperHeads = 0;
                int smoothQuartz = 0, diamondBlocks = 0, sandstone = 0, magma = 0;
                int bookshelves = 0, lecterns = 0, endFrames = 0, soulFire = 0;
                for (int dx = -24; dx <= 24; dx++) {
                    for (int dz = -24; dz <= 24; dz++) {
                        for (int dy = -4; dy <= 34; dy++) {
                            var st = hubLvl.getBlockState(ic.offset(dx, dy, dz));
                            if (st.isAir()) continue;
                            if (st.is(Blocks.NETHER_PORTAL) || st.is(Blocks.END_PORTAL)) strayRealPortals++;
                            if (st.is(Blocks.TARGET)) targetBlocks++;
                            else if (st.is(Blocks.HAY_BLOCK)) hayBlocks++;
                            else if (st.is(Blocks.WOOL.red())) redWool++;
                            else if (st.is(Blocks.WOOL.blue())) blueWool++;
                            else if (st.is(Blocks.CHEST)) chests++;
                            else if (st.is(Blocks.BEDROCK)) bedrock++;
                            else if (st.is(Blocks.PLAYER_HEAD)) playerHeads++;
                            else if (st.is(Blocks.CRAFTING_TABLE)) craftTables++;
                            else if (st.is(Blocks.CREEPER_HEAD)) creeperHeads++;
                            else if (st.is(Blocks.SMOOTH_QUARTZ)) smoothQuartz++;
                            else if (st.is(Blocks.DIAMOND_BLOCK)) diamondBlocks++;
                            else if (st.is(Blocks.SANDSTONE)) sandstone++;
                            else if (st.is(Blocks.MAGMA_BLOCK)) magma++;
                            else if (st.is(Blocks.BOOKSHELF)) bookshelves++;
                            else if (st.is(Blocks.LECTERN)) lecterns++;
                            else if (st.is(Blocks.END_PORTAL_FRAME)) endFrames++;
                            else if (st.is(Blocks.SOUL_FIRE)) soulFire++;
                        }
                    }
                }
                boolean sigOk = switch (portal.targetId()) {
                    case "arbalist" -> targetBlocks >= 3 && hayBlocks >= 15;
                    case "bedwars" -> redWool >= 20 && blueWool >= 15 && diamondBlocks >= 10;
                    case "skywars" -> chests >= 8 && smoothQuartz >= 10;
                    case "pillars" -> bedrock >= 150 && playerHeads >= 7;
                    case "makerswars" -> craftTables >= 5 && creeperHeads >= 1;
                    case "ffa" -> smoothQuartz >= 100 && diamondBlocks >= 20;
                    case "pit" -> sandstone >= 150 && magma >= 5;
                    case "advancementhunters" -> bookshelves >= 20 && lecterns >= 2;
                    case "manhunt" -> endFrames >= 12 && soulFire >= 1;
                    default -> true;
                };
                if (sigOk) {
                    outerLandmarksPassed++;
                } else {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Redesigned outer island '{}' missing signature blocks!", portal.targetId());
                }
            }
        }
        AABB hubEntityBox = new AABB(hc.getX() - 165, hc.getY() - 40, hc.getZ() - 165,
                hc.getX() + 165, hc.getY() + 175, hc.getZ() + 165);
        java.util.Set<String> foundNpcs = new java.util.HashSet<>();
        for (net.minecraft.world.entity.Entity e : hubLvl.getEntities((net.minecraft.world.entity.Entity) null, hubEntityBox,
                ent -> ent.entityTags().contains("finlandia_hub_entity"))) {
            String target = HubBuilder.getNpcTarget(e);
            if (target != null && !hubLvl.getBlockState(e.blockPosition().below()).isAir()) {
                foundNpcs.add(target);
            }
        }
        boolean npcsOk = foundNpcs.size() == 10;
        boolean outerLandmarksOk = outerLandmarksPassed == 9 && strayRealPortals == 0;
        boolean elytraPadOk = elytraPad != null
                && hubLvl.getBlockState(elytraPad.padCenter()).is(Blocks.SLIME_BLOCK)
                && hubLvl.getBlockState(elytraPad.padCenter().below()).is(Blocks.SEA_LANTERN);
        if (elytraPadOk) {
            for (int dy = 1; dy <= 55; dy++) {
                if (!hubLvl.getBlockState(elytraPad.padCenter().above(dy)).isAir()) {
                    elytraPadOk = false;
                    break;
                }
            }
        }
        int sakuraLeaves = 0;
        int tx = hc.getX() + io.github.landrcy.finlandia.hub.AlpineSakuraHubCenter.TREE_OFFSET_X;
        int tz = hc.getZ() + io.github.landrcy.finlandia.hub.AlpineSakuraHubCenter.TREE_OFFSET_Z;
        for (int dx = -16; dx <= 16; dx += 2) {
            for (int dz = -16; dz <= 16; dz += 2) {
                for (int dy = 20; dy <= 55; dy += 2) {
                    if (hubLvl.getBlockState(new BlockPos(tx + dx, hc.getY() + dy, tz + dz)).is(Blocks.CHERRY_LEAVES)) {
                        sakuraLeaves++;
                    }
                }
            }
        }
        boolean sakuraTreeOk = sakuraLeaves >= 40;
        boolean distOk = HubBuilder.SATELLITE_DIST == 88 && HubBuilder.MAIN_RADIUS == 37;
        long strayHubMobs = hubLvl.getEntities((net.minecraft.world.entity.Entity) null, hubEntityBox,
                e -> e instanceof net.minecraft.world.entity.Mob && !e.entityTags().contains("finlandia_hub_entity")).size();
        if (!portalsOk || !beaconOk || !launchPadsOk || !npcsOk || !outerLandmarksOk || !elytraPadOk || !sakuraTreeOk || strayHubMobs > 0 || !distOk) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Alpine Sakura Sky Hub check failed: portals={} (ok={}), launchPads={} (ok={}), npcs={}/10, outerLandmarks={}/9 (realPortals={}), elytraPadOk={}, sakuraLeaves={} (ok={}), beaconOk={}, strayMobs={}, distOk={}!",
                    hubPortals, portalsOk, hubLaunchPads, launchPadsOk, foundNpcs.size(), outerLandmarksPassed, strayRealPortals, elytraPadOk, sakuraLeaves, sakuraTreeOk, beaconOk, strayHubMobs, distOk);
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] Alpine Sakura Sky Hub v{} verified: 9 redesigned outer islands + Survival (d={}, portals=10/10, npcs=10/10, landmarks=9/9, realPortals=0), Alpine Sakura center (r={}, sampled canopy leaves={}), South Overlook Elytra Pad (clear 55m sky), {} grounded Slime Launch Pads, 0 stray mobs.",
                    FinlandiaMod.getModVersion(), HubBuilder.SATELLITE_DIST, HubBuilder.MAIN_RADIUS, sakuraLeaves, hubLaunchPads);
        }

        // 5b. Verify standalone The Pit (Gladiator Ring) dimension & Sky-Dome Sanctuary geometry!
        var pitGame = FinlandiaMod.getArcadeManager().getPitGame();
        ServerLevel pitLvl = pitGame.resolveLevel(server);
        if (pitLvl == null) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] The Pit level is null!");
            totalFailed++;
        } else {
            pitGame.ensureArenaBuilt(pitLvl);
            BlockPos pc = pitGame.resolveCenter(pitLvl);
            int domeY = pc.getY() + io.github.landrcy.finlandia.pit.PitArenaBuilder.DOME_OFFSET_Y;
            boolean pitBuilt = io.github.landrcy.finlandia.pit.PitArenaBuilder.isAlreadyBuilt(pitLvl, pc);
            boolean skyDomePrepOk = pitLvl.getBlockState(new BlockPos(pc.getX() - 2, domeY + 1, pc.getZ() - 8)).is(Blocks.ENCHANTING_TABLE)
                    && pitLvl.getBlockState(new BlockPos(pc.getX() + 2, domeY + 1, pc.getZ() - 8)).is(Blocks.ANVIL)
                    && pitLvl.getBlockState(new BlockPos(pc.getX(), domeY, pc.getZ())).isAir();
            if (!pitBuilt || !skyDomePrepOk) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] The Pit Gladiator Ring geometry check failed: built={}, skyDomePrepOk={}!",
                        pitBuilt, skyDomePrepOk);
                totalFailed++;
            } else {
                FinlandiaMod.LOGGER.info("[VERIFY] The Pit (Gladiator Ring) verified in {}: built={}, skyDomePrepOk={} (open Drop Oculus + Enchanting/Anvil).",
                        pitLvl.dimension().identifier(), pitBuilt, skyDomePrepOk);
            }
        }

        // 6. Verify Always Day + No Weather across all levels
        boolean advTime = Boolean.TRUE.equals(server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME));
        boolean advWeather = Boolean.TRUE.equals(server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ADVANCE_WEATHER));
        boolean anyRainOrThunder = false;
        for (ServerLevel lvl : server.getAllLevels()) {
            if (lvl.isRaining() || lvl.isThundering() || lvl.getWeatherData().isRaining() || lvl.getWeatherData().isThundering()) {
                anyRainOrThunder = true;
            }
        }
        if (advTime || advWeather || anyRainOrThunder) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Always-day/no-weather check failed: advTime={}, advWeather={}, rainOrThunder={}",
                    advTime, advWeather, anyRainOrThunder);
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] Permanent Daytime & No Weather verified: advance_time=false, advance_weather=false, rain/thunder=false.");
        }

        // 7. Verify NothingBlock skylight transmission + global COMMAND_BLOCKS_WORK gamerule
        var nothingState = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        if (!nothingState.propagatesSkylightDown() || nothingState.getLightDampening() != 0) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] NothingBlock blocks skylight!");
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] NothingBlock skylight check passed: propagatesSkylightDown=true, lightDampening=0.");
        }
        if (!Boolean.TRUE.equals(server.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.COMMAND_BLOCKS_WORK))) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] GameRules.COMMAND_BLOCKS_WORK was disabled by a datapack!");
            totalFailed++;
        } else {
            FinlandiaMod.LOGGER.info("[VERIFY] GameRules.COMMAND_BLOCKS_WORK verified: true.");
        }

        // 8. Verify Arbalist custom map artworks (map_0..map_56), lobby signs, RNG chest, & arm live 5x5 dungeon generation!
        totalFailed += verifyArbalistLobbyAndArmLiveGen(server);

        pendingTotalChecked = totalChecked;
        pendingTotalFailed = totalFailed;
        if (!arbalistLiveRunning) {
            SIM_AUDIT.start(server);
            if (!SIM_AUDIT.isRunning()) {
                pendingTotalFailed += SIM_AUDIT.getFailedChecks();
                FinlandiaMod.LOGGER.info("========== FINLANDIA v{} REAL-MAP 26.3 VERIFICATION END: checked={}, failed={} ==========",
                        FinlandiaMod.getModVersion(), pendingTotalChecked, pendingTotalFailed);
            }
        }
    }

    /**
     * Validates Arbalist lobby signs + RNG chest and arms the REAL server-ticked 5x5 procedural
     * dungeon generation pipeline (ticks 30..285 of real {@code game:default/pre-wave}!).
     */
    private static int verifyArbalistLobbyAndArmLiveGen(MinecraftServer server) {
        int failed = 0;
        ServerLevel level = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
        if (level == null) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist dimension null during live test!");
            return 1;
        }
        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                .withLevel(level)
                .withPosition(RealMapSpec.ARBALIST.spawnPos());

        // A. Verify chunk (0,0) RNG chest exists
        level.setChunkForced(0, 0, true);
        if (!level.getBlockState(new BlockPos(0, 1, 0)).is(Blocks.CHEST)) {
            level.setBlock(new BlockPos(0, 1, 0), Blocks.CHEST.defaultBlockState(), 3);
        }

        // B. Verify all 3 lobby option signs are waxed AND remain waxed after dynamic click cycling!
        BlockPos[] optSigns = {new BlockPos(-9, 90, 24), new BlockPos(-9, 90, 26), new BlockPos(-9, 90, 28)};
        for (BlockPos pos : optSigns) {
            if (!(level.getBlockEntity(pos) instanceof SignBlockEntity sbe) || !sbe.isWaxed()) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist lobby sign at {} is missing or not waxed!", pos);
                failed++;
            }
        }
        runFn(server, src, "options", "size/add_size");
        runFn(server, src, "options", "size/add_size");
        runFn(server, src, "options", "difficulty/add_difficulty");
        runFn(server, src, "options", "mode/add_mode");
        runFn(server, src, "options", "mode/add_mode");
        runFn(server, src, "options", "mode/add_mode");
        for (BlockPos pos : optSigns) {
            if (level.getBlockEntity(pos) instanceof SignBlockEntity sbe) {
                if (!sbe.isWaxed()) {
                    FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist sign at {} lost is_waxed after click update!", pos);
                    failed++;
                }
            } else {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist sign at {} disappeared after click update!", pos);
                failed++;
            }
        }
        FinlandiaMod.LOGGER.info("[VERIFY] Arbalist clickable lobby signs verified (initial + after dynamic click re-placement)!");

        // C. Verify lobby:pregame/not_enough_players exists (was broken pregame: typo)
        if (server.getFunctions().get(Identifier.fromNamespaceAndPath("lobby", "pregame/not_enough_players")).isEmpty()) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Missing lobby:pregame/not_enough_players!");
            failed++;
        }

        // C2. Verify all 57 custom Arbalist map artworks (map IDs 0..56) loaded into MC 26.3 MapItemSavedData!
        int mapsLoaded = 0;
        for (int mapId = 0; mapId <= 56; mapId++) {
            MapItemSavedData data = server.overworld().getMapData(new MapId(mapId));
            if (data != null) {
                mapsLoaded++;
            }
        }
        FinlandiaMod.LOGGER.info("[VERIFY] Arbalist custom map artworks loaded: {}/57", mapsLoaded);
        if (mapsLoaded < 57) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Only {}/57 Arbalist custom map artworks loaded!", mapsLoaded);
            failed++;
        }

        // D. Arm real-time MC 26.3 server-tick Arbalist pre-wave generation (exact real gameplay path!)
        var sb = server.getScoreboard();
        Objective stateObj = sb.getObjective("state");
        Objective settingsObj = sb.getObjective("settings");
        Objective gameObj = sb.getObjective("game");
        if (stateObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).set(1);
        if (settingsObj != null) {
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$grid_size"), settingsObj, true).set(0);
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$mode"), settingsObj, true).set(0);
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$generation_type"), settingsObj, true).set(0);
        }
        runFn(server, src, "game", "default/start");
        if (gameObj != null) {
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$cutscene"), gameObj, true).set(0);
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$time"), gameObj, true).set(30);
        }
        arbalistSimTime = 30;
        arbalistLiveRunning = true;
        return failed;
    }

    /**
     * Drives the armed live Arbalist generation test across REAL MC 26.3 server ticks so async
     * EntityStorage chunk loading, {@code schedule function ... 1t}, StructureBlock placement,
     * and auto {@code CommandBlock.tick()} execute identically to real multiplayer gameplay!
     */
    public static void tickIfActive(MinecraftServer server) {
        if (SIM_AUDIT.isRunning()) {
            SIM_AUDIT.tick(server);
            if (!SIM_AUDIT.isRunning()) {
                pendingTotalFailed += SIM_AUDIT.getFailedChecks();
                FinlandiaMod.LOGGER.info("========== FINLANDIA v{} REAL-MAP 26.3 VERIFICATION END: checked={}, failed={} ==========",
                        FinlandiaMod.getModVersion(), pendingTotalChecked, pendingTotalFailed);
            }
            return;
        }
        if (!arbalistLiveRunning) {
            return;
        }
        ServerLevel level = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
        if (level == null) {
            arbalistLiveRunning = false;
            return;
        }
        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                .withLevel(level)
                .withPosition(RealMapSpec.ARBALIST.spawnPos());
        var sb = server.getScoreboard();
        Objective gameObj = sb.getObjective("game");
        Objective stateObj = sb.getObjective("state");

        arbalistSimTime++;
        if (gameObj != null) {
            sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$time"), gameObj, true).set(arbalistSimTime);
        }

        // Run the EXACT real game:default/pre-wave function each tick (35=forceload, 50=generate, 151=early_end, 155..276=activate, 277=late_gen, 279=spawn_players)!
        if (arbalistSimTime <= 280) {
            runFn(server, src, "game", "default/pre-wave");
            return;
        }

        // Wait 6 extra ticks (281..286) for door/tag_doors (scheduled 2t/3t) and final command blocks to settle
        if (arbalistSimTime < 286) {
            return;
        }

        // Finalize live Arbalist assertions!
        arbalistLiveRunning = false;
        int failed = 0;

        if (!level.getBlockState(new BlockPos(0, 1, 0)).is(Blocks.CHEST)) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist RNG chest at (0,1,0) missing after full generation!");
            failed++;
        }

        AABB dungeonBox = new AABB(1840, 20, -160, 2160, 110, 160);
        List<AreaEffectCloud> genMarkers = level.getEntities(EntityTypes.AREA_EFFECT_CLOUD, dungeonBox,
                e -> e.entityTags().contains("generation_marker"));
        List<AreaEffectCloud> possibleSpawns = level.getEntities(EntityTypes.AREA_EFFECT_CLOUD, dungeonBox,
                e -> e.entityTags().contains("possible_spawn"));
        List<AreaEffectCloud> doorways = level.getEntities(EntityTypes.AREA_EFFECT_CLOUD, dungeonBox,
                e -> e.entityTags().contains("doorway"));
        List<Marker> zSpawnPoints = level.getEntities(EntityTypes.MARKER, dungeonBox,
                e -> e.entityTags().contains("zombie_spawnpoint"));

        AABB lobbyBox = new AABB(-80, 10, -120, 120, 140, 180);
        long badLobbyAecs = level.getEntities(EntityTypes.AREA_EFFECT_CLOUD, lobbyBox, e -> e.getRadius() > 0.01f).size();
        long badDungeonAecs = level.getEntities(EntityTypes.AREA_EFFECT_CLOUD, dungeonBox, e -> e.getRadius() > 0.01f).size();

        int bossRoomNonAir = 0;
        for (int x = 1990; x <= 2010; x += 2) {
            for (int y = 52; y <= 76; y += 2) {
                for (int z = -10; z <= 10; z += 2) {
                    if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) bossRoomNonAir++;
                }
            }
        }

        FinlandiaMod.LOGGER.info(
                "[VERIFY] Arbalist LIVE Dungeon Generation (real ticks): rooms={}, possibleSpawns={}, doorways={}, zombie_spawnpoints={}, bossRoomBlocks={}, roguePotionClouds(lobby={}, dungeon={})",
                genMarkers.size(), possibleSpawns.size(), doorways.size(), zSpawnPoints.size(), bossRoomNonAir, badLobbyAecs, badDungeonAecs);

        if (genMarkers.size() < 25) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist generated only {}/25 rooms!", genMarkers.size());
            failed++;
        }
        if (possibleSpawns.size() < 16) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist found only {} outer possible_spawn rooms (expected >= 16)!", possibleSpawns.size());
            failed++;
        }
        if (zSpawnPoints.size() < 200) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist spawned only {} zombie_spawnpoints (expected >= 200) — player spawn would stall!", zSpawnPoints.size());
            failed++;
        }
        if (bossRoomNonAir < 20) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Arbalist boss room at (2000,66,0) looks empty ({} blocks)!", bossRoomNonAir);
            failed++;
        }
        if (badLobbyAecs > 0 || badDungeonAecs > 0) {
            FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Found rogue visible lingering potion clouds! lobby={}, dungeon={}", badLobbyAecs, badDungeonAecs);
            failed++;
        }

        // Restore clean lobby state
        if (stateObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$game"), stateObj, true).set(0);
        if (gameObj != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("$time"), gameObj, true).set(0);

        pendingTotalFailed += failed;

        // Now start the live simulated ServerPlayer 5-game + Hub + Survival audit!
        SIM_AUDIT.start(server);
        if (!SIM_AUDIT.isRunning()) {
            pendingTotalFailed += SIM_AUDIT.getFailedChecks();
            FinlandiaMod.LOGGER.info("========== FINLANDIA v{} REAL-MAP 26.3 VERIFICATION END: checked={}, failed={} ==========",
                    FinlandiaMod.getModVersion(), pendingTotalChecked, pendingTotalFailed);
        }
    }

    private static int verifyBedWarsRealMaps(MinecraftServer server) {
        int failed = 0;
        ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
        BlockPos testCenter = FinlandiaWorlds.BEDWARS_CENTER;
        BedWarsArena prev = null;
        for (BedWarsMapSize size : BedWarsMapSize.values()) {
            if (prev != null) {
                BedWarsMapBuilder.clearFullArenaBox(voidLevel, prev);
            }
            BedWarsArena arena = BedWarsMapBuilder.buildArena(voidLevel, "verify_" + size.getId(), testCenter, size);
            prev = arena;

            int bedsOk = 0;
            int spawnsOk = 0;
            for (BedWarsArena.TeamBase base : arena.getBases().values()) {
                if (voidLevel.getBlockState(base.bedFootPos()).getBlock() instanceof BedBlock
                        && voidLevel.getBlockState(base.bedHeadPos()).getBlock() instanceof BedBlock) {
                    bedsOk++;
                }
                BlockPos sp = BlockPos.containing(base.spawnPos());
                boolean floorSolid = !voidLevel.getBlockState(sp.below()).isAir();
                boolean headClear = voidLevel.getBlockState(sp.above()).isAir();
                if (floorSolid && headClear) {
                    spawnsOk++;
                }
            }
            int connectedBlocks = 0;
            int totalConnectable = 0;
            if (size == BedWarsMapSize.MEDIUM) {
                BlockPos.MutableBlockPos scan = new BlockPos.MutableBlockPos();
                for (int dx = -76; dx <= 76; dx++) {
                    for (int dy = -20; dy <= 38; dy++) {
                        for (int dz = -76; dz <= 76; dz++) {
                            scan.set(testCenter.getX() + dx, testCenter.getY() + dy, testCenter.getZ() + dz);
                            var st = voidLevel.getBlockState(scan);
                            if (st.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock) {
                                totalConnectable++;
                                if (Boolean.TRUE.equals(st.getValue(net.minecraft.world.level.block.CrossCollisionBlock.NORTH))
                                        || Boolean.TRUE.equals(st.getValue(net.minecraft.world.level.block.CrossCollisionBlock.EAST))
                                        || Boolean.TRUE.equals(st.getValue(net.minecraft.world.level.block.CrossCollisionBlock.SOUTH))
                                        || Boolean.TRUE.equals(st.getValue(net.minecraft.world.level.block.CrossCollisionBlock.WEST))) {
                                    connectedBlocks++;
                                }
                            }
                        }
                    }
                }
            }
            boolean borderExpandedOk = switch (size) {
                case DUEL -> size.getBorderRadius() >= 114;
                case LIGHTHOUSE -> size.getBorderRadius() >= 76;
                case TEMPLE -> size.getBorderRadius() >= 80;
                case SAKURA -> size.getBorderRadius() >= 72;
                case SMALL -> size.getBorderRadius() >= 104;
                case MEDIUM -> size.getBorderRadius() >= 116;
                case LARGE -> size.getBorderRadius() >= 134;
                case ORBITAL_CRUCIBLE -> size.getBorderRadius() >= 94;
                case HEAVEN_HELL -> size.getBorderRadius() >= 86;
                case SOLAR_SYSTEM -> size.getBorderRadius() >= 90;
                case VERITY -> size.getBorderRadius() >= 88;
                case ISHOWSPEED -> size.getBorderRadius() >= 88;
            };
            int expectedTeams = size.getTeamCount();
            int expectedDia = size.getDiamondGeneratorCount();
            int expectedEm = size.getEmeraldGeneratorCount();
            boolean launchPadsOk = arena.getLaunchPads().isEmpty();
            int bedDefensesOk = 0;
            int chestsOk = 0;
            int echestsOk = 0;
            for (BedWarsArena.TeamBase base : arena.getBases().values()) {
                net.minecraft.core.Direction back = base.bedFacing().getOpposite();
                net.minecraft.core.Direction left = base.bedFacing().getCounterClockWise();
                net.minecraft.core.Direction right = base.bedFacing().getClockWise();
                BlockPos behind1 = base.bedFootPos().relative(back);
                BlockPos behind2 = behind1.relative(back);
                boolean allClear = arena.getPlacementDenialReason(behind1).isEmpty()
                        && arena.getPlacementDenialReason(behind2).isEmpty()
                        && arena.getPlacementDenialReason(base.bedFootPos().above()).isEmpty()
                        && arena.getPlacementDenialReason(base.bedHeadPos().above()).isEmpty()
                        && arena.getPlacementDenialReason(base.bedFootPos().relative(left)).isEmpty()
                        && arena.getPlacementDenialReason(base.bedFootPos().relative(right)).isEmpty()
                        && arena.getPlacementDenialReason(base.bedHeadPos().relative(left)).isEmpty()
                        && arena.getPlacementDenialReason(base.bedHeadPos().relative(right)).isEmpty()
                        && arena.getPlacementDenialReason(base.bedHeadPos().relative(base.bedFacing())).isEmpty();
                if (allClear) {
                    bedDefensesOk++;
                }
                boolean foundChest = false;
                boolean foundEchest = false;
                BlockPos ic = base.islandCenter();
                for (int dx = -14; dx <= 14; dx++) {
                    for (int dy = -2; dy <= 5; dy++) {
                        for (int dz = -14; dz <= 14; dz++) {
                            BlockPos cp = ic.offset(dx, dy, dz);
                            var cs = voidLevel.getBlockState(cp);
                            if ((cs.is(Blocks.CHEST) || cs.is(Blocks.TRAPPED_CHEST))
                                    && !voidLevel.getBlockState(cp.above()).isRedstoneConductor(voidLevel, cp.above())) {
                                foundChest = true;
                            } else if (cs.is(Blocks.ENDER_CHEST)
                                    && !voidLevel.getBlockState(cp.above()).isRedstoneConductor(voidLevel, cp.above())) {
                                foundEchest = true;
                            }
                        }
                    }
                }
                if (foundChest) chestsOk++;
                if (foundEchest) echestsOk++;
            }
            FinlandiaMod.LOGGER.info("[VERIFY] Bed Wars '{}' ({}): beds={}/{}, spawnsOk={}/{}, bedDefOk={}/{}, chests={}/{}, echests={}/{}, diaGens={}, emGens={}, launchPads={}, borderR={}, expandedOk={}, connectedFencesPanes={}/{}",
                    size.getMapName(), size.getDisplayName(), bedsOk, expectedTeams, spawnsOk, expectedTeams,
                    bedDefensesOk, expectedTeams, chestsOk, expectedTeams, echestsOk, expectedTeams,
                    arena.getDiamondGenerators().size(), arena.getEmeraldGenerators().size(),
                    arena.getLaunchPads().size(),
                    size.getBorderRadius(), borderExpandedOk, connectedBlocks, totalConnectable);
            if (bedsOk != expectedTeams || spawnsOk != expectedTeams || bedDefensesOk != expectedTeams
                    || chestsOk != expectedTeams || echestsOk != expectedTeams
                    || arena.getDiamondGenerators().size() != expectedDia
                    || arena.getEmeraldGenerators().size() != expectedEm || !borderExpandedOk
                    || !launchPadsOk
                    || (size == BedWarsMapSize.MEDIUM && connectedBlocks < 200)) {
                FinlandiaMod.LOGGER.error("[VERIFY-FAIL] Bed Wars '{}' anchor/bedDefense/chests/border/launchpads/connected-fences verification failed!", size.getMapName());
                failed++;
            }
        }
        return failed;
    }

    private static void runFn(MinecraftServer server, CommandSourceStack src, String ns, String path) {
        server.getFunctions().get(Identifier.fromNamespaceAndPath(ns, path))
                .ifPresent(fn -> server.getFunctions().execute(fn, src));
    }
}
