package io.github.landrcy.finlandia.rounds;

/**
 * Customizable pre-game settings for <b>ROUNDS</b> (game length, points per round, perks per draft,
 * card choices offered, perk strength multiplier, draft mode, opening perk, and timer).
 */
public final class RoundsSettings {

    public enum DraftMode {
        BOTH_PLAYERS("Both Players"),
        LOSER_ONLY("Round Loser Only");

        private final String displayName;

        DraftMode(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public DraftMode next() {
            return this == BOTH_PLAYERS ? LOSER_ONLY : BOTH_PLAYERS;
        }
    }

    public static final int[] ROUNDS_TO_WIN_OPTIONS = {3, 5, 7, 10};
    public static final int[] POINTS_PER_ROUND_OPTIONS = {1, 2, 3};
    public static final int[] PERKS_PER_DRAFT_OPTIONS = {1, 2, 3};
    public static final int[] CARDS_OFFERED_OPTIONS = {2, 3, 4, 5};
    public static final int[] PERK_STRENGTH_OPTIONS = {50, 75, 100, 125, 150, 200};
    public static final int[] DRAFT_SECONDS_OPTIONS = {0, 15, 20, 30, 45};

    private int roundsToWin = 5;
    private int pointsPerRound = 2;
    private int perksPerDraft = 1;
    private int cardsOffered = 3;
    private int perkStrengthPercent = 100;
    private DraftMode draftMode = DraftMode.LOSER_ONLY;
    private boolean openingPerk = true;
    private int draftSeconds = 0; // 0 = Unlimited (always wait until picked!)

    public void resetDefaults() {
        this.roundsToWin = 5;
        this.pointsPerRound = 2;
        this.perksPerDraft = 1;
        this.cardsOffered = 3;
        this.perkStrengthPercent = 100;
        this.draftMode = DraftMode.LOSER_ONLY;
        this.openingPerk = true;
        this.draftSeconds = 0;
    }

    public int getRoundsToWin() {
        return roundsToWin;
    }

    public void setRoundsToWin(int roundsToWin) {
        this.roundsToWin = Math.max(1, Math.min(20, roundsToWin));
    }

    public void cycleRoundsToWin() {
        this.roundsToWin = cycle(ROUNDS_TO_WIN_OPTIONS, this.roundsToWin);
    }

    public int getPointsPerRound() {
        return pointsPerRound;
    }

    public void setPointsPerRound(int pointsPerRound) {
        this.pointsPerRound = Math.max(1, Math.min(5, pointsPerRound));
    }

    public void cyclePointsPerRound() {
        this.pointsPerRound = cycle(POINTS_PER_ROUND_OPTIONS, this.pointsPerRound);
    }

    public int getPerksPerDraft() {
        return perksPerDraft;
    }

    public void setPerksPerDraft(int perksPerDraft) {
        this.perksPerDraft = Math.max(1, Math.min(5, perksPerDraft));
    }

    public void cyclePerksPerDraft() {
        this.perksPerDraft = cycle(PERKS_PER_DRAFT_OPTIONS, this.perksPerDraft);
    }

    public int getCardsOffered() {
        return cardsOffered;
    }

    public void setCardsOffered(int cardsOffered) {
        this.cardsOffered = Math.max(2, Math.min(5, cardsOffered));
    }

    public void cycleCardsOffered() {
        this.cardsOffered = cycle(CARDS_OFFERED_OPTIONS, this.cardsOffered);
    }

    public int getPerkStrengthPercent() {
        return perkStrengthPercent;
    }

    public double getStrengthScale() {
        return perkStrengthPercent / 100.0;
    }

    public void setPerkStrengthPercent(int perkStrengthPercent) {
        this.perkStrengthPercent = Math.max(25, Math.min(300, perkStrengthPercent));
    }

    public void cyclePerkStrength() {
        this.perkStrengthPercent = cycle(PERK_STRENGTH_OPTIONS, this.perkStrengthPercent);
    }

    public DraftMode getDraftMode() {
        return draftMode;
    }

    public void setDraftMode(DraftMode draftMode) {
        this.draftMode = draftMode != null ? draftMode : DraftMode.LOSER_ONLY;
    }

    public void cycleDraftMode() {
        this.draftMode = this.draftMode.next();
    }

    public boolean isOpeningPerk() {
        return openingPerk;
    }

    public void setOpeningPerk(boolean openingPerk) {
        this.openingPerk = openingPerk;
    }

    public void toggleOpeningPerk() {
        this.openingPerk = !this.openingPerk;
    }

    public int getDraftSeconds() {
        return draftSeconds;
    }

    public String getDraftTimerLabel() {
        return draftSeconds <= 0 ? "Unlimited" : (draftSeconds + "s");
    }

    public void setDraftSeconds(int draftSeconds) {
        this.draftSeconds = draftSeconds <= 0 ? 0 : Math.max(5, Math.min(90, draftSeconds));
    }

    public void cycleDraftSeconds() {
        this.draftSeconds = cycle(DRAFT_SECONDS_OPTIONS, this.draftSeconds);
    }

    private static int cycle(int[] options, int current) {
        for (int i = 0; i < options.length; i++) {
            if (options[i] == current) {
                return options[(i + 1) % options.length];
            }
        }
        return options[0];
    }
}
