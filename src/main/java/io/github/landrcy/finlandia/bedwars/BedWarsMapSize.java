package io.github.landrcy.finlandia.bedwars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable arena sizes for Void Bed Wars.
 * Every size features spacious stone team islands, larger diamond/mid islands,
 * and a matching hollow {@link io.github.landrcy.finlandia.block.NothingBlock} border shell.
 */
public enum BedWarsMapSize {
    SMALL(
            "small",
            "Small",
            "Fast rush battles with roomy 17x19 islands & 2 Emerald gens",
            54,
            37,
            8,
            9,
            6,
            13,
            6,
            6,
            4,
            false,
            76,
            74,
            -24,
            48,
            -14,
            30,
            -24,
            36,
            8,
            13.0,
            11.0
    ),
    MEDIUM(
            "medium",
            "Medium",
            "Spacious classic arena with 21x23 islands, 35x35 Mid & 4 Emerald gens",
            72,
            50,
            10,
            11,
            7,
            17,
            7,
            7,
            5,
            true,
            98,
            96,
            -26,
            52,
            -16,
            34,
            -26,
            40,
            8,
            16.0,
            13.0
    ),
    LARGE(
            "large",
            "Large",
            "Massive tournament arena with 25x27 islands, 45x45 Mid & 4 Emerald gens",
            94,
            65,
            12,
            13,
            8,
            22,
            8,
            9,
            6,
            true,
            124,
            122,
            -28,
            56,
            -18,
            38,
            -28,
            44,
            8,
            19.0,
            15.0
    );

    public static final BedWarsMapSize DEFAULT = MEDIUM;

    private final String id;
    private final String displayName;
    private final String description;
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
            String description,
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
        this.description = description;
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

    public String getDescription() {
        return description;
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
            case "small", "sm", "s" -> Optional.of(SMALL);
            case "medium", "med", "m", "normal", "default" -> Optional.of(MEDIUM);
            case "large", "lg", "l", "big" -> Optional.of(LARGE);
            default -> Optional.empty();
        };
    }
}
