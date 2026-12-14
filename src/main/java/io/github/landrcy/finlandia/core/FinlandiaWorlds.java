package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Resolves all dedicated isolated Finlandia dimensions for v5.5.0:
 * <ul>
 *   <li>{@code finlandia:void_arena} — Grand Floating-Islands Sky Hub (10 Mega Islands), Bed Wars, &amp; Waiting Lobbies</li>
 *   <li>{@code finlandia:makers_wars} — Makers Wars II (MineMakers v2.4.0)</li>
 *   <li>{@code finlandia:arbalist} — Dungeon of the Arbalist (Command Realm v1.1.4, fully ported to MC 26.3)</li>
 *   <li>{@code finlandia:pillars_of_fortune} — Custom Native Java Pillars of Fortune</li>
 *   <li>{@code finlandia:skywars} — Custom Native Java SkyWars (Cherry Shrine / Frostspire / Magma Forge)</li>
 *   <li>{@code finlandia:ffa} &amp; {@code finlandia:ffa_source} — 16×16 Chunk Open-Void FFA</li>
 *   <li>{@code finlandia:the_pit} — Standalone The Pit (Gladiator Ring Colosseum)</li>
 *   <li>{@code finlandia:adv_overworld}, {@code finlandia:adv_nether}, {@code finlandia:adv_end} — Random-Seed Advancement Hunters</li>
 *   <li>{@code finlandia:manhunt_overworld}, {@code finlandia:manhunt_nether}, {@code finlandia:manhunt_end} — Random-Seed Manhunt</li>
 * </ul>
 */
public final class FinlandiaWorlds {

    public static final ResourceKey<Level> VOID_DIMENSION = dim("void_arena");
    public static final ResourceKey<Level> MAKERS_WARS_DIMENSION = dim("makers_wars");
    public static final ResourceKey<Level> ARBALIST_DIMENSION = dim("arbalist");
    public static final ResourceKey<Level> ISLAND_FALL_DIMENSION = dim("island_fall");
    public static final ResourceKey<Level> PILLARS_OF_FORTUNE_DIMENSION = dim("pillars_of_fortune");
    public static final ResourceKey<Level> SKYWARS_DIMENSION = dim("skywars");
    public static final ResourceKey<Level> TNT_FALL_DIMENSION = dim("tnt_fall");
    public static final ResourceKey<Level> FFA_DIMENSION = dim("ffa");
    public static final ResourceKey<Level> FFA_SOURCE_DIMENSION = dim("ffa_source");
    public static final ResourceKey<Level> THE_PIT_DIMENSION = dim("the_pit");
    public static final ResourceKey<Level> ADV_OVERWORLD_DIMENSION = dim("adv_overworld");
    public static final ResourceKey<Level> ADV_NETHER_DIMENSION = dim("adv_nether");
    public static final ResourceKey<Level> ADV_END_DIMENSION = dim("adv_end");
    public static final ResourceKey<Level> MANHUNT_OVERWORLD_DIMENSION = dim("manhunt_overworld");
    public static final ResourceKey<Level> MANHUNT_NETHER_DIMENSION = dim("manhunt_nether");
    public static final ResourceKey<Level> MANHUNT_END_DIMENSION = dim("manhunt_end");
    public static final ResourceKey<Level> SPLEEF_DIMENSION = dim("spleef");
    public static final ResourceKey<Level> ELYTRA_RACE_DIMENSION = dim("elytra_race");
    public static final ResourceKey<Level> ROUNDS_DIMENSION = dim("rounds");
    public static final ResourceKey<Level> KIT_EVOLUTION_DIMENSION = dim("kit_evolution");
    public static final ResourceKey<Level> GUN_GAME_DIMENSION = dim("gun_game");
    public static final ResourceKey<Level> SWING_DIMENSION = dim("swing");
    public static final ResourceKey<Level> TESTING_GROUNDS_DIMENSION = dim("testing_grounds");
    public static final ResourceKey<Level> CLASS_TREES_DIMENSION = dim("class_trees");
    public static final ResourceKey<Level> LETTERWIPE_OVERWORLD_DIMENSION = dim("letterwipe_overworld");
    public static final ResourceKey<Level> LETTERWIPE_NETHER_DIMENSION = dim("letterwipe_nether");
    public static final ResourceKey<Level> LETTERWIPE_END_DIMENSION = dim("letterwipe_end");

    public static final BlockPos HUB_CENTER = new BlockPos(0, 100, 0);
    public static final BlockPos BEDWARS_CENTER = new BlockPos(1000, 100, 0);
    public static final BlockPos ADV_LOBBY_CENTER = new BlockPos(-1000, 145, 0);
    public static final BlockPos MANHUNT_LOBBY_CENTER = new BlockPos(0, 145, 1000);
    public static final BlockPos LETTERWIPE_LOBBY_CENTER = new BlockPos(0, 145, -1000);
    public static final long PERMANENT_DAY_TICKS = 6000L; // Bright sunny noon

    private FinlandiaWorlds() {}

    private static ResourceKey<Level> dim(String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("finlandia", path));
    }

    public static ServerLevel getVoidLevel(MinecraftServer server) {
        return getDimensionLevel(server, VOID_DIMENSION);
    }

    public static ServerLevel getDimensionLevel(MinecraftServer server, ResourceKey<Level> key) {
        ServerLevel level = server.getLevel(key);
        if (level != null) {
            return level;
        }
        FinlandiaMod.LOGGER.warn("Dimension {} not found in this save; falling back to overworld.", key.identifier());
        return server.overworld();
    }

    public static boolean isVoidDimensionActive(MinecraftServer server) {
        return server.getLevel(VOID_DIMENSION) != null;
    }

    /**
     * Returns the paired Nether/Overworld destination for our isolated survival-minigame dimensions,
     * or {@code null} for vanilla/other dimensions so vanilla portal logic remains 100% untouched.
     */
    public static ResourceKey<Level> getNetherPortalTarget(ResourceKey<Level> current) {
        if (ADV_OVERWORLD_DIMENSION.equals(current)) return ADV_NETHER_DIMENSION;
        if (ADV_NETHER_DIMENSION.equals(current)) return ADV_OVERWORLD_DIMENSION;
        if (MANHUNT_OVERWORLD_DIMENSION.equals(current)) return MANHUNT_NETHER_DIMENSION;
        if (MANHUNT_NETHER_DIMENSION.equals(current)) return MANHUNT_OVERWORLD_DIMENSION;
        if (LETTERWIPE_OVERWORLD_DIMENSION.equals(current)) return LETTERWIPE_NETHER_DIMENSION;
        if (LETTERWIPE_NETHER_DIMENSION.equals(current)) return LETTERWIPE_OVERWORLD_DIMENSION;
        return null;
    }

    /**
     * Returns the paired End/Overworld destination for our isolated survival-minigame dimensions,
     * or {@code null} for vanilla/other dimensions.
     */
    public static ResourceKey<Level> getEndPortalTarget(ResourceKey<Level> current) {
        if (ADV_OVERWORLD_DIMENSION.equals(current)) return ADV_END_DIMENSION;
        if (ADV_END_DIMENSION.equals(current)) return ADV_OVERWORLD_DIMENSION;
        if (MANHUNT_OVERWORLD_DIMENSION.equals(current)) return MANHUNT_END_DIMENSION;
        if (MANHUNT_END_DIMENSION.equals(current)) return MANHUNT_OVERWORLD_DIMENSION;
        if (LETTERWIPE_OVERWORLD_DIMENSION.equals(current)) return LETTERWIPE_END_DIMENSION;
        if (LETTERWIPE_END_DIMENSION.equals(current)) return LETTERWIPE_OVERWORLD_DIMENSION;
        return null;
    }

    public static boolean isCustomOverworld(ResourceKey<Level> key) {
        return ADV_OVERWORLD_DIMENSION.equals(key)
                || MANHUNT_OVERWORLD_DIMENSION.equals(key)
                || LETTERWIPE_OVERWORLD_DIMENSION.equals(key);
    }

    public static boolean isCustomNether(ResourceKey<Level> key) {
        return ADV_NETHER_DIMENSION.equals(key)
                || MANHUNT_NETHER_DIMENSION.equals(key)
                || LETTERWIPE_NETHER_DIMENSION.equals(key);
    }

    public static boolean isCustomEnd(ResourceKey<Level> key) {
        return ADV_END_DIMENSION.equals(key)
                || MANHUNT_END_DIMENSION.equals(key)
                || LETTERWIPE_END_DIMENSION.equals(key);
    }

    public static boolean isAdvancementHuntersDimension(ResourceKey<Level> key) {
        return ADV_OVERWORLD_DIMENSION.equals(key) || ADV_NETHER_DIMENSION.equals(key) || ADV_END_DIMENSION.equals(key);
    }

    public static boolean isManhuntDimension(ResourceKey<Level> key) {
        return MANHUNT_OVERWORLD_DIMENSION.equals(key) || MANHUNT_NETHER_DIMENSION.equals(key) || MANHUNT_END_DIMENSION.equals(key);
    }

    public static boolean isLetterWipeDimension(ResourceKey<Level> key) {
        return LETTERWIPE_OVERWORLD_DIMENSION.equals(key)
                || LETTERWIPE_NETHER_DIMENSION.equals(key)
                || LETTERWIPE_END_DIMENSION.equals(key);
    }

    /**
     * Aliases our isolated Advancement Hunters &amp; Manhunt dimension keys to their vanilla
     * counterpart ONLY for advancement triggers &amp; location predicates so all 126 vanilla MC 26.3
     * advancements (including "We Need to Go Deeper", "The End?", "Feels Like Home", etc.) work natively!
     */
    public static ResourceKey<Level> aliasToVanillaDimension(ResourceKey<Level> key) {
        if (isCustomOverworld(key)) return Level.OVERWORLD;
        if (isCustomNether(key)) return Level.NETHER;
        if (isCustomEnd(key)) return Level.END;
        return key;
    }

    /**
     * Locks the server to sunny midday (6000 ticks) &amp; clear skies whenever only arena/hub games
     * are active, while automatically allowing natural day/night progression while an active
     * Advancement Hunters or Manhunt survival match is in progress (restoring midday as soon as it ends!).
     */
    public static void enforcePermanentDaytime(MinecraftServer server) {
        boolean allowDayNight = FinlandiaMod.getArcadeManager().shouldAllowNaturalDayNight();
        GameRules rules = server.getGameRules();
        if (allowDayNight) {
            if (!Boolean.TRUE.equals(rules.get(GameRules.ADVANCE_TIME))) {
                rules.set(GameRules.ADVANCE_TIME, true, server);
            }
            server.registryAccess()
                    .lookup(Registries.WORLD_CLOCK)
                    .flatMap(reg -> reg.get(WorldClocks.OVERWORLD))
                    .ifPresent(overworldClock -> {
                        ServerClockManager clocks = server.clockManager();
                        if (clocks.getInstance(overworldClock).isPaused()) {
                            clocks.setPaused(overworldClock, false);
                        }
                    });
            return;
        }

        if (Boolean.TRUE.equals(rules.get(GameRules.ADVANCE_TIME))) {
            rules.set(GameRules.ADVANCE_TIME, false, server);
        }
        if (Boolean.TRUE.equals(rules.get(GameRules.ADVANCE_WEATHER))) {
            rules.set(GameRules.ADVANCE_WEATHER, false, server);
        }
        server.registryAccess()
                .lookup(Registries.WORLD_CLOCK)
                .flatMap(reg -> reg.get(WorldClocks.OVERWORLD))
                .ifPresent(overworldClock -> {
                    ServerClockManager clocks = server.clockManager();
                    var inst = clocks.getInstance(overworldClock);
                    long dayTick = Math.floorMod(inst.totalTicks(), 24000L);
                    if (dayTick < 1000L || dayTick > 11000L) {
                        clocks.setTotalTicks(overworldClock, PERMANENT_DAY_TICKS);
                    }
                    if (!inst.isPaused()) {
                        clocks.setPaused(overworldClock, true);
                    }
                });

        boolean anyWeather = false;
        for (ServerLevel level : server.getAllLevels()) {
            var wd = level.getWeatherData();
            if (level.isRaining() || level.isThundering() || wd.isRaining() || wd.isThundering()) {
                anyWeather = true;
                level.setRainLevel(0.0f);
                level.setThunderLevel(0.0f);
            }
        }
        if (anyWeather) {
            server.setWeatherParameters(1_000_000, 0, false, false);
        }
    }
}
