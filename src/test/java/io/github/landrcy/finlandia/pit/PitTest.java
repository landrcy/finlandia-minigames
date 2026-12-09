package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PitTest {

    @BeforeAll
    static void init() {
        TestBootstrap.init();
    }

    @Test
    void perksAndBountyThresholdsAreConfiguredCleanly() {
        assertEquals(14, PitPerk.values().length);
        assertEquals(3, PitPerk.MAX_ACTIVE_PERKS);
        assertEquals(0, PitPerk.GOLDEN_HEADS.getGoldCost());
        assertEquals(200, PitGame.SPAWN_CHANNEL_TICKS);

        Set<String> ids = new HashSet<>();
        for (PitPerk perk : PitPerk.values()) {
            assertTrue(ids.add(perk.getId()), "Duplicate perk id: " + perk.getId());
            assertTrue(perk.getGoldCost() >= 0);
            assertNotNull(perk.getIcon());
            assertFalse(perk.getDescription().isBlank());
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
    void goldenHeadTaggingAndExpandedShopOffersAreValid() {
        ItemStack ghead = PitGame.createGoldenHead();
        assertTrue(PitGame.isGoldenHead(ghead));
        assertFalse(PitGame.isGoldenHead(new ItemStack(Items.PLAYER_HEAD)));
        assertFalse(PitGame.isGoldenHead(new ItemStack(Items.GOLDEN_APPLE)));
        assertFalse(PitGame.isGoldenHead(ItemStack.EMPTY));

        ItemStack mace = PitGame.createOneUsePitMace();
        assertTrue(mace.is(Items.MACE));
        assertEquals(1, mace.get(DataComponents.MAX_DAMAGE));

        ItemStack fb = PitGame.createPitFireball(2);
        assertTrue(fb.is(Items.FIRE_CHARGE));
        assertEquals(2, fb.getCount());

        assertEquals(26, PitShopMenu.OFFERS.size());
        Set<Integer> slots = new HashSet<>();
        Set<String> offerIds = new HashSet<>();
        for (PitShopMenu.ShopOffer offer : PitShopMenu.OFFERS) {
            assertTrue(offer.slot() >= 0 && offer.slot() < PitShopMenu.CONTAINER_SIZE,
                    "Shop slot out of bounds: " + offer.slot());
            assertTrue(slots.add(offer.slot()), "Duplicate Pit shop slot: " + offer.slot());
            assertTrue(offerIds.add(offer.id()), "Duplicate Pit shop offer id: " + offer.id());
            assertTrue(offer.goldCost() > 0);
            assertTrue(offer.count() >= 1);
        }

        ItemStack unbSword = PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1);
        assertTrue(unbSword.has(DataComponents.UNBREAKABLE), "Pit Diamond Sword must be unbreakable");
        ItemStack gapples = PitShopMenu.makeUnbreakable(Items.GOLDEN_APPLE, 2);
        assertFalse(gapples.has(DataComponents.UNBREAKABLE), "Consumables should not carry UNBREAKABLE");

        // v5.6.23: 7 progressive Pit Gear Upgrade tracks up to enchanted Netherite + instant auto-pop Golden Head perk
        assertEquals(7, PitGearUpgrade.values().length);
        Set<Integer> upgradeSlots = new HashSet<>();
        for (PitGearUpgrade track : PitGearUpgrade.values()) {
            assertTrue(upgradeSlots.add(track.getMenuSlot()), "Duplicate gear upgrade slot: " + track);
            assertTrue(track.getMaxTier() >= 4, "Track should have at least 4 tiers: " + track);
            int prevCost = 0;
            for (PitGearUpgrade.TierSpec tier : track.getTiers()) {
                assertTrue(tier.goldCost() > prevCost, "Tier costs should strictly increase: " + track);
                prevCost = tier.goldCost();
            }
            assertTrue(track.nextTier(track.getMaxTier()).isEmpty());
        }
        assertEquals(Items.NETHERITE_SWORD, PitGearUpgrade.SWORD.currentTierSpec(5).orElseThrow().item());
        assertEquals(Items.NETHERITE_CHESTPLATE, PitGearUpgrade.CHESTPLATE.currentTierSpec(4).orElseThrow().item());
        assertTrue(PitPerk.GOLDEN_HEADS.getDescription().toLowerCase().contains("instantly pop"));
    }

    @Test
    void masterToolTextureMatchesVanillaToolProportions() throws Exception {
        try (InputStream in = PitTest.class.getResourceAsStream("/assets/finlandia/textures/item/master_tool.png")) {
            assertNotNull(in, "master_tool.png resource must exist");
            BufferedImage img = ImageIO.read(in);
            assertEquals(16, img.getWidth());
            assertEquals(16, img.getHeight());
            // Outer border margins y=0 and y=15 must stay transparent just like vanilla Minecraft tools
            for (int x = 0; x < 16; x++) {
                assertEquals(0, (img.getRGB(x, 0) >>> 24), "Top row should stay clean like vanilla tools");
                assertEquals(0, (img.getRGB(x, 15) >>> 24), "Bottom row should stay clean like vanilla tools");
            }
            // Vanilla oak wooden handle pixel at (3,13) must be opaque
            assertEquals(255, (img.getRGB(3, 13) >>> 24), "Vanilla wooden handle pixel must be present");
        }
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
