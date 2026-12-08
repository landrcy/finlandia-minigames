package io.github.landrcy.finlandia.ffa;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.hub.HubItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FfaTest {

    @BeforeAll
    static void bootstrapRegistry() {
        io.github.landrcy.finlandia.TestBootstrap.init();
    }

    @Test
    void arenaSliceIsExactly16By16RandomChunksAnd256By256Blocks() {
        FfaArenaSlice slice = new FfaArenaSlice(1, 16, 16, 120, -80, 62, 84);
        assertEquals(16, FfaArenaSlice.CHUNKS_PER_SIDE);
        assertEquals(256, FfaArenaSlice.TOTAL_CHUNKS);
        assertEquals(256, FfaArenaSlice.SIZE_BLOCKS);
        assertEquals(600, FfaGame.ROTATION_INTERVAL_SECONDS);
        assertEquals(12_000, FfaGame.ROTATION_INTERVAL_TICKS);

        List<ChunkPos> chunks = slice.getChunks();
        assertEquals(256, chunks.size());
        assertEquals(256, new HashSet<>(chunks).size(), "All 256 chunks (16x16) must be distinct!");

        assertEquals(16 * 16, slice.minBlockX());
        assertEquals(32 * 16 - 1, slice.maxBlockX());
        assertEquals(16 * 16, slice.minBlockZ());
        assertEquals(32 * 16 - 1, slice.maxBlockZ());
        assertEquals(120, slice.sourceOriginChunkX());
        assertEquals(-80, slice.sourceOriginChunkZ());

        assertTrue(slice.isBlockInside(new BlockPos(slice.minBlockX(), 70, slice.minBlockZ())));
        assertTrue(slice.isBlockInside(new BlockPos(slice.maxBlockX(), 70, slice.maxBlockZ())));
        assertFalse(slice.isBlockInside(new BlockPos(slice.minBlockX() - 1, 70, slice.minBlockZ())));
        assertFalse(slice.isBlockInside(new BlockPos(slice.maxBlockX() + 1, 70, slice.minBlockZ())));
        assertFalse(slice.isBlockInside(new BlockPos(slice.minBlockX(), 70, slice.minBlockZ() - 1)));
        assertFalse(slice.isBlockInside(new BlockPos(slice.minBlockX(), 70, slice.maxBlockZ() + 1)));

        assertTrue(slice.skyDropY() >= slice.maxSurfaceY() + 40,
                "Sky-drop spawn height must sit high above terrain for Elytra gliding!");

        RandomSource rng = RandomSource.create(12345L);
        for (int i = 0; i < 40; i++) {
            Vec3 drop = slice.pickSkyDropPos(rng);
            assertTrue(slice.isPositionInside(drop.x, drop.z));
            assertEquals(slice.skyDropY(), drop.y, 0.001);
        }
    }

    @Test
    void sanitizerBlocksAllCommandOpBarrierSpawnEggAndNestedExploitItems() {
        List<ItemStack> banned = List.of(
                new ItemStack(Items.COMMAND_BLOCK),
                new ItemStack(Items.CHAIN_COMMAND_BLOCK),
                new ItemStack(Items.REPEATING_COMMAND_BLOCK),
                new ItemStack(Items.COMMAND_BLOCK_MINECART),
                new ItemStack(Items.STRUCTURE_BLOCK),
                new ItemStack(Items.STRUCTURE_VOID),
                new ItemStack(Items.JIGSAW),
                new ItemStack(Items.TEST_BLOCK),
                new ItemStack(Items.TEST_INSTANCE_BLOCK),
                new ItemStack(Items.BARRIER),
                new ItemStack(Items.LIGHT),
                new ItemStack(Items.DEBUG_STICK),
                new ItemStack(Items.KNOWLEDGE_BOOK),
                new ItemStack(Items.BEDROCK),
                new ItemStack(Items.SPAWNER),
                new ItemStack(Items.TRIAL_SPAWNER),
                new ItemStack(Items.VAULT),
                new ItemStack(Items.ZOMBIE_SPAWN_EGG),
                new ItemStack(Items.CREEPER_SPAWN_EGG),
                new ItemStack(Items.WITHER_SPAWN_EGG),
                HubItems.createGameMenuStar()
        );
        for (ItemStack st : banned) {
            assertTrue(FfaKitSanitizer.isBannedItem(st), "Expected banned FFA item: " + st.getItem());
        }
        if (FinlandiaBlocks.NOTHING_BLOCK != null) {
            assertTrue(FfaKitSanitizer.isBannedItem(new ItemStack(FinlandiaBlocks.NOTHING_BLOCK)));
        }

        // Nested Shulker Box containing a Command Block must be blocked
        ItemStack badShulker = new ItemStack(Items.SHULKER_BOX);
        badShulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
                List.of(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.COMMAND_BLOCK))));
        assertTrue(FfaKitSanitizer.isBannedItem(badShulker));

        // Nested Bundle containing a Barrier must be blocked
        ItemStack badBundle = new ItemStack(Items.BUNDLE);
        badBundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(
                List.of(net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.BARRIER)))));
        assertTrue(FfaKitSanitizer.isBannedItem(badBundle));

        // Creative Ctrl+Middle-Click BLOCK_ENTITY_DATA payload must be blocked
        ItemStack nbtChest = new ItemStack(Items.CHEST);
        CompoundTag tag = new CompoundTag();
        tag.putString("CustomName", "hacked");
        nbtChest.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityTypes.CHEST, tag));
        assertTrue(FfaKitSanitizer.isBannedItem(nbtChest));
    }

    @Test
    void sanitizerAllowsLegitimatePvpGearAndDefaultKit() {
        List<ItemStack> allowed = List.of(
                new ItemStack(Items.NETHERITE_SWORD),
                new ItemStack(Items.NETHERITE_SPEAR),
                new ItemStack(Items.MACE),
                new ItemStack(Items.BOW),
                new ItemStack(Items.CROSSBOW),
                new ItemStack(Items.TRIDENT),
                new ItemStack(Items.ELYTRA),
                new ItemStack(Items.FIREWORK_ROCKET, 32),
                new ItemStack(Items.WIND_CHARGE, 64),
                new ItemStack(Items.ENDER_PEARL, 16),
                new ItemStack(Items.GOLDEN_APPLE, 16),
                new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2),
                new ItemStack(Items.TOTEM_OF_UNDYING),
                new ItemStack(Items.SHIELD),
                new ItemStack(Items.DIAMOND_HELMET),
                new ItemStack(Items.NETHERITE_CHESTPLATE),
                new ItemStack(Items.OBSIDIAN, 64),
                new ItemStack(Items.END_CRYSTAL, 16),
                new ItemStack(Items.WATER_BUCKET)
        );
        for (ItemStack st : allowed) {
            assertFalse(FfaKitSanitizer.isBannedItem(st), "Expected allowed PvP item: " + st.getItem());
        }

        FfaKitSanitizer.KitSnapshot def = FfaKitSanitizer.createDefaultKit();
        assertFalse(def.isEmpty());
        assertEquals(36, def.mainSlots().size());
        assertTrue(def.mainSlots().get(0).is(Items.DIAMOND_SWORD));
        assertTrue(def.mainSlots().get(1).is(Items.DIAMOND_AXE));
        assertTrue(def.mainSlots().get(2).is(Items.BOW));
        assertTrue(def.mainSlots().get(10).is(Items.DIAMOND_PICKAXE));
        assertTrue(def.head().is(Items.DIAMOND_HELMET));
        assertTrue(def.chest().is(Items.DIAMOND_CHESTPLATE));
        assertTrue(def.legs().is(Items.DIAMOND_LEGGINGS));
        assertTrue(def.feet().is(Items.DIAMOND_BOOTS));
        for (ItemStack st : def.mainSlots()) {
            assertFalse(FfaKitSanitizer.isBannedItem(st));
        }

        // All damageable armor, weapons, tools & shields MUST be stamped Unbreakable!
        assertTrue(def.mainSlots().get(0).has(DataComponents.UNBREAKABLE), "Diamond sword must be Unbreakable");
        assertTrue(def.mainSlots().get(1).has(DataComponents.UNBREAKABLE), "Diamond axe must be Unbreakable");
        assertTrue(def.mainSlots().get(2).has(DataComponents.UNBREAKABLE), "Bow must be Unbreakable");
        assertTrue(def.mainSlots().get(10).has(DataComponents.UNBREAKABLE), "Pickaxe must be Unbreakable");
        assertTrue(def.head().has(DataComponents.UNBREAKABLE), "Helmet must be Unbreakable");
        assertTrue(def.chest().has(DataComponents.UNBREAKABLE), "Chestplate must be Unbreakable");
        assertTrue(def.legs().has(DataComponents.UNBREAKABLE), "Leggings must be Unbreakable");
        assertTrue(def.feet().has(DataComponents.UNBREAKABLE), "Boots must be Unbreakable");
        assertTrue(def.offhand().has(DataComponents.UNBREAKABLE), "Shield must be Unbreakable");
        assertTrue(FfaKitSanitizer.cleanCopy(new ItemStack(Items.NETHERITE_AXE)).has(DataComponents.UNBREAKABLE));
        assertTrue(FfaKitSanitizer.cleanCopy(new ItemStack(Items.ELYTRA)).has(DataComponents.UNBREAKABLE));
        assertTrue(FfaKitSanitizer.cleanCopy(new ItemStack(Items.MACE)).has(DataComponents.UNBREAKABLE));
    }

    @Test
    void ffaOpenVoidBufferIs50BlocksAndInfiniteRefillExcludesTotems() {
        FfaArenaSlice slice = new FfaArenaSlice(1, 24, 24, 100, 100, 62, 84);
        assertEquals(50, FfaArenaSlice.OUT_OF_BOUNDS_VOID_BUFFER);
        assertEquals(50, FfaGame.OUT_OF_BOUNDS_VOID_BUFFER);
        assertEquals(40, FfaGame.OUT_OF_BOUNDS_WITHER_TICKS, "Out-of-bounds Wither duration must be 2 seconds (40 ticks)!");

        // Inside 16x16 chunk arena -> 0 outside distance, no Wither
        assertEquals(0.0, slice.distanceOutsideArena(slice.centerX(), slice.centerZ()), 0.001);
        assertFalse(slice.isInOutOfBoundsWitherZone(slice.centerX(), slice.centerZ()));

        // 1 block outside -> pure open void, NO Wither yet
        assertFalse(slice.isInOutOfBoundsWitherZone(slice.minBlockX() - 1.0, slice.centerZ()));
        // Exactly 50 blocks outside -> still within 50-block buffer, NO Wither yet
        assertFalse(slice.isInOutOfBoundsWitherZone(slice.minBlockX() - 50.0, slice.centerZ()));
        // 51 blocks outside -> triggers Wither warning zone!
        assertTrue(slice.isInOutOfBoundsWitherZone(slice.minBlockX() - 51.0, slice.centerZ()));
        assertTrue(slice.isInOutOfBoundsWitherZone(slice.maxBlockX() + 52.0, slice.centerZ()));
        assertTrue(slice.isInOutOfBoundsWitherZone(slice.centerX(), slice.minBlockZ() - 51.0));
        assertTrue(slice.isInOutOfBoundsWitherZone(slice.centerX(), slice.maxBlockZ() + 52.0));

        // Infinite stack classification: Wind Charges / Pearls / Arrows / Gapples / Blocks / Buckets YES, Totems & Gear NO!
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.WIND_CHARGE, 16)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.ENDER_PEARL, 4)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.ARROW, 32)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.GOLDEN_APPLE, 8)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.COBBLESTONE, 64)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.COBWEB, 16)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.WATER_BUCKET)));
        assertTrue(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.FIREWORK_ROCKET, 16)));

        assertFalse(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.TOTEM_OF_UNDYING)),
                "Totems of Undying must NEVER auto-refill — they refresh ONLY on kill!");
        assertFalse(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.DIAMOND_SWORD)));
        assertFalse(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.DIAMOND_CHESTPLATE)));
        assertFalse(FfaKitSanitizer.isInfiniteRefillItem(new ItemStack(Items.SHIELD)));
    }
}
