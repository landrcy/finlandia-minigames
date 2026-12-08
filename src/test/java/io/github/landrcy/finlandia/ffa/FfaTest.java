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
        assertTrue(def.head().is(Items.DIAMOND_HELMET));
        assertTrue(def.chest().is(Items.DIAMOND_CHESTPLATE));
        assertTrue(def.legs().is(Items.DIAMOND_LEGGINGS));
        assertTrue(def.feet().is(Items.DIAMOND_BOOTS));
        for (ItemStack st : def.mainSlots()) {
            assertFalse(FfaKitSanitizer.isBannedItem(st));
        }
    }
}
