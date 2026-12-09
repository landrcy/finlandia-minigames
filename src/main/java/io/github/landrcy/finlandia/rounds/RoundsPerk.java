package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.network.RoundsCardOfferPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 26 roguelike Perk Cards for <b>ROUNDS</b>, spanning simple gear upgrades (Common/Uncommon)
 * and playstyle-warping stat cards with real trade-offs (Rare/Epic/Legendary).
 * <p>
 * Percentage stat bonuses stack <b>multiplicatively</b>! For example, {@link #TANK} gives
 * {@code ×1.50} (+50%) Max HP + Slowness I per stack, so 2 stacks give
 * {@code 1.50 × 1.50 = 2.25×} (+125% HP) and permanent Slowness II!
 */
public enum RoundsPerk {

    // --- COMMON: Simple Gear & Kit Upgrades ---
    ARMOR_FORGE(
            "armor_forge", "Armor Forge", Rarity.COMMON, Items.DIAMOND_CHESTPLATE,
            "Reinforce your defenses",
            List.of("Upgrades 2 armor pieces' rarity", "+1 Protection on upgraded armor"),
            List.of()
    ),
    BLADE_SMITH(
            "blade_smith", "Blade Smith", Rarity.COMMON, Items.DIAMOND_SWORD,
            "Sharper steel for duels",
            List.of("Upgrades Sword rarity (Iron→Dia→Neth)", "+1 Sharpness on your Sword"),
            List.of()
    ),
    FLETCHER_KIT(
            "fletcher_kit", "Fletcher's Kit", Rarity.COMMON, Items.BOW,
            "Heavier bowstring & fuller quiver",
            List.of("+1 Power on your Bow", "+4 Arrows every point"),
            List.of()
    ),
    AEGIS_SHIELD(
            "aegis_shield", "Aegis Shield", Rarity.COMMON, Items.SHIELD,
            "Block incoming strikes & arrows",
            List.of("Equips an unbreakable Shield", "Repeat stacks: +2 Armor Toughness"),
            List.of("Opponent receives a Wooden Axe")
    ),
    EXECUTIONER_AXE(
            "executioner_axe", "Executioner's Axe", Rarity.COMMON, Items.IRON_AXE,
            "Shatter enemy shields",
            List.of("Grants an unbreakable Axe", "Repeat stacks upgrade Axe rarity"),
            List.of()
    ),
    QUICK_ARROWS(
            "quick_arrows", "Quick Quiver", Rarity.COMMON, Items.ARROW,
            "Fast, relentless volleys",
            List.of("+6 Arrows every point", "+{15}% Arrow Speed"),
            List.of()
    ),

    // --- UNCOMMON: Tactical Utility & Combat Upgrades ---
    GOLDEN_SNACK(
            "golden_snack", "Golden Snack", Rarity.UNCOMMON, Items.GOLDEN_APPLE,
            "Mid-duel clutch healing",
            List.of("+1 Golden Apple every point"),
            List.of()
    ),
    WIND_BURST(
            "wind_burst", "Wind Burst", Rarity.UNCOMMON, Items.WIND_CHARGE,
            "Launch yourself or juggle foes",
            List.of("+4 Wind Charges every point"),
            List.of()
    ),
    FLAME_QUIVER(
            "flame_quiver", "Flame Quiver", Rarity.UNCOMMON, Items.BLAZE_POWDER,
            "Ignite foes from afar",
            List.of("Adds Flame to your Bow", "+2 Arrows every point"),
            List.of()
    ),
    KNOCKBACK_BLADE(
            "knockback_blade", "Knockback Blade", Rarity.UNCOMMON, Items.STICK,
            "Control spacing on every swing",
            List.of("+1 Knockback on your Sword", "+{15}% Knockback Resistance"),
            List.of()
    ),

    // --- RARE: Core Stat-Bending Roguelike Cards ---
    TANK(
            "tank", "TANK", Rarity.RARE, Items.NETHERITE_CHESTPLATE,
            "Unstoppable walking fortress",
            List.of("+{50}% Max HP (multiplicative!)", "2 stacks = +125% HP!"),
            List.of("Permanent Slowness +1 per stack")
    ),
    LONG_ARMS(
            "long_arms", "Long Arms", Rarity.RARE, Items.SPYGLASS,
            "Strike from far out of reach",
            List.of("+{35}% Attack Reach"),
            List.of("-{20}% Attack Damage")
    ),
    BERSERKER(
            "berserker", "Berserker", Rarity.RARE, Items.REDSTONE,
            "Relentless flurry of blows",
            List.of("+{30}% Attack Speed", "+{20}% Move Speed"),
            List.of("-{15}% Max HP")
    ),
    ACROBAT(
            "acrobat", "Acrobat", Rarity.RARE, Items.FEATHER,
            "Dance around every swing",
            List.of("+{30}% Move Speed", "Permanent Jump Boost +2"),
            List.of("-{10}% Attack Damage")
    ),
    FROSTBITE(
            "frostbite", "Frostbite", Rarity.RARE, Items.BLUE_ICE,
            "Chill foes on every strike",
            List.of("Hits inflict Slowness II (2.5s)", "+{10}% Attack Damage"),
            List.of("-{10}% Move Speed")
    ),
    THORNS_BARRIER(
            "thorns_barrier", "Thorns Barrier", Rarity.RARE, Items.CACTUS,
            "Punish every melee hit taken",
            List.of("Reflects {25}% melee damage taken", "+{15}% Max HP"),
            List.of("-{10}% Move Speed")
    ),
    LOW_GRAVITY(
            "low_gravity", "Moon Boots", Rarity.RARE, Items.PHANTOM_MEMBRANE,
            "Soar through aerial duels",
            List.of("-{40}% Gravity & +{20}% Jump", "+40% Safe Fall Distance"),
            List.of("-{10}% Knockback Resistance")
    ),

    // --- EPIC: High-Impact Playstyle Changers ---
    GLASS_CANNON(
            "glass_cannon", "Glass Cannon", Rarity.EPIC, Items.NETHERITE_SWORD,
            "Shred opponents in seconds",
            List.of("+{55}% Attack Damage"),
            List.of("-{30}% Max HP")
    ),
    JUGGERNAUT(
            "juggernaut", "Juggernaut", Rarity.EPIC, Items.ANVIL,
            "Immovable heavy bruiser",
            List.of("+{35}% Max HP", "+{40}% Knockback Resistance"),
            List.of("-{20}% Attack Speed")
    ),
    VAMPIRE(
            "vampire", "Vampire", Rarity.EPIC, Items.FERMENTED_SPIDER_EYE,
            "Drain life on every swing",
            List.of("Heal {25}% of melee damage dealt"),
            List.of("-{15}% Max HP")
    ),
    SNIPER(
            "sniper", "Sniper", Rarity.EPIC, Items.SPECTRAL_ARROW,
            "Deadly precision bow shots",
            List.of("+{60}% Bow Damage", "+{40}% Arrow Speed", "+3 Arrows"),
            List.of("-{25}% Melee Damage")
    ),
    SHADOW_STEP(
            "shadow_step", "Shadow Step", Rarity.EPIC, Items.ENDER_PEARL,
            "Teleport behind your rival",
            List.of("+1 Ender Pearl every point", "+{20}% Move Speed"),
            List.of("-{15}% Max HP")
    ),
    PYROMANCER(
            "pyromancer", "Pyromancer", Rarity.EPIC, Items.FIRE_CHARGE,
            "Set the arena ablaze",
            List.of("Fire Aspect II Sword & Flame Bow", "Permanent Fire Resistance"),
            List.of("-{10}% Max HP")
    ),

    // --- LEGENDARY: Game-Warping Build Definers ---
    TITAN(
            "titan", "TITAN", Rarity.LEGENDARY, Items.GOLDEN_CHESTPLATE,
            "Tower over the battlefield",
            List.of("+{35}% Body Size & +{25}% Reach", "+{45}% Max HP & +{25}% Damage"),
            List.of("-{20}% Move Speed", "-{15}% Attack Speed")
    ),
    TINY_DEMON(
            "tiny_demon", "Tiny Demon", Rarity.LEGENDARY, Items.NETHER_STAR,
            "Impossible to catch or hit",
            List.of("-{28}% Body Size (tiny hitbox!)", "+{35}% Move Speed & +{25}% Atk Speed"),
            List.of("-{25}% Max HP")
    ),
    CRITICAL_STRIKE(
            "critical_strike", "Critical Strike", Rarity.LEGENDARY, Items.AMETHYST_SHARD,
            "Explosive lucky crits",
            List.of("{25}% chance for 1.65× Crit Damage", "Stacks crit chance & multiplier!"),
            List.of("-{15}% Max HP")
    );

    public enum Rarity {
        COMMON("COMMON", 0xFF94A3B8, ChatFormatting.GRAY, 38),
        UNCOMMON("UNCOMMON", 0xFF34D399, ChatFormatting.GREEN, 28),
        RARE("RARE", 0xFF38BDF8, ChatFormatting.AQUA, 20),
        EPIC("EPIC", 0xFFC084FC, ChatFormatting.LIGHT_PURPLE, 10),
        LEGENDARY("LEGENDARY", 0xFFFBBF24, ChatFormatting.GOLD, 4);

        private final String label;
        private final int argbColor;
        private final ChatFormatting chatColor;
        private final int weight;

        Rarity(String label, int argbColor, ChatFormatting chatColor, int weight) {
            this.label = label;
            this.argbColor = argbColor;
            this.chatColor = chatColor;
            this.weight = weight;
        }

        public String getLabel() {
            return label;
        }

        public int getArgbColor() {
            return argbColor;
        }

        public ChatFormatting getChatColor() {
            return chatColor;
        }

        public int getWeight() {
            return weight;
        }
    }

    /**
     * Aggregated multiplicative & additive combat stats computed from a player's picked perks
     * and the match's {@code perkStrengthPercent}.
     */
    public record ComputedStats(
            double maxHealthMultiplier,
            double meleeDamageMultiplier,
            double bowDamageMultiplier,
            double arrowSpeedMultiplier,
            double attackSpeedMultiplier,
            double moveSpeedMultiplier,
            double reachMultiplier,
            double scaleMultiplier,
            double gravityMultiplier,
            double jumpMultiplier,
            double safeFallMultiplier,
            double knockbackResistance,
            double armorToughnessBonus,
            int slownessLevels,
            int jumpBoostLevels,
            boolean fireResistance,
            double lifestealFraction,
            double thornsFraction,
            double critChance,
            double critMultiplier,
            int frostbiteStacks,
            int bonusArrows,
            int goldenApples,
            int windCharges,
            int enderPearls,
            int swordUpgradeStacks,
            int bowPowerStacks,
            boolean bowFlame,
            int swordKnockbackStacks,
            boolean swordFireAspect,
            int axeStacks,
            int shieldStacks,
            int armorForgeStacks
    ) {
        public double effectiveMaxHealth() {
            return Math.max(4.0, Math.min(200.0, 20.0 * maxHealthMultiplier));
        }

        public double effectiveReach() {
            return Math.max(1.5, Math.min(8.0, 3.0 * reachMultiplier));
        }

        public double effectiveScale() {
            return Math.max(0.45, Math.min(2.2, scaleMultiplier));
        }

        public double effectiveGravity() {
            return Math.max(0.025, Math.min(0.16, 0.08 * gravityMultiplier));
        }
    }

    private final String id;
    private final String displayName;
    private final Rarity rarity;
    private final Item icon;
    private final String tagline;
    private final List<String> rawBuffs;
    private final List<String> rawTradeoffs;

    RoundsPerk(
            String id,
            String displayName,
            Rarity rarity,
            Item icon,
            String tagline,
            List<String> rawBuffs,
            List<String> rawTradeoffs
    ) {
        this.id = id;
        this.displayName = displayName;
        this.rarity = rarity;
        this.icon = icon;
        this.tagline = tagline;
        this.rawBuffs = rawBuffs;
        this.rawTradeoffs = rawTradeoffs;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public Item getIcon() {
        return icon;
    }

    public String getTagline() {
        return tagline;
    }

    public RoundsCardOfferPayload.CardEntry toCardEntry(int perkStrengthPercent) {
        double s = perkStrengthPercent / 100.0;
        List<String> buffs = rawBuffs.stream().map(line -> scaleLine(line, s)).toList();
        List<String> tradeoffs = rawTradeoffs.stream().map(line -> scaleLine(line, s)).toList();
        String itemId = BuiltInRegistries.ITEM.getKey(icon).toString();
        return new RoundsCardOfferPayload.CardEntry(
                id, displayName, rarity.getLabel(), rarity.getArgbColor(),
                itemId, tagline, buffs, tradeoffs
        );
    }

    private static String scaleLine(String raw, double s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < raw.length()) {
            int open = raw.indexOf('{', i);
            if (open < 0) {
                out.append(raw.substring(i));
                break;
            }
            int close = raw.indexOf('}', open + 1);
            if (close < 0) {
                out.append(raw.substring(i));
                break;
            }
            out.append(raw, i, open);
            try {
                int base = Integer.parseInt(raw.substring(open + 1, close));
                int scaled = Math.max(1, (int) Math.round(base * s));
                out.append(scaled);
            } catch (NumberFormatException ignored) {
                out.append(raw, open, close + 1);
            }
            i = close + 1;
        }
        return out.toString();
    }

    /**
     * Draws {@code count} distinct perk cards weighted by rarity (never offering duplicate cards
     * within the same draft screen).
     */
    public static List<RoundsPerk> rollDistinctCards(int count, Random rng) {
        List<RoundsPerk> pool = new ArrayList<>(List.of(values()));
        List<RoundsPerk> picked = new ArrayList<>(Math.min(count, pool.size()));
        for (int k = 0; k < count && !pool.isEmpty(); k++) {
            int totalWeight = 0;
            for (RoundsPerk p : pool) {
                totalWeight += p.rarity.getWeight();
            }
            int roll = rng.nextInt(Math.max(1, totalWeight));
            int acc = 0;
            RoundsPerk chosen = pool.get(0);
            for (RoundsPerk p : pool) {
                acc += p.rarity.getWeight();
                if (roll < acc) {
                    chosen = p;
                    break;
                }
            }
            picked.add(chosen);
            pool.remove(chosen);
        }
        return picked;
    }

    /**
     * Computes exact multiplicative &amp; stacking stats from all picked perk cards.
     * <p>
     * Example: {@code TANK ×1} at 100% strength = {@code 1.50×} Max HP (+50%) &amp; Slowness I;
     * {@code TANK ×2} = {@code 1.50 × 1.50 = 2.25×} Max HP (+125%) &amp; Slowness II!
     */
    public static ComputedStats computeStats(Map<RoundsPerk, Integer> picked, int perkStrengthPercent) {
        double s = Math.max(0.25, Math.min(3.0, perkStrengthPercent / 100.0));

        double maxHp = 1.0;
        double meleeDmg = 1.0;
        double bowDmg = 1.0;
        double arrowSpeed = 1.0;
        double atkSpeed = 1.0;
        double moveSpeed = 1.0;
        double reach = 1.0;
        double scale = 1.0;
        double gravity = 1.0;
        double jump = 1.0;
        double safeFall = 1.0;
        double kbRes = 0.0;
        double toughness = 0.0;

        int slowness = 0;
        int jumpBoost = 0;
        boolean fireRes = false;
        double lifesteal = 0.0;
        double thorns = 0.0;
        double critChance = 0.0;
        double critMult = 1.0;
        int frostbite = 0;

        int bonusArrows = 0;
        int gapples = 0;
        int windCharges = 0;
        int pearls = 0;
        int swordUpgrades = 0;
        int bowPower = 0;
        boolean bowFlame = false;
        int swordKb = 0;
        boolean swordFire = false;
        int axeStacks = 0;
        int shieldStacks = 0;
        int armorForge = 0;

        for (var entry : picked.entrySet()) {
            RoundsPerk perk = entry.getKey();
            int stacks = entry.getValue() != null ? entry.getValue() : 0;
            if (stacks <= 0) continue;

            for (int n = 0; n < stacks; n++) {
                switch (perk) {
                    case ARMOR_FORGE -> armorForge++;
                    case BLADE_SMITH -> swordUpgrades++;
                    case FLETCHER_KIT -> {
                        bowPower++;
                        bonusArrows += 4;
                    }
                    case AEGIS_SHIELD -> {
                        shieldStacks++;
                        if (shieldStacks >= 2) {
                            toughness += 2.0 * s;
                        }
                    }
                    case EXECUTIONER_AXE -> axeStacks++;
                    case QUICK_ARROWS -> {
                        bonusArrows += 6;
                        arrowSpeed *= (1.0 + 0.15 * s);
                    }
                    case GOLDEN_SNACK -> gapples++;
                    case WIND_BURST -> windCharges += 4;
                    case FLAME_QUIVER -> {
                        bowFlame = true;
                        bonusArrows += 2;
                    }
                    case KNOCKBACK_BLADE -> {
                        swordKb++;
                        kbRes += 0.15 * s;
                    }
                    case TANK -> {
                        maxHp *= (1.0 + 0.50 * s);
                        slowness++;
                    }
                    case LONG_ARMS -> {
                        reach *= (1.0 + 0.35 * s);
                        meleeDmg *= clampFactor(1.0 - 0.20 * s);
                    }
                    case BERSERKER -> {
                        atkSpeed *= (1.0 + 0.30 * s);
                        moveSpeed *= (1.0 + 0.20 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case ACROBAT -> {
                        moveSpeed *= (1.0 + 0.30 * s);
                        jumpBoost += 2;
                        meleeDmg *= clampFactor(1.0 - 0.10 * s);
                    }
                    case FROSTBITE -> {
                        frostbite++;
                        meleeDmg *= (1.0 + 0.10 * s);
                        moveSpeed *= clampFactor(1.0 - 0.10 * s);
                    }
                    case THORNS_BARRIER -> {
                        thorns += 0.25 * s;
                        maxHp *= (1.0 + 0.15 * s);
                        moveSpeed *= clampFactor(1.0 - 0.10 * s);
                    }
                    case LOW_GRAVITY -> {
                        gravity *= clampFactor(1.0 - 0.40 * s);
                        jump *= (1.0 + 0.20 * s);
                        safeFall *= (1.0 + 0.40 * s);
                        kbRes -= 0.10 * s;
                    }
                    case GLASS_CANNON -> {
                        meleeDmg *= (1.0 + 0.55 * s);
                        bowDmg *= (1.0 + 0.55 * s);
                        maxHp *= clampFactor(1.0 - 0.30 * s);
                    }
                    case JUGGERNAUT -> {
                        maxHp *= (1.0 + 0.35 * s);
                        kbRes += 0.40 * s;
                        atkSpeed *= clampFactor(1.0 - 0.20 * s);
                    }
                    case VAMPIRE -> {
                        lifesteal += 0.25 * s;
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case SNIPER -> {
                        bowDmg *= (1.0 + 0.60 * s);
                        arrowSpeed *= (1.0 + 0.40 * s);
                        bonusArrows += 3;
                        meleeDmg *= clampFactor(1.0 - 0.25 * s);
                    }
                    case SHADOW_STEP -> {
                        pearls++;
                        moveSpeed *= (1.0 + 0.20 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case PYROMANCER -> {
                        swordFire = true;
                        bowFlame = true;
                        fireRes = true;
                        maxHp *= clampFactor(1.0 - 0.10 * s);
                    }
                    case TITAN -> {
                        scale *= (1.0 + 0.35 * s);
                        reach *= (1.0 + 0.25 * s);
                        maxHp *= (1.0 + 0.45 * s);
                        meleeDmg *= (1.0 + 0.25 * s);
                        moveSpeed *= clampFactor(1.0 - 0.20 * s);
                        atkSpeed *= clampFactor(1.0 - 0.15 * s);
                    }
                    case TINY_DEMON -> {
                        scale *= clampFactor(1.0 - 0.28 * s);
                        moveSpeed *= (1.0 + 0.35 * s);
                        atkSpeed *= (1.0 + 0.25 * s);
                        maxHp *= clampFactor(1.0 - 0.25 * s);
                    }
                    case CRITICAL_STRIKE -> {
                        critChance = Math.min(0.85, critChance + 0.25 * s);
                        critMult = (critMult <= 1.0) ? (1.0 + 0.65 * s) : (critMult + 0.35 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                }
            }
        }

        return new ComputedStats(
                maxHp, meleeDmg, bowDmg, arrowSpeed, atkSpeed, moveSpeed,
                reach, scale, gravity, jump, safeFall,
                Math.max(0.0, Math.min(1.0, kbRes)),
                toughness,
                slowness, jumpBoost, fireRes,
                Math.min(1.0, lifesteal),
                Math.min(0.80, thorns),
                critChance, critMult, frostbite,
                bonusArrows, gapples, windCharges, pearls,
                swordUpgrades, bowPower, bowFlame, swordKb, swordFire,
                axeStacks, shieldStacks, armorForge
        );
    }

    private static double clampFactor(double f) {
        return Math.max(0.35, f);
    }
}
