package io.github.landrcy.finlandia.bedwars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable Bed Wars maps across 2-Team/1v1 Duel (<b>Ruins</b>, <b>Lighthouse</b>, <b>Temple</b>,
 * <b>Sakura</b>) and 4-Team Small/Medium/Large scales (<b>Dreamgrove</b>, <b>Eastwood</b>, <b>Aquarium</b>).
 * Every map is enclosed inside a hollow {@link io.github.landrcy.finlandia.block.NothingBlock} border shell.
 */
public enum BedWarsMapSize {
    DUEL(
            "1v1",
            "1v1",
            "Ruins",
            "finlandia-bedwars/ruins.bwt",
            "Real Hypixel 1v1 duel map! Red vs Blue stone ruins, 2 Diamond & 2 Emerald gens",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE),
            2,
            2,
            70,
            47,
            10,
            12,
            8,
            20,
            8,
            8,
            6,
            false,
            116,
            114,
            -34,
            78,
            -26,
            64,
            -30,
            38,
            8,
            15.0,
            13.0
    ),
    LIGHTHOUSE(
            "lighthouse",
            "1v1",
            "Lighthouse",
            null,
            "Coastal harbor duel! Striped 26-block Lighthouse Mid, Prismarine Diamond Reefs & Harbor Dock bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE),
            2,
            2,
            42,
            30,
            10,
            10,
            13,
            14,
            16,
            6,
            10,
            false,
            76,
            74,
            -28,
            64,
            -22,
            52,
            -24,
            36,
            8,
            14.0,
            12.0
    ),
    TEMPLE(
            "temple",
            "1v1",
            "Temple",
            null,
            "Overgrown sandstone Ziggurat Pyramid Mid, Golden Sun Brazier, Obelisk Diamond Reefs & Jungle Temple bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE),
            2,
            2,
            46,
            34,
            11,
            11,
            14,
            15,
            18,
            6,
            11,
            false,
            80,
            78,
            -28,
            64,
            -22,
            52,
            -24,
            36,
            8,
            14.0,
            12.0
    ),
    SAKURA(
            "sakura",
            "1v1",
            "Sakura",
            null,
            "Fast-rush Japanese Zen Garden! Ancient Cherry Tree, Sunken Koi Stream, Torii Gates & Pagoda Teahouse bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE),
            2,
            2,
            38,
            28,
            10,
            10,
            12,
            14,
            14,
            6,
            9,
            false,
            72,
            70,
            -28,
            62,
            -22,
            50,
            -24,
            34,
            8,
            13.5,
            12.0
    ),
    SMALL(
            "small",
            "Small",
            "Dreamgrove",
            "finlandia-bedwars/dreamgrove.bwt",
            "Real Hypixel fast-rush map! Enchanted trees, terrace bases & 4 Emerald gens",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            58,
            45,
            9,
            11,
            6,
            13,
            6,
            6,
            4,
            true,
            106,
            104,
            -34,
            78,
            -26,
            64,
            -30,
            38,
            8,
            13.0,
            11.0
    ),
    MEDIUM(
            "medium",
            "Medium",
            "Eastwood",
            "finlandia-bedwars/eastwood.bwt",
            "Real Hypixel classic! Timber canyon bases, mesa bridges & 4 Emerald gens",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            66,
            52,
            10,
            12,
            7,
            16,
            7,
            7,
            5,
            true,
            118,
            116,
            -36,
            84,
            -28,
            68,
            -32,
            42,
            8,
            16.0,
            13.0
    ),
    LARGE(
            "large",
            "Large",
            "Aquarium",
            "finlandia-bedwars/aquarium.bwt",
            "Real Hypixel grand arena! Giant glass fish-tank Mid, coral arches & 4 Emerald gens",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            78,
            60,
            12,
            14,
            8,
            21,
            8,
            9,
            6,
            true,
            136,
            134,
            -38,
            88,
            -30,
            72,
            -34,
            44,
            8,
            19.0,
            15.0
    ),
    ORBITAL_CRUCIBLE(
            "orbital",
            "4-Team",
            "Orbital Crucible",
            null,
            "Shattered Earth in space! Jagged split planet, floating molten Core, slanted stair rings & 18 Slime Launch Pads",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            63,
            51,
            11,
            11,
            8,
            21,
            12,
            6,
            6,
            true,
            94,
            92,
            -44,
            68,
            -36,
            58,
            -40,
            48,
            8,
            16.0,
            13.0
    ),
    HEAVEN_HELL(
            "heaven_hell",
            "4-Team",
            "Heaven & Hell",
            null,
            "Level split Mid! Celestial Marble Angel Arch vs Horned Obsidian Demon Gate, Cloud & Hell bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            50,
            32,
            11,
            11,
            13,
            18,
            15,
            6,
            10,
            true,
            86,
            84,
            -34,
            64,
            -26,
            54,
            -30,
            42,
            8,
            15.0,
            13.0
    ),
    SOLAR_SYSTEM(
            "solar",
            "4-Team",
            "The Solar System",
            null,
            "Glowing Sun Mid with Solar Flares! Mercury, Venus, Earth & Mars Diamonds; Jupiter, Saturn, Uranus & Neptune bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            53,
            32,
            10,
            10,
            10,
            15,
            15,
            7,
            7,
            true,
            90,
            88,
            -34,
            64,
            -26,
            54,
            -30,
            42,
            8,
            15.0,
            13.0
    ),
    VERITY(
            "verity",
            "4-Team",
            "Verity",
            null,
            "Giant Verity Smile Monster looming over the big central Smiley platform with Smiley Face bases & islands",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            50,
            32,
            11,
            11,
            8,
            17,
            8,
            7,
            7,
            true,
            88,
            86,
            -30,
            78,
            -24,
            66,
            -26,
            60,
            8,
            15.0,
            13.0
    ),
    ISHOWSPEED(
            "ishowspeed",
            "4-Team",
            "IShowSpeed Arena",
            null,
            "Striped Soccer Pitch Mid, Colossal Portugal #7 Speed Statue, CR7, Straw Hat, Soccer Ball & Backflip bases",
            java.util.List.of(BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW),
            4,
            4,
            52,
            32,
            11,
            11,
            13,
            18,
            9,
            7,
            10,
            true,
            88,
            86,
            -30,
            74,
            -24,
            62,
            -26,
            56,
            8,
            15.0,
            13.0
    );

    public static final BedWarsMapSize DEFAULT = MEDIUM;

    private final String id;
    private final String displayName;
    private final String mapName;
    private final String templateResource;
    private final String description;
    private final java.util.List<BedWarsTeamColor> teams;
    private final int diamondGeneratorCount;
    private final int emeraldGeneratorCount;
    private final int islandDistance;
    private final int diamondDistance;
    private final int teamHalfWidth;
    private final int teamHalfLength;
    private final int teamUndersideDepth;
    private final int midRadius;
    private final int midUndersideDepth;
    private final int diamondRadius;
    private final int diamondUndersideDepth;
    private final boolean fourEmeraldGenerators;
    private final int borderRadius;
    private final int maxBuildRadius;
    private final int borderMinYOffset;
    private final int borderMaxYOffset;
    private final int minBuildOffsetY;
    private final int maxBuildOffsetY;
    private final int voidOffsetY;
    private final int lobbyOffsetY;
    private final int lobbyRadius;
    private final double healPoolRadius;
    private final double trapTriggerRadius;

    BedWarsMapSize(
            String id,
            String displayName,
            String mapName,
            String templateResource,
            String description,
            java.util.List<BedWarsTeamColor> teams,
            int diamondGeneratorCount,
            int emeraldGeneratorCount,
            int islandDistance,
            int diamondDistance,
            int teamHalfWidth,
            int teamHalfLength,
            int teamUndersideDepth,
            int midRadius,
            int midUndersideDepth,
            int diamondRadius,
            int diamondUndersideDepth,
            boolean fourEmeraldGenerators,
            int borderRadius,
            int maxBuildRadius,
            int borderMinYOffset,
            int borderMaxYOffset,
            int minBuildOffsetY,
            int maxBuildOffsetY,
            int voidOffsetY,
            int lobbyOffsetY,
            int lobbyRadius,
            double healPoolRadius,
            double trapTriggerRadius
    ) {
        this.id = id;
        this.displayName = displayName;
        this.mapName = mapName;
        this.templateResource = templateResource;
        this.description = description;
        this.teams = teams;
        this.diamondGeneratorCount = diamondGeneratorCount;
        this.emeraldGeneratorCount = emeraldGeneratorCount;
        this.islandDistance = islandDistance;
        this.diamondDistance = diamondDistance;
        this.teamHalfWidth = teamHalfWidth;
        this.teamHalfLength = teamHalfLength;
        this.teamUndersideDepth = teamUndersideDepth;
        this.midRadius = midRadius;
        this.midUndersideDepth = midUndersideDepth;
        this.diamondRadius = diamondRadius;
        this.diamondUndersideDepth = diamondUndersideDepth;
        this.fourEmeraldGenerators = fourEmeraldGenerators;
        this.borderRadius = borderRadius;
        this.maxBuildRadius = maxBuildRadius;
        this.borderMinYOffset = borderMinYOffset;
        this.borderMaxYOffset = borderMaxYOffset;
        this.minBuildOffsetY = minBuildOffsetY;
        this.maxBuildOffsetY = maxBuildOffsetY;
        this.voidOffsetY = voidOffsetY;
        this.lobbyOffsetY = lobbyOffsetY;
        this.lobbyRadius = lobbyRadius;
        this.healPoolRadius = healPoolRadius;
        this.trapTriggerRadius = trapTriggerRadius;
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

    public String getTemplateResource() {
        return templateResource;
    }

    public boolean isProcedural() {
        return templateResource == null || templateResource.isBlank();
    }

    public String getDescription() {
        return description;
    }

    public java.util.List<BedWarsTeamColor> getTeams() {
        return teams;
    }

    public int getTeamCount() {
        return teams.size();
    }

    public boolean hasTeam(BedWarsTeamColor color) {
        return color != null && teams.contains(color);
    }

    public boolean isDuel1v1() {
        return teams.size() == 2;
    }

    public int getDiamondGeneratorCount() {
        return diamondGeneratorCount;
    }

    public int getEmeraldGeneratorCount() {
        return emeraldGeneratorCount;
    }

    public int getIslandDistance() {
        return islandDistance;
    }

    public int getDiamondDistance() {
        return diamondDistance;
    }

    public int getTeamHalfWidth() {
        return teamHalfWidth;
    }

    public int getTeamHalfLength() {
        return teamHalfLength;
    }

    public int getTeamUndersideDepth() {
        return teamUndersideDepth;
    }

    public int getMidRadius() {
        return midRadius;
    }

    public int getMidUndersideDepth() {
        return midUndersideDepth;
    }

    public int getDiamondRadius() {
        return diamondRadius;
    }

    public int getDiamondUndersideDepth() {
        return diamondUndersideDepth;
    }

    public boolean hasFourEmeraldGenerators() {
        return fourEmeraldGenerators;
    }

    public int getBorderRadius() {
        return borderRadius;
    }

    public int getMaxBuildRadius() {
        return maxBuildRadius;
    }

    public int getBorderMinYOffset() {
        return borderMinYOffset;
    }

    public int getBorderMaxYOffset() {
        return borderMaxYOffset;
    }

    public int getMinBuildOffsetY() {
        return minBuildOffsetY;
    }

    public int getMaxBuildOffsetY() {
        return maxBuildOffsetY;
    }

    public int getVoidOffsetY() {
        return voidOffsetY;
    }

    public int getLobbyOffsetY() {
        return lobbyOffsetY;
    }

    public int getLobbyRadius() {
        return lobbyRadius;
    }

    public double getHealPoolRadius() {
        return healPoolRadius;
    }

    public double getTrapTriggerRadius() {
        return trapTriggerRadius;
    }

    public int getArenaDiameter() {
        return borderRadius * 2 + 1;
    }

    public int getTeamIslandWidth() {
        return teamHalfWidth * 2 + 1;
    }

    public int getTeamIslandLength() {
        return teamHalfLength * 2 + 1;
    }

    public int getMidDiameter() {
        return midRadius * 2 + 1;
    }

    public int getDiamondDiameter() {
        return diamondRadius * 2 + 1;
    }

    public int getBridgeGapToMid() {
        return islandDistance - teamHalfLength - midRadius;
    }

    public io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme getCrazyTheme() {
        return switch (this) {
            case ORBITAL_CRUCIBLE -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.SHATTERED_EARTH;
            case HEAVEN_HELL -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.HEAVEN_HELL;
            case SOLAR_SYSTEM -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.SOLAR_SYSTEM;
            case VERITY -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.VERITY;
            case ISHOWSPEED -> io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme.ISHOWSPEED;
            default -> null;
        };
    }

    public BedWarsMapSize next() {
        BedWarsMapSize[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static Optional<BedWarsMapSize> fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (norm) {
            case "1v1", "duel", "duels", "ruins", "2team", "1vs1" -> Optional.of(DUEL);
            case "lighthouse", "lh", "harbor", "coastal" -> Optional.of(LIGHTHOUSE);
            case "temple", "ziggurat", "jungle" -> Optional.of(TEMPLE);
            case "sakura", "cherry", "zen" -> Optional.of(SAKURA);
            case "small", "sm", "s", "dreamgrove" -> Optional.of(SMALL);
            case "medium", "med", "m", "normal", "default", "eastwood" -> Optional.of(MEDIUM);
            case "large", "lg", "l", "big", "aquarium" -> Optional.of(LARGE);
            case "orbital", "orbital_crucible", "earth", "shattered_earth", "crucible" -> Optional.of(ORBITAL_CRUCIBLE);
            case "heaven", "hell", "heaven_hell", "heaven_and_hell", "heavenhell" -> Optional.of(HEAVEN_HELL);
            case "solar", "solar_system", "planets", "sun", "space" -> Optional.of(SOLAR_SYSTEM);
            case "verity", "smiley", "verity_smiley" -> Optional.of(VERITY);
            case "ishowspeed", "speed", "cr7", "ronaldo", "soccer" -> Optional.of(ISHOWSPEED);
            default -> Optional.empty();
        };
    }
}
