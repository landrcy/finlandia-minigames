package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PitTest {

    @BeforeAll
    static void init() {
        TestBootstrap.init();
    }

    @Test
    void perksAndBountyThresholdsAreConfiguredCleanly() {
        assertEquals(6, PitPerk.values().length);
        assertEquals(3, PitPerk.MAX_ACTIVE_PERKS);
        assertEquals(0, PitPerk.GOLDEN_HEADS.getGoldCost());

        Set<String> ids = new HashSet<>();
        for (PitPerk perk : PitPerk.values()) {
            assertTrue(ids.add(perk.getId()), "Duplicate perk id: " + perk.getId());
            assertTrue(perk.getGoldCost() >= 0);
        }

        assertEquals(0, PitGame.bountyForStreak(0));
        assertEquals(0, PitGame.bountyForStreak(4));
        assertEquals(50, PitGame.bountyForStreak(5));
        assertEquals(50, PitGame.bountyForStreak(9));
        assertEquals(100, PitGame.bountyForStreak(10));
        assertEquals(250, PitGame.bountyForStreak(15));
        assertEquals(500, PitGame.bountyForStreak(25));
    }

    @Test
    void goldenHeadTaggingAndShopOffersAreValid() {
        ItemStack ghead = PitGame.createGoldenHead();
        assertTrue(PitGame.isGoldenHead(ghead));
        assertFalse(PitGame.isGoldenHead(new ItemStack(Items.PLAYER_HEAD)));
        assertFalse(PitGame.isGoldenHead(new ItemStack(Items.GOLDEN_APPLE)));
        assertFalse(PitGame.isGoldenHead(ItemStack.EMPTY));

        assertEquals(12, PitShopMenu.OFFERS.size());
        Set<Integer> slots = new HashSet<>();
        for (PitShopMenu.ShopOffer offer : PitShopMenu.OFFERS) {
            assertTrue(offer.slot() >= 0 && offer.slot() < 27, "Shop slot out of bounds: " + offer.slot());
            assertTrue(slots.add(offer.slot()), "Duplicate Pit shop slot: " + offer.slot());
            assertTrue(offer.goldCost() > 0);
            assertTrue(offer.count() >= 1);
        }

        ItemStack unbSword = PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1);
        assertTrue(unbSword.has(DataComponents.UNBREAKABLE), "Pit Diamond Sword must be unbreakable");
        ItemStack gapples = PitShopMenu.makeUnbreakable(Items.GOLDEN_APPLE, 2);
        assertFalse(gapples.has(DataComponents.UNBREAKABLE), "Consumables should not carry UNBREAKABLE");
    }

    @Test
    void skyDomeSpawnSitsSafelyOnWalkwayOutsideDropOculus() {
        BlockPos center = PitArenaBuilder.PRIMARY_CENTER;
        Vec3 spawn = PitArenaBuilder.getSkyDomeSpawn(center);
        assertEquals(center.getY() + PitArenaBuilder.DOME_OFFSET_Y + 1.0, spawn.y, 0.01);
        double distFromAxis = Math.hypot(spawn.x - (center.getX() + 0.5), spawn.z - (center.getZ() + 0.5));
        assertTrue(distFromAxis > PitArenaBuilder.DOME_HOLE_RADIUS + 1.0,
                "Sky-Dome spawn must not drop straight into the oculus hole");
        assertTrue(distFromAxis < PitArenaBuilder.DOME_RADIUS - 1.0,
                "Sky-Dome spawn must sit comfortably inside the Sky-Dome walkway");
    }
}
