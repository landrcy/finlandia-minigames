package io.github.landrcy.finlandia.rounds;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;

import java.util.Locale;
import java.util.Optional;

/**
 * The 6 custom compact 1v1 roguelike duel arenas for <b>ROUNDS</b>, ported faithfully from
 * {@code finlandia_roguelike_1v1_maps.html}. Each round selects a random map from this pool!
 */
public enum RoundsMap {

    SAKURA_TORII(
            "sakura_torii",
            "Sakura Torii Courtyard",
            "BASIC • OPEN",
            ChatFormatting.LIGHT_PURPLE,
            0,
            false
    ),
    GOTHIC_CATHEDRAL(
            "gothic_cathedral",
            "Obsidian Vaulted Cathedral",
            "100% ENCLOSED",
            ChatFormatting.DARK_PURPLE,
            256,
            false
    ),
    SKY_BRIDGES(
            "sky_bridges",
            "Sky-Archipelago Bridges",
            "ISLANDS + BRIDGES",
            ChatFormatting.AQUA,
            512,
            true
    ),
    AMETHYST_CAVERN(
            "amethyst_cavern",
            "Amethyst Crystal Cavern",
            "100% ENCLOSED CAVE",
            ChatFormatting.LIGHT_PURPLE,
            768,
            false
    ),
    FOUNDRY_SPIRE(
            "foundry_spire",
            "Infernal Foundry Spire",
            "CRAZY • 3-TIER + BOUNCE PADS",
            ChatFormatting.RED,
            1024,
            false
    ),
    VOID_SANCTUM(
            "void_sanctum",
            "Shattered Void Sanctum",
            "CRAZY • SPLIT VOID + JUMP PADS",
            ChatFormatting.DARK_PURPLE,
            1280,
            true
    );

    public static final int BASE_ORIGIN_Y = 80; // Blueprint Y=20 maps cleanly to world Y=100

    private final String id;
    private final String displayName;
    private final String styleBadge;
    private final ChatFormatting color;
    private final int originX;
    private final boolean voidArena;

    RoundsMap(String id, String displayName, String styleBadge, ChatFormatting color, int originX, boolean voidArena) {
        this.id = id;
        this.displayName = displayName;
        this.styleBadge = styleBadge;
        this.color = color;
        this.originX = originX;
        this.voidArena = voidArena;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStyleBadge() {
        return styleBadge;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public BlockPos getOrigin() {
        return new BlockPos(originX, BASE_ORIGIN_Y, 0);
    }

    public boolean isVoidArena() {
        return voidArena;
    }

    public static Optional<RoundsMap> fromName(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (RoundsMap m : values()) {
            if (m.id.equals(norm) || m.name().toLowerCase(Locale.ROOT).equals(norm)) {
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }
}
