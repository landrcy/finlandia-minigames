package io.github.landrcy.finlandia.classtrees;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * All <b>35 Kits</b> across the 5 Class Trees (7 kits per class: 1 Tier-1 Starter → 2 Tier-2 Branches [3 kills]
 * → 4 Tier-3 Final Evolutions [10 kills]).
 * <p>
 * Every kit uses authentic vanilla-style 16×16 pixel-density custom models ({@code customModelId})
 * paired with balanced Iron Armor baselines, distinctive attack speed/damage/reach profiles, and
 * 1 clean signature Right-Click ability!
 */
public enum ClassKit {

    // =================================================================================================================
    // 1. SWORD CLASS (7 Kits: Swordsman -> Greatsword [Colossus, Crusader] | Duelist [Assassin, Blademaster])
    // =================================================================================================================
    SWORD_STARTER(
            "sword_starter", "Swordsman", ClassBranch.SWORD, 1, 0, null, 13,
            Items.IRON_SWORD, null, null, null, false,
            6.0, 1.60, 0.0, 0.0, 0, 0, 0, false,
            "Quick Guard", 120,
            "Classic Iron Sword + Full Iron Armor. Balanced vanilla sword PvP!",
            "Gain brief Resistance I + 1 Absorption heart (6s CD)."
    ),
    SWORD_GREATSWORD(
            "sword_greatsword", "Greatsword", ClassBranch.SWORD, 2, 3, SWORD_STARTER, 29,
            Items.IRON_SWORD, "ct_greatsword", null, null, false,
            8.5, 1.05, 0.45, 2.0, 0, 0, 0, false,
            "Cleave Sweep", 110,
            "Thicker, longer vanilla Greatsword: slower swing, heavy hits & +0.45 reach!",
            "Wide horizontal cleave dealing 5.0 dmg & knockback in a front arc (5.5s CD)."
    ),
    SWORD_COLOSSUS(
            "sword_colossus", "Colossus", ClassBranch.SWORD, 3, 10, SWORD_GREATSWORD, 46,
            Items.IRON_SWORD, "ct_colossus_blade", null, null, false,
            10.5, 0.90, 0.65, 4.0, 0, 0, 1, false,
            "Groundbreaker Slam", 150,
            "Massive broad Claymore: devastating 10.5 dmg, +0.65 reach & +2 extra hearts!",
            "Hop and slam a 4.5-block seismic shockwave for 7.0 dmg + launch (7.5s CD)."
    ),
    SWORD_CRUSADER(
            "sword_crusader", "Crusader", ClassBranch.SWORD, 3, 10, SWORD_GREATSWORD, 48,
            Items.IRON_SWORD, "ct_crusader_blade", null, null, true,
            9.0, 1.10, 0.35, 2.0, 0, 0, 2, false,
            "Aegis Dash", 140,
            "Gold-guard Greatsword + Shield + Prot II Chestplate. Unyielding frontliner!",
            "Shield-charge forward dealing 4.5 dmg + Regeneration II for 3s (7s CD)."
    ),
    SWORD_DUELIST(
            "sword_duelist", "Duelist", ClassBranch.SWORD, 2, 3, SWORD_STARTER, 33,
            Items.IRON_SWORD, "ct_rapier", null, null, false,
            5.5, 2.40, 0.15, 0.0, 1, 0, 0, false,
            "Lunge Thrust", 90,
            "Slim vanilla Rapier: rapid 2.4 attack speed + Speed I footwork!",
            "Snap forward in a piercing lunge dealing 5.0 dmg (4.5s CD)."
    ),
    SWORD_ASSASSIN(
            "sword_assassin", "Assassin", ClassBranch.SWORD, 3, 10, SWORD_DUELIST, 50,
            Items.IRON_SWORD, "ct_dagger", null, null, false,
            5.0, 3.00, -0.15, -2.0, 2, 0, 0, false,
            "Shadow Step", 130,
            "Compact dark-steel Dagger: blazing 3.0 speed, Speed II & +3.5 Backstab bonus!",
            "Blink 6 blocks forward & turn invisible for 1.5s (6.5s CD)."
    ),
    SWORD_BLADEMASTER(
            "sword_blademaster", "Blademaster", ClassBranch.SWORD, 3, 10, SWORD_DUELIST, 52,
            Items.IRON_SWORD, "ct_scimitar", null, null, false,
            6.5, 2.20, 0.30, 0.0, 1, 0, 1, false,
            "Parry Riposte", 120,
            "Curved steel Scimitar: fluid 2.2 speed + +0.30 reach + counter-attack mastery!",
            "1.0s Parry Stance: blocks next hit and reflects 5.5 dmg back (6s CD)."
    ),

    // =================================================================================================================
    // 2. ARCHER CLASS (7 Kits: Archer -> Marksman [Sniper, Arbalist] | Ranger [Scout, Trapper])
    // =================================================================================================================
    ARCHER_STARTER(
            "archer_starter", "Archer", ClassBranch.ARCHER, 1, 0, null, 13,
            Items.WOODEN_SWORD, null, Items.BOW, null, false,
            4.0, 1.60, 0.0, 0.0, 0, 0, 0, false,
            "Quick Quiver", 100,
            "Wooden Sword + Vanilla Bow + Infinite Auto-Arrows + Full Iron Armor.",
            "Right-click Sword: short back-hop to create bow space (5s CD)."
    ),
    ARCHER_MARKSMAN(
            "archer_marksman", "Marksman", ClassBranch.ARCHER, 2, 3, ARCHER_STARTER, 29,
            Items.STONE_SWORD, null, Items.BOW, "ct_longbow", false,
            5.0, 1.60, 0.0, 0.0, 0, 0, 0, false,
            "Piercing Shot", 110,
            "Tall dark-oak Longbow (Power II) + Stone Sword for crisp mid-to-long range!",
            "Right-click Sword: fires a high-velocity piercing arrow for 7.5 dmg (5.5s CD)."
    ),
    ARCHER_SNIPER(
            "archer_sniper", "Sniper", ClassBranch.ARCHER, 3, 10, ARCHER_MARKSMAN, 46,
            Items.WOODEN_SWORD, null, Items.BOW, "ct_sniper_bow", false,
            4.0, 1.60, 0.0, -2.0, 0, 0, 0, false,
            "Rail-Arrow", 150,
            "Iron-reinforced Sniper Longbow (Power III): lethal precision at long range!",
            "Right-click Sword: laser-straight 2.4x velocity rail-arrow dealing 11.0 dmg (7.5s CD)."
    ),
    ARCHER_ARBALIST(
            "archer_arbalist", "Arbalist", ClassBranch.ARCHER, 3, 10, ARCHER_MARKSMAN, 48,
            Items.STONE_SWORD, null, Items.CROSSBOW, null, false,
            5.5, 1.60, 0.0, 2.0, 0, 0, 1, false,
            "Triple Bolt Fan", 120,
            "Heavy Quick-Charge II Crossbow + Stone Sword + +1 extra heart!",
            "Right-click Sword: fires a fan of 3 rapid piercing crossbow bolts (6s CD)."
    ),
    ARCHER_RANGER(
            "archer_ranger", "Ranger", ClassBranch.ARCHER, 2, 3, ARCHER_STARTER, 33,
            Items.STONE_SWORD, null, Items.BOW, "ct_shortbow", false,
            5.0, 1.85, 0.0, 0.0, 1, 0, 0, false,
            "Backflip Volley", 110,
            "Compact Recurve Shortbow + Stone Sword + Speed I nimble skirmisher!",
            "Right-click Sword: leaps backward while unleashing 3 fan arrows (5.5s CD)."
    ),
    ARCHER_SCOUT(
            "archer_scout", "Scout", ClassBranch.ARCHER, 3, 10, ARCHER_RANGER, 50,
            Items.IRON_SWORD, "ct_dagger", Items.BOW, "ct_wind_bow", false,
            5.2, 2.30, -0.10, 0.0, 2, 1, 0, false,
            "Grapple Arrow", 120,
            "Wind-Bow + Iron Dagger + Speed II + Jump I unmatched arena mobility!",
            "Right-click Dagger: fires a grapple line zipping you to where you aim (6s CD)."
    ),
    ARCHER_TRAPPER(
            "archer_trapper", "Trapper", ClassBranch.ARCHER, 3, 10, ARCHER_RANGER, 52,
            Items.STONE_SWORD, null, Items.BOW, "ct_hunter_bow", false,
            5.5, 1.70, 0.0, 2.0, 1, 0, 1, false,
            "Snare Bear-Trap", 130,
            "Barbed Hunter Bow + Stone Sword: arrows slow foes & traps lock them down!",
            "Right-click Sword: drops a hidden snare trap rooting + damaging enemies (6.5s CD)."
    ),

    // =================================================================================================================
    // 3. AXE CLASS (7 Kits: Axeman -> Executioner [Berserker, Juggernaut] | Viking [Raider, Lumberjack])
    // =================================================================================================================
    AXE_STARTER(
            "axe_starter", "Axeman", ClassBranch.AXE, 1, 0, null, 13,
            Items.IRON_AXE, null, null, null, true,
            9.0, 0.90, 0.0, 0.0, 0, 0, 0, false,
            "Shield Brace", 120,
            "Classic 1.9+ Axe-and-Shield PvP: Iron Axe + Shield + Full Iron Armor!",
            "Brief Knockback Resistance + 1 Absorption heart (6s CD)."
    ),
    AXE_EXECUTIONER(
            "axe_executioner", "Executioner", ClassBranch.AXE, 2, 3, AXE_STARTER, 29,
            Items.IRON_AXE, "ct_battleaxe", null, null, false,
            10.0, 0.85, 0.30, 2.0, 0, 0, 0, false,
            "Guillotine Chop", 120,
            "Double-headed vanilla Battleaxe: huge 10.0 dmg + bonus execute dmg below 50% HP!",
            "Overhead chop dealing 6.5 dmg (+4.0 execute bonus on injured foes) (6s CD)."
    ),
    AXE_BERSERKER(
            "axe_berserker", "Berserker", ClassBranch.AXE, 3, 10, AXE_EXECUTIONER, 46,
            Items.IRON_AXE, "ct_cleaver", null, null, false,
            10.5, 0.98, 0.20, 2.0, 1, 0, 0, false,
            "Bloodlust Roar", 160,
            "Crimson-edged Cleaver: deals up to +40% bonus damage as your HP drops!",
            "Gain Strength I + Speed II + 2 Absorption hearts for 5s (8s CD)."
    ),
    AXE_JUGGERNAUT(
            "axe_juggernaut", "Juggernaut", ClassBranch.AXE, 3, 10, AXE_EXECUTIONER, 48,
            Items.IRON_AXE, "ct_waraxe", null, null, true,
            10.0, 0.82, 0.25, 6.0, 0, 0, 2, true,
            "Unstoppable Charge", 150,
            "Broad War-Axe + Diamond Chestplate + +3 Hearts + Knockback Resistance!",
            "Bull-rush forward smashing every enemy aside for 6.5 dmg (7.5s CD)."
    ),
    AXE_VIKING(
            "axe_viking", "Viking", ClassBranch.AXE, 2, 3, AXE_STARTER, 33,
            Items.IRON_AXE, "ct_viking_axe", null, null, true,
            8.8, 1.00, 0.10, 0.0, 0, 0, 0, false,
            "Throwing Hatchet", 100,
            "Curved bearded Viking Axe + Shield: brutal melee + ranged axe throw!",
            "Hurls a spinning hatchet dealing 6.5 dmg on impact (5s CD)."
    ),
    AXE_RAIDER(
            "axe_raider", "Raider", ClassBranch.AXE, 3, 10, AXE_VIKING, 50,
            Items.IRON_AXE, "ct_raider_axe", null, null, true,
            8.5, 1.25, 0.10, 2.0, 1, 0, 1, false,
            "Warhorn Blitz", 130,
            "Gold-trimmed Storm Hatchet + Shield: fast 1.25 axe speed & relentless pressure!",
            "Forward raid dash + radial knockback shock + Resistance I (6.5s CD)."
    ),
    AXE_LUMBERJACK(
            "axe_lumberjack", "Lumberjack", ClassBranch.AXE, 3, 10, AXE_VIKING, 52,
            Items.IRON_AXE, "ct_greataxe", null, null, false,
            10.2, 0.88, 0.55, 4.0, 0, 0, 1, false,
            "Timber Slam", 130,
            "Oversized Timber Greataxe: +0.55 reach & massive Knockback II swings!",
            "Uppercut axe slam launching enemies straight skyward for 6.5 dmg (6.5s CD)."
    ),

    // =================================================================================================================
    // 4. MAGIC CLASS (7 Kits: Apprentice -> Elementalist [Pyromancer, Cryomancer] | Arcanist [Stormcaller, Necromancer])
    // =================================================================================================================
    MAGIC_STARTER(
            "magic_starter", "Apprentice", ClassBranch.MAGIC, 1, 0, null, 13,
            Items.IRON_SWORD, "ct_wand", null, null, false,
            4.2, 1.70, 0.0, 0.0, 0, 0, 0, false,
            "Arcane Bolt", 34,
            "Vanilla Oak Amethyst Wand + Full Iron Armor. Fast spammable arcane spells!",
            "Fires a glowing purple Arcane Bolt dealing 5.0 dmg (1.7s CD)."
    ),
    MAGIC_ELEMENTALIST(
            "magic_elementalist", "Elementalist", ClassBranch.MAGIC, 2, 3, MAGIC_STARTER, 29,
            Items.IRON_SWORD, "ct_elemental_staff", null, null, false,
            4.8, 1.50, 0.25, 0.0, 0, 0, 0, false,
            "Fireball Orb", 70,
            "Crystal-tipped Elemental Staff: explosive flame orbs with area splash!",
            "Launches a blazing Fireball dealing 6.5 splash dmg + ignite (3.5s CD)."
    ),
    MAGIC_PYROMANCER(
            "magic_pyromancer", "Pyromancer", ClassBranch.MAGIC, 3, 10, MAGIC_ELEMENTALIST, 46,
            Items.IRON_SWORD, "ct_fire_staff", null, null, false,
            5.2, 1.50, 0.25, 0.0, 0, 0, 1, false,
            "Meteor Barrage", 120,
            "Magma-core Fire Staff + Fire Immunity: rains destruction across the arena!",
            "Launches a rapid burst of 3 scorching flame orbs (6s CD)."
    ),
    MAGIC_CRYOMANCER(
            "magic_cryomancer", "Cryomancer", ClassBranch.MAGIC, 3, 10, MAGIC_ELEMENTALIST, 48,
            Items.IRON_SWORD, "ct_frost_staff", null, null, false,
            5.0, 1.55, 0.25, 2.0, 0, 0, 1, false,
            "Glacial Spike", 90,
            "Diamond-ice Frost Staff: freezes and shatters rushing melee fighters!",
            "Fires an instant Frost Beam dealing 6.5 dmg + Slowness III freeze (4.5s CD)."
    ),
    MAGIC_ARCANIST(
            "magic_arcanist", "Arcanist", ClassBranch.MAGIC, 2, 3, MAGIC_STARTER, 33,
            Items.IRON_SWORD, "ct_elemental_staff", null, null, false,
            4.6, 1.60, 0.25, 0.0, 1, 0, 0, false,
            "Chain Lightning", 85,
            "Runed Arcane Staff + Speed I: instant multi-target lightning arcs!",
            "Instant 5.5 dmg bolt that arcs to up to 2 nearby enemies (4.2s CD)."
    ),
    MAGIC_STORMCALLER(
            "magic_stormcaller", "Stormcaller", ClassBranch.MAGIC, 3, 10, MAGIC_ARCANIST, 50,
            Items.IRON_SWORD, "ct_storm_staff", null, null, false,
            5.0, 1.60, 0.30, 0.0, 1, 1, 0, false,
            "Thunderstrike", 125,
            "Forked Storm Staff + Speed I + Jump I: calls real lightning from the sky!",
            "Strikes lightning at your crosshair dealing 8.5 AoE dmg + shock pop (6.2s CD)."
    ),
    MAGIC_NECROMANCER(
            "magic_necromancer", "Necromancer", ClassBranch.MAGIC, 3, 10, MAGIC_ARCANIST, 52,
            Items.IRON_SWORD, "ct_necro_staff", null, null, false,
            5.2, 1.55, 0.25, 2.0, 0, 0, 1, false,
            "Soul Wraiths", 160,
            "Obsidian Bone Staff: heals +2 hearts on every kill & summons minions!",
            "Summons 2 ghostly Soul Wraiths that hunt nearby enemies for 8s (8s CD)."
    ),

    // =================================================================================================================
    // 5. BRAWLER CLASS (7 Kits: Brawler -> Heavyweight [Titanfist, Grappler] | Boxer [Monk, Champion])
    // =================================================================================================================
    BRAWLER_STARTER(
            "brawler_starter", "Brawler", ClassBranch.BRAWLER, 1, 0, null, 13,
            Items.IRON_SWORD, "ct_brawler_wraps", null, null, false,
            4.6, 3.40, -0.55, 0.0, 1, 0, 0, false,
            "Jab Dash", 70,
            "Wrapped Knuckle Fists: super short-range (-0.55 reach), blazing 3.4 punches & Speed I!",
            "Quick 4.5-block close-in boxing dash right into melee range (3.5s CD)."
    ),
    BRAWLER_HEAVYWEIGHT(
            "brawler_heavyweight", "Heavyweight", ClassBranch.BRAWLER, 2, 3, BRAWLER_STARTER, 29,
            Items.IRON_SWORD, "ct_heavy_gauntlets", null, null, false,
            7.5, 1.85, -0.45, 4.0, 0, 0, 1, false,
            "Haymaker Uppercut", 110,
            "Chunky Iron Boxing Gauntlets: short-range 7.5 knockout punches & +2 extra hearts!",
            "Devastating uppercut launching target 8 blocks skyward for 7.0 dmg (5.5s CD)."
    ),
    BRAWLER_TITANFIST(
            "brawler_titanfist", "Titanfist", ClassBranch.BRAWLER, 3, 10, BRAWLER_HEAVYWEIGHT, 46,
            Items.IRON_SWORD, "ct_titan_fists", null, null, false,
            8.5, 1.75, -0.35, 6.0, 0, 0, 2, true,
            "Seismic Ground-Pound", 145,
            "Oversized Gold-Iron Crusher Fists: +3 hearts, Diamond Chest & Knockback II punches!",
            "Vault & smash a 5.5b shockwave launching everyone skyward for 7.5 dmg (7.2s CD)."
    ),
    BRAWLER_GRAPPLER(
            "brawler_grappler", "Grappler", ClassBranch.BRAWLER, 3, 10, BRAWLER_HEAVYWEIGHT, 48,
            Items.IRON_SWORD, "ct_grappler_wraps", null, null, false,
            7.0, 2.20, -0.40, 4.0, 1, 0, 1, false,
            "Suplex Yoink", 115,
            "Studded Iron Grappler Wraps: nobody escapes your close-quarters grab!",
            "Yanks enemy within 6.5b straight to your face & slams them for 7.5 dmg (5.8s CD)."
    ),
    BRAWLER_BOXER(
            "brawler_boxer", "Boxer", ClassBranch.BRAWLER, 2, 3, BRAWLER_STARTER, 33,
            Items.IRON_SWORD, "ct_boxer_gloves", null, null, false,
            4.8, 4.20, -0.50, 0.0, 2, 0, 0, false,
            "Flurry Combo", 95,
            "Red-Taped Speed Gloves: insane 4.2 punch speed + Speed II footwork!",
            "Dash forward unleashing a rapid 3-punch barrage (3 × 2.8 dmg) (4.8s CD)."
    ),
    BRAWLER_MONK(
            "brawler_monk", "Monk", ClassBranch.BRAWLER, 3, 10, BRAWLER_BOXER, 50,
            Items.IRON_SWORD, "ct_monk_wraps", null, null, false,
            5.4, 3.60, -0.45, 2.0, 2, 2, 0, false,
            "Palm Shockwave", 120,
            "Golden Chi Wraps: Speed II, Jump II & Zero Fall Damage martial mastery!",
            "Chi palm blast pushing foes 10 blocks back + heals you 2 hearts (6s CD)."
    ),
    BRAWLER_CHAMPION(
            "brawler_champion", "Champion", ClassBranch.BRAWLER, 3, 10, BRAWLER_BOXER, 52,
            Items.IRON_SWORD, "ct_champ_gloves", null, null, false,
            5.6, 3.80, -0.45, 2.0, 2, 0, 1, false,
            "Bob & Weave", 110,
            "Gold-Trimmed Championship Gloves: every 4th punch triggers a +4.5 KO Crit!",
            "Quick invulnerable dodge-dash + guaranteed KO counter punch (5.5s CD)."
    );

    public final String id;
    public final String displayName;
    public final ClassBranch branch;
    public final int tier;             // 1, 2, or 3
    public final int requiredKills;    // 0 (T1), 3 (T2), 10 (T3)
    public final ClassKit parent;      // null for T1
    public final int menuSlot;         // Visual branching tree GUI slot (0..53)

    public final Item primaryItem;
    public final String primaryModel;  // finlandia:item/<id>, or null for pure vanilla
    public final Item secondaryItem;   // Bow/Crossbow for Archers, else null
    public final String secondaryModel;
    public final boolean hasShield;

    public final double attackDamage;
    public final double attackSpeed;
    public final double reachBonus;    // Vanilla base = 3.0; Brawler = -0.55..; Greatsword = +0.45..
    public final double maxHpBonus;    // In HP points (2.0 = +1 heart)
    public final int speedAmp;         // 0 = none, 1 = Speed I, 2 = Speed II
    public final int jumpAmp;          // 0 = none, 1 = Jump I, 2 = Jump II
    public final int armorProtLevel;   // 0..2 Protection on iron armor
    public final boolean diamondChest; // Heavy tank classes get Diamond Chestplate

    public final String abilityName;
    public final int abilityCooldownTicks;
    public final String description;
    public final String abilityDescription;

    ClassKit(
            String id, String displayName, ClassBranch branch, int tier, int requiredKills, ClassKit parent, int menuSlot,
            Item primaryItem, String primaryModel, Item secondaryItem, String secondaryModel, boolean hasShield,
            double attackDamage, double attackSpeed, double reachBonus, double maxHpBonus,
            int speedAmp, int jumpAmp, int armorProtLevel, boolean diamondChest,
            String abilityName, int abilityCooldownTicks, String description, String abilityDescription
    ) {
        this.id = id;
        this.displayName = displayName;
        this.branch = branch;
        this.tier = tier;
        this.requiredKills = requiredKills;
        this.parent = parent;
        this.menuSlot = menuSlot;
        this.primaryItem = primaryItem;
        this.primaryModel = primaryModel;
        this.secondaryItem = secondaryItem;
        this.secondaryModel = secondaryModel;
        this.hasShield = hasShield;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.reachBonus = reachBonus;
        this.maxHpBonus = maxHpBonus;
        this.speedAmp = speedAmp;
        this.jumpAmp = jumpAmp;
        this.armorProtLevel = armorProtLevel;
        this.diamondChest = diamondChest;
        this.abilityName = abilityName;
        this.abilityCooldownTicks = abilityCooldownTicks;
        this.description = description;
        this.abilityDescription = abilityDescription;
    }

    public boolean isUnlocked(int classKills) {
        return classKills >= requiredKills;
    }

    public static ClassKit starterOf(ClassBranch branch) {
        for (ClassKit k : values()) {
            if (k.branch == branch && k.tier == 1) return k;
        }
        return SWORD_STARTER;
    }

    public static List<ClassKit> kitsForBranch(ClassBranch branch) {
        List<ClassKit> list = new ArrayList<>();
        for (ClassKit k : values()) {
            if (k.branch == branch) list.add(k);
        }
        return list;
    }

    public static ClassKit byId(String id) {
        if (id == null) return SWORD_STARTER;
        for (ClassKit k : values()) {
            if (k.id.equalsIgnoreCase(id)) return k;
        }
        return SWORD_STARTER;
    }
}
