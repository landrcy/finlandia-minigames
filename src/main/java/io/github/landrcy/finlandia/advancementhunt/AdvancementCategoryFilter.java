package io.github.landrcy.finlandia.advancementhunt;

import java.util.Locale;
import java.util.Optional;

/**
 * Category/tab filter for <b>Advancement Hunters</b>.
 */
public enum AdvancementCategoryFilter {
    ALL_TABS("all", "All Categories", null),
    STORY("story", "Minecraft (Story)", "story/"),
    ADVENTURE("adventure", "Adventure", "adventure/"),
    HUSBANDRY("husbandry", "Husbandry", "husbandry/"),
    NETHER("nether", "Nether", "nether/"),
    END("end", "The End", "end/");

    private final String id;
    private final String displayName;
    private final String pathPrefix;

    AdvancementCategoryFilter(String id, String displayName, String pathPrefix) {
        this.id = id;
        this.displayName = displayName;
        this.pathPrefix = pathPrefix;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean matchesPath(String path) {
        if (pathPrefix == null) {
            return true;
        }
        return path != null && path.startsWith(pathPrefix);
    }

    public AdvancementCategoryFilter next() {
        AdvancementCategoryFilter[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static Optional<AdvancementCategoryFilter> fromName(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return switch (s) {
            case "all", "all_tabs", "any" -> Optional.of(ALL_TABS);
            case "story", "minecraft" -> Optional.of(STORY);
            case "adventure", "adv" -> Optional.of(ADVENTURE);
            case "husbandry", "farm", "animals" -> Optional.of(HUSBANDRY);
            case "nether" -> Optional.of(NETHER);
            case "end", "the_end" -> Optional.of(END);
            default -> Optional.empty();
        };
    }
}
