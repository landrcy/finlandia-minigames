package io.github.landrcy.finlandia.skywars;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyWarsTest {

    @Test
    void chestTierWeightsMatchExactStarterAndMainProbabilities() {
        assertEquals(5, SkyWarsChestTier.values().length);

        // Starter: 80% Common, 10% Uncommon, 5% Rare, 4% Epic, 1% Legendary
        assertEquals(80, SkyWarsChestTier.COMMON.getStarterWeight());
        assertEquals(10, SkyWarsChestTier.UNCOMMON.getStarterWeight());
        assertEquals(5, SkyWarsChestTier.RARE.getStarterWeight());
        assertEquals(4, SkyWarsChestTier.EPIC.getStarterWeight());
        assertEquals(1, SkyWarsChestTier.LEGENDARY.getStarterWeight());

        // Main (Mid): 0% Common, 50% Uncommon, 25% Rare, 18% Epic, 7% Legendary
        assertEquals(0, SkyWarsChestTier.COMMON.getMainWeight());
        assertEquals(50, SkyWarsChestTier.UNCOMMON.getMainWeight());
        assertEquals(25, SkyWarsChestTier.RARE.getMainWeight());
        assertEquals(18, SkyWarsChestTier.EPIC.getMainWeight());
        assertEquals(7, SkyWarsChestTier.LEGENDARY.getMainWeight());

        int starterSum = 0;
        int mainSum = 0;
        for (SkyWarsChestTier tier : SkyWarsChestTier.values()) {
            starterSum += tier.getStarterWeight();
            mainSum += tier.getMainWeight();
        }
        assertEquals(100, starterSum);
        assertEquals(100, mainSum);
    }

    @Test
    void monteCarloRollsMatchStarterAndMainRarityDistributions() {
        RandomSource rng = RandomSource.create(26032026L);
        int samples = 20_000;

        Map<SkyWarsChestTier, Integer> starterCounts = new EnumMap<>(SkyWarsChestTier.class);
        Map<SkyWarsChestTier, Integer> mainCounts = new EnumMap<>(SkyWarsChestTier.class);
        for (SkyWarsChestTier t : SkyWarsChestTier.values()) {
            starterCounts.put(t, 0);
            mainCounts.put(t, 0);
        }

        for (int i = 0; i < samples; i++) {
            SkyWarsChestTier st = SkyWarsChestTier.roll(rng, false);
            starterCounts.merge(st, 1, Integer::sum);

            SkyWarsChestTier mt = SkyWarsChestTier.roll(rng, true);
            mainCounts.merge(mt, 1, Integer::sum);
        }

        // Starter island empirical frequencies (within +/-1.2% tolerance for N=20,000)
        assertEquals(0.80, starterCounts.get(SkyWarsChestTier.COMMON) / (double) samples, 0.012);
        assertEquals(0.10, starterCounts.get(SkyWarsChestTier.UNCOMMON) / (double) samples, 0.012);
        assertEquals(0.05, starterCounts.get(SkyWarsChestTier.RARE) / (double) samples, 0.012);
        assertEquals(0.04, starterCounts.get(SkyWarsChestTier.EPIC) / (double) samples, 0.012);
        assertEquals(0.01, starterCounts.get(SkyWarsChestTier.LEGENDARY) / (double) samples, 0.006);

        // Main island empirical frequencies: STRICTLY ZERO Common chests!
        assertEquals(0, mainCounts.get(SkyWarsChestTier.COMMON), "Main island chests must NEVER roll Common (0%)!");
        assertEquals(0.50, mainCounts.get(SkyWarsChestTier.UNCOMMON) / (double) samples, 0.015);
        assertEquals(0.25, mainCounts.get(SkyWarsChestTier.RARE) / (double) samples, 0.015);
        assertEquals(0.18, mainCounts.get(SkyWarsChestTier.EPIC) / (double) samples, 0.015);
        assertEquals(0.07, mainCounts.get(SkyWarsChestTier.LEGENDARY) / (double) samples, 0.010);
    }

    @Test
    void arenaHasThreeChestsPerStarterIslandAndMoreOnMainIslandAcrossAllThirteenMaps() {
        assertEquals(13, SkyWarsMapSize.values().length);
        assertEquals(SkyWarsMapSize.MINI_CLOCKWORK, SkyWarsMapSize.fromName("clockwork").orElseThrow());
        assertEquals(SkyWarsMapSize.MINI_CLOCKWORK, SkyWarsMapSize.fromName("mini").orElseThrow());
        assertEquals(SkyWarsMapSize.SMALL, SkyWarsMapSize.fromName("small").orElseThrow());
        assertEquals(SkyWarsMapSize.SMALL, SkyWarsMapSize.fromName("cherry").orElseThrow());
        assertEquals(SkyWarsMapSize.SMALL_AQUEDUCT, SkyWarsMapSize.fromName("aqueduct").orElseThrow());
        assertEquals(SkyWarsMapSize.SMALL_AQUEDUCT, SkyWarsMapSize.fromName("sunken_aqueduct").orElseThrow());
        assertEquals(SkyWarsMapSize.MEDIUM, SkyWarsMapSize.fromName("medium").orElseThrow());
        assertEquals(SkyWarsMapSize.MEDIUM, SkyWarsMapSize.fromName("frostspire").orElseThrow());
        assertEquals(SkyWarsMapSize.MEDIUM_CITADEL, SkyWarsMapSize.fromName("citadel").orElseThrow());
        assertEquals(SkyWarsMapSize.MEDIUM_CITADEL, SkyWarsMapSize.fromName("shattered_citadel").orElseThrow());
        assertEquals(SkyWarsMapSize.LARGE, SkyWarsMapSize.fromName("large").orElseThrow());
        assertEquals(SkyWarsMapSize.LARGE, SkyWarsMapSize.fromName("magma").orElseThrow());
        assertEquals(SkyWarsMapSize.LARGE_JADE, SkyWarsMapSize.fromName("jade").orElseThrow());
        assertEquals(SkyWarsMapSize.LARGE_JADE, SkyWarsMapSize.fromName("jade_pagoda_gorge").orElseThrow());
        assertEquals(SkyWarsMapSize.MEGA_AETHERIUM, SkyWarsMapSize.fromName("mega").orElseThrow());
        assertEquals(SkyWarsMapSize.MEGA_AETHERIUM, SkyWarsMapSize.fromName("aetherium").orElseThrow());
        assertEquals(SkyWarsMapSize.SHATTERED_EARTH, SkyWarsMapSize.fromName("earth").orElseThrow());
        assertEquals(SkyWarsMapSize.SHATTERED_EARTH, SkyWarsMapSize.fromName("shattered_earth").orElseThrow());
        assertEquals(SkyWarsMapSize.HEAVEN_HELL, SkyWarsMapSize.fromName("heaven_hell").orElseThrow());
        assertEquals(SkyWarsMapSize.HEAVEN_HELL, SkyWarsMapSize.fromName("heaven").orElseThrow());
        assertEquals(SkyWarsMapSize.SOLAR_SYSTEM, SkyWarsMapSize.fromName("solar").orElseThrow());
        assertEquals(SkyWarsMapSize.SOLAR_SYSTEM, SkyWarsMapSize.fromName("planets").orElseThrow());
        assertEquals(SkyWarsMapSize.VERITY, SkyWarsMapSize.fromName("verity").orElseThrow());
        assertEquals(SkyWarsMapSize.VERITY, SkyWarsMapSize.fromName("smiley").orElseThrow());
        assertEquals(SkyWarsMapSize.ISHOWSPEED, SkyWarsMapSize.fromName("ishowspeed").orElseThrow());
        assertEquals(SkyWarsMapSize.ISHOWSPEED, SkyWarsMapSize.fromName("cr7").orElseThrow());
        assertTrue(SkyWarsMapSize.fromName("invalid").isEmpty());

        assertEquals(4, SkyWarsMapSize.MINI_CLOCKWORK.getMaxPlayers());
        assertEquals(8, SkyWarsMapSize.SMALL.getMaxPlayers());
        assertEquals(8, SkyWarsMapSize.SMALL_AQUEDUCT.getMaxPlayers());
        assertEquals(8, SkyWarsMapSize.MEDIUM.getMaxPlayers());
        assertEquals(8, SkyWarsMapSize.MEDIUM_CITADEL.getMaxPlayers());
        assertEquals(8, SkyWarsMapSize.LARGE.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.LARGE_JADE.getMaxPlayers());
        assertEquals(16, SkyWarsMapSize.MEGA_AETHERIUM.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.SHATTERED_EARTH.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.HEAVEN_HELL.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.SOLAR_SYSTEM.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.VERITY.getMaxPlayers());
        assertEquals(12, SkyWarsMapSize.ISHOWSPEED.getMaxPlayers());

        assertTrue(SkyWarsMapSize.SMALL.getStarterDist() < SkyWarsMapSize.MEDIUM.getStarterDist());
        assertTrue(SkyWarsMapSize.MEDIUM.getStarterDist() < SkyWarsMapSize.LARGE.getStarterDist());
        assertTrue(SkyWarsMapSize.MINI_CLOCKWORK.getStarterDist() < SkyWarsMapSize.SMALL_AQUEDUCT.getStarterDist());
        assertTrue(SkyWarsMapSize.SMALL_AQUEDUCT.getStarterDist() < SkyWarsMapSize.MEDIUM_CITADEL.getStarterDist());
        assertTrue(SkyWarsMapSize.MEDIUM_CITADEL.getStarterDist() < SkyWarsMapSize.LARGE_JADE.getStarterDist());
        assertTrue(SkyWarsMapSize.LARGE_JADE.getStarterDist() < SkyWarsMapSize.MEGA_AETHERIUM.getStarterDist());

        assertEquals(16, SkyWarsArenaBuilder.MAX_PLAYERS);
        assertEquals(3, SkyWarsArenaBuilder.CHESTS_PER_STARTER_ISLAND);

        for (SkyWarsMapSize size : SkyWarsMapSize.values()) {
            List<SkyWarsArenaBuilder.ChestAnchor> starter = SkyWarsArenaBuilder.getStarterChestAnchors(size);
            List<SkyWarsArenaBuilder.ChestAnchor> main = SkyWarsArenaBuilder.getMainChestAnchors(size);
            List<SkyWarsArenaBuilder.ChestAnchor> all = SkyWarsArenaBuilder.getAllChestAnchors(size);

            assertEquals(size.getExpectedStarterChestCount(), starter.size(), size + " starter chest count mismatch");
            assertEquals(size.getMidChestCount(), main.size(), size + " mid chest count mismatch");
            assertTrue(main.size() > SkyWarsArenaBuilder.CHESTS_PER_STARTER_ISLAND,
                    size + ": Main island must have more chests than each starter island");
            assertEquals(size.getExpectedTotalChestCount(), all.size(), size + " total chest count mismatch");

            int expectedPads = (size == SkyWarsMapSize.SHATTERED_EARTH) ? 18 : 0;
            assertEquals(expectedPads, SkyWarsArenaBuilder.getLaunchPads(size).size(), size + " launch pad count mismatch");

            // Verify spawn assignment order covers every island 0..maxPlayers-1 exactly once
            int[] spawnOrder = SkyWarsArenaBuilder.getSpawnAssignmentOrder(size);
            assertEquals(size.getMaxPlayers(), spawnOrder.length, size + ": spawn order length mismatch");
            Set<Integer> seenIslands = new HashSet<>();
            for (int idx : spawnOrder) {
                assertTrue(idx >= 0 && idx < size.getMaxPlayers(), size + ": invalid spawn index " + idx);
                assertTrue(seenIslands.add(idx), size + ": duplicate spawn index " + idx);
            }

            // Verify EXACTLY 3 starter chests per starter island (0..maxPlayers-1) and all coordinates are distinct
            Map<Integer, Integer> perIsland = new HashMap<>();
            Set<BlockPos> uniquePos = new HashSet<>();
            for (SkyWarsArenaBuilder.ChestAnchor anchor : all) {
                assertTrue(uniquePos.add(anchor.pos()), size + ": Duplicate chest anchor at " + anchor.pos());
                assertTrue(SkyWarsArenaBuilder.isWithinBuildBounds(anchor.pos()), size + ": Chest outside bounds: " + anchor.pos());
                if (!anchor.isMainChest()) {
                    perIsland.merge(anchor.islandIndex(), 1, Integer::sum);
                }
            }
            assertEquals(size.getMaxPlayers(), perIsland.size(), size + ": Expected " + size.getMaxPlayers() + " starter islands");
            for (int i = 0; i < size.getMaxPlayers(); i++) {
                assertEquals(3, perIsland.get(i), size + ": Starter island " + i + " must have exactly 3 chests");
            }
        }
        assertFalse(SkyWarsArenaBuilder.isWithinBuildBounds(new BlockPos(0, SkyWarsArenaBuilder.VOID_Y - 1, 0)));
    }

    @Test
    void perChestRestockStartsAt60sAndIncreasesBy10sWithNoMaxCap() {
        assertEquals(60, SkyWarsGame.INITIAL_RESTOCK_SECONDS);
        assertEquals(10, SkyWarsGame.RESTOCK_INCREMENT_SECONDS);

        assertEquals(60, SkyWarsGame.restockDurationSeconds(0));  // 1:00
        assertEquals(70, SkyWarsGame.restockDurationSeconds(1));  // 1:10
        assertEquals(80, SkyWarsGame.restockDurationSeconds(2));  // 1:20
        assertEquals(90, SkyWarsGame.restockDurationSeconds(3));  // 1:30 (no cap!)
        assertEquals(160, SkyWarsGame.restockDurationSeconds(10)); // 2:40

        assertEquals(1, SkyWarsGame.requiredReadyCount(1)); // Solo ready!
        assertEquals(2, SkyWarsGame.requiredReadyCount(2));
        assertEquals(2, SkyWarsGame.requiredReadyCount(3));
        assertEquals(3, SkyWarsGame.requiredReadyCount(4));
        assertEquals(3, SkyWarsGame.requiredReadyCount(5));
        assertEquals(4, SkyWarsGame.requiredReadyCount(6));
        assertEquals(5, SkyWarsGame.requiredReadyCount(8));
    }

    @Test
    void skyWarsChestsNeverSpawnLeatherArmorOrAxes() {
        io.github.landrcy.finlandia.TestBootstrap.init();

        RandomSource rng = RandomSource.create(5212026L);
        int spearsSeen = 0;
        for (SkyWarsChestTier tier : SkyWarsChestTier.values()) {
            for (int i = 0; i < 400; i++) {
                var loot = SkyWarsLootTable.generateLoot(tier, rng, null);
                boolean hasBlock = false;
                for (var stack : loot) {
                    assertFalse(SkyWarsLootTable.isLeatherArmor(stack),
                            "SkyWars chest (" + tier + ") must NEVER contain leather armor: " + stack);
                    assertFalse(SkyWarsLootTable.isAxe(stack),
                            "SkyWars chest (" + tier + ") must NEVER contain an axe: " + stack);
                    if (stack.getItem() instanceof net.minecraft.world.item.BlockItem) {
                        hasBlock = true;
                    }
                    if (SkyWarsLootTable.isSpear(stack)) {
                        spearsSeen++;
                    }
                }
                assertTrue(hasBlock, "Every SkyWars chest (" + tier + ") must contain building blocks");
            }
        }
        assertTrue(spearsSeen > 100, "Spears should continue spawning across SkyWars chests");
        assertEquals(32, SkyWarsGame.STARTER_STONE_COUNT, "Players must start SkyWars with 32 Stone blocks!");
    }
}
