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

    public static final Identifier ELECTRIC_FENCE_ID = FinlandiaMod.id("electric_fence");
    public static final ResourceKey<Block> ELECTRIC_FENCE_KEY = ResourceKey.create(Registries.BLOCK, ELECTRIC_FENCE_ID);
    public static final ResourceKey<Item> ELECTRIC_FENCE_ITEM_KEY = ResourceKey.create(Registries.ITEM, ELECTRIC_FENCE_ID);

    public static final Identifier BRAMBLE_BRICK_ID = FinlandiaMod.id("bramble_brick");
    public static final ResourceKey<Block> BRAMBLE_BRICK_KEY = ResourceKey.create(Registries.BLOCK, BRAMBLE_BRICK_ID);
    public static final ResourceKey<Item> BRAMBLE_BRICK_ITEM_KEY = ResourceKey.create(Registries.ITEM, BRAMBLE_BRICK_ID);

    public static final Identifier AEGIS_BLOCK_ID = FinlandiaMod.id("aegis_block");
    public static final ResourceKey<Block> AEGIS_BLOCK_KEY = ResourceKey.create(Registries.BLOCK, AEGIS_BLOCK_ID);
    public static final ResourceKey<Item> AEGIS_BLOCK_ITEM_KEY = ResourceKey.create(Registries.ITEM, AEGIS_BLOCK_ID);

    public static Block NOTHING_BLOCK;
    public static Item NOTHING_BLOCK_ITEM;
    public static Block LUCKY_BLOCK;
    public static Item LUCKY_BLOCK_ITEM;
    public static Block ELECTRIC_FENCE;
    public static Item ELECTRIC_FENCE_ITEM;
    public static Block BRAMBLE_BRICK;
    public static Item BRAMBLE_BRICK_ITEM;
    public static Block AEGIS_BLOCK;
    public static Item AEGIS_BLOCK_ITEM;

    private static boolean registered = false;

    private FinlandiaBlocks() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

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

        ELECTRIC_FENCE = Registry.register(
                BuiltInRegistries.BLOCK,
                ELECTRIC_FENCE_KEY,
                new ElectricFenceBlock(BlockBehaviour.Properties.of()
                        .setId(ELECTRIC_FENCE_KEY)
                        .strength(4.0f, 12.0f)
                        .noOcclusion()
                        .noLootTable()
                        .lightLevel(state -> 11)
                        .sound(SoundType.METAL))
        );

        ELECTRIC_FENCE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                ELECTRIC_FENCE_ITEM_KEY,
                new BlockItem(ELECTRIC_FENCE, new Item.Properties()
                        .setId(ELECTRIC_FENCE_ITEM_KEY)
                        .useBlockDescriptionPrefix())
        );

        BRAMBLE_BRICK = Registry.register(
                BuiltInRegistries.BLOCK,
                BRAMBLE_BRICK_KEY,
                new BrambleBrickBlock(BlockBehaviour.Properties.of()
                        .setId(BRAMBLE_BRICK_KEY)
                        .strength(3.5f, 10.0f)
                        .noLootTable()
                        .sound(SoundType.DEEPSLATE_BRICKS))
        );

        BRAMBLE_BRICK_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                BRAMBLE_BRICK_ITEM_KEY,
                new BlockItem(BRAMBLE_BRICK, new Item.Properties()
                        .setId(BRAMBLE_BRICK_ITEM_KEY)
                        .useBlockDescriptionPrefix())
        );

        AEGIS_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                AEGIS_BLOCK_KEY,
                new AegisBlock(BlockBehaviour.Properties.of()
                        .setId(AEGIS_BLOCK_KEY)
                        .strength(2.5f, 18.0f)
                        .noLootTable()
                        .lightLevel(state -> state.getValue(AegisBlock.SHIELDED) ? 9 : 2)
                        .sound(SoundType.AMETHYST))
        );

        AEGIS_BLOCK_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                AEGIS_BLOCK_ITEM_KEY,
                new BlockItem(AEGIS_BLOCK, new Item.Properties()
                        .setId(AEGIS_BLOCK_ITEM_KEY)
                        .useBlockDescriptionPrefix())
        );
    }
}
