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
 * Resolves all 7 dedicated isolated Finlandia dimensions for v5.0.0:
 * <ul>
 *   <li>{@code finlandia:void_arena} — Grand Floating-Islands Sky Hub (8 Mega Islands) &amp; Real Hypixel Bed Wars Maps</li>
 *   <li>{@code finlandia:makers_wars} — Makers Wars II (MineMakers v2.4.0)</li>
 *   <li>{@code finlandia:arbalist} — Dungeon of the Arbalist (Command Realm v1.1.4, fully polished for MC 26.3)</li>
 *   <li>{@code finlandia:island_fall} — Island Fall (The Minermen Realms map)</li>
 *   <li>{@code finlandia:pillars_of_fortune} — Custom Native Java Pillars of Fortune</li>
 *   <li>{@code finlandia:spleef} — Ultimate Spleef (TheSwagUnicorn v1.5.1, native 26.3 Realms)</li>
 *   <li>{@code finlandia:elytra_race} — Elytra Racing! (kingzonas v1.5)</li>
 * </ul>
 */
public final class FinlandiaWorlds {

    public static final ResourceKey<Level> VOID_DIMENSION = dim("void_arena");
    public static final ResourceKey<Level> MAKERS_WARS_DIMENSION = dim("makers_wars");
    public static final ResourceKey<Level> ARBALIST_DIMENSION = dim("arbalist");
    public static final ResourceKey<Level> ISLAND_FALL_DIMENSION = dim("island_fall");
    public static final ResourceKey<Level> PILLARS_OF_FORTUNE_DIMENSION = dim("pillars_of_fortune");
    public static final ResourceKey<Level> SKYWARS_DIMENSION = dim("skywars");
    public static final ResourceKey<Level> FFA_DIMENSION = dim("ffa");
    public static final ResourceKey<Level> FFA_SOURCE_DIMENSION = dim("ffa_source");
    public static final ResourceKey<Level> THE_PIT_DIMENSION = dim("the_pit");
    public static final ResourceKey<Level> SPLEEF_DIMENSION = dim("spleef");
    public static final ResourceKey<Level> ELYTRA_RACE_DIMENSION = dim("elytra_race");

    public static final BlockPos HUB_CENTER = new BlockPos(0, 100, 0);
    public static final BlockPos BEDWARS_CENTER = new BlockPos(1000, 100, 0);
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
     * Locks the server permanently to sunny midday (6000 ticks) with daylight progression paused
     * AND disables all rain/thunder weather across every dimension so every game is always bright daytime &amp; clear.
     */
    public static void enforcePermanentDaytime(MinecraftServer server) {
        GameRules rules = server.getGameRules();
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
