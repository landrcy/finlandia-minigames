package io.github.landrcy.finlandia.block;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers Finlandia custom blocks &amp; block items.
 */
public final class FinlandiaBlocks {

    public static final Identifier NOTHING_BLOCK_ID = FinlandiaMod.id("nothing_block");
    public static final ResourceKey<Block> NOTHING_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, NOTHING_BLOCK_ID);
    public static final ResourceKey<Item> NOTHING_BLOCK_ITEM_KEY = ResourceKey.create(Registries.ITEM, NOTHING_BLOCK_ID);

    public static final Identifier LUCKY_BLOCK_ID = FinlandiaMod.id("lucky_block");
    public static final ResourceKey<Block> LUCKY_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, LUCKY_BLOCK_ID);
    public static final ResourceKey<Item> LUCKY_BLOCK_ITEM_KEY = ResourceKey.create(Registries.ITEM, LUCKY_BLOCK_ID);

    public static Block NOTHING_BLOCK;
    public static Item NOTHING_BLOCK_ITEM;
    public static Block LUCKY_BLOCK;
    public static Item LUCKY_BLOCK_ITEM;

    private FinlandiaBlocks() {}

    public static void register() {
        NOTHING_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                NOTHING_BLOCK_KEY,
                new NothingBlock(BlockBehaviour.Properties.of()
                        .setId(NOTHING_BLOCK_KEY)
                        .strength(-1.0f, 3600000.0f)
                        .noOcclusion()
                        .noLootTable()
                        .sound(SoundType.GLASS)
                        .isValidSpawn((state, getter, pos, type) -> false)
                        .isSuffocating((state, getter, pos) -> false)
                        .isViewBlocking((state, getter, pos, aabb) -> false))
        );

        NOTHING_BLOCK_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                NOTHING_BLOCK_ITEM_KEY,
                new BlockItem(NOTHING_BLOCK, new Item.Properties()
                        .setId(NOTHING_BLOCK_ITEM_KEY)
                        .useBlockDescriptionPrefix())
        );

        LUCKY_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                LUCKY_BLOCK_KEY,
                new LuckyBlock(BlockBehaviour.Properties.of()
                        .setId(LUCKY_BLOCK_KEY)
                        .strength(0.45f, 6.0f)
                        .noLootTable()
                        .sound(SoundType.WOOD))
        );

        LUCKY_BLOCK_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                LUCKY_BLOCK_ITEM_KEY,
                new BlockItem(LUCKY_BLOCK, new Item.Properties()
                        .setId(LUCKY_BLOCK_ITEM_KEY)
                        .useBlockDescriptionPrefix())
        );
    }
}
