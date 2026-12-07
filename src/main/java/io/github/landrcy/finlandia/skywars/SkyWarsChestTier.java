package io.github.landrcy.finlandia.skywars;

import net.minecraft.util.RandomSource;

/**
 * Internal (invisible to players) SkyWars chest quality tiers and their exact Starter vs. Main (Mid)
 * island probabilities:
 * <ul>
 *   <li><b>Starter Island Chests</b>: 80% Common, 10% Uncommon, 5% Rare, 4% Epic, 1% Legendary</li>
 *   <li><b>Main (Mid) Island Chests</b>: 0% Common, 50% Uncommon, 25% Rare, 18% Epic, 7% Legendary</li>
 * </ul>
 *
 * <p>Each chest rolls its tier ONCE at match start and keeps that same hidden tier across every restock.
 * Tier names are NEVER displayed to players in chest titles, holograms, chat, or HUD.
 */
public enum SkyWarsChestTier {
    COMMON(80, 0),
    UNCOMMON(10, 50),
    RARE(5, 25),
    EPIC(4, 18),
    LEGENDARY(1, 7);

    public static final int STARTER_TOTAL_WEIGHT = 100;
    public static final int MAIN_TOTAL_WEIGHT = 100;

    private final int starterWeight;
    private final int mainWeight;

    SkyWarsChestTier(int starterWeight, int mainWeight) {
        this.starterWeight = starterWeight;
        this.mainWeight = mainWeight;
    }

    public int getStarterWeight() {
        return starterWeight;
    }

    public int getMainWeight() {
        return mainWeight;
    }

    /**
     * Rolls a chest tier using exact integer percentage weights:
     * Starter: 80/10/5/4/1; Main (Mid): 0/50/25/18/7.
     */
    public static SkyWarsChestTier roll(RandomSource rng, boolean isMainChest) {
        int total = isMainChest ? MAIN_TOTAL_WEIGHT : STARTER_TOTAL_WEIGHT;
        int roll = rng.nextInt(total);
        int cumulative = 0;
        for (SkyWarsChestTier tier : values()) {
            cumulative += isMainChest ? tier.mainWeight : tier.starterWeight;
            if (roll < cumulative) {
                return tier;
            }
        }
        return isMainChest ? UNCOMMON : COMMON;
    }
}
