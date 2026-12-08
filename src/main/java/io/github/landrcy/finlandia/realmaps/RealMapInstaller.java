package io.github.landrcy.finlandia.realmaps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.landrcy.finlandia.FinlandiaMod;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.TeamColor;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Auto-extracts the pre-upgraded MC 26.3 authentic minigame worlds from the mod JAR into
 * their dedicated custom dimensions on first boot, copies Arbalist's custom map artworks and
 * command storages, and seeds all map scoreboards &amp; teams cleanly into the server.
 */
public final class RealMapInstaller {

    private static final String MARKER_FILE = ".finlandia_realmap_v503_installed";
    private static final String BUNDLE_ROOT = "finlandia-maps";
    private static volatile LevelStorageSource.LevelStorageAccess lastStorageSource;

    private RealMapInstaller() {}

    public static LevelStorageSource.LevelStorageAccess getLastStorageSource() {
        return lastStorageSource;
    }

    /**
     * Called from {@link io.github.landrcy.finlandia.mixin.MinecraftServerCreateLevelsMixin}
     * immediately before {@code MinecraftServer#createLevels()} opens any dimension region files.
     */
    public static void installWorldFilesBeforeLoad(LevelStorageSource.LevelStorageAccess storageSource) {
        lastStorageSource = storageSource;
        Optional<ModContainer> containerOpt = FabricLoader.getInstance().getModContainer(FinlandiaMod.MOD_ID);
        if (containerOpt.isEmpty()) {
            FinlandiaMod.LOGGER.error("Cannot locate Finlandia mod container; skipping real map extraction.");
            return;
        }
        ModContainer mod = containerOpt.get();
        Path worldRoot = storageSource.getLevelDirectory().path();

        for (RealMapSpec spec : RealMapSpec.ALL) {
            Path dimPath = storageSource.getDimensionPath(spec.dimension());
            Path marker = dimPath.resolve(MARKER_FILE);
            if (Files.exists(marker)) {
                continue;
            }
            Optional<Path> bundleOpt = mod.findPath(BUNDLE_ROOT + "/" + spec.resourceKey());
            if (bundleOpt.isEmpty()) {
                FinlandiaMod.LOGGER.warn("Bundled map resources missing for {} ({}).", spec.displayName(), spec.resourceKey());
                continue;
            }
            Path bundleDir = bundleOpt.get();
            try {
                int copied = 0;
                copied += copyDirectoryIfExists(bundleDir.resolve("region"), dimPath.resolve("region"));
                copied += copyDirectoryIfExists(bundleDir.resolve("entities"), dimPath.resolve("entities"));

                if (spec.hasMapsData()) {
                    Path mapsSrc = bundleDir.resolve("maps");
                    Path mapsDst = worldRoot.resolve("data").resolve("minecraft").resolve("maps");
                    copied += copyDirectoryIfExists(mapsSrc, mapsDst);
                }

                if (spec.hasCommandStorage()) {
                    Path csSrc = bundleDir.resolve("command_storage");
                    if (Files.isDirectory(csSrc)) {
                        try (Stream<Path> files = Files.list(csSrc)) {
                            for (Path f : files.toList()) {
                                String fname = f.getFileName().toString();
                                if (!fname.endsWith(".dat")) {
                                    continue;
                                }
                                String ns = fname.substring(0, fname.length() - 4);
                                Path csDst = worldRoot.resolve("data").resolve(ns).resolve("command_storage.dat");
                                if (!Files.exists(csDst)) {
                                    Files.createDirectories(csDst.getParent());
                                    Files.copy(f, csDst);
                                    copied++;
                                }
                            }
                        }
                    }
                }

                Files.createDirectories(dimPath);
                Files.writeString(marker, "v5.0.3\n", StandardCharsets.UTF_8);
                FinlandiaMod.LOGGER.info("Installed authentic MC 26.3 map '{}' into {} ({} files).",
                        spec.displayName(), spec.dimension().identifier(), copied);
            } catch (IOException ex) {
                FinlandiaMod.LOGGER.error("Failed to extract real map '{}': {}", spec.displayName(), ex.getMessage(), ex);
            }
        }
    }

    /**
     * Called on {@code ServerLifecycleEvents.SERVER_STARTED}:
     * ensures command blocks work cleanly, force-loads each custom dimension's critical
     * machinery chunks AND 3x3 spawn chunks so warping never stalls on "Loading terrain...",
     * builds the custom Pillars of Fortune 8-pillar void arena, seeds scoreboards, and initializes real maps.
     */
    public static void seedScoreboardsAndInit(MinecraftServer server) {
        // Ensure command blocks are active and quiet for real maps
        GameRules rules = server.getGameRules();
        rules.set(GameRules.COMMAND_BLOCKS_WORK, true, server);
        rules.set(GameRules.COMMAND_BLOCK_OUTPUT, false, server);
        rules.set(GameRules.SEND_COMMAND_FEEDBACK, false, server);
        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);

        // Force-load 5x5 Hub chunks in finlandia:void_arena so central plaza & outbound Launch Pads are always instant!
        ServerLevel hubLevel = io.github.landrcy.finlandia.core.FinlandiaWorlds.getVoidLevel(server);
        if (hubLevel != null) {
            int hcx = io.github.landrcy.finlandia.core.FinlandiaWorlds.HUB_CENTER.getX() >> 4;
            int hcz = io.github.landrcy.finlandia.core.FinlandiaWorlds.HUB_CENTER.getZ() >> 4;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    hubLevel.setChunkForced(hcx + dx, hcz + dz, true);
                    hubLevel.getChunk(hcx + dx, hcz + dz, ChunkStatus.FULL, true);
                }
            }
        }

        // Pre-build & force-load custom 8-pillar Pillars of Fortune void arena + Sky Lobby!
        ServerLevel pillarsLevel = server.getLevel(io.github.landrcy.finlandia.core.FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
        if (pillarsLevel != null) {
            io.github.landrcy.finlandia.pillars.PillarsArenaBuilder.ensureLobbyAndPillarsBuilt(pillarsLevel);
            FinlandiaMod.LOGGER.info("Pre-built & force-loaded custom 8-pillar Pillars of Fortune arena in {}.",
                    pillarsLevel.dimension().identifier());
        }

        // Pre-build & force-load custom 8-island SkyWars archipelago (24 starter + 8 mid chests) + Sky Lobby!
        ServerLevel skyWarsLevel = server.getLevel(io.github.landrcy.finlandia.core.FinlandiaWorlds.SKYWARS_DIMENSION);
        if (skyWarsLevel != null) {
            io.github.landrcy.finlandia.skywars.SkyWarsArenaBuilder.ensureArenaAndLobbyBuilt(skyWarsLevel);
            FinlandiaMod.LOGGER.info("Pre-built & force-loaded custom 8-island SkyWars archipelago in {}.",
                    skyWarsLevel.dimension().identifier());
        }

        // Pre-build & force-load custom FFA Sky Kit-Builder Lobby (~10ms); initial 16x16 pure-void arena pre-warms smoothly in background!
        ServerLevel ffaLevel = server.getLevel(io.github.landrcy.finlandia.core.FinlandiaWorlds.FFA_DIMENSION);
        if (ffaLevel != null) {
            FinlandiaMod.getArcadeManager().getFfaGame().ensureLobbyReadyOnly(ffaLevel);
            FinlandiaMod.LOGGER.info("Pre-built & force-loaded FFA Sky Kit-Builder Lobby in {} (16x16 open-void arena pre-warming smoothly in background).",
                    ffaLevel.dimension().identifier());
        }

        // Pre-build & force-load standalone The Pit (Gladiator Ring Colosseum + Floating Sky-Dome)!
        ServerLevel pitLevel = FinlandiaMod.getArcadeManager().getPitGame().resolveLevel(server);
        if (pitLevel != null) {
            FinlandiaMod.getArcadeManager().getPitGame().ensureArenaBuilt(pitLevel);
            FinlandiaMod.LOGGER.info("Pre-built & force-loaded The Pit (Gladiator Ring) in {}.",
                    pitLevel.dimension().identifier());
        }

        // Force-load each real map's critical machinery chunks AND 3x3 spawn area (since custom dimensions have no vanilla spawn chunks!)
        for (RealMapSpec spec : RealMapSpec.ALL) {
            ServerLevel dimLevel = server.getLevel(spec.dimension());
            if (dimLevel == null) {
                continue;
            }
            int forcedCount = 0;
            for (int cx = spec.minForcedChunkX(); cx <= spec.maxForcedChunkX(); cx++) {
                for (int cz = spec.minForcedChunkZ(); cz <= spec.maxForcedChunkZ(); cz++) {
                    dimLevel.setChunkForced(cx, cz, true);
                    forcedCount++;
                }
            }
            int spawnCX = BlockPos.containing(spec.spawnPos()).getX() >> 4;
            int spawnCZ = BlockPos.containing(spec.spawnPos()).getZ() >> 4;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int cx = spawnCX + dx;
                    int cz = spawnCZ + dz;
                    dimLevel.setChunkForced(cx, cz, true);
                    dimLevel.getChunk(cx, cz, ChunkStatus.FULL, true);
                }
            }
            if ("islandfall".equals(spec.id())) {
                // Island Fall immediately teleports joining players to its sky-island lobby at (-232, 90, 2610)
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        dimLevel.setChunkForced(-15 + dx, 163 + dz, true);
                        dimLevel.getChunk(-15 + dx, 163 + dz, ChunkStatus.FULL, true);
                    }
                }
            }
            FinlandiaMod.LOGGER.info("Force-loaded {} machinery chunk(s) + 3x3 spawn chunks around ({},{}) in {} for '{}'.",
                    forcedCount, spawnCX, spawnCZ, spec.dimension().identifier(), spec.displayName());
        }

        Optional<ModContainer> containerOpt = FabricLoader.getInstance().getModContainer(FinlandiaMod.MOD_ID);
        if (containerOpt.isPresent()) {
            ModContainer mod = containerOpt.get();
            ServerScoreboard scoreboard = server.getScoreboard();
            for (RealMapSpec spec : RealMapSpec.ALL) {
                Optional<Path> seedOpt = mod.findPath(BUNDLE_ROOT + "/" + spec.resourceKey() + "/scoreboard_seed.json");
                if (seedOpt.isPresent()) {
                    seedScoreboardFromJson(spec, seedOpt.get(), scoreboard);
                }
            }
        }

        // Run init functions (e.g. mw:load, jkpof:load) once inside their own dimension
        for (RealMapSpec spec : RealMapSpec.ALL) {
            if (spec.initFunction() == null) {
                continue;
            }
            ServerLevel dimLevel = server.getLevel(spec.dimension());
            if (dimLevel == null) {
                continue;
            }
            server.getFunctions().get(spec.initFunction()).ifPresentOrElse(
                    fn -> {
                        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                                .withLevel(dimLevel)
                                .withPosition(spec.spawnPos());
                        server.getFunctions().execute(fn, src);
                        FinlandiaMod.LOGGER.info("Initialized '{}' via {} in {}.",
                                spec.displayName(), spec.initFunction(), spec.dimension().identifier());
                    },
                    () -> FinlandiaMod.LOGGER.warn("Init function {} not found for '{}'.",
                            spec.initFunction(), spec.displayName())
            );
        }

        // Re-enforce global command block, non-peaceful difficulty, & quiet gamerules AFTER all map init functions run
        // so no individual map datapack can accidentally disable command blocks or delete Arbalist hostile mobs!
        rules.set(GameRules.COMMAND_BLOCKS_WORK, true, server);
        rules.set(GameRules.COMMAND_BLOCK_OUTPUT, false, server);
        rules.set(GameRules.SEND_COMMAND_FEEDBACK, false, server);
        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
        if (server.getWorldData().getDifficulty() == Difficulty.PEACEFUL) {
            server.setDifficulty(Difficulty.NORMAL, true);
        }
        io.github.landrcy.finlandia.core.FinlandiaWorlds.enforcePermanentDaytime(server);
    }

    private static void seedScoreboardFromJson(RealMapSpec spec, Path jsonPath, ServerScoreboard scoreboard) {
        try {
            String raw = Files.readString(jsonPath, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();

            int objsAdded = 0;
            if (root.has("Objectives") && root.get("Objectives").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("Objectives")) {
                    JsonObject obj = el.getAsJsonObject();
                    String name = obj.get("Name").getAsString();
                    if (scoreboard.getObjective(name) != null) {
                        continue;
                    }
                    String critName = obj.has("CriteriaName") && !obj.get("CriteriaName").isJsonNull()
                            ? obj.get("CriteriaName").getAsString()
                            : "dummy";
                    ObjectiveCriteria criteria = ObjectiveCriteria.byName(critName).orElse(ObjectiveCriteria.DUMMY);
                    Component display = parseComponent(obj.get("DisplayName"), name);
                    scoreboard.addObjective(name, criteria, display, criteria.getDefaultRenderType(), false, null);
                    objsAdded++;
                }
            }

            int teamsAdded = 0;
            if (root.has("Teams") && root.get("Teams").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("Teams")) {
                    JsonObject tobj = el.getAsJsonObject();
                    String name = tobj.get("Name").getAsString();
                    if (scoreboard.getPlayerTeam(name) != null) {
                        continue;
                    }
                    PlayerTeam team = scoreboard.addPlayerTeam(name);
                    if (tobj.has("DisplayName") && !tobj.get("DisplayName").isJsonNull()) {
                        team.setDisplayName(parseComponent(tobj.get("DisplayName"), name));
                    }
                    if (tobj.has("TeamColor") && !tobj.get("TeamColor").isJsonNull()) {
                        TeamColor color = TeamColor.byName(tobj.get("TeamColor").getAsString());
                        if (color != null) {
                            team.setColor(Optional.of(color));
                        }
                    }
                    if (tobj.has("AllowFriendlyFire") && !tobj.get("AllowFriendlyFire").isJsonNull()) {
                        JsonElement ff = tobj.get("AllowFriendlyFire");
                        boolean allowFf = ff.isJsonPrimitive() && ff.getAsJsonPrimitive().isBoolean()
                                ? ff.getAsBoolean()
                                : ff.getAsInt() != 0;
                        team.setAllowFriendlyFire(allowFf);
                    }
                    if (tobj.has("MemberNamePrefix") && !tobj.get("MemberNamePrefix").isJsonNull()) {
                        team.setPlayerPrefix(parseComponent(tobj.get("MemberNamePrefix"), ""));
                    }
                    if (tobj.has("MemberNameSuffix") && !tobj.get("MemberNameSuffix").isJsonNull()) {
                        team.setPlayerSuffix(parseComponent(tobj.get("MemberNameSuffix"), ""));
                    }
                    if (tobj.has("CollisionRule") && !tobj.get("CollisionRule").isJsonNull()) {
                        String cr = tobj.get("CollisionRule").getAsString();
                        for (Team.CollisionRule rule : Team.CollisionRule.values()) {
                            if (rule.name.equals(cr)) {
                                team.setCollisionRule(rule);
                                break;
                            }
                        }
                    }
                    if (tobj.has("NameTagVisibility") && !tobj.get("NameTagVisibility").isJsonNull()) {
                        String vis = tobj.get("NameTagVisibility").getAsString();
                        for (Team.Visibility v : Team.Visibility.values()) {
                            if (v.name.equals(vis)) {
                                team.setNameTagVisibility(v);
                                break;
                            }
                        }
                    }
                    teamsAdded++;
                }
            }

            int scoresAdded = 0;
            if (root.has("PlayerScores") && root.get("PlayerScores").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("PlayerScores");
                for (JsonElement el : arr) {
                    JsonObject sc = el.getAsJsonObject();
                    if (!sc.has("Name") || !sc.has("Objective")) {
                        continue;
                    }
                    String holderName = sc.get("Name").getAsString();
                    String objName = sc.get("Objective").getAsString();
                    int val = sc.has("Score") && !sc.get("Score").isJsonNull() ? sc.get("Score").getAsInt() : 0;
                    Objective objective = scoreboard.getObjective(objName);
                    if (objective == null) {
                        continue;
                    }
                    ScoreHolder holder = ScoreHolder.forNameOnly(holderName);
                    if (scoreboard.getPlayerScoreInfo(holder, objective) == null) {
                        scoreboard.getOrCreatePlayerScore(holder, objective, true).set(val);
                        scoresAdded++;
                    }
                }
            }

            if (objsAdded > 0 || teamsAdded > 0 || scoresAdded > 0) {
                FinlandiaMod.LOGGER.info("Seeded '{}' scoreboard: +{} objectives, +{} teams, +{} initial scores.",
                        spec.displayName(), objsAdded, teamsAdded, scoresAdded);
            }
        } catch (Exception ex) {
            FinlandiaMod.LOGGER.error("Failed to seed scoreboard for '{}': {}", spec.displayName(), ex.getMessage(), ex);
        }
    }

    private static Component parseComponent(JsonElement el, String fallback) {
        if (el == null || el.isJsonNull()) {
            return Component.literal(fallback);
        }
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            String s = el.getAsString();
            if (s.startsWith("{") || s.startsWith("[")) {
                try {
                    JsonElement parsed = JsonParser.parseString(s);
                    return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, parsed)
                            .result()
                            .orElseGet(() -> Component.literal(s));
                } catch (Exception ignored) {
                    return Component.literal(s);
                }
            }
            return Component.literal(s);
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, el)
                .result()
                .orElseGet(() -> Component.literal(fallback));
    }

    private static int copyDirectoryIfExists(Path src, Path dst) throws IOException {
        if (!Files.isDirectory(src)) {
            return 0;
        }
        Files.createDirectories(dst);
        int count = 0;
        try (Stream<Path> files = Files.list(src)) {
            for (Path f : files.toList()) {
                if (Files.isRegularFile(f)) {
                    Files.copy(f, dst.resolve(f.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                    count++;
                }
            }
        }
        return count;
    }

    private static int copyDirectoryIfMissing(Path src, Path dst) throws IOException {
        if (!Files.isDirectory(src)) {
            return 0;
        }
        Files.createDirectories(dst);
        int count = 0;
        try (Stream<Path> files = Files.list(src)) {
            for (Path f : files.toList()) {
                if (Files.isRegularFile(f)) {
                    Path target = dst.resolve(f.getFileName().toString());
                    if (!Files.exists(target)) {
                        Files.copy(f, target);
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
