package io.github.landrcy.finlandia.tntfall;

import io.github.landrcy.finlandia.TestBootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LeavesBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TntFallTest {

    @BeforeAll
    static void init() {
        TestBootstrap.init();
    }

    @Test
    void threeThemedMultiLayeredMapsHaveExpectedScalesAndDecks() {
        assertEquals(3, TntFallMapSize.values().length);
        assertEquals(4, TntFallMapSize.SMALL_DUNES.getMaxPlayers());
        assertEquals(2, TntFallMapSize.SMALL_DUNES.getStarterDecks());
        assertEquals(3, TntFallMapSize.SMALL_DUNES.getMidDecks());

        assertEquals(8, TntFallMapSize.CLASSIC_VOLCANIC.getMaxPlayers());
        assertEquals(2, TntFallMapSize.CLASSIC_VOLCANIC.getStarterDecks());
        assertEquals(3, TntFallMapSize.CLASSIC_VOLCANIC.getMidDecks());

        assertEquals(12, TntFallMapSize.MEGA_RAINBOW.getMaxPlayers());
        assertEquals(3, TntFallMapSize.MEGA_RAINBOW.getStarterDecks());
        assertEquals(3, TntFallMapSize.MEGA_RAINBOW.getMidDecks());

        assertEquals(TntFallMapSize.CLASSIC_VOLCANIC, TntFallMapSize.SMALL_DUNES.next());
        assertEquals(TntFallMapSize.MEGA_RAINBOW, TntFallMapSize.CLASSIC_VOLCANIC.next());
        assertEquals(TntFallMapSize.SMALL_DUNES, TntFallMapSize.MEGA_RAINBOW.next());
    }

    @Test
    void allEightCustomExplosivesPlusMeleeWeaponsHaveDistinctTagsAndCustomModels() {
        List<ItemStack> items = List.of(
                TntFallItems.createAutoTnt(2),
                TntFallItems.createThrowableTnt(2),
                TntFallItems.createClusterTnt(2),
                TntFallItems.createLaunchTnt(2),
                TntFallItems.createTntBow(),
                TntFallItems.createNukeTnt(1),
                TntFallItems.createBlackHoleTnt(1),
                TntFallItems.createLandmine(2),
                TntFallItems.createAirstrikeBeacon(1),
                TntFallItems.createTntSword(),
                TntFallItems.createExplosiveMace()
        );
        Set<String> ids = new HashSet<>();
        for (ItemStack st : items) {
            String id = TntFallItems.getItemId(st);
            assertFalse(id.isEmpty(), "Every TNT Fall item must have a finlandia_tntfall_item tag");
            assertTrue(ids.add(id), "Duplicate TNT Fall item tag: " + id);
        }
        assertEquals(11, ids.size());
        assertTrue(TntFallItems.isTntBow(TntFallItems.createTntBow()));
        assertFalse(TntFallItems.isTntBow(new ItemStack(Items.BOW)));
        assertTrue(TntFallItems.isTntSword(TntFallItems.createTntSword()));
        assertFalse(TntFallItems.isTntSword(new ItemStack(Items.IRON_SWORD)));
        assertTrue(TntFallItems.isExplosiveMace(TntFallItems.createExplosiveMace()));
        assertFalse(TntFallItems.isExplosiveMace(new ItemStack(Items.MACE)));
        assertEquals(0.0f, TntFallGame.TntType.TNT_SWORD.selfDamageMult, 0.001f);
        assertEquals(0.0f, TntFallGame.TntType.EXPLOSIVE_MACE.selfDamageMult, 0.001f);
    }

    @Test
    void chestLootGuaranteesDecayingLeavesAsOnlyBridgingBlocksAndIncludesAllEightCustomTnts() {
        RandomSource rng = RandomSource.create(424242L);
        Set<String> seenCustom = new HashSet<>();

        for (TntFallLootTable.ChestTier tier : TntFallLootTable.ChestTier.values()) {
            for (int i = 0; i < 120; i++) {
                List<ItemStack> loot = TntFallLootTable.generateLoot(tier, rng, null);
                boolean hasLeaves = false;
                for (ItemStack st : loot) {
                    String id = TntFallItems.getItemId(st);
                    if (!id.isEmpty()) {
                        seenCustom.add(id);
                    }
                    if (st.getItem() instanceof BlockItem bi) {
                        boolean isLeaves = bi.getBlock() instanceof LeavesBlock;
                        boolean isAllowedExplosiveBlock = TntFallItems.isAnyCustomExplosive(st) || st.is(Items.TNT);
                        assertTrue(isLeaves || isAllowedExplosiveBlock,
                                "Unexpected non-leaf/non-TNT building block in TNT Fall chest: " + st.getItem());
                        if (isLeaves) hasLeaves = true;
                    }
                }
                assertTrue(hasLeaves, "Every TNT Fall chest (" + tier + ") must guarantee Decaying Bridge Leaves!");
            }
        }

        // Verify ALL 8 custom TNT items + Auto-Lit TNT + TNT Sword + Explosive Mace + Leaf Bridge appear naturally!
        for (String expected : List.of(
                TntFallItems.ID_LEAF_BRIDGE,
                TntFallItems.ID_AUTO_TNT,
                TntFallItems.ID_THROWABLE_TNT,
                TntFallItems.ID_CLUSTER_TNT,
                TntFallItems.ID_LAUNCH_TNT,
                TntFallItems.ID_TNT_BOW,
                TntFallItems.ID_NUKE_TNT,
                TntFallItems.ID_BLACKHOLE_TNT,
                TntFallItems.ID_LANDMINE,
                TntFallItems.ID_AIRSTRIKE,
                TntFallItems.ID_TNT_SWORD,
                TntFallItems.ID_EXPLOSIVE_MACE
        )) {
            assertTrue(seenCustom.contains(expected), "Missing TNT Fall item from chest loot tables: " + expected);
        }
    }

    @Test
    void pacingConstantsAndReadyFormulaMatchLockedSpec() {
        assertEquals(160, TntFallGame.LEAF_DECAY_MIN_TICKS, "Leaf decay min = 8.0s (160t)");
        assertEquals(200, TntFallGame.LEAF_DECAY_MAX_TICKS, "Leaf decay max = 10.0s (200t)");
        assertEquals(40, TntFallGame.TntType.NORMAL.fuseTicks, "Auto-lit TNT snappy 2.0s fuse");
        assertEquals(60, TntFallGame.CHEST_REFILL_SECONDS);
        assertEquals(35, TntFallGame.COLLAPSE_PHASE1_SECONDS);
        assertEquals(90, TntFallGame.COLLAPSE_PHASE2_SECONDS);
        assertEquals(1.5f, TntFallGame.LAUNCH_TNT_MAX_SELF_DAMAGE, 0.001f);

        assertEquals(1, TntFallGame.requiredReadyCount(1));
        assertEquals(2, TntFallGame.requiredReadyCount(2));
        assertEquals(2, TntFallGame.requiredReadyCount(3));
        assertEquals(6, TntFallGame.requiredReadyCount(8));
        assertEquals(8, TntFallGame.requiredReadyCount(12));
    }

    @Test
    void tntBowHasAllFourPullAnimationAssets() throws Exception {
        ClassLoader cl = TntFallItems.class.getClassLoader();
        try (var in = cl.getResourceAsStream("assets/finlandia/items/tntfall_tnt_bow.json")) {
            assertTrue(in != null, "Missing items/tntfall_tnt_bow.json");
            String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("minecraft:using_item"), "TNT Bow must switch on using_item");
            assertTrue(json.contains("minecraft:use_duration"), "TNT Bow must dispatch on use_duration");
            assertTrue(json.contains("finlandia:item/tntfall_tnt_bow_pulling_0"));
            assertTrue(json.contains("finlandia:item/tntfall_tnt_bow_pulling_1"));
            assertTrue(json.contains("finlandia:item/tntfall_tnt_bow_pulling_2"));
        }
        for (String res : List.of(
                "assets/finlandia/models/item/tntfall_tnt_bow.json",
                "assets/finlandia/models/item/tntfall_tnt_bow_pulling_0.json",
                "assets/finlandia/models/item/tntfall_tnt_bow_pulling_1.json",
                "assets/finlandia/models/item/tntfall_tnt_bow_pulling_2.json",
                "assets/finlandia/textures/item/tntfall_tnt_bow.png",
                "assets/finlandia/textures/item/tntfall_tnt_bow_pulling_0.png",
                "assets/finlandia/textures/item/tntfall_tnt_bow_pulling_1.png",
                "assets/finlandia/textures/item/tntfall_tnt_bow_pulling_2.png",
                "assets/finlandia/textures/item/tntfall_tnt_sword.png",
                "assets/finlandia/textures/item/tntfall_explosive_mace.png"
        )) {
            assertTrue(cl.getResource(res) != null, "Missing TNT Fall sprite/model resource: " + res);
        }
    }

    @Test
    void fallingChaosParametersAndShockwavesAreBoosted() {
        assertEquals(10, TntFallGame.EARLY_TREMOR_SECONDS, "Early outer rim tremors start at 10s");
        for (TntFallGame.TntType type : TntFallGame.TntType.values()) {
            assertTrue(type.supportRadius > type.blastRadius,
                    "Shockwave avalanche radius must exceed blast core for " + type);
            assertTrue(type.flingBlocks >= 10,
                    "Every TNT Fall explosive should fling >= 10 real gravity blocks (" + type + ")");
        }
        TntFallGame game = new TntFallGame(null);
        assertTrue(game.getHorizontalCascadeChance() >= 0.35 && game.getHorizontalCascadeChance() <= 0.45);
        assertTrue(game.getDeckSmashThroughChance() >= 0.50);
    }
}
