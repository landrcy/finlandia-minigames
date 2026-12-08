package io.github.landrcy.finlandia.skywars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable 3-scale custom <b>SkyWars</b> maps faithfully ported from the Finlandia Map Gallery:
 * <ul>
 *   <li>{@link #SMALL} — <b>Cherry Shrine</b> (24-block fast-rush octagon, Pagoda Mid &amp; Koi Moat)</li>
 *   <li>{@link #MEDIUM} — <b>Frostspire</b> (35-block balanced Glacier Citadel, 4 Blue-Ice Spires &amp; Snow Pine crags)</li>
 *   <li>{@link #LARGE} — <b>Magma Forge</b> (46-block epic Volcanic Foundry Dome, 4 sub-islands &amp; Basalt crags)</li>
 * </ul>
 * Every size features 8 Starter Islands (3 chests each = 24 starter chests) + 8 Mid Chests = 32 total chests!
 */
public enum SkyWarsMapSize {
    SMALL(
            "small",
            "Small",
            "Cherry Shrine",
            "Fast-rush 24-block octagon! Sweeping Pagoda Mid, Koi Moat, 4 Torii Gates & Cherry starter islets",
            24,
            11,
            2,
            "8-block quick rush"
    ),
    MEDIUM(
            "medium",
            "Medium",
            "Frostspire",
            "Balanced 35-block glacier citadel! 4 soaring Blue-Ice spires, void waterfalls & Snow Pine crags",
            35,
            15,
            3,
            "14-block balanced rush"
    ),
    LARGE(
            "large",
            "Large",
            "Magma Forge",
            "Epic 46-block volcanic crucible! Arched Foundry Dome, lava falls, 4 sub-islands & Volcanic crags",
            46,
            19,
            4,
            "20-block epic scale"
    );

    public static final SkyWarsMapSize DEFAULT = MEDIUM;

    private final String id;
    private final String displayName;
    private final String mapName;
    private final String description;
    private final int starterDist;
    private final int midRadius;
    private final int starterYOffset;
    private final String rushTag;

    SkyWarsMapSize(
            String id,
            String displayName,
            String mapName,
            String description,
            int starterDist,
            int midRadius,
            int starterYOffset,
            String rushTag
    ) {
        this.id = id;
        this.displayName = displayName;
        this.mapName = mapName;
        this.description = description;
        this.starterDist = starterDist;
        this.midRadius = midRadius;
        this.starterYOffset = starterYOffset;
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

    public int getStarterDist() {
        return starterDist;
    }

    public int getMidRadius() {
        return midRadius;
    }

    public int getStarterYOffset() {
        return starterYOffset;
    }

    public String getRushTag() {
        return rushTag;
    }

    public int getStarterY() {
        return SkyWarsArenaBuilder.MAIN_ISLAND_Y + starterYOffset;
    }

    public int getCageFloorY() {
        return getStarterY() + 6;
    }

    public static Optional<SkyWarsMapSize> fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case "small", "sm", "s", "cherry", "shrine", "cherry_shrine", "cherryshrine" -> Optional.of(SMALL);
            case "medium", "med", "m", "normal", "default", "frostspire", "frost", "ice", "glacier" -> Optional.of(MEDIUM);
            case "large", "lg", "l", "big", "magma", "forge", "magma_forge", "magmaforge", "volcano" -> Optional.of(LARGE);
            default -> Optional.empty();
        };
    }
}
