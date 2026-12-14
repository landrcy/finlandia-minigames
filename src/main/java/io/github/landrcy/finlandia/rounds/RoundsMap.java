package io.github.landrcy.finlandia.rounds;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * All <b>24 custom ROUNDS arenas</b>:
 * <ul>
 *   <li><b>18 Compact 1v1 Duel Arenas</b> ({@code multiplayer = false}) — used for 1P/2P matches:
 *       6 classic arenas ({@code finlandia_roguelike_1v1_maps.html}) + 6 Pack 2 arenas
 *       ({@code finlandia_roguelike_1v1_pack2.html}) + 6 Pack 3 Open-Void Knockback arenas
 *       ({@code finlandia_roguelike_1v1_pack3_void.html}).</li>
 *   <li><b>6 Larger Multi-Player FFA Arenas</b> ({@code multiplayer = true}) — automatically used
 *       for 3+ player matches, ported from {@code finlandia_roguelike_2v2_maps.html}.</li>
 * </ul>
 * Each round picks a random arena from the matching pool with zero back-to-back repeats!
 */
public enum RoundsMap {

    // --- 6 Classic Compact 2-Player Duel Arenas ---
    SAKURA_TORII(
            "sakura_torii",
            "Sakura Torii Courtyard",
            "BASIC • OPEN",
            ChatFormatting.LIGHT_PURPLE,
            0,
            false,
            false
    ),
    GOTHIC_CATHEDRAL(
            "gothic_cathedral",
            "Obsidian Vaulted Cathedral",
            "100% ENCLOSED",
            ChatFormatting.DARK_PURPLE,
            256,
            false,
            false
    ),
    SKY_BRIDGES(
            "sky_bridges",
            "Sky-Archipelago Bridges",
            "ISLANDS + BRIDGES",
            ChatFormatting.AQUA,
            512,
            true,
            false
    ),
    AMETHYST_CAVERN(
            "amethyst_cavern",
            "Amethyst Crystal Cavern",
            "100% ENCLOSED CAVE",
            ChatFormatting.LIGHT_PURPLE,
            768,
            false,
            false
    ),
    FOUNDRY_SPIRE(
            "foundry_spire",
            "Infernal Foundry Spire",
            "CRAZY • 3-TIER + BOUNCE PADS",
            ChatFormatting.RED,
            1024,
            false,
            false
    ),
    VOID_SANCTUM(
            "void_sanctum",
            "Shattered Void Sanctum",
            "CRAZY • SPLIT VOID + JUMP PADS",
            ChatFormatting.DARK_PURPLE,
            1280,
            true,
            false
    ),

    // --- 6 Pack 2 Compact 2-Player Duel Arenas ---
    PHARAOH_TOMB(
            "pharaoh_tomb",
            "Pharaoh's Sunken Tomb",
            "100% ENCLOSED • EGYPT",
            ChatFormatting.GOLD,
            5120,
            false,
            false
    ),
    MAYAN_ZIGGURAT(
            "mayan_ziggurat",
            "Overgrown Mayan Ziggurat",
            "JUNGLE • VERTICAL",
            ChatFormatting.GREEN,
            5376,
            false,
            false
    ),
    SPORE_HOLLOW(
            "spore_hollow",
            "Bioluminescent Spore Hollow",
            "FANTASY • 2 SPORE PADS",
            ChatFormatting.LIGHT_PURPLE,
            5632,
            false,
            false
    ),
    CANYON_TRESTLE(
            "canyon_trestle",
            "Red-Rock Canyon Trestle",
            "WILD WEST • MESA",
            ChatFormatting.GOLD,
            5888,
            false,
            false
    ),
    PIRATE_GALLEONS(
            "pirate_galleons",
            "Twin Pirate Galleons",
            "PIRATE • SHIPS",
            ChatFormatting.RED,
            6144,
            true,
            false
    ),
    CHESS_HALL(
            "chess_hall",
            "Grandmaster's Chessboard Hall",
            "100% ENCLOSED • ROYAL",
            ChatFormatting.YELLOW,
            6400,
            false,
            false
    ),

    // --- 6 Pack 3 Open-Void Knockback 2-Player Duel Arenas (0 Walls • 0 Pads) ---
    CLOCKWORK_GEARS(
            "clockwork_gears",
            "Clockwork Sky-Gears",
            "OPEN VOID • STEAMPUNK",
            ChatFormatting.GOLD,
            6656,
            true,
            false
    ),
    LEVIATHAN_RIBS(
            "leviathan_ribs",
            "Frozen Leviathan Ribcage",
            "OPEN VOID • FOSSIL",
            ChatFormatting.AQUA,
            6912,
            true,
            false
    ),
    HONEY_SKYCOMB(
            "honey_skycomb",
            "Honeybee Sky-Comb",
            "OPEN VOID • BEEHIVE",
            ChatFormatting.YELLOW,
            7168,
            true,
            false
    ),
    SKY_GIRDERS(
            "sky_girders",
            "Skyline Steel Girders",
            "OPEN VOID • SKYLINE",
            ChatFormatting.GOLD,
            7424,
            true,
            false
    ),
    LOTUS_PADS(
            "lotus_pads",
            "Celestial Lotus Pads",
            "OPEN VOID • LOTUS",
            ChatFormatting.LIGHT_PURPLE,
            7680,
            true,
            false
    ),
    SKY_WINDMILL(
            "sky_windmill",
            "Sky-Windmill Crag",
            "OPEN VOID • HARVEST",
            ChatFormatting.GREEN,
            7936,
            true,
            false
    ),

    // --- 6 Larger Multi-Player FFA Arenas (3+ Players) ---
    SPACE_STATION(
            "space_station",
            "Orbital Space Station",
            "SPACE • LARGER FFA",
            ChatFormatting.AQUA,
            2048,
            false,
            true
    ),
    MATRIX_CONSTRUCT(
            "matrix_construct",
            "The Matrix Construct",
            "MATRIX • LARGER FFA",
            ChatFormatting.GREEN,
            2560,
            false,
            true
    ),
    CYBERPUNK_ROOFTOPS(
            "cyberpunk_rooftops",
            "Neon Cyberpunk Rooftops",
            "CYBERPUNK • 4 BOOST PADS",
            ChatFormatting.LIGHT_PURPLE,
            3072,
            true,
            true
    ),
    ATLANTIS_SANCTUM(
            "atlantis_sanctum",
            "Sunken Atlantis Sanctum",
            "ATLANTIS • OCEAN DOME",
            ChatFormatting.DARK_AQUA,
            3584,
            false,
            true
    ),
    STEAMPUNK_AIRSHIP(
            "steampunk_airship",
            "Steampunk Airship Dock",
            "STEAMPUNK • SKYPORT FFA",
            ChatFormatting.GOLD,
            4096,
            true,
            true
    ),
    GLACIAL_CANYON(
            "glacial_canyon",
            "Boreal Glacial Canyon",
            "FROST • 2 GEYSER PADS",
            ChatFormatting.AQUA,
            4608,
            false,
            true
    ),

    // --- 3 Exclusive TITAN Raid Boss Arenas (ONLY unlock once a TITAN spawns!) ---
    SUNKEN_COLOSSEUM(
            "sunken_colosseum",
            "The Sunken Colosseum",
            "TITAN BOSS • CIRCULAR DOME",
            ChatFormatting.GOLD,
            8704,
            false,
            true,
            true
    ),
    BLACKHEART_CAVERN(
            "blackheart_cavern",
            "Blackheart Cavern",
            "TITAN BOSS • VOLCANIC CAVE",
            ChatFormatting.DARK_RED,
            9216,
            false,
            true,
            true
    ),
    AETHERIA_CITADEL(
            "aetheria_citadel",
            "Aetheria Citadel",
            "TITAN BOSS • 5 SKY ISLANDS",
            ChatFormatting.AQUA,
            9728,
            true,
            true,
            true
    );

    public static final int BASE_ORIGIN_Y = 80; // Blueprint Y=20 maps cleanly to world Y=100

    private static final List<RoundsMap> DUEL_MAPS = Arrays.stream(values())
            .filter(m -> !m.multiplayer && !m.titanOnly)
            .toList();

    private static final List<RoundsMap> MULTIPLAYER_MAPS = Arrays.stream(values())
            .filter(m -> m.multiplayer && !m.titanOnly)
            .toList();

    private static final List<RoundsMap> TITAN_MAPS = Arrays.stream(values())
            .filter(m -> m.titanOnly)
            .toList();

    private final String id;
    private final String displayName;
    private final String styleBadge;
    private final ChatFormatting color;
    private final int originX;
    private final boolean voidArena;
    private final boolean multiplayer;
    private final boolean titanOnly;

    RoundsMap(
            String id,
            String displayName,
            String styleBadge,
            ChatFormatting color,
            int originX,
            boolean voidArena,
            boolean multiplayer
    ) {
        this(id, displayName, styleBadge, color, originX, voidArena, multiplayer, false);
    }

    RoundsMap(
            String id,
            String displayName,
            String styleBadge,
            ChatFormatting color,
            int originX,
            boolean voidArena,
            boolean multiplayer,
            boolean titanOnly
    ) {
        this.id = id;
        this.displayName = displayName;
        this.styleBadge = styleBadge;
        this.color = color;
        this.originX = originX;
        this.voidArena = voidArena;
        this.multiplayer = multiplayer;
        this.titanOnly = titanOnly;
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

    public boolean isMultiplayer() {
        return multiplayer;
    }

    public boolean isTitanOnly() {
        return titanOnly;
    }

    public static List<RoundsMap> getDuelMaps() {
        return DUEL_MAPS;
    }

    public static List<RoundsMap> getMultiplayerMaps() {
        return MULTIPLAYER_MAPS;
    }

    public static List<RoundsMap> getTitanMaps() {
        return TITAN_MAPS;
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
