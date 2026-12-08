package io.github.landrcy.finlandia.advancementhunt;

import java.util.Locale;
import java.util.Optional;

/**
 * Difficulty tier filter for <b>Advancement Hunters</b>.
 */
public enum AdvancementDifficultyFilter {
    EASY("easy", "Easy", "Quick early-game advancements (1–4 min each)"),
    NORMAL("normal", "Normal (Easy + Mid)", "Balanced early & mid-game advancements"),
    HARD("hard", "Hard (Mid + Late)", "Challenging mid & late-game advancements"),
    CHALLENGE("challenge", "Challenges Only", "High-skill epic & challenge advancements"),
    ALL("all", "Everything (All 121)", "Every obtainable advancement including mega grinds!");

    private final String id;
    private final String displayName;
    private final String description;

    AdvancementDifficultyFilter(String id, String displayName, String description) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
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

    public AdvancementDifficultyFilter next() {
        AdvancementDifficultyFilter[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static Optional<AdvancementDifficultyFilter> fromName(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return switch (s) {
            case "easy", "beginner", "fast" -> Optional.of(EASY);
            case "normal", "medium", "standard" -> Optional.of(NORMAL);
            case "hard", "expert" -> Optional.of(HARD);
            case "challenge", "challenges", "challenges_only" -> Optional.of(CHALLENGE);
            case "all", "everything", "any" -> Optional.of(ALL);
            default -> Optional.empty();
        };
    }
}
