package io.github.landrcy.finlandia.manhunt;

import java.util.Locale;
import java.util.Optional;

/**
 * Role preference / assignment for <b>Manhunt</b>.
 */
public enum ManhuntRole {
    AUTO("auto", "Auto-Assign"),
    RUNNER("runner", "Runner"),
    HUNTER("hunter", "Hunter");

    private final String id;
    private final String displayName;

    ManhuntRole(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ManhuntRole next() {
        ManhuntRole[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static Optional<ManhuntRole> fromName(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return switch (s) {
            case "auto", "random", "any" -> Optional.of(AUTO);
            case "runner", "speedrunner", "run" -> Optional.of(RUNNER);
            case "hunter", "chaser", "hunt" -> Optional.of(HUNTER);
            default -> Optional.empty();
        };
    }
}
