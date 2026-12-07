package io.github.landrcy.finlandia.bedwars;

import java.util.Locale;
import java.util.Optional;

/**
 * Configurable Bed Wars team-structure gamemodes spanning both 2-team duel/clash formats
 * ({@code 1v1}, {@code 2v2}, {@code 3v3}, {@code 4v4} on Ruins) and 4-team classic formats
 * ({@code 1v1v1v1}, {@code 2v2v2v2}, {@code 3v3v3v3}, {@code 4v4v4v4} on Dreamgrove, Eastwood, Aquarium).
 */
public enum BedWarsGameMode {
    MODE_1V1("1v1", "1v1", 2, 1, "Pure 1v1 Duel on Ruins (Red vs Blue)"),
    MODE_2V2("2v2", "2v2", 2, 2, "2v2 Duo Clash on Ruins (Red vs Blue)"),
    MODE_3V3("3v3", "3v3", 2, 3, "3v3 Squad Clash on Ruins (Red vs Blue)"),
    MODE_4V4("4v4", "4v4", 2, 4, "4v4 Team Clash on Ruins (Red vs Blue)"),
    MODE_1V1V1V1("1v1v1v1", "1v1v1v1", 4, 1, "4-Way Solo Free-For-All (1 player per team)"),
    MODE_2V2V2V2("2v2v2v2", "2v2v2v2", 4, 2, "4-Team Doubles (2 players per team)"),
    MODE_3V3V3V3("3v3v3v3", "3v3v3v3", 4, 3, "4-Team Trios (3 players per team)"),
    MODE_4V4V4V4("4v4v4v4", "4v4v4v4", 4, 4, "Classic 4-Team Squads (4 players per team)");

    public static final BedWarsGameMode DEFAULT = MODE_4V4V4V4;

    private final String id;
    private final String displayName;
    private final int teamCount;
    private final int playersPerTeam;
    private final String description;

    BedWarsGameMode(String id, String displayName, int teamCount, int playersPerTeam, String description) {
        this.id = id;
        this.displayName = displayName;
        this.teamCount = teamCount;
        this.playersPerTeam = playersPerTeam;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTeamCount() {
        return teamCount;
    }

    public int getPlayersPerTeam() {
        return playersPerTeam;
    }

    public int getMaxPlayers() {
        return teamCount * playersPerTeam;
    }

    public boolean isTwoTeam() {
        return teamCount == 2;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Converts this mode to the equivalent team-count mode while keeping {@link #playersPerTeam}
     * (for example, {@code 2v2v2v2} <-> {@code 2v2} when switching between 4-team maps and Ruins).
     */
    public BedWarsGameMode withTeamCount(int targetTeams) {
        if (this.teamCount == targetTeams) {
            return this;
        }
        return switch (targetTeams == 2 ? playersPerTeam : -playersPerTeam) {
            case 1 -> MODE_1V1;
            case 2 -> MODE_2V2;
            case 3 -> MODE_3V3;
            case 4 -> MODE_4V4;
            case -1 -> MODE_1V1V1V1;
            case -2 -> MODE_2V2V2V2;
            case -3 -> MODE_3V3V3V3;
            default -> MODE_4V4V4V4;
        };
    }

    public static Optional<BedWarsGameMode> fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case "1v1", "duel", "1vs1" -> Optional.of(MODE_1V1);
            case "2v2", "2vs2" -> Optional.of(MODE_2V2);
            case "3v3", "3vs3" -> Optional.of(MODE_3V3);
            case "4v4", "4vs4" -> Optional.of(MODE_4V4);
            case "1v1v1v1", "1s", "solo", "solos", "ffa" -> Optional.of(MODE_1V1V1V1);
            case "2v2v2v2", "2s", "doubles", "duos" -> Optional.of(MODE_2V2V2V2);
            case "3v3v3v3", "3s", "trios", "threes" -> Optional.of(MODE_3V3V3V3);
            case "4v4v4v4", "4s", "fours", "squads", "default" -> Optional.of(MODE_4V4V4V4);
            default -> Optional.empty();
        };
    }
}
