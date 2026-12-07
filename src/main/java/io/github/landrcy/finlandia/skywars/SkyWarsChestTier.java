package io.github.landrcy.finlandia.skywars;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * The 5 SkyWars chest rarity tiers and their exact Starter vs. Main (Mid) island drop odds:
 * <ul>
 *   <li><b>Starter Island Chests</b>: 80% Common, 10% Uncommon, 5% Rare, 4% Epic, 1% Legendary</li>
 *   <li><b>Main (Mid) Island Chests</b>: 0% Common, 50% Uncommon, 25% Rare, 18% Epic, 7% Legendary</li>
 * </ul>
 */
public enum SkyWarsChestTier {
    COMMON("Common", ChatFormatting.GRAY, false, 80, 0),
    UNCOMMON("Uncommon", ChatFormatting.GREEN, false, 10, 50),
    RARE("Rare", ChatFormatting.AQUA, true, 5, 25),
    EPIC("Epic", ChatFormatting.LIGHT_PURPLE, true, 4, 18),
    LEGENDARY("Legendary", ChatFormatting.GOLD, true, 1, 7);

    public static final int STARTER_TOTAL_WEIGHT = 100;
    public static final int MAIN_TOTAL_WEIGHT = 100;

    private final String displayName;
    private final ChatFormatting color;
    private final boolean bold;
    private final int starterWeight;
    private final int mainWeight;

    SkyWarsChestTier(String displayName, ChatFormatting color, boolean bold, int starterWeight, int mainWeight) {
        this.displayName = displayName;
        this.color = color;
        this.bold = bold;
        this.starterWeight = starterWeight;
        this.mainWeight = mainWeight;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public int getStarterWeight() {
        return starterWeight;
    }

    public int getMainWeight() {
        return mainWeight;
    }

    public Component createChestTitle() {
        String label = this == LEGENDARY ? "★ LEGENDARY CHEST ★" : (displayName + " Chest");
        return Component.literal(label).withStyle(s -> s.withItalic(false).withColor(color).withBold(bold));
    }

    public Component createHologramText(boolean isMainChest) {
        String prefix = this == LEGENDARY ? "★ " : "";
        String suffix = this == LEGENDARY ? " ★" : "";
        String sub = isMainChest ? "Mid Island Chest" : "Starter Chest";
        return Component.literal(prefix + displayName.toUpperCase() + suffix)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(bold))
                .append(Component.literal("\n"))
                .append(Component.literal(sub).withStyle(ChatFormatting.DARK_GRAY));
    }

    /**
     * Rolls a chest rarity tier using exact integer percentage weights:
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
