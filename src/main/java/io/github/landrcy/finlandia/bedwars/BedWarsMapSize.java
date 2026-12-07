package io.github.landrcy.finlandia.bedwars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable real Hypixel Bed Wars maps across 1v1 Duel, Small, Medium, and Large scales:
 * <ul>
 *   <li>{@link #DUEL} — <b>Ruins</b> (2-team 1v1 duel! Red vs Blue stone ruins, 2 Diamond &amp; 2 Emerald gens)</li>
 *   <li>{@link #SMALL} — <b>Dreamgrove</b> (fast-rush enchanted forest &amp; diagonal stone terraces)</li>
 *   <li>{@link #MEDIUM} — <b>Eastwood</b> (iconic timber-canyon bridges &amp; fortified mesa Mid)</li>
 *   <li>{@link #LARGE} — <b>Aquarium</b> (grand glass fish-tank centerpiece &amp; coral sea-bridges)</li>
 * </ul>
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
        return this == DUEL;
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

    public BedWarsMapSize next() {
        BedWarsMapSize[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static Optional<BedWarsMapSize> fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case "1v1", "duel", "duels", "ruins", "2team", "1vs1" -> Optional.of(DUEL);
            case "small", "sm", "s", "dreamgrove" -> Optional.of(SMALL);
            case "medium", "med", "m", "normal", "default", "eastwood" -> Optional.of(MEDIUM);
            case "large", "lg", "l", "big", "aquarium" -> Optional.of(LARGE);
            default -> Optional.empty();
        };
    }
}
