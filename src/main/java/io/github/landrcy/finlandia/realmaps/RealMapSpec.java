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

    /**
     * Vaulted in v5.0.10: full MC 26.3 ported world &amp; datapacks are preserved in
     * {@code realms-imports/vault/arbalist/} so it can be unvaulted anytime.
     */
    public static final RealMapSpec ARBALIST = new RealMapSpec(
            "arbalist",
            "arbalist",
            "Dungeon of the Arbalist",
            "Command Realm v1.1.4",
            "Vaulted — Roguelite crossbow dungeon (returning in a future update).",
            List.of(
                    "Official Command Realm map (v1.1.4, polished for 26.3)",
                    "Currently Vaulted in the Finlandia Vault"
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

    /**
     * Active mounted real maps (Makers Wars II). Dungeon of the Arbalist is vaulted;
     * Island Fall, Ultimate Spleef, and Elytra Race have been removed.
     */
    public static final List<RealMapSpec> ALL = List.of(
            MAKERS_WARS
    );
}
