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
    void deckHas14ActiveAnd26VaultedPerksWithZeroRarities() {
        assertEquals(40, RoundsPerk.values().length);
        List<RoundsPerk> active = RoundsPerk.getActivePerks();
        List<RoundsPerk> vaulted = RoundsPerk.getVaultedPerks();
        assertEquals(14, active.size(), "Exactly 14 active upgrades should be enabled");
        assertEquals(26, vaulted.size(), "All 26 legacy upgrades should be vaulted");
        assertTrue(active.containsAll(List.of(
                RoundsPerk.PERKS_PACK,
                RoundsPerk.OLD_FAITHFUL,
                RoundsPerk.SHARPENED_SWORDS,
                RoundsPerk.BEDWARS,
                RoundsPerk.DASH,
                RoundsPerk.RANDOMIZER,
                RoundsPerk.PHOENIX,
                RoundsPerk.HARD_TO_KILL_DWARF,
                RoundsPerk.SHARP_SHOOTER,
                RoundsPerk.PROTECTOR,
                RoundsPerk.THE_MACE,
                RoundsPerk.SPIDER,
                RoundsPerk.BIRDY,
                RoundsPerk.LEVEL_UP
        )));

        Set<String> ids = new HashSet<>();
        for (RoundsPerk p : RoundsPerk.values()) {
            assertTrue(ids.add(p.getId()), "Duplicate perk id: " + p.getId());
            var entry = p.toCardEntry(100);
            assertEquals("UPGRADE", entry.rarityLabel(), "No rarity tiers or levels should appear on cards");
            assertEquals(RoundsPerk.UNIFORM_CARD_ARGB, entry.rarityArgb());
            assertFalse(entry.buffs().isEmpty(), p.getId() + " should list at least 1 buff");
        }
    }

    @Test
    void allFourteenActiveUpgradesComputeExactStats() {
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

        // 4. Bedwars -> +32 Wool + 1 Fireball + Iron Boots & Leggings only (no Helmet/Chestplate!)
        var bw = RoundsPerk.computeStats(Map.of(RoundsPerk.BEDWARS, 1), 100);
        assertEquals(32, bw.woolCount());
        assertEquals(1, bw.fireballs());
        assertTrue(bw.bedwarsArmorOnly());

        // 5. Dash -> 1-use Lunge III Netherite Spear (zero hunger)
        var dash = RoundsPerk.computeStats(Map.of(RoundsPerk.DASH, 1), 100);
        assertEquals(1, dash.dashSpears());

        // 6. Randomizer -> 1 stack
        var rand = RoundsPerk.computeStats(Map.of(RoundsPerk.RANDOMIZER, 1), 100);
        assertEquals(1, rand.randomizerStacks());

        // 7. Phoenix -> 1 revive
        var phx = RoundsPerk.computeStats(Map.of(RoundsPerk.PHOENIX, 1), 100);
        assertEquals(1, phx.phoenixRevives());

        // 8. Hard to Kill Dwarf -> 50% smaller (0.50 scale), -25% HP (15.0), -25% dmg (0.75)
        var dwarf = RoundsPerk.computeStats(Map.of(RoundsPerk.HARD_TO_KILL_DWARF, 1), 100);
        assertEquals(0.50, dwarf.effectiveScale(), 1e-6);
        assertEquals(15.0, dwarf.effectiveMaxHealth(), 1e-6);
        assertEquals(0.75, dwarf.meleeDamageMultiplier(), 1e-6);
        assertEquals(0.75, dwarf.bowDamageMultiplier(), 1e-6);

        // 9. Sharp Shooter -> Bow + 2 Arrows
        var shooter = RoundsPerk.computeStats(Map.of(RoundsPerk.SHARP_SHOOTER, 1), 100);
        assertEquals(1, shooter.sharpShooterStacks());

        // 10. Protector -> 3-durability Shield
        var prot = RoundsPerk.computeStats(Map.of(RoundsPerk.PROTECTOR, 1), 100);
        assertEquals(3, prot.protectorShieldDurability());

        // 11. THE MACE -> 2-durability Wind Burst I Mace + 1 Wind Charge
        var mace = RoundsPerk.computeStats(Map.of(RoundsPerk.THE_MACE, 1), 100);
        assertEquals(2, mace.theMaceDurability());
        assertEquals(1, mace.windCharges());

        // 12. Spider -> climb/web immunity + 8 Cobwebs + -25% HP (15.0)
        var spider = RoundsPerk.computeStats(Map.of(RoundsPerk.SPIDER, 1), 100);
        assertTrue(spider.spiderAbility());
        assertEquals(8, spider.spiderCobwebs());
        assertEquals(15.0, spider.effectiveMaxHealth(), 1e-6);

        // 13. Birdy -> Elytra + 5 Fireworks + -25% HP (15.0)
        var birdy = RoundsPerk.computeStats(Map.of(RoundsPerk.BIRDY, 1), 100);
        assertTrue(birdy.birdyElytra());
        assertEquals(5, birdy.birdyFireworks());
        assertEquals(15.0, birdy.effectiveMaxHealth(), 1e-6);

        // 14. Level Up -> +4 hearts (+8 HP -> 28.0), +10% bigger (1.10), +1 dmg always, +10% speed (1.10)
        var lvl = RoundsPerk.computeStats(Map.of(RoundsPerk.LEVEL_UP, 1), 100);
        assertEquals(28.0, lvl.effectiveMaxHealth(), 1e-6);
        assertEquals(1.10, lvl.effectiveScale(), 1e-6);
        assertEquals(1.0, lvl.flatDamageBonus(), 1e-6);
        assertEquals(1.10, lvl.moveSpeedMultiplier(), 1e-6);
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
    void sixCustomArenasHaveDistinctOriginsAndRandomizerNeverRepeatsBackToBack() {
        assertEquals(6, RoundsMap.values().length);
        Set<Integer> origins = new HashSet<>();
        for (RoundsMap m : RoundsMap.values()) {
            assertTrue(origins.add(m.getOrigin().getX()), "Each map needs its own spaced X origin");
            assertEquals(m, RoundsMap.fromName(m.getId()).orElseThrow());
        }

        RoundsGame game = new RoundsGame(new io.github.landrcy.finlandia.core.PlayerStateStore());
        RoundsMap prev = null;
        Set<RoundsMap> seen = new HashSet<>();
        for (int i = 0; i < 18; i++) {
            RoundsMap next = game.rollNextRandomMap(prev);
            assertTrue(next != prev, "Random map per round must never repeat the immediately previous map!");
            seen.add(next);
            prev = next;
        }
        assertEquals(6, seen.size(), "All 6 custom ROUNDS arenas should appear in rotation");
    }
}
