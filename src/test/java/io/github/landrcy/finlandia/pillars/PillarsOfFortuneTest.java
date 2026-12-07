package io.github.landrcy.finlandia.pillars;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FireballRules;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PillarsOfFortuneTest {

    @BeforeAll
    static void bootMinecraftRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void eightDistinctBedrockPillarsWithProperSpacingAndBounds() {
        assertEquals(8, PillarsArenaBuilder.MAX_PLAYERS);
        assertEquals(8, PillarsArenaBuilder.PILLAR_COORDS.length);
        assertEquals(8, PillarsArenaBuilder.SPAWN_ASSIGNMENT_ORDER.length);
        assertEquals(8, PillarsArenaBuilder.PILLAR_COLORS.length);

        Set<String> seen = new HashSet<>();
        Set<Integer> assigned = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            int x = PillarsArenaBuilder.PILLAR_COORDS[i][0];
            int z = PillarsArenaBuilder.PILLAR_COORDS[i][1];
            assertTrue(seen.add(x + "," + z), "Duplicate pillar coordinate at index " + i);
            assertTrue(assigned.add(PillarsArenaBuilder.SPAWN_ASSIGNMENT_ORDER[i]), "Duplicate spawn index");
            assertTrue(PillarsArenaBuilder.isProtectedPillarBlock(new BlockPos(x, PillarsArenaBuilder.PILLAR_TOP_Y, z)));
            assertTrue(PillarsArenaBuilder.isProtectedPillarBlock(new BlockPos(x, PillarsArenaBuilder.PILLAR_BOTTOM_Y, z)));
            assertFalse(PillarsArenaBuilder.isProtectedPillarBlock(new BlockPos(x, PillarsArenaBuilder.PILLAR_TOP_Y + 1, z)));
        }
        assertFalse(PillarsArenaBuilder.isProtectedPillarBlock(new BlockPos(0, PillarsArenaBuilder.PILLAR_TOP_Y, 0)));
    }

    @Test
    void readyThresholdAllowsSoloPlayAndTwoThirdsRoundingForMultiplayer() {
        assertEquals(1, PillarsOfFortuneGame.requiredReadyCount(1)); // Solo play works!
        assertEquals(2, PillarsOfFortuneGame.requiredReadyCount(2));
        assertEquals(2, PillarsOfFortuneGame.requiredReadyCount(3));
        assertEquals(3, PillarsOfFortuneGame.requiredReadyCount(4));
        assertEquals(4, PillarsOfFortuneGame.requiredReadyCount(5));
        assertEquals(4, PillarsOfFortuneGame.requiredReadyCount(6));
        assertEquals(5, PillarsOfFortuneGame.requiredReadyCount(7));
        assertEquals(6, PillarsOfFortuneGame.requiredReadyCount(8));
        assertEquals(10, PillarsOfFortuneGame.ITEM_INTERVAL_MIN_SECONDS);
        assertEquals(15, PillarsOfFortuneGame.ITEM_INTERVAL_MAX_SECONDS);
        assertEquals(200, PillarsOfFortuneGame.ITEM_INTERVAL_MIN_TICKS);
        assertEquals(300, PillarsOfFortuneGame.ITEM_INTERVAL_MAX_TICKS);

        RandomSource rng = RandomSource.create(12345L);
        int minSeen = Integer.MAX_VALUE;
        int maxSeen = Integer.MIN_VALUE;
        for (int i = 0; i < 200; i++) {
            int ticks = PillarsOfFortuneGame.rollNextItemIntervalTicks(rng);
            assertTrue(ticks >= 200 && ticks <= 300, "Interval ticks out of 10-15s range: " + ticks);
            assertEquals(0, ticks % 20, "Interval should be whole seconds");
            minSeen = Math.min(minSeen, ticks);
            maxSeen = Math.max(maxSeen, ticks);
        }
        assertEquals(200, minSeen);
        assertEquals(300, maxSeen);
    }

    @Test
    void lootPoolIncludesAllGameItemsAndWeightsFireballsAndBridgeEggsThreeTimes() {
        assertEquals(1, PillarsLootPool.NORMAL_ITEM_WEIGHT);
        assertEquals(3, PillarsLootPool.FIREBALL_WEIGHT);
        assertEquals(3, PillarsLootPool.BRIDGE_EGG_WEIGHT);
        assertTrue(PillarsLootPool.getNormalItemCount() >= 1000, "Pool should include all vanilla MC items!");
        assertEquals(PillarsLootPool.getNormalItemCount() + 6, PillarsLootPool.getTotalWeight());

        var normals = PillarsLootPool.getNormalItems();
        assertFalse(normals.contains(Items.AIR), "Pool must never contain AIR");
        assertFalse(normals.contains(Items.FIRE_CHARGE), "FIRE_CHARGE is upgraded to the 3x Fireball entry");
        assertTrue(normals.contains(Items.DIAMOND_SWORD));
        assertTrue(normals.contains(Items.WIND_CHARGE));
        assertTrue(normals.contains(Items.ENDER_PEARL));
        assertTrue(normals.contains(Items.EGG));
        assertTrue(normals.contains(Items.ELYTRA));
        assertTrue(normals.contains(Items.TNT));
    }

    @Test
    void fireballOnlyDestroysSoftBlocksAndSparesHardDefenses() {
        // Soft blocks -> destroyed
        assertTrue(FireballRules.isFireballDestructible(Blocks.WOOL.red().defaultBlockState(), true));
        assertTrue(FireballRules.isFireballDestructible(Blocks.OAK_PLANKS.defaultBlockState(), true));
        assertTrue(FireballRules.isFireballDestructible(Blocks.DIRT.defaultBlockState(), false));
        assertTrue(FireballRules.isFireballDestructible(Blocks.LADDER.defaultBlockState(), true));

        // Hard blocks -> NEVER destroyed by Fireballs!
        assertFalse(FireballRules.isFireballDestructible(Blocks.BEDROCK.defaultBlockState(), false));
        assertFalse(FireballRules.isFireballDestructible(Blocks.OBSIDIAN.defaultBlockState(), false));
        assertFalse(FireballRules.isFireballDestructible(Blocks.END_STONE.defaultBlockState(), false));
        assertFalse(FireballRules.isFireballDestructible(Blocks.END_STONE.defaultBlockState(), true));
        assertFalse(FireballRules.isFireballDestructible(Blocks.TERRACOTTA.defaultBlockState(), true));
        assertFalse(FireballRules.isFireballDestructible(Blocks.COBBLESTONE.defaultBlockState(), false));
        assertFalse(FireballRules.isFireballDestructible(Blocks.STONE.defaultBlockState(), false));
        assertFalse(FireballRules.isFireballDestructible(Blocks.GLASS.defaultBlockState(), true));
        assertFalse(FireballRules.isFireballDestructible(Blocks.STAINED_GLASS.red().defaultBlockState(), true));
    }

    @Test
    void bedWarsSpecialShopHasCustomNonHypixelItemsWindChargeAndLungeSpear() {
        assertEquals(9, BedWarsShopCatalog.ShopTab.values().length);
        var specialOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
        assertEquals(2, specialOffers.size());

        // Wind Charge: 16 for 6 Gold
        assertEquals(Items.WIND_CHARGE, BedWarsShopCatalog.WIND_CHARGE.icon());
        assertEquals(16, BedWarsShopCatalog.WIND_CHARGE.amount());
        assertEquals(6, BedWarsShopCatalog.WIND_CHARGE.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.WIND_CHARGE.currency());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.WIND_CHARGE));
        assertTrue(BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY)
                .contains(BedWarsShopCatalog.WIND_CHARGE));

        // Lunge Spear: Wooden Spear, 5 Gold, Lunge III + Sharpness III, 3 max durability
        assertEquals(Items.WOODEN_SPEAR, BedWarsShopCatalog.LUNGE_SPEAR.icon());
        assertEquals(1, BedWarsShopCatalog.LUNGE_SPEAR.amount());
        assertEquals(5, BedWarsShopCatalog.LUNGE_SPEAR.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.LUNGE_SPEAR.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.LUNGE_SPEAR, BedWarsShopCatalog.LUNGE_SPEAR.special());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.LUNGE_SPEAR));
        assertTrue(BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY)
                .contains(BedWarsShopCatalog.LUNGE_SPEAR));

        // Classic Utility tab stays pure Hypixel (no custom Special items)
        var utilityOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.UTILITY);
        assertFalse(utilityOffers.contains(BedWarsShopCatalog.WIND_CHARGE));
        assertFalse(utilityOffers.contains(BedWarsShopCatalog.LUNGE_SPEAR));
    }
}
