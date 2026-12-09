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
            "Kills instantly pop a Golden Head for healing, shield, and speed."
    ),
    SAFETY_FIRST(
            "safety_first",
            "Safety First",
            120,
            Items.CHAINMAIL_HELMET,
            "Always spawn wearing a Chainmail Helmet."
    ),
    VAMPIRE(
            "vampire",
            "Vampire",
            150,
            Items.FERMENTED_SPIDER_EYE,
            "Melee hits heal you and kills grant Regeneration."
    ),
    SPEEDSTER(
            "speedster",
            "Speedster",
            150,
            Items.SUGAR,
            "Scoring a kill grants a burst of Speed."
    ),
    STRENGTH_CHAINING(
            "strength_chaining",
            "Strength-Chaining",
            200,
            Items.REDSTONE,
            "Kills grant Strength for chaining multi-kills."
    ),
    GLADIATOR(
            "gladiator",
            "Gladiator",
            250,
            Items.SHIELD,
            "Gain Resistance while fighting near enemies in the Pit."
    ),
    BOUNTY_HUNTER(
            "bounty_hunter",
            "Bounty Hunter",
            180,
            Items.GOLD_INGOT,
            "Earn bonus Gold on every kill and bigger bounty payouts."
    ),
    TRICKLE_DOWN(
            "trickle_down",
            "Trickle-Down",
            160,
            Items.EMERALD,
            "Earn bonus XP on kills to level up faster."
    ),
    ENDLESS_QUIVER(
            "endless_quiver",
            "Endless Quiver",
            120,
            Items.ARROW,
            "Landing bow shots replenishes your arrows."
    ),
    FIRST_STRIKE(
            "first_strike",
            "First Strike",
            220,
            Items.IRON_SWORD,
            "Your opening strike on a fresh foe hits harder and speeds you up."
    ),
    DIRTY(
            "dirty",
            "Dirty",
            240,
            Items.PODZOL,
            "Scoring a kill briefly grants heavy Resistance against cleanups."
    ),
    FIREPROOF(
            "fireproof",
            "Fireproof",
            140,
            Items.MAGMA_CREAM,
            "Permanent Fire Resistance against the Lava Ravines."
    ),
    JUGGERNAUT(
            "juggernaut",
            "Juggernaut",
            300,
            Items.GOLDEN_CHESTPLATE,
            "Boosts your maximum health while fighting in the Pit."
    ),
    OVERHEAL(
            "overheal",
            "Overheal",
            260,
            Items.GLISTERING_MELON_SLICE,
            "Golden Heads and Golden Apples grant a stronger shield."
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
