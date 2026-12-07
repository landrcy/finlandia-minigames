package io.github.landrcy.finlandia.skywars;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Generates tiered SkyWars chest loot across all 5 rarity levels
 * ({@link SkyWarsChestTier#COMMON} through {@link SkyWarsChestTier#LEGENDARY}).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>EVERY chest (every rarity, Starter and Main) ALWAYS includes building blocks!</li>
 *   <li>Higher rarity scales armor, weapons, tools, healing, and utility dramatically upward.</li>
 *   <li>{@link SkyWarsChestTier#LEGENDARY} always includes enchanted Netherite gear and
 *       sometimes includes Firework Rockets (with Elytra/Crossbow) and/or a Mace!</li>
 * </ul>
 */
public final class SkyWarsLootTable {

    private SkyWarsLootTable() {}

    public static void fillChest(
            ChestBlockEntity chest,
            SkyWarsChestTier tier,
            RandomSource rng,
            HolderLookup.Provider registries
    ) {
        chest.clearContent();
        chest.applyComponents(
                DataComponentMap.builder().set(DataComponents.CUSTOM_NAME, tier.createChestTitle()).build(),
                DataComponentPatch.EMPTY
        );
        List<ItemStack> items = generateLoot(tier, rng, registries);
        scatterIntoContainer(chest, items, rng);
        chest.setChanged();
    }

    public static List<ItemStack> generateLoot(
            SkyWarsChestTier tier,
            RandomSource rng,
            HolderLookup.Provider registries
    ) {
        return switch (tier) {
            case COMMON -> generateCommon(rng);
            case UNCOMMON -> generateUncommon(rng, registries);
            case RARE -> generateRare(rng, registries);
            case EPIC -> generateEpic(rng, registries);
            case LEGENDARY -> generateLegendary(rng, registries);
        };
    }

    public static boolean containsBuildingBlocks(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack st = container.getItem(i);
            if (!st.isEmpty() && st.getItem() instanceof BlockItem) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemStack> generateCommon(RandomSource rng) {
        List<ItemStack> loot = new ArrayList<>();
        // Guaranteed building blocks (16..24)
        Item block = pick(rng, Items.OAK_PLANKS, Items.COBBLESTONE, Items.SPRUCE_PLANKS, Items.STONE);
        loot.add(new ItemStack(block, 16 + rng.nextInt(9)));

        // Basic melee weapon or tool
        loot.add(new ItemStack(pick(rng, Items.WOODEN_SWORD, Items.STONE_SWORD, Items.STONE_AXE)));
        if (rng.nextInt(100) < 60) {
            loot.add(new ItemStack(pick(rng, Items.STONE_PICKAXE, Items.WOODEN_PICKAXE)));
        }

        // 1 basic armor piece (leather or gold)
        loot.add(new ItemStack(pick(rng,
                Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS,
                Items.GOLDEN_HELMET, Items.GOLDEN_BOOTS)));

        // Basic food + light throwable/utility
        loot.add(new ItemStack(pick(rng, Items.BREAD, Items.COOKED_BEEF, Items.APPLE), 3 + rng.nextInt(3)));
        if (rng.nextInt(100) < 65) {
            loot.add(new ItemStack(pick(rng, Items.SNOWBALL, Items.EGG), 4 + rng.nextInt(5)));
        } else {
            loot.add(new ItemStack(Items.FISHING_ROD));
        }
        return loot;
    }

    private static List<ItemStack> generateUncommon(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> loot = new ArrayList<>();
        // Guaranteed building blocks (24..32)
        Item block = pick(rng, Items.STONE_BRICKS, Items.OAK_PLANKS, Items.WOOL.white(), Items.COBBLESTONE);
        loot.add(new ItemStack(block, 24 + rng.nextInt(9)));

        // Iron weapon (occasionally Sharpness I)
        ItemStack weapon = new ItemStack(pick(rng, Items.IRON_SWORD, Items.IRON_AXE, Items.STONE_SWORD));
        if (weapon.is(Items.IRON_SWORD) && rng.nextInt(100) < 35) {
            enchant(weapon, registries, Enchantments.SHARPNESS, 1);
        }
        loot.add(weapon);

        // 1..2 Chainmail or Iron armor pieces
        int armorCount = 1 + rng.nextInt(2);
        for (int i = 0; i < armorCount; i++) {
            ItemStack piece = new ItemStack(pick(rng,
                    Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS,
                    Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS));
            if (rng.nextInt(100) < 25) {
                enchant(piece, registries, Enchantments.PROTECTION, 1);
            }
            loot.add(piece);
        }

        // Utility & consumables
        loot.add(new ItemStack(Items.COOKED_BEEF, 5 + rng.nextInt(4)));
        if (rng.nextInt(100) < 50) {
            loot.add(new ItemStack(Items.GOLDEN_APPLE, 1));
        }
        if (rng.nextInt(100) < 55) {
            loot.add(new ItemStack(Items.BOW));
            loot.add(new ItemStack(Items.ARROW, 8));
        } else {
            int utilRoll = rng.nextInt(3);
            if (utilRoll == 0) {
                loot.add(new ItemStack(Items.WATER_BUCKET));
            } else if (utilRoll == 1) {
                loot.add(new ItemStack(Items.IRON_PICKAXE));
            } else {
                loot.add(new ItemStack(Items.EGG, 8));
            }
        }
        return loot;
    }

    private static List<ItemStack> generateRare(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> loot = new ArrayList<>();
        // Guaranteed building blocks (28..40)
        Item block = pick(rng, Items.STONE_BRICKS, Items.END_STONE, Items.OAK_PLANKS);
        loot.add(new ItemStack(block, 28 + rng.nextInt(13)));

        // Strong weapon: enchanted Iron or clean Diamond
        ItemStack weapon;
        if (rng.nextInt(100) < 55) {
            weapon = new ItemStack(Items.DIAMOND_SWORD);
            if (rng.nextInt(100) < 35) {
                enchant(weapon, registries, Enchantments.SHARPNESS, 1);
            }
        } else {
            weapon = new ItemStack(Items.IRON_SWORD);
            enchant(weapon, registries, Enchantments.SHARPNESS, 1 + rng.nextInt(2));
        }
        loot.add(weapon);

        // 1..2 Enchanted Iron or Diamond armor pieces
        int armorCount = 1 + rng.nextInt(2);
        for (int i = 0; i < armorCount; i++) {
            ItemStack piece;
            if (rng.nextInt(100) < 45) {
                piece = new ItemStack(pick(rng, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
                        Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS));
                if (rng.nextInt(100) < 30) {
                    enchant(piece, registries, Enchantments.PROTECTION, 1);
                }
            } else {
                piece = new ItemStack(pick(rng, Items.IRON_HELMET, Items.IRON_CHESTPLATE,
                        Items.IRON_LEGGINGS, Items.IRON_BOOTS));
                enchant(piece, registries, Enchantments.PROTECTION, 1 + rng.nextInt(2));
            }
            loot.add(piece);
        }

        // Healing + pearl/bow/wind charges
        loot.add(new ItemStack(Items.GOLDEN_APPLE, 1 + rng.nextInt(2)));
        if (rng.nextInt(100) < 45) {
            loot.add(new ItemStack(Items.ENDER_PEARL, 1));
        }
        if (rng.nextInt(100) < 50) {
            ItemStack bow = new ItemStack(Items.BOW);
            enchant(bow, registries, Enchantments.POWER, 1);
            loot.add(bow);
            loot.add(new ItemStack(Items.ARROW, 12));
        } else {
            loot.add(new ItemStack(Items.WIND_CHARGE, 4 + rng.nextInt(4)));
        }
        if (rng.nextInt(100) < 45) {
            loot.add(createSplashOrDrinkPotion(MobEffects.SPEED, 30 * 20, 1, 0x7CAFC6, "Speed II Potion (30s)"));
        } else {
            loot.add(new ItemStack(pick(rng, Items.WATER_BUCKET, Items.LAVA_BUCKET)));
        }
        return loot;
    }

    private static List<ItemStack> generateEpic(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> loot = new ArrayList<>();
        // Guaranteed building blocks (32..48)
        loot.add(new ItemStack(pick(rng, Items.STONE_BRICKS, Items.END_STONE, Items.POLISHED_BLACKSTONE_BRICKS),
                32 + rng.nextInt(17)));

        // High-tier enchanted Diamond weapon
        ItemStack weapon = new ItemStack(rng.nextInt(100) < 75 ? Items.DIAMOND_SWORD : Items.DIAMOND_AXE);
        enchant(weapon, registries, Enchantments.SHARPNESS, 2 + rng.nextInt(2));
        if (weapon.is(Items.DIAMOND_SWORD) && rng.nextInt(100) < 45) {
            enchant(weapon, registries, Enchantments.FIRE_ASPECT, 1);
        }
        if (rng.nextInt(100) < 30) {
            enchant(weapon, registries, Enchantments.KNOCKBACK, 1);
        }
        loot.add(weapon);

        // 2 Enchanted Diamond armor pieces (Protection II..III)
        for (int i = 0; i < 2; i++) {
            ItemStack armor = new ItemStack(pick(rng,
                    Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
                    Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS));
            enchant(armor, registries, Enchantments.PROTECTION, 2 + rng.nextInt(2));
            enchant(armor, registries, Enchantments.UNBREAKING, 2);
            loot.add(armor);
        }

        // Strong consumables & utility
        loot.add(new ItemStack(Items.GOLDEN_APPLE, 2 + rng.nextInt(2)));
        loot.add(new ItemStack(Items.ENDER_PEARL, 1 + rng.nextInt(2)));
        loot.add(new ItemStack(Items.WIND_CHARGE, 6 + rng.nextInt(5)));
        if (rng.nextInt(100) < 55) {
            ItemStack bow = new ItemStack(Items.BOW);
            enchant(bow, registries, Enchantments.POWER, 2);
            enchant(bow, registries, Enchantments.PUNCH, 1);
            loot.add(bow);
            loot.add(new ItemStack(Items.ARROW, 16));
        } else {
            loot.add(createSplashOrDrinkPotion(MobEffects.REGENERATION, 15 * 20, 1, 0xFF55AA, "Regeneration II Potion (15s)"));
        }
        loot.add(new ItemStack(Items.GOLDEN_CARROT, 8));
        return loot;
    }

    private static List<ItemStack> generateLegendary(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> loot = new ArrayList<>();
        // Guaranteed building blocks (36..48 + bonus obsidian!)
        loot.add(new ItemStack(pick(rng, Items.STONE_BRICKS, Items.END_STONE, Items.POLISHED_BLACKSTONE_BRICKS),
                36 + rng.nextInt(13)));
        loot.add(new ItemStack(Items.OBSIDIAN, 6 + rng.nextInt(5)));

        // GUARANTEED Enchanted Netherite Weapon!
        ItemStack nethWeapon = new ItemStack(rng.nextInt(100) < 75 ? Items.NETHERITE_SWORD : Items.NETHERITE_AXE);
        enchant(nethWeapon, registries, Enchantments.SHARPNESS, 3 + rng.nextInt(2));
        enchant(nethWeapon, registries, Enchantments.UNBREAKING, 3);
        if (nethWeapon.is(Items.NETHERITE_SWORD)) {
            enchant(nethWeapon, registries, Enchantments.FIRE_ASPECT, 1 + rng.nextInt(2));
        } else {
            enchant(nethWeapon, registries, Enchantments.EFFICIENCY, 4);
        }
        loot.add(nethWeapon);

        // GUARANTEED 1..2 Enchanted Netherite Armor Pieces!
        int nethArmorCount = 1 + rng.nextInt(2);
        for (int i = 0; i < nethArmorCount; i++) {
            ItemStack armor = new ItemStack(pick(rng,
                    Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE,
                    Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS));
            enchant(armor, registries, Enchantments.PROTECTION, 3 + rng.nextInt(2));
            enchant(armor, registries, Enchantments.UNBREAKING, 3);
            if (armor.is(Items.NETHERITE_BOOTS)) {
                enchant(armor, registries, Enchantments.FEATHER_FALLING, 3);
            }
            loot.add(armor);
        }

        // SOMETIMES a Mace (45% chance) — enchanted with Density / Wind Burst + Wind Charges!
        boolean rolledMace = rng.nextInt(100) < 45;
        if (rolledMace) {
            ItemStack mace = new ItemStack(Items.MACE);
            mace.set(DataComponents.CUSTOM_NAME, Component.literal("★ Skybreaker Mace ★")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
            enchant(mace, registries, Enchantments.DENSITY, 2 + rng.nextInt(2));
            if (rng.nextInt(100) < 55) {
                enchant(mace, registries, Enchantments.WIND_BURST, 1);
            }
            loot.add(mace);
        }

        // SOMETIMES Fireworks (55% chance) — Elytra + safe Boost Rockets OR Multishot Crossbow + Explosive Star Rockets!
        boolean rolledFireworks = rng.nextInt(100) < 55;
        if (rolledFireworks) {
            if (rng.nextInt(100) < 50) {
                loot.add(createBoostFireworks(6 + rng.nextInt(7)));
                ItemStack elytra = new ItemStack(Items.ELYTRA);
                enchant(elytra, registries, Enchantments.UNBREAKING, 3);
                loot.add(elytra);
            } else {
                loot.add(createExplosiveFireworks(6 + rng.nextInt(7), rng));
                ItemStack crossbow = new ItemStack(Items.CROSSBOW);
                enchant(crossbow, registries, Enchantments.QUICK_CHARGE, 2);
                enchant(crossbow, registries, Enchantments.MULTISHOT, 1);
                loot.add(crossbow);
            }
        }

        // Always include top-tier healing, pearls, and Wind Charges
        if (rng.nextInt(100) < 25) {
            loot.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
        } else {
            loot.add(new ItemStack(Items.GOLDEN_APPLE, 3 + rng.nextInt(2)));
        }
        loot.add(new ItemStack(Items.ENDER_PEARL, 2 + rng.nextInt(2)));
        loot.add(new ItemStack(Items.WIND_CHARGE, 8 + rng.nextInt(5)));

        if (!rolledMace && !rolledFireworks) {
            // Extra Power III Flame Bow if neither mace nor fireworks rolled
            ItemStack bow = new ItemStack(Items.BOW);
            enchant(bow, registries, Enchantments.POWER, 3);
            enchant(bow, registries, Enchantments.FLAME, 1);
            loot.add(bow);
            loot.add(new ItemStack(Items.SPECTRAL_ARROW, 16));
        }
        return loot;
    }

    private static ItemStack createBoostFireworks(int count) {
        ItemStack rockets = new ItemStack(Items.FIREWORK_ROCKET, count);
        rockets.set(DataComponents.FIREWORKS, new Fireworks(2, List.of()));
        rockets.set(DataComponents.CUSTOM_NAME, Component.literal("★ Legendary Boost Fireworks ★")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        return rockets;
    }

    private static ItemStack createExplosiveFireworks(int count, RandomSource rng) {
        ItemStack rockets = new ItemStack(Items.FIREWORK_ROCKET, count);
        FireworkExplosion star = new FireworkExplosion(
                FireworkExplosion.Shape.LARGE_BALL,
                IntList.of(0xFFD700, 0xFF4500, 0x00E5FF),
                IntList.of(0xFFFFFF),
                true,
                true
        );
        rockets.set(DataComponents.FIREWORKS, new Fireworks(1 + rng.nextInt(2), List.of(star)));
        rockets.set(DataComponents.CUSTOM_NAME, Component.literal("★ Legendary Star Fireworks ★")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        return rockets;
    }

    private static ItemStack createSplashOrDrinkPotion(
            Holder<net.minecraft.world.effect.MobEffect> effect,
            int durationTicks,
            int amplifier,
            int color,
            String name
    ) {
        ItemStack potion = new ItemStack(Items.POTION, 1);
        potion.set(DataComponents.POTION_CONTENTS, new PotionContents(
                Optional.empty(),
                Optional.of(color),
                List.of(new MobEffectInstance(effect, durationTicks, amplifier)),
                Optional.empty()
        ));
        potion.set(DataComponents.CUSTOM_NAME, Component.literal(name)
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
        return potion;
    }

    private static void enchant(
            ItemStack stack,
            HolderLookup.Provider registries,
            ResourceKey<Enchantment> key,
            int level
    ) {
        if (registries == null || level <= 0) {
            return;
        }
        registries.lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .ifPresent(holder -> stack.enchant(holder, level));
    }

    private static void scatterIntoContainer(Container container, List<ItemStack> items, RandomSource rng) {
        int size = container.getContainerSize();
        List<Integer> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            slots.add(i);
        }
        // Fisher-Yates shuffle using Minecraft's RandomSource
        for (int i = size - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Collections.swap(slots, i, j);
        }
        int idx = 0;
        for (ItemStack item : items) {
            if (idx >= size) {
                break;
            }
            if (item != null && !item.isEmpty()) {
                container.setItem(slots.get(idx++), item);
            }
        }
    }

    @SafeVarargs
    private static <T> T pick(RandomSource rng, T... options) {
        return options[rng.nextInt(options.length)];
    }
}
