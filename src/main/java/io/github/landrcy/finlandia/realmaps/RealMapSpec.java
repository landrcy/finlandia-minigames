package io.github.landrcy.finlandia.realmaps;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * Immutable descriptors for all 6 authentic, community-created Minecraft minigame maps
 * bundled inside {@code finlandia-minigames v5.0.0} and mounted into isolated custom dimensions.
 */
public record RealMapSpec(
        String id,
        String resourceKey,
        String displayName,
        String authorBadge,
        String shortDescription,
        List<String> menuLore,
        Supplier<Item> menuIconSupplier,
        ResourceKey<Level> dimension,
        String playerTag,
        Vec3 spawnPos,
        float spawnYaw,
        float spawnPitch,
        GameType defaultGameMode,
        Identifier initFunction,
        Identifier tickFunction,
        Identifier joinFunction,
        boolean hasMapsData,
        boolean hasCommandStorage,
        int minForcedChunkX,
        int minForcedChunkZ,
        int maxForcedChunkX,
        int maxForcedChunkZ
) {
    public Item menuIcon() {
        return menuIconSupplier.get();
    }

    public static final RealMapSpec MAKERS_WARS = new RealMapSpec(
            "makerswars",
            "makers_wars",
            "Makers Wars II",
            "MineMakers Team v2.4.0",
            "Real MineMakers map! Shop, kit up & battle across 9 arenas.",
            List.of(
                    "Official MineMakers Team map (v2.4.0)",
                    "8 teams, full Market phase & custom Hazards",
                    "9 real arenas: Canyon, Desert, End, Inferno & more"
            ),
            () -> Items.DIAMOND_SWORD,
            FinlandiaWorlds.MAKERS_WARS_DIMENSION,
            "finlandia_mw",
            new Vec3(997.5, 33.5, 976.5),
            0.0f,
            32.0f,
            GameType.ADVENTURE,
            Identifier.fromNamespaceAndPath("mw", "load"),
            Identifier.fromNamespaceAndPath("mw", "tick"),
            Identifier.fromNamespaceAndPath("mw", "event/player_joined"),
            false,
            false,
            0, 0, 0, 0
    );

    public static final RealMapSpec ARBALIST = new RealMapSpec(
            "arbalist",
            "arbalist",
            "Dungeon of the Arbalist",
            "Command Realm v1.1.4",
            "Real Command Realm roguelite crossbow dungeon!",
            List.of(
                    "Official Command Realm map (v1.1.4, polished for 26.3)",
                    "Procedural dungeon rooms, shops & boss fights",
                    "Custom crossbows, upgrades, journal & cosmetics"
            ),
            () -> Items.CROSSBOW,
            FinlandiaWorlds.ARBALIST_DIMENSION,
            "finlandia_arbalist",
            new Vec3(7.5, 91.0, 22.5),
            45.0f,
            0.0f,
            GameType.ADVENTURE,
            null,
            Identifier.fromNamespaceAndPath("general", "main"),
            Identifier.fromNamespaceAndPath("general", "join_game"),
            true,
            true,
            0, 0, 0, 0
    );

    public static final RealMapSpec ISLAND_FALL = new RealMapSpec(
            "islandfall",
            "island_fall",
            "Island Fall",
            "The Minermen (Realms)",
            "Real Minecraft Realms sky-island survival battle!",
            List.of(
                    "Official Minermen Team Realms map",
                    "Custom loot chests, explosive & lightning arrows",
                    "Multiple sky maps, elytra toggle & shrinking border"
            ),
            () -> Items.TNT,
            FinlandiaWorlds.ISLAND_FALL_DIMENSION,
            "finlandia_island_fall",
            new Vec3(8.5, 4.0, 8.5),
            0.0f,
            0.0f,
            GameType.ADVENTURE,
            null,
            Identifier.fromNamespaceAndPath("island_fall", "tick"),
            Identifier.fromNamespaceAndPath("island_fall", "intro"),
            true,
            false,
            -2, -2, 2, 2
    );

    public static final RealMapSpec PILLARS_OF_FORTUNE = new RealMapSpec(
            "pillars",
            "pillars_of_fortune",
            "Pillars of Fortune",
            "JK137 v1.4.1 (MC 26.3)",
            "Tall bedrock pillars over the void with random timed items!",
            List.of(
                    "Official JK's Pillars of Fortune (native MC 26.3)",
                    "Random items every few seconds, crazy presets & events",
                    "Last player standing on the void pillars wins"
            ),
            () -> Items.BEDROCK,
            FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION,
            "finlandia_pof",
            new Vec3(0.5, 64.0, -100.5),
            0.0f,
            0.0f,
            GameType.ADVENTURE,
            Identifier.fromNamespaceAndPath("jkpof", "load"),
            Identifier.fromNamespaceAndPath("jkpof", "finlandia_tick"),
            null,
            false,
            false,
            -2, -7, 1, -5
    );

    public static final RealMapSpec SPLEEF = new RealMapSpec(
            "spleef",
            "spleef",
            "Ultimate Spleef",
            "_TheSwagUnicorn_ v1.5.1",
            "Realms-accepted 16-stage Spleef with 10 kits & power-ups!",
            List.of(
                    "Official Ultimate Spleef v1.5.1 (native MC 26.3)",
                    "16 arenas, 10 unique kits, multi-layer snow floors",
                    "Dig enemies into the void & master custom kits!"
            ),
            () -> Items.DIAMOND_SHOVEL,
            FinlandiaWorlds.SPLEEF_DIMENSION,
            "finlandia_spleef",
            new Vec3(9.0, 41.0, 6.0),
            180.0f,
            0.0f,
            GameType.ADVENTURE,
            null,
            Identifier.fromNamespaceAndPath("usdp", "tick"),
            null,
            false,
            false,
            -1, -1, 1, 1
    );

    public static final RealMapSpec ELYTRA_RACE = new RealMapSpec(
            "elytrarace",
            "elytra_race",
            "Elytra Race",
            "kingzonas v1.5",
            "3-lap aerial Elytra ring race with boost & item rings!",
            List.of(
                    "Official ►Elytra Racing!◄ v1.5 (ported to MC 26.3)",
                    "Fly through checkpoint rings, grab Rockets & Sky Mines",
                    "Custom particle trails, hats & live 3-lap race timer"
            ),
            () -> Items.ELYTRA,
            FinlandiaWorlds.ELYTRA_RACE_DIMENSION,
            "finlandia_elytra_race",
            new Vec3(-215.5, 19.0, -251.5),
            0.0f,
            0.0f,
            GameType.ADVENTURE,
            null,
            null,
            null,
            false,
            false,
            -16, -21, -13, -16
    );

    public static final List<RealMapSpec> ALL = List.of(
            MAKERS_WARS,
            ARBALIST,
            ISLAND_FALL,
            PILLARS_OF_FORTUNE,
            SPLEEF,
            ELYTRA_RACE
    );
}
