package io.github.landrcy.finlandia.pit;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Unlockable &amp; toggleable combat perks for standalone <b>The Pit</b> (up to 3 active simultaneously!).
 */
public enum PitPerk {
    GOLDEN_HEADS(
            "golden_heads",
            "Golden Heads",
            0,
            Items.GOLDEN_APPLE,
            "Kills grant an instant-use Golden Head (Regen II + Absorption II + Speed I)!"
    ),
    SAFETY_FIRST(
            "safety_first",
            "Safety First",
            120,
            Items.CHAINMAIL_HELMET,
            "Always spawn with an Unbreakable Chainmail Helmet!"
    ),
    VAMPIRE(
            "vampire",
            "Vampire",
            150,
            Items.FERMENTED_SPIDER_EYE,
            "Melee hits heal +1.5 HP and kills grant Regeneration I!"
    ),
    SPEEDSTER(
            "speedster",
            "Speedster",
            150,
            Items.SUGAR,
            "Scoring a kill grants Speed II for 8 seconds!"
    ),
    STRENGTH_CHAINING(
            "strength_chaining",
            "Strength-Chaining",
            200,
            Items.REDSTONE,
            "Kills grant Strength I (8s) for chaining multi-kills in the Pit!"
    ),
    GLADIATOR(
            "gladiator",
            "Gladiator",
            250,
            Items.SHIELD,
            "Gain Resistance I while fighting in the Sandy Pit near enemies!"
    );

    public static final int MAX_ACTIVE_PERKS = 3;

    private final String id;
    private final String displayName;
    private final int goldCost;
    private final Item icon;
    private final String description;

    PitPerk(String id, String displayName, int goldCost, Item icon, String description) {
        this.id = id;
        this.displayName = displayName;
        this.goldCost = goldCost;
        this.icon = icon;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getGoldCost() {
        return goldCost;
    }

    public Item getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }
}
