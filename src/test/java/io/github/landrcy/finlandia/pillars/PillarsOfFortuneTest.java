package io.github.landrcy.finlandia.pillars;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FireballRules;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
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
        io.github.landrcy.finlandia.TestBootstrap.init();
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
        assertEquals(1, PillarsOfFortuneGame.ITEM_INTERVAL_MIN_SECONDS);
        assertEquals(6, PillarsOfFortuneGame.ITEM_INTERVAL_MAX_SECONDS);
        assertEquals(20, PillarsOfFortuneGame.ITEM_INTERVAL_MIN_TICKS);
        assertEquals(120, PillarsOfFortuneGame.ITEM_INTERVAL_MAX_TICKS);

        RandomSource rng = RandomSource.create(12345L);
        int minSeen = Integer.MAX_VALUE;
        int maxSeen = Integer.MIN_VALUE;
        for (int i = 0; i < 200; i++) {
            int ticks = PillarsOfFortuneGame.rollNextItemIntervalTicks(rng);
            assertTrue(ticks >= 20 && ticks <= 120, "Interval ticks out of 1-6s range: " + ticks);
            assertEquals(0, ticks % 20, "Interval should be whole seconds");
            minSeen = Math.min(minSeen, ticks);
            maxSeen = Math.max(maxSeen, ticks);
        }
        assertEquals(20, minSeen);
        assertEquals(120, maxSeen);
    }

    @Test
    void lootPoolIncludesAllGameItemsAndWeightsFireballsAndBridgeEggsThreeTimes() {
        assertEquals(1, PillarsLootPool.NORMAL_ITEM_WEIGHT);
        assertEquals(3, PillarsLootPool.CUSTOM_ITEM_WEIGHT);
        assertEquals(3, PillarsLootPool.FIREBALL_WEIGHT);
        assertEquals(3, PillarsLootPool.BRIDGE_EGG_WEIGHT);
        assertEquals(39, PillarsLootPool.getCustomItemCount());
        assertEquals(39 * 3, PillarsLootPool.getCustomTotalWeight());
        assertTrue(PillarsLootPool.getNormalItemCount() >= 1000, "Pool should include all vanilla MC items!");
        assertEquals(PillarsLootPool.getNormalItemCount() + PillarsLootPool.getCustomTotalWeight(), PillarsLootPool.getTotalWeight());

        // Verify every single custom item factory produces a non-empty custom-flagged stack with weight 3
        for (var entry : PillarsLootPool.getCustomItems()) {
            assertEquals(3, entry.weight(), "Custom item should have 3x weight: " + entry.id());
            ItemStack built = entry.factory().apply(null);
            assertFalse(built.isEmpty(), "Custom item factory returned empty stack: " + entry.id());
        }
        // Fireball detector must NOT hijack Frozen Fireball or Throwable TNT!
        assertTrue(PillarsLootPool.isFireballItem(PillarsLootPool.createFireballItem()));
        assertFalse(PillarsLootPool.isFireballItem(BedWarsShopCatalog.createFrozenFireball()));
        assertFalse(PillarsLootPool.isFireballItem(io.github.landrcy.finlandia.tntfall.TntFallItems.createThrowableTnt(1)));

        // Verify -3 axe damage reduction on all axe tiers (Wooden 7->4, Stone/Iron/Diamond 9->6, Netherite 10->7)
        assertEquals(3.0, BedWarsShopCatalog.AXE_DAMAGE_REDUCTION);
        for (Item axeItem : new Item[]{Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE}) {
            ItemStack vanilla = new ItemStack(axeItem);
            ItemStack nerfed = new ItemStack(axeItem);
            BedWarsShopCatalog.applyAxeDamageReduction(nerfed);
            var origMods = vanilla.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
            var newMods = nerfed.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
            double origDmg = origMods.compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 1.0, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            double newDmg = newMods.compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 1.0, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            assertEquals(origDmg - 3.0, newDmg, 0.001, "Axe should deal 3 less damage: " + axeItem);
        }

        // Verify Maniac Miner / Haste Pool block-breaking speed formula (pure block speed, never attack cooldown!)
        assertEquals(1.0, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeBlockBreakSpeed(0), 0.001);
        assertEquals(1.2, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeBlockBreakSpeed(1), 0.001);
        assertEquals(1.4, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeBlockBreakSpeed(2), 0.001);
        assertEquals(1.6, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeBlockBreakSpeed(3), 0.001);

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
    void bedWarsSpecialShopAndV513FeaturesMatchSpec() {
        assertEquals(9, BedWarsShopCatalog.ShopTab.values().length);
        var specialOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
        var quickBuyOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.QUICK_BUY);
        var utilityOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.UTILITY);
        var meleeOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.MELEE);
        var toolsOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.TOOLS);
        assertEquals(22, specialOffers.size());
        assertEquals(11, utilityOffers.size());
        assertEquals(4, toolsOffers.size());

        // 1. Wind Charge: 16 for 6 Gold
        assertEquals(Items.WIND_CHARGE, BedWarsShopCatalog.WIND_CHARGE.icon());
        assertEquals(16, BedWarsShopCatalog.WIND_CHARGE.amount());
        assertEquals(6, BedWarsShopCatalog.WIND_CHARGE.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.WIND_CHARGE.currency());

        // 2. Lunge Spear: Wooden Spear, 10 Gold, Lunge III + Sharpness III, 3 max durability
        assertEquals(Items.WOODEN_SPEAR, BedWarsShopCatalog.LUNGE_SPEAR.icon());
        assertEquals(1, BedWarsShopCatalog.LUNGE_SPEAR.amount());
        assertEquals(10, BedWarsShopCatalog.LUNGE_SPEAR.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.LUNGE_SPEAR.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.LUNGE_SPEAR, BedWarsShopCatalog.LUNGE_SPEAR.special());

        // 3. Fire Stick (renamed from Blaze Rod, Fire Aspect III): 8 Gold
        assertEquals(Items.BLAZE_ROD, BedWarsShopCatalog.BLAZE_ROD.icon());
        assertEquals("Fire Stick", BedWarsShopCatalog.BLAZE_ROD.name());
        assertFalse(BedWarsShopCatalog.BLAZE_ROD.name().toLowerCase().contains("blaze"));
        assertEquals(1, BedWarsShopCatalog.BLAZE_ROD.amount());
        assertEquals(8, BedWarsShopCatalog.BLAZE_ROD.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.BLAZE_ROD.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.FIRE_BLAZE_ROD, BedWarsShopCatalog.BLAZE_ROD.special());

        // 4. Mace: 2 Emeralds (doubled in v5.6.19), 1 max durability
        assertEquals(Items.MACE, BedWarsShopCatalog.MACE.icon());
        assertEquals(1, BedWarsShopCatalog.MACE.amount());
        assertEquals(2, BedWarsShopCatalog.MACE.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.MACE.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.MACE, BedWarsShopCatalog.MACE.special());

        // 5. Trident (Loyalty I): 6 Emeralds
        assertEquals(Items.TRIDENT, BedWarsShopCatalog.TRIDENT.icon());
        assertEquals(1, BedWarsShopCatalog.TRIDENT.amount());
        assertEquals(6, BedWarsShopCatalog.TRIDENT.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.TRIDENT.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.TRIDENT_LOYALTY, BedWarsShopCatalog.TRIDENT.special());

        // 6. Lightning Arrow (Spectral Arrow): 3 for 1 Emerald
        assertEquals(Items.SPECTRAL_ARROW, BedWarsShopCatalog.LIGHTNING_ARROW.icon());
        assertEquals(3, BedWarsShopCatalog.LIGHTNING_ARROW.amount());
        assertEquals(1, BedWarsShopCatalog.LIGHTNING_ARROW.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.LIGHTNING_ARROW.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.LIGHTNING_ARROW, BedWarsShopCatalog.LIGHTNING_ARROW.special());

        // 7. Berserk Potion (5s Strength III, 5s Regen, 5s Speed II + Instant Damage) with golden-cork sprite: 1 Emerald
        assertEquals("Berserk Potion", BedWarsShopCatalog.STRENGTH_POT.name());
        assertEquals(Items.POTION, BedWarsShopCatalog.STRENGTH_POT.icon());
        assertEquals(1, BedWarsShopCatalog.STRENGTH_POT.amount());
        assertEquals(1, BedWarsShopCatalog.STRENGTH_POT.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.STRENGTH_POT.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.POTION_STRENGTH, BedWarsShopCatalog.STRENGTH_POT.special());

        // 8. Decay Grate (Copper Grate): 8 for 2 Gold, NOT named Copper Grate
        assertEquals(Items.COPPER_GRATE.weathering().unaffected(), BedWarsShopCatalog.DECAY_GRATE.icon());
        assertEquals(8, BedWarsShopCatalog.DECAY_GRATE.amount());
        assertEquals(2, BedWarsShopCatalog.DECAY_GRATE.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.DECAY_GRATE.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.DECAY_GRATE, BedWarsShopCatalog.DECAY_GRATE.special());
        assertFalse(BedWarsShopCatalog.DECAY_GRATE.name().toLowerCase().contains("copper"));

        // 9-10. Banded Knockback Sticks I & II doubled pricing (80 Iron / 20 Gold; KB III removed!)
        assertEquals(80, BedWarsShopCatalog.KB_STICK.cost());
        assertEquals(BedWarsShopCatalog.Currency.IRON, BedWarsShopCatalog.KB_STICK.currency());
        assertEquals(20, BedWarsShopCatalog.KB_STICK_2.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.KB_STICK_2.currency());
        assertTrue(meleeOffers.contains(BedWarsShopCatalog.KB_STICK));
        assertTrue(meleeOffers.contains(BedWarsShopCatalog.KB_STICK_2));
        assertTrue(specialOffers.contains(BedWarsShopCatalog.KB_STICK_2));
        assertFalse(meleeOffers.stream().anyMatch(o -> "kb_stick_3".equals(o.id())));
        assertFalse(specialOffers.stream().anyMatch(o -> "kb_stick_3".equals(o.id())));

        // 11. Sonic Boom (Warden's Heart): 1 use, 6 Emeralds (+50% in v5.6.19), 20s cooldown, 1s Slowness zoom charge, 20-block range, 7 hearts (14 HP)
        assertEquals("Sonic Boom", BedWarsShopCatalog.SONIC_BOOM.name());
        assertEquals(1, BedWarsShopCatalog.SONIC_BOOM.amount());
        assertEquals(6, BedWarsShopCatalog.SONIC_BOOM.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.SONIC_BOOM.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.SONIC_BOOM, BedWarsShopCatalog.SONIC_BOOM.special());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.SONIC_BOOM));
        var wrappedSonic = BedWarsShopCatalog.wrapDescription(BedWarsShopCatalog.SONIC_BOOM.description(), 34);
        assertTrue(wrappedSonic.size() >= 2, "Shop tooltips must wrap cleanly!");
        for (String line : wrappedSonic) {
            assertTrue(line.length() <= 34, "Wrapped tooltip line too wide: " + line);
        }
        var wrappedLong = BedWarsShopCatalog.wrapDescription(
                "A super long test tooltip description that verifies wrapping splits neatly across three or more lines without overflowing.", 34);
        assertTrue(wrappedLong.size() >= 3 && wrappedLong.stream().allMatch(l -> l.length() <= 34));
        assertEquals(20, io.github.landrcy.finlandia.bedwars.SonicBoomAbility.CHARGE_TICKS);
        assertEquals(20, io.github.landrcy.finlandia.bedwars.SonicBoomAbility.COOLDOWN_SECONDS);
        assertEquals(400, io.github.landrcy.finlandia.bedwars.SonicBoomAbility.COOLDOWN_TICKS);
        assertEquals(20.0, io.github.landrcy.finlandia.bedwars.SonicBoomAbility.RANGE_BLOCKS);
        assertEquals(14.0f, io.github.landrcy.finlandia.bedwars.SonicBoomAbility.DAMAGE_HP);
        assertTrue(io.github.landrcy.finlandia.bedwars.SonicBoomAbility.KNOCKBACK_HORIZONTAL >= 2.8);
        assertTrue(io.github.landrcy.finlandia.bedwars.SonicBoomAbility.CHARGE_SLOWNESS_AMPLIFIER >= 4);

        // 12. Slap Fish: 7 durability, Knockback IV, 6 Emeralds
        assertEquals("Slap Fish", BedWarsShopCatalog.SLAP_FISH.name());
        assertEquals(Items.COD, BedWarsShopCatalog.SLAP_FISH.icon());
        assertEquals(1, BedWarsShopCatalog.SLAP_FISH.amount());
        assertEquals(6, BedWarsShopCatalog.SLAP_FISH.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.SLAP_FISH.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.SLAP_FISH, BedWarsShopCatalog.SLAP_FISH.special());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.SLAP_FISH));

        // 13. Player Finder: Steve-skin-infused enemy-only compass, 3 Emeralds, ★ Special
        assertEquals("Player Finder", BedWarsShopCatalog.PLAYER_FINDER.name());
        assertEquals(Items.COMPASS, BedWarsShopCatalog.PLAYER_FINDER.icon());
        assertEquals(1, BedWarsShopCatalog.PLAYER_FINDER.amount());
        assertEquals(3, BedWarsShopCatalog.PLAYER_FINDER.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.PLAYER_FINDER.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.PLAYER_FINDER, BedWarsShopCatalog.PLAYER_FINDER.special());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.PLAYER_FINDER));

        // Verify all custom textures & MC 26.3 item/model assets exist on the classpath (and kb_stick_3 is gone!)
        String[] requiredAssets = {
                "assets/finlandia/textures/item/golden_cork_potion.png",
                "assets/finlandia/textures/item/kb_stick_1.png",
                "assets/finlandia/textures/item/kb_stick_2.png",
                "assets/finlandia/textures/item/sonic_boom.png",
                "assets/finlandia/items/strength_potion.json",
                "assets/finlandia/items/kb_stick_1.json",
                "assets/finlandia/items/kb_stick_2.json",
                "assets/finlandia/items/sonic_boom.json",
                "assets/finlandia/items/player_finder.json",
                "assets/finlandia/models/item/strength_potion.json",
                "assets/finlandia/models/item/kb_stick_1.json",
                "assets/finlandia/models/item/kb_stick_2.json",
                "assets/finlandia/models/item/sonic_boom.json"
        };
        for (String asset : requiredAssets) {
            assertTrue(getClass().getClassLoader().getResource(asset) != null, "Missing custom asset: " + asset);
        }
        assertTrue(getClass().getClassLoader().getResource("assets/finlandia/textures/item/kb_stick_3.png") == null,
                "kb_stick_3 texture should have been removed");
        for (int i = 0; i < 32; i++) {
            String frame = String.format("%02d", i);
            assertTrue(getClass().getClassLoader().getResource("assets/finlandia/textures/item/player_finder_" + frame + ".png") != null,
                    "Missing Player Finder frame texture " + frame);
            assertTrue(getClass().getClassLoader().getResource("assets/finlandia/models/item/player_finder_" + frame + ".json") != null,
                    "Missing Player Finder frame model " + frame);
        }

        // Verify corner cost badge tag keys & expanded 2x farther borders
        assertEquals("finlandia_shop_cost", BedWarsShopCatalog.SHOP_COST_TAG);
        assertEquals("finlandia_shop_currency", BedWarsShopCatalog.SHOP_CURRENCY_TAG);
        assertTrue(PillarsArenaBuilder.ARENA_HORIZONTAL_LIMIT >= 76);

        // 14. Bridge Egg (classic Utility & Quick Buy, 1 Emerald, every-tick continuous 2-wide bridge!)
        assertEquals("Bridge Egg", BedWarsShopCatalog.BRIDGE_EGG.name());
        assertEquals(Items.EGG, BedWarsShopCatalog.BRIDGE_EGG.icon());
        assertEquals(1, BedWarsShopCatalog.BRIDGE_EGG.amount());
        assertEquals(1, BedWarsShopCatalog.BRIDGE_EGG.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.BRIDGE_EGG.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.BRIDGE_EGG, BedWarsShopCatalog.BRIDGE_EGG.special());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.BRIDGE_EGG));
        assertTrue(quickBuyOffers.contains(BedWarsShopCatalog.BRIDGE_EGG));
        assertFalse(specialOffers.contains(BedWarsShopCatalog.BRIDGE_EGG));
        assertTrue(BedWarsShopCatalog.isBridgeEgg(BedWarsShopCatalog.createBridgeEgg()));
        assertTrue(io.github.landrcy.finlandia.core.BridgeEggTracker.INTERP_STEP_BLOCKS <= 0.35);
        assertEquals(2, io.github.landrcy.finlandia.core.BridgeEggTracker.BRIDGE_WIDTH);

        // 15. Classic Utility additions: Pop-Up Tower (24i), Bedbug (40i, 15s), Dream Defender (120i, 120s), Magic Milk (4g, 30s), Sponge x4 (3g)
        assertEquals(24, BedWarsShopCatalog.POPUP_TOWER.cost());
        assertEquals(BedWarsShopCatalog.Currency.IRON, BedWarsShopCatalog.POPUP_TOWER.currency());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.POPUP_TOWER));
        assertTrue(BedWarsShopCatalog.isPopUpTower(BedWarsShopCatalog.createPopUpTower()));

        assertEquals(40, BedWarsShopCatalog.BEDBUG.cost());
        assertEquals(BedWarsShopCatalog.Currency.IRON, BedWarsShopCatalog.BEDBUG.currency());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.BEDBUG));
        assertTrue(BedWarsShopCatalog.isBedbug(BedWarsShopCatalog.createBedbug()));
        assertEquals(15, io.github.landrcy.finlandia.bedwars.BedWarsMobTracker.BEDBUG_LIFETIME_SECONDS);

        assertEquals(120, BedWarsShopCatalog.DREAM_DEFENDER.cost());
        assertEquals(BedWarsShopCatalog.Currency.IRON, BedWarsShopCatalog.DREAM_DEFENDER.currency());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.DREAM_DEFENDER));
        assertTrue(BedWarsShopCatalog.isDreamDefender(BedWarsShopCatalog.createDreamDefender()));
        assertEquals(120, io.github.landrcy.finlandia.bedwars.BedWarsMobTracker.DREAM_DEFENDER_LIFETIME_SECONDS);

        assertEquals(4, BedWarsShopCatalog.MAGIC_MILK.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.MAGIC_MILK.currency());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.MAGIC_MILK));
        var milkStack = BedWarsShopCatalog.createMagicMilk();
        assertTrue(BedWarsShopCatalog.isMagicMilk(milkStack));
        assertFalse(milkStack.has(net.minecraft.core.component.DataComponents.USE_REMAINDER));
        assertEquals(30 * 20, io.github.landrcy.finlandia.bedwars.BedWarsSession.MAGIC_MILK_DURATION_TICKS);

        assertEquals(4, BedWarsShopCatalog.SPONGE.amount());
        assertEquals(3, BedWarsShopCatalog.SPONGE.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.SPONGE.currency());
        assertTrue(utilityOffers.contains(BedWarsShopCatalog.SPONGE));
        assertTrue(BedWarsShopCatalog.isSponge(BedWarsShopCatalog.createSponges(4)));

        // 16. Void Totem (2 Emeralds, ★ Special, concise description, -2 heart containers per activation for that life!)
        assertEquals(2, BedWarsShopCatalog.VOID_TOTEM.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.VOID_TOTEM.currency());
        assertEquals("Saves you from the Void once, then vanishes.", BedWarsShopCatalog.VOID_TOTEM.description());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.VOID_TOTEM));
        var voidTotem = BedWarsShopCatalog.createVoidTotem();
        assertTrue(BedWarsShopCatalog.isVoidTotem(voidTotem));
        assertFalse(voidTotem.has(net.minecraft.core.component.DataComponents.DEATH_PROTECTION));
        assertEquals(20, io.github.landrcy.finlandia.bedwars.BedWarsSession.VOID_TOTEM_BLINDNESS_TICKS);
        assertEquals(6.0f, io.github.landrcy.finlandia.bedwars.BedWarsSession.VOID_TOTEM_RESCUE_HP);
        assertEquals(4.0, io.github.landrcy.finlandia.bedwars.BedWarsSession.VOID_TOTEM_HEART_PENALTY_HP);

        // 17. Frozen Fireball (1 Fireball + 6 Gold, ★ Special, Slowness II 3s, walking crack stages 0..9!)
        assertEquals(6, BedWarsShopCatalog.FROZEN_FIREBALL.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.FROZEN_FIREBALL.currency());
        assertTrue(BedWarsShopCatalog.FROZEN_FIREBALL.hasExtraCost());
        assertEquals(Items.FIRE_CHARGE, BedWarsShopCatalog.FROZEN_FIREBALL.extraCostItem());
        assertEquals(1, BedWarsShopCatalog.FROZEN_FIREBALL.extraCostAmount());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.FROZEN_FIREBALL));
        assertTrue(BedWarsShopCatalog.isFrozenFireball(BedWarsShopCatalog.createFrozenFireball()));
        assertEquals(60, io.github.landrcy.finlandia.bedwars.FrozenIceTracker.SLOWNESS_TICKS);
        assertEquals(1, io.github.landrcy.finlandia.bedwars.FrozenIceTracker.SLOWNESS_AMPLIFIER);
        assertEquals(0, io.github.landrcy.finlandia.bedwars.FrozenIceTracker.crackStageForWalkTicks(1));
        assertEquals(9, io.github.landrcy.finlandia.bedwars.FrozenIceTracker.crackStageForWalkTicks(
                io.github.landrcy.finlandia.bedwars.FrozenIceTracker.WALK_SHATTER_TICKS - 1));

        // 18. Skeleton Turret (5 Gold, ★ Special, 40s lifetime, 2x slower 80t fire cadence!)
        assertEquals(5, BedWarsShopCatalog.TURRET.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.TURRET.currency());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.TURRET));
        assertTrue(BedWarsShopCatalog.isTurret(BedWarsShopCatalog.createTurret()));
        assertEquals(40, io.github.landrcy.finlandia.bedwars.BedWarsMobTracker.TURRET_LIFETIME_SECONDS);
        assertEquals(80, io.github.landrcy.finlandia.bedwars.BedWarsMobTracker.TURRET_SHOT_INTERVAL_TICKS);

        // 19. Ride Pearl (1 Ender Pearl + 3 Gold, ★ Special, ride while flying + zero pearl landing damage!)
        assertEquals(3, BedWarsShopCatalog.RIDE_PEARL.cost());
        assertEquals(BedWarsShopCatalog.Currency.GOLD, BedWarsShopCatalog.RIDE_PEARL.currency());
        assertTrue(BedWarsShopCatalog.RIDE_PEARL.hasExtraCost());
        assertEquals(Items.ENDER_PEARL, BedWarsShopCatalog.RIDE_PEARL.extraCostItem());
        assertEquals(1, BedWarsShopCatalog.RIDE_PEARL.extraCostAmount());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.RIDE_PEARL));
        assertTrue(BedWarsShopCatalog.isRidePearl(BedWarsShopCatalog.createRidePearl()));
        assertFalse(BedWarsShopCatalog.isRidePearl(new net.minecraft.world.item.ItemStack(Items.ENDER_PEARL)));

        // 20. Master Tool (5 Emeralds, in BOTH Tools & ★ Special, iron-grade Pick+Axe+Shovel+Shears, never downgrades!)
        assertEquals("Master Tool", BedWarsShopCatalog.MASTER_TOOL.name());
        assertEquals(5, BedWarsShopCatalog.MASTER_TOOL.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.MASTER_TOOL.currency());
        assertEquals(BedWarsShopCatalog.SpecialKind.MASTER_TOOL, BedWarsShopCatalog.MASTER_TOOL.special());
        assertTrue(toolsOffers.contains(BedWarsShopCatalog.MASTER_TOOL));
        assertTrue(specialOffers.contains(BedWarsShopCatalog.MASTER_TOOL));
        var masterTool = BedWarsShopCatalog.createMasterTool();
        assertTrue(BedWarsShopCatalog.isMasterTool(masterTool));
        assertFalse(BedWarsShopCatalog.isMasterTool(new net.minecraft.world.item.ItemStack(Items.IRON_PICKAXE)));
        assertEquals("Master Tool", masterTool.getHoverName().getString());
        assertTrue(masterTool.has(net.minecraft.core.component.DataComponents.UNBREAKABLE));
        var masterToolComp = masterTool.get(net.minecraft.core.component.DataComponents.TOOL);
        assertTrue(masterToolComp != null && masterToolComp.rules().size() >= 8);
        var stateCheck = new io.github.landrcy.finlandia.bedwars.BedWarsPlayerState(
                java.util.UUID.randomUUID(), io.github.landrcy.finlandia.bedwars.BedWarsTeamColor.RED);
        stateCheck.setMasterTool(true);
        stateCheck.setPickaxeTier(3);
        stateCheck.incrementVoidTotemHeartsLost();
        stateCheck.downgradeToolsOnDeath();
        assertTrue(stateCheck.hasMasterTool(), "Master Tool must never downgrade or vanish on death!");
        assertEquals(2, stateCheck.getPickaxeTier());
        assertEquals(1, stateCheck.getVoidTotemHeartsLost());
        stateCheck.resetVoidTotemHeartsLost();
        assertEquals(0, stateCheck.getVoidTotemHeartsLost());

        // 21. Bouncy Ball (32 for 1 Emerald, ★ Special, hand 0.5 heart + Bow 1 full heart + 3 bounces!)
        assertEquals("Bouncy Ball", BedWarsShopCatalog.BOUNCY_BALL.name());
        assertEquals(32, BedWarsShopCatalog.BOUNCY_BALL.amount());
        assertEquals(1, BedWarsShopCatalog.BOUNCY_BALL.cost());
        assertEquals(BedWarsShopCatalog.Currency.EMERALD, BedWarsShopCatalog.BOUNCY_BALL.currency());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.BOUNCY_BALL));
        assertTrue(BedWarsShopCatalog.isBouncyBall(BedWarsShopCatalog.createBouncyBall(32)));
        assertFalse(BedWarsShopCatalog.isBouncyBall(new ItemStack(Items.SLIME_BALL)));
        assertEquals(3, io.github.landrcy.finlandia.core.BouncyBallHelper.MAX_BOUNCES);
        assertEquals(1.0f, io.github.landrcy.finlandia.core.BouncyBallHelper.HAND_DAMAGE, 0.001f);
        assertEquals(2.0f, io.github.landrcy.finlandia.core.BouncyBallHelper.BOW_DAMAGE, 0.001f);
        assertTrue(io.github.landrcy.finlandia.core.BouncyBallHelper.BOW_MAX_SPEED
                > io.github.landrcy.finlandia.core.BouncyBallHelper.HAND_THROW_SPEED);

        // 22. Bouncy Bridge Egg (2 Bridge Eggs + 2 Bouncy Balls, ★ Special)
        assertEquals("Bouncy Bridge Egg", BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.name());
        assertEquals(1, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.amount());
        assertEquals(2, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.costs().size());
        assertEquals(2, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.costs().get(0).amount());
        assertEquals(BedWarsShopCatalog.ID_BRIDGE_EGG, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.costs().get(0).requiredCustomTag());
        assertEquals(2, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.costs().get(1).amount());
        assertEquals(BedWarsShopCatalog.ID_BOUNCY_BALL, BedWarsShopCatalog.BOUNCY_BRIDGE_EGG.costs().get(1).requiredCustomTag());
        assertTrue(specialOffers.contains(BedWarsShopCatalog.BOUNCY_BRIDGE_EGG));
        assertTrue(BedWarsShopCatalog.isBouncyBridgeEgg(BedWarsShopCatalog.createBouncyBridgeEgg(1)));
        assertFalse(BedWarsShopCatalog.isBouncyBridgeEgg(BedWarsShopCatalog.createBridgeEgg()));

        // 23. Permanent Netherite Armor (6e + 6d + 6g + 6i, unlocked dynamically ONLY after Diamond Armor!)
        var armorOffers = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.ARMOR);
        assertFalse(armorOffers.contains(BedWarsShopCatalog.NETHERITE_ARMOR),
                "Netherite Armor must not appear in base Armor tab before Diamond Armor is owned");
        assertEquals(4, BedWarsShopCatalog.NETHERITE_ARMOR.costs().size());
        assertEquals(6, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(0).amount());
        assertEquals(Items.EMERALD, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(0).item());
        assertEquals(6, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(1).amount());
        assertEquals(Items.DIAMOND, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(1).item());
        assertEquals(6, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(2).amount());
        assertEquals(Items.GOLD_INGOT, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(2).item());
        assertEquals(6, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(3).amount());
        assertEquals(Items.IRON_INGOT, BedWarsShopCatalog.NETHERITE_ARMOR.costs().get(3).item());
        stateCheck.setArmorTier(io.github.landrcy.finlandia.bedwars.BedWarsPlayerState.ARMOR_NETHERITE);
        assertEquals(4, stateCheck.getArmorTier());

        // Verify NO static Item Shop tab offer costs Diamonds anymore (replaced with 3x Gold; only Netherite Armor unlock uses Diamonds!)
        for (var tab : BedWarsShopCatalog.ShopTab.values()) {
            for (var offer : BedWarsShopCatalog.getOffersForTab(tab)) {
                for (var costEntry : offer.costs()) {
                    assertFalse(costEntry.item() == Items.DIAMOND,
                            "Item shop offer should not use Diamonds: " + offer.id());
                }
            }
        }

        // Verify dual-cost icon badge NBT tags (primary currency + extra item registry ID & count!)
        var fbBadge = BedWarsShopCatalog.createFrozenFireballPreview();
        BedWarsShopCatalog.tagShopCostBadge(fbBadge, BedWarsShopCatalog.FROZEN_FIREBALL);
        var fbTag = fbBadge.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
        assertEquals(6, fbTag.getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0));
        assertEquals("gold", fbTag.getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, ""));
        assertEquals(1, fbTag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0));
        assertEquals("minecraft:fire_charge", fbTag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, ""));

        var rpBadge = BedWarsShopCatalog.createRidePearlPreview();
        BedWarsShopCatalog.tagShopCostBadge(rpBadge, BedWarsShopCatalog.RIDE_PEARL);
        var rpTag = rpBadge.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
        assertEquals(3, rpTag.getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0));
        assertEquals("gold", rpTag.getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, ""));
        assertEquals(1, rpTag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0));
        assertEquals("minecraft:ender_pearl", rpTag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, ""));

        // Verify custom textures + MC 26.3 item/model JSONs exist on classpath (including Bouncy Ball & Bouncy Bridge Egg!)
        for (String extraAsset : new String[]{
                "assets/finlandia/textures/item/frozen_fireball.png",
                "assets/finlandia/textures/item/void_totem.png",
                "assets/finlandia/textures/item/ride_pearl.png",
                "assets/finlandia/textures/item/master_tool.png",
                "assets/finlandia/textures/item/bouncy_ball.png",
                "assets/finlandia/textures/item/bouncy_bridge_egg.png",
                "assets/finlandia/items/frozen_fireball.json",
                "assets/finlandia/items/void_totem.json",
                "assets/finlandia/items/ride_pearl.json",
                "assets/finlandia/items/master_tool.json",
                "assets/finlandia/items/bouncy_ball.json",
                "assets/finlandia/items/bouncy_bridge_egg.json",
                "assets/finlandia/models/item/frozen_fireball.json",
                "assets/finlandia/models/item/void_totem.json",
                "assets/finlandia/models/item/ride_pearl.json",
                "assets/finlandia/models/item/master_tool.json",
                "assets/finlandia/models/item/bouncy_ball.json",
                "assets/finlandia/models/item/bouncy_bridge_egg.json"
        }) {
            assertTrue(getClass().getClassLoader().getResource(extraAsset) != null, "Missing custom asset: " + extraAsset);
        }

        // ALL 22 custom items live ONLY in ★ Special (plus Melee for KB II & Tools for Master Tool) — NEVER on Quick Buy or classic Utility!
        for (BedWarsShopCatalog.ShopOffer custom : specialOffers) {
            assertFalse(quickBuyOffers.contains(custom), "Custom item should not appear on Quick Buy: " + custom.id());
            assertFalse(utilityOffers.contains(custom), "Custom item should not appear in Utility: " + custom.id());
        }

        // Base Upgrades: Speed Pool (3 Diamonds), Haste Pool (1 Diamond), & Team Chestplates (32 Diamonds!)
        assertEquals(3, io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_SPEED_COST);
        assertEquals(1, io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.BASE_HASTE_COST);
        assertEquals(32, io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.TEAM_CHESTPLATES_COST);
        assertEquals("Speed Pool", io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.SPEED_POOL_NAME);
        assertEquals("Haste Pool", io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.HASTE_POOL_NAME);
        assertEquals("Team Chestplates", io.github.landrcy.finlandia.bedwars.BedWarsUpgradeMenu.TEAM_CHESTPLATES_NAME);
        assertEquals(0, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(0, true, false));
        assertEquals(1, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(0, true, true));
        assertEquals(1, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(1, true, false));
        assertEquals(2, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(1, true, true));
        assertEquals(2, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(2, true, false));
        assertEquals(3, io.github.landrcy.finlandia.bedwars.BedWarsSession.computeEffectiveHasteLevel(2, true, true));

        // v5.6.20: Netherite Sword (2e+2d+2g+2i, unlocks after Diamond Sword), Netherite Pickaxe & Axe (Tier 5, 1e+2d+2g+2i)
        assertFalse(meleeOffers.contains(BedWarsShopCatalog.NETHERITE_SWORD),
                "Netherite Sword must unlock dynamically after buying Diamond Sword");
        assertEquals(4, BedWarsShopCatalog.NETHERITE_SWORD.costs().size());
        assertEquals(Items.EMERALD, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(0).item());
        assertEquals(2, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(0).amount());
        assertEquals(Items.DIAMOND, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(1).item());
        assertEquals(2, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(1).amount());
        assertEquals(Items.GOLD_INGOT, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(2).item());
        assertEquals(2, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(2).amount());
        assertEquals(Items.IRON_INGOT, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(3).item());
        assertEquals(2, BedWarsShopCatalog.NETHERITE_SWORD.costs().get(3).amount());

        var nethPick = BedWarsShopCatalog.nextPickaxeSpec(4).orElseThrow();
        assertEquals(Items.NETHERITE_PICKAXE, nethPick.item());
        assertEquals(4, nethPick.efficiencyLevel());
        assertEquals(4, nethPick.costs().size());
        assertEquals(1, nethPick.costs().get(0).amount());
        assertEquals(Items.EMERALD, nethPick.costs().get(0).item());
        assertEquals(2, nethPick.costs().get(1).amount());
        assertEquals(Items.DIAMOND, nethPick.costs().get(1).item());
        assertEquals(2, nethPick.costs().get(2).amount());
        assertEquals(Items.GOLD_INGOT, nethPick.costs().get(2).item());
        assertEquals(2, nethPick.costs().get(3).amount());
        assertEquals(Items.IRON_INGOT, nethPick.costs().get(3).item());
        assertTrue(BedWarsShopCatalog.nextPickaxeSpec(5).isEmpty());

        var nethAxe = BedWarsShopCatalog.nextAxeSpec(4).orElseThrow();
        assertEquals(Items.NETHERITE_AXE, nethAxe.item());
        assertEquals(4, nethAxe.efficiencyLevel());
        assertEquals(4, nethAxe.costs().size());
        assertEquals(1, nethAxe.costs().get(0).amount());
        assertEquals(Items.EMERALD, nethAxe.costs().get(0).item());
        assertEquals(2, nethAxe.costs().get(1).amount());
        assertEquals(Items.DIAMOND, nethAxe.costs().get(1).item());
        assertEquals(2, nethAxe.costs().get(2).amount());
        assertEquals(Items.GOLD_INGOT, nethAxe.costs().get(2).item());
        assertEquals(2, nethAxe.costs().get(3).amount());
        assertEquals(Items.IRON_INGOT, nethAxe.costs().get(3).item());
        assertTrue(BedWarsShopCatalog.nextAxeSpec(5).isEmpty());

        stateCheck.setPickaxeTier(5);
        stateCheck.setAxeTier(5);
        assertEquals(5, stateCheck.getPickaxeTier());
        assertEquals(5, stateCheck.getAxeTier());
        stateCheck.downgradeToolsOnDeath();
        assertEquals(4, stateCheck.getPickaxeTier(), "Netherite Pickaxe should downgrade to Diamond (tier 4) on death");
        assertEquals(4, stateCheck.getAxeTier(), "Netherite Axe should downgrade to Diamond (tier 4) on death");

        // 50% faster Decay Grate timeline: oxidize every 13t (13/26/39t), 13t pause (39..51t), 22t cracks (52..73t), vanish 74t
        var cg = Blocks.COPPER_GRATE.weathering();
        assertEquals(cg.unaffected(), io.github.landrcy.finlandia.bedwars.DecayGrateTracker.blockForAge(0));
        assertEquals(cg.unaffected(), io.github.landrcy.finlandia.bedwars.DecayGrateTracker.blockForAge(12));
        assertEquals(cg.exposed(), io.github.landrcy.finlandia.bedwars.DecayGrateTracker.blockForAge(13));
        assertEquals(cg.weathered(), io.github.landrcy.finlandia.bedwars.DecayGrateTracker.blockForAge(26));
        assertEquals(cg.oxidized(), io.github.landrcy.finlandia.bedwars.DecayGrateTracker.blockForAge(39));
        assertEquals(-1, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(39));
        assertEquals(-1, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(51));
        assertEquals(0, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(52));
        assertEquals(5, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(63));
        assertEquals(9, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(73));
        assertEquals(-1, io.github.landrcy.finlandia.bedwars.DecayGrateTracker.crackStageForAge(74));
    }
}
