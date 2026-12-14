package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundsTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void deckHas78ActiveAnd30VaultedPerksWith12FfaSuperRares() {
        assertEquals(108, RoundsPerk.values().length);
        List<RoundsPerk> active2p = RoundsPerk.getActivePerks();
        List<RoundsPerk> activeFfa = RoundsPerk.getActivePerks(true);
        List<RoundsPerk> superRares = RoundsPerk.getSuperRarePerks();
        List<RoundsPerk> superRaresFfa = RoundsPerk.getSuperRarePerks(true);
        List<RoundsPerk> vaulted = RoundsPerk.getVaultedPerks();
        assertEquals(74, active2p.size(), "Exactly 74 active upgrades should be enabled in 2P duels (63 regular + 11 Super Rare)");
        assertEquals(78, activeFfa.size(), "Exactly 78 active upgrades should be enabled in 3+P FFA (66 regular + 12 Super Rare incl. TITAN)");
        assertEquals(11, superRares.size(), "Exactly 11 Super Rare cursed upgrades should exist in 2P");
        assertEquals(12, superRaresFfa.size(), "Exactly 12 Super Rare upgrades should exist in 3+P FFA (incl. Ultra-Rare TITAN)");
        assertEquals(30, vaulted.size(), "All 30 vaulted upgrades (23 legacy + 6 removed pop-culture + Birdy) should be vaulted");

        // v5.10.19: Birdy removed (vaulted) + 6 new perks (Beehive, Landmine, Venom Blade, Fortress Wall, Crumble, Combo Chain)
        assertTrue(RoundsPerk.BIRDY.isVaulted(), "BIRDY must be vaulted");
        assertFalse(active2p.contains(RoundsPerk.BIRDY), "BIRDY must NEVER appear in 2P active pool");
        assertFalse(activeFfa.contains(RoundsPerk.BIRDY), "BIRDY must NEVER appear in FFA active pool or Testing Grounds");
        assertEquals(2, RoundsPerk.computeStats(Map.of(RoundsPerk.BEEHIVE, 1), 100).beehiveBombs());
        assertEquals(3, RoundsPerk.computeStats(Map.of(RoundsPerk.LANDMINE, 1), 100).landmines());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.VENOM_BLADE, 1), 100).venomBladeStacks());
        assertEquals(2, RoundsPerk.computeStats(Map.of(RoundsPerk.FORTRESS_WALL, 1), 100).fortressWalls());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.CRUMBLE, 1), 100).crumbleStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.COMBO_CHAIN, 1), 100).comboChainStacks());

        // v5.10.15 Ultra-Rare FFA-Only TITAN Boss Perk + v5.10.16 3 Exclusive Titan Boss Arenas
        assertTrue(RoundsPerk.TITAN.isSuperRare(), "TITAN must be Super Rare");
        assertTrue(RoundsPerk.TITAN.isUltraRare(), "TITAN must be Ultra Rare");
        assertTrue(RoundsPerk.TITAN.isFfaOnly(), "TITAN must be 3+P FFA-only");
        assertFalse(active2p.contains(RoundsPerk.TITAN), "TITAN must NEVER appear in 2P duels");
        assertTrue(activeFfa.contains(RoundsPerk.TITAN), "TITAN must be active in 3+P FFA");
        var titan2 = RoundsPerk.computeTitanScaling(2);
        var titan4 = RoundsPerk.computeTitanScaling(4);
        assertTrue(titan4.maxHealth() > titan2.maxHealth(), "TITAN HP must scale up with opponent count");
        assertTrue(titan4.scale() > titan2.scale(), "TITAN body size must scale up with opponent count");
        assertTrue(titan4.meleeDamageMult() > titan2.meleeDamageMult(), "TITAN melee dmg must scale up with opponent count");
        assertTrue(titan4.bowDamageMult() > titan2.bowDamageMult(), "TITAN bow dmg must scale up with opponent count");
        var titanStats = RoundsPerk.computeStats(Map.of(RoundsPerk.TITAN, 1), 100);
        assertTrue(titanStats.titanBoss(), "TITAN stats must mark titanBoss=true");
        assertTrue(titanStats.effectiveMaxHealth() >= 100.0, "TITAN baseline HP must be >= 50 hearts");
        assertTrue(titanStats.effectiveScale() >= 2.4, "TITAN must be colossal");
        Random titanRng = new Random(999L);
        for (int trial = 0; trial < 200; trial++) {
            assertFalse(RoundsPerk.rollDistinctCards(4, titanRng, false, true, true).contains(RoundsPerk.TITAN),
                    "TITAN must NEVER roll in 2P duels");
            assertFalse(RoundsPerk.rollDistinctCards(4, titanRng, true, true, false).contains(RoundsPerk.TITAN),
                    "TITAN must NEVER roll when allowTitan=false");
        }
        assertEquals(3, RoundsMap.getTitanMaps().size(), "Exactly 3 exclusive Titan-only Boss Arenas should exist");

        // v5.10.16 10 Simple Arcade Upgrades (Bloodlust, Smoke Bomb, Spring Boots, Firecracker, Heavy Hitter, Flashbang, Second Wind, Lead Boots, Hot Potato, Disarm)
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.BLOODLUST, 1), 100).bloodlustStacks());
        assertEquals(2, RoundsPerk.computeStats(Map.of(RoundsPerk.SMOKE_BOMB, 1), 100).smokeBombs());
        var spring = RoundsPerk.computeStats(Map.of(RoundsPerk.SPRING_BOOTS, 1), 100);
        assertEquals(1, spring.springBootsStacks());
        assertEquals(2, spring.jumpBoostLevels());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.FIRECRACKER, 1), 100).firecrackerStacks());
        var heavy = RoundsPerk.computeStats(Map.of(RoundsPerk.HEAVY_HITTER, 1), 100);
        assertEquals(1, heavy.heavyHitterStacks());
        assertEquals(1.5, heavy.flatDamageBonus(), 1e-6);
        assertEquals(0.90, heavy.moveSpeedMultiplier(), 1e-6);
        assertEquals(2, RoundsPerk.computeStats(Map.of(RoundsPerk.FLASHBANG, 1), 100).flashbangs());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.SECOND_WIND, 1), 100).secondWindStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.LEAD_BOOTS, 1), 100).leadBootsStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.HOT_POTATO, 1), 100).hotPotatoStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.DISARM, 1), 100).disarmStacks());

        var giantStats = RoundsPerk.computeStats(java.util.Map.of(RoundsPerk.GIANT, 1), 100);
        assertEquals(2.0, giantStats.effectiveScale(), 0.001, "GIANT must give 2x scale");
        assertEquals(5.0, giantStats.effectiveReach(), 0.001, "GIANT must give +2 block reach (base 3 + 2 = 5)");
        assertEquals(2.0, giantStats.meleeDamageMultiplier(), 0.001, "GIANT must give 2x melee damage");
        assertEquals(2.0, giantStats.bowDamageMultiplier(), 0.001, "GIANT must give 2x bow damage");
        assertEquals(40.0, giantStats.effectiveMaxHealth(), 0.001, "GIANT must give 2x Max HP (40 HP = 20 hearts)");
        assertEquals(0.2, giantStats.attackSpeedMultiplier(), 0.001, "GIANT must give 5x attack cooldown (0.2x attack speed)");

        // v5.10.8 + v5.10.9 perks
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.JUGGERNAUT_CHARGE, 1), 100).juggernautChargeStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.PORTAL_GUN, 1), 100).portalGunStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.MAGNETIZER, 1), 100).magnetizerStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.MIMIC, 1), 100).mimicStacks());
        assertTrue(active2p.contains(RoundsPerk.FROSTBITE), "Frostbite must be unvaulted and active");
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.FROSTBITE, 1), 100).frostbiteStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.RICOCHET, 1), 100).ricochetStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.GRAPPLE_HOOK, 1), 100).grappleHookStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.PARRY_MASTER, 1), 100).parryMasterStacks());

        // v5.10.17 + v5.10.19: All 6 Pop-Culture Perks & Birdy removed/vaulted from all ROUNDS pools & Testing Grounds
        List<RoundsPerk> removedPerks = List.of(
                RoundsPerk.KAIOKEN,
                RoundsPerk.WEB_SHOOTER,
                RoundsPerk.THE_FORCE,
                RoundsPerk.TIME_STOP,
                RoundsPerk.BLUE_SHELL,
                RoundsPerk.DOMAIN_EXPANSION,
                RoundsPerk.BIRDY
        );
        for (RoundsPerk removed : removedPerks) {
            assertTrue(removed.isVaulted(), removed.getId() + " must be vaulted");
            assertFalse(active2p.contains(removed), removed.getId() + " must NEVER appear in 2P active pool");
            assertFalse(activeFfa.contains(removed), removed.getId() + " must NEVER appear in FFA active pool or Testing Grounds");
            assertFalse(superRares.contains(removed), removed.getId() + " must NEVER appear in 2P Super Rare pool");
            assertFalse(superRaresFfa.contains(removed), removed.getId() + " must NEVER appear in FFA Super Rare pool");
        }
        Random popRng = new Random(2026L);
        for (int trial = 0; trial < 200; trial++) {
            List<RoundsPerk> rolled = RoundsPerk.rollDistinctCards(4, popRng, true, true, true);
            for (RoundsPerk removed : removedPerks) {
                assertFalse(rolled.contains(removed), removed.getId() + " must NEVER roll in card drafts");
            }
        }

        assertFalse(active2p.contains(RoundsPerk.MIMIC), "Mimic is multiplayer FFA-only (3+ players)");
        assertTrue(activeFfa.contains(RoundsPerk.MIMIC), "Mimic must be active in 3+P FFA");
        assertTrue(RoundsPerk.MIRROR_MATCH.isSuperRare(), "Mirror Match must be a Super Rare perk");
        var mirror1 = RoundsPerk.computeStats(Map.of(RoundsPerk.MIRROR_MATCH, 1), 100);
        assertEquals(0.50, mirror1.mirrorReflectFraction(), 1e-6, "Mirror Match 1x must reflect 50% damage");
        assertEquals(0.60, mirror1.meleeDamageMultiplier(), 1e-6, "Mirror Match 1x must deal 40% less melee damage");
        assertEquals(0.60, mirror1.bowDamageMultiplier(), 1e-6, "Mirror Match 1x must deal 40% less bow damage");
        var mirror2 = RoundsPerk.computeStats(Map.of(RoundsPerk.MIRROR_MATCH, 2), 100);
        assertEquals(0.75, mirror2.mirrorReflectFraction(), 1e-6, "Mirror Match 2x stacks reflection to 75%");
        assertEquals(0.36, mirror2.meleeDamageMultiplier(), 1e-6, "Mirror Match 2x stacks outgoing penalty cleanly");

        assertFalse(active2p.contains(RoundsPerk.RAGE_QUIT), "Rage Quit is FFA-only (3+ players)");
        assertTrue(activeFfa.contains(RoundsPerk.RAGE_QUIT), "Rage Quit must be active in 3+P FFA");
        assertFalse(active2p.contains(RoundsPerk.VAMPIRE_KILLER), "Vampire is FFA-only (3+ players)");
        assertTrue(activeFfa.contains(RoundsPerk.VAMPIRE_KILLER), "Vampire must be active in 3+P FFA");
        assertTrue(superRares.containsAll(List.of(
                RoundsPerk.PEARLBOUND,
                RoundsPerk.WEEPING_ANGEL,
                RoundsPerk.GLASS_TITAN,
                RoundsPerk.TIME_BOMB,
                RoundsPerk.BLIND_FURY,
                RoundsPerk.SKYBOUND,
                RoundsPerk.BERSERKERS_DEBT,
                RoundsPerk.JUGGERNAUT_TURRET,
                RoundsPerk.GRAVITY_FLIP,
                RoundsPerk.ONE_PUNCH_MAN,
                RoundsPerk.MIRROR_MATCH
        )));

        Set<String> ids = new HashSet<>();
        for (RoundsPerk p : RoundsPerk.values()) {
            assertTrue(ids.add(p.getId()), "Duplicate perk id: " + p.getId());
            var entry = p.toCardEntry(100);
            if (p.isSuperRare()) {
                assertTrue(entry.superRare(), p.getId() + " should set superRare=true");
                assertEquals("✦ SUPER RARE ✦", entry.rarityLabel());
                assertEquals(RoundsPerk.SUPER_RARE_CARD_ARGB, entry.rarityArgb());
                assertFalse(entry.tradeoffs().isEmpty(), p.getId() + " Super Rare card must have a huge negative");
            } else {
                assertFalse(entry.superRare(), p.getId() + " should set superRare=false");
                assertEquals("UPGRADE", entry.rarityLabel(), "Regular upgrades should stay uniform");
                assertEquals(RoundsPerk.UNIFORM_CARD_ARGB, entry.rarityArgb());
            }
            assertFalse(entry.buffs().isEmpty(), p.getId() + " should list at least 1 buff");
        }
    }

    @Test
    void allFortyNineActiveUpgradesIncluding10SuperRaresWorkCleanly() {
        // 1. Perks! -> +1 Golden Apple & +8 Wind Charges
        var perks = RoundsPerk.computeStats(Map.of(RoundsPerk.PERKS_PACK, 1), 100);
        assertEquals(1, perks.goldenApples());
        assertEquals(8, perks.windCharges());
        var perks2 = RoundsPerk.computeStats(Map.of(RoundsPerk.PERKS_PACK, 2), 100);
        assertEquals(2, perks2.goldenApples());
        assertEquals(16, perks2.windCharges());

        // 2. Old Faithful -> Pre-loaded Crossbow
        var faithful = RoundsPerk.computeStats(Map.of(RoundsPerk.OLD_FAITHFUL, 1), 100);
        assertEquals(1, faithful.loadedCrossbows());

        // 3. Sharpened Swords -> +1 Sharpness on Sword (stacks!)
        var sharp = RoundsPerk.computeStats(Map.of(RoundsPerk.SHARPENED_SWORDS, 2), 100);
        assertEquals(2, sharp.swordSharpnessBonus());

        // 4. Bedwars -> +32 Wool + 1 Fireball + Iron Boots & Leggings only
        var bw = RoundsPerk.computeStats(Map.of(RoundsPerk.BEDWARS, 1), 100);
        assertEquals(32, bw.woolCount());
        assertEquals(1, bw.fireballs());
        assertTrue(bw.bedwarsArmorOnly());

        // 5. Dash -> 1-use Lunge III Netherite Spear
        var dash = RoundsPerk.computeStats(Map.of(RoundsPerk.DASH, 1), 100);
        assertEquals(1, dash.dashSpears());

        // 6-14. Randomizer, Phoenix, Dwarf (20% smaller), Sharp Shooter, Protector, THE MACE, Spider, Birdy, Level Up
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.RANDOMIZER, 1), 100).randomizerStacks());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.PHOENIX, 1), 100).phoenixRevives());
        var dwarf = RoundsPerk.computeStats(Map.of(RoundsPerk.HARD_TO_KILL_DWARF, 1), 100);
        assertEquals(0.80, dwarf.effectiveScale(), 1e-6);
        assertEquals(15.0, dwarf.effectiveMaxHealth(), 1e-6);
        assertEquals(0.75, dwarf.meleeDamageMultiplier(), 1e-6);
        assertEquals(0.75, dwarf.bowDamageMultiplier(), 1e-6);
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.SHARP_SHOOTER, 1), 100).sharpShooterStacks());
        assertEquals(3, RoundsPerk.computeStats(Map.of(RoundsPerk.PROTECTOR, 1), 100).protectorShieldDurability());
        var mace = RoundsPerk.computeStats(Map.of(RoundsPerk.THE_MACE, 1), 100);
        assertEquals(2, mace.theMaceDurability());
        assertEquals(1, mace.windCharges());
        var spider = RoundsPerk.computeStats(Map.of(RoundsPerk.SPIDER, 1), 100);
        assertTrue(spider.spiderAbility());
        assertEquals(8, spider.spiderCobwebs());
        assertEquals(15.0, spider.effectiveMaxHealth(), 1e-6);
        var birdy = RoundsPerk.computeStats(Map.of(RoundsPerk.BIRDY, 1), 100);
        assertTrue(birdy.birdyElytra());
        assertEquals(5, birdy.birdyFireworks());
        assertEquals(15.0, birdy.effectiveMaxHealth(), 1e-6);
        var lvl = RoundsPerk.computeStats(Map.of(RoundsPerk.LEVEL_UP, 1), 100);
        assertEquals(28.0, lvl.effectiveMaxHealth(), 1e-6);
        assertEquals(1.10, lvl.effectiveScale(), 1e-6);
        assertEquals(1.0, lvl.flatDamageBonus(), 1e-6);
        assertEquals(1.10, lvl.moveSpeedMultiplier(), 1e-6);

        // 15-25. Demolitionist, Cactus, Witch's Brew, Berserker, Double Jump, Ghost, Blink, Swapper, Thor's, Giant Sword, Bouncy
        var demo = RoundsPerk.computeStats(Map.of(RoundsPerk.DEMOLITIONIST, 1), 100);
        assertEquals(2, demo.instantTnt());
        assertTrue(demo.blastProtBoots());

        var cactus = RoundsPerk.computeStats(Map.of(RoundsPerk.CACTUS, 1), 100);
        assertEquals(0.30, cactus.thornsFraction(), 1e-6);
        assertEquals(16.0, cactus.effectiveMaxHealth(), 1e-6);
        assertEquals(0.90, cactus.moveSpeedMultiplier(), 1e-6);

        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.WITCHS_BREW, 1), 100).witchsBrewSets());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.RAGE_BERSERKER, 1), 100).rageBerserkerStacks());

        var dj = RoundsPerk.computeStats(Map.of(RoundsPerk.DOUBLE_JUMP, 1), 100);
        assertTrue(dj.doubleJump());
        assertEquals(17.0, dj.effectiveMaxHealth(), 1e-6);

        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.GHOST, 1), 100).ghostVeils());
        var blink = RoundsPerk.computeStats(Map.of(RoundsPerk.BLINK, 1), 100);
        assertEquals(2, blink.zeroDmgPearls());
        assertEquals(16.0, blink.effectiveMaxHealth(), 1e-6);

        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.SWAPPER, 1), 100).swapperOrbs());
        assertEquals(1, RoundsPerk.computeStats(Map.of(RoundsPerk.THORS_HAMMER, 1), 100).thorsHammerStacks());

        var giant = RoundsPerk.computeStats(Map.of(RoundsPerk.GIANT_SWORD, 1), 100);
        assertEquals(1, giant.giantSwordStacks());
        assertEquals(2.0, giant.meleeDamageMultiplier(), 1e-6);
        assertTrue(giant.effectiveReach() > 4.0);

        var bouncy = RoundsPerk.computeStats(Map.of(RoundsPerk.BOUNCY, 1), 100);
        assertEquals(16, bouncy.bouncyBalls());
        assertTrue(bouncy.bouncyPlayer());

        // 26-35. Merged v5.8.7 upgrades
        assertTrue(RoundsPerk.computeStats(Map.of(RoundsPerk.ICY, 1), 100).icy());
        assertTrue(RoundsPerk.computeStats(Map.of(RoundsPerk.LAST_BREATH, 1), 100).lastBreath());
        var shrink = RoundsPerk.computeStats(Map.of(RoundsPerk.SHRINK_RAY, 1), 100);
        assertEquals(0.50, shrink.effectiveScale(), 1e-6);
        assertEquals(10.0, shrink.effectiveMaxHealth(), 1e-6);
        assertEquals(10.0, RoundsPerk.computeStats(Map.of(RoundsPerk.VAMPIRE_BITE, 1), 100).effectiveMaxHealth(), 1e-6);
        assertTrue(RoundsPerk.RAGE_QUIT.isFfaOnly());
        assertTrue(RoundsPerk.VAMPIRE_KILLER.isFfaOnly());
        assertTrue(RoundsPerk.RANDOMIZE.isInstantCard());
        assertTrue(RoundsPerk.DUPLICATE.isInstantCard());
        assertFalse(RoundsPerk.SNIPER_SHOT.isInstantCard());

        // 36-41. Pack 3 Void Synergy & Size-Bending Upgrades (Pyromancer, Gust Knocker, Decoy Clone, Gravity Well, Ant, Grow Ray)
        var pyro = RoundsPerk.computeStats(Map.of(RoundsPerk.PYROMANCER, 1), 100);
        assertTrue(pyro.pyromancer());
        assertEquals(2, pyro.fireballs());
        assertEquals(18.0, pyro.effectiveMaxHealth(), 1e-6);
        assertFalse(pyro.fireResistance());

        var gust = RoundsPerk.computeStats(Map.of(RoundsPerk.GUST_KNOCKER, 1), 100);
        assertEquals(3, gust.gustKnockerDurability());
        assertEquals(0.15, gust.knockbackResistance(), 1e-6);

        var decoy = RoundsPerk.computeStats(Map.of(RoundsPerk.DECOY_CLONE, 1), 100);
        assertEquals(1, decoy.decoyClones());

        var gwell = RoundsPerk.computeStats(Map.of(RoundsPerk.GRAVITY_WELL, 1), 100);
        assertEquals(2, gwell.gravityWells());

        var ant = RoundsPerk.computeStats(Map.of(RoundsPerk.ANT, 1), 100);
        assertEquals(1.0 / 3.0, ant.effectiveScale(), 1e-5);
        assertEquals(2.0, ant.effectiveMaxHealth(), 1e-6);
        assertTrue(ant.zeroFallDamage(), "ANT must be 100% immune to fall damage");
        assertTrue(ant.safeFallMultiplier() >= 100.0, "ANT must raise SAFE_FALL_DISTANCE");
        assertTrue(RoundsPerk.ANT.toCardEntry(100).buffs().stream().anyMatch(b -> b.toLowerCase().contains("fall damage")));
        assertTrue(RoundsPerk.getActivePerks().contains(RoundsPerk.GROW_RAY));
        assertTrue(RoundsPerk.GROW_RAY.toCardEntry(100).buffs().stream().anyMatch(b -> b.contains("+10%")));

        // 40-49. 10 Super Rare High-Risk / High-Reward Upgrades
        var pb = RoundsPerk.computeStats(Map.of(RoundsPerk.PEARLBOUND, 1), 100);
        assertTrue(pb.pearlbound() && pb.noMovement() && pb.noJump());

        var wa = RoundsPerk.computeStats(Map.of(RoundsPerk.WEEPING_ANGEL, 1), 100);
        assertTrue(wa.weepingAngel());
        assertEquals(28.0, wa.effectiveMaxHealth(), 1e-6);

        var gt = RoundsPerk.computeStats(Map.of(RoundsPerk.GLASS_TITAN, 1), 100);
        assertEquals(4.0, gt.effectiveMaxHealth(), 1e-6);
        assertEquals(2.0, gt.effectiveScale(), 1e-6);
        assertEquals(5.5, gt.effectiveReach(), 1e-6);
        assertEquals(2.5, gt.meleeDamageMultiplier(), 1e-6);
        assertEquals(1.0, gt.knockbackResistance(), 1e-6);

        var tb = RoundsPerk.computeStats(Map.of(RoundsPerk.TIME_BOMB, 1), 100);
        assertTrue(tb.timeBomb());
        assertEquals(1.75, tb.meleeDamageMultiplier(), 1e-6);
        assertEquals(1.75, tb.bowDamageMultiplier(), 1e-6);

        var bf = RoundsPerk.computeStats(Map.of(RoundsPerk.BLIND_FURY, 1), 100);
        assertTrue(bf.blindFury());
        assertEquals(2.0, bf.meleeDamageMultiplier(), 1e-6);
        assertEquals(32.0, bf.effectiveMaxHealth(), 1e-6);

        var sky = RoundsPerk.computeStats(Map.of(RoundsPerk.SKYBOUND, 1), 100);
        assertTrue(sky.skybound());
        assertEquals(4, sky.windCharges());

        assertTrue(RoundsPerk.computeStats(Map.of(RoundsPerk.BERSERKERS_DEBT, 1), 100).berserkersDebt());

        var jug = RoundsPerk.computeStats(Map.of(RoundsPerk.JUGGERNAUT_TURRET, 1), 100);
        assertTrue(jug.juggernautTurret() && jug.noJump());
        assertEquals(60.0, jug.effectiveMaxHealth(), 1e-6);
        assertEquals(1.0, jug.knockbackResistance(), 1e-6);
        assertEquals(4, jug.slownessLevels());

        var gf = RoundsPerk.computeStats(Map.of(RoundsPerk.GRAVITY_FLIP, 1), 100);
        assertTrue(gf.gravityFlip() && gf.zeroFallDamage());
        assertEquals(0.02, gf.effectiveGravity(), 1e-6);

        var opm = RoundsPerk.computeStats(Map.of(RoundsPerk.ONE_PUNCH_MAN, 1), 100);
        assertTrue(opm.onePunchMan());
        assertEquals(12.0, opm.effectiveMaxHealth(), 1e-6);

        // Super Rare cards roll at ~12% per slot (genuinely rare, never 0% and never flooded!)
        Random rngGate = new Random(123L);
        int srSeen = 0;
        int totalSlots = 0;
        for (int i = 0; i < 1000; i++) {
            List<RoundsPerk> hand = RoundsPerk.rollDistinctCards(3, rngGate, false, false);
            assertFalse(hand.contains(RoundsPerk.DUPLICATE), "Duplicate must not be offered before owning a card");
            assertFalse(hand.contains(RoundsPerk.RAGE_QUIT), "Rage Quit must not be offered in 2P duels");
            assertFalse(hand.contains(RoundsPerk.VAMPIRE_KILLER), "Vampire must not be offered in 2P duels");
            assertFalse(hand.contains(RoundsPerk.MIMIC), "Mimic must not be offered in 2P duels");
            for (RoundsPerk p : hand) {
                totalSlots++;
                if (p.isSuperRare()) srSeen++;
            }
        }
        double srRate = srSeen / (double) totalSlots;
        assertTrue(srRate > 0.07 && srRate < 0.18, "Super Rare slot rate should be ~12%, got " + srRate);

        // Stacked health downs floor cleanly at 1 full heart (2.0 HP), never 0!
        var extremeHpDown = RoundsPerk.computeStats(Map.of(
                RoundsPerk.HARD_TO_KILL_DWARF, 4,
                RoundsPerk.SPIDER, 4,
                RoundsPerk.BIRDY, 4,
                RoundsPerk.CACTUS, 4
        ), 100);
        assertEquals(2.0, extremeHpDown.effectiveMaxHealth(), 1e-6);

        // All airborne perks trigger hasAirbornePerk() (+1 Reach & +1 Overall Damage while midair)
        for (RoundsPerk airPerk : List.of(
                RoundsPerk.BIRDY, RoundsPerk.SKYBOUND, RoundsPerk.GRAVITY_FLIP,
                RoundsPerk.DOUBLE_JUMP, RoundsPerk.BOUNCY, RoundsPerk.THE_MACE)) {
            assertTrue(RoundsPerk.computeStats(Map.of(airPerk, 1), 100).hasAirbornePerk(),
                    airPerk + " should grant airborne midair reach & damage bonus");
        }
        assertFalse(RoundsPerk.computeStats(Map.of(RoundsPerk.SHARPENED_SWORDS, 1), 100).hasAirbornePerk());

        // Berserker's Debt deals 15% of Max HP (not a fixed flat number!)
        assertEquals(3.0f, RoundsGame.computeBerserkersDebtSelfDamage(20.0f), 0.001f);
        assertEquals(4.2f, RoundsGame.computeBerserkersDebtSelfDamage(28.0f), 0.001f);
        assertEquals(9.0f, RoundsGame.computeBerserkersDebtSelfDamage(60.0f), 0.001f);
        assertEquals(0.6f, RoundsGame.computeBerserkersDebtSelfDamage(4.0f), 0.001f);

        // Airborne bonus requires >1.45 blocks above solid ground (exceeds vanilla 1.252-block jump peak!)
        assertTrue(RoundsGame.AIRBORNE_MIN_CLEARANCE > 1.35 && RoundsGame.AIRBORNE_MIN_CLEARANCE < 1.8);

        // Shrinking Storm Circle activates at exactly 1:00 (1200 ticks), shrinks to 3.0m at 1:45, crushes to 0.5m at 2:00!
        assertTrue(RoundsGame.computeStormRadius(0, 26.0) < 0.0);
        assertTrue(RoundsGame.computeStormRadius(RoundsGame.STORM_START_TICKS - 1, 26.0) < 0.0);
        assertEquals(26.0, RoundsGame.computeStormRadius(RoundsGame.STORM_START_TICKS, 26.0), 0.001);
        assertEquals(14.5, RoundsGame.computeStormRadius(RoundsGame.STORM_START_TICKS + RoundsGame.STORM_MAIN_SHRINK_TICKS / 2, 26.0), 0.01);
        assertEquals(3.0, RoundsGame.computeStormRadius(RoundsGame.STORM_START_TICKS + RoundsGame.STORM_MAIN_SHRINK_TICKS, 26.0), 0.001);
        assertEquals(0.5, RoundsGame.computeStormRadius(RoundsGame.STORM_START_TICKS + RoundsGame.STORM_MAIN_SHRINK_TICKS + RoundsGame.STORM_FINAL_CRUSH_TICKS, 26.0), 0.001);
    }

    @Test
    void tankStacksMultiplicativelyAndIncreasesSlownessPerStack() {
        // 1 stack of TANK = +50% HP (30.0 HP) + Slowness I
        var tank1 = RoundsPerk.computeStats(Map.of(RoundsPerk.TANK, 1), 100);
        assertEquals(1.50, tank1.maxHealthMultiplier(), 1e-6);
        assertEquals(30.0, tank1.effectiveMaxHealth(), 1e-6);
        assertEquals(1, tank1.slownessLevels());

        // 2 stacks of TANK = 1.50 * 1.50 = 2.25x (+125% HP = 45.0 HP) + Slowness II forever!
        var tank2 = RoundsPerk.computeStats(Map.of(RoundsPerk.TANK, 2), 100);
        assertEquals(2.25, tank2.maxHealthMultiplier(), 1e-6);
        assertEquals(45.0, tank2.effectiveMaxHealth(), 1e-6);
        assertEquals(2, tank2.slownessLevels());

        // Perk Strength scaling at 150%: +75% per stack -> 1.75 * 1.75 = 3.0625x (61.25 HP)
        var tank2Boosted = RoundsPerk.computeStats(Map.of(RoundsPerk.TANK, 2), 150);
        assertEquals(3.0625, tank2Boosted.maxHealthMultiplier(), 1e-6);
        assertEquals(61.25, tank2Boosted.effectiveMaxHealth(), 1e-6);
    }

    @Test
    void longArmsAndGlassCannonTradeoffsScaleProperly() {
        var longArms = RoundsPerk.computeStats(Map.of(RoundsPerk.LONG_ARMS, 1), 100);
        assertEquals(1.35, longArms.reachMultiplier(), 1e-6);
        assertEquals(4.05, longArms.effectiveReach(), 1e-6);
        assertEquals(0.80, longArms.meleeDamageMultiplier(), 1e-6);

        var glass = RoundsPerk.computeStats(Map.of(RoundsPerk.GLASS_CANNON, 1), 100);
        assertEquals(1.55, glass.meleeDamageMultiplier(), 1e-6);
        assertEquals(1.55, glass.bowDamageMultiplier(), 1e-6);
        assertEquals(14.0, glass.effectiveMaxHealth(), 1e-6);
    }

    @Test
    void armorForgeUpgradesTwoLowestPiecesEachStack() {
        var duelist = new RoundsGame.DuelistState(UUID.randomUUID(), "Tester", 0);
        duelist.recordPerk(RoundsPerk.ARMOR_FORGE);
        assertEquals(1, duelist.armorTiers[0]);
        assertEquals(1, duelist.armorTiers[1]);
        assertEquals(0, duelist.armorTiers[2]);
        assertEquals(0, duelist.armorTiers[3]);

        duelist.recordPerk(RoundsPerk.ARMOR_FORGE);
        assertEquals(1, duelist.armorTiers[0]);
        assertEquals(1, duelist.armorTiers[1]);
        assertEquals(1, duelist.armorTiers[2]);
        assertEquals(1, duelist.armorTiers[3]);

        duelist.recordPerk(RoundsPerk.ARMOR_FORGE);
        assertEquals(2, duelist.armorTiers[0]);
        assertEquals(2, duelist.armorTiers[1]);
        assertEquals(1, duelist.armorTiers[2]);
        assertEquals(1, duelist.armorTiers[3]);
    }

    @Test
    void rollDistinctCardsReturnsEqualOddsActiveHandsAndSettingsDefaultsMatchSpec() {
        Random rng = new Random(42L);
        Set<RoundsPerk> activeSet = new HashSet<>(RoundsPerk.getActivePerks());
        for (int i = 0; i < 40; i++) {
            List<RoundsPerk> hand = RoundsPerk.rollDistinctCards(3, rng);
            assertEquals(3, hand.size());
            assertEquals(3, new HashSet<>(hand).size(), "Each card offer must contain distinct active upgrades");
            assertTrue(activeSet.containsAll(hand), "Rolled cards must ONLY come from the 5 active upgrades (never vaulted!)");
        }

        RoundsSettings s = new RoundsSettings();
        assertEquals(5, s.getRoundsToWin());
        assertEquals(2, s.getPointsPerRound());
        assertEquals(1, s.getPerksPerDraft());
        assertEquals(3, s.getCardsOffered());
        assertEquals(100, s.getPerkStrengthPercent());
        assertEquals(RoundsSettings.DraftMode.LOSER_ONLY, s.getDraftMode());
        assertTrue(s.isOpeningPerk());
        assertEquals(0, s.getDraftSeconds());
        assertEquals("Unlimited", s.getDraftTimerLabel());

        s.cycleRoundsToWin();
        assertEquals(7, s.getRoundsToWin());
        s.cyclePerkStrength();
        assertEquals(125, s.getPerkStrengthPercent());
        s.cycleDraftMode();
        assertEquals(RoundsSettings.DraftMode.BOTH_PLAYERS, s.getDraftMode());
        s.toggleOpeningPerk();
        assertFalse(s.isOpeningPerk());
        s.resetDefaults();
        assertEquals(5, s.getRoundsToWin());
        assertEquals(RoundsSettings.DraftMode.LOSER_ONLY, s.getDraftMode());
        assertEquals(0, s.getDraftSeconds());
        assertTrue(s.isOpeningPerk());

        var shieldCard = RoundsPerk.AEGIS_SHIELD.toCardEntry(100);
        assertTrue(shieldCard.tradeoffs().stream().anyMatch(line -> line.contains("Wooden Axe")),
                "Aegis Shield card should note that opponent receives a Wooden Axe");
    }

    @Test
    void twentySevenCustomArenasHaveDistinctOriginsAndRandomizerNeverRepeatsBackToBack() {
        assertEquals(27, RoundsMap.values().length);
        assertEquals(18, RoundsMap.getDuelMaps().size());
        assertEquals(6, RoundsMap.getMultiplayerMaps().size());
        assertEquals(3, RoundsMap.getTitanMaps().size());
        Set<Integer> origins = new HashSet<>();
        for (RoundsMap m : RoundsMap.values()) {
            assertTrue(origins.add(m.getOrigin().getX()), "Each map needs its own spaced X origin");
            assertEquals(m, RoundsMap.fromName(m.getId()).orElseThrow());
        }

        RoundsGame game = new RoundsGame(new io.github.landrcy.finlandia.core.PlayerStateStore());

        // 1. 2-Player Duel Pool rotation (18 maps: 6 Classic + 6 Pack 2 + 6 Pack 3 Open-Void)
        RoundsMap prev = null;
        Set<RoundsMap> seenDuel = new HashSet<>();
        for (int i = 0; i < 54; i++) {
            RoundsMap next = game.rollNextRandomMap(prev, false);
            assertFalse(next.isMultiplayer(), "2P pool must only pick compact duel arenas");
            assertFalse(next.isTitanOnly(), "2P pool must NEVER pick Titan-only arenas");
            assertTrue(next != prev, "Random map per round must never repeat the immediately previous map!");
            seenDuel.add(next);
            prev = next;
        }
        assertEquals(18, seenDuel.size(), "All 18 compact 2P ROUNDS arenas should appear in rotation");

        // 2. 3+ Player Larger FFA Pool rotation (never picks Titan-only maps until a Titan spawns!)
        prev = null;
        Set<RoundsMap> seenFfa = new HashSet<>();
        for (int i = 0; i < 18; i++) {
            RoundsMap next = game.rollNextRandomMap(prev, true, false);
            assertTrue(next.isMultiplayer(), "3+P pool must only pick larger FFA arenas");
            assertFalse(next.isTitanOnly(), "Normal FFA pool must NEVER pick Titan-only arenas");
            assertTrue(next != prev, "Random FFA map per round must never repeat back-to-back!");
            seenFfa.add(next);
            prev = next;
        }
        assertEquals(6, seenFfa.size(), "All 6 larger multiplayer FFA ROUNDS arenas should appear in rotation");

        // 3. Exclusive TITAN Raid Boss Arena rotation (ONLY unlocks when titanMode=true!)
        prev = null;
        Set<RoundsMap> seenTitan = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            RoundsMap next = game.rollNextRandomMap(prev, true, true);
            assertTrue(next.isTitanOnly(), "Titan mode must ONLY pick exclusive Titan Boss Arenas");
            assertTrue(next != prev, "Titan Boss Arena must never repeat back-to-back!");
            seenTitan.add(next);
            prev = next;
        }
        assertEquals(3, seenTitan.size(), "All 3 exclusive Titan Boss Arenas should rotate cleanly");
    }

    @Test
    void allTwentyFourArenasHaveTopStairsAndUnobstructedTunnelEntrances() {
        List<String> failures = new java.util.ArrayList<>();
        for (RoundsMap map : RoundsMap.values()) {
            RoundsArenaBuilder.Canvas c = RoundsArenaBuilder.buildCanvas(map);
            for (int[] top : c.topStepChecks) {
                int x = top[0], y = top[1], z = top[2], expectedShape = top[3];
                int actualShape = c.getShape(x, y, z);
                int blk = c.getB(x, y, z);
                if (blk == 0 || actualShape != expectedShape) {
                    failures.add(map.getId() + " topStep(" + x + "," + y + "," + z + "): blk=" + blk
                            + " shape=" + actualShape + " expected=" + expectedShape);
                }
            }
            Set<Long> stairCols = new HashSet<>();
            for (int[] cl : c.stairClearances) {
                int x = cl[0], y = cl[1], z = cl[2];
                stairCols.add((((long) (x + 256)) << 16) | (z + 256));
                for (int h = 1; h <= 3; h++) {
                    int obs = c.getB(x, y + h, z);
                    if (obs != 0) {
                        failures.add(map.getId() + " obstructed stair/entrance at (" + x + "," + (y + h) + "," + z + "): blk=" + obs);
                    }
                }
            }
            for (int[] tc : c.tunnelClearances) {
                int x = tc[0], y = tc[1], z = tc[2];
                if (stairCols.contains((((long) (x + 256)) << 16) | (z + 256))) continue;
                for (int h = 1; h <= 2; h++) {
                    int obs = c.getB(x, y + h, z);
                    if (obs != 0) {
                        failures.add(map.getId() + " obstructed tunnel corridor at (" + x + "," + (y + h) + "," + z + "): blk=" + obs);
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), "Found staircase/tunnel obstructions across 24 ROUNDS maps:\n" + String.join("\n", failures.stream().limit(40).toList()));
    }

    @Test
    void roundsPacketCodecsNeverCrashOnLongPerkStringsOrLargeLists() {
        String huge = "PlayerName: " + "Weeping Angel (x3), Berserker's Debt (x2), ".repeat(12);
        List<String> eightyPerks = new java.util.ArrayList<>();
        for (int i = 0; i < 80; i++) {
            eightyPerks.add(i == 0 ? huge : ("Perk_" + i + " (x" + (i + 1) + ")"));
        }
        List<io.github.landrcy.finlandia.network.RoundsCardOfferPayload.CardEntry> manyCards = new java.util.ArrayList<>();
        for (int i = 0; i < 70; i++) {
            manyCards.add(new io.github.landrcy.finlandia.network.RoundsCardOfferPayload.CardEntry(
                    "perk_" + i,
                    "Card " + i + " " + "X".repeat(120),
                    "RARE",
                    0xFFFFD166,
                    "minecraft:diamond_sword",
                    "Tagline " + "Y".repeat(200),
                    List.of("a".repeat(160), "b", "c", "d", "e", "f", "g", "h", "i", "j"),
                    List.of("z".repeat(160), "y", "x", "w", "v", "u", "t", "s", "r", "q"),
                    i % 2 == 0
            ));
        }

        var offer = new io.github.landrcy.finlandia.network.RoundsCardOfferPayload(
                true,
                "H".repeat(250),
                "S".repeat(300),
                12,
                30,
                manyCards,
                eightyPerks,
                "O".repeat(120),
                eightyPerks,
                1
        );
        var buf1 = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), null);
        io.github.landrcy.finlandia.network.RoundsCardOfferPayload.CODEC.encode(buf1, offer);
        var decodedOffer = io.github.landrcy.finlandia.network.RoundsCardOfferPayload.CODEC.decode(buf1);
        assertEquals(0, buf1.readableBytes(), "RoundsCardOfferPayload must consume every encoded byte cleanly");
        assertTrue(decodedOffer.open());
        assertEquals(64, decodedOffer.cards().size());
        assertEquals(64, decodedOffer.yourPerks().size());
        assertEquals(64, decodedOffer.opponentPerks().size());
        assertEquals(1, decodedOffer.rerollsRemaining());
        buf1.release();

        List<io.github.landrcy.finlandia.network.RoundsScoreHudPayload.PlayerScoreEntry> players = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) {
            players.add(new io.github.landrcy.finlandia.network.RoundsScoreHudPayload.PlayerScoreEntry(
                    "Player_" + i + "_LongName".repeat(5),
                    3,
                    1,
                    eightyPerks,
                    i == 0,
                    false
            ));
        }
        var scoreHud = new io.github.landrcy.finlandia.network.RoundsScoreHudPayload(
                true, "M".repeat(200), 7, 5, 2, players, true, true
        );
        var buf2 = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), null);
        io.github.landrcy.finlandia.network.RoundsScoreHudPayload.CODEC.encode(buf2, scoreHud);
        var decodedScore = io.github.landrcy.finlandia.network.RoundsScoreHudPayload.CODEC.decode(buf2);
        assertEquals(0, buf2.readableBytes(), "RoundsScoreHudPayload must consume every encoded byte cleanly");
        assertEquals(24, decodedScore.players().size());
        assertEquals(64, decodedScore.players().get(0).perks().size());
        buf2.release();
    }

    @Test
    void allFfaMapsHaveAtLeastEightClearSpawnsAndNoSunkenWaterTrapsAcrossAllMaps() {
        List<String> failures = new java.util.ArrayList<>();
        for (RoundsMap map : RoundsMap.values()) {
            RoundsArenaBuilder.Canvas c = RoundsArenaBuilder.buildCanvas(map);
            if (map.isMultiplayer()) {
                if (c.spawns.size() < 8) {
                    failures.add(map.getId() + " has only " + c.spawns.size() + " FFA spawns (expected >= 8)");
                }
            }
            for (int i = 0; i < c.spawns.size(); i++) {
                var sp = c.spawns.get(i);
                int rx = (int) Math.floor(sp.x - map.getOrigin().getX());
                int ry = (int) Math.floor(sp.y - map.getOrigin().getY());
                int rz = (int) Math.floor(sp.z - map.getOrigin().getZ());
                int floor = c.getB(rx, ry - 1, rz);
                if (floor == 0 || floor == 40) {
                    failures.add(map.getId() + " spawn#" + i + " (" + rx + "," + ry + "," + rz + ") has no solid floor (blk=" + floor + ")");
                }
                for (int h = 0; h < 3; h++) {
                    int head = c.getB(rx, ry + h, rz);
                    if (head != 0) {
                        failures.add(map.getId() + " spawn#" + i + " (" + rx + "," + (ry + h) + "," + rz + ") obstructed by blk=" + head);
                    }
                }
            }
            // Audit every open water voxel (water with air directly above) across all 24 maps:
            // Must NOT be surrounded solely by walls taller than waterY (zero sunken water traps!).
            for (var entry : c.voxels.entrySet()) {
                int blk = entry.getValue() & 0xFF;
                if (blk != 40) continue; // 40 == WATER
                long packed = entry.getKey();
                int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
                int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
                int rz = (int) (packed & 0xFFFFL) - 256;
                if (c.getB(rx, ry + 1, rz) != 0) continue; // sealed under-coral water pocket
                // Check BFS over connected open water to verify at least one flush dry exit (dry floor at ry with air at ry+1 & ry+2)
                int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : dirs) {
                    int nx = rx + d[0], nz = rz + d[1];
                    int nb = c.getB(nx, ry, nz);
                    if (nb != 40 && nb != 0) {
                        // Adjacent rim block at same Y as water: verify it's walkable flush (not a 1+ block high wall at ry+1)
                        int above = c.getB(nx, ry + 1, nz);
                        if (above != 0 && above != 40) {
                            // Allowed only if another cardinal edge of the pool is flush; checked via BFS below
                        }
                    }
                }
            }
            // Full flood-fill reachability check: every open water voxel must reach a flush dry tile (solid at ry, air at ry+1 & ry+2)
            Set<Long> visited = new HashSet<>();
            for (var entry : c.voxels.entrySet()) {
                if ((entry.getValue() & 0xFF) != 40) continue;
                long packed = entry.getKey();
                if (visited.contains(packed)) continue;
                int rx = (int) ((packed >>> 32) & 0xFFFFL) - 256;
                int ry = (int) ((packed >>> 16) & 0xFFFFL) - 256;
                int rz = (int) (packed & 0xFFFFL) - 256;
                if (c.getB(rx, ry + 1, rz) != 0) continue; // sealed pocket
                java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
                q.add(new int[]{rx, ry, rz});
                visited.add(packed);
                boolean hasFlushExit = false;
                while (!q.isEmpty()) {
                    int[] cur = q.poll();
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int nx = cur[0] + d[0], ny = cur[1], nz = cur[2] + d[1];
                        int nb = c.getB(nx, ny, nz);
                        if (nb == 40 && c.getB(nx, ny + 1, nz) == 0) {
                            long np = (((long) (nx + 256)) << 32) | (((long) (ny + 256)) << 16) | (nz + 256);
                            if (visited.add(np)) q.add(new int[]{nx, ny, nz});
                        } else if (nb != 0 && nb != 40
                                && c.getB(nx, ny + 1, nz) == 0
                                && c.getB(nx, ny + 2, nz) == 0) {
                            hasFlushExit = true;
                        }
                    }
                }
                if (!hasFlushExit) {
                    failures.add(map.getId() + " has a sunken/trapped water pool at (" + rx + "," + ry + "," + rz + ") with no flush dry exit!");
                }
            }
        }
        assertTrue(failures.isEmpty(), "ROUNDS spawn / water-trap audit failed:\n" + String.join("\n", failures));
        assertTrue(RoundsPerk.getActivePerks().contains(RoundsPerk.SOUL_BREAKER),
                "SOUL_BREAKER must be active in ROUNDS perk pool to counter Phoenix & Last Breath");
    }
}
