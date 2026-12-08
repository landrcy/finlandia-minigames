package io.github.landrcy.finlandia.skywars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable 8-map <b>SkyWars</b> roster across 5 distinct scales (<b>Mini 4P</b> → <b>Small 8P</b>
 * → <b>Medium 8P</b> → <b>Large 12P</b> → <b>Mega 16P</b>):
 * <ul>
 *   <li>{@link #MINI_CLOCKWORK} — <b>Clockwork Observatory</b> (Mini 4P, d=41, 34×34 Brass Astrolabe Mid)</li>
 *   <li>{@link #SMALL} — <b>Cherry Shrine</b> (Small 8P, d=24, fast-rush Pagoda Mid &amp; Koi Moat)</li>
 *   <li>{@link #SMALL_AQUEDUCT} — <b>Sunken Aqueduct</b> (Small 8P, d=52, 46×46 Roman Cistern &amp; Viaducts + 4 Semi-Mids)</li>
 *   <li>{@link #MEDIUM} — <b>Frostspire</b> (Medium 8P, d=35, default Glacier Citadel &amp; 4 Blue-Ice Spires)</li>
 *   <li>{@link #MEDIUM_CITADEL} — <b>Shattered Citadel</b> (Medium 8P, d=64, 58×58 3-Level Fortress, Vault Crypt &amp; 4 Outposts)</li>
 *   <li>{@link #LARGE} — <b>Magma Forge</b> (Large 8P, d=46, Arched Foundry Dome &amp; 4 Sub-Islands)</li>
 *   <li>{@link #LARGE_JADE} — <b>Jade Pagoda Gorge</b> (Large 12P, d=76, 68×68 Twin Gorge, Koi River, 3-Tier Pagoda &amp; 4 Shrines)</li>
 *   <li>{@link #MEGA_AETHERIUM} — <b>Aetherium Colossus</b> (Mega 16P, d=94, 84×84 Multi-Deck Sky-Shipyard &amp; 8 Ring Sanctums)</li>
 * </ul>
 */
public enum SkyWarsMapSize {
    MINI_CLOCKWORK(
            "clockwork",
            "Mini · 4P",
            "Clockwork Observatory",
            "Fast 4P Mini! 34x34 Brass Astrolabe Mid, sunken Enchanting Pit, elevated cross-catwalks & open armillary rings",
            4,
            41,
            17,
            1,
            11,
            56,
            Math.PI / 4.0,
            true,
            8,
            "12b fast 4P rush"
    ),
    SMALL(
            "small",
            "Small · 8P",
            "Cherry Shrine",
            "Fast-rush 24-block octagon! Sweeping Pagoda Mid, Koi Moat, 4 Torii Gates & Cherry starter islets",
            8,
            24,
            11,
            2,
            8,
            42,
            0.0,
            false,
            8,
            "8-block quick rush"
    ),
    SMALL_AQUEDUCT(
            "aqueduct",
            "Small · 8P",
            "Sunken Aqueduct",
            "8P Roman cistern complex! 46x46 flooded plaza, 8-pillar Triumphal Rotunda, 4 elevated aqueduct viaducts & 4 Semi-Mid ruins",
            8,
            52,
            23,
            2,
            12,
            68,
            Math.PI / 8.0,
            true,
            12,
            "8P viaduct & semi-mids"
    ),
    MEDIUM(
            "medium",
            "Medium · 8P",
            "Frostspire",
            "Balanced 35-block glacier citadel! 4 soaring Blue-Ice spires, void waterfalls & Snow Pine crags",
            8,
            35,
            15,
            3,
            9,
            52,
            0.0,
            false,
            8,
            "14-block balanced rush"
    ),
    MEDIUM_CITADEL(
            "citadel",
            "Medium · 8P",
            "Shattered Citadel",
            "8P 3-level fractured fortress! 4 outer bastions with low drawbridges & high sky-arches, ruined cathedral keep, crypt & 4 outposts",
            8,
            64,
            29,
            2,
            13,
            82,
            Math.PI / 8.0,
            true,
            12,
            "3-level fortress mid"
    ),
    LARGE(
            "large",
            "Large · 8P",
            "Magma Forge",
            "Epic 46-block volcanic crucible! Arched Foundry Dome, lava falls, 4 sub-islands & Volcanic crags",
            8,
            46,
            19,
            4,
            10,
            64,
            0.0,
            false,
            8,
            "20-block epic scale"
    ),
    LARGE_JADE(
            "jade",
            "Large · 12P",
            "Jade Pagoda Gorge",
            "12P mountain gorge! 68x68 twin cliffs split by koi river & void waterfalls, arched crimson bridges, 3-tier Jade Pagoda & cavern",
            12,
            76,
            34,
            2,
            13,
            94,
            0.0,
            true,
            14,
            "12P twin-gorge pagoda"
    ),
    MEGA_AETHERIUM(
            "mega",
            "Mega · 16P",
            "Aetherium Colossus",
            "Colossal 16P Mega arena! 84x84 octagonal sky-dock ring, 4 sky-ramps to Sanctuary Crown, chain-suspended Reactor Undercroft & 8 sanctums",
            16,
            94,
            42,
            2,
            13,
            112,
            Math.PI / 16.0,
            true,
            28,
            "16P mega sky-shipyard"
    ),
    SHATTERED_EARTH(
            "earth",
            "Crazy · 12P",
            "Shattered Earth",
            "12P space arena! Jagged split Earth, floating OP-Loot Core, 10 planet shards, split slanted stair rings & 18 Slime Launch Pads",
            12,
            65,
            21,
            0,
            7,
            78,
            0.0,
            true,
            18,
            "12P split-planet launch pads"
    ),
    HEAVEN_HELL(
            "heaven_hell",
            "Crazy · 12P",
            "Heaven & Hell",
            "12P classic bridging! 6 Heaven cloud & 6 Hell obsidian spawns rushing across 4 shrines into the level split Mid",
            12,
            43,
            18,
            0,
            7,
            56,
            Math.PI / 12.0,
            true,
            14,
            "12P heaven vs hell"
    ),
    SOLAR_SYSTEM(
            "solar",
            "Crazy · 12P",
            "The Solar System",
            "12P planet arena! Spawn on Mercury through Pluto & moons, bridge across asteroid rocks into the radiant Sun Mid",
            12,
            45,
            15,
            0,
            7,
            60,
            0.0,
            true,
            16,
            "12P planets & glowing sun"
    ),
    VERITY(
            "verity",
            "Crazy · 12P",
            "Verity",
            "12P smiley arena! Spawn on giant Smiley Face islands while the giant Verity Monster grabs onto the big central Mid",
            12,
            43,
            17,
            -6,
            1,
            56,
            0.0,
            true,
            16,
            "12P smiley face arena"
    ),
    ISHOWSPEED(
            "ishowspeed",
            "Crazy · 12P",
            "IShowSpeed Arena",
            "12P Speed arena! Soccer Pitch Mid under the Colossal Portugal #7 Statue, CR7, Soccer Ball, Straw Hat & Mini Speed spawns",
            12,
            48,
            18,
            -4,
            3,
            62,
            0.0,
            true,
            16,
            "12P soccer pitch & CR7"
    );

    public static final SkyWarsMapSize DEFAULT = MEDIUM;

    private final String id;
    private final String displayName;
    private final String mapName;
    private final String description;
    private final int maxPlayers;
    private final int starterDist;
    private final int midRadius;
    private final int starterYOffset;
    private final int cageYOffset;
    private final int arenaHalfSpan;
    private final double starterAngleOffset;
    private final boolean expandedPack;
    private final int midChestCount;
    private final String rushTag;

    SkyWarsMapSize(
            String id,
            String displayName,
            String mapName,
            String description,
            int maxPlayers,
            int starterDist,
            int midRadius,
            int starterYOffset,
            int cageYOffset,
            int arenaHalfSpan,
            double starterAngleOffset,
            boolean expandedPack,
            int midChestCount,
            String rushTag
    ) {
        this.id = id;
        this.displayName = displayName;
        this.mapName = mapName;
        this.description = description;
        this.maxPlayers = maxPlayers;
        this.starterDist = starterDist;
        this.midRadius = midRadius;
        this.starterYOffset = starterYOffset;
        this.cageYOffset = cageYOffset;
        this.arenaHalfSpan = arenaHalfSpan;
        this.starterAngleOffset = starterAngleOffset;
        this.expandedPack = expandedPack;
        this.midChestCount = midChestCount;
        this.rushTag = rushTag;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getMapName() {
        return mapName;
    }

    public String getDescription() {
        return description;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public int getStarterDist() {
        return starterDist;
    }

    public int getMidRadius() {
        return midRadius;
    }

    public int getStarterYOffset() {
        return starterYOffset;
    }

    public int getCageYOffset() {
        return cageYOffset;
    }

    public int getArenaHalfSpan() {
        return arenaHalfSpan;
    }

    public double getStarterAngleOffset() {
        return starterAngleOffset;
    }

    public boolean isExpandedPack() {
        return expandedPack;
    }

    public int getMidChestCount() {
        return midChestCount;
    }

    public int getExpectedStarterChestCount() {
        return maxPlayers * SkyWarsArenaBuilder.CHESTS_PER_STARTER_ISLAND;
    }

    public int getExpectedTotalChestCount() {
        return getExpectedStarterChestCount() + midChestCount;
    }

    public String getRushTag() {
        return rushTag;
    }

    public int getStarterY() {
        return SkyWarsArenaBuilder.MAIN_ISLAND_Y + starterYOffset;
    }

    public int getCageFloorY() {
        return SkyWarsArenaBuilder.MAIN_ISLAND_Y + cageYOffset;
    }

    public io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme getCrazyTheme() {
        return switch (this) {
            case SHATTERED_EARTH -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.SHATTERED_EARTH;
            case HEAVEN_HELL -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.HEAVEN_HELL;
            case SOLAR_SYSTEM -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.SOLAR_SYSTEM;
            case VERITY -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.VERITY;
            case ISHOWSPEED -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.ISHOWSPEED;
            default -> null;
        };
    }

    public SkyWarsMapSize next() {
        SkyWarsMapSize[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static Optional<SkyWarsMapSize> fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (norm) {
            case "mini", "clockwork", "observatory", "clockwork_observatory", "mini_clockwork", "4p" -> Optional.of(MINI_CLOCKWORK);
            case "small", "sm", "s", "cherry", "shrine", "cherry_shrine", "cherryshrine" -> Optional.of(SMALL);
            case "aqueduct", "sunken", "sunken_aqueduct", "small_aqueduct", "roman", "cistern" -> Optional.of(SMALL_AQUEDUCT);
            case "medium", "med", "m", "normal", "default", "frostspire", "frost", "ice", "glacier" -> Optional.of(MEDIUM);
            case "citadel", "shattered", "shattered_citadel", "medium_citadel", "fortress", "cathedral" -> Optional.of(MEDIUM_CITADEL);
            case "large", "lg", "l", "big", "magma", "forge", "magma_forge", "magmaforge", "volcano" -> Optional.of(LARGE);
            case "jade", "pagoda", "gorge", "jade_pagoda", "jade_pagoda_gorge", "large_jade", "12p" -> Optional.of(LARGE_JADE);
            case "mega", "aetherium", "colossus", "aetherium_colossus", "mega_aetherium", "16p" -> Optional.of(MEGA_AETHERIUM);
            case "earth", "shattered_earth", "orbital", "orbital_crucible" -> Optional.of(SHATTERED_EARTH);
            case "heaven", "hell", "heaven_hell", "heaven_and_hell", "heavenhell" -> Optional.of(HEAVEN_HELL);
            case "solar", "solar_system", "planets", "sun", "space" -> Optional.of(SOLAR_SYSTEM);
            case "verity", "smiley", "verity_smiley" -> Optional.of(VERITY);
            case "ishowspeed", "speed", "cr7", "ronaldo", "soccer" -> Optional.of(ISHOWSPEED);
            default -> Optional.empty();
        };
    }
}
