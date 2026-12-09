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
    void deckHas26UniquePerksAcrossAllFiveRarities() {
        assertEquals(26, RoundsPerk.values().length);
        Set<String> ids = new HashSet<>();
        Set<RoundsPerk.Rarity> rarities = new HashSet<>();
        for (RoundsPerk p : RoundsPerk.values()) {
            assertTrue(ids.add(p.getId()), "Duplicate perk id: " + p.getId());
            rarities.add(p.getRarity());
            var entry = p.toCardEntry(100);
            assertFalse(entry.buffs().isEmpty(), p.getId() + " should list at least 1 buff");
        }
        assertEquals(5, rarities.size(), "All 5 rarities should be represented");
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
    void rollDistinctCardsReturnsUniqueHandsAndSettingsDefaultsMatchSpec() {
        Random rng = new Random(42L);
        for (int i = 0; i < 30; i++) {
            List<RoundsPerk> hand = RoundsPerk.rollDistinctCards(5, rng);
            assertEquals(5, hand.size());
            assertEquals(5, new HashSet<>(hand).size(), "Each card offer must contain distinct perks");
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
