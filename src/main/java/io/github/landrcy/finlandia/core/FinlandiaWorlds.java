package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Resolves all 7 dedicated isolated Finlandia dimensions for v5.0.0:
 * <ul>
 *   <li>{@code finlandia:void_arena} — Grand Floating-Islands Sky Hub (8 Mega Islands) &amp; Real Hypixel Bed Wars Maps</li>
 *   <li>{@code finlandia:makers_wars} — Makers Wars II (MineMakers v2.4.0)</li>
 *   <li>{@code finlandia:arbalist} — Dungeon of the Arbalist (Command Realm v1.1.4, fully polished for MC 26.3)</li>
 *   <li>{@code finlandia:island_fall} — Island Fall (The Minermen Realms map)</li>
 *   <li>{@code finlandia:pillars_of_fortune} — JK's Pillars of Fortune (JK137 v1.4.1, native 26.3)</li>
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
    public static final ResourceKey<Level> SPLEEF_DIMENSION = dim("spleef");
    public static final ResourceKey<Level> ELYTRA_RACE_DIMENSION = dim("elytra_race");

    public static final BlockPos HUB_CENTER = new BlockPos(0, 100, 0);
    public static final BlockPos BEDWARS_CENTER = new BlockPos(1000, 100, 0);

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
}
