package io.github.landrcy.finlandia.advancementhunt;

import java.util.Locale;
import java.util.Optional;

/**
 * Dimension pool filter for <b>Advancement Hunters</b>.
 */
public enum AdvancementDimensionFilter {
    OVERWORLD_ONLY("overworld", "Overworld Only", 1, "Only Overworld advancements (fast & accessible!)"),
    OVERWORLD_AND_NETHER("nether", "Overworld + Nether", 2, "Includes Overworld & Nether advancements"),
    ALL_DIMENSIONS("all", "All Dimensions", 3, "Full Minecraft: Overworld, Nether & The End!");

    private final String id;
    private final String displayName;
    private final int maxDimTier;
    private final String description;

    AdvancementDimensionFilter(String id, String displayName, int maxDimTier, String description) {
        this.id = id;
        this.displayName = displayName;
        this.maxDimTier = maxDimTier;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMaxDimTier() {
        return maxDimTier;
    }

    public String getDescription() {
        return description;
    }

    public AdvancementDimensionFilter next() {
        AdvancementDimensionFilter[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static Optional<AdvancementDimensionFilter> fromName(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return switch (s) {
            case "overworld", "ow", "overworld_only" -> Optional.of(OVERWORLD_ONLY);
            case "nether", "ow_nether", "overworld_nether", "overworld_and_nether" -> Optional.of(OVERWORLD_AND_NETHER);
            case "all", "end", "all_dimensions", "full" -> Optional.of(ALL_DIMENSIONS);
            default -> Optional.empty();
        };
    }
}
